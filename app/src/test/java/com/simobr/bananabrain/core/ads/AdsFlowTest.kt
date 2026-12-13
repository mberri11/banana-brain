package com.simobr.bananabrain.core.ads

import android.app.Application
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.bananabrain.core.data.DataTestEnv
import com.simobr.bananabrain.core.data.MutableClock
import com.simobr.bananabrain.core.data.repo.Foreground
import com.simobr.bananabrain.core.data.repo.RunInProgress
import com.simobr.bananabrain.core.domain.model.AdState
import com.simobr.bananabrain.core.domain.model.Mode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * The orchestrators over the real AdState DataStore and ledger, with a scripted SDK: the 11c
 * counter, rewarded grants only on onUserEarnedReward, the 23f app-open on foreground, and the
 * "Ads" log lines (every show decision with the rule that blocked it).
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class AdsFlowTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val env by lazy {
        DataTestEnv(tmp.root, MutableClock.at(ZonedDateTime.of(2026, 12, 12, 10, 0, 0, 0, ZoneId.of("Africa/Casablanca"))))
    }
    private val sdk = FakeAdSdk(canRequest = true, loadedNow = setOf(AdFormat.INTERSTITIAL, AdFormat.REWARDED, AdFormat.APP_OPEN))
    private val logs = mutableListOf<String>()
    private val log = AdLog { logs += it }
    private val gate by lazy { AdGate(env.pacing, env.clock) }
    private val run = RunInProgress()

    private val interstitial by lazy { InterstitialCheck(env.adState, env.pacing, gate, sdk, env.onboarding, log) }
    private val rewarded by lazy { RewardedAds(env.adState, env.pacing, gate, sdk, env.onboarding, log) }
    private val appOpen by lazy { AppOpenAds(env.sessions, env.adState, env.pacing, gate, sdk, env.onboarding, run, log, env.appScope) }

    @After
    fun tearDown() = env.close()

    private fun state(): AdState = runBlocking { env.adState.adState.first() }

    /** Onboarding finished (01–03 done): full-screen ads are not blocked by P11's flow. */
    private fun onboarded() = runBlocking {
        env.onboarding.finish()
        val end = System.currentTimeMillis() + 5_000
        while (env.onboarding.onboardingActive.value && System.currentTimeMillis() < end) Thread.sleep(5)
    }

    private fun session(count: Int) = runBlocking { env.adState.update { it.copy(sessionCount = count) } }

    // ---- 11c interstitial ----------------------------------------------------------------------

    @Test
    fun interstitial_every3rdGameOver_counterResetsOnlyWhenOneShowed() = runBlocking {
        onboarded()
        session(2)
        assertFalse(interstitial.afterGameOver(Mode.ENDLESS))
        assertFalse(interstitial.afterGameOver(Mode.BLITZ))
        assertEquals(2, state().gameOversSinceInterstitial)
        assertTrue(interstitial.afterGameOver(Mode.REVERSE))
        assertEquals(0, state().gameOversSinceInterstitial)
        assertEquals(env.clock.millis(), state().lastInterstitialMs)
        assertEquals(listOf(AdFormat.INTERSTITIAL), sdk.shown)
        assertTrue(logs.any { it.startsWith("show interstitial: blocked (every 3rd game over)") })
        assertTrue(logs.any { it.startsWith("show interstitial: allowed") })
    }

    @Test
    fun interstitial_blocked_triesAgainNextGameOver_andDailyNeverCounts() = runBlocking {
        onboarded()
        session(1) // first session
        repeat(3) { interstitial.afterGameOver(Mode.ENDLESS) }
        assertEquals(3, state().gameOversSinceInterstitial)
        assertTrue(sdk.shown.isEmpty())
        interstitial.afterGameOver(Mode.DAILY)
        assertEquals(3, state().gameOversSinceInterstitial)
        session(2)
        assertTrue(interstitial.afterGameOver(Mode.ENDLESS))
    }

    @Test
    fun interstitial_blockedWhileOnboardingActive() = runBlocking {
        session(2) // onboarded flag never written: onboardingActive stays true
        repeat(3) { interstitial.afterGameOver(Mode.ENDLESS) }
        assertTrue(sdk.shown.isEmpty())
        assertTrue(logs.last().startsWith("show interstitial: blocked (onboarding active)"))
    }

    @Test
    fun interstitial_notLoaded_neverWaits() = runBlocking {
        onboarded()
        session(2)
        sdk.loaded.value = emptySet()
        repeat(3) { assertFalse(interstitial.afterGameOver(Mode.ENDLESS)) }
        assertTrue(logs.last().startsWith("show interstitial: blocked (no ad loaded"))
    }

    // ---- rewarded --------------------------------------------------------------------------------

    @Test
    fun rewardedPeels_earned_paysPlus3ThenPlus2_onlyFromOnUserEarnedReward() = runBlocking {
        onboarded()
        assertEquals(RewardedResult.EARNED, rewarded.show("peels") { env.ledger.earnAdReward() })
        assertEquals(3, env.ledger.balance.first())
        env.clock.advanceMs(3 * 60_000L)
        sdk.loaded.value = sdk.loaded.value + AdFormat.REWARDED
        assertEquals(RewardedResult.EARNED, rewarded.show("peels") { env.ledger.earnAdReward() })
        assertEquals(5, env.ledger.balance.first())
        assertEquals(2, state().rewardedTodayCount)
    }

    @Test
    fun rewarded_closedEarly_paysNothing_countsNothing_butStartsTheCooldown() = runBlocking {
        onboarded()
        sdk.nextRewarded = RewardedResult.CLOSED_EARLY
        assertEquals(RewardedResult.CLOSED_EARLY, rewarded.show("peels") { env.ledger.earnAdReward() })
        assertEquals(0, env.ledger.balance.first())
        assertEquals(0, state().rewardedTodayCount)
        assertEquals(env.clock.millis(), state().lastRewardedMs)
        sdk.loaded.value = sdk.loaded.value + AdFormat.REWARDED
        assertEquals(RewardedOffer.Cooldown(3 * 60_000L, 0, 5), rewarded.offer.first())
    }

    @Test
    fun rewarded_fiveEarlyCloses_neverReachTheCap() = runBlocking {
        onboarded()
        sdk.nextRewarded = RewardedResult.CLOSED_EARLY
        repeat(5) {
            sdk.loaded.value = sdk.loaded.value + AdFormat.REWARDED
            assertEquals(RewardedResult.CLOSED_EARLY, rewarded.show("peels"))
            env.clock.advanceMs(3 * 60_000L)
        }
        sdk.loaded.value = sdk.loaded.value + AdFormat.REWARDED
        assertEquals(RewardedOffer.Ready(0, 5), rewarded.offer.first())
        assertEquals(5, sdk.shown.size)
    }

    @Test
    fun rewarded_failedToShow_paysNothing_countsNothing() = runBlocking {
        onboarded()
        sdk.nextRewarded = RewardedResult.NOT_SHOWN
        assertEquals(RewardedResult.NOT_SHOWN, rewarded.show("steal") { env.ledger.earnAdReward() })
        assertEquals(0, env.ledger.balance.first())
        assertEquals(0, state().rewardedTodayCount)
        assertEquals(null, state().lastRewardedMs) // nothing closed: no cooldown
    }

    @Test
    fun rewarded_withinCooldown_isNotShown_andTheOfferCountsDown() = runBlocking {
        onboarded()
        rewarded.show("peels")
        sdk.loaded.value = sdk.loaded.value + AdFormat.REWARDED
        env.clock.advanceMs(46_000L)
        assertEquals(RewardedResult.NOT_SHOWN, rewarded.show("peels"))
        assertEquals(listOf(AdFormat.REWARDED), sdk.shown)
        assertTrue(logs.any { it == "show rewarded (peels): blocked (rewarded 3 min apart)" })
        assertEquals(RewardedOffer.Cooldown(134_000L, 1, 5), rewarded.offer.first())
    }

    @Test
    fun rewardedOffer_noConsent_isNoAd() = runBlocking {
        onboarded()
        sdk.canRequestAds.value = false
        assertEquals(RewardedOffer.NoAd, rewarded.offer.first())
    }

    // ---- 23f app-open --------------------------------------------------------------------------

    @Test
    fun appOpen_3rdSession_loaded_shows_andIsPacedBy4h() = runBlocking {
        onboarded()
        session(3)
        sdk.appOpenLoadedAt = env.clock.millis()
        assertTrue(appOpen.onForeground(Foreground(newSession = true)))
        assertEquals(env.clock.millis(), state().lastAppOpenMs)
        sdk.appOpenLoadedAt = env.clock.millis()
        assertFalse(appOpen.onForeground(Foreground(newSession = true)))
        assertTrue(logs.last().startsWith("show app-open: blocked (app-open max once per 4 h)"))
    }

    @Test
    fun appOpen_neverWhenResumingMidGame() = runBlocking {
        onboarded()
        session(3)
        sdk.appOpenLoadedAt = env.clock.millis()
        run.set(this@AdsFlowTest, started = true)
        assertFalse(appOpen.onForeground(Foreground(newSession = false)))
        assertTrue(logs.last().startsWith("show app-open: blocked (never when resuming mid-game)"))
        run.set(this@AdsFlowTest, started = false)
        assertTrue(appOpen.onForeground(Foreground(newSession = false)))
    }

    @Test
    fun appOpen_notRightAfterLeavingFromAnAd() = runBlocking {
        onboarded()
        session(3)
        sdk.appOpenLoadedAt = env.clock.millis()
        sdk.leftAppFromAd = true
        assertFalse(appOpen.onForeground(Foreground(newSession = false)))
        assertTrue(appOpen.onForeground(Foreground(newSession = false)))
    }

    @Test
    fun appOpen_sessions1And2_never() = runBlocking {
        onboarded()
        sdk.appOpenLoadedAt = env.clock.millis()
        session(2)
        assertFalse(appOpen.onForeground(Foreground(newSession = true)))
        assertTrue(sdk.shown.isEmpty())
    }
}
