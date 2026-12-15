package com.infinityfe.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Clean 2D flat-vector hardware artwork for:
 * - **AYN Thor** (Dual-Screen clamshell: 6.0" 16:9 top AMOLED + hinge + lower deck with
 *   centered 3.92" bottom AMOLED flanked by left Hall stick above D-pad & right colored ABXY above Hall stick)
 * - **AYN Odin 3** (Single-Screen ergonomic landscape handheld: 6.0" 16:9 centered AMOLED
 *   flanked by offset left Hall stick above D-pad & right colored ABXY above Hall stick)
 *
 * When [isActiveOrFocused] is true (selected), renders in **Rainbow retro gray** with crisp
 * highlights and SNES-colored ABXY buttons (X=Blue, A=Red, B=Yellow, Y=Green).
 * When false (unselected), renders in **dimmed monochrome** so selection is unmistakable.
 */
@Composable
fun AynHandheldModeIllustration(
    isDualThor: Boolean,
    isActiveOrFocused: Boolean,
    accentColor: Color = Color(0xFF38BDF8),
    showDockPreview: Boolean = true,
    autoHideDockPreview: Boolean = false,
    showAndroidMascot: Boolean = false,
    hoverAnimProgress: Float = 0f,
    modifier: Modifier = Modifier
) {
    val colorBlend by animateFloatAsState(
        targetValue = if (isActiveOrFocused) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "aynDeviceColorBlend"
    )

    Canvas(modifier = modifier) {
        val unit = minOf(size.width, size.height)
        if (unit <= 1f) return@Canvas
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val palette = aynRainbowPalette(colorBlend = colorBlend, accentColor = accentColor)

        if (isDualThor) {
            drawAynThor2D(
                cx = cx,
                cy = cy,
                u = unit,
                palette = palette,
                colorBlend = colorBlend,
                showDockPreview = showDockPreview,
                autoHideDockPreview = autoHideDockPreview,
                showAndroidMascot = showAndroidMascot,
                hoverAnimProgress = hoverAnimProgress
            )
        } else {
            drawAynOdin32D(
                cx = cx,
                cy = cy,
                u = unit,
                palette = palette,
                colorBlend = colorBlend,
                showAndroidMascot = showAndroidMascot,
                hoverAnimProgress = hoverAnimProgress
            )
        }
    }
}

internal data class AynDevicePalette(
    val shellTop: Color,
    val shellBottom: Color,
    val shellBorder: Color,
    val shellHighlight: Color,
    val hingeFill: Color,
    val hingeRidge: Color,
    val shoulderFill: Color,
    val bezelFill: Color,
    val bezelBorder: Color,
    val screenTop: Color,
    val screenBottom: Color,
    val dpadFill: Color,
    val dpadRim: Color,
    val stickOuter: Color,
    val stickCap: Color,
    val stickRim: Color,
    val btnXBlue: Color,
    val btnARed: Color,
    val btnBYellow: Color,
    val btnYGreen: Color,
    val miniBtnFill: Color,
    val speakerDot: Color,
    val screenAccent: Color,
    val androidGreen: Color,
    val androidGlow: Color,
    val alphaScale: Float
)

internal fun aynRainbowPalette(colorBlend: Float, accentColor: Color): AynDevicePalette {
    val t = colorBlend.coerceIn(0f, 1f)
    return AynDevicePalette(
        // Rainbow retro gray shell when selected vs dimmed dark monochrome when unselected
        shellTop = lerp(Color(0xFF2B303B), Color(0xFFE2DFD7), t),
        shellBottom = lerp(Color(0xFF1F232C), Color(0xFFC5C0B6), t),
        shellBorder = lerp(Color(0xFF565E6E), Color(0xFF8B867C), t),
        shellHighlight = lerp(Color(0xFF6B7384).copy(alpha = 0.25f), Color.White.copy(alpha = 0.72f), t),
        hingeFill = lerp(Color(0xFF1B1F28), Color(0xFFB4AFA5), t),
        hingeRidge = lerp(Color(0xFF474E5D), Color(0xFF7B766D), t),
        shoulderFill = lerp(Color(0xFF232731), Color(0xFFAFA99E), t),
        bezelFill = lerp(Color(0xFF12161F), Color(0xFF0A0D13), t),
        bezelBorder = lerp(Color(0xFF3E4554), Color(0xFF2B313F), t),
        screenTop = lerp(Color(0xFF171C26), Color(0xFF132238), t),
        screenBottom = lerp(Color(0xFF11151E), Color(0xFF0A1220), t),
        dpadFill = lerp(Color(0xFF3F4654), Color(0xFF737882), t),
        dpadRim = lerp(Color(0xFF272C36), Color(0xFF4B505A), t),
        stickOuter = lerp(Color(0xFF353B47), Color(0xFF6A6F79), t),
        stickCap = lerp(Color(0xFF484F5E), Color(0xFF9398A2), t),
        stickRim = lerp(Color(0xFF242933), Color(0xFF494E58), t),
        // SNES Rainbow ABXY buttons when colored, muted monochrome gray when unselected
        btnXBlue = lerp(Color(0xFF4C5362), Color(0xFF3B82F6), t),
        btnARed = lerp(Color(0xFF4C5362), Color(0xFFEF4444), t),
        btnBYellow = lerp(Color(0xFF4C5362), Color(0xFFFACC15), t),
        btnYGreen = lerp(Color(0xFF4C5362), Color(0xFF22C55E), t),
        miniBtnFill = lerp(Color(0xFF434A58), Color(0xFF8C8983), t),
        speakerDot = lerp(Color(0xFF363C49), Color(0xFF7E7970), t),
        screenAccent = lerp(Color(0xFF64748B), accentColor, t),
        androidGreen = lerp(Color(0xFF5D6A66), Color(0xFF3DDC84), t),
        androidGlow = lerp(Color(0xFF334155), Color(0xFF3DDC84), t),
        alphaScale = 0.62f + 0.38f * t
    )
}

/**
 * Clean 2D flat-vector **AYN Thor** dual-screen clamshell illustration.
 * Reused in Setup Wizard Step 2, Display Settings, and the Dual-Screen Android Games folder.
 */
internal fun DrawScope.drawAynThor2D(
    cx: Float,
    cy: Float,
    u: Float,
    palette: AynDevicePalette,
    colorBlend: Float,
    showDockPreview: Boolean = false,
    autoHideDockPreview: Boolean = false,
    showAndroidMascot: Boolean = false,
    hoverAnimProgress: Float = 0f
) {
    val a = palette.alphaScale
    val bodyW = (u * 0.88f).coerceAtMost(size.width * 0.90f)
    val lidH = bodyW * 0.51f
    val hingeH = bodyW * 0.068f
    val deckH = bodyW * 0.50f
    val totalH = lidH + hingeH + deckH
    val fitScale = if (totalH > size.height * 0.90f) (size.height * 0.90f) / totalH else 1f
    val w = bodyW * fitScale
    val topH = lidH * fitScale
    val hH = hingeH * fitScale
    val botH = deckH * fitScale
    val leftX = cx - w * 0.5f
    val topY = cy - (topH + hH + botH) * 0.5f
    val cornerR = w * 0.072f
    val strokeW = (w * 0.011f).coerceAtLeast(1.1f)

    // Soft grounding halo behind selected device
    if (colorBlend > 0.08f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    (if (showAndroidMascot) palette.androidGlow else palette.screenAccent)
                        .copy(alpha = (0.16f + 0.14f * hoverAnimProgress) * colorBlend),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = w * 0.68f
            ),
            radius = w * 0.68f,
            center = Offset(cx, cy)
        )
    }

    // 1. UPPER CLAMSHELL LID (6.0" 16:9 AMOLED)
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(palette.shellTop.copy(alpha = a), palette.shellBottom.copy(alpha = a)),
            startY = topY,
            endY = topY + topH
        ),
        topLeft = Offset(leftX, topY),
        size = Size(w, topH),
        cornerRadius = CornerRadius(cornerR, cornerR)
    )
    // Crisp top-edge highlight on upper lid
    drawLine(
        color = palette.shellHighlight.copy(alpha = palette.shellHighlight.alpha * a),
        start = Offset(leftX + cornerR, topY + strokeW * 1.1f),
        end = Offset(leftX + w - cornerR, topY + strokeW * 1.1f),
        strokeWidth = strokeW * 1.1f,
        cap = StrokeCap.Round
    )
    drawRoundRect(
        color = palette.shellBorder.copy(alpha = a),
        topLeft = Offset(leftX, topY),
        size = Size(w, topH),
        cornerRadius = CornerRadius(cornerR, cornerR),
        style = Stroke(width = strokeW)
    )

    // Glossy black glass bezel + 6.0" top AMOLED screen
    val bezelPadX = w * 0.052f
    val bezelPadY = topH * 0.085f
    val bezelRect = Rect(
        left = leftX + bezelPadX,
        top = topY + bezelPadY,
        right = leftX + w - bezelPadX,
        bottom = topY + topH - bezelPadY
    )
    val bezelCorner = CornerRadius(w * 0.036f, w * 0.036f)
    drawRoundRect(
        color = palette.bezelFill.copy(alpha = a),
        topLeft = bezelRect.topLeft,
        size = bezelRect.size,
        cornerRadius = bezelCorner
    )
    val scrPadX = bezelRect.width * 0.042f
    val scrPadY = bezelRect.height * 0.065f
    val topScreen = Rect(
        left = bezelRect.left + scrPadX,
        top = bezelRect.top + scrPadY,
        right = bezelRect.right - scrPadX,
        bottom = bezelRect.bottom - scrPadY
    )
    val screenCorner = CornerRadius(w * 0.022f, w * 0.022f)
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(palette.screenTop.copy(alpha = a), palette.screenBottom.copy(alpha = a)),
            startY = topScreen.top,
            endY = topScreen.bottom
        ),
        topLeft = topScreen.topLeft,
        size = topScreen.size,
        cornerRadius = screenCorner
    )

    if (showAndroidMascot) {
        drawGlowingAndroidMascotInScreen(
            screen = topScreen,
            palette = palette,
            colorBlend = colorBlend,
            hoverAnimProgress = hoverAnimProgress,
            alpha = a
        )
    } else if (colorBlend > 0.15f) {
        drawThorTopShowcaseWireframe(
            screen = topScreen,
            accent = palette.screenAccent,
            alpha = colorBlend * a
        )
    }

    // Subtle glass sheen diagonal across top bezel
    drawScreenGlassSheen(topScreen, alpha = (0.06f + 0.06f * colorBlend) * a)

    // 2. CLAMSHELL HINGE BARREL + SHOULDER ACCENTS
    val hingeY = topY + topH - strokeW * 0.3f
    val hingeInset = w * 0.06f
    drawRoundRect(
        color = palette.hingeFill.copy(alpha = a),
        topLeft = Offset(leftX + hingeInset, hingeY),
        size = Size(w - hingeInset * 2f, hH + strokeW * 0.6f),
        cornerRadius = CornerRadius(hH * 0.45f, hH * 0.45f)
    )
    drawRoundRect(
        color = palette.hingeRidge.copy(alpha = a),
        topLeft = Offset(leftX + hingeInset, hingeY),
        size = Size(w - hingeInset * 2f, hH + strokeW * 0.6f),
        cornerRadius = CornerRadius(hH * 0.45f, hH * 0.45f),
        style = Stroke(width = strokeW * 0.85f)
    )
    // Twin hinge knuckle seam lines (signature AYN Thor barrel hinge)
    val knuckleLeftX = leftX + w * 0.24f
    val knuckleRightX = leftX + w * 0.76f
    drawLine(
        color = palette.hingeRidge.copy(alpha = 0.85f * a),
        start = Offset(knuckleLeftX, hingeY + strokeW * 0.5f),
        end = Offset(knuckleLeftX, hingeY + hH),
        strokeWidth = strokeW * 0.9f
    )
    drawLine(
        color = palette.hingeRidge.copy(alpha = 0.85f * a),
        start = Offset(knuckleRightX, hingeY + strokeW * 0.5f),
        end = Offset(knuckleRightX, hingeY + hH),
        strokeWidth = strokeW * 0.9f
    )
    // Status LED dot on right hinge shoulder
    drawCircle(
        color = lerp(Color(0xFF475569), Color(0xFF34D399), colorBlend).copy(alpha = a),
        radius = (hH * 0.20f).coerceAtLeast(1.1f),
        center = Offset(leftX + w * 0.83f, hingeY + hH * 0.52f)
    )

    // 3. LOWER CONTROL DECK (centered 3.92" bottom AMOLED + controls flanking left & right)
    val deckY = topY + topH + hH
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(palette.shellTop.copy(alpha = a), palette.shellBottom.copy(alpha = a)),
            startY = deckY,
            endY = deckY + botH
        ),
        topLeft = Offset(leftX, deckY),
        size = Size(w, botH),
        cornerRadius = CornerRadius(cornerR, cornerR)
    )
    drawLine(
        color = palette.shellHighlight.copy(alpha = palette.shellHighlight.alpha * 0.85f * a),
        start = Offset(leftX + cornerR, deckY + strokeW * 1.1f),
        end = Offset(leftX + w - cornerR, deckY + strokeW * 1.1f),
        strokeWidth = strokeW,
        cap = StrokeCap.Round
    )
    drawRoundRect(
        color = palette.shellBorder.copy(alpha = a),
        topLeft = Offset(leftX, deckY),
        size = Size(w, botH),
        cornerRadius = CornerRadius(cornerR, cornerR),
        style = Stroke(width = strokeW)
    )

    // Centered 3.92" bottom glass bezel + screen
    val btmBezelW = w * 0.42f
    val btmBezelH = botH * 0.78f
    val btmBezel = Rect(
        left = cx - btmBezelW * 0.5f,
        top = deckY + (botH - btmBezelH) * 0.5f,
        right = cx + btmBezelW * 0.5f,
        bottom = deckY + (botH + btmBezelH) * 0.5f
    )
    drawRoundRect(
        color = palette.bezelFill.copy(alpha = a),
        topLeft = btmBezel.topLeft,
        size = btmBezel.size,
        cornerRadius = CornerRadius(w * 0.028f, w * 0.028f)
    )
    val btmScrPad = btmBezel.width * 0.065f
    val btmScreen = Rect(
        left = btmBezel.left + btmScrPad,
        top = btmBezel.top + btmScrPad,
        right = btmBezel.right - btmScrPad,
        bottom = btmBezel.bottom - btmScrPad
    )
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(palette.screenTop.copy(alpha = a), palette.screenBottom.copy(alpha = a)),
            startY = btmScreen.top,
            endY = btmScreen.bottom
        ),
        topLeft = btmScreen.topLeft,
        size = btmScreen.size,
        cornerRadius = CornerRadius(w * 0.018f, w * 0.018f)
    )

    if (showAndroidMascot) {
        // Subtle green companion app tiles on bottom Thor screen
        val tileGlow = palette.androidGreen.copy(alpha = (0.28f + 0.34f * colorBlend) * a)
        val cols = 3
        val pad = btmScreen.width * 0.14f
        val gap = btmScreen.width * 0.08f
        val tileS = (btmScreen.width - pad * 2f - gap * (cols - 1)) / cols
        val rowY = btmScreen.center.y - tileS * 0.5f
        for (i in 0 until cols) {
            val tx = btmScreen.left + pad + i * (tileS + gap)
            drawRoundRect(
                color = if (i == 1) tileGlow else palette.androidGreen.copy(alpha = 0.16f * a),
                topLeft = Offset(tx, rowY),
                size = Size(tileS, tileS),
                cornerRadius = CornerRadius(tileS * 0.28f, tileS * 0.28f)
            )
        }
    } else if (colorBlend > 0.15f) {
        drawThorBottomCompanionWireframe(
            screen = btmScreen,
            accent = palette.screenAccent,
            alpha = colorBlend * a,
            showDockPreview = showDockPreview,
            autoHideDockPreview = autoHideDockPreview
        )
    }
    drawScreenGlassSheen(btmScreen, alpha = (0.05f + 0.05f * colorBlend) * a)

    // Left deck controls: Hall thumbstick ABOVE D-pad + mini select/menu pills
    val leftWingCenterX = leftX + (btmBezel.left - leftX) * 0.50f
    val rightWingCenterX = btmBezel.right + ((leftX + w) - btmBezel.right) * 0.50f
    val stickR = w * 0.056f
    drawHallThumbstick(
        center = Offset(leftWingCenterX, deckY + botH * 0.31f),
        radius = stickR,
        palette = palette,
        alpha = a
    )
    drawRetroDpad(
        center = Offset(leftWingCenterX, deckY + botH * 0.67f),
        armHalfLen = w * 0.058f,
        armThickness = w * 0.036f,
        palette = palette,
        alpha = a
    )
    // Right deck controls: Colored Rainbow ABXY diamond ABOVE right Hall thumbstick
    drawRainbowAbxyDiamond(
        center = Offset(rightWingCenterX, deckY + botH * 0.31f),
        spread = w * 0.044f,
        buttonRadius = w * 0.020f,
        palette = palette,
        alpha = a
    )
    drawHallThumbstick(
        center = Offset(rightWingCenterX, deckY + botH * 0.67f),
        radius = stickR,
        palette = palette,
        alpha = a
    )

    // Tiny Start / Select pills flanking bottom screen lower edge
    val pillW = w * 0.036f
    val pillH = w * 0.015f
    drawRoundRect(
        color = palette.miniBtnFill.copy(alpha = a),
        topLeft = Offset(btmBezel.left - pillW * 1.45f, btmBezel.bottom - pillH * 1.5f),
        size = Size(pillW, pillH),
        cornerRadius = CornerRadius(pillH * 0.5f, pillH * 0.5f)
    )
    drawRoundRect(
        color = palette.miniBtnFill.copy(alpha = a),
        topLeft = Offset(btmBezel.right + pillW * 0.45f, btmBezel.bottom - pillH * 1.5f),
        size = Size(pillW, pillH),
        cornerRadius = CornerRadius(pillH * 0.5f, pillH * 0.5f)
    )
}

