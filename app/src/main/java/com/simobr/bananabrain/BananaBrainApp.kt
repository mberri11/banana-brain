package com.simobr.bananabrain

import android.app.Application
import androidx.lifecycle.ProcessLifecycleOwner
import com.simobr.bananabrain.core.ads.AppOpenAds
import com.simobr.bananabrain.core.ads.admob.AdMobSdk
import com.simobr.bananabrain.core.audio.MusicPlayer
import com.simobr.bananabrain.core.audio.SfxPlayer
import com.simobr.bananabrain.core.data.repo.SessionTracker
import dagger.hilt.android.HiltAndroidApp
import com.simobr.bananabrain.core.data.di.AppScope
import com.simobr.bananabrain.core.data.repo.AdStateRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class BananaBrainApp : Application() {

    @Inject
    lateinit var sessionTracker: SessionTracker

    @Inject
    lateinit var sfx: SfxPlayer

    @Inject
    lateinit var music: MusicPlayer

    @Inject
    lateinit var ads: AdMobSdk

    @Inject
    lateinit var appOpen: AppOpenAds

    @Inject
    lateinit var adState: AdStateRepository

    @Inject
    @AppScope
    lateinit var scope: CoroutineScope

    override fun onCreate() {
        super.onCreate()
        sfx.preload() // every SFX loaded at app start (docs/SOUND.md)
        val process = ProcessLifecycleOwner.get().lifecycle
        // The "Ads" start line once this start's session is counted (debug only: AdLog is a no-op in release).
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            sessionTracker.foregrounds.first()
            ads.logStart(adState.adState.first().sessionCount)
        }
        appOpen.start() // 23f: listens before the first foreground
        process.addObserver(ads) // leaving the app from an ad (23f "right after an ad")
        process.addObserver(sessionTracker)
        process.addObserver(music) // music pauses on ON_STOP
    }
}
