package com.simobr.bananabrain

import android.app.Application
import androidx.lifecycle.ProcessLifecycleOwner
import com.simobr.bananabrain.core.audio.MusicPlayer
import com.simobr.bananabrain.core.audio.SfxPlayer
import com.simobr.bananabrain.core.data.repo.SessionTracker
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class BananaBrainApp : Application() {

    @Inject
    lateinit var sessionTracker: SessionTracker

    @Inject
    lateinit var sfx: SfxPlayer

    @Inject
    lateinit var music: MusicPlayer

    override fun onCreate() {
        super.onCreate()
        sfx.preload() // every SFX loaded at app start (docs/SOUND.md)
        val process = ProcessLifecycleOwner.get().lifecycle
        process.addObserver(sessionTracker)
        process.addObserver(music) // music pauses on ON_STOP
    }
}
