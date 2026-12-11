package com.simobr.bananabrain.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.modifier.rounded
import com.simobr.bananabrain.core.designsystem.theme.BananaAlpha
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme

/** Outfit card states: equipped, owned, for sale, can't afford. */
sealed interface OutfitCardState {
    data object Equipped : OutfitCardState
    data object Owned : OutfitCardState
    data class ForSale(val price: Int) : OutfitCardState
    data class CantAfford(val price: Int) : OutfitCardState
}

/**
 * Closet outfit card, 104 dp wide, radius 18: Kiki idle in the outfit, the name, then
 * "✓ Wearing" (equipped, 4 dp border, cream), a "Wear" pill (owned), a pink price pill (for sale)
 * or a disabled price pill on a 70 % card (can't afford).
 */
@Composable
fun OutfitCard(
    name: String,
    outfit: KikiOutfit,
    state: OutfitCardState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sizes = BananaTheme.sizes
    val type = BananaTheme.type
    val shape = rounded(BananaTheme.radii.outfitCard)
    val equipped = state == OutfitCardState.Equipped
    // 17: equip → the border goes 2 → 4 dp in 150 ms.
    val border by animateDpAsState(
        if (equipped) BananaTheme.borders.heavy else BananaTheme.borders.thin,
        tween(BananaTheme.motion.outfitBorder),
        label = "outfitBorder",
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(sizes.outfitCardGap),
        modifier = modifier
            .defaultMinSize(minWidth = sizes.outfitCardWidth, minHeight = sizes.outfitCardMinHeight)
            .alpha(if (state is OutfitCardState.CantAfford) BananaAlpha.cantAffordCard else 1f)
            .clip(shape)
            .background(if (equipped) BananaColors.Cream else BananaColors.White, shape)
            .border(border, BananaColors.Ink, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(border + sizes.outfitCardPadding),
    ) {
        KikiImage(
            pose = KikiPose.Idle,
            outfit = outfit,
            contentDescription = null,
            modifier = Modifier.size(sizes.outfitKikiWidth, sizes.outfitKikiHeight),
        )
        Text(name, style = type.outfitName, color = BananaColors.Ink)
        when (state) {
            OutfitCardState.Equipped -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(sizes.outfitWearingGap),
            ) {
                BananaIcon(R.drawable.ic_check, tint = BananaColors.Jungle, size = sizes.outfitWearingIcon)
                Text(stringResource(R.string.ds_outfit_wearing), style = type.outfitStatus, color = BananaColors.Jungle)
            }
            OutfitCardState.Owned -> {
                val pill = rounded(BananaTheme.radii.pill)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .defaultMinSize(minHeight = sizes.outfitPillMinHeight)
                        .border(BananaTheme.borders.thin, BananaColors.Ink, pill)
                        .padding(horizontal = sizes.outfitWearPaddingH),
                ) {
                    Text(stringResource(R.string.ds_outfit_wear), style = type.outfitStatus, color = BananaColors.Ink)
                }
            }
            is OutfitCardState.ForSale -> PricePill(state.price, affordable = true)
            is OutfitCardState.CantAfford -> PricePill(state.price, affordable = false)
        }
    }
}

@Composable
private fun PricePill(price: Int, affordable: Boolean) {
    val sizes = BananaTheme.sizes
    val pill = rounded(BananaTheme.radii.pill)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(sizes.outfitPriceGap),
        modifier = Modifier
            .defaultMinSize(minHeight = sizes.outfitPillMinHeight)
            .background(if (affordable) BananaColors.PinkAction else BananaColors.DisabledFill, pill)
            .border(BananaTheme.borders.thin, if (affordable) BananaColors.Ink else BananaColors.DisabledBorder, pill)
            .padding(start = sizes.outfitPricePaddingStart, end = sizes.outfitPricePaddingEnd),
    ) {
        BananaArt(R.drawable.peel_coin, Modifier.size(sizes.peelCoinOutfit))
        Text(
            price.toString(),
            style = BananaTheme.type.outfitPrice,
            color = if (affordable) BananaColors.Ink else BananaColors.DisabledText,
        )
    }
}
