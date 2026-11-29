package com.manikandan.media3.audio

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import com.manikandan.domain.data.player.AudioEffects
import com.manikandan.domain.data.player.CinematicAudioEffect
import com.manikandan.domain.data.player.DelayEffect
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

@UnstableApi
class MasterDspAudioProcessorTest {
    private fun pcm16Buffer(samples: ShortArray): ByteBuffer =
        ByteBuffer
            .allocateDirect(samples.size * 2)
            .order(ByteOrder.nativeOrder())
            .apply {
                asShortBuffer().put(samples)
                rewind()
            }

    private fun readPcm16(buffer: ByteBuffer): ShortArray {
        val count = buffer.remaining() / 2
        return ShortArray(count) { buffer.order(ByteOrder.nativeOrder()).short }
    }

    @Test
    fun bypassPreservesSamplesExactly() {
        val processor =
            MasterDspAudioProcessor(
                curve = { EqualizerCurve.FLAT },
                effects = { AudioEffects.NONE },
                sleepFadeGain = { 1f },
            )
        processor.configure(AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_PCM_16BIT))
        processor.flush()

        val input = shortArrayOf(100, -100, 4200, -4200, 12_000, -12_000)
        processor.queueInput(pcm16Buffer(input))
        val output = readPcm16(processor.output)
        assertArrayEquals(input, output)
    }

    @Test
    fun disablingActiveStageFlushesStateCleanly() {
        var currentEffects = AudioEffects(delay = DelayEffect(timeMs = 20, feedback = 0.5f, mix = 0.5f), reverb = null)
        val processor =
            MasterDspAudioProcessor(
                curve = { EqualizerCurve.FLAT },
                effects = { currentEffects },
                sleepFadeGain = { 1f },
            )
        processor.configure(AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_PCM_16BIT))
        processor.flush()

        // Feed a loud impulse with Echo enabled so the delay ring buffer holds non-zero energy.
        val impulse = ShortArray(960) { idx -> if (idx < 2) 10_000 else 0 }
        processor.queueInput(pcm16Buffer(impulse))
        val wetOut = readPcm16(processor.output)
        assertEquals(impulse.size, wetOut.size)

        // Disable Echo, process silent buffer (triggers stage transition flush), then re-enable with silence.
        currentEffects = AudioEffects.NONE
        val silence = ShortArray(960) { 0 }
        processor.queueInput(pcm16Buffer(silence))
        val bypassedOut = readPcm16(processor.output)
        assertArrayEquals(silence, bypassedOut)

        // Wait 20ms+ worth of silence with Echo back on: flushed ring must emit pure silence (no stale echo pop).
        currentEffects = AudioEffects(delay = DelayEffect(timeMs = 20, feedback = 0.5f, mix = 0.5f), reverb = null)
        processor.queueInput(pcm16Buffer(silence))
        val reEnabledSilence = readPcm16(processor.output)
        assertTrue(
            "Expected flushed delay ring after stage bypass, found non-zero tail",
            reEnabledSilence.all { it.toInt() == 0 },
        )

        // End of stream after active stage completes cleanly without throwing.
        currentEffects = AudioEffects(delay = null, reverb = null, cinematic = CinematicAudioEffect())
        processor.queueInput(pcm16Buffer(shortArrayOf(500, 500, -500, -500)))
        processor.output
        processor.queueEndOfStream()
        processor.reset()
    }
}
