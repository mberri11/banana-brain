package com.simobr.bananabrain.feature.modeunlock

import android.app.Application
import android.os.Looper
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.bananabrain.core.audio.Feedback
import com.simobr.bananabrain.core.audio.MusicScene
import com.simobr.bananabrain.core.audio.Sfx
import com.simobr.bananabrain.core.data.DataTestEnv
import com.simobr.bananabrain.core.data.MutableClock
import com.simobr.bananabrain.core.domain.Logic
import com.simobr.bananabrain.core.domain.economy.Purchase
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.haptics.HapticKind
import com.simobr.bananabrain.feature.modeunlock.state.ModeUnlockNav
import com.simobr.bananabrain.feature.modeunlock.state.ModeUnlockUiState
import com.simobr.bananabrain.feature.modeunlock.state.ModeUnlockViewModel
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.ZoneId
import java.time.ZonedDateTime

/** 19: "Unlock" is the P04 spend (one unlock_{mode} row); short → "Get peels" opens 18, writes nothing. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class ModeUnlockViewModelTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val env by lazy {
        DataTestEnv(tmp.root, MutableClock.at(ZonedDateTime.of(2026, 12, 11, 10, 0, 0, 0, ZoneId.of("Africa/Casablanca"))))
    }
    private val events = mutableListOf<Pair<Sfx?, HapticKind?>>()
    private val feedback = object : Feedback {
        override fun uiTap() = Unit
        override fun setMusicScene(scene: MusicScene) = Unit
        override fun setStingPlaying(playing: Boolean) = Unit
        override fun event(sound: Sfx?, haptic: HapticKind?, rate: Float) {
            events += sound to haptic
        }
    }
    private val scope = MainScope()
    private val navs = mutableListOf<ModeUnlockNav>()

    @After
    fun tearDown() {
        scope.cancel()
        env.close()
    }

    private fun vm(mode: Mode): ModeUnlockViewModel {
        val vm = ModeUnlockViewModel(mode, Logic.rules, env.ledger, feedback)
        scope.launch { vm.ui.collect {} }
        scope.launch { vm.nav.collect { navs += it } }
        return vm
    }

    private fun await(vm: ModeUnlockViewModel, cond: (ModeUnlockUiState) -> Boolean): ModeUnlockUiState {
        val end = System.currentTimeMillis() + 5_000
        while (System.currentTimeMillis() < end) {
            shadowOf(Looper.getMainLooper()).idle()
            val s = vm.ui.value
            if (s != null && cond(s)) return s
            Thread.sleep(5)
        }
        throw AssertionError("ui never met the condition; last = ${vm.ui.value}")
    }

    private fun awaitNav(): ModeUnlockNav {
        val end = System.currentTimeMillis() + 5_000
        while (navs.isEmpty() && System.currentTimeMillis() < end) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(5)
        }
        return navs.single()
    }

    private fun rows() = runBlocking { env.ledger.all() }.map { it.amount to it.reason }

    @Test
    fun blitz_23peels_unlock_isOneRow_doubleTickUnlockSound() {
        runBlocking { env.fund(23) }
        val vm = vm(Mode.BLITZ)
        val s = await(vm) { it.balance == 23 }
        assertEquals(10, s.cost)
        assertEquals(600L, s.blitzFlashMs)
        vm.onConfirm()
        assertEquals(ModeUnlockNav.Unlocked(Mode.BLITZ), awaitNav())
        assertEquals(-10 to "unlock_blitz", rows().last())
        assertEquals(13, runBlocking { env.ledger.all() }.sumOf { it.amount })
        assertEquals(Sfx.UNLOCK to HapticKind.DOUBLE_TICK, events.last())
    }

    @Test
    fun blitz_6peels_short4_getPeels_writesNothing() {
        runBlocking { env.fund(6) }
        val vm = vm(Mode.BLITZ)
        assertEquals(4, await(vm) { it.balance == 6 }.shortBy)
        val before = rows()
        vm.onConfirm()
        assertEquals(ModeUnlockNav.Peels, awaitNav())
        assertEquals(before, rows())
        assertTrue(events.isEmpty())
    }

    @Test
    fun reverse_owned_alreadyOwned_noSecondRow() {
        runBlocking {
            env.fund(30)
            env.ledger.spend(Purchase.UnlockMode(Mode.REVERSE))
        }
        val vm = vm(Mode.REVERSE)
        await(vm) { it.balance == 20 }
        vm.onConfirm()
        assertEquals(ModeUnlockNav.Unlocked(Mode.REVERSE), awaitNav())
        assertEquals(1, rows().count { it.second == "unlock_reverse" })
    }

    @Test
    fun notNow_closes() {
        val vm = vm(Mode.REVERSE)
        await(vm) { true }
        vm.onNotNow()
        assertEquals(ModeUnlockNav.Close, awaitNav())
    }
}
