package com.simobr.bananabrain.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.modifier.rounded
import com.simobr.bananabrain.core.designsystem.theme.BananaAlpha
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaMotion
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.core.domain.board.Grid
import com.simobr.bananabrain.core.domain.board.HitTest
import com.simobr.bananabrain.core.domain.board.SlotMetrics
import com.simobr.bananabrain.core.domain.board.Tile
import kotlinx.coroutines.delay

// ---- Status pill ---------------------------------------------------------------------------

/** Pill fill: cream ("Tap 1 to start") or banana ("Watch! 0.6 s", "Wrong banana!…"). */
enum class PillTone { Cream, Banana }

/**
 * Play status pill: 37 high, radius 18, 2 dp ink border, 700 16 ink. [pulse]: alpha 1 → .6,
 * 1200 ms loop (06), off when motion is reduced.
 */
@Composable
fun StatusPill(text: String, tone: PillTone, modifier: Modifier = Modifier, pulse: Boolean = false) {
    val sizes = BananaTheme.sizes
    val motion = BananaTheme.motion
    val shape = rounded(BananaTheme.radii.statusPill)
    val pulseAlpha = if (pulse && motion.pillPulse > 0) {
        val t = rememberInfiniteTransition(label = "pill")
        t.animateFloat(
            initialValue = 1f,
            targetValue = BananaAlpha.pillPulseLow,
            animationSpec = infiniteRepeatable(tween(motion.pillPulse / 2), RepeatMode.Reverse),
            label = "pillAlpha",
        )
    } else {
        null
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .graphicsLayer { alpha = pulseAlpha?.value ?: 1f }
            .defaultMinSize(minHeight = sizes.pillMinHeight)
            .background(if (tone == PillTone.Cream) BananaColors.Cream else BananaColors.Banana, shape)
            .border(BananaTheme.borders.thin, BananaColors.Ink, shape)
            .padding(horizontal = sizes.pillPaddingH),
    ) {
        Text(text, style = BananaTheme.type.pill, color = BananaColors.Ink, textAlign = TextAlign.Center)
    }
}

// ---- Header --------------------------------------------------------------------------------

/**
 * Play header: pause button (cream 12 % on green), "Level 8" (Luckiest 26 cream, up to two lines:
 * "Reverse · Level 8"), the lives. [lostLife] = index of the life just lost: that banana drops
 * 24 dp and fades (400 ms) and a pink "−1" shows under it (09).
 */
@Composable
fun PlayTopBar(
    title: String,
    lives: Int,
    maxLives: Int,
    livesDescription: String,
    pauseDescription: String,
    lifeLostLabel: String,
    onPause: () -> Unit,
    modifier: Modifier = Modifier,
    lostLife: Int? = null,
) {
    val sizes = BananaTheme.sizes
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(sizes.playHeaderGap),
        modifier = modifier
            .padding(
                start = sizes.playHeaderPaddingH,
                end = sizes.playHeaderPaddingH,
                top = sizes.playHeaderPaddingTop,
                bottom = sizes.playHeaderPaddingBottom,
            )
            .height(sizes.playHeaderHeight),
    ) {
        BananaIconButton(R.drawable.ic_pause, pauseDescription, onPause, tone = IconButtonTone.OnGreen)
        Text(
            title,
            style = BananaTheme.type.playTitle,
            color = BananaColors.Cream,
            textAlign = TextAlign.Center,
            maxLines = 2,
            modifier = Modifier
                .weight(1f)
                .wrapContentHeight(unbounded = true),
        )
        Box {
            LivesRow(lives, maxLives, livesDescription)
            if (lostLife != null && lostLife in 0 until maxLives) {
                LostLife(dropIndex = lostLife, labelIndex = maxLives - 1, label = lifeLostLabel)
            }
        }
    }
}

/** The lost banana drops from its own slot; "−1" sits under the last slot (spec 09 [323,84]). */
@Composable
private fun LostLife(dropIndex: Int, labelIndex: Int, label: String) {
    val sizes = BananaTheme.sizes
    val motion = BananaTheme.motion
    val drop = remember(dropIndex) { Animatable(0f) }
    LaunchedEffect(dropIndex) {
        drop.animateTo(1f, tween(motion.lifeDrop, easing = BananaMotion.emphasizedAccelerate))
    }
    val x = (sizes.lifeWidth + sizes.livesGap) * dropIndex
    val labelX = (sizes.lifeWidth + sizes.livesGap) * labelIndex
    Box(
        Modifier
            .offset(x = x)
            .size(sizes.lifeWidth, sizes.lifeHeight)
            .graphicsLayer {
                translationY = sizes.lifeDropDistance.toPx() * drop.value
                alpha = 1f - drop.value
            },
    ) { BananaArt(R.drawable.life_on, Modifier.fillMaxSize()) }
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .offset(x = labelX, y = sizes.lifeHeight + sizes.lifeLostGap)
            .size(width = sizes.lifeWidth, height = sizes.lifeHeight)
            .wrapContentSize(unbounded = true, align = Alignment.TopCenter),
    ) {
        Text(label, style = BananaTheme.type.tileNumber, color = BananaColors.PinkAction)
    }
}

