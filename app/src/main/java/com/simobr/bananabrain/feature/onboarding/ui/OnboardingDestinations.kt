package com.simobr.bananabrain.feature.onboarding.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.feature.onboarding.state.OnboardingNav
import com.simobr.bananabrain.feature.onboarding.state.OnboardingViewModel
import com.simobr.bananabrain.feature.onboarding.state.TutorialBoardViewModel
import com.simobr.bananabrain.feature.onboarding.state.TutorialNextViewModel
import com.simobr.bananabrain.feature.onboarding.state.TutorialTapOneViewModel
import kotlinx.coroutines.isActive

/** 01 with its ViewModel. [onNav] = the shell's routes; [onShown] starts the menu music. */
@Composable
fun OnboardingDestination(onNav: (OnboardingNav) -> Unit, onShown: () -> Unit) {
    val vm = hiltViewModel<OnboardingViewModel>()
    val nav by rememberUpdatedState(onNav)
    LaunchedEffect(Unit) { onShown() }
    LaunchedEffect(vm) { vm.nav.collect { nav(it) } }
    val state by vm.ui.collectAsStateWithLifecycle()
    val s = state ?: return Blank(BananaColors.Banana)
    val actions = remember(vm) { OnboardingActions(onSkip = vm::onSkip, onShowMe = vm::onShowMe, onBubblePop = vm::onBubblePop) }
    OnboardingScreen(s, actions)
}

/** 02a with its ViewModel. */
@Composable
fun TutorialTapOneDestination(onNav: (OnboardingNav) -> Unit, onShown: () -> Unit) =
    TutorialDestination(hiltViewModel<TutorialTapOneViewModel>(), revealOnEnter = false, onNav, onShown)

/** 02b with its ViewModel: opens on 02a's last frame, then 1 peels and the rest flip to hidden. */
@Composable
fun TutorialNextDestination(onNav: (OnboardingNav) -> Unit, onShown: () -> Unit) =
    TutorialDestination(hiltViewModel<TutorialNextViewModel>(), revealOnEnter = true, onNav, onShown)

@Composable
private fun TutorialDestination(
    vm: TutorialBoardViewModel,
    revealOnEnter: Boolean,
    onNav: (OnboardingNav) -> Unit,
    onShown: () -> Unit,
) {
    val nav by rememberUpdatedState(onNav)
    LaunchedEffect(Unit) { onShown() }
    LaunchedEffect(vm) { vm.nav.collect { nav(it) } }
    val state by vm.ui.collectAsStateWithLifecycle()
    val s = state ?: return Blank(BananaColors.Jungle)
    // 02b keeps a clock for the 4 s hint and the 1.2 s "You've got it"; 02a has none.
    val ticking = !s.tapOne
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
    val actions = remember(vm) { TutorialActions(onTile = vm::onTile, onSkip = vm::onSkip) }
    TutorialScreen(s, actions, revealOnEnter = revealOnEnter)
}

/** Until the first read: the screen's background, nothing else. */
@Composable
private fun Blank(color: Color) = Box(Modifier.fillMaxSize().background(color))
