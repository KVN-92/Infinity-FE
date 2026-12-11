package com.infinityfe.app.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp

/**
 * Foreground angled 3/4 3D signature controllers paired with every home console deck.
 * Each controller renders an ambient-occlusion separation shadow + 3D bottom chassis depth
 * so it sits naturally in front of the console on dark smoked glass.
 */

internal fun DrawScope.drawNesController3D(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    p: Hardware3DPalette
) {
    val depth = h * 0.17f
    val cr = CornerRadius(h * 0.12f, h * 0.12f)
    // Ambient occlusion shadow against console
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.65f),
        topLeft = Offset(x - p.strokePx * 1.4f, y - p.strokePx * 0.8f),
        size = Size(w + p.strokePx * 2.8f, h + depth + p.strokePx * 2.2f),
        cornerRadius = cr
    )
    // 3D bottom shell thickness
    drawRoundRect(
        color = Color(0xFF7D8390),
        topLeft = Offset(x, y + depth),
        size = Size(w, h),
        cornerRadius = cr
    )
    // Light grey NES controller top shell
    drawRoundRect(
        color = Color(0xFFDADDE4),
        topLeft = Offset(x, y),
        size = Size(w, h),
        cornerRadius = cr
    )
    // Iconic dark charcoal inner faceplate
    val plateX = x + w * 0.06f
    val plateY = y + h * 0.14f
    val plateW = w * 0.88f
    val plateH = h * 0.74f
    drawRoundRect(
        color = Color(0xFF1E2128),
        topLeft = Offset(plateX, plateY),
        size = Size(plateW, plateH),
        cornerRadius = CornerRadius(h * 0.07f, h * 0.07f)
    )
    // Grey-bordered black D-pad on left
    draw3DDPad(plateX + plateW * 0.18f, plateY + plateH * 0.52f, h * 0.54f, h * 0.18f, Color(0xFF111318), Color(0xFFBFC4CE))
    // Center grey Select/Start ribs & pills
    for (i in 0..2) {
        val ry = plateY + plateH * (0.14f + i * 0.15f)
        drawLine(
            color = Color(0xFF686E7A),
            start = Offset(plateX + plateW * 0.37f, ry),
            end = Offset(plateX + plateW * 0.57f, ry),
            strokeWidth = p.strokePx * 0.85f
        )
    }
    drawLine(color = Color(0xFF121419), start = Offset(plateX + plateW * 0.38f, plateY + plateH * 0.72f), end = Offset(plateX + plateW * 0.45f, plateY + plateH * 0.72f), strokeWidth = p.strokePx * 1.4f, cap = StrokeCap.Round)
    drawLine(color = Color(0xFF121419), start = Offset(plateX + plateW * 0.50f, plateY + plateH * 0.72f), end = Offset(plateX + plateW * 0.57f, plateY + plateH * 0.72f), strokeWidth = p.strokePx * 1.4f, cap = StrokeCap.Round)

    // Twin light-grey square frames + bright red B & A circular buttons
    val btnSize = h * 0.34f
    listOf(0.66f, 0.82f).forEach { fx ->
        val bx = plateX + plateW * fx
        val by = plateY + plateH * 0.44f
        drawRoundRect(
            color = Color(0xFFD2D6DF),
            topLeft = Offset(bx, by),
            size = Size(btnSize, btnSize),
            cornerRadius = CornerRadius(h * 0.05f, h * 0.05f)
        )
        draw3DButtonCap(bx + btnSize * 0.5f, by + btnSize * 0.5f, btnSize * 0.36f, Color(0xFFDC2626))
    }
    drawRoundRect(
        color = Color.White.copy(alpha = 0.45f),
        topLeft = Offset(x, y),
        size = Size(w, h),
        cornerRadius = cr,
        style = Stroke(width = p.strokePx * 0.75f)
    )
}

