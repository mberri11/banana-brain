package com.simobr.bananabrain.core.domain.economy

import com.simobr.bananabrain.core.domain.model.LedgerEntry
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.rules.EconomyRules
import com.simobr.bananabrain.core.domain.model.localDate
import java.time.Clock

/** Ledger reasons, docs/LOGIC.md "Economy". */
object LedgerReason {
    const val DAILY_OPEN = "daily_open"
    const val NEW_BEST = "new_best"
    const val DAILY_COMPLETE = "daily_complete"
    const val AD_REWARD = "ad_reward"
    const val STEAL = "steal"
    const val SECOND_CHANCE = "second_chance"
    private const val BEAT_KIKI_PREFIX = "beat_kiki_"
    private const val UNLOCK_PREFIX = "unlock_"
    private const val OUTFIT_PREFIX = "outfit_"

    fun beatKiki(mode: Mode): String = BEAT_KIKI_PREFIX + mode.key
    fun unlock(mode: Mode): String = UNLOCK_PREFIX + mode.key
    fun outfit(id: String): String = OUTFIT_PREFIX + id

    fun unlockedMode(reason: String): Mode? =
        reason.removePrefixOrNull(UNLOCK_PREFIX)?.let { key -> Mode.entries.firstOrNull { it.key == key } }

    fun outfitId(reason: String): String? = reason.removePrefixOrNull(OUTFIT_PREFIX)

    private fun String.removePrefixOrNull(prefix: String): String? =
        if (startsWith(prefix) && length > prefix.length) removePrefix(prefix) else null
}

sealed interface SpendOutcome {
    data class Spent(val entry: LedgerEntry) : SpendOutcome
    data object NotForSale : SpendOutcome
    data object AlreadyOwned : SpendOutcome
    data class ShortOfPeels(val balance: Int, val cost: Int) : SpendOutcome
}

/** Something peels can buy. */
sealed interface Purchase {
    data object Steal : Purchase
    data object SecondChance : Purchase
    data class UnlockMode(val mode: Mode) : Purchase
    data class Outfit(val id: String) : Purchase
}

/**
 * Pure functions over the ledger. Balance, ownership (modes, outfits) and "first of the day" are all
 * derived from the entries; nothing is stored next to them. Local days come from [clock]'s zone.
 */
class Economy(private val rules: EconomyRules, private val clock: Clock) {

    fun balance(ledger: List<LedgerEntry>): Int = ledger.sumOf { it.amount }

    fun canAfford(ledger: List<LedgerEntry>, cost: Int): Boolean = balance(ledger) >= cost

    /** Endless and Daily are free; Blitz / Reverse once their unlock_* entry exists. */
    fun ownedModes(ledger: List<LedgerEntry>): Set<Mode> =
        Mode.entries.filter { rules.unlockCost[it] == null }.toSet() +
            ledger.mapNotNull { LedgerReason.unlockedMode(it.reason) }.filter { it in rules.unlockCost }

    /** The free default outfit plus every outfit_{id} entry for a known outfit. */
    fun ownedOutfits(ledger: List<LedgerEntry>): Set<String> =
        setOf(rules.defaultOutfitId) +
            ledger.mapNotNull { LedgerReason.outfitId(it.reason) }.filter { it in rules.outfitCost }

    fun hasBeatenKiki(ledger: List<LedgerEntry>, mode: Mode): Boolean =
        ledger.any { it.reason == LedgerReason.beatKiki(mode) }

    /** First open of the local day: no daily_open entry dated today. */
    fun dailyOpenDue(ledger: List<LedgerEntry>): Boolean =
        ledger.none { it.reason == LedgerReason.DAILY_OPEN && isToday(it.timeMs) }

    /** +3 for the first rewarded peels ad of the local day, +2 after that. */
    fun adRewardAmount(ledger: List<LedgerEntry>): Int =
        if (ledger.any { it.reason == LedgerReason.AD_REWARD && isToday(it.timeMs) }) {
            rules.adRewardAfter
        } else {
            rules.adRewardFirstOfDay
        }

    // ---- earn -------------------------------------------------------------------------------

    fun dailyOpen(): LedgerEntry = entry(rules.dailyOpen, LedgerReason.DAILY_OPEN)
    fun newBest(): LedgerEntry = entry(rules.newBest, LedgerReason.NEW_BEST)
    fun beatKiki(mode: Mode): LedgerEntry = entry(rules.beatKiki, LedgerReason.beatKiki(mode))
    fun dailyComplete(): LedgerEntry = entry(rules.dailyComplete, LedgerReason.DAILY_COMPLETE)
    fun adReward(ledger: List<LedgerEntry>): LedgerEntry = entry(adRewardAmount(ledger), LedgerReason.AD_REWARD)

    // ---- spend ------------------------------------------------------------------------------

    /** Cost in peels, or null when it cannot be bought (free mode, unknown or free outfit). */
    fun cost(purchase: Purchase): Int? = when (purchase) {
        Purchase.Steal -> rules.stealCost
        Purchase.SecondChance -> rules.secondChanceCost
        is Purchase.UnlockMode -> rules.unlockCost[purchase.mode]
        is Purchase.Outfit -> rules.outfitCost[purchase.id]?.takeIf { it > 0 }
    }

    /** Ledger reason written for [purchase]. */
    fun reason(purchase: Purchase): String = when (purchase) {
        Purchase.Steal -> LedgerReason.STEAL
        Purchase.SecondChance -> LedgerReason.SECOND_CHANCE
        is Purchase.UnlockMode -> LedgerReason.unlock(purchase.mode)
        is Purchase.Outfit -> LedgerReason.outfit(purchase.id)
    }

    /** Unlocks and outfits are bought once; Steal and Second chance every time. */
    fun isOneTime(purchase: Purchase): Boolean = purchase is Purchase.UnlockMode || purchase is Purchase.Outfit

    /**
     * The one spend rule. [balance] = sum of the ledger; [rowExists] = a ledger row with
     * [reason] (purchase) already exists. P04 calls this inside one Room transaction.
     */
    fun decideSpend(purchase: Purchase, balance: Int, rowExists: Boolean): SpendOutcome {
        val cost = cost(purchase) ?: return SpendOutcome.NotForSale
        if (isOneTime(purchase) && rowExists) return SpendOutcome.AlreadyOwned
        if (balance < cost) return SpendOutcome.ShortOfPeels(balance = balance, cost = cost)
        return SpendOutcome.Spent(entry(-cost, reason(purchase)))
    }

    /** The entry to write for [purchase] given the whole ledger, or null when not allowed. */
    fun spend(ledger: List<LedgerEntry>, purchase: Purchase): LedgerEntry? {
        val reason = reason(purchase)
        val outcome = decideSpend(purchase, balance(ledger), ledger.any { it.reason == reason })
        return (outcome as? SpendOutcome.Spent)?.entry
    }

    /** The default outfit, or one with an outfit_{id} row. */
    fun canWear(ledger: List<LedgerEntry>, outfitId: String): Boolean = outfitId in ownedOutfits(ledger)

    private fun entry(amount: Int, reason: String) = LedgerEntry(amount, reason, clock.millis())

    private fun isToday(timeMs: Long): Boolean = clock.localDate(timeMs) == clock.localDate()
}
