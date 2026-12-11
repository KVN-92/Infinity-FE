package com.infinityfe.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.ui.theme.InfinityColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal data class CategoryArtPalette(
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val silverLight: Color,
    val silverMid: Color,
    val highlight: Color,
    val shellTop: Color,
    val shellBottom: Color,
    val altShellTop: Color,
    val altShellBottom: Color,
    val tertiaryShellTop: Color,
    val tertiaryShellBottom: Color,
    val recess: Color,
    val rim: Color,
    val hollowTop: Color,
    val hollowBottom: Color,
    val monoLight: Color,
    val monoMid: Color,
    val strokePx: Float,
    val fillProgress: Float,
    val isFocused: Boolean
) {
    fun detailFillTop(vividColor: Color, lighten: Float = 0.22f): Color =
        lerp(hollowTop, lerp(vividColor, Color.White, lighten), fillProgress)

    fun detailFillBottom(vividColor: Color, darken: Float = 0.28f): Color =
        lerp(hollowBottom, lerp(vividColor, Color(0xFF070A12), darken), fillProgress)

    fun detailFillBrush(topColor: Color, bottomColor: Color = topColor): Brush =
        Brush.verticalGradient(
            listOf(
                detailFillTop(topColor),
                detailFillBottom(bottomColor)
            )
        )

    fun detailStroke(vividColor: Color, useMidMono: Boolean = false): Color =
        lerp(if (useMidMono) monoMid else monoLight, vividColor, fillProgress)
}

/**
 * Unique signature color palettes for each of the 6 Settings categories:
 * - LIBRARY (Games & Storage): Electric Cyan (#22D3EE) -> Sapphire Blue (#3B82F6)
 * - DISPLAY (Screens & Dock): Royal Violet (#A855F7) -> Electric Indigo (#6366F1)
 * - ACCOUNTS (Online & Artwork): Plasma Rose (#F43F5E) -> Cyber Magenta (#D946EF)
 * - EMULATORS (Players & Android): Phosphor Emerald (#10B981) -> Mint Teal (#06B6D4)
 * - CONTROLS (Controls & Look): Solar Amber (#F59E0B) -> Warm Coral-Orange (#FB923C)
 * - ABOUT (About & Health): Glacier Sky (#38BDF8) -> Periwinkle Cobalt (#818CF8)
 */
internal fun categoryColorTriad(category: SettingsCategory): Triple<Color, Color, Color> = when (category) {
    SettingsCategory.LIBRARY -> Triple(Color(0xFF22D3EE), Color(0xFF3B82F6), Color(0xFF67E8F9))
    SettingsCategory.DISPLAY -> Triple(Color(0xFFA855F7), Color(0xFF6366F1), Color(0xFF818CF8))
    SettingsCategory.ACCOUNTS -> Triple(Color(0xFFF43F5E), Color(0xFFD946EF), Color(0xFFF472B6))
    SettingsCategory.EMULATORS -> Triple(Color(0xFF10B981), Color(0xFF06B6D4), Color(0xFF34D399))
    SettingsCategory.CONTROLS -> Triple(Color(0xFFF59E0B), Color(0xFFFB923C), Color(0xFFFACC15))
    SettingsCategory.ABOUT -> Triple(Color(0xFF38BDF8), Color(0xFF818CF8), Color(0xFF7DD3FC))
}

internal val NaturalGoldTop = Color(0xFFFEF08A)
internal val NaturalGoldMid = Color(0xFFFACC15)
internal val NaturalGoldBottom = Color(0xFFD97706)
internal val NaturalEmeraldTop = Color(0xFF34D399)
internal val NaturalEmeraldBottom = Color(0xFF059669)
internal val NaturalCyan = Color(0xFF22D3EE)
internal val NaturalBlue = Color(0xFF3B82F6)
internal val NaturalRose = Color(0xFFF43F5E)
internal val NaturalViolet = Color(0xFFA855F7)

/**
 * Multi-tone calibrated Canvas illustrations for each of the
 * 6 Level 1 Settings category cards in the single 3x2 grid.
 *
 * - At `fillProgress = 0f` (unfocused in controller mode): renders crisp silver-grey
 *   monochrome outlines (~74% brightness) with dark empty interiors (`#07090F`).
 * - At `fillProgress = 1f` (hovered/focused or touch mode): blooms into rich shaded
 *   solid color fills across every object body paired with natural detail colors.
 */
@Composable
fun SettingsCategoryIllustration(
    category: SettingsCategory,
    accentColor: Color,
    isFocused: Boolean,
    modifier: Modifier = Modifier,
    secondaryColor: Color = Color.Unspecified,
    fillProgress: Float = 1f
) {
    val fp = fillProgress.coerceIn(0f, 1f)
    val (defaultPrimary, defaultSecondary, defaultTertiary) = categoryColorTriad(category)
    val resolvedPrimary = if (accentColor != Color.Unspecified) accentColor else defaultPrimary
    val resolvedSecondary = if (secondaryColor != Color.Unspecified) secondaryColor else defaultSecondary

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val unit = minOf(w * 0.72f, h).coerceAtLeast(1f)
        if (unit <= 1f) return@Canvas

        val cx = w * 0.5f
        val cy = h * 0.5f

        val hollowTop = Color(0xFF080A11)
        val hollowBottom = Color(0xFF06080D)
        val monoLight = Color(0xFF9EA8BA).copy(alpha = 0.74f)
        val monoMid = Color(0xFF737D90).copy(alpha = 0.68f)
        val monoSoft = Color(0xFF596274).copy(alpha = 0.62f)

        val vividPrimaryTop = lerp(resolvedPrimary, Color.White, 0.20f)
        val vividPrimaryBot = lerp(resolvedSecondary, Color(0xFF080C18), 0.32f)
        val vividAltTop = lerp(resolvedSecondary, Color.White, 0.18f)
        val vividAltBot = lerp(resolvedPrimary, Color(0xFF080C18), 0.36f)
        val vividTertTop = lerp(defaultTertiary, Color.White, 0.18f)
        val vividTertBot = lerp(resolvedSecondary, Color(0xFF080C18), 0.36f)

        val palette = CategoryArtPalette(
            primary = lerp(monoLight, resolvedPrimary, fp),
            secondary = lerp(monoMid, resolvedSecondary, fp),
            tertiary = lerp(monoSoft, defaultTertiary, fp),
            silverLight = lerp(monoLight, InfinityColors.BrushedSilverLight, fp),
            silverMid = lerp(monoMid, InfinityColors.BrushedSilverMid, fp),
            highlight = lerp(monoLight, Color.White.copy(alpha = 0.92f), fp),
            shellTop = lerp(hollowTop, vividPrimaryTop, fp),
            shellBottom = lerp(hollowBottom, vividPrimaryBot, fp),
            altShellTop = lerp(hollowTop, vividAltTop, fp),
            altShellBottom = lerp(hollowBottom, vividAltBot, fp),
            tertiaryShellTop = lerp(hollowTop, vividTertTop, fp),
            tertiaryShellBottom = lerp(hollowBottom, vividTertBot, fp),
            recess = Color(0xFF06080E),
            rim = lerp(monoMid, lerp(Color.White, resolvedPrimary, 0.55f), fp),
            hollowTop = hollowTop,
            hollowBottom = hollowBottom,
            monoLight = monoLight,
            monoMid = monoMid,
            strokePx = (unit * 0.023f).coerceIn(1.3f, 2.35f),
            fillProgress = fp,
            isFocused = isFocused
        )

        if (fp > 0.02f) {
            val auraAlphaBoost = if (isFocused) 0.28f else 0.18f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        resolvedPrimary.copy(alpha = auraAlphaBoost * fp),
                        resolvedSecondary.copy(alpha = (auraAlphaBoost * 0.48f) * fp),
                        Color.Transparent
                    ),
                    center = Offset(cx - unit * 0.06f, cy - unit * 0.04f),
                    radius = unit * 0.80f
                ),
                radius = unit * 0.80f,
                center = Offset(cx - unit * 0.06f, cy - unit * 0.04f)
            )
        }

        when (category) {
            SettingsCategory.LIBRARY -> drawLibraryStorageArt(cx, cy, unit, palette)
            SettingsCategory.DISPLAY -> drawDualScreenClamshellArt(cx, cy, unit, palette)
            SettingsCategory.ACCOUNTS -> drawCloudTrophyShieldArt(cx, cy, unit, palette)
            SettingsCategory.EMULATORS -> drawChipAndroidGearArt(cx, cy, unit, palette)
            SettingsCategory.CONTROLS -> drawGamepadSwatchesArt(cx, cy, unit, palette)
            SettingsCategory.ABOUT -> drawAboutDiagnosticsArt(cx, cy, unit, palette)
        }
    }
}

