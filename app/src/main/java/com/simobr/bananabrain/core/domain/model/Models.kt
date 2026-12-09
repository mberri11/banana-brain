package com.simobr.bananabrain.core.domain.model

/** docs/LOGIC.md "Data shapes". [key] is the lower-case form used in ledger reasons. */
enum class Mode {
    ENDLESS, DAILY, BLITZ, REVERSE;

    val key: String get() = name.lowercase()
}

data class RunResult(
    val mode: Mode,
    val score: Int,
    val durationMs: Long,
    val livesLeft: Int,
    val dateIso: String,
)

data class DailyState(
    val dateIso: String,
    val boardsCleared: Int,
    val totalMs: Long,
    val completed: Boolean,
)

/** One peels movement. Balance = sum of [amount] over the whole ledger, never stored. */
data class LedgerEntry(
    val amount: Int,
    val reason: String,
    val timeMs: Long,
)

/** Ad pacing state (DataStore in P04). Null = never happened. */
data class AdState(
    val sessionCount: Int = 0,
    val lastInterstitialMs: Long? = null,
    val gameOversSinceInterstitial: Int = 0,
    val rewardedDateIso: String? = null,
    val rewardedTodayCount: Int = 0,
    val lastRewardedMs: Long? = null,
    val lastAppOpenMs: Long? = null,
)
