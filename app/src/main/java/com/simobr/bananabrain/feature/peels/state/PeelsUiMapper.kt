package com.simobr.bananabrain.feature.peels.state

import com.simobr.bananabrain.core.ads.RewardedOffer
import com.simobr.bananabrain.core.domain.economy.Economy
import com.simobr.bananabrain.core.domain.economy.LedgerReason
import com.simobr.bananabrain.core.domain.model.LedgerEntry
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.rules.EconomyRules
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime

/** Pure: ledger + content → what 18 draws. */
object PeelsUiMapper {

    /** The design shows the latest three rows. */
    const val HISTORY_ROWS = 3

    fun state(ledger: List<LedgerEntry>, rules: EconomyRules, economy: Economy, clock: Clock, ad: RewardedOffer): PeelsUiState {
        val today = LocalDateTime.now(clock).toLocalDate()
        return PeelsUiState(
            balance = economy.balance(ledger),
            adAmount = economy.adRewardAmount(ledger),
            ad = ad,
            earnDailyOpen = rules.dailyOpen,
            earnNewBest = rules.newBest,
            earnBeatKiki = rules.beatKiki,
            earnDaily = rules.dailyComplete,
            earnAdFirst = rules.adRewardFirstOfDay,
            earnAdAfter = rules.adRewardAfter,
            spendSteal = rules.stealCost,
            spendSecondChance = rules.secondChanceCost,
            spendBlitz = rules.unlockCost.getValue(Mode.BLITZ),
            spendReverse = rules.unlockCost.getValue(Mode.REVERSE),
            spendOutfit = outfitPrice(rules),
            history = ledger
                .sortedWith(compareByDescending<LedgerEntry> { it.timeMs })
                .take(HISTORY_ROWS)
                .map { e ->
                    val at = LocalDateTime.ofInstant(Instant.ofEpochMilli(e.timeMs), clock.zone)
                    HistoryEntryUi(e.amount, reason(e.reason, rules), at, today = at.toLocalDate() == today)
                },
        )
    }

    /** "each outfit 8": every paid outfit has the same price in content. */
    fun outfitPrice(rules: EconomyRules): Int =
        rules.outfitCost.values.filter { it > 0 }.distinct().single()

    fun reason(reason: String, rules: EconomyRules): ReasonUi = when (reason) {
        LedgerReason.DAILY_OPEN -> ReasonUi.DailyOpen
        LedgerReason.NEW_BEST -> ReasonUi.NewBest
        LedgerReason.DAILY_COMPLETE -> ReasonUi.DailyComplete
        LedgerReason.AD_REWARD -> ReasonUi.AdReward
        LedgerReason.STEAL -> ReasonUi.Steal
        LedgerReason.SECOND_CHANCE -> ReasonUi.SecondChance
        else -> LedgerReason.unlockedMode(reason)?.let { ReasonUi.Unlock(it) }
            ?: Mode.entries.firstOrNull { reason == LedgerReason.beatKiki(it) }?.let { ReasonUi.BeatKiki(it) }
            ?: LedgerReason.outfitId(reason)?.let { id -> rules.outfitNames[id]?.let { ReasonUi.Outfit(it) } }
            ?: ReasonUi.Other(reason)
    }
}
