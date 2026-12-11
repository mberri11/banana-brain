package com.simobr.bananabrain.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.modifier.rounded
import com.simobr.bananabrain.core.designsystem.modifier.topBorder
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaMotion
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme

/** One bottom-navigation destination. */
data class NavItem(@DrawableRes val icon: Int, val label: String)

/**
 * Navigation bar: cream, 2 dp ink top border, 96 dp items, 64 × 32 pill (banana + ink border)
 * on the selected item; label 700 when selected, 500 otherwise.
 */
@Composable
fun BananaNavigationBar(
    items: List<NavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sizes = BananaTheme.sizes
    val type = BananaTheme.type
    Row(
        horizontalArrangement = Arrangement.SpaceAround,
        modifier = modifier
            .fillMaxWidth()
            .background(BananaColors.Cream)
            .topBorder(BananaTheme.borders.thin, BananaColors.Ink)
            .padding(
                start = sizes.navPaddingH,
                end = sizes.navPaddingH,
                top = sizes.navPaddingTop + BananaTheme.borders.thin,
                bottom = sizes.navPaddingBottom,
            )
            .selectableGroup(),
    ) {
        items.forEachIndexed { index, item ->
            val selected = index == selectedIndex
            val pillShape = rounded(sizes.navPillHeight / 2)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(sizes.navItemGap),
                modifier = Modifier
                    .width(sizes.navItemWidth)
                    .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) }),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(sizes.navPillWidth, sizes.navPillHeight)
                        .then(
                            if (selected) {
                                Modifier
                                    .background(BananaColors.Banana, pillShape)
                                    .border(BananaTheme.borders.thin, BananaColors.Ink, pillShape)
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    BananaIcon(item.icon, tint = BananaColors.Ink, size = sizes.icon)
                }
                Text(item.label, style = if (selected) type.navSelected else type.navUnselected, color = BananaColors.Ink)
            }
        }
    }
}

/**
 * Switch 52 × 32: on = jungle, cream 24 dp thumb with a jungle check; off = disabled fill,
 * brown border, 16 dp brown thumb; disabled = muted, light-brown border.
 */
@Composable
fun BananaSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val sizes = BananaTheme.sizes
    val trackShape = CircleShape
    val thumb by animateDpAsState(
        targetValue = if (checked) sizes.switchThumbOn else sizes.switchThumbOff,
        animationSpec = tween(BananaTheme.motion.short, easing = BananaMotion.standard),
        label = "switchThumb",
    )
    // CSS padding sits inside the 2 dp border of the off / disabled track.
    val startX = BananaTheme.borders.thin + sizes.switchPaddingOff
    val endX = sizes.switchWidth - sizes.switchPaddingOn - sizes.switchThumbOn
    val x by animateDpAsState(
        targetValue = if (checked) endX else startX,
        animationSpec = tween(BananaTheme.motion.short, easing = BananaMotion.standard),
        label = "switchX",
    )
    val (track, border) = when {
        !enabled -> BananaColors.Muted to BananaColors.SwitchDisabledBorder
        checked -> BananaColors.Jungle to null
        else -> BananaColors.DisabledFill to BananaColors.KikiBrown
    }
    val toggle = if (onCheckedChange != null) {
        Modifier.toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
    } else {
        Modifier
    }
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .then(toggle)
            .size(sizes.switchWidth, sizes.switchHeight)
            .background(track, trackShape)
            .then(if (border != null) Modifier.border(BananaTheme.borders.thin, border, trackShape) else Modifier),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .offset { IntOffset(x.roundToPx(), 0) }
                .size(thumb)
                .background(if (checked && enabled) BananaColors.Cream else BananaColors.KikiBrown, CircleShape),
        ) {
            if (checked && enabled) BananaIcon(R.drawable.ic_check, tint = BananaColors.Jungle, size = sizes.iconSwitch)
        }
    }
}

/**
 * Settings list row: cream, radius 12, min height 72 (56 for a one-line row: [minHeight]), icon 24,
 * title + subtitle, trailing slot. 20a "Reset progress" passes the error-ink title and icon.
 */
@Composable
fun BananaListRow(
    @DrawableRes icon: Int,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    role: Role = Role.Button,
    titleColor: Color = BananaColors.Ink,
    iconTint: Color = BananaColors.Ink,
    minHeight: Dp = BananaTheme.sizes.listRowMinHeight,
    trailing: (@Composable () -> Unit)? = null,
) {
    val sizes = BananaTheme.sizes
    val type = BananaTheme.type
    val shape = rounded(BananaTheme.radii.chip)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(sizes.listRowGap),
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(BananaColors.Cream, shape)
            .then(if (onClick != null) Modifier.clickable(role = role, onClick = onClick) else Modifier)
            .defaultMinSize(minHeight = minHeight)
            .padding(horizontal = sizes.listRowPaddingH, vertical = sizes.listRowPaddingV),
    ) {
        BananaIcon(icon, tint = iconTint, size = sizes.icon)
        Column(verticalArrangement = Arrangement.spacedBy(sizes.listRowTextGap), modifier = Modifier.weight(1f)) {
            Text(title, style = type.listTitle, color = titleColor)
            if (subtitle != null) Text(subtitle, style = type.listSubtitle, color = BananaColors.KikiBrown)
        }
        trailing?.invoke()
    }
}

/**
 * Segmented control: 2 dp ink outline around 40 dp segments (16: [31,392 298x44] holds
 * [33,394 …x40]), radius 20, equal segments, selected = banana + check.
 */
@Composable
fun BananaSegmented(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sizes = BananaTheme.sizes
    val shape = rounded(BananaTheme.radii.card)
    Row(
        modifier = modifier
            .height(IntrinsicSize.Min)
            .clip(shape)
            .border(BananaTheme.borders.thin, BananaColors.Ink, shape)
            .padding(BananaTheme.borders.thin)
            .selectableGroup(),
    ) {
        options.forEachIndexed { index, label ->
            if (index > 0) {
                Box(
                    Modifier
                        .width(BananaTheme.borders.thin)
                        .fillMaxHeight()
                        .background(BananaColors.Ink),
                )
            }
            val selected = index == selectedIndex
            Row(
                horizontalArrangement = Arrangement.spacedBy(sizes.segmentGap, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .defaultMinSize(minHeight = sizes.segmentedMinHeight)
                    .then(if (selected) Modifier.background(BananaColors.Banana) else Modifier)
                    .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) }),
            ) {
                if (selected) BananaIcon(R.drawable.ic_check, tint = BananaColors.Ink, size = sizes.iconSegment)
                // One line; shrinks only when it cannot fit (16 at font 1.3×: "✓ Endless" in a quarter).
                BasicText(
                    label,
                    style = BananaTheme.type.segment.copy(color = BananaColors.Ink),
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = BananaTheme.type.recordsAxis.fontSize,
                        maxFontSize = BananaTheme.type.segment.fontSize,
                    ),
                )
            }
        }
    }
}
