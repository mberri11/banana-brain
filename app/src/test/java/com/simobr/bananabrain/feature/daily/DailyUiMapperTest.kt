package com.simobr.bananabrain.feature.daily

import com.simobr.bananabrain.core.designsystem.component.KikiOutfit
import com.simobr.bananabrain.core.domain.Logic
import com.simobr.bananabrain.core.domain.daily.WeekDot
import com.simobr.bananabrain.feature.daily.state.DailyUiMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration

class DailyUiMapperTest {

    @Test
    fun intro_theDesignsSunday() {
        val s = DailyFixtures.intro()
        assertEquals(4, s.streak)
        assertEquals(listOf(5, 6, 7, 8, 9), s.boards)
        assertEquals(1, s.livesPerBoard)
        assertEquals(3, s.reward)
        assertEquals(WeekDot.Today, s.week.last())
        assertEquals(4, s.week.count { it == WeekDot.Done })
    }

    @Test
    fun result_4of5_38_4s_streak4to5_plus3() {
        val s = DailyFixtures.result()
        assertEquals(4, s.cleared)
        assertEquals(38_400L, s.totalMs)
        assertEquals(4, s.streakBefore)
        assertEquals(5, s.streak)
        assertEquals(3, s.reward)
        assertEquals(5, s.rows.size)
        assertEquals(Duration.ofHours(9).plusMinutes(12), s.nextBunch)
    }

    @Test
    fun result_leftEarly_noReward_onlyPlayedRows_dayStillCountsForTheStreak() {
        val base = DailyFixtures.result
        val two = base.boards.take(2)
        val left = base.copy(state = base.state.copy(completed = false, boardsCleared = 2, totalMs = 12_700L), boards = two)
        val s = DailyUiMapper.result(left, listOf(left.state), Logic.rules, KikiOutfit.None, Duration.ZERO)
        assertNull(s.reward)
        assertEquals(2, s.rows.size)
        assertEquals(1, s.streak)
        assertEquals(0, s.streakBefore)
        assertNull(s.nextBunch)
        assertEquals(false, s.share.boards[4].played)
    }

    @Test
    fun done_streak5_crown() {
        val s = DailyFixtures.done()
        assertEquals(5, s.streak)
        assertEquals(4, s.cleared)
    }
}
