package com.simobr.bananabrain.core.data.repo

import androidx.datastore.core.DataStore
import com.simobr.bananabrain.core.data.db.BananaDatabase
import com.simobr.bananabrain.core.data.di.AppScope
import com.simobr.bananabrain.core.data.db.toDomain
import com.simobr.bananabrain.core.data.db.toEntity
import com.simobr.bananabrain.core.data.store.StoredAdState
import com.simobr.bananabrain.core.data.store.StoredSettings
import com.simobr.bananabrain.core.data.store.StoredUnlocks
import com.simobr.bananabrain.core.data.store.toStored
import com.simobr.bananabrain.core.domain.daily.DailyBoard
import com.simobr.bananabrain.core.domain.economy.Economy
import com.simobr.bananabrain.core.domain.model.AdState
import com.simobr.bananabrain.core.domain.model.DailyState
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.model.RunResult
import com.simobr.bananabrain.core.domain.model.Settings
import com.simobr.bananabrain.core.domain.model.Unlocks
import com.simobr.bananabrain.core.domain.rules.GameRules
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RunResultRepository @Inject constructor(db: BananaDatabase) {
    private val dao = db.runResultDao()

    /** Newest first. */
    val results: Flow<List<RunResult>> = dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    suspend fun save(result: RunResult) {
        dao.insert(result.toEntity())
    }

    suspend fun best(mode: Mode): Int = dao.best(mode)

    fun observeBest(mode: Mode): Flow<Int> = dao.observeBest(mode)
}

@Singleton
class DailyStateRepository @Inject constructor(db: BananaDatabase) {
    private val dao = db.dailyStateDao()

    val all: Flow<List<DailyState>> = dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    fun observe(dateIso: String): Flow<DailyState?> = dao.observe(dateIso).map { it?.toDomain() }

    /** The boards behind [dateIso]'s DailyState, in play order. */
    fun observeBoards(dateIso: String): Flow<List<DailyBoard>> = dao.observeBoards(dateIso).map { rows -> rows.map { it.toDomain() } }

    suspend fun save(state: DailyState) = dao.upsert(state.toEntity())

    /** Days whose N ≥ [kikiLine] board was cleared. */
    fun observeKikiDays(kikiLine: Int): Flow<Int> = dao.observeKikiDays(kikiLine)
}

@Singleton
class SettingsRepository @Inject constructor(
    private val store: DataStore<StoredSettings>,
    @AppScope scope: CoroutineScope,
) {
    val settings: Flow<Settings> = store.data.map { it.toDomain() }

    /** Latest settings for synchronous gates (sound, music, haptics); defaults until the file is read. */
    val current: StateFlow<Settings> = settings.stateIn(scope, SharingStarted.Eagerly, Settings())

    suspend fun update(transform: (Settings) -> Settings) {
        store.updateData { transform(it.toDomain()).toStored() }
    }
}

@Singleton
class AdStateRepository @Inject constructor(private val store: DataStore<StoredAdState>) {
    val adState: Flow<AdState> = store.data.map { it.toDomain() }

    /** Atomic read-modify-write; pass an AdPacing transition (onGameOver, onRewardedShown, ...). */
    suspend fun update(transform: (AdState) -> AdState): AdState =
        store.updateData { transform(it.toDomain()).toStored() }.toDomain()
}

@Singleton
class UnlocksRepository @Inject constructor(
    private val store: DataStore<StoredUnlocks>,
    private val ledger: LedgerRepository,
    private val economy: Economy,
    private val rules: GameRules,
) {
    val unlocks: Flow<Unlocks> = store.data.map { it.toDomain(rules.economy.defaultOutfitId) }

    /** Wears [outfitId] if the player may (default, or an outfit_{id} ledger row). */
    suspend fun equip(outfitId: String): Boolean {
        if (!economy.canWear(ledger.all(), outfitId)) return false
        store.updateData { StoredUnlocks(equippedOutfit = outfitId) }
        return true
    }
}
