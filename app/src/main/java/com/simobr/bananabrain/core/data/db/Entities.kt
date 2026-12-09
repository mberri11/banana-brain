package com.simobr.bananabrain.core.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import com.simobr.bananabrain.core.domain.model.DailyState
import com.simobr.bananabrain.core.domain.model.LedgerEntry
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.model.RunResult

// Tables follow docs/LOGIC.md "Data shapes". Added beyond LOGIC: an autoincrement `id` on
// run_result and ledger (row identity + insertion order). Nothing else.

@Entity(tableName = "run_result", indices = [Index("mode")])
data class RunResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mode: Mode,
    val score: Int,
    val durationMs: Long,
    val livesLeft: Int,
    val dateIso: String,
)

@Entity(tableName = "daily_state")
data class DailyStateEntity(
    @PrimaryKey val dateIso: String,
    val boardsCleared: Int,
    val totalMs: Long,
    val completed: Boolean,
)

/** Insert-only. Balance = SUM(amount). */
@Entity(tableName = "ledger", indices = [Index("reason")])
data class LedgerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Int,
    val reason: String,
    val timeMs: Long,
)

class Converters {
    @TypeConverter
    fun modeToText(mode: Mode): String = mode.name

    @TypeConverter
    fun textToMode(text: String): Mode = Mode.valueOf(text)
}

fun RunResultEntity.toDomain() = RunResult(mode, score, durationMs, livesLeft, dateIso)
fun RunResult.toEntity() = RunResultEntity(mode = mode, score = score, durationMs = durationMs, livesLeft = livesLeft, dateIso = dateIso)
fun DailyStateEntity.toDomain() = DailyState(dateIso, boardsCleared, totalMs, completed)
fun DailyState.toEntity() = DailyStateEntity(dateIso, boardsCleared, totalMs, completed)
fun LedgerEntity.toDomain() = LedgerEntry(amount, reason, timeMs)
fun LedgerEntry.toEntity() = LedgerEntity(amount = amount, reason = reason, timeMs = timeMs)
