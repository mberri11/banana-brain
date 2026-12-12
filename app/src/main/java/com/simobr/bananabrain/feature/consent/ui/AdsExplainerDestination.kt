package com.simobr.bananabrain.feature.consent.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simobr.bananabrain.feature.consent.state.AdsExplainerNav
import com.simobr.bananabrain.feature.consent.state.AdsExplainerViewModel

/** 03 with its ViewModel. [onNav] = the shell's routes; [onShown] keeps the menu music. */
@Composable
fun AdsExplainerDestination(onNav: (AdsExplainerNav) -> Unit, onShown: () -> Unit) {
    val vm = hiltViewModel<AdsExplainerViewModel>()
    val nav by rememberUpdatedState(onNav)
    LaunchedEffect(Unit) { onShown() }
    LaunchedEffect(vm) { vm.nav.collect { nav(it) } }
    val state by vm.ui.collectAsStateWithLifecycle()
    val s = state ?: return AdsExplainerBlank()
    AdsExplainerScreen(s, onContinue = vm::onContinue)
}
