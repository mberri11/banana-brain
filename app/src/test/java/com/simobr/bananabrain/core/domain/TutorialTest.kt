package com.simobr.bananabrain.core.domain

import com.simobr.bananabrain.core.domain.board.Boards
import com.simobr.bananabrain.core.domain.tutorial.Coach
import com.simobr.bananabrain.core.domain.tutorial.Tutorial
import com.simobr.bananabrain.core.domain.tutorial.TutorialEffect
import com.simobr.bananabrain.core.domain.tutorial.TutorialEvent.Tap
import com.simobr.bananabrain.core.domain.tutorial.TutorialEvent.Tick
import com.simobr.bananabrain.core.domain.tutorial.TutorialRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 02a / 02b rules from their captions, on the fixed studio-RNG board. */
class TutorialTest {

    @Test
    fun board_isFixed_seededSplitMix64_onTheDesignSlots() {
        val board = TutorialRules.board
        assertEquals(Boards.seeded(TutorialRules.SEED, 3), board)
        assertEquals(board, TutorialRules.board) // same every time
        // 02a: 1 col 2 row 3, 2 col 4 row 2, 3 col 3 row 5.
        assertEquals(listOf(1 to 11, 2 to 8, 3 to 22), board.map { it.number to it.slot })
        board.forEach {
            assertTrue(it.dx in -4..4 && it.dy in -4..4 && it.rot in -15..15)
        }
    }

    @Test
    fun tapOne_onlyOneDoesAnything_noHintClock() {
        val s = Tutorial.start()
        assertEquals(Coach.TAP_ONE, s.coach)
        assertEquals(s, Tutorial.reduce(s, Tap(2)).state)
        assertEquals(s, Tutorial.reduce(s, Tap(3)).state)
        assertNull(Tutorial.reduce(s, Tick(60_000)).state.hint)
        val step = Tutorial.reduce(s, Tap(1))
        assertEquals(setOf(1), step.state.peeled)
        assertEquals(2, step.state.expected)
        assertEquals(Coach.NEXT, step.state.coach)
        assertEquals(listOf(TutorialEffect.Peeled(1, 0)), step.effects)
    }

    @Test
    fun hint_onNextTile_onlyAfter4sWithoutInput() {
        var s = Tutorial.afterTapOne()
        s = Tutorial.reduce(s, Tick(3_999)).state
        assertNull(s.hint)
        s = Tutorial.reduce(s, Tick(1)).state
        assertEquals(2, s.hint)
        s = Tutorial.reduce(s, Tap(3)).state // any tap resets the clock
        assertNull(s.hint)
    }

    @Test
    fun wrongTap_shakes_coachSaysFind2_noLifeLost() {
        val step = Tutorial.reduce(Tutorial.afterTapOne(), Tap(3))
        assertEquals(Coach.NOT_THAT_ONE, step.state.coach)
        assertEquals(2, step.state.expected)
        assertEquals(mapOf(3 to 1), step.state.shakes)
        assertEquals(listOf(TutorialEffect.Wrong(3)), step.effects)
        assertEquals(mapOf(3 to 2), Tutorial.reduce(step.state, Tap(3)).state.shakes)
        // A peeled tile does nothing.
        assertEquals(step.state, Tutorial.reduce(step.state, Tap(1)).state)
    }

    @Test
    fun after3_gotIt_for1200ms_thenFinishedOnce() {
        var s = Tutorial.afterTapOne()
        s = Tutorial.reduce(s, Tap(2)).state
        val third = Tutorial.reduce(s, Tap(3))
        assertEquals(listOf(TutorialEffect.Peeled(3, 2)), third.effects)
        s = third.state
        assertEquals(Coach.GOT_IT, s.coach)
        assertEquals(s, Tutorial.reduce(s, Tap(1)).state) // input locked
        s = Tutorial.reduce(s, Tick(1_199)).state
        assertFalse(s.finished)
        val end = Tutorial.reduce(s, Tick(1))
        assertTrue(end.state.finished)
        assertEquals(listOf(TutorialEffect.Finished), end.effects)
        assertEquals(emptyList<TutorialEffect>(), Tutorial.reduce(end.state, Tick(1_000)).effects)
    }
}
