package com.simobr.bananabrain.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.modifier.dashedBorder
import com.simobr.bananabrain.core.designsystem.modifier.rounded
import com.simobr.bananabrain.core.designsystem.theme.BananaAlpha
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaMotion
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme

/** Banana tile states (Components board "Banana tile · all states"). */
enum class TileState { Showing, Hidden, Peeling, Peeled, Wrong, Missed }

/** Tile art per state: peeling and peeled share the open-flaps art (peeled at 60 %). */
@DrawableRes
fun tileDrawable(state: TileState): Int = when (state) {
    TileState.Showing -> R.drawable.tile_showing
    TileState.Hidden -> R.drawable.tile_hidden
    TileState.Peeling, TileState.Peeled -> R.drawable.tile_peeled
    TileState.Wrong -> R.drawable.tile_wrong
    TileState.Missed -> R.drawable.tile_missed
}

/** Colour-blind shapes 1–9 (dot, bar, triangle, square, diamond, plus, ring, chevron, star). */
private val CB_SHAPES = intArrayOf(
    R.drawable.cb_1_dot, R.drawable.cb_2_bar, R.drawable.cb_3_triangle,
    R.drawable.cb_4_square, R.drawable.cb_5_diamond, R.drawable.cb_6_plus,
    R.drawable.cb_7_ring, R.drawable.cb_8_chevron, R.drawable.cb_9_star,
)

/** Colour-blind shape for [number]: 10+ uses the shape of (n − 1) mod 9 + 1, plus an underline. */
@DrawableRes
fun colourBlindShape(number: Int): Int = CB_SHAPES[(number - 1).mod(CB_SHAPES.size)]

private const val FIRST_TWO_DIGIT = 10

/**
 * One banana tile: 56 dp art, fixed rotation, number sticker on showing / peeling / peeled /
 * missed. Missed adds a dashed cream outline; pressed scales to .92.
 */
@Composable
fun BananaTile(
    number: Int,
    state: TileState,
    modifier: Modifier = Modifier,
    rotationDegrees: Float = 0f,
    colourBlind: Boolean = false,
    contentDescription: String? = null,
    forcePressed: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val sizes = BananaTheme.sizes
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed || forcePressed) BananaMotion.tilePressedScale else 1f,
        animationSpec = tween(BananaTheme.motion.press, easing = BananaMotion.standard),
        label = "tileScale",
    )
    val sticker = state == TileState.Showing || state == TileState.Peeling ||
        state == TileState.Peeled || state == TileState.Missed
    val anim = rememberTileMotion(state)
    val click = if (onClick != null) {
        Modifier.clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .size(sizes.tile)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .then(click)
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription },
    ) {
        if (state == TileState.Missed) {
            Box(
                Modifier
                    .fillMaxSize()
                    .dashedBorder(BananaTheme.borders.thin, BananaColors.Cream, rounded(BananaTheme.radii.tileOutline)),
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationZ = rotationDegrees
                    alpha = anim.alpha.value
                    scaleX = anim.squashX.value
                    scaleY = anim.squashY.value
                    translationX = anim.shake.value * density
                },
        ) {
            // While a wrong tap squashes, the banana it was still shows; then the splat.
            val art = if (state == TileState.Wrong && !anim.splatShown) TileState.Hidden else state
            BananaArt(tileDrawable(art), Modifier.fillMaxSize())
            if (sticker) {
                Box(
                    Modifier.graphicsLayer {
                        scaleX = anim.sticker.value
                        scaleY = anim.sticker.value
                        alpha = anim.stickerAlpha.value
                    },
                ) { NumberSticker(number, colourBlind) }
            }
        }
    }
}

/** Motion state of one tile; every value ends where the static state draws it. */
private class TileMotion(initialAlpha: Float) {
    val alpha = Animatable(initialAlpha)
    val sticker = Animatable(1f)
    val stickerAlpha = Animatable(1f)
    val squashX = Animatable(1f)
    val squashY = Animatable(1f)
    val shake = Animatable(0f)
    var splatShown by mutableStateOf(true)
}

/**
 * 07 peel: sticker pops .8 → 1, then the tile fades to 60 %. 09 wrong: squash, then the splat art
 * shakes ±6 dp × 3; missed stickers fade in. Reduced motion: every duration is 0, so the tile
 * jumps to the state it ends in.
 */