/**
 * Clean 2D flat-vector **AYN Odin 3** ergonomic horizontal handheld illustration.
 * Reused in Setup Wizard Step 2, Display Settings, and the Single-Screen Android Games folder.
 */
internal fun DrawScope.drawAynOdin32D(
    cx: Float,
    cy: Float,
    u: Float,
    palette: AynDevicePalette,
    colorBlend: Float,
    showAndroidMascot: Boolean = false,
    hoverAnimProgress: Float = 0f
) {
    val a = palette.alphaScale
    val targetW = (size.width * 0.92f).coerceAtMost(u * 1.58f)
    val bodyH = (targetW * 0.43f).coerceAtMost(size.height * 0.72f)
    val bodyW = bodyH / 0.43f
    val leftX = cx - bodyW * 0.5f
    val topY = cy - bodyH * 0.5f
    val strokeW = (bodyW * 0.0095f).coerceAtLeast(1.1f)

    // Soft grounding halo behind selected device
    if (colorBlend > 0.08f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    (if (showAndroidMascot) palette.androidGlow else palette.screenAccent)
                        .copy(alpha = (0.16f + 0.14f * hoverAnimProgress) * colorBlend),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = bodyW * 0.54f
            ),
            radius = bodyW * 0.54f,
            center = Offset(cx, cy)
        )
    }

    // L1 / R1 curved shoulder bumpers peeking from top-left and top-right corners
    val bumperW = bodyW * 0.17f
    val bumperH = bodyH * 0.14f
    val bumperCorner = CornerRadius(bumperH * 0.65f, bumperH * 0.65f)
    drawRoundRect(
        color = palette.shoulderFill.copy(alpha = a),
        topLeft = Offset(leftX + bodyW * 0.07f, topY - bumperH * 0.42f),
        size = Size(bumperW, bumperH),
        cornerRadius = bumperCorner
    )
    drawRoundRect(
        color = palette.shellBorder.copy(alpha = a),
        topLeft = Offset(leftX + bodyW * 0.07f, topY - bumperH * 0.42f),
        size = Size(bumperW, bumperH),
        cornerRadius = bumperCorner,
        style = Stroke(width = strokeW * 0.9f)
    )
    drawRoundRect(
        color = palette.shoulderFill.copy(alpha = a),
        topLeft = Offset(leftX + bodyW - bodyW * 0.07f - bumperW, topY - bumperH * 0.42f),
        size = Size(bumperW, bumperH),
        cornerRadius = bumperCorner
    )
    drawRoundRect(
        color = palette.shellBorder.copy(alpha = a),
        topLeft = Offset(leftX + bodyW - bodyW * 0.07f - bumperW, topY - bumperH * 0.42f),
        size = Size(bumperW, bumperH),
        cornerRadius = bumperCorner,
        style = Stroke(width = strokeW * 0.9f)
    )

    // Sculpted Odin 3 ergonomic chassis silhouette (rounded grips curving gently outward at bottom)
    val gripDrop = bodyH * 0.06f
    val gripR = bodyH * 0.46f
    val bodyPath = Path().apply {
        moveTo(leftX + gripR, topY)
        lineTo(leftX + bodyW - gripR, topY)
        // Right top-to-bottom ergonomic grip curve
        cubicTo(
            leftX + bodyW - gripR * 0.20f, topY,
            leftX + bodyW, topY + bodyH * 0.22f,
            leftX + bodyW, topY + bodyH * 0.56f
        )
        cubicTo(
            leftX + bodyW, topY + bodyH * 0.92f + gripDrop,
            leftX + bodyW - gripR * 0.55f, topY + bodyH + gripDrop,
            leftX + bodyW - gripR * 1.08f, topY + bodyH
        )
        lineTo(leftX + gripR * 1.08f, topY + bodyH)
        // Left bottom-to-top ergonomic grip curve
        cubicTo(
            leftX + gripR * 0.55f, topY + bodyH + gripDrop,
            leftX, topY + bodyH * 0.92f + gripDrop,
            leftX, topY + bodyH * 0.56f
        )
        cubicTo(
            leftX, topY + bodyH * 0.22f,
            leftX + gripR * 0.20f, topY,
            leftX + gripR, topY
        )
        close()
    }
    drawPath(
        path = bodyPath,
        brush = Brush.verticalGradient(
            colors = listOf(palette.shellTop.copy(alpha = a), palette.shellBottom.copy(alpha = a)),
            startY = topY,
            endY = topY + bodyH + gripDrop
        )
    )
    // Crisp top-edge highlight on Odin 3 shell
    drawLine(
        color = palette.shellHighlight.copy(alpha = palette.shellHighlight.alpha * a),
        start = Offset(leftX + gripR * 0.92f, topY + strokeW * 1.2f),
        end = Offset(leftX + bodyW - gripR * 0.92f, topY + strokeW * 1.2f),
        strokeWidth = strokeW * 1.1f,
        cap = StrokeCap.Round
    )
    drawPath(
        path = bodyPath,
        color = palette.shellBorder.copy(alpha = a),
        style = Stroke(width = strokeW)
    )

    // Centered edge-to-edge glossy black glass panel + 6.0" 16:9 AMOLED
    val bezelW = bodyW * 0.59f
    val bezelH = bodyH * 0.84f
    val bezel = Rect(
        left = cx - bezelW * 0.5f,
        top = cy - bezelH * 0.5f,
        right = cx + bezelW * 0.5f,
        bottom = cy + bezelH * 0.5f
    )
    drawRoundRect(
        color = palette.bezelFill.copy(alpha = a),
        topLeft = bezel.topLeft,
        size = bezel.size,
        cornerRadius = CornerRadius(bodyH * 0.11f, bodyH * 0.11f)
    )
    val scrPadX = bezel.width * 0.042f
    val scrPadY = bezel.height * 0.068f
    val screen = Rect(
        left = bezel.left + scrPadX,
        top = bezel.top + scrPadY,
        right = bezel.right - scrPadX,
        bottom = bezel.bottom - scrPadY
    )
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(palette.screenTop.copy(alpha = a), palette.screenBottom.copy(alpha = a)),
            startY = screen.top,
            endY = screen.bottom
        ),
        topLeft = screen.topLeft,
        size = screen.size,
        cornerRadius = CornerRadius(bodyH * 0.065f, bodyH * 0.065f)
    )

    if (showAndroidMascot) {
        drawGlowingAndroidMascotInScreen(
            screen = screen,
            palette = palette,
            colorBlend = colorBlend,
            hoverAnimProgress = hoverAnimProgress,
            alpha = a
        )
    } else if (colorBlend > 0.15f) {
        drawOdinSingleScreenWireframe(
            screen = screen,
            accent = palette.screenAccent,
            alpha = colorBlend * a
        )
    }
    drawScreenGlassSheen(screen, alpha = (0.06f + 0.06f * colorBlend) * a)

    // Left ergonomic grip controls: Hall stick ABOVE D-pad + Select/Home buttons
    val leftGripX = leftX + (bezel.left - leftX) * 0.52f
    val rightGripX = bezel.right + ((leftX + bodyW) - bezel.right) * 0.48f
    val stickR = bodyH * 0.125f

    drawHallThumbstick(
        center = Offset(leftGripX - bodyW * 0.012f, topY + bodyH * 0.32f),
        radius = stickR,
        palette = palette,
        alpha = a
    )
    drawRetroDpad(
        center = Offset(leftGripX + bodyW * 0.014f, topY + bodyH * 0.67f),
        armHalfLen = bodyH * 0.125f,
        armThickness = bodyH * 0.075f,
        palette = palette,
        alpha = a
    )

    // Right ergonomic grip controls: Colored Rainbow ABXY ABOVE right Hall stick
    drawRainbowAbxyDiamond(
        center = Offset(rightGripX + bodyW * 0.012f, topY + bodyH * 0.32f),
        spread = bodyH * 0.095f,
        buttonRadius = bodyH * 0.044f,
        palette = palette,
        alpha = a
    )
    drawHallThumbstick(
        center = Offset(rightGripX - bodyW * 0.014f, topY + bodyH * 0.67f),
        radius = stickR,
        palette = palette,
        alpha = a
    )

    // Small Start / Select & Home / Back buttons flanking screen
    val miniR = (bodyH * 0.025f).coerceAtLeast(1.4f)
    drawCircle(
        color = palette.miniBtnFill.copy(alpha = a),
        radius = miniR,
        center = Offset(bezel.left - bodyW * 0.032f, topY + bodyH * 0.84f)
    )
    drawCircle(
        color = palette.miniBtnFill.copy(alpha = a),
        radius = miniR,
        center = Offset(bezel.right + bodyW * 0.032f, topY + bodyH * 0.84f)
    )

    // Front-firing micro speaker slits on lower corners of bezel edge
    val slitW = bodyW * 0.028f
    val slitH = bodyH * 0.018f
    drawRoundRect(
        color = palette.speakerDot.copy(alpha = 0.85f * a),
        topLeft = Offset(leftX + bodyW * 0.14f, topY + bodyH * 0.89f),
        size = Size(slitW, slitH),
        cornerRadius = CornerRadius(slitH * 0.5f, slitH * 0.5f)
    )
    drawRoundRect(
        color = palette.speakerDot.copy(alpha = 0.85f * a),
        topLeft = Offset(leftX + bodyW - bodyW * 0.14f - slitW, topY + bodyH * 0.89f),
        size = Size(slitW, slitH),
        cornerRadius = CornerRadius(slitH * 0.5f, slitH * 0.5f)
    )
}

