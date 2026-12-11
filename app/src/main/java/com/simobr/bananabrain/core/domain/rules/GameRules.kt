package com.simobr.bananabrain.core.domain.rules

import com.simobr.bananabrain.core.domain.model.Mode

/**
 * Every number the domain uses. Built from content/banana.json by core/data
 * (`BananaContent.toGameRules()`); the two durations that exist only on the LOGIC board come from
 * [LogicOnly]. ContentValidationTest checks the result against docs/LOGIC.md.
 */
data class GameRules(
    val run: RunRules,
    val economy: EconomyRules,
    val ads: AdRules,
)

data class RunRules(
    val startN: Int,
    val lives: Int,
    val nMax: Int,
    val kikiLine: Int,
    val timerBaseMs: Long,
    val timerPerNumberMs: Long,
    val tickLastSeconds: Int,
    val blitzFlashMs: Long,
    val stealRevealMs: Long,
    val secondChanceLives: Int,
    val levelClearMs: Long,
    val failRevealMs: Long,
    val dailyBoards: List<Int>,
    /** Daily Bunch: lives on each board (LOGIC "1 life per board"). */
    val dailyLivesPerBoard: Int,
    /** Timer bar turns pink below this fraction of time left (LOGIC "Bar turns pink below 25 %"). */
    val pinkBelowFraction: Double,
    /** Kiki is nervous from this N (LOGIC "Reaching N = 8: Kiki is nervous"). */
    val nervousFromN: Int,
    /** Touch box per tile, dp (LOGIC "Touch box 56 × 56 dp"). */
    val touchDp: Int,
) {
    /** time = base + perNumber × N, in ms (2.0 s + 1.2 s × N). */
    fun recallMs(n: Int): Long = timerBaseMs + timerPerNumberMs * n
}

data class EconomyRules(
    val dailyOpen: Int,
    val newBest: Int,
    val beatKiki: Int,
    val dailyComplete: Int,
    val adRewardFirstOfDay: Int,
    val adRewardAfter: Int,
    /** Spend amounts as positive costs. */
    val stealCost: Int,
    val secondChanceCost: Int,
    val unlockCost: Map<Mode, Int>,
    /** Outfit id → cost. Contains every outfit, the free default included. */
    val outfitCost: Map<String, Int>,
    val defaultOutfitId: String,
    /** Outfit id → display name (content data), in the Closet's order. */
    val outfitNames: Map<String, String>,
)

data class AdRules(
    val interstitialEveryNthGameOver: Int,
    val interstitialMinGapMs: Long,
    val afterRewardedGapMs: Long,
    val rewardedPerDay: Int,
    val rewardedGapMs: Long,
    val appOpenFromSession: Int,
    val appOpenGapMs: Long,
    val sessionGapMs: Long,
)

/** Durations that are on the LOGIC board but not in content/banana.json. */
object LogicOnly {
    /** LEVEL_CLEAR 0.6 s. */
    const val LEVEL_CLEAR_MS = 600L

    /** FAIL_REVEAL "show all 1.2 s". */
    const val FAIL_REVEAL_MS = 1_200L
}
