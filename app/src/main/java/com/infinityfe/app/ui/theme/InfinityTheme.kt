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
import com.infinityfe.app.R
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.display.FocusTravelDirection
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.UserInteractionThrottle
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

data class PageThemePalette(
    val primaryArgb: Long,
    val secondaryArgb: Long,
    val label: String
) {
    val primary: Color get() = Color(primaryArgb)
    val secondary: Color get() = Color(secondaryArgb)
}

object InfinityColors {
    // Deep matte obsidian-slate foundations (#080A0E to #171D27) with top-lit smoked-satin glass rims
    val OledBlack = Color(0xFF000000)
    val ObsidianBase = Color(0xFF080A0E)
    val ObsidianContainer = Color(0xFF0E1219)
    val ObsidianElevated = Color(0xFF141A24)
    val ObsidianCapsule = Color(0xE010151E)
    val HairlineBorder = Color(0x1FFFFFFF)
    val HairlineTopRim = Color(0x36FFFFFF)
    val HairlineBottomRim = Color(0x10FFFFFF)
    val HairlineBorderFocus = Color(0xFF00E5FF)

    // Classic neutral white & slate constants (used for typography and optional Classic White preset)
    const val SteamWhiteArgb: Long = 0xFFF8FAFCL
    const val SteamSlateSecondaryArgb: Long = 0xFFCBD5E1L
    val SteamWhite = Color(SteamWhiteArgb)
    val SteamSlateSecondary = Color(SteamSlateSecondaryArgb)

    // Signature Cool-Tech hardware spectrum
    const val ElectricCyanArgb: Long = 0xFF00E5FFL
    const val DeepSkyArgb: Long = 0xFF38BDF8L
    const val AnodizedCobaltArgb: Long = 0xFF3B82F6L
    const val IceSkyArgb: Long = 0xFF60A5FAL
    const val CyberTealArgb: Long = 0xFF14B8A6L
    const val TrophyGoldArgb: Long = 0xFFF5B82EL
    const val TrophyGoldBrightArgb: Long = 0xFFFDE047L
    const val GlacierAquaArgb: Long = 0xFF06B6D4L
    const val PulseMintArgb: Long = 0xFF10B981L
    const val SteelSkyArgb: Long = 0xFF38BDF8L
    const val CoolIndigoArgb: Long = 0xFF818CF8L

    const val HolographicCyanArgb: Long = ElectricCyanArgb
    const val HolographicVioletArgb: Long = CoolIndigoArgb
    val ElectricCyan = Color(ElectricCyanArgb)
    val HolographicCyan = Color(HolographicCyanArgb)
    val HolographicViolet = Color(HolographicVioletArgb)

    // Smoked-satin glass card, chamber, and floating blade surfaces
    val GlassSurfaceTop = Color(0xEB131924)
    val GlassSurfaceBottom = Color(0xF20C1018)
    val GlassSurfaceFocusedTop = Color(0xF51B2333)
    val GlassSurfaceFocusedBottom = Color(0xF8121824)
    val GlassSurfaceFocused = GlassSurfaceFocusedTop
    val GlassInnerChamberTop = Color(0xE00E131C)
    val GlassInnerChamberBottom = Color(0xEE090D14)
    val BentoCardTop = Color(0xEA121823)
    val BentoCardBottom = Color(0xF20B0F17)
    val ModalSurfaceTop = Color(0xF5131924)
    val ModalSurfaceBottom = Color(0xFA0B0F17)
    val DrawerSheetTop = Color(0xF2121824)
    val DrawerSheetBottom = Color(0xF80A0E15)
    val ModalScrim = Color(0xC804060A)
    val TrackGraphite = Color(0xFF1C2330)
    val GlassRimHighlight = Color(0x36FFFFFF)
    val GlassRimShadow = Color(0x10FFFFFF)

    // Semantic surface aliases
    val ObsidianSurface = ObsidianContainer
    val SmokedGlassTop = GlassSurfaceTop
    val SmokedGlassBottom = GlassSurfaceBottom
    val SmokedGlassSheetTop = DrawerSheetTop
    val SmokedGlassSheetBottom = DrawerSheetBottom
    val TopLitGlassEdge = HairlineTopRim
    val TopLitGlassEdgeBottom = HairlineBottomRim
    val TopLitRimWhite = HairlineTopRim

    // Cool-tech accents & focus glow tokens
    val SteamSteel = Color(0xFF94A3B8)
    val SteamCoolBlue = Color(0xFF38BDF8)
    val SteamCardBase = Color(0xFF131924)
    val SteamCardHover = Color(0xFF1B2333)
    val FocusRingWhite = SteamWhite
    val FocusGlowCore = Color(ElectricCyanArgb)