/**
 * 1. Library & Storage: Shaded Cyan/Sapphire folder stack + solid cartridge with gold pins + microSD card.
 */
private fun DrawScope.drawLibraryStorageArt(
    cx: Float,
    cy: Float,
    u: Float,
    p: CategoryArtPalette
) {
    val folderLeft = cx - u * 0.62f
    val folderTop = cy - u * 0.26f
    val folderW = u * 0.56f
    val folderH = u * 0.48f

    val backTabPath = Path().apply {
        val x = folderLeft - u * 0.05f
        val y = folderTop - u * 0.08f
        moveTo(x, y + folderH * 0.18f)
        lineTo(x + folderW * 0.08f, y)
        lineTo(x + folderW * 0.42f, y)
        lineTo(x + folderW * 0.50f, y + folderH * 0.16f)
        lineTo(x + folderW, y + folderH * 0.16f)
        lineTo(x + folderW, y + folderH)
        lineTo(x, y + folderH)
        close()
    }
    drawPath(
        path = backTabPath,
        brush = Brush.verticalGradient(
            colors = listOf(p.tertiaryShellTop, p.tertiaryShellBottom),
            startY = folderTop - u * 0.08f,
            endY = folderTop + folderH
        )
    )
    drawPath(
        path = backTabPath,
        color = p.tertiary,
        style = Stroke(width = p.strokePx * 0.90f, join = StrokeJoin.Round)
    )

    val frontFolderPath = Path().apply {
        val x = folderLeft
        val y = folderTop
        moveTo(x, y + folderH * 0.20f)
        lineTo(x + folderW * 0.07f, y)
        lineTo(x + folderW * 0.44f, y)
        lineTo(x + folderW * 0.52f, y + folderH * 0.18f)
        lineTo(x + folderW, y + folderH * 0.18f)
        lineTo(x + folderW, y + folderH)
        lineTo(x, y + folderH)
        close()
    }
    drawPath(
        path = frontFolderPath,
        brush = Brush.verticalGradient(
            colors = listOf(p.altShellTop, p.altShellBottom),
            startY = folderTop,
            endY = folderTop + folderH
        )
    )
    drawPath(
        path = frontFolderPath,
        brush = Brush.linearGradient(
            colors = listOf(p.highlight, p.primary, p.secondary),
            start = Offset(folderLeft, folderTop),
            end = Offset(folderLeft + folderW, folderTop + folderH)
        ),
        style = Stroke(width = p.strokePx, join = StrokeJoin.Round)
    )
    drawLine(
        brush = Brush.horizontalGradient(listOf(p.highlight, p.tertiary)),
        start = Offset(folderLeft + folderW * 0.14f, folderTop + folderH * 0.34f),
        end = Offset(folderLeft + folderW * 0.78f, folderTop + folderH * 0.34f),
        strokeWidth = p.strokePx * 1.1f,
        cap = StrokeCap.Round
    )

    // Center Hero: Shaded Game Cartridge
    val cartW = u * 0.62f
    val cartH = u * 0.74f
    val cartLeft = cx - cartW * 0.52f
    val cartTop = cy - cartH * 0.52f
    val notch = u * 0.10f

    val cartPath = Path().apply {
        moveTo(cartLeft + u * 0.05f, cartTop)
        lineTo(cartLeft + cartW - notch, cartTop)
        lineTo(cartLeft + cartW, cartTop + notch)
        lineTo(cartLeft + cartW, cartTop + cartH - u * 0.05f)
        lineTo(cartLeft + cartW - u * 0.05f, cartTop + cartH)
        lineTo(cartLeft + u * 0.05f, cartTop + cartH)
        lineTo(cartLeft, cartTop + cartH - u * 0.05f)
        lineTo(cartLeft, cartTop + u * 0.05f)
        close()
    }
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.48f),
        topLeft = Offset(cartLeft - u * 0.02f, cartTop + u * 0.04f),
        size = Size(cartW + u * 0.04f, cartH),
        cornerRadius = CornerRadius(u * 0.06f)
    )
    drawPath(
        path = cartPath,
        brush = Brush.verticalGradient(
            colors = listOf(p.shellTop, p.shellBottom),
            startY = cartTop,
            endY = cartTop + cartH
        )
    )
    for (i in 0..2) {
        val gy = cartTop + u * (0.065f + i * 0.042f)
        drawLine(
            color = if (i == 0) p.highlight else p.silverMid.copy(alpha = 0.65f),
            start = Offset(cartLeft + u * 0.08f, gy),
            end = Offset(cartLeft + cartW - notch - u * 0.04f, gy),
            strokeWidth = p.strokePx * 0.85f,
            cap = StrokeCap.Round
        )
    }

    val lblX = cartLeft + u * 0.08f
    val lblY = cartTop + u * 0.22f
    val lblW = cartW - u * 0.16f
    val lblH = cartH * 0.46f
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(p.altShellTop, p.tertiaryShellTop, p.altShellBottom),
            start = Offset(lblX, lblY),
            end = Offset(lblX + lblW, lblY + lblH)
        ),
        topLeft = Offset(lblX, lblY),
        size = Size(lblW, lblH),
        cornerRadius = CornerRadius(u * 0.045f)
    )
    drawRoundRect(
        color = p.highlight.copy(alpha = 0.72f),
        topLeft = Offset(lblX, lblY),
        size = Size(lblW, lblH),
        cornerRadius = CornerRadius(u * 0.045f),
        style = Stroke(width = p.strokePx * 0.80f)
    )
    drawCircle(
        brush = p.detailFillBrush(NaturalGoldTop, NaturalGoldBottom),
        radius = lblH * 0.16f,
        center = Offset(lblX + lblW * 0.28f, lblY + lblH * 0.36f)
    )
    drawCircle(
        color = p.detailStroke(NaturalGoldMid),
        radius = lblH * 0.16f,
        center = Offset(lblX + lblW * 0.28f, lblY + lblH * 0.36f),
        style = Stroke(width = p.strokePx * 0.70f)
    )
    drawLine(
        color = p.highlight,
        start = Offset(lblX + lblW * 0.50f, lblY + lblH * 0.28f),
        end = Offset(lblX + lblW * 0.86f, lblY + lblH * 0.28f),
        strokeWidth = p.strokePx * 1.15f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = p.silverLight,
        start = Offset(lblX + lblW * 0.50f, lblY + lblH * 0.48f),
        end = Offset(lblX + lblW * 0.76f, lblY + lblH * 0.48f),
        strokeWidth = p.strokePx * 0.9f,
        cap = StrokeCap.Round
    )

    // Gold-plated cartridge pins
    val pinStripY = cartTop + cartH - u * 0.115f
    val pinCount = 6
    val pinSpan = cartW - u * 0.20f
    val pinStep = pinSpan / pinCount
    for (i in 0 until pinCount) {
        val px = cartLeft + u * 0.11f + i * pinStep
        val pinSize = Size(pinStep * 0.58f, u * 0.082f)
        drawRoundRect(
            brush = p.detailFillBrush(NaturalGoldTop, NaturalGoldBottom),
            topLeft = Offset(px, pinStripY),
            size = pinSize,
            cornerRadius = CornerRadius(u * 0.015f)
        )
        drawRoundRect(
            color = p.detailStroke(NaturalGoldMid, useMidMono = true),
            topLeft = Offset(px, pinStripY),
            size = pinSize,
            cornerRadius = CornerRadius(u * 0.015f),
            style = Stroke(width = p.strokePx * 0.55f)
        )
    }
    drawPath(
        path = cartPath,
        brush = Brush.linearGradient(
            colors = listOf(p.highlight, p.primary, p.secondary),
            start = Offset(cartLeft, cartTop),
            end = Offset(cartLeft + cartW, cartTop + cartH)
        ),
        style = Stroke(width = p.strokePx * 1.15f, join = StrokeJoin.Round)
    )

    // Front-right overlap: Shaded microSD Card with Gold Contacts
    val sdW = u * 0.42f
    val sdH = u * 0.52f
    val sdLeft = cx + u * 0.20f
    val sdTop = cy - u * 0.06f
    val sdChamfer = sdW * 0.28f

    val sdPath = Path().apply {
        moveTo(sdLeft + u * 0.04f, sdTop)
        lineTo(sdLeft + sdW - sdChamfer, sdTop)
        lineTo(sdLeft + sdW, sdTop + sdChamfer)
        lineTo(sdLeft + sdW, sdTop + sdH - u * 0.04f)
        lineTo(sdLeft + sdW - u * 0.04f, sdTop + sdH)
        lineTo(sdLeft + u * 0.04f, sdTop + sdH)
        lineTo(sdLeft, sdTop + sdH - u * 0.04f)
        lineTo(sdLeft, sdTop + sdH * 0.42f)
        lineTo(sdLeft + u * 0.03f, sdTop + sdH * 0.36f)
        lineTo(sdLeft + u * 0.03f, sdTop + sdH * 0.22f)
        lineTo(sdLeft, sdTop + sdH * 0.18f)
        lineTo(sdLeft, sdTop + u * 0.04f)
        close()
    }
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.50f),
        topLeft = Offset(sdLeft - u * 0.03f, sdTop + u * 0.03f),
        size = Size(sdW + u * 0.02f, sdH),
        cornerRadius = CornerRadius(u * 0.05f)
    )
    drawPath(
        path = sdPath,
        brush = Brush.verticalGradient(
            colors = listOf(p.tertiaryShellTop, p.altShellBottom),
            startY = sdTop,
            endY = sdTop + sdH
        )
    )
    for (i in 0..3) {
        val cxPin = sdLeft + u * 0.065f + i * (sdW * 0.155f)
        val pinSize = Size(sdW * 0.095f, sdH * 0.18f)
        drawRoundRect(
            brush = p.detailFillBrush(NaturalGoldTop, NaturalGoldBottom),
            topLeft = Offset(cxPin, sdTop + u * 0.05f),
            size = pinSize,
            cornerRadius = CornerRadius(u * 0.015f)
        )
        drawRoundRect(
            color = p.detailStroke(NaturalGoldMid, useMidMono = true),
            topLeft = Offset(cxPin, sdTop + u * 0.05f),
            size = pinSize,
            cornerRadius = CornerRadius(u * 0.015f),
            style = Stroke(width = p.strokePx * 0.55f)
        )
    }
    drawRoundRect(
        brush = Brush.horizontalGradient(colors = listOf(p.shellTop, p.altShellTop)),
        topLeft = Offset(sdLeft + u * 0.06f, sdTop + sdH * 0.48f),
        size = Size(sdW - u * 0.12f, sdH * 0.36f),
        cornerRadius = CornerRadius(u * 0.03f)
    )
    drawRoundRect(
        color = p.highlight.copy(alpha = 0.65f),
        topLeft = Offset(sdLeft + u * 0.06f, sdTop + sdH * 0.48f),
        size = Size(sdW - u * 0.12f, sdH * 0.36f),
        cornerRadius = CornerRadius(u * 0.03f),
        style = Stroke(width = p.strokePx * 0.65f)
    )
    drawLine(
        color = p.highlight,
        start = Offset(sdLeft + u * 0.11f, sdTop + sdH * 0.61f),
        end = Offset(sdLeft + sdW - u * 0.11f, sdTop + sdH * 0.61f),
        strokeWidth = p.strokePx * 1.05f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = p.silverLight,
        start = Offset(sdLeft + u * 0.11f, sdTop + sdH * 0.73f),
        end = Offset(sdLeft + sdW - u * 0.19f, sdTop + sdH * 0.73f),
        strokeWidth = p.strokePx * 0.85f,
        cap = StrokeCap.Round
    )
    drawPath(
        path = sdPath,
        brush = Brush.linearGradient(
            colors = listOf(p.highlight, p.tertiary, p.secondary),
            start = Offset(sdLeft, sdTop),
            end = Offset(sdLeft + sdW, sdTop + sdH)
        ),
        style = Stroke(width = p.strokePx * 1.08f, join = StrokeJoin.Round)
    )
}

