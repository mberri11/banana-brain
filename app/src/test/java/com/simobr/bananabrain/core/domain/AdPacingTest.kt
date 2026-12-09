package com.simobr.bananabrain.core.domain

import com.simobr.bananabrain.core.domain.ads.AdPacing
import com.simobr.bananabrain.core.domain.model.AdState
import com.simobr.bananabrain.core.domain.model.Mode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

/** docs/LOGIC.md "Ads" + 11c / 23e / 23f: one test per rule, both sides of every boundary. */
class AdPacingTest {

    private val zone = ZoneId.of("Africa/Casablanca")
    private val now = ZonedDateTime.of(2026, 12, 9, 10, 0, 0, 0, zone)
    private val nowMs = now.toInstant().toEpochMilli()
    private val midnightMs = now.toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()
    private val pacing = AdPacing(Logic.ads, Clock.fixed(Instant.ofEpochMilli(nowMs), zone))

    private val min = 60_000L
    private val hour = 60 * min

    /** Every interstitial rule satisfied. */
    private val ready = AdState(sessionCount = 2, gameOversSinceInterstitial = 3)

    // ---- interstitial -----------------------------------------------------------------------

    @Test
    fun interstitial_allRulesMet_shows() {
        assertTrue(pacing.canShowInterstitial(ready, Mode.ENDLESS))
    }

    @Test
    fun interstitial_afterEvery3rdGameOver() {
        assertFalse(pacing.canShowInterstitial(ready.copy(gameOversSinceInterstitial = 2), Mode.ENDLESS))
        assertTrue(pacing.canShowInterstitial(ready.copy(gameOversSinceInterstitial = 3), Mode.ENDLESS))
    }

    @Test
    fun interstitial_atLeast3MinApart() {
        assertFalse(pacing.canShowInterstitial(ready.copy(lastInterstitialMs = nowMs - 3 * min + 1), Mode.ENDLESS))
        assertTrue(pacing.canShowInterstitial(ready.copy(lastInterstitialMs = nowMs - 3 * min), Mode.ENDLESS))
    }

    @Test
    fun interstitial_neverInTheFirstSession() {
        assertFalse(pacing.canShowInterstitial(ready.copy(sessionCount = 1), Mode.ENDLESS))
        assertTrue(pacing.canShowInterstitial(ready.copy(sessionCount = 2), Mode.ENDLESS))
    }

    @Test
    fun interstitial_neverWithin60sAfterARewardedAd() {
        assertFalse(pacing.canShowInterstitial(ready.copy(lastRewardedMs = nowMs - 60_000 + 1), Mode.ENDLESS))
        assertTrue(pacing.canShowInterstitial(ready.copy(lastRewardedMs = nowMs - 60_000), Mode.ENDLESS))
    }

    @Test
    fun interstitial_neverOnTheDailyResult() {
        assertFalse(pacing.canShowInterstitial(ready, Mode.DAILY))
        for (mode in listOf(Mode.ENDLESS, Mode.BLITZ, Mode.REVERSE)) {
            assertTrue(mode.name, pacing.canShowInterstitial(ready, mode))
        }
    }

    @Test
    fun interstitial_counter_endlessBlitzReverseGameOversCount_dailyDoesNot() {
        var s = AdState()
        for (mode in listOf(Mode.ENDLESS, Mode.BLITZ, Mode.REVERSE)) s = pacing.onGameOver(s, mode)
        assertEquals(3, s.gameOversSinceInterstitial)
        assertEquals(3, pacing.onGameOver(s, Mode.DAILY).gameOversSinceInterstitial)
    }

    @Test
    fun interstitial_shown_resetsCounterAndStampsTime() {
        val s = pacing.onInterstitialShown(ready.copy(gameOversSinceInterstitial = 5))
        assertEquals(0, s.gameOversSinceInterstitial)
        assertEquals(nowMs, s.lastInterstitialMs)
        assertFalse(pacing.canShowInterstitial(s, Mode.ENDLESS))
    }

    @Test
    fun interstitial_blocked_counterKeepsGrowing_triesAgainNextGameOver() {
        var s = AdState(sessionCount = 1)
        repeat(4) { s = pacing.onGameOver(s, Mode.ENDLESS) }
        assertFalse(pacing.canShowInterstitial(s, Mode.ENDLESS)) // first session
        s = s.copy(sessionCount = 2)
        assertEquals(4, s.gameOversSinceInterstitial)
        assertTrue(pacing.canShowInterstitial(s, Mode.ENDLESS))
    }

