package com.simobr.bananabrain.core.audio

import com.simobr.bananabrain.core.haptics.HapticKind
import com.simobr.bananabrain.core.haptics.Haptics
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Sound + haptic from the same event, never from two places (docs/SOUND.md). Screens talk to
 * this; it talks to [SfxPlayer], [MusicPlayer] and [Haptics].
 */
interface Feedback {
    /** Any UI button: sfx_tap_ui + tick. */
    fun uiTap()

    fun setMusicScene(scene: MusicScene)

    /** Music off under the 11 / 12 stings, back after. */
    fun setStingPlaying(playing: Boolean)

    /** One game event: its sound and its haptic fired together (either may be absent). */
    fun event(sound: Sfx? = null, haptic: HapticKind? = null, rate: Float = 1f)
}

@Singleton
class AppFeedback @Inject constructor(
    private val sfx: SfxPlayer,
    private val music: MusicPlayer,
    private val haptics: Haptics,
) : Feedback {
    override fun uiTap() {
        sfx.play(Sfx.TAP_UI)
        haptics.tick()
    }

    override fun setMusicScene(scene: MusicScene) = music.setScene(scene)

    override fun setStingPlaying(playing: Boolean) = music.setSting(playing)

    override fun event(sound: Sfx?, haptic: HapticKind?, rate: Float) {
        if (sound != null) sfx.play(sound, rate)
        if (haptic != null) haptics.perform(haptic)
    }
}
