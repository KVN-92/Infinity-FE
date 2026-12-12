package com.infinityfe.app.ui.theme

import android.util.LruCache
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas as ComposeCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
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
    // Deep futuristic midnight-navy OLED foundations matching the Infinity Holographic OS HUD
    val OledBlack = Color(0xFF000000)
    val ObsidianBase = Color(0xFF040711)
    val ObsidianContainer = Color(0xFF080E1E)
    val ObsidianElevated = Color(0xFF0F172A)
    val ObsidianCapsule = Color(0xEC060B17)
    val HairlineBorder = Color(0xFF1A2942)
    val HairlineBorderFocus = Color(0xFF22D3EE)

    // Holographic Cyan -> Violet OS Accent Pair
    const val HolographicCyanArgb: Long = 0xFF22D3EEL
    const val HolographicVioletArgb: Long = 0xFFA855F7L
    val HolographicCyan = Color(HolographicCyanArgb)
    val HolographicViolet = Color(HolographicVioletArgb)
    val BlueprintGridLine = Color(0xFF1E3A5F)

    // Neutral dark OLED glass surfaces
    val GlassSurfaceTop = Color(0xDF0A1124)
    val GlassSurfaceBottom = Color(0xF2060B18)
    val GlassSurfaceFocusedTop = Color(0xED101B36)
    val GlassSurfaceFocusedBottom = Color(0xF5080E20)
    val GlassInnerChamberTop = Color(0xDC080F20)
    val GlassInnerChamberBottom = Color(0xEB050914)
    val BentoCardTop = Color(0xE8091022)
    val BentoCardBottom = Color(0xF4060A16)
    val ModalSurfaceTop = Color(0xF60C152B)
    val ModalSurfaceBottom = Color(0xFA060A16)
    val ModalScrim = Color(0xCC02040A)
    val TrackGraphite = Color(0xFF14213B)
    val GlassRimHighlight = Color(0x28FFFFFF)
    val GlassRimShadow = Color(0x10FFFFFF)

    // Theme mode sentinel for Holographic Auto
    const val AUTO_PER_PAGE_ACCENT_HEX: String = "AUTO"

    // 5-Page Distinct Thematic Palettes (Cyan, RomM Purple, Trophy Gold, Downloads Emerald, Settings Cobalt)
    const val LocalLibraryAccentArgb: Long = HolographicCyanArgb
    const val LocalLibrarySecondaryArgb: Long = HolographicVioletArgb
    val LocalLibraryAccent = HolographicCyan
    val LocalLibrarySecondary = HolographicViolet

    const val RommAccentArgb: Long = 0xFFA855F7L
    const val RommSecondaryArgb: Long = 0xFFE879F9L
    val RommAccent = Color(RommAccentArgb)
    val RommAccentSecondary = Color(RommSecondaryArgb)
    val RommSecondary = Color(RommSecondaryArgb)
    val RommAccentLight = Color(0xFFD8B4FE)

    const val RaAccentArgb: Long = 0xFFFBBF24L
    const val RaSecondaryArgb: Long = 0xFFF59E0BL
    val RaAccent = Color(RaAccentArgb)
    val RaSecondary = Color(RaSecondaryArgb)
    val TrophyGold = Color(RaAccentArgb)

    const val DownloadsAccentArgb: Long = 0xFF10B981L
    const val DownloadsSecondaryArgb: Long = 0xFF34D399L
    val DownloadsAccent = Color(DownloadsAccentArgb)
    val DownloadsSecondary = Color(DownloadsSecondaryArgb)

    const val SettingsAccentArgb: Long = 0xFF3B82F6L
    const val SettingsSecondaryArgb: Long = 0xFF38BDF8L
    val SettingsAccent = Color(SettingsAccentArgb)
    val SettingsSecondary = Color(SettingsSecondaryArgb)

    // 5-page spectrum gradient ribbon
    val PrismaticRibbonColors: List<Color> = listOf(
        LocalLibraryAccent,
        RommAccent,
        RaAccent,
        DownloadsAccent,
        SettingsAccent
    )

    // Primary fallback accent (Holographic Cyan -> Neon Violet)
    const val DefaultAccentHex: String = "#22D3EE"
    const val DefaultAccentArgb: Long = HolographicCyanArgb
    const val DefaultSecondaryAccentArgb: Long = HolographicVioletArgb
    val DefaultAccent = HolographicCyan
    val DefaultSecondaryAccent = HolographicViolet

    // Metallic silver highlights for crisp chrome edges
    val BrushedSilverLight = Color(0xFFE2E8F4)
    val BrushedSilverMid = Color(0xFF9AA6C4)
    val BrushedSilverDark = Color(0xFF4F5975)
    val BrushedSilverHigh = BrushedSilverLight
    val BrushedSilverLow = BrushedSilverDark

    // Calibrated semantic status tokens
    val Success = Color(0xFF10B981)
    val Warning = Color(0xFFF59E0B)
    val Danger = Color(0xFFF43F5E)
    val EnabledGreen = Color(0xFF10B981)
    val ActiveSelectionPaleYellow = Color(0xFFFDE68A)

    // High-contrast OLED text hierarchy
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFFB4C0DC)
    val TextMuted = Color(0xFF6E7D9E)
    val EnabledLabelTint = lerp(TextPrimary, EnabledGreen, 0.36f)
    val ActiveSelectionLabelTint = lerp(TextPrimary, ActiveSelectionPaleYellow, 0.44f)

    // Legacy aliases mapped cleanly to Holographic HUD tokens
    val SpaceBase = ObsidianBase
    val MidnightViolet = Color(0xFF101324)
    val DeepVioletGlow = Color(0xFF181C36)
    val SurfaceObsidian = ObsidianContainer
    val SurfaceElevated = ObsidianElevated
    val SurfaceCard = Color(0xFF0A1124)
    val BorderSubtle = HairlineBorder
    val BorderCyan = Color(0x8822D3EE)
    val NeonCyan = HolographicCyan
    val NeonViolet = HolographicViolet
    val NeonMagenta = Color(0xFFD946EF)
    val NeonLime = Success
    val AuroraCyan = HolographicCyan
    val AuroraEmerald = Success
    val AuroraViolet = HolographicViolet
    val AuroraMagenta = Color(0xFFD946EF)
    val AuroraGold = TrophyGold
    val AuroraLime = Color(0xFF65D670)
    val AuroraCoral = Color(0xFFFB7185)

    fun sectionPalette(section: FrontendSection): PageThemePalette = when (section) {
        FrontendSection.LOCAL_LIBRARY -> PageThemePalette(
            primaryArgb = LocalLibraryAccentArgb,
            secondaryArgb = LocalLibrarySecondaryArgb,
            label = "Holographic Cyan"
        )
        FrontendSection.ROMM_SERVER -> PageThemePalette(
            primaryArgb = RommAccentArgb,
            secondaryArgb = RommSecondaryArgb,
            label = "RomM Purple"
        )
        FrontendSection.RETRO_ACHIEVEMENTS -> PageThemePalette(
            primaryArgb = RaAccentArgb,
            secondaryArgb = RaSecondaryArgb,
            label = "Trophy Gold"
        )
        FrontendSection.DOWNLOADS -> PageThemePalette(
            primaryArgb = DownloadsAccentArgb,
            secondaryArgb = DownloadsSecondaryArgb,
            label = "Downloads Emerald"
        )
        FrontendSection.SETTINGS -> PageThemePalette(
            primaryArgb = SettingsAccentArgb,
            secondaryArgb = SettingsSecondaryArgb,
            label = "Settings Cobalt"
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
            "#22D3EE", "#22C3E6", "#00E5FF" -> LocalLibrarySecondaryArgb
            "#A855F7", "#9366E8", "#C084FC", "#E879F9" -> RommSecondaryArgb
            "#FBBF24", "#F59E0B", "#EAB308", "#FACC15" -> RaSecondaryArgb
            "#10B981", "#10F29A", "#34D399" -> DownloadsSecondaryArgb
            "#3B82F6", "#38BDF8" -> SettingsSecondaryArgb
            "#EC4899", "#FB7185", "#F43F5E" -> HolographicCyanArgb
            else -> HolographicVioletArgb
        }
    }

    /**
     * Parses `#RRGGBB` or `#AARRGGBB` safely without requiring Android framework classes.
     */
    fun parseHexColorOrNull(hex: String?): Color? {
        val raw = hex?.trim()?.removePrefix("#").orEmpty()
        if (raw.length != 6 && raw.length != 8) return null
        val parsed = raw.toLongOrNull(16) ?: return null
        val argb = if (raw.length == 6) (0xFF000000L or parsed) else parsed
        return Color(argb)
    }

    /**
     * Neutral dark OLED glass fill with crisp cyan-violet atmospheric tint when focused.
     */
    fun tintedGlassTop(accent: Color, focused: Boolean = false): Color {
        if (!focused) return GlassSurfaceTop
        return lerp(GlassSurfaceFocusedTop, accent, 0.08f).copy(alpha = 0.94f)
    }

    fun tintedGlassBottom(
        @Suppress("UNUSED_PARAMETER") accent: Color,
        secondary: Color = accent,
        focused: Boolean = false
    ): Color {
        if (!focused) return GlassSurfaceBottom
        return lerp(GlassSurfaceFocusedBottom, secondary, 0.05f).copy(alpha = 0.96f)
    }
    // Setup Wizard, Input Wells & Online Services semantic box colors
    val BorderStrong = Color(0xFF2B3F66)
    val CyberPurple = Color(0xFFA855F7)
    val CyberIndigo = Color(0xFF7C3AED)
    val TrophyAmber = Color(0xFFF59E0B)
    val WizardSky = Color(0xFF38BDF8)
    val WizardTeal = Color(0xFF14B8A6)
    val WizardRose = Color(0xFFEC4899)
    val WizardCoral = Color(0xFFFB7185)

    fun semanticGlassTop(
        tint: Color,
        strength: Float = 0.24f,
        strong: Boolean = false
    ): Color {
        val effective = if (strong) maxOf(strength, 0.30f) else strength
        return lerp(GlassSurfaceTop, tint, effective.coerceIn(0f, 0.55f)).copy(alpha = 0.92f)
    }

    fun semanticGlassBottom(
        tint: Color,
        secondary: Color = tint,
        strength: Float = 0.15f,
        strong: Boolean = false
    ): Color {
        val effective = if (strong) maxOf(strength, 0.20f) else strength
        return lerp(GlassSurfaceBottom, lerp(tint, secondary, 0.5f), effective.coerceIn(0f, 0.45f)).copy(alpha = 0.95f)
    }
}

