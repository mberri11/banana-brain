package com.simobr.bananabrain.feature.menu

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.audio.Feedback
import com.simobr.bananabrain.core.audio.MusicScene
import com.simobr.bananabrain.core.audio.Sfx
import com.simobr.bananabrain.core.designsystem.component.AdPlaceholder
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.core.domain.Logic
import com.simobr.bananabrain.core.domain.economy.Economy
import com.simobr.bananabrain.core.domain.model.DailyState
import com.simobr.bananabrain.core.domain.model.LedgerEntry
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.model.RunResult
import com.simobr.bananabrain.core.domain.model.Settings
import com.simobr.bananabrain.core.domain.stats.ModeStats
import com.simobr.bananabrain.core.domain.stats.Records
import com.simobr.bananabrain.core.domain.stats.RecordsRules
import com.simobr.bananabrain.core.haptics.HapticKind
import com.simobr.bananabrain.feature.about.ui.AboutActions
import com.simobr.bananabrain.feature.about.ui.AboutScreen
import com.simobr.bananabrain.feature.home.state.HomeUiMapper
import com.simobr.bananabrain.feature.home.ui.HomeActions
import com.simobr.bananabrain.feature.home.ui.HomeScreen
import com.simobr.bananabrain.feature.records.state.RecordsUiState
import com.simobr.bananabrain.feature.records.ui.RecordsScreen
import com.simobr.bananabrain.feature.settings.state.SettingsUiState
import com.simobr.bananabrain.feature.settings.ui.ResetDialog
import com.simobr.bananabrain.feature.settings.ui.SettingsActions
import com.simobr.bananabrain.feature.settings.ui.SettingsScreen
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
 * 05a, 05b, 16, 20a, 20b, 21, 23c at 360 × 800 dp, 3×; file name = design frame name; each
 * frame's state from its spec. The subclasses below record the same frames at 320 dp and font 1.3×.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-port-xxhdpi", application = Application::class)
abstract class MenuScreens(private val variant: ScreenVariant) {

    @get:Rule
    val composeRule = createComposeRule()

    private val zone = ZoneId.of("Africa/Casablanca")
    private val clock = Clock.fixed(ZonedDateTime.of(2026, 11, 29, 14, 30, 0, 0, zone).toInstant(), zone)
    private val today = LocalDate.now(clock)
    private val economy = Economy(Logic.economy, clock)
    private val at = ZonedDateTime.of(2026, 11, 20, 9, 0, 0, 0, zone).toInstant().toEpochMilli()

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

    /** [days] Daily days played in a row, ending today. */
    private fun streak(days: Int) = (0 until days).map {
        DailyState(today.minusDays(it.toLong()).toString(), boardsCleared = 5, totalMs = 60_000, completed = true)
    }

    private fun run(mode: Mode, score: Int) = RunResult(mode, score, durationMs = 60_000, livesLeft = 0, dateIso = today.toString())

    @Composable
    private fun home(ledger: List<LedgerEntry>, runs: List<RunResult>, daily: List<DailyState>, outfit: String) {
        val state = HomeUiMapper.state(ledger, runs, daily, outfit, Mode.ENDLESS, today, Logic.rules, economy)
        HomeScreen(state, HomeActions()) { TabsBar(Tab.PLAY) {} }
    }

    /** 23 peels (31 earned − the Sunglasses), best 8 in Endless, a 4-day streak, Blitz / Reverse locked. */
    @Test
    fun frame05a() = shoot("05a_home-best-below-9-kiki-taunts") {
        home(
            listOf(LedgerEntry(31, "daily_open", at), LedgerEntry(-8, "outfit_sunglasses", at)),
            listOf(run(Mode.ENDLESS, 8), run(Mode.ENDLESS, 5)),
            streak(4),
            "sunglasses",
        )
    }

    /** 41 peels, best 11 in Endless, a 12-day streak, Blitz bought, Reverse locked, the Crown worn. */
    @Test
    fun frame05b() = shoot("05b_home-you-beat-him-kiki-grumpy") {
        home(
            listOf(LedgerEntry(59, "daily_open", at), LedgerEntry(-10, "unlock_blitz", at), LedgerEntry(-8, "outfit_crown", at)),
            listOf(run(Mode.ENDLESS, 11), run(Mode.ENDLESS, 9)),
            streak(12),
            "crown",
        )
    }

    /** First launch: today's Daily-open 2 peels, no games, no streak ("New"). */
    @Test
    fun frame23c() = shoot("23c_edge-very-first-launch-home-no-games-yet") {
        home(listOf(LedgerEntry(2, "daily_open", at)), emptyList(), emptyList(), "none")
    }

    /** 16's numbers: Endless 64 games, 6.4, 3, the drawn histogram; best 11 · 5/5 · 7 · –; streak 12 · best 15. */
    @Test
    fun frame16() = shoot("16_records-stats-histogram-banner") {
        val none = ModeStats(0, null, 0, List(RecordsRules.HISTOGRAM_BINS) { 0 })
        val records = Records(
            best = mapOf(Mode.ENDLESS to 11, Mode.DAILY to 5, Mode.BLITZ to 7, Mode.REVERSE to null),
            perMode = mapOf(
                Mode.ENDLESS to ModeStats(64, 6.4, 3, listOf(0, 1, 2, 3, 5, 7, 9, 8, 6, 4, 3, 1, 1, 0, 0)),
                Mode.DAILY to none,
                Mode.BLITZ to none,
                Mode.REVERSE to none,
            ),
            streak = 12,
            bestStreak = 15,
        )
        RecordsScreen(
            RecordsUiState(records, Mode.ENDLESS, Logic.run.kikiLine, Logic.run.dailyBoards.size),
            onFilter = {},
            banner = {
                AdPlaceholder(
                    label = stringResource(R.string.marker_banner_ad),
                    caption = stringResource(R.string.marker_banner_ad_caption),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
        ) { TabsBar(Tab.RECORDS) {} }
    }

    private val settings20 = SettingsUiState(
        settings = Settings(sound = true, music = false, haptics = true, colourBlindAssist = false),
        privacyOptions = true,
        balance = 23,
        streak = 12,
        resetDone = false,
    )

    @Test
    fun frame20a() = shoot("20a_settings") { SettingsScreen(settings20, "1.0.0", SettingsActions()) }

    @Test
    fun frame20b() = shoot("20b_settings-reset-progress-confirm") {
        Box(Modifier.fillMaxSize()) {
            SettingsScreen(settings20, "1.0.0", SettingsActions())
            ResetDialog(settings20.balance, settings20.streak, {}, {})
        }
    }

    /** The frame's version (1.0.0, build 1); the app shows BuildConfig's. Consent row shown (UMP requires it). */
    @Test
    fun frame21() = shoot("21_about-privacy") { AboutScreen("1.0.0", 1, privacyOptions = true, actions = AboutActions()) }
}

class MenuScreenshotTest : MenuScreens(ScreenVariant.Design)

@Config(qualifiers = ScreenVariant.W320_QUALIFIERS)
class MenuScreenshotW320Test : MenuScreens(ScreenVariant.W320)

class MenuScreenshotFont130Test : MenuScreens(ScreenVariant.Font130)
