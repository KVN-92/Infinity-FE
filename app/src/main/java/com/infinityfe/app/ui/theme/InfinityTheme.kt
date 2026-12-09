package com.infinityfe.app.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.infinityfe.app.R
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
import com.infinityfe.app.data.prefs.ButtonGlyphStyle

object InfinityColors {
    val OledBlack = Color(0xFF000000)
    val ObsidianBase = Color(0xFF07080C)
    val ObsidianContainer = Color(0xFF0B0D13)
    val ObsidianElevated = Color(0xFF10131C)
    val HairlineBorder = Color(0xFF1E2433)

    // Semantic aliases preserved for existing callers mapped to Console OS Obsidian tokens
    val SpaceBase = ObsidianBase
    val MidnightViolet = ObsidianContainer
    val DeepVioletGlow = ObsidianElevated
    val NeonCyan = Color(0xFF38BDF8)
    val NeonViolet = Color(0xFF818CF8)
    val NeonMagenta = Color(0xFFE879F9)
    val NeonLime = Color(0xFF4ADE80)
    val SurfaceObsidian = ObsidianContainer
    val SurfaceElevated = ObsidianElevated
    val SurfaceCard = Color(0xFF141824)
    val BorderSubtle = HairlineBorder
    val BorderCyan = Color(0x8838BDF8)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFFB4BED4)
    val TextMuted = Color(0xFF7B87A6)
    val Success = Color(0xFF22C55E)
    val Warning = Color(0xFFF59E0B)
    val Danger = Color(0xFFEF4444)
    val DefaultAccent = NeonCyan
    const val RommAccentArgb: Long = 0xFFF59E0BL
    val RommAccent = Color(RommAccentArgb)
    val RommAccentSecondary = Color(0xFFFB923C)
    val RommAccentLight = Color(0xFFFBBF24)
}

val InfinityDisplayFont = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.SemiBold),
    Font(R.font.space_grotesk, FontWeight.Bold)
)

val InfinityBodyFont = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val InfinityMonoFont = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

val LocalAccentColor = compositionLocalOf { InfinityColors.DefaultAccent }
val LocalButtonGlyphStyle = compositionLocalOf { ButtonGlyphStyle.XBOX }
val LocalButtonGlyphGeneration = compositionLocalOf { ButtonGlyphGeneration.XBOX_SERIES }

private val InfinityTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = InfinityDisplayFont,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = InfinityDisplayFont,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = InfinityDisplayFont,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleLarge = TextStyle(
        fontFamily = InfinityDisplayFont,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleMedium = TextStyle(
        fontFamily = InfinityDisplayFont,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyLarge = TextStyle(
        fontFamily = InfinityBodyFont,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontFamily = InfinityBodyFont,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle(
        fontFamily = InfinityBodyFont,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontFamily = InfinityDisplayFont,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold
    ),
    labelMedium = TextStyle(
        fontFamily = InfinityBodyFont,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.4.sp
    ),
    labelSmall = TextStyle(
        fontFamily = InfinityMonoFont,
        fontSize = 10.sp,
        lineHeight = 12.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.4.sp
    )
)

fun Modifier.neonAmbientBackdrop(
    accent: Color = InfinityColors.DefaultAccent,
    enabled: Boolean = true
): Modifier {
    if (!enabled) return this
    return this
        .background(InfinityColors.ObsidianBase)
        .drawBehind {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.16f),
                        InfinityColors.ObsidianContainer.copy(alpha = 0.45f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.25f, size.height * 0.18f),
                    radius = maxOf(size.width, size.height) * 0.78f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.11f),
                        InfinityColors.ObsidianElevated.copy(alpha = 0.35f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.78f, size.height * 0.76f),
                    radius = maxOf(size.width, size.height) * 0.72f
                )
            )
        }
}

@Composable
fun InfinityTheme(
    accentColorArgb: Long = 0xFF38BDF8L,
    buttonGlyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.XBOX,
    buttonGlyphGeneration: ButtonGlyphGeneration = ButtonGlyphGeneration.defaultFor(buttonGlyphStyle),
    content: @Composable () -> Unit
) {
    val targetAccent = remember(accentColorArgb) { Color(accentColorArgb) }
    val animatedAccent by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "accentColor"
    )

    val scheme = remember(targetAccent) {
        darkColorScheme(
            primary = targetAccent,
            onPrimary = InfinityColors.ObsidianBase,
            primaryContainer = targetAccent.copy(alpha = 0.18f),
            onPrimaryContainer = InfinityColors.TextPrimary,
            secondary = targetAccent.copy(alpha = 0.82f),
            onSecondary = InfinityColors.ObsidianBase,
            background = InfinityColors.ObsidianBase,
            onBackground = InfinityColors.TextPrimary,
            surface = InfinityColors.ObsidianContainer,
            onSurface = InfinityColors.TextPrimary,
            surfaceVariant = InfinityColors.ObsidianElevated,
            onSurfaceVariant = InfinityColors.TextSecondary,
            outline = InfinityColors.HairlineBorder,
            error = InfinityColors.Danger,
            onError = InfinityColors.TextPrimary
        )
    }

    val resolvedGen = remember(buttonGlyphStyle, buttonGlyphGeneration) {
        ButtonGlyphGeneration.resolveFor(buttonGlyphStyle, buttonGlyphGeneration)
    }
    CompositionLocalProvider(
        LocalAccentColor provides animatedAccent,
        LocalButtonGlyphStyle provides buttonGlyphStyle,
        LocalButtonGlyphGeneration provides resolvedGen
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = InfinityTypography,
            content = content
        )
    }
}