internal fun DrawScope.drawSnesNaController3D(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    p: Hardware3DPalette
) {
    val depth = h * 0.16f
    val r = h * 0.50f
    val cr = CornerRadius(r, r)

    // L & R grey shoulder buttons peeking at top
    drawRoundRect(
        color = Color(0xFF9CA2B0),
        topLeft = Offset(x + w * 0.12f, y - h * 0.10f),
        size = Size(w * 0.22f, h * 0.18f),
        cornerRadius = CornerRadius(h * 0.08f, h * 0.08f)
    )
    drawRoundRect(
        color = Color(0xFF9CA2B0),
        topLeft = Offset(x + w * 0.66f, y - h * 0.10f),
        size = Size(w * 0.22f, h * 0.18f),
        cornerRadius = CornerRadius(h * 0.08f, h * 0.08f)
    )

    // Separation shadow + 3D bottom shell
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.65f),
        topLeft = Offset(x - p.strokePx * 1.4f, y - p.strokePx * 0.6f),
        size = Size(w + p.strokePx * 2.8f, h + depth + p.strokePx * 2.0f),
        cornerRadius = cr
    )
    drawRoundRect(
        color = Color(0xFF838896),
        topLeft = Offset(x, y + depth),
        size = Size(w, h),
        cornerRadius = cr
    )
    // Rounded dog-bone NA SNES pebble-grey shell
    drawRoundRect(
        color = Color(0xFFD2D5DC),
        topLeft = Offset(x, y),
        size = Size(w, h),
        cornerRadius = cr
    )
    // Left light-grey circular recess + dark grey cross D-pad
    drawCircle(color = Color(0xFFC2C6D0), radius = h * 0.38f, center = Offset(x + h * 0.50f, y + h * 0.50f))
    draw3DDPad(x + h * 0.50f, y + h * 0.50f, h * 0.48f, h * 0.16f, Color(0xFF474B56))

    // Right iconic darker slate circular faceplate
    val rightCx = x + w - h * 0.50f
    val rightCy = y + h * 0.50f
    drawCircle(color = Color(0xFF8C919F), radius = h * 0.41f, center = Offset(rightCx, rightCy))

    // Iconic NA SNES Lavender concave (X/Y) & Dark Purple convex (A/B) diamond!
    val spread = h * 0.18f
    val btnR = h * 0.105f
    val lavender = Color(0xFFB79EFF)
    val darkPurple = Color(0xFF6542F5)
    draw3DButtonCap(rightCx, rightCy - spread, btnR, lavender, concave = true) // X
    draw3DButtonCap(rightCx - spread, rightCy, btnR, lavender, concave = true) // Y
    draw3DButtonCap(rightCx + spread, rightCy, btnR, darkPurple, concave = false) // A
    draw3DButtonCap(rightCx, rightCy + spread, btnR, darkPurple, concave = false) // B

    // Angled rubber SELECT / START pills
    val cx = x + w * 0.49f
    drawLine(color = Color(0xFF4C505C), start = Offset(cx - w * 0.08f, y + h * 0.65f), end = Offset(cx - w * 0.02f, y + h * 0.52f), strokeWidth = p.strokePx * 1.3f, cap = StrokeCap.Round)
    drawLine(color = Color(0xFF4C505C), start = Offset(cx + w * 0.01f, y + h * 0.65f), end = Offset(cx + w * 0.07f, y + h * 0.52f), strokeWidth = p.strokePx * 1.3f, cap = StrokeCap.Round)

    drawRoundRect(
        color = Color.White.copy(alpha = 0.45f),
        topLeft = Offset(x, y),
        size = Size(w, h),
        cornerRadius = cr,
        style = Stroke(width = p.strokePx * 0.75f)
    )
}

