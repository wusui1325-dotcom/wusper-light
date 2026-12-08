package com.wusper.light.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wusper.light.audio.RhythmMode
import com.wusper.light.audio.SamplingRateSpec
import com.wusper.light.ui.theme.MonoColors
import kotlin.math.roundToInt

@Composable
fun MainScreen(
    selectedAudioName: String?,
    selectedMode: RhythmMode,
    sensitivity: Float,
    samplingRateHz: Int,
    isAutoTuning: Boolean,
    autoTuneNote: String?,
    onImportAudio: () -> Unit,
    onSelectMode: (RhythmMode) -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onSamplingRateChange: (Int) -> Unit,
    onAutoTune: () -> Unit,
    onStartDjMode: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MonoColors.Canvas)
            .systemBarsPadding()
    ) {
        val isWideLayout = maxWidth >= 600.dp || (maxWidth > maxHeight && maxWidth >= 480.dp)
        val horizontalPadding = when {
            maxWidth >= 900.dp -> 48.dp
            maxWidth >= 600.dp -> 32.dp
            else -> 20.dp
        }
        val verticalPadding = if (maxHeight < 480.dp) 14.dp else 22.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
            contentAlignment = Alignment.Center
        ) {
            if (isWideLayout) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 1080.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        HeaderBrand()
                        EpilepsyWarningBanner()
                        ModeSelectorSection(
                            selectedMode = selectedMode,
                            onSelectMode = onSelectMode
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        AudioImportCard(
                            selectedAudioName = selectedAudioName,
                            onImportAudio = onImportAudio
                        )
                        ParameterTuningSection(
                            sensitivity = sensitivity,
                            samplingRateHz = samplingRateHz,
                            isAutoTuning = isAutoTuning,
                            autoTuneNote = autoTuneNote,
                            onSensitivityChange = onSensitivityChange,
                            onSamplingRateChange = onSamplingRateChange,
                            onAutoTune = onAutoTune
                        )
                        StartDjButton(
                            enabled = selectedAudioName != null,
                            onClick = onStartDjMode
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    HeaderBrand()
                    EpilepsyWarningBanner()
                    AudioImportCard(
                        selectedAudioName = selectedAudioName,
                        onImportAudio = onImportAudio
                    )
                    ModeSelectorSection(
                        selectedMode = selectedMode,
                        onSelectMode = onSelectMode
                    )
                    ParameterTuningSection(
                        sensitivity = sensitivity,
                        samplingRateHz = samplingRateHz,
                        isAutoTuning = isAutoTuning,
                        autoTuneNote = autoTuneNote,
                        onSensitivityChange = onSensitivityChange,
                        onSamplingRateChange = onSamplingRateChange,
                        onAutoTune = onAutoTune
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    StartDjButton(
                        enabled = selectedAudioName != null,
                        onClick = onStartDjMode
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderBrand() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MonoColors.PureWhite),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = "Wusper Light",
                tint = MonoColors.PureBlack,
                modifier = Modifier.size(24.dp)
            )
        }
        Column {
            Text(
                text = "WUSPER LIGHT",
                style = MaterialTheme.typography.headlineMedium,
                color = MonoColors.PureWhite,
                letterSpacing = 1.6.sp
            )
            Text(
                text = "MONOCHROME RHYTHM STROBE",
                style = MaterialTheme.typography.labelMedium,
                color = MonoColors.TextMuted,
                letterSpacing = 1.4.sp
            )
        }
    }
}

@Composable
private fun EpilepsyWarningBanner() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MonoColors.Surface,
        border = BorderStroke(1.dp, MonoColors.BorderStrong)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MonoColors.PureWhite.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = "安全警告",
                    tint = MonoColors.PureWhite,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "光敏性癲癇請勿使用",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MonoColors.PureWhite
                )
                Text(
                    text = "DJ 模式將自動提升亮度與音量並產生高速黑白閃爍，輕觸任意處可隨時退出",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MonoColors.TextSecondary,
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp
                )
            }
        }
    }
}

