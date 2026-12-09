package com.simobr.bananabrain.core.data.content

import android.content.Context
import com.simobr.bananabrain.core.domain.rules.GameRules
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Reads content/ from the APK assets (copied there by the copyContent Gradle task). */
@Singleton
class ContentSource @Inject constructor(@ApplicationContext private val context: Context) {

    val banana: BananaContent by lazy { ContentJson.parseBanana(read(BANANA_FILE)) }

    val rules: GameRules by lazy { banana.toGameRules() }

    private fun read(file: String): String =
        context.assets.open("$ASSET_DIR/$file").bufferedReader(Charsets.UTF_8).use { it.readText() }

    companion object {
        const val ASSET_DIR = "content"
        const val BANANA_FILE = "banana.json"

        /** Every file content/ is expected to hold. */
        val FILES = setOf(BANANA_FILE)
    }
}
