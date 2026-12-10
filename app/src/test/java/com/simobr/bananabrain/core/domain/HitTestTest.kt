package com.simobr.bananabrain.core.domain

import com.simobr.bananabrain.core.domain.board.Boards
import com.simobr.bananabrain.core.domain.board.HitTest
import com.simobr.bananabrain.core.domain.board.SlotMetrics
import com.simobr.bananabrain.core.domain.board.Tile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HitTestTest {
    private val slot = 64.0
    private val box = Logic.run.touchDp.toDouble()

    @Test
    fun centreOfEveryTile_hitsThatTile() {
        val tiles = Boards.seeded(42L, 35)
        for (t in tiles) {
            assertEquals(t.number, HitTest.tileAt(tiles, t.centerXDp(slot), t.centerYDp(slot), slot, box)?.number)
        }
    }

    @Test
    fun outsideTheBox_missesUnrotatedTile() {
        val t = Tile(number = 1, slot = 0, dx = 0, dy = 0, rot = 0)
        assertEquals(1, HitTest.tileAt(listOf(t), 32.0 + 27.9, 32.0, slot, box)?.number)
        assertNull(HitTest.tileAt(listOf(t), 32.0 + 28.1, 32.0, slot, box))
    }

    @Test
    fun boxTurnsWithTheTile() {
        // At 45° a box corner points along +x (reach 28·√2 ≈ 39.6 dp) and the old corner (27, 27) is out.
        val t = Tile(number = 1, slot = 6, dx = 0, dy = 0, rot = 45)
        val cx = t.centerXDp(slot)
        val cy = t.centerYDp(slot)
        assertEquals(1, HitTest.tileAt(listOf(t), cx + 39.0, cy, slot, box)?.number) // a box corner now
        assertNull(HitTest.tileAt(listOf(t), cx + 27.0, cy + 27.0, slot, box)) // was a corner at 0°
    }

    @Test
    fun overlappingBoxes_nearestCentreWins() {
        // Neighbours in one row, pushed together by their offsets: their turned boxes overlap at the middle.
        val left = Tile(number = 1, slot = 0, dx = 4, dy = 0, rot = 15)
        val right = Tile(number = 2, slot = 1, dx = -4, dy = 0, rot = -15)
        val tiles = listOf(left, right)
        val mid = (left.centerXDp(slot) + right.centerXDp(slot)) / 2
        assertEquals(1, HitTest.tileAt(tiles, mid - 1, 32.0, slot, box)?.number)
        assertEquals(2, HitTest.tileAt(tiles, mid + 1, 32.0, slot, box)?.number)
        assertEquals(2, HitTest.tileAt(tiles.reversed(), mid + 1, 32.0, slot, box)?.number)
    }

    @Test
    fun smallPhoneSlots_followTheGoldenSlotSizes() {
        // golden slot_dp: 320x448 → 64 / 56, 280x392 → 56 / 49, 240x350 → 48 / 48.
        assertEquals(64.0, SlotMetrics.forPlayArea(320.0, 448.0).slotDp, 0.0)
        assertEquals(56.0, SlotMetrics.forPlayArea(280.0, 392.0).slotDp, 0.0)
        assertEquals(49.0, SlotMetrics.forPlayArea(280.0, 392.0).tileDp, 0.0)
        val t = Tile(number = 1, slot = 7, dx = 0, dy = 0, rot = 0)
        assertEquals(t.centerX().toDouble(), t.centerXDp(64.0), 0.0)
        assertEquals(2 * 56.0 + 28.0, t.centerXDp(56.0), 0.0)
        assertEquals(1, HitTest.tileAt(listOf(t), t.centerXDp(56.0) + 24.0, t.centerYDp(56.0), 56.0, 49.0)?.number)
        assertNull(HitTest.tileAt(listOf(t), t.centerXDp(56.0) + 25.0, t.centerYDp(56.0), 56.0, 49.0))
    }
}
