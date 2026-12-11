package com.simobr.bananabrain.feature.records

import com.simobr.bananabrain.core.domain.Logic
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.model.RunResult
import com.simobr.bananabrain.core.domain.rng.SplitMix64
import com.simobr.bananabrain.core.domain.rules.KIKI_BEAT_SCORE
import com.simobr.bananabrain.core.domain.run.Phase
import com.simobr.bananabrain.core.domain.run.RunEffect
import com.simobr.bananabrain.core.domain.run.RunEvent
import com.simobr.bananabrain.core.domain.run.RunReducer
import com.simobr.bananabrain.core.domain.run.RunState
import com.simobr.bananabrain.core.domain.run.RunStep
import com.simobr.bananabrain.core.domain.run.SeedSource
import com.simobr.bananabrain.core.domain.stats.Records
import com.simobr.bananabrain.core.domain.stats.RecordsRules
import com.simobr.bananabrain.feature.records.state.RecordsUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * One Kiki threshold: screen 12's trigger (the reducer), timesBeatKiki (RecordsRules) and the
 * pink bars of 16 (RecordsUiState.pinkFrom) all read KIKI_BEAT_SCORE. Each seeded run is played
 * through the real reducer as if it were the first run of its mode (kikiBeatenBefore = false), so
 * "fired 12" means the run cleared N = 9.
 */
class KikiThresholdTest {

    private val today = LocalDate.of(2026, 12, 11)
    private var nextSeed = 7_000L
    private val reducer = RunReducer(Logic.run, SeedSource { nextSeed++ })

    @Test
    fun pinkBars_equal_timesBeatKiki_equal_runsThatFired12() {
        val rng = SplitMix64(SEED)
        // Scores a run can end on: 0 (lost at N = 4) or 4…16; 40 runs stay inside the last 50.
        val targets = List(RUNS) { rng.nextInt(TOP_SCORE - Logic.run.startN + 2).let { if (it == 0) 0 else it + Logic.run.startN - 1 } }
        val played = targets.map { play(it) }
        val results = played.map { it.first }
        val fired12 = played.count { it.second }

        assertEquals(targets, results.map { it.score }) // the reducer ended each run on its target
        assertTrue("seed gives runs on both sides of Kiki's line", fired12 in 1 until RUNS)

        val records = RecordsRules.records(results.reversed(), emptyList(), 0, today)
        val ui = RecordsUiState(records, Mode.ENDLESS, Logic.run.dailyBoards.size)
        val pinkBars = ui.stats.histogram.withIndex().filter { it.index >= ui.pinkFrom }.sumOf { it.value }

        assertEquals(KIKI_BEAT_SCORE, ui.pinkFrom)
        assertEquals(fired12, ui.stats.timesBeatKiki)
        assertEquals(fired12, pinkBars)
    }

    @Test
    fun scoreOfKikisLine_isPink_andCounts_andFired12_oneBelowIsNot() {
        val (at, firedAt) = play(KIKI_BEAT_SCORE)
        val (below, firedBelow) = play(KIKI_BEAT_SCORE - 1)
        assertTrue(firedAt)
        assertTrue(!firedBelow)
        val stats = RecordsRules.records(listOf(at, below), emptyList(), 0, today).perMode.getValue(Mode.ENDLESS)
        assertEquals(1, stats.timesBeatKiki)
        val ui = RecordsUiState(Records(emptyMap(), mapOf(Mode.ENDLESS to stats), 0, 0), Mode.ENDLESS, 5)
        assertEquals(1, ui.stats.histogram[KIKI_BEAT_SCORE])
        assertTrue(KIKI_BEAT_SCORE >= ui.pinkFrom)
        assertTrue(KIKI_BEAT_SCORE - 1 < ui.pinkFrom)
    }

    /** Clears every N up to [score], then loses all lives on the next N. Returns the run and whether 12 fired. */
    private fun play(score: Int): Pair<RunResult, Boolean> {
        var fired = false
        var s = reducer.start(Mode.ENDLESS, previousBest = 0, kikiBeatenBefore = false).state
        fun step(e: RunEvent): RunState {
            val st: RunStep = reducer.reduce(s, e)
            if (st.effects.any { it is RunEffect.KikiDrops }) fired = true
            return st.state
        }
        while (s.score < score) {
            for (k in 1..s.n) s = step(RunEvent.TapTile(k))
            s = step(RunEvent.Tick(Logic.run.levelClearMs))
            if (s.phase == Phase.KIKI_DROPS) s = step(RunEvent.KeepGoing)
        }
        while (s.phase != Phase.GAME_OVER) {
            s = step(RunEvent.TapTile(1))
            s = step(RunEvent.TapTile(s.n)) // wrong: 2 is expected
            s = step(RunEvent.Tick(Logic.run.failRevealMs))
        }
        val end = reducer.reduce(s, RunEvent.Finish(today.toString())).effects
            .filterIsInstance<RunEffect.RunEnded>().single().end
        return end.result to fired
    }

    private companion object {
        const val SEED = 0xBA4A4AL
        const val RUNS = 40
        const val TOP_SCORE = 16
    }
}
