package com.simobr.bananabrain.feature.onboarding

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.audio.Feedback
import com.simobr.bananabrain.core.audio.MusicScene
import com.simobr.bananabrain.core.audio.Sfx
import com.simobr.bananabrain.core.designsystem.component.BananaArt
import com.simobr.bananabrain.core.designsystem.component.KikiOutfit
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.core.domain.Logic
import com.simobr.bananabrain.core.domain.rules.KIKI_BEAT_SCORE
import com.simobr.bananabrain.core.domain.tutorial.Tutorial
import com.simobr.bananabrain.core.domain.tutorial.TutorialEvent
import com.simobr.bananabrain.core.domain.tutorial.TutorialRules
import com.simobr.bananabrain.core.domain.tutorial.TutorialState
import com.simobr.bananabrain.core.haptics.HapticKind
import com.simobr.bananabrain.feature.onboarding.state.OnboardingUiState
import com.simobr.bananabrain.feature.onboarding.state.TutorialUiMapper
import com.simobr.bananabrain.feature.onboarding.ui.OnboardingActions
import com.simobr.bananabrain.feature.onboarding.ui.OnboardingScreen
import com.simobr.bananabrain.feature.onboarding.ui.TutorialActions
import com.simobr.bananabrain.feature.onboarding.ui.TutorialScreen
import com.simobr.bananabrain.shell.LocalFeedback
import com.simobr.bananabrain.testing.ScreenVariant
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 00, 01, 02a, 02b at 360 × 800 dp, 3×; file name = design frame name. 00: the JVM cannot draw
 * the system splash (Theme.SplashScreen), so this is a Compose stand-in at the spec's sizes: the
 * banana window, the adaptive launcher layers at 240 dp seen through the 160 dp circle on jungle.
 * The subclasses record the same frames at 320 dp and font 1.3×.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-port-xxhdpi", application = Application::class)
abstract class OnboardingScreens(private val variant: ScreenVariant) {

    @get:Rule
    val composeRule = createComposeRule()

    private val silent = object : Feedback {
        override fun uiTap() = Unit
        override fun setMusicScene(scene: MusicScene) = Unit
        override fun setStingPlaying(playing: Boolean) = Unit
        override fun event(sound: Sfx?, haptic: HapticKind?, rate: Float) = Unit
    }

    private fun shoot(frame: String, content: @Composable () -> Unit) {
        composeRule.setContent {
            CompositionLocalProvider(LocalFeedback provides silent) {
                BananaTheme(reduceMotion = true) { variant.Wrap(content) }
            }
        }
        composeRule.onRoot().captureRoboImage(variant.path(frame))
    }

    @Composable
    private fun TutorialFrame(t: TutorialState) =
        TutorialScreen(TutorialUiMapper.state(t, KikiOutfit.None, colourBlind = false, startN = Logic.run.startN), TutorialActions())

    @Test
    fun frame00() = shoot("00_icon-splash-splashscreen-api") {
        val sizes = BananaTheme.sizes
        Box(Modifier.fillMaxSize().background(BananaColors.Banana), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(sizes.splashIconCircle).clip(CircleShape).background(BananaColors.Jungle),
                contentAlignment = Alignment.Center,
            ) {
                BananaArt(R.drawable.ic_launcher_background, Modifier.requiredSize(sizes.splashIcon))
                BananaArt(R.drawable.ic_launcher_foreground, Modifier.requiredSize(sizes.splashIcon))
            }
        }
    }

    /** First launch: default look, Kiki's line 9. */
    @Test
    fun frame01() = shoot("01_onboarding-chimps-beat-humans") {
        OnboardingScreen(OnboardingUiState(KikiOutfit.None, KIKI_BEAT_SCORE), OnboardingActions())
    }

    /** The fixed board, all three showing, ring + finger on 1. */
    @Test
    fun frame02a() = shoot("02a_tutorial-board-tap-1") { TutorialFrame(Tutorial.start()) }

    /** 1 peeled, 2 and 3 hidden, the ring on 2 after 4 s without a tap (as drawn). */
    @Test
    fun frame02b() = shoot("02b_tutorial-board-now-2-then-3") {
        TutorialFrame(Tutorial.reduce(Tutorial.afterTapOne(), TutorialEvent.Tick(TutorialRules.HINT_AFTER_MS)).state)
    }
}

class OnboardingScreenshotTest : OnboardingScreens(ScreenVariant.Design)

@Config(qualifiers = ScreenVariant.W320_QUALIFIERS)
class OnboardingScreenshotW320Test : OnboardingScreens(ScreenVariant.W320)

class OnboardingScreenshotFont130Test : OnboardingScreens(ScreenVariant.Font130)
