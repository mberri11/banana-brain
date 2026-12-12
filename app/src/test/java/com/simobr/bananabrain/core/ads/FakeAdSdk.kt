package com.simobr.bananabrain.core.ads

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow

/** A scriptable [AdSdk]: consent, what is loaded, and how the next rewarded ad ends. */
class FakeAdSdk(
    canRequest: Boolean = false,
    loadedNow: Set<AdFormat> = emptySet(),
) : AdSdk {
    override val canRequestAds = MutableStateFlow(canRequest)
    override val privacyOptionsRequired = MutableStateFlow(false)
    override val consentFormShowing = MutableStateFlow(false)
    override val fullScreenAdShowing = MutableStateFlow(false)
    override val loaded = MutableStateFlow(loadedNow)

    var appOpenLoadedAt: Long? = null
    var leftAppFromAd = false
    var gatherConsentCalls = 0
    var privacyFormCalls = 0
    val shown = mutableListOf<AdFormat>()

    /** How the next rewarded ad ends: EARNED calls onEarned first. */
    var nextRewarded = RewardedResult.EARNED
    var nextFullScreenShows = true

    /** When set, the rewarded ad stays "on screen" until it completes. */
    var holdRewarded: CompletableDeferred<Unit>? = null

    override fun consumeLeftAppFromAd(): Boolean = leftAppFromAd.also { leftAppFromAd = false }
    override fun appOpenLoadedAtMs(): Long? = appOpenLoadedAt

    override suspend fun gatherConsent() {
        gatherConsentCalls++
    }

    override fun showPrivacyOptions() {
        privacyFormCalls++
    }

    override suspend fun showInterstitial(): Boolean = show(AdFormat.INTERSTITIAL)

    override suspend fun showAppOpen(): Boolean = show(AdFormat.APP_OPEN)

    override suspend fun showRewarded(onEarned: suspend () -> Unit): RewardedResult {
        holdRewarded?.await()
        if (nextRewarded != RewardedResult.NOT_SHOWN) shown += AdFormat.REWARDED
        loaded.value = loaded.value - AdFormat.REWARDED
        if (nextRewarded == RewardedResult.EARNED) onEarned()
        return nextRewarded
    }

    private fun show(format: AdFormat): Boolean {
        loaded.value = loaded.value - format
        if (nextFullScreenShows) shown += format
        return nextFullScreenShows
    }
}
