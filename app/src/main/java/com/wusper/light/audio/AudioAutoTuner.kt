package com.wusper.light.audio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class AutoTuneResult(
    val sensitivity: Float,
    val samplingRateHz: Int,
    val summary: String
)

object AudioAutoTuner {

    fun presetForMode(mode: RhythmMode): AutoTuneResult = when (mode) {
        RhythmMode.SMOOTH -> AutoTuneResult(
            sensitivity = 0.65f,
            samplingRateHz = 120,
            summary = "已套用「平滑」高動態建議參數"
        )
        RhythmMode.DIRECT -> AutoTuneResult(
            sensitivity = 0.75f,
            samplingRateHz = 2000,
            summary = "已套用「直接」2K 激進建議參數"
        )
        RhythmMode.INTENSITY_SMOOTH -> AutoTuneResult(
            sensitivity = 0.60f,
            samplingRateHz = 1000,
            summary = "已套用「強度平滑」1K 建議參數"
        )
    }

    suspend fun analyzeAndTune(
        context: Context,
        uri: Uri?,
        mode: RhythmMode
    ): AutoTuneResult = withContext(Dispatchers.IO) {
        if (uri == null) return@withContext presetForMode(mode)

        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(context, uri, null)
            var audioTrackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val trackFormat = extractor.getTrackFormat(i)
                val mime = trackFormat.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    format = trackFormat
                    break
                }
            }
            if (audioTrackIndex < 0 || format == null) {
                return@withContext presetForMode(mode)
            }

            extractor.selectTrack(audioTrackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return@withContext presetForMode(mode)
            val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                format.getLong(MediaFormat.KEY_DURATION)
            } else {
                0L
            }

            if (durationUs > 16_000_000L) {
                extractor.seekTo(durationUs / 4L, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            }

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            var sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else {
                44100
            }
            var channelCount = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else {
                2
            }

            val cutoffHz = 180.0
            var lowPassAlpha = computeLowPassAlpha(sampleRate, cutoffHz)
            var lowPassState = 0f

            val windowEnergies = ArrayList<Float>(512)
            val windowDurationSec = 0.020 // 20ms analysis hops
            var framesPerWindow = max((sampleRate * windowDurationSec).toInt(), 256)
            var accFull = 0.0
            var accBass = 0.0
            var accFrames = 0

            val bufferInfo = MediaCodec.BufferInfo()
            var inputDone = false
            val maxWindows = 350 // ~7 seconds
            val startWallMs = System.currentTimeMillis()

            while (windowEnergies.size < maxWindows && (System.currentTimeMillis() - startWallMs) < 2200L) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(5000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(
                                    inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                inputDone = true
                            } else {
                                codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, 5000L)
                if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && bufferInfo.size > 0) {
                        val slice = outBuf.duplicate().order(ByteOrder.nativeOrder())
                        slice.position(bufferInfo.offset)
                        slice.limit(bufferInfo.offset + bufferInfo.size)
                        val bytesPerFrame = max(channelCount, 1) * 2
                        val frameCount = slice.remaining() / bytesPerFrame
                        for (f in 0 until frameCount) {
                            var mono = 0f
                            for (c in 0 until channelCount) {
                                mono += slice.short / 32768f
                            }
                            mono /= channelCount
                            lowPassState += lowPassAlpha * (mono - lowPassState)
                            accFull += (mono * mono).toDouble()
                            accBass += (lowPassState * lowPassState).toDouble()
                            accFrames++
                            if (accFrames >= framesPerWindow) {
                                val fullRms = sqrt(accFull / accFrames).toFloat()
                                val bassRms = sqrt(accBass / accFrames).toFloat()
                                windowEnergies.add(0.68f * bassRms + 0.32f * fullRms)
                                accFull = 0.0
                                accBass = 0.0
                                accFrames = 0
                                if (windowEnergies.size >= maxWindows) break
                            }
                        }
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                } else if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    val outFormat = codec.outputFormat
                    if (outFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                        sampleRate = outFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    }
                    if (outFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                        channelCount = outFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    }
                    lowPassAlpha = computeLowPassAlpha(sampleRate, cutoffHz)
                    framesPerWindow = max((sampleRate * windowDurationSec).toInt(), 256)
                }
            }

            if (windowEnergies.size < 20) {
                return@withContext presetForMode(mode)
            }

            val mean = windowEnergies.average().toFloat().coerceAtLeast(0.005f)
            val peak = windowEnergies.maxOrNull() ?: mean
            val crest = (peak / mean).coerceIn(1.0f, 6.0f)

            var onsets = 0
            var lastOnsetIdx = -10
            val threshold = mean * 1.24f
            for (i in 1 until windowEnergies.size) {
                val e = windowEnergies[i]
                if (e > threshold && e > windowEnergies[i - 1] && (i - lastOnsetIdx) >= 5) {
                    onsets++
                    lastOnsetIdx = i
                }
            }
            val analyzedSec = windowEnergies.size * windowDurationSec
            val beatsPerSec = (onsets / analyzedSec).toFloat()
            val estBpm = (beatsPerSec * 60f).roundToInt().coerceIn(60, 210)

            var sensitivity = when {
                crest >= 3.2f -> 0.55f
                crest >= 2.3f -> 0.65f
                crest >= 1.6f -> 0.75f
                else -> 0.85f
            }
            if (mode == RhythmMode.DIRECT) sensitivity += 0.08f
            if (mode == RhythmMode.INTENSITY_SMOOTH) sensitivity -= 0.04f
            sensitivity = ((sensitivity * 20f).roundToInt() / 20f).coerceIn(0.30f, 0.95f)

            val targetHz = when {
                estBpm >= 150 && mode == RhythmMode.DIRECT -> 4000
                estBpm >= 135 -> 2000
                estBpm >= 115 -> 1000
                estBpm >= 95 -> 240
                else -> 120
            }

            AutoTuneResult(
                sensitivity = sensitivity,
                samplingRateHz = targetHz,
                summary = "已依音頻自動調配（約 $estBpm BPM · ${SamplingRateSpec.formatLabel(targetHz)}）"
            )
        } catch (_: Exception) {
            presetForMode(mode)
        } finally {
            try {
                codec?.stop()
            } catch (_: Exception) {
            }
            try {
                codec?.release()
            } catch (_: Exception) {
            }
            try {
                extractor.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun computeLowPassAlpha(sampleRate: Int, cutoffHz: Double): Float {
        val sr = max(sampleRate, 8000).toDouble()
        val rc = 1.0 / (2.0 * PI * cutoffHz)
        val dt = 1.0 / sr
        return (dt / (rc + dt)).toFloat().coerceIn(0.001f, 0.5f)
    }
}