data class PlatformGlassPalette(
    val topColor: Color,
    val bottomColor: Color,
    val rimGlow: Color,
    val emblemTint: Color
)

fun platformGlassPalette(
    silhouetteId: String?,
    accentHex: String? = null
): PlatformGlassPalette {
    val key = silhouetteId?.trim()?.lowercase().orEmpty()
    return when {
        key.contains("ps2") -> PlatformGlassPalette(
            topColor = Color(0xFF1E40AF),
            bottomColor = Color(0xFF081238),
            rimGlow = Color(0xFF60A5FA),
            emblemTint = Color(0xFFDBEAFE)
        )
        key == "gc" || key.contains("gamecube") || key.contains("ngc") -> PlatformGlassPalette(
            topColor = Color(0xFF4C1D95),
            bottomColor = Color(0xFF150833),
            rimGlow = Color(0xFFA855F7),
            emblemTint = Color(0xFFF3E8FF)
        )
        key.contains("3ds") || key.contains("n3ds") -> PlatformGlassPalette(
            topColor = Color(0xFF9F1239),
            bottomColor = Color(0xFF280512),
            rimGlow = Color(0xFFFB7185),
            emblemTint = Color(0xFFFFE4E6)
        )
        key == "nds" || key == "ds" || key.contains("dsi") -> PlatformGlassPalette(
            topColor = Color(0xFF334155),
            bottomColor = Color(0xFF0D1422),
            rimGlow = Color(0xFF38BDF8),
            emblemTint = Color(0xFFE0F2FE)
        )
        key.contains("psp") || key.contains("vita") -> PlatformGlassPalette(
            topColor = Color(0xFF0E7490),
            bottomColor = Color(0xFF041D2E),
            rimGlow = Color(0xFF22D3EE),
            emblemTint = Color(0xFFCFFAFE)
        )
        key.contains("dreamcast") || key == "dc" -> PlatformGlassPalette(
            topColor = Color(0xFF1E3A5F),
            bottomColor = Color(0xFF081224),
            rimGlow = Color(0xFF38BDF8),
            emblemTint = Color(0xFFFB923C)
        )
        key.contains("wiiu") -> PlatformGlassPalette(
            topColor = Color(0xFF0284C7),
            bottomColor = Color(0xFF061E38),
            rimGlow = Color(0xFF38BDF8),
            emblemTint = Color(0xFFE0F2FE)
        )
        key.contains("wii") -> PlatformGlassPalette(
            topColor = Color(0xFF155E75),
            bottomColor = Color(0xFF061C2C),
            rimGlow = Color(0xFF22D3EE),
            emblemTint = Color(0xFFECFEFF)
        )
        key.contains("switch") || key == "nsw" -> PlatformGlassPalette(
            topColor = Color(0xFF881337),
            bottomColor = Color(0xFF220512),
            rimGlow = Color(0xFFF43F5E),
            emblemTint = Color(0xFFFFE4E6)
        )
        key.contains("n64") -> PlatformGlassPalette(
            topColor = Color(0xFF065F46),
            bottomColor = Color(0xFF041F1A),
            rimGlow = Color(0xFF34D399),
            emblemTint = Color(0xFFD1FAE5)
        )
        key.contains("snes") || key.contains("sfc") -> PlatformGlassPalette(
            topColor = Color(0xFF5B21B6),
            bottomColor = Color(0xFF170936),
            rimGlow = Color(0xFFC084FC),
            emblemTint = Color(0xFFF3E8FF)
        )
        key == "nes" || key == "fc" || key.contains("famicom") -> PlatformGlassPalette(
            topColor = Color(0xFF7F1D1D),
            bottomColor = Color(0xFF1C080D),
            rimGlow = Color(0xFFF87171),
            emblemTint = Color(0xFFFEE2E2)
        )
        key.contains("gba") -> PlatformGlassPalette(
            topColor = Color(0xFF3730A3),
            bottomColor = Color(0xFF0E0B33),
            rimGlow = Color(0xFF818CF8),
            emblemTint = Color(0xFFE0E7FF)
        )
        key.contains("gbc") || key == "gb" -> PlatformGlassPalette(
            topColor = Color(0xFF7C2D12),
            bottomColor = Color(0xFF220C06),
            rimGlow = Color(0xFFFBBF24),
            emblemTint = Color(0xFFFEF3C7)
        )
        key.contains("ps3") || key.contains("psx") || key == "ps1" -> PlatformGlassPalette(
            topColor = Color(0xFF1D4ED8),
            bottomColor = Color(0xFF071130),
            rimGlow = Color(0xFF60A5FA),
            emblemTint = Color(0xFFDBEAFE)
        )
        key.contains("genesis") || key.contains("megadrive") || key.contains("saturn") || key.contains("sega") -> PlatformGlassPalette(
            topColor = Color(0xFF1E3A8A),
            bottomColor = Color(0xFF070F2B),
            rimGlow = Color(0xFF3B82F6),
            emblemTint = Color(0xFFDBEAFE)
        )
        key.contains("arcade") || key.contains("mame") || key.contains("fba") || key.contains("neogeo") -> PlatformGlassPalette(
            topColor = Color(0xFF78350F),
            bottomColor = Color(0xFF1E0D04),
            rimGlow = Color(0xFFF59E0B),
            emblemTint = Color(0xFFFEF3C7)
        )
        else -> {
            val baseAccent = InfinityColors.parseHexColorOrNull(accentHex) ?: InfinityColors.HolographicCyan
            PlatformGlassPalette(
                topColor = lerp(Color(0xFF0F1B38), baseAccent, 0.34f),
                bottomColor = lerp(Color(0xFF060B18), baseAccent, 0.12f),
                rimGlow = baseAccent,
                emblemTint = lerp(baseAccent, Color.White, 0.55f)
            )
        }
    }
}

