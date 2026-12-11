package com.simobr.bananabrain.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaMotion
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme

/** A single-colour UI icon (ic_*), tinted by the component (ink on light, cream on green). */
@Composable
fun BananaIcon(
    @DrawableRes icon: Int,
    tint: Color,
    size: Dp,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    Icon(
        painter = painterResource(icon),
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier.size(size),
    )
}

/** Multicolour art (peel coin, lives, tiles, cb shapes): drawn as-is, never tinted. */
@Composable
fun BananaArt(
    @DrawableRes art: Int,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    contentScale: ContentScale = ContentScale.Fit,
) {
    Image(
        painter = painterResource(art),
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier,
    )
}

/** Kiki in one pose and look. */
@Composable
fun KikiImage(
    pose: KikiPose,
    modifier: Modifier = Modifier,
    // No default: every Kiki on every screen wears the equipped outfit (Unlocks.equippedOutfit).
    outfit: KikiOutfit,
    contentDescription: String? = stringResource(R.string.ds_kiki),
) {
    BananaArt(
        art = kikiDrawable(pose, outfit),
        contentDescription = contentDescription,
        modifier = modifier,
    )
}

/**
 * The board's spinner: a ring with its right quarter open (CSS border-right transparent),
 * rotating. Frozen at its start angle when animations are removed or under test.
 */
@Composable
fun BananaSpinner(
    modifier: Modifier = Modifier,
    color: Color = BananaColors.Ink,
) {
    val sizes = BananaTheme.sizes
    val motion = BananaTheme.motion
    val spin = if (motion.reduced) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "spinner")
        val angle = transition.animateFloat(
            initialValue = 0f,
            targetValue = FULL_TURN,
            animationSpec = infiniteRepeatable(
                tween(motion.spinnerTurn, easing = BananaMotion.spinner),
                RepeatMode.Restart,
            ),
            label = "spinnerAngle",
        )
        angle.value
    }
    Canvas(modifier.size(sizes.spinner)) {
        val stroke = sizes.spinnerStroke.toPx()
        rotate(spin) {
            drawArc(
                color = color,
                startAngle = ARC_START,
                sweepAngle = ARC_SWEEP,
                useCenter = false,
                topLeft = Offset(stroke / 2f, stroke / 2f),
                size = Size(size.width - stroke, size.height - stroke),
                style = Stroke(width = stroke, cap = StrokeCap.Butt),
            )
        }
    }
}

private const val FULL_TURN = 360f
/** Ring minus the right quarter (−45°…45°): starts at 45° and sweeps 270°. */
private const val ARC_START = 45f
private const val ARC_SWEEP = 270f
