package com.simobr.bananabrain.core.ads

import com.simobr.bananabrain.core.data.repo.AdStateRepository
import com.simobr.bananabrain.core.domain.ads.AdPacing
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.rules.GameRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 11c / 23d: leaving Game over (Play again, Home, Back) or leaving a run counts a game over, then
 * shows an interstitial only if every LOGIC rule allows it ([AdPacing.canShowInterstitial]) and
 * one is already loaded. The counter goes back to 0 only when one actually showed.
 */
@Singleton
class InterstitialCheck @Inject constructor(
    private val adState: AdStateRepository,
    private val pacing: AdPacing,
    private val gate: AdGate,
) {
    /** True when an interstitial showed (and was closed); the caller then goes where the tap was going. */
    suspend fun afterGameOver(mode: Mode): Boolean {
        val state = adState.update { pacing.onGameOver(it, mode) }
        if (!pacing.canShowInterstitial(state, mode) || !gate.interstitialLoaded()) return false
        val shown = gate.showInterstitial()
        if (shown) adState.update(pacing::onInterstitialShown)
        return shown
    }
}

/** A rewarded placement (10 Steal, 11a Second chance, 18 Peels): ready, or "No ad right now". */
sealed interface RewardedOffer {
    data class Ready(val usedToday: Int, val perDay: Int) : RewardedOffer
    data object NoAd : RewardedOffer
}

/** Rewarded ads across all placements: max 5 per local day, 3 min apart (LOGIC), and loaded. */
@Singleton
class RewardedAds @Inject constructor(
    private val adState: AdStateRepository,
    private val pacing: AdPacing,
    private val gate: AdGate,
    private val rules: GameRules,
) {
    val offer: Flow<RewardedOffer> = combine(adState.adState, gate.rewardedLoaded) { s, loaded ->
        if (loaded && pacing.canShowRewarded(s)) {
            RewardedOffer.Ready(pacing.rewardedToday(s), rules.ads.rewardedPerDay)
        } else {
            RewardedOffer.NoAd
        }
    }

    /** After an explicit tap. Every ad that showed counts for the day; true only when it paid out. */
    suspend fun show(): Boolean {
        val result = gate.showRewarded()
        if (result != RewardedResult.NOT_SHOWN) adState.update(pacing::onRewardedShown)
        return result == RewardedResult.EARNED
    }
}
