package com.simobr.bananabrain.core.ads

import com.simobr.bananabrain.core.data.repo.AdStateRepository
import com.simobr.bananabrain.core.data.repo.OnboardingRepository
import com.simobr.bananabrain.core.domain.ads.AdCaptionRules
import com.simobr.bananabrain.core.domain.ads.AdPacing
import com.simobr.bananabrain.core.domain.model.AdState
import com.simobr.bananabrain.core.domain.model.Mode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.transformLatest
import javax.inject.Inject
import javax.inject.Singleton

/** What the gate needs to know besides AdState, read now. */
internal fun AdSdk.context(onboarding: OnboardingRepository) = AdContext(
    canRequestAds = canRequestAds.value,
    onboardingActive = onboarding.onboardingActive.value,
    consentFormShowing = consentFormShowing.value,
    fullScreenAdShowing = fullScreenAdShowing.value,
)

fun AdDecision.describe(): String = when (this) {
    AdDecision.Allowed -> "allowed"
    is AdDecision.Blocked -> "blocked (${block.rule})"
}

/**
 * 11c / 23d: leaving Game over (Play again, Home, Back) or leaving a run counts a game over, then
 * shows an interstitial only if [AdGate] allows it (every LOGIC rule, consent, not onboarding, one
 * already loaded: never waits). The counter goes back to 0 only when one actually showed.
 */
@Singleton
class InterstitialCheck @Inject constructor(
    private val adState: AdStateRepository,
    private val pacing: AdPacing,
    private val gate: AdGate,
    private val sdk: AdSdk,
    private val onboarding: OnboardingRepository,
    private val log: AdLog,
) {
    /** True when an interstitial showed (and was closed); the caller then goes where the tap was going. */
    suspend fun afterGameOver(mode: Mode): Boolean {
        val state = adState.update { pacing.onGameOver(it, mode) }
        val loaded = AdFormat.INTERSTITIAL in sdk.loaded.value
        val decision = gate.interstitial(state, mode, sdk.context(onboarding), loaded)
        log.d("show interstitial: ${decision.describe()} (game overs since last = ${state.gameOversSinceInterstitial})")
        if (decision != AdDecision.Allowed) return false
        val shown = sdk.showInterstitial()
        if (shown) adState.update(pacing::onInterstitialShown)
        return shown
    }
}

/**
 * Rewarded ads across all placements (10 Steal, 11a Second chance, 18 Peels): max 5 per local
 * day, 3 min apart (LOGIC), loaded, consent. [offer] re-emits every second during the cooldown
 * (23e "Countdown ticks every second").
 */
@Singleton
class RewardedAds @Inject constructor(
    private val adState: AdStateRepository,
    private val pacing: AdPacing,
    private val gate: AdGate,
    private val sdk: AdSdk,
    private val onboarding: OnboardingRepository,
    private val log: AdLog,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    val offer: Flow<RewardedOffer> = combine(
        adState.adState,
        sdk.loaded,
        sdk.canRequestAds,
        onboarding.onboardingActive,
    ) { s, loaded, consent, onboardingActive ->
        Inputs(s, AdFormat.REWARDED in loaded, AdContext(consent, onboardingActive))
    }.transformLatest { i ->
        while (true) {
            val o = gate.rewardedOffer(i.state, i.ctx, i.loaded)
            emit(o)
            if (o !is RewardedOffer.Cooldown) break
            delay(AdCaptionRules.COUNTDOWN_TICK_MS)
        }
    }.distinctUntilChanged()

    /**
     * After an explicit tap only. [onEarned] runs from onUserEarnedReward (the peels ad writes its
     * ledger row there). Only an earned reward counts toward the daily cap; any ad that showed starts the
     * 3 min gap once it is closed; one that failed to show changes nothing. Returns the
     * result: only [RewardedResult.EARNED] may give a power-up; closed early or failed = nothing.
     */
    suspend fun show(placement: String, onEarned: suspend () -> Unit = {}): RewardedResult {
        val decision = gate.rewarded(adState.adState.first(), sdk.context(onboarding), AdFormat.REWARDED in sdk.loaded.value)
        log.d("show rewarded ($placement): ${decision.describe()}")
        if (decision != AdDecision.Allowed) return RewardedResult.NOT_SHOWN
        val result = sdk.showRewarded(onEarned)
        if (result != RewardedResult.NOT_SHOWN) adState.update { pacing.onRewardedClosed(it, earned = result == RewardedResult.EARNED) }
        log.d("rewarded ($placement) ended: $result")
        return result
    }

    private data class Inputs(val state: AdState, val loaded: Boolean, val ctx: AdContext)
}
