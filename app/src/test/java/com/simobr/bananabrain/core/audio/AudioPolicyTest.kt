package com.simobr.bananabrain.core.audio

import com.simobr.bananabrain.core.domain.model.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** docs/SOUND.md rules, pure. */
class AudioPolicyTest {

    // ---- SFX gate ---------------------------------------------------------------------------

    @Test
    fun sfx_playOnlyWithSoundOnAndRingerNormal() {
        assertTrue(canPlaySfx(Settings(sound = true), Ringer.NORMAL))
        assertFalse(canPlaySfx(Settings(sound = true), Ringer.VIBRATE))
        assertFalse(canPlaySfx(Settings(sound = true), Ringer.SILENT))
        assertFalse(canPlaySfx(Settings(sound = false), Ringer.NORMAL))
    }

    @Test
    fun sfx_volumes_1_0_andMunch_0_5() {
        for (s in Sfx.entries) assertEquals(s.fileName, if (s == Sfx.MUNCH) 0.5f else 1.0f, s.volume)
    }

    // ---- music ------------------------------------------------------------------------------

    private val playing = MusicConditions(
        scene = MusicScene.MENU,
        foreground = true,
        fullScreenAd = false,
        musicSetting = true,
        focus = FocusState.HELD,
    )

    @Test
    fun music_playsAt0_35_onMenuScreens() {
        assertTrue(playing.playing)
        assertEquals(0.35f, playing.volume, 0f)
    }

    @Test
    fun music_ducksToHalf_onThePlayScreen() {
        val board = playing.copy(scene = MusicScene.BOARD)
        assertTrue(board.playing)
        assertEquals(0.175f, board.volume, 1e-6f)
    }

    @Test
    fun music_stopsWhenTheSceneHasNone() {
        assertFalse(playing.copy(scene = MusicScene.OFF).wanted)
        assertFalse(playing.copy(scene = MusicScene.OFF).playing)
    }

    @Test
    fun music_pausesOnStop() {
        assertFalse(playing.copy(foreground = false).playing)
    }

    @Test
    fun music_pausesWhileAFullScreenAdShows() {
        assertFalse(playing.copy(fullScreenAd = true).playing)
    }

    @Test
    fun music_musicSwitchGatesIt() {
        assertFalse(playing.copy(musicSetting = false).playing)
    }

    @Test
    fun music_focus_pauseOnLoss_duckOnTransientLoss_resumeOnGain() {
        assertFalse(playing.copy(focus = FocusState.LOST).playing)
        val transient = playing.copy(focus = FocusState.TRANSIENT_LOSS)
        assertTrue(transient.playing)
        assertEquals(0.175f, transient.volume, 1e-6f)
        assertEquals(0.0875f, transient.copy(scene = MusicScene.BOARD).volume, 1e-6f)
        assertTrue(playing.copy(focus = FocusState.HELD).playing)
        assertFalse(playing.copy(focus = FocusState.NONE).playing) // waiting for the grant
    }

    @Test
    fun music_offUnderASting_backAfter_keepsFocus() {
        val sting = playing.copy(sting = true)
        assertFalse(sting.playing)
        assertTrue(sting.wanted) // focus is kept, so it comes back without asking again
        assertTrue(sting.copy(sting = false).playing)
        assertEquals(0.35f, sting.copy(sting = false).volume, 0f)
    }

    @Test
    fun music_sameSceneOnEveryNonPlayScreen_soItNeverRestartsBetweenThem() {
        // Settings, About, onboarding... all MENU: moving between them changes nothing.
        assertEquals(playing, playing.copy(scene = MusicScene.MENU))
        assertEquals(0.35f, playing.volume, 0f)
    }

    @Test
    fun soundPool_limits() {
        assertEquals(6, SoundLevels.MAX_STREAMS)
    }
}