const val AUTO_PER_PAGE_ACCENT_HEX: String = InfinityColors.AUTO_PER_PAGE_ACCENT_HEX
val PrismaticRibbonColors: List<Color> = InfinityColors.PrismaticRibbonColors

val CYBERPUNK_THEME_SWATCHES: List<Pair<String, String>> = listOf(
    InfinityColors.AUTO_PER_PAGE_ACCENT_HEX to "5-Page Auto Theme",
    "#22D3EE" to "Holographic Cyan",
    "#A855F7" to "RomM Purple",
    "#FBBF24" to "Trophy Gold",
    "#10B981" to "Downloads Emerald",
    "#3B82F6" to "Settings Cobalt",
    "#EC4899" to "Plasma Magenta"
)

val RESTRAINED_THEME_SWATCHES: List<Pair<String, String>> = CYBERPUNK_THEME_SWATCHES

val InfinityDisplayFont = FontFamily(
    Font(R.font.outfit, FontWeight.Normal),
    Font(R.font.outfit, FontWeight.Medium),
    Font(R.font.outfit, FontWeight.SemiBold),
    Font(R.font.outfit, FontWeight.Bold)
)

val InfinityBodyFont = FontFamily(
    Font(R.font.dm_sans, FontWeight.Normal),
    Font(R.font.dm_sans, FontWeight.Medium),
    Font(R.font.dm_sans, FontWeight.SemiBold),
    Font(R.font.dm_sans, FontWeight.Bold)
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
        fontSize = 29.sp,
        lineHeight = 35.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = InfinityDisplayFont,
        fontSize = 23.sp,
        lineHeight = 29.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = InfinityDisplayFont,
        fontSize = 19.sp,
        lineHeight = 25.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.1).sp
    ),
    titleLarge = TextStyle(
        fontFamily = InfinityDisplayFont,
        fontSize = 17.5.sp,
        lineHeight = 23.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleMedium = TextStyle(
        fontFamily = InfinityDisplayFont,
        fontSize = 15.5.sp,
        lineHeight = 21.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyLarge = TextStyle(
        fontFamily = InfinityBodyFont,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontFamily = InfinityBodyFont,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle(
        fontFamily = InfinityBodyFont,
        fontSize = 12.5.sp,
        lineHeight = 17.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontFamily = InfinityDisplayFont,
        fontSize = 13.5.sp,
        lineHeight = 17.sp,
        fontWeight = FontWeight.SemiBold
    ),
    labelMedium = TextStyle(
        fontFamily = InfinityBodyFont,
        fontSize = 12.sp,
        lineHeight = 15.5.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.3.sp
    ),
    labelSmall = TextStyle(
        fontFamily = InfinityBodyFont,
        fontSize = 11.sp,
        lineHeight = 14.5.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.15.sp
    )
)

/**
 * Small bounded cache of pre-rendered OLED ambient backdrop + blueprint grid textures.
 * Eliminates 3 full-screen GPU radial/linear shaders + ~45 line draw calls on every vsync frame,
 * and can be purged cleanly on [android.content.ComponentCallbacks2.onTrimMemory] or game launch.
 */
object BackdropBitmapCache {
    private data class Key(
        val widthPx: Int,
        val heightPx: Int,
        val primaryArgb: Int,
        val secondaryArgb: Int,
        val densityBucket: Int
    )

    private val lock = Any()
    private val cache = LruCache<Key, ImageBitmap>(3)

    fun getOrRender(
        viewportWidthPx: Int,
        viewportHeightPx: Int,
        density: Float,
        primary: Color,
        secondary: Color
    ): ImageBitmap? {
        if (viewportWidthPx <= 0 || viewportHeightPx <= 0) return null
        // Half-resolution texture capped at 960x540 keeps RAM <= ~2 MB per display while preserving smooth glows.
        val scale = minOf(
            0.5f,
            960f / viewportWidthPx.toFloat(),
            540f / viewportHeightPx.toFloat()
        ).coerceIn(0.25f, 1f)
        val bmpW = (viewportWidthPx * scale).roundToInt().coerceAtLeast(32)
        val bmpH = (viewportHeightPx * scale).roundToInt().coerceAtLeast(32)
        val key = Key(
            widthPx = bmpW,
            heightPx = bmpH,
            primaryArgb = primary.toArgb(),
            secondaryArgb = secondary.toArgb(),
            densityBucket = (density * 10f).roundToInt()
        )
        synchronized(lock) {
            cache.get(key)?.let { return it }
        }

        val rendered = runCatching {
            val bitmap = ImageBitmap(bmpW, bmpH, ImageBitmapConfig.Argb8888)
            val canvas = ComposeCanvas(bitmap)
            val drawScope = CanvasDrawScope()
            val w = bmpW.toFloat()
            val h = bmpH.toFloat()
            val maxDim = maxOf(w, h).coerceAtLeast(1f)
            drawScope.draw(
                density = Density(density = (density * scale).coerceAtLeast(0.5f)),
                layoutDirection = LayoutDirection.Ltr,
                canvas = canvas,
                size = Size(w, h)
            ) {
                drawRect(InfinityColors.ObsidianBase)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primary.copy(alpha = 0.14f),
                            primary.copy(alpha = 0.04f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.28f, h * 0.18f),
                        radius = maxDim * 0.72f
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            secondary.copy(alpha = 0.11f),
                            secondary.copy(alpha = 0.03f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.80f, h * 0.82f),
                        radius = maxDim * 0.70f
                    )
                )
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            primary.copy(alpha = 0.025f),
                            Color.Transparent,
                            secondary.copy(alpha = 0.025f)
                        ),
                        start = Offset.Zero,
                        end = Offset(w, h)
                    )
                )

                val minorStep = 24f * density * scale
                val minorColor = lerp(InfinityColors.BlueprintGridLine, primary, 0.30f).copy(alpha = 0.09f)
                val majorColor = lerp(InfinityColors.BlueprintGridLine, primary, 0.45f).copy(alpha = 0.16f)
                if (minorStep >= 4f) {
                    var x = 0f
                    var colIdx = 0
                    while (x <= w) {
                        val isMajor = colIdx % 3 == 0
                        drawLine(
                            color = if (isMajor) majorColor else minorColor,
                            start = Offset(x, 0f),
                            end = Offset(x, h),
                            strokeWidth = if (isMajor) 1.0f else 0.65f
                        )
                        x += minorStep
                        colIdx++
                    }
                    var y = 0f
                    var rowIdx = 0
                    while (y <= h) {
                        val isMajor = rowIdx % 3 == 0
                        drawLine(
                            color = if (isMajor) majorColor else minorColor,
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = if (isMajor) 1.0f else 0.65f
                        )
                        y += minorStep
                        rowIdx++
                    }
                }
            }
            bitmap
        }.getOrNull()

        if (rendered != null) {
            synchronized(lock) {
                cache.put(key, rendered)
            }
        }
        return rendered
    }

    fun clear() {
        synchronized(lock) {
            cache.evictAll()
        }
    }
}

