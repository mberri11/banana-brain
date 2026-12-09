package com.simobr.bananabrain.core.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.dataStoreFile
import androidx.room.Room
import com.simobr.bananabrain.core.data.content.ContentSource
import com.simobr.bananabrain.core.data.db.BananaDatabase
import com.simobr.bananabrain.core.data.store.StoredAdState
import com.simobr.bananabrain.core.data.store.StoredSettings
import com.simobr.bananabrain.core.data.store.StoredUnlocks
import com.simobr.bananabrain.core.data.store.Stores
import com.simobr.bananabrain.core.data.time.DeviceClock
import com.simobr.bananabrain.core.domain.ads.AdPacing
import com.simobr.bananabrain.core.domain.economy.Economy
import com.simobr.bananabrain.core.domain.rules.GameRules
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.time.Clock
import javax.inject.Qualifier
import javax.inject.Singleton

/** Process-wide scope for work that must outlive a screen (session counting, daily bonus). */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class AppScope

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun clock(): Clock = DeviceClock()

    @Provides
    @Singleton
    @AppScope
    fun appScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Provides
    @Singleton
    fun rules(content: ContentSource): GameRules = content.rules

    @Provides
    @Singleton
    fun economy(rules: GameRules, clock: Clock): Economy = Economy(rules.economy, clock)

    @Provides
    @Singleton
    fun adPacing(rules: GameRules, clock: Clock): AdPacing = AdPacing(rules.ads, clock)

    /** No destructive fallback: every schema change ships a Migration. */
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): BananaDatabase =
        Room.databaseBuilder(context, BananaDatabase::class.java, BananaDatabase.NAME).build()

    @Provides
    @Singleton
    fun settingsStore(@ApplicationContext context: Context): DataStore<StoredSettings> =
        Stores.create(StoredSettings.serializer(), StoredSettings(), ioScope()) {
            context.dataStoreFile(Stores.SETTINGS_FILE)
        }

    @Provides
    @Singleton
    fun adStateStore(@ApplicationContext context: Context): DataStore<StoredAdState> =
        Stores.create(StoredAdState.serializer(), StoredAdState(), ioScope()) {
            context.dataStoreFile(Stores.AD_STATE_FILE)
        }

    @Provides
    @Singleton
    fun unlocksStore(@ApplicationContext context: Context): DataStore<StoredUnlocks> =
        Stores.create(StoredUnlocks.serializer(), StoredUnlocks(), ioScope()) {
            context.dataStoreFile(Stores.UNLOCKS_FILE)
        }

    private fun ioScope() = CoroutineScope(Dispatchers.IO + SupervisorJob())
}