private fun DrawScope.drawHallThumbstick(
    center: Offset,
    radius: Float,
    palette: AynDevicePalette,
    alpha: Float
) {
    drawCircle(
        color = palette.stickRim.copy(alpha = alpha),
        radius = radius * 1.14f,
        center = center
    )
    drawCircle(
        color = palette.stickOuter.copy(alpha = alpha),
        radius = radius,
        center = center
    )
    drawCircle(
        color = palette.stickCap.copy(alpha = alpha),
        radius = radius * 0.68f,
        center = center
    )
    // Subtle top crescent highlight
    drawCircle(
        color = palette.shellHighlight.copy(alpha = palette.shellHighlight.alpha * 0.55f * alpha),
        radius = radius * 0.68f,
        center = center,
        style = Stroke(width = (radius * 0.14f).coerceAtLeast(0.8f))
    )
}

private fun DrawScope.drawRetroDpad(
    center: Offset,
    armHalfLen: Float,
    armThickness: Float,
    palette: AynDevicePalette,
    alpha: Float
) {
    val cr = CornerRadius(armThickness * 0.28f, armThickness * 0.28f)
    // Horizontal bar
    drawRoundRect(
        color = palette.dpadFill.copy(alpha = alpha),
        topLeft = Offset(center.x - armHalfLen, center.y - armThickness * 0.5f),
        size = Size(armHalfLen * 2f, armThickness),
        cornerRadius = cr
    )
    // Vertical bar
    drawRoundRect(
        color = palette.dpadFill.copy(alpha = alpha),
        topLeft = Offset(center.x - armThickness * 0.5f, center.y - armHalfLen),
        size = Size(armThickness, armHalfLen * 2f),
        cornerRadius = cr
    )
    // Center concave pivot dot
    drawCircle(
        color = palette.dpadRim.copy(alpha = 0.65f * alpha),
        radius = armThickness * 0.26f,
        center = center
    )
}