@Composable
private fun AudioImportCard(
    selectedAudioName: String?,
    onImportAudio: () -> Unit
) {
    val hasAudio = selectedAudioName != null

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MonoColors.Surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (hasAudio) MonoColors.PureWhite.copy(alpha = 0.45f) else MonoColors.Border
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AudioFile,
                    contentDescription = null,
                    tint = MonoColors.PureWhite,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "音頻來源",
                    style = MaterialTheme.typography.labelMedium,
                    color = MonoColors.TextSecondary,
                    letterSpacing = 1.2.sp
                )
            }

            if (hasAudio) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MonoColors.SurfaceElevated)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "已導入",
                        tint = MonoColors.PureWhite,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = selectedAudioName ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MonoColors.PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Text(
                    text = "尚未選擇裝置音頻檔案",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MonoColors.TextMuted
                )
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onImportAudio),
                shape = RoundedCornerShape(16.dp),
                color = if (hasAudio) MonoColors.SurfaceElevated else MonoColors.PureWhite,
                border = if (hasAudio) BorderStroke(1.dp, MonoColors.BorderStrong) else null
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (hasAudio) Icons.Rounded.SwapHoriz else Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = if (hasAudio) MonoColors.PureWhite else MonoColors.PureBlack,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (hasAudio) "重新導入音頻" else "導入裝置音頻",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (hasAudio) MonoColors.PureWhite else MonoColors.PureBlack
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeSelectorSection(
    selectedMode: RhythmMode,
    onSelectMode: (RhythmMode) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MonoColors.Surface,
        border = BorderStroke(1.dp, MonoColors.Border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Equalizer,
                    contentDescription = null,
                    tint = MonoColors.PureWhite,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "光影過渡模式",
                    style = MaterialTheme.typography.labelMedium,
                    color = MonoColors.TextSecondary,
                    letterSpacing = 1.2.sp
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ModeOptionItem(
                    mode = RhythmMode.SMOOTH,
                    icon = Icons.Rounded.Waves,
                    selected = selectedMode == RhythmMode.SMOOTH,
                    onClick = { onSelectMode(RhythmMode.SMOOTH) }
                )
                ModeOptionItem(
                    mode = RhythmMode.DIRECT,
                    icon = Icons.Rounded.FlashOn,
                    selected = selectedMode == RhythmMode.DIRECT,
                    onClick = { onSelectMode(RhythmMode.DIRECT) }
                )
                ModeOptionItem(
                    mode = RhythmMode.INTENSITY_SMOOTH,
                    icon = Icons.Rounded.Equalizer,
                    selected = selectedMode == RhythmMode.INTENSITY_SMOOTH,
                    onClick = { onSelectMode(RhythmMode.INTENSITY_SMOOTH) }
                )
            }
        }
    }
}

@Composable
private fun ModeOptionItem(
    mode: RhythmMode,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) MonoColors.PureWhite else MonoColors.SurfaceElevated,
        animationSpec = tween(durationMillis = 160),
        label = "mode_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MonoColors.PureBlack else MonoColors.TextPrimary,
        animationSpec = tween(durationMillis = 160),
        label = "mode_fg"
    )
    val subColor by animateColorAsState(
        targetValue = if (selected) Color(0xFF3F3F46) else MonoColors.TextSecondary,
        animationSpec = tween(durationMillis = 160),
        label = "mode_sub"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) MonoColors.PureWhite else MonoColors.Border
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) MonoColors.PureBlack.copy(alpha = 0.1f)
                        else MonoColors.PureWhite.copy(alpha = 0.08f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = mode.title,
                    tint = contentColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = mode.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor
                )
                Text(
                    text = mode.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 12.5.sp,
                    color = subColor
                )
            }

            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) MonoColors.PureBlack else MonoColors.BorderStrong
                    )
            )
        }
    }
}

