package com.simobr.bananabrain.feature.home

import android.app.Application
import android.os.Looper
import androidx.lifecycle.SavedStateHandle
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
import com.simobr.bananabrain.feature.home.state.ChipLook
import com.simobr.bananabrain.feature.home.state.HomeNav
import com.simobr.bananabrain.feature.home.state.HomeUiState
import com.simobr.bananabrain.feature.home.state.HomeViewModel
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

/** 05: chips from the ledger; a locked chip opens 19; after 19 unlocks, Home selects the new mode. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class HomeViewModelTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val env by lazy {
        DataTestEnv(tmp.root, MutableClock.at(ZonedDateTime.of(2026, 12, 11, 10, 0, 0, 0, ZoneId.of("Africa/Casablanca"))))
    }
    private var taps = 0
    private val feedback = object : Feedback {
        override fun uiTap() {
            taps++
        }
        override fun setMusicScene(scene: MusicScene) = Unit
        override fun setStingPlaying(playing: Boolean) = Unit
        override fun event(sound: Sfx?, haptic: HapticKind?, rate: Float) = Unit
    }
    private val scope = MainScope()
    private val navs = mutableListOf<HomeNav>()
    private val handle = SavedStateHandle()

    @After
    fun tearDown() {
        scope.cancel()
        env.close()
    }

    private fun vm(): HomeViewModel {
        val vm = HomeViewModel(handle, Logic.rules, env.ledger, env.runs, env.daily, env.unlocks, env.economy, env.clock, feedback)
        scope.launch { vm.ui.collect {} }
        scope.launch { vm.nav.collect { navs += it } }
        await(vm) { true }
        return vm
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun await(vm: HomeViewModel, cond: (HomeUiState) -> Boolean): HomeUiState {
        val end = System.currentTimeMillis() + 5_000
        while (System.currentTimeMillis() < end) {
            idle()
            val s = vm.ui.value
            if (s != null && cond(s)) return s
            Thread.sleep(5)
        }
        throw AssertionError("ui never met the condition; last = ${vm.ui.value}")
    }

    @Test
    fun lockedChip_opens19_dailyChip_opens14_peel_playsTheSelectedMode() {
        val vm = vm()
        vm.onChip(Mode.BLITZ)
        vm.onChip(Mode.DAILY)
        vm.onPeel()
        idle()
        assertEquals(listOf(HomeNav.Unlock(Mode.BLITZ), HomeNav.Daily, HomeNav.Play(Mode.ENDLESS)), navs)
        assertEquals(3, taps)
    }

    /**
     * The splash no longer waits for the ledger or unlocks: Home is null (plain background) until
     * its first real state, and that first state already has the ledger's balance and unlocks.
     */
    @Test
    fun firstComposedState_isNeverZeroPeels_orALockedChipTheLedgerUnlocks() {
        runBlocking {
            env.fund(15)
            env.ledger.spend(Purchase.UnlockMode(Mode.BLITZ))
        }
        val vm = HomeViewModel(handle, Logic.rules, env.ledger, env.runs, env.daily, env.unlocks, env.economy, env.clock, feedback)
        assertEquals(null, vm.ui.value)
        val seen = mutableListOf<HomeUiState?>()
        scope.launch { vm.ui.collect { seen += it } }
        await(vm) { true }
        val first = seen.first { it != null }!!
        assertEquals(5, first.balance)
        assertEquals(ChipLook.Default, first.chips.first { it.mode == Mode.BLITZ }.look)
        assertEquals(ChipLook.Locked, first.chips.first { it.mode == Mode.REVERSE }.look)
        // Every state before it was null: nothing drawn but the background.
        assertTrue(seen.takeWhile { it !== first }.all { it == null })
    }

    @Test
    fun afterAnUnlock_theShellsKey_selectsTheNewMode_andPeelPlaysIt() {
        runBlocking { env.fund(10) }
        val vm = vm()
        await(vm) { it.balance == 10 }
        runBlocking { env.ledger.spend(Purchase.UnlockMode(Mode.REVERSE)) }
        handle[HomeViewModel.KEY_SELECTED] = Mode.REVERSE.name // what the shell writes on ModeUnlockNav.Unlocked
        val s = await(vm) { it.selected == Mode.REVERSE }
        assertEquals(0, s.balance)
        vm.onPeel()
        idle()
        assertEquals(HomeNav.Play(Mode.REVERSE), navs.last())
    }
}