private fun DrawScope.drawRainbowAbxyDiamond(
    center: Offset,
    spread: Float,
    buttonRadius: Float,
    palette: AynDevicePalette,
    alpha: Float
) {
    val buttons = listOf(
        Offset(center.x, center.y - spread) to palette.btnXBlue,      // X (top) - Blue
        Offset(center.x + spread, center.y) to palette.btnARed,       // A (right) - Red
        Offset(center.x, center.y + spread) to palette.btnBYellow,    // B (bottom) - Yellow
        Offset(center.x - spread, center.y) to palette.btnYGreen      // Y (left) - Green
    )
    val rimW = (buttonRadius * 0.22f).coerceAtLeast(0.75f)
    buttons.forEach { (pos, color) ->
        drawCircle(
            color = palette.dpadRim.copy(alpha = 0.72f * alpha),
            radius = buttonRadius + rimW,
            center = pos
        )
        drawCircle(
            color = color.copy(alpha = alpha),
            radius = buttonRadius,
            center = pos
        )
        // Tiny crisp top specular highlight dot
        drawCircle(
            color = Color.White.copy(alpha = 0.42f * alpha),
            radius = buttonRadius * 0.30f,
            center = Offset(pos.x - buttonRadius * 0.25f, pos.y - buttonRadius * 0.25f)
        )
    }
}

