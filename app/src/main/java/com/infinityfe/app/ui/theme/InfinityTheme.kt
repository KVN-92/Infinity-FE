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
import androidx.compose.ui.composed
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
import com.infinityfe.app.display.FrontendSection

object InfinityColors {
    // True OLED Neutral Obsidian surface hierarchy (zero blue/indigo tint)
    val OledBlack = Color(0xFF000000)
    val ObsidianBase = Color(0xFF050507)
    val ObsidianContainer = Color(0xFF0C0D11)
    val ObsidianElevated = Color(0xFF13151B)
    val ObsidianCapsule = Color(0xE80A0C10)
    val HairlineBorder = Color(0xFF23262F)
    val HairlineBorderFocus = Color(0xFF343946)

    // Smoked dark glass surfaces with crisp thin rims
    val GlassSurfaceTop = Color(0xE014161C)
    val GlassSurfaceBottom = Color(0xF00E1015)
    val GlassSurfaceFocusedTop = Color(0xEB1A1D25)
    val GlassSurfaceFocusedBottom = Color(0xF512141B)
    val GlassInnerChamberTop = Color(0xD80F1117)
    val GlassInnerChamberBottom = Color(0xE60A0B0F)
    val BentoCardTop = Color(0xE613151B)
    val BentoCardBottom = Color(0xF20C0D12)
    val ModalSurfaceTop = Color(0xF5171920)
    val ModalSurfaceBottom = Color(0xFA101218)
    val ModalScrim = Color(0xBD000000)
    val TrackGraphite = Color(0xFF1D2028)
    val GlassRimHighlight = Color(0x1AFFFFFF)
    val GlassRimShadow = Color(0x0DFFFFFF)

    // Default unified restrained accent: Crisp Ice Silver-Blue
    const val DefaultAccentHex: String = "#7DD3FC"
    const val DefaultAccentArgb: Long = 0xFF7DD3FCL
    val DefaultAccent = Color(DefaultAccentArgb)

    // Brushed metallic silver accents for hardware art & trim
    val BrushedSilverLight = Color(0xFFE4E7EE)
    val BrushedSilverMid = Color(0xFFA8AFBE)
    val BrushedSilverDark = Color(0xFF5A6070)
    val BrushedSilverHigh = BrushedSilverLight
    val BrushedSilverLow = BrushedSilverDark

    // Muted semantic status tokens
    val Success = Color(0xFF34A876)
    val Warning = Color(0xFFD4A754)
    val Danger = Color(0xFFD95C66)

    // Crisp OLED neutral text hierarchy
    val TextPrimary = Color(0xFFF4F5F7)
    val TextSecondary = Color(0xFFA1A6B4)
    val TextMuted = Color(0xFF6C7280)

    // Restrained semantic/unified aliases preserved for existing callers (zero rainbow chrome)
    val SpaceBase = ObsidianBase
    val MidnightViolet = ObsidianContainer
    val DeepVioletGlow = ObsidianElevated
    val SurfaceObsidian = ObsidianContainer
    val SurfaceElevated = ObsidianElevated
    val SurfaceCard = Color(0xFF12141A)
    val BorderSubtle = HairlineBorder
    val BorderCyan = Color(0x667DD3FC)
    val NeonCyan = DefaultAccent
    val NeonViolet = BrushedSilverMid
    val NeonMagenta = DefaultAccent
    val NeonLime = Success
    val AuroraCyan = DefaultAccent
    val AuroraEmerald = Success
    val AuroraViolet = BrushedSilverMid
    val AuroraMagenta = DefaultAccent
    val AuroraGold = Warning
    val AuroraLime = Success
    val AuroraCoral = Danger

    // All 5 sections share the unified restrained accent (no per-page rainbow overrides)
    const val LocalLibraryAccentArgb: Long = DefaultAccentArgb
    val LocalLibraryAccent = DefaultAccent
    const val RommAccentArgb: Long = DefaultAccentArgb
    val RommAccent = DefaultAccent
    val RommAccentSecondary = BrushedSilverMid
    val RommAccentLight = Warning
    const val RaAccentArgb: Long = DefaultAccentArgb
    val RaAccent = DefaultAccent
    const val DownloadsAccentArgb: Long = DefaultAccentArgb
    val DownloadsAccent = DefaultAccent
    const val SettingsAccentArgb: Long = DefaultAccentArgb
    val SettingsAccent = DefaultAccent

