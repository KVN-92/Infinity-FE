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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.infinityfe.app.R
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.display.FrontendSection

data class PageThemePalette(
    val primaryArgb: Long,
    val secondaryArgb: Long,
    val label: String
) {
    val primary: Color get() = Color(primaryArgb)
    val secondary: Color get() = Color(secondaryArgb)
}

object InfinityColors {
    // Deeper neutral OLED foundations for calm, high-contrast legibility
    val OledBlack = Color(0xFF000000)
    val ObsidianBase = Color(0xFF05070C)
    val ObsidianContainer = Color(0xFF0B0E18)
    val ObsidianElevated = Color(0xFF111624)
    val ObsidianCapsule = Color(0xEE090C16)
    val HairlineBorder = Color(0xFF1D2234)
    val HairlineBorderFocus = Color(0xFF333D5E)

    // Neutral dark OLED glass surfaces (restrained depth, zero heavy color wash)
    val GlassSurfaceTop = Color(0xE20B0E18)
    val GlassSurfaceBottom = Color(0xF2070911)
    val GlassSurfaceFocusedTop = Color(0xED121728)
    val GlassSurfaceFocusedBottom = Color(0xF50B0E1A)
    val GlassInnerChamberTop = Color(0xDC0A0D18)
    val GlassInnerChamberBottom = Color(0xEA060811)
    val BentoCardTop = Color(0xE60B0E18)
    val BentoCardBottom = Color(0xF2070911)
    val ModalSurfaceTop = Color(0xF6111624)
    val ModalSurfaceBottom = Color(0xFA090C16)
    val ModalScrim = Color(0xC8020308)
    val TrackGraphite = Color(0xFF191E30)
    val GlassRimHighlight = Color(0x1EFFFFFF)
    val GlassRimShadow = Color(0x0EFFFFFF)

    // Theme mode sentinel for Per-Page 5-Color Auto
    const val AUTO_PER_PAGE_ACCENT_HEX: String = "AUTO"

    // 5-Page Calibrated Mid-Saturation Signature Pairs
    // 1. Local Library — Calibrated Violet
    const val LocalLibraryAccentArgb: Long = 0xFF9366E8L
    const val LocalLibrarySecondaryArgb: Long = 0xFFC084FCL
    val LocalLibraryAccent = Color(LocalLibraryAccentArgb)
    val LocalLibrarySecondary = Color(LocalLibrarySecondaryArgb)

    // 2. RomM Server — Calibrated Coral
    const val RommAccentArgb: Long = 0xFFEC7442L
    const val RommSecondaryArgb: Long = 0xFFF59E0BL
    val RommAccent = Color(RommAccentArgb)
    val RommAccentSecondary = Color(RommSecondaryArgb)
    val RommSecondary = RommAccentSecondary
    val RommAccentLight = Color(0xFFF6A87E)

    // 3. RetroAchievements — Calibrated Trophy Gold
    const val RaAccentArgb: Long = 0xFFEAB308L
    const val RaSecondaryArgb: Long = 0xFFFBBF24L
    val RaAccent = Color(RaAccentArgb)
    val RaSecondary = Color(RaSecondaryArgb)

    // 4. Downloads — Calibrated Cyan
    const val DownloadsAccentArgb: Long = 0xFF22C3E6L
    const val DownloadsSecondaryArgb: Long = 0xFF38BDF8L
    val DownloadsAccent = Color(DownloadsAccentArgb)
    val DownloadsSecondary = Color(DownloadsSecondaryArgb)

    // 5. Settings — Calibrated Emerald
    const val SettingsAccentArgb: Long = 0xFF10B981L
    const val SettingsSecondaryArgb: Long = 0xFF34D399L
    val SettingsAccent = Color(SettingsAccentArgb)
    val SettingsSecondary = Color(SettingsSecondaryArgb)

    // Dual-screen infinity spectrum + subtle accents
    val PrismaticRibbonColors: List<Color> = listOf(
        LocalLibraryAccent,
        RommAccent,
        RaAccent,
        DownloadsAccent,
        SettingsAccent
    )

    // Primary fallback accent (Local Library Calibrated Violet)
    const val DefaultAccentHex: String = "#9366E8"
    const val DefaultAccentArgb: Long = LocalLibraryAccentArgb
    const val DefaultSecondaryAccentArgb: Long = LocalLibrarySecondaryArgb
    val DefaultAccent = LocalLibraryAccent
    val DefaultSecondaryAccent = LocalLibrarySecondary

    // Metallic silver highlights for subtle chrome edges
    val BrushedSilverLight = Color(0xFFE2E8F4)
    val BrushedSilverMid = Color(0xFF9AA6C4)
    val BrushedSilverDark = Color(0xFF4F5975)
    val BrushedSilverHigh = BrushedSilverLight
    val BrushedSilverLow = BrushedSilverDark

