package com.simobr.bananabrain.feature.daily

import com.simobr.bananabrain.core.data.repo.DailyResult
import com.simobr.bananabrain.core.designsystem.component.KikiOutfit
import com.simobr.bananabrain.core.domain.Logic
import com.simobr.bananabrain.core.domain.daily.DailyBoard
import com.simobr.bananabrain.core.domain.daily.DailyRules
import com.simobr.bananabrain.core.domain.model.DailyState
import com.simobr.bananabrain.feature.daily.state.DailyUiMapper
import java.time.Duration
import java.time.LocalDate

/** The design's Daily: Sunday 29 Nov 2026; Wed–Sat completed (streak 4); today 4/5 in 38.4 s. */
object DailyFixtures {
    val today: LocalDate = LocalDate.of(2026, 11, 29)
    private val before = (4L downTo 1L).map { DailyState(today.minusDays(it).toString(), 5, 40_000L, completed = true) }

    /** 15: 5.9 / 6.8 / 8.3 / 9.7 s cleared, 9 missed at 7.7 s. */
    private val boards = listOf(5_900L, 6_800L, 8_300L, 9_700L, 7_700L).mapIndexed { i, ms ->
        DailyBoard(i, Logic.run.dailyBoards[i], cleared = i < 4, ms = ms)
    }
    val result = DailyResult(DailyRules.state(today.toString(), boards, 5), boards)
    private val nextIn: Duration = Duration.ofHours(9).plusMinutes(12)

    fun intro() = DailyUiMapper.intro(today, before, Logic.rules)
    fun result() = DailyUiMapper.result(result, before + result.state, Logic.rules, KikiOutfit.None, nextIn)
    fun done() = DailyUiMapper.done(result, before + result.state, Logic.rules, KikiOutfit.Crown, nextIn)

    /** 13b: as the card in the design, a 12-day streak. */
    fun share() = result().share.copy(streak = 12)
}
