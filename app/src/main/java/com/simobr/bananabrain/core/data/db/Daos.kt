package com.simobr.bananabrain.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import com.simobr.bananabrain.core.domain.model.Mode
import kotlinx.coroutines.flow.Flow

/** Insert-only: there is no update or delete here. Reset progress uses clearAllTables(). */
@Dao
interface LedgerDao {
    @Insert
    suspend fun insert(entry: LedgerEntity): Long

    @Query("SELECT * FROM ledger ORDER BY timeMs, id")
    fun observeAll(): Flow<List<LedgerEntity>>

    @Query("SELECT * FROM ledger ORDER BY timeMs, id")
    suspend fun all(): List<LedgerEntity>

    @Query("SELECT * FROM ledger WHERE reason = :reason ORDER BY timeMs, id")
    suspend fun byReason(reason: String): List<LedgerEntity>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM ledger")
    fun observeBalance(): Flow<Int>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM ledger")
    suspend fun balance(): Int

    @Query("SELECT EXISTS(SELECT 1 FROM ledger WHERE reason = :reason)")
    suspend fun exists(reason: String): Boolean
}

@Dao
interface RunResultDao {
    @Insert
    suspend fun insert(result: RunResultEntity): Long

    /** Newest first. */
    @Query("SELECT * FROM run_result ORDER BY id DESC")
    fun observeAll(): Flow<List<RunResultEntity>>

    @Query("SELECT COALESCE(MAX(score), 0) FROM run_result WHERE mode = :mode")
    suspend fun best(mode: Mode): Int

    @Query("SELECT COALESCE(MAX(score), 0) FROM run_result WHERE mode = :mode")
    fun observeBest(mode: Mode): Flow<Int>
}

@Dao
interface DailyStateDao {
    @Upsert
    suspend fun upsert(state: DailyStateEntity)

    @Query("SELECT * FROM daily_state WHERE dateIso = :dateIso")
    fun observe(dateIso: String): Flow<DailyStateEntity?>

    @Query("SELECT * FROM daily_state ORDER BY dateIso")
    fun observeAll(): Flow<List<DailyStateEntity>>
}
