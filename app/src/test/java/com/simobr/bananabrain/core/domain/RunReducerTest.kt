package com.simobr.bananabrain.core.domain

import com.simobr.bananabrain.core.domain.board.Boards
import com.simobr.bananabrain.core.domain.board.Grid
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.model.RunResult
import com.simobr.bananabrain.core.domain.run.FailCause
import com.simobr.bananabrain.core.domain.run.HapticKind
import com.simobr.bananabrain.core.domain.run.Phase
import com.simobr.bananabrain.core.domain.run.RunEffect
import com.simobr.bananabrain.core.domain.run.RunEvent
import com.simobr.bananabrain.core.domain.run.RunEvent.Tick
import com.simobr.bananabrain.core.domain.run.RunEvent.TapTile
import com.simobr.bananabrain.core.domain.run.RunEnd
import com.simobr.bananabrain.core.domain.run.RunReducer
import com.simobr.bananabrain.core.domain.run.RunState
import com.simobr.bananabrain.core.domain.run.RunStep
import com.simobr.bananabrain.core.domain.run.SeedSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every row of the LOGIC state-machine table, plus Blitz, Reverse, the N cap, Kiki and second chance. */
class RunReducerTest {

    private var nextSeed = 1_000L
    private val reducer = RunReducer(Logic.run, SeedSource { nextSeed++ })
    private val tick = RunEffect.Haptic(HapticKind.TICK)
    private val doubleTick = RunEffect.Haptic(HapticKind.DOUBLE_TICK)
    private val heavy = RunEffect.Haptic(HapticKind.HEAVY)

    // ---- START --------------------------------------------------------------------------------

    @Test
    fun start_isMemorizeAtN4With3Lives() {
        val step = start()
        val s = step.state
        assertEquals(Phase.MEMORIZE, s.phase)
        assertEquals(4, s.n)
        assertEquals(3, s.lives)
        assertEquals(0, s.score)
        assertEquals(listOf(RunEffect.BoardDealt(1_000L)), step.effects)
        assertEquals(Boards.seeded(1_000L, 4), s.board)
    }

    @Test(expected = IllegalArgumentException::class)
    fun start_rejectsDaily() {
        start(Mode.DAILY)
    }

    // ---- MEMORIZE ---------------------------------------------------------------------------

    @Test
    fun memorize_tapTile1_goesToRecall_tilePeelsRestHideTimerStartsTick() {
        val step = reducer.reduce(start().state, TapTile(1))
        val s = step.state
        assertEquals(Phase.RECALL, s.phase)
        assertEquals(setOf(1), s.peeled)
        assertEquals(2, s.expected)
        assertEquals(6_800L, s.timerTotalMs)
        assertEquals(6_800L, s.timerLeftMs)
        assertEquals(listOf(RunEffect.Peeled(1), RunEffect.TimerStarted, tick), step.effects)
    }

    @Test
    fun memorize_tapOtherTile_doesNothing() {
        val s = start().state
        for (k in 2..4) assertEquals(RunStep(s), reducer.reduce(s, TapTile(k)))
    }

    @Test
    fun memorize_hasNoTimeLimit() {
        val s = start().state
        val after = reducer.reduce(s, Tick(10 * 60_000L)).state
        assertEquals(Phase.MEMORIZE, after.phase)
        assertEquals(s.timerLeftMs, after.timerLeftMs)
    }

    @Test
    fun memorize_tapNumberNotOnBoard_doesNothing() {
        val s = start().state
        assertEquals(RunStep(s), reducer.reduce(s, TapTile(5)))
    }

    // ---- MEMORIZE (Blitz) -------------------------------------------------------------------

    @Test
    fun blitz_hidesAutomaticallyAt600ms_notBefore() {
        val s = start(Mode.BLITZ).state
        val at599 = reducer.reduce(s, Tick(599)).state
        assertEquals(Phase.MEMORIZE, at599.phase)
        val step = reducer.reduce(at599, Tick(1))
        assertEquals(Phase.RECALL, step.state.phase)
        assertEquals(emptySet<Int>(), step.state.peeled) // all hide, 1 included
        assertEquals(1, step.state.expected)
        assertEquals(6_800L, step.state.timerLeftMs)
        assertEquals(listOf(RunEffect.TimerStarted, tick), step.effects)
    }

