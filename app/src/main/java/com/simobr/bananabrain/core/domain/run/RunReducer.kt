package com.simobr.bananabrain.core.domain.run

import com.simobr.bananabrain.core.domain.board.Boards
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.model.RunResult
import com.simobr.bananabrain.core.domain.rules.RunRules
import com.simobr.bananabrain.core.domain.run.RunEffect.BoardDealt
import com.simobr.bananabrain.core.domain.run.RunEffect.Haptic

/**
 * The Endless state machine of docs/LOGIC.md (Blitz and Reverse share it). Pure: the next state
 * depends only on the state, the event, the rules and the seeds handed out by [seeds].
 * Time enters only through [RunEvent.Tick].
 */
class RunReducer(private val rules: RunRules, private val seeds: SeedSource) {

    fun start(
        mode: Mode,
        previousBest: Int,
        kikiBeatenBefore: Boolean,
        startN: Int = rules.startN,
    ): RunStep {
        require(mode != Mode.DAILY) { "Daily Bunch is not an Endless-style run" }
        require(startN in 1..rules.nMax) { "startN must be 1..${rules.nMax}, was $startN" }
        val blank = RunState(
            mode = mode,
            phase = Phase.MEMORIZE,
            n = startN,
            lives = rules.lives,
            score = 0,
            previousBest = previousBest,
            kikiBeatenBefore = kikiBeatenBefore,
            kikiBeatenThisRun = false,
            seed = 0L,
            board = emptyList(),
            peeled = emptySet(),
            expected = 0,
            timerTotalMs = 0L,
            timerLeftMs = 0L,
            phaseElapsedMs = 0L,
            paused = false,
            stealSheetOpen = false,
            stealRevealLeftMs = 0L,
            stealUsedThisLevel = false,
            secondChanceUsed = false,
            failCause = null,
            wrongTile = null,
            durationMs = 0L,
            ended = false,
        )
        return deal(blank, startN)
    }

    /** True on the first board's MEMORIZE of a fresh run: Back leaves without the 23d dialog. */
    fun nothingToLose(s: RunState): Boolean =
        s.phase == Phase.MEMORIZE && s.score == 0 && s.lives == rules.lives && !s.secondChanceUsed

    fun reduce(s: RunState, event: RunEvent): RunStep {
        if (s.ended) return RunStep(s)
        if (s.paused && event !is RunEvent.Resume && event !is RunEvent.Leave) return RunStep(s)
        return when (event) {
            is RunEvent.TapTile -> tap(s, event.number)
            is RunEvent.Tick -> tick(s, event.deltaMs)
            RunEvent.OpenSteal -> openSteal(s)
            RunEvent.CloseSteal -> if (s.stealSheetOpen) RunStep(s.copy(stealSheetOpen = false)) else RunStep(s)
            RunEvent.UseSteal -> useSteal(s)
            RunEvent.SecondChance -> secondChance(s)
            RunEvent.KeepGoing -> if (s.phase == Phase.KIKI_DROPS) nextLevel(s) else RunStep(s)
            // 12 runs no timer: nothing to pause (its Back is Keep going).
            RunEvent.Pause -> if (s.phase in IN_RUN && s.phase != Phase.KIKI_DROPS && !s.paused) RunStep(s.copy(paused = true)) else RunStep(s)
            RunEvent.Resume -> if (s.paused) RunStep(s.copy(paused = false)) else RunStep(s)
            is RunEvent.Finish -> if (s.phase == Phase.GAME_OVER) end(s, event.dateIso) else RunStep(s)
            is RunEvent.Leave -> leave(s, event.dateIso)
        }
    }

    // ---- taps -------------------------------------------------------------------------------

    private fun tap(s: RunState, number: Int): RunStep {
        if (s.board.none { it.number == number }) return RunStep(s)
        return when (s.phase) {
            Phase.MEMORIZE -> {
                // Blitz has no "tap 1 to start"; elsewhere only the start tile does anything.
                if (s.mode == Mode.BLITZ || number != startNumber(s)) return RunStep(s)
                val started = startRecall(s, peeled = setOf(number), expected = following(s, number))
                RunStep(started.state, listOf(RunEffect.Peeled(number)) + started.effects)
            }
            Phase.RECALL -> recallTap(s, number)
            else -> RunStep(s) // input locked
        }
    }

