package com.simobr.bananabrain.core.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.simobr.bananabrain.core.data.db.BananaDatabase
import com.simobr.bananabrain.core.data.db.toEntity
import com.simobr.bananabrain.core.data.repo.AdStateRepository
import com.simobr.bananabrain.core.data.repo.DailyRecorder
import com.simobr.bananabrain.core.data.repo.DailyStateRepository
import com.simobr.bananabrain.core.data.repo.LedgerRepository
import com.simobr.bananabrain.core.data.repo.OnboardingRepository
import com.simobr.bananabrain.core.data.repo.ProgressReset
import com.simobr.bananabrain.core.data.repo.RunRecorder
import com.simobr.bananabrain.core.data.repo.RunResultRepository
import com.simobr.bananabrain.core.data.repo.SessionTracker
import com.simobr.bananabrain.core.data.repo.SettingsRepository
import com.simobr.bananabrain.core.data.repo.UnlocksRepository
import com.simobr.bananabrain.core.data.store.StoredAdState
import com.simobr.bananabrain.core.data.store.StoredSettings
import com.simobr.bananabrain.core.data.store.StoredUnlocks
import com.simobr.bananabrain.core.data.store.Stores
import com.simobr.bananabrain.core.domain.Logic
import com.simobr.bananabrain.core.domain.ads.AdPacing
import com.simobr.bananabrain.core.domain.economy.Economy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

/** A clock whose instant and zone a test can move: midnights and time-zone changes. */
class MutableClock(var now: Instant, var tz: ZoneId) : Clock() {
    override fun getZone(): ZoneId = tz
    override fun withZone(zone: ZoneId): Clock = MutableClock(now, zone)
    override fun instant(): Instant = now
    fun advanceMs(ms: Long) {
        now = now.plusMillis(ms)
    }

    companion object {
        fun at(local: ZonedDateTime) = MutableClock(local.toInstant(), local.zone)
    }
}

/** In-memory Room + DataStore files in [dir], wired like DataModule but with a [MutableClock]. */
class DataTestEnv(val dir: File, val clock: MutableClock) {
    val context: Context = ApplicationProvider.getApplicationContext()
    val db: BananaDatabase = Room.inMemoryDatabaseBuilder(context, BananaDatabase::class.java).build()
    private val storeScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    val appScope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    val settingsStore = Stores.create(StoredSettings.serializer(), StoredSettings(), storeScope) {
        File(dir, Stores.SETTINGS_FILE)
    }
    val adStateStore = Stores.create(StoredAdState.serializer(), StoredAdState(), storeScope) {
        File(dir, Stores.AD_STATE_FILE)
    }
    val unlocksStore = Stores.create(StoredUnlocks.serializer(), StoredUnlocks(), storeScope) {
        File(dir, Stores.UNLOCKS_FILE)
    }

    val economy = Economy(Logic.economy, clock)
    val pacing = AdPacing(Logic.ads, clock)
    val ledger = LedgerRepository(db, economy)
    val runs = RunResultRepository(db)
    val daily = DailyStateRepository(db)
    val settings = SettingsRepository(settingsStore, appScope)
    val onboarding = OnboardingRepository(settingsStore, appScope)
    val adState = AdStateRepository(adStateStore)
    val unlocks = UnlocksRepository(unlocksStore, ledger, economy, Logic.rules)
    val recorder = RunRecorder(db, economy)
    val dailyRecorder = DailyRecorder(db, economy, Logic.rules)
    val reset = ProgressReset(db, unlocksStore)
    val sessions = SessionTracker(pacing, adState, ledger, clock, appScope)

    /** Test funding: [peels] rows of +1 new_best (the reason that never blocks a purchase). */
    suspend fun fund(peels: Int) = repeat(peels) { db.ledgerDao().insert(economy.newBest().toEntity()) }

    fun close() {
        db.close()
        storeScope.cancel()
        appScope.cancel()
    }
}
