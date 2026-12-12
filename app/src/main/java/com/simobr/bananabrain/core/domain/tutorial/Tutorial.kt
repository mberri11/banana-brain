package com.simobr.bananabrain.core.domain.tutorial

import com.simobr.bananabrain.core.domain.board.Boards
import com.simobr.bananabrain.core.domain.board.Tile

/** 02a / 02b "How to play": the numbers of their captions. */
object TutorialRules {
    /** 02a "fixed board, N = 3". */
    const val N = 3

    /**
     * The fixed board: board(SplitMix64(SEED), 3), the studio RNG, so it is the same on every
     * device. Chosen so 1, 2 and 3 land on the slots 02a draws them in (11, 8 and 22: column 2
     * row 3, column 4 row 2, column 3 row 5); offsets and turns are the RNG's.
     */
    const val SEED = 111_099_335L

    /** 02b "Ring hint on the next tile only after 4 s of no input". */
    const val HINT_AFTER_MS = 4_000L

    /** 02b "After 3: coach "You've got it. Kiki starts at 4." for 1.2 s". */
    const val DONE_MS = 1_200L

    val board: List<Tile> get() = Boards.seeded(SEED, N)
}

/** The coach card's line. */
enum class Coach {
    /** 02a "Remember where 1, 2 and 3 are. Then tap 1." */
    TAP_ONE,

    /** 02b "Now 2, then 3." */
    NEXT,

    /** 02b wrong tap: "Not that one. Find {expected}." */
    NOT_THAT_ONE,

    /** 02b after 3: "You've got it. Kiki starts at {startN}." */
    GOT_IT,
}

/**
 * One tutorial board. No timer, no lives, no peels: nothing here is ever saved. [shakes] counts
 * wrong taps per tile (each one shakes it again); [idleMs] = time since the last tap (02b hint);
 * [doneMs] runs once 3 is peeled; [finished] after [TutorialRules.DONE_MS] of it.
 */
data class TutorialState(
    val board: List<Tile>,
    val peeled: Set<Int>,
    val expected: Int,
    val coach: Coach,
    val shakes: Map<Int, Int>,
    val idleMs: Long,
    val doneMs: Long?,
    val finished: Boolean,
) {
    /** The tile the ring points at in 02b: the next one, after 4 s without a tap. */
    val hint: Int?
        get() = if (peeled.isNotEmpty() && doneMs == null && idleMs >= TutorialRules.HINT_AFTER_MS) expected else null
}

sealed interface TutorialEvent {
    data class Tap(val number: Int) : TutorialEvent
    data class Tick(val deltaMs: Long) : TutorialEvent
}

sealed interface TutorialEffect {
    /** A correct tap: tick + sfx_peel. [k] = numbers peeled before this one (the sfx_peel rate). */
    data class Peeled(val number: Int, val k: Int) : TutorialEffect

    /** A wrong tap: the tile shakes, heavy + sfx_bonk. No life lost. */
    data class Wrong(val number: Int) : TutorialEffect

    /** 3 peeled and its 1.2 s are over: the tutorial is done. */
    data object Finished : TutorialEffect
}

data class TutorialStep(val state: TutorialState, val effects: List<TutorialEffect> = emptyList())

/** 02a: all three showing, tap 1. 02b: 1 peeled, the rest hidden, then 2 and 3. Pure. */
object Tutorial {
    /** 02a's board. */
    fun start(): TutorialState = TutorialState(
        board = TutorialRules.board,
        peeled = emptySet(),
        expected = 1,
        coach = Coach.TAP_ONE,
        shakes = emptyMap(),
        idleMs = 0L,
        doneMs = null,
        finished = false,
    )

    /** 02b's board: the same board right after 1 was tapped. */
    fun afterTapOne(): TutorialState = reduce(start(), TutorialEvent.Tap(1)).state

    fun reduce(s: TutorialState, event: TutorialEvent): TutorialStep = when (event) {
        is TutorialEvent.Tap -> tap(s, event.number)
        is TutorialEvent.Tick -> tick(s, event.deltaMs)
    }

    private fun tap(s: TutorialState, n: Int): TutorialStep {
        if (s.doneMs != null || s.board.none { it.number == n } || n in s.peeled) return TutorialStep(s)
        if (s.peeled.isEmpty()) { // 02a: only 1 does anything (no timer, nothing to lose)
            if (n != 1) return TutorialStep(s)
            return TutorialStep(
                s.copy(peeled = setOf(1), expected = 2, coach = Coach.NEXT, idleMs = 0L),
                listOf(TutorialEffect.Peeled(1, k = 0)),
            )
        }
        if (n != s.expected) {
            return TutorialStep(
                s.copy(coach = Coach.NOT_THAT_ONE, shakes = s.shakes + (n to (s.shakes[n] ?: 0) + 1), idleMs = 0L),
                listOf(TutorialEffect.Wrong(n)),
            )
        }
        val peeled = s.peeled + n
        val effects = listOf(TutorialEffect.Peeled(n, k = s.peeled.size))
        return if (peeled.size == s.board.size) {
            TutorialStep(s.copy(peeled = peeled, coach = Coach.GOT_IT, idleMs = 0L, doneMs = 0L), effects)
        } else {
            TutorialStep(s.copy(peeled = peeled, expected = n + 1, coach = Coach.NEXT, idleMs = 0L), effects)
        }
    }

    private fun tick(s: TutorialState, deltaMs: Long): TutorialStep {
        if (s.finished || deltaMs <= 0L) return TutorialStep(s)
        val done = s.doneMs ?: return TutorialStep(s.copy(idleMs = s.idleMs + deltaMs))
        val elapsed = done + deltaMs
        return if (elapsed >= TutorialRules.DONE_MS) {
            TutorialStep(s.copy(doneMs = elapsed, finished = true), listOf(TutorialEffect.Finished))
        } else {
            TutorialStep(s.copy(doneMs = elapsed))
        }
    }
}
