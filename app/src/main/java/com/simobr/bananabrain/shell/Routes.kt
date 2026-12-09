package com.simobr.bananabrain.shell

import com.simobr.bananabrain.core.domain.model.Mode
import kotlinx.serialization.Serializable

/**
 * Every destination of the design, type-safe. Screens are `composable` destinations; sheets and
 * dialogs (10, 18, 19, 20b, 23d, leave-daily) are `dialog` destinations over the screen below.
 * Not routes: 04 (Google's UMP form over 03), 11c / 23f (ads over 11 / Home), 13 (share card
 * image), 22 (widget), 23a (snackbar), 23c / 23e / 23g–j (states of other routes).
 */
object Routes {
    /** 01 Onboarding. */
    @Serializable data object Onboarding

    /** 02a Tutorial – tap 1. */
    @Serializable data object TutorialTap1

    /** 02b Tutorial – now 2, then 3. */
    @Serializable data object TutorialNext

    /** 03 Ads explainer (04 UMP form is drawn over it by Google). */
    @Serializable data object AdsExplainer

    /** 05a / 05b / 23c Home, the Play tab. Start destination. */
    @Serializable data object Home

    /** 06–09 (+ 23g Blitz, 23h Reverse, 23i colour-blind) a run of [mode]. */
    @Serializable data class Play(val mode: Mode)

    /** 10 Steal his banana sheet (over Play). */
    @Serializable data object StealSheet

    /** 23d Leave this run? (over Play). */
    @Serializable data object LeaveRun

    /** 11a / 11b Game over (11c interstitial is shown when leaving it). */
    @Serializable data class GameOver(val mode: Mode)

    /** 12 Kiki drops his banana. */
    @Serializable data class KikiDrops(val mode: Mode)

    /** 14 Daily Bunch intro. */
    @Serializable data object DailyIntro

    /** Daily Bunch in progress (its boards use the play screen design). */
    @Serializable data object DailyPlay

    /** Leave the Daily Bunch? (over DailyPlay). */
    @Serializable data object LeaveDaily

    /** 15 Daily Bunch result. */
    @Serializable data object DailyResult

    /** 23b Daily already played. */
    @Serializable data object DailyDone

    /** 16 Records (tab). */
    @Serializable data object Records

    /** 17 Closet (tab). */
    @Serializable data object Closet

    /** 18 Peels sheet. */
    @Serializable data object PeelsSheet

    /** 19a / 19b Mode unlock dialog. */
    @Serializable data class ModeUnlock(val mode: Mode)

    /** 20a Settings. */
    @Serializable data object Settings

    /** 20b Reset progress confirm (over Settings). */
    @Serializable data object ResetConfirm

    /** 21 About / privacy. */
    @Serializable data object About
}
