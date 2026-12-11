package com.simobr.bananabrain.core.data.repo

import androidx.room.withTransaction
import com.simobr.bananabrain.core.data.db.BananaDatabase
import com.simobr.bananabrain.core.data.db.toDomain
import com.simobr.bananabrain.core.data.db.toEntity
import com.simobr.bananabrain.core.domain.daily.DailyBoard
import com.simobr.bananabrain.core.domain.daily.DailyRules
import com.simobr.bananabrain.core.domain.economy.Economy
import com.simobr.bananabrain.core.domain.model.DailyState
import com.simobr.bananabrain.core.domain.model.LedgerEntry
import com.simobr.bananabrain.core.domain.rules.GameRules
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Everything the Daily Bunch writes, crash-proof (LOGIC "once a day"):
 * - [start], the moment the bunch starts: the date's DailyState row (0 boards). A date that
 *   already has a row was played (finished, left, or the app was killed): no replay, ever.
 * - [saveBoard], after every board, in one transaction: the board row, the DailyState it leads
 *   to, and +3 daily_complete when this board makes the date completed (all 5 played, misses
 *   count). The completed flag flips once per date inside that transaction, so daily_complete is
 *   written once per date (idempotent, like daily_open). Leaving early is never completed.
 * The bunch keeps the date it started on, even across midnight.
 */
@Singleton
class DailyRecorder @Inject constructor(
    private val db: BananaDatabase,
    private val economy: Economy,
    private val rules: GameRules,
) {
    private val dao = db.dailyStateDao()

    /** True when the bunch of [dateIso] may start now (no row yet); the row is written in the same step. */
    suspend fun start(dateIso: String): Boolean =
        dao.insertIfAbsent(DailyRules.state(dateIso, emptyList(), rules.run.dailyBoards.size).toEntity()) != NOT_INSERTED

    /** Saves [board] of [dateIso]; returns the daily_complete entry when this board completed the date. */
    suspend fun saveBoard(dateIso: String, board: DailyBoard): LedgerEntry? = db.withTransaction {
        val before = dao.get(dateIso)?.toDomain()
        if (dao.insertBoard(board.toEntity(dateIso)) == NOT_INSERTED) return@withTransaction null // saved already
        val played = dao.boards(dateIso).map { it.toDomain() }
        val after = DailyRules.state(dateIso, played, rules.run.dailyBoards.size)
        dao.upsert(after.toEntity())
        if (after.completed && before?.completed != true) {
            economy.dailyComplete().also { db.ledgerDao().insert(it.toEntity()) }
        } else {
            null
        }
    }

    /** The saved result of [dateIso] (null = never started). */
    suspend fun result(dateIso: String): DailyResult? {
        val state = dao.get(dateIso)?.toDomain() ?: return null
        return DailyResult(state, dao.boards(dateIso).map { it.toDomain() })
    }

    private companion object {
        const val NOT_INSERTED = -1L
    }
}

/** A date's DailyState and the boards behind it (15, 23b, 13b). */
data class DailyResult(val state: DailyState, val boards: List<DailyBoard>)