/**
 * 2. Display & Dual-Screen: Royal Violet/Indigo shaded dual-screen clamshell with glowing AMOLED displays & colored ABXY.
 */
private fun DrawScope.drawDualScreenClamshellArt(
    cx: Float,
    cy: Float,
    u: Float,
    p: CategoryArtPalette
) {
    val topShellW = u * 1.10f
    val topShellH = u * 0.46f
    val topLeft = Offset(cx - topShellW * 0.5f, cy - u * 0.46f)

    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(p.shellTop, p.shellBottom),
            startY = topLeft.y,
            endY = topLeft.y + topShellH
        ),
        topLeft = topLeft,
        size = Size(topShellW, topShellH),
        cornerRadius = CornerRadius(u * 0.09f)
    )
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(p.highlight, p.primary, p.secondary, p.tertiary),
            start = topLeft,
            end = Offset(topLeft.x + topShellW, topLeft.y + topShellH)
        ),
        topLeft = topLeft,
        size = Size(topShellW, topShellH),
        cornerRadius = CornerRadius(u * 0.09f),
        style = Stroke(width = p.strokePx * 1.1f)
    )

    val topScrPadX = u * 0.08f
    val topScrPadY = u * 0.055f
    val topScrPos = Offset(topLeft.x + topScrPadX, topLeft.y + topScrPadY)
    val topScrSize = Size(topShellW - topScrPadX * 2f, topShellH - topScrPadY * 2f)
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                lerp(p.hollowTop, Color(0xFF14112B), p.fillProgress),
                lerp(p.hollowBottom, lerp(Color(0xFF191538), NaturalCyan, 0.35f), p.fillProgress)
            ),
            start = topScrPos,
            end = Offset(topScrPos.x + topScrSize.width, topScrPos.y + topScrSize.height)
        ),
        topLeft = topScrPos,
        size = topScrSize,
        cornerRadius = CornerRadius(u * 0.045f)
    )
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(p.highlight, p.primary, p.tertiary)),
        topLeft = topScrPos,
        size = topScrSize,
        cornerRadius = CornerRadius(u * 0.045f),
        style = Stroke(width = p.strokePx * 0.85f)
    )

    val miniCardH = topScrSize.height * 0.56f
    val miniCardW = topScrSize.width * 0.22f
    val miniY = topScrPos.y + topScrSize.height * 0.24f
    val cardVividAccents = listOf(NaturalCyan, NaturalViolet, NaturalRose)
    for (i in -1..1) {
        val isCenter = i == 0
        val cardScale = if (isCenter) 1.16f else 0.88f
        val cw = miniCardW * cardScale
        val ch = miniCardH * cardScale
        val mx = cx + i * (miniCardW * 1.25f) - cw * 0.5f
        val my = miniY + (miniCardH - ch) * 0.5f
        val vivid = cardVividAccents[i + 1]
        drawRoundRect(
            brush = p.detailFillBrush(vivid, vivid),
            topLeft = Offset(mx, my),
            size = Size(cw, ch),
            cornerRadius = CornerRadius(u * 0.022f)
        )
        drawRoundRect(
            color = p.detailStroke(vivid),
            topLeft = Offset(mx, my),
            size = Size(cw, ch),
            cornerRadius = CornerRadius(u * 0.022f),
            style = Stroke(width = p.strokePx * 0.65f)
        )
    }

    // Central Cylindrical Hinge
    val hingeW = topShellW * 0.90f
    val hingeH = u * 0.085f
    val hingePos = Offset(cx - hingeW * 0.5f, topLeft.y + topShellH - u * 0.01f)
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(p.altShellTop, p.altShellBottom),
            startY = hingePos.y,
            endY = hingePos.y + hingeH
        ),
        topLeft = hingePos,
        size = Size(hingeW, hingeH),
        cornerRadius = CornerRadius(hingeH * 0.5f)
    )
    drawRoundRect(
        color = p.secondary,
        topLeft = hingePos,
        size = Size(hingeW, hingeH),
        cornerRadius = CornerRadius(hingeH * 0.5f),
        style = Stroke(width = p.strokePx * 0.8f)
    )
    drawCircle(
        color = p.detailStroke(NaturalCyan),
        radius = u * 0.020f,
        center = Offset(hingePos.x + hingeW - u * 0.08f, hingePos.y + hingeH * 0.52f)
    )
    drawCircle(
        color = p.detailStroke(NaturalEmeraldTop),
        radius = u * 0.017f,
        center = Offset(hingePos.x + hingeW - u * 0.14f, hingePos.y + hingeH * 0.52f)
    )

    // Bottom Clamshell Deck
    val botShellW = u * 1.14f
    val botShellH = u * 0.42f
    val botLeft = Offset(cx - botShellW * 0.5f, hingePos.y + hingeH - u * 0.01f)
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(p.altShellTop, p.shellBottom),
            startY = botLeft.y,
            endY = botLeft.y + botShellH
        ),
        topLeft = botLeft,
        size = Size(botShellW, botShellH),
        cornerRadius = CornerRadius(u * 0.10f)
    )
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(p.highlight, p.primary, p.secondary),
            start = botLeft,
            end = Offset(botLeft.x + botShellW, botLeft.y + botShellH)
        ),
        topLeft = botLeft,
        size = Size(botShellW, botShellH),
        cornerRadius = CornerRadius(u * 0.10f),
        style = Stroke(width = p.strokePx * 1.05f)
    )

    // Bottom Companion Screen with bento tiles
    val botScrW = botShellW * 0.44f
    val botScrH = botShellH * 0.78f
    val botScrPos = Offset(cx - botScrW * 0.5f, botLeft.y + (botShellH - botScrH) * 0.5f)
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                lerp(p.hollowTop, Color(0xFF131129), p.fillProgress),
                lerp(p.hollowBottom, Color(0xFF1F1942), p.fillProgress)
            ),
            start = botScrPos,
            end = Offset(botScrPos.x + botScrW, botScrPos.y + botScrH)
        ),
        topLeft = botScrPos,
        size = Size(botScrW, botScrH),
        cornerRadius = CornerRadius(u * 0.04f)
    )
    drawRoundRect(
        color = p.highlight.copy(alpha = 0.8f),
        topLeft = botScrPos,
        size = Size(botScrW, botScrH),
        cornerRadius = CornerRadius(u * 0.04f),
        style = Stroke(width = p.strokePx * 0.75f)
    )
    val tileW = botScrW * 0.39f
    val tileH = botScrH * 0.34f
    val tilePadX = botScrW * 0.08f
    val tilePadY = botScrH * 0.11f
    val bentoColors = listOf(NaturalViolet, NaturalCyan, NaturalRose, NaturalEmeraldTop)
    for (r in 0..1) {
        for (c in 0..1) {
            val col = bentoColors[r * 2 + c]
            val tl = Offset(
                botScrPos.x + tilePadX + c * (tileW + botScrW * 0.06f),
                botScrPos.y + tilePadY + r * (tileH + botScrH * 0.09f)
            )
            drawRoundRect(
                brush = p.detailFillBrush(col, col),
                topLeft = tl,
                size = Size(tileW, tileH),
                cornerRadius = CornerRadius(u * 0.015f)
            )
            drawRoundRect(
                color = p.detailStroke(col, useMidMono = true),
                topLeft = tl,
                size = Size(tileW, tileH),
                cornerRadius = CornerRadius(u * 0.015f),
                style = Stroke(width = p.strokePx * 0.55f)
            )
        }
    }

    // Left D-pad + Cyan LED stick
    val leftControlX = botLeft.x + botShellW * 0.145f
    val dpadY = botLeft.y + botShellH * 0.36f
    val arm = u * 0.075f
    val thick = u * 0.032f
    drawRoundRect(p.highlight, Offset(leftControlX - arm, dpadY - thick * 0.5f), Size(arm * 2f, thick), CornerRadius(thick * 0.35f))
    drawRoundRect(p.highlight, Offset(leftControlX - thick * 0.5f, dpadY - arm), Size(thick, arm * 2f), CornerRadius(thick * 0.35f))
    val leftStickCenter = Offset(leftControlX + u * 0.055f, botLeft.y + botShellH * 0.72f)
    drawCircle(p.detailFillTop(NaturalCyan), u * 0.056f, leftStickCenter)
    drawCircle(p.detailStroke(NaturalCyan), u * 0.056f, leftStickCenter, style = Stroke(width = p.strokePx * 0.9f))

    // Right controls: Natural-color ABXY + Cyan LED stick
    val rightControlX = botLeft.x + botShellW * 0.855f
    val abxyY = botLeft.y + botShellH * 0.36f
    val btnR = u * 0.026f
    val btnSpread = u * 0.060f
    val abxyButtons = listOf(
        Offset(rightControlX, abxyY - btnSpread) to NaturalGoldMid,
        Offset(rightControlX, abxyY + btnSpread) to NaturalEmeraldTop,
        Offset(rightControlX - btnSpread, abxyY) to NaturalBlue,
        Offset(rightControlX + btnSpread, abxyY) to NaturalRose
    )
    abxyButtons.forEach { (pos, col) ->
        drawCircle(p.detailFillTop(col), btnR, pos)
        drawCircle(p.detailStroke(col), btnR, pos, style = Stroke(width = p.strokePx * 0.55f))
    }
    val rightStickCenter = Offset(rightControlX - u * 0.055f, botLeft.y + botShellH * 0.72f)
    drawCircle(p.detailFillTop(NaturalCyan), u * 0.056f, rightStickCenter)
    drawCircle(p.detailStroke(NaturalCyan), u * 0.056f, rightStickCenter, style = Stroke(width = p.strokePx * 0.9f))
}

