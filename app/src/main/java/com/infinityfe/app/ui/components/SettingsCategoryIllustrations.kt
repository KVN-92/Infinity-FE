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

private data class CategoryArtPalette(
    val primary: Color,
    val silverLight: Color,
    val silverMid: Color,
    val highlight: Color,
    val shellTop: Color,
    val shellBottom: Color,
    val recess: Color,
    val rim: Color,
    val strokePx: Float,
    val isFocused: Boolean
)

/**
 * Bespoke charcoal-and-silver duotone Canvas illustrations with a single unified accent
 * highlight for each Level 1 Settings category card.
 * Scales responsively from DrawScope bounds across 6.0" primary and 3.92" compact displays.
 */
@Composable
fun SettingsCategoryIllustration(
    category: SettingsCategory,
    accentColor: Color,
    isFocused: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val unit = minOf(w * 0.72f, h).coerceAtLeast(1f)
        if (unit <= 1f) return@Canvas

        val cx = w * 0.5f
        val cy = h * 0.5f

        val palette = CategoryArtPalette(
            primary = if (isFocused) accentColor else accentColor.copy(alpha = 0.78f),
            silverLight = if (isFocused) InfinityColors.BrushedSilverLight else InfinityColors.BrushedSilverLight.copy(alpha = 0.78f),
            silverMid = if (isFocused) InfinityColors.BrushedSilverMid else InfinityColors.BrushedSilverMid.copy(alpha = 0.72f),
            highlight = Color.White.copy(alpha = if (isFocused) 0.76f else 0.42f),
            shellTop = if (isFocused) Color(0xFF282B34) else Color(0xFF1F222A),
            shellBottom = Color(0xFF101218),
            recess = Color(0xFF07080B),
            rim = if (isFocused) InfinityColors.BrushedSilverLight.copy(alpha = 0.62f) else InfinityColors.BrushedSilverMid.copy(alpha = 0.34f),
            strokePx = (unit * 0.022f).coerceIn(1.3f, 2.3f),
            isFocused = isFocused
        )

        // Subtle single-tone ambient wash anchored behind every pictured artwork
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.primary.copy(alpha = if (isFocused) 0.16f else 0.06f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = unit * 0.74f
            ),
            radius = unit * 0.74f,
            center = Offset(cx, cy)
        )

        when (category) {
            SettingsCategory.LIBRARY -> drawLibraryStorageArt(cx, cy, unit, palette)
            SettingsCategory.DISPLAY -> drawDualScreenClamshellArt(cx, cy, unit, palette)
            SettingsCategory.ACCOUNTS -> drawCloudTrophyShieldArt(cx, cy, unit, palette)
            SettingsCategory.EMULATORS -> drawChipAndroidGearArt(cx, cy, unit, palette)
            SettingsCategory.CONTROLS -> drawGamepadSwatchesArt(cx, cy, unit, palette)
        }
    }
}

/**
 * Library & Storage: Charcoal & silver game cartridge + SD storage card + folder stack.
 */
