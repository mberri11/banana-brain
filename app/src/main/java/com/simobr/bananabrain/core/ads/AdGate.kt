package com.simobr.bananabrain.core.ads

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The one seam to the ad SDK. P12 binds the AdMob implementation (UMP consent first, test ads by
 * default); until then [StubAdGate] is bound and no ad is ever loaded. Pacing rules are not in
 * here: they are the P03 [com.simobr.bananabrain.core.domain.ads.AdPacing] predicates.
 */
interface AdGate {
    /**
     * UMP privacyOptionsRequirementStatus == REQUIRED: Settings (20a) and About (21) list
     * "Privacy & consent"; otherwise the row is hidden.
     */
    val privacyOptionsRequired: StateFlow<Boolean>

    /** Opens Google's privacy options form (showPrivacyOptionsForm). */
    fun showPrivacyOptions()

    /** A rewarded ad is loaded and could be shown right now. */
    val rewardedLoaded: StateFlow<Boolean>

    /** An interstitial is loaded (the game-over check never waits for one). */
    fun interstitialLoaded(): Boolean

    /** Shows the loaded interstitial and returns once it is closed; false if none was shown. */
    suspend fun showInterstitial(): Boolean

    /** Shows a rewarded ad (only after an explicit tap) and returns once it is closed. */
    suspend fun showRewarded(): RewardedResult
}

/** How a rewarded ad ended. Only [EARNED] pays (LOGIC: failed or closed early = no effect). */
enum class RewardedResult { EARNED, CLOSED_EARLY, NOT_SHOWN }

/** Until P12: nothing is ever loaded, so rewarded buttons show "No ad right now" (23a). */
@Singleton
class StubAdGate @Inject constructor() : AdGate {
    private val loaded = MutableStateFlow(false)
    override val rewardedLoaded: StateFlow<Boolean> = loaded.asStateFlow()
    override val privacyOptionsRequired: StateFlow<Boolean> = MutableStateFlow(false).asStateFlow()
    override fun showPrivacyOptions() = Unit
    override fun interstitialLoaded(): Boolean = false
    override suspend fun showInterstitial(): Boolean = false
    override suspend fun showRewarded(): RewardedResult = RewardedResult.NOT_SHOWN
}