@Composable
private fun rememberTileMotion(state: TileState): TileMotion {
    val motion = BananaTheme.motion
    val shakeDp = BananaTheme.sizes.splatShake.value
    val m = remember { TileMotion(if (state == TileState.Peeled) BananaAlpha.peeledTile else 1f) }
    var previous by remember { mutableStateOf(state) }
    LaunchedEffect(state) {
        val from = previous
        previous = state
        val fresh = from != state
        when (state) {
            TileState.Peeled -> if (fresh && from != TileState.Peeling) {
                launch {
                    m.sticker.snapTo(motion.stickerPopFrom)
                    m.sticker.animateTo(1f, tween(motion.stickerPop, easing = BananaMotion.emphasizedDecelerate))
                }
                m.alpha.animateTo(1f, tween(motion.stickerPop))
                m.alpha.animateTo(BananaAlpha.peeledTile, tween(motion.peelFade))
            } else if (fresh) {
                m.alpha.animateTo(BananaAlpha.peeledTile, tween(motion.peelFade))
            } else {
                m.alpha.snapTo(BananaAlpha.peeledTile)
            }
            TileState.Wrong -> if (fresh) {
                m.splatShown = false
                launch { m.squashX.animateTo(motion.splatSquashX, tween(motion.splatSquash)) }
                m.squashY.animateTo(motion.splatSquashY, tween(motion.splatSquash))
                m.splatShown = true
                m.squashX.snapTo(1f)
                m.squashY.snapTo(1f)
                val step = motion.splatShake / (motion.splatShakeCount * 2).coerceAtLeast(1)
                repeat(motion.splatShakeCount) {
                    m.shake.animateTo(shakeDp, tween(step))
                    m.shake.animateTo(-shakeDp, tween(step))
                }
                m.shake.animateTo(0f, tween(step))
            }
            TileState.Missed -> if (fresh) {
                m.stickerAlpha.snapTo(0f)
                m.stickerAlpha.animateTo(1f, tween(motion.revealFade))
            }
            else -> {
                m.alpha.snapTo(1f)
                m.sticker.snapTo(1f)
                m.stickerAlpha.snapTo(1f)
                m.shake.snapTo(0f)
                m.splatShown = true
            }
        }
    }
    return m
}

@Composable
private fun NumberSticker(number: Int, colourBlind: Boolean) {
    val sizes = BananaTheme.sizes
    val type = BananaTheme.type
    val style = if (number >= FIRST_TWO_DIGIT) type.tileNumberTwoDigit else type.tileNumber
    val shape = rounded(sizes.stickerSize / 2)
    val base = Modifier
        .background(BananaColors.White, shape)
        .border(BananaTheme.borders.thin, BananaColors.Ink, shape)
    if (!colourBlind) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .offset(x = sizes.stickerX, y = sizes.stickerY)
                .size(sizes.stickerSize)
                .then(base),
        ) {
            Text(
                number.toString(),
                style = style,
                color = BananaColors.KikiBrown,
                modifier = Modifier.padding(top = sizes.stickerTextTop),
            )
        }
    } else {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(sizes.stickerCbGap, Alignment.CenterVertically),
            modifier = Modifier
                .offset(x = sizes.stickerX, y = sizes.stickerCbY)
                .size(width = sizes.stickerSize, height = sizes.stickerCbHeight)
                .then(base)
                .padding(top = sizes.stickerTextTop),
        ) {
            Text(number.toString(), style = style, color = BananaColors.KikiBrown)
            Box(Modifier.size(width = sizes.cbShapeWidth, height = sizes.cbShapeHeight)) {
                BananaArt(colourBlindShape(number), Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
                if (number >= FIRST_TWO_DIGIT) CbUnderline()
            }
        }
    }
}

/**
 * 10+ underline, from the art module: rect x 3, y 9.5, 10 × 1.5 in the cb viewBox 16 × 11,
 * stretched with the shape to 14 × 9 dp.
 */
@Composable
private fun CbUnderline() {
    Canvas(Modifier.fillMaxSize()) {
        val sx = size.width / CB_VIEW_W
        val sy = size.height / CB_VIEW_H
        drawRect(
            color = BananaColors.KikiBrown,
            topLeft = Offset(CB_LINE_X * sx, CB_LINE_Y * sy),
            size = Size(CB_LINE_W * sx, CB_LINE_H * sy),
        )
    }
}

private const val CB_VIEW_W = 16f
private const val CB_VIEW_H = 11f
private const val CB_LINE_X = 3f
private const val CB_LINE_Y = 9.5f
private const val CB_LINE_W = 10f
private const val CB_LINE_H = 1.5f
