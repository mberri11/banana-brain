package com.simobr.bananabrain.shell

import com.simobr.bananabrain.core.domain.model.Mode
import kotlinx.serialization.Serializable

/**
 * Every destination of the design, type-safe. Screens are `composable` destinations; sheets and
 * dialogs (18, 19, 20b) are `dialog` destinations over the screen below; the play screen draws
 * its own Steal sheet (10), Leave dialog (23d, and the Daily's "Leave the Daily Bunch?"), Game
 * over (11) and Kiki drops his banana (12, in every mode, the Daily included), driven by the run
 * state. Feature routes: feature.play.state.PlayRoute (06–12, the Daily's boards),
 * feature.daily.state.DailyIntroRoute (14), DailyResultRoute (15), DailyDoneRoute (23b),
 * feature.onboarding.state.OnboardingRoute (01), TutorialTapOneRoute (02a), TutorialNextRoute (02b),
 * feature.consent.state.AdsExplainerRoute (03).
 * Not routes: 04 (Google's UMP form over 03), 11c / 23f (ads over 11 / Home), 13 (share card
 * image), 22 (widget), 23a (snackbar), 23c / 23e / 23g–j (states of other routes).
 */
object Routes {
    // 01, 02a, 02b: feature.onboarding.state.OnboardingRoute, TutorialTapOneRoute, TutorialNextRoute.
    // 03 Ads explainer: feature.consent.state.AdsExplainerRoute (04 is Google's UMP form over it).

    /** 05a / 05b / 23c Home, the Play tab. Start destination. */
    @Serializable data object Home

    // 06–12, 23d, 23g–i and the Daily's boards: feature.play.state.PlayRoute (10, 23d, 11 and 12
    // live in that screen; 11c's interstitial check runs when leaving 11).
    // 14, 15, 23b: feature.daily.state.DailyIntroRoute, DailyResultRoute, DailyDoneRoute.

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

    /** "Open-source licences" from 21 (no design frame: the two font licences). */
    @Serializable data object Licences
}
