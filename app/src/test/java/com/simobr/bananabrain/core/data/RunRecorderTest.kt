package com.simobr.bananabrain.core.data

import android.app.Application
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.model.RunResult
import com.simobr.bananabrain.core.domain.run.RunEnd
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class RunRecorderTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val env by lazy {
        DataTestEnv(tmp.root, MutableClock.at(ZonedDateTime.of(2026, 12, 10, 10, 0, 0, 0, ZoneId.of("Africa/Casablanca"))))
    }

    @After
    fun tearDown() = env.close()

    private fun end(mode: Mode, score: Int, newBest: Boolean, firstKikiWin: Boolean) =
        RunEnd(RunResult(mode, score, 60_000, 0, "2026-12-10"), newBest, firstKikiWin)

    @Test
    fun plainRun_savesTheResultOnly() = runBlocking {
        assertEquals(emptyList<Any>(), env.recorder.record(end(Mode.ENDLESS, 5, newBest = false, firstKikiWin = false)))
        assertEquals(listOf(5), env.runs.results.first().map { it.score })
        assertEquals(0, env.ledger.balance.first())
    }

    @Test
    fun newBest_plus1_newBest() = runBlocking {
        val written = env.recorder.record(end(Mode.ENDLESS, 7, newBest = true, firstKikiWin = false))
        assertEquals(listOf(1 to "new_best"), written.map { it.amount to it.reason })
        assertEquals(7, env.runs.best(Mode.ENDLESS))
    }

    @Test
    fun firstKikiWin_plus5_oncePerMode_fromTheLedgerRow() = runBlocking {
        val first = env.recorder.record(end(Mode.ENDLESS, 9, newBest = true, firstKikiWin = true))
        assertEquals(listOf(1 to "new_best", 5 to "beat_kiki_endless"), first.map { it.amount to it.reason })
        // A second "first win" in Endless (two runs open at once) writes no second row.
        val again = env.recorder.record(end(Mode.ENDLESS, 10, newBest = true, firstKikiWin = true))
        assertEquals(listOf(1 to "new_best"), again.map { it.amount to it.reason })
        val blitz = env.recorder.record(end(Mode.BLITZ, 9, newBest = false, firstKikiWin = true))
        assertEquals(listOf(5 to "beat_kiki_blitz"), blitz.map { it.amount to it.reason })
        assertEquals(1 + 5 + 1 + 5, env.ledger.balance.first())
        assertEquals(3, env.runs.results.first().size)
    }
}
