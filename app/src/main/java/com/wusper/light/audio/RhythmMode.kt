package com.wusper.light.audio

enum class RhythmMode(
    val title: String,
    val subtitle: String
) {
    SMOOTH(
        title = "平滑",
        subtitle = "節奏黑白平滑過渡"
    ),
    DIRECT(
        title = "直接",
        subtitle = "節奏直接切換，無過渡"
    ),
    INTENSITY_SMOOTH(
        title = "強度平滑",
        subtitle = "隨節奏強度流暢過渡"
    )
}
