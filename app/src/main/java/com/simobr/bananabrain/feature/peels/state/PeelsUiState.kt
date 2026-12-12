package com.simobr.bananabrain.feature.peels.state

import androidx.compose.runtime.Immutable
import com.simobr.bananabrain.core.ads.RewardedOffer
import com.simobr.bananabrain.core.domain.model.Mode
import java.time.LocalDateTime

/** What a ledger row was for, as the history line names it. */
sealed interface ReasonUi {
    data object DailyOpen : ReasonUi
    data object NewBest : ReasonUi
    data class BeatKiki(val mode: Mode) : ReasonUi
    data object DailyComplete : ReasonUi
    data object AdReward : ReasonUi
    data object Steal : ReasonUi
    data object SecondChance : ReasonUi
    data class Unlock(val mode: Mode) : ReasonUi
    /** An outfit bought: its content name. */
    data class Outfit(val name: String) : ReasonUi
    /** Any other reason (debug builds' own rows): shown as written. */
    data class Other(val reason: String) : ReasonUi
}

/** One recent ledger row: amount (signed), reason, local time; [today] picks "14:02" or "29 Nov". */
@Immutable
data class HistoryEntryUi(val amount: Int, val reason: ReasonUi, val at: LocalDateTime, val today: Boolean)

/**
 * 18: balance = SUM of the ledger; the watch-ad amount (+3 first of the day, +2 after) and its
 * [ad] state (ready; 23e cooldown / daily cap; 23a "No ad right now"); the earn amounts and spend
 * costs from content; the latest rows. [adShowing]: the ad is opening; [adSnackbar]: 23a.
 */
@Immutable
data class PeelsUiState(
    val balance: Int,
    val adAmount: Int,
    val ad: RewardedOffer,
    val earnDailyOpen: Int,
    val earnNewBest: Int,
    val earnBeatKiki: Int,
    val earnDaily: Int,
    val earnAdFirst: Int,
    val earnAdAfter: Int,
    val spendSteal: Int,
    val spendSecondChance: Int,
    val spendBlitz: Int,
    val spendReverse: Int,
    val spendOutfit: Int,
    val history: List<HistoryEntryUi>,
    val adShowing: Boolean = false,
    val adSnackbar: Boolean = false,
) {
    val adReady: Boolean get() = ad is RewardedOffer.Ready && !adShowing
}
