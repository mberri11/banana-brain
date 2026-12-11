package com.simobr.bananabrain.core.domain.daily

import com.simobr.bananabrain.core.domain.model.DailyState
import java.time.Clock
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate

/**
 * One board of a Daily Bunch as played: [index] 0 until 5, its [n], cleared or missed, and the
 * recall time it took ([ms]): until the last peel, or until the miss (wrong tap or time 0).
 * LOGIC "Result = boards cleared + total time"; 15 caption "sum of recall time of all 5 boards;
 * a missed board counts the time until the miss".
 */
data class DailyBoard(val index: Int, val n: Int, val cleared: Boolean, val ms: Long)

/** The Daily Bunch rules on saved data. Pure; dates are local dates chosen by the caller. */
object DailyRules {

    /** DailyState of [dateIso] after [played] boards of [boardCount]: completed = all played (misses count). */
    fun state(dateIso: String, played: List<DailyBoard>, boardCount: Int): DailyState = DailyState(
        dateIso = dateIso,
        boardsCleared = played.count { it.cleared },
        totalMs = played.sumOf { it.ms },
        completed = played.size >= boardCount,
    )

    /** A row for the date exists: the bunch was started (finished, left or killed), so it is played. */
    fun playedOn(states: List<DailyState>, date: LocalDate): DailyState? = states.firstOrNull { it.dateIso == date.toString() }

    /**
     * Dates whose Daily was played: started and ended, finished or left early ("Today's try ends
     * and counts as played"). Every saved row is one: the row is written at start and the date is
     * never dealt again. (daily_complete +3 still needs all 5 boards: [DailyState.completed].)
     */
    fun playedDates(states: List<DailyState>): Set<LocalDate> =
        states.mapTo(HashSet()) { LocalDate.parse(it.dateIso) }

    /**
     * Streak ending on [day]: played days in a row up to and including [day]. Only a skipped
     * calendar day breaks it (15: "Streak breaks if a calendar day is skipped").
     */
    fun streakEndingOn(played: Set<LocalDate>, day: LocalDate): Int {
        var count = 0
        var d = day
        while (d in played) {
            count++
            d = d.minusDays(1)
        }
        return count
    }

    /** The streak as of [today]: up to today when today is played, else up to yesterday (still alive today). */
    fun currentStreak(played: Set<LocalDate>, today: LocalDate): Int =
        if (today in played) streakEndingOn(played, today) else streakEndingOn(played, today.minusDays(1))

    /** Longest run of played days in a row, ever (16 "Daily streak · best"). */
    fun bestStreak(played: Set<LocalDate>): Int =
        played.maxOfOrNull { day -> if (day.minusDays(1) in played) 0 else runLength(played, day) } ?: 0

    private fun runLength(played: Set<LocalDate>, first: LocalDate): Int {
        var count = 0
        var d = first
        while (d in played) {
            count++
            d = d.plusDays(1)
        }
        return count
    }

    /** 14 week dots, Monday to Sunday of [today]'s week (the design's M T W T F S S). */
    fun week(played: Set<LocalDate>, today: LocalDate): List<WeekDot> {
        val monday = today.with(DayOfWeek.MONDAY)
        return (0 until DAYS_IN_WEEK).map { i ->
            val day = monday.plusDays(i.toLong())
            when {
                day in played -> WeekDot.Done
                day == today -> WeekDot.Today
                else -> WeekDot.Empty
            }
        }
    }

    /**
     * Time until the next bunch opens: local midnight after [dateIso] (23b "New boards at
     * midnight, your time."). Zero when it is already open (a bunch that ran past midnight).
     */
    fun untilNextBunch(clock: Clock, dateIso: String): Duration {
        val opens = LocalDate.parse(dateIso).plusDays(1).atStartOfDay(clock.zone).toInstant()
        val left = Duration.between(clock.instant(), opens)
        return if (left.isNegative) Duration.ZERO else left
    }

    private const val DAYS_IN_WEEK = 7
}

/** 14 week dot: played (pink + check), today not played yet (dashed), or nothing (muted). */
enum class WeekDot { Done, Today, Empty }
