package com.simobr.bananabrain.feature.records.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import com.simobr.bananabrain.core.ads.ui.AnchoredBanner
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.feature.records.state.RecordsViewModel

/** 16 with its ViewModel and the app's one banner: anchored adaptive, above the tabs (LOGIC). */
@Composable
fun RecordsDestination(bottomBar: @Composable () -> Unit, onShown: () -> Unit) {
    val vm = hiltViewModel<RecordsViewModel>()
    LaunchedEffect(Unit) { onShown() }
    val state by vm.ui.collectAsStateWithLifecycle()
    val s = state ?: return Box(Modifier.fillMaxSize().background(BananaColors.Cream))
    RecordsScreen(s, onFilter = vm::onFilter, banner = { AnchoredBanner(it) }, bottomBar = bottomBar)
}
