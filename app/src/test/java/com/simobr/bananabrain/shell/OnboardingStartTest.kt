package com.simobr.bananabrain.shell

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.bananabrain.core.audio.Feedback
import com.simobr.bananabrain.core.audio.MusicScene
import com.simobr.bananabrain.core.audio.Sfx
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.core.haptics.HapticKind
import com.simobr.bananabrain.feature.onboarding.state.OnboardingRoute
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** First launch: the graph starts at 01, and Back there is the system's (leave the app, predictive back-to-home). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-port-xxhdpi", application = Application::class)
class OnboardingStartTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun firstLaunch_startsAt01_backLeavesTheApp() {
        lateinit var nav: NavHostController
        val silent = object : Feedback {
            override fun uiTap() = Unit
            override fun setMusicScene(scene: MusicScene) = Unit
            override fun setStingPlaying(playing: Boolean) = Unit
            override fun event(sound: Sfx?, haptic: HapticKind?, rate: Float) = Unit
        }
        rule.setContent {
            BananaTheme(reduceMotion = true) {
                CompositionLocalProvider(LocalFeedback provides silent) {
                    nav = rememberNavController()
                    ShellNavHost(
                        nav,
                        leaveApp = {},
                        onboarding = OnboardingContent(onboarding = { _, _ -> }, tapOne = { _, _ -> }, next = { _, _ -> }),
                        startDestination = OnboardingRoute,
                    )
                }
            }
        }
        rule.waitForIdle()
        assertTrue(nav.currentBackStackEntry?.destination?.hasRoute(OnboardingRoute::class) == true)
        assertFalse(rule.activity.onBackPressedDispatcher.hasEnabledCallbacks())
    }
}
