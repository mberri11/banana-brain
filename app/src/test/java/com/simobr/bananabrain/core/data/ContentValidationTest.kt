package com.simobr.bananabrain.core.data

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.data.content.BananaContent
import com.simobr.bananabrain.core.data.content.ContentJson
import com.simobr.bananabrain.core.data.content.ContentSource
import com.simobr.bananabrain.core.data.content.POWER_UP_SECOND_CHANCE
import com.simobr.bananabrain.core.data.content.POWER_UP_STEAL
import com.simobr.bananabrain.core.data.content.mode
import com.simobr.bananabrain.core.data.content.powerUp
import com.simobr.bananabrain.core.data.content.toGameRules
import com.simobr.bananabrain.core.domain.Logic
import com.simobr.bananabrain.core.domain.board.Grid
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.rules.KIKI_BEAT_SCORE
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Loads every file of content/ as packaged in the APK (assets/content), strictly, and checks it
 * against docs/LOGIC.md and the shipped drawables: every referenced id resolves, nothing is orphaned.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class ContentValidationTest {

    private val app: Application = ApplicationProvider.getApplicationContext()
    private val source = ContentSource(app)
    private val content: BananaContent get() = source.banana

    private fun rawText(file: String) =
        app.assets.open("${ContentSource.ASSET_DIR}/$file").bufferedReader().use { it.readText() }

    // ---- files + strict parsing ---------------------------------------------------------------

    @Test
    fun contentFolder_holdsExactlyTheKnownFiles_eachParsesStrictly() {
        val files = app.assets.list(ContentSource.ASSET_DIR).orEmpty().toSet()
        assertEquals(ContentSource.FILES, files)
        for (file in files) ContentJson.parseBanana(rawText(file))
    }

    @Test
    fun strict_unknownKeyIsRejected() {
        assertRejected { put("surprise", JsonPrimitive(1)) }
    }

    @Test
    fun strict_missingKeyIsRejected() {
        assertRejected { remove("kikiLine") }
    }

    @Test
    fun strict_wrongTypeIsRejected() {
        assertRejected { put("kikiLine", JsonPrimitive("nine")) }
    }

    private fun assertRejected(edit: MutableMap<String, kotlinx.serialization.json.JsonElement>.() -> Unit) {
        val tree = Json.parseToJsonElement(rawText(ContentSource.BANANA_FILE)).jsonObject.toMutableMap()
        tree.edit()
        try {
            ContentJson.parseBanana(JsonObject(tree).toString())
            fail("strict parsing accepted an edited banana.json")
        } catch (_: SerializationException) {
            // expected
        } catch (_: IllegalArgumentException) {
            // expected
        }
    }

    // ---- content agrees with LOGIC ------------------------------------------------------------

    @Test
    fun rules_fromContent_equalLogic() {
        assertEquals(Logic.rules, content.toGameRules())
        assertEquals(Logic.rules, source.rules)
    }

    @Test
    fun version_is1() {
        assertEquals(1, content.version)
    }

    @Test
    fun grid_matchesTheBoardGenerator() {
        with(content.grid) {
            assertEquals(Grid.COLS, cols)
            assertEquals(Grid.ROWS, rows)
            assertEquals(Grid.SLOT_DP, slotDp)
            assertEquals(Grid.SLOTS, nMax)
            assertEquals(4, jitterDp) // board(): dx, dy = nextInt(9) − 4
            assertEquals(15, rotationDeg) // board(): rot = nextInt(31) − 15
            assertEquals(56, touchDp)
        }
    }

    @Test
    fun timer_kiki_matchLogic() {
        assertEquals(0.25, content.timer.pinkBelowFraction, 0.0)
        assertEquals(9, content.kikiLine)
        assertEquals(KIKI_BEAT_SCORE, content.kikiLine)
        assertEquals(8, content.nervousFromN)
    }

    @Test(expected = IllegalArgumentException::class)
    fun kikiLine_otherThanTheDomainConstant_isRejected() {
        content.copy(kikiLine = KIKI_BEAT_SCORE + 1).toGameRules()
    }

    // ---- references resolve -------------------------------------------------------------------

    @Test
    fun modes_areExactlyTheModeEnum_onceEach() {
        assertEquals(Mode.entries.map { it.name }.sorted(), content.modeRules.map { it.id }.sorted())
    }

    @Test
    fun modes_unlockPeels_matchLedger() {
        assertEquals(0, content.mode(Mode.ENDLESS).unlockPeels)
        assertEquals(-content.ledger.unlockBlitz, content.mode(Mode.BLITZ).unlockPeels)
        assertEquals(-content.ledger.unlockReverse, content.mode(Mode.REVERSE).unlockPeels)
        for (m in listOf(Mode.ENDLESS, Mode.BLITZ, Mode.REVERSE)) {
            assertEquals(m.name, 4, content.mode(m).startN)
            assertEquals(m.name, 3, content.mode(m).lives)
        }
    }

    @Test
    fun daily_fiveBoards_oneLifeEach_rewardIsDailyComplete() {
        val daily = content.mode(Mode.DAILY)
        assertEquals(listOf(5, 6, 7, 8, 9), daily.boards)
        assertEquals(1, daily.livesPerBoard)
        assertEquals(content.ledger.dailyComplete, daily.reward)
    }

    @Test
    fun powerUps_areStealAndSecondChance_pricedAsTheLedger_notInDaily() {
        assertEquals(listOf(POWER_UP_STEAL, POWER_UP_SECOND_CHANCE), content.powerUps.map { it.id })
        val steal = content.powerUp(POWER_UP_STEAL)
        val second = content.powerUp(POWER_UP_SECOND_CHANCE)
        assertEquals(-content.ledger.steal, steal.peels)
        assertEquals(-content.ledger.secondChance, second.peels)
        assertEquals(true, steal.oncePerLevel)
        assertEquals(true, second.oncePerRun)
        for (p in content.powerUps) {
            assertTrue(p.id, p.notInDaily)
            assertTrue(p.id, p.orRewardedAd)
        }
    }

    @Test
    fun outfits_uniqueIds_oneFreeDefault_restPricedAsLedger() {
        val ids = content.outfits.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertEquals(7, ids.size)
        val free = content.outfits.single { it.peels == 0 }
        assertEquals("default", free.id)
        assertEquals("", free.drawableSuffix)
        for (o in content.outfits - free) {
            assertEquals(o.id, -content.ledger.outfit, o.peels)
            assertTrue(o.id, o.drawableSuffix.startsWith("_"))
        }
        val suffixes = content.outfits.map { it.drawableSuffix }
        assertEquals(suffixes.size, suffixes.toSet().size)
    }

    @Test
    fun kiki_everyPoseTimesOutfitDrawableResolves() {
        assertEquals(9, content.kikiPoses.size)
        for (pose in content.kikiPoses.keys) {
            for (outfit in content.outfits) {
                val name = "kiki_$pose${outfit.drawableSuffix}"
                assertTrue("missing drawable $name", drawableId(name) != 0)
            }
        }
    }

    @Test
    fun kiki_noOrphanDrawables() {
        val expected = content.kikiPoses.keys.flatMap { pose -> content.outfits.map { "kiki_$pose${it.drawableSuffix}" } }
        assertEquals(expected.sorted(), drawableNames().filter { it.startsWith("kiki_") }.sorted())
    }

    @Test
    fun colourBlindShapes_nineResolve_noOrphans() {
        assertEquals(9, content.colourBlindShapes.size)
        val expected = content.colourBlindShapes.mapIndexed { i, shape -> "cb_${i + 1}_$shape" }
        for (name in expected) assertNotEquals("missing drawable $name", 0, drawableId(name))
        assertEquals(expected.sorted(), drawableNames().filter { it.startsWith("cb_") }.sorted())
    }

    @Test
    fun ledger_signs_earnPositive_spendNegative() {
        with(content.ledger) {
            listOf(dailyOpen, newBest, beatKiki, dailyComplete, adRewardFirstOfDay, adRewardAfter)
                .forEach { assertTrue(it > 0) }
            listOf(steal, secondChance, unlockBlitz, unlockReverse, outfit).forEach { assertTrue(it < 0) }
        }
    }

    private fun drawableId(name: String): Int = R.drawable::class.java.fields.firstOrNull { it.name == name }?.getInt(null) ?: 0

    private fun drawableNames(): List<String> = R.drawable::class.java.fields.map { it.name }
}
