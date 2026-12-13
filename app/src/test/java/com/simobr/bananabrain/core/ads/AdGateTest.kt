package com.simobr.bananabrain.core.ads

import com.simobr.bananabrain.core.domain.Logic
import com.simobr.bananabrain.core.domain.ads.AdBlock
import com.simobr.bananabrain.core.domain.ads.AdPacing
import com.simobr.bananabrain.core.domain.model.AdState
import com.simobr.bananabrain.core.domain.model.Mode
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * [AdGate] against every rule of docs/LOGIC.md "Ads" (and the 11c / 23a / 23e / 23f captions that
 * add to it), both sides of each boundary, with an injected clock. One test per rule.
 */
class AdGateTest {

    private val zone = ZoneId.of("Africa/Casablanca")
    private val now = ZonedDateTime.of(2026, 12, 12, 10, 0, 0, 0, zone)
    private val nowMs = now.toInstant().toEpochMilli()
    private val clock = Clock.fixed(Instant.ofEpochMilli(nowMs), zone)
    private val gate = AdGate(AdPacing(Logic.ads, clock), clock)
    private val today = now.toLocalDate().toString()

    private val s = 1_000L
    private val min = 60 * s
    private val hour = 60 * min

    private val ok = AdContext(canRequestAds = true, onboardingActive = false)

    /** Every interstitial rule met: 2nd session, 3 game overs since the last one, nothing recent. */
    private val interstitialReady = AdState(sessionCount = 2, gameOversSinceInterstitial = 3)

    /** Every app-open rule met: 3rd session, never shown. */
    private val appOpenReady = AdState(sessionCount = 3)

    private fun blocked(b: AdBlock) = AdDecision.Blocked(b)
    private fun interstitial(st: AdState, mode: Mode = Mode.ENDLESS, ctx: AdContext = ok, loaded: Boolean = true) =
        gate.interstitial(st, mode, ctx, loaded)
    private fun appOpen(st: AdState = appOpenReady, ctx: AdContext = ok, run: Boolean = false, afterAd: Boolean = false, loadedAt: Long? = nowMs - min) =
        gate.appOpen(st, ctx, run, afterAd, loadedAt)

    // ---- UMP consent: runs before any ad request ----------------------------------------------

    @Test
    fun consent_noAdRequestOrShowBefore_canRequestAds() {
        val none = ok.copy(canRequestAds = false)
        assertEquals(false, gate.canLoad(none))
        assertEquals(true, gate.canLoad(ok))
        assertEquals(blocked(AdBlock.NO_CONSENT), interstitial(interstitialReady, ctx = none))
        assertEquals(blocked(AdBlock.NO_CONSENT), gate.rewarded(AdState(), none, loaded = true))
        assertEquals(blocked(AdBlock.NO_CONSENT), appOpen(ctx = none))
        assertEquals(blocked(AdBlock.NO_CONSENT), gate.banner(none))
        assertEquals(AdDecision.Allowed, gate.banner(ok))
    }

    // ---- Interstitial (11c) ------------------------------------------------------------------

    @Test
    fun interstitial_allRulesMet_shows() = assertEquals(AdDecision.Allowed, interstitial(interstitialReady))

    @Test
    fun interstitial_afterEvery3rdGameOver() {
        assertEquals(blocked(AdBlock.GAME_OVER_COUNT), interstitial(interstitialReady.copy(gameOversSinceInterstitial = 2)))
        assertEquals(AdDecision.Allowed, interstitial(interstitialReady.copy(gameOversSinceInterstitial = 3)))
    }

    @Test
    fun interstitial_atLeast3MinApart() {
        assertEquals(blocked(AdBlock.INTERSTITIAL_GAP), interstitial(interstitialReady.copy(lastInterstitialMs = nowMs - 3 * min + 1)))
        assertEquals(AdDecision.Allowed, interstitial(interstitialReady.copy(lastInterstitialMs = nowMs - 3 * min)))
    }

    @Test
    fun interstitial_neverInTheFirstSession() {
        assertEquals(blocked(AdBlock.FIRST_SESSION), interstitial(interstitialReady.copy(sessionCount = 1)))
        assertEquals(AdDecision.Allowed, interstitial(interstitialReady.copy(sessionCount = 2)))
    }

