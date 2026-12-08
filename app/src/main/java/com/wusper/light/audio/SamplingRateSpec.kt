package com.wusper.light.audio

object SamplingRateSpec {
    /** Supported DSP analysis sampling rate steps from 15 Hz up to 4K (4000 Hz). */
    val STEPS: List<Int> = listOf(15, 30, 60, 120, 240, 500, 1000, 2000, 4000)

    /** Quick-select presets shown as compact monochrome chips. */
    val QUICK_PRESETS: List<Int> = listOf(60, 120, 2000, 4000)

    fun indexOfNearest(hz: Int): Int {
        var bestIdx = 0
        var bestDiff = Int.MAX_VALUE
        for (i in STEPS.indices) {
            val diff = kotlin.math.abs(STEPS[i] - hz)
            if (diff < bestDiff) {
                bestDiff = diff
                bestIdx = i
            }
        }
        return bestIdx
    }

    fun formatLabel(hz: Int): String = when {
        hz >= 1000 && hz % 1000 == 0 -> "${hz / 1000}K Hz"
        hz >= 1000 -> String.format("%.1fK Hz", hz / 1000f)
        else -> "$hz Hz"
    }

    fun formatShortChip(hz: Int): String = when {
        hz >= 1000 && hz % 1000 == 0 -> "${hz / 1000}K"
        else -> "${hz}Hz"
    }
}