    // Calibrated semantic status tokens
    val Success = Color(0xFF10B981)
    val Warning = Color(0xFFF59E0B)
    val Danger = Color(0xFFF43F5E)

    // High-contrast OLED text hierarchy
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFFACB6CE)
    val TextMuted = Color(0xFF697592)

    // Legacy aliases mapped cleanly to calibrated tokens
    val SpaceBase = ObsidianBase
    val MidnightViolet = Color(0xFF101324)
    val DeepVioletGlow = Color(0xFF181C36)
    val SurfaceObsidian = ObsidianContainer
    val SurfaceElevated = ObsidianElevated
    val SurfaceCard = Color(0xFF0E121E)
    val BorderSubtle = HairlineBorder
    val BorderCyan = Color(0x6622C3E6)
    val NeonCyan = DownloadsAccent
    val NeonViolet = LocalLibraryAccent
    val NeonMagenta = LocalLibrarySecondary
    val NeonLime = SettingsAccent
    val AuroraCyan = DownloadsAccent
    val AuroraEmerald = SettingsAccent
    val AuroraViolet = LocalLibraryAccent
    val AuroraMagenta = LocalLibrarySecondary
    val AuroraGold = RaAccent
    val AuroraLime = Color(0xFF65D670)
    val AuroraCoral = RommAccent

    fun sectionPalette(section: FrontendSection): PageThemePalette = when (section) {
        FrontendSection.LOCAL_LIBRARY -> PageThemePalette(
            primaryArgb = LocalLibraryAccentArgb,
            secondaryArgb = LocalLibrarySecondaryArgb,
            label = "Calibrated Violet"
        )
        FrontendSection.ROMM_SERVER -> PageThemePalette(
            primaryArgb = RommAccentArgb,
            secondaryArgb = RommSecondaryArgb,
            label = "Calibrated Coral"
        )
        FrontendSection.RETRO_ACHIEVEMENTS -> PageThemePalette(
            primaryArgb = RaAccentArgb,
            secondaryArgb = RaSecondaryArgb,
            label = "Trophy Gold"
        )
        FrontendSection.DOWNLOADS -> PageThemePalette(
            primaryArgb = DownloadsAccentArgb,
            secondaryArgb = DownloadsSecondaryArgb,
            label = "Calibrated Cyan"
        )
        FrontendSection.SETTINGS -> PageThemePalette(
            primaryArgb = SettingsAccentArgb,
            secondaryArgb = SettingsSecondaryArgb,
            label = "Calibrated Emerald"
        )
    }

    fun sectionSignatureColor(section: FrontendSection): Color = sectionPalette(section).primary

    fun sectionSignatureArgb(section: FrontendSection): Long = sectionPalette(section).primaryArgb

    fun sectionSecondaryColor(section: FrontendSection): Color = sectionPalette(section).secondary

    fun sectionSecondaryArgb(section: FrontendSection): Long = sectionPalette(section).secondaryArgb

    fun isPerPageAuto(hex: String?): Boolean {
        val trimmed = hex?.trim().orEmpty()
        return trimmed.isEmpty() || trimmed.equals(AUTO_PER_PAGE_ACCENT_HEX, ignoreCase = true)
    }

    fun complementarySecondaryArgb(primaryHex: String?): Long {
        return when (primaryHex?.trim()?.uppercase()) {
            "#9366E8", "#A855F7" -> LocalLibrarySecondaryArgb
            "#EC7442", "#FF6B2B" -> RommSecondaryArgb
            "#EAB308", "#FACC15" -> RaSecondaryArgb
            "#22C3E6", "#00E5FF" -> DownloadsSecondaryArgb
            "#10B981", "#10F29A" -> SettingsSecondaryArgb
            "#C084FC", "#E879F9" -> DownloadsAccentArgb
            "#F43F5E", "#FB7185" -> RommSecondaryArgb
            "#60A5FA", "#38BDF8" -> LocalLibraryAccentArgb
            else -> DownloadsAccentArgb
        }
    }

    /**
     * Neutral dark OLED glass fill: zero hue wash when unfocused and only a minimal neutral lift
     * when focused, preserving rich contrast for text, cover art, and single-color focus borders.
     */
    fun tintedGlassTop(accent: Color, focused: Boolean = false): Color {
        if (!focused) return GlassSurfaceTop
        return lerp(GlassSurfaceFocusedTop, accent, 0.04f).copy(alpha = 0.94f)
    }

    fun tintedGlassBottom(
        @Suppress("UNUSED_PARAMETER") accent: Color,
        secondary: Color = accent,
        focused: Boolean = false
    ): Color {
        if (!focused) return GlassSurfaceBottom
        return lerp(GlassSurfaceFocusedBottom, secondary, 0.025f).copy(alpha = 0.96f)
    }
}

