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
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * High-rate (up to 4K Hz) aggressive real-time PCM rhythm & transient processor.
 * Combines sub-bass kick energy, percussive transient flux, and peak-hold latching
 * so sub-millisecond transients detected at 2K/4K Hz are never missed between display frames.
 */
@OptIn(UnstableApi::class)
class RhythmAudioProcessor : BaseAudioProcessor() {

    @Volatile
    var latestIntensity: Float = 0f
        private set

    /** Peak-hold intensity latched across high-rate (2K/4K) DSP windows until consumed by the display frame. */
    @Volatile
    private var latchedIntensity: Float = 0f

    @Volatile
    var lastBeatTimeMs: Long = 0L
        private set

    @Volatile
    var lastBeatStrength: Float = 0f
        private set

    @Volatile
    var isAudioActive: Boolean = false
        private set

    /** Sensitivity in [0.10f, 1.00f]. Higher = more aggressive trigger & stronger response. */
    @Volatile
    var sensitivity: Float = 0.65f

    /** DSP analysis sampling rate in Hz [15, 4000]. */
    @Volatile
    var samplingRateHz: Int = 120

    private var sampleRate: Int = 44100
    private var channelCount: Int = 2
    private var encoding: Int = C.ENCODING_PCM_16BIT

    // 1-pole low-pass filter (~180 Hz) for punchy kick/bass isolation
    private var lowPassAlpha: Float = 0.025f
    private var lowPassState: Float = 0f
    private var prevMonoSample: Float = 0f

    // Window accumulator aligned to configured samplingRateHz (down to ~11 frames @ 4K Hz)
    private var accSumSqFull: Double = 0.0
    private var accSumSqBass: Double = 0.0
    private var accSumFlux: Double = 0.0
    private var accFrames: Int = 0

    // Adaptive energy trackers
    private var avgEnergy: Float = 0.015f
    private var peakEnergy: Float = 0.09f
    private var prevEnergy: Float = 0f

    fun updateParameters(newSensitivity: Float, newSamplingRateHz: Int) {
        sensitivity = newSensitivity.coerceIn(0.10f, 1.00f)
        samplingRateHz = newSamplingRateHz.coerceIn(15, 4000)
    }

    /**
     * Atomically reads the peak intensity captured since the last display frame
     * and resets the latch to the current instantaneous intensity.
     */
    fun consumeFrameIntensity(): Float {
        val peak = latchedIntensity
        latchedIntensity = latestIntensity
        return max(peak, latestIntensity)
    }

    fun resetMetrics() {
        latestIntensity = 0f
        latchedIntensity = 0f
        lastBeatTimeMs = 0L
        lastBeatStrength = 0f
        isAudioActive = false
        lowPassState = 0f
        prevMonoSample = 0f
        accSumSqFull = 0.0
        accSumSqBass = 0.0
        accSumFlux = 0.0
        accFrames = 0
        avgEnergy = 0.015f
        peakEnergy = 0.09f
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

        val cutoffHz = 180.0
        val rc = 1.0 / (2.0 * PI * cutoffHz)
        val dt = 1.0 / sampleRate.toDouble()
        lowPassAlpha = (dt / (rc + dt)).toFloat().coerceIn(0.001f, 0.5f)
        return inputAudioFormat
    }

    override fun onFlush() {
        lowPassState = 0f
        prevMonoSample = 0f
        accSumSqFull = 0.0
        accSumSqBass = 0.0
        accSumFlux = 0.0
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
        val targetHz = samplingRateHz.coerceIn(15, 4000)
        // Minimum 8 frames allows real 4K Hz analysis (~11 frames @ 44.1kHz, 12 frames @ 48kHz)
        val framesPerWindow = max(sampleRate / targetHz, 8)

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
                val diff = abs(mono - prevMonoSample)
                prevMonoSample = mono

                accSumSqFull += (mono * mono).toDouble()
                accSumSqBass += (lowPassState * lowPassState).toDouble()
                accSumFlux += diff.toDouble()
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
                val diff = abs(mono - prevMonoSample)
                prevMonoSample = mono

                accSumSqFull += (mono * mono).toDouble()
                accSumSqBass += (lowPassState * lowPassState).toDouble()
                accSumFlux += diff.toDouble()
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
        val flux = (accSumFlux / frames).toFloat()
        accSumSqFull = 0.0
        accSumSqBass = 0.0
        accSumFlux = 0.0
        accFrames = 0

        // Aggressive multi-band energy: kick bass + percussive transient flux + body RMS
        val energy = 0.56f * bassRms + 0.24f * fullRms + 0.35f * flux
        val sens = sensitivity.coerceIn(0.10f, 1.00f)

        // Time-constant normalized to window duration so 15Hz and 4000Hz track energy consistently
        val windowSec = frames.toFloat() / sampleRate.toFloat()
        val avgAlpha = (windowSec / 0.26f).coerceIn(0.0008f, 0.35f)
        val peakDecay = (1f - windowSec / 1.15f).coerceIn(0.88f, 0.9998f)

        avgEnergy = avgEnergy * (1f - avgAlpha) + energy * avgAlpha
        peakEnergy = max(energy, peakEnergy * peakDecay).coerceAtLeast(0.035f)

        // Aggressive contrast expansion: hard black floor + boosted punchy peaks
        val gain = 0.85f + sens * 1.10f // 0.96x .. 1.95x
        val floor = avgEnergy * (0.58f - sens * 0.30f)
        val span = max(peakEnergy - floor, 0.018f)
        val rawNorm = (((energy - floor) / span) * gain).coerceIn(0f, 1f)
        val shaped = rawNorm.pow(1.10f - sens * 0.35f).coerceIn(0f, 1f)

        latestIntensity = shaped
        if (shaped > latchedIntensity) {
            latchedIntensity = shaped
        }
        isAudioActive = energy > 0.0018f

        val nowMs = SystemClock.elapsedRealtime()
        val delta = energy - prevEnergy
        // Aggressive onset threshold & tight cooldown for rapid EDM / drum hits
        val thresholdFactor = 1.38f - sens * 0.34f // 1.35x (low sens) -> 1.04x (max sens)
        val minDelta = (0.0038f - sens * 0.0030f).coerceAtLeast(0.0004f)
        val cooldownMs = (98L - (sens * 60f).toLong()).coerceIn(38L, 98L)

        val threshold = max(avgEnergy * thresholdFactor, 0.010f)
        if (energy > threshold && delta > minDelta && (nowMs - lastBeatTimeMs) >= cooldownMs) {
            lastBeatTimeMs = nowMs
            val ratio = (energy / max(avgEnergy, 0.008f)) - 1.0f
            lastBeatStrength = (0.55f + ratio * gain * 0.75f).coerceIn(0.55f, 1.0f)
            latchedIntensity = 1f
        }
        prevEnergy = energy
    }
}
