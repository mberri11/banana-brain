package com.simobr.bananabrain.feature.home.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.feature.home.state.HomeNav
import com.simobr.bananabrain.feature.home.state.HomeViewModel

/** 05 with its ViewModel. [onNav] = the shell's routes; [bottomBar] = the tabs; [onShown] starts the menu music. */
@Composable
fun HomeDestination(onNav: (HomeNav) -> Unit, bottomBar: @Composable () -> Unit, onShown: () -> Unit) {
    val vm = hiltViewModel<HomeViewModel>()
    val nav by rememberUpdatedState(onNav)
    LaunchedEffect(Unit) { onShown() }
    LaunchedEffect(vm) { vm.nav.collect { nav(it) } }
    val state by vm.ui.collectAsStateWithLifecycle()
    // The splash waits only for the settings read: until the ledger, runs, daily rows and unlocks
    // have all emitted, Home is the plain background (no peels, no chips), never default values.
    val s = state ?: return Box(Modifier.fillMaxSize().background(BananaColors.Banana))
    val actions = remember(vm) {
        HomeActions(onPeel = vm::onPeel, onChip = vm::onChip, onPeels = vm::onPeels, onSettings = vm::onSettings)
    }
    HomeScreen(s, actions, bottomBar)
}
