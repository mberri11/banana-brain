package com.simobr.bananabrain.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.simobr.bananabrain.core.designsystem.modifier.rounded
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme

/*
 * Settings pieces (20a / 20b / 21), from the specs and design/source (Screens 20, 21).
 */

/** Section header ("Game"): 600 14 jungle, padding 16 16 4. */
@Composable
fun SettingsSection(text: String, modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    Text(
        text,
        style = BananaTheme.type.settingsSection,
        color = BananaColors.Jungle,
        modifier = modifier
            .fillMaxWidth()
            .semantics { heading() }
            .padding(
                start = sizes.settingsSectionH,
                end = sizes.settingsSectionH,
                top = sizes.settingsSectionTop,
                bottom = sizes.settingsSectionBottom,
            ),
    )
}

/** 1 dp divider, 8 dp above and below, 16 dp from each side. */
@Composable
fun ListDivider(modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    Box(
        modifier
            .fillMaxWidth()
            .padding(horizontal = sizes.dividerMarginH, vertical = sizes.dividerMarginV)
            .height(sizes.dividerThickness)
            .background(BananaColors.Divider),
    )
}

/** Destructive dialog button ("Reset"): error ink, radius 16, min 48, padding 0 20, cream 700 16. */
@Composable
fun DangerButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    val shape = rounded(BananaTheme.radii.smallButton)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minHeight = sizes.textButtonMinHeight)
            .clip(shape)
            .background(BananaColors.ErrorInk, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = sizes.dangerButtonPaddingH),
    ) {
        Text(text, style = BananaTheme.type.dangerButton, color = BananaColors.Cream)
    }
}
