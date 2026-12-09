package com.simobr.bananabrain.core.audio

import com.simobr.bananabrain.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** res/raw = design/android/raw = the docs/SOUND.md map, name for name. */
class SoundFilesTest {

    private val rawNames: Set<String> = R.raw::class.java.fields.map { it.name }.toSet()
    private val codeNames: Set<String> = Sfx.entries.map { it.fileName }.toSet() + MusicTrack.FILE_NAME

    @Test
    fun everySoundInCode_isARawResource_andViceVersa() {
        assertEquals(22, rawNames.size)
        assertEquals(rawNames, codeNames)
        for (s in Sfx.entries) {
            assertEquals(s.fileName, R.raw::class.java.getField(s.fileName).getInt(null), s.resId)
        }
    }

    @Test
    fun soundMdMap_namesTheSameFiles() {
        val doc = File("../docs/SOUND.md").takeIf { it.isFile } ?: File("docs/SOUND.md")
        assertTrue("docs/SOUND.md not found from ${File(".").absolutePath}", doc.isFile)
        val mapped = Regex("""^\| `([a-z_]+)` \|""", RegexOption.MULTILINE)
            .findAll(doc.readText()).map { it.groupValues[1] }.toSet()
        assertEquals(codeNames, mapped)
    }

    @Test
    fun resRaw_isAByteCopyOfTheDesignFiles() {
        val design = (File("../design/android/raw").takeIf { it.isDirectory } ?: File("design/android/raw"))
        val res = (File("src/main/res/raw").takeIf { it.isDirectory } ?: File("app/src/main/res/raw"))
        val designFiles = design.listFiles().orEmpty().filter { it.extension == "ogg" }.associateBy { it.name }
        val resFiles = res.listFiles().orEmpty().associateBy { it.name }
        assertEquals(designFiles.keys, resFiles.keys)
        for ((name, f) in designFiles) assertTrue(name, f.readBytes().contentEquals(resFiles.getValue(name).readBytes()))
    }
}