/**
 * 3. Accounts & Services: Plasma Rose/Magenta shaded cloud rack + Trophy shield & Gold chalice.
 */
private fun DrawScope.drawCloudTrophyShieldArt(
    cx: Float,
    cy: Float,
    u: Float,
    p: CategoryArtPalette
) {
    val cloudCx = cx - u * 0.16f
    val cloudCy = cy - u * 0.08f
    val cloudW = u * 0.94f
    val cloudH = u * 0.56f

    for (i in 0..1) {
        val arcR = u * (0.14f + i * 0.085f)
        drawArc(
            color = if (i == 0) p.tertiary else p.primary.copy(alpha = 0.78f),
            startAngle = 205f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = Offset(cloudCx - cloudW * 0.42f - arcR * 0.5f, cloudCy - cloudH * 0.52f - arcR * 0.5f),
            size = Size(arcR, arcR),
            style = Stroke(width = p.strokePx * 1.0f, cap = StrokeCap.Round)
        )
    }

    val cloudPath = Path().apply {
        val baseY = cloudCy + cloudH * 0.36f
        val leftX = cloudCx - cloudW * 0.44f
        val rightX = cloudCx + cloudW * 0.42f
        moveTo(leftX + u * 0.12f, baseY)
        lineTo(rightX - u * 0.10f, baseY)
        cubicTo(rightX + u * 0.08f, baseY, rightX + u * 0.08f, baseY - u * 0.24f, rightX - u * 0.10f, baseY - u * 0.26f)
        cubicTo(rightX - u * 0.08f, cloudCy - cloudH * 0.46f, cloudCx + u * 0.08f, cloudCy - cloudH * 0.54f, cloudCx - u * 0.04f, cloudCy - cloudH * 0.38f)
        cubicTo(cloudCx - u * 0.24f, cloudCy - cloudH * 0.52f, leftX + u * 0.02f, cloudCy - cloudH * 0.24f, leftX + u * 0.04f, baseY - u * 0.22f)
        cubicTo(leftX - u * 0.10f, baseY - u * 0.20f, leftX - u * 0.10f, baseY, leftX + u * 0.12f, baseY)
        close()
    }
    drawPath(
        path = cloudPath,
        brush = Brush.verticalGradient(
            colors = listOf(p.shellTop, p.shellBottom),
            startY = cloudCy - cloudH * 0.52f,
            endY = cloudCy + cloudH * 0.38f
        )
    )
    drawPath(
        path = cloudPath,
        brush = Brush.linearGradient(
            colors = listOf(p.highlight, p.primary, p.secondary),
            start = Offset(cloudCx - cloudW * 0.5f, cloudCy - cloudH * 0.5f),
            end = Offset(cloudCx + cloudW * 0.5f, cloudCy + cloudH * 0.4f)
        ),
        style = Stroke(width = p.strokePx * 1.12f, join = StrokeJoin.Round)
    )

    val rackW = u * 0.52f
    val rackH = u * 0.13f
    val rackX = cloudCx - rackW * 0.56f
    for (r in 0..1) {
        val ry = cloudCy - u * 0.09f + r * (rackH + u * 0.055f)
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(p.altShellBottom, p.recess.copy(alpha = 0.85f))),
            topLeft = Offset(rackX, ry),
            size = Size(rackW, rackH),
            cornerRadius = CornerRadius(u * 0.03f)
        )
        drawRoundRect(
            color = p.highlight.copy(alpha = 0.72f),
            topLeft = Offset(rackX, ry),
            size = Size(rackW, rackH),
            cornerRadius = CornerRadius(u * 0.03f),
            style = Stroke(width = p.strokePx * 0.72f)
        )
        drawCircle(p.detailStroke(NaturalGoldMid), u * 0.022f, Offset(rackX + u * 0.065f, ry + rackH * 0.5f))
        drawCircle(p.detailStroke(NaturalEmeraldTop), u * 0.017f, Offset(rackX + u * 0.125f, ry + rackH * 0.5f))
        drawLine(
            color = p.highlight.copy(alpha = 0.80f),
            start = Offset(rackX + u * 0.20f, ry + rackH * 0.5f),
            end = Offset(rackX + rackW - u * 0.06f, ry + rackH * 0.5f),
            strokeWidth = p.strokePx * 0.9f,
            cap = StrokeCap.Round
        )
    }

    // Front-right Hero: Trophy / Achievement Shield Emblem
    val shCx = cx + u * 0.30f
    val shCy = cy + u * 0.12f
    val shW = u * 0.54f
    val shH = u * 0.62f

    val shieldPath = Path().apply {
        val topY = shCy - shH * 0.50f
        moveTo(shCx, topY)
        lineTo(shCx + shW * 0.48f, topY + shH * 0.14f)
        lineTo(shCx + shW * 0.44f, shCy + shH * 0.08f)
        cubicTo(shCx + shW * 0.38f, shCy + shH * 0.34f, shCx + shW * 0.14f, shCy + shH * 0.44f, shCx, shCy + shH * 0.52f)
        cubicTo(shCx - shW * 0.14f, shCy + shH * 0.44f, shCx - shW * 0.38f, shCy + shH * 0.34f, shCx - shW * 0.44f, shCy + shH * 0.08f)
        lineTo(shCx - shW * 0.48f, topY + shH * 0.14f)
        close()
    }
    drawCircle(Color.Black.copy(alpha = 0.50f), shW * 0.54f, Offset(shCx - u * 0.02f, shCy + u * 0.03f))
    drawPath(
        path = shieldPath,
        brush = Brush.verticalGradient(
            colors = listOf(p.altShellTop, p.altShellBottom),
            startY = shCy - shH * 0.5f,
            endY = shCy + shH * 0.52f
        )
    )
    drawPath(
        path = shieldPath,
        brush = Brush.linearGradient(
            colors = listOf(p.highlight, p.detailStroke(NaturalGoldMid), p.primary),
            start = Offset(shCx - shW * 0.45f, shCy - shH * 0.45f),
            end = Offset(shCx + shW * 0.45f, shCy + shH * 0.50f)
        ),
        style = Stroke(width = p.strokePx * 1.22f, join = StrokeJoin.Round)
    )

    // Radiant Gold Trophy Chalice inside Shield
    val cupTop = shCy - shH * 0.24f
    val cupW = shW * 0.42f
    val cupH = shH * 0.27f
    val goldStrokeBrush = Brush.verticalGradient(
        colors = listOf(
            p.detailStroke(NaturalGoldTop),
            p.detailStroke(NaturalGoldMid),
            p.detailStroke(NaturalGoldBottom, useMidMono = true)
        ),
        startY = cupTop,
        endY = shCy + shH * 0.30f
    )
    drawArc(
        brush = goldStrokeBrush,
        startAngle = 90f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(shCx - cupW * 0.82f, cupTop + cupH * 0.10f),
        size = Size(cupW * 0.42f, cupH * 0.62f),
        style = Stroke(width = p.strokePx * 1.05f, cap = StrokeCap.Round)
    )
    drawArc(
        brush = goldStrokeBrush,
        startAngle = -90f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(shCx + cupW * 0.40f, cupTop + cupH * 0.10f),
        size = Size(cupW * 0.42f, cupH * 0.62f),
        style = Stroke(width = p.strokePx * 1.05f, cap = StrokeCap.Round)
    )
    val cupPath = Path().apply {
        moveTo(shCx - cupW * 0.5f, cupTop)
        lineTo(shCx + cupW * 0.5f, cupTop)
        lineTo(shCx + cupW * 0.36f, cupTop + cupH * 0.72f)
        cubicTo(shCx + cupW * 0.26f, cupTop + cupH, shCx - cupW * 0.26f, cupTop + cupH, shCx - cupW * 0.36f, cupTop + cupH * 0.72f)
        close()
    }
    drawPath(path = cupPath, brush = p.detailFillBrush(NaturalGoldTop, NaturalGoldBottom))
    drawPath(path = cupPath, brush = goldStrokeBrush, style = Stroke(width = p.strokePx * 0.85f, join = StrokeJoin.Round))
    drawLine(
        brush = goldStrokeBrush,
        start = Offset(shCx, cupTop + cupH * 0.95f),
        end = Offset(shCx, cupTop + cupH * 1.48f),
        strokeWidth = p.strokePx * 1.6f,
        cap = StrokeCap.Round
    )
    drawRoundRect(
        brush = p.detailFillBrush(NaturalGoldMid, NaturalGoldBottom),
        topLeft = Offset(shCx - cupW * 0.38f, cupTop + cupH * 1.42f),
        size = Size(cupW * 0.76f, u * 0.055f),
        cornerRadius = CornerRadius(u * 0.02f)
    )
    drawRoundRect(
        brush = goldStrokeBrush,
        topLeft = Offset(shCx - cupW * 0.38f, cupTop + cupH * 1.42f),
        size = Size(cupW * 0.76f, u * 0.055f),
        cornerRadius = CornerRadius(u * 0.02f),
        style = Stroke(width = p.strokePx * 0.65f)
    )
    drawSparkleStar(Offset(shCx + shW * 0.44f, shCy - shH * 0.42f), u * 0.085f, p.detailStroke(NaturalGoldMid), p.fillProgress)
    drawSparkleStar(Offset(cloudCx - cloudW * 0.44f, cloudCy - cloudH * 0.20f), u * 0.06f, p.tertiary, p.fillProgress)
}

