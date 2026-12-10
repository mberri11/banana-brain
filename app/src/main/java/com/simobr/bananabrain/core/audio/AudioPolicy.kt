package com.simobr.bananabrain.core.audio

import com.simobr.bananabrain.core.domain.model.Settings

/** What the music should be doing for the current screen. */
enum class MusicScene {
    /** No music (screens not listed for music in SOUND.md). */
    OFF,

    /** Home, Records, Closet, Daily intro: full music volume. */
    MENU,

    /** Play screen (the board): music ducked −6 dB. */
    BOARD,
}

/** Audio focus as last reported to the music player. */
enum class FocusState { NONE, HELD, TRANSIENT_LOSS, LOST }

/** Ringer as AudioManager reports it. */
enum class Ringer { NORMAL, VIBRATE, SILENT }

/** SFX play only with the Sound switch on and the ringer on normal (silent / vibrate mute them). */
fun canPlaySfx(settings: Settings, ringer: Ringer): Boolean = settings.sound && ringer == Ringer.NORMAL

/**
 * Pure music rules (docs/SOUND.md): plays when a music scene is showing, the app is in the
 * foreground, no full-screen ad is up, the Music switch is on and audio focus is not lost.
 */
data class MusicConditions(
    val scene: MusicScene = MusicScene.OFF,
    val foreground: Boolean = false,
    val fullScreenAd: Boolean = false,
    val musicSetting: Boolean = true,
    val focus: FocusState = FocusState.NONE,
) {
    /** The player should want audio focus (and play once it has it). */
    val wanted: Boolean get() = scene != MusicScene.OFF && foreground && !fullScreenAd && musicSetting

    val playing: Boolean get() = wanted && (focus == FocusState.HELD || focus == FocusState.TRANSIENT_LOSS)

    /** 0.35, × 0.5 on the board, × 0.5 while another app holds focus for a moment. */
    val volume: Float
        get() {
            var v = SoundLevels.MUSIC
            if (scene == MusicScene.BOARD) v *= SoundLevels.DUCK
            if (focus == FocusState.TRANSIENT_LOSS) v *= SoundLevels.DUCK
            return v
        }
}
