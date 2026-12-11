package com.simobr.bananabrain.feature.peels.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simobr.bananabrain.feature.peels.state.PeelsSheetViewModel

/** 18 with its ViewModel. Back / the scrim → [onDismiss]. "Watch ad" does nothing until P12. */
@Composable
fun PeelsSheetDestination(onDismiss: () -> Unit) {
    val vm = hiltViewModel<PeelsSheetViewModel>()
    val state by vm.ui.collectAsStateWithLifecycle()
    val s = state ?: return
    PeelsSheet(s, onDismiss = onDismiss, onWatchAd = {})
}
