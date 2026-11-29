package com.manikandan.media3.audio

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.manikandan.domain.data.player.AudioEffects
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Unified Master DSP [AudioProcessor] consolidating all real-time PCM16 effects into a single
 * pipeline stage inside `DefaultAudioSink`:
 * [Equalizer] -> [Echo] -> [ConvolutionReverb] -> [Cinematic/8D] -> [DolbyAtmos] -> [CrossfadeFilter] -> [SleepFade].
 *
 * Why this replaces 7 separate chained [BaseAudioProcessor] nodes on ExoPlayer's playback thread:
 * - When all DSP effects are off/flat (the default for most playback), the entire buffer passes
 *   through with **1** DirectByteBuffer copy instead of **7** sequential allocations/copies (~85%
 *   less audio-thread CPU & memory traffic), preventing audio starvation/popping during screen
 *   lock/unlock CPU frequency scaling.
 * - Individual `*Kernel` and `*AudioProcessor` classes remain standalone and directly testable.
 */
@UnstableApi
class MasterDspAudioProcessor(
    private val curve: () -> EqualizerCurve,
    private val effects: () -> AudioEffects,
    private val sleepFadeGain: () -> Float,
    val crossfadeFilter: CrossfadeFilterAudioProcessor = CrossfadeFilterAudioProcessor(),
) : BaseAudioProcessor() {
    private val equalizer = EqualizerAudioProcessor(curve)
    private val echo = EchoAudioProcessor(effects)
    private val reverb = ConvolutionReverbAudioProcessor(effects)
    private val cinematic = CinematicAudioProcessor(effects)
    private val dolbyAtmos = DolbyAtmosAudioProcessor(effects)
    private val sleepFade = SleepFadeAudioProcessor(sleepFadeGain)

    private val chain: Array<BaseAudioProcessor> =
        arrayOf(equalizer, echo, reverb, cinematic, dolbyAtmos, crossfadeFilter, sleepFade)

    private var passthroughFormat: AudioProcessor.AudioFormat = AudioProcessor.AudioFormat.NOT_SET
    private var reverbWasActive = false
    private val stageWasActive = BooleanArray(chain.size)

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            passthroughFormat = AudioProcessor.AudioFormat.NOT_SET
            return AudioProcessor.AudioFormat.NOT_SET
        }
        var format = inputAudioFormat
        for (processor in chain) {
            format = processor.configure(format)
            if (format == AudioProcessor.AudioFormat.NOT_SET && processor === equalizer) {
                passthroughFormat = AudioProcessor.AudioFormat.NOT_SET
                return AudioProcessor.AudioFormat.NOT_SET
            }
        }
        passthroughFormat = inputAudioFormat
        reverbWasActive = false
        stageWasActive.fill(false)
        return inputAudioFormat
    }

    override fun onFlush() {
        for (processor in chain) {
            processor.flush()
        }
        reverbWasActive = false
        stageWasActive.fill(false)
    }

    override fun onReset() {
        for (processor in chain) {
            processor.reset()
        }
        passthroughFormat = AudioProcessor.AudioFormat.NOT_SET
        reverbWasActive = false
        stageWasActive.fill(false)
    }

    override fun onQueueEndOfStream() {
        if (reverbWasActive) {
            reverb.queueEndOfStream()
            reverbWasActive = false
        }
        for (i in chain.indices) {
            if (stageWasActive[i]) {
                chain[i].flush()
                stageWasActive[i] = false
            }
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val eqCurve = curve()
        val currentEffects = effects()
        val sleepGain = sleepFadeGain()
        val hasCrossfade = crossfadeFilter.enabled
        val hasReverb = currentEffects.reverb != null

        // If every DSP module is bypassed and reverb has no pending overlap-save dry tail to flush,
        // execute a single native bulk copy directly to output.
        val allBypassed =
            eqCurve.isFlat &&
                currentEffects.delay == null &&
                !hasReverb &&
                !reverbWasActive &&
                currentEffects.cinematic == null &&
                currentEffects.dolbyAtmos == null &&
                !hasCrossfade &&
                sleepGain >= 1f

        if (allBypassed) {
            for (i in chain.indices) {
                if (stageWasActive[i]) {
                    chain[i].flush()
                    stageWasActive[i] = false
                }
            }
            val output = replaceOutputBuffer(remaining)
            output.order(ByteOrder.nativeOrder())
            output.put(inputBuffer)
            output.flip()
            return
        }

        val reverbPendingTail = reverbWasActive
        reverbWasActive = hasReverb

        var currentBuffer = inputBuffer
        var skipReverbThisPass = !hasReverb && !reverbPendingTail
        for (i in chain.indices) {
            val processor = chain[i]
            if (!processor.isActive) {
                stageWasActive[i] = false
                continue
            }
            // Skip completely inactive stages so active effects (e.g. EQ alone) don't pay for 6 extra copies.
            val skipStage =
                when {
                    processor === equalizer -> eqCurve.isFlat
                    processor === echo -> currentEffects.delay == null
                    processor === reverb -> skipReverbThisPass
                    processor === cinematic -> currentEffects.cinematic == null
                    processor === dolbyAtmos -> currentEffects.dolbyAtmos == null
                    processor === crossfadeFilter -> !hasCrossfade
                    processor === sleepFade -> sleepGain >= 1f
                    else -> false
                }
            if (skipStage) {
                if (stageWasActive[i]) {
                    processor.flush()
                    stageWasActive[i] = false
                }
                continue
            }

            if (!currentBuffer.hasRemaining()) break
            stageWasActive[i] = true
            processor.queueInput(currentBuffer)
            val produced = processor.output
            currentBuffer = produced
            // Consume dry backlog once on the transition off reverb, then flush & skip afterwards.
            if (processor === reverb && !hasReverb) {
                reverbWasActive = false
                skipReverbThisPass = true
                stageWasActive[i] = false
            }
        }

        val finalRemaining = currentBuffer.remaining()
        if (finalRemaining <= 0) {
            replaceOutputBuffer(0).flip()
            return
        }
        val out = replaceOutputBuffer(finalRemaining)
        out.order(ByteOrder.nativeOrder())
        out.put(currentBuffer)
        out.flip()
    }
}
