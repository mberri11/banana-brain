package com.simobr.bananabrain.core.domain

import com.simobr.bananabrain.core.domain.board.Boards
import com.simobr.bananabrain.core.domain.daily.DailyBoard
import com.simobr.bananabrain.core.domain.daily.DailyRules
import com.simobr.bananabrain.core.domain.daily.WeekDot
import com.simobr.bananabrain.core.domain.model.DailyState
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.run.Phase
import com.simobr.bananabrain.core.domain.run.RunEffect
import com.simobr.bananabrain.core.domain.run.RunEvent
import com.simobr.bananabrain.core.domain.run.RunEvent.TapTile
import com.simobr.bananabrain.core.domain.run.RunEvent.Tick
import com.simobr.bananabrain.core.domain.run.RunReducer
import com.simobr.bananabrain.core.domain.run.RunState
import com.simobr.bananabrain.core.domain.run.SeedSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/** LOGIC "Daily Bunch": 5 boards N = 5…9 seeded by the local date, 1 life each, a miss moves on. */
class DailyTest {

    private val reducer = RunReducer(Logic.run, SeedSource { error("the Daily never asks for a random seed") })
    private val day = "2026-12-03"
    private val sizes = Logic.run.dailyBoards

    private fun start(kikiBeaten: Boolean = false) = reducer.startDaily(day, kikiBeaten)

    private fun effectsOf(s: RunState, vararg events: RunEvent): Pair<RunState, List<RunEffect>> {
        var state = s
        val effects = mutableListOf<RunEffect>()
        for (e in events) {
            val step = reducer.reduce(state, e)
            state = step.state
            effects += step.effects
        }
        return state to effects
    }

    private fun clearAndWait(s: RunState): Pair<RunState, List<RunEffect>> =
        effectsOf(s, *(1..s.n).map { TapTile(it) }.toTypedArray(), Tick(Logic.run.levelClearMs))

    private fun missAndWait(s: RunState): Pair<RunState, List<RunEffect>> =
        effectsOf(s, TapTile(1), TapTile(s.n), Tick(Logic.run.failRevealMs))

    // ---- reducer ----------------------------------------------------------------------------

    @Test
    fun start_isBoard1_N5_oneLife_theDatesBoards() {
        val step = start()
        val s = step.state
        assertEquals(listOf(5, 6, 7, 8, 9), sizes)
        assertEquals(Phase.MEMORIZE, s.phase)
        assertEquals(5, s.n)
        assertEquals(1, s.lives)
        assertEquals(Boards.daily(day, sizes)[0], s.board)
        assertEquals(day, s.daily!!.dateIso)
        assertFalse(reducer.nothingToLose(s))
    }

    @Test
    fun sameDate_sameBoards_otherDate_otherBoards() {
        assertEquals(start().state.board, reducer.startDaily(day, false).state.board)
        assertNotEquals(start().state.board, reducer.startDaily("2026-12-04", false).state.board)
    }

    @Test
    fun aMiss_isMarkedMissed_andTheNextBoardStarts_withOneLife_noGameOver() {
        val (s, effects) = missAndWait(start().state)
        assertEquals(Phase.MEMORIZE, s.phase)
        assertEquals(6, s.n)
        assertEquals(1, s.lives)
        assertEquals(Boards.daily(day, sizes)[1], s.board)
        assertFalse(effects.any { it is RunEffect.GameOver || it is RunEffect.RunEnded })
        val played = effects.filterIsInstance<RunEffect.DailyBoardPlayed>().single()
        assertEquals(day, played.dateIso)
        assertEquals(DailyBoard(index = 0, n = 5, cleared = false, ms = 0L), played.board)
    }

    @Test
    fun aClear_savesTheBoardWithItsRecallTime() {
        var s = reducer.reduce(start().state, TapTile(1)).state
        s = reducer.reduce(s, Tick(1_500)).state
        val (after, effects) = effectsOf(s, *(2..5).map { TapTile(it) }.toTypedArray())
        assertEquals(Phase.LEVEL_CLEAR, after.phase)
        assertEquals(DailyBoard(0, 5, cleared = true, ms = 1_500L), effects.filterIsInstance<RunEffect.DailyBoardPlayed>().single().board)
    }

    @Test
    fun timeUp_isAMiss_withTheWholeTimer() {
        var s = reducer.reduce(start().state, TapTile(1)).state
        val total = s.timerTotalMs
        val (after, effects) = effectsOf(s, Tick(total))
        assertEquals(DailyBoard(0, 5, cleared = false, ms = total), effects.filterIsInstance<RunEffect.DailyBoardPlayed>().single().board)
        s = reducer.reduce(after, Tick(Logic.run.failRevealMs)).state
        assertEquals(6, s.n)
    }

    @Test
    fun fiveBoards_then12OnBoard5_keepGoingEndsTheBunch() {
        var s = start().state
        val all = mutableListOf<RunEffect>()
        repeat(4) { clearAndWait(s).let { (n, e) -> s = n; all += e } }
        assertEquals(9, s.n)
        val (twelve, e5) = effectsOf(s, *(1..9).map { TapTile(it) }.toTypedArray(), Tick(Logic.run.levelClearMs))
        all += e5
        assertEquals(Phase.KIKI_DROPS, twelve.phase)
        assertTrue(e5.contains(RunEffect.KikiDrops(Mode.DAILY)))
        val (done, e6) = effectsOf(twelve, RunEvent.KeepGoing)
        assertEquals(Phase.BUNCH_DONE, done.phase)
        assertEquals(listOf(RunEffect.BunchDone(day)), e6)
        assertEquals(5, all.filterIsInstance<RunEffect.DailyBoardPlayed>().size)
        // No RunResult for the Daily.
        assertFalse((all + e6).any { it is RunEffect.RunEnded || it is RunEffect.InterstitialCheck })
    }

