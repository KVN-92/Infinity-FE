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
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.UserInteractionThrottle
import kotlinx.coroutines.delay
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
    // Clean SteamOS dark matte charcoal-slate foundations (#080A0E to #171D27)
    val OledBlack = Color(0xFF000000)
    val ObsidianBase = Color(0xFF080A0E)
    val ObsidianContainer = Color(0xFF0E1218)
    val ObsidianElevated = Color(0xFF141922)
    val ObsidianCapsule = Color(0xDD10141C)
    val HairlineBorder = Color(0x1AFFFFFF)
    val HairlineTopRim = Color(0x28FFFFFF)
    val HairlineBottomRim = Color(0x0DFFFFFF)
    val HairlineBorderFocus = Color(0xFFF8FAFC)

    // Crisp neutral SteamOS white focus & restrained slate-ice secondary
    const val SteamWhiteArgb: Long = 0xFFF8FAFCL
    const val SteamSlateSecondaryArgb: Long = 0xFFCBD5E1L
    const val HolographicCyanArgb: Long = SteamWhiteArgb
    const val HolographicVioletArgb: Long = SteamSlateSecondaryArgb
    val SteamWhite = Color(SteamWhiteArgb)
    val SteamSlateSecondary = Color(SteamSlateSecondaryArgb)
    val HolographicCyan = SteamWhite
    val HolographicViolet = SteamSlateSecondary

    // Calm matte dark charcoal-slate card & modal surfaces
    val GlassSurfaceTop = Color(0xE8121720)
    val GlassSurfaceBottom = Color(0xF00D1118)
    val GlassSurfaceFocusedTop = Color(0xF21A212E)
    val GlassSurfaceFocusedBottom = Color(0xF5131823)
    val GlassInnerChamberTop = Color(0xDC0E121A)
    val GlassInnerChamberBottom = Color(0xEA0A0D13)
    val BentoCardTop = Color(0xE611161F)
    val BentoCardBottom = Color(0xEE0C1017)
    val ModalSurfaceTop = Color(0xF5131822)
    val ModalSurfaceBottom = Color(0xFA0C0F16)
    val DrawerSheetTop = Color(0xF511161F)
    val DrawerSheetBottom = Color(0xFA0B0E14)
    val ModalScrim = Color(0xC4040609)
    val TrackGraphite = Color(0xFF1D2430)
    val GlassRimHighlight = Color(0x29FFFFFF)
    val GlassRimShadow = Color(0x0DFFFFFF)

    // Semantic surface aliases
    val ObsidianSurface = ObsidianContainer
    val SmokedGlassTop = GlassSurfaceTop
    val SmokedGlassBottom = GlassSurfaceBottom
    val SmokedGlassSheetTop = DrawerSheetTop
    val SmokedGlassSheetBottom = DrawerSheetBottom
    val TopLitGlassEdge = HairlineTopRim
    val TopLitGlassEdgeBottom = HairlineBottomRim
    val TopLitRimWhite = HairlineTopRim

    // SteamOS neutral slate, deck-blue highlight & crisp white focus tokens
    val SteamSteel = Color(0xFF94A3B8)
    val SteamCoolBlue = Color(0xFF38BDF8)
    val SteamCardBase = Color(0xFF121720)
    val SteamCardHover = Color(0xFF1A212E)
    val FocusRingWhite = SteamWhite
    val FocusGlowCore = SteamWhite

    // Default theme sentinel mapped cleanly to neutral SteamOS White across all pages
    const val AUTO_PER_PAGE_ACCENT_HEX: String = "#F8FAFC"

    const val LocalLibraryAccentArgb: Long = SteamWhiteArgb
    const val LocalLibrarySecondaryArgb: Long = SteamSlateSecondaryArgb
    val LocalLibraryAccent = SteamWhite
    val LocalLibrarySecondary = SteamSlateSecondary

    const val RommAccentArgb: Long = SteamWhiteArgb
    const val RommSecondaryArgb: Long = SteamSlateSecondaryArgb
    val RommAccent = SteamWhite
    val RommPrimary = RommAccent
    val RommAccentSecondary = SteamSlateSecondary
    val RommSecondary = SteamSlateSecondary
    val RommAccentLight = Color(0xFFE2E8F0)

    const val RaAccentArgb: Long = SteamWhiteArgb
    const val RaSecondaryArgb: Long = SteamSlateSecondaryArgb
    val RaAccent = SteamWhite
    val RaGoldPrimary = Color(0xFFEAB308)
    val RaSecondary = SteamSlateSecondary
    val TrophyGold = Color(0xFFEAB308)

    const val DownloadsAccentArgb: Long = SteamWhiteArgb
    const val DownloadsSecondaryArgb: Long = SteamSlateSecondaryArgb
    val DownloadsAccent = SteamWhite
    val DownloadsPrimary = DownloadsAccent
    val DownloadsSecondary = SteamSlateSecondary

    const val SettingsAccentArgb: Long = SteamWhiteArgb
    const val SettingsSecondaryArgb: Long = SteamSlateSecondaryArgb
    val SettingsAccent = SteamWhite
    val SettingsPrimary = SettingsAccent
    val SettingsSecondary = SteamSlateSecondary

    val PrismaticRibbonColors: List<Color> = listOf(
        SteamWhite,
        SteamSlateSecondary,
        Color(0xFF94A3B8),
        SteamSlateSecondary,
        SteamWhite
    )

    // Primary fallback accent: Crisp SteamOS White (#F8FAFC)
    const val DefaultAccentHex: String = "#F8FAFC"
    const val DefaultAccentArgb: Long = SteamWhiteArgb
    const val DefaultSecondaryAccentArgb: Long = SteamSlateSecondaryArgb
    val DefaultAccent = SteamWhite
    val DefaultSecondaryAccent = SteamSlateSecondary

    // Metallic silver highlights
    val BrushedSilverLight = Color(0xFFE2E8F0)
    val BrushedSilverMid = Color(0xFF94A3B8)
    val BrushedSilverDark = Color(0xFF475569)

    // Calibrated semantic status tokens
    val Success = Color(0xFF10B981)
    val Warning = Color(0xFFF59E0B)
    val Danger = Color(0xFFEF4444)
    val EnabledGreen = Color(0xFF10B981)
    val ActiveSelectionPaleYellow = Color(0xFFF8FAFC)

    // High-contrast SteamOS text hierarchy
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFFB6C0D0)
    val TextMuted = Color(0xFF717D91)
    val EnabledLabelTint = lerp(TextPrimary, EnabledGreen, 0.30f)
    val ActiveSelectionLabelTint = TextPrimary

    val SurfaceElevated = ObsidianElevated
    val SurfaceCard = Color(0xFF121720)
    val BorderSubtle = HairlineBorder
    val NeonCyan = SteamWhite

    fun sectionPalette(@Suppress("UNUSED_PARAMETER") section: FrontendSection): PageThemePalette =
        PageThemePalette(
            primaryArgb = SteamWhiteArgb,
            secondaryArgb = SteamSlateSecondaryArgb,
            label = "SteamOS White"
        )

    fun sectionSignatureColor(section: FrontendSection): Color = sectionPalette(section).primary
    fun sectionSignatureArgb(section: FrontendSection): Long = sectionPalette(section).primaryArgb
    fun sectionSecondaryColor(section: FrontendSection): Color = sectionPalette(section).secondary
    fun sectionSecondaryArgb(section: FrontendSection): Long = sectionPalette(section).secondaryArgb

    fun isPerPageAuto(hex: String?): Boolean {
        val trimmed = hex?.trim().orEmpty()
        return trimmed.isEmpty() ||
            trimmed.equals("AUTO", ignoreCase = true) ||
            trimmed.equals(DefaultAccentHex, ignoreCase = true)
    }

    fun complementarySecondaryArgb(primaryHex: String?): Long {
        return when (primaryHex?.trim()?.uppercase()) {
            "#38BDF8", "#3B82F6", "#1A9FFF" -> 0xFF7DD3FCL
            "#10B981", "#34D399" -> 0xFF6EE7B7L
            "#F59E0B", "#FBBF24" -> 0xFFFCD34DL
            "#94A3B8" -> 0xFFCBD5E1L
            else -> SteamSlateSecondaryArgb
        }
    }

    fun parseHexColorOrNull(hex: String?): Color? {
        val trimmed = hex?.trim().orEmpty()
        if (trimmed.equals("AUTO", ignoreCase = true)) return SteamWhite
        val raw = trimmed.removePrefix("#")
        if (raw.length != 6 && raw.length != 8) return null
        val parsed = raw.toLongOrNull(16) ?: return null
        val argb = if (raw.length == 6) (0xFF000000L or parsed) else parsed
        return Color(argb)
    }

    fun tintedGlassTop(accent: Color, focused: Boolean = false): Color {
        if (!focused) return GlassSurfaceTop
        return lerp(GlassSurfaceFocusedTop, accent, 0.05f).copy(alpha = 0.96f)
    }

    fun tintedGlassBottom(
        @Suppress("UNUSED_PARAMETER") accent: Color,
        secondary: Color = accent,
        focused: Boolean = false
    ): Color {
        if (!focused) return GlassSurfaceBottom
        return lerp(GlassSurfaceFocusedBottom, secondary, 0.03f).copy(alpha = 0.97f)
    }

    val BorderStrong = Color(0xFF283244)
    val CyberPurple = Color(0xFF94A3B8)
    val CyberIndigo = Color(0xFF64748B)
    val TrophyAmber = Color(0xFFEAB308)
    val WizardSky = Color(0xFF38BDF8)
    val WizardTeal = Color(0xFF14B8A6)
    val WizardRose = Color(0xFFE11D48)
    val WizardCoral = Color(0xFFF43F5E)

    fun semanticGlassTop(
        tint: Color,
        strength: Float = 0.14f,
        strong: Boolean = false
    ): Color {
        val effective = if (strong) maxOf(strength, 0.20f) else strength
        return lerp(GlassSurfaceTop, tint, effective.coerceIn(0f, 0.36f)).copy(alpha = 0.94f)
    }

    fun semanticGlassBottom(
        tint: Color,
        secondary: Color = tint,
        strength: Float = 0.09f,
        strong: Boolean = false
    ): Color {
        val effective = if (strong) maxOf(strength, 0.14f) else strength
        return lerp(GlassSurfaceBottom, lerp(tint, secondary, 0.5f), effective.coerceIn(0f, 0.28f)).copy(alpha = 0.96f)
    }
}

