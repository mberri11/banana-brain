package com.simobr.bananabrain.core.domain

import com.simobr.bananabrain.core.domain.economy.Economy
import com.simobr.bananabrain.core.domain.economy.Purchase
import com.simobr.bananabrain.core.domain.model.LedgerEntry
import com.simobr.bananabrain.core.domain.model.Mode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

/** docs/LOGIC.md "Economy": every earn and spend, balance, ownership derived from the ledger. */
class EconomyTest {

    private val zone = ZoneId.of("Africa/Casablanca")
    private val now = ZonedDateTime.of(2026, 12, 9, 10, 0, 0, 0, zone)
    private val nowMs = now.toInstant().toEpochMilli()
    private val midnightMs = now.toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()
    private val economy = Economy(Logic.economy, Clock.fixed(Instant.ofEpochMilli(nowMs), zone))

    private fun e(amount: Int, reason: String, timeMs: Long = nowMs - 1) = LedgerEntry(amount, reason, timeMs)

    private fun wallet(peels: Int) = listOf(e(peels, "daily_open"))

    // ---- balance ----------------------------------------------------------------------------

    @Test
    fun balance_isTheSumOfTheLedger() {
        assertEquals(0, economy.balance(emptyList()))
        assertEquals(6, economy.balance(listOf(e(2, "daily_open"), e(5, "beat_kiki_endless"), e(-2, "steal"), e(1, "new_best"))))
    }

    @Test
    fun canAfford_boundary() {
        assertFalse(economy.canAfford(wallet(9), 10))
        assertTrue(economy.canAfford(wallet(10), 10))
    }

    // ---- earn -------------------------------------------------------------------------------

    @Test
    fun earn_amountsAndReasons() {
        assertEquals(LedgerEntry(2, "daily_open", nowMs), economy.dailyOpen())
        assertEquals(LedgerEntry(1, "new_best", nowMs), economy.newBest())
        assertEquals(LedgerEntry(3, "daily_complete", nowMs), economy.dailyComplete())
        assertEquals(LedgerEntry(5, "beat_kiki_endless", nowMs), economy.beatKiki(Mode.ENDLESS))
        assertEquals(LedgerEntry(5, "beat_kiki_daily", nowMs), economy.beatKiki(Mode.DAILY))
        assertEquals(LedgerEntry(5, "beat_kiki_blitz", nowMs), economy.beatKiki(Mode.BLITZ))
        assertEquals(LedgerEntry(5, "beat_kiki_reverse", nowMs), economy.beatKiki(Mode.REVERSE))
    }

    @Test
    fun adReward_firstOfTheDayIs3_thenIs2() {
        assertEquals(LedgerEntry(3, "ad_reward", nowMs), economy.adReward(emptyList()))
        assertEquals(LedgerEntry(2, "ad_reward", nowMs), economy.adReward(listOf(e(3, "ad_reward", midnightMs))))
    }

    @Test
    fun adReward_yesterdaysAdDoesNotCount_localMidnightBoundary() {
        assertEquals(3, economy.adRewardAmount(listOf(e(3, "ad_reward", midnightMs - 1))))
        assertEquals(2, economy.adRewardAmount(listOf(e(3, "ad_reward", midnightMs))))
    }

    @Test
    fun adReward_otherReasonsTodayDoNotCount() {
        assertEquals(3, economy.adRewardAmount(listOf(e(2, "daily_open"), e(-2, "steal"))))
    }

    @Test
    fun dailyOpen_oncePerLocalDay() {
        assertTrue(economy.dailyOpenDue(emptyList()))
        assertTrue(economy.dailyOpenDue(listOf(e(2, "daily_open", midnightMs - 1))))
        assertFalse(economy.dailyOpenDue(listOf(e(2, "daily_open", midnightMs))))
    }

    // ---- spend ------------------------------------------------------------------------------