// ---- Board ---------------------------------------------------------------------------------

/**
 * One tile as the board draws it: the domain tile (slot, offset, rotation) and its state. Each
 * time [shake] grows the tile shakes once (02b wrong tap).
 */
@Immutable
data class BoardTile(val tile: Tile, val state: TileState, val shake: Int = 0) {
    val number: Int get() = tile.number
}

/**
 * The 5 × 7 play field: slots of 64 dp (smaller on small phones: LOGIC slot = min(64, w / 5,
 * h / 7), tile = slot × .875, never below 48), cream 7 % with radius 20. A tile reacts on finger
 * DOWN; one finger at a time (a second finger is ignored until all are up); where turned touch
 * boxes overlap, the nearest tile centre wins. Deals with scale 0 → 1 + rotate to the angle,
 * 240 ms overshoot, 25 ms stagger in number order, whenever [dealKey] changes ([deal] false: the
 * tiles are already on the table, 02b). [transition] says how tiles go between showing and hidden
 * (23g flip, 02b staggered flip, 10 steal fade). [under] / [over] draw in each tile's 64 dp slot
 * box, centred on the tile, below / above it (02 hint ring, finger), scaled with the slot.
 */
@Composable
fun BananaBoard(
    tiles: List<BoardTile>,
    dealKey: Long,
    onTileDown: (Int) -> Unit,
    tileDescription: (BoardTile) -> String,
    modifier: Modifier = Modifier,
    colourBlind: Boolean = false,
    inputEnabled: Boolean = true,
    transition: TileTransition = TileTransition.Snap,
    fadeOut: Boolean = false,
    deal: Boolean = true,
    under: @Composable BoxScope.(BoardTile) -> Unit = {},
    over: @Composable BoxScope.(BoardTile) -> Unit = {},
) {
    val motion = BananaTheme.motion
    val tileArt = BananaTheme.sizes.tile
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val metrics = SlotMetrics.forPlayArea(maxWidth.value.toDouble(), maxHeight.value.toDouble())
        val slot = metrics.slotDp
        val tileScale = (metrics.tileDp / tileArt.value).toFloat()
        val currentTiles by rememberUpdatedState(tiles)
        val currentOnDown by rememberUpdatedState(onTileDown)
        val enabled by rememberUpdatedState(inputEnabled)
        var pressed by remember { mutableStateOf<Int?>(null) }

        val dealTotal = motion.deal + motion.dealStagger * (tiles.size - 1).coerceAtLeast(0)
        val dealt = remember { Animatable(if (deal) 0f else dealTotal.toFloat()) }
        LaunchedEffect(dealKey) {
            if (!deal) return@LaunchedEffect
            dealt.snapTo(0f)
            dealt.animateTo(dealTotal.toFloat(), tween(dealTotal, easing = LinearEasing))
        }
        val fade = remember { Animatable(1f) }
        LaunchedEffect(fadeOut) {
            if (fadeOut && motion.boardFadeOut > 0) {
                delay(motion.boardFadeDelay.toLong())
                fade.animateTo(0f, tween(motion.boardFadeOut))
            } else {
                fade.snapTo(1f)
            }
        }

        Box(
            Modifier
                .size((slot * Grid.COLS).dp, (slot * Grid.ROWS).dp)
                .graphicsLayer { alpha = fade.value }
                .background(BananaColors.Cream.copy(alpha = BananaAlpha.playField), rounded(BananaTheme.radii.card))
                .pointerInput(slot, metrics.tileDp) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()
                        if (enabled) {
                            val x = down.position.x / density
                            val y = down.position.y / density
                            val hit = HitTest.tileAt(currentTiles.map { it.tile }, x.toDouble(), y.toDouble(), slot, metrics.tileDp)
                            if (hit != null) {
                                pressed = hit.number
                                currentOnDown(hit.number)
                            }
                        }
                        // Every other finger is ignored until all fingers are up.
                        do {
                            val event = awaitPointerEvent()
                            event.changes.forEach { it.consume() }
                        } while (event.changes.any { it.pressed })
                        pressed = null
                    }
                },
        ) {
            val slotBox = Grid.SLOT_DP.dp
            val slotScale = (slot / Grid.SLOT_DP).toFloat()
            @Composable
            fun Decoration(bt: BoardTile, content: @Composable BoxScope.(BoardTile) -> Unit) {
                Box(
                    Modifier
                        .offset(x = bt.tile.centerXDp(slot).dp - slotBox / 2, y = bt.tile.centerYDp(slot).dp - slotBox / 2)
                        .size(slotBox)
                        .graphicsLayer { scaleX = slotScale; scaleY = slotScale },
                    contentAlignment = Alignment.Center,
                ) { content(bt) }
            }
            tiles.forEach { Decoration(it, under) }
            tiles.forEachIndexed { index, bt ->
                val t = bt.tile
                val cx = t.centerXDp(slot).dp
                val cy = t.centerYDp(slot).dp
                val description = tileDescription(bt)
                Box(
                    Modifier
                        .offset(x = cx - tileArt / 2, y = cy - tileArt / 2)
                        .size(tileArt)
                        .graphicsLayer {
                            val local = ((dealt.value - motion.dealStagger * index) / motion.deal.coerceAtLeast(1))
                                .coerceIn(0f, 1f)
                            val p = if (motion.deal == 0) 1f else BananaMotion.overshoot.transform(local)
                            scaleX = tileScale * p
                            scaleY = tileScale * p
                            rotationZ = t.rot * (p - 1f) // the tile itself turns to rot: rot·p in all
                        }
                        .semantics {
                            role = Role.Button
                            contentDescription = description
                            onClick {
                                if (enabled) currentOnDown(bt.number)
                                true
                            }
                        },
                ) {
                    BananaTile(
                        number = bt.number,
                        state = bt.state,
                        rotationDegrees = t.rot.toFloat(),
                        colourBlind = colourBlind,
                        forcePressed = pressed == bt.number,
                        transition = transition,
                        shakeKey = bt.shake,
                        transitionDelayMs = if (transition == TileTransition.FlipStaggered) index * motion.tutorialFlipStagger else 0,
                    )
                }
            }
            tiles.forEach { Decoration(it, over) }
        }
    }
}

