package com.simobr.bananabrain.core.data.repo

import androidx.datastore.core.DataStore
import com.simobr.bananabrain.core.data.db.BananaDatabase
import com.simobr.bananabrain.core.data.store.StoredUnlocks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Settings → Reset progress (20b): scores, peels, outfits, streak → as after a fresh install.
 * Kept: Settings (sound, music, haptics, colourBlindAssist), ad consent (the UMP SDK keeps it in
 * its own preferences) and AdState: reset is about game progress, not ad pacing.
 */
@Singleton
class ProgressReset @Inject constructor(
    private val db: BananaDatabase,
    private val unlocks: DataStore<StoredUnlocks>,
) {
    suspend fun reset() {
        withContext(Dispatchers.IO) { db.clearAllTables() } // ledger, run_result, daily_state, daily_board
        unlocks.updateData { StoredUnlocks() }
    }
}