    // Auto per-console & per-page sentinel (default)
    const val AUTO_PER_PAGE_ACCENT_HEX: String = "AUTO"

    const val LocalLibraryAccentArgb: Long = ElectricCyanArgb
    const val LocalLibrarySecondaryArgb: Long = DeepSkyArgb
    val LocalLibraryAccent = Color(LocalLibraryAccentArgb)
    val LocalLibrarySecondary = Color(LocalLibrarySecondaryArgb)

    const val RommAccentArgb: Long = AnodizedCobaltArgb
    const val RommSecondaryArgb: Long = IceSkyArgb
    val RommAccent = Color(RommAccentArgb)
    val RommPrimary = RommAccent
    val RommAccentSecondary = Color(RommSecondaryArgb)
    val RommSecondary = RommAccentSecondary
    val RommAccentLight = Color(0xFF93C5FD)

    const val RaAccentArgb: Long = TrophyGoldArgb
    const val RaSecondaryArgb: Long = TrophyGoldBrightArgb
    val RaAccent = Color(RaAccentArgb)
    val RaGoldPrimary = Color(TrophyGoldArgb)
    val RaSecondary = Color(RaSecondaryArgb)
    val TrophyGold = Color(TrophyGoldArgb)

    const val DownloadsAccentArgb: Long = GlacierAquaArgb
    const val DownloadsSecondaryArgb: Long = PulseMintArgb
    val DownloadsAccent = Color(DownloadsAccentArgb)
    val DownloadsPrimary = DownloadsAccent
    val DownloadsSecondary = Color(DownloadsSecondaryArgb)

    const val SettingsAccentArgb: Long = SteelSkyArgb
    const val SettingsSecondaryArgb: Long = CoolIndigoArgb
    val SettingsAccent = Color(SettingsAccentArgb)
    val SettingsPrimary = SettingsAccent
    val SettingsSecondary = Color(SettingsSecondaryArgb)

    val PrismaticRibbonColors: List<Color> = listOf(
        LocalLibraryAccent,
        RommAccent,
        RaAccent,
        DownloadsSecondary,
        SettingsSecondary
    )

    // Primary fallback accent: Electric Cyan (#00E5FF) -> Deep Sky (#38BDF8)
    const val DefaultAccentHex: String = "#00E5FF"
    const val DefaultAccentArgb: Long = ElectricCyanArgb
    const val DefaultSecondaryAccentArgb: Long = DeepSkyArgb
    val DefaultAccent = Color(DefaultAccentArgb)
    val DefaultSecondaryAccent = Color(DefaultSecondaryAccentArgb)

    // Metallic silver highlights
    val BrushedSilverLight = Color(0xFFE2E8F0)
    val BrushedSilverMid = Color(0xFF94A3B8)
    val BrushedSilverDark = Color(0xFF475569)

    // Calibrated semantic status tokens
    val Success = Color(0xFF10B981)
    val Warning = Color(0xFFF59E0B)
    val Danger = Color(0xFFEF4444)
    val EnabledGreen = Color(0xFF10B981)
    val ActiveSelectionPaleYellow = Color(0xFF7DD3FC)

