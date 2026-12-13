package com.simobr.bananabrain.core.ads

import kotlinx.coroutines.flow.StateFlow

/**
 * The seam to Google's SDKs (UMP + Mobile Ads), bound to [com.simobr.bananabrain.core.ads.admob.AdMobSdk].
 * It loads, shows and reports; whether an ad may show is [AdGate]'s decision, made by the callers
 * in this package ([RewardedAds], [InterstitialCheck], [AppOpenAds]).
 */
interface AdSdk {
    /** UMP canRequestAds(); false until consent was gathered at least once. */
    val canRequestAds: StateFlow<Boolean>

    /**
     * UMP privacyOptionsRequirementStatus == REQUIRED: Settings (20a) and About (21) list
     * "Privacy & consent"; otherwise the row is hidden.
     */
    val privacyOptionsRequired: StateFlow<Boolean>

    /** Google's consent or privacy options form is on screen. */
    val consentFormShowing: StateFlow<Boolean>

    /** An interstitial, rewarded or app-open ad is on screen. */
    val fullScreenAdShowing: StateFlow<Boolean>

    /** Full-screen formats loaded right now (preloaded at init and after each show). */
    val loaded: StateFlow<Set<AdFormat>>

    /**
     * True once after the app went to the background while a full-screen ad was up (the player
     * tapped the ad): the next foreground is "right after a rewarded / interstitial ad" (23f).
     */
    fun consumeLeftAppFromAd(): Boolean

    /** When the loaded app-open ad finished loading (23f: it expires after 4 h); null when none. */
    fun appOpenLoadedAtMs(): Long?

    /**
     * 03 Continue, and every later start: requestConsentInfoUpdate, then Google's form if it is
     * required (04). Returns when the form is closed or not needed; MobileAds is initialised
     * once canRequestAds() is true. Failures are logged and swallowed: the game works without ads.
     */
    suspend fun gatherConsent()

    /** Settings / About → Privacy & consent: showPrivacyOptionsForm(). */
    fun showPrivacyOptions()

    /** Shows the loaded interstitial; returns once it is closed. False when none showed. */
    suspend fun showInterstitial(): Boolean

    /**
     * Shows the loaded rewarded ad. [onEarned] runs from onUserEarnedReward, and only from there.
     * Returns once the ad is closed (or failed to show).
     */
    suspend fun showRewarded(onEarned: suspend () -> Unit): RewardedResult

    /** Shows the loaded app-open ad; returns once it is closed. False when none showed. */
    suspend fun showAppOpen(): Boolean
}

/** How a rewarded ad ended. Only [EARNED] pays (LOGIC: failed or closed early = no effect). */
enum class RewardedResult { EARNED, CLOSED_EARLY, NOT_SHOWN }

/** The debug-only "Ads" log tag (consent, init, loads, show decisions). Release binds a no-op. */
fun interface AdLog {
    fun d(message: String)
}