/**
 * Restrained OLED backdrop with subtle calibrated atmospheric glow and blueprint grid.
 * Pre-renders once into a cached [ImageBitmap] texture so idle frames execute a single GPU blit
 * with zero per-frame shader or grid line work.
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
        var previousPair by remember { mutableStateOf<Pair<Color, Color>?>(null) }
        var currentPair by remember { mutableStateOf(resolvedPrimary to resolvedSecondary) }
        val crossfade = remember { Animatable(1f) }

        LaunchedEffect(resolvedPrimary, resolvedSecondary) {
            val next = resolvedPrimary to resolvedSecondary
            if (next != currentPair) {
                previousPair = currentPair
                currentPair = next
                crossfade.snapTo(0f)
                crossfade.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
                )
                previousPair = null
            }
        }

        Modifier
            .background(InfinityColors.ObsidianBase)
            .drawWithCache {
                val wPx = size.width.roundToInt()
                val hPx = size.height.roundToInt()
                val dstSize = IntSize(wPx.coerceAtLeast(1), hPx.coerceAtLeast(1))
                val activeBitmap = BackdropBitmapCache.getOrRender(
                    viewportWidthPx = wPx,
                    viewportHeightPx = hPx,
                    density = density,
                    primary = currentPair.first,
                    secondary = currentPair.second
                )
                val prev = previousPair
                val previousBitmap = if (prev != null) {
                    BackdropBitmapCache.getOrRender(
                        viewportWidthPx = wPx,
                        viewportHeightPx = hPx,
                        density = density,
                        primary = prev.first,
                        secondary = prev.second
                    )
                } else {
                    null
                }

                onDrawBehind {
                    val blend = crossfade.value.coerceIn(0f, 1f)
                    if (previousBitmap != null && blend < 0.995f) {
                        drawImage(
                            image = previousBitmap,
                            dstOffset = IntOffset.Zero,
                            dstSize = dstSize,
                            alpha = 1f,
                            filterQuality = FilterQuality.Medium
                        )
                        if (activeBitmap != null && blend > 0.005f) {
                            drawImage(
                                image = activeBitmap,
                                dstOffset = IntOffset.Zero,
                                dstSize = dstSize,
                                alpha = blend,
                                filterQuality = FilterQuality.Medium
                            )
                        }
                    } else if (activeBitmap != null) {
                        drawImage(
                            image = activeBitmap,
                            dstOffset = IntOffset.Zero,
                            dstSize = dstSize,
                            alpha = 1f,
                            filterQuality = FilterQuality.Medium
                        )
                    }
                }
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