    @Test
    fun blitz_hasNoTapOneToStart() {
        val s = start(Mode.BLITZ).state
        assertEquals(RunStep(s), reducer.reduce(s, TapTile(1)))
    }

    @Test
    fun blitz_timeLeftOverAfterTheFlashRunsTheTimer() {
        val s = reducer.reduce(start(Mode.BLITZ).state, Tick(700)).state
        assertEquals(Phase.RECALL, s.phase)
        assertEquals(6_700L, s.timerLeftMs)
    }

    @Test
    fun blitz_recallStartsAt1() {
        var s = reducer.reduce(start(Mode.BLITZ).state, Tick(600)).state
        s = reducer.reduce(s, TapTile(1)).state
        assertEquals(setOf(1), s.peeled)
        assertEquals(2, s.expected)
    }

    // ---- Reverse ----------------------------------------------------------------------------

    @Test
    fun reverse_tapTileN_startsRecall_tile1DoesNothing() {
        val s = start(Mode.REVERSE).state
        assertEquals(4, s.expected)
        assertEquals(RunStep(s), reducer.reduce(s, TapTile(1)))
        val step = reducer.reduce(s, TapTile(4))
        assertEquals(Phase.RECALL, step.state.phase)
        assertEquals(setOf(4), step.state.peeled)
        assertEquals(3, step.state.expected)
        assertEquals(listOf(RunEffect.Peeled(4), RunEffect.TimerStarted, tick), step.effects)
    }

    @Test
    fun reverse_orderIsNDownTo1() {
        var s = reducer.reduce(start(Mode.REVERSE).state, TapTile(4)).state
        for (k in 3 downTo 2) {
            s = reducer.reduce(s, TapTile(k)).state
            assertEquals(k - 1, s.expected)
        }
        s = reducer.reduce(s, TapTile(1)).state
        assertEquals(Phase.LEVEL_CLEAR, s.phase)
        assertEquals(4, s.score)
    }

    @Test
    fun reverse_tappingInAscendingOrderIsWrong() {
        val s = reducer.reduce(start(Mode.REVERSE).state, TapTile(4)).state
        val failed = reducer.reduce(s, TapTile(1)).state
        assertEquals(Phase.FAIL_REVEAL, failed.phase)
        assertEquals(1, failed.wrongTile)
    }

    @Test
    fun reverse_newBoardExpectsN() {
        val cleared = reducer.clear(start(Mode.REVERSE).state)
        assertEquals(5, cleared.n)
        assertEquals(5, cleared.expected)
    }

    // ---- RECALL -----------------------------------------------------------------------------

    @Test
    fun recall_tapExpected_peelsAndTicks_nextIsPlusOne() {
        val step = reducer.reduce(recall(), TapTile(2))
        assertEquals(Phase.RECALL, step.state.phase)
        assertEquals(setOf(1, 2), step.state.peeled)
        assertEquals(3, step.state.expected)
        assertEquals(listOf(RunEffect.Peeled(2), tick), step.effects)
    }

    @Test
    fun recall_tapLastExpected_goesToLevelClear() {
        var s = recall()
        s = reducer.reduce(s, TapTile(2)).state
        s = reducer.reduce(s, TapTile(3)).state
        val step = reducer.reduce(s, TapTile(4))
        assertEquals(Phase.LEVEL_CLEAR, step.state.phase)
        assertEquals(4, step.state.score)
        assertEquals(listOf(RunEffect.Peeled(4), tick, RunEffect.LevelCleared(4)), step.effects)
    }

    @Test
    fun recall_tapWrongHiddenTile_failReveal_splatHeavyLifeLost() {
        val step = reducer.reduce(recall(), TapTile(3))
        val s = step.state
        assertEquals(Phase.FAIL_REVEAL, s.phase)
        assertEquals(2, s.lives)
        assertEquals(FailCause.WRONG_TAP, s.failCause)
        assertEquals(3, s.wrongTile)
        assertEquals(listOf(RunEffect.Splat(3), heavy, RunEffect.LifeLost), step.effects)
    }

