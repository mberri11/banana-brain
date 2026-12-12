package com.simobr.bananabrain.feature.consent

import android.app.Application
import android.os.Looper
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.bananabrain.core.ads.FakeAdSdk
import com.simobr.bananabrain.core.audio.Feedback
import com.simobr.bananabrain.core.audio.MusicScene
import com.simobr.bananabrain.core.audio.Sfx
import com.simobr.bananabrain.core.data.DataTestEnv
import com.simobr.bananabrain.core.data.MutableClock
import com.simobr.bananabrain.core.haptics.HapticKind
import com.simobr.bananabrain.feature.consent.state.AdsExplainerNav
import com.simobr.bananabrain.feature.consent.state.AdsExplainerViewModel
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

/** 03: no SDK call before Continue; Continue asks consent once, then Home; 03 keeps onboarding active. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class AdsExplainerViewModelTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val env by lazy {
        DataTestEnv(tmp.root, MutableClock.at(ZonedDateTime.of(2026, 12, 12, 10, 0, 0, 0, ZoneId.of("Africa/Casablanca"))))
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
    private val sdk = FakeAdSdk()
    private val scope = MainScope()

    @After
    fun tearDown() {
        scope.cancel()
        env.close()
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    @Test
    fun noSdkCallBeforeContinue_thenConsentOnce_thenHome() {
        runBlocking { env.onboarding.finish() } // Skip / the tutorial's end wrote it before 03
        val vm = AdsExplainerViewModel(env.onboarding, env.unlocks, sdk, feedback)
        val navs = mutableListOf<AdsExplainerNav>()
        scope.launch { vm.nav.collect { navs += it } }
        scope.launch { vm.ui.collect {} }
        idle()
        assertEquals(0, sdk.gatherConsentCalls)
        assertTrue("03 is an onboarding screen: no full-screen ad", env.onboarding.onboardingActive.value)
        vm.onContinue()
        vm.onContinue() // a second tap while asking does nothing
        idle()
        assertEquals(1, sdk.gatherConsentCalls)
        assertEquals(listOf<AdsExplainerNav>(AdsExplainerNav.Home), navs)
        assertEquals(1, taps)
    }
}
