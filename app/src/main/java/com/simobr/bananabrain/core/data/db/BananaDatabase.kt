package com.simobr.bananabrain.core.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * Schema v1, exported to app/schemas/. Every schema change bumps [version] and ships a Migration
 * (no destructive fallback): players' peels and records must survive updates.
 */
@Database(
    entities = [RunResultEntity::class, DailyStateEntity::class, LedgerEntity::class],
    version = 1,
    exportSchema = true,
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
