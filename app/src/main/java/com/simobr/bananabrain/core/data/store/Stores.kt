package com.simobr.bananabrain.core.data.store

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import com.simobr.bananabrain.core.domain.model.AdState
import com.simobr.bananabrain.core.domain.model.Settings
import com.simobr.bananabrain.core.domain.model.Unlocks
import kotlinx.coroutines.CoroutineScope
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.File
import java.io.InputStream
import java.io.OutputStream

// On-disk shapes of the three DataStore files. Field names = docs/LOGIC.md "Data shapes".
// Kept apart from the domain models so a domain rename never breaks a saved file.

@Serializable
data class StoredSettings(
    val sound: Boolean = DEFAULT_SETTINGS.sound,
    val music: Boolean = DEFAULT_SETTINGS.music,
    val haptics: Boolean = DEFAULT_SETTINGS.haptics,
    val colourBlindAssist: Boolean = DEFAULT_SETTINGS.colourBlindAssist,
    /**
     * First-launch gate (P11; LOGIC has no flag of its own): false → 01 → 02a → 02b → Home;
     * true → Home. Set when the tutorial finishes or on Skip. A setting, so Reset progress keeps it.
     */
    val onboarded: Boolean = false,
) {
    fun toDomain() = Settings(sound, music, haptics, colourBlindAssist)

    /** The four switches of [s]; everything else in the file (onboarded) is kept. */
    fun with(s: Settings) = copy(sound = s.sound, music = s.music, haptics = s.haptics, colourBlindAssist = s.colourBlindAssist)
}

private val DEFAULT_SETTINGS = Settings()

@Serializable
data class StoredAdState(
    val sessionCount: Int = 0,
    val lastInterstitialMs: Long? = null,
    val gameOversSinceInterstitial: Int = 0,
    val rewardedDateIso: String? = null,
    val rewardedTodayCount: Int = 0,
    val lastRewardedMs: Long? = null,
    val lastAppOpenMs: Long? = null,
) {
    fun toDomain() = AdState(
        sessionCount, lastInterstitialMs, gameOversSinceInterstitial,
        rewardedDateIso, rewardedTodayCount, lastRewardedMs, lastAppOpenMs,
    )
}

fun AdState.toStored() = StoredAdState(
    sessionCount, lastInterstitialMs, gameOversSinceInterstitial,
    rewardedDateIso, rewardedTodayCount, lastRewardedMs, lastAppOpenMs,
)

/** Only the equipped outfit; null = the default outfit from content. */
@Serializable
data class StoredUnlocks(val equippedOutfit: String? = null) {
    fun toDomain(defaultOutfitId: String) = Unlocks(equippedOutfit ?: defaultOutfitId)
}

/** JSON file serializer. Unreadable bytes → CorruptionException → the store's corruption handler. */
class JsonFileSerializer<T>(
    private val serializer: KSerializer<T>,
    override val defaultValue: T,
) : Serializer<T> {
    override suspend fun readFrom(input: InputStream): T = try {
        JSON.decodeFromString(serializer, input.readBytes().decodeToString())
    } catch (e: SerializationException) {
        throw CorruptionException("Cannot read ${serializer.descriptor.serialName}", e)
    } catch (e: IllegalArgumentException) {
        throw CorruptionException("Cannot read ${serializer.descriptor.serialName}", e)
    }

    override suspend fun writeTo(t: T, output: OutputStream) {
        output.write(JSON.encodeToString(serializer, t).encodeToByteArray())
    }

    private companion object {
        val JSON = Json {
            ignoreUnknownKeys = true // a newer app version may add fields
            encodeDefaults = true
        }
    }
}

object Stores {
    const val SETTINGS_FILE = "settings.json"
    const val AD_STATE_FILE = "ad_state.json"
    const val UNLOCKS_FILE = "unlocks.json"

    /** A corrupt file is replaced by the defaults instead of crashing the app. */
    fun <T> create(
        serializer: KSerializer<T>,
        defaultValue: T,
        scope: CoroutineScope,
        produceFile: () -> File,
    ): DataStore<T> = DataStoreFactory.create(
        serializer = JsonFileSerializer(serializer, defaultValue),
        corruptionHandler = ReplaceFileCorruptionHandler { defaultValue },
        scope = scope,
        produceFile = produceFile,
    )
}
