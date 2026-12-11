package com.simobr.bananabrain.feature.closet.state

import com.simobr.bananabrain.core.designsystem.component.KikiOutfit
import com.simobr.bananabrain.core.designsystem.component.OutfitCardState
import com.simobr.bananabrain.core.domain.economy.Economy
import com.simobr.bananabrain.core.domain.model.LedgerEntry
import com.simobr.bananabrain.core.domain.rules.EconomyRules

/** Pure: ledger + equipped outfit → what 17 draws. Owned = default or an outfit_{id} row. */
object ClosetUiMapper {

    fun state(
        ledger: List<LedgerEntry>,
        equippedId: String,
        rules: EconomyRules,
        economy: Economy,
        offerId: String?,
    ): ClosetUiState {
        val balance = economy.balance(ledger)
        val owned = economy.ownedOutfits(ledger)
        // An equipped outfit that is no longer owned (progress reset) shows the default.
        val wearing = equippedId.takeIf { it in owned } ?: rules.defaultOutfitId
        val cards = rules.outfitNames.map { (id, name) ->
            val cost = rules.outfitCost.getValue(id)
            OutfitCardUi(
                id = id,
                name = name,
                outfit = KikiOutfit.fromContentId(id),
                state = when {
                    id == wearing -> OutfitCardState.Equipped
                    id in owned -> OutfitCardState.Owned
                    balance >= cost -> OutfitCardState.ForSale(cost)
                    else -> OutfitCardState.CantAfford(cost)
                },
            )
        }
        val offer = offerId?.takeIf { it !in owned }?.let { id ->
            OutfitOfferUi(id, rules.outfitNames.getValue(id), KikiOutfit.fromContentId(id), rules.outfitCost.getValue(id), balance)
        }
        return ClosetUiState(
            balance = balance,
            equippedName = rules.outfitNames.getValue(wearing),
            equipped = KikiOutfit.fromContentId(wearing),
            cards = cards,
            offer = offer,
        )
    }
}
