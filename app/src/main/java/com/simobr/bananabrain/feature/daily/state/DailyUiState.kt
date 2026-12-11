package com.simobr.bananabrain.feature.daily.state

import androidx.compose.runtime.Immutable
import com.simobr.bananabrain.core.designsystem.component.KikiOutfit
import com.simobr.bananabrain.core.domain.daily.WeekDot
import java.time.Duration
import java.time.LocalDate

/**
 * 14 intro: the [date] ("Sunday, 29 November"), the streak so far and this week (Monday first),
 * the board sizes (5 … 9), lives per board and the +3 for finishing.
 */
@Immutable
data class DailyIntroUiState(
    val date: LocalDate,
    val streak: Int,
    val week: List<WeekDot>,
    val boards: List<Int>,
    val livesPerBoard: Int,
    val reward: Int,
)

/** One board of the bunch: its N; [played] false = not reached (left early or killed). */
@Immutable
data class DailyBoardUi(val n: Int, val played: Boolean, val cleared: Boolean, val ms: Long)

/** What the 13b card shows: the bunch's date, "4/5", "38.4 s", the streak, the board marks. */
@Immutable
data class DailyShareUi(
    val date: LocalDate,
    val cleared: Int,
    val boardCount: Int,
    val totalMs: Long,
    val streak: Int,
    val boards: List<DailyBoardUi>,
    val outfit: KikiOutfit,
)

/**
 * 15 result: the played board rows, "4/5 · 38.4 s", the streak flipping [streakBefore] →
 * [streak], "+[reward] for finishing" (null = not completed), "Next bunch in" (null = it is open
 * already: the bunch ran past midnight).
 */
@Immutable
data class DailyResultUiState(
    val rows: List<DailyBoardUi>,
    val cleared: Int,
    val boardCount: Int,
    val totalMs: Long,
    val streak: Int,
    val streakBefore: Int,
    val reward: Int?,
    val nextBunch: Duration?,
    val outfit: KikiOutfit,
    val share: DailyShareUi,
)

/** 23b: today's "4/5 · 38.4 s", the streak chip, "Next bunch in 9 h 12 m". */
@Immutable
data class DailyDoneUiState(
    val cleared: Int,
    val boardCount: Int,
    val totalMs: Long,
    val streak: Int,
    val nextBunch: Duration,
    val outfit: KikiOutfit,
    val share: DailyShareUi,
)
