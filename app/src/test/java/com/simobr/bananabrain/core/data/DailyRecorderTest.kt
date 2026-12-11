package com.simobr.bananabrain.core.data

import android.app.Application
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.bananabrain.core.domain.daily.DailyBoard
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.ZoneId
import java.time.ZonedDateTime

/** Once a day, crash-proof: the row at start, one transaction per board, daily_complete +3 once. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class DailyRecorderTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val env by lazy {
        DataTestEnv(tmp.root, MutableClock.at(ZonedDateTime.of(2026, 12, 3, 23, 58, 0, 0, ZoneId.of("Africa/Casablanca"))))
    }

    @After
    fun tearDown() = env.close()

    private val day = "2026-12-03"
    private fun board(i: Int, cleared: Boolean = true, ms: Long = 1_000L) = DailyBoard(i, 5 + i, cleared, ms)

    @Test
    fun start_writesTheRowOnce_aSecondStartIsRefused() = runBlocking {
        assertTrue(env.dailyRecorder.start(day))
        assertFalse(env.dailyRecorder.start(day))
        val r = env.dailyRecorder.result(day)!!
        assertEquals(0, r.state.boardsCleared)
        assertFalse(r.state.completed)
        assertTrue(r.boards.isEmpty())
    }

    @Test
    fun eachBoard_updatesTheState_resultIsClearedAndTotalTime() = runBlocking {
        env.dailyRecorder.start(day)
        env.dailyRecorder.saveBoard(day, board(0, ms = 5_900L))
        env.dailyRecorder.saveBoard(day, board(1, cleared = false, ms = 7_700L))
        val r = env.dailyRecorder.result(day)!!
        assertEquals(1, r.state.boardsCleared)
        assertEquals(13_600L, r.state.totalMs)
        assertFalse(r.state.completed)
        assertEquals(2, r.boards.size)
    }

    @Test
    fun allFivePlayed_missesCount_complete3_writtenOnce() = runBlocking {
        env.dailyRecorder.start(day)
        val written = (0 until 5).map { env.dailyRecorder.saveBoard(day, board(it, cleared = it % 2 == 0)) }
        assertNull(written[3])
        assertNotNull(written[4])
        // The same board saved again (a retried write) changes nothing.
        assertNull(env.dailyRecorder.saveBoard(day, board(4)))
        val rows = env.ledger.all().map { it.amount to it.reason }
        assertEquals(listOf(3 to "daily_complete"), rows)
        val r = env.dailyRecorder.result(day)!!
        assertTrue(r.state.completed)
        assertEquals(3, r.state.boardsCleared)
        assertEquals(5_000L, r.state.totalMs)
    }

    @Test
    fun leftEarly_isNotComplete_noReward() = runBlocking {
        env.dailyRecorder.start(day)
        repeat(4) { env.dailyRecorder.saveBoard(day, board(it)) }
        assertFalse(env.dailyRecorder.result(day)!!.state.completed)
        assertTrue(env.ledger.all().isEmpty())
    }

    @Test
    fun theDailyBelongsToItsStartDate_acrossMidnight() = runBlocking {
        env.dailyRecorder.start(day)
        repeat(2) { env.dailyRecorder.saveBoard(day, board(it)) }
        env.clock.advanceMs(5 * 60_000L) // 00:03 on the 4th
        repeat(3) { env.dailyRecorder.saveBoard(day, board(it + 2)) }
        assertTrue(env.dailyRecorder.result(day)!!.state.completed)
        assertNull(env.dailyRecorder.result("2026-12-04"))
        assertEquals(listOf(day), env.daily.all.first().map { it.dateIso })
    }

    @Test
    fun noRowForADateNotStarted() = runBlocking {
        assertNull(env.dailyRecorder.result(day))
    }
}
