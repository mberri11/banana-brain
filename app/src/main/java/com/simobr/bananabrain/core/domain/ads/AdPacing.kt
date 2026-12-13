package com.simobr.bananabrain.core.domain.ads

import com.simobr.bananabrain.core.domain.model.AdState
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.model.localDateIso
import com.simobr.bananabrain.core.domain.rules.AdRules
import java.time.Clock

/**
 * Why an ad may not show: the LOGIC pacing rules (decided here) and the run-time conditions the
 * ad gate adds (core/ads AdGate). [rule] is the debug log's wording.
 */
enum class AdBlock(val rule: String) {
    // LOGIC pacing (this file)
    DAILY_RESULT("never on the Daily result"),
    FIRST_SESSION("never in the first session"),
    GAME_OVER_COUNT("every 3rd game over"),
    INTERSTITIAL_GAP(">= 3 min since the last interstitial"),
    AFTER_REWARDED(">= 60 s since a rewarded ad closed"),
    REWARDED_DAILY_CAP("max 5 rewarded per day"),
    REWARDED_GAP("rewarded 3 min apart"),
    APP_OPEN_SESSION("app-open from the 3rd session"),
    APP_OPEN_GAP("app-open max once per 4 h"),
    RUN_IN_PROGRESS("never when resuming mid-game"),

    // run-time conditions (core/ads AdGate)
    NO_CONSENT("ads not allowed by consent (canRequestAds false)"),
    ONBOARDING("onboarding active"),
    CONSENT_FORM("consent form on screen"),
    AD_ON_SCREEN("a full-screen ad is already on screen"),
    AFTER_FULL_SCREEN_AD("right after a rewarded / interstitial ad"),
    NOT_LOADED("no ad loaded (never wait for one)"),
    EXPIRED("app-open ad loaded more than 4 h ago"),
}

/**
 * Numbers from the ad screens' captions (not on the LOGIC board, which the captions only add to).
 * 23a: a failed load retries after 30 s, 60 s, 120 s, max 3 per session; never auto-shown.
 * 23f: a preloaded app-open ad expires after 4 h.
 */
object AdCaptionRules {
    val LOAD_RETRY_DELAYS_MS: List<Long> = listOf(30_000L, 60_000L, 120_000L)
    const val APP_OPEN_EXPIRY_MS: Long = 4L * 60 * 60 * 1_000

    /** 23e: "Countdown ticks every second". */
    const val COUNTDOWN_TICK_MS: Long = 1_000L
}

/**
 * Ad pacing predicates and state updates, docs/LOGIC.md "Ads" + screen 11c. Pure apart from
 * reading [clock]. Whether an ad is loaded is the caller's check (core/ads, P12).
 */
class AdPacing(private val rules: AdRules, private val clock: Clock) {

    /** Session = cold start, or foreground after ≥ 30 min in background. */
    fun isNewSession(backgroundedAtMs: Long?): Boolean =
        backgroundedAtMs == null || clock.millis() - backgroundedAtMs >= rules.sessionGapMs

    fun onSessionStart(s: AdState): AdState = s.copy(sessionCount = s.sessionCount + 1)

    // ---- interstitial -----------------------------------------------------------------------

    /** gameOversSinceInterstitial += 1 on every Endless / Blitz / Reverse game over. */
    fun onGameOver(s: AdState, mode: Mode): AdState =
        if (mode == Mode.DAILY) s else s.copy(gameOversSinceInterstitial = s.gameOversSinceInterstitial + 1)

    /**
     * Leaving Game over of [mode]: every 3rd game over, ≥ 3 min after the last interstitial,
     * never in the first session, never within 60 s after a rewarded ad, never on the Daily result.
     */
    fun canShowInterstitial(s: AdState, mode: Mode): Boolean = interstitialBlock(s, mode) == null