/**
 * 4. Emulators & Android: Phosphor Emerald/Mint silicon processor + gold pins + shaded gear & Android robot.
 */
private fun DrawScope.drawChipAndroidGearArt(
    cx: Float,
    cy: Float,
    u: Float,
    p: CategoryArtPalette
) {
    val chipSize = u * 0.64f
    val chipCx = cx - u * 0.18f
    val chipCy = cy - u * 0.02f
    val chipLeft = chipCx - chipSize * 0.5f
    val chipTop = chipCy - chipSize * 0.5f

    val pinCount = 4
    val pinLen = u * 0.095f
    val pinStep = (chipSize * 0.66f) / (pinCount - 1).coerceAtLeast(1)
    val pinStartOffset = chipSize * 0.17f
    val pinBrush = Brush.linearGradient(
        listOf(p.detailStroke(NaturalGoldTop), p.detailStroke(NaturalGoldBottom, useMidMono = true))
    )
    for (i in 0 until pinCount) {
        val offset = pinStartOffset + i * pinStep
        drawLine(pinBrush, Offset(chipLeft + offset, chipTop - pinLen), Offset(chipLeft + offset, chipTop), p.strokePx * 1.3f, StrokeCap.Round)
        drawLine(pinBrush, Offset(chipLeft + offset, chipTop + chipSize), Offset(chipLeft + offset, chipTop + chipSize + pinLen), p.strokePx * 1.3f, StrokeCap.Round)
        drawLine(pinBrush, Offset(chipLeft - pinLen, chipTop + offset), Offset(chipLeft, chipTop + offset), p.strokePx * 1.3f, StrokeCap.Round)
        drawLine(pinBrush, Offset(chipLeft + chipSize, chipTop + offset), Offset(chipLeft + chipSize + pinLen, chipTop + offset), p.strokePx * 1.3f, StrokeCap.Round)
    }

    drawRoundRect(
        brush = Brush.verticalGradient(colors = listOf(p.shellTop, p.shellBottom), startY = chipTop, endY = chipTop + chipSize),
        topLeft = Offset(chipLeft, chipTop),
        size = Size(chipSize, chipSize),
        cornerRadius = CornerRadius(u * 0.075f)
    )
    drawRoundRect(
        brush = Brush.linearGradient(colors = listOf(p.highlight, p.primary, p.secondary), start = Offset(chipLeft, chipTop), end = Offset(chipLeft + chipSize, chipTop + chipSize)),
        topLeft = Offset(chipLeft, chipTop),
        size = Size(chipSize, chipSize),
        cornerRadius = CornerRadius(u * 0.075f),
        style = Stroke(width = p.strokePx * 1.12f)
    )

    val dieSize = chipSize * 0.52f
    val diePos = Offset(chipCx - dieSize * 0.5f, chipCy - dieSize * 0.5f)
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(p.altShellTop, p.tertiaryShellTop, p.altShellBottom),
            start = diePos,
            end = Offset(diePos.x + dieSize, diePos.y + dieSize)
        ),
        topLeft = diePos,
        size = Size(dieSize, dieSize),
        cornerRadius = CornerRadius(u * 0.045f)
    )
    drawRoundRect(
        color = p.highlight.copy(alpha = 0.80f),
        topLeft = diePos,
        size = Size(dieSize, dieSize),
        cornerRadius = CornerRadius(u * 0.045f),
        style = Stroke(width = p.strokePx * 0.85f)
    )
    drawLine(
        color = p.highlight,
        start = Offset(diePos.x + dieSize * 0.22f, diePos.y + dieSize * 0.76f),
        end = Offset(diePos.x + dieSize * 0.76f, diePos.y + dieSize * 0.22f),
        strokeWidth = p.strokePx * 1.15f,
        cap = StrokeCap.Round
    )
    drawCircle(p.detailStroke(NaturalGoldMid), u * 0.032f, Offset(chipLeft + chipSize * 0.16f, chipTop + chipSize * 0.16f))

    // Front-right Hero: Shaded Teal Gear + Emerald Android Robot Head
    val gearCx = cx + u * 0.30f
    val gearCy = cy + u * 0.13f
    val gearOuterR = u * 0.31f
    val gearInnerR = u * 0.23f

    drawCircle(Color.Black.copy(alpha = 0.50f), gearOuterR * 1.05f, Offset(gearCx - u * 0.02f, gearCy + u * 0.03f))

    val teeth = 8
    val gearPath = Path()
    for (i in 0 until teeth) {
        val baseAngle = (i * 2.0 * PI / teeth)
        val step = (2.0 * PI / teeth)
        val a0 = baseAngle
        val a1 = baseAngle + step * 0.18
        val a2 = baseAngle + step * 0.44
        val a3 = baseAngle + step * 0.62
        val pts = listOf(
            Offset(gearCx + (gearInnerR * cos(a0)).toFloat(), gearCy + (gearInnerR * sin(a0)).toFloat()),
            Offset(gearCx + (gearOuterR * cos(a1)).toFloat(), gearCy + (gearOuterR * sin(a1)).toFloat()),
            Offset(gearCx + (gearOuterR * cos(a2)).toFloat(), gearCy + (gearOuterR * sin(a2)).toFloat()),
            Offset(gearCx + (gearInnerR * cos(a3)).toFloat(), gearCy + (gearInnerR * sin(a3)).toFloat())
        )
        if (i == 0) gearPath.moveTo(pts[0].x, pts[0].y) else gearPath.lineTo(pts[0].x, pts[0].y)
        gearPath.lineTo(pts[1].x, pts[1].y)
        gearPath.lineTo(pts[2].x, pts[2].y)
        gearPath.lineTo(pts[3].x, pts[3].y)
    }
    gearPath.close()

    drawPath(
        path = gearPath,
        brush = Brush.verticalGradient(colors = listOf(p.altShellTop, p.altShellBottom), startY = gearCy - gearOuterR, endY = gearCy + gearOuterR)
    )
    drawPath(
        path = gearPath,
        brush = Brush.linearGradient(colors = listOf(p.highlight, p.primary, p.secondary), start = Offset(gearCx - gearOuterR, gearCy - gearOuterR), end = Offset(gearCx + gearOuterR, gearCy + gearOuterR)),
        style = Stroke(width = p.strokePx * 1.08f, join = StrokeJoin.Round)
    )
    drawCircle(p.recess, gearInnerR * 0.84f, Offset(gearCx, gearCy))
    drawCircle(p.tertiary.copy(alpha = 0.72f), gearInnerR * 0.84f, Offset(gearCx, gearCy), style = Stroke(width = p.strokePx * 0.75f))

    val headR = gearInnerR * 0.56f
    val headBaseY = gearCy + headR * 0.36f
    drawLine(p.detailStroke(NaturalEmeraldTop), Offset(gearCx - headR * 0.42f, headBaseY - headR * 0.72f), Offset(gearCx - headR * 0.72f, headBaseY - headR * 1.18f), p.strokePx * 1.1f, StrokeCap.Round)
    drawLine(p.detailStroke(NaturalEmeraldTop), Offset(gearCx + headR * 0.42f, headBaseY - headR * 0.72f), Offset(gearCx + headR * 0.72f, headBaseY - headR * 1.18f), p.strokePx * 1.1f, StrokeCap.Round)
    val domePath = Path().apply {
        arcTo(Rect(gearCx - headR, headBaseY - headR, gearCx + headR, headBaseY + headR), 180f, 180f, false)
        close()
    }
    drawPath(
        path = domePath,
        brush = p.detailFillBrush(NaturalEmeraldTop, NaturalEmeraldBottom)
    )
    drawPath(
        path = domePath,
        color = p.detailStroke(NaturalEmeraldTop),
        style = Stroke(width = p.strokePx * 0.85f, join = StrokeJoin.Round)
    )
    drawCircle(p.highlight, headR * 0.14f, Offset(gearCx - headR * 0.38f, headBaseY - headR * 0.36f))
    drawCircle(p.highlight, headR * 0.14f, Offset(gearCx + headR * 0.38f, headBaseY - headR * 0.36f))
}

