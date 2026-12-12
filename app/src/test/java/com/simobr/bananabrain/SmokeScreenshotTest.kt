package com.simobr.bananabrain

import android.app.Application
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.roborazziSystemPropertyOutputDirectory
import com.simobr.bananabrain.core.audio.Feedback
import com.simobr.bananabrain.core.audio.MusicScene
import com.simobr.bananabrain.core.audio.Sfx
import com.simobr.bananabrain.core.haptics.HapticKind
import com.simobr.bananabrain.core.domain.Logic
import com.simobr.bananabrain.core.domain.economy.Economy
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.feature.home.state.HomeUiMapper
import com.simobr.bananabrain.feature.home.ui.HomeActions
import com.simobr.bananabrain.feature.home.ui.HomeScreen
import com.simobr.bananabrain.shell.MenuContent
import com.simobr.bananabrain.shell.Routes
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Design frame size: 360x800 dp at 3x (xxhdpi) = 1080x2400 px. */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-port-xxhdpi", application = Application::class)
class SmokeScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val silent = object : Feedback {
        override fun uiTap() = Unit
        override fun setMusicScene(scene: MusicScene) = Unit
        override fun setStingPlaying(playing: Boolean) = Unit
        override fun event(sound: Sfx?, haptic: HapticKind?, rate: Float) = Unit
    }

    /** The shell at its start destination: the real 05 HomeScreen (first launch state; its ViewModel needs Hilt). */
    @Test
    fun smoke() {
        val today = LocalDate.of(2026, 12, 11)
        val clock = Clock.fixed(today.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC)
        val home = HomeUiMapper.state(emptyList(), emptyList(), emptyList(), "none", Mode.ENDLESS, today, Logic.rules, Economy(Logic.economy, clock))
        val menu = MenuContent(home = { _, bottomBar, _ -> HomeScreen(home, HomeActions(), bottomBar) })
        composeRule.setContent { BananaBrainRoot(feedback = silent, leaveApp = {}, startRoute = Routes.Home, menu = menu) }
        composeRule.onRoot().captureRoboImage("${roborazziSystemPropertyOutputDirectory()}/_smoke.png")
    }

    /**
     * 00: the system SplashScreen window cannot be captured here, so this draws what
     * Theme.BananaBrain.Starting asks the platform for, from the same resources:
     * windowSplashScreenBackground bb_banana, icon background bb_jungle in a 160 dp circle,
     * the adaptive foreground at 240 dp (spec: circle [100,320 160x160], img [60,280 240x240]).
     * Test-only replica; the real splash is checked on the phone.
     */
    @Test
    fun frame00_splash() {
        composeRule.setContent {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(colorResource(R.color.bb_banana)),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(160.dp)
                        .clip(CircleShape)
                        .background(colorResource(R.color.bb_jungle)),
                ) {
                    Image(
                        painterResource(R.drawable.ic_launcher_foreground),
                        contentDescription = null,
                        modifier = Modifier.requiredSize(240.dp),
                    )
                }
            }
        }
        composeRule.onRoot()
            .captureRoboImage("${roborazziSystemPropertyOutputDirectory()}/00_icon-splash-splashscreen-api.png")
    }
}
