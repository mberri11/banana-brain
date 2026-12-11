package com.simobr.bananabrain.core.domain.stats

import com.simobr.bananabrain.core.domain.daily.DailyRules
import com.simobr.bananabrain.core.domain.model.DailyState
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.model.RunResult
import com.simobr.bananabrain.core.domain.rules.KIKI_BEAT_SCORE
import com.simobr.bananabrain.core.domain.rules.beatsKiki
import java.time.LocalDate

/**
 * One mode's numbers on 16 (the segmented filter): games played, average score, times Kiki was
 * beaten and the histogram of the last [RecordsRules.HISTOGRAM_LAST] scores, bins 0 … 14+.
 */
data class ModeStats(
    val gamesPlayed: Int,
    /** Null when no game was played. */
    val averageScore: Double?,
    val timesBeatKiki: Int,
    /** [RecordsRules.HISTOGRAM_BINS] counts: index = score, the last bin = that score and above. */
    val histogram: List<Int>,
)

/** Everything 16 Records shows. All derived from RunResult + DailyState (LOGIC "Stats"). */
data class Records(
    /** Best per mode: highest score (Daily: most boards cleared); null = never played. */
    val best: Map<Mode, Int?>,
    val perMode: Map<Mode, ModeStats>,
    val streak: Int,
    val bestStreak: Int,
)

/** Pure: saved runs and Daily days → 16's numbers. */
object RecordsRules {
    /** 16 caption: "histogram of the last 50 scores". */
    const val HISTOGRAM_LAST = 50

    /** 16 caption: "x = score 0…14+": 15 bins, the last one holds 14 and above. */
    const val HISTOGRAM_BINS = 15

    /**
     * [runs] newest first (run_result order). [dailyKikiDays] = Daily days whose N ≥ Kiki's line
     * board was cleared (the Daily keeps no run_result rows, so its "beat Kiki" comes from its
     * boards). Times you beat Kiki elsewhere = runs that [beatsKiki] (score ≥ [KIKI_BEAT_SCORE]) in that mode.
     */
    fun records(
        runs: List<RunResult>,
        daily: List<DailyState>,
        dailyKikiDays: Int,
        today: LocalDate,
    ): Records {
        val byMode = runs.groupBy { it.mode }
        val perMode = Mode.entries.associateWith { mode ->
            if (mode == Mode.DAILY) {
                val newestFirst = daily.sortedByDescending { it.dateIso }
                stats(newestFirst.map { it.boardsCleared }, dailyKikiDays)
            } else {
                val scores = byMode[mode].orEmpty().map { it.score }
                stats(scores, scores.count(::beatsKiki))
            }
        }
        val best = Mode.entries.associateWith { mode ->
            if (mode == Mode.DAILY) daily.maxOfOrNull { it.boardsCleared } else byMode[mode]?.maxOf { it.score }
        }
        val played = DailyRules.playedDates(daily)
        return Records(
            best = best,
            perMode = perMode,
            streak = DailyRules.currentStreak(played, today),
            bestStreak = DailyRules.bestStreak(played),
        )
    }

    /** [scores] newest first. */
    private fun stats(scores: List<Int>, beatKiki: Int): ModeStats = ModeStats(
        gamesPlayed = scores.size,
        averageScore = if (scores.isEmpty()) null else scores.average(),
        timesBeatKiki = beatKiki,
        histogram = histogram(scores.take(HISTOGRAM_LAST)),
    )

    fun histogram(scores: List<Int>): List<Int> {
        val bins = IntArray(HISTOGRAM_BINS)
        scores.forEach { bins[it.coerceIn(0, HISTOGRAM_BINS - 1)]++ }
        return bins.toList()
    }
}

/** 05 Kiki's mood for the selected mode (05b "Mood rule"). */
enum class KikiMood {
    /** No game in this mode yet: Taunt, "Bet you can't reach 9." (23c). */
    FirstTime,

    /** best < 9: Taunt, "Nine is my number. Yours is {best}." */
    Taunt,

    /** best = 9: Nervous, "Tied. For now." */
    Tied,

    /** best > 9: Grumpy face, "Lucky. Do it again." */
    Grumpy,
    ;

    companion object {
        fun of(best: Int?): KikiMood = when {
            best == null -> FirstTime
            best < KIKI_BEAT_SCORE -> Taunt
            best == KIKI_BEAT_SCORE -> Tied
            else -> Grumpy
        }
    }
}
