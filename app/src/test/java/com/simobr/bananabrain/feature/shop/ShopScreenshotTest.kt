package com.simobr.bananabrain.feature.shop

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.roborazziSystemPropertyOutputDirectory
import com.simobr.bananabrain.core.audio.Feedback
import com.simobr.bananabrain.core.audio.MusicScene
import com.simobr.bananabrain.core.audio.Sfx
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.core.domain.Logic
import com.simobr.bananabrain.core.domain.economy.Economy
import com.simobr.bananabrain.core.domain.model.LedgerEntry
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.haptics.HapticKind
import com.simobr.bananabrain.feature.closet.state.ClosetUiMapper
import com.simobr.bananabrain.feature.closet.ui.ClosetActions
import com.simobr.bananabrain.feature.closet.ui.ClosetScreen
import com.simobr.bananabrain.feature.modeunlock.state.ModeUnlockUiState
import com.simobr.bananabrain.feature.modeunlock.ui.ModeUnlockDialog
import com.simobr.bananabrain.feature.peels.state.PeelsUiMapper
import com.simobr.bananabrain.feature.peels.ui.PeelsSheet
import com.simobr.bananabrain.shell.LocalFeedback
import com.simobr.bananabrain.shell.PeelsTopBar
import com.simobr.bananabrain.shell.Tab
import com.simobr.bananabrain.shell.TabsBar
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Clock
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * 17, 18, 19a, 19b at 360×800 dp, 3×; file name = design frame name; each frame's state from its
 * spec. 18 and 19 sit over a stand-in for Home (P10 builds the real one): the top row and the tabs.
 */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-port-xxhdpi", application = Application::class)
class ShopScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val zone = ZoneId.of("Africa/Casablanca")
    private val clock = Clock.fixed(ZonedDateTime.of(2026, 11, 29, 14, 30, 0, 0, zone).toInstant(), zone)
    private val economy = Economy(Logic.economy, clock)
    private fun at(day: Int, h: Int, m: Int) = ZonedDateTime.of(2026, 11, day, h, m, 0, 0, zone).toInstant().toEpochMilli()

    private val silent = object : Feedback {
        override fun uiTap() = Unit
        override fun setMusicScene(scene: MusicScene) = Unit
        override fun setStingPlaying(playing: Boolean) = Unit
        override fun event(sound: Sfx?, haptic: HapticKind?, rate: Float) = Unit
    }

    private fun shoot(frame: String, content: @Composable () -> Unit) {
        composeRule.setContent {
            CompositionLocalProvider(LocalFeedback provides silent) {
                BananaTheme(reduceMotion = true) { content() }
            }
        }
        composeRule.onRoot().captureRoboImage("${roborazziSystemPropertyOutputDirectory()}/$frame.png")
    }

    /** Home's frame without its middle (P10): banana, the top row, the tabs. */
    @Composable
    private fun HomeStandIn(balance: Int, overlay: @Composable () -> Unit) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().background(BananaColors.Banana)) {
                PeelsTopBar(balance, onPeels = {}, onSettings = {})
                Spacer(Modifier.weight(1f))
                TabsBar(Tab.PLAY) {}
            }
            overlay()
        }
    }

    /** 23 peels: the Sunglasses and the Crown bought (8 each), the Crown worn. */
    private val closetLedger = listOf(
        LedgerEntry(39, "daily_open", at(20, 9, 0)),
        LedgerEntry(-8, "outfit_sunglasses", at(25, 18, 0)),
        LedgerEntry(-8, "outfit_crown", at(28, 18, 0)),
    )

    /** 23 peels; today: +2 Daily open 08:11, −2 Steal 13:58, +1 New best 14:02. */
    private val peelsLedger = listOf(
        LedgerEntry(22, "daily_open", at(27, 9, 0)),
        LedgerEntry(2, "daily_open", at(29, 8, 11)),
        LedgerEntry(-2, "steal", at(29, 13, 58)),
        LedgerEntry(1, "new_best", at(29, 14, 2)),
    )

    @Test
    fun frame17() = shoot("17_closet-outfits-grid") {
        ClosetScreen(
            ClosetUiMapper.state(closetLedger, "crown", Logic.economy, economy, offerId = null),
            ClosetActions(),
        ) { TabsBar(Tab.CLOSET) {} }
    }

    @Test
    fun frame18() = shoot("18_peels-sheet-balance-earn-watch-ad") {
        HomeStandIn(23) {
            PeelsSheet(PeelsUiMapper.state(peelsLedger, Logic.economy, economy, clock, adAvailable = false), onDismiss = {}, onWatchAd = {})
        }
    }

    @Test
    fun frame19a() = shoot("19a_mode-unlock-dialog-blitz-10-peels") {
        HomeStandIn(23) { ModeUnlockDialog(ModeUnlockUiState(Mode.BLITZ, 10, 23, Logic.rules.run.blitzFlashMs), {}, {}) }
    }

    @Test
    fun frame19b() = shoot("19b_mode-unlock-dialog-not-enough-peels") {
        HomeStandIn(6) { ModeUnlockDialog(ModeUnlockUiState(Mode.BLITZ, 10, 6, Logic.rules.run.blitzFlashMs), {}, {}) }
    }
}
