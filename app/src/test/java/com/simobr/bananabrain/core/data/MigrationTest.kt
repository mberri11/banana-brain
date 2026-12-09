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
 * Opens schema v1 from the committed export (app/schemas, a test assets dir). Every future
 * version adds a Migration and a runMigrationsAndValidate(…) step here.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), BananaDatabase::class.java)

    @Test
    fun v1_opensFromTheExportedSchema_andRoomAcceptsIt() = runBlocking {
        helper.createDatabase(DB, 1).use { db ->
            db.execSQL("INSERT INTO ledger (amount, reason, timeMs) VALUES (2, 'daily_open', 1)")
        }
        // Room validates the file's identity hash against the compiled v1 schema on open.
        val room = Room.databaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            BananaDatabase::class.java,
            DB,
        ).build()
        try {
            assertEquals(2, room.ledgerDao().balance())
        } finally {
            room.close()
        }
    }

    @Test
    fun v1_validates() {
        helper.createDatabase(DB, 1).close()
        helper.runMigrationsAndValidate(DB, 1, true).close()
    }

    private companion object {
        const val DB = "migration-test.db"
    }
}