    // High-contrast crisp text hierarchy
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFFB6C2D4)
    val TextMuted = Color(0xFF738197)
    val EnabledLabelTint = lerp(TextPrimary, EnabledGreen, 0.34f)
    val ActiveSelectionLabelTint = TextPrimary

    val SurfaceElevated = ObsidianElevated
    val SurfaceCard = Color(0xFF131924)
    val BorderSubtle = HairlineBorder
    val NeonCyan = LocalLibraryAccent

    fun sectionPalette(section: FrontendSection): PageThemePalette = when (section) {
        FrontendSection.LOCAL_LIBRARY -> PageThemePalette(
            primaryArgb = LocalLibraryAccentArgb,
            secondaryArgb = LocalLibrarySecondaryArgb,
            label = "Electric Cyan"
        )
        FrontendSection.ROMM_SERVER -> PageThemePalette(
            primaryArgb = RommAccentArgb,
            secondaryArgb = RommSecondaryArgb,
            label = "Anodized Cobalt"
        )
        FrontendSection.RETRO_ACHIEVEMENTS -> PageThemePalette(
            primaryArgb = RaAccentArgb,
            secondaryArgb = RaSecondaryArgb,
            label = "Trophy Gold"
        )
        FrontendSection.DOWNLOADS -> PageThemePalette(
            primaryArgb = DownloadsAccentArgb,
            secondaryArgb = DownloadsSecondaryArgb,
            label = "Glacier Aqua"
        )
        FrontendSection.SETTINGS -> PageThemePalette(
            primaryArgb = SettingsAccentArgb,
            secondaryArgb = SettingsSecondaryArgb,
            label = "Steel Sky"
        )
    }

    fun sectionSignatureColor(section: FrontendSection): Color = sectionPalette(section).primary
    fun sectionSignatureArgb(section: FrontendSection): Long = sectionPalette(section).primaryArgb
    fun sectionSecondaryColor(section: FrontendSection): Color = sectionPalette(section).secondary
    fun sectionSecondaryArgb(section: FrontendSection): Long = sectionPalette(section).secondaryArgb

    fun isPerPageAuto(hex: String?): Boolean {
        val trimmed = hex?.trim().orEmpty()
        return trimmed.isEmpty() || trimmed.equals("AUTO", ignoreCase = true)
    }

    /**
     * Pure-Kotlin dual-tone secondary color generator (JVM unit-test safe without android.graphics).
     * Produces a luminous neighboring-hue partner for any console brand hex or cool-tech preset.
     */
    fun complementarySecondaryForColor(primary: Color): Color {
        val r = primary.red.coerceIn(0f, 1f)
        val g = primary.green.coerceIn(0f, 1f)
        val b = primary.blue.coerceIn(0f, 1f)
        val maxC = maxOf(r, g, b)
        val minC = minOf(r, g, b)
        val delta = maxC - minC
        val l = (maxC + minC) * 0.5f
        val s = if (delta < 0.001f) 0f else delta / (1f - abs(2f * l - 1f)).coerceAtLeast(0.001f)
        if (s < 0.12f) {
            return SteamSlateSecondary
        }
        val rawHue = when {
            delta < 0.001f -> 0f
            maxC == r -> 60f * (((g - b) / delta) % 6f)
            maxC == g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }.let { if (it < 0f) it + 360f else it }

        val shiftedHue = (rawHue + 26f) % 360f
        val targetS = (s * 1.04f).coerceIn(0.64f, 0.96f)
        val targetL = (l + 0.08f).coerceIn(0.54f, 0.74f)
        return hslToComposeColor(shiftedHue, targetS, targetL)
    }

    private fun hslToComposeColor(h: Float, s: Float, l: Float): Color {
        val c = (1f - abs(2f * l - 1f)) * s
        val x = c * (1f - abs(((h / 60f) % 2f) - 1f))
        val m = l - c * 0.5f
        val (r1, g1, b1) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        return Color(
            red = (r1 + m).coerceIn(0f, 1f),
            green = (g1 + m).coerceIn(0f, 1f),
            blue = (b1 + m).coerceIn(0f, 1f),
            alpha = 1f
        )
    }

    fun complementarySecondaryArgb(primaryHex: String?): Long {
        return when (primaryHex?.trim()?.uppercase()) {
            "", "AUTO" -> DefaultSecondaryAccentArgb
            "#00E5FF" -> DeepSkyArgb
            "#3B82F6", "#1A9FFF" -> IceSkyArgb
            "#14B8A6" -> 0xFF2DD4BFL
            "#06B6D4" -> PulseMintArgb
            "#38BDF8" -> CoolIndigoArgb
            "#818CF8" -> SteelSkyArgb
            "#10B981", "#34D399" -> 0xFF2DD4BFL
            "#F59E0B", "#FBBF24" -> 0xFFFB923CL
            "#FB7185", "#F43F5E" -> 0xFFFBBF24L
            "#F8FAFC", "#94A3B8" -> SteamSlateSecondaryArgb
            else -> {
                val parsed = parseHexColorOrNull(primaryHex) ?: return DefaultSecondaryAccentArgb
                val partner = complementarySecondaryForColor(parsed)
                partner.toArgb().toLong() and 0xFFFFFFFFL
            }
        }
    }

    fun parseHexColorOrNull(hex: String?): Color? {
        val trimmed = hex?.trim().orEmpty()
        if (trimmed.equals("AUTO", ignoreCase = true)) return DefaultAccent
        val raw = trimmed.removePrefix("#")
        if (raw.length != 6 && raw.length != 8) return null
        val parsed = raw.toLongOrNull(16) ?: return null
        val argb = if (raw.length == 6) (0xFF000000L or parsed) else parsed
        return Color(argb)
    }

    fun tintedGlassTop(accent: Color, focused: Boolean = false): Color {
        if (!focused) return GlassSurfaceTop
        return lerp(GlassSurfaceFocusedTop, accent, 0.11f).copy(alpha = 0.96f)
    }

    fun tintedGlassBottom(
        accent: Color,
        secondary: Color = accent,
        focused: Boolean = false
    ): Color {
        if (!focused) return GlassSurfaceBottom
        return lerp(GlassSurfaceFocusedBottom, lerp(accent, secondary, 0.6f), 0.07f).copy(alpha = 0.97f)
    }

    val BorderStrong = Color(0xFF283346)
    val CyberPurple = Color(0xFF818CF8)
    val CyberIndigo = Color(0xFF6366F1)
    val TrophyAmber = Color(0xFFF59E0B)
    val WizardSky = Color(0xFF38BDF8)
    val WizardTeal = Color(0xFF14B8A6)
    val WizardRose = Color(0xFFE11D48)
    val WizardCoral = Color(0xFFF43F5E)

    fun semanticGlassTop(
        tint: Color,
        strength: Float = 0.15f,
        strong: Boolean = false
    ): Color {
        val effective = if (strong) maxOf(strength, 0.22f) else strength
        return lerp(GlassSurfaceTop, tint, effective.coerceIn(0f, 0.38f)).copy(alpha = 0.94f)
    }

    fun semanticGlassBottom(
        tint: Color,
        secondary: Color = tint,
        strength: Float = 0.10f,
        strong: Boolean = false
    ): Color {
        val effective = if (strong) maxOf(strength, 0.15f) else strength
        return lerp(GlassSurfaceBottom, lerp(tint, secondary, 0.5f), effective.coerceIn(0f, 0.30f)).copy(alpha = 0.96f)
    }
}