private fun DrawScope.drawLibraryStorageArt(
    cx: Float,
    cy: Float,
    u: Float,
    p: CategoryArtPalette
) {
    // 1. Back-left: Layered Folder Stack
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
            colors = listOf(p.shellTop.copy(alpha = 0.85f), p.shellBottom.copy(alpha = 0.92f)),
            startY = folderTop - u * 0.08f,
            endY = folderTop + folderH
        )
    )
    drawPath(
        path = backTabPath,
        color = p.rim.copy(alpha = 0.40f),
        style = Stroke(width = p.strokePx * 0.85f, join = StrokeJoin.Round)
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
            colors = listOf(Color(0xFF2D313C), p.shellBottom),
            startY = folderTop,
            endY = folderTop + folderH
        )
    )
    drawPath(
        path = frontFolderPath,
        brush = Brush.linearGradient(
            colors = listOf(p.silverLight, p.silverMid, p.rim.copy(alpha = 0.4f)),
            start = Offset(folderLeft, folderTop),
            end = Offset(folderLeft + folderW, folderTop + folderH)
        ),
        style = Stroke(width = p.strokePx, join = StrokeJoin.Round)
    )
    drawLine(
        color = p.silverLight.copy(alpha = 0.48f),
        start = Offset(folderLeft + folderW * 0.14f, folderTop + folderH * 0.34f),
        end = Offset(folderLeft + folderW * 0.78f, folderTop + folderH * 0.34f),
        strokeWidth = p.strokePx * 0.9f,
        cap = StrokeCap.Round
    )

    // 2. Center Hero: Stylized Retro Game Cartridge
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
        color = Color.Black.copy(alpha = 0.52f),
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
            color = p.silverMid.copy(alpha = 0.52f),
            start = Offset(cartLeft + u * 0.08f, gy),
            end = Offset(cartLeft + cartW - notch - u * 0.04f, gy),
            strokeWidth = p.strokePx * 0.8f,
            cap = StrokeCap.Round
        )
    }
    // Recessed duotone cartridge label with single unified accent highlight
    val lblX = cartLeft + u * 0.08f
    val lblY = cartTop + u * 0.22f
    val lblW = cartW - u * 0.16f
    val lblH = cartH * 0.46f
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                p.primary.copy(alpha = if (p.isFocused) 0.86f else 0.62f),
                lerp(p.shellTop, p.primary, 0.28f),
                p.recess
            ),
            start = Offset(lblX, lblY),
            end = Offset(lblX + lblW, lblY + lblH)
        ),
        topLeft = Offset(lblX, lblY),
        size = Size(lblW, lblH),
        cornerRadius = CornerRadius(u * 0.045f)
    )
    drawRoundRect(
        color = p.recess.copy(alpha = 0.45f),
        topLeft = Offset(lblX + lblW * 0.08f, lblY + lblH * 0.56f),
        size = Size(lblW * 0.84f, lblH * 0.32f),
        cornerRadius = CornerRadius(u * 0.02f)
    )
    drawCircle(
        color = p.silverLight.copy(alpha = 0.90f),
        radius = lblH * 0.16f,
        center = Offset(lblX + lblW * 0.28f, lblY + lblH * 0.34f)
    )
    drawLine(
        color = p.silverLight.copy(alpha = 0.78f),
        start = Offset(lblX + lblW * 0.50f, lblY + lblH * 0.28f),
        end = Offset(lblX + lblW * 0.86f, lblY + lblH * 0.28f),
        strokeWidth = p.strokePx * 1.1f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = p.silverMid.copy(alpha = 0.65f),
        start = Offset(lblX + lblW * 0.50f, lblY + lblH * 0.44f),
        end = Offset(lblX + lblW * 0.76f, lblY + lblH * 0.44f),
        strokeWidth = p.strokePx * 0.9f,
        cap = StrokeCap.Round
    )
    // Brushed silver connector pin strip
    val pinStripY = cartTop + cartH - u * 0.11f
    val pinCount = 6
    val pinSpan = cartW - u * 0.20f
    val pinStep = pinSpan / pinCount
    for (i in 0 until pinCount) {
        val px = cartLeft + u * 0.11f + i * pinStep
        drawRoundRect(
            color = p.silverLight.copy(alpha = if (p.isFocused) 0.84f else 0.56f),
            topLeft = Offset(px, pinStripY),
            size = Size(pinStep * 0.58f, u * 0.08f),
            cornerRadius = CornerRadius(u * 0.015f)
        )
    }
    drawPath(
        path = cartPath,
        brush = Brush.linearGradient(
            colors = listOf(p.highlight, p.silverMid, p.rim),
            start = Offset(cartLeft, cartTop),
            end = Offset(cartLeft + cartW, cartTop + cartH)
        ),
        style = Stroke(width = p.strokePx * 1.05f, join = StrokeJoin.Round)
    )

    // 3. Front-right overlap: Stylized SD Storage Card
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
        color = Color.Black.copy(alpha = 0.55f),
        topLeft = Offset(sdLeft - u * 0.03f, sdTop + u * 0.03f),
        size = Size(sdW + u * 0.02f, sdH),
        cornerRadius = CornerRadius(u * 0.05f)
    )
    drawPath(
        path = sdPath,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF23262F), Color(0xFF0C0E13)),
            startY = sdTop,
            endY = sdTop + sdH
        )
    )
    for (i in 0..3) {
        val cxPin = sdLeft + u * 0.065f + i * (sdW * 0.155f)
        drawRoundRect(
            color = p.silverLight.copy(alpha = 0.85f),
            topLeft = Offset(cxPin, sdTop + u * 0.05f),
            size = Size(sdW * 0.095f, sdH * 0.18f),
            cornerRadius = CornerRadius(u * 0.015f)
        )
    }
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(p.primary.copy(alpha = 0.85f), p.silverMid)
        ),
        topLeft = Offset(sdLeft + u * 0.06f, sdTop + sdH * 0.48f),
        size = Size(sdW - u * 0.12f, sdH * 0.36f),
        cornerRadius = CornerRadius(u * 0.03f)
    )
    drawLine(
        color = p.recess.copy(alpha = 0.78f),
        start = Offset(sdLeft + u * 0.11f, sdTop + sdH * 0.61f),
        end = Offset(sdLeft + sdW - u * 0.11f, sdTop + sdH * 0.61f),
        strokeWidth = p.strokePx * 1.1f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = p.recess.copy(alpha = 0.56f),
        start = Offset(sdLeft + u * 0.11f, sdTop + sdH * 0.73f),
        end = Offset(sdLeft + sdW - u * 0.19f, sdTop + sdH * 0.73f),
        strokeWidth = p.strokePx * 0.9f,
        cap = StrokeCap.Round
    )
    drawPath(
        path = sdPath,
        brush = Brush.linearGradient(
            colors = listOf(p.highlight, p.silverLight, p.primary.copy(alpha = 0.75f)),
            start = Offset(sdLeft, sdTop),
            end = Offset(sdLeft + sdW, sdTop + sdH)
        ),
        style = Stroke(width = p.strokePx * 1.05f, join = StrokeJoin.Round)
    )
}

