package com.infinityfe.app.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object InfinityColors {
    val OledBlack = Color(0xFF000000)
    val SpaceBase = Color(0xFF04030A)
    val MidnightViolet = Color(0xFF130B2E)
    val DeepVioletGlow = Color(0xFF2E1065)
    val NeonCyan = Color(0xFF22D3EE)
    val NeonViolet = Color(0xFFA855F7)
    val NeonMagenta = Color(0xFFE879F9)
    val NeonLime = Color(0xFF4ADE80)
    val SurfaceObsidian = Color(0xFF0B0917)
    val SurfaceElevated = Color(0xFF130F24)
    val SurfaceCard = Color(0xFF1B1532)
    val BorderSubtle = Color(0x36A855F7)
    val BorderCyan = Color(0x8822D3EE)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFFB4BED4)
    val TextMuted = Color(0xFF7B87A6)
    val Success = Color(0xFF22C55E)
    val Warning = Color(0xFFF59E0B)
    val Danger = Color(0xFFEF4444)
    val DefaultAccent = NeonCyan
}

val LocalAccentColor = staticCompositionLocalOf { InfinityColors.DefaultAccent }

private val InfinityTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 30.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleLarge = TextStyle(
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontSize = 13.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold
    ),
    labelMedium = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.4.sp
    ),
    labelSmall = TextStyle(
        fontSize = 10.sp,
        lineHeight = 12.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.5.sp
    )
)

fun Modifier.neonAmbientBackdrop(
    accent: Color = InfinityColors.NeonCyan,
    enabled: Boolean = true
): Modifier {
    if (!enabled) return this
    return this
        .background(InfinityColors.SpaceBase)
        .drawBehind {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        InfinityColors.MidnightViolet.copy(alpha = 0.85f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.22f, size.height * 0.18f),
                    radius = maxOf(size.width, size.height) * 0.78f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        InfinityColors.DeepVioletGlow.copy(alpha = 0.48f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.78f, size.height * 0.28f),
                    radius = maxOf(size.width, size.height) * 0.65f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.50f, size.height * 0.88f),
                    radius = maxOf(size.width, size.height) * 0.72f
                )
            )
        }
}

@Composable
fun InfinityTheme(
    accentColorArgb: Long = 0xFF22D3EEL,
    content: @Composable () -> Unit
) {
    val animatedAccent by animateColorAsState(
        targetValue = Color(accentColorArgb),
        animationSpec = tween(durationMillis = 260),
        label = "accentColor"
    )

    val scheme = darkColorScheme(
        primary = animatedAccent,
        onPrimary = InfinityColors.OledBlack,
        primaryContainer = animatedAccent.copy(alpha = 0.20f),
        onPrimaryContainer = InfinityColors.TextPrimary,
        secondary = animatedAccent.copy(alpha = 0.85f),
        onSecondary = InfinityColors.OledBlack,
        background = InfinityColors.SpaceBase,
        onBackground = InfinityColors.TextPrimary,
        surface = InfinityColors.SurfaceObsidian,
        onSurface = InfinityColors.TextPrimary,
        surfaceVariant = InfinityColors.SurfaceElevated,
        onSurfaceVariant = InfinityColors.TextSecondary,
        outline = InfinityColors.BorderSubtle,
        error = InfinityColors.Danger,
        onError = InfinityColors.TextPrimary
    )

    CompositionLocalProvider(LocalAccentColor provides animatedAccent) {
        MaterialTheme(
            colorScheme = scheme,
            typography = InfinityTypography,
            content = content
        )
    }
}