data class PlatformGlassPalette(
    val topColor: Color,
    val bottomColor: Color,
    val rimGlow: Color,
    val emblemTint: Color
)

/**
 * Unfocused console cards stay calm neutral dark smoked-satin glass over studio hardware renders,
 * while exposing the platform's signature brand [rimGlow] exclusively when focused.
 */
fun platformGlassPalette(
    silhouetteId: String?,
    accentHex: String? = null
): PlatformGlassPalette {
    val resolvedHex = accentHex ?: silhouetteId?.takeIf { it.trim().startsWith("#") }
    val brandGlow = InfinityColors.parseHexColorOrNull(resolvedHex) ?: InfinityColors.DefaultAccent
    return PlatformGlassPalette(
        topColor = Color(0xFF141A24),
        bottomColor = Color(0xFF0B0F16),
        rimGlow = brandGlow,
        emblemTint = Color(0xFFF8FAFC)
    )
}

const val AUTO_PER_PAGE_ACCENT_HEX: String = InfinityColors.AUTO_PER_PAGE_ACCENT_HEX
val PrismaticRibbonColors: List<Color> = InfinityColors.PrismaticRibbonColors

val STEAMOS_ACCENT_OPTIONS: List<Pair<String, String>> = listOf(
    "AUTO" to "Auto (Console & Page)",
    "#00E5FF" to "Electric Cyan",
    "#3B82F6" to "Anodized Cobalt",
    "#14B8A6" to "Cyber Teal",
    "#818CF8" to "Cool Indigo",
    "#F8FAFC" to "Classic White"
)

val CYBERPUNK_THEME_SWATCHES: List<Pair<String, String>> = STEAMOS_ACCENT_OPTIONS.filter {
    !it.first.equals("AUTO", ignoreCase = true)
}

val InfinityBrandWordmarkFont = FontFamily(
    Font(R.font.orbitron, FontWeight.Normal),
    Font(R.font.orbitron, FontWeight.Medium),
    Font(R.font.orbitron, FontWeight.SemiBold),
    Font(R.font.orbitron, FontWeight.Bold)
)

val InfinityDisplayFont = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)

val InfinityBodyFont = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)

val InfinityMonoFont = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

val LocalAccentColor = compositionLocalOf { InfinityColors.DefaultAccent }
val LocalSecondaryAccentColor = compositionLocalOf { InfinityColors.DefaultSecondaryAccent }
val LocalBackdropGlowColor = compositionLocalOf { InfinityColors.DefaultAccent }
val LocalButtonGlyphStyle = compositionLocalOf { ButtonGlyphStyle.GENERIC }
val LocalButtonGlyphGeneration = compositionLocalOf { ButtonGlyphGeneration.GENERIC_NEUTRAL }
val LocalSwapConfirmBackButtons = compositionLocalOf { false }
val LocalIsDualScreenActive = compositionLocalOf { false }
val LocalUse24HourClock = compositionLocalOf { false }
val LocalFocusTravelDirection = compositionLocalOf<FocusTravelDirection?> { null }
val LocalFocusMoveNonce = compositionLocalOf { 0 }

