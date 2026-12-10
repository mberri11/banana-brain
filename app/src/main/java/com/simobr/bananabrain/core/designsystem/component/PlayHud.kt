package com.simobr.bananabrain.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.modifier.ChunkySurface
import com.simobr.bananabrain.core.designsystem.modifier.rounded
import com.simobr.bananabrain.core.designsystem.theme.BananaAlpha
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaMotion
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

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
    TimerBar(
        fraction = { fraction },
        secondsLabel = { secondsLabel },
        pose = pose,
        modifier = modifier,
        low = { low },
        caption = if (paused) stringResource(R.string.ds_timer_paused) else null,
        outfit = outfit,
    )
}

/**
 * The same timer for a running board. [fraction] and [low] are read only while drawing, and
 * [secondsLabel] only by the label, so a frame of the timer redraws the bar without recomposing
 * anything else. [caption] sits over the bar ("Paused", 23g "Starts when they hide").
 * The bar is 30 dp of fill inside a 2 dp border (specs 06–10: [84,112 206x34], fill 30 high).
 */
@Composable
fun TimerBar(
    fraction: () -> Float,
    secondsLabel: () -> String,
    pose: KikiPose,
    modifier: Modifier = Modifier,
    low: () -> Boolean = { false },
    caption: String? = null,
    outfit: KikiOutfit = KikiOutfit.None,
    chewing: Boolean = false,
) {
    val sizes = BananaTheme.sizes
    val type = BananaTheme.type
    val border = BananaTheme.borders.thin
    val barHeight = sizes.timerBarHeight + border * 2
    val barShape = rounded(barHeight / 2)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(sizes.timerRowGap),
        modifier = modifier.padding(
            start = sizes.timerRowPaddingH,
            end = sizes.timerRowPaddingH,
            top = sizes.timerRowPaddingTop,
        ),
    ) {
        val chew = rememberChew(chewing, low)
        KikiImage(
            pose,
            Modifier
                .size(sizes.timerKikiWidth, sizes.timerKikiHeight)
                .graphicsLayer {
                    transformOrigin = TransformOrigin(CHEW_ORIGIN_X, CHEW_ORIGIN_Y)
                    scaleY = if (chew.intValue == 1) BananaMotion.kikiChewSquash else 1f
                },
            outfit,
            contentDescription = null,
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .height(barHeight)
                .clip(barShape)
                .background(Color.Black.copy(alpha = BananaAlpha.timerTrack), barShape)
                .border(border, BananaColors.Ink, barShape),
        ) {
            val edge = sizes.timerFillEdge
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(border)
                    .drawBehind {
                        val w = size.width * fraction().coerceIn(0f, 1f)
                        if (w <= 0f) return@drawBehind
                        val r = size.height / 2
                        fun fill(width: Float, color: Color) {
                            if (width <= 0f) return
                            val path = Path().apply {
                                addRoundRect(
                                    RoundRect(
                                        rect = Rect(0f, 0f, width, size.height),
                                        topRight = CornerRadius(r),
                                        bottomRight = CornerRadius(r),
                                    ),
                                )
                            }
                            drawPath(path, color)
                        }
                        // Inner brown edge: the full fill in brown, the banana fill 6 dp shorter on top.
                        fill(w, BananaColors.KikiBrown)
                        fill(w - edge.toPx(), if (low()) BananaColors.PinkAction else BananaColors.Banana)
                    },
            )
            if (caption != null) {
                Text(caption, style = type.small, color = BananaColors.Cream)
            }
        }
        TimerLabel(secondsLabel)
    }
}

/**
 * 07 Kiki eats the banana: the single eating frame alternates with a squashed one, 240 ms a
 * frame, 120 ms below 25 % (caption: chews faster, frame swap 120 ms). [low] is read once a
 * frame swap, the frame only while drawing. Off when motion is reduced or the timer stops.
 */
@Composable
private fun rememberChew(chewing: Boolean, low: () -> Boolean): MutableIntState {
    val motion = BananaTheme.motion
    val frame = remember { mutableIntStateOf(0) }
    val currentLow by rememberUpdatedState(low)
    LaunchedEffect(chewing, motion.kikiChew) {
        frame.intValue = 0
        if (!chewing || motion.kikiChew == 0) return@LaunchedEffect
        while (isActive) {
            delay((if (currentLow()) motion.kikiChewFast else motion.kikiChew).toLong())
            frame.intValue = 1 - frame.intValue
        }
    }
    return frame
}

/** Kiki chews from his feet: bottom centre of the art. */
private const val CHEW_ORIGIN_X = 0.5f
private const val CHEW_ORIGIN_Y = 1f

@Composable
private fun TimerLabel(secondsLabel: () -> String) {
    val text by remember(secondsLabel) { derivedStateOf(secondsLabel) }
    Text(
        text,
        style = BananaTheme.type.timerLabel,
        color = BananaColors.Cream,
        textAlign = TextAlign.End,
        modifier = Modifier.defaultMinSize(minWidth = BananaTheme.sizes.timerLabelMinWidth),
    )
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
