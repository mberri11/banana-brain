package com.simobr.bananabrain.core.data.repo

import androidx.room.withTransaction
import com.simobr.bananabrain.core.data.db.BananaDatabase
import com.simobr.bananabrain.core.data.db.toEntity
import com.simobr.bananabrain.core.domain.economy.Economy
import com.simobr.bananabrain.core.domain.economy.LedgerReason
import com.simobr.bananabrain.core.domain.model.LedgerEntry
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.run.RunEnd
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Everything a run writes, in one place (LOGIC "GAME_OVER → save RunResult", Economy "new_best"
 * and "beat_kiki_{mode}"):
 * - [recordKikiWin], the moment 12 shows, in its own transaction: +5 beat_kiki_{mode} only if
 *   that row does not exist yet. The row is the one record of "first win" (no separate flag),
 *   so a killed app keeps the +5 and never shows 12 again for that mode ([kikiBeaten]).
 * - [record], at run end, in one transaction: the RunResult, +1 new_best when the run is a new
 *   personal best in its mode (once per run).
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
        buildList { if (end.newBest) add(economy.newBest()) }
            .onEach { db.ledgerDao().insert(it.toEntity()) }
    }

    /** 12 shows: +5 beat_kiki_{[mode]} unless that row exists. Returns the entry it added, or null. */
    suspend fun recordKikiWin(mode: Mode): LedgerEntry? = db.withTransaction {
        val ledger = db.ledgerDao()
        if (ledger.exists(LedgerReason.beatKiki(mode))) null else economy.beatKiki(mode).also { ledger.insert(it.toEntity()) }
    }

    /** Kiki was beaten in [mode] before: 12 never shows again there. */
    suspend fun kikiBeaten(mode: Mode): Boolean = db.ledgerDao().exists(LedgerReason.beatKiki(mode))
}
