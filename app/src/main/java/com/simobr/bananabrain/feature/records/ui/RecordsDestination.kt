package com.simobr.bananabrain.feature.records.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.feature.records.state.RecordsViewModel

/** 16 with its ViewModel. The banner slot stays empty until P12 binds AdMob. */
@Composable
fun RecordsDestination(bottomBar: @Composable () -> Unit, onShown: () -> Unit) {
    val vm = hiltViewModel<RecordsViewModel>()
    LaunchedEffect(Unit) { onShown() }
    val state by vm.ui.collectAsStateWithLifecycle()
    val s = state ?: return Box(Modifier.fillMaxSize().background(BananaColors.Cream))
    RecordsScreen(s, onFilter = vm::onFilter, banner = null, bottomBar = bottomBar)
}
