package com.simobr.bananabrain.feature.daily.state

import kotlinx.serialization.Serializable

// The Daily Bunch destinations. [dateIso] null = today (local date); the debug route sets one.

/** 14 Daily Bunch intro. A date already played goes to 23b instead. */
@Serializable
data class DailyIntroRoute(val dateIso: String? = null)

/** 15 result + streak of the bunch of [dateIso], right after its last board (or 12). */
@Serializable
data class DailyResultRoute(val dateIso: String)

/** 23b the day's bunch is played (finished, or left / killed mid-way). A date not played goes to 14. */
@Serializable
data class DailyDoneRoute(val dateIso: String? = null)
