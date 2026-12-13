package com.simobr.bananabrain.core.ads.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.simobr.bananabrain.BuildConfig
import com.simobr.bananabrain.core.ads.AdContext
import com.simobr.bananabrain.core.ads.AdDecision
import com.simobr.bananabrain.core.ads.AdGate
import com.simobr.bananabrain.core.ads.AdLog
import com.simobr.bananabrain.core.ads.AdSdk
import com.simobr.bananabrain.core.ads.describe
import com.simobr.bananabrain.core.designsystem.component.BannerSlot
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * The Records banner: requested only once consent allows ads ([AdGate.banner]); shown only once an
 * ad has loaded. No consent, no fill or a load error = 0 height.
 */
@HiltViewModel
class BannerViewModel @Inject constructor(sdk: AdSdk, private val gate: AdGate, private val log: AdLog) : ViewModel() {
    val decision: StateFlow<AdDecision?> = sdk.canRequestAds
        .map { gate.banner(AdContext(canRequestAds = it, onboardingActive = false)) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val loaded = MutableStateFlow(false)

    /** True only while ads are allowed and an ad is loaded. */
    val visible: StateFlow<Boolean> = combine(decision, loaded) { d, l -> d == AdDecision.Allowed && l }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun onDecision(d: AdDecision) = log.d("show banner: ${d.describe()}")

    fun onRequest(widthDp: Int) = log.d("load banner: request (anchored adaptive, $widthDp dp)")

    fun onLoaded() {
        log.d("load banner: success")
        loaded.value = true
    }

    fun onFailed(code: Int) {
        log.d("load banner: error code $code")
        loaded.value = false
    }
}

/**
 * 16 Records only: one anchored adaptive banner (AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize
 * at the available width) in [BannerSlot] ([modifier] = the slot padding): nothing until consent allows ads and an ad loads, then
 * it slides in.
 */
@Composable
fun AnchoredBanner(modifier: Modifier = Modifier) {
    val vm = hiltViewModel<BannerViewModel>()
    val decision by vm.decision.collectAsStateWithLifecycle()
    val visible by vm.visible.collectAsStateWithLifecycle()
    val d = decision ?: return
    LaunchedEffect(d) { vm.onDecision(d) }
    if (d != AdDecision.Allowed) return
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val widthDp = maxWidth.value.toInt()
        val context = LocalContext.current
        // Created and loaded while the slot is still 0 high; it only takes space once it has an ad.
        val adView = remember(widthDp) {
            AdView(context).apply {
                adUnitId = BuildConfig.BANNER_AD_UNIT_ID
                setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp))
                adListener = object : AdListener() {
                    override fun onAdLoaded() = vm.onLoaded()
                    override fun onAdFailedToLoad(error: LoadAdError) = vm.onFailed(error.code)
                }
                vm.onRequest(widthDp)
                loadAd(AdRequest.Builder().build())
            }
        }
        DisposableEffect(adView) { onDispose { adView.destroy() } }
        BannerSlot(visible, modifier.fillMaxWidth()) {
            AndroidView(factory = { adView }, modifier = Modifier.fillMaxWidth())
        }
    }
}
