package com.simobr.bananabrain

import org.junit.Assert.assertTrue
import org.junit.Ignore
import org.junit.Test
import java.io.File

/**
 * Release gate: no "TODO_" placeholder (support_email = TODO_EMAIL until Simo gives the address)
 * may ship. Turned on in P14.
 */
@Ignore("enable in P14")
class ReleaseGateTest {

    @Test
    fun noTodoPlaceholder_inResValues() {
        val hits = File("src/main/res").walkTopDown()
            .filter { it.isFile && it.parentFile.name.startsWith("values") && it.extension == "xml" }
            .flatMap { f -> f.readLines().mapIndexedNotNull { i, line -> if ("TODO_" in line) "${f.path}:${i + 1}: ${line.trim()}" else null } }
            .toList()
        assertTrue("TODO_ placeholders left:\n" + hits.joinToString("\n"), hits.isEmpty())
    }
}
