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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.wusper.light.ui.theme.MonoColors

@Composable
fun MainScreen(
    selectedAudioName: String?,
    selectedMode: RhythmMode,
    onImportAudio: () -> Unit,
    onSelectMode: (RhythmMode) -> Unit,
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
        val verticalPadding = if (maxHeight < 480.dp) 14.dp else 24.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
            contentAlignment = Alignment.Center
        ) {
            if (isWideLayout) {
                // Tablet / 3:2 / 16:10 / 16:9 Landscape two-pane streamlined layout
                Row(
                    modifier = Modifier
                        .widthIn(max = 1040.dp)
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
                        AudioImportCard(
                            selectedAudioName = selectedAudioName,
                            onImportAudio = onImportAudio
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        ModeSelectorSection(
                            selectedMode = selectedMode,
                            onSelectMode = onSelectMode
                        )
                        StartDjButton(
                            enabled = selectedAudioName != null,
                            onClick = onStartDjMode
                        )
                    }
                }
            } else {
                // Phone Portrait (16:9, 19.5:9, 20:9, etc.) single-column streamlined layout
                Column(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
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
                    Spacer(modifier = Modifier.height(4.dp))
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
                    text = "DJ 模式將產生高速黑白光影閃爍，開始後輕觸任意處可隨時退出",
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

            // Streamlined flat import / re-import button with icon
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
