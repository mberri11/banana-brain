package com.simobr.bananabrain.feature.home.state

import androidx.compose.runtime.Immutable
import com.simobr.bananabrain.core.designsystem.component.KikiOutfit
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.stats.KikiMood

/** How a mode chip looks on Home. */
enum class ChipLook { Selected, Default, Locked }

/** One mode chip: Endless / Daily Bunch / Blitz / Reverse; [cost] = unlock price while locked. */
@Immutable
data class ModeChipUi(val mode: Mode, val look: ChipLook, val cost: Int?)

/**
 * 05a / 05b / 23c. Mood and "Your best" follow [selected]; [best] null = no game in that mode
 * yet ("–", "Bet you can't reach 9."). [streak] 0 → the Daily chip says "New".
 */
@Immutable
data class HomeUiState(
    val balance: Int,
    val selected: Mode,
    val best: Int?,
    val mood: KikiMood,
    val kikiLine: Int,
    val outfit: KikiOutfit,
    val streak: Int,
    val chips: List<ModeChipUi>,
)
