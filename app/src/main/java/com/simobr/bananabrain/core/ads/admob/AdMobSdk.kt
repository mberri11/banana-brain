package com.simobr.bananabrain.core.ads.admob

import android.app.Activity
import android.content.Context
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.FormError
import com.google.android.ump.UserMessagingPlatform
import com.simobr.bananabrain.BuildConfig
import com.simobr.bananabrain.core.ads.AdFormat
import com.simobr.bananabrain.core.ads.AdLog
import com.simobr.bananabrain.core.ads.AdSdk
import com.simobr.bananabrain.core.ads.ConsentDebug
import com.simobr.bananabrain.core.ads.RewardedResult
import com.simobr.bananabrain.core.audio.MusicPlayer
import com.simobr.bananabrain.core.data.di.AppScope
import com.simobr.bananabrain.core.data.repo.SessionTracker
import com.simobr.bananabrain.core.domain.ads.AdCaptionRules
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.lang.ref.WeakReference
import java.time.Clock
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * Google's UMP + Mobile Ads behind [AdSdk]. Consent first: no ad request and no
 * MobileAds.initialize() before canRequestAds(). After the one initialise: rewarded, interstitial
 * and app-open are preloaded, and reloaded after each show. A failed load retries after 30 s,
 * 60 s, 120 s, max 3 per format per session (23a); a loaded ad is never shown on its own.
 * Every SDK call runs on the main thread. Ad unit ids come from BuildConfig (Gradle: demo ids
 * unless bananabrain.useTestAds=false on a release build).
 */
