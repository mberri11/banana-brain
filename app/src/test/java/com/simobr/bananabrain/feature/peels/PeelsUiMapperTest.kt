package com.simobr.bananabrain.feature.peels

import com.simobr.bananabrain.core.ads.RewardedOffer
import com.simobr.bananabrain.core.domain.Logic
import com.simobr.bananabrain.core.domain.economy.Economy
import com.simobr.bananabrain.core.domain.model.LedgerEntry
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.feature.peels.state.PeelsUiMapper
import com.simobr.bananabrain.feature.peels.state.ReasonUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.time.Clock
import java.time.ZoneId
import java.time.ZonedDateTime

/** 18 from the ledger: balance = SUM, the latest three rows, content amounts, ad disabled. */
class PeelsUiMapperTest {

    private val zone = ZoneId.of("Africa/Casablanca")
    private val now = ZonedDateTime.of(2026, 12, 11, 14, 30, 0, 0, zone)
    private val clock = Clock.fixed(now.toInstant(), zone)
    private val economy = Economy(Logic.economy, clock)
    private fun at(h: Int, m: Int, day: Int = 11) = ZonedDateTime.of(2026, 12, day, h, m, 0, 0, zone).toInstant().toEpochMilli()

    private val ledger = listOf(
        LedgerEntry(2, "daily_open", at(8, 11, day = 10)),
        LedgerEntry(2, "daily_open", at(8, 11)),
        LedgerEntry(5, "beat_kiki_endless", at(9, 0)),
        LedgerEntry(-2, "steal", at(13, 58)),
        LedgerEntry(1, "new_best", at(14, 2)),
    )

    @Test
    fun balanceIsTheSum_andTheLatestThreeRows_newestFirst() {
        val s = PeelsUiMapper.state(ledger, Logic.economy, economy, clock, ad = RewardedOffer.NoAd)
        assertEquals(8, s.balance)
        assertEquals(listOf(1, -2, 5), s.history.map { it.amount })
        assertEquals(listOf(ReasonUi.NewBest, ReasonUi.Steal, ReasonUi.BeatKiki(Mode.ENDLESS)), s.history.map { it.reason })
        assertEquals(14, s.history.first().at.hour)
        assertEquals(true, s.history.first().today)
        assertFalse(s.adReady)
    }

    @Test
    fun amountsFromContent() {
        val s = PeelsUiMapper.state(emptyList(), Logic.economy, economy, clock, ad = RewardedOffer.NoAd)
        assertEquals(listOf(2, 1, 5, 3, 3, 2), listOf(s.earnDailyOpen, s.earnNewBest, s.earnBeatKiki, s.earnDaily, s.earnAdFirst, s.earnAdAfter))
        assertEquals(listOf(2, 3, 10, 10, 8), listOf(s.spendSteal, s.spendSecondChance, s.spendBlitz, s.spendReverse, s.spendOutfit))
        assertEquals(3, s.adAmount)
    }

    @Test
    fun adAmount_afterTodaysFirstAd_is2() {
        val s = PeelsUiMapper.state(listOf(LedgerEntry(3, "ad_reward", at(9, 0))), Logic.economy, economy, clock, ad = RewardedOffer.NoAd)
        assertEquals(2, s.adAmount)
    }

    @Test
    fun reasons_unlockOutfitAndUnknown() {
        assertEquals(ReasonUi.Unlock(Mode.BLITZ), PeelsUiMapper.reason("unlock_blitz", Logic.economy))
        assertEquals(ReasonUi.Outfit("Party hat"), PeelsUiMapper.reason("outfit_party_hat", Logic.economy))
        assertEquals(ReasonUi.DailyComplete, PeelsUiMapper.reason("daily_complete", Logic.economy))
        assertEquals(ReasonUi.Other("something"), PeelsUiMapper.reason("something", Logic.economy))
    }
}