data class PlatformGlassPalette(
    val topColor: Color,
    val bottomColor: Color,
    val rimGlow: Color,
    val emblemTint: Color
)

/**
 * Calm, unified matte charcoal-slate console card palette so real studio hardware renders
 * and crisp white typography stay cohesive without gaudy rainbow console cards.
 */
fun platformGlassPalette(
    @Suppress("UNUSED_PARAMETER") silhouetteId: String?,
    accentHex: String? = null
): PlatformGlassPalette {
    val subtleTint = InfinityColors.parseHexColorOrNull(accentHex) ?: InfinityColors.SteamSlateSecondary
    return PlatformGlassPalette(
        topColor = lerp(Color(0xFF151A24), subtleTint, 0.08f),
        bottomColor = Color(0xFF0C0F15),
        rimGlow = InfinityColors.SteamWhite,
        emblemTint = Color(0xFFF8FAFC)
    )
}

const val AUTO_PER_PAGE_ACCENT_HEX: String = InfinityColors.AUTO_PER_PAGE_ACCENT_HEX
val PrismaticRibbonColors: List<Color> = InfinityColors.PrismaticRibbonColors

val STEAMOS_ACCENT_OPTIONS: List<Pair<String, String>> = listOf(
    "#F8FAFC" to "SteamOS White",
    "#38BDF8" to "Deck Blue",
    "#94A3B8" to "Cool Slate",
    "#10B981" to "Muted Emerald",
    "#F59E0B" to "Warm Amber"
)

