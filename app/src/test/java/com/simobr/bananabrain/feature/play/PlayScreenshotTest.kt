package com.simobr.bananabrain.feature.play

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.fromHtml
import com.simobr.bananabrain.core.designsystem.component.FullScreenAdPlaceholder
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.component.AdPlaceholder
import com.simobr.bananabrain.core.designsystem.component.TileState
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.core.domain.Logic
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.run.Phase
import com.simobr.bananabrain.core.domain.run.RunState
import com.simobr.bananabrain.feature.play.state.PlayExtras
import com.simobr.bananabrain.feature.play.state.PlayUiState
import com.simobr.bananabrain.feature.play.state.TimerSnapshot
import com.simobr.bananabrain.feature.play.state.toPlayUi
import com.simobr.bananabrain.feature.play.ui.PlayActions
import com.simobr.bananabrain.feature.play.ui.PlayScreen
import com.simobr.bananabrain.testing.ScreenVariant
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 06–12, 23d, 23g–i at 360×800 dp, 3×; file name = design frame name. Each frame's state from its spec. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-port-xxhdpi", application = Application::class)
abstract class PlayScreens(private val variant: ScreenVariant) {

    @get:Rule
    val composeRule = createComposeRule()

    private val rules = Logic.run
    private val total = 11_600L // N = 8 recall time, per the frames' "11.6 s"

    private fun ui(run: RunState, extras: PlayExtras = DesignBoard.extras) = run.toPlayUi(rules, extras)

    private fun timer(leftMs: Long) = TimerSnapshot(leftMs = leftMs, totalMs = total, pinkBelow = rules.pinkBelowFraction)

    private fun shoot(
        frame: String,
        state: PlayUiState,
        leftMs: Long,
        adMarker: (@Composable () -> Unit)? = null,
        overlay: (@Composable () -> Unit)? = null,
    ) {
        val t = timer(leftMs)
        composeRule.setContent {
            BananaTheme(reduceMotion = true) {
                variant.Wrap {
                    Box(Modifier.fillMaxSize()) {
                        PlayScreen(state = state, timer = { t }, actions = PlayActions(), adMarker = adMarker)
                        overlay?.invoke()
                    }
                }
            }
        }
        composeRule.onRoot().captureRoboImage(variant.path(frame))
    }

    @Test
    fun frame06() = shoot("06_play-memorize-n-8-tap-1-to-start", ui(DesignBoard.memorize()), total)

    @Test
    fun frame07() = shoot("07_play-recall-half-eaten-3-peeled-2-lives", ui(DesignBoard.recall()), 5_800)

    @Test
    fun frame08() = shoot("08_play-level-clear-0-6-s", ui(DesignBoard.levelClear()), 3_100)

    @Test
    fun frame09() = shoot("09_play-wrong-tap-splat-life-lost-reveal", ui(DesignBoard.wrongTap()), 4_200)

    @Test
    fun frame10() = shoot(
        "10_steal-his-banana-bottom-sheet",
        ui(DesignBoard.recall().copy(stealSheetOpen = true)),
        5_800,
        adMarker = {
            AdPlaceholder(
                label = stringResource(R.string.marker_rewarded_ad),
                caption = stringResource(R.string.marker_rewarded_ad_steal),
                modifier = Modifier.fillMaxWidth(),
            )
        },
    )

    @Test
    fun frame23d() = shoot("23d_edge-leave-this-run-back-pause-in-a-game", ui(DesignBoard.recall().copy(paused = true)), 5_800)

    @Test
    fun frame23g() = shoot("23g_blitz-flash-0-6-s-no-tap-1", ui(DesignBoard.memorize(Mode.BLITZ)), total)

    @Test
    fun frame23h() = shoot("23h_reverse-memorize-tap-8-to-start", ui(DesignBoard.memorize(Mode.REVERSE)), total)

    /**
     * Source 23i: tiles 1–3 "peeled", 4 "showing", 5–8 "hidden", cb on. In recall a number shows
     * only once peeled, so this is 4's first peel step: [TileState.JustPeeled] (closed art + sticker).
     */
    @Test
    fun frame23i() {
        val base = ui(DesignBoard.recall().copy(peeled = setOf(1, 2, 3, 4), expected = 5), DesignBoard.extras.copy(colourBlind = true))
        val state = base.copy(tiles = base.tiles.map { if (it.number == 4) it.copy(state = TileState.JustPeeled) else it })
        shoot("23i_colour-blind-assist-on-recall", state, 5_800)
    }

    /** 11a: died on 8 (score 7), best 8, 1 min 48 s, Second chance not used, 23 peels, an ad ready. */
    @Test
    fun frame11a() = shoot(
        "11a_game-over-kiki-laughing-second-chance-of",
        ui(DesignBoard.gameOver(score = 7, previousBest = 8, durationMs = 108_000, secondChanceUsed = false)),
        0,
    )

    /** 11b: score 8 beats the best 7 → "Best 8", 2 min 12 s, Second chance already used. */
    @Test
    fun frame11b() = shoot(
        "11b_game-over-new-best-kiki-clapping",
        ui(DesignBoard.gameOver(score = 8, previousBest = 7, durationMs = 132_000, secondChanceUsed = true)),
        0,
    )

    /**
     * 11c: Game over (score 6, best 8, Endless · 1 min 20 s, Second chance used) with the design
     * canvas's "INTERSTITIAL APPEARS HERE" card over it: Google draws the real ad there.
     */
    @Test
    fun frame11c() = shoot(
        "11c_game-over-interstitial-appears-here",
        ui(DesignBoard.gameOver(score = 6, previousBest = 8, durationMs = 80_000, secondChanceUsed = true)),
        0,
        overlay = {
            FullScreenAdPlaceholder(
                stringResource(R.string.marker_interstitial),
                AnnotatedString.fromHtml(stringResource(R.string.marker_interstitial_note)),
            )
        },
    )

    /** 12: first clear of 9 in Endless, everything settled (motion reduced). */
    @Test
    fun frame12() = shoot(
        "12_kiki-drops-his-banana-signature",
        ui(DesignBoard.levelClear().copy(phase = Phase.KIKI_DROPS, n = 9, score = 9, kikiBeatenThisRun = true)),
        3_100,
    )
}

class PlayScreenshotTest : PlayScreens(ScreenVariant.Design)

@Config(qualifiers = ScreenVariant.W320_QUALIFIERS)
class PlayScreenshotW320Test : PlayScreens(ScreenVariant.W320)

class PlayScreenshotFont130Test : PlayScreens(ScreenVariant.Font130)
