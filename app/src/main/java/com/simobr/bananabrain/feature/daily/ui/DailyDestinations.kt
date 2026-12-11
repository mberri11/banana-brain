package com.simobr.bananabrain.feature.daily.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.feature.daily.state.DailyDoneRoute
import com.simobr.bananabrain.feature.daily.state.DailyDoneViewModel
import com.simobr.bananabrain.feature.daily.state.DailyIntroRoute
import com.simobr.bananabrain.feature.daily.state.DailyIntroViewModel
import com.simobr.bananabrain.feature.daily.state.DailyNav
import com.simobr.bananabrain.feature.daily.state.DailyResultRoute
import com.simobr.bananabrain.feature.daily.state.DailyResultViewModel
import kotlinx.coroutines.flow.Flow

/*
 * The Daily destinations: ViewModel and navigation events. [onShown] runs each time a screen
 * comes up (music scene). System Back is the shell's (LOGIC Back table: 14 before Start, 15 and
 * 23b → Home, with the predictive animation when Home is right below); the top-bar icon sends
 * [DailyNav.Home]. During the bunch the play screen asks first.
 */

@Composable
private fun CollectNav(nav: Flow<DailyNav>, onNav: (DailyNav) -> Unit, onShown: () -> Unit) {
    val go by rememberUpdatedState(onNav)
    LaunchedEffect(Unit) { onShown() }
    LaunchedEffect(nav) { nav.collect { go(it) } }
}

/** Until the saved data is read: the screen's own background, nothing else. */
@Composable
private fun Loading(color: Color) {
    Box(Modifier.fillMaxSize().background(color))
}

@Composable
fun DailyIntroDestination(route: DailyIntroRoute, onNav: (DailyNav) -> Unit, onShown: () -> Unit) {
    val vm = hiltViewModel<DailyIntroViewModel, DailyIntroViewModel.Factory>(
        key = route.toString(),
        creationCallback = { factory -> factory.create(route) },
    )
    CollectNav(vm.nav, onNav, onShown)
    val state by vm.ui.collectAsStateWithLifecycle()
    val s = state ?: return Loading(BananaColors.Banana)
    DailyIntroScreen(s, onBack = { onNav(DailyNav.Home) }, onStart = vm::onStart)
}

@Composable
fun DailyResultDestination(route: DailyResultRoute, onNav: (DailyNav) -> Unit, onShown: () -> Unit) {
    val vm = hiltViewModel<DailyResultViewModel, DailyResultViewModel.Factory>(
        key = route.toString(),
        creationCallback = { factory -> factory.create(route) },
    )
    CollectNav(vm.nav, onNav, onShown)
    val state by vm.ui.collectAsStateWithLifecycle()
    val s = state ?: return Loading(BananaColors.Cream)
    val share = rememberDailyShare(s.share)
    DailyResultScreen(s, onClose = { onNav(DailyNav.Home) }, onShare = share)
}

@Composable
fun DailyDoneDestination(
    route: DailyDoneRoute,
    onNav: (DailyNav) -> Unit,
    onPlayEndless: () -> Unit,
    onShown: () -> Unit,
) {
    val vm = hiltViewModel<DailyDoneViewModel, DailyDoneViewModel.Factory>(
        key = route.toString(),
        creationCallback = { factory -> factory.create(route) },
    )
    CollectNav(vm.nav, onNav, onShown)
    val state by vm.ui.collectAsStateWithLifecycle()
    val s = state ?: return Loading(BananaColors.Banana)
    val share = rememberDailyShare(s.share)
    DailyDoneScreen(s, onBack = { onNav(DailyNav.Home) }, onShare = share, onPlayEndless = onPlayEndless)
}
