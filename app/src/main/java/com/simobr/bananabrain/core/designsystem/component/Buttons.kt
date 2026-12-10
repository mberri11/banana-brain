package com.simobr.bananabrain.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.modifier.ChunkySurface
import com.simobr.bananabrain.core.designsystem.modifier.rounded
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme

/**
 * Primary button (pink) · chunky: default, pressed, disabled, loading.
 * Min height 72, radius 22, 3 dp ink border, 5 dp ink offset; label Button XL.
 */
/** Primary button sizes: Large (Home "Peel!", 72 / Luckiest 40), Medium (10 sheet, 60 / 24), Small (23d dialog, 48 / 20, radius 16). */
enum class ButtonSize { Large, Medium, Small }

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    forcePressed: Boolean = false,
    size: ButtonSize = ButtonSize.Large,
    subLabel: String? = null,
) {
    val sizes = BananaTheme.sizes
    val type = BananaTheme.type
    val loadingLabel = stringResource(R.string.ds_loading_ad)
    val minHeight = when (size) {
        ButtonSize.Large -> sizes.primaryButtonMinHeight
        ButtonSize.Medium -> sizes.sheetButtonMinHeight
        ButtonSize.Small -> sizes.smallButtonMinHeight
    }
    val style = when (size) {
        ButtonSize.Large -> type.buttonXl
        ButtonSize.Medium -> type.buttonM
        ButtonSize.Small -> type.buttonS
    }
    val radius = if (size == ButtonSize.Small) BananaTheme.radii.smallButton else BananaTheme.radii.button
    ChunkySurface(
        shape = rounded(radius),
        fill = if (enabled) BananaColors.PinkAction else BananaColors.DisabledFill,
        borderColor = if (enabled) BananaColors.Ink else BananaColors.DisabledBorder,
        shadow = if (enabled) BananaTheme.elevation.chunky else BananaTheme.elevation.flat,
        onClick = if (loading) null else onClick,
        enabled = enabled,
        pressedOverride = forcePressed,
        modifier = modifier
            .defaultMinSize(minHeight = minHeight)
            .semantics { if (loading) stateDescription = loadingLabel },
    ) {
        if (loading) {
            BananaSpinner(color = BananaColors.Ink)
        } else {
            val content = if (enabled) BananaColors.Ink else BananaColors.DisabledText
            // CSS border-box: 16 dp padding inside the 3 dp border (23d "Keep playing" 164 wide).
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(sizes.buttonLabelGap),
                modifier = Modifier.padding(horizontal = sizes.buttonPaddingH + BananaTheme.borders.thick),
            ) {
                Text(
                    text = text,
                    style = style,
                    color = content,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.offset(y = sizes.luckiestOpticalOffset),
                )
                if (subLabel != null) {
                    Text(subLabel, style = type.buttonSubLabel, color = content, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

/** Secondary / ad button states. */
enum class SecondaryButtonState { Default, Loading, Cooldown }

/**
 * Secondary / ad button: white, ink border, chunky. Default ("Watch an ad" + "Free · 2 of 5 today"),
 * loading ad (spinner + "Loading ad…"), cooldown (disabled colours, "Next ad in 2:14").
 */
@Composable
fun SecondaryButton(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subLabel: String? = null,
    @DrawableRes icon: Int? = R.drawable.ic_ad,
    state: SecondaryButtonState = SecondaryButtonState.Default,
    forcePressed: Boolean = false,
) {
    val sizes = BananaTheme.sizes
    val type = BananaTheme.type
    val active = state == SecondaryButtonState.Default
    val cooldown = state == SecondaryButtonState.Cooldown
    val content = if (cooldown) BananaColors.DisabledText else BananaColors.Ink
    ChunkySurface(
        shape = rounded(BananaTheme.radii.button),
        fill = if (cooldown) BananaColors.DisabledFill else BananaColors.White,
        borderColor = if (cooldown) BananaColors.DisabledBorder else BananaColors.Ink,
        shadow = if (cooldown) BananaTheme.elevation.flat else BananaTheme.elevation.chunky,
        onClick = if (active) onClick else null,
        enabled = active,
        pressedOverride = forcePressed,
        modifier = modifier.defaultMinSize(minHeight = sizes.secondaryButtonMinHeight),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(sizes.buttonGap),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = sizes.buttonPaddingH + BananaTheme.borders.thick),
        ) {
            if (state == SecondaryButtonState.Loading) {
                BananaSpinner(color = BananaColors.Ink)
                Text(stringResource(R.string.ds_loading_ad), style = type.buttonLoading, color = BananaColors.Ink)
            } else {
                if (icon != null) BananaIcon(icon, tint = content, size = sizes.iconAd)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(sizes.buttonLabelGap),
                ) {
                    Text(
                        text = title,
                        style = type.title,
                        color = content,
                        modifier = Modifier.offset(y = sizes.luckiestOpticalOffset),
                    )
                    if (subLabel != null) {
                        Text(subLabel, style = type.buttonSubLabel, color = content, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

/** Text button ("Not now"): 600 16 ink, min height 48. */
@Composable
fun BananaTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sizes = BananaTheme.sizes
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minHeight = sizes.textButtonMinHeight)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = sizes.textButtonPaddingH),
    ) {
        Text(text, style = BananaTheme.type.textButton, color = BananaColors.Ink)
    }
}
