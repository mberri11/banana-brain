package com.simobr.bananabrain.core.ads

import com.simobr.bananabrain.core.data.di.AppScope
import com.simobr.bananabrain.core.data.repo.AdStateRepository
import com.simobr.bananabrain.core.data.repo.Foreground
import com.simobr.bananabrain.core.data.repo.OnboardingRepository
import com.simobr.bananabrain.core.data.repo.RunInProgress
import com.simobr.bananabrain.core.data.repo.SessionTracker
import com.simobr.bananabrain.core.domain.ads.AdPacing
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 23f: on every app foreground (cold start included), after [SessionTracker] wrote the session,
 * the app-open ad shows over whatever is on screen only if [AdGate] allows it. Started once from
 * the Application.
 */
@Singleton
class AppOpenAds @Inject constructor(
    private val sessions: SessionTracker,
    private val adState: AdStateRepository,
    private val pacing: AdPacing,
    private val gate: AdGate,
    private val sdk: AdSdk,
    private val onboarding: OnboardingRepository,
    private val run: RunInProgress,
    private val log: AdLog,
    @AppScope private val scope: CoroutineScope,
) {
    fun start() {
        // Subscribed before start() returns: the cold start's foreground is never missed.
        scope.launch(start = CoroutineStart.UNDISPATCHED) { sessions.foregrounds.collect { onForeground(it) } }
    }

    suspend fun onForeground(foreground: Foreground): Boolean {
        val state = adState.adState.first()
        val afterAd = sdk.consumeLeftAppFromAd()
        val decision = gate.appOpen(state, sdk.context(onboarding), run.isActive, afterAd, sdk.appOpenLoadedAtMs())
        log.d("show app-open: ${decision.describe()} (session ${state.sessionCount}, new session = ${foreground.newSession})")
        if (decision != AdDecision.Allowed) return false
        val shown = withContext(Dispatchers.Main.immediate) { sdk.showAppOpen() }
        if (shown) adState.update(pacing::onAppOpenShown)
        return shown
    }
}
