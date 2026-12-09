package com.simobr.bananabrain.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.simobr.bananabrain.core.data.repo.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The one SoundPool (maxStreams 6, USAGE_GAME). [preload] runs at app start and loads every
 * [Sfx]. Pitch variation = the SoundPool rate, never extra files.
 */
@Singleton
class SfxPlayer @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: SettingsRepository,
    private val ringer: RingerMonitor,
) {
    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(SoundLevels.MAX_STREAMS)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    private val soundIds = ConcurrentHashMap<Sfx, Int>()
    private val loaded = ConcurrentHashMap.newKeySet<Int>()

    init {
        pool.setOnLoadCompleteListener { _, sampleId, status -> if (status == 0) loaded += sampleId }
    }

    /** Loads every sound once. Called from Application.onCreate. */
    fun preload() {
        for (sfx in Sfx.entries) soundIds.getOrPut(sfx) { pool.load(context, sfx.resId, 1) }
    }

    fun isLoaded(sfx: Sfx): Boolean = soundIds[sfx]?.let { it in loaded } == true

    /** Plays [sfx] at [rate] (0.5–2.0) if the Sound switch and the ringer allow it. */
    fun play(sfx: Sfx, rate: Float = 1f) {
        if (!canPlaySfx(settings.current.value, ringer.current())) return
        val id = soundIds[sfx]?.takeIf { it in loaded } ?: return
        val r = rate.coerceIn(SoundLevels.MIN_RATE, SoundLevels.MAX_RATE)
        pool.play(id, sfx.volume, sfx.volume, 1, 0, r)
    }
}
