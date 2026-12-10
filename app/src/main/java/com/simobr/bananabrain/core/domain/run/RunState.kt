package com.simobr.bananabrain.core.domain.run

import com.simobr.bananabrain.core.domain.board.Tile
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.model.RunResult

/** States of the LOGIC state machine. PAUSED (23d) is the [RunState.paused] overlay on any of them. */
enum class Phase { MEMORIZE, RECALL, LEVEL_CLEAR, KIKI_DROPS, FAIL_REVEAL, GAME_OVER }

enum class FailCause { WRONG_TAP, TIME_UP }

enum class HapticKind { TICK, DOUBLE_TICK, HEAVY }

/** Where a new board's seed comes from. The app passes a time-based seed (chosen outside core/domain); tests pass fixed seeds. */
fun interface SeedSource {
    fun nextSeed(): Long
}

data class RunState(
    val mode: Mode,
    val phase: Phase,
    /** Numbers on the current board = the level. */
    val n: Int,
    val lives: Int,
    /** Highest N cleared in this run. */
    val score: Int,
    /** Best score in this mode before the run started (for the +1 new best). */
    val previousBest: Int,
    /** True when the ledger already holds beat_kiki_{mode}. */
    val kikiBeatenBefore: Boolean,
    /** N = kikiLine was cleared in this run for the first time ever in this mode (12 was shown). */
    val kikiBeatenThisRun: Boolean,
    val seed: Long,
    val board: List<Tile>,
    val peeled: Set<Int>,
    /** Next number to tap. */
    val expected: Int,
    val timerTotalMs: Long,
    val timerLeftMs: Long,
    /** Time spent in the current timed phase (Blitz flash, level clear, fail reveal). */
    val phaseElapsedMs: Long,
    val paused: Boolean,
    val stealSheetOpen: Boolean,
    /** > 0 while Steal his banana shows the unpeeled numbers; Kiki's timer waits for it. */
    val stealRevealLeftMs: Long,
    val stealUsedThisLevel: Boolean,
    val secondChanceUsed: Boolean,
    val failCause: FailCause?,
    val wrongTile: Int?,
    /** Unpaused play time, for RunResult.durationMs. */
    val durationMs: Long,
    /** Set once the run was saved or left; every later event is ignored. */
    val ended: Boolean,
) {
    val stealRevealing: Boolean get() = stealRevealLeftMs > 0

    /** New personal best in this mode (11b, +1 new_best): the run's score beats the best before it. */
    val isNewBest: Boolean get() = score > previousBest
}

/**
 * What a finished run writes (P07, one transaction): the RunResult and +1 new_best when
 * [newBest] (at most once per run). beat_kiki_{mode} is not here: it is written the moment 12
 * shows ([RunEffect.KikiDrops]), so a killed app can never lose it or show 12 twice.
 */
data class RunEnd(val result: RunResult, val newBest: Boolean)

data class RunStep(val state: RunState, val effects: List<RunEffect> = emptyList())

sealed interface RunEvent {
    data class TapTile(val number: Int) : RunEvent
    data class Tick(val deltaMs: Long) : RunEvent
    data object OpenSteal : RunEvent
    data object CloseSteal : RunEvent

    /** The player paid (2 peels or a rewarded ad that paid out). */
    data object UseSteal : RunEvent

    /** Paid with 3 peels or a rewarded ad that paid out. */
    data object SecondChance : RunEvent

    /** Screen 12 "Keep going" (or Back there). */
    data object KeepGoing : RunEvent
    data object Pause : RunEvent
    data object Resume : RunEvent

    /** Game over: Play again / Home / Back. [dateIso] = local date, chosen by the caller. */
    data class Finish(val dateIso: String) : RunEvent

    /** 23d "Leave" during a run. */
    data class Leave(val dateIso: String) : RunEvent
}

/** What the UI / data layer must do. Sounds are mapped from these in core/audio. */
sealed interface RunEffect {
    data class BoardDealt(val seed: Long) : RunEffect
    data class Peeled(val number: Int) : RunEffect
    data object TimerStarted : RunEffect
    data class Haptic(val kind: HapticKind) : RunEffect
    data class Splat(val number: Int) : RunEffect

    /** "Kiki ate it all!" */
    data object TimeUp : RunEffect
    data object LifeLost : RunEffect
    data class LevelCleared(val n: Int) : RunEffect
    data object StealRevealed : RunEffect

    /**
     * First clear of N = kikiLine in this mode: 12 shows, and +5 beat_kiki_{mode} is written now,
     * in its own transaction (not at run end).
     */
    data class KikiDrops(val mode: Mode) : RunEffect
    data object KikiLaughs : RunEffect
    data object GameOver : RunEffect

    /** The run is over (game over left, or 23d Leave): everything it writes, in one place. */
    data class RunEnded(val end: RunEnd) : RunEffect

    /** Counts as a game over for the interstitial counter, then runs the interstitial check. */
    data class InterstitialCheck(val mode: Mode) : RunEffect
}