/**
 * Draws the iconic glowing green Android mascot head centered on the primary screen
 * (AYN Thor top 6" AMOLED in Dual-Screen mode, or AYN Odin 3 6" AMOLED in Single-Screen mode).
 */
private fun DrawScope.drawGlowingAndroidMascotInScreen(
    screen: Rect,
    palette: AynDevicePalette,
    colorBlend: Float,
    hoverAnimProgress: Float,
    alpha: Float
) {
    val cx = screen.center.x
    val cy = screen.center.y + screen.height * 0.06f
    // Crisp pop scale on 0.2s hover animation
    val scaleBoost = 1f + 0.14f * sin(hoverAnimProgress * Math.PI).toFloat() + 0.05f * hoverAnimProgress
    val headR = minOf(screen.width * 0.22f, screen.height * 0.38f) * scaleBoost

    // Vibrant emerald screen wake glow behind mascot
    val glowRadius = headR * (2.2f + 0.45f * hoverAnimProgress)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                palette.androidGlow.copy(alpha = (0.36f + 0.30f * hoverAnimProgress) * (0.55f + 0.45f * colorBlend) * alpha),
                palette.androidGlow.copy(alpha = 0.10f * colorBlend * alpha),
                Color.Transparent
            ),
            center = Offset(cx, screen.center.y),
            radius = glowRadius
        ),
        radius = glowRadius,
        center = Offset(cx, screen.center.y)
    )

    val mascotColor = lerp(
        palette.androidGreen,
        Color(0xFF5CF29F),
        (hoverAnimProgress * 0.35f).coerceIn(0f, 1f)
    ).copy(alpha = alpha)

    // Antennae at +/- 30 degrees from vertical
    val antennaStroke = (headR * 0.15f).coerceAtLeast(1.6f)
    val antStartR = headR * 0.86f
    val antEndR = headR * 1.38f
    for (sign in listOf(-1f, 1f)) {
        val rad = Math.toRadians((sign * 30.0) - 90.0)
        val sx = cx + cos(rad).toFloat() * antStartR
        val sy = cy + sin(rad).toFloat() * antStartR
        val ex = cx + cos(rad).toFloat() * antEndR
        val ey = cy + sin(rad).toFloat() * antEndR
        drawLine(
            color = mascotColor,
            start = Offset(sx, sy),
            end = Offset(ex, ey),
            strokeWidth = antennaStroke,
            cap = StrokeCap.Round
        )
    }

    // Semicircular Android dome head
    val domeRect = Rect(
        left = cx - headR,
        top = cy - headR,
        right = cx + headR,
        bottom = cy + headR
    )
    drawArc(
        color = mascotColor,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = domeRect.topLeft,
        size = domeRect.size
    )

    // Crisp white/dark eyes centered symmetrically on the dome
    val eyeR = (headR * 0.13f).coerceAtLeast(1.3f)
    val eyeOffsetX = headR * 0.40f
    val eyeOffsetY = -headR * 0.38f
    val eyeColor = Color(0xFF0A141E).copy(alpha = alpha)
    drawCircle(eyeColor, eyeR, Offset(cx - eyeOffsetX, cy + eyeOffsetY))
    drawCircle(eyeColor, eyeR, Offset(cx + eyeOffsetX, cy + eyeOffsetY))
}