internal fun DrawScope.drawN64TridentController3D(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    p: Hardware3DPalette
) {
    // Unmistakable 3-prong grey N64 "M" Trident controller
    val trident = Path().apply {
        moveTo(x + w * 0.18f, y + h * 0.06f)
        quadraticTo(x + w * 0.50f, y - h * 0.06f, x + w * 0.82f, y + h * 0.06f)
        // Right prong
        cubicTo(x + w * 1.02f, y + h * 0.22f, x + w * 0.98f, y + h * 0.76f, x + w * 0.86f, y + h * 0.88f)
        quadraticTo(x + w * 0.76f, y + h * 0.90f, x + w * 0.70f, y + h * 0.54f)
        // Center prong
        lineTo(x + w * 0.60f, y + h * 0.54f)
        lineTo(x + w * 0.58f, y + h * 0.96f)
        quadraticTo(x + w * 0.50f, y + h * 1.04f, x + w * 0.42f, y + h * 0.96f)
        lineTo(x + w * 0.40f, y + h * 0.54f)
        // Left prong
        lineTo(x + w * 0.30f, y + h * 0.54f)
        quadraticTo(x + w * 0.24f, y + h * 0.90f, x + w * 0.14f, y + h * 0.88f)
        cubicTo(x + w * 0.02f, y + h * 0.76f, x - w * 0.02f, y + h * 0.22f, x + w * 0.18f, y + h * 0.06f)
        close()
    }
    // Shadow + body
    drawPath(trident, color = Color.Black.copy(alpha = 0.7f), style = Stroke(width = p.strokePx * 3.0f, join = StrokeJoin.Round))
    drawPath(
        trident,
        brush = Brush.verticalGradient(
            listOf(Color(0xFFC2C6D0), Color(0xFF9399A6)),
            startY = y,
            endY = y + h
        )
    )
    drawPath(trident, color = Color.White.copy(alpha = 0.45f), style = Stroke(width = p.strokePx * 0.8f, join = StrokeJoin.Round))

    // Left D-pad, Center Red Start + Octagonal Analog Stick, Right Blue A / Green B / 4 Yellow C-buttons
    draw3DDPad(x + w * 0.20f, y + h * 0.32f, h * 0.24f, h * 0.08f, Color(0xFF424652))
    draw3DButtonCap(x + w * 0.50f, y + h * 0.28f, h * 0.068f, Color(0xFFEF4444)) // Red START
    drawCircle(color = Color(0xFF6B7180), radius = h * 0.13f, center = Offset(x + w * 0.50f, y + h * 0.56f))
    draw3DButtonCap(x + w * 0.50f, y + h * 0.55f, h * 0.075f, Color(0xFFE5E7EB))

    // Blue A, Green B & 4 Yellow C-buttons
    draw3DButtonCap(x + w * 0.73f, y + h * 0.42f, h * 0.065f, Color(0xFF2563EB)) // Blue A
    draw3DButtonCap(x + w * 0.67f, y + h * 0.33f, h * 0.062f, Color(0xFF16A34A)) // Green B
    val cYellow = Color(0xFFFACC15)
    val cR = h * 0.042f
    draw3DButtonCap(x + w * 0.82f, y + h * 0.21f, cR, cYellow)
    draw3DButtonCap(x + w * 0.82f, y + h * 0.33f, cR, cYellow)
    draw3DButtonCap(x + w * 0.76f, y + h * 0.27f, cR, cYellow)
    draw3DButtonCap(x + w * 0.88f, y + h * 0.27f, cR, cYellow)
}

internal fun DrawScope.drawGameCubeController3D(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    p: Hardware3DPalette
) {
    val body = Path().apply {
        moveTo(x + w * 0.20f, y + h * 0.10f)
        quadraticTo(x + w * 0.50f, y + h * 0.02f, x + w * 0.80f, y + h * 0.10f)
        cubicTo(x + w * 1.02f, y + h * 0.22f, x + w * 0.98f, y + h * 0.82f, x + w * 0.84f, y + h * 0.94f)
        quadraticTo(x + w * 0.72f, y + h * 0.96f, x + w * 0.65f, y + h * 0.64f)
        lineTo(x + w * 0.35f, y + h * 0.64f)
        quadraticTo(x + w * 0.28f, y + h * 0.96f, x + w * 0.16f, y + h * 0.94f)
        cubicTo(x + w * 0.02f, y + h * 0.82f, x - w * 0.02f, y + h * 0.22f, x + w * 0.20f, y + h * 0.10f)
        close()
    }
    drawPath(body, color = Color.Black.copy(alpha = 0.72f), style = Stroke(width = p.strokePx * 3.0f, join = StrokeJoin.Round))
    drawPath(
        body,
        brush = Brush.verticalGradient(
            listOf(Color(0xFF6353D1), Color(0xFF3E3094)),
            startY = y,
            endY = y + h
        )
    )
    drawPath(body, color = Color.White.copy(alpha = 0.38f), style = Stroke(width = p.strokePx * 0.8f, join = StrokeJoin.Round))

    // Left Grey Analog Stick + Lower-Left Grey D-Pad
    draw3DThumbstick(x + w * 0.23f, y + h * 0.34f, h * 0.14f, Color(0xFFD1D5DB), p)
    draw3DDPad(x + w * 0.33f, y + h * 0.54f, h * 0.18f, h * 0.06f, Color(0xFFBFC4D0))
    // Lower-Right Iconic Yellow C-Stick!
    draw3DButtonCap(x + w * 0.66f, y + h * 0.54f, h * 0.095f, Color(0xFFFACC15))
    // Right Large Emerald Green A + Small Red B + Grey Kidney X/Y
    draw3DButtonCap(x + w * 0.77f, y + h * 0.35f, h * 0.10f, Color(0xFF10B981))
    draw3DButtonCap(x + w * 0.68f, y + h * 0.42f, h * 0.055f, Color(0xFFEF4444))
    drawOval(color = Color(0xFFD1D5DB), topLeft = Offset(x + w * 0.72f, y + h * 0.17f), size = Size(w * 0.12f, h * 0.07f))
    drawOval(color = Color(0xFFD1D5DB), topLeft = Offset(x + w * 0.85f, y + h * 0.28f), size = Size(w * 0.06f, h * 0.14f))
}