/**
 * 5. Controls & Appearance: Solar Amber/Coral shaded ergonomic controller + 5-color swatch deck + natural ABXY.
 */
private fun DrawScope.drawGamepadSwatchesArt(
    cx: Float,
    cy: Float,
    u: Float,
    p: CategoryArtPalette
) {
    val pivot = Offset(cx + u * 0.34f, cy + u * 0.30f)
    val swatchW = u * 0.24f
    val swatchH = u * 0.56f
    val swatches = listOf(
        -42f to NaturalCyan,
        -22f to NaturalViolet,
        -2f to NaturalGoldMid,
        18f to NaturalRose,
        36f to NaturalEmeraldTop
    )
    swatches.forEach { (angleDeg, swatchColor) ->
        rotate(degrees = angleDeg, pivot = pivot) {
            val topLeft = Offset(pivot.x - swatchW * 0.5f, pivot.y - swatchH)
            drawRoundRect(Color.Black.copy(alpha = 0.36f), Offset(topLeft.x + u * 0.015f, topLeft.y + u * 0.02f), Size(swatchW, swatchH), CornerRadius(u * 0.055f))
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        p.detailFillTop(swatchColor, lighten = 0.24f),
                        p.detailFillBottom(swatchColor, darken = 0.30f)
                    ),
                    startY = topLeft.y,
                    endY = topLeft.y + swatchH
                ),
                topLeft = topLeft,
                size = Size(swatchW, swatchH),
                cornerRadius = CornerRadius(u * 0.055f)
            )
            drawRoundRect(
                color = p.detailStroke(Color.White.copy(alpha = 0.78f)),
                topLeft = topLeft,
                size = Size(swatchW, swatchH),
                cornerRadius = CornerRadius(u * 0.055f),
                style = Stroke(width = p.strokePx * 0.75f)
            )
            drawLine(
                color = p.highlight.copy(alpha = 0.75f),
                start = Offset(topLeft.x + swatchW * 0.26f, topLeft.y + u * 0.075f),
                end = Offset(topLeft.x + swatchW * 0.74f, topLeft.y + u * 0.075f),
                strokeWidth = p.strokePx * 0.85f,
                cap = StrokeCap.Round
            )
        }
    }
    drawCircle(p.recess, u * 0.045f, pivot)
    drawCircle(p.highlight, u * 0.045f, pivot, style = Stroke(width = p.strokePx * 0.8f))

    // Center-left Hero: Shaded Solar Amber/Coral Controller
    val padCx = cx - u * 0.16f
    val padCy = cy + u * 0.04f
    val padW = u * 0.92f
    val padH = u * 0.58f

    val leftBumperPos = Offset(padCx - padW * 0.38f, padCy - padH * 0.56f)
    val rightBumperPos = Offset(padCx + padW * 0.14f, padCy - padH * 0.56f)
    val bumperSize = Size(padW * 0.24f, padH * 0.16f)
    drawRoundRect(Brush.verticalGradient(listOf(p.altShellTop, p.altShellBottom)), leftBumperPos, bumperSize, CornerRadius(u * 0.04f))
    drawRoundRect(p.secondary, leftBumperPos, bumperSize, CornerRadius(u * 0.04f), style = Stroke(p.strokePx * 0.75f))
    drawRoundRect(Brush.verticalGradient(listOf(p.tertiaryShellTop, p.tertiaryShellBottom)), rightBumperPos, bumperSize, CornerRadius(u * 0.04f))
    drawRoundRect(p.tertiary, rightBumperPos, bumperSize, CornerRadius(u * 0.04f), style = Stroke(p.strokePx * 0.75f))

    val padPath = Path().apply {
        val topY = padCy - padH * 0.44f
        val midBotY = padCy + padH * 0.20f
        val gripBotY = padCy + padH * 0.54f
        moveTo(padCx - padW * 0.30f, topY)
        lineTo(padCx + padW * 0.30f, topY)
        cubicTo(padCx + padW * 0.46f, topY, padCx + padW * 0.52f, padCy - padH * 0.10f, padCx + padW * 0.46f, gripBotY - u * 0.04f)
        cubicTo(padCx + padW * 0.42f, gripBotY + u * 0.08f, padCx + padW * 0.26f, gripBotY + u * 0.04f, padCx + padW * 0.19f, midBotY)
        lineTo(padCx - padW * 0.19f, midBotY)
        cubicTo(padCx - padW * 0.26f, gripBotY + u * 0.04f, padCx - padW * 0.42f, gripBotY + u * 0.08f, padCx - padW * 0.46f, gripBotY - u * 0.04f)
        cubicTo(padCx - padW * 0.52f, padCy - padH * 0.10f, padCx - padW * 0.46f, topY, padCx - padW * 0.30f, topY)
        close()
    }
    drawRoundRect(Color.Black.copy(alpha = 0.48f), Offset(padCx - padW * 0.46f, padCy - padH * 0.40f), Size(padW * 0.92f, padH * 0.78f), CornerRadius(u * 0.18f))
    drawPath(
        path = padPath,
        brush = Brush.verticalGradient(colors = listOf(p.shellTop, p.shellBottom), startY = padCy - padH * 0.45f, endY = padCy + padH * 0.58f)
    )
    drawPath(
        path = padPath,
        brush = Brush.linearGradient(colors = listOf(p.highlight, p.primary, p.secondary), start = Offset(padCx - padW * 0.48f, padCy - padH * 0.44f), end = Offset(padCx + padW * 0.48f, padCy + padH * 0.54f)),
        style = Stroke(width = p.strokePx * 1.18f, join = StrokeJoin.Round)
    )

    val dpadX = padCx - padW * 0.27f
    val dpadY = padCy - padH * 0.07f
    val arm = u * 0.082f
    val bar = u * 0.036f
    drawRoundRect(p.recess, Offset(dpadX - arm, dpadY - bar * 0.5f), Size(arm * 2f, bar), CornerRadius(bar * 0.35f))
    drawRoundRect(p.recess, Offset(dpadX - bar * 0.5f, dpadY - arm), Size(bar, arm * 2f), CornerRadius(bar * 0.35f))
    drawRoundRect(p.highlight, Offset(dpadX - arm, dpadY - bar * 0.5f), Size(arm * 2f, bar), CornerRadius(bar * 0.35f), style = Stroke(p.strokePx * 0.75f))
    drawRoundRect(p.highlight, Offset(dpadX - bar * 0.5f, dpadY - arm), Size(bar, arm * 2f), CornerRadius(bar * 0.35f), style = Stroke(p.strokePx * 0.75f))

    val stickY = padCy + padH * 0.08f
    val stickR = u * 0.058f
    val leftStick = Offset(padCx - padW * 0.12f, stickY)
    val rightStick = Offset(padCx + padW * 0.12f, stickY)
    drawCircle(p.recess, stickR, leftStick)
    drawCircle(p.detailStroke(NaturalCyan), stickR, leftStick, style = Stroke(width = p.strokePx * 0.95f))
    drawCircle(p.detailFillTop(NaturalCyan), stickR * 0.42f, leftStick)

    drawCircle(p.recess, stickR, rightStick)
    drawCircle(p.detailStroke(NaturalCyan), stickR, rightStick, style = Stroke(width = p.strokePx * 0.95f))
    drawCircle(p.detailFillTop(NaturalCyan), stickR * 0.42f, rightStick)

    val abxyX = padCx + padW * 0.27f
    val abxyY = padCy - padH * 0.08f
    val btnR = u * 0.032f
    val spread = u * 0.072f
    val btns = listOf(
        Offset(abxyX, abxyY - spread) to NaturalGoldMid,
        Offset(abxyX, abxyY + spread) to NaturalEmeraldTop,
        Offset(abxyX - spread, abxyY) to NaturalBlue,
        Offset(abxyX + spread, abxyY) to NaturalRose
    )
    btns.forEach { (pos, col) ->
        drawCircle(p.detailFillTop(col), btnR, pos)
        drawCircle(p.detailStroke(col), btnR, pos, style = Stroke(width = p.strokePx * 0.65f))
    }
}