    @Test
    fun recall_tapAlreadyPeeledTile_doesNothing() {
        val s = recall()
        assertEquals(RunStep(s), reducer.reduce(s, TapTile(1)))
    }

    @Test
    fun recall_timerZero_failReveal_heavyKikiAteItAll_oneMsBeforeIsStillRecall() {
        val s = reducer.reduce(recall(), Tick(6_799)).state
        assertEquals(Phase.RECALL, s.phase)
        assertEquals(1L, s.timerLeftMs)
        val step = reducer.reduce(s, Tick(1))
        assertEquals(Phase.FAIL_REVEAL, step.state.phase)
        assertEquals(FailCause.TIME_UP, step.state.failCause)
        assertNull(step.state.wrongTile)
        assertEquals(2, step.state.lives)
        assertEquals(listOf(RunEffect.TimeUp, heavy, RunEffect.LifeLost), step.effects)
    }

    @Test
    fun recall_timerIs2sPlus1_2sTimesN() {
        for (n in 4..15) {
            val s = reducer.reduce(start(startN = n).state, TapTile(1)).state
            assertEquals(2_000L + 1_200L * n, s.timerTotalMs)
        }
    }

    @Test
    fun recall_last3Seconds_tickEachSecond() {
        var s = recall()
        var step = reducer.reduce(s, Tick(6_800 - 3_001))
        assertEquals(emptyList<RunEffect>(), step.effects) // 3.001 s left
        step = reducer.reduce(step.state, Tick(1))
        assertEquals(listOf(tick), step.effects) // 3 s
        step = reducer.reduce(step.state, Tick(999))
        assertEquals(emptyList<RunEffect>(), step.effects) // 2.001 s
        step = reducer.reduce(step.state, Tick(1))
        assertEquals(listOf(tick), step.effects) // 2 s
        step = reducer.reduce(step.state, Tick(1_000))
        assertEquals(listOf(tick), step.effects) // 1 s
        s = step.state
        assertEquals(1_000L, s.timerLeftMs)
    }

    // ---- RECALL · Steal his banana ----------------------------------------------------------

    @Test
    fun steal_sheetPausesTheTimer_andBlocksTaps() {
        val open = reducer.reduce(recall(), RunEvent.OpenSteal).state
        assertTrue(open.stealSheetOpen)
        val later = reducer.reduce(open, Tick(5_000)).state
        assertEquals(open.timerLeftMs, later.timerLeftMs)
        assertEquals(RunStep(later), reducer.reduce(later, TapTile(2)))
    }

    @Test
    fun steal_use_reveals800ms_doubleTick_timerResumesAfterReveal() {
        var s = reducer.reduce(recall(), RunEvent.OpenSteal).state
        val step = reducer.reduce(s, RunEvent.UseSteal)
        s = step.state
        assertEquals(listOf(RunEffect.StealRevealed, doubleTick), step.effects)
        assertFalse(s.stealSheetOpen)
        assertTrue(s.stealUsedThisLevel)
        assertEquals(800L, s.stealRevealLeftMs)
        assertEquals(Phase.RECALL, s.phase)
        s = reducer.reduce(s, Tick(799)).state
        assertTrue(s.stealRevealing)
        assertEquals(6_800L, s.timerLeftMs)
        s = reducer.reduce(s, Tick(101)).state
        assertFalse(s.stealRevealing)
        assertEquals(6_700L, s.timerLeftMs)
    }

    @Test
    fun steal_closeWithoutUsing_resumesTimer_notConsumed() {
        var s = reducer.reduce(recall(), RunEvent.OpenSteal).state
        s = reducer.reduce(s, RunEvent.CloseSteal).state
        assertFalse(s.stealSheetOpen)
        assertFalse(s.stealUsedThisLevel)
        assertEquals(6_700L, reducer.reduce(s, Tick(100)).state.timerLeftMs)
        assertTrue(reducer.reduce(s, RunEvent.OpenSteal).state.stealSheetOpen)
    }

