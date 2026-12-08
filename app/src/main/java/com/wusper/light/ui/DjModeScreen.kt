package com.wusper.light.ui

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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

/**
 * High-refresh, zero-recomposition GPU Canvas DJ strobe screen.
 * Synchronizes directly with display vsync via withFrameNanos and reads brightness
 * exclusively inside the Canvas draw lambda to eliminate Compose layout/recomposition overhead.
 */
@Composable
fun DjModeScreen(
    mode: RhythmMode,
    sensitivity: Float,
    samplingRateHz: Int,
    processor: RhythmAudioProcessor,
    onExit: () -> Unit
) {
    BackHandler(onBack = onExit)

    // State read only inside Canvas draw scope -> skips composition & layout on every frame
    val brightnessState = remember { mutableFloatStateOf(0f) }
    var showHint by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(1400L)
        showHint = false
    }

    val hintAlpha by animateFloatAsState(
        targetValue = if (showHint) 0.50f else 0f,
        animationSpec = tween(durationMillis = 420),
        label = "hint_alpha"
    )

    LaunchedEffect(mode, sensitivity, samplingRateHz, processor) {
        var current = 0f
        var lastFrameNanos = 0L
        var lastSampleNanos = 0L

        // When DSP sampling rate >= 120 Hz (including 2K / 4K), schedule on every single display vsync.
        // Only throttle display sampling when the user explicitly selects a low rate (< 120 Hz).
        val throttleDisplaySampling = samplingRateHz < 120
        val sampleIntervalNanos = if (throttleDisplaySampling) {
            1_000_000_000L / samplingRateHz.coerceIn(15, 119)
        } else {
            0L
        }

        val sens = sensitivity.coerceIn(0.10f, 1.00f)
        // Aggressive trigger thresholds & tight punchy strobe hold
        val peakThreshold = (0.78f - sens * 0.34f).coerceIn(0.42f, 0.76f)
        val beatHoldMs = (46L + (sens * 32f).toLong()).coerceIn(46L, 78L)

        var sampledTarget = 0f

        while (true) {
            withFrameNanos { frameNanos ->
                val dt = if (lastFrameNanos == 0L) {
                    1f / 120f
                } else {
                    ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.0005f, 0.05f)
                }
                lastFrameNanos = frameNanos

                val shouldSample = !throttleDisplaySampling ||
                    lastSampleNanos == 0L ||
                    (frameNanos - lastSampleNanos) >= sampleIntervalNanos

                if (shouldSample) {
                    lastSampleNanos = frameNanos
                    val nowMs = SystemClock.elapsedRealtime()
                    val elapsedSinceBeat = nowMs - processor.lastBeatTimeMs
                    val intensity = processor.consumeFrameIntensity()
                    val beatStrength = processor.lastBeatStrength
                    val active = processor.isAudioActive

                    sampledTarget = when (mode) {
                        RhythmMode.DIRECT -> {
                            // Ultra-aggressive binary hard strobe: pure white or pure black, zero transition
                            if (!active) {
                                0f
                            } else if (elapsedSinceBeat in 0L..beatHoldMs || intensity >= peakThreshold) {
                                1f
                            } else {
                                0f
                            }
                        }

                        RhythmMode.SMOOTH -> {
                            // Aggressive beat-driven binary target with snappy attack & smooth falloff
                            if (!active) {
                                0f
                            } else if (elapsedSinceBeat in 0L..(beatHoldMs + 14L) || intensity >= (peakThreshold - 0.04f)) {
                                1f
                            } else {
                                0f
                            }
                        }

                        RhythmMode.INTENSITY_SMOOTH -> {
                            // Aggressive high-contrast rhythmic surge following beat strength & energy
                            if (!active) {
                                0f
                            } else {
                                val beatBoost = if (elapsedSinceBeat in 0L..110L) {
                                    (1f - elapsedSinceBeat / 110f) * 0.55f * beatStrength
                                } else {
                                    0f
                                }
                                val raw = (intensity * 0.95f + beatBoost).coerceIn(0f, 1f)
                                // Hard noise-floor gate so troughs plunge to pure black
                                if (raw < 0.08f) 0f else raw
                            }
                        }
                    }
                }

                current = when (mode) {
                    RhythmMode.DIRECT -> sampledTarget

                    RhythmMode.SMOOTH -> {
                        // Fast aggressive rise (~22ms), clean rhythmic decay (~90ms)
                        val rate = if (sampledTarget > current) 44f else 11.5f
                        val next = current + (sampledTarget - current) * (1f - exp(-rate * dt))
                        if (next < 0.005f) 0f else if (next > 0.995f) 1f else next
                    }

                    RhythmMode.INTENSITY_SMOOTH -> {
                        // Snappy surge (~25ms), fluid punchy falloff (~75ms)
                        val rate = if (sampledTarget > current) 40f else 13.5f
                        val next = current + (sampledTarget - current) * (1f - exp(-rate * dt))
                        if (next < 0.005f) 0f else next.coerceIn(0f, 1f)
                    }
                }
                brightnessState.floatValue = current
            }
        }
    }

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onExit
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val b = brightnessState.floatValue
            drawRect(color = Color(b, b, b, 1f))
        }

        if (hintAlpha > 0.01f) {
            Text(
                text = "輕觸任意處返回主界面",
                color = Color.White.copy(alpha = hintAlpha),
                fontSize = 13.sp,
                modifier = Modifier.padding(bottom = 36.dp)
            )
        }
    }
}
