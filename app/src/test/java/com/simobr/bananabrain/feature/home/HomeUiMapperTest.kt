package com.simobr.bananabrain.feature.home

import com.simobr.bananabrain.core.designsystem.component.KikiOutfit
import com.simobr.bananabrain.core.domain.Logic
import com.simobr.bananabrain.core.domain.economy.Economy
import com.simobr.bananabrain.core.domain.model.DailyState
import com.simobr.bananabrain.core.domain.model.LedgerEntry
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.model.RunResult
import com.simobr.bananabrain.core.domain.stats.KikiMood
import com.simobr.bananabrain.feature.home.state.ChipLook
import com.simobr.bananabrain.feature.home.state.HomeUiMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/** 05a / 05b / 23c from real data: ledger SUM, owned modes from unlock_* rows, best and mood per mode. */
class HomeUiMapperTest {

    private val zone = ZoneId.of("Africa/Casablanca")
    private val clock = Clock.fixed(ZonedDateTime.of(2026, 12, 11, 10, 0, 0, 0, zone).toInstant(), zone)
    private val today = LocalDate.now(clock)
    private val economy = Economy(Logic.economy, clock)

    private fun run(mode: Mode, score: Int) = RunResult(mode, score, 1_000, 0, today.toString())

    private fun state(
        ledger: List<LedgerEntry> = emptyList(),
        runs: List<RunResult> = emptyList(),
        daily: List<DailyState> = emptyList(),
        wanted: Mode = Mode.ENDLESS,
        outfit: String = "none",
    ) = HomeUiMapper.state(ledger, runs, daily, outfit, wanted, today, Logic.rules, economy)

    @Test
    fun firstLaunch_balanceSum_noBest_firstTimeMood_blitzReverseLocked() {
        val s = state(ledger = listOf(LedgerEntry(2, "daily_open", 0)))
        assertEquals(2, s.balance)
        assertNull(s.best)
        assertEquals(KikiMood.FirstTime, s.mood)
        assertEquals(0, s.streak)
        assertEquals(listOf(Mode.ENDLESS, Mode.DAILY, Mode.BLITZ, Mode.REVERSE), s.chips.map { it.mode })
        assertEquals(listOf(ChipLook.Selected, ChipLook.Default, ChipLook.Locked, ChipLook.Locked), s.chips.map { it.look })
        assertEquals(Logic.rules.economy.unlockCost[Mode.BLITZ], s.chips[2].cost)
    }

    @Test
    fun unlockRow_ownsTheMode_balanceIsTheSum_wantedModeSelected() {
        val ledger = listOf(LedgerEntry(30, "daily_open", 0), LedgerEntry(-10, "unlock_blitz", 1))
        val s = state(ledger = ledger, runs = listOf(run(Mode.BLITZ, 11), run(Mode.ENDLESS, 5)), wanted = Mode.BLITZ)
        assertEquals(20, s.balance)
        assertEquals(Mode.BLITZ, s.selected)
        assertEquals(11, s.best)
        assertEquals(KikiMood.Grumpy, s.mood)
        assertEquals(ChipLook.Selected, s.chips.single { it.mode == Mode.BLITZ }.look)
        assertNull(s.chips.single { it.mode == Mode.BLITZ }.cost)
        assertEquals(ChipLook.Locked, s.chips.single { it.mode == Mode.REVERSE }.look)
    }

    @Test
    fun lockedOrDailyWanted_fallsBackToEndless() {
        assertEquals(Mode.ENDLESS, state(wanted = Mode.REVERSE).selected)
        assertEquals(Mode.ENDLESS, state(wanted = Mode.DAILY).selected)
    }

    @Test
    fun moodFollowsTheSelectedModesBest_streakAndOutfit() {
        val daily = (0L until 4L).map { DailyState(today.minusDays(it).toString(), 5, 1_000, true) }
        val s = state(runs = listOf(run(Mode.ENDLESS, 8), run(Mode.ENDLESS, 9)), daily = daily, outfit = "sunglasses")
        assertEquals(9, s.best)
        assertEquals(KikiMood.Tied, s.mood)
        assertEquals(4, s.streak)
        assertEquals(KikiOutfit.Sunglasses, s.outfit)
        assertEquals(KikiMood.Taunt, state(runs = listOf(run(Mode.ENDLESS, 8))).mood)
    }
}