// ---- 08 level clear ------------------------------------------------------------------------

/**
 * "8 cleared!" (Luckiest 56 banana, scale .6 → 1.1 → 1 in 300 ms) over the "Next: 9…" pill.
 * [next] null: no pill (the Daily Bunch's last board has no next).
 */
@Composable
fun LevelClearBanner(title: String, next: String?, modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    val motion = BananaTheme.motion
    val scale = remember { Animatable(if (motion.clearTitle == 0) 1f else motion.clearTitleFrom) }
    LaunchedEffect(Unit) {
        if (motion.clearTitle == 0) return@LaunchedEffect
        scale.animateTo(
            1f,
            keyframes {
                durationMillis = motion.clearTitle
                motion.clearTitleFrom at 0
                CLEAR_TITLE_PEAK at motion.clearTitle * 2 / 3 using BananaMotion.overshoot
            },
        )
    }
    val shape = rounded(BananaTheme.radii.statusPill)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(sizes.celebrateGap),
        modifier = modifier,
    ) {
        OutlinedDisplayText(
            title,
            style = BananaTheme.type.celebrate,
            color = BananaColors.Banana,
            outline = BananaTheme.textOutlines.celebrate,
            textAlign = TextAlign.Center,
            modifier = Modifier.graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            },
        )
        if (next != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .defaultMinSize(minHeight = sizes.celebratePillMinHeight)
                    .background(BananaColors.Cream, shape)
                    .border(BananaTheme.borders.thick, BananaColors.Ink, shape)
                    .padding(horizontal = sizes.pillPaddingH),
            ) {
                Text(next, style = BananaTheme.type.celebratePill, color = BananaColors.Ink, textAlign = TextAlign.Center)
            }
        }
    }
}

/** 1.1 in "title scale 0.6 → 1.1 → 1" (08 caption). */
private const val CLEAR_TITLE_PEAK = 1.1f

/** Where the five 08 leaves land: centre (dp, frame coordinates) and angle, from spec 08. */
@Immutable
data class LeafPlacement(val centerX: Dp, val centerY: Dp, val rotation: Float)

/** Spec 08: [0,116 47x54] −30°, [258,136 51x53] 40°, [38,422 53x42] 70°, [277,467 53x51] −50°, [145,557 39x52] 15°. */
val LevelClearLeaves: List<LeafPlacement> = listOf(
    LeafPlacement(23.5.dp, 143.dp, -30f),
    LeafPlacement(283.5.dp, 162.5.dp, 40f),
    LeafPlacement(64.5.dp, 443.dp, 70f),
    LeafPlacement(303.5.dp, 492.5.dp, -50f),
    LeafPlacement(164.5.dp, 583.dp, 15f),
)

/** 08: five leaves fall 40 dp and turn into place (600 ms, emphasized decelerate). */
@Composable
fun FallingLeaves(modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    val motion = BananaTheme.motion
    val fall = remember { Animatable(if (motion.leavesFall == 0) 1f else 0f) }
    LaunchedEffect(Unit) { fall.animateTo(1f, tween(motion.leavesFall, easing = BananaMotion.emphasizedDecelerate)) }
    Box(modifier.fillMaxSize()) {
        LevelClearLeaves.forEach { leaf ->
            Box(
                Modifier
                    .offset(x = leaf.centerX - sizes.leafWidth / 2, y = leaf.centerY - sizes.leafHeight / 2)
                    .size(sizes.leafWidth, sizes.leafHeight)
                    .graphicsLayer {
                        translationY = -sizes.leafFall.toPx() * (1f - fall.value)
                        rotationZ = leaf.rotation * fall.value
                    },
            ) { BananaArt(R.drawable.leaf, Modifier.fillMaxSize()) }
        }
    }
}
