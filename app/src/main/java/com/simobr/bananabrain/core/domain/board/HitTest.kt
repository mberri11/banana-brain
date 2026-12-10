package com.simobr.bananabrain.core.domain.board

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Which tile a finger lands on. Each tile's touch box ([boxDp] square, LOGIC "Touch box 56 × 56 dp")
 * turns with the tile's fixed rotation around its centre. Where boxes overlap, the nearest tile
 * centre wins.
 */
object HitTest {
    private const val DEG_TO_RAD = PI / 180.0

    /** [x], [y] in dp from the board's top-left corner. */
    fun tileAt(tiles: List<Tile>, x: Double, y: Double, slotDp: Double, boxDp: Double): Tile? {
        val half = boxDp / 2
        var best: Tile? = null
        var bestDistance = Double.MAX_VALUE
        for (tile in tiles) {
            val dx = x - tile.centerXDp(slotDp)
            val dy = y - tile.centerYDp(slotDp)
            // Into the tile's own frame: rotate the finger by −rot.
            val a = -tile.rot * DEG_TO_RAD
            val localX = dx * cos(a) - dy * sin(a)
            val localY = dx * sin(a) + dy * cos(a)
            if (abs(localX) > half || abs(localY) > half) continue
            val distance = dx * dx + dy * dy
            if (distance < bestDistance) {
                bestDistance = distance
                best = tile
            }
        }
        return best
    }
}
