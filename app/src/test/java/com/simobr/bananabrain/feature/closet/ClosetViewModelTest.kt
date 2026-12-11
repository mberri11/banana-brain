package com.simobr.bananabrain.feature.closet

import android.app.Application
import android.os.Looper
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.bananabrain.core.audio.Feedback
import com.simobr.bananabrain.core.audio.MusicScene
import com.simobr.bananabrain.core.audio.Sfx
import com.simobr.bananabrain.core.data.DataTestEnv
import com.simobr.bananabrain.core.data.MutableClock
import com.simobr.bananabrain.core.designsystem.component.KikiOutfit
import com.simobr.bananabrain.core.designsystem.component.OutfitCardState
import com.simobr.bananabrain.core.domain.Logic
import com.simobr.bananabrain.core.domain.economy.Purchase
import com.simobr.bananabrain.core.domain.economy.SpendOutcome
import com.simobr.bananabrain.core.haptics.HapticKind
import com.simobr.bananabrain.feature.closet.state.ClosetNav
import com.simobr.bananabrain.feature.closet.state.ClosetUiState
import com.simobr.bananabrain.feature.closet.state.ClosetViewModel
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.ZoneId
import java.time.ZonedDateTime

/** 17: buying goes through the P04 spend transaction; wearing writes Unlocks.equippedOutfit only. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class ClosetViewModelTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val env by lazy {
        DataTestEnv(tmp.root, MutableClock.at(ZonedDateTime.of(2026, 12, 11, 10, 0, 0, 0, ZoneId.of("Africa/Casablanca"))))
    }

    private data class Event(val sound: Sfx?, val haptic: HapticKind?)

    private val events = mutableListOf<Event>()
    private var taps = 0
    private val feedback = object : Feedback {
        override fun uiTap() {
            taps++
        }
        override fun setMusicScene(scene: MusicScene) = Unit
        override fun setStingPlaying(playing: Boolean) = Unit
        override fun event(sound: Sfx?, haptic: HapticKind?, rate: Float) {
            events += Event(sound, haptic)
        }
    }
    private val scope = MainScope()
    private val navs = mutableListOf<ClosetNav>()

    @After
    fun tearDown() {
        scope.cancel()
        env.close()
    }

    private fun vm(): ClosetViewModel {
        val vm = ClosetViewModel(Logic.rules, env.ledger, env.unlocks, env.economy, feedback)
        scope.launch { vm.ui.collect {} }
        scope.launch { vm.nav.collect { navs += it } }
        await(vm) { true }
        return vm
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun await(vm: ClosetViewModel, cond: (ClosetUiState) -> Boolean): ClosetUiState {
        val end = System.currentTimeMillis() + 5_000
        while (System.currentTimeMillis() < end) {
            idle()
            val s = vm.ui.value
            if (s != null && cond(s)) return s
            Thread.sleep(5)
        }
        throw AssertionError("ui never met the condition; last = ${vm.ui.value}")
    }

    private fun ledgerRows() = runBlocking { env.ledger.all() }.map { it.amount to it.reason }

    private fun card(s: ClosetUiState, id: String) = s.cards.single { it.id == id }

    @Test
    fun fresh_defaultWorn_sevenCardsInContentOrder_pricesFromContent() {
        val s = vm().ui.value!!
        assertEquals(listOf("default", "party_hat", "sunglasses", "lab_coat", "boxing_gloves", "crown", "bow_tie"), s.cards.map { it.id })
        assertEquals("Default", s.equippedName)
        assertEquals(OutfitCardState.Equipped, card(s, "default").state)
        assertEquals(OutfitCardState.CantAfford(8), card(s, "crown").state)
        assertEquals(0, s.balance)
    }

    @Test
    fun buy_isOneSpendRow_thenAutoEquip_doubleTickOutfitSound() {
        runBlocking { env.fund(23) }
        val vm = vm()
        await(vm) { it.balance == 23 }
        vm.onCard("crown")
        val offer = await(vm) { it.offer != null }.offer!!
        assertEquals(8, offer.cost)
        assertEquals(0, offer.shortBy)
        vm.onBuy()
        val s = await(vm) { it.equipped == KikiOutfit.Crown }
        assertNull(s.offer)
        assertEquals(15, s.balance)
        assertEquals(-8 to "outfit_crown", ledgerRows().last())
        assertEquals("crown", runBlocking { env.unlocks.unlocks.first() }.equippedOutfit)
        assertEquals(Event(Sfx.OUTFIT, HapticKind.DOUBLE_TICK), events.last())
        assertEquals(OutfitCardState.Equipped, card(s, "crown").state)
    }

    @Test
    fun short_dialogShowsShortfall_buyWritesNothing_getPeelsOpens18() {
        runBlocking { env.fund(5) }
        val vm = vm()
        await(vm) { it.balance == 5 }
        vm.onCard("party_hat")
        assertEquals(3, await(vm) { it.offer != null }.offer!!.shortBy)
        val before = ledgerRows()
        vm.onBuy()
        idle()
        assertEquals(before, ledgerRows())
        vm.onGetPeels()
        await(vm) { it.offer == null }
        assertEquals(listOf<ClosetNav>(ClosetNav.Peels), navs)
    }

    @Test
    fun owned_wear_writesUnlocksOnly_tickOutfitSound_noLedgerRow() {
        runBlocking {
            env.fund(16)
            env.ledger.spend(Purchase.Outfit("sunglasses"))
            env.ledger.spend(Purchase.Outfit("crown"))
        }
        val vm = vm()
        await(vm) { card(it, "crown").state == OutfitCardState.Owned }
        val before = ledgerRows()
        vm.onCard("sunglasses")
        val s = await(vm) { it.equipped == KikiOutfit.Sunglasses }
        assertEquals("Sunglasses", s.equippedName)
        assertEquals(before, ledgerRows())
        assertEquals(Event(Sfx.OUTFIT, HapticKind.TICK), events.last())
        assertEquals(OutfitCardState.Owned, card(s, "crown").state)
    }

    @Test
    fun ownedOutfit_neverOffered_again_andASecondSpendIsRefused() {
        runBlocking {
            env.fund(20)
            env.ledger.spend(Purchase.Outfit("crown"))
        }
        val vm = vm()
        await(vm) { card(it, "crown").state == OutfitCardState.Owned }
        vm.onCard("crown") // owned → wear, no dialog
        val s = await(vm) { it.equipped == KikiOutfit.Crown }
        assertNull(s.offer)
        assertTrue(ledgerRows().count { it.second == "outfit_crown" } == 1)
        assertEquals(
            SpendOutcome.AlreadyOwned,
            runBlocking { env.ledger.spend(Purchase.Outfit("crown")) },
        )
    }

    @Test
    fun dismiss_closesTheDialog_cardTapIsATick() {
        val vm = vm()
        vm.onCard("bow_tie")
        assertNotNull(await(vm) { it.offer != null }.offer)
        assertEquals(1, taps)
        vm.onDismissOffer()
        await(vm) { it.offer == null }
    }
}
