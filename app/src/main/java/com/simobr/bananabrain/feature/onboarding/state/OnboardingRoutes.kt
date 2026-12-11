package com.simobr.bananabrain.feature.onboarding.state

import kotlinx.serialization.Serializable

/** 01 Onboarding: the first launch's start route (settings "onboarded" = false). */
@Serializable
data object OnboardingRoute

/** 02a Tutorial – tap 1. [replay]: opened from Settings → Replay tutorial (touches no data). */
@Serializable
data class TutorialTapOneRoute(val replay: Boolean = false)

/** 02b Tutorial – now 2, then 3. Always over 02a. */
@Serializable
data class TutorialNextRoute(val replay: Boolean = false)

/** Where 01 / 02 send the player. */
sealed interface OnboardingNav {
    /** 01 "Show me" → 02a. */
    data object Tutorial : OnboardingNav

    /** 02a tapped 1 → 02b. */
    data object Next : OnboardingNav

    /**
     * Skip, or the tutorial's 1.2 s "You've got it" ended. First launch: onboarded is written,
     * then Home. [replay]: back to Settings, nothing written.
     */
    data class Done(val replay: Boolean) : OnboardingNav
}
