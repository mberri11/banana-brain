package com.simobr.bananabrain.core.designsystem

import androidx.compose.ui.graphics.Color
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/** Color.kt is generated from design/tokens.json; fail if they drift apart. */
class ColorTokensTest {

    @Test
    fun paletteMatchesTokensJson() {
        val json = Json.parseToJsonElement(File("../design/tokens.json").readText())
        val tokens = json.jsonObject.getValue("colors").jsonArray.associate { c ->
            val o = c.jsonObject
            o.getValue("name").jsonPrimitive.content to o.getValue("hex").jsonPrimitive.content
        }
        assertEquals(tokens.keys, BananaColors.palette.keys)
        tokens.forEach { (name, hex) ->
            val expected = Color(("FF" + hex.removePrefix("#")).toLong(HEX).toInt())
            assertEquals(name, expected, BananaColors.palette.getValue(name))
        }
    }

    @Test
    fun componentColorsMatchTheirJson() {
        val json = Json.parseToJsonElement(File("../tools/tokens/component_colors.json").readText())
        val extra = json.jsonObject.getValue("colors").jsonArray.associate { c ->
            val o = c.jsonObject
            o.getValue("name").jsonPrimitive.content to o.getValue("hex").jsonPrimitive.content
        }
        val kotlin = mapOf(
            "pressed fill" to BananaColors.PressedFill,
            "disabled border" to BananaColors.DisabledBorder,
            "switch disabled border" to BananaColors.SwitchDisabledBorder,
            "white" to BananaColors.White,
            "divider" to BananaColors.Divider,
        )
        assertEquals(extra.keys, kotlin.keys)
        extra.forEach { (name, hex) ->
            assertEquals(name, Color(("FF" + hex.removePrefix("#")).toLong(HEX).toInt()), kotlin.getValue(name))
        }
    }

    private companion object {
        const val HEX = 16
    }
}
