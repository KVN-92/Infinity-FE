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
    val ObsidianBase = Color(0xFF070A14)
    val ObsidianContainer = Color(0xFF0C1222)
    val ObsidianElevated = Color(0xFF121A30)
    val HairlineBorder = Color(0xFF22304E)

    // Midnight-Indigo & Cyan-Magenta Neon Glass palette tokens
    val GlassSurfaceTop = Color(0xDC18243E)
    val GlassSurfaceBottom = Color(0xEC0D1426)
    val GlassSurfaceFocusedTop = Color(0xE81F3052)
    val GlassSurfaceFocusedBottom = Color(0xF2101A31)
    val GlassInnerChamberTop = Color(0xCC1E2D4F)
    val GlassInnerChamberBottom = Color(0xD8111A30)
    val BentoCardTop = Color(0xE2152038)
    val BentoCardBottom = Color(0xEE0B1121)
    val GlassRimHighlight = Color(0x42FFFFFF)
    val GlassRimShadow = Color(0x16FFFFFF)
    val AuroraCyan = Color(0xFF00F0FF)
    val AuroraEmerald = Color(0xFF10B981)
    val AuroraViolet = Color(0xFFA855F7)
    val AuroraMagenta = Color(0xFFE879F9)
    val AuroraGold = Color(0xFFF59E0B)
    val AuroraLime = Color(0xFF22C55E)
    val AuroraCoral = Color(0xFFF43F5E)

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
    val SurfaceCard = Color(0xFF141E34)
    val BorderSubtle = HairlineBorder
    val BorderCyan = Color(0x8838BDF8)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFFB8C7E2)
    val TextMuted = Color(0xFF7E90B0)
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
    secondaryAccent: Color = InfinityColors.AuroraMagenta,
    enabled: Boolean = true
): Modifier {
    if (!enabled) return this
    return this
        .background(InfinityColors.ObsidianBase)
        .drawBehind {
            val w = size.width
            val h = size.height
            val maxDim = maxOf(w, h).coerceAtLeast(1f)

            // 1. Primary top-left cyan and bottom-right magenta-indigo ambient aurora nebula clouds
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.22f),
                        InfinityColors.AuroraViolet.copy(alpha = 0.12f),
                        InfinityColors.ObsidianContainer.copy(alpha = 0.52f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.22f, h * 0.18f),
                    radius = maxDim * 0.82f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        secondaryAccent.copy(alpha = 0.18f),
                        InfinityColors.AuroraViolet.copy(alpha = 0.11f),
                        InfinityColors.ObsidianElevated.copy(alpha = 0.42f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.78f, h * 0.78f),
                    radius = maxDim * 0.76f
                )
            )

            // 2. Subtle holographic perspective tech grid mesh
            val gridCols = 14
            val gridRows = 9
            val gridLineColor = accent.copy(alpha = 0.055f)
            val colStep = w / gridCols.toFloat()
            val rowStep = h / gridRows.toFloat()
            for (c in 1 until gridCols) {
                val x = c * colStep
                drawLine(
                    color = gridLineColor,
                    start = Offset(x, 0f),
                    end = Offset(x, h),
                    strokeWidth = 1f
                )
            }
            for (r in 1 until gridRows) {
                val y = r * rowStep
                drawLine(
                    color = gridLineColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1f
                )
            }

            // 3. Sweeping diagonal aurora light ribbons
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        accent.copy(alpha = 0.15f),
                        secondaryAccent.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    start = Offset(0f, h * 0.82f),
                    end = Offset(w, h * 0.18f)
                ),
                start = Offset(0f, h * 0.82f),
                end = Offset(w, h * 0.18f),
                strokeWidth = maxDim * 0.09f
            )
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.09f),
                        accent.copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    start = Offset(w * 0.08f, h * 0.86f),
                    end = Offset(w * 0.92f, h * 0.14f)
                ),
                start = Offset(w * 0.08f, h * 0.86f),
                end = Offset(w * 0.92f, h * 0.14f),
                strokeWidth = 1.5f
            )

            // 4. Subtle ambient stardust light nodes
            val starNormalizedOffsets = arrayOf(
                0.12f to 0.22f,
                0.28f to 0.74f,
                0.44f to 0.15f,
                0.63f to 0.84f,
                0.82f to 0.26f,
                0.91f to 0.64f,
                0.18f to 0.52f,
                0.73f to 0.42f
            )
            for ((nx, ny) in starNormalizedOffsets) {
                val sx = w * nx
                val sy = h * ny
                drawCircle(
                    color = accent.copy(alpha = 0.20f),
                    radius = 3.5f,
                    center = Offset(sx, sy)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.42f),
                    radius = 1.3f,
                    center = Offset(sx, sy)
                )
            }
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
