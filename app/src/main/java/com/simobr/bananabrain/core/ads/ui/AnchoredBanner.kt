package com.simobr.bananabrain.core.ads.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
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
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Whether the Records banner may load: consent allows ad requests ([AdGate.banner]). */
@HiltViewModel
class BannerViewModel @Inject constructor(sdk: AdSdk, private val gate: AdGate, private val log: AdLog) : ViewModel() {
    val decision: StateFlow<AdDecision?> = sdk.canRequestAds
        .map { gate.banner(AdContext(canRequestAds = it, onboardingActive = false)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    fun log(message: String) = log.d(message)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

/**
 * 16 Records only: one anchored adaptive banner (AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize
 * at the available width). Nothing at all until consent allows ads; an empty slot if it fails.
 */
@Composable
fun AnchoredBanner(modifier: Modifier = Modifier) {
    val vm = hiltViewModel<BannerViewModel>()
    val decision by vm.decision.collectAsStateWithLifecycle()
    val d = decision ?: return
    LaunchedEffect(d) { vm.log("show banner: ${d.describe()}") }
    if (d != AdDecision.Allowed) return
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val widthDp = maxWidth.value.toInt()
        AndroidView(
            factory = { context ->
                AdView(context).apply {
                    adUnitId = BuildConfig.BANNER_AD_UNIT_ID
                    setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp))
                    adListener = object : AdListener() {
                        override fun onAdLoaded() = vm.log("load banner: success")
                        override fun onAdFailedToLoad(error: LoadAdError) = vm.log("load banner: error code ${error.code}")
                    }
                    loadAd(AdRequest.Builder().build())
                }
            },
            onRelease = { it.destroy() },
        )
    }
}
