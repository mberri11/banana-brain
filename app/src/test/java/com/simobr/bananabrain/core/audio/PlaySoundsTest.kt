package com.simobr.bananabrain.core.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaySoundsTest {
    @Test
    fun peelRate_0_9_plus_0_04k_cap_1_3() {
        assertEquals(0.9f, PlaySounds.peelRate(0), 1e-6f)
        assertEquals(0.94f, PlaySounds.peelRate(1), 1e-6f)
        assertEquals(1.18f, PlaySounds.peelRate(7), 1e-6f)
        assertEquals(1.3f, PlaySounds.peelRate(10), 1e-6f)
        assertEquals(1.3f, PlaySounds.peelRate(34), 1e-6f)
    }

    @Test
    fun munch_atEach25PercentEaten_notAtTheEnd() {
        val total = 11_600L // N = 8
        assertFalse(PlaySounds.munchCrossed(total, total, 8_701)) // 24.99 % eaten
        assertTrue(PlaySounds.munchCrossed(total, 8_701, 8_700)) // 25 %
        assertTrue(PlaySounds.munchCrossed(total, 5_801, 5_800)) // 50 %
        assertTrue(PlaySounds.munchCrossed(total, 2_901, 2_900)) // 75 %
        assertFalse(PlaySounds.munchCrossed(total, 2_900, 1)) // no mark between 75 % and 100 %
        assertFalse(PlaySounds.munchCrossed(total, 10, 0)) // 100 % = time up, not a munch
        assertFalse(PlaySounds.munchCrossed(total, 5_800, 5_800)) // timer standing still
    }

    @Test
    fun munch_oneFrameSkippingAMark_stillMunchesOnce() {
        assertTrue(PlaySounds.munchCrossed(10_000L, 7_600, 7_400))
    }
}
