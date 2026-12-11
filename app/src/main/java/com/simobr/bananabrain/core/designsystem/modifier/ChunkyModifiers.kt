package com.simobr.bananabrain.core.designsystem.modifier

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaSizes
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.core.designsystem.theme.BananaMotion

/**
 * Chunky elevation: the shape filled with solid ink, drawn behind the component and offset down
 * by [offsetY]. A solid offset, no blur, no platform elevation (TOKENS.md Elevation). Put it before the background.
 */
fun Modifier.chunkyShadow(shape: Shape, offsetY: Dp, color: Color = BananaColors.Ink): Modifier =
    if (offsetY <= 0.dp) this else drawBehind {
        val outline = shape.createOutline(size, layoutDirection, this)
        translate(top = offsetY.toPx()) { drawOutline(outline, color) }
    }

/** Dashed outline of [shape], stroke centred inside the bounds like a CSS dashed border. */
fun Modifier.dashedBorder(width: Dp, color: Color, shape: Shape): Modifier = drawWithContent {
    drawContent()
    val w = width.toPx()
    val outline = shape.createOutline(Size(size.width - w, size.height - w), layoutDirection, this)
    translate(w / 2f, w / 2f) {
        drawOutline(
            outline = outline,
            color = color,
            style = Stroke(
                width = w,
                pathEffect = PathEffect.dashPathEffect(
                    floatArrayOf(BananaSizes.dashOn.toPx(), BananaSizes.dashOff.toPx()),
                ),
            ),
        )
    }
}

/** Solid bottom border only, inside the bounds (15 board rows: 1 dp muted line). */
fun Modifier.bottomBorder(width: Dp, color: Color): Modifier = drawBehind {
    val w = width.toPx()
    drawRect(color = color, topLeft = Offset(0f, size.height - w), size = Size(size.width, w))
}

/** Solid top border only (nav bar). */
fun Modifier.topBorder(width: Dp, color: Color): Modifier = drawBehind {
    val w = width.toPx()
    drawRect(color = color, topLeft = Offset.Zero, size = Size(size.width, w))
}

/**
 * A chunky surface: ink shadow offset, fill, ink border. When [onClick] is set it presses like the
 * board says: shadow 5 → 1 dp and translateY 4 dp over the press duration (90 ms).
 */
@Composable
fun ChunkySurface(
    shape: Shape,
    fill: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    borderWidth: Dp = BananaTheme.borders.thick,
    shadow: Dp = BananaTheme.elevation.chunky,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    role: Role = Role.Button,
    onClickLabel: String? = null,
    pressedOverride: Boolean = false,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val isPressed = (pressed || pressedOverride) && enabled && shadow > 0.dp
    val motion = BananaTheme.motion
    val shadowY by animateDpAsState(
        targetValue = if (isPressed) BananaTheme.elevation.chunkyPressed else shadow,
        animationSpec = tween(motion.press, easing = BananaMotion.standard),
        label = "chunkyShadow",
    )
    val shiftY by animateDpAsState(
        targetValue = if (isPressed) BananaTheme.elevation.chunkyPressedTranslate else 0.dp,
        animationSpec = tween(motion.press, easing = BananaMotion.standard),
        label = "chunkyShift",
    )
    val click = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            role = role,
            onClickLabel = onClickLabel,
            onClick = onClick,
        )
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .graphicsLayer { translationY = shiftY.toPx() }
            .chunkyShadow(shape, shadowY)
            .background(fill, shape)
            .border(borderWidth, borderColor, shape)
            .then(click),
        contentAlignment = contentAlignment,
        content = content,
    )
}

/** Rounded shape helper for token radii. */
fun rounded(radius: Dp) = RoundedCornerShape(radius)
