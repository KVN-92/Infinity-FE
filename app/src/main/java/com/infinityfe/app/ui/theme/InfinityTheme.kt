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

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.infinityfe.app.display.FrontendSection
import kotlin.math.cos
import kotlin.math.sin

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

    // Unique 5-page signature accent palette (each page icon & page theme has a distinct color)
    const val LocalLibraryAccentArgb: Long = 0xFFA855F7L
    val LocalLibraryAccent = Color(LocalLibraryAccentArgb)
    const val RommAccentArgb: Long = 0xFFF97316L
    val RommAccent = Color(RommAccentArgb)
    val RommAccentSecondary = Color(0xFFFB923C)
    val RommAccentLight = Color(0xFFFBBF24)
    const val RaAccentArgb: Long = 0xFFFACC15L
    val RaAccent = Color(RaAccentArgb)
    const val DownloadsAccentArgb: Long = 0xFF38BDF8L
    val DownloadsAccent = Color(DownloadsAccentArgb)
    const val SettingsAccentArgb: Long = 0xFF10B981L
    val SettingsAccent = Color(SettingsAccentArgb)

    fun sectionSignatureColor(section: FrontendSection): Color = when (section) {
        FrontendSection.LOCAL_LIBRARY -> LocalLibraryAccent
        FrontendSection.ROMM_SERVER -> RommAccent
        FrontendSection.RETRO_ACHIEVEMENTS -> RaAccent
        FrontendSection.DOWNLOADS -> DownloadsAccent
        FrontendSection.SETTINGS -> SettingsAccent
    }

    fun sectionSignatureArgb(section: FrontendSection): Long = when (section) {
        FrontendSection.LOCAL_LIBRARY -> LocalLibraryAccentArgb
        FrontendSection.ROMM_SERVER -> RommAccentArgb
        FrontendSection.RETRO_ACHIEVEMENTS -> RaAccentArgb
        FrontendSection.DOWNLOADS -> DownloadsAccentArgb
        FrontendSection.SETTINGS -> SettingsAccentArgb
    }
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
    return composed {
        val infiniteTransition = rememberInfiniteTransition(label = "neonAuroraWaveTransition")
        val wavePhaseState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (Math.PI * 2.0).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "auroraWavePhase"
        )
        val wavePath = remember { Path() }
        val secondaryWavePath = remember { Path() }

        Modifier
            .background(InfinityColors.ObsidianBase)
            .drawBehind {
                val w = size.width
                val h = size.height
                val maxDim = maxOf(w, h).coerceAtLeast(1f)
                val phase = wavePhaseState.value
                val driftX = cos(phase) * (w * 0.025f)
                val driftY = sin(phase) * (h * 0.025f)

                // 1. Primary top-left and bottom-right ambient aurora nebula clouds with gentle orbital drift
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.22f),
                            InfinityColors.AuroraViolet.copy(alpha = 0.12f),
                            InfinityColors.ObsidianContainer.copy(alpha = 0.52f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.22f + driftX, h * 0.18f + driftY),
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
                        center = Offset(w * 0.78f - driftX, h * 0.78f - driftY),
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

                // 3. Flowing sinusoidal aurora wave ribbons (~4.5s continuous wave cycle)
                val segments = 24
                val primaryAmp = h * 0.042f
                val secondaryAmp = h * 0.028f
                wavePath.reset()
                secondaryWavePath.reset()

                for (i in 0..segments) {
                    val t = i.toFloat() / segments.toFloat()
                    val x = w * t
                    val baseDiagonalY = h * (0.82f - 0.64f * t)
                    val primaryWaveOffset = sin(t * Math.PI.toFloat() * 2.2f - phase) * primaryAmp +
                        cos(t * Math.PI.toFloat() * 1.1f - phase * 0.5f) * (primaryAmp * 0.45f)
                    val secondaryWaveOffset = sin(t * Math.PI.toFloat() * 1.8f - phase + 1.1f) * secondaryAmp
                    val y1 = baseDiagonalY + primaryWaveOffset
                    val y2 = h * (0.86f - 0.72f * t) + secondaryWaveOffset

                    if (i == 0) {
                        wavePath.moveTo(x, y1)
                        secondaryWavePath.moveTo(x, y2)
                    } else {
                        wavePath.lineTo(x, y1)
                        secondaryWavePath.lineTo(x, y2)
                    }
                }

                val ribbonBrush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        accent.copy(alpha = 0.16f),
                        secondaryAccent.copy(alpha = 0.20f),
                        Color.Transparent
                    ),
                    start = Offset(0f, h * 0.82f),
                    end = Offset(w, h * 0.18f)
                )
                drawPath(
                    path = wavePath,
                    brush = ribbonBrush,
                    style = Stroke(width = maxDim * 0.085f, cap = StrokeCap.Round)
                )
                drawPath(
                    path = wavePath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.14f),
                            accent.copy(alpha = 0.28f),
                            secondaryAccent.copy(alpha = 0.24f),
                            Color.Transparent
                        ),
                        start = Offset(0f, h * 0.82f),
                        end = Offset(w, h * 0.18f)
                    ),
                    style = Stroke(width = 2.2f, cap = StrokeCap.Round)
                )
                drawPath(
                    path = secondaryWavePath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            secondaryAccent.copy(alpha = 0.15f),
                            accent.copy(alpha = 0.18f),
                            Color.Transparent
                        ),
                        start = Offset(w * 0.08f, h * 0.86f),
                        end = Offset(w * 0.92f, h * 0.14f)
                    ),
                    style = Stroke(width = 1.4f, cap = StrokeCap.Round)
                )

                // 4. Subtle ambient stardust light nodes with gentle wave bobbing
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
                for ((idx, pair) in starNormalizedOffsets.withIndex()) {
                    val (nx, ny) = pair
                    val sx = w * nx
                    val sy = h * ny + sin(phase + idx * 0.9f) * 3.5f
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
}

@Composable
fun InfinityTheme(
    accentColorArgb: Long = 0xFF38BDF8L,
    buttonGlyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.XBOX,
    buttonGlyphGeneration: ButtonGlyphGeneration = ButtonGlyphGeneration.defaultFor(buttonGlyphStyle),
    content: @Composable () -> Unit
) {
    val targetAccent = remember(accentColorArgb) { Color(accentColorArgb) }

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
        LocalAccentColor provides targetAccent,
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