internal fun DrawScope.drawWiiRemote3D(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    p: Hardware3DPalette
) {
    val cr = CornerRadius(w * 0.18f, w * 0.18f)
    // Ambient occlusion + 3D side depth
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.62f),
        topLeft = Offset(x - p.strokePx * 1.2f, y - p.strokePx * 0.8f),
        size = Size(w + p.strokePx * 2.8f, h + p.strokePx * 2.2f),
        cornerRadius = cr
    )
    drawRoundRect(
        color = Color(0xFF94A3B8),
        topLeft = Offset(x + w * 0.10f, y + p.strokePx),
        size = Size(w, h),
        cornerRadius = cr
    )
    drawRoundRect(
        color = Color(0xFFF8FAFC),
        topLeft = Offset(x, y),
        size = Size(w, h),
        cornerRadius = cr
    )
    // Top dark IR sensor window
    drawRoundRect(
        color = Color(0xFF1E293B),
        topLeft = Offset(x + w * 0.18f, y),
        size = Size(w * 0.64f, h * 0.06f),
        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
    )
    // D-pad, translucent A button, Home/+- row, 1 & 2 buttons, and 4 glowing blue player LEDs!
    draw3DDPad(x + w * 0.50f, y + h * 0.22f, w * 0.46f, w * 0.15f, Color(0xFFCBD5E1), Color(0xFF64748B))
    draw3DButtonCap(x + w * 0.50f, y + h * 0.40f, w * 0.18f, Color(0xFFE2E8F0))
    drawCircle(color = Color(0xFF38BDF8), radius = w * 0.055f, center = Offset(x + w * 0.50f, y + h * 0.55f))
    draw3DButtonCap(x + w * 0.50f, y + h * 0.72f, w * 0.10f, Color(0xFFCBD5E1))
    draw3DButtonCap(x + w * 0.50f, y + h * 0.82f, w * 0.10f, Color(0xFFCBD5E1))
    // Player 1 blue LED lit!
    drawGlowingLed(x + w * 0.26f, y + h * 0.92f, w * 0.048f, Color(0xFF00D4FF), p.isFocused)
    listOf(0.42f, 0.58f, 0.74f).forEach { fx ->
        drawCircle(color = Color(0xFF94A3B8), radius = w * 0.036f, center = Offset(x + w * fx, y + h * 0.92f))
    }
}

