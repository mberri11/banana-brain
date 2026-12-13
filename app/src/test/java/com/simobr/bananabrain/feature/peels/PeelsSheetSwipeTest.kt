package com.simobr.bananabrain.feature.peels

import com.simobr.bananabrain.core.ads.RewardedOffer
import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.bananabrain.core.designsystem.component.OVERLAY_SHEET_TAG
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.core.domain.Logic
import com.simobr.bananabrain.core.domain.economy.Economy
import com.simobr.bananabrain.feature.peels.state.PeelsUiMapper
import com.simobr.bananabrain.feature.peels.ui.PeelsSheet
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

/** P09 review: 18 closes on a swipe down (as on the scrim and on Back); a swipe up does not. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-port-xxhdpi", application = Application::class)
class PeelsSheetSwipeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val clock = Clock.fixed(Instant.parse("2026-12-11T10:00:00Z"), ZoneOffset.UTC)
    private val state = PeelsUiMapper.state(emptyList(), Logic.economy, Economy(Logic.economy, clock), clock, ad = RewardedOffer.NoAd)

    private fun show(onDismiss: () -> Unit) {
        composeRule.setContent {
            BananaTheme(reduceMotion = true) { PeelsSheet(state, onDismiss = onDismiss, onWatchAd = {}) }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun swipeDown_closesTheSheet() {
        var dismissed = 0
        show { dismissed++ }
        composeRule.onNodeWithTag(OVERLAY_SHEET_TAG).performTouchInput { swipeDown(startY = top + height * 0.05f, endY = top + height * 0.6f) }
        composeRule.waitForIdle()
        assertEquals(1, dismissed)
    }

    @Test
    fun swipeUp_keepsItOpen() {
        var dismissed = 0
        show { dismissed++ }
        composeRule.onNodeWithTag(OVERLAY_SHEET_TAG).performTouchInput { swipeUp() }
        composeRule.waitForIdle()
        assertEquals(0, dismissed)
    }
}
