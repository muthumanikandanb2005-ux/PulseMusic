package com.manikandan.media3.audio

import com.manikandan.domain.data.player.AudioEffects
import com.manikandan.domain.data.player.CinematicAudioEffect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CinematicKernelTest {
    @Test
    fun `first stereo sample is processed without zero lag or interchannel skew`() {
        val kernel = CinematicKernel()
        kernel.configure(48000, 2)
        kernel.sync(AudioEffects(delay = null, reverb = null, cinematic = CinematicAudioEffect(speedSeconds = 8, depth = 0.7f)))
        assertFalse(kernel.isBypassed)

        kernel.beginBuffer()
        kernel.processStereo(12000, 12000)

        // At azimuth theta = 0 (center front), symmetric L/R input must produce identical non-zero stereo pair
        assertEquals(kernel.outputLeftShort, kernel.outputRightShort)
        assertTrue(kernel.outputLeftShort > 1000)
    }

    @Test
    fun `bypass clears on flush and stays within pcm16 range`() {
        val kernel = CinematicKernel()
        kernel.configure(44100, 2)
        kernel.sync(AudioEffects.NONE)
        assertTrue(kernel.isBypassed)

        kernel.sync(AudioEffects(delay = null, reverb = null, cinematic = CinematicAudioEffect(speedSeconds = 6, depth = 1.0f)))
        kernel.beginBuffer()
        for (i in 0 until 2000) {
            kernel.processStereo(32000, -32000)
            assertTrue(kernel.outputLeftShort in Short.MIN_VALUE..Short.MAX_VALUE)
            assertTrue(kernel.outputRightShort in Short.MIN_VALUE..Short.MAX_VALUE)
        }
        kernel.flush()
        assertEquals(0.toShort(), kernel.outputLeftShort)
        assertEquals(0.toShort(), kernel.outputRightShort)
    }
}
