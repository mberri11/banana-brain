package com.simobr.bananabrain.core.ads.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.ads.RewardedOffer

private const val MS_PER_S = 1_000L
private const val S_PER_MIN = 60L

/**
 * The sub-label of a disabled rewarded button (all three placements): 23e "Next ad in 2:14 · 3 of
 * 5 today" / "5 of 5 today · back tomorrow", 23a "No ad right now". Null when the ad is ready
 * (each placement words that state itself).
 */
@Composable
fun rewardedUnavailableCaption(offer: RewardedOffer): String? = when (offer) {
    is RewardedOffer.Ready -> null
    is RewardedOffer.Cooldown -> {
        val seconds = (offer.leftMs + MS_PER_S - 1) / MS_PER_S
        pluralStringResource(
            R.plurals.ad_next_in,
            offer.perDay,
            stringResource(R.string.ad_countdown, seconds / S_PER_MIN, seconds % S_PER_MIN),
            offer.usedToday,
            offer.perDay,
        )
    }
    is RewardedOffer.DailyCap -> pluralStringResource(R.plurals.ad_daily_cap, offer.perDay, offer.perDay, offer.perDay)
    RewardedOffer.NoAd -> stringResource(R.string.no_ad_right_now)
}