    @Test
    fun interstitial_neverWithin60sAfterARewardedAd() {
        assertEquals(blocked(AdBlock.AFTER_REWARDED), interstitial(interstitialReady.copy(lastRewardedMs = nowMs - 60 * s + 1)))
        assertEquals(AdDecision.Allowed, interstitial(interstitialReady.copy(lastRewardedMs = nowMs - 60 * s)))
    }

    @Test
    fun interstitial_neverOnTheDailyResult() {
        assertEquals(blocked(AdBlock.DAILY_RESULT), interstitial(interstitialReady, Mode.DAILY))
        assertEquals(AdDecision.Allowed, interstitial(interstitialReady, Mode.BLITZ))
        assertEquals(AdDecision.Allowed, interstitial(interstitialReady, Mode.REVERSE))
    }

    @Test
    fun interstitial_neverWaitsForAnAd_notLoadedBlocks() =
        assertEquals(blocked(AdBlock.NOT_LOADED), interstitial(interstitialReady, loaded = false))

    @Test
    fun interstitial_neverDuringOnboarding() =
        assertEquals(blocked(AdBlock.ONBOARDING), interstitial(interstitialReady, ctx = ok.copy(onboardingActive = true)))

    // ---- Rewarded (10, 11a, 18; 23a / 23e) ---------------------------------------------------

    @Test
    fun rewarded_loadedAndAllowed_isReady_withTodaysCount() {
        val st = AdState(rewardedDateIso = today, rewardedTodayCount = 2, lastRewardedMs = nowMs - 3 * min)
        assertEquals(AdDecision.Allowed, gate.rewarded(st, ok, loaded = true))
        assertEquals(RewardedOffer.Ready(2, 5), gate.rewardedOffer(st, ok, loaded = true))
    }

    @Test
    fun rewarded_max5PerDay_23eCap() {
        val four = AdState(rewardedDateIso = today, rewardedTodayCount = 4, lastRewardedMs = nowMs - hour)
        val five = four.copy(rewardedTodayCount = 5)
        assertEquals(AdDecision.Allowed, gate.rewarded(four, ok, loaded = true))
        assertEquals(blocked(AdBlock.REWARDED_DAILY_CAP), gate.rewarded(five, ok, loaded = true))
        assertEquals(RewardedOffer.DailyCap(5), gate.rewardedOffer(five, ok, loaded = true))
    }

    @Test
    fun rewarded_capResetsAtLocalMidnight() {
        val yesterday = AdState(rewardedDateIso = now.toLocalDate().minusDays(1).toString(), rewardedTodayCount = 5, lastRewardedMs = nowMs - 11 * hour)
        assertEquals(RewardedOffer.Ready(0, 5), gate.rewardedOffer(yesterday, ok, loaded = true))
    }

    @Test
    fun rewarded_3MinApart_23eCooldownCountsDown() {
        val st = AdState(rewardedDateIso = today, rewardedTodayCount = 3, lastRewardedMs = nowMs - 46 * s)
        assertEquals(blocked(AdBlock.REWARDED_GAP), gate.rewarded(st, ok, loaded = true))
        assertEquals(RewardedOffer.Cooldown(134 * s, 3, 5), gate.rewardedOffer(st, ok, loaded = true)) // "Next ad in 2:14"
        assertEquals(AdDecision.Allowed, gate.rewarded(st.copy(lastRewardedMs = nowMs - 3 * min), ok, loaded = true))
    }

    @Test
    fun rewarded_onlyEarnedRewardsCount_fiveEarlyClosesNeverReachTheCap() {
        val pacing = AdPacing(Logic.ads, clock)
        var st = AdState(lastRewardedMs = nowMs - hour)
        repeat(5) { st = pacing.onRewardedClosed(st, earned = false) }
        assertEquals(0, pacing.rewardedToday(st))
        val later = st.copy(lastRewardedMs = nowMs - 3 * min)
        assertEquals(AdDecision.Allowed, gate.rewarded(later, ok, loaded = true))
        assertEquals(RewardedOffer.Ready(0, 5), gate.rewardedOffer(later, ok, loaded = true))
        repeat(5) { st = pacing.onRewardedClosed(st, earned = true) }
        assertEquals(blocked(AdBlock.REWARDED_DAILY_CAP), gate.rewarded(st, ok, loaded = true))
    }

