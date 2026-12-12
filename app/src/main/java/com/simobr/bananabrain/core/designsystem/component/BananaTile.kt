package com.simobr.bananabrain.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Banana tile states (Components board "Banana tile · all states"). [JustPeeled]: a correct tap's
 * first step, the closed banana with its sticker at full opacity (23i tile 4, source state
 * "showing"); a tile reaches it only on its way to [Peeled], so no hidden number ever shows.
 */
enum class TileState { Showing, Hidden, JustPeeled, Peeling, Peeled, Wrong, Missed }

/**
 * How a tile goes between [TileState.Showing] and [TileState.Hidden]: [Flip] = 23g Blitz (rotationY
 * 0 → 90 → 0, art swapped at 90°), [FlipStaggered] = 02b (the same flip, 180 ms, 30 ms apart),
 * [Fade] = 10 steal reveal (stickers fade in / out), [Snap] = at once.
 */
enum class TileTransition { Snap, Flip, FlipStaggered, Fade }

/** Tile art per state: peeling and peeled share the open-flaps art (peeled at 60 %); just peeled is still closed. */
@DrawableRes
fun tileDrawable(state: TileState): Int = when (state) {
    TileState.Showing, TileState.JustPeeled -> R.drawable.tile_showing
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
    transition: TileTransition = TileTransition.Snap,
    onClick: (() -> Unit)? = null,
    shakeKey: Int = 0,
    transitionDelayMs: Int = 0,
) {
    val sizes = BananaTheme.sizes
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed || forcePressed) BananaMotion.tilePressedScale else 1f,
        animationSpec = tween(BananaTheme.motion.press, easing = BananaMotion.standard),
        label = "tileScale",
    )
    val anim = rememberTileMotion(state, transition, transitionDelayMs)
    ShakeOn(shakeKey, anim)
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
                    rotationY = anim.flip.value
                    alpha = anim.alpha.value
                    scaleX = anim.squashX.value
                    scaleY = anim.squashY.value
                    translationX = anim.shake.value * density
                },
        ) {
            // While a wrong tap squashes, the banana it was still shows; then the splat. A flip,
            // a fade-out or a peel's first step draw the art the tile is leaving.
            val art = when {
                state == TileState.Wrong && !anim.splatShown -> TileState.Hidden
                else -> anim.artOverride ?: state
            }
            BananaArt(tileDrawable(art), Modifier.fillMaxSize())
            if (art.hasSticker()) {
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

private fun TileState.hasSticker(): Boolean =
    this == TileState.Showing || this == TileState.JustPeeled || this == TileState.Peeling ||
        this == TileState.Peeled || this == TileState.Missed

/** Motion state of one tile; every value ends where the static state draws it. */
private class TileMotion(initialAlpha: Float) {
    val alpha = Animatable(initialAlpha)
    val flip = Animatable(0f)
    var artOverride by mutableStateOf<TileState?>(null)
    val sticker = Animatable(1f)
    val stickerAlpha = Animatable(1f)
    val squashX = Animatable(1f)
    val squashY = Animatable(1f)
    val shake = Animatable(0f)
    var splatShown by mutableStateOf(true)
}

/**
 * 07 peel (from hidden): the closed banana shows its sticker, popping .8 → 1, for the 220 ms the
 * flaps take (23i tile 4); then the open-flaps art, fading to 60 %. 09 wrong: squash, then the
 * splat art shakes ±6 dp × 3; missed stickers fade in. Showing ↔ hidden follows [transition]:
 * 23g flip (rotationY 0 → 90, art swap, 90 → 0) or 10 steal reveal (sticker fade 100 / 150 ms).
 * Reduced motion: every animation takes 0 ms; the peel's first step is still held.
 */
@Composable
private fun rememberTileMotion(state: TileState, transition: TileTransition, delayMs: Int): TileMotion {
    val motion = BananaTheme.motion
    val shakeDp = BananaTheme.sizes.splatShake.value
    val m = remember { TileMotion(if (state == TileState.Peeled) BananaAlpha.peeledTile else 1f) }
    var previous by remember { mutableStateOf(state) }
    val currentTransition by rememberUpdatedState(transition)
    LaunchedEffect(state) {
        val from = previous
        previous = state
        val fresh = from != state
        // A new state cancels whatever the last one was still doing.
        m.artOverride = null
        m.flip.snapTo(0f)
        when (state) {
            TileState.Peeled -> if (fresh && from != TileState.Peeling && from != TileState.JustPeeled) {
                m.alpha.snapTo(1f)
                m.artOverride = TileState.JustPeeled
                launch {
                    m.sticker.snapTo(motion.stickerPopFrom)
                    m.sticker.animateTo(1f, tween(motion.stickerPop, easing = BananaMotion.emphasizedDecelerate))
                }
                delay(motion.peelFlapsHold.toLong())
                m.artOverride = null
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
                val showToHide = fresh && from == TileState.Showing && state == TileState.Hidden
                val hideToShow = fresh && from == TileState.Hidden && state == TileState.Showing
                when {
                    showToHide && (currentTransition == TileTransition.Flip || currentTransition == TileTransition.FlipStaggered) -> {
                        val staggered = currentTransition == TileTransition.FlipStaggered
                        val half = (if (staggered) motion.tutorialFlip else motion.blitzFlip) / 2
                        m.artOverride = TileState.Showing
                        if (staggered) delay(delayMs.toLong())
                        m.flip.animateTo(QUARTER_TURN, tween(half, easing = BananaMotion.standard))
                        m.artOverride = null
                        m.flip.snapTo(-QUARTER_TURN)
                        m.flip.animateTo(0f, tween(half, easing = BananaMotion.standard))
                    }
                    showToHide && currentTransition == TileTransition.Fade -> {
                        m.artOverride = TileState.Showing
                        m.stickerAlpha.animateTo(0f, tween(motion.stealRevealOut))
                        m.artOverride = null
                        m.stickerAlpha.snapTo(1f)
                    }
                    hideToShow && currentTransition == TileTransition.Fade -> {
                        m.stickerAlpha.snapTo(0f)
                        m.stickerAlpha.animateTo(1f, tween(motion.stealRevealIn))
                    }
                }
            }
        }
    }
    return m
}

/**
 * 02b wrong tap: the tile shakes ±6 dp × 3 in 300 ms (the 09 shake, without the splat). Runs each
 * time [key] grows; 0 = never shaken.
 */
@Composable
private fun ShakeOn(key: Int, m: TileMotion) {
    val motion = BananaTheme.motion
    val shakeDp = BananaTheme.sizes.splatShake.value
    LaunchedEffect(key) {
        if (key == 0) return@LaunchedEffect
        val step = motion.splatShake / (motion.splatShakeCount * 2).coerceAtLeast(1)
        repeat(motion.splatShakeCount) {
            m.shake.animateTo(shakeDp, tween(step))
            m.shake.animateTo(-shakeDp, tween(step))
        }
        m.shake.animateTo(0f, tween(step))
    }
}

/** 90°: the flip's edge-on moment, where the number swaps for the banana. */
private const val QUARTER_TURN = 90f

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