@Singleton
class AdMobSdk @Inject constructor(
    @ApplicationContext private val context: Context,
    private val music: MusicPlayer,
    private val consentDebug: ConsentDebug,
    private val log: AdLog,
    private val clock: Clock,
    sessions: SessionTracker,
    @AppScope private val scope: CoroutineScope,
) : AdSdk, DefaultLifecycleObserver {

    private val consentInfo: ConsentInformation by lazy { UserMessagingPlatform.getConsentInformation(context) }

    private val _canRequestAds = MutableStateFlow(false)
    override val canRequestAds: StateFlow<Boolean> = _canRequestAds.asStateFlow()

    private val _privacyOptionsRequired = MutableStateFlow(false)
    override val privacyOptionsRequired: StateFlow<Boolean> = _privacyOptionsRequired.asStateFlow()

    private val _consentFormShowing = MutableStateFlow(false)
    override val consentFormShowing: StateFlow<Boolean> = _consentFormShowing.asStateFlow()

    private val _fullScreenAdShowing = MutableStateFlow(false)
    override val fullScreenAdShowing: StateFlow<Boolean> = _fullScreenAdShowing.asStateFlow()

    private val _loaded = MutableStateFlow(emptySet<AdFormat>())
    override val loaded: StateFlow<Set<AdFormat>> = _loaded.asStateFlow()

    private var activity = WeakReference<Activity>(null)
    private val initialized = AtomicBoolean(false)

    private var rewarded: RewardedAd? = null
    private var interstitial: InterstitialAd? = null
    private var appOpen: AppOpenAd? = null
    private var appOpenLoadedAt: Long? = null
    private val loading = mutableSetOf<AdFormat>()
    private val failedLoads = mutableMapOf<AdFormat, Int>()
    private val retries = mutableMapOf<AdFormat, Job>()

    @Volatile private var leftAppFromAd = false

    init {
        // A new session (cold start or ≥ 30 min away) gets its 3 retries back; reload what is missing.
        scope.launch {
            sessions.foregrounds.collect { fg ->
                if (fg.newSession) withContext(Dispatchers.Main) { onNewSession() }
            }
        }
    }

    /** MainActivity: forms and full-screen ads need the activity on screen. */
    fun attach(activity: Activity) {
        this.activity = WeakReference(activity)
    }

    fun detach(activity: Activity) {
        if (this.activity.get() === activity) this.activity = WeakReference(null)
    }

    /**
     * Every start of an onboarded player: a previous session's consent lets MobileAds start at
     * once; then consent info is requested again (and the form shown if it became required).
     */
    fun onStartup() {
        scope.launch(Dispatchers.Main) {
            if (consentInfo.canRequestAds()) initializeOnce()
            gatherConsent()
        }
    }

    /** The "Ads" start line (debug only, through [AdLog]): this session, consent as stored, this phone's hash. */
    fun logStart(session: Int) {
        log.d(
            "start session=$session consent=${consentStatusName()} canRequestAds=${consentInfo.canRequestAds()} " +
                "testDeviceHash=${consentDebug.testDeviceHash()}",
        )
    }

    // ---- consent (03 → 04) -------------------------------------------------------------------

    override suspend fun gatherConsent() = withContext(Dispatchers.Main) {
        val host = activity.get()
        if (host == null) {
            log.d("consent: no activity, skipped")
            return@withContext
        }
        val params = ConsentRequestParameters.Builder()
            .apply { consentDebug.settings(host)?.let { setConsentDebugSettings(it) } }
            .build()
        val updated = suspendCancellableCoroutine { cont ->
            consentInfo.requestConsentInfoUpdate(
                host,
                params,
                { if (cont.isActive) cont.resume(true) },
                { error ->
                    log.d("consent info update failed: ${error.describe()}")
                    if (cont.isActive) cont.resume(false)
                },
            )
        }
        if (updated) {
            log.d("consent status: ${consentStatusName()} (form available: ${consentInfo.isConsentFormAvailable})")
            _consentFormShowing.value = true
            suspendCancellableCoroutine { cont ->
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(host) { formError ->
                    if (formError != null) log.d("consent form: ${formError.describe()}")
                    if (cont.isActive) cont.resume(Unit)
                }
            }
            _consentFormShowing.value = false
        }
        publishConsent()
        if (consentInfo.canRequestAds()) initializeOnce()
    }

    override fun showPrivacyOptions() {
        val host = activity.get() ?: return
        _consentFormShowing.value = true
        UserMessagingPlatform.showPrivacyOptionsForm(host) { formError ->
            _consentFormShowing.value = false
            if (formError != null) log.d("privacy options form: ${formError.describe()}")
            publishConsent()
            if (consentInfo.canRequestAds()) initializeOnce()
        }
    }

    private fun publishConsent() {
        val can = consentInfo.canRequestAds()
        _canRequestAds.value = can
        _privacyOptionsRequired.value =
            consentInfo.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        log.d("consent status: ${consentStatusName()}, canRequestAds = $can, privacy options required = ${_privacyOptionsRequired.value}")
    }

    private fun consentStatusName(): String = when (consentInfo.consentStatus) {
        ConsentInformation.ConsentStatus.REQUIRED -> "REQUIRED"
        ConsentInformation.ConsentStatus.NOT_REQUIRED -> "NOT_REQUIRED"
        ConsentInformation.ConsentStatus.OBTAINED -> "OBTAINED"
        else -> "UNKNOWN"
    }

    // ---- MobileAds ---------------------------------------------------------------------------

    /** Once per process, only after canRequestAds(); then the full-screen formats are preloaded. */
    private fun initializeOnce() {
        _canRequestAds.value = true
        if (!initialized.compareAndSet(false, true)) return
        scope.launch(Dispatchers.IO) {
            MobileAds.initialize(context) {
                log.d("initialize done")
                scope.launch(Dispatchers.Main) { preloadAll() }
            }
        }
    }

    private fun preloadAll() = PRELOADED.forEach { load(it) }

    private fun onNewSession() {
        failedLoads.clear()
        if (initialized.get() && _canRequestAds.value) preloadAll()
    }

    private fun load(format: AdFormat) {
        if (!initialized.get() || !_canRequestAds.value) return
        if (format in loading || format in _loaded.value) return
        loading += format
        val request = AdRequest.Builder().build()
        when (format) {
            AdFormat.REWARDED -> RewardedAd.load(context, BuildConfig.REWARDED_AD_UNIT_ID, request, object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewarded = ad
                    onLoaded(format)
                }
                override fun onAdFailedToLoad(error: LoadAdError) = onLoadFailed(format, error)
            })
            AdFormat.INTERSTITIAL -> InterstitialAd.load(context, BuildConfig.INTERSTITIAL_AD_UNIT_ID, request, object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitial = ad
                    onLoaded(format)
                }
                override fun onAdFailedToLoad(error: LoadAdError) = onLoadFailed(format, error)
            })
            AdFormat.APP_OPEN -> AppOpenAd.load(context, BuildConfig.APP_OPEN_AD_UNIT_ID, request, object : AppOpenAd.AppOpenAdLoadCallback() {
                override fun onAdLoaded(ad: AppOpenAd) {
                    appOpen = ad
                    appOpenLoadedAt = clock.millis()
                    onLoaded(format)
                }
                override fun onAdFailedToLoad(error: LoadAdError) = onLoadFailed(format, error)
            })
            AdFormat.BANNER -> loading -= format // the banner view loads itself (Records)
        }
    }

    private fun onLoaded(format: AdFormat) {
        loading -= format
        _loaded.update { it + format }
        log.d("load ${format.logName()}: success")
    }

    private fun onLoadFailed(format: AdFormat, error: LoadAdError) {
        loading -= format
        val failures = (failedLoads[format] ?: 0) + 1
        failedLoads[format] = failures
        val delays = AdCaptionRules.LOAD_RETRY_DELAYS_MS
        val retry = delays.getOrNull(failures - 1)
        log.d("load ${format.logName()}: error code ${error.code}" + if (retry != null) ", retry in ${retry / MS_PER_S} s" else ", no retry left this session")
        if (retry == null) return
        retries[format]?.cancel()
        retries[format] = scope.launch(Dispatchers.Main) {
            delay(retry)
            load(format)
        }
    }

    private fun taken(format: AdFormat) {
        _loaded.update { it - format }
        when (format) {
            AdFormat.REWARDED -> rewarded = null
            AdFormat.INTERSTITIAL -> interstitial = null
            AdFormat.APP_OPEN -> {
                appOpen = null
                appOpenLoadedAt = null
            }
            AdFormat.BANNER -> Unit
        }
    }

    override fun appOpenLoadedAtMs(): Long? = appOpenLoadedAt

    override fun consumeLeftAppFromAd(): Boolean = leftAppFromAd.also { leftAppFromAd = false }

    /** ProcessLifecycleOwner: leaving the app while an ad is up (the player tapped it). */
    override fun onStop(owner: LifecycleOwner) {
        if (_fullScreenAdShowing.value) leftAppFromAd = true
    }

    // ---- show --------------------------------------------------------------------------------

    override suspend fun showInterstitial(): Boolean = withContext(Dispatchers.Main) {
        val ad = interstitial
        val host = activity.get()
        if (ad == null || host == null) return@withContext false
        taken(AdFormat.INTERSTITIAL)
        showFullScreen(AdFormat.INTERSTITIAL, { ad.fullScreenContentCallback = it }) { ad.show(host) }
    }

    override suspend fun showAppOpen(): Boolean = withContext(Dispatchers.Main) {
        val ad = appOpen
        val host = activity.get()
        if (ad == null || host == null) return@withContext false
        taken(AdFormat.APP_OPEN)
        showFullScreen(AdFormat.APP_OPEN, { ad.fullScreenContentCallback = it }) { ad.show(host) }
    }

    override suspend fun showRewarded(onEarned: suspend () -> Unit): RewardedResult = withContext(Dispatchers.Main) {
        val ad = rewarded
        val host = activity.get()
        if (ad == null || host == null) return@withContext RewardedResult.NOT_SHOWN
        taken(AdFormat.REWARDED)
        var earned: Job? = null
        val shown = showFullScreen(AdFormat.REWARDED, { ad.fullScreenContentCallback = it }) {
            ad.show(host) { reward ->
                log.d("rewarded: onUserEarnedReward (${reward.amount} ${reward.type})")
                earned = scope.launch { onEarned() }
            }
        }
        earned?.join()
        when {
            !shown -> RewardedResult.NOT_SHOWN
            earned != null -> RewardedResult.EARNED
            else -> RewardedResult.CLOSED_EARLY
        }
    }

    /**
     * Shows one full-screen ad and suspends until it is closed (true) or failed to show (false).
     * Music pauses while it is up (11c caption); the format is reloaded after either way.
     */
    private suspend fun showFullScreen(
        format: AdFormat,
        setCallback: (FullScreenContentCallback) -> Unit,
        show: () -> Unit,
    ): Boolean {
        val shown = suspendCancellableCoroutine { cont ->
            setCallback(object : FullScreenContentCallback() {
                override fun onAdShowedFullScreenContent() {
                    log.d("show ${format.logName()}: on screen")
                }
                override fun onAdDismissedFullScreenContent() {
                    if (cont.isActive) cont.resume(true)
                }
                override fun onAdFailedToShowFullScreenContent(error: AdError) {
                    log.d("show ${format.logName()}: failed to show, error code ${error.code}")
                    if (cont.isActive) cont.resume(false)
                }
            })
            _fullScreenAdShowing.value = true
            music.setFullScreenAdShowing(true)
            show()
        }
        _fullScreenAdShowing.value = false
        music.setFullScreenAdShowing(false)
        log.d("show ${format.logName()}: " + if (shown) "closed" else "not shown")
        load(format)
        return shown
    }

    private fun FormError.describe() = "error code $errorCode"

    private fun AdFormat.logName() = name.lowercase().replace('_', '-')

    private companion object {
        val PRELOADED = listOf(AdFormat.REWARDED, AdFormat.INTERSTITIAL, AdFormat.APP_OPEN)
        const val MS_PER_S = 1_000L
    }
}
