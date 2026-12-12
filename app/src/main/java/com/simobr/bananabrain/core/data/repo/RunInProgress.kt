package com.simobr.bananabrain.core.data.repo

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Whether a run (Endless / Blitz / Reverse or the Daily's boards) is under way: set by the play
 * screen from its first board until the run is saved. The app-open ad reads it (23f "never when
 * resuming mid-game"). In memory only: a killed process has no run to resume.
 */
@Singleton
class RunInProgress @Inject constructor() {
    private val owners = mutableSetOf<Any>()
    private val runs = MutableStateFlow(false)

    val active: StateFlow<Boolean> = runs.asStateFlow()

    val isActive: Boolean get() = runs.value

    /** A play screen's run started ([started] = true) or ended / the screen went away. */
    fun set(owner: Any, started: Boolean) {
        synchronized(owners) {
            if (started) owners.add(owner) else owners.remove(owner)
            runs.value = owners.isNotEmpty()
        }
    }
}
