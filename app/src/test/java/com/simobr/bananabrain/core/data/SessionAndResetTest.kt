package com.simobr.bananabrain.core.data

import android.app.Application
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.bananabrain.core.domain.economy.Purchase
import com.simobr.bananabrain.core.domain.economy.SpendOutcome
import com.simobr.bananabrain.core.domain.model.AdState
import com.simobr.bananabrain.core.domain.model.DailyState
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.model.RunResult
import com.simobr.bananabrain.core.domain.model.Settings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
class SessionAndResetTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val env by lazy {
        DataTestEnv(tmp.root, MutableClock.at(ZonedDateTime.of(2026, 12, 9, 10, 0, 0, 0, ZoneId.of("Africa/Casablanca"))))
    }

    @After
    fun tearDown() = env.close()

    private suspend fun sessions() = env.adState.adState.first().sessionCount

    // ---- session counting ---------------------------------------------------------------------

    @Test
    fun coldStart_isSession1() = runBlocking {
        assertTrue(env.sessions.onForeground())
        assertEquals(1, sessions())
    }

    @Test
    fun background_under30Min_sameSession_30MinOrMore_newSession() = runBlocking {
        env.sessions.onForeground()
        env.sessions.onBackground()
        env.clock.advanceMs(30 * MIN_MS - 1)
        assertFalse(env.sessions.onForeground())
        assertEquals(1, sessions())

        env.sessions.onBackground()
        env.clock.advanceMs(30 * MIN_MS)
        assertTrue(env.sessions.onForeground())
        assertEquals(2, sessions())
    }

    @Test
    fun foreground_grantsTheDailyOpenOncePerDay() = runBlocking {
        env.sessions.onForeground()
        env.sessions.onBackground()
        env.clock.advanceMs(MIN_MS)
        env.sessions.onForeground()
        assertEquals(2, env.ledger.balance.first())
        env.sessions.onBackground()
        env.clock.advanceMs(24 * 60 * MIN_MS)
        env.sessions.onForeground()
        assertEquals(4, env.ledger.balance.first())
    }

    // ---- reset progress ---------------------------------------------------------------------

    @Test
    fun reset_wipesRoomAdStateUnlocks_keepsSettings_freshInstallState() = runBlocking {
        // play a while
        env.sessions.onForeground()
        repeat(20) { env.ledger.earnNewBest() }
        assertTrue(env.ledger.spend(Purchase.Outfit("crown")) is SpendOutcome.Spent)
        assertTrue(env.ledger.spend(Purchase.UnlockMode(Mode.BLITZ)) is SpendOutcome.Spent)
        assertTrue(env.unlocks.equip("crown"))
        env.runs.save(RunResult(Mode.ENDLESS, 7, 60_000, 0, "2026-12-09"))
        env.daily.save(DailyState("2026-12-09", 4, 38_400, true))
        env.adState.update { it.copy(gameOversSinceInterstitial = 2, rewardedTodayCount = 3, lastAppOpenMs = 5) }
        val mySettings = Settings(sound = false, music = false, haptics = false, colourBlindAssist = true)
        env.settings.update { mySettings }

        env.reset.reset()

        assertEquals(emptyList<Any>(), env.ledger.entries.first())
        assertEquals(0, env.ledger.balance.first())
        assertEquals(emptyList<Any>(), env.runs.results.first())
        assertEquals(0, env.runs.best(Mode.ENDLESS))
        assertEquals(emptyList<Any>(), env.daily.all.first())
        assertEquals(AdState(), env.adState.adState.first())
        assertEquals("default", env.unlocks.unlocks.first().equippedOutfit)
        assertFalse(env.unlocks.equip("crown")) // outfit ownership went with the ledger
        assertEquals(mySettings, env.settings.settings.first()) // kept
        // like a fresh install: today's daily_open is due again
        assertNotNull(env.ledger.grantDailyOpenIfDue())
    }

    // ---- other repositories -----------------------------------------------------------------

    @Test
    fun runResults_newestFirst_bestPerMode() = runBlocking {
        env.runs.save(RunResult(Mode.ENDLESS, 5, 1, 0, "2026-12-08"))
        env.runs.save(RunResult(Mode.ENDLESS, 8, 1, 0, "2026-12-09"))
        env.runs.save(RunResult(Mode.BLITZ, 6, 1, 0, "2026-12-09"))
        assertEquals(listOf(6, 8, 5), env.runs.results.first().map { it.score })
        assertEquals(8, env.runs.best(Mode.ENDLESS))
        assertEquals(6, env.runs.observeBest(Mode.BLITZ).first())
        assertEquals(0, env.runs.best(Mode.REVERSE))
    }

    @Test
    fun dailyState_onePerDate() = runBlocking {
        env.daily.save(DailyState("2026-12-09", 2, 10_000, false))
        env.daily.save(DailyState("2026-12-09", 5, 40_000, true))
        assertEquals(DailyState("2026-12-09", 5, 40_000, true), env.daily.observe("2026-12-09").first())
        assertEquals(1, env.daily.all.first().size)
    }

    private companion object {
        const val MIN_MS = 60_000L
    }
}
