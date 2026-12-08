package com.wusper.light.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object MonoColors {
    val PureBlack = Color(0xFF000000)
    val Canvas = Color(0xFF09090B)
    val Surface = Color(0xFF121215)
    val SurfaceElevated = Color(0xFF18181C)
    val Border = Color(0xFF27272A)
    val BorderStrong = Color(0xFF3F3F46)
    val PureWhite = Color(0xFFFFFFFF)
    val TextPrimary = Color(0xFFFAFAFA)
    val TextSecondary = Color(0xFFA1A1AA)
    val TextMuted = Color(0xFF71717A)
}

private val MonochromeScheme = darkColorScheme(
    primary = MonoColors.PureWhite,
    onPrimary = MonoColors.PureBlack,
    secondary = MonoColors.TextPrimary,
    onSecondary = MonoColors.PureBlack,
    background = MonoColors.Canvas,
    onBackground = MonoColors.TextPrimary,
    surface = MonoColors.Surface,
    onSurface = MonoColors.TextPrimary,
    surfaceVariant = MonoColors.SurfaceElevated,
    onSurfaceVariant = MonoColors.TextSecondary,
    outline = MonoColors.Border
)

private val MonochromeTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        letterSpacing = (-0.5).sp,
        lineHeight = 32.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        letterSpacing = (-0.2).sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 0.6.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun WusperLightTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MonochromeScheme,
        typography = MonochromeTypography,
        content = content
    )
}
