package com.simobr.bananabrain.feature.play

import android.app.Application
import android.os.Looper
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.bananabrain.core.audio.Feedback
import com.simobr.bananabrain.core.audio.MusicScene
import com.simobr.bananabrain.core.audio.Sfx
import com.simobr.bananabrain.core.data.DataTestEnv
import com.simobr.bananabrain.core.data.MutableClock
import com.simobr.bananabrain.core.designsystem.component.PowerUpState
import com.simobr.bananabrain.core.designsystem.component.TileState
import com.simobr.bananabrain.core.designsystem.component.TileTransition
import com.simobr.bananabrain.core.domain.Logic
import com.simobr.bananabrain.core.domain.board.Boards
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.run.Phase
import com.simobr.bananabrain.core.haptics.HapticKind
import com.simobr.bananabrain.feature.play.state.PlayExit
import com.simobr.bananabrain.feature.play.state.PlayRoute
import com.simobr.bananabrain.feature.play.state.PlayUiState
import com.simobr.bananabrain.feature.play.state.PlayViewModel
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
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
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class PlayViewModelTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val env by lazy {
        DataTestEnv(tmp.root, MutableClock.at(ZonedDateTime.of(2026, 12, 10, 10, 0, 0, 0, ZoneId.of("Africa/Casablanca"))))
    }

    /** What the screen asked of the speakers and the vibrator, in order. */
    data class Event(val sound: Sfx?, val haptic: HapticKind?, val rate: Float)

    private val events = mutableListOf<Event>()
    private val feedback = object : Feedback {
        override fun uiTap() = Unit
        override fun setMusicScene(scene: MusicScene) = Unit
        override fun setStingPlaying(playing: Boolean) = Unit
        override fun event(sound: Sfx?, haptic: HapticKind?, rate: Float) {
            events += Event(sound, haptic, rate)
        }
    }

    private val exits = mutableListOf<PlayExit>()
    private val scope = MainScope()

    @After
    fun tearDown() {
        scope.cancel()
        env.close()
    }

    private fun vm(mode: Mode = Mode.ENDLESS, n: Int = 4, seed: Long = 42L): PlayViewModel {
        val vm = PlayViewModel(
            PlayRoute(mode, startN = n, seed = seed),
            Logic.rules, env.runs, env.ledger, env.settings, env.unlocks, feedback, env.clock,
        )
        awaitUi(vm) { true }
        scope.launch { vm.exit.collect { exits += it } }
        idle()
        return vm
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun awaitUi(vm: PlayViewModel, cond: (PlayUiState) -> Boolean): PlayUiState {
        val end = System.currentTimeMillis() + 5_000
        while (System.currentTimeMillis() < end) {
            idle()
            val s = vm.ui.value
            if (s != null && cond(s)) return s
            Thread.sleep(5)
        }
        throw AssertionError("ui never met the condition; last = ${vm.ui.value}")
    }

    private fun ui(vm: PlayViewModel) = vm.ui.value!!

    /** [ms] of frame time in 60 Hz frames (16.666… ms, kept in nanoseconds). */
    private fun frames(vm: PlayViewModel, ms: Long) {
        val frame = 16_666_667L
        var left = ms * 1_000_000L
        while (left > 0) {
            val d = minOf(frame, left)
            vm.onFrame(d)
            left -= d
        }
        idle()
    }

    private fun tapInOrder(vm: PlayViewModel, numbers: Iterable<Int>) = numbers.forEach { vm.onTileDown(it) }

    // ---- start, seeds --------------------------------------------------------------------------

    @Test
    fun debugRoute_anyModeAnyN_fixedSeed_dealsThatBoard() {
        val vm = vm(Mode.REVERSE, n = 7, seed = 42L)
        val ui = ui(vm)
        assertEquals(7, ui.n)
        assertEquals(Boards.seeded(42L, 7), ui.tiles.map { it.tile })
        assertEquals(Sfx.DEAL, events.first().sound)
    }

    // ---- Back table inside a run ---------------------------------------------------------------

    @Test
    fun back_freshRunNothingToLose_leavesStraightHome_savesNothing() {
        val vm = vm()
        vm.onBack()
        idle()
        assertEquals(listOf(PlayExit.Home), exits)
        assertEquals(0, runBlocking { env.runs.best(Mode.ENDLESS) })
    }

    @Test
    fun back_inRecall_opens23d_backAgainResumes() {
        val vm = vm()
        vm.onTileDown(1)
        vm.onBack()
        assertNotNull(ui(vm).leave)
        vm.onBack()
        assertNull(ui(vm).leave)
        assertTrue(exits.isEmpty())
    }

    @Test
    fun back_ignoredDuringLevelClearAndFailReveal() {
        val vm = vm()
        tapInOrder(vm, 1..4)
        assertEquals(Phase.LEVEL_CLEAR, ui(vm).phase)
        vm.onBack()
        assertNull(ui(vm).leave)
        frames(vm, 600)
        vm.onTileDown(1)
        vm.onTileDown(5) // wrong
        assertEquals(Phase.FAIL_REVEAL, ui(vm).phase)
        vm.onBack()
        assertNull(ui(vm).leave)
    }

    @Test
    fun back_onTheStealSheet_closesIt() {
        val vm = vm()
        runBlocking { env.ledger.earnNewBest(); env.ledger.earnNewBest() } // 2 peels
        awaitUi(vm) { true }
        vm.onTileDown(1)
        awaitUi(vm) { it.stealBar == PowerUpState.Available }
        vm.onStealBar()
        assertNotNull(ui(vm).stealSheet)
        vm.onBack()
        assertNull(ui(vm).stealSheet)
        assertNull(ui(vm).leave)
    }

    @Test
    fun leave_from23d_savesTheRun_thenHome() {
        val vm = vm()
        tapInOrder(vm, 1..4)
        frames(vm, 600) // level clear → N = 5
        vm.onTileDown(1)
        vm.onPause()
        vm.onLeave()
        idle()
        assertEquals(PlayExit.Home, exits.last())
        val best = runBlocking { withTimeout(5_000) { env.runs.observeBest(Mode.ENDLESS).first { it > 0 } } }
        assertEquals(4, best)
    }

    // ---- app resumed → PAUSED ------------------------------------------------------------------

    @Test
    fun onAppPaused_pausesTheRun_andFramesStopCounting() {
        val vm = vm()
        vm.onTileDown(1)
        vm.onAppPaused()
        val paused = ui(vm)
        assertNotNull(paused.leave)
        assertFalse(vm.needsFrames(paused))
        val before = vm.timer.value.leftMs
        vm.onFrame(500_000_000L)
        assertEquals(before, vm.timer.value.leftMs)
    }

    // ---- frame time ------------------------------------------------------------------------------

    @Test
    fun frames_subMillisecondNanosCarryOver_noDrift() {
        val vm = vm()
        vm.onTileDown(1)
        val total = vm.timer.value.totalMs
        repeat(300) { vm.onFrame(16_666_667L) } // 5 s of 60 Hz frames (N = 4 allows 6.8 s)
        // 300 × 16.666667 ms = 5 000.0001 ms: whole milliseconds, no per-frame rounding loss.
        assertEquals(total - 5_000L, vm.timer.value.leftMs)
    }

    // ---- sounds + haptics, one event each --------------------------------------------------------

    @Test
    fun peel_rate0_9plus0_04k_withItsTick() {
        val vm = vm()
        events.clear()
        tapInOrder(vm, 1..3)
        val peels = events.filter { it.sound == Sfx.PEEL }
        listOf(0.9f, 0.94f, 0.98f).zip(peels.map { it.rate }).forEach { (want, got) -> assertEquals(want, got, 1e-5f) }
        assertEquals(3, peels.size)
        assertEquals(3, events.count { it.haptic == HapticKind.TICK })
    }

    @Test
    fun munch_everyQuarterEaten_andTheLast3sTicks() {
        val vm = vm() // N = 4: 6.8 s
        vm.onTileDown(1)
        events.clear()
        frames(vm, 6_000)
        assertEquals(3, events.count { it.sound == Sfx.MUNCH }) // 25, 50, 75 %
        assertEquals(3, events.count { it.haptic == HapticKind.TICK }) // 3 s, 2 s, 1 s
    }

    @Test
    fun wrongTap_bonkSplatHeavy_thenKikiLaughs300msLater() {
        val vm = vm()
        vm.onTileDown(1)
        events.clear()
        vm.onTileDown(4)
        assertEquals(listOf(Sfx.BONK, Sfx.SPLAT), events.mapNotNull { it.sound })
        assertTrue(events.any { it.haptic == HapticKind.HEAVY })
        assertFalse(events.any { it.sound == Sfx.KIKI_LAUGH })
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(PlayViewModel.LAUGH_DELAY_MS))
        assertTrue(events.any { it.sound == Sfx.KIKI_LAUGH })
    }

    @Test
    fun steal_usePeels_spends2_revealsAndPlaysStealWithDoubleTick() {
        val vm = vm()
        runBlocking { repeat(3) { env.ledger.earnNewBest() } }
        vm.onTileDown(1)
        awaitUi(vm) { it.stealBar == PowerUpState.Available }
        vm.onStealBar()
        events.clear()
        vm.onStealUsePeels()
        val after = awaitUi(vm) { it.stealSheet == null }
        assertEquals(PowerUpState.Used, after.stealBar)
        assertTrue(events.contains(Event(Sfx.STEAL, null, 1f)))
        assertTrue(events.any { it.haptic == HapticKind.DOUBLE_TICK })
        assertEquals(1, runBlocking { env.ledger.balance.first() })
        assertTrue(runBlocking { env.ledger.all() }.any { it.reason == "steal" && it.amount == -2 })
    }

    @Test
    fun stealReveal_fadesOnItsLayout_thenANewLayoutDoesNot() {
        val vm = vm(Mode.BLITZ)
        runBlocking { repeat(3) { env.ledger.earnNewBest() } }
        frames(vm, 700) // Blitz: 0.6 s flash, then recall
        assertEquals(TileTransition.Flip, ui(vm).tileTransition)
        awaitUi(vm) { it.stealBar == PowerUpState.Available }
        vm.onStealBar()
        vm.onStealUsePeels()
        val revealing = awaitUi(vm) { it.stealSheet == null && it.tiles.any { t -> t.state == TileState.Showing } }
        assertEquals(TileTransition.Fade, revealing.tileTransition)
        frames(vm, 900) // the 0.8 s reveal ends (taps are ignored while it runs)
        vm.onTileDown(4) // wrong (expects 1): new layout, same N
        frames(vm, 1_300)
        assertEquals(Phase.MEMORIZE, ui(vm).phase)
        assertEquals(TileTransition.Flip, ui(vm).tileTransition)
    }

    @Test
    fun kikiDrops_firstClearOf9_opens12_plus5Peels_appPauseDoesNotPause_keepGoingN10() {
        val vm = vm(n = 9)
        tapInOrder(vm, 1..9)
        frames(vm, 600)
        assertEquals(Phase.KIKI_DROPS, ui(vm).phase)
        assertEquals(PlayExit.KikiDrops(Mode.ENDLESS), exits.last())
        vm.onAppPaused() // 12 is on top; nothing to pause
        assertNull(ui(vm).leave)
        vm.onBackFromKikiDrops()
        assertEquals(10, ui(vm).n)
        val peels = runBlocking { withTimeout(5_000) { env.ledger.entries.first { list -> list.any { it.reason == "beat_kiki_endless" } } } }
        assertEquals(5, peels.single { it.reason == "beat_kiki_endless" }.amount)
    }

    @Test
    fun gameOver_lastLife_playsGameOverAndExitsTo11() {
        val vm = vm()
        repeat(3) {
            vm.onTileDown(1)
            vm.onTileDown(4) // wrong
            frames(vm, 1_200)
        }
        assertTrue(events.any { it.sound == Sfx.GAME_OVER })
        assertEquals(PlayExit.GameOver(Mode.ENDLESS), exits.last())
    }
}
