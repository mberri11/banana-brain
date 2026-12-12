package com.simobr.bananabrain.feature.shop

import com.simobr.bananabrain.core.ads.RewardedOffer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.fromHtml
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.component.FullScreenAdPlaceholder
import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.simobr.bananabrain.core.audio.Feedback
import com.simobr.bananabrain.core.audio.MusicScene
import com.simobr.bananabrain.core.audio.Sfx
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.core.domain.Logic
import com.simobr.bananabrain.core.domain.economy.Economy
import com.simobr.bananabrain.core.domain.model.LedgerEntry
import com.simobr.bananabrain.core.domain.model.DailyState
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.model.RunResult
import com.simobr.bananabrain.feature.home.state.HomeUiMapper
import com.simobr.bananabrain.feature.home.ui.HomeActions
import com.simobr.bananabrain.feature.home.ui.HomeScreen
import com.simobr.bananabrain.core.haptics.HapticKind
import com.simobr.bananabrain.feature.closet.state.ClosetUiMapper
import com.simobr.bananabrain.feature.closet.ui.ClosetActions
import com.simobr.bananabrain.feature.closet.ui.ClosetScreen
import com.simobr.bananabrain.feature.modeunlock.state.ModeUnlockUiState
import com.simobr.bananabrain.feature.modeunlock.ui.ModeUnlockDialog
import com.simobr.bananabrain.feature.peels.state.PeelsUiMapper
import com.simobr.bananabrain.feature.peels.ui.PeelsSheet
import com.simobr.bananabrain.shell.LocalFeedback
import com.simobr.bananabrain.shell.Tab
import com.simobr.bananabrain.shell.TabsBar
import com.simobr.bananabrain.testing.ScreenVariant
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * 17, 18, 19a, 19b at 360×800 dp, 3×; file name = design frame name; each frame's state from its
 * spec. 18 and 19 sit over a stand-in for Home (P10 builds the real one): the top row and the tabs.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-port-xxhdpi", application = Application::class)
abstract class ShopScreens(private val variant: ScreenVariant) {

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
                BananaTheme(reduceMotion = true) { variant.Wrap(content) }
            }
        }
        composeRule.onRoot().captureRoboImage(variant.path(frame))
    }

    /** The real Home under 18 / 19 (05a's state): best 8 in Endless, a 4-day streak, Blitz / Reverse locked. */
    @Composable
    private fun HomeUnder(balance: Int, overlay: @Composable () -> Unit) {
        val today = LocalDate.now(clock)
        val state = HomeUiMapper.state(
            ledger = listOf(LedgerEntry(balance, "daily_open", at(20, 9, 0))),
            runs = listOf(RunResult(Mode.ENDLESS, 8, 60_000, 0, today.toString())),
            daily = (0L until 4L).map { DailyState(today.minusDays(it).toString(), 5, 60_000, true) },
            equippedOutfit = "none",
            wanted = Mode.ENDLESS,
            today = today,
            rules = Logic.rules,
            economy = economy,
        )
        Box(Modifier.fillMaxSize()) {
            HomeScreen(state, HomeActions()) { TabsBar(Tab.PLAY) {} }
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
        HomeUnder(23) {
            PeelsSheet(PeelsUiMapper.state(peelsLedger, Logic.economy, economy, clock, ad = RewardedOffer.NoAd), onDismiss = {}, onWatchAd = {})
        }
    }

    /** 23a: no rewarded ad (not loaded / failed / no consent / offline): "+3 Watch ad" disabled, "No ad right now"; the snackbar of a tap that just failed. */
    @Test
    fun frame23a() = shoot("23a_edge-no-ad-available") {
        HomeUnder(23) {
            PeelsSheet(
                PeelsUiMapper.state(peelsLedger, Logic.economy, economy, clock, ad = RewardedOffer.NoAd).copy(adSnackbar = true),
                onDismiss = {},
                onWatchAd = {},
            )
        }
    }

    /** 26 peels, one peels ad today already (so +2), 3 of 5 used: 46 s after the last one → "Next ad in 2:14 · 3 of 5 today". */
    private val adLedger = listOf(
        LedgerEntry(23, "daily_open", at(27, 9, 0)),
        LedgerEntry(3, "ad_reward", at(29, 14, 28)),
    )

    /** 23e top: within 3 min of the last rewarded ad (the frame's other button is [frame23eCap]). */
    @Test
    fun frame23e() = shoot("23e_edge-rewarded-cooldown-daily-cap") {
        HomeUnder(23) {
            PeelsSheet(PeelsUiMapper.state(adLedger, Logic.economy, economy, clock, ad = RewardedOffer.Cooldown(134_000L, 3, 5)), onDismiss = {}, onWatchAd = {})
        }
    }

    /** 23e bottom: 5 rewarded ads today. Not a design file name, so design_compare never pairs it. */
    @Test
    fun frame23eCap() = shoot("23e-cap_rewarded-daily-cap-state") {
        HomeUnder(23) {
            PeelsSheet(PeelsUiMapper.state(adLedger, Logic.economy, economy, clock, ad = RewardedOffer.DailyCap(5)), onDismiss = {}, onWatchAd = {})
        }
    }

    /** 23f: Home (05a's state) with the design canvas's "APP-OPEN AD APPEARS HERE" card: Google draws the real ad there. */
    @Test
    fun frame23f() = shoot("23f_edge-app-open-ad-appears-here") {
        HomeUnder(23) {
            FullScreenAdPlaceholder(
                stringResource(R.string.marker_app_open),
                AnnotatedString.fromHtml(stringResource(R.string.marker_app_open_note)),
            )
        }
    }

    @Test
    fun frame19a() = shoot("19a_mode-unlock-dialog-blitz-10-peels") {
        HomeUnder(23) { ModeUnlockDialog(ModeUnlockUiState(Mode.BLITZ, 10, 23, Logic.rules.run.blitzFlashMs), {}, {}) }
    }

    @Test
    fun frame19b() = shoot("19b_mode-unlock-dialog-not-enough-peels") {
        HomeUnder(6) { ModeUnlockDialog(ModeUnlockUiState(Mode.BLITZ, 10, 6, Logic.rules.run.blitzFlashMs), {}, {}) }
    }
}

class ShopScreenshotTest : ShopScreens(ScreenVariant.Design)

@Config(qualifiers = ScreenVariant.W320_QUALIFIERS)
class ShopScreenshotW320Test : ShopScreens(ScreenVariant.W320)

class ShopScreenshotFont130Test : ShopScreens(ScreenVariant.Font130)