/**
 * Display & Dual-Screen: Charcoal & silver dual-screen clamshell with unified accent displays.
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
            colors = listOf(p.highlight, p.silverMid, p.rim),
            start = topLeft,
            end = Offset(topLeft.x + topShellW, topLeft.y + topShellH)
        ),
        topLeft = topLeft,
        size = Size(topShellW, topShellH),
        cornerRadius = CornerRadius(u * 0.09f),
        style = Stroke(width = p.strokePx * 1.05f)
    )

    // Top 16:9 Screen
    val topScrPadX = u * 0.08f
    val topScrPadY = u * 0.055f
    val topScrPos = Offset(topLeft.x + topScrPadX, topLeft.y + topScrPadY)
    val topScrSize = Size(topShellW - topScrPadX * 2f, topShellH - topScrPadY * 2f)
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                p.recess,
                lerp(p.recess, p.primary, if (p.isFocused) 0.36f else 0.18f),
                p.recess
            ),
            start = topScrPos,
            end = Offset(topScrPos.x + topScrSize.width, topScrPos.y + topScrSize.height)
        ),
        topLeft = topScrPos,
        size = topScrSize,
        cornerRadius = CornerRadius(u * 0.045f)
    )
    drawRoundRect(
        color = p.primary.copy(alpha = if (p.isFocused) 0.72f else 0.36f),
        topLeft = topScrPos,
        size = topScrSize,
        cornerRadius = CornerRadius(u * 0.045f),
        style = Stroke(width = p.strokePx * 0.75f)
    )
    val miniCardH = topScrSize.height * 0.56f
    val miniCardW = topScrSize.width * 0.22f
    val miniY = topScrPos.y + topScrSize.height * 0.24f
    for (i in -1..1) {
        val isCenter = i == 0
        val cardScale = if (isCenter) 1.15f else 0.86f
        val cw = miniCardW * cardScale
        val ch = miniCardH * cardScale
        val mx = cx + i * (miniCardW * 1.25f) - cw * 0.5f
        val my = miniY + (miniCardH - ch) * 0.5f
        drawRoundRect(
            color = if (isCenter) p.primary.copy(alpha = 0.88f) else p.silverMid.copy(alpha = 0.34f),
            topLeft = Offset(mx, my),
            size = Size(cw, ch),
            cornerRadius = CornerRadius(u * 0.022f)
        )
    }

    // Central Cylindrical Clamshell Hinge
    val hingeW = topShellW * 0.90f
    val hingeH = u * 0.085f
    val hingePos = Offset(cx - hingeW * 0.5f, topLeft.y + topShellH - u * 0.01f)
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF3A3E4A), Color(0xFF1D2028), Color(0xFF0E1015)),
            startY = hingePos.y,
            endY = hingePos.y + hingeH
        ),
        topLeft = hingePos,
        size = Size(hingeW, hingeH),
        cornerRadius = CornerRadius(hingeH * 0.5f)
    )
    drawLine(
        color = p.silverLight.copy(alpha = 0.50f),
        start = Offset(hingePos.x + u * 0.08f, hingePos.y + hingeH * 0.30f),
        end = Offset(hingePos.x + hingeW - u * 0.08f, hingePos.y + hingeH * 0.30f),
        strokeWidth = p.strokePx * 0.65f,
        cap = StrokeCap.Round
    )
    drawCircle(
        color = p.primary,
        radius = u * 0.020f,
        center = Offset(hingePos.x + hingeW - u * 0.08f, hingePos.y + hingeH * 0.52f)
    )
    drawCircle(
        color = p.silverLight.copy(alpha = 0.65f),
        radius = u * 0.016f,
        center = Offset(hingePos.x + hingeW - u * 0.14f, hingePos.y + hingeH * 0.52f)
    )

    // Bottom Clamshell Deck
    val botShellW = u * 1.14f
    val botShellH = u * 0.42f
    val botLeft = Offset(cx - botShellW * 0.5f, hingePos.y + hingeH - u * 0.01f)
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(p.shellTop, p.shellBottom),
            startY = botLeft.y,
            endY = botLeft.y + botShellH
        ),
        topLeft = botLeft,
        size = Size(botShellW, botShellH),
        cornerRadius = CornerRadius(u * 0.10f)
    )
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(p.rim, p.silverMid, p.rim.copy(alpha = 0.5f)),
            start = botLeft,
            end = Offset(botLeft.x + botShellW, botLeft.y + botShellH)
        ),
        topLeft = botLeft,
        size = Size(botShellW, botShellH),
        cornerRadius = CornerRadius(u * 0.10f),
        style = Stroke(width = p.strokePx * 1.05f)
    )

    // Bottom 31:27 Companion Screen
    val botScrW = botShellW * 0.44f
    val botScrH = botShellH * 0.78f
    val botScrPos = Offset(cx - botScrW * 0.5f, botLeft.y + (botShellH - botScrH) * 0.5f)
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                p.recess,
                lerp(p.recess, p.primary, if (p.isFocused) 0.28f else 0.14f)
            ),
            start = botScrPos,
            end = Offset(botScrPos.x + botScrW, botScrPos.y + botScrH)
        ),
        topLeft = botScrPos,
        size = Size(botScrW, botScrH),
        cornerRadius = CornerRadius(u * 0.04f)
    )
    drawRoundRect(
        color = p.silverMid.copy(alpha = 0.55f),
        topLeft = botScrPos,
        size = Size(botScrW, botScrH),
        cornerRadius = CornerRadius(u * 0.04f),
        style = Stroke(width = p.strokePx * 0.7f)
    )
    val tileW = botScrW * 0.39f
    val tileH = botScrH * 0.34f
    val tilePadX = botScrW * 0.08f
    val tilePadY = botScrH * 0.11f
    for (r in 0..1) {
        for (c in 0..1) {
            drawRoundRect(
                color = if (r == 0 && c == 0) p.primary.copy(alpha = 0.85f) else p.silverMid.copy(alpha = 0.38f),
                topLeft = Offset(
                    botScrPos.x + tilePadX + c * (tileW + botScrW * 0.06f),
                    botScrPos.y + tilePadY + r * (tileH + botScrH * 0.09f)
                ),
                size = Size(tileW, tileH),
                cornerRadius = CornerRadius(u * 0.015f)
            )
        }
    }

    // Left controls: Silver D-pad + Analog Stick
    val leftControlX = botLeft.x + botShellW * 0.145f
    val dpadY = botLeft.y + botShellH * 0.36f
    val arm = u * 0.075f
    val thick = u * 0.032f
    drawRoundRect(
        color = p.silverLight,
        topLeft = Offset(leftControlX - arm, dpadY - thick * 0.5f),
        size = Size(arm * 2f, thick),
        cornerRadius = CornerRadius(thick * 0.35f)
    )
    drawRoundRect(
        color = p.silverLight,
        topLeft = Offset(leftControlX - thick * 0.5f, dpadY - arm),
        size = Size(thick, arm * 2f),
        cornerRadius = CornerRadius(thick * 0.35f)
    )
    drawCircle(
        color = p.recess,
        radius = u * 0.056f,
        center = Offset(leftControlX + u * 0.055f, botLeft.y + botShellH * 0.72f)
    )
    drawCircle(
        color = p.silverLight.copy(alpha = 0.78f),
        radius = u * 0.056f,
        center = Offset(leftControlX + u * 0.055f, botLeft.y + botShellH * 0.72f),
        style = Stroke(width = p.strokePx * 0.8f)
    )

    // Right controls: Brushed silver ABXY cluster + Analog Stick
    val rightControlX = botLeft.x + botShellW * 0.855f
    val abxyY = botLeft.y + botShellH * 0.36f
    val btnR = u * 0.025f
    val btnSpread = u * 0.060f
    drawCircle(p.silverMid, btnR, Offset(rightControlX, abxyY - btnSpread))
    drawCircle(p.primary, btnR, Offset(rightControlX, abxyY + btnSpread))
    drawCircle(p.silverLight, btnR, Offset(rightControlX - btnSpread, abxyY))
    drawCircle(p.silverMid, btnR, Offset(rightControlX + btnSpread, abxyY))
    drawCircle(
        color = p.recess,
        radius = u * 0.056f,
        center = Offset(rightControlX - u * 0.055f, botLeft.y + botShellH * 0.72f)
    )
    drawCircle(
        color = p.silverLight.copy(alpha = 0.78f),
        radius = u * 0.056f,
        center = Offset(rightControlX - u * 0.055f, botLeft.y + botShellH * 0.72f),
        style = Stroke(width = p.strokePx * 0.8f)
    )
}

/**
 * Accounts & Services: Charcoal cloud server + brushed silver trophy shield with accent detail.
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
            color = p.primary.copy(alpha = (0.72f - i * 0.25f) * if (p.isFocused) 1f else 0.65f),
            startAngle = 205f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = Offset(cloudCx - cloudW * 0.42f - arcR * 0.5f, cloudCy - cloudH * 0.52f - arcR * 0.5f),
            size = Size(arcR, arcR),
            style = Stroke(width = p.strokePx * 0.9f, cap = StrokeCap.Round)
        )
    }

    val cloudPath = Path().apply {
        val baseY = cloudCy + cloudH * 0.36f
        val leftX = cloudCx - cloudW * 0.44f
        val rightX = cloudCx + cloudW * 0.42f
        moveTo(leftX + u * 0.12f, baseY)
        lineTo(rightX - u * 0.10f, baseY)
        cubicTo(
            rightX + u * 0.08f, baseY,
            rightX + u * 0.08f, baseY - u * 0.24f,
            rightX - u * 0.10f, baseY - u * 0.26f
        )
        cubicTo(
            rightX - u * 0.08f, cloudCy - cloudH * 0.46f,
            cloudCx + u * 0.08f, cloudCy - cloudH * 0.54f,
            cloudCx - u * 0.04f, cloudCy - cloudH * 0.38f
        )
        cubicTo(
            cloudCx - u * 0.24f, cloudCy - cloudH * 0.52f,
            leftX + u * 0.02f, cloudCy - cloudH * 0.24f,
            leftX + u * 0.04f, baseY - u * 0.22f
        )
        cubicTo(
            leftX - u * 0.10f, baseY - u * 0.20f,
            leftX - u * 0.10f, baseY,
            leftX + u * 0.12f, baseY
        )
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
            colors = listOf(p.highlight, p.silverLight, p.silverMid),
            start = Offset(cloudCx - cloudW * 0.5f, cloudCy - cloudH * 0.5f),
            end = Offset(cloudCx + cloudW * 0.5f, cloudCy + cloudH * 0.4f)
        ),
        style = Stroke(width = p.strokePx * 1.05f, join = StrokeJoin.Round)
    )

    // Dual-rack server blades inside the cloud
    val rackW = u * 0.52f
    val rackH = u * 0.13f
    val rackX = cloudCx - rackW * 0.56f
    for (r in 0..1) {
        val ry = cloudCy - u * 0.09f + r * (rackH + u * 0.055f)
        drawRoundRect(
            color = p.recess.copy(alpha = 0.88f),
            topLeft = Offset(rackX, ry),
            size = Size(rackW, rackH),
            cornerRadius = CornerRadius(u * 0.03f)
        )
        drawRoundRect(
            color = p.rim.copy(alpha = 0.45f),
            topLeft = Offset(rackX, ry),
            size = Size(rackW, rackH),
            cornerRadius = CornerRadius(u * 0.03f),
            style = Stroke(width = p.strokePx * 0.65f)
        )
        drawCircle(
            color = if (r == 0) p.primary else p.silverLight,
            radius = u * 0.022f,
            center = Offset(rackX + u * 0.065f, ry + rackH * 0.5f)
        )
        drawCircle(
            color = p.silverMid,
            radius = u * 0.017f,
            center = Offset(rackX + u * 0.125f, ry + rackH * 0.5f)
        )
        drawLine(
            color = p.silverMid.copy(alpha = 0.55f),
            start = Offset(rackX + u * 0.20f, ry + rackH * 0.5f),
            end = Offset(rackX + rackW - u * 0.06f, ry + rackH * 0.5f),
            strokeWidth = p.strokePx * 0.85f,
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
        cubicTo(
            shCx + shW * 0.38f, shCy + shH * 0.34f,
            shCx + shW * 0.14f, shCy + shH * 0.44f,
            shCx, shCy + shH * 0.52f
        )
        cubicTo(
            shCx - shW * 0.14f, shCy + shH * 0.44f,
            shCx - shW * 0.38f, shCy + shH * 0.34f,
            shCx - shW * 0.44f, shCy + shH * 0.08f
        )
        lineTo(shCx - shW * 0.48f, topY + shH * 0.14f)
        close()
    }
    drawCircle(
        color = Color.Black.copy(alpha = 0.52f),
        radius = shW * 0.54f,
        center = Offset(shCx - u * 0.02f, shCy + u * 0.03f)
    )
    drawPath(
        path = shieldPath,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF23262F), Color(0xFF0E1015)),
            startY = shCy - shH * 0.5f,
            endY = shCy + shH * 0.52f
        )
    )
    drawPath(
        path = shieldPath,
        brush = Brush.linearGradient(
            colors = listOf(p.highlight, p.silverLight, p.primary),
            start = Offset(shCx - shW * 0.45f, shCy - shH * 0.45f),
            end = Offset(shCx + shW * 0.45f, shCy + shH * 0.50f)
        ),
        style = Stroke(width = p.strokePx * 1.15f, join = StrokeJoin.Round)
    )

    // Brushed Silver Trophy Chalice with accent sheen
    val cupTop = shCy - shH * 0.24f
    val cupW = shW * 0.42f
    val cupH = shH * 0.27f
    val chaliceBrush = Brush.verticalGradient(
        colors = listOf(Color.White.copy(alpha = 0.92f), p.silverLight, p.silverMid),
        startY = cupTop,
        endY = shCy + shH * 0.30f
    )
    drawArc(
        brush = chaliceBrush,
        startAngle = 90f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(shCx - cupW * 0.82f, cupTop + cupH * 0.10f),
        size = Size(cupW * 0.42f, cupH * 0.62f),
        style = Stroke(width = p.strokePx * 0.95f, cap = StrokeCap.Round)
    )
    drawArc(
        brush = chaliceBrush,
        startAngle = -90f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(shCx + cupW * 0.40f, cupTop + cupH * 0.10f),
        size = Size(cupW * 0.42f, cupH * 0.62f),
        style = Stroke(width = p.strokePx * 0.95f, cap = StrokeCap.Round)
    )
    val cupPath = Path().apply {
        moveTo(shCx - cupW * 0.5f, cupTop)
        lineTo(shCx + cupW * 0.5f, cupTop)
        lineTo(shCx + cupW * 0.36f, cupTop + cupH * 0.72f)
        cubicTo(
            shCx + cupW * 0.26f, cupTop + cupH,
            shCx - cupW * 0.26f, cupTop + cupH,
            shCx - cupW * 0.36f, cupTop + cupH * 0.72f
        )
        close()
    }
    drawPath(path = cupPath, brush = chaliceBrush)
    drawLine(
        brush = chaliceBrush,
        start = Offset(shCx, cupTop + cupH * 0.95f),
        end = Offset(shCx, cupTop + cupH * 1.48f),
        strokeWidth = p.strokePx * 1.6f,
        cap = StrokeCap.Round
    )
    drawRoundRect(
        brush = chaliceBrush,
        topLeft = Offset(shCx - cupW * 0.38f, cupTop + cupH * 1.42f),
        size = Size(cupW * 0.76f, u * 0.055f),
        cornerRadius = CornerRadius(u * 0.02f)
    )
    drawSparkleStar(
        center = Offset(shCx + shW * 0.44f, shCy - shH * 0.42f),
        radius = u * 0.075f,
        color = p.primary
    )
}

/**
 * Emulators & Android: Brushed charcoal processor chip with unified accent core + silver Android gear badge.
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
    val pinColor = p.silverMid
    for (i in 0 until pinCount) {
        val offset = pinStartOffset + i * pinStep
        drawLine(pinColor, Offset(chipLeft + offset, chipTop - pinLen), Offset(chipLeft + offset, chipTop), p.strokePx * 1.25f, StrokeCap.Round)
        drawLine(pinColor, Offset(chipLeft + offset, chipTop + chipSize), Offset(chipLeft + offset, chipTop + chipSize + pinLen), p.strokePx * 1.25f, StrokeCap.Round)
        drawLine(pinColor, Offset(chipLeft - pinLen, chipTop + offset), Offset(chipLeft, chipTop + offset), p.strokePx * 1.25f, StrokeCap.Round)
        drawLine(pinColor, Offset(chipLeft + chipSize, chipTop + offset), Offset(chipLeft + chipSize + pinLen, chipTop + offset), p.strokePx * 1.25f, StrokeCap.Round)
    }

    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(p.shellTop, p.shellBottom),
            startY = chipTop,
            endY = chipTop + chipSize
        ),
        topLeft = Offset(chipLeft, chipTop),
        size = Size(chipSize, chipSize),
        cornerRadius = CornerRadius(u * 0.075f)
    )
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(p.highlight, p.silverMid, p.rim),
            start = Offset(chipLeft, chipTop),
            end = Offset(chipLeft + chipSize, chipTop + chipSize)
        ),
        topLeft = Offset(chipLeft, chipTop),
        size = Size(chipSize, chipSize),
        cornerRadius = CornerRadius(u * 0.075f),
        style = Stroke(width = p.strokePx * 1.1f)
    )

    // Single unified accent focal highlight: silicon core die
    val dieSize = chipSize * 0.52f
    val diePos = Offset(chipCx - dieSize * 0.5f, chipCy - dieSize * 0.5f)
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                p.primary.copy(alpha = if (p.isFocused) 0.90f else 0.68f),
                lerp(p.primary, p.recess, 0.42f)
            ),
            start = diePos,
            end = Offset(diePos.x + dieSize, diePos.y + dieSize)
        ),
        topLeft = diePos,
        size = Size(dieSize, dieSize),
        cornerRadius = CornerRadius(u * 0.045f)
    )
    drawLine(
        color = Color.White.copy(alpha = 0.65f),
        start = Offset(diePos.x + dieSize * 0.22f, diePos.y + dieSize * 0.76f),
        end = Offset(diePos.x + dieSize * 0.76f, diePos.y + dieSize * 0.22f),
        strokeWidth = p.strokePx * 1.1f,
        cap = StrokeCap.Round
    )
    drawCircle(
        color = p.silverLight.copy(alpha = 0.85f),
        radius = u * 0.032f,
        center = Offset(chipLeft + chipSize * 0.16f, chipTop + chipSize * 0.16f)
    )

    // Front-right Hero Overlap: Silver Gear + Android Robot Head
    val gearCx = cx + u * 0.30f
    val gearCy = cy + u * 0.13f
    val gearOuterR = u * 0.31f
    val gearInnerR = u * 0.23f

    drawCircle(
        color = Color.Black.copy(alpha = 0.54f),
        radius = gearOuterR * 1.05f,
        center = Offset(gearCx - u * 0.02f, gearCy + u * 0.03f)
    )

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
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF343844), Color(0xFF181A22)),
            startY = gearCy - gearOuterR,
            endY = gearCy + gearOuterR
        )
    )
    drawPath(
        path = gearPath,
        brush = Brush.linearGradient(
            colors = listOf(p.highlight, p.silverLight, p.silverMid),
            start = Offset(gearCx - gearOuterR, gearCy - gearOuterR),
            end = Offset(gearCx + gearOuterR, gearCy + gearOuterR)
        ),
        style = Stroke(width = p.strokePx, join = StrokeJoin.Round)
    )
    drawCircle(
        color = p.recess,
        radius = gearInnerR * 0.84f,
        center = Offset(gearCx, gearCy)
    )

    // Brushed Silver Android Robot Head
    val headR = gearInnerR * 0.56f
    val headBaseY = gearCy + headR * 0.36f
    drawLine(
        color = p.silverLight,
        start = Offset(gearCx - headR * 0.42f, headBaseY - headR * 0.72f),
        end = Offset(gearCx - headR * 0.72f, headBaseY - headR * 1.18f),
        strokeWidth = p.strokePx * 1.05f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = p.silverLight,
        start = Offset(gearCx + headR * 0.42f, headBaseY - headR * 0.72f),
        end = Offset(gearCx + headR * 0.72f, headBaseY - headR * 1.18f),
        strokeWidth = p.strokePx * 1.05f,
        cap = StrokeCap.Round
    )
    val domePath = Path().apply {
        arcTo(
            rect = Rect(
                left = gearCx - headR,
                top = headBaseY - headR,
                right = gearCx + headR,
                bottom = headBaseY + headR
            ),
            startAngleDegrees = 180f,
            sweepAngleDegrees = 180f,
            forceMoveTo = false
        )
        close()
    }
    drawPath(
        path = domePath,
        brush = Brush.verticalGradient(
            colors = listOf(Color.White.copy(alpha = 0.90f), p.silverMid),
            startY = headBaseY - headR,
            endY = headBaseY
        )
    )
    drawCircle(p.recess, headR * 0.14f, Offset(gearCx - headR * 0.38f, headBaseY - headR * 0.36f))
    drawCircle(p.recess, headR * 0.14f, Offset(gearCx + headR * 0.38f, headBaseY - headR * 0.36f))
}

/**
 * Controls & Appearance: Charcoal gamepad + graphite/silver swatch deck with one unified accent swatch.
 */
