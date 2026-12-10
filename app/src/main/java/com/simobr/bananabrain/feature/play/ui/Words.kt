package com.simobr.bananabrain.feature.play.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.domain.model.Mode

/** "Endless", "Blitz", "Reverse", "Daily Bunch". */
@Composable
fun modeName(mode: Mode): String = stringResource(
    when (mode) {
        Mode.ENDLESS -> R.string.mode_endless
        Mode.DAILY -> R.string.mode_daily
        Mode.BLITZ -> R.string.mode_blitz
        Mode.REVERSE -> R.string.mode_reverse
    },
)

/** Unpaused play time as on 11: "1 min 48 s"; under a minute "48 s". Whole seconds, rounded down. */
@Composable
fun duration(ms: Long): String {
    val totalS = (ms / MS_PER_S).toInt()
    val min = totalS / S_PER_MIN
    val s = totalS % S_PER_MIN
    return if (min > 0) stringResource(R.string.game_over_min_s, min, s) else stringResource(R.string.game_over_s, s)
}

private const val MS_PER_S = 1_000L
private const val S_PER_MIN = 60
