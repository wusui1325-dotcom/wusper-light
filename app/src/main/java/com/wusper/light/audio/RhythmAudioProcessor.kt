package com.wusper.light.audio

import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Real-time PCM audio processor inserted into ExoPlayer's AudioSink.
 * Extracts bass-weighted beat onsets and normalized rhythmic intensity
 * without requiring RECORD_AUDIO permission.
 */
@OptIn(UnstableApi::class)
class RhythmAudioProcessor : BaseAudioProcessor() {

    @Volatile
    var latestIntensity: Float = 0f
        private set

    @Volatile
    var lastBeatTimeMs: Long = 0L
        private set

    @Volatile
    var lastBeatStrength: Float = 0f
        private set

    @Volatile
    var isAudioActive: Boolean = false
        private set

    private var sampleRate: Int = 44100
    private var channelCount: Int = 2
    private var encoding: Int = C.ENCODING_PCM_16BIT

    // 1-pole low-pass filter state for bass / kick isolation (~160 Hz)
    private var lowPassAlpha: Float = 0.02f
    private var lowPassState: Float = 0f

    // Adaptive energy trackers
    private var avgEnergy: Float = 0.02f
    private var peakEnergy: Float = 0.12f
    private var prevEnergy: Float = 0f

    fun resetMetrics() {
        latestIntensity = 0f
        lastBeatTimeMs = 0L
        lastBeatStrength = 0f
        isAudioActive = false
        lowPassState = 0f
        avgEnergy = 0.02f
        peakEnergy = 0.12f
        prevEnergy = 0f
    }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT &&
            inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT
        ) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        sampleRate = max(inputAudioFormat.sampleRate, 8000)
        channelCount = max(inputAudioFormat.channelCount, 1)
        encoding = inputAudioFormat.encoding

        val cutoffHz = 160.0
        val rc = 1.0 / (2.0 * PI * cutoffHz)
        val dt = 1.0 / sampleRate.toDouble()
        lowPassAlpha = (dt / (rc + dt)).toFloat().coerceIn(0.001f, 0.5f)
        return inputAudioFormat
    }

    override fun onFlush() {
        lowPassState = 0f
    }

    override fun onReset() {
        resetMetrics()
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val analysisSlice = inputBuffer.asReadOnlyBuffer().order(ByteOrder.nativeOrder())
        analyzeSamples(analysisSlice)

        val outBuffer = replaceOutputBuffer(remaining)
        outBuffer.put(inputBuffer)
        outBuffer.flip()
    }

    private fun analyzeSamples(buffer: ByteBuffer) {
        val channels = channelCount
        var sumSqFull = 0.0
        var sumSqBass = 0.0
        var frames = 0

        if (encoding == C.ENCODING_PCM_16BIT) {
            val bytesPerFrame = channels * 2
            val totalFrames = buffer.remaining() / bytesPerFrame
            if (totalFrames <= 0) return
            // Step lightly if buffer is huge while keeping accurate low-pass response
            for (i in 0 until totalFrames) {
                var mono = 0f
                for (c in 0 until channels) {
                    mono += buffer.short / 32768f
                }
                mono /= channels
                lowPassState += lowPassAlpha * (mono - lowPassState)
                sumSqFull += (mono * mono).toDouble()
                sumSqBass += (lowPassState * lowPassState).toDouble()
                frames++
            }
        } else if (encoding == C.ENCODING_PCM_FLOAT) {
            val bytesPerFrame = channels * 4
            val totalFrames = buffer.remaining() / bytesPerFrame
            if (totalFrames <= 0) return
            for (i in 0 until totalFrames) {
                var mono = 0f
                for (c in 0 until channels) {
                    mono += buffer.float
                }
                mono /= channels
                lowPassState += lowPassAlpha * (mono - lowPassState)
                sumSqFull += (mono * mono).toDouble()
                sumSqBass += (lowPassState * lowPassState).toDouble()
                frames++
            }
        }

        if (frames == 0) return

        val fullRms = sqrt(sumSqFull / frames).toFloat()
        val bassRms = sqrt(sumSqBass / frames).toFloat()
        val energy = 0.72f * bassRms + 0.28f * fullRms

        // Update adaptive baseline & dynamic peak
        avgEnergy = avgEnergy * 0.92f + energy * 0.08f
        peakEnergy = max(energy, peakEnergy * 0.992f).coerceAtLeast(0.05f)

        val floor = avgEnergy * 0.30f
        val span = max(peakEnergy - floor, 0.025f)
        val rawNorm = ((energy - floor) / span).coerceIn(0f, 1f)
        val shaped = rawNorm.pow(1.12f)

        latestIntensity = shaped
        isAudioActive = energy > 0.002f

        val nowMs = SystemClock.elapsedRealtime()
        val delta = energy - prevEnergy
        val threshold = max(avgEnergy * 1.28f, 0.015f)
        if (energy > threshold && delta > 0.003f && (nowMs - lastBeatTimeMs) >= 115L) {
            lastBeatTimeMs = nowMs
            val ratio = (energy / max(avgEnergy, 0.01f)) - 1.0f
            lastBeatStrength = ratio.coerceIn(0.45f, 1.0f)
        }
        prevEnergy = energy
    }
}