@Composable
private fun ParameterTuningSection(
    sensitivity: Float,
    samplingRateHz: Int,
    isAutoTuning: Boolean,
    autoTuneNote: String?,
    onSensitivityChange: (Float) -> Unit,
    onSamplingRateChange: (Int) -> Unit,
    onAutoTune: () -> Unit
) {
    val monoSliderColors = SliderDefaults.colors(
        thumbColor = MonoColors.PureWhite,
        activeTrackColor = MonoColors.PureWhite,
        inactiveTrackColor = MonoColors.BorderStrong,
        activeTickColor = Color.Transparent,
        inactiveTickColor = Color.Transparent
    )
    val rateStepIndex = SamplingRateSpec.indexOfNearest(samplingRateHz)
    val maxStepIndex = (SamplingRateSpec.STEPS.size - 1).toFloat()

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MonoColors.Surface,
        border = BorderStroke(1.dp, MonoColors.Border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = MonoColors.PureWhite,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "參數調節",
                        style = MaterialTheme.typography.labelMedium,
                        color = MonoColors.TextSecondary,
                        letterSpacing = 1.2.sp
                    )
                }

                Surface(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(enabled = !isAutoTuning, onClick = onAutoTune),
                    shape = CircleShape,
                    color = MonoColors.PureWhite
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isAutoTuning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                color = MonoColors.PureBlack,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AutoFixHigh,
                                contentDescription = "一鍵調配參數",
                                tint = MonoColors.PureBlack,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = if (isAutoTuning) "分析中…" else "一鍵調配參數",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MonoColors.PureBlack,
                            letterSpacing = 0.2.sp
                        )
                    }
                }
            }

            // Sensitivity slider
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sensors,
                            contentDescription = "敏感度",
                            tint = MonoColors.TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "敏感度",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MonoColors.TextPrimary
                        )
                    }
                    Text(
                        text = "${(sensitivity * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MonoColors.PureWhite
                    )
                }

                Slider(
                    value = sensitivity,
                    onValueChange = onSensitivityChange,
                    valueRange = 0.10f..1.00f,
                    colors = monoSliderColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Sampling rate slider (15 Hz -> 4K Hz) + quick presets (60Hz / 120Hz / 2K / 4K)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = "採樣率",
                            tint = MonoColors.TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "採樣率",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MonoColors.TextPrimary
                        )
                    }
                    Text(
                        text = SamplingRateSpec.formatLabel(samplingRateHz),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MonoColors.PureWhite
                    )
                }

                Slider(
                    value = rateStepIndex.toFloat(),
                    onValueChange = { rawIdx ->
                        val idx = rawIdx.roundToInt().coerceIn(0, SamplingRateSpec.STEPS.lastIndex)
                        onSamplingRateChange(SamplingRateSpec.STEPS[idx])
                    },
                    valueRange = 0f..maxStepIndex,
                    steps = SamplingRateSpec.STEPS.size - 2,
                    colors = monoSliderColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SamplingRateSpec.QUICK_PRESETS.forEach { presetHz ->
                        val isSelected = samplingRateHz == presetHz
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSamplingRateChange(presetHz) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MonoColors.PureWhite else MonoColors.SurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MonoColors.PureWhite else MonoColors.Border
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = null,
                                    tint = if (isSelected) MonoColors.PureBlack else MonoColors.TextSecondary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = SamplingRateSpec.formatShortChip(presetHz),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) MonoColors.PureBlack else MonoColors.TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            if (!autoTuneNote.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MonoColors.SurfaceElevated)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MonoColors.PureWhite,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = autoTuneNote,
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 12.sp,
                        color = MonoColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun StartDjButton(
    enabled: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (enabled) MonoColors.PureWhite else MonoColors.SurfaceElevated
    val fgColor = if (enabled) MonoColors.PureBlack else MonoColors.TextMuted

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .clip(RoundedCornerShape(30.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(30.dp),
        color = bgColor,
        border = if (!enabled) BorderStroke(1.dp, MonoColors.Border) else null
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "開始 DJ 模式",
                tint = fgColor,
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (enabled) "開始 DJ 模式" else "請先導入音頻以開始",
                style = MaterialTheme.typography.titleMedium,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = fgColor
            )
        }
    }
}
