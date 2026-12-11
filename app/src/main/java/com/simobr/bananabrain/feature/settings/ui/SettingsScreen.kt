package com.simobr.bananabrain.feature.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.component.BananaIcon
import com.simobr.bananabrain.core.designsystem.component.BananaListRow
import com.simobr.bananabrain.core.designsystem.component.BananaSnackbar
import com.simobr.bananabrain.core.designsystem.component.BananaSwitch
import com.simobr.bananabrain.core.designsystem.component.BananaTextButton
import com.simobr.bananabrain.core.designsystem.component.DangerButton
import com.simobr.bananabrain.core.designsystem.component.ListDivider
import com.simobr.bananabrain.core.designsystem.component.OverlayDialog
import com.simobr.bananabrain.core.designsystem.component.ScreenTopBar
import com.simobr.bananabrain.core.designsystem.component.SettingsSection
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaMotion
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.feature.settings.state.SettingsUiState
import com.simobr.bananabrain.feature.settings.state.Toggle
import kotlinx.coroutines.delay

/** What the Settings rows do. */
class SettingsActions(
    val onBack: () -> Unit = {},
    val onToggle: (Toggle, Boolean) -> Unit = { _, _ -> },
    val onReplayTutorial: () -> Unit = {},
    val onPrivacy: () -> Unit = {},
    val onAbout: () -> Unit = {},
    val onReset: () -> Unit = {},
    val onSnackbarGone: () -> Unit = {},
)

/**
 * 20a Settings: Game (sound, music, haptics, colour-blind assist), Help (replay tutorial), Privacy
 * (privacy & consent, only when UMP requires it; About Banana Brain · version), Reset progress.
 * "Progress reset." shows 4 s after a reset. Scrolls when it does not fit.
 */
@Composable
fun SettingsScreen(state: SettingsUiState, versionName: String, actions: SettingsActions) {
    val s = state.settings
    Box(Modifier.fillMaxSize().background(BananaColors.Cream)) {
        Column(Modifier.fillMaxSize()) {
            Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars.union(WindowInsets(top = BananaTheme.spacing.safeTop))))
            ScreenTopBar(stringResource(R.string.settings_title), R.drawable.ic_back, stringResource(R.string.cd_back), actions.onBack)
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            ) {
                SettingsSection(stringResource(R.string.settings_section_game))
                SwitchRow(R.drawable.ic_sound, stringResource(R.string.settings_sound), null, s.sound) { actions.onToggle(Toggle.SOUND, it) }
                SwitchRow(R.drawable.ic_music, stringResource(R.string.settings_music), null, s.music) { actions.onToggle(Toggle.MUSIC, it) }
                SwitchRow(
                    R.drawable.ic_haptics,
                    stringResource(R.string.settings_haptics),
                    stringResource(R.string.settings_haptics_sub),
                    s.haptics,
                ) { actions.onToggle(Toggle.HAPTICS, it) }
                SwitchRow(
                    R.drawable.ic_eye,
                    stringResource(R.string.settings_colour_blind),
                    stringResource(R.string.settings_colour_blind_sub),
                    s.colourBlindAssist,
                ) { actions.onToggle(Toggle.COLOUR_BLIND, it) }
                SettingsSection(stringResource(R.string.settings_section_help))
                LinkRow(R.drawable.ic_hint, stringResource(R.string.settings_replay_tutorial), null, R.drawable.ic_chevron, actions.onReplayTutorial)
                SettingsSection(stringResource(R.string.settings_section_privacy))
                if (state.privacyOptions) {
                    LinkRow(
                        R.drawable.ic_shield,
                        stringResource(R.string.settings_privacy),
                        stringResource(R.string.settings_privacy_sub),
                        R.drawable.ic_external,
                        actions.onPrivacy,
                    )
                }
                LinkRow(
                    R.drawable.ic_info,
                    stringResource(R.string.settings_about),
                    stringResource(R.string.settings_version, versionName),
                    R.drawable.ic_chevron,
                    actions.onAbout,
                )
                ListDivider()
                BananaListRow(
                    icon = R.drawable.ic_reset,
                    title = stringResource(R.string.settings_reset),
                    subtitle = stringResource(R.string.settings_reset_sub),
                    onClick = actions.onReset,
                    titleColor = BananaColors.ErrorInk,
                    iconTint = BananaColors.ErrorInk,
                )
                Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars.union(WindowInsets(bottom = BananaTheme.spacing.safeBottom))))
            }
        }
        if (state.resetDone) {
            LaunchedEffect(Unit) {
                delay(BananaMotion.SNACKBAR_MS)
                actions.onSnackbarGone()
            }
            BananaSnackbar(
                stringResource(R.string.settings_reset_done),
                Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                    .padding(BananaTheme.spacing.s12),
            )
        }
    }
}

/** A switch row: the whole row toggles (48 dp+ target); tick in the ViewModel. */
@Composable
private fun SwitchRow(icon: Int, title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    BananaListRow(
        icon = icon,
        title = title,
        subtitle = subtitle,
        minHeight = if (subtitle == null) BananaTheme.sizes.listRowMinHeightSingle else BananaTheme.sizes.listRowMinHeight,
        modifier = Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
        trailing = { BananaSwitch(checked = checked, onCheckedChange = null) },
    )
}

@Composable
private fun LinkRow(icon: Int, title: String, subtitle: String?, trailingIcon: Int?, onClick: () -> Unit) {
    BananaListRow(
        icon = icon,
        title = title,
        subtitle = subtitle,
        onClick = onClick,
        minHeight = if (subtitle == null) BananaTheme.sizes.listRowMinHeightSingle else BananaTheme.sizes.listRowMinHeight,
        trailing = trailingIcon?.let { { BananaIcon(it, tint = BananaColors.Ink, size = BananaTheme.sizes.icon) } },
    )
}

/**
 * 20b over Settings: reset icon (error ink, 32), "Reset all progress?", what goes (this
 * player's peels and streak), Cancel / Reset. The card sits 220 dp from the top, as the frame.
 */
@Composable
fun ResetDialog(balance: Int, streak: Int, onCancel: () -> Unit, onReset: () -> Unit) {
    val sizes = BananaTheme.sizes
    val type = BananaTheme.type
    OverlayDialog(onDismiss = onCancel, top = sizes.resetDialogTop) {
        BananaIcon(R.drawable.ic_reset, tint = BananaColors.ErrorInk, size = sizes.resetDialogIcon)
        Text(stringResource(R.string.settings_reset_title), style = type.dialogTitle, color = BananaColors.Ink, textAlign = TextAlign.Center)
        Text(
            stringResource(
                R.string.settings_reset_body,
                pluralStringResource(R.plurals.settings_reset_peels, balance, balance),
                pluralStringResource(R.plurals.settings_reset_streak, streak, streak),
            ),
            style = type.dialogBody,
            color = BananaColors.Ink,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(sizes.dialogButtonGap, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            BananaTextButton(stringResource(R.string.settings_reset_cancel), onCancel)
            DangerButton(stringResource(R.string.settings_reset_confirm), onReset)
        }
    }
}