const val AUTO_PER_PAGE_ACCENT_HEX: String = InfinityColors.AUTO_PER_PAGE_ACCENT_HEX
val PrismaticRibbonColors: List<Color> = InfinityColors.PrismaticRibbonColors

val CYBERPUNK_THEME_SWATCHES: List<Pair<String, String>> = listOf(
    InfinityColors.AUTO_PER_PAGE_ACCENT_HEX to "Per-Page 5-Color",
    "#9366E8" to "Calibrated Violet",
    "#EC7442" to "Calibrated Coral",
    "#EAB308" to "Trophy Gold",
    "#22C3E6" to "Calibrated Cyan",
    "#10B981" to "Calibrated Emerald",
    "#C084FC" to "Orchid Lavender"
)

val RESTRAINED_THEME_SWATCHES: List<Pair<String, String>> = CYBERPUNK_THEME_SWATCHES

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
val LocalSecondaryAccentColor = compositionLocalOf { InfinityColors.DefaultSecondaryAccent }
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
 * Restrained OLED backdrop with subtle calibrated atmospheric glow.
 * Keeps card interiors dark and neutral while giving each page a calm signature ambiance.
 */
fun Modifier.neonAmbientBackdrop(
    accent: Color = Color.Unspecified,
    secondaryAccent: Color = Color.Unspecified,
    enabled: Boolean = true
): Modifier {
    if (!enabled) return this
    return composed {
        val resolvedPrimary = if (accent != Color.Unspecified) accent else LocalBackdropGlowColor.current
        val resolvedSecondary = if (secondaryAccent != Color.Unspecified) {
            secondaryAccent
        } else {
            LocalSecondaryAccentColor.current
        }
        val animatedPrimary by animateColorAsState(
            targetValue = resolvedPrimary,
            animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
            label = "calibratedPrimaryGlow"
        )
        val animatedSecondary by animateColorAsState(
            targetValue = resolvedSecondary,
            animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
            label = "calibratedSecondaryGlow"
        )

        Modifier
            .background(InfinityColors.ObsidianBase)
            .drawBehind {
                val w = size.width
                val h = size.height
                val maxDim = maxOf(w, h).coerceAtLeast(1f)

                // Restrained primary bloom (top-left)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            animatedPrimary.copy(alpha = 0.13f),
                            animatedPrimary.copy(alpha = 0.04f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.22f, h * 0.16f),
                        radius = maxDim * 0.78f
                    )
                )
                // Soft complementary bloom (bottom-right)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            animatedSecondary.copy(alpha = 0.07f),
                            animatedSecondary.copy(alpha = 0.02f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.84f, h * 0.86f),
                        radius = maxDim * 0.68f
                    )
                )
                // Subtle diagonal ambient horizon tint
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            animatedPrimary.copy(alpha = 0.02f),
                            Color.Transparent,
                            animatedSecondary.copy(alpha = 0.02f)
                        ),
                        start = Offset.Zero,
                        end = Offset(w, h)
                    )
                )
            }
    }
}

@Composable
fun InfinityTheme(
    accentColorArgb: Long = InfinityColors.DefaultAccentArgb,
    secondaryAccentColorArgb: Long = InfinityColors.DefaultSecondaryAccentArgb,
    backdropGlowColorArgb: Long = accentColorArgb,
    buttonGlyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.XBOX,
    buttonGlyphGeneration: ButtonGlyphGeneration = ButtonGlyphGeneration.defaultFor(buttonGlyphStyle),
    content: @Composable () -> Unit
) {
    val targetAccent = remember(accentColorArgb) { Color(accentColorArgb) }
    val targetSecondaryAccent = remember(secondaryAccentColorArgb) { Color(secondaryAccentColorArgb) }
    val targetBackdropGlow = remember(backdropGlowColorArgb) { Color(backdropGlowColorArgb) }

    val scheme = remember(targetAccent, targetSecondaryAccent) {
        darkColorScheme(
            primary = targetAccent,
            onPrimary = InfinityColors.ObsidianBase,
            primaryContainer = targetAccent.copy(alpha = 0.16f),
            onPrimaryContainer = InfinityColors.TextPrimary,
            secondary = targetSecondaryAccent,
            onSecondary = InfinityColors.ObsidianBase,
            secondaryContainer = targetSecondaryAccent.copy(alpha = 0.14f),
            onSecondaryContainer = InfinityColors.TextPrimary,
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
        LocalSecondaryAccentColor provides targetSecondaryAccent,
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
