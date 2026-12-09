package com.simobr.bananabrain.core.data

import android.app.Application
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.bananabrain.core.domain.economy.Purchase
import com.simobr.bananabrain.core.domain.economy.SpendOutcome
import com.simobr.bananabrain.core.domain.model.LedgerEntry
import com.simobr.bananabrain.core.domain.model.Mode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class LedgerRepositoryTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val casablanca = ZoneId.of("Africa/Casablanca")
    private val env by lazy { DataTestEnv(tmp.root, MutableClock.at(ZonedDateTime.of(2026, 12, 9, 10, 0, 0, 0, casablanca))) }
    private val ledger get() = env.ledger

    @After
    fun tearDown() = env.close()

    /** Earns exactly [peels] with daily_open-free reasons (new_best rows of +1). */
    private suspend fun fund(peels: Int) = repeat(peels) { ledger.earnNewBest() }

    // ---- sums -------------------------------------------------------------------------------

    @Test
    fun balance_isTheSumOfTheRows() = runBlocking {
        assertEquals(0, ledger.balance.first())
        ledger.grantDailyOpenIfDue() // +2
        ledger.earnBeatKikiOnce(Mode.ENDLESS) // +5
        ledger.earnDailyComplete() // +3
        ledger.spend(Purchase.Steal) // −2
        assertEquals(8, ledger.balance.first())
        assertEquals(listOf(2, 5, 3, -2), ledger.entries.first().map { it.amount })
        assertEquals(
            listOf("daily_open", "beat_kiki_endless", "daily_complete", "steal"),
            ledger.all().map { it.reason },
        )
    }

    // ---- spending ---------------------------------------------------------------------------

    @Test
    fun spend_writesTheP03EntryInOneInsert() = runBlocking {
        fund(10)
        val outcome = ledger.spend(Purchase.UnlockMode(Mode.BLITZ))
        val expected = LedgerEntry(-10, "unlock_blitz", env.clock.millis())
        assertEquals(SpendOutcome.Spent(expected), outcome)
        assertEquals(expected, ledger.all().last())
        assertEquals(0, ledger.balance.first())
    }

    @Test
    fun spend_cannotOverspend_boundary() = runBlocking {
        fund(9)
        assertEquals(SpendOutcome.ShortOfPeels(balance = 9, cost = 10), ledger.spend(Purchase.UnlockMode(Mode.REVERSE)))
        assertEquals(9, ledger.all().size) // nothing written
        fund(1)
        assertTrue(ledger.spend(Purchase.UnlockMode(Mode.REVERSE)) is SpendOutcome.Spent)
        assertEquals(0, ledger.balance.first())
        assertEquals(SpendOutcome.ShortOfPeels(balance = 0, cost = 2), ledger.spend(Purchase.Steal))
    }

    @Test
    fun spend_refusesAnUnlockOrOutfitRowThatExists() = runBlocking {
        fund(40)
        assertTrue(ledger.spend(Purchase.UnlockMode(Mode.BLITZ)) is SpendOutcome.Spent)
        assertEquals(SpendOutcome.AlreadyOwned, ledger.spend(Purchase.UnlockMode(Mode.BLITZ)))
        assertTrue(ledger.spend(Purchase.Outfit("crown")) is SpendOutcome.Spent)
        assertEquals(SpendOutcome.AlreadyOwned, ledger.spend(Purchase.Outfit("crown")))
        assertEquals(40 - 10 - 8, ledger.balance.first())
    }

    @Test
    fun spend_consumablesCanBeBoughtAgain() = runBlocking {
        fund(10)
        repeat(2) { assertTrue(ledger.spend(Purchase.Steal) is SpendOutcome.Spent) }
        assertTrue(ledger.spend(Purchase.SecondChance) is SpendOutcome.Spent)
        assertEquals(10 - 2 - 2 - 3, ledger.balance.first())
    }

    @Test
    fun spend_notForSale() = runBlocking {
        fund(20)
        assertEquals(SpendOutcome.NotForSale, ledger.spend(Purchase.UnlockMode(Mode.ENDLESS)))
        assertEquals(SpendOutcome.NotForSale, ledger.spend(Purchase.Outfit("default")))
        assertEquals(SpendOutcome.NotForSale, ledger.spend(Purchase.Outfit("top_hat")))
        assertEquals(20, ledger.balance.first())
    }

    @Test
    fun spend_concurrentPurchases_neverNegative_neverTwice() = runBlocking {
        fund(3)
        val steals = withContext(Dispatchers.Default) {
            (1..4).map { async { ledger.spend(Purchase.Steal) } }.awaitAll()
        }
        assertEquals(1, steals.count { it is SpendOutcome.Spent })
        assertEquals(1, ledger.balance.first())

        fund(19) // 20
        val unlocks = withContext(Dispatchers.Default) {
            (1..4).map { async { ledger.spend(Purchase.UnlockMode(Mode.BLITZ)) } }.awaitAll()
        }
        assertEquals(1, unlocks.count { it is SpendOutcome.Spent })
        assertEquals(3, unlocks.count { it == SpendOutcome.AlreadyOwned })
        assertEquals(10, ledger.balance.first())
    }

    // ---- daily_open -------------------------------------------------------------------------

    @Test
    fun dailyOpen_oncePerLocalDay() = runBlocking {
        assertNotNull(ledger.grantDailyOpenIfDue())
        assertNull(ledger.grantDailyOpenIfDue())
        env.clock.advanceMs(13 * HOUR_MS) // 23:00 same day
        assertNull(ledger.grantDailyOpenIfDue())
        assertEquals(2, ledger.balance.first())
    }

    @Test
    fun dailyOpen_acrossMidnight() = runBlocking {
        env.clock.now = ZonedDateTime.of(2026, 12, 9, 23, 59, 59, 999_000_000, casablanca).toInstant()
        assertNotNull(ledger.grantDailyOpenIfDue())
        assertNull(ledger.grantDailyOpenIfDue())
        env.clock.advanceMs(1) // 00:00:00.000 local, Dec 10
        assertNotNull(ledger.grantDailyOpenIfDue())
        assertNull(ledger.grantDailyOpenIfDue())
        assertEquals(4, ledger.balance.first())
    }

    @Test
    fun dailyOpen_zoneChangeIntoANewLocalDay_grantsAgain() = runBlocking {
        val utc = ZoneId.of("UTC")
        env.clock.tz = utc
        env.clock.now = ZonedDateTime.of(2026, 12, 9, 10, 0, 0, 0, utc).toInstant() // Dec 9, UTC
        assertNotNull(ledger.grantDailyOpenIfDue())
        // 6 h later the player is in Tokyo: 01:00 on Dec 10 there, and that local day has no row.
        env.clock.advanceMs(6 * HOUR_MS)
        env.clock.tz = ZoneId.of("Asia/Tokyo")
        assertNotNull(ledger.grantDailyOpenIfDue())
        assertNull(ledger.grantDailyOpenIfDue())
        // Back to UTC at the same instant: Dec 9 16:00 there, which already has rows.
        env.clock.tz = utc
        assertNull(ledger.grantDailyOpenIfDue())
        assertEquals(4, ledger.balance.first())
    }

    @Test
    fun dailyOpen_zoneFlipAtTheSameInstant_givesNoSecondBonus() = runBlocking {
        val utc = ZoneId.of("UTC")
        env.clock.tz = utc
        env.clock.now = ZonedDateTime.of(2026, 12, 9, 23, 30, 0, 0, utc).toInstant()
        assertNotNull(ledger.grantDailyOpenIfDue())
        // Rows are read in the current zone: the claim is 08:30 "today" in Tokyo and
        // 18:30 "today" in New York, so changing the time zone cannot farm peels.
        for (zone in listOf("Asia/Tokyo", "America/New_York", "Pacific/Kiritimati", "Pacific/Pago_Pago")) {
            env.clock.tz = ZoneId.of(zone)
            assertNull(zone, ledger.grantDailyOpenIfDue())
        }
        assertEquals(2, ledger.balance.first())
    }

    @Test
    fun dailyOpen_concurrentCalls_grantOnce() = runBlocking {
        val granted = withContext(Dispatchers.Default) {
            (1..6).map { async { ledger.grantDailyOpenIfDue() } }.awaitAll()
        }
        assertEquals(1, granted.count { it != null })
        assertEquals(2, ledger.balance.first())
    }

    // ---- other earns ------------------------------------------------------------------------

    @Test
    fun adReward_firstOfTheDay3_then2_resetsAtLocalMidnight() = runBlocking {
        assertEquals(3, ledger.earnAdReward().amount)
        assertEquals(2, ledger.earnAdReward().amount)
        env.clock.now = ZonedDateTime.of(2026, 12, 10, 0, 0, 0, 0, casablanca).toInstant()
        assertEquals(3, ledger.earnAdReward().amount)
        assertEquals(8, ledger.balance.first())
    }

    @Test
    fun beatKiki_oncePerMode() = runBlocking {
        assertNotNull(ledger.earnBeatKikiOnce(Mode.ENDLESS))
        assertNull(ledger.earnBeatKikiOnce(Mode.ENDLESS))
        assertNotNull(ledger.earnBeatKikiOnce(Mode.BLITZ))
        assertEquals(10, ledger.balance.first())
    }

    // ---- unlocks: equippedOutfit only, ownership from the ledger ----------------------------

    @Test
    fun equip_defaultAlways_othersOnlyWhenBought() = runBlocking {
        assertEquals("default", env.unlocks.unlocks.first().equippedOutfit)
        assertFalse(env.unlocks.equip("crown"))
        assertEquals("default", env.unlocks.unlocks.first().equippedOutfit)
        fund(8)
        assertTrue(ledger.spend(Purchase.Outfit("crown")) is SpendOutcome.Spent)
        assertTrue(env.unlocks.equip("crown"))
        assertEquals("crown", env.unlocks.unlocks.first().equippedOutfit)
        assertTrue(env.unlocks.equip("default"))
        assertFalse(env.unlocks.equip("top_hat"))
    }

    private companion object {
        const val HOUR_MS = 3_600_000L
    }
}
