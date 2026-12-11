package com.simobr.bananabrain.feature.settings

import android.app.Application
import android.os.Looper
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.bananabrain.core.ads.StubAdGate
import com.simobr.bananabrain.core.audio.Feedback
import com.simobr.bananabrain.core.audio.MusicScene
import com.simobr.bananabrain.core.audio.Sfx
import com.simobr.bananabrain.core.data.DataTestEnv
import com.simobr.bananabrain.core.data.MutableClock
import com.simobr.bananabrain.core.domain.model.Settings
import com.simobr.bananabrain.core.haptics.HapticKind
import com.simobr.bananabrain.feature.settings.state.SettingsUiState
import com.simobr.bananabrain.feature.settings.state.SettingsViewModel
import com.simobr.bananabrain.feature.settings.state.Toggle
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.ZoneId
import java.time.ZonedDateTime

/** 20a switches write Settings (DataStore); 20b Reset = the P04 reset (settings and ad pacing kept). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class SettingsViewModelTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val env by lazy {
        DataTestEnv(tmp.root, MutableClock.at(ZonedDateTime.of(2026, 12, 11, 10, 0, 0, 0, ZoneId.of("Africa/Casablanca"))))
    }

    /** What happened, in order: "tick", "heavy", "tap", or "write:<settings>" when a tick fires. */
    private val log = mutableListOf<String>()
    private val feedback = object : Feedback {
        override fun uiTap() {
            log += "tap"
        }
        override fun setMusicScene(scene: MusicScene) = Unit
        override fun setStingPlaying(playing: Boolean) = Unit
        override fun event(sound: Sfx?, haptic: HapticKind?, rate: Float) {
            // The real Haptics reads Settings.current at this moment: record what it would see.
            log += "${haptic?.name?.lowercase()} haptics=${env.settings.current.value.haptics}"
        }
    }
    private val scope = MainScope()

    @After
    fun tearDown() {
        scope.cancel()
        env.close()
    }

    private fun vm(): SettingsViewModel {
        val vm = SettingsViewModel(env.settings, env.ledger, env.daily, StubAdGate(), env.reset, feedback, env.clock)
        scope.launch { vm.ui.collect {} }
        await(vm) { true }
        return vm
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun await(vm: SettingsViewModel, cond: (SettingsUiState) -> Boolean): SettingsUiState {
        val end = System.currentTimeMillis() + 5_000
        while (System.currentTimeMillis() < end) {
            idle()
            val s = vm.ui.value
            if (s != null && cond(s)) return s
            Thread.sleep(5)
        }
        throw AssertionError("ui never met the condition; last = ${vm.ui.value}")
    }

    private fun stored(): Settings = runBlocking { env.settings.settings.first() }

    @Test
    fun eachSwitch_writesTheStore() {
        val vm = vm()
        vm.onToggle(Toggle.SOUND, false)
        await(vm) { !it.settings.sound }
        vm.onToggle(Toggle.MUSIC, false)
        await(vm) { !it.settings.music }
        vm.onToggle(Toggle.COLOUR_BLIND, true)
        await(vm) { it.settings.colourBlindAssist }
        vm.onToggle(Toggle.HAPTICS, false)
        await(vm) { !it.settings.haptics }
        assertEquals(Settings(sound = false, music = false, haptics = false, colourBlindAssist = true), stored())
    }

    @Test
    fun hapticsSwitch_writesFirst_soOffGivesNoTick_onTicks() {
        val vm = vm()
        vm.onToggle(Toggle.HAPTICS, false)
        await(vm) { !it.settings.haptics }
        idle()
        assertEquals(listOf("tick haptics=false"), log) // Haptics drops it: haptics are now off
        vm.onToggle(Toggle.HAPTICS, true)
        await(vm) { it.settings.haptics }
        val end = System.currentTimeMillis() + 2_000
        while (log.size < 2 && System.currentTimeMillis() < end) idle()
        assertEquals("tick haptics=true", log.last())
    }

    @Test
    fun reset_clearsProgress_keepsSettings_showsTheSnackbarFlag() {
        runBlocking { env.fund(5) }
        val vm = vm()
        vm.onToggle(Toggle.MUSIC, false)
        await(vm) { !it.settings.music && it.balance == 5 }
        var closed = false
        vm.onReset { closed = true }
        val s = await(vm) { it.resetDone }
        assertTrue(closed)
        assertEquals(0, s.balance)
        assertFalse(stored().music)
        assertEquals("heavy haptics=true", log.first { it.startsWith("heavy") })
        vm.onSnackbarGone()
        assertFalse(await(vm) { !it.resetDone }.resetDone)
    }
}
