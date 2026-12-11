package com.simobr.bananabrain.feature.daily

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.feature.daily.ui.DailyDoneScreen
import com.simobr.bananabrain.feature.daily.ui.DailyIntroScreen
import com.simobr.bananabrain.feature.daily.ui.DailyResultScreen
import com.simobr.bananabrain.testing.ScreenVariant
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 14, 15, 23b at 360×800 dp, 3×; file name = design frame name; each frame's state from its spec. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-port-xxhdpi", application = Application::class)
abstract class DailyScreens(private val variant: ScreenVariant) {

    @get:Rule
    val composeRule = createComposeRule()

    private fun shoot(frame: String, content: @Composable () -> Unit) {
        composeRule.setContent { BananaTheme(reduceMotion = true) { variant.Wrap(content) } }
        composeRule.onRoot().captureRoboImage(variant.path(frame))
    }

    @Test
    fun frame14() = shoot("14_daily-bunch-intro") { DailyIntroScreen(DailyFixtures.intro(), onBack = {}, onStart = {}) }

    @Test
    fun frame15() = shoot("15_daily-bunch-result-streak") { DailyResultScreen(DailyFixtures.result(), onClose = {}, onShare = {}) }

    @Test
    fun frame23b() = shoot("23b_edge-daily-already-played") {
        DailyDoneScreen(DailyFixtures.done(), onBack = {}, onShare = {}, onPlayEndless = {})
    }
}

class DailyScreenshotTest : DailyScreens(ScreenVariant.Design)

@Config(qualifiers = ScreenVariant.W320_QUALIFIERS)
class DailyScreenshotW320Test : DailyScreens(ScreenVariant.W320)

class DailyScreenshotFont130Test : DailyScreens(ScreenVariant.Font130)