private val InfinityTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = InfinityDisplayFont,
        fontSize = 25.sp,
        lineHeight = 31.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = InfinityDisplayFont,
        fontSize = 20.sp,
        lineHeight = 25.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = InfinityDisplayFont,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.15).sp
    ),
    titleLarge = TextStyle(
        fontFamily = InfinityDisplayFont,
        fontSize = 15.5.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.1).sp
    ),
    titleMedium = TextStyle(
        fontFamily = InfinityDisplayFont,
        fontSize = 14.sp,
        lineHeight = 18.5.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.05).sp
    ),
    bodyLarge = TextStyle(
        fontFamily = InfinityBodyFont,
        fontSize = 14.5.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = InfinityBodyFont,
        fontSize = 13.sp,
        lineHeight = 18.5.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.sp
    ),
    bodySmall = TextStyle(
        fontFamily = InfinityBodyFont,
        fontSize = 12.sp,
        lineHeight = 16.5.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.sp
    ),
    labelLarge = TextStyle(
        fontFamily = InfinityDisplayFont,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = InfinityBodyFont,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.1.sp
    ),
    labelSmall = TextStyle(
        fontFamily = InfinityBodyFont,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.05.sp
    )
)

/**
 * Low-resolution pre-rendered dual-pool ambient backdrop cache (capped at 480x270 — ~0.5 MB per entry)
 * so 120Hz scrolling performs a single GPU blit and can be trimmed instantly on game launch.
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
    private val cache = LruCache<Key, ImageBitmap>(4)

    fun getOrRender(
        viewportWidthPx: Int,
        viewportHeightPx: Int,
        density: Float,
        primary: Color,
        secondary: Color
    ): ImageBitmap? {
        if (viewportWidthPx <= 0 || viewportHeightPx <= 0) return null
        val scale = minOf(
            0.25f,
            480f / viewportWidthPx.toFloat(),
            270f / viewportHeightPx.toFloat()
        ).coerceIn(0.125f, 0.5f)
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
                // Upper-left/center primary radial color pool
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primary.copy(alpha = 0.25f),
                            primary.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.34f, h * 0.24f),
                        radius = maxDim * 0.84f
                    )
                )
                // Lower-right complementary secondary radial color pool
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            secondary.copy(alpha = 0.18f),
                            secondary.copy(alpha = 0.06f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.82f, h * 0.80f),
                        radius = maxDim * 0.74f
                    )
                )
                // Subtle obsidian vignette keeping foreground legibility crisp
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            InfinityColors.OledBlack.copy(alpha = 0.50f)
                        ),
                        center = Offset(w * 0.5f, h * 0.46f),
                        radius = maxDim * 0.84f
                    )
                )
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
 * Scroll-gated dual-pool ambient backdrop: pauses backdrop crossfade swaps during active scroll bursts
 * (`awaitIdleIfScrolling`) so 120Hz cover-wall traversal stays butter-smooth.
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
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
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
                            filterQuality = FilterQuality.Low
                        )
                        if (activeBitmap != null && blend > 0.005f) {
                            drawImage(
                                image = activeBitmap,
                                dstOffset = IntOffset.Zero,
                                dstSize = dstSize,
                                alpha = blend,
                                filterQuality = FilterQuality.Low
                            )
                        }
                    } else if (activeBitmap != null) {
                        drawImage(
                            image = activeBitmap,
                            dstOffset = IntOffset.Zero,
                            dstSize = dstSize,
                            alpha = 1f,
                            filterQuality = FilterQuality.Low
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
    buttonGlyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.GENERIC,
    buttonGlyphGeneration: ButtonGlyphGeneration = ButtonGlyphGeneration.defaultFor(buttonGlyphStyle),
    swapConfirmBackButtons: Boolean = false,
    isDualScreenActive: Boolean = false,
    use24HourClock: Boolean = false,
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
        LocalButtonGlyphGeneration provides resolvedGen,
        LocalSwapConfirmBackButtons provides swapConfirmBackButtons,
        LocalIsDualScreenActive provides isDualScreenActive,
        LocalUse24HourClock provides use24HourClock
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = InfinityTypography,
            content = content
        )
    }
}
