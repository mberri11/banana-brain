package com.simobr.bananabrain.core.data.repo

import androidx.room.withTransaction
import com.simobr.bananabrain.core.data.db.BananaDatabase
import com.simobr.bananabrain.core.data.db.toEntity
import com.simobr.bananabrain.core.domain.economy.Economy
import com.simobr.bananabrain.core.domain.economy.LedgerReason
import com.simobr.bananabrain.core.domain.model.LedgerEntry
import com.simobr.bananabrain.core.domain.run.RunEnd
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Everything a finished run writes, in one place and one Room transaction (LOGIC "GAME_OVER →
 * save RunResult", Economy "new_best" and "beat_kiki_{mode}"):
 * - the RunResult;
 * - +1 new_best when the run is a new personal best in its mode (once per run);
 * - +5 beat_kiki_{mode} the first time N = 9 is cleared in that mode: only if that row does not
 *   exist yet, so the ledger row is the one record of "first win" (no separate flag).
 * Amounts and reasons come from [Economy] (P03).
 */
@Singleton
class RunRecorder @Inject constructor(
    private val db: BananaDatabase,
    private val economy: Economy,
) {
    /** Writes [end]; returns the ledger entries it added (for the "+ peels" feedback). */
    suspend fun record(end: RunEnd): List<LedgerEntry> = db.withTransaction {
        db.runResultDao().insert(end.result.toEntity())
        val ledger = db.ledgerDao()
        buildList {
            if (end.newBest) add(economy.newBest())
            val beatKiki = LedgerReason.beatKiki(end.result.mode)
            if (end.firstKikiWin && !ledger.exists(beatKiki)) add(economy.beatKiki(end.result.mode))
        }.onEach { ledger.insert(it.toEntity()) }
    }
}