    /** The first interstitial rule that fails, or null when every one holds. */
    fun interstitialBlock(s: AdState, mode: Mode): AdBlock? {
        val now = clock.millis()
        return when {
            mode == Mode.DAILY -> AdBlock.DAILY_RESULT
            s.sessionCount <= 1 -> AdBlock.FIRST_SESSION
            s.gameOversSinceInterstitial < rules.interstitialEveryNthGameOver -> AdBlock.GAME_OVER_COUNT
            !s.lastInterstitialMs.isAtLeast(rules.interstitialMinGapMs, now) -> AdBlock.INTERSTITIAL_GAP
            !s.lastRewardedMs.isAtLeast(rules.afterRewardedGapMs, now) -> AdBlock.AFTER_REWARDED
            else -> null
        }
    }

    /** Only when an interstitial actually showed: the counter goes back to 0. */
    fun onInterstitialShown(s: AdState): AdState =
        s.copy(lastInterstitialMs = clock.millis(), gameOversSinceInterstitial = 0)

    // ---- rewarded ---------------------------------------------------------------------------

    /** Rewarded ads shown on the current local day, across all placements. */
    fun rewardedToday(s: AdState): Int = if (s.rewardedDateIso == todayIso()) s.rewardedTodayCount else 0

    /** Max 5 per local day, 3 min apart. */
    fun canShowRewarded(s: AdState): Boolean = rewardedBlock(s) == null

    /** Daily cap first (23e "5 of 5 today · back tomorrow"), then the 3 min gap ("Next ad in"). */
    fun rewardedBlock(s: AdState): AdBlock? = when {
        rewardedToday(s) >= rules.rewardedPerDay -> AdBlock.REWARDED_DAILY_CAP
        !s.lastRewardedMs.isAtLeast(rules.rewardedGapMs, clock.millis()) -> AdBlock.REWARDED_GAP
        else -> null
    }

    val rewardedPerDay: Int get() = rules.rewardedPerDay

    /** Time until the 3 min gap is over (0 when it is); the daily cap is separate. */
    fun rewardedCooldownLeftMs(s: AdState): Long {
        val last = s.lastRewardedMs ?: return 0L
        return (last + rules.rewardedGapMs - clock.millis()).coerceAtLeast(0L)
    }

    /** A rewarded ad that paid (onUserEarnedReward): counts toward the daily cap and starts the gap. */
    fun onRewardedShown(s: AdState): AdState = onRewardedClosed(s, earned = true)

    /**
     * Any rewarded ad that showed and closed starts the 3 min gap; only an earned reward counts
     * toward the per-day cap (closed early = nothing paid, nothing counted).
     */
    fun onRewardedClosed(s: AdState, earned: Boolean): AdState {
        val today = todayIso()
        return s.copy(
            rewardedDateIso = today,
            rewardedTodayCount = rewardedToday(s) + if (earned) 1 else 0,
            lastRewardedMs = clock.millis(),
        )
    }

    // ---- app-open ---------------------------------------------------------------------------

    /** From the 3rd session, max once per 4 h, never when resuming mid-game. */
    fun canShowAppOpen(s: AdState, runInProgress: Boolean): Boolean = appOpenBlock(s, runInProgress) == null

    fun appOpenBlock(s: AdState, runInProgress: Boolean): AdBlock? = when {
        runInProgress -> AdBlock.RUN_IN_PROGRESS
        s.sessionCount < rules.appOpenFromSession -> AdBlock.APP_OPEN_SESSION
        !s.lastAppOpenMs.isAtLeast(rules.appOpenGapMs, clock.millis()) -> AdBlock.APP_OPEN_GAP
        else -> null
    }

    fun onAppOpenShown(s: AdState): AdState = s.copy(lastAppOpenMs = clock.millis())

    // -----------------------------------------------------------------------------------------

    private fun Long?.isAtLeast(gapMs: Long, now: Long): Boolean = this == null || now - this >= gapMs

    private fun todayIso(): String = clock.localDateIso()
}
