package com.simobr.bananabrain.debug

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.audio.Feedback
import com.simobr.bananabrain.core.audio.MusicScene
import com.simobr.bananabrain.core.data.db.BananaDatabase
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.model.localDateIso
import com.simobr.bananabrain.core.haptics.Haptics
import com.simobr.bananabrain.feature.daily.state.DailyDoneRoute
import com.simobr.bananabrain.feature.daily.state.DailyIntroRoute
import com.simobr.bananabrain.feature.daily.state.DailyNav
import com.simobr.bananabrain.feature.daily.state.DailyResultRoute
import com.simobr.bananabrain.feature.daily.ui.DailyDoneDestination
import com.simobr.bananabrain.feature.daily.ui.DailyIntroDestination
import com.simobr.bananabrain.feature.daily.ui.DailyResultDestination
import com.simobr.bananabrain.feature.play.state.PlayExit
import com.simobr.bananabrain.feature.play.state.PlayRoute
import com.simobr.bananabrain.feature.play.state.PlayUiState
import com.simobr.bananabrain.feature.play.ui.PlayDestination
import com.simobr.bananabrain.shell.LocalFeedback
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/**
 * Debug only: the real Daily Bunch (14 → boards → 12 → 15, or 23b) for any local date, to check
 * that two dates deal different boards and the same date deals the same boards. On a fresh
 * launch it first deletes that date's daily_state and daily_board rows (so the date can be
 * played again; daily_complete +3 is then written again for it). An overlay on the boards shows
 * the date, N and the slots of 1…N. Logcat tag BananaBrain prints the same per board.
 *
 * adb shell am start -n com.simobr.bananabrain/.debug.DailyDebugActivity --es date 2026-12-03
 */
@AndroidEntryPoint
class DailyDebugActivity : ComponentActivity() {

    @Inject
    lateinit var feedback: Feedback

    @Inject
    lateinit var haptics: Haptics

    @Inject
    lateinit var db: BananaDatabase

    @Inject
    lateinit var clock: Clock

    override fun onCreate(savedInstanceState: Bundle?) {
        val bars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
        haptics.attach(window.decorView)
        val date = dateFrom(intent.extras) ?: clock.localDateIso()
        if (savedInstanceState == null) forget(date)
        Log.i(TAG, "DailyDebug $date — ${adbCommand(date)}")
        setContent {
            BananaTheme {
                CompositionLocalProvider(LocalFeedback provides feedback) {
                    DailyDebugFlow(date, feedback, onDone = ::finish)
                }
            }
        }
    }

    /** Deletes [date]'s Daily rows (debug only) so the same date can be dealt again. */
    private fun forget(date: String) = runBlocking(Dispatchers.IO) {
        db.runInTransaction {
            val sql = db.openHelper.writableDatabase
            sql.execSQL("DELETE FROM daily_board WHERE dateIso = ?", arrayOf(date))
            sql.execSQL("DELETE FROM daily_state WHERE dateIso = ?", arrayOf(date))
        }
    }

    companion object {
        private const val TAG = "BananaDailyDebug"
        const val EXTRA_DATE = "date"

        /** "YYYY-MM-DD" from the intent, or null (today) when absent or not a date. */
        fun dateFrom(extras: Bundle?): String? =
            extras?.getString(EXTRA_DATE)?.let { runCatching { LocalDate.parse(it).toString() }.getOrNull() }

        fun adbCommand(date: String): String =
            "adb shell am start -n com.simobr.bananabrain/.debug.DailyDebugActivity --es $EXTRA_DATE $date"
    }
}

private enum class DebugStep { Intro, Play, Result, Done }

/** 14 → the boards → 15 (or 23b), each the real destination, for [date]. Home / close finish. */
@Composable
private fun DailyDebugFlow(date: String, feedback: Feedback, onDone: () -> Unit) {
    var step by rememberSaveable { mutableStateOf(DebugStep.Intro) }
    val onNav: (DailyNav) -> Unit = { nav ->
        step = when (nav) {
            is DailyNav.Start -> DebugStep.Play
            is DailyNav.AlreadyPlayed -> DebugStep.Done
            is DailyNav.NotPlayed -> DebugStep.Intro
            DailyNav.Home -> DebugStep.Done.also { onDone() }
        }
    }
    val menu = { feedback.setMusicScene(MusicScene.MENU) }
    when (step) {
        DebugStep.Intro -> {
            BackHandler { onDone() }
            DailyIntroDestination(DailyIntroRoute(date), onNav, menu)
        }
        DebugStep.Play -> PlayDestination(
            route = PlayRoute(Mode.DAILY, dateIso = date),
            onExit = { exit ->
                step = when (exit) {
                    is PlayExit.DailyResult -> DebugStep.Result
                    is PlayExit.DailyDone -> DebugStep.Done
                    PlayExit.Home -> DebugStep.Intro.also { onDone() }
                }
            },
            onShown = { feedback.setMusicScene(MusicScene.BOARD) },
            overlay = { state, _ -> DailyOverlay(date, state) },
        )
        DebugStep.Result -> {
            BackHandler { onDone() }
            DailyResultDestination(DailyResultRoute(date), onNav, menu)
        }
        DebugStep.Done -> {
            BackHandler { onDone() }
            DailyDoneDestination(DailyDoneRoute(date), onNav, onPlayEndless = onDone, onShown = menu)
        }
    }
}

/** Date, N and the slots of 1…N, top-left under the header (no button there). */
@Composable
private fun BoxScope.DailyOverlay(date: String, state: PlayUiState) {
    if (state.kikiDrops != null) return // 12 stays clean
    val sizes = BananaTheme.sizes
    Box(
        modifier = Modifier
            .align(Alignment.TopStart)
            .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)))
            .padding(
                start = sizes.playHeaderPaddingH,
                top = sizes.playHeaderPaddingTop + sizes.playHeaderHeight + sizes.playHeaderPaddingBottom,
            ),
    ) {
        Text(
            stringResource(R.string.debug_daily_overlay, date, state.n, state.tiles.joinToString(",") { it.tile.slot.toString() }),
            style = BananaTheme.type.caption,
            color = BananaColors.Cream,
            modifier = Modifier
                .background(BananaColors.Ink)
                .padding(horizontal = BananaTheme.spacing.s4),
        )
    }
}
