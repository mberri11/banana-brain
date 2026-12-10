package com.simobr.bananabrain.debug

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.audio.Feedback
import com.simobr.bananabrain.core.audio.MusicScene
import com.simobr.bananabrain.core.designsystem.component.SecondaryButton
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.run.Phase
import com.simobr.bananabrain.core.haptics.Haptics
import com.simobr.bananabrain.feature.play.state.PlayExit
import com.simobr.bananabrain.feature.play.state.PlayRoute
import com.simobr.bananabrain.feature.play.state.PlayUiState
import com.simobr.bananabrain.feature.play.state.TimerSnapshot
import com.simobr.bananabrain.feature.play.ui.PlayDestination
import com.simobr.bananabrain.shell.LocalFeedback
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.isActive

/**
 * Debug only: the real play screen for any mode at any N with a fixed seed, plus an overlay
 * (N, elapsed / allowed recall time, dropped frames). Game over / Leave close it; Kiki drops
 * shows a "Keep going" stand-in for 12 (P07).
 *
 * adb shell am start -n com.simobr.bananabrain/.debug.PlayDebugActivity --es mode ENDLESS --ei n 7 --el seed 42
 */
@AndroidEntryPoint
class PlayDebugActivity : ComponentActivity() {

    @Inject
    lateinit var feedback: Feedback

    @Inject
    lateinit var haptics: Haptics

    override fun onCreate(savedInstanceState: Bundle?) {
        // Same bars as MainActivity: transparent, dark icons, no contrast scrim on the nav bar.
        val bars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
        haptics.attach(window.decorView)
        val route = routeFrom(intent.extras)
        Log.i(TAG, "PlayDebug $route — ${adbCommand(route)}")
        setContent {
            BananaTheme {
                CompositionLocalProvider(LocalFeedback provides feedback) {
                    PlayDestination(
                        route = route,
                        onExit = { exit -> if (exit !is PlayExit.KikiDrops) finish() },
                        onShown = { feedback.setMusicScene(MusicScene.BOARD) },
                        overlay = { state, timer, keepGoing -> DebugOverlay(state, timer, keepGoing) },
                    )
                }
            }
        }
    }

    companion object {
        private const val TAG = "BananaPlayDebug"
        const val EXTRA_MODE = "mode"
        const val EXTRA_N = "n"
        const val EXTRA_SEED = "seed"
        private val PLAYABLE = listOf(Mode.ENDLESS, Mode.BLITZ, Mode.REVERSE)

        fun routeFrom(extras: Bundle?): PlayRoute {
            val mode = extras?.getString(EXTRA_MODE)?.uppercase()
                ?.let { name -> PLAYABLE.firstOrNull { it.name == name } } ?: Mode.ENDLESS
            val n = extras?.takeIf { it.containsKey(EXTRA_N) }?.getInt(EXTRA_N)
            val seed = extras?.takeIf { it.containsKey(EXTRA_SEED) }?.getLong(EXTRA_SEED)
            return PlayRoute(mode, startN = n, seed = seed)
        }

        fun adbCommand(route: PlayRoute): String = buildString {
            append("adb shell am start -n com.simobr.bananabrain/.debug.PlayDebugActivity --es mode ")
            append(route.mode.name)
            route.startN?.let { append(" --ei n ").append(it) }
            route.seed?.let { append(" --el seed ").append(it) }
        }
    }
}

/** N, recall time used / allowed, frames dropped since launch (a frame later than 1.5 refresh intervals). */
@Composable
private fun BoxScope.DebugOverlay(state: PlayUiState, timer: () -> TimerSnapshot, keepGoing: () -> Unit) {
    val spacing = BananaTheme.spacing
    val view = LocalView.current
    var dropped by remember { mutableIntStateOf(0) }
    LaunchedEffect(view) {
        val refreshHz = view.display?.refreshRate?.takeIf { it > 0f } ?: DEFAULT_HZ
        val intervalNs = (NANOS_PER_S / refreshHz).toLong()
        var last = withFrameNanos { it }
        while (isActive) {
            withFrameNanos { now ->
                val late = (now - last).toDouble() / intervalNs
                if (late > LATE_FACTOR) dropped += (late.toInt() - 1).coerceAtLeast(1)
                last = now
            }
        }
    }
    val tenths by remember(timer) {
        derivedStateOf {
            val t = timer()
            ((t.totalMs - t.leftMs) / MS_PER_TENTH) to (t.totalMs / MS_PER_TENTH)
        }
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(spacing.s4),
        horizontalAlignment = Alignment.End,
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .safeDrawingPadding()
            .padding(spacing.s8)
            .background(BananaColors.Ink.copy(alpha = OVERLAY_ALPHA))
            .padding(spacing.s4),
    ) {
        Text(
            stringResource(
                R.string.debug_play_overlay,
                state.n,
                tenths.first / TENTHS,
                tenths.second / TENTHS,
                dropped,
            ),
            style = BananaTheme.type.caption,
            color = BananaColors.Cream,
        )
        if (state.phase == Phase.KIKI_DROPS) {
            SecondaryButton(title = stringResource(R.string.debug_play_keep_going), onClick = keepGoing, icon = null)
        }
    }
}

private const val DEFAULT_HZ = 60f
private const val NANOS_PER_S = 1_000_000_000.0
private const val LATE_FACTOR = 1.5
private const val MS_PER_TENTH = 100L
private const val TENTHS = 10.0
private const val OVERLAY_ALPHA = 0.7f
