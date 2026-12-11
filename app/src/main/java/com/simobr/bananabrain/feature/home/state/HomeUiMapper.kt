package com.simobr.bananabrain.feature.home.state

import com.simobr.bananabrain.core.designsystem.component.KikiOutfit
import com.simobr.bananabrain.core.domain.daily.DailyRules
import com.simobr.bananabrain.core.domain.economy.Economy
import com.simobr.bananabrain.core.domain.model.DailyState
import com.simobr.bananabrain.core.domain.model.LedgerEntry
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.model.RunResult
import com.simobr.bananabrain.core.domain.rules.GameRules
import com.simobr.bananabrain.core.domain.rules.KIKI_BEAT_SCORE
import com.simobr.bananabrain.core.domain.stats.KikiMood
import java.time.LocalDate

/** Pure: saved data → Home. Balance = ledger SUM; owned modes from unlock_* rows; streak from DailyState. */
object HomeUiMapper {

    /** The chips in design order. Daily is never "selected": its chip opens 14. */
    private val CHIP_ORDER = listOf(Mode.ENDLESS, Mode.DAILY, Mode.BLITZ, Mode.REVERSE)

    fun state(
        ledger: List<LedgerEntry>,
        runs: List<RunResult>,
        daily: List<DailyState>,
        equippedOutfit: String,
        wanted: Mode,
        today: LocalDate,
        rules: GameRules,
        economy: Economy,
    ): HomeUiState {
        val owned = economy.ownedModes(ledger)
        val selected = selectable(wanted, owned)
        val best = runs.filter { it.mode == selected }.maxOfOrNull { it.score }
        return HomeUiState(
            balance = economy.balance(ledger),
            selected = selected,
            best = best,
            mood = KikiMood.of(best),
            kikiLine = KIKI_BEAT_SCORE,
            outfit = KikiOutfit.fromContentId(equippedOutfit),
            streak = DailyRules.currentStreak(DailyRules.playedDates(daily), today),
            chips = CHIP_ORDER.map { mode ->
                val locked = mode !in owned
                ModeChipUi(
                    mode = mode,
                    look = when {
                        locked -> ChipLook.Locked
                        mode == selected -> ChipLook.Selected
                        else -> ChipLook.Default
                    },
                    cost = if (locked) rules.economy.unlockCost[mode] else null,
                )
            },
        )
    }

    /** [wanted] if it can be played from Home (owned, not the Daily), else Endless. */
    fun selectable(wanted: Mode, owned: Set<Mode>): Mode =
        if (wanted != Mode.DAILY && wanted in owned) wanted else Mode.ENDLESS
}
