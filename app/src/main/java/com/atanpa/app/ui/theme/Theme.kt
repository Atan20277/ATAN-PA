package com.atanpa.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object GlassColors {
    val BackgroundTop = Color(0xFF0B0D14)
    val BackgroundMid = Color(0xFF171B2E)
    val BackgroundBottom = Color(0xFF0C1E24)
    val Accent = Color(0xFF8B5CF6)
    val Accent2 = Color(0xFF22D3EE)
    val GlassFillTop = Color(0x24FFFFFF)
    val GlassFillBottom = Color(0x0DFFFFFF)
    val GlassStroke = Color(0x33FFFFFF)
    val TextPrimary = Color(0xFFF5F7FF)
    val TextMuted = Color(0xFFA9B0C6)
    val Danger = Color(0xFFFF6B6B)
}

private val GlassScheme = darkColorScheme(
    primary = GlassColors.Accent,
    onPrimary = Color.White,
    secondary = GlassColors.Accent2,
    onSecondary = Color(0xFF04252B),
    background = GlassColors.BackgroundTop,
    onBackground = GlassColors.TextPrimary,
    surface = Color(0xFF141827),
    onSurface = GlassColors.TextPrimary,
    surfaceVariant = Color(0xFF1E2438),
    onSurfaceVariant = GlassColors.TextMuted,
    outline = GlassColors.GlassStroke,
    error = GlassColors.Danger,
)

@Composable
fun AtanPaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GlassScheme,
        content = content,
    )
}