private fun DrawScope.drawGamepadSwatchesArt(
    cx: Float,
    cy: Float,
    u: Float,
    p: CategoryArtPalette
) {
    // 1. Back-right Fanned Graphite & Silver Swatches Deck + Unified Accent Hero Swatch
    val pivot = Offset(cx + u * 0.34f, cy + u * 0.30f)
    val swatchW = u * 0.24f
    val swatchH = u * 0.56f
    val swatches = listOf(
        -38f to Color(0xFF2B2F3A),
        -16f to Color(0xFF4C5262),
        6f to Color(0xFF9EA5B5),
        28f to p.primary
    )
    swatches.forEach { (angleDeg, swatchColor) ->
        rotate(degrees = angleDeg, pivot = pivot) {
            val topLeft = Offset(pivot.x - swatchW * 0.5f, pivot.y - swatchH)
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.38f),
                topLeft = Offset(topLeft.x + u * 0.015f, topLeft.y + u * 0.02f),
                size = Size(swatchW, swatchH),
                cornerRadius = CornerRadius(u * 0.055f)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        lerp(swatchColor, Color.White, 0.16f),
                        swatchColor,
                        lerp(swatchColor, Color(0xFF0A0B0F), 0.40f)
                    ),
                    startY = topLeft.y,
                    endY = topLeft.y + swatchH
                ),
                topLeft = topLeft,
                size = Size(swatchW, swatchH),
                cornerRadius = CornerRadius(u * 0.055f)
            )
            drawRoundRect(
                color = p.silverLight.copy(alpha = 0.45f),
                topLeft = topLeft,
                size = Size(swatchW, swatchH),
                cornerRadius = CornerRadius(u * 0.055f),
                style = Stroke(width = p.strokePx * 0.72f)
            )
            drawLine(
                color = Color.White.copy(alpha = 0.58f),
                start = Offset(topLeft.x + swatchW * 0.26f, topLeft.y + u * 0.075f),
                end = Offset(topLeft.x + swatchW * 0.74f, topLeft.y + u * 0.075f),
                strokeWidth = p.strokePx * 0.85f,
                cap = StrokeCap.Round
            )
        }
    }
    drawCircle(p.recess, u * 0.045f, pivot)
    drawCircle(p.silverLight.copy(alpha = 0.82f), u * 0.045f, pivot, style = Stroke(width = p.strokePx * 0.8f))

    // 2. Center-left Hero: Charcoal Ergonomic Gamepad Controller
    val padCx = cx - u * 0.16f
    val padCy = cy + u * 0.04f
    val padW = u * 0.92f
    val padH = u * 0.58f

    drawRoundRect(
        color = Color(0xFF343844),
        topLeft = Offset(padCx - padW * 0.38f, padCy - padH * 0.56f),
        size = Size(padW * 0.24f, padH * 0.16f),
        cornerRadius = CornerRadius(u * 0.04f)
    )
    drawRoundRect(
        color = Color(0xFF343844),
        topLeft = Offset(padCx + padW * 0.14f, padCy - padH * 0.56f),
        size = Size(padW * 0.24f, padH * 0.16f),
        cornerRadius = CornerRadius(u * 0.04f)
    )

    val padPath = Path().apply {
        val topY = padCy - padH * 0.44f
        val midBotY = padCy + padH * 0.20f
        val gripBotY = padCy + padH * 0.54f
        moveTo(padCx - padW * 0.30f, topY)
        lineTo(padCx + padW * 0.30f, topY)
        cubicTo(
            padCx + padW * 0.46f, topY,
            padCx + padW * 0.52f, padCy - padH * 0.10f,
            padCx + padW * 0.46f, gripBotY - u * 0.04f
        )
        cubicTo(
            padCx + padW * 0.42f, gripBotY + u * 0.08f,
            padCx + padW * 0.26f, gripBotY + u * 0.04f,
            padCx + padW * 0.19f, midBotY
        )
        lineTo(padCx - padW * 0.19f, midBotY)
        cubicTo(
            padCx - padW * 0.26f, gripBotY + u * 0.04f,
            padCx - padW * 0.42f, gripBotY + u * 0.08f,
            padCx - padW * 0.46f, gripBotY - u * 0.04f
        )
        cubicTo(
            padCx - padW * 0.52f, padCy - padH * 0.10f,
            padCx - padW * 0.46f, topY,
            padCx - padW * 0.30f, topY
        )
        close()
    }
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.52f),
        topLeft = Offset(padCx - padW * 0.46f, padCy - padH * 0.40f),
        size = Size(padW * 0.92f, padH * 0.78f),
        cornerRadius = CornerRadius(u * 0.18f)
    )
    drawPath(
        path = padPath,
        brush = Brush.verticalGradient(
            colors = listOf(p.shellTop, p.shellBottom),
            startY = padCy - padH * 0.45f,
            endY = padCy + padH * 0.58f
        )
    )
    drawPath(
        path = padPath,
        brush = Brush.linearGradient(
            colors = listOf(p.highlight, p.silverLight, p.silverMid),
            start = Offset(padCx - padW * 0.48f, padCy - padH * 0.44f),
            end = Offset(padCx + padW * 0.48f, padCy + padH * 0.54f)
        ),
        style = Stroke(width = p.strokePx * 1.1f, join = StrokeJoin.Round)
    )

    val dpadX = padCx - padW * 0.27f
    val dpadY = padCy - padH * 0.07f
    val arm = u * 0.082f
    val bar = u * 0.036f
    drawRoundRect(
        color = p.silverLight,
        topLeft = Offset(dpadX - arm, dpadY - bar * 0.5f),
        size = Size(arm * 2f, bar),
        cornerRadius = CornerRadius(bar * 0.35f)
    )
    drawRoundRect(
        color = p.silverLight,
        topLeft = Offset(dpadX - bar * 0.5f, dpadY - arm),
        size = Size(bar, arm * 2f),
        cornerRadius = CornerRadius(bar * 0.35f)
    )

    val stickY = padCy + padH * 0.08f
    val stickR = u * 0.058f
    val leftStick = Offset(padCx - padW * 0.12f, stickY)
    val rightStick = Offset(padCx + padW * 0.12f, stickY)
    listOf(leftStick, rightStick).forEach { center ->
        drawCircle(p.recess, stickR, center)
        drawCircle(p.silverLight.copy(alpha = 0.80f), stickR, center, style = Stroke(width = p.strokePx * 0.85f))
        drawCircle(p.silverMid.copy(alpha = 0.45f), stickR * 0.42f, center)
    }

    // Center unified accent guide pill
    drawRoundRect(
        color = p.primary,
        topLeft = Offset(padCx - u * 0.045f, padCy - padH * 0.24f),
        size = Size(u * 0.09f, u * 0.032f),
        cornerRadius = CornerRadius(u * 0.02f)
    )

    // Brushed silver ABXY buttons + accent primary confirm dot
    val abxyX = padCx + padW * 0.27f
    val abxyY = padCy - padH * 0.08f
    val btnR = u * 0.030f
    val spread = u * 0.072f
    drawCircle(p.silverMid, btnR, Offset(abxyX, abxyY - spread))
    drawCircle(p.primary, btnR, Offset(abxyX, abxyY + spread))
    drawCircle(p.silverLight, btnR, Offset(abxyX - spread, abxyY))
    drawCircle(p.silverMid, btnR, Offset(abxyX + spread, abxyY))
}

private fun DrawScope.drawSparkleStar(
    center: Offset,
    radius: Float,
    color: Color
) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x, center.y, center.x + radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + radius)
        quadraticTo(center.x, center.y, center.x - radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - radius)
        close()
    }
    drawPath(path = path, color = color)
}
