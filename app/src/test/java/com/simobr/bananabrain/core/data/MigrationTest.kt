package com.simobr.bananabrain.core.data

import android.app.Application
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.simobr.bananabrain.core.data.db.BananaDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Opens each schema from the committed export (app/schemas, a test assets dir) and migrates it
 * to the next. v1 → v2 (P08): the daily_board table, an AutoMigration; the rows already there stay.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), BananaDatabase::class.java)

    @Test
    fun v1_dataSurvivesTheMigrationToTheCurrentSchema() = runBlocking {
        helper.createDatabase(DB, 1).use { db ->
            db.execSQL("INSERT INTO ledger (amount, reason, timeMs) VALUES (2, 'daily_open', 1)")
            db.execSQL("INSERT INTO daily_state (dateIso, boardsCleared, totalMs, completed) VALUES ('2026-12-01', 3, 30000, 1)")
        }
        // Room migrates v1 to the compiled schema and validates its identity hash on open.
        val room = Room.databaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            BananaDatabase::class.java,
            DB,
        ).build()
        try {
            assertEquals(2, room.ledgerDao().balance())
            assertEquals(3, room.dailyStateDao().get("2026-12-01")!!.boardsCleared)
            assertEquals(emptyList<Any>(), room.dailyStateDao().boards("2026-12-01"))
        } finally {
            room.close()
        }
    }

    @Test
    fun v1_validates_andMigratesToV2() {
        helper.createDatabase(DB, 1).close()
        helper.runMigrationsAndValidate(DB, 1, true).close()
        helper.runMigrationsAndValidate(DB, 2, true).use { db ->
            db.execSQL("INSERT INTO daily_board (dateIso, boardIndex, n, cleared, ms) VALUES ('2026-12-01', 0, 5, 1, 4200)")
        }
    }

    private companion object {
        const val DB = "migration-test.db"
    }
}