private fun DrawScope.drawThorTopShowcaseWireframe(
    screen: Rect,
    accent: Color,
    alpha: Float
) {
    val cols = 4
    val pad = screen.width * 0.07f
    val gap = screen.width * 0.045f
    val cardW = (screen.width - pad * 2f - gap * (cols - 1)) / cols
    val cardH = screen.height * 0.56f
    val cardY = screen.top + (screen.height - cardH) * 0.54f
    val cr = CornerRadius(screen.height * 0.07f, screen.height * 0.07f)
    for (i in 0 until cols) {
        val x = screen.left + pad + i * (cardW + gap)
        val focusedCard = i == 1
        drawRoundRect(
            color = if (focusedCard) accent.copy(alpha = 0.42f * alpha) else Color.White.copy(alpha = 0.12f * alpha),
            topLeft = Offset(x, cardY),
            size = Size(cardW, cardH),
            cornerRadius = cr
        )
        if (focusedCard) {
            drawRoundRect(
                color = Color.White.copy(alpha = 0.90f * alpha),
                topLeft = Offset(x, cardY),
                size = Size(cardW, cardH),
                cornerRadius = cr,
                style = Stroke(width = (screen.height * 0.025f).coerceAtLeast(1f))
            )
        }
    }
}

private fun DrawScope.drawThorBottomCompanionWireframe(
    screen: Rect,
    accent: Color,
    alpha: Float,
    showDockPreview: Boolean,
    autoHideDockPreview: Boolean
) {
    val pad = screen.width * 0.12f
    val strokeW = (screen.height * 0.032f).coerceAtLeast(1f)
    drawLine(
        color = Color.White.copy(alpha = 0.72f * alpha),
        start = Offset(screen.left + pad, screen.top + screen.height * 0.28f),
        end = Offset(screen.left + pad + screen.width * 0.50f, screen.top + screen.height * 0.28f),
        strokeWidth = strokeW,
        cap = StrokeCap.Round
    )
    drawLine(
        color = accent.copy(alpha = 0.60f * alpha),
        start = Offset(screen.left + pad, screen.top + screen.height * 0.46f),
        end = Offset(screen.left + pad + screen.width * 0.68f, screen.top + screen.height * 0.46f),
        strokeWidth = strokeW * 0.85f,
        cap = StrokeCap.Round
    )
    if (showDockPreview) {
        val dockAlpha = if (autoHideDockPreview) 0.28f else 0.72f
        val dockW = screen.width * 0.74f
        val dockH = screen.height * 0.17f
        drawRoundRect(
            color = accent.copy(alpha = dockAlpha * 0.45f * alpha),
            topLeft = Offset(screen.center.x - dockW * 0.5f, screen.top + screen.height * 0.72f),
            size = Size(dockW, dockH),
            cornerRadius = CornerRadius(dockH * 0.5f, dockH * 0.5f)
        )
    }
}

