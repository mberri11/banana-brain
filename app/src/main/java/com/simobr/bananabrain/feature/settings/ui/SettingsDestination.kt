package com.simobr.bananabrain.feature.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simobr.bananabrain.BuildConfig
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.feature.settings.state.SettingsViewModel

/** Where Settings sends the player (the shell maps these to routes). */
class SettingsNav(
    val back: () -> Unit,
    val replayTutorial: () -> Unit,
    val about: () -> Unit,
    val reset: () -> Unit,
)

/** 20a with its ViewModel. */
@Composable
fun SettingsDestination(nav: SettingsNav, onShown: () -> Unit) {
    val vm = hiltViewModel<SettingsViewModel>()
    LaunchedEffect(Unit) { onShown() }
    val state by vm.ui.collectAsStateWithLifecycle()
    val s = state ?: return Box(Modifier.fillMaxSize().background(BananaColors.Cream))
    SettingsScreen(
        s,
        BuildConfig.VERSION_NAME,
        SettingsActions(
            onBack = {
                vm.onRow()
                nav.back()
            },
            onToggle = vm::onToggle,
            onReplayTutorial = {
                vm.onRow()
                nav.replayTutorial()
            },
            onPrivacy = vm::onPrivacyOptions,
            onAbout = {
                vm.onRow()
                nav.about()
            },
            onReset = {
                vm.onRow()
                nav.reset()
            },
            onSnackbarGone = vm::onSnackbarGone,
        ),
    )
}

/**
 * 20b over 20a. It shares Settings' ViewModel ([settingsEntry] = 20a's back-stack entry), so
 * "Progress reset." shows on 20a once the dialog closes. Back / scrim / Cancel → [onClose].
 */
@Composable
fun ResetConfirmDestination(settingsEntry: ViewModelStoreOwner, onClose: () -> Unit) {
    val vm = hiltViewModel<SettingsViewModel>(settingsEntry)
    val state by vm.ui.collectAsStateWithLifecycle()
    val s = state ?: return
    ResetDialog(
        balance = s.balance,
        streak = s.streak,
        onCancel = {
            vm.onRow()
            onClose()
        },
        onReset = { vm.onReset(onClose) },
    )
}
