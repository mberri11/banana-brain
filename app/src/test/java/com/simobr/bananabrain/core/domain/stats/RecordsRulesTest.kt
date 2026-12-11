package com.simobr.bananabrain.core.domain.stats

import com.simobr.bananabrain.core.domain.model.DailyState
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.model.RunResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

/** 16 Records: every number from saved runs (and Daily days); "beat Kiki" = score ≥ 9 (P07). */
class RecordsRulesTest {

    private val today = LocalDate.of(2026, 12, 11)
    private val kiki = 9

    private fun run(mode: Mode, score: Int) = RunResult(mode, score, 1_000, 0, today.toString())
    private fun day(daysAgo: Long, cleared: Int) = DailyState(today.minusDays(daysAgo).toString(), cleared, 1_000, cleared == 5)

    @Test
    fun noRuns_everythingEmpty_bestNull_averageNull() {
        val r = RecordsRules.records(emptyList(), emptyList(), 0, today, kiki)
        Mode.entries.forEach { m ->
            assertNull(r.best[m])
            val s = r.perMode.getValue(m)
            assertEquals(0, s.gamesPlayed)
            assertNull(s.averageScore)
            assertEquals(0, s.timesBeatKiki)
            assertEquals(List(RecordsRules.HISTOGRAM_BINS) { 0 }, s.histogram)
        }
        assertEquals(0, r.streak)
        assertEquals(0, r.bestStreak)
    }

    @Test
    fun perMode_gamesAverageBest_beatKikiIsScoreAtLeastNine() {
        val runs = listOf(
            run(Mode.ENDLESS, 9), run(Mode.ENDLESS, 8), run(Mode.ENDLESS, 12), run(Mode.ENDLESS, 3),
            run(Mode.BLITZ, 10), run(Mode.BLITZ, 4),
        )
        val r = RecordsRules.records(runs, emptyList(), 0, today, kiki)
        val e = r.perMode.getValue(Mode.ENDLESS)
        assertEquals(4, e.gamesPlayed)
        assertEquals(8.0, e.averageScore!!, 1e-9)
        assertEquals(2, e.timesBeatKiki) // 9 and 12; 8 does not
        assertEquals(12, r.best[Mode.ENDLESS])
        assertEquals(1, r.perMode.getValue(Mode.BLITZ).timesBeatKiki)
        assertEquals(10, r.best[Mode.BLITZ])
        assertNull(r.best[Mode.REVERSE])
        assertEquals(0, r.perMode.getValue(Mode.REVERSE).gamesPlayed)
    }

    @Test
    fun histogram_last50Only_binsZeroToFourteenPlus() {
        // Newest first: 50 recent 14+ scores, then an old 0 that falls outside the last 50.
        val runs = List(48) { run(Mode.ENDLESS, 14) } + run(Mode.ENDLESS, 20) + run(Mode.ENDLESS, 7) + run(Mode.ENDLESS, 0)
        val h = RecordsRules.records(runs, emptyList(), 0, today, kiki).perMode.getValue(Mode.ENDLESS).histogram
        assertEquals(15, h.size)
        assertEquals(0, h[0])
        assertEquals(1, h[7])
        assertEquals(49, h[14])
        assertEquals(50, h.sum())
        assertEquals(51, RecordsRules.records(runs, emptyList(), 0, today, kiki).perMode.getValue(Mode.ENDLESS).gamesPlayed)
    }

    @Test
    fun daily_boardsClearedPerDay_beatKikiFromKikiDays_streakAndBestStreak() {
        // Played today, yesterday, 2 days ago (streak 3); and a 4-day run a week earlier (best 4).
        val days = listOf(day(0, 5), day(1, 3), day(2, 4)) + (7L..10L).map { day(it, 2) }
        val r = RecordsRules.records(emptyList(), days, dailyKikiDays = 1, today = today, kikiLine = kiki)
        val d = r.perMode.getValue(Mode.DAILY)
        assertEquals(7, d.gamesPlayed)
        assertEquals((5 + 3 + 4 + 2 * 4) / 7.0, d.averageScore!!, 1e-9)
        assertEquals(1, d.timesBeatKiki)
        assertEquals(5, r.best[Mode.DAILY])
        assertEquals(3, r.streak)
        assertEquals(4, r.bestStreak)
    }

    @Test
    fun kikiMood_followsBestAgainstNine() {
        assertEquals(KikiMood.FirstTime, KikiMood.of(null, kiki))
        assertEquals(KikiMood.Taunt, KikiMood.of(8, kiki))
        assertEquals(KikiMood.Tied, KikiMood.of(9, kiki))
        assertEquals(KikiMood.Grumpy, KikiMood.of(10, kiki))
    }
}
