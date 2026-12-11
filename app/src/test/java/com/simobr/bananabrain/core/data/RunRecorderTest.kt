package com.simobr.bananabrain.core.data

import android.app.Application
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.model.RunResult
import com.simobr.bananabrain.core.domain.Logic
import com.simobr.bananabrain.core.domain.run.RunEffect
import com.simobr.bananabrain.core.domain.run.RunEnd
import com.simobr.bananabrain.core.domain.run.RunEvent.Tick
import com.simobr.bananabrain.core.domain.run.RunReducer
import com.simobr.bananabrain.core.domain.run.RunState
import com.simobr.bananabrain.core.domain.clearBoardOnly
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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

    private fun end(mode: Mode, score: Int, newBest: Boolean) =
        RunEnd(RunResult(mode, score, 60_000, 0, "2026-12-10"), newBest)

    private val reducer = RunReducer(Logic.run) { 42L }

    /** A run started the way the play screen starts one: "beaten before" read from the ledger. */
    private suspend fun runAt9(mode: Mode): RunState =
        reducer.clearBoardOnly(reducer.start(mode, previousBest = 0, kikiBeatenBefore = env.recorder.kikiBeaten(mode), startN = 9).state)

    @Test
    fun plainRun_savesTheResultOnly() = runBlocking {
        assertEquals(emptyList<Any>(), env.recorder.record(end(Mode.ENDLESS, 5, newBest = false)))
        assertEquals(listOf(5), env.runs.results.first().map { it.score })
        assertEquals(0, env.ledger.balance.first())
    }

    @Test
    fun newBest_plus1_newBest() = runBlocking {
        val written = env.recorder.record(end(Mode.ENDLESS, 7, newBest = true))
        assertEquals(listOf(1 to "new_best"), written.map { it.amount to it.reason })
        assertEquals(7, env.runs.best(Mode.ENDLESS))
    }

    @Test
    fun kikiWin_writtenWhen12Shows_appKilledBeforeRunEnd_keepsThe5_and12NeverShowsAgain() = runBlocking {
        // 12 shows: the reducer says KikiDrops, the play screen writes +5 at once.
        val twelve = reducer.reduce(runAt9(Mode.ENDLESS), Tick(600))
        val drops = twelve.effects.filterIsInstance<RunEffect.KikiDrops>().single()
        assertEquals(5 to "beat_kiki_endless", env.recorder.recordKikiWin(drops.mode)!!.let { it.amount to it.reason })
        // The app is killed here: no run end, no RunResult.
        assertEquals(emptyList<Any>(), env.runs.results.first())
        assertEquals(listOf(5 to "beat_kiki_endless"), env.ledger.entries.first().map { it.amount to it.reason })
        // Next launch, N = 9 cleared again in Endless: no 12, straight to N = 10; no second row.
        val again = reducer.reduce(runAt9(Mode.ENDLESS), Tick(600))
        assertFalse(again.effects.any { it is RunEffect.KikiDrops })
        assertEquals(10, again.state.n)
        assertNull(env.recorder.recordKikiWin(Mode.ENDLESS))
        assertEquals(5, env.ledger.balance.first())
        // Other modes still have their own first win.
        assertFalse(env.recorder.kikiBeaten(Mode.BLITZ))
        assertTrue(reducer.reduce(runAt9(Mode.BLITZ), Tick(600)).effects.any { it is RunEffect.KikiDrops })
    }

    @Test
    fun runEnd_neverWritesBeatKiki() = runBlocking {
        env.recorder.record(end(Mode.ENDLESS, 12, newBest = true))
        assertEquals(listOf("new_best"), env.ledger.entries.first().map { it.reason })
    }
}
