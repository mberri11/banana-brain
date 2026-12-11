package com.simobr.bananabrain.feature.closet.ui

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
import com.simobr.bananabrain.feature.closet.state.ClosetNav
import com.simobr.bananabrain.feature.closet.state.ClosetViewModel

/**
 * 17 with its ViewModel. [onPeels] opens 18 (the chip, or "Get peels"); [bottomBar] = the tabs.
 * Back on 17 is the shell's (→ Play tab); with the buy dialog open, Back closes the dialog.
 */
@Composable
fun ClosetDestination(onPeels: () -> Unit, bottomBar: @Composable () -> Unit, onShown: () -> Unit) {
    val vm = hiltViewModel<ClosetViewModel>()
    val peels by rememberUpdatedState(onPeels)
    LaunchedEffect(Unit) { onShown() }
    LaunchedEffect(vm) { vm.nav.collect { if (it == ClosetNav.Peels) peels() } }
    val state by vm.ui.collectAsStateWithLifecycle()
    val s = state ?: return Box(Modifier.fillMaxSize().background(BananaColors.Banana))
    val actions = remember(vm) {
        ClosetActions(
            onCard = vm::onCard,
            onPeels = { peels() },
            onBuy = vm::onBuy,
            onGetPeels = vm::onGetPeels,
            onDismissOffer = vm::onDismissOffer,
        )
    }
    ClosetScreen(s, actions, bottomBar)
}