    @Test
    fun steal_oncePerLevel_sameNReplayKeepsItUsed_nextLevelResetsIt() {
        var s = reducer.reduce(reducer.reduce(recall(), RunEvent.OpenSteal).state, RunEvent.UseSteal).state
        s = reducer.reduce(s, Tick(800)).state
        assertEquals(RunStep(s), reducer.reduce(s, RunEvent.OpenSteal))
        // fail → same N, new layout: still the same level
        s = reducer.reduce(reducer.reduce(s, TapTile(4)).state, Tick(1_200)).state
        assertEquals(4, s.n)
        assertTrue(s.stealUsedThisLevel)
        // clear → N + 1: resets
        s = reducer.clear(s)
        assertEquals(5, s.n)
        assertFalse(s.stealUsedThisLevel)
    }

    @Test
    fun steal_onlyInRecall() {
        val memorize = start().state
        assertEquals(RunStep(memorize), reducer.reduce(memorize, RunEvent.OpenSteal))
    }

    @Test
    fun steal_neverInDaily() {
        val s = recall().copy(mode = Mode.DAILY)
        assertEquals(RunStep(s), reducer.reduce(s, RunEvent.OpenSteal))
    }

    // ---- LEVEL_CLEAR ------------------------------------------------------------------------

    @Test
    fun levelClear_after600ms_memorizeNPlus1_doubleTick_newLayout() {
        val s = levelClear()
        val at599 = reducer.reduce(s, Tick(599)).state
        assertEquals(Phase.LEVEL_CLEAR, at599.phase)
        val step = reducer.reduce(at599, Tick(1))
        assertEquals(Phase.MEMORIZE, step.state.phase)
        assertEquals(5, step.state.n)
        assertEquals(5, step.state.board.size)
        assertNotEquals(s.seed, step.state.seed)
        assertEquals(listOf(doubleTick, RunEffect.BoardDealt(step.state.seed)), step.effects)
    }

    @Test
    fun levelClear_inputLocked_timerFrozen() {
        val s = levelClear()
        assertEquals(RunStep(s), reducer.reduce(s, TapTile(1)))
        assertEquals(RunStep(s), reducer.reduce(s, RunEvent.OpenSteal))
        assertEquals(s.timerLeftMs, reducer.reduce(s, Tick(300)).state.timerLeftMs)
    }

    @Test
    fun levelClear_N9FirstTimeInMode_kikiDrops_plus5_thenKeepGoingToN10() {
        val nine = reducer.clearBoardOnly(start(startN = 9).state)
        val step = reducer.reduce(nine, Tick(600))
        assertEquals(Phase.KIKI_DROPS, step.state.phase)
        assertEquals(9, step.state.score)
        assertEquals(listOf(RunEffect.KikiDrops(Mode.ENDLESS), heavy), step.effects)
        // the run is paused on screen 12: time and taps do nothing
        assertEquals(step.state.durationMs, reducer.reduce(step.state, Tick(5_000)).state.durationMs)
        assertEquals(Phase.KIKI_DROPS, reducer.reduce(step.state, TapTile(1)).state.phase)
        val going = reducer.reduce(step.state, RunEvent.KeepGoing).state
        assertEquals(Phase.MEMORIZE, going.phase)
        assertEquals(10, going.n)
    }

    @Test
    fun kikiDrops_theRunEndCarriesTheFirstWin_leaveAsWellAsGameOver() {
        val nine = reducer.clearBoardOnly(start(startN = 9).state)
        val twelve = reducer.reduce(nine, Tick(600)).state
        assertTrue(twelve.kikiBeatenThisRun)
        val ten = reducer.reduce(twelve, RunEvent.KeepGoing).state
        val left = reducer.reduce(reducer.reduce(ten, RunEvent.Pause).state, RunEvent.Leave("2026-12-10"))
        assertTrue(left.effects.filterIsInstance<RunEffect.RunEnded>().single().end.firstKikiWin)
        val over = reducer.reduce(gameOverFrom(ten), RunEvent.Finish("2026-12-10"))
        val end = over.effects.filterIsInstance<RunEffect.RunEnded>().single().end
        assertTrue(end.firstKikiWin)
        assertEquals(9, end.result.score)
    }