internal fun DrawScope.drawDualShockController3D(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    bodyTop: Color,
    bodyBottom: Color,
    p: Hardware3DPalette,
    withTouchpad: Boolean = false,
    lightBarBlue: Boolean = false,
    dualSenseTwoTone: Boolean = false
) {
    val pad = Path().apply {
        moveTo(x + w * 0.24f, y + h * 0.12f)
        lineTo(x + w * 0.76f, y + h * 0.12f)
        cubicTo(x + w * 0.94f, y + h * 0.14f, x + w * 1.02f, y + h * 0.64f, x + w * 0.88f, y + h * 0.92f)
        quadraticTo(x + w * 0.76f, y + h * 1.00f, x + w * 0.66f, y + h * 0.64f)
        lineTo(x + w * 0.34f, y + h * 0.64f)
        quadraticTo(x + w * 0.24f, y + h * 1.00f, x + w * 0.12f, y + h * 0.92f)
        cubicTo(x - w * 0.02f, y + h * 0.64f, x + w * 0.06f, y + h * 0.14f, x + w * 0.24f, y + h * 0.12f)
        close()
    }
    drawPath(pad, color = Color.Black.copy(alpha = 0.74f), style = Stroke(width = p.strokePx * 3.2f, join = StrokeJoin.Round))
    drawPath(
        pad,
        brush = Brush.verticalGradient(listOf(bodyTop, bodyBottom), startY = y, endY = y + h)
    )

    if (dualSenseTwoTone) {
        // PS5 DualSense black lower inner grip arch
        val blackCore = Path().apply {
            moveTo(x + w * 0.28f, y + h * 0.48f)
            lineTo(x + w * 0.72f, y + h * 0.48f)
            lineTo(x + w * 0.76f, y + h * 0.78f)
            lineTo(x + w * 0.66f, y + h * 0.64f)
            lineTo(x + w * 0.34f, y + h * 0.64f)
            lineTo(x + w * 0.24f, y + h * 0.78f)
            close()
        }
        drawPath(blackCore, color = Color(0xFF151820))
    }

    drawPath(pad, color = Color.White.copy(alpha = 0.38f), style = Stroke(width = p.strokePx * 0.8f, join = StrokeJoin.Round))

    if (withTouchpad) {
        val tpColor = if (dualSenseTwoTone) Color(0xFFE8ECF4) else Color(0xFF12141A)
        drawRoundRect(
            color = tpColor,
            topLeft = Offset(x + w * 0.35f, y + h * 0.14f),
            size = Size(w * 0.30f, h * 0.24f),
            cornerRadius = CornerRadius(h * 0.04f, h * 0.04f)
        )
        if (lightBarBlue) {
            drawLine(
                color = Color(0xFF38BDF8),
                start = Offset(x + w * 0.36f, y + h * 0.14f),
                end = Offset(x + w * 0.64f, y + h * 0.14f),
                strokeWidth = p.strokePx * 1.15f,
                cap = StrokeCap.Round
            )
        }
    }

    // Left PlayStation D-pad + Symmetrical Twin Thumbsticks
    val dpadColor = if (dualSenseTwoTone) Color(0xFFD5DAE4) else Color(0xFF222630)
    draw3DDPad(x + w * 0.22f, y + h * 0.34f, h * 0.22f, h * 0.075f, dpadColor)
    draw3DThumbstick(x + w * 0.37f, y + h * 0.54f, h * 0.115f, Color(0xFF232732), p)
    draw3DThumbstick(x + w * 0.63f, y + h * 0.54f, h * 0.115f, Color(0xFF232732), p)

    // Iconic PlayStation Symbol Button Colors: Green △, Red ○, Blue ×, Pink □
    val cx = x + w * 0.78f
    val cy = y + h * 0.34f
    val sp = h * 0.095f
    val br = h * 0.046f
    if (dualSenseTwoTone) {
        val crystal = Color(0xFFD8DEE8)
        draw3DButtonCap(cx, cy - sp, br, crystal)
        draw3DButtonCap(cx + sp, cy, br, crystal)
        draw3DButtonCap(cx, cy + sp, br, crystal)
        draw3DButtonCap(cx - sp, cy, br, crystal)
    } else {
        draw3DButtonCap(cx, cy - sp, br, Color(0xFF22C55E)) // Green Triangle
        draw3DButtonCap(cx + sp, cy, br, Color(0xFFEF4444)) // Red Circle
        draw3DButtonCap(cx, cy + sp, br, Color(0xFF3B82F6)) // Blue Cross
        draw3DButtonCap(cx - sp, cy, br, Color(0xFFEC4899)) // Pink Square
    }
}

