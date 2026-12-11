package com.simobr.bananabrain.feature.daily.state

import com.simobr.bananabrain.core.data.repo.DailyResult
import com.simobr.bananabrain.core.designsystem.component.KikiOutfit
import com.simobr.bananabrain.core.domain.daily.DailyRules
import com.simobr.bananabrain.core.domain.model.DailyState
import com.simobr.bananabrain.core.domain.rules.GameRules
import java.time.Duration
import java.time.LocalDate

/** Pure: saved Daily data → what 14, 15, 23b and the 13b card draw. */
object DailyUiMapper {

    /** 14 for [date]: the streak as of that day (up to yesterday while today is not done) and its week. */
    fun intro(date: LocalDate, states: List<DailyState>, rules: GameRules): DailyIntroUiState {
        val completed = DailyRules.completedDates(states)
        return DailyIntroUiState(
            date = date,
            streak = DailyRules.currentStreak(completed, date),
            week = DailyRules.week(completed, date),
            boards = rules.run.dailyBoards,
            livesPerBoard = rules.run.dailyLivesPerBoard,
            reward = rules.economy.dailyComplete,
        )
    }

    /** Every board of the date in order, played or not. */
    fun boards(result: DailyResult, sizes: List<Int>): List<DailyBoardUi> = sizes.mapIndexed { i, n ->
        val played = result.boards.firstOrNull { it.index == i }
        DailyBoardUi(n = n, played = played != null, cleared = played?.cleared == true, ms = played?.ms ?: 0L)
    }

    fun share(result: DailyResult, sizes: List<Int>, streak: Int, outfit: KikiOutfit) = DailyShareUi(
        date = LocalDate.parse(result.state.dateIso),
        cleared = result.state.boardsCleared,
        boardCount = sizes.size,
        totalMs = result.state.totalMs,
        streak = streak,
        boards = boards(result, sizes),
        outfit = outfit,
    )

    /** 15: the streak ends on the bunch's own date; before = up to the day before. */
    fun result(
        result: DailyResult,
        states: List<DailyState>,
        rules: GameRules,
        outfit: KikiOutfit,
        nextBunch: Duration,
    ): DailyResultUiState {
        val date = LocalDate.parse(result.state.dateIso)
        val completed = DailyRules.completedDates(states)
        val streak = DailyRules.streakEndingOn(completed, date)
        val sizes = rules.run.dailyBoards
        return DailyResultUiState(
            rows = boards(result, sizes).filter { it.played },
            cleared = result.state.boardsCleared,
            boardCount = sizes.size,
            totalMs = result.state.totalMs,
            streak = streak,
            streakBefore = DailyRules.streakEndingOn(completed, date.minusDays(1)),
            reward = if (result.state.completed) rules.economy.dailyComplete else null,
            nextBunch = nextBunch.takeIf { !it.isZero },
            outfit = outfit,
            share = share(result, sizes, streak, outfit),
        )
    }

    /** 23b for the day [result] belongs to: the streak as of that day. */
    fun done(
        result: DailyResult,
        states: List<DailyState>,
        rules: GameRules,
        outfit: KikiOutfit,
        nextBunch: Duration,
    ): DailyDoneUiState {
        val date = LocalDate.parse(result.state.dateIso)
        val streak = DailyRules.currentStreak(DailyRules.completedDates(states), date)
        val sizes = rules.run.dailyBoards
        return DailyDoneUiState(
            cleared = result.state.boardsCleared,
            boardCount = sizes.size,
            totalMs = result.state.totalMs,
            streak = streak,
            nextBunch = nextBunch,
            outfit = outfit,
            share = share(result, sizes, streak, outfit),
        )
    }
}