    @Test
    fun noKikiWin_inTheRunEnd_whenBeatenBefore() {
        val nine = reducer.clearBoardOnly(start(startN = 9, kikiBeatenBefore = true).state)
        val ten = reducer.reduce(nine, Tick(600)).state
        val end = reducer.reduce(gameOverFrom(ten), RunEvent.Finish("2026-12-10")).effects
            .filterIsInstance<RunEffect.RunEnded>().single().end
        assertFalse(end.firstKikiWin)
    }

    @Test
    fun kikiDrops_perMode() {
        for (mode in listOf(Mode.ENDLESS, Mode.BLITZ, Mode.REVERSE)) {
            val nine = reducer.clearBoardOnly(start(mode, startN = 9).state)
            val step = reducer.reduce(nine, Tick(600))
            assertEquals(mode.name, listOf(RunEffect.KikiDrops(mode), heavy), step.effects)
        }
    }

    @Test
    fun kikiDrops_notWhenAlreadyBeatenInThisMode() {
        val nine = reducer.clearBoardOnly(start(startN = 9, kikiBeatenBefore = true).state)
        val step = reducer.reduce(nine, Tick(600))
        assertEquals(Phase.MEMORIZE, step.state.phase)
        assertEquals(10, step.state.n)
        assertFalse(step.effects.any { it is RunEffect.KikiDrops })
    }

    @Test
    fun kikiDrops_onlyAtN9() {
        for (n in listOf(8, 10)) {
            val step = reducer.reduce(reducer.clearBoardOnly(start(startN = n).state), Tick(600))
            assertEquals(Phase.MEMORIZE, step.state.phase)
            assertFalse(step.effects.any { it is RunEffect.KikiDrops })
        }
    }

    @Test
    fun cap_clearing35Replays35() {
        val s = start(startN = 35).state
        assertEquals((0 until Grid.SLOTS).toSet(), s.board.map { it.slot }.toSet())
        val after = reducer.clear(s)
        assertEquals(Phase.MEMORIZE, after.phase)
        assertEquals(35, after.n)
        assertEquals(35, after.score)
        assertEquals(35, after.board.size)
        assertNotEquals(s.seed, after.seed)
    }

    @Test
    fun cap_34Goes35() {
        assertEquals(35, reducer.clear(start(startN = 34).state).n)
    }

    // ---- FAIL_REVEAL ------------------------------------------------------------------------

    @Test
    fun failReveal_after1200ms_livesLeft_sameNNewLayout_kikiLaughs() {
        val s = reducer.reduce(recall(), TapTile(3)).state
        val at1199 = reducer.reduce(s, Tick(1_199)).state
        assertEquals(Phase.FAIL_REVEAL, at1199.phase)
        val step = reducer.reduce(at1199, Tick(1))
        assertEquals(Phase.MEMORIZE, step.state.phase)
        assertEquals(4, step.state.n)
        assertEquals(2, step.state.lives)
        assertNotEquals(s.seed, step.state.seed)
        assertEquals(emptySet<Int>(), step.state.peeled)
        assertNull(step.state.failCause)
        assertEquals(listOf(RunEffect.KikiLaughs, RunEffect.BoardDealt(step.state.seed)), step.effects)
    }

    @Test
    fun failReveal_inputLocked() {
        val s = reducer.reduce(recall(), TapTile(3)).state
        assertEquals(RunStep(s), reducer.reduce(s, TapTile(2)))
    }

    @Test
    fun failReveal_livesZero_gameOver_heavy() {
        val s = lastLifeReveal()
        assertEquals(0, s.lives)
        assertEquals(Phase.FAIL_REVEAL, reducer.reduce(s, Tick(1_199)).state.phase)
        val step = reducer.reduce(s, Tick(1_200))
        assertEquals(Phase.GAME_OVER, step.state.phase)
        assertEquals(listOf(heavy, RunEffect.GameOver), step.effects)
    }

    // ---- GAME_OVER --------------------------------------------------------------------------

