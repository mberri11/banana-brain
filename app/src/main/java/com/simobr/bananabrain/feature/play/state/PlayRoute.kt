package com.simobr.bananabrain.feature.play.state

import com.simobr.bananabrain.core.domain.model.Mode
import kotlinx.serialization.Serializable

/**
 * 06–09 (+ 23g Blitz, 23h Reverse): a run of [mode]. [startN] and [seed] are set only by the
 * debug play route (any mode at any N with a fixed seed); a normal run starts at N = 4 with a
 * fresh System.nanoTime() seed per board.
 * Daily Bunch: [mode] DAILY with [dateIso], the local date "Start bunch" was tapped on (or the
 * debug date); its boards come from that date alone.
 */
@Serializable
data class PlayRoute(val mode: Mode, val startN: Int? = null, val seed: Long? = null, val dateIso: String? = null)