    @Test
    fun kikiBeatenBefore_board5Clear_goesStraightToBunchDone() {
        var s = start(kikiBeaten = true).state
        repeat(4) { s = clearAndWait(s).first }
        val (done, effects) = clearAndWait(s)
        assertEquals(Phase.BUNCH_DONE, done.phase)
        assertTrue(effects.contains(RunEffect.BunchDone(day)))
        assertFalse(effects.any { it is RunEffect.KikiDrops })
    }

    @Test
    fun lastBoardMissed_endsTheBunch_noKiki() {
        var s = start().state
        repeat(4) { s = missAndWait(s).first }
        val (done, effects) = missAndWait(s)
        assertEquals(Phase.BUNCH_DONE, done.phase)
        assertTrue(effects.contains(RunEffect.BunchDone(day)))
    }

    @Test
    fun leave_endsTheBunch_noResultRow_noInterstitial() {
        val s = reducer.reduce(start().state, TapTile(1)).state
        val (left, effects) = effectsOf(s, RunEvent.Pause, RunEvent.Leave("2026-12-04"))
        assertTrue(left.ended)
        assertFalse(effects.any { it is RunEffect.RunEnded || it is RunEffect.InterstitialCheck })
        assertTrue(effects.contains(RunEffect.DailyLeft(day)))
    }

    @Test
    fun noStealNoSecondChance() {
        val s = reducer.reduce(start().state, TapTile(1)).state
        assertEquals(s, reducer.reduce(s, RunEvent.OpenSteal).state)
        val (after, effects) = missAndWait(start().state)
        assertFalse(effects.contains(RunEffect.GameOver))
        assertEquals(Phase.MEMORIZE, after.phase)
        assertEquals(after, reducer.reduce(after, RunEvent.SecondChance).state)
    }

    // ---- rules on saved data ----------------------------------------------------------------

    private fun completed(vararg days: String) = days.map { DailyState(it, 3, 1_000L, completed = true) }

    @Test
    fun state_completedOnlyWhenAllFivePlayed_missesCount() {
        val four = (0 until 4).map { DailyBoard(it, sizes[it], cleared = false, ms = 100L) }
        assertFalse(DailyRules.state(day, four, 5).completed)
        val five = four + DailyBoard(4, 9, cleared = true, ms = 200L)
        val s = DailyRules.state(day, five, 5)
        assertTrue(s.completed)
        assertEquals(1, s.boardsCleared)
        assertEquals(600L, s.totalMs)
    }

    @Test
    fun streak_everyDayPlayed_leftEarlyCounts_onlyASkippedDayBreaksIt() {
        val left = DailyState("2026-12-02", 1, 500L, completed = false)
        val states = completed("2026-11-28", "2026-11-29", "2026-11-30") + completed("2026-12-01") + left + completed("2026-12-03")
        val played = DailyRules.playedDates(states)
        assertEquals(3, DailyRules.streakEndingOn(played, LocalDate.parse("2026-11-30")))
        // Left early on the 2nd: played, so the streak runs on.
        assertEquals(5, DailyRules.streakEndingOn(played, LocalDate.parse("2026-12-02")))
        assertEquals(6, DailyRules.streakEndingOn(played, LocalDate.parse("2026-12-03")))
        assertEquals(0, DailyRules.streakEndingOn(played, LocalDate.parse("2026-11-27")))
        // Today not played yet: yesterday's streak is still alive; a skipped day ends it.
        assertEquals(6, DailyRules.currentStreak(played, LocalDate.parse("2026-12-04")))
        assertEquals(0, DailyRules.currentStreak(played, LocalDate.parse("2026-12-05")))
    }

    @Test
    fun streak_aBunchStartedNotFinished_kills_countsToo_rewardStillNeedsAllFive() {
        val killed = DailyRules.state("2026-12-03", listOf(DailyBoard(0, 5, cleared = true, ms = 900L)), 5)
        assertFalse(killed.completed)
        assertEquals(1, DailyRules.currentStreak(DailyRules.playedDates(listOf(killed)), LocalDate.parse("2026-12-03")))
    }

    @Test
    fun week_mondayToSunday_doneTodayEmpty() {
        val left = DailyState("2026-11-28", 2, 9_000L, completed = false)
        val played = DailyRules.playedDates(completed("2026-11-25", "2026-11-26", "2026-11-27") + left)
        val week = DailyRules.week(played, LocalDate.parse("2026-11-29")) // a Sunday
        assertEquals(
            listOf(WeekDot.Empty, WeekDot.Empty, WeekDot.Done, WeekDot.Done, WeekDot.Done, WeekDot.Done, WeekDot.Today),
            week,
        )
    }

    @Test
    fun nextBunch_isLocalMidnight_afterTheBunchsOwnDate_evenPastMidnight() {
        val zone = ZoneId.of("Africa/Casablanca")
        val at = { h: Int, m: Int, d: Int -> Clock.fixed(ZonedDateTime.of(2026, 12, d, h, m, 0, 0, zone).toInstant(), zone) }
        assertEquals(Duration.ofHours(9).plusMinutes(12), DailyRules.untilNextBunch(at(14, 48, 3), day))
        // Started 23:58 on the 3rd, finished 00:03 on the 4th: the 4th's bunch is open.
        assertEquals(Duration.ZERO, DailyRules.untilNextBunch(at(0, 3, 4), day))
    }
}
