package com.simobr.bananabrain.core.designsystem

import android.app.Application
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.roborazziSystemPropertyOutputDirectory
import com.simobr.bananabrain.core.designsystem.catalog.ComponentsCatalog
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** One tall image with every component state: 360 dp wide at 3x, window tall enough that nothing is clipped. */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h9000dp-port-xxhdpi", application = Application::class)
class ComponentsSheetTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun componentsSheet() {
        composeRule.setContent {
            BananaTheme(reduceMotion = true) { ComponentsCatalog() }
        }
        composeRule.onRoot().captureRoboImage("${roborazziSystemPropertyOutputDirectory()}/components_sheet.png")
    }
}
