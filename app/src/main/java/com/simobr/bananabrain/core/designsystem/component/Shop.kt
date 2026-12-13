package com.simobr.bananabrain.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animate
import androidx.compose.foundation.gestures.DraggableState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.modifier.rounded
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaMotion
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme

/** Enters once, on first composition (a sheet or dialog that just opened). */
@Composable
private fun rememberEntered(): MutableTransitionState<Boolean> =
    remember { MutableTransitionState(false).apply { targetState = true } }

/**
 * 18 sheet over the screen below: ink 55 % scrim (tap = [onDismiss]), then the cream sheet from
 * [BananaTheme.sizes.peelsSheetTop] to the bottom, rising 300 ms emphasized decelerate. A swipe
 * down closes it too, as M3's ModalBottomSheet does: dragged past
 * [BananaTheme.sizes.sheetDismissDrag] or flung faster than [BananaTheme.sizes.sheetDismissVelocity]
 * per second it drops (200 ms) and calls [onDismiss]; otherwise it springs back. The sheet's own
 * scrolling content hands it the pull once scrolled to the top (nested scroll).
 */
@Composable
fun OverlaySheet(onDismiss: () -> Unit, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val motion = BananaTheme.motion
    val sizes = BananaTheme.sizes
    val entered = rememberEntered()
    val noRipple = remember { MutableInteractionSource() }
    val drag = rememberSheetDrag(
        dismissPx = with(LocalDensity.current) { sizes.sheetDismissDrag.toPx() },
        velocityPx = with(LocalDensity.current) { sizes.sheetDismissVelocity.toPx() },
        dropMs = motion.sheetDrop,
        onDismiss = onDismiss,
    )
    Box(modifier.fillMaxSize()) {
        AnimatedVisibility(entered, enter = fadeIn(tween(motion.sheetScrim))) {
            Scrim(Modifier.clickable(interactionSource = noRipple, indication = null, onClick = onDismiss))
        }
        AnimatedVisibility(
            entered,
            enter = slideInVertically(tween(motion.sheetRise, easing = BananaMotion.emphasizedDecelerate)) { it },
            modifier = Modifier
                .fillMaxSize()
                .padding(top = BananaTheme.sizes.peelsSheetTop),
        ) {
            SheetSurface(
                Modifier
                    .fillMaxSize()
                    .testTag(OVERLAY_SHEET_TAG)
                    .onSizeChanged { drag.heightPx = it.height.toFloat() }
                    .offset { IntOffset(0, drag.offsetPx.roundToInt()) }
                    .nestedScroll(drag.connection)
                    .draggable(
                        state = drag.draggable,
                        orientation = Orientation.Vertical,
                        onDragStopped = { velocity -> drag.settle(velocity) },
                    )
                    .clickable(interactionSource = noRipple, indication = null) {},
                content = content,
            )
        }
    }
}

/** Test tag of the [OverlaySheet] surface (swipe tests). */
const val OVERLAY_SHEET_TAG = "overlay_sheet"

/** The sheet's drag offset (0 = open, down is positive) and how a drag ends. */
@Stable
private class SheetDrag(
    private val scope: CoroutineScope,
    private val dismissPx: Float,
    private val velocityPx: Float,
    private val dropMs: Int,
    private val onDismiss: () -> Unit,
) {
    var offsetPx by mutableFloatStateOf(0f)
    var heightPx by mutableFloatStateOf(0f)
    private var dismissed = false

    val draggable = DraggableState { delta -> offsetPx = (offsetPx + delta).coerceAtLeast(0f) }

    /** Content scrolled to its top hands the downward pull to the sheet; an upward pull first closes the gap. */
    val connection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (available.y >= 0f || offsetPx <= 0f) return Offset.Zero
            val used = maxOf(available.y, -offsetPx)
            offsetPx += used
            return Offset(0f, used)
        }

        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            if (source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
            offsetPx += available.y
            return Offset(0f, available.y)
        }

        override suspend fun onPreFling(available: Velocity): Velocity {
            if (offsetPx <= 0f) return Velocity.Zero
            settle(available.y)
            return available
        }
    }

    fun settle(velocity: Float) {
        if (dismissed) return
        val close = offsetPx > dismissPx || velocity > velocityPx
        if (close) dismissed = true
        val target = if (close) maxOf(heightPx, offsetPx) else 0f
        scope.launch {
            animate(offsetPx, target, animationSpec = tween(dropMs)) { value, _ -> offsetPx = value }
            if (close) onDismiss()
        }
    }
}

@Composable
private fun rememberSheetDrag(dismissPx: Float, velocityPx: Float, dropMs: Int, onDismiss: () -> Unit): SheetDrag {
    val scope = rememberCoroutineScope()
    val dismiss by rememberUpdatedState(onDismiss)
    return remember(dismissPx, velocityPx, dropMs) { SheetDrag(scope, dismissPx, velocityPx, dropMs) { dismiss() } }
}

/**
 * 19 / Closet dialog over the screen below: ink 55 % scrim (tap = [onDismiss]) and the cream card
 * [top] from the top (19: [BananaTheme.sizes.unlockDialogTop]; not centred, as the frames), 24 dp from each
 * side; scale .9 → 1 + fade, 250 ms emphasized decelerate.
 */