    @Test
    fun gameOver_secondChance_memorizeSameN_oneLife_newLayout() {
        val over = gameOver()
        val step = reducer.reduce(over, RunEvent.SecondChance)
        assertEquals(Phase.MEMORIZE, step.state.phase)
        assertEquals(over.n, step.state.n)
        assertEquals(1, step.state.lives)
        assertTrue(step.state.secondChanceUsed)
        assertNotEquals(over.seed, step.state.seed)
        assertEquals(listOf(RunEffect.BoardDealt(step.state.seed)), step.effects)
    }

    @Test
    fun gameOver_secondChance_oncePerRun() {
        var s = reducer.reduce(gameOver(), RunEvent.SecondChance).state
        s = reducer.fail(s)
        assertEquals(Phase.GAME_OVER, s.phase)
        assertEquals(RunStep(s), reducer.reduce(s, RunEvent.SecondChance))
    }

    @Test
    fun gameOver_secondChance_neverInDaily() {
        val s = gameOver().copy(mode = Mode.DAILY)
        assertEquals(RunStep(s), reducer.reduce(s, RunEvent.SecondChance))
    }

    @Test
    fun secondChance_onlyOnGameOver() {
        val s = recall()
        assertEquals(RunStep(s), reducer.reduce(s, RunEvent.SecondChance))
    }

    @Test
    fun gameOver_finish_savesRunResult_newBest_interstitialCheck() {
        var s = reducer.clear(start(previousBest = 3).state) // score 4
        s = gameOverFrom(s)
        val step = reducer.reduce(s, RunEvent.Finish("2026-12-09"))
        assertEquals(
            listOf(
                RunEffect.RunEnded(RunEnd(RunResult(Mode.ENDLESS, 4, s.durationMs, 0, "2026-12-09"), newBest = true, firstKikiWin = false)),
                RunEffect.InterstitialCheck(Mode.ENDLESS),
            ),
            step.effects,
        )
        assertTrue(step.state.ended)
        assertEquals(RunStep(step.state), reducer.reduce(step.state, RunEvent.Finish("2026-12-09")))
    }

    @Test
    fun gameOver_finish_noNewBestWhenScoreIsNotAbovePreviousBest() {
        val s = gameOverFrom(reducer.clear(start(previousBest = 4).state))
        val effects = reducer.reduce(s, RunEvent.Finish("2026-12-09")).effects
        val end = effects.filterIsInstance<RunEffect.RunEnded>().single().end
        assertFalse(end.newBest)
        assertEquals(4, end.result.score)
    }

    @Test
    fun finish_onlyOnGameOver() {
        val s = recall()
        assertEquals(RunStep(s), reducer.reduce(s, RunEvent.Finish("2026-12-09")))
    }

    // ---- any in-run: PAUSED -----------------------------------------------------------------

    @Test
    fun pause_inEveryInRunPhase_stopsTimeAndInput_resumeContinues() {
        val states = listOf(start().state, recall(), levelClear(), reducer.reduce(recall(), TapTile(3)).state)
        for (s in states) {
            val paused = reducer.reduce(s, RunEvent.Pause).state
            assertTrue(s.phase.name, paused.paused)
            assertEquals(s.phase.name, RunStep(paused), reducer.reduce(paused, Tick(10_000)))
            assertEquals(s.phase.name, RunStep(paused), reducer.reduce(paused, TapTile(2)))
            assertEquals(s.phase.name, RunStep(paused), reducer.reduce(paused, RunEvent.OpenSteal))
            val resumed = reducer.reduce(paused, RunEvent.Resume).state
            assertEquals(s, resumed)
        }
    }

    @Test
    fun pause_notOnGameOver() {
        val s = gameOver()
        assertEquals(RunStep(s), reducer.reduce(s, RunEvent.Pause))
    }

    @Test
    fun leave_midRun_savesRunCountsAsGameOver() {
        var s = reducer.clear(start().state)
        s = reducer.reduce(s, RunEvent.Pause).state
        val step = reducer.reduce(s, RunEvent.Leave("2026-12-09"))
        assertEquals(
            listOf(
                RunEffect.RunEnded(RunEnd(RunResult(Mode.ENDLESS, 4, s.durationMs, 3, "2026-12-09"), newBest = true, firstKikiWin = false)),
                RunEffect.InterstitialCheck(Mode.ENDLESS),
            ),
            step.effects,
        )
        assertTrue(step.state.ended)
    }