    @Suppress("UNUSED_PARAMETER")
    fun sectionSignatureColor(section: FrontendSection): Color = DefaultAccent

    @Suppress("UNUSED_PARAMETER")
    fun sectionSignatureArgb(section: FrontendSection): Long = DefaultAccentArgb
}

val RESTRAINED_THEME_SWATCHES: List<Pair<String, String>> = listOf(
    "#7DD3FC" to "Ice Silver",
    "#E4E4E7" to "Platinum",
    "#60A5FA" to "Steel Cobalt",
    "#34D399" to "Soft Jade",
    "#E5B567" to "Warm Amber",
    "#E06C75" to "Muted Crimson"
)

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
val LocalBackdropGlowColor = compositionLocalOf { InfinityColors.DefaultAccent }
val LocalButtonGlyphStyle = compositionLocalOf { ButtonGlyphStyle.XBOX }
val LocalButtonGlyphGeneration = compositionLocalOf { ButtonGlyphGeneration.XBOX_SERIES }

private val InfinityTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = InfinityDisplayFont,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.4).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = InfinityDisplayFont,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = InfinityDisplayFont,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.15).sp
    ),
    titleLarge = TextStyle(
        fontFamily = InfinityDisplayFont,
        fontSize = 17.sp,
        lineHeight = 22.sp,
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
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.85.sp
    ),
    labelSmall = TextStyle(
        fontFamily = InfinityMonoFont,
        fontSize = 10.sp,
        lineHeight = 13.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.4.sp,
        fontFeatureSettings = "tnum"
    )
)

/**
 * Calm single-tone radial ambient obsidian backdrop.
 * Removes animated aurora waves, perspective grids, and stardust for a serene
 * OLED finish and minimal 120Hz GPU overhead. Uses [LocalBackdropGlowColor] when
 * no explicit accent override is passed so Local Library can subtly reflect box art
 * while all UI chrome stays unified to [LocalAccentColor].
 */
fun Modifier.neonAmbientBackdrop(
    accent: Color = Color.Unspecified,
    @Suppress("UNUSED_PARAMETER") secondaryAccent: Color = Color.Unspecified,
    enabled: Boolean = true
): Modifier {
    if (!enabled) return this
    return composed {
        val resolvedTarget = if (accent != Color.Unspecified) accent else LocalBackdropGlowColor.current
        val animatedGlow by animateColorAsState(
            targetValue = resolvedTarget,
            animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
            label = "obsidianBackdropGlow"
        )

        Modifier
            .background(InfinityColors.ObsidianBase)
            .drawBehind {
                val w = size.width
                val h = size.height
                val maxDim = maxOf(w, h).coerceAtLeast(1f)

                // Calm top-left single-tone radial ambient wash fading cleanly into OLED near-black
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            animatedGlow.copy(alpha = 0.14f),
                            animatedGlow.copy(alpha = 0.045f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.24f, h * 0.16f),
                        radius = maxDim * 0.84f
                    )
                )
                // Very subtle neutral charcoal bottom-right atmospheric lift
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            InfinityColors.ObsidianElevated.copy(alpha = 0.36f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.82f, h * 0.86f),
                        radius = maxDim * 0.72f
                    )
                )
            }
    }
}

@Composable
fun InfinityTheme(
    accentColorArgb: Long = InfinityColors.DefaultAccentArgb,
    backdropGlowColorArgb: Long = accentColorArgb,
    buttonGlyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.XBOX,
    buttonGlyphGeneration: ButtonGlyphGeneration = ButtonGlyphGeneration.defaultFor(buttonGlyphStyle),
    content: @Composable () -> Unit
) {
    val targetAccent = remember(accentColorArgb) { Color(accentColorArgb) }
    val targetBackdropGlow = remember(backdropGlowColorArgb) { Color(backdropGlowColorArgb) }

    val scheme = remember(targetAccent) {
        darkColorScheme(
            primary = targetAccent,
            onPrimary = InfinityColors.ObsidianBase,
            primaryContainer = targetAccent.copy(alpha = 0.16f),
            onPrimaryContainer = InfinityColors.TextPrimary,
            secondary = InfinityColors.BrushedSilverMid,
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
        LocalBackdropGlowColor provides targetBackdropGlow,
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
