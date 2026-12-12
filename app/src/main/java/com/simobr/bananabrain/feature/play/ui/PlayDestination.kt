package com.simobr.bananabrain.feature.play.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.feature.play.state.PlayExit
import com.simobr.bananabrain.feature.play.state.PlayRoute
import com.simobr.bananabrain.feature.play.state.PlayUiState
import com.simobr.bananabrain.feature.play.state.PlayViewModel
import com.simobr.bananabrain.feature.play.state.TimerSnapshot
import kotlinx.coroutines.isActive

/**
 * The play destination: its ViewModel, the frame clock, lifecycle and Back.
 * - Time: a withFrameNanos loop (monotonic frame time) while the run needs it, never wall-clock.
 * - ON_PAUSE (Home, recents, a call, split screen, screen off) → PAUSED: 23d on return
 *   (LOGIC "app resumed"). On 11 and 12 nothing runs, so nothing pauses.
 * - Back follows the LOGIC Back table in the ViewModel (11: save → Home, 12: Keep going); no
 *   back preview on play screens (23d).
 * [onShown] runs each time the screen comes up (music scene). [overlay] = debug-only extras.
 */
@Composable
fun PlayDestination(
    route: PlayRoute,
    onExit: (PlayExit) -> Unit,
    onShown: () -> Unit,
    modifier: Modifier = Modifier,
    overlay: (@Composable BoxScope.(PlayUiState, () -> TimerSnapshot) -> Unit)? = null,
) {
    val vm = hiltViewModel<PlayViewModel, PlayViewModel.Factory>(
        key = route.toString(),
        creationCallback = { factory -> factory.create(route) },
    )
    val state by vm.ui.collectAsStateWithLifecycle()
    val timerState = vm.timer.collectAsStateWithLifecycle()
    val timer = remember(timerState) { { timerState.value } }
    val exit by rememberUpdatedState(onExit)

    LaunchedEffect(Unit) { onShown() }
    LaunchedEffect(vm) { vm.exit.collect { exit(it) } }

    PlayLifecycle(onPaused = vm::onAppPaused)

    val ticking = vm.needsFrames(state)
    LaunchedEffect(ticking) {
        if (!ticking) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (isActive) {
            withFrameNanos { now ->
                vm.onFrame(now - last)
                last = now
            }
        }
    }

    BackHandler { vm.onBack() }

    val s = state
    Box(modifier.fillMaxSize().background(BananaColors.Jungle)) {
        if (s != null) {
            PlayScreen(
                state = s,
                timer = timer,
                actions = remember(vm) {
                    PlayActions(
                        onTileDown = vm::onTileDown,
                        onPause = vm::onPause,
                        onKeepPlaying = vm::onKeepPlaying,
                        onLeave = vm::onLeave,
                        onStealBar = vm::onStealBar,
                        onStealUsePeels = vm::onStealUsePeels,
                        onStealWatchAd = vm::onStealWatchAd,
                        onStealDismiss = vm::onStealDismiss,
                        onSecondChancePeels = vm::onSecondChancePeels,
                        onSecondChanceWatchAd = vm::onSecondChanceWatchAd,
                        onPlayAgain = vm::onPlayAgain,
                        onGameOverHome = vm::onGameOverHome,
                        onKeepGoing = vm::onKeepGoing,
                        onAdSnackbarDismiss = vm::onAdSnackbarDismiss,
                    )
                },
            )
            overlay?.invoke(this, s, timer)
        }
    }
}

/**
 * LOGIC "app resumed": the run pauses as soon as the screen loses the foreground (ON_PAUSE, which
 * also comes with calls and split screen), not only when it is hidden (ON_STOP).
 */
@Composable
internal fun PlayLifecycle(onPaused: () -> Unit) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val paused by rememberUpdatedState(onPaused)
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) paused()
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
}
