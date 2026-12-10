package com.simobr.bananabrain.core.domain.board

import com.simobr.bananabrain.core.domain.rng.SplitMix64
import com.simobr.bananabrain.core.domain.rng.fnv1a64

/** Play field from docs/LOGIC.md "Play field": 5 × 7 slots of 64 dp. */
object Grid {
    const val COLS = 5
    const val ROWS = 7
    const val SLOTS = COLS * ROWS
    const val SLOT_DP = 64
}

/**
 * One banana on the board. [slot] is 0 until 35, [dx]/[dy] the offset in dp (−4…+4),
 * [rot] the fixed rotation in degrees (−15…+15).
 */
data class Tile(val number: Int, val slot: Int, val dx: Int, val dy: Int, val rot: Int) {
    val col: Int get() = slot % Grid.COLS
    val row: Int get() = slot / Grid.COLS

    /** Slot centre in dp: (slot % 5) * slot + slot / 2 + dx. Default = the 64 dp grid of LOGIC. */
    fun centerX(slotDp: Int = Grid.SLOT_DP): Int = col * slotDp + slotDp / 2 + dx
    fun centerY(slotDp: Int = Grid.SLOT_DP): Int = row * slotDp + slotDp / 2 + dy

    /** Same centre for any slot size (small phones: slot < 64 dp). Equal to [centerX] at 64. */
    fun centerXDp(slotDp: Double): Double = col * slotDp + slotDp / 2 + dx
    fun centerYDp(slotDp: Double): Double = row * slotDp + slotDp / 2 + dy
}

/** board(rng, n) exactly as docs/LOGIC.md: Fisher–Yates over 35 slots, then dx, dy, rot per tile. */
fun board(rng: SplitMix64, n: Int): List<Tile> {
    require(n in 1..Grid.SLOTS) { "n must be 1..${Grid.SLOTS}, was $n" }
    val slots = (0 until Grid.SLOTS).toMutableList()
    for (i in Grid.SLOTS - 1 downTo 1) {
        val j = rng.nextInt(i + 1)
        slots[i] = slots[j].also { slots[j] = slots[i] }
    }
    return (1..n).map { k ->
        Tile(
            number = k,
            slot = slots[k - 1],
            dx = rng.nextInt(9) - 4,
            dy = rng.nextInt(9) - 4,
            rot = rng.nextInt(31) - 15,
        )
    }
}

object Boards {
    /** Endless / Blitz / Reverse: one fresh RNG per board. The seed is chosen outside core/domain. */
    fun seeded(seed: Long, n: Int): List<Tile> = board(SplitMix64(seed), n)

    /** Daily Bunch: one RNG seeded by fnv1a64(dateIso) deals every board in order. */
    fun daily(dateIso: String, sizes: List<Int>): List<List<Tile>> {
        val rng = SplitMix64(fnv1a64(dateIso))
        return sizes.map { board(rng, it) }
    }
}

/** Slot and tile size for a play area, docs/LOGIC.md "Small phones". */
data class SlotSize(val slotDp: Double, val tileDp: Double)

object SlotMetrics {
    const val TILE_FRACTION = 0.875
    const val MIN_TILE_DP = 48.0

    fun forPlayArea(playWidthDp: Double, playHeightDp: Double): SlotSize {
        val slot = minOf(Grid.SLOT_DP.toDouble(), playWidthDp / Grid.COLS, playHeightDp / Grid.ROWS)
        return SlotSize(slotDp = slot, tileDp = maxOf(MIN_TILE_DP, slot * TILE_FRACTION))
    }
}
