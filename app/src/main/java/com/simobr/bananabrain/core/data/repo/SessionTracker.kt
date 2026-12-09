package com.simobr.bananabrain.core.data.repo

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.simobr.bananabrain.core.data.di.AppScope
import com.simobr.bananabrain.core.domain.ads.AdPacing
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Observes ProcessLifecycleOwner. Session = cold start, or foreground after ≥ 30 min in
 * background (AdPacing.isNewSession): AdState.sessionCount += 1. Every foreground also grants the
 * daily_open bonus if today's is not in the ledger yet (idempotent).
 */
@Singleton
class SessionTracker @Inject constructor(
    private val pacing: AdPacing,
    private val adState: AdStateRepository,
    private val ledger: LedgerRepository,
    private val clock: Clock,
    @AppScope private val scope: CoroutineScope,
) : DefaultLifecycleObserver {

    /** Null until the app first goes to the background: the first start is the cold start. */
    @Volatile
    private var backgroundedAtMs: Long? = null

    override fun onStart(owner: LifecycleOwner) {
        scope.launch { onForeground() }
    }

    override fun onStop(owner: LifecycleOwner) {
        onBackground()
    }

    fun onBackground() {
        backgroundedAtMs = clock.millis()
    }

    /** Returns true when this foreground started a new session. */
    suspend fun onForeground(): Boolean {
        val newSession = pacing.isNewSession(backgroundedAtMs)
        if (newSession) adState.update(pacing::onSessionStart)
        ledger.grantDailyOpenIfDue()
        return newSession
    }
}
