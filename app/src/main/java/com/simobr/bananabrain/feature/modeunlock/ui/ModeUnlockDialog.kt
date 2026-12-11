package com.simobr.bananabrain.feature.modeunlock.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.component.ModeIconTile
import com.simobr.bananabrain.core.designsystem.component.OverlayDialog
import com.simobr.bananabrain.core.designsystem.component.PeelsOfferContent
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.feature.modeunlock.state.ModeUnlockNav
import com.simobr.bananabrain.feature.modeunlock.state.ModeUnlockUiState
import com.simobr.bananabrain.feature.modeunlock.state.ModeUnlockViewModel
import java.text.NumberFormat

/**
 * 19a / 19b over the screen below: the mode tile, "Unlock Blitz?", what the mode does,
 * "10 peels · you have 23", then Not now / Unlock — or, short, "You need 4 more peels." and
 * Not now / Get peels. Stateless.
 */
@Composable
fun ModeUnlockDialog(state: ModeUnlockUiState, onNotNow: () -> Unit, onConfirm: () -> Unit) {
    val short = state.shortBy > 0
    OverlayDialog(onDismiss = onNotNow) {
        PeelsOfferContent(
            art = { ModeIconTile(if (state.mode == Mode.BLITZ) R.drawable.ic_blitz else R.drawable.ic_reverse) },
            title = stringResource(R.string.unlock_title, modeName(state.mode)),
            body = when (state.mode) {
                Mode.BLITZ -> stringResource(R.string.unlock_body_blitz, seconds(state.blitzFlashMs))
                else -> stringResource(R.string.unlock_body_reverse)
            },
            cost = pluralStringResource(R.plurals.shop_cost_line, state.cost, state.cost, state.balance),
            shortfall = if (short) pluralStringResource(R.plurals.shop_shortfall, state.shortBy, state.shortBy) else null,
            dismissText = stringResource(R.string.unlock_not_now),
            onDismiss = onNotNow,
            confirmText = stringResource(if (short) R.string.unlock_get_peels else R.string.unlock_confirm),
            onConfirm = onConfirm,
        )
    }
}

/** 19 with its ViewModel; [onNav] closes it, opens 18, or reports the unlock. */
@Composable
fun ModeUnlockDestination(mode: Mode, onNav: (ModeUnlockNav) -> Unit) {
    val vm = hiltViewModel<ModeUnlockViewModel, ModeUnlockViewModel.Factory>(
        key = mode.name,
        creationCallback = { factory -> factory.create(mode) },
    )
    val go by rememberUpdatedState(onNav)
    LaunchedEffect(vm) { vm.nav.collect { go(it) } }
    val state by vm.ui.collectAsStateWithLifecycle()
    val s = state ?: return
    ModeUnlockDialog(s, onNotNow = vm::onNotNow, onConfirm = vm::onConfirm)
}

/** 600 ms → "0.6" in the phone's locale. */
@Composable
private fun seconds(ms: Long): String {
    val locale = LocalConfiguration.current.locales[0]
    val format = remember(locale) {
        NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = 1
            maximumFractionDigits = 1
        }
    }
    return format.format(ms / MS_PER_S)
}

@Composable
private fun modeName(mode: Mode): String = stringResource(
    when (mode) {
        Mode.BLITZ -> R.string.mode_blitz
        Mode.REVERSE -> R.string.mode_reverse
        Mode.ENDLESS -> R.string.mode_endless
        Mode.DAILY -> R.string.mode_daily
    },
)

private const val MS_PER_S = 1_000.0