internal fun DrawScope.drawGenesisController3D(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    p: Hardware3DPalette,
    saturnStyle: Boolean = false
) {
    // Iconic Sega curved "croissant" 3/6-button pad
    val pad = Path().apply {
        moveTo(x + w * 0.18f, y + h * 0.12f)
        quadraticTo(x + w * 0.50f, y + h * 0.02f, x + w * 0.82f, y + h * 0.12f)
        cubicTo(x + w * 1.04f, y + h * 0.26f, x + w * 1.00f, y + h * 0.84f, x + w * 0.80f, y + h * 0.92f)
        quadraticTo(x + w * 0.50f, y + h * 0.68f, x + w * 0.20f, y + h * 0.92f)
        cubicTo(x + w * 0.00f, y + h * 0.84f, x - w * 0.04f, y + h * 0.26f, x + w * 0.18f, y + h * 0.12f)
        close()
    }
    drawPath(pad, color = Color.Black.copy(alpha = 0.74f), style = Stroke(width = p.strokePx * 3.0f, join = StrokeJoin.Round))
    drawPath(
        pad,
        brush = Brush.verticalGradient(
            listOf(
                if (saturnStyle) Color(0xFF424857) else Color(0xFF303542),
                Color(0xFF161920)
            ),
            startY = y,
            endY = y + h
        )
    )
    drawPath(pad, color = Color.White.copy(alpha = 0.36f), style = Stroke(width = p.strokePx * 0.8f, join = StrokeJoin.Round))

    // Circular Sega 8-way D-pad on left
    drawCircle(color = Color(0xFF12141A), radius = h * 0.20f, center = Offset(x + w * 0.24f, y + h * 0.46f))
    draw3DDPad(x + w * 0.24f, y + h * 0.46f, h * 0.26f, h * 0.085f, Color(0xFF383E4C))

    // Red/Blue Start pill
    drawLine(
        color = if (saturnStyle) Color(0xFF38BDF8) else Color(0xFFEF4444),
        start = Offset(x + w * 0.46f, y + h * 0.34f),
        end = Offset(x + w * 0.55f, y + h * 0.30f),
        strokeWidth = p.strokePx * 1.4f,
        cap = StrokeCap.Round
    )

    // Sweeping diagonal A / B / C (+ X / Y / Z) arcade button arc
    for (i in 0..2) {
        val bx = x + w * (0.64f + i * 0.10f)
        val by = y + h * (0.56f - i * 0.08f)
        draw3DButtonCap(bx, by, h * 0.068f, if (saturnStyle && i == 2) Color(0xFFCBD5E1) else Color(0xFF1F232D))
        if (saturnStyle) {
            draw3DButtonCap(bx - w * 0.03f, by - h * 0.16f, h * 0.052f, Color(0xFF64748B))
        }
    }
}

internal fun DrawScope.drawDreamcastController3D(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    p: Hardware3DPalette
) {
    val wing = Path().apply {
        moveTo(x + w * 0.22f, y + h * 0.08f)
        quadraticTo(x + w * 0.50f, y - h * 0.04f, x + w * 0.78f, y + h * 0.08f)
        cubicTo(x + w * 1.02f, y + h * 0.26f, x + w * 0.96f, y + h * 0.80f, x + w * 0.80f, y + h * 0.94f)
        lineTo(x + w * 0.65f, y + h * 0.66f)
        lineTo(x + w * 0.35f, y + h * 0.66f)
        lineTo(x + w * 0.20f, y + h * 0.94f)
        cubicTo(x + w * 0.04f, y + h * 0.80f, x - w * 0.02f, y + h * 0.26f, x + w * 0.22f, y + h * 0.08f)
        close()
    }
    drawPath(wing, color = Color.Black.copy(alpha = 0.68f), style = Stroke(width = p.strokePx * 3.0f, join = StrokeJoin.Round))
    drawPath(wing, brush = Brush.verticalGradient(listOf(Color(0xFFF3F5F9), Color(0xFFCBD2DF)), startY = y, endY = y + h))
    drawPath(wing, color = Color.White.copy(alpha = 0.55f), style = Stroke(width = p.strokePx * 0.8f, join = StrokeJoin.Round))

    // Signature central VMU LCD screen window!
    drawRoundRect(
        color = Color(0xFF4C6B63),
        topLeft = Offset(x + w * 0.38f, y + h * 0.16f),
        size = Size(w * 0.24f, h * 0.24f),
        cornerRadius = CornerRadius(h * 0.04f, h * 0.04f)
    )
    // Left Analog Stick + D-Pad
    draw3DThumbstick(x + w * 0.22f, y + h * 0.28f, h * 0.11f, Color(0xFFD8DEE8), p)
    draw3DDPad(x + w * 0.24f, y + h * 0.52f, h * 0.18f, h * 0.06f, Color(0xFFB4BCCB))
    // Colored Dreamcast ABXY: Red A, Blue B, Yellow X, Green Y
    val cx = x + w * 0.78f
    val cy = y + h * 0.38f
    val sp = h * 0.095f
    val br = h * 0.048f
    draw3DButtonCap(cx, cy - sp, br, Color(0xFF22C55E)) // Green Y
    draw3DButtonCap(cx + sp, cy, br, Color(0xFF3B82F6)) // Blue B
    draw3DButtonCap(cx, cy + sp, br, Color(0xFFEF4444)) // Red A
    draw3DButtonCap(cx - sp, cy, br, Color(0xFFFACC15)) // Yellow X
}

