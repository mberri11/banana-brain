package com.simobr.bananabrain.core.data

import com.simobr.bananabrain.core.data.store.StoredAdState
import com.simobr.bananabrain.core.data.store.StoredSettings
import com.simobr.bananabrain.core.data.store.StoredUnlocks
import com.simobr.bananabrain.core.data.store.Stores
import com.simobr.bananabrain.core.domain.model.AdState
import com.simobr.bananabrain.core.domain.model.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** Typed DataStore with the kotlinx.serialization JSON serializer; plain JVM. */
class DataStoreTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val scopes = mutableListOf<CoroutineScope>()

    @After
    fun tearDown() = scopes.forEach { it.cancel() }

    private fun <T> store(file: File, serializer: KSerializer<T>, default: T) =
        Stores.create(serializer, default, CoroutineScope(Dispatchers.IO + SupervisorJob()).also { scopes += it }) { file }

    @Test
    fun missingFile_givesDefaults_andCreatesNothingUntilAWrite() = runBlocking {
        val file = File(tmp.root, Stores.SETTINGS_FILE)
        val settings = store(file, StoredSettings.serializer(), StoredSettings())
        assertEquals(Settings(sound = true, music = true, haptics = true, colourBlindAssist = false), settings.data.first().toDomain())
        assertFalse(file.exists())
    }

    @Test
    fun roundTrip_survivesANewStoreInstance() = runBlocking {
        val file = File(tmp.root, Stores.AD_STATE_FILE)
        val state = AdState(
            sessionCount = 4, lastInterstitialMs = 10, gameOversSinceInterstitial = 2,
            rewardedDateIso = "2026-12-09", rewardedTodayCount = 3, lastRewardedMs = 20, lastAppOpenMs = 30,
        )
        val first = store(file, StoredAdState.serializer(), StoredAdState())
        first.updateData { StoredAdState(4, 10, 2, "2026-12-09", 3, 20, 30) } // returns once written
        // A second store on the bytes on disk (a copy: one file may only have one active DataStore).
        val copy = file.copyTo(File(tmp.root, "copy_" + Stores.AD_STATE_FILE))
        val second = store(copy, StoredAdState.serializer(), StoredAdState())
        assertEquals(state, second.data.first().toDomain())
    }

    @Test
    fun garbageFile_isReplacedByDefaults_noCrash() = runBlocking {
        for ((name, run) in listOf<Pair<String, suspend (File) -> Unit>>(
            Stores.SETTINGS_FILE to { f ->
                assertEquals(StoredSettings(), store(f, StoredSettings.serializer(), StoredSettings()).data.first())
            },
            Stores.AD_STATE_FILE to { f ->
                assertEquals(StoredAdState(), store(f, StoredAdState.serializer(), StoredAdState()).data.first())
            },
            Stores.UNLOCKS_FILE to { f ->
                assertEquals(StoredUnlocks(), store(f, StoredUnlocks.serializer(), StoredUnlocks()).data.first())
            },
        )) {
            val file = File(tmp.root, name)
            file.writeBytes(byteArrayOf(0x00, 0x7f, 0x13, 0x37) + "{not json".encodeToByteArray())
            run(file)
            // the corrupt file was rewritten with readable defaults
            Json.parseToJsonElement(file.readText())
        }
    }

    @Test
    fun wrongTypes_countAsCorruption() = runBlocking {
        val file = File(tmp.root, Stores.SETTINGS_FILE)
        file.writeText("""{"sound":"loud"}""")
        assertEquals(StoredSettings(), store(file, StoredSettings.serializer(), StoredSettings()).data.first())
    }

    @Test
    fun unknownFields_fromANewerVersion_areIgnored() = runBlocking {
        val file = File(tmp.root, Stores.SETTINGS_FILE)
        file.writeText("""{"sound":false,"music":true,"haptics":true,"colourBlindAssist":true,"future":1}""")
        val s = store(file, StoredSettings.serializer(), StoredSettings()).data.first().toDomain()
        assertFalse(s.sound)
        assertTrue(s.colourBlindAssist)
    }

    @Test
    fun unlocks_storesOnlyTheEquippedOutfit() = runBlocking {
        val file = File(tmp.root, Stores.UNLOCKS_FILE)
        val unlocks = store(file, StoredUnlocks.serializer(), StoredUnlocks())
        assertEquals("default", unlocks.data.first().toDomain("default").equippedOutfit)
        unlocks.updateData { StoredUnlocks("crown") }
        val keys = Json.parseToJsonElement(file.readText()).let { (it as kotlinx.serialization.json.JsonObject).keys }
        assertEquals(setOf("equippedOutfit"), keys)
    }
}
