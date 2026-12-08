package com.wusper.light.ui

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wusper.light.audio.RhythmAudioProcessor
import com.wusper.light.audio.RhythmMode
import kotlinx.coroutines.delay
import kotlin.math.exp

@Composable
fun DjModeScreen(
    mode: RhythmMode,
    sensitivity: Float,
    samplingRateHz: Int,
    processor: RhythmAudioProcessor,
    onExit: () -> Unit
) {
    BackHandler(onBack = onExit)

    // Starts pure black (0f) and reacts to rhythm in real time
    var brightness by remember { mutableFloatStateOf(0f) }
    var showHint by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(1600L)
        showHint = false
    }

    val hintAlpha by animateFloatAsState(
        targetValue = if (showHint) 0.55f else 0f,
        animationSpec = tween(durationMillis = 500),
        label = "hint_alpha"
    )

    LaunchedEffect(mode, sensitivity, samplingRateHz, processor) {
        var current = 0f
        var lastFrameNanos = 0L
        var lastSampleNanos = 0L
        val sampleIntervalNanos = (1_000_000_000L / samplingRateHz.coerceIn(10, 120))
        val sens = sensitivity.coerceIn(0.10f, 1.00f)
        val peakThreshold = (0.94f - sens * 0.30f).coerceIn(0.60f, 0.92f)
        val beatHoldMs = (80L + (sens * 35f).toLong()).coerceIn(80L, 115L)

        var sampledTarget = 0f

        while (true) {
            withFrameNanos { frameNanos ->
                val dt = if (lastFrameNanos == 0L) {
                    1f / 60f
                } else {
                    ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                }
                lastFrameNanos = frameNanos

                // Re-sample audio state according to user-selected sampling rate
                if (lastSampleNanos == 0L || (frameNanos - lastSampleNanos) >= sampleIntervalNanos) {
                    lastSampleNanos = frameNanos
                    val nowMs = SystemClock.elapsedRealtime()
                    val elapsedSinceBeat = nowMs - processor.lastBeatTimeMs
                    val intensity = processor.latestIntensity
                    val beatStrength = processor.lastBeatStrength
                    val active = processor.isAudioActive

                    sampledTarget = when (mode) {
                        RhythmMode.DIRECT -> {
                            if (!active) {
                                0f
                            } else if (elapsedSinceBeat in 0L..beatHoldMs || intensity > peakThreshold) {
                                1f
                            } else {
                                0f
                            }
                        }

                        RhythmMode.SMOOTH -> {
                            if (!active) {
                                0f
                            } else if (elapsedSinceBeat in 0L..(beatHoldMs + 12L) || intensity > (peakThreshold - 0.04f)) {
                                1f
                            } else {
                                0f
                            }
                        }

                        RhythmMode.INTENSITY_SMOOTH -> {
                            if (!active) {
                                0f
                            } else {
                                val beatAccent = if (elapsedSinceBeat in 0L..140L) {
                                    (1f - elapsedSinceBeat / 140f) * 0.35f * beatStrength
                                } else {
                                    0f
                                }
                                (intensity * 0.85f + beatAccent).coerceIn(0f, 1f)
                            }
                        }
                    }
                }

                current = when (mode) {
                    RhythmMode.DIRECT -> sampledTarget

                    RhythmMode.SMOOTH -> {
                        val rate = if (sampledTarget > current) 22f else 7.5f
                        val next = current + (sampledTarget - current) * (1f - exp(-rate * dt))
                        if (next < 0.004f) 0f else if (next > 0.996f) 1f else next
                    }

                    RhythmMode.INTENSITY_SMOOTH -> {
                        val rate = if (sampledTarget > current) 20f else 8.5f
                        val next = current + (sampledTarget - current) * (1f - exp(-rate * dt))
                        if (next < 0.004f) 0f else next.coerceIn(0f, 1f)
                    }
                }
                brightness = current
            }
        }
    }

    val interactionSource = remember { MutableInteractionSource() }
    val bgColor = Color(brightness, brightness, brightness, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onExit
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        if (hintAlpha > 0.01f) {
            Text(
                text = "輕觸任意處返回主界面",
                color = if (brightness > 0.5f) {
                    Color.Black.copy(alpha = hintAlpha)
                } else {
                    Color.White.copy(alpha = hintAlpha)
                },
                fontSize = 13.sp,
                modifier = Modifier.padding(bottom = 36.dp)
            )
        }
    }
}