    @Test
    fun spend_amountsAndReasons() {
        val rich = wallet(100)
        assertEquals(LedgerEntry(-2, "steal", nowMs), economy.spend(rich, Purchase.Steal))
        assertEquals(LedgerEntry(-3, "second_chance", nowMs), economy.spend(rich, Purchase.SecondChance))
        assertEquals(LedgerEntry(-10, "unlock_blitz", nowMs), economy.spend(rich, Purchase.UnlockMode(Mode.BLITZ)))
        assertEquals(LedgerEntry(-10, "unlock_reverse", nowMs), economy.spend(rich, Purchase.UnlockMode(Mode.REVERSE)))
        for (id in listOf("party_hat", "sunglasses", "lab_coat", "boxing_gloves", "crown", "bow_tie")) {
            assertEquals(LedgerEntry(-8, "outfit_$id", nowMs), economy.spend(rich, Purchase.Outfit(id)))
        }
    }

    @Test
    fun spend_needsTheFullCost_boundaries() {
        assertNull(economy.spend(wallet(1), Purchase.Steal))
        assertEquals(-2, economy.spend(wallet(2), Purchase.Steal)?.amount)
        assertNull(economy.spend(wallet(2), Purchase.SecondChance))
        assertEquals(-3, economy.spend(wallet(3), Purchase.SecondChance)?.amount)
        assertNull(economy.spend(wallet(9), Purchase.UnlockMode(Mode.BLITZ)))
        assertEquals(-10, economy.spend(wallet(10), Purchase.UnlockMode(Mode.BLITZ))?.amount)
        assertNull(economy.spend(wallet(7), Purchase.Outfit("crown")))
        assertEquals(-8, economy.spend(wallet(8), Purchase.Outfit("crown"))?.amount)
    }

    @Test
    fun spend_neverTwiceForSomethingOwned() {
        val ledger = wallet(100) + e(-10, "unlock_blitz") + e(-8, "outfit_crown")
        assertNull(economy.spend(ledger, Purchase.UnlockMode(Mode.BLITZ)))
        assertNull(economy.spend(ledger, Purchase.Outfit("crown")))
        assertEquals(-10, economy.spend(ledger, Purchase.UnlockMode(Mode.REVERSE))?.amount)
        // consumables can be bought again
        assertEquals(-2, economy.spend(ledger + e(-2, "steal"), Purchase.Steal)?.amount)
    }

    @Test
    fun spend_freeOrUnknownIsNotForSale() {
        val rich = wallet(100)
        assertNull(economy.spend(rich, Purchase.UnlockMode(Mode.ENDLESS)))
        assertNull(economy.spend(rich, Purchase.UnlockMode(Mode.DAILY)))
        assertNull(economy.spend(rich, Purchase.Outfit("default")))
        assertNull(economy.spend(rich, Purchase.Outfit("top_hat")))
    }

    // ---- ownership (derived, no Unlocks store) ------------------------------------------------

    @Test
    fun ownedModes_endlessAndDailyFree_blitzReverseFromUnlockEntries() {
        assertEquals(setOf(Mode.ENDLESS, Mode.DAILY), economy.ownedModes(emptyList()))
        assertEquals(setOf(Mode.ENDLESS, Mode.DAILY, Mode.BLITZ), economy.ownedModes(listOf(e(-10, "unlock_blitz"))))
        assertEquals(
            Mode.entries.toSet(),
            economy.ownedModes(listOf(e(-10, "unlock_blitz"), e(-10, "unlock_reverse"))),
        )
    }

    @Test
    fun ownedOutfits_defaultPlusOutfitEntries_unknownIgnored() {
        assertEquals(setOf("default"), economy.ownedOutfits(emptyList()))
        assertEquals(
            setOf("default", "crown"),
            economy.ownedOutfits(listOf(e(-8, "outfit_crown"), e(-8, "outfit_top_hat"))),
        )
    }

    @Test
    fun hasBeatenKiki_perMode() {
        val ledger = listOf(e(5, "beat_kiki_blitz"))
        assertTrue(economy.hasBeatenKiki(ledger, Mode.BLITZ))
        assertFalse(economy.hasBeatenKiki(ledger, Mode.ENDLESS))
    }
}
