package com.simobr.bananabrain.core.domain

import com.simobr.bananabrain.core.domain.board.Boards
import com.simobr.bananabrain.core.domain.board.SlotMetrics
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.rng.SplitMix64
import com.simobr.bananabrain.core.domain.rng.fnv1a64
import com.simobr.bananabrain.core.domain.run.Phase
import com.simobr.bananabrain.core.domain.run.RunEvent
import com.simobr.bananabrain.core.domain.run.RunReducer
import com.simobr.bananabrain.core.domain.run.RunState
import com.simobr.bananabrain.core.domain.run.SeedSource
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonArray
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.math.BigDecimal

/**
 * Reproduces tools/ref/banana_golden.json (output of tools/ref/banana_ref.py). The file is read
 * straight from tools/ref (a test resources dir), so a regenerated golden is checked with no copy.
 * Inputs (dates, seeds' lengths, N values, play areas, trace events) are taken from the golden's
 * own ids; every output value is computed by the Kotlin domain and must be identical, in order.
 */
class GoldenTest {

    private val golden: JsonObject by lazy {
        val stream = requireNotNull(javaClass.classLoader?.getResourceAsStream(GOLDEN)) {
            "$GOLDEN not on the test classpath (tools/ref must be a test resources dir)"
        }
        Json.parseToJsonElement(stream.bufferedReader().use { it.readText() }).jsonObject
    }

    @Test
    fun goldenHasExactlyTheKnownSections() {
        assertEquals(SECTIONS, golden.keys.toList())
    }

    @Test
    fun fnv1a64() = check("fnv1a64") { section ->
        buildJsonObject { section.jsonObject.keys.forEach { put(it, fnv1a64(it)) } }
    }

    @Test
    fun splitMixFirst5Seed42() = check("splitmix_first5_seed42") { section ->
        val rng = SplitMix64(42)
        buildJsonArray { repeat(section.jsonArray.size) { add(rng.next()) } }
    }

    @Test
    fun nextInt35First10Seed42() = check("nextInt35_first10_seed42") { section ->
        val rng = SplitMix64(42)
        buildJsonArray { repeat(section.jsonArray.size) { add(rng.nextInt(35)) } }
    }

    @Test
    fun dailyBoards() = check("daily") { section ->
        buildJsonObject {
            for (date in section.jsonObject.keys) {
                put(
                    date,
                    buildJsonArray {
                        for (board in Boards.daily(date, Logic.run.dailyBoards)) {
                            addJsonArray {
                                for (t in board) {
                                    addJsonObject {
                                        put("number", t.number)
                                        put("slot", t.slot)
                                        put("dx", t.dx)
                                        put("dy", t.dy)
                                        put("rot", t.rot)
                                        put("cx", t.centerX())
                                        put("cy", t.centerY())
                                    }
                                }
                            }
                        }
                    },
                )
            }
        }
    }

    @Test
    fun recallSeconds() = check("recall_seconds") { section ->
        buildJsonObject {
            for (n in section.jsonObject.keys) put(n, Logic.run.recallMs(n.toInt()) / 1_000.0)
        }
    }

    @Test
    fun slotDp() = check("slot_dp") { section ->
        buildJsonObject {
            for (area in section.jsonObject.keys) {
                val (w, h) = area.split("x").map { it.toDouble() }
                val size = SlotMetrics.forPlayArea(w, h)
                put(area, buildJsonArray { add(size.slotDp); add(size.tileDp) })
            }
        }
    }

    /**
     * The reference trace uses macro events; each one is played through the real reducer:
     * clear = tap every number in order + the 0.6 s level clear; fail = start, one wrong tap and
     * the 1.2 s reveal; second_chance = the Second chance event.
     */
    @Test
    fun endlessTrace() = check("endless_trace") { section ->
        var seed = 0L
        val reducer = RunReducer(Logic.run, SeedSource { seed++ })
        var s = reducer.start(Mode.ENDLESS, previousBest = 0, kikiBeatenBefore = false).state
        buildJsonArray {
            for (row in section.jsonArray) {
                val event = row.jsonArray[0].jsonPrimitive.content
                s = when (event) {
                    "clear" -> reducer.clear(s)
                    "fail" -> reducer.fail(s)
                    "second_chance" -> reducer.reduce(s, RunEvent.SecondChance).state
                    else -> fail("unknown trace event $event") as Nothing
                }
                addJsonArray { add(event); add(s.n); add(s.lives); add(s.phase.name); add(s.score) }
            }
        }
    }

    private fun RunReducer.clear(start: RunState): RunState {
        assertEquals(Phase.MEMORIZE, start.phase)
        var s = start
        for (k in 1..s.n) s = reduce(s, RunEvent.TapTile(k)).state
        assertEquals(Phase.LEVEL_CLEAR, s.phase)
        return reduce(s, RunEvent.Tick(Logic.run.levelClearMs)).state
    }

    private fun RunReducer.fail(start: RunState): RunState {
        assertEquals(Phase.MEMORIZE, start.phase)
        var s = reduce(start, RunEvent.TapTile(1)).state
        s = reduce(s, RunEvent.TapTile(s.n)).state // expected is 2: N is a wrong hidden tile
        assertEquals(Phase.FAIL_REVEAL, s.phase)
        return reduce(s, RunEvent.Tick(Logic.run.failRevealMs)).state
    }

    private fun check(key: String, compute: (JsonElement) -> JsonElement) {
        val expected = requireNotNull(golden[key]) { "golden has no '$key'" }
        assertSame(key, expected, compute(expected))
    }

    /** Same keys in the same order, same array lengths, same strings, numerically equal numbers. */
    private fun assertSame(path: String, expected: JsonElement, actual: JsonElement) {
        when (expected) {
            is JsonObject -> {
                assertTrue("$path: not an object", actual is JsonObject)
                assertEquals("$path: keys", expected.keys.toList(), (actual as JsonObject).keys.toList())
                expected.forEach { (k, v) -> assertSame("$path.$k", v, actual.getValue(k)) }
            }
            is JsonArray -> {
                assertTrue("$path: not an array", actual is JsonArray)
                assertEquals("$path: size", expected.size, (actual as JsonArray).size)
                expected.forEachIndexed { i, v -> assertSame("$path[$i]", v, actual[i]) }
            }
            is JsonPrimitive -> {
                assertTrue("$path: not a value", actual is JsonPrimitive)
                actual as JsonPrimitive
                assertEquals("$path: string vs number", expected.isString, actual.isString)
                if (expected.isString) {
                    assertEquals(path, expected.content, actual.content)
                } else {
                    val same = BigDecimal(expected.content).compareTo(BigDecimal(actual.content)) == 0
                    assertTrue("$path: expected ${expected.content}, got ${actual.content}", same)
                }
            }
        }
    }

    private companion object {
        const val GOLDEN = "banana_golden.json"
        val SECTIONS = listOf(
            "fnv1a64",
            "splitmix_first5_seed42",
            "daily",
            "recall_seconds",
            "slot_dp",
            "nextInt35_first10_seed42",
            "endless_trace",
        )
    }
}