    // ---- rewarded ---------------------------------------------------------------------------

    @Test
    fun rewarded_max5PerLocalDay() {
        val today = now.toLocalDate().toString()
        assertTrue(pacing.canShowRewarded(AdState(rewardedDateIso = today, rewardedTodayCount = 4)))
        assertFalse(pacing.canShowRewarded(AdState(rewardedDateIso = today, rewardedTodayCount = 5)))
    }

    @Test
    fun rewarded_countResetsOnANewLocalDay() {
        val yesterday = now.toLocalDate().minusDays(1).toString()
        val s = AdState(rewardedDateIso = yesterday, rewardedTodayCount = 5)
        assertEquals(0, pacing.rewardedToday(s))
        assertTrue(pacing.canShowRewarded(s))
    }

    @Test
    fun rewarded_3MinApart() {
        assertFalse(pacing.canShowRewarded(AdState(lastRewardedMs = nowMs - 3 * min + 1)))
        assertTrue(pacing.canShowRewarded(AdState(lastRewardedMs = nowMs - 3 * min)))
    }

    @Test
    fun rewarded_cooldownLeft() {
        assertEquals(0L, pacing.rewardedCooldownLeftMs(AdState()))
        assertEquals(1L, pacing.rewardedCooldownLeftMs(AdState(lastRewardedMs = nowMs - 3 * min + 1)))
        assertEquals(0L, pacing.rewardedCooldownLeftMs(AdState(lastRewardedMs = nowMs - 3 * min)))
    }

    @Test
    fun rewarded_shown_countsTodayAndStampsTime() {
        val today = now.toLocalDate().toString()
        val first = pacing.onRewardedShown(AdState())
        assertEquals(today, first.rewardedDateIso)
        assertEquals(1, first.rewardedTodayCount)
        assertEquals(nowMs, first.lastRewardedMs)
        assertEquals(3, pacing.onRewardedShown(first.copy(rewardedTodayCount = 2)).rewardedTodayCount)
        val fromYesterday = pacing.onRewardedShown(AdState(rewardedDateIso = "2026-12-08", rewardedTodayCount = 5))
        assertEquals(1, fromYesterday.rewardedTodayCount)
    }

    @Test
    fun rewarded_dayIsTheLocalDay_midnightBoundary() {
        val beforeMidnight = AdPacing(Logic.ads, Clock.fixed(Instant.ofEpochMilli(midnightMs - 1), zone))
        val afterMidnight = AdPacing(Logic.ads, Clock.fixed(Instant.ofEpochMilli(midnightMs), zone))
        val s = AdState(rewardedDateIso = "2026-12-08", rewardedTodayCount = 5)
        assertFalse(beforeMidnight.canShowRewarded(s))
        assertTrue(afterMidnight.canShowRewarded(s))
    }

    // ---- app-open ---------------------------------------------------------------------------

    @Test
    fun appOpen_fromTheThirdSession() {
        assertFalse(pacing.canShowAppOpen(AdState(sessionCount = 2), runInProgress = false))
        assertTrue(pacing.canShowAppOpen(AdState(sessionCount = 3), runInProgress = false))
    }

    @Test
    fun appOpen_maxOncePer4h() {
        assertFalse(pacing.canShowAppOpen(AdState(sessionCount = 3, lastAppOpenMs = nowMs - 4 * hour + 1), false))
        assertTrue(pacing.canShowAppOpen(AdState(sessionCount = 3, lastAppOpenMs = nowMs - 4 * hour), false))
    }

    @Test
    fun appOpen_neverWhenResumingMidGame() {
        assertFalse(pacing.canShowAppOpen(AdState(sessionCount = 3), runInProgress = true))
        assertTrue(pacing.canShowAppOpen(AdState(sessionCount = 3), runInProgress = false))
    }

    @Test
    fun appOpen_shown_stampsTime() {
        assertEquals(nowMs, pacing.onAppOpenShown(AdState()).lastAppOpenMs)
    }

    // ---- session ----------------------------------------------------------------------------

    @Test
    fun session_coldStartOrAtLeast30MinInBackground() {
        assertTrue(pacing.isNewSession(backgroundedAtMs = null))
        assertFalse(pacing.isNewSession(backgroundedAtMs = nowMs - 30 * min + 1))
        assertTrue(pacing.isNewSession(backgroundedAtMs = nowMs - 30 * min))
    }

    @Test
    fun session_start_counts() {
        assertEquals(3, pacing.onSessionStart(AdState(sessionCount = 2)).sessionCount)
    }
}
