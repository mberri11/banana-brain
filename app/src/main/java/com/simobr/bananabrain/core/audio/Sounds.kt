package com.simobr.bananabrain.core.audio

import androidx.annotation.RawRes
import com.simobr.bananabrain.R

/**
 * Every sound effect of docs/SOUND.md. [fileName] = the res/raw file name = the name in SOUND.md.
 * [volume] is the per-sound volume from SOUND.md (SFX 1.0, sfx_munch 0.5).
 */
enum class Sfx(@RawRes val resId: Int, val fileName: String, val volume: Float = SoundLevels.SFX) {
    TAP_UI(R.raw.sfx_tap_ui, "sfx_tap_ui"),
    DEAL(R.raw.sfx_deal, "sfx_deal"),
    BLITZ_HIDE(R.raw.sfx_blitz_hide, "sfx_blitz_hide"),
    PEEL(R.raw.sfx_peel, "sfx_peel"),
    MUNCH(R.raw.sfx_munch, "sfx_munch", SoundLevels.MUNCH),
    BONK(R.raw.sfx_bonk, "sfx_bonk"),
    SPLAT(R.raw.sfx_splat, "sfx_splat"),
    CLEAR(R.raw.sfx_clear, "sfx_clear"),
    KIKI_CHATTER(R.raw.sfx_kiki_chatter, "sfx_kiki_chatter"),
    KIKI_LAUGH(R.raw.sfx_kiki_laugh, "sfx_kiki_laugh"),
    KIKI_CLAP(R.raw.sfx_kiki_clap, "sfx_kiki_clap"),
    KIKI_SHOCK(R.raw.sfx_kiki_shock, "sfx_kiki_shock"),
    BANANA_THUD(R.raw.sfx_banana_thud, "sfx_banana_thud"),
    STING_FANFARE(R.raw.sting_fanfare, "sting_fanfare"),
    STEAL(R.raw.sfx_steal, "sfx_steal"),
    GAME_OVER(R.raw.sfx_game_over, "sfx_game_over"),
    NEW_BEST(R.raw.sfx_new_best, "sfx_new_best"),
    DAILY_DONE(R.raw.sfx_daily_done, "sfx_daily_done"),
    OUTFIT(R.raw.sfx_outfit, "sfx_outfit"),
    PEELS_EARNED(R.raw.sfx_peels_earned, "sfx_peels_earned"),
    UNLOCK(R.raw.sfx_unlock, "sfx_unlock"),
}

/**
 * The stings that take the music off while they play (docs/SOUND.md "Music scenes": 11 game
 * over, 12 Kiki drops), and the 12 thud the fanfare follows, with their lengths read from the
 * files (SoundLengthTest checks them).
 */
object Stings {
    const val GAME_OVER_MS = 1_880L
    const val NEW_BEST_MS = 1_600L
    const val FANFARE_MS = 2_200L
    const val BANANA_THUD_MS = 300L

    fun lengthMs(sfx: Sfx): Long = when (sfx) {
        Sfx.GAME_OVER -> GAME_OVER_MS
        Sfx.NEW_BEST -> NEW_BEST_MS
        Sfx.STING_FANFARE -> FANFARE_MS
        Sfx.BANANA_THUD -> BANANA_THUD_MS
        else -> 0L
    }
}

/** The one music loop. */
object MusicTrack {
    @RawRes
    val resId: Int = R.raw.music_jungle_loop
    const val FILE_NAME = "music_jungle_loop"
}

/** Volumes and limits from docs/SOUND.md "Rules". */
object SoundLevels {
    const val SFX = 1.0f
    const val MUNCH = 0.5f
    const val MUSIC = 0.35f

    /** Duck music −6 dB (× 0.5) on the play screen. */
    const val DUCK = 0.5f

    /** SoundPool maxStreams. */
    const val MAX_STREAMS = 6

    /** SoundPool's own playback-rate range. */
    const val MIN_RATE = 0.5f
    const val MAX_RATE = 2.0f
}