/**
 * 6. About & Diagnostics: Glacier Sky/Periwinkle shaded telemetry panel + core diagnostic shield & infinity loop.
 */
private fun DrawScope.drawAboutDiagnosticsArt(
    cx: Float,
    cy: Float,
    u: Float,
    p: CategoryArtPalette
) {
    // 1. Back-right Shaded Telemetry Panel
    val panelW = u * 0.72f
    val panelH = u * 0.56f
    val panelX = cx + u * 0.02f - panelW * 0.12f
    val panelY = cy - u * 0.34f
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.46f),
        topLeft = Offset(panelX + u * 0.02f, panelY + u * 0.03f),
        size = Size(panelW, panelH),
        cornerRadius = CornerRadius(u * 0.06f)
    )
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(p.altShellTop, p.altShellBottom),
            startY = panelY,
            endY = panelY + panelH
        ),
        topLeft = Offset(panelX, panelY),
        size = Size(panelW, panelH),
        cornerRadius = CornerRadius(u * 0.06f)
    )
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.highlight, p.primary, p.secondary)),
        topLeft = Offset(panelX, panelY),
        size = Size(panelW, panelH),
        cornerRadius = CornerRadius(u * 0.06f),
        style = Stroke(width = p.strokePx * 1.05f)
    )

    // Header traffic dots + pulse waveform
    val dotY = panelY + u * 0.085f
    listOf(
        Offset(panelX + u * 0.09f, dotY) to NaturalRose,
        Offset(panelX + u * 0.16f, dotY) to NaturalGoldMid,
        Offset(panelX + u * 0.23f, dotY) to NaturalEmeraldTop
    ).forEach { (pos, col) ->
        drawCircle(p.detailFillTop(col), u * 0.022f, pos)
        drawCircle(p.detailStroke(col), u * 0.022f, pos, style = Stroke(p.strokePx * 0.5f))
    }

    val waveY = panelY + panelH * 0.54f
    val wavePath = Path().apply {
        moveTo(panelX + u * 0.09f, waveY)
        lineTo(panelX + panelW * 0.28f, waveY)
        lineTo(panelX + panelW * 0.38f, waveY - panelH * 0.22f)
        lineTo(panelX + panelW * 0.50f, waveY + panelH * 0.20f)
        lineTo(panelX + panelW * 0.62f, waveY - panelH * 0.14f)
        lineTo(panelX + panelW * 0.72f, waveY)
        lineTo(panelX + panelW - u * 0.08f, waveY)
    }
    drawPath(
        path = wavePath,
        brush = Brush.horizontalGradient(listOf(p.highlight, p.primary, p.tertiary)),
        style = Stroke(width = p.strokePx * 1.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Mini telemetry bar readout bottom of panel
    val barCols = listOf(NaturalCyan, NaturalBlue, NaturalGoldMid, NaturalEmeraldTop)
    barCols.forEachIndexed { idx, col ->
        val bx = panelX + u * 0.12f + idx * u * 0.14f
        val bh = u * (0.06f + ((idx % 2) + 1) * 0.035f)
        val tl = Offset(bx, panelY + panelH - u * 0.06f - bh)
        val sz = Size(u * 0.075f, bh)
        drawRoundRect(
            brush = p.detailFillBrush(col, col),
            topLeft = tl,
            size = sz,
            cornerRadius = CornerRadius(u * 0.018f)
        )
        drawRoundRect(
            color = p.detailStroke(col, useMidMono = true),
            topLeft = tl,
            size = sz,
            cornerRadius = CornerRadius(u * 0.018f),
            style = Stroke(width = p.strokePx * 0.55f)
        )
    }

    // 2. Front-left Hero: Shaded Glacier Diagnostic Shield with Infinity Ribbon
    val shCx = cx - u * 0.22f
    val shCy = cy + u * 0.10f
    val shW = u * 0.64f
    val shH = u * 0.68f
    val shieldPath = Path().apply {
        val topY = shCy - shH * 0.50f
        moveTo(shCx, topY)
        lineTo(shCx + shW * 0.48f, topY + shH * 0.15f)
        lineTo(shCx + shW * 0.44f, shCy + shH * 0.10f)
        cubicTo(shCx + shW * 0.38f, shCy + shH * 0.34f, shCx + shW * 0.14f, shCy + shH * 0.44f, shCx, shCy + shH * 0.52f)
        cubicTo(shCx - shW * 0.14f, shCy + shH * 0.44f, shCx - shW * 0.38f, shCy + shH * 0.34f, shCx - shW * 0.44f, shCy + shH * 0.10f)
        lineTo(shCx - shW * 0.48f, topY + shH * 0.15f)
        close()
    }
    drawCircle(Color.Black.copy(alpha = 0.50f), shW * 0.56f, Offset(shCx - u * 0.02f, shCy + u * 0.03f))
    drawPath(
        path = shieldPath,
        brush = Brush.verticalGradient(
            colors = listOf(p.shellTop, p.shellBottom),
            startY = shCy - shH * 0.5f,
            endY = shCy + shH * 0.52f
        )
    )
    drawPath(
        path = shieldPath,
        brush = Brush.linearGradient(
            colors = listOf(p.highlight, p.primary, p.secondary),
            start = Offset(shCx - shW * 0.45f, shCy - shH * 0.45f),
            end = Offset(shCx + shW * 0.45f, shCy + shH * 0.50f)
        ),
        style = Stroke(width = p.strokePx * 1.25f, join = StrokeJoin.Round)
    )

    // Prismatic Infinity Loop inside the Hero Shield (monochrome silver at fillProgress=0f)
    val infW = shW * 0.36f
    val infH = shH * 0.15f
    val infCy = shCy - shH * 0.03f
    val infPath = Path().apply {
        moveTo(shCx, infCy)
        cubicTo(shCx + infW * 0.55f, infCy - infH * 1.45f, shCx + infW * 1.15f, infCy - infH * 0.90f, shCx + infW * 0.92f, infCy)
        cubicTo(shCx + infW * 1.15f, infCy + infH * 0.90f, shCx + infW * 0.55f, infCy + infH * 1.45f, shCx, infCy)
        cubicTo(shCx - infW * 0.55f, infCy - infH * 1.45f, shCx - infW * 1.15f, infCy - infH * 0.90f, shCx - infW * 0.92f, infCy)
        cubicTo(shCx - infW * 1.15f, infCy + infH * 0.90f, shCx - infW * 0.55f, infCy + infH * 1.45f, shCx, infCy)
    }
    val ribbonColors = InfinityColors.PrismaticRibbonColors.map { vivid ->
        p.detailStroke(lerp(vivid, Color.White, 0.18f))
    }
    drawPath(
        path = infPath,
        brush = Brush.horizontalGradient(
            colors = ribbonColors,
            startX = shCx - infW,
            endX = shCx + infW
        ),
        style = Stroke(width = p.strokePx * 2.15f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawSparkleStar(Offset(shCx + shW * 0.46f, shCy - shH * 0.40f), u * 0.075f, p.highlight, p.fillProgress)
    drawSparkleStar(Offset(panelX + panelW - u * 0.06f, panelY - u * 0.04f), u * 0.065f, p.tertiary, p.fillProgress)
}

internal fun DrawScope.drawSparkleStar(
    center: Offset,
    radius: Float,
    color: Color,
    fillProgress: Float = 1f
) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x, center.y, center.x + radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + radius)
        quadraticTo(center.x, center.y, center.x - radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - radius)
        close()
    }
    if (fillProgress > 0.05f) {
        drawPath(path = path, color = color.copy(alpha = color.alpha * fillProgress))
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = (radius * 0.18f).coerceAtLeast(1.1f), join = StrokeJoin.Round)
    )
}
