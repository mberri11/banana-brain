package com.simobr.bananabrain.feature.consent

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.component.ConsentFormPlaceholder
import com.simobr.bananabrain.core.designsystem.component.KikiOutfit
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.feature.consent.state.AdsExplainerUiState
import com.simobr.bananabrain.feature.consent.ui.AdsExplainerScreen
import com.simobr.bananabrain.testing.ScreenVariant
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 03 and 04 at 360 × 800 dp, 3×; file name = design frame name. 04 is Google's UMP form over 03:
 * the app draws 03 only (Continue waiting while consent is asked); the test adds the design
 * canvas's "GOOGLE UMP CONSENT FORM APPEARS HERE" stand-in on top. Subclasses: 320 dp, font 1.3×.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-port-xxhdpi", application = Application::class)
abstract class ConsentScreens(private val variant: ScreenVariant) {

    @get:Rule
    val composeRule = createComposeRule()

    private fun shoot(frame: String, content: @Composable () -> Unit) {
        composeRule.setContent { BananaTheme(reduceMotion = true) { variant.Wrap(content) } }
        composeRule.onRoot().captureRoboImage(variant.path(frame))
    }

    /** First launch: the default look. */
    @Test
    fun frame03() = shoot("03_ads-explainer-before-consent") {
        AdsExplainerScreen(AdsExplainerUiState(KikiOutfit.None, busy = false), onContinue = {})
    }

    @Test
    fun frame04() = shoot("04_ump-consent-google-s-form-over-03") {
        Box(Modifier.fillMaxSize()) {
            AdsExplainerScreen(AdsExplainerUiState(KikiOutfit.None, busy = true), onContinue = {})
            ConsentFormPlaceholder(stringResource(R.string.marker_consent_form), stringResource(R.string.marker_consent_note))
        }
    }
}

class ConsentScreenshotTest : ConsentScreens(ScreenVariant.Design)

@Config(qualifiers = ScreenVariant.W320_QUALIFIERS)
class ConsentScreenshotW320Test : ConsentScreens(ScreenVariant.W320)

class ConsentScreenshotFont130Test : ConsentScreens(ScreenVariant.Font130)