internal fun DrawScope.drawXboxController3D(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    white360: Boolean,
    p: Hardware3DPalette
) {
    val pad = Path().apply {
        moveTo(x + w * 0.22f, y + h * 0.10f)
        quadraticTo(x + w * 0.50f, y + h * 0.02f, x + w * 0.78f, y + h * 0.10f)
        cubicTo(x + w * 1.02f, y + h * 0.26f, x + w * 0.98f, y + h * 0.82f, x + w * 0.84f, y + h * 0.94f)
        quadraticTo(x + w * 0.72f, y + h * 0.96f, x + w * 0.64f, y + h * 0.66f)
        lineTo(x + w * 0.36f, y + h * 0.66f)
        quadraticTo(x + w * 0.28f, y + h * 0.96f, x + w * 0.16f, y + h * 0.94f)
        cubicTo(x + w * 0.02f, y + h * 0.82f, x - w * 0.02f, y + h * 0.26f, x + w * 0.22f, y + h * 0.10f)
        close()
    }
    drawPath(pad, color = Color.Black.copy(alpha = 0.72f), style = Stroke(width = p.strokePx * 3.0f, join = StrokeJoin.Round))
    drawPath(
        pad,
        brush = Brush.verticalGradient(
            if (white360) listOf(Color(0xFFF5F6F2), Color(0xFFCFD4CC))
            else listOf(Color(0xFF2D332F), Color(0xFF151816)),
            startY = y,
            endY = y + h
        )
    )
    drawPath(pad, color = Color.White.copy(alpha = 0.42f), style = Stroke(width = p.strokePx * 0.8f, join = StrokeJoin.Round))

    // Center Green Xbox Jewel / 360 Guide Button
    drawGlowingLed(x + w * 0.50f, y + h * 0.26f, if (white360) h * 0.075f else h * 0.10f, Color(0xFF65E01E), p.isFocused)

    // Offset Thumbsticks + D-Pad
    val stickColor = if (white360) Color(0xFF94A3B8) else Color(0xFF222724)
    draw3DThumbstick(x + w * 0.23f, y + h * 0.30f, h * 0.115f, stickColor, p)
    draw3DDPad(x + w * 0.36f, y + h * 0.52f, h * 0.17f, h * 0.055f, stickColor)
    draw3DThumbstick(x + w * 0.63f, y + h * 0.50f, h * 0.115f, stickColor, p)

    // Colored Xbox ABXY: Yellow Y, Red B, Green A, Blue X
    val cx = x + w * 0.78f
    val cy = y + h * 0.32f
    val sp = h * 0.09f
    val br = h * 0.046f
    draw3DButtonCap(cx, cy - sp, br, Color(0xFFFACC15)) // Y
    draw3DButtonCap(cx + sp, cy, br, Color(0xFFEF4444)) // B
    draw3DButtonCap(cx, cy + sp, br, Color(0xFF22C55E)) // A
    draw3DButtonCap(cx - sp, cy, br, Color(0xFF3B82F6)) // X
}

internal fun DrawScope.drawAtariCx40Joystick3D(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    p: Hardware3DPalette
) {
    // Iconic Atari CX40 black base + orange perimeter ring + top-left red fire button + vertical stick
    val baseY = y + h * 0.42f
    val baseH = h * 0.42f
    val depthX = w * 0.14f
    val depthY = h * 0.16f

    // Separation shadow
    drawStudioFloorShadow(x + w * 0.54f, baseY + baseH + h * 0.06f, w * 0.52f, h * 0.16f, alpha = 0.65f)

    draw3DExtrudedDeck(
        frontX = x,
        frontY = baseY,
        frontW = w * 0.86f,
        frontH = baseH,
        depthX = depthX,
        depthY = depthY,
        p = p,
        topColorOverride = Color(0xFF252830),
        frontColorOverride = Color(0xFF17191F),
        sideColorOverride = Color(0xFF0E1014)
    )
    // Iconic dashed orange octagonal ring + single top-left bright red fire button
    val stickCx = x + w * 0.48f
    val stickCy = baseY - depthY * 0.50f
    drawOval(
        color = Color(0xFFEA580C),
        topLeft = Offset(stickCx - w * 0.26f, stickCy - depthY * 0.36f),
        size = Size(w * 0.52f, depthY * 0.72f),
        style = Stroke(width = p.strokePx * 0.9f)
    )
    draw3DButtonCap(x + w * 0.22f, baseY - depthY * 0.70f, w * 0.085f, Color(0xFFEF4444))

    // Concentric rubber boot rings + tall hexagonal black joystick shaft
    drawOval(
        color = Color(0xFF111318),
        topLeft = Offset(stickCx - w * 0.17f, stickCy - depthY * 0.24f),
        size = Size(w * 0.34f, depthY * 0.48f)
    )
    drawLine(
        color = Color(0xFF111318),
        start = Offset(stickCx, stickCy),
        end = Offset(stickCx + w * 0.04f, y + h * 0.02f),
        strokeWidth = w * 0.14f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color(0xFF343946),
        start = Offset(stickCx - w * 0.02f, stickCy - h * 0.02f),
        end = Offset(stickCx + w * 0.02f, y + h * 0.03f),
        strokeWidth = w * 0.06f,
        cap = StrokeCap.Round
    )
}

