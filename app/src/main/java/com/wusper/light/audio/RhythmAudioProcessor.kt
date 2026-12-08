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
 * Supports configurable sensitivity (0.10..1.00) and analysis sampling rate (10..120 Hz)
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

    /** Sensitivity in [0.10f, 1.00f]. Higher = easier beat trigger & stronger intensity response. */
    @Volatile
    var sensitivity: Float = 0.55f

    /** Analysis sampling rate in Hz [10, 120]. Controls window granularity & update frequency. */
    @Volatile
    var samplingRateHz: Int = 60

    private var sampleRate: Int = 44100
    private var channelCount: Int = 2
    private var encoding: Int = C.ENCODING_PCM_16BIT

    // 1-pole low-pass filter state for bass / kick isolation (~160 Hz)
    private var lowPassAlpha: Float = 0.02f
    private var lowPassState: Float = 0f

    // Window accumulator aligned to configured samplingRateHz
    private var accSumSqFull: Double = 0.0
    private var accSumSqBass: Double = 0.0
    private var accFrames: Int = 0

    // Adaptive energy trackers
    private var avgEnergy: Float = 0.02f
    private var peakEnergy: Float = 0.12f
    private var prevEnergy: Float = 0f

    fun updateParameters(newSensitivity: Float, newSamplingRateHz: Int) {
        sensitivity = newSensitivity.coerceIn(0.10f, 1.00f)
        samplingRateHz = newSamplingRateHz.coerceIn(10, 120)
    }

    fun resetMetrics() {
        latestIntensity = 0f
        lastBeatTimeMs = 0L
        lastBeatStrength = 0f
        isAudioActive = false
        lowPassState = 0f
        accSumSqFull = 0.0
        accSumSqBass = 0.0
        accFrames = 0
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
        accSumSqFull = 0.0
        accSumSqBass = 0.0
        accFrames = 0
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
        val targetHz = samplingRateHz.coerceIn(10, 120)
        val framesPerWindow = max(sampleRate / targetHz, 128)

        if (encoding == C.ENCODING_PCM_16BIT) {
            val bytesPerFrame = channels * 2
            val totalFrames = buffer.remaining() / bytesPerFrame
            if (totalFrames <= 0) return
            for (i in 0 until totalFrames) {
                var mono = 0f
                for (c in 0 until channels) {
                    mono += buffer.short / 32768f
                }
                mono /= channels
                lowPassState += lowPassAlpha * (mono - lowPassState)
                accSumSqFull += (mono * mono).toDouble()
                accSumSqBass += (lowPassState * lowPassState).toDouble()
                accFrames++
                if (accFrames >= framesPerWindow) {
                    commitWindow()
                }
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
                accSumSqFull += (mono * mono).toDouble()
                accSumSqBass += (lowPassState * lowPassState).toDouble()
                accFrames++
                if (accFrames >= framesPerWindow) {
                    commitWindow()
                }
            }
        }
    }

    private fun commitWindow() {
        val frames = accFrames
        if (frames <= 0) return

        val fullRms = sqrt(accSumSqFull / frames).toFloat()
        val bassRms = sqrt(accSumSqBass / frames).toFloat()
        accSumSqFull = 0.0
        accSumSqBass = 0.0
        accFrames = 0

        val energy = 0.72f * bassRms + 0.28f * fullRms
        val sens = sensitivity.coerceIn(0.10f, 1.00f)

        // Adapt baseline smoothing slightly to samplingRateHz so time-constant stays consistent (~0.4s)
        val windowSec = frames.toFloat() / sampleRate.toFloat()
        val avgAlpha = (windowSec / 0.42f).coerceIn(0.02f, 0.30f)
        val peakDecay = (1f - windowSec / 1.8f).coerceIn(0.92f, 0.996f)

        avgEnergy = avgEnergy * (1f - avgAlpha) + energy * avgAlpha
        peakEnergy = max(energy, peakEnergy * peakDecay).coerceAtLeast(0.045f)

        // Sensitivity shapes floor, gain, onset threshold, and beat cooldown
        val gain = 0.65f + sens * 0.80f // 0.73x .. 1.45x
        val floor = avgEnergy * (0.45f - sens * 0.25f)
        val span = max(peakEnergy - floor, 0.022f)
        val rawNorm = (((energy - floor) / span) * gain).coerceIn(0f, 1f)
        val shaped = rawNorm.pow(1.25f - sens * 0.30f)

        latestIntensity = shaped
        isAudioActive = energy > 0.002f

        val nowMs = SystemClock.elapsedRealtime()
        val delta = energy - prevEnergy
        val thresholdFactor = 1.56f - sens * 0.48f // 1.51x (low sens) -> 1.08x (high sens)
        val minDelta = 0.0055f - sens * 0.0040f
        val cooldownMs = (165L - (sens * 85f).toLong()).coerceIn(75L, 165L)

        val threshold = max(avgEnergy * thresholdFactor, 0.012f)
        if (energy > threshold && delta > minDelta && (nowMs - lastBeatTimeMs) >= cooldownMs) {
            lastBeatTimeMs = nowMs
            val ratio = (energy / max(avgEnergy, 0.01f)) - 1.0f
            lastBeatStrength = (ratio * gain).coerceIn(0.45f, 1.0f)
        }
        prevEnergy = energy
    }
}
