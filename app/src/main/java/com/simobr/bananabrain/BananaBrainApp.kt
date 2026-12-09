package com.simobr.bananabrain

import android.app.Application
import androidx.lifecycle.ProcessLifecycleOwner
import com.simobr.bananabrain.core.data.repo.SessionTracker
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class BananaBrainApp : Application() {

    @Inject
    lateinit var sessionTracker: SessionTracker

    override fun onCreate() {
        super.onCreate()
        ProcessLifecycleOwner.get().lifecycle.addObserver(sessionTracker)
    }
}