    private fun recallTap(s: RunState, number: Int): RunStep {
        if (s.stealSheetOpen || s.stealRevealing || number in s.peeled) return RunStep(s)
        if (number != s.expected) return fail(s, FailCause.WRONG_TAP, number)
        val peeled = s.peeled + number
        val effects = listOf(RunEffect.Peeled(number), Haptic(HapticKind.TICK))
        if (peeled.size < s.n) {
            return RunStep(s.copy(peeled = peeled, expected = following(s, number)), effects)
        }
        val cleared = s.copy(
            phase = Phase.LEVEL_CLEAR,
            peeled = peeled,
            score = maxOf(s.score, s.n),
            phaseElapsedMs = 0L,
        )
        return RunStep(cleared, effects + RunEffect.LevelCleared(s.n))
    }

    // ---- time -------------------------------------------------------------------------------

    private fun tick(s: RunState, deltaMs: Long): RunStep {
        if (deltaMs <= 0L) return RunStep(s)
        val counting = s.phase != Phase.GAME_OVER && s.phase != Phase.KIKI_DROPS
        return advance(if (counting) s.copy(durationMs = s.durationMs + deltaMs) else s, deltaMs)
    }

    /** Moves the phase clocks by [deltaMs]; time left over after a transition carries into the next phase. */
    private fun advance(s: RunState, deltaMs: Long): RunStep {
        if (deltaMs <= 0L) return RunStep(s)
        return when (s.phase) {
            Phase.MEMORIZE -> {
                if (s.mode != Mode.BLITZ) return RunStep(s)
                timed(s, deltaMs, rules.blitzFlashMs) { startRecall(it, peeled = emptySet(), expected = startNumber(it)) }
            }
            Phase.RECALL -> recallTick(s, deltaMs)
            Phase.LEVEL_CLEAR -> timed(s, deltaMs, rules.levelClearMs, ::afterLevelClear)
            Phase.FAIL_REVEAL -> timed(s, deltaMs, rules.failRevealMs, ::afterFailReveal)
            Phase.KIKI_DROPS, Phase.GAME_OVER -> RunStep(s)
        }
    }

    private inline fun timed(s: RunState, deltaMs: Long, lengthMs: Long, onEnd: (RunState) -> RunStep): RunStep {
        val elapsed = s.phaseElapsedMs + deltaMs
        if (elapsed < lengthMs) return RunStep(s.copy(phaseElapsedMs = elapsed))
        val next = onEnd(s)
        val rest = advance(next.state, elapsed - lengthMs)
        return RunStep(rest.state, next.effects + rest.effects)
    }

    private fun recallTick(s: RunState, deltaMs: Long): RunStep {
        if (s.stealSheetOpen) return RunStep(s) // Kiki stops eating while the sheet is open
        var st = s
        var d = deltaMs
        if (st.stealRevealing) { // the timer resumes after the 0.8 s reveal
            val used = minOf(d, st.stealRevealLeftMs)
            st = st.copy(stealRevealLeftMs = st.stealRevealLeftMs - used)
            d -= used
            if (d == 0L) return RunStep(st)
        }
        val before = st.timerLeftMs
        val after = maxOf(0L, before - d)
        val effects = mutableListOf<RunEffect>()
        for (second in rules.tickLastSeconds downTo 1) { // last 3 s: tick each second
            val mark = second * MS_PER_S
            if (before > mark && after <= mark) effects += Haptic(HapticKind.TICK)
        }
        st = st.copy(timerLeftMs = after)
        if (after > 0L) return RunStep(st, effects)
        val failed = fail(st, FailCause.TIME_UP, wrongTile = null)
        return RunStep(failed.state, effects + failed.effects)
    }

    // ---- transitions ------------------------------------------------------------------------

    private fun startRecall(s: RunState, peeled: Set<Int>, expected: Int): RunStep = RunStep(
        s.copy(
            phase = Phase.RECALL,
            peeled = peeled,
            expected = expected,
            timerTotalMs = rules.recallMs(s.n),
            timerLeftMs = rules.recallMs(s.n),
            phaseElapsedMs = 0L,
        ),
        listOf(RunEffect.TimerStarted, Haptic(HapticKind.TICK)),
    )

    private fun fail(s: RunState, cause: FailCause, wrongTile: Int?): RunStep {
        val failed = s.copy(
            phase = Phase.FAIL_REVEAL,
            lives = s.lives - 1,
            failCause = cause,
            wrongTile = wrongTile,
            phaseElapsedMs = 0L,
            stealSheetOpen = false,
            stealRevealLeftMs = 0L,
        )
        val first = if (cause == FailCause.WRONG_TAP) RunEffect.Splat(wrongTile!!) else RunEffect.TimeUp
        return RunStep(failed, listOf(first, Haptic(HapticKind.HEAVY), RunEffect.LifeLost))
    }