internal fun DrawScope.drawNeoGeoArcadeStick3D(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    p: Hardware3DPalette
) {
    val baseY = y + h * 0.34f
    drawStudioFloorShadow(x + w * 0.52f, baseY + h * 0.44f, w * 0.52f, h * 0.15f, alpha = 0.65f)
    draw3DExtrudedDeck(
        frontX = x,
        frontY = baseY,
        frontW = w * 0.88f,
        frontH = h * 0.36f,
        depthX = w * 0.12f,
        depthY = h * 0.24f,
        p = p,
        topColorOverride = Color(0xFF23262E),
        frontColorOverride = Color(0xFF15171D),
        sideColorOverride = Color(0xFF0C0E12)
    )
    // Ball-top arcade joystick on left
    val jx = x + w * 0.26f
    val jy = baseY - h * 0.11f
    drawLine(color = Color(0xFFCBD5E1), start = Offset(jx, jy), end = Offset(jx, y + h * 0.08f), strokeWidth = p.strokePx * 1.4f, cap = StrokeCap.Round)
    draw3DButtonCap(jx, y + h * 0.07f, w * 0.085f, Color(0xFF1E222B))

    // Signature curved 4-color Neo Geo arcade button row: Red A, Yellow B, Green C, Blue D
    val neoColors = listOf(Color(0xFFEF4444), Color(0xFFFACC15), Color(0xFF22C55E), Color(0xFF3B82F6))
    neoColors.forEachIndexed { idx, col ->
        val bx = x + w * (0.46f + idx * 0.115f)
        val by = baseY - h * (0.10f + (if (idx == 1 || idx == 2) 0.04f else 0f))
        draw3DButtonCap(bx, by, w * 0.046f, col)
    }
}

internal fun DrawScope.drawPceController3D(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    p: Hardware3DPalette
) {
    val depth = h * 0.16f
    val cr = CornerRadius(h * 0.20f, h * 0.20f)
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.68f),
        topLeft = Offset(x - p.strokePx * 1.4f, y - p.strokePx * 0.6f),
        size = Size(w + p.strokePx * 2.8f, h + depth + p.strokePx * 2.0f),
        cornerRadius = cr
    )
    drawRoundRect(color = Color(0xFF14171D), topLeft = Offset(x, y + depth), size = Size(w, h), cornerRadius = cr)
    drawRoundRect(color = Color(0xFF2D323D), topLeft = Offset(x, y), size = Size(w, h), cornerRadius = cr)
    draw3DDPad(x + w * 0.22f, y + h * 0.50f, h * 0.46f, h * 0.16f, Color(0xFF14171D), Color(0xFF64748B))
    // Twin TG-16 Orange/Teal II & I buttons + Turbo switches above
    draw3DButtonCap(x + w * 0.68f, y + h * 0.56f, h * 0.14f, Color(0xFFFF6B1A))
    draw3DButtonCap(x + w * 0.84f, y + h * 0.56f, h * 0.14f, Color(0xFFFF6B1A))
    drawCircle(color = Color(0xFF94A3B8), radius = h * 0.055f, center = Offset(x + w * 0.68f, y + h * 0.26f))
    drawCircle(color = Color(0xFF94A3B8), radius = h * 0.055f, center = Offset(x + w * 0.84f, y + h * 0.26f))
}
