package com.simobr.bananabrain.core.domain.run

import com.simobr.bananabrain.core.domain.board.Boards
import com.simobr.bananabrain.core.domain.board.Tile
import com.simobr.bananabrain.core.domain.daily.DailyBoard
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.model.RunResult
import com.simobr.bananabrain.core.domain.rng.fnv1a64
import com.simobr.bananabrain.core.domain.rules.KIKI_BEAT_SCORE
import com.simobr.bananabrain.core.domain.rules.RunRules
import com.simobr.bananabrain.core.domain.run.RunEffect.BoardDealt
import com.simobr.bananabrain.core.domain.run.RunEffect.Haptic

/**
 * The Endless state machine of docs/LOGIC.md (Blitz and Reverse share it), and the Daily Bunch
 * on the same states ([startDaily]). Pure: the next state depends only on the state, the event,
 * the rules and the seeds handed out by [seeds]. Time enters only through [RunEvent.Tick].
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
        return deal(blank(mode, startN, rules.lives, previousBest, kikiBeatenBefore, daily = null), startN)
    }

    /**
     * Daily Bunch of [dateIso] (LOGIC "DAILY BUNCH"): the boards N = 5, 6, 7, 8, 9 from one
     * SplitMix64(fnv1a64(dateIso)), 1 life per board, no power-ups, no second chance. A failed
     * board is missed and the next one starts; all 5 are always played. MEMORIZE / RECALL / timer
     * as Endless. [kikiBeatenBefore]: beat_kiki_daily is in the ledger (12 never shows again).
     */
    fun startDaily(dateIso: String, kikiBeatenBefore: Boolean): RunStep {
        val boards = Boards.daily(dateIso, rules.dailyBoards)
        val daily = DailyRun(dateIso = dateIso, boards = boards, index = 0, played = emptyList())
        val first = boards.first().size
        return dealDaily(blank(Mode.DAILY, first, rules.dailyLivesPerBoard, 0, kikiBeatenBefore, daily), 0)
    }

    private fun blank(mode: Mode, n: Int, lives: Int, previousBest: Int, kikiBeatenBefore: Boolean, daily: DailyRun?) =
        RunState(
            mode = mode,
            phase = Phase.MEMORIZE,
            n = n,
            lives = lives,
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
            daily = daily,
        )

    /**
     * True on the first board's MEMORIZE of a fresh run: Back leaves without the 23d dialog.
     * Never in the Daily: it counts as played from its start (LOGIC Back "confirm leave").
     */
    fun nothingToLose(s: RunState): Boolean =
        s.daily == null && s.phase == Phase.MEMORIZE && s.score == 0 && s.lives == rules.lives && !s.secondChanceUsed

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
            RunEvent.KeepGoing -> if (s.phase == Phase.KIKI_DROPS) afterKikiDrops(s) else RunStep(s)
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
        val played = boardPlayed(cleared, cleared = true)
        return RunStep(played.state, effects + RunEffect.LevelCleared(s.n) + played.effects)
    }

    /** Daily: the board just ended joins the played list and is saved (one effect per board). */
    private fun boardPlayed(s: RunState, cleared: Boolean): RunStep {
        val d = s.daily ?: return RunStep(s)
        val board = DailyBoard(index = d.index, n = s.n, cleared = cleared, ms = s.timerTotalMs - s.timerLeftMs)
        return RunStep(
            s.copy(daily = d.copy(played = d.played + board)),
            listOf(RunEffect.DailyBoardPlayed(d.dateIso, board)),
        )
    }

    // ---- time -------------------------------------------------------------------------------

    private fun tick(s: RunState, deltaMs: Long): RunStep {
        if (deltaMs <= 0L) return RunStep(s)
        val counting = s.phase != Phase.GAME_OVER && s.phase != Phase.KIKI_DROPS && s.phase != Phase.BUNCH_DONE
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
            Phase.KIKI_DROPS, Phase.GAME_OVER, Phase.BUNCH_DONE -> RunStep(s)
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
        val played = boardPlayed(failed, cleared = false)
        return RunStep(played.state, listOf(first, Haptic(HapticKind.HEAVY), RunEffect.LifeLost) + played.effects)
    }

    private fun afterFailReveal(s: RunState): RunStep {
        if (s.daily != null) { // missed: Kiki laughs, the next board starts (or the bunch is done)
            val next = nextDailyBoard(s)
            return RunStep(next.state, listOf(RunEffect.KikiLaughs) + next.effects)
        }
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
        if (s.n == KIKI_BEAT_SCORE && !s.kikiBeatenBefore && !s.kikiBeatenThisRun) {
            return RunStep(
                s.copy(phase = Phase.KIKI_DROPS, phaseElapsedMs = 0L, kikiBeatenThisRun = true),
                listOf(RunEffect.KikiDrops(s.mode), Haptic(HapticKind.HEAVY)),
            )
        }
        if (s.daily?.isLastBoard == true) return bunchDone(s) // no next board: no double tick
        val next = if (s.daily != null) nextDailyBoard(s) else nextLevel(s)
        return RunStep(next.state, listOf(Haptic(HapticKind.DOUBLE_TICK)) + next.effects)
    }

    /** 12 "Keep going": Endless-style runs go on at N = 10; the Daily's 12 follows board 5, then 15. */
    private fun afterKikiDrops(s: RunState): RunStep = if (s.daily != null) nextDailyBoard(s) else nextLevel(s)

    /** Daily: the next board of the date (1 life again), or BUNCH_DONE after the 5th. */
    private fun nextDailyBoard(s: RunState): RunStep {
        val d = s.daily ?: return RunStep(s)
        return if (d.isLastBoard) bunchDone(s) else dealDaily(s, d.index + 1)
    }

    private fun bunchDone(s: RunState): RunStep {
        val d = s.daily ?: return RunStep(s)
        return RunStep(
            s.copy(phase = Phase.BUNCH_DONE, phaseElapsedMs = 0L, ended = true),
            listOf(RunEffect.BunchDone(d.dateIso)),
        )
    }

    private fun dealDaily(s: RunState, index: Int): RunStep {
        val d = requireNotNull(s.daily)
        val board: List<Tile> = d.boards[index]
        // A deal identity, not an RNG seed: every board of the date comes from one SplitMix64.
        val seed = fnv1a64(d.dateIso) + index
        val dealt = fresh(s, board.size, seed, board).copy(lives = rules.dailyLivesPerBoard, daily = d.copy(index = index))
        return RunStep(dealt, listOf(BoardDealt(seed)))
    }

    /** N + 1 (clearing the cap replays the cap), new layout, Steal his banana resets. */
    private fun nextLevel(s: RunState): RunStep =
        deal(s.copy(stealUsedThisLevel = false), minOf(s.n + 1, rules.nMax))

    private fun deal(s: RunState, n: Int): RunStep {
        val seed = seeds.nextSeed()
        return RunStep(fresh(s, n, seed, Boards.seeded(seed, n)), listOf(BoardDealt(seed)))
    }

    /** A new layout in MEMORIZE: nothing peeled, the timer full, no sheet, no reveal, no fail. */
    private fun fresh(s: RunState, n: Int, seed: Long, board: List<Tile>): RunState =
        s.copy(
            phase = Phase.MEMORIZE,
            n = n,
            seed = seed,
            board = board,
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
        // Daily: today's try ends and counts as played; its boards are saved already. No RunResult, no interstitial.
        s.daily?.let { return RunStep(s.copy(ended = true, paused = false), listOf(RunEffect.DailyLeft(it.dateIso))) }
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
        val end = RunEnd(result, newBest = s.isNewBest)
        return RunStep(s.copy(ended = true), listOf(RunEffect.RunEnded(end), RunEffect.InterstitialCheck(s.mode)))
    }

    private fun startNumber(s: RunState): Int = if (s.mode == Mode.REVERSE) s.n else 1

    private fun following(s: RunState, number: Int): Int = if (s.mode == Mode.REVERSE) number - 1 else number + 1

    private companion object {
        const val MS_PER_S = 1_000L
        val IN_RUN = setOf(Phase.MEMORIZE, Phase.RECALL, Phase.LEVEL_CLEAR, Phase.KIKI_DROPS, Phase.FAIL_REVEAL)
    }
}
