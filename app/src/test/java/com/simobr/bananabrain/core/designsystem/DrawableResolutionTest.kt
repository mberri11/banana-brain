package com.simobr.bananabrain.core.designsystem

import android.app.Application
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.bananabrain.core.designsystem.component.KikiOutfit
import com.simobr.bananabrain.core.designsystem.component.KikiPose
import com.simobr.bananabrain.core.designsystem.component.kikiDrawable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File

/** Every drawable the code names exists, every kit drawable was copied, all 9 × 7 Kiki looks load. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class DrawableResolutionTest {

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val resDrawable = File("src/main/res/drawable")

    @Test
    fun allKikiPosesAndLooksResolve() {
        assertEquals(9, KikiPose.entries.size)
        assertEquals(7, KikiOutfit.entries.size)
        val seen = mutableSetOf<String>()
        KikiPose.entries.forEach { pose ->
            KikiOutfit.entries.forEach { outfit ->
                val id = kikiDrawable(pose, outfit)
                val name = context.resources.getResourceEntryName(id)
                assertTrue("$pose/$outfit -> $name", name.startsWith("kiki_"))
                assertNotNull("$name does not load", ContextCompat.getDrawable(context, id))
                seen += name
            }
        }
        assertEquals("63 distinct Kiki drawables", 63, seen.size)
        val onDisk = resDrawable.list().orEmpty().filter { it.startsWith("kiki_") }.map { it.removeSuffix(".xml") }.toSet()
        assertEquals(onDisk, seen)
    }

    @Test
    fun everyDrawableReferencedInCodeExists() {
        val ref = Regex("""R\.drawable\.([a-z0-9_]+)""")
        val names = listOf(File("src/main/java"), File("src/debug/java"))
            .flatMap { dir -> dir.walkTopDown().filter { it.extension == "kt" }.toList() }
            .flatMap { file -> ref.findAll(file.readText()).map { it.groupValues[1] } }
            .toSet()
        assertTrue("no references found", names.isNotEmpty())
        val missing = names.filterNot { File(resDrawable, "$it.xml").isFile }
        assertTrue("Referenced but missing: $missing", missing.isEmpty())
        // Loaded the way the app draws them: Compose's vector loader (painterResource).
        names.forEach { name ->
            val id = context.resources.getIdentifier(name, "drawable", context.packageName)
            assertTrue("$name has no id", id != 0)
            assertNotNull("$name does not load", ImageVector.vectorResource(context.theme, context.resources, id))
        }
    }

    /** An empty vector inflates to nothing (framework: "no path defined"). Every file draws something. */
    @Test
    fun noVectorIsEmpty() {
        val vectors = resDrawable.listFiles().orEmpty().filter { it.extension == "xml" && "<vector" in it.readText() }
        assertTrue("no vectors found", vectors.isNotEmpty())
        val empty = vectors.filter { "<path" !in it.readText() }.map { it.name }
        assertTrue("Vectors without a path: $empty", empty.isEmpty())
    }

    /** design/svg is the art source (converted by tools/svg2vd.py): each SVG has its drawable. */
    @Test
    fun everyDesignSvgHasADrawable() {
        val svgs = File("../design/svg").list().orEmpty().filter { it.endsWith(".svg") }
        assertTrue("design/svg not found", svgs.isNotEmpty())
        val missing = svgs.map { it.removeSuffix(".svg") }.filterNot { File(resDrawable, "$it.xml").isFile }
        assertTrue("SVGs without a drawable: $missing", missing.isEmpty())
    }

    @Test
    fun everyKitDrawableIsCopied() {
        val kit = File("../design/android/drawable").list().orEmpty().toSet()
        assertTrue("kit folder not found", kit.isNotEmpty())
        val app = resDrawable.list().orEmpty().toSet()
        assertEquals(emptySet<String>(), kit - app)
        kit.forEach { name ->
            assertEquals(name, File("../design/android/drawable/$name").readText(), File(resDrawable, name).readText())
        }
    }
}
