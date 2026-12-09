package com.simobr.bananabrain.core.domain

import com.simobr.bananabrain.core.domain.board.Boards
import com.simobr.bananabrain.core.domain.board.Grid
import com.simobr.bananabrain.core.domain.model.localDateIso
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

/** Board invariants from docs/LOGIC.md "Play field" beyond the golden values. */
class BoardTest {

    @Test
    fun everyBoard_distinctSlots_offsetsAndRotationInRange() {
        for (seed in 0L until 200L) {
            for (n in listOf(1, 4, 9, 20, 35)) {
                val board = Boards.seeded(seed, n)
                assertEquals((1..n).toList(), board.map { it.number })
                assertEquals(n, board.map { it.slot }.toSet().size)
                for (t in board) {
                    assertTrue(t.slot in 0 until Grid.SLOTS)
                    assertTrue(t.dx in -4..4 && t.dy in -4..4)
                    assertTrue(t.rot in -15..15)
                }
            }
        }
    }

    @Test
    fun seededBoard_isDeterministic() {
        assertEquals(Boards.seeded(123L, 8), Boards.seeded(123L, 8))
        assertNotEquals(Boards.seeded(123L, 8), Boards.seeded(124L, 8))
    }

    @Test
    fun daily_sameDateSameBoards_otherDateOtherBoards() {
        val sizes = Logic.run.dailyBoards
        assertEquals(Boards.daily("2026-12-09", sizes), Boards.daily("2026-12-09", sizes))
        assertNotEquals(Boards.daily("2026-12-09", sizes), Boards.daily("2026-12-10", sizes))
        assertEquals(sizes, Boards.daily("2026-12-09", sizes).map { it.size })
    }

    @Test
    fun dailyDateIso_isTheLocalDate() {
        val instant = Instant.parse("2026-12-09T23:30:00Z")
        assertEquals("2026-12-09", Clock.fixed(instant, ZoneId.of("UTC")).localDateIso())
        assertEquals("2026-12-10", Clock.fixed(instant, ZoneId.of("Asia/Tokyo")).localDateIso())
        assertEquals("2026-12-09", Clock.fixed(instant, ZoneId.of("America/New_York")).localDateIso())
    }

    @Test
    fun tileCentre_followsTheSlotFormula() {
        for (t in Boards.seeded(7L, 35)) {
            assertEquals((t.slot % 5) * 64 + 32 + t.dx, t.centerX())
            assertEquals((t.slot / 5) * 64 + 32 + t.dy, t.centerY())
        }
    }
}
