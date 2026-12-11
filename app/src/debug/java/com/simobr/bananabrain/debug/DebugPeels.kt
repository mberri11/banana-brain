package com.simobr.bananabrain.debug

import com.simobr.bananabrain.core.data.db.BananaDatabase
import com.simobr.bananabrain.core.data.db.LedgerEntity
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Debug builds only (this source set never ships in release): +[AMOUNT] peels as one ledger row
 * with the reason [REASON], so unlocks and outfits can be tested on the phone. The balance stays
 * the SUM of the ledger; "Reset all progress" clears these rows with the rest.
 */
@Singleton
class DebugPeels @Inject constructor(private val db: BananaDatabase, private val clock: Clock) {

    suspend fun add() {
        db.ledgerDao().insert(LedgerEntity(amount = AMOUNT, reason = REASON, timeMs = clock.millis()))
    }

    companion object {
        const val AMOUNT = 10
        const val REASON = "debug"
    }
}
