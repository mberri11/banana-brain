package com.simobr.bananabrain.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.modifier.ChunkySurface
import com.simobr.bananabrain.core.designsystem.modifier.rounded
import com.simobr.bananabrain.core.designsystem.theme.BananaAlpha
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme

/** Lives: [max] small bananas, the first [lives] full, the rest dashed outlines. */
@Composable
fun LivesRow(
    lives: Int,
    max: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val sizes = BananaTheme.sizes
    Row(
        horizontalArrangement = Arrangement.spacedBy(sizes.livesGap),
        modifier = modifier,
    ) {
        repeat(max) { i ->
            BananaArt(
                art = if (i < lives) R.drawable.life_on else R.drawable.life_off,
                contentDescription = if (i == 0) contentDescription else null,
                modifier = Modifier.size(width = sizes.lifeWidth, height = sizes.lifeHeight),
            )
        }
    }
}

/**
 * Kiki's banana timer: Kiki in [pose], the bar (track black 28 %, 2 dp ink border, banana fill
 * with a 6 dp brown inner edge, pink when [low]), the seconds label, and "Paused" over the bar.
 * The caller decides [low] from the LOGIC rule; this only draws it.
 */
@Composable
fun TimerBar(
    fraction: Float,
    secondsLabel: String,
    pose: KikiPose,
    modifier: Modifier = Modifier,
    low: Boolean = false,
    paused: Boolean = false,
    outfit: KikiOutfit = KikiOutfit.None,
) {
    val sizes = BananaTheme.sizes
    val type = BananaTheme.type
    val barShape = rounded(sizes.timerBarHeight / 2)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(sizes.timerRowGap),
        modifier = modifier.padding(
            start = sizes.timerRowPaddingH,
            end = sizes.timerRowPaddingH,
            top = sizes.timerRowPaddingTop,
        ),
    ) {
        KikiImage(pose, Modifier.size(sizes.timerKikiWidth, sizes.timerKikiHeight), outfit, contentDescription = null)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .height(sizes.timerBarHeight)
                .clip(barShape)
                .background(Color.Black.copy(alpha = BananaAlpha.timerTrack), barShape)
                .border(BananaTheme.borders.thin, BananaColors.Ink, barShape),
        ) {
            BoxWithConstraints(Modifier.fillMaxSize().padding(BananaTheme.borders.thin)) {
                val fillWidth = maxWidth * fraction.coerceIn(0f, 1f)
                val end = (sizes.timerBarHeight / 2) - BananaTheme.borders.thin
                val fillShape = RoundedCornerShape(topEnd = end, bottomEnd = end)
                // Inner brown edge: the full fill in brown, the banana fill 6 dp shorter on top.
                Box(
                    Modifier
                        .width(fillWidth)
                        .fillMaxHeight()
                        .background(BananaColors.KikiBrown, fillShape),
                )
                Box(
                    Modifier
                        .width((fillWidth - sizes.timerFillEdge).coerceAtLeast(0.dp))
                        .fillMaxHeight()
                        .background(if (low) BananaColors.PinkAction else BananaColors.Banana, fillShape),
                )
            }
            if (paused) {
                Text(stringResource(R.string.ds_timer_paused), style = type.small, color = BananaColors.Cream)
            }
        }
        Text(
            secondsLabel,
            style = type.timerLabel,
            color = BananaColors.Cream,
            textAlign = TextAlign.End,
            modifier = Modifier.defaultMinSize(minWidth = sizes.timerLabelMinWidth),
        )
    }
}

/** Power-up bar states: available (cost or ad), used this level, disabled (cannot afford / no ad). */
enum class PowerUpState { Available, Used, Disabled }

/**
 * "Steal his banana" bar: min height 56, radius 20, chunky when available; used / disabled are
 * cream 25 % with no offset at 75 % opacity. Shows the cost pill + "or" + ad icon, or [usedLabel].
 */
@Composable
fun PowerUpBar(
    title: String,
    cost: Int,
    state: PowerUpState,
    usedLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    forcePressed: Boolean = false,
) {
    val sizes = BananaTheme.sizes
    val type = BananaTheme.type
    val available = state == PowerUpState.Available
    ChunkySurface(
        shape = rounded(BananaTheme.radii.card),
        fill = if (available) BananaColors.Cream else BananaColors.Cream.copy(alpha = BananaAlpha.powerUpInactiveFill),
        borderColor = BananaColors.Ink,
        shadow = if (available) BananaTheme.elevation.chunky else BananaTheme.elevation.flat,
        onClick = if (available) onClick else null,
        enabled = available,
        role = Role.Button,
        pressedOverride = forcePressed,
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = sizes.powerUpMinHeight)
            .alpha(if (available) 1f else BananaAlpha.powerUpInactive),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(sizes.powerUpGap),
            modifier = Modifier.padding(start = sizes.powerUpPaddingStart, end = sizes.powerUpPaddingEnd),
        ) {
            BananaIcon(R.drawable.ic_steal, tint = BananaColors.Ink, size = sizes.icon)
            Text(title, style = type.powerUp, color = BananaColors.Ink, modifier = Modifier.weight(1f))
            if (state == PowerUpState.Used) {
                Text(usedLabel, style = type.small, color = BananaColors.Ink)
            } else {
                CostPill(cost)
                Text(stringResource(R.string.ds_or), style = type.small, color = BananaColors.Ink)
                BananaIcon(R.drawable.ic_ad, tint = BananaColors.Ink, size = sizes.iconPowerUpAd)
            }
        }
    }
}

/** Banana pill with a peel coin and a cost (power-ups). */
@Composable
fun CostPill(cost: Int, modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    val shape = rounded(BananaTheme.radii.chip)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(sizes.costPillGap),
        modifier = modifier
            .background(BananaColors.Banana, shape)
            .border(BananaTheme.borders.thin, BananaColors.Ink, shape)
            .padding(
                start = sizes.costPillPaddingStart,
                end = sizes.costPillPaddingEnd,
                top = sizes.costPillPaddingV,
                bottom = sizes.costPillPaddingV,
            ),
    ) {
        BananaArt(R.drawable.peel_coin, Modifier.size(sizes.peelCoinPill))
        Text(cost.toString(), style = BananaTheme.type.costPill, color = BananaColors.Ink)
    }
}