@Composable
fun OverlayDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    top: Dp = BananaTheme.sizes.unlockDialogTop,
    horizontalAlignment: Alignment.Horizontal = Alignment.CenterHorizontally,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sizes = BananaTheme.sizes
    val motion = BananaTheme.motion
    val entered = rememberEntered()
    val noRipple = remember { MutableInteractionSource() }
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier
            .fillMaxSize()
            .background(BananaTheme.scrim())
            .clickable(interactionSource = noRipple, indication = null, onClick = onDismiss)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
            .verticalScroll(rememberScrollState())
            .padding(start = sizes.dialogMarginH, end = sizes.dialogMarginH, top = top),
    ) {
        AnimatedVisibility(
            entered,
            enter = scaleIn(tween(motion.dialogIn, easing = BananaMotion.emphasizedDecelerate), initialScale = DIALOG_START_SCALE) +
                fadeIn(tween(motion.dialogIn, easing = BananaMotion.emphasizedDecelerate)),
        ) {
            DialogSurface(Modifier.clickable(interactionSource = noRipple, indication = null) {}) {
                Column(
                    horizontalAlignment = horizontalAlignment,
                    verticalArrangement = Arrangement.spacedBy(sizes.dialogGap),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(sizes.dialogPadding + BananaTheme.borders.thick),
                    content = content,
                )
            }
        }
    }
}

private const val DIALOG_START_SCALE = 0.9f

/** 19 mode tile: 62 dp, banana, radius 18, 3 dp ink border, the mode icon 30 dp. */
@Composable
fun ModeIconTile(@DrawableRes icon: Int, modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    val shape = rounded(BananaTheme.radii.modeTile)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(sizes.modeTileSize)
            .background(BananaColors.Banana, shape)
            .border(BananaTheme.borders.thick, BananaColors.Ink, shape),
    ) {
        BananaIcon(icon, tint = BananaColors.Ink, size = sizes.modeTileIcon)
    }
}

/** 19 "10 peels · you have 23": white, radius 14, 38 high, coin 22 + text, centred. */
@Composable
fun CostLine(text: String, modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(sizes.costLineGap, Alignment.CenterHorizontally),
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = sizes.costLineMinHeight)
            .background(BananaColors.White, rounded(BananaTheme.radii.costLine)),
    ) {
        BananaArt(R.drawable.peel_coin, Modifier.size(sizes.costLineCoin))
        Text(text, style = BananaTheme.type.costLine, color = BananaColors.Ink)
    }
}

/**
 * The 19 card's content: [art] (the mode tile, or Kiki in the outfit), the title, the body, the
 * cost line, the shortfall line (error ink) when short, then "Not now" + the pink button, at the end.
 */
@Composable
fun ColumnScope.PeelsOfferContent(
    art: @Composable () -> Unit,
    title: String,
    body: String?,
    cost: String,
    shortfall: String?,
    dismissText: String,
    onDismiss: () -> Unit,
    confirmText: String,
    onConfirm: () -> Unit,
) {
    val type = BananaTheme.type
    art()
    // Spec: the title's box is 34 high (Luckiest Guy's ascent + descent), its line 30.
    Box(Modifier.fillMaxWidth().defaultMinSize(minHeight = BananaTheme.sizes.unlockTitleBox), contentAlignment = Alignment.Center) {
        Text(title, style = type.unlockTitle, color = BananaColors.Ink, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
    if (body != null) {
        Text(body, style = type.unlockBody, color = BananaColors.Ink, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
    CostLine(cost)
    if (shortfall != null) {
        Text(shortfall, style = type.shortfall, color = BananaColors.ErrorInk, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BananaTheme.sizes.dialogButtonGap, Alignment.End),
        modifier = Modifier.fillMaxWidth(),
    ) {
        BananaTextButton(dismissText, onDismiss)
        PrimaryButton(text = confirmText, onClick = onConfirm, size = ButtonSize.Small)
    }
}

/** 18 "Your peels" over the balance, the big coin on the left. */
@Composable
fun PeelsBalance(label: String, balance: Int, modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    val type = BananaTheme.type
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(sizes.peelsBalanceGap),
        modifier = modifier.fillMaxWidth(),
    ) {
        BananaArt(R.drawable.peel_coin, Modifier.size(sizes.peelsCoinBig))
        Column {
            Text(label, style = type.peelsLabel, color = BananaColors.KikiBrown)
            // Spec: the number's box is 50 high (the face's ascent + descent), its line 44.
            Box(Modifier.defaultMinSize(minHeight = sizes.peelsBalanceBox), contentAlignment = Alignment.CenterStart) {
                Text(balance.toString(), style = type.peelsBalance, color = BananaColors.Ink)
            }
        }
    }
}

/** 18 "how to earn" row: "+2" in a 60 dp column, then the reason. */
@Composable
fun EarnRow(amount: String, text: String, modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    val type = BananaTheme.type
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(sizes.earnTextGap),
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = sizes.earnRowMinHeight),
    ) {
        Text(amount, style = type.earnAmount, color = BananaColors.Ink, modifier = Modifier.width(sizes.earnAmountWidth))
        Text(text, style = type.earnText, color = BananaColors.Ink, modifier = Modifier.weight(1f))
    }
}

/** One recent ledger row: "+1", "New best", "14:02". */
@Immutable
data class HistoryRowUi(val amount: String, val label: String, val time: String)

/** 18 recent rows: white card, radius 14; 30 dp rows; amount 30 dp, label, time on the right (brown). */
@Composable
fun HistoryCard(rows: List<HistoryRowUi>, modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    val type = BananaTheme.type
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(BananaColors.White, rounded(BananaTheme.radii.costLine))
            .padding(horizontal = sizes.historyPaddingH, vertical = sizes.historyPaddingV),
    ) {
        for (row in rows) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(sizes.historyGap),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = sizes.historyRowHeight),
            ) {
                Text(row.amount, style = type.historyAmount, color = BananaColors.Ink, maxLines = 1, softWrap = false, modifier = Modifier.widthIn(min = sizes.historyAmountWidth))
                Text(row.label, style = type.historyText, color = BananaColors.Ink, modifier = Modifier.weight(1f))
                Text(row.time, style = type.historyText, color = BananaColors.KikiBrown)
            }
        }
    }
}
