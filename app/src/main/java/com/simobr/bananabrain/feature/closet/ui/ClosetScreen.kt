package com.simobr.bananabrain.feature.closet.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.component.KikiImage
import com.simobr.bananabrain.core.designsystem.component.KikiPose
import com.simobr.bananabrain.core.designsystem.component.OutfitCard
import com.simobr.bananabrain.core.designsystem.component.OverlayDialog
import com.simobr.bananabrain.core.designsystem.component.PeelsChip
import com.simobr.bananabrain.core.designsystem.component.PeelsOfferContent
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.feature.closet.state.ClosetUiState
import com.simobr.bananabrain.feature.closet.state.OutfitOfferUi

/** What the Closet's buttons do. */
class ClosetActions(
    val onCard: (String) -> Unit = {},
    val onPeels: () -> Unit = {},
    val onBuy: () -> Unit = {},
    val onGetPeels: () -> Unit = {},
    val onDismissOffer: () -> Unit = {},
)

/**
 * 17 Closet: "Closet" + the peels chip; Kiki in the equipped outfit and "Kiki is wearing the
 * **Crown**. …"; the outfits grid (Adaptive 96 dp: 3 columns at 360 dp, 2 at 320 dp or font
 * 1.3×; it scrolls, the header stays); the tabs ([bottomBar]). The buy dialog draws over all.
 */
@Composable
fun ClosetScreen(state: ClosetUiState, actions: ClosetActions, bottomBar: @Composable () -> Unit) {
    val sizes = BananaTheme.sizes
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .background(BananaColors.Banana),
        ) {
            Spacer(
                Modifier.windowInsetsTopHeight(
                    WindowInsets.statusBars.union(WindowInsets(top = BananaTheme.spacing.safeTop)),
                ),
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(sizes.closetGap),
                modifier = Modifier
                    .weight(1f)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .padding(horizontal = sizes.closetPaddingH),
            ) {
                ClosetHeader(state.balance, actions.onPeels)
                WearingRow(state)
                LazyVerticalGrid(
                    // Handoff 17: 3 columns at 360 dp, 2 at 320 dp or font 1.3× (the min cell grows with the font).
                    columns = GridCells.Adaptive(sizes.outfitGridMinCell * LocalDensity.current.fontScale),
                    horizontalArrangement = Arrangement.spacedBy(sizes.outfitGridGap),
                    verticalArrangement = Arrangement.spacedBy(sizes.outfitGridGap),
                    contentPadding = PaddingValues(bottom = sizes.closetGap),
                    modifier = Modifier.weight(1f),
                ) {
                    items(state.cards, key = { it.id }) { card ->
                        OutfitCard(
                            name = card.name,
                            outfit = card.outfit,
                            state = card.state,
                            onClick = { actions.onCard(card.id) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            bottomBar()
        }
        state.offer?.let { offer ->
            BackHandler { actions.onDismissOffer() }
            OutfitOfferDialog(offer, actions)
        }
    }
}

@Composable
private fun ClosetHeader(balance: Int, onPeels: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(BananaTheme.sizes.closetHeaderHeight),
    ) {
        Text(
            stringResource(R.string.closet_title),
            style = BananaTheme.type.closetTitle,
            color = BananaColors.Ink,
            modifier = Modifier.weight(1f),
        )
        PeelsChip(balance, pluralStringResource(R.plurals.cd_peels, balance, balance), onClick = onPeels)
    }
}

/** Kiki in the equipped outfit (200 ms scale bounce on equip) and the sentence, name in bold. */
@Composable
private fun WearingRow(state: ClosetUiState) {
    val sizes = BananaTheme.sizes
    val motion = BananaTheme.motion
    val scale = remember { Animatable(1f) }
    // Bounce only when the outfit changes here, not when the screen first shows.
    var shown by remember { mutableStateOf(state.equipped) }
    LaunchedEffect(state.equipped) {
        if (state.equipped == shown) return@LaunchedEffect
        shown = state.equipped
        scale.animateTo(sizes.equipBounceScale, tween(motion.equipBounce / 2))
        scale.animateTo(1f, tween(motion.equipBounce / 2))
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(sizes.closetGap),
        modifier = Modifier.fillMaxWidth(),
    ) {
        KikiImage(
            KikiPose.Idle,
            Modifier
                .size(sizes.closetKikiWidth, sizes.closetKikiHeight)
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                },
            state.equipped,
            contentDescription = null,
        )
        Text(
            boldName(stringResource(R.string.closet_wearing, state.equippedName), state.equippedName),
            style = BananaTheme.type.closetBlurb,
            color = BananaColors.Ink,
            modifier = Modifier.weight(1f),
        )
    }
}

/** [text] with the first [name] in it bold (700), as the design's <b>. */
private fun boldName(text: String, name: String): AnnotatedString = buildAnnotatedString {
    val at = text.indexOf(name)
    if (at < 0) {
        append(text)
        return@buildAnnotatedString
    }
    append(text.substring(0, at))
    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(name) }
    append(text.substring(at + name.length))
}

/**
 * The buy dialog (no frame; laid out like 19): Kiki in the outfit, "Buy Party hat for 8 peels?",
 * "8 peels · you have 23", Not now / Buy. Short → "You need 3 more peels." and "Get peels" (19b).
 */
@Composable
private fun OutfitOfferDialog(offer: OutfitOfferUi, actions: ClosetActions) {
    val sizes = BananaTheme.sizes
    val short = offer.shortBy > 0
    OverlayDialog(onDismiss = actions.onDismissOffer) {
        PeelsOfferContent(
            art = {
                KikiImage(
                    KikiPose.Idle,
                    Modifier.size(sizes.outfitKikiWidth, sizes.outfitKikiHeight),
                    offer.outfit,
                    contentDescription = stringResource(R.string.closet_cd_outfit, offer.name),
                )
            },
            title = pluralStringResource(R.plurals.closet_buy_title, offer.cost, offer.name, offer.cost),
            body = null,
            cost = pluralStringResource(R.plurals.shop_cost_line, offer.cost, offer.cost, offer.balance),
            shortfall = if (short) pluralStringResource(R.plurals.shop_shortfall, offer.shortBy, offer.shortBy) else null,
            dismissText = stringResource(R.string.unlock_not_now),
            onDismiss = actions.onDismissOffer,
            confirmText = stringResource(if (short) R.string.unlock_get_peels else R.string.closet_buy),
            onConfirm = if (short) actions.onGetPeels else actions.onBuy,
        )
    }
}
