package com.simobr.bananabrain.feature.closet.state

import androidx.compose.runtime.Immutable
import com.simobr.bananabrain.core.designsystem.component.KikiOutfit
import com.simobr.bananabrain.core.designsystem.component.OutfitCardState

/** One Closet card: the outfit, its content name, and Wearing / Wear / price / can't afford. */
@Immutable
data class OutfitCardUi(val id: String, val name: String, val outfit: KikiOutfit, val state: OutfitCardState)

/** The buy dialog of one outfit: "Buy Party hat for 8 peels?", or the 19b-like shortfall when short. */
@Immutable
data class OutfitOfferUi(val id: String, val name: String, val outfit: KikiOutfit, val cost: Int, val balance: Int) {
    /** Peels still missing; 0 = it can be bought now. */
    val shortBy: Int get() = (cost - balance).coerceAtLeast(0)
}

/** 17: balance (ledger SUM), the equipped outfit (preview + sentence), the cards, the open dialog. */
@Immutable
data class ClosetUiState(
    val balance: Int,
    val equippedName: String,
    val equipped: KikiOutfit,
    val cards: List<OutfitCardUi>,
    val offer: OutfitOfferUi?,
)