    private fun afterFailReveal(s: RunState): RunStep {
        if (s.lives > 0) { // SAME N, new layout
            val dealt = deal(s, s.n)
            return RunStep(dealt.state, listOf(RunEffect.KikiLaughs) + dealt.effects)
        }
        return RunStep(
            s.copy(phase = Phase.GAME_OVER, phaseElapsedMs = 0L),
            listOf(Haptic(HapticKind.HEAVY), RunEffect.GameOver),
        )
    }

    private fun afterLevelClear(s: RunState): RunStep {
        if (s.n == rules.kikiLine && !s.kikiBeatenBefore && !s.kikiBeatenThisRun) {
            return RunStep(
                s.copy(phase = Phase.KIKI_DROPS, phaseElapsedMs = 0L, kikiBeatenThisRun = true),
                listOf(RunEffect.KikiDrops(s.mode), Haptic(HapticKind.HEAVY)),
            )
        }
        val next = nextLevel(s)
        return RunStep(next.state, listOf(Haptic(HapticKind.DOUBLE_TICK)) + next.effects)
    }

    /** N + 1 (clearing the cap replays the cap), new layout, Steal his banana resets. */
    private fun nextLevel(s: RunState): RunStep =
        deal(s.copy(stealUsedThisLevel = false), minOf(s.n + 1, rules.nMax))

    private fun deal(s: RunState, n: Int): RunStep {
        val seed = seeds.nextSeed()
        val dealt = s.copy(
            phase = Phase.MEMORIZE,
            n = n,
            seed = seed,
            board = Boards.seeded(seed, n),
            peeled = emptySet(),
            expected = if (s.mode == Mode.REVERSE) n else 1,
            timerTotalMs = rules.recallMs(n),
            timerLeftMs = rules.recallMs(n),
            phaseElapsedMs = 0L,
            stealSheetOpen = false,
            stealRevealLeftMs = 0L,
            failCause = null,
            wrongTile = null,
        )
        return RunStep(dealt, listOf(BoardDealt(seed)))
    }

    // ---- power-ups --------------------------------------------------------------------------

    private fun openSteal(s: RunState): RunStep {
        val allowed = s.phase == Phase.RECALL && s.mode != Mode.DAILY && !s.stealUsedThisLevel &&
            !s.stealSheetOpen && !s.stealRevealing
        return if (allowed) RunStep(s.copy(stealSheetOpen = true)) else RunStep(s)
    }

    private fun useSteal(s: RunState): RunStep {
        if (!s.stealSheetOpen || s.phase != Phase.RECALL) return RunStep(s)
        return RunStep(
            s.copy(stealSheetOpen = false, stealUsedThisLevel = true, stealRevealLeftMs = rules.stealRevealMs),
            listOf(RunEffect.StealRevealed, Haptic(HapticKind.DOUBLE_TICK)),
        )
    }

    private fun secondChance(s: RunState): RunStep {
        if (s.phase != Phase.GAME_OVER || s.secondChanceUsed || s.mode == Mode.DAILY) return RunStep(s)
        return deal(s.copy(lives = rules.secondChanceLives, secondChanceUsed = true), s.n)
    }

    // ---- ending -----------------------------------------------------------------------------

    private fun leave(s: RunState, dateIso: String): RunStep {
        if (s.phase !in IN_RUN) return RunStep(s)
        if (nothingToLose(s)) return RunStep(s.copy(ended = true, paused = false))
        return end(s.copy(paused = false), dateIso)
    }

    private fun end(s: RunState, dateIso: String): RunStep {
        val result = RunResult(
            mode = s.mode,
            score = s.score,
            durationMs = s.durationMs,
            livesLeft = s.lives,
            dateIso = dateIso,
        )
        val end = RunEnd(result, newBest = s.isNewBest, firstKikiWin = s.kikiBeatenThisRun)
        return RunStep(s.copy(ended = true), listOf(RunEffect.RunEnded(end), RunEffect.InterstitialCheck(s.mode)))
    }

    private fun startNumber(s: RunState): Int = if (s.mode == Mode.REVERSE) s.n else 1

    private fun following(s: RunState, number: Int): Int = if (s.mode == Mode.REVERSE) number - 1 else number + 1

    private companion object {
        const val MS_PER_S = 1_000L
        val IN_RUN = setOf(Phase.MEMORIZE, Phase.RECALL, Phase.LEVEL_CLEAR, Phase.KIKI_DROPS, Phase.FAIL_REVEAL)
    }
}
