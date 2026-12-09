package com.simobr.bananabrain.core.domain.ads

import com.simobr.bananabrain.core.domain.model.AdState
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.model.localDateIso
import com.simobr.bananabrain.core.domain.rules.AdRules
import java.time.Clock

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
    fun canShowInterstitial(s: AdState, mode: Mode): Boolean {
        val now = clock.millis()
        return mode != Mode.DAILY &&
            s.sessionCount > 1 &&
            s.gameOversSinceInterstitial >= rules.interstitialEveryNthGameOver &&
            s.lastInterstitialMs.isAtLeast(rules.interstitialMinGapMs, now) &&
            s.lastRewardedMs.isAtLeast(rules.afterRewardedGapMs, now)
    }

    /** Only when an interstitial actually showed: the counter goes back to 0. */
    fun onInterstitialShown(s: AdState): AdState =
        s.copy(lastInterstitialMs = clock.millis(), gameOversSinceInterstitial = 0)

    // ---- rewarded ---------------------------------------------------------------------------

    /** Rewarded ads shown on the current local day, across all placements. */
    fun rewardedToday(s: AdState): Int = if (s.rewardedDateIso == todayIso()) s.rewardedTodayCount else 0

    /** Max 5 per local day, 3 min apart. */
    fun canShowRewarded(s: AdState): Boolean =
        rewardedToday(s) < rules.rewardedPerDay && s.lastRewardedMs.isAtLeast(rules.rewardedGapMs, clock.millis())

    /** Time until the 3 min gap is over (0 when it is); the daily cap is separate. */
    fun rewardedCooldownLeftMs(s: AdState): Long {
        val last = s.lastRewardedMs ?: return 0L
        return (last + rules.rewardedGapMs - clock.millis()).coerceAtLeast(0L)
    }

    fun onRewardedShown(s: AdState): AdState {
        val today = todayIso()
        return s.copy(
            rewardedDateIso = today,
            rewardedTodayCount = rewardedToday(s) + 1,
            lastRewardedMs = clock.millis(),
        )
    }

    // ---- app-open ---------------------------------------------------------------------------

    /** From the 3rd session, max once per 4 h, never when resuming mid-game. */
    fun canShowAppOpen(s: AdState, runInProgress: Boolean): Boolean =
        !runInProgress &&
            s.sessionCount >= rules.appOpenFromSession &&
            s.lastAppOpenMs.isAtLeast(rules.appOpenGapMs, clock.millis())

    fun onAppOpenShown(s: AdState): AdState = s.copy(lastAppOpenMs = clock.millis())

    // -----------------------------------------------------------------------------------------

    private fun Long?.isAtLeast(gapMs: Long, now: Long): Boolean = this == null || now - this >= gapMs

    private fun todayIso(): String = clock.localDateIso()
}
