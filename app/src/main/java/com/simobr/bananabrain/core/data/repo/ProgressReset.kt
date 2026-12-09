package com.simobr.bananabrain.core.data.repo

import androidx.datastore.core.DataStore
import com.simobr.bananabrain.core.data.db.BananaDatabase
import com.simobr.bananabrain.core.data.store.StoredAdState
import com.simobr.bananabrain.core.data.store.StoredUnlocks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Settings → Reset progress (20b): scores, peels, outfits, streak, ad pacing → fresh install.
 * Kept: Settings (sound, music, haptics, colourBlindAssist) and ad consent, which the UMP SDK
 * stores in its own preferences (never touched here).
 */
@Singleton
class ProgressReset @Inject constructor(
    private val db: BananaDatabase,
    private val adState: DataStore<StoredAdState>,
    private val unlocks: DataStore<StoredUnlocks>,
) {
    suspend fun reset() {
        withContext(Dispatchers.IO) { db.clearAllTables() } // ledger, run_result, daily_state
        adState.updateData { StoredAdState() }
        unlocks.updateData { StoredUnlocks() }
    }
}