val CYBERPUNK_THEME_SWATCHES: List<Pair<String, String>> = STEAMOS_ACCENT_OPTIONS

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
val LocalButtonGlyphStyle = compositionLocalOf { ButtonGlyphStyle.GENERIC }
val LocalButtonGlyphGeneration = compositionLocalOf { ButtonGlyphGeneration.GENERIC_NEUTRAL }
val LocalSwapConfirmBackButtons = compositionLocalOf { false }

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
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontFamily = InfinityBodyFont,
        fontSize = 11.sp,
        lineHeight = 14.5.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.1.sp
    )
)

/**
 * Low-resolution pre-rendered ambient backdrop cache (capped at 480x270 — ~0.5 MB per entry)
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
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primary.copy(alpha = 0.14f),
                            primary.copy(alpha = 0.05f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.38f, h * 0.28f),
                        radius = maxDim * 0.78f
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            secondary.copy(alpha = 0.07f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.80f, h * 0.82f),
                        radius = maxDim * 0.68f
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            InfinityColors.OledBlack.copy(alpha = 0.58f)
                        ),
                        center = Offset(w * 0.5f, h * 0.46f),
                        radius = maxDim * 0.80f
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
 * Scroll-gated matte SteamOS backdrop: pauses backdrop crossfade swaps during active scroll bursts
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
                delay(140L)
                UserInteractionThrottle.awaitIdleIfScrolling(maxWaitMs = 900L)
                previousPair = currentPair
                currentPair = next
                crossfade.snapTo(0f)
                crossfade.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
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
    content: @Composable () -> Unit
) {
    val targetAccent = remember(accentColorArgb) { Color(accentColorArgb) }
    val targetSecondaryAccent = remember(secondaryAccentColorArgb) { Color(secondaryAccentColorArgb) }
    val targetBackdropGlow = remember(backdropGlowColorArgb) { Color(backdropGlowColorArgb) }

    val scheme = remember(targetAccent, targetSecondaryAccent) {
        darkColorScheme(
            primary = targetAccent,
            onPrimary = InfinityColors.ObsidianBase,
            primaryContainer = targetAccent.copy(alpha = 0.14f),
            onPrimaryContainer = InfinityColors.TextPrimary,
            secondary = targetSecondaryAccent,
            onSecondary = InfinityColors.ObsidianBase,
            secondaryContainer = targetSecondaryAccent.copy(alpha = 0.12f),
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
        LocalSwapConfirmBackButtons provides swapConfirmBackButtons
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = InfinityTypography,
            content = content
        )
    }
}