    @Test
    fun leave_freshRunFirstMemorize_nothingToLose_savesNothing() {
        val s = start().state
        assertTrue(reducer.nothingToLose(s))
        val step = reducer.reduce(s, RunEvent.Leave("2026-12-09"))
        assertEquals(emptyList<RunEffect>(), step.effects)
        assertTrue(step.state.ended)
        assertFalse(reducer.nothingToLose(recall()))
        assertFalse(reducer.nothingToLose(reducer.fail(start().state)))
    }

    // ---- bookkeeping ------------------------------------------------------------------------

    @Test
    fun duration_countsUnpausedPlay_notGameOver() {
        var s = start().state
        s = reducer.reduce(s, Tick(1_000)).state
        s = reducer.reduce(reducer.reduce(s, RunEvent.Pause).state, Tick(5_000)).state
        s = reducer.reduce(reducer.reduce(s, RunEvent.Resume).state, Tick(500)).state
        assertEquals(1_500L, s.durationMs)
        val over = gameOver()
        assertEquals(over.durationMs, reducer.reduce(over, Tick(9_000)).state.durationMs)
    }

    @Test
    fun boards_comeFromTheSeedSource() {
        val step = start()
        assertEquals(Boards.seeded(step.state.seed, 4), step.state.board)
        val next = reducer.reduce(levelClear(), Tick(600)).state
        assertEquals(Boards.seeded(next.seed, 5), next.board)
    }

    // ---- helpers ----------------------------------------------------------------------------

    private fun start(
        mode: Mode = Mode.ENDLESS,
        startN: Int = 4,
        previousBest: Int = 0,
        kikiBeatenBefore: Boolean = false,
    ): RunStep = reducer.start(mode, previousBest, kikiBeatenBefore, startN)

    /** Endless N = 4, tile 1 peeled. */
    private fun recall(): RunState = reducer.reduce(start().state, TapTile(1)).state

    private fun levelClear(): RunState = reducer.clearBoardOnly(start().state)

    private fun lastLifeReveal(): RunState {
        var s = start().state
        repeat(2) { s = reducer.fail(s) }
        s = reducer.reduce(s, TapTile(1)).state
        return reducer.reduce(s, TapTile(3)).state
    }

    private fun gameOver(): RunState = gameOverFrom(start().state)

    private fun gameOverFrom(start: RunState): RunState {
        var s = start
        while (s.phase != Phase.GAME_OVER) s = reducer.fail(s)
        return s
    }
}

/** Plays a board to LEVEL_CLEAR (Blitz: waits out the flash; Reverse: N down to 1). */
internal fun RunReducer.clearBoardOnly(start: RunState): RunState {
    var s = start
    if (s.mode == Mode.BLITZ) s = reduce(s, Tick(600)).state
    val order = if (s.mode == Mode.REVERSE) (s.n downTo 1) else (1..s.n)
    for (k in order) s = reduce(s, TapTile(k)).state
    check(s.phase == Phase.LEVEL_CLEAR) { "board not cleared: ${s.phase}" }
    return s
}

/** Clears a board and waits out the 0.6 s level clear. */
internal fun RunReducer.clear(start: RunState): RunState = reduce(clearBoardOnly(start), Tick(600)).state

/** Starts recall if needed, taps one wrong tile, waits out the 1.2 s reveal. */
internal fun RunReducer.fail(start: RunState): RunState {
    var s = start
    if (s.phase == Phase.MEMORIZE) {
        s = when (s.mode) {
            Mode.BLITZ -> reduce(s, Tick(600)).state
            Mode.REVERSE -> reduce(s, TapTile(s.n)).state
            else -> reduce(s, TapTile(1)).state
        }
    }
    val wrong = (1..s.n).first { it != s.expected && it !in s.peeled }
    s = reduce(s, TapTile(wrong)).state
    check(s.phase == Phase.FAIL_REVEAL)
    return reduce(s, Tick(1_200)).state
}