private fun DrawScope.drawOdinSingleScreenWireframe(
    screen: Rect,
    accent: Color,
    alpha: Float
) {
    val pad = screen.width * 0.065f
    val paneH = screen.height - pad * 2f
    val leftPaneW = screen.width * 0.30f
    val cr = CornerRadius(screen.height * 0.06f, screen.height * 0.06f)
    drawRoundRect(
        color = accent.copy(alpha = 0.34f * alpha),
        topLeft = Offset(screen.left + pad, screen.top + pad),
        size = Size(leftPaneW, paneH),
        cornerRadius = cr
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.84f * alpha),
        topLeft = Offset(screen.left + pad, screen.top + pad),
        size = Size(leftPaneW, paneH),
        cornerRadius = cr,
        style = Stroke(width = (screen.height * 0.025f).coerceAtLeast(1f))
    )

    val gridStartX = screen.left + pad + leftPaneW + pad * 0.75f
    val gridAvailW = (screen.right - pad) - gridStartX
    val cols = 3
    val gap = gridAvailW * 0.07f
    val cardW = (gridAvailW - gap * (cols - 1)) / cols
    for (c in 0 until cols) {
        val x = gridStartX + c * (cardW + gap)
        drawRoundRect(
            color = Color.White.copy(alpha = 0.14f * alpha),
            topLeft = Offset(x, screen.top + pad),
            size = Size(cardW, paneH * 0.45f),
            cornerRadius = cr
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.10f * alpha),
            topLeft = Offset(x, screen.top + pad + paneH * 0.55f),
            size = Size(cardW, paneH * 0.45f),
            cornerRadius = cr
        )
    }
}

private fun DrawScope.drawScreenGlassSheen(screen: Rect, alpha: Float) {
    val sheenPath = Path().apply {
        moveTo(screen.left, screen.top)
        lineTo(screen.left + screen.width * 0.48f, screen.top)
        lineTo(screen.left + screen.width * 0.18f, screen.bottom)
        lineTo(screen.left, screen.bottom)
        close()
    }
    drawPath(
        path = sheenPath,
        color = Color.White.copy(alpha = alpha)
    )
}
