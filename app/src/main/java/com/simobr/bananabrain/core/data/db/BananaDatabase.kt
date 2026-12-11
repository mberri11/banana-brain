package com.simobr.bananabrain.core.data.db

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * Schema v2, exported to app/schemas/. Every schema change bumps [version] and ships a Migration
 * (no destructive fallback): players' peels and records must survive updates.
 * v1 → v2 (P08): adds daily_board (a new table only, so Room's AutoMigration writes it).
 */
@Database(
    entities = [RunResultEntity::class, DailyStateEntity::class, LedgerEntity::class, DailyBoardEntity::class],
    version = 2,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
@TypeConverters(Converters::class)
abstract class BananaDatabase : RoomDatabase() {
    abstract fun ledgerDao(): LedgerDao
    abstract fun runResultDao(): RunResultDao
    abstract fun dailyStateDao(): DailyStateDao

    companion object {
        const val NAME = "banana.db"
    }
}
