package com.simobr.bananabrain.core.ads

import com.simobr.bananabrain.core.domain.ads.AdBlock
import com.simobr.bananabrain.core.domain.ads.AdCaptionRules
import com.simobr.bananabrain.core.domain.ads.AdPacing
import com.simobr.bananabrain.core.domain.model.AdState
import com.simobr.bananabrain.core.domain.model.Mode
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

/** The ad formats LOGIC places: app-open (23f), banner (16), interstitial (11c), rewarded (10, 11a, 18). */
enum class AdFormat { APP_OPEN, BANNER, INTERSTITIAL, REWARDED }

/** What the app knows right now besides the stored [AdState]. */
data class AdContext(
    /** UMP canRequestAds(): consent allows ad requests (MobileAds is initialised only then). */
    val canRequestAds: Boolean,
    /** P11 onboardingActive: 01–03 on screen, or the first launch not finished. */
    val onboardingActive: Boolean,
    /** Google's consent or privacy options form is up. */
    val consentFormShowing: Boolean = false,
    /** An interstitial, rewarded or app-open ad is on screen. */
    val fullScreenAdShowing: Boolean = false,
)

/** Allowed, or the first rule that blocked the ad. */
sealed interface AdDecision {
    data object Allowed : AdDecision
    data class Blocked(val block: AdBlock) : AdDecision
}

/** A rewarded placement (10 Steal, 11a Second chance, 18 Peels), as its button shows it. */
sealed interface RewardedOffer {
    /** Loaded and allowed: [usedToday] of [perDay] ("Free · 2 of 5 today"). */
    data class Ready(val usedToday: Int, val perDay: Int) : RewardedOffer

    /** 23e top: within 3 min of the last rewarded ad ("Next ad in 2:14 · 3 of 5 today"). */
    data class Cooldown(val leftMs: Long, val usedToday: Int, val perDay: Int) : RewardedOffer

    /** 23e bottom: 5 today ("5 of 5 today · back tomorrow"). */
    data class DailyCap(val perDay: Int) : RewardedOffer

    /** 23a: not loaded, failed, no consent or offline ("No ad right now"). */
    data object NoAd : RewardedOffer
}

/**
 * The one place that decides whether an ad may show: the P03 [AdPacing] predicates (LOGIC "Ads"
 * and the 11c / 23e / 23f captions) plus consent, onboarding and whether an ad is loaded. Pure:
 * time comes from the injected [clock]; nothing here touches the ad SDK.
 */
@Singleton
class AdGate @Inject constructor(private val pacing: AdPacing, private val clock: Clock) {

    /** Ads are requested (loaded) only after UMP says canRequestAds(). */
    fun canLoad(ctx: AdContext): Boolean = ctx.canRequestAds

    /** 11c: leaving Game over of [mode]. Never waits for an ad: [loaded] false blocks. */
    fun interstitial(s: AdState, mode: Mode, ctx: AdContext, loaded: Boolean): AdDecision =
        fullScreen(ctx) ?: pacing.interstitialBlock(s, mode)?.let(AdDecision::Blocked) ?: loadedOrBlocked(loaded)

    /** A rewarded ad after an explicit tap (the caller only asks from a tap). */
    fun rewarded(s: AdState, ctx: AdContext, loaded: Boolean): AdDecision =
        fullScreen(ctx) ?: pacing.rewardedBlock(s)?.let(AdDecision::Blocked) ?: loadedOrBlocked(loaded)

    /** The rewarded button: 23e cap / cooldown first, then 23a "No ad right now" unless allowed. */
    fun rewardedOffer(s: AdState, ctx: AdContext, loaded: Boolean): RewardedOffer {
        val used = pacing.rewardedToday(s)
        val perDay = pacing.rewardedPerDay
        return when (pacing.rewardedBlock(s)) {
            AdBlock.REWARDED_DAILY_CAP -> RewardedOffer.DailyCap(perDay)
            AdBlock.REWARDED_GAP -> RewardedOffer.Cooldown(pacing.rewardedCooldownLeftMs(s), used, perDay)
            else -> if (rewarded(s, ctx, loaded) == AdDecision.Allowed) RewardedOffer.Ready(used, perDay) else RewardedOffer.NoAd
        }
    }

    /**
     * 23f, on app foreground: session ≥ 3, ≥ 4 h since the last one, no run in progress, not right
     * after a rewarded / interstitial ad ([afterFullScreenAd]: the app was left from one), an ad
     * already loaded ([loadedAtMs]) and not older than 4 h, consent allows ads.
     */
    fun appOpen(
        s: AdState,
        ctx: AdContext,
        runInProgress: Boolean,
        afterFullScreenAd: Boolean,
        loadedAtMs: Long?,
    ): AdDecision {
        fullScreen(ctx)?.let { return it }
        pacing.appOpenBlock(s, runInProgress)?.let { return AdDecision.Blocked(it) }
        if (afterFullScreenAd) return AdDecision.Blocked(AdBlock.AFTER_FULL_SCREEN_AD)
        if (loadedAtMs == null) return AdDecision.Blocked(AdBlock.NOT_LOADED)
        if (clock.millis() - loadedAtMs >= AdCaptionRules.APP_OPEN_EXPIRY_MS) return AdDecision.Blocked(AdBlock.EXPIRED)
        return AdDecision.Allowed
    }

    /** 16 Records only (the caller): one anchored banner, once consent allows ads. */
    fun banner(ctx: AdContext): AdDecision =
        if (ctx.canRequestAds) AdDecision.Allowed else AdDecision.Blocked(AdBlock.NO_CONSENT)

    /** Rules every full-screen ad shares: consent, never during onboarding, never over a form or another ad. */
    private fun fullScreen(ctx: AdContext): AdDecision.Blocked? = when {
        !ctx.canRequestAds -> AdBlock.NO_CONSENT
        ctx.onboardingActive -> AdBlock.ONBOARDING
        ctx.consentFormShowing -> AdBlock.CONSENT_FORM
        ctx.fullScreenAdShowing -> AdBlock.AD_ON_SCREEN
        else -> null
    }?.let(AdDecision::Blocked)

    private fun loadedOrBlocked(loaded: Boolean): AdDecision =
        if (loaded) AdDecision.Allowed else AdDecision.Blocked(AdBlock.NOT_LOADED)
}