    @Test
    fun rewarded_anEarlyClose_startsTheCooldown() {
        val st = AdPacing(Logic.ads, clock).onRewardedClosed(AdState(), earned = false)
        assertEquals(blocked(AdBlock.REWARDED_GAP), gate.rewarded(st, ok, loaded = true))
        assertEquals(RewardedOffer.Cooldown(3 * min, 0, 5), gate.rewardedOffer(st, ok, loaded = true))
    }

    @Test
    fun rewarded_notLoadedOrNoConsent_23aNoAdRightNow() {
        assertEquals(RewardedOffer.NoAd, gate.rewardedOffer(AdState(), ok, loaded = false))
        assertEquals(RewardedOffer.NoAd, gate.rewardedOffer(AdState(), ok.copy(canRequestAds = false), loaded = true))
    }

    @Test
    fun rewarded_capAndCooldownWinOverNotLoaded() {
        val cap = AdState(rewardedDateIso = today, rewardedTodayCount = 5, lastRewardedMs = nowMs - hour)
        assertEquals(RewardedOffer.DailyCap(5), gate.rewardedOffer(cap, ok, loaded = false))
    }

    // ---- App-open (23f) ----------------------------------------------------------------------

    @Test
    fun appOpen_allRulesMet_shows() = assertEquals(AdDecision.Allowed, appOpen())

    @Test
    fun appOpen_fromThe3rdSession() {
        assertEquals(blocked(AdBlock.APP_OPEN_SESSION), appOpen(appOpenReady.copy(sessionCount = 2)))
        assertEquals(AdDecision.Allowed, appOpen(appOpenReady.copy(sessionCount = 3)))
    }

    @Test
    fun appOpen_maxOncePer4h() {
        assertEquals(blocked(AdBlock.APP_OPEN_GAP), appOpen(appOpenReady.copy(lastAppOpenMs = nowMs - 4 * hour + 1)))
        assertEquals(AdDecision.Allowed, appOpen(appOpenReady.copy(lastAppOpenMs = nowMs - 4 * hour)))
    }

    @Test
    fun appOpen_neverWhenResumingMidGame() = assertEquals(blocked(AdBlock.RUN_IN_PROGRESS), appOpen(run = true))

    @Test
    fun appOpen_notRightAfterARewardedOrInterstitialAd() =
        assertEquals(blocked(AdBlock.AFTER_FULL_SCREEN_AD), appOpen(afterAd = true))

    @Test
    fun appOpen_alreadyLoaded_andExpiresAfter4h() {
        assertEquals(blocked(AdBlock.NOT_LOADED), appOpen(loadedAt = null))
        assertEquals(blocked(AdBlock.EXPIRED), appOpen(loadedAt = nowMs - 4 * hour))
        assertEquals(AdDecision.Allowed, appOpen(loadedAt = nowMs - 4 * hour + 1))
    }

    @Test
    fun appOpen_neverDuringOnboarding_orOverTheConsentForm_orAnotherAd() {
        assertEquals(blocked(AdBlock.ONBOARDING), appOpen(ctx = ok.copy(onboardingActive = true)))
        assertEquals(blocked(AdBlock.CONSENT_FORM), appOpen(ctx = ok.copy(consentFormShowing = true)))
        assertEquals(blocked(AdBlock.AD_ON_SCREEN), appOpen(ctx = ok.copy(fullScreenAdShowing = true)))
    }

    @Test
    fun session1_noInterstitial_noAppOpen_23c() {
        val first = AdState(sessionCount = 1, gameOversSinceInterstitial = 5)
        assertEquals(blocked(AdBlock.FIRST_SESSION), interstitial(first))
        assertEquals(blocked(AdBlock.APP_OPEN_SESSION), appOpen(first))
    }

    // ---- Full-screen ads blocked while onboarding is active (P11 flow) ----------------------

    @Test
    fun fullScreen_allBlockedWhileOnboardingActive() {
        val onboarding = ok.copy(onboardingActive = true)
        assertEquals(blocked(AdBlock.ONBOARDING), interstitial(interstitialReady, ctx = onboarding))
        assertEquals(blocked(AdBlock.ONBOARDING), gate.rewarded(AdState(), onboarding, loaded = true))
        assertEquals(blocked(AdBlock.ONBOARDING), appOpen(ctx = onboarding))
    }
}
