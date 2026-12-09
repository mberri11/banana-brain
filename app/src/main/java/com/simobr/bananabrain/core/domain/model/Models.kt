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

/** Settings (DataStore). Kept by Reset progress. */
data class Settings(
    val sound: Boolean = true,
    val music: Boolean = true,
    val haptics: Boolean = true,
    val colourBlindAssist: Boolean = false,
)

/**
 * Unlocks (DataStore): only the equipped outfit. Owned modes and outfits are derived from the
 * unlock_* / outfit_* ledger rows (see Economy), never stored.
 */
data class Unlocks(val equippedOutfit: String)
