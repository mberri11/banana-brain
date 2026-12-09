package com.simobr.bananabrain.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.modifier.dashedBorder
import com.simobr.bananabrain.core.designsystem.modifier.rounded
import com.simobr.bananabrain.core.designsystem.theme.BananaAlpha
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme

/** Where an icon button sits: on light surfaces (cream) or on the green play field. */
enum class IconButtonTone { OnLight, OnGreen }

/** Icon button: 48 dp circle, 2 dp border, 24 dp icon. Default, pressed, on green. */
@Composable
fun BananaIconButton(
    @DrawableRes icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: IconButtonTone = IconButtonTone.OnLight,
    forcePressed: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val onGreen = tone == IconButtonTone.OnGreen
    val fill = when {
        onGreen -> BananaColors.Cream.copy(alpha = BananaAlpha.onGreenFill)
        pressed || forcePressed -> BananaColors.PressedFill
        else -> BananaColors.Cream
    }
    val border = if (onGreen) BananaColors.Cream.copy(alpha = BananaAlpha.onGreenBorder) else BananaColors.Ink
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(BananaTheme.sizes.iconButton)
            .background(fill, CircleShape)
            .border(BananaTheme.borders.thin, border, CircleShape)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
    ) {
        BananaIcon(
            icon = icon,
            tint = if (onGreen) BananaColors.Cream else BananaColors.Ink,
            size = BananaTheme.sizes.icon,
        )
    }
}

/** Peels chip: coin + balance + plus, opens the Peels sheet. Height 48, full radius. */
@Composable
fun PeelsChip(
    balance: Int,
    accessibilityLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sizes = BananaTheme.sizes
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(sizes.peelsChipGap),
        modifier = modifier
            .height(sizes.iconButton)
            .background(BananaColors.Cream, CircleShape)
            .border(BananaTheme.borders.thin, BananaColors.Ink, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = accessibilityLabel
                role = Role.Button
            }
            .padding(start = sizes.peelsChipPaddingStart, end = sizes.peelsChipPaddingEnd),
    ) {
        BananaArt(R.drawable.peel_coin, Modifier.size(sizes.peelCoinChip))
        Text(balance.toString(), style = BananaTheme.type.peelsCount, color = BananaColors.Ink)
        BananaIcon(R.drawable.ic_plus, tint = BananaColors.Ink, size = sizes.iconSmall)
    }
}

/** Mode chip states from the board. */
enum class ModeChipState { Selected, Default, Locked, Played }

/**
 * Mode chip: height 40, radius 12, 600 15 label. Selected (ink, check), default (cream, ink border),
 * pressed (#F3E4B5), locked (cream 55 %, dashed brown, lock), played (disabled colours, check).
 * [leadingIcon] overrides the state icon (e.g. ic_blitz once Blitz is unlocked);
 * [trailing] holds extras such as the streak badge.
 */
@Composable
fun ModeChip(
    text: String,
    state: ModeChipState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes leadingIcon: Int? = null,
    forcePressed: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    val sizes = BananaTheme.sizes
    val shape = rounded(BananaTheme.radii.chip)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val (fill, content) = when (state) {
        ModeChipState.Selected -> BananaColors.Ink to BananaColors.Cream
        ModeChipState.Default ->
            (if (pressed || forcePressed) BananaColors.PressedFill else BananaColors.Cream) to BananaColors.Ink
        ModeChipState.Locked -> BananaColors.Cream.copy(alpha = BananaAlpha.lockedChipFill) to BananaColors.KikiBrown
        ModeChipState.Played -> BananaColors.DisabledFill to BananaColors.DisabledText
    }
    val outline = when (state) {
        ModeChipState.Selected -> Modifier
        ModeChipState.Default -> Modifier.border(BananaTheme.borders.thin, BananaColors.Ink, shape)
        ModeChipState.Locked -> Modifier.dashedBorder(BananaTheme.borders.thin, BananaColors.KikiBrown, shape)
        ModeChipState.Played -> Modifier.border(BananaTheme.borders.thin, BananaColors.DisabledBorder, shape)
    }
    val icon = leadingIcon ?: when (state) {
        ModeChipState.Selected, ModeChipState.Played -> R.drawable.ic_check
        ModeChipState.Locked -> R.drawable.ic_lock
        ModeChipState.Default -> null
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(sizes.modeChipGap),
        modifier = modifier
            .height(sizes.modeChipHeight)
            .background(fill, shape)
            .then(outline)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = state != ModeChipState.Played,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(start = sizes.modeChipPaddingStart, end = sizes.modeChipPaddingEnd),
    ) {
        if (icon != null) BananaIcon(icon, tint = content, size = sizes.iconSmall)
        Text(text, style = BananaTheme.type.chip, color = content)
        trailing?.invoke()
    }
}
