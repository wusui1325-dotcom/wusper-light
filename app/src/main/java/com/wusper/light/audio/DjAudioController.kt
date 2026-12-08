package com.wusper.light.audio

import android.content.Context
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink

@OptIn(UnstableApi::class)
class DjAudioController(context: Context) {

    val processor = RhythmAudioProcessor()

    private val player: ExoPlayer
    private var loudnessEnhancer: LoudnessEnhancer? = null

    init {
        val renderersFactory = object : DefaultRenderersFactory(context) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf(processor))
                    .build()
            }
        }

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        player = ExoPlayer.Builder(context, renderersFactory)
            .setAudioAttributes(audioAttributes, true)
            .build()
            .apply {
                repeatMode = Player.REPEAT_MODE_ONE
                volume = 1.0f
                addListener(object : Player.Listener {
                    override fun onAudioSessionIdChanged(audioSessionId: Int) {
                        attachLoudnessBoost(audioSessionId)
                    }
                })
            }
    }

    private fun attachLoudnessBoost(sessionId: Int) {
        releaseLoudnessEnhancer()
        if (sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId <= 0) return
        try {
            loudnessEnhancer = LoudnessEnhancer(sessionId).apply {
                // +6 dB (600 mB) clean hardware/DSP loudness boost for DJ mode
                setTargetGain(600)
                enabled = true
            }
        } catch (_: Exception) {
            loudnessEnhancer = null
        }
    }

    private fun releaseLoudnessEnhancer() {
        try {
            loudnessEnhancer?.enabled = false
            loudnessEnhancer?.release()
        } catch (_: Exception) {
        }
        loudnessEnhancer = null
    }

    fun start(uri: Uri, sensitivity: Float, samplingRateHz: Int) {
        processor.resetMetrics()
        processor.updateParameters(sensitivity, samplingRateHz)
        player.stop()
        player.clearMediaItems()
        player.volume = 1.0f
        player.setMediaItem(MediaItem.fromUri(uri))
        player.prepare()
        attachLoudnessBoost(player.audioSessionId)
        player.playWhenReady = true
    }

    fun stop() {
        player.playWhenReady = false
        player.stop()
        releaseLoudnessEnhancer()
        processor.resetMetrics()
    }

    fun release() {
        releaseLoudnessEnhancer()
        player.release()
    }
}
