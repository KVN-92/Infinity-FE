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

// =============================================================================
// CRISP STRAIGHT-ON 2D VECTOR CONSOLE ARTWORK (Authentic Brand Colors)
// =============================================================================

private fun DrawScope.drawFlatChassis(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    radius: Float,
    topColor: Color,
    bottomColor: Color,
    p: Hardware3DPalette,
    rimColor: Color = p.outline
) {
    val cr = CornerRadius(radius, radius)
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(topColor, bottomColor),
            startY = y,
            endY = y + h
        ),
        topLeft = Offset(x, y),
        size = Size(w, h),
        cornerRadius = cr
    )
    // Crisp top bevel specular highlight
    drawLine(
        color = Color.White.copy(alpha = if (p.isFocused) 0.28f else 0.14f),
        start = Offset(x + radius * 0.8f, y + p.strokePx * 0.65f),
        end = Offset(x + w - radius * 0.8f, y + p.strokePx * 0.65f),
        strokeWidth = p.strokePx * 0.85f,
        cap = StrokeCap.Round
    )
    drawRoundRect(
        color = rimColor,
        topLeft = Offset(x, y),
        size = Size(w, h),
        cornerRadius = cr,
        style = Stroke(width = p.strokePx)
    )
}

private fun DrawScope.drawFlatScreen(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    radius: Float,
    p: Hardware3DPalette
) {
    val cr = CornerRadius(radius, radius)
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(p.screenTop, p.screenBottom),
            startY = y,
            endY = y + h
        ),
        topLeft = Offset(x, y),
        size = Size(w, h),
        cornerRadius = cr
    )
    // Subtle diagonal glass sheen
    val sheen = Path().apply {
        moveTo(x + radius * 0.3f, y + radius * 0.3f)
        lineTo(x + w * 0.56f, y + radius * 0.3f)
        lineTo(x + w * 0.24f, y + h - radius * 0.3f)
        lineTo(x + radius * 0.3f, y + h - radius * 0.3f)
        close()
    }
    drawPath(sheen, color = Color.White.copy(alpha = if (p.isFocused) 0.14f else 0.07f))
    drawRoundRect(
        color = p.screenGlow.copy(alpha = if (p.isFocused) 0.55f else 0.24f),
        topLeft = Offset(x, y),
        size = Size(w, h),
        cornerRadius = cr,
        style = Stroke(width = p.strokePx * 0.85f)
    )
}

private fun DrawScope.drawFlatDPad(cx: Float, cy: Float, armLen: Float, armThick: Float, color: Color) {
    val cr = CornerRadius(armThick * 0.24f, armThick * 0.24f)
    drawRoundRect(
        color = color,
        topLeft = Offset(cx - armLen * 0.5f, cy - armThick * 0.5f),
        size = Size(armLen, armThick),
        cornerRadius = cr
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(cx - armThick * 0.5f, cy - armLen * 0.5f),
        size = Size(armThick, armLen),
        cornerRadius = cr
    )
}

private fun DrawScope.drawFlatButton(cx: Float, cy: Float, r: Float, color: Color, rimAlpha: Float = 0.25f) {
    drawCircle(color = color, radius = r, center = Offset(cx, cy))
    drawCircle(
        color = Color.White.copy(alpha = rimAlpha),
        radius = r * 0.85f,
        center = Offset(cx, cy),
        style = Stroke(width = (r * 0.18f).coerceAtLeast(0.8f))
    )
}

// =============================================================================
// NINTENDO HOME CONSOLES (Flat 2D Straight-On)
// =============================================================================

internal fun DrawScope.drawNes2D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    val x = ox + u * 0.08f
    val y = oy + u * 0.26f
    val w = u * 0.84f
    val upperH = u * 0.24f
    val lowerH = u * 0.22f

    // Lower darker-grey recessed plinth
    drawFlatChassis(
        x = x + u * 0.04f,
        y = y + upperH - u * 0.01f,
        w = w - u * 0.08f,
        h = lowerH + u * 0.01f,
        radius = u * 0.025f,
        topColor = Color(0xFF7B818E),
        bottomColor = Color(0xFF5D6370),
        p = p
    )

    // Upper overhanging classic light-grey toaster deck
    drawFlatChassis(
        x = x,
        y = y,
        w = w,
        h = upperH,
        radius = u * 0.03f,
        topColor = p.shellTop,
        bottomColor = p.shellFront,
        p = p
    )

    // Iconic matte-black vertical band down right third
    val bandX = x + w * 0.65f
    val bandW = w * 0.18f
    drawRect(
        color = Color(0xFF151820),
        topLeft = Offset(bandX, y + p.strokePx * 0.6f),
        size = Size(bandW, upperH + lowerH - p.strokePx * 1.2f)
    )
    // Crisp vent ribs in upper black band
    for (i in 0..3) {
        val ly = y + upperH * (0.20f + i * 0.18f)
        drawLine(
            color = Color(0xFF333946),
            start = Offset(bandX + bandW * 0.15f, ly),
            end = Offset(bandX + bandW * 0.85f, ly),
            strokeWidth = p.strokePx * 0.85f,
            cap = StrokeCap.Round
        )
    }

    // Front hinged cartridge flap + crimson Nintendo accent line
    val doorX = x + w * 0.06f
    val doorY = y + upperH * 0.18f
    val doorW = w * 0.54f
    val doorH = upperH * 0.64f
    drawRoundRect(
        color = Color(0xFF6B717E),
        topLeft = Offset(doorX, doorY),
        size = Size(doorW, doorH),
        cornerRadius = CornerRadius(u * 0.015f, u * 0.015f),
        style = Stroke(width = p.strokePx * 0.9f)
    )
    drawLine(
        color = p.primaryAccent,
        start = Offset(doorX + doorW * 0.08f, doorY + doorH * 0.68f),
        end = Offset(doorX + doorW * 0.52f, doorY + doorH * 0.68f),
        strokeWidth = p.strokePx * 1.35f,
        cap = StrokeCap.Round
    )

    // Lower plinth: Red square Power LED + POWER & RESET buttons + twin 7-pin ports
    val btnY = y + upperH + lowerH * 0.34f
    drawGlowingLed(x + w * 0.12f, btnY + lowerH * 0.16f, u * 0.016f, p.ledColor, p.isFocused)
    drawRoundRect(
        color = Color(0xFF2B2F3A),
        topLeft = Offset(x + w * 0.17f, btnY),
        size = Size(w * 0.13f, lowerH * 0.36f),
        cornerRadius = CornerRadius(u * 0.01f, u * 0.01f)
    )
    drawRoundRect(
        color = Color(0xFF2B2F3A),
        topLeft = Offset(x + w * 0.33f, btnY),
        size = Size(w * 0.13f, lowerH * 0.36f),
        cornerRadius = CornerRadius(u * 0.01f, u * 0.01f)
    )
    // Twin 7-pin sockets inside black band
    drawRoundRect(
        color = Color(0xFF2B313D),
        topLeft = Offset(bandX + bandW * 0.11f, y + upperH + lowerH * 0.22f),
        size = Size(bandW * 0.34f, lowerH * 0.56f),
        cornerRadius = CornerRadius(u * 0.01f, u * 0.01f)
    )
    drawRoundRect(
        color = Color(0xFF2B313D),
        topLeft = Offset(bandX + bandW * 0.55f, y + upperH + lowerH * 0.22f),
        size = Size(bandW * 0.34f, lowerH * 0.56f),
        cornerRadius = CornerRadius(u * 0.01f, u * 0.01f)
    )
}

internal fun DrawScope.drawFds2D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Lower crimson Famicom Disk System base
    val bx = ox + u * 0.10f
    val by = oy + u * 0.50f
    val bw = u * 0.80f
    val bh = u * 0.26f
    drawFlatChassis(bx, by, bw, bh, u * 0.03f, Color(0xFFC81E1E), Color(0xFF991B1B), p)
    drawRoundRect(
        color = Color(0xFF14161D),
        topLeft = Offset(bx + bw * 0.34f, by + bh * 0.30f),
        size = Size(bw * 0.54f, bh * 0.28f),
        cornerRadius = CornerRadius(u * 0.014f, u * 0.014f)
    )
    drawLine(
        color = p.secondaryAccent,
        start = Offset(bx + bw * 0.36f, by + bh * 0.24f),
        end = Offset(bx + bw * 0.86f, by + bh * 0.24f),
        strokeWidth = p.strokePx * 1.4f,
        cap = StrokeCap.Round
    )
    drawGlowingLed(bx + bw * 0.16f, by + bh * 0.48f, u * 0.018f, p.ledColor, p.isFocused)

    // Upper classic cream & maroon Famicom console
    val fx = ox + u * 0.16f
    val fy = oy + u * 0.24f
    val fw = u * 0.68f
    val fh = u * 0.24f
    drawFlatChassis(fx, fy, fw, fh, u * 0.03f, p.shellTop, p.shellFront, p)
    drawRoundRect(
        color = Color(0xFF991B1B),
        topLeft = Offset(fx + fw * 0.20f, fy + fh * 0.16f),
        size = Size(fw * 0.60f, fh * 0.24f),
        cornerRadius = CornerRadius(u * 0.015f, u * 0.015f)
    )
    drawRoundRect(
        color = Color(0xFF991B1B),
        topLeft = Offset(fx + fw * 0.36f, fy + fh * 0.52f),
        size = Size(fw * 0.28f, fh * 0.32f),
        cornerRadius = CornerRadius(u * 0.015f, u * 0.015f)
    )
}

internal fun DrawScope.drawSnes2D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // North American Boxy Grey & Purple SNES (Straight-On Front/Top Flat Vector)
    val x = ox + u * 0.08f
    val y = oy + u * 0.22f
    val w = u * 0.84f
    val h = u * 0.54f

    drawFlatChassis(x, y, w, h, u * 0.055f, p.shellTop, p.shellFront, p)

    // Raised slate-grey center deck band
    val ridgeX = x + w * 0.17f
    val ridgeW = w * 0.66f
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF959AA8), Color(0xFF7B808E)),
            startY = y + u * 0.02f,
            endY = y + h * 0.58f
        ),
        topLeft = Offset(ridgeX, y + u * 0.02f),
        size = Size(ridgeW, h * 0.56f),
        cornerRadius = CornerRadius(u * 0.035f, u * 0.035f)
    )
    // Cartridge slot door across slate center band
    drawRoundRect(
        color = Color(0xFF3E424D),
        topLeft = Offset(ridgeX + ridgeW * 0.10f, y + h * 0.14f),
        size = Size(ridgeW * 0.80f, h * 0.16f),
        cornerRadius = CornerRadius(u * 0.02f, u * 0.02f)
    )
    // Iconic deep NA purple Power & Reset switches on left + Lavender Eject center
    drawRoundRect(
        color = p.primaryAccent,
        topLeft = Offset(ridgeX + ridgeW * 0.08f, y + h * 0.36f),
        size = Size(ridgeW * 0.17f, h * 0.16f),
        cornerRadius = CornerRadius(u * 0.018f, u * 0.018f)
    )
    drawRoundRect(
        color = p.secondaryAccent,
        topLeft = Offset(ridgeX + ridgeW * 0.32f, y + h * 0.36f),
        size = Size(ridgeW * 0.36f, h * 0.14f),
        cornerRadius = CornerRadius(u * 0.018f, u * 0.018f)
    )
    drawRoundRect(
        color = p.primaryAccent,
        topLeft = Offset(ridgeX + ridgeW * 0.75f, y + h * 0.36f),
        size = Size(ridgeW * 0.17f, h * 0.16f),
        cornerRadius = CornerRadius(u * 0.018f, u * 0.018f)
    )

    // Lower front grey apron with red Power LED + twin NA SNES controller sockets
    val apronY = y + h * 0.66f
    val apronH = h * 0.26f
    drawRoundRect(
        color = Color(0xFF6B707D),
        topLeft = Offset(x + w * 0.12f, apronY),
        size = Size(w * 0.76f, apronH),
        cornerRadius = CornerRadius(u * 0.025f, u * 0.025f)
    )
    drawGlowingLed(x + w * 0.07f, apronY + apronH * 0.5f, u * 0.016f, p.ledColor, p.isFocused)
    // Twin rounded pill controller ports
    drawRoundRect(
        color = Color(0xFF23262F),
        topLeft = Offset(x + w * 0.18f, apronY + apronH * 0.22f),
        size = Size(w * 0.28f, apronH * 0.56f),
        cornerRadius = CornerRadius(apronH * 0.28f, apronH * 0.28f)
    )
    drawRoundRect(
        color = Color(0xFF23262F),
        topLeft = Offset(x + w * 0.54f, apronY + apronH * 0.22f),
        size = Size(w * 0.28f, apronH * 0.56f),
        cornerRadius = CornerRadius(apronH * 0.28f, apronH * 0.28f)
    )
}

internal fun DrawScope.drawN642D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette, withDd: Boolean = false) {
    val cx = ox + u * 0.50f
    val baseY = if (withDd) oy + u * 0.28f else oy + u * 0.34f
    val w = u * 0.84f
    val h = u * 0.34f

    if (withDd) {
        // Magnetic 64DD disk drive base docked underneath
        drawFlatChassis(
            x = cx - w * 0.44f,
            y = baseY + h * 0.78f,
            w = w * 0.88f,
            h = u * 0.17f,
            radius = u * 0.04f,
            topColor = Color(0xFF2B2F39),
            bottomColor = Color(0xFF171A21),
            p = p
        )
        drawRoundRect(
            color = Color(0xFF0A0C10),
            topLeft = Offset(cx - w * 0.28f, baseY + h * 0.98f),
            size = Size(w * 0.56f, u * 0.04f),
            cornerRadius = CornerRadius(u * 0.01f, u * 0.01f)
        )
    }

    // Iconic curved twin-lobe charcoal N64 body
    val bodyCr = CornerRadius(u * 0.15f, u * 0.15f)
    drawFlatChassis(cx - w * 0.5f, baseY, w, h, bodyCr.x, p.shellTop, p.shellFront, p)

    // Raised curved center cartridge bay dome
    val domeW = w * 0.48f
    val domeH = u * 0.16f
    drawFlatChassis(
        x = cx - domeW * 0.5f,
        y = baseY - domeH * 0.58f,
        w = domeW,
        h = domeH,
        radius = u * 0.075f,
        topColor = lerp(p.shellTop, Color.White, 0.08f),
        bottomColor = p.shellTop,
        p = p
    )
    // Cartridge slot cutout
    drawRoundRect(
        color = p.recess,
        topLeft = Offset(cx - domeW * 0.34f, baseY - domeH * 0.30f),
        size = Size(domeW * 0.68f, u * 0.042f),
        cornerRadius = CornerRadius(u * 0.015f, u * 0.015f)
    )

    // Signature 4-color N64 front badge + glowing red Power LED
    val badgeW = u * 0.085f
    val badgeH = u * 0.055f
    val badgeY = baseY + h * 0.20f
    drawRoundRect(color = Color(0xFF22C55E), topLeft = Offset(cx - badgeW * 0.5f, badgeY), size = Size(badgeW * 0.48f, badgeH * 0.48f), cornerRadius = CornerRadius(2f, 2f))
    drawRoundRect(color = Color(0xFF3B82F6), topLeft = Offset(cx + badgeW * 0.02f, badgeY), size = Size(badgeW * 0.48f, badgeH * 0.48f), cornerRadius = CornerRadius(2f, 2f))
    drawRoundRect(color = Color(0xFFFACC15), topLeft = Offset(cx - badgeW * 0.5f, badgeY + badgeH * 0.52f), size = Size(badgeW * 0.48f, badgeH * 0.48f), cornerRadius = CornerRadius(2f, 2f))
    drawRoundRect(color = Color(0xFFEF4444), topLeft = Offset(cx + badgeW * 0.02f, badgeY + badgeH * 0.52f), size = Size(badgeW * 0.48f, badgeH * 0.48f), cornerRadius = CornerRadius(2f, 2f))
    drawGlowingLed(cx, badgeY + badgeH + u * 0.036f, u * 0.015f, p.ledColor, p.isFocused)

    // 4 recessed curved controller ports along lower front edge
    val portY = baseY + h * 0.66f
    val portW = w * 0.13f
    val portH = h * 0.20f
    listOf(-0.32f, -0.11f, 0.11f, 0.32f).forEach { frac ->
        drawRoundRect(
            color = Color(0xFF14171F),
            topLeft = Offset(cx + w * frac - portW * 0.5f, portY),
            size = Size(portW, portH),
            cornerRadius = CornerRadius(portH * 0.45f, portH * 0.45f)
        )
    }
}

internal fun DrawScope.drawGameCube2D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    val cx = ox + u * 0.50f
    val s = u * 0.64f
    val x = cx - s * 0.5f
    val y = oy + u * 0.20f

    // Subtle top carrying handle arch peeking behind top edge
    drawRoundRect(
        color = p.shellSide,
        topLeft = Offset(cx - s * 0.26f, y - u * 0.05f),
        size = Size(s * 0.52f, u * 0.08f),
        cornerRadius = CornerRadius(u * 0.03f, u * 0.03f),
        style = Stroke(width = u * 0.032f)
    )

    // Iconic Indigo Purple Cube body
    drawFlatChassis(x, y, s, s, u * 0.06f, p.shellTop, p.shellFront, p)

    // Top orange glowing power LED + subtle disc lid seam
    drawLine(
        color = p.shellSide.copy(alpha = 0.65f),
        start = Offset(x + s * 0.04f, y + s * 0.24f),
        end = Offset(x + s * 0.96f, y + s * 0.24f),
        strokeWidth = p.strokePx * 1.1f
    )
    drawGlowingLed(cx, y + s * 0.12f, u * 0.020f, p.ledColor, p.isFocused)

    // Iconic light-grey controller & memory card faceplate
    val fpX = x + s * 0.09f
    val fpY = y + s * 0.33f
    val fpW = s * 0.82f
    val fpH = s * 0.56f
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFD5D9E3), Color(0xFFB5BAC7)),
            startY = fpY,
            endY = fpY + fpH
        ),
        topLeft = Offset(fpX, fpY),
        size = Size(fpW, fpH),
        cornerRadius = CornerRadius(u * 0.035f, u * 0.035f)
    )
    // Twin Slot A / Slot B memory card doors
    drawRoundRect(color = Color(0xFF8C92A2), topLeft = Offset(fpX + fpW * 0.09f, fpY + fpH * 0.14f), size = Size(fpW * 0.36f, fpH * 0.20f), cornerRadius = CornerRadius(u * 0.012f, u * 0.012f))
    drawRoundRect(color = Color(0xFF8C92A2), topLeft = Offset(fpX + fpW * 0.55f, fpY + fpH * 0.14f), size = Size(fpW * 0.36f, fpH * 0.20f), cornerRadius = CornerRadius(u * 0.012f, u * 0.012f))
    // 4 circular GameCube controller ports
    val portR = fpW * 0.088f
    val portCy = fpY + fpH * 0.66f
    listOf(0.16f, 0.386f, 0.613f, 0.84f).forEach { frac ->
        drawCircle(color = Color(0xFF1F232C), radius = portR, center = Offset(fpX + fpW * frac, portCy))
        drawCircle(color = Color(0xFF6B7280), radius = portR, center = Offset(fpX + fpW * frac, portCy), style = Stroke(width = p.strokePx * 0.7f))
    }
}

internal fun DrawScope.drawWii2D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Sleek vertical glossy white Wii tower + companion Wii Remote straight-on
    val tx = ox + u * 0.22f
    val ty = oy + u * 0.12f
    val tw = u * 0.34f
    val th = u * 0.74f

    // Brushed silver stand foot
    drawRoundRect(
        color = Color(0xFF64748B),
        topLeft = Offset(tx - u * 0.04f, ty + th - u * 0.03f),
        size = Size(tw + u * 0.08f, u * 0.06f),
        cornerRadius = CornerRadius(u * 0.02f, u * 0.02f)
    )
    drawFlatChassis(tx, ty, tw, th, u * 0.03f, p.shellTop, p.shellFront, p)

    // Glowing electric-blue vertical slot-loading optical drive
    val slotX = tx + tw * 0.72f
    drawLine(
        color = p.primaryAccent.copy(alpha = if (p.isFocused) 0.42f else 0.22f),
        start = Offset(slotX, ty + th * 0.12f),
        end = Offset(slotX, ty + th * 0.72f),
        strokeWidth = u * 0.045f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = p.primaryAccent,
        start = Offset(slotX, ty + th * 0.14f),
        end = Offset(slotX, ty + th * 0.70f),
        strokeWidth = u * 0.018f,
        cap = StrokeCap.Round
    )
    // Power/Reset/Eject circles + green Power LED
    drawGlowingLed(tx + tw * 0.28f, ty + th * 0.16f, u * 0.014f, p.ledColor, p.isFocused)
    drawCircle(color = Color(0xFF94A3B8), radius = u * 0.022f, center = Offset(tx + tw * 0.28f, ty + th * 0.26f))
    drawCircle(color = Color(0xFF94A3B8), radius = u * 0.022f, center = Offset(tx + tw * 0.28f, ty + th * 0.68f))

    // Slim white Wii Remote standing right beside tower
    val rx = ox + u * 0.64f
    val ry = oy + u * 0.20f
    val rw = u * 0.17f
    val rh = u * 0.64f
    drawFlatChassis(rx, ry, rw, rh, u * 0.035f, p.shellTop, p.shellFront, p)
    drawFlatDPad(rx + rw * 0.5f, ry + rh * 0.22f, rw * 0.56f, rw * 0.20f, Color(0xFFCBD5E1))
    drawCircle(color = Color(0xFFE2E8F0), radius = rw * 0.22f, center = Offset(rx + rw * 0.5f, ry + rh * 0.42f))
    drawCircle(color = Color(0xFF38BDF8), radius = rw * 0.11f, center = Offset(rx + rw * 0.5f, ry + rh * 0.56f))
    drawCircle(color = Color(0xFF94A3B8), radius = rw * 0.14f, center = Offset(rx + rw * 0.5f, ry + rh * 0.72f))
    drawCircle(color = Color(0xFF94A3B8), radius = rw * 0.14f, center = Offset(rx + rw * 0.5f, ry + rh * 0.84f))
}

internal fun DrawScope.drawWiiU2D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Iconic wide obsidian Wii U GamePad straight-on
    val x = ox + u * 0.06f
    val y = oy + u * 0.22f
    val w = u * 0.88f
    val h = u * 0.56f
    drawFlatChassis(x, y, w, h, u * 0.12f, p.shellTop, p.shellFront, p)

    // Centered 16:9 glowing gamepad touchscreen
    val sw = w * 0.52f
    val sh = h * 0.66f
    val sx = x + (w - sw) * 0.5f
    val sy = y + (h - sh) * 0.5f
    drawFlatScreen(sx, sy, sw, sh, u * 0.025f, p)

    // Symmetrical top thumbsticks, left D-pad, right ABXY, glowing blue Home LED
    drawCircle(color = Color(0xFF3A404D), radius = u * 0.052f, center = Offset(x + w * 0.12f, y + h * 0.30f))
    drawCircle(color = Color(0xFF3A404D), radius = u * 0.052f, center = Offset(x + w * 0.88f, y + h * 0.30f))
    drawFlatDPad(x + w * 0.12f, y + h * 0.64f, u * 0.11f, u * 0.036f, Color(0xFF474E5E))
    val ax = x + w * 0.88f
    val ay = y + h * 0.64f
    val br = u * 0.022f
    val bo = u * 0.044f
    drawFlatButton(ax, ay - bo, br, Color(0xFF474E5E))
    drawFlatButton(ax, ay + bo, br, Color(0xFF474E5E))
    drawFlatButton(ax - bo, ay, br, Color(0xFF474E5E))
    drawFlatButton(ax + bo, ay, br, Color(0xFF474E5E))
    drawGlowingLed(x + w * 0.50f, y + h * 0.90f, u * 0.014f, p.ledColor, p.isFocused)
}

internal fun DrawScope.drawSwitch2D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Unmistakable Nintendo Switch: Neon Blue Left Joy-Con + Glossy Tablet + Neon Red Right Joy-Con
    val x = ox + u * 0.05f
    val y = oy + u * 0.25f
    val w = u * 0.90f
    val h = u * 0.50f
    val jcW = w * 0.17f
    val jcCr = u * 0.11f

    // Neon Blue Left Joy-Con
    drawFlatChassis(x, y, jcW + u * 0.03f, h, jcCr, Color(0xFF00D2F2), Color(0xFF00A7C7), p)
    // Neon Red Right Joy-Con
    drawFlatChassis(x + w - jcW - u * 0.03f, y, jcW + u * 0.03f, h, jcCr, Color(0xFFFF5967), Color(0xFFE03344), p)
    // Matte-Black Center Tablet Frame
    val tabX = x + jcW
    val tabW = w - jcW * 2f
    drawFlatChassis(tabX, y, tabW, h, u * 0.022f, Color(0xFF222630), Color(0xFF12151C), p)
    // Luminous 16:9 Screen
    val pad = u * 0.038f
    drawFlatScreen(tabX + pad, y + pad, tabW - pad * 2f, h - pad * 2f, u * 0.016f, p)

    // Left Joy-Con stick + directional buttons
    val lcx = x + jcW * 0.52f
    drawCircle(color = Color(0xFF1A1D24), radius = u * 0.040f, center = Offset(lcx, y + h * 0.30f))
    val ldy = y + h * 0.64f
    val bo = u * 0.034f
    val br = u * 0.016f
    drawFlatButton(lcx, ldy - bo, br, Color(0xFF1A1D24))
    drawFlatButton(lcx, ldy + bo, br, Color(0xFF1A1D24))
    drawFlatButton(lcx - bo, ldy, br, Color(0xFF1A1D24))
    drawFlatButton(lcx + bo, ldy, br, Color(0xFF1A1D24))

    // Right Joy-Con ABXY + stick
    val rcx = x + w - jcW * 0.52f
    val rdy = y + h * 0.32f
    drawFlatButton(rcx, rdy - bo, br, Color(0xFF1A1D24))
    drawFlatButton(rcx, rdy + bo, br, Color(0xFF1A1D24))
    drawFlatButton(rcx - bo, rdy, br, Color(0xFF1A1D24))
    drawFlatButton(rcx + bo, rdy, br, Color(0xFF1A1D24))
    drawCircle(color = Color(0xFF1A1D24), radius = u * 0.040f, center = Offset(rcx, y + h * 0.64f))
}

// =============================================================================
// NINTENDO HANDHELDS (Flat 2D Straight-On)
// =============================================================================

internal fun DrawScope.drawGameBoy2D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Iconic DMG-01 Classic Putty-Grey Brick + Pea-Green LCD + Burgundy A/B
    val w = u * 0.54f
    val h = u * 0.84f
    val x = ox + (u - w) * 0.5f
    val y = oy + u * 0.08f
    drawFlatChassis(x, y, w, h, u * 0.06f, p.shellTop, p.shellFront, p)

    // Dark grey screen lens bezel
    val bzX = x + w * 0.10f
    val bzY = y + h * 0.09f
    val bzW = w * 0.80f
    val bzH = h * 0.39f
    drawRoundRect(
        color = Color(0xFF5A5E6B),
        topLeft = Offset(bzX, bzY),
        size = Size(bzW, bzH),
        cornerRadius = CornerRadius(u * 0.03f, u * 0.03f)
    )
    // Iconic magenta & indigo top bezel stripes + glowing red Battery LED
    drawLine(color = Color(0xFF9B1C4C), start = Offset(bzX + bzW * 0.08f, bzY + bzH * 0.09f), end = Offset(bzX + bzW * 0.92f, bzY + bzH * 0.09f), strokeWidth = p.strokePx * 0.8f)
    drawLine(color = Color(0xFF3B3363), start = Offset(bzX + bzW * 0.08f, bzY + bzH * 0.14f), end = Offset(bzX + bzW * 0.92f, bzY + bzH * 0.14f), strokeWidth = p.strokePx * 0.8f)
    drawGlowingLed(bzX + bzW * 0.09f, bzY + bzH * 0.48f, u * 0.013f, p.ledColor, p.isFocused)

    // Pea-green dot-matrix LCD
    drawFlatScreen(bzX + bzW * 0.18f, bzY + bzH * 0.22f, bzW * 0.66f, bzH * 0.64f, u * 0.012f, p)

    // Crisp black D-Pad left + Diagonal Magenta-Burgundy A & B buttons right
    drawFlatDPad(x + w * 0.27f, y + h * 0.65f, u * 0.15f, u * 0.048f, Color(0xFF1F222A))
    drawFlatButton(x + w * 0.66f, y + h * 0.69f, u * 0.044f, p.primaryAccent)
    drawFlatButton(x + w * 0.81f, y + h * 0.61f, u * 0.044f, p.primaryAccent)

    // Start & Select rubber pills
    drawRoundRect(color = Color(0xFF5A5E6B), topLeft = Offset(x + w * 0.34f, y + h * 0.83f), size = Size(w * 0.14f, u * 0.024f), cornerRadius = CornerRadius(u * 0.012f, u * 0.012f))
    drawRoundRect(color = Color(0xFF5A5E6B), topLeft = Offset(x + w * 0.52f, y + h * 0.83f), size = Size(w * 0.14f, u * 0.024f), cornerRadius = CornerRadius(u * 0.012f, u * 0.012f))
}

internal fun DrawScope.drawGameBoyColor2D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Atomic Grape Purple Game Boy Color straight-on
    val w = u * 0.52f
    val h = u * 0.84f
    val x = ox + (u - w) * 0.5f
    val y = oy + u * 0.08f
    drawFlatChassis(x, y, w, h, u * 0.075f, p.shellTop, p.shellFront, p)

    val bzX = x + w * 0.10f
    val bzY = y + h * 0.08f
    val bzW = w * 0.80f
    val bzH = h * 0.42f
    drawRoundRect(color = Color(0xFF181B22), topLeft = Offset(bzX, bzY), size = Size(bzW, bzH), cornerRadius = CornerRadius(u * 0.035f, u * 0.035f))
    drawGlowingLed(bzX + bzW * 0.09f, bzY + bzH * 0.42f, u * 0.013f, p.ledColor, p.isFocused)
    drawFlatScreen(bzX + bzW * 0.18f, bzY + bzH * 0.14f, bzW * 0.66f, bzH * 0.66f, u * 0.012f, p)

    // Rainbow COLOR dots along bottom of black screen bezel
    val dotY = bzY + bzH * 0.89f
    listOf(Color(0xFFEC4899), Color(0xFFA855F7), Color(0xFF22C55E), Color(0xFFFACC15), Color(0xFF38BDF8)).forEachIndexed { idx, col ->
        drawCircle(color = col, radius = u * 0.011f, center = Offset(bzX + bzW * (0.34f + idx * 0.08f), dotY))
    }

    drawFlatDPad(x + w * 0.27f, y + h * 0.66f, u * 0.14f, u * 0.045f, Color(0xFF1F222A))
    drawFlatButton(x + w * 0.66f, y + h * 0.70f, u * 0.040f, Color(0xFF1F222A))
    drawFlatButton(x + w * 0.81f, y + h * 0.62f, u * 0.040f, Color(0xFF1F222A))
    drawRoundRect(color = Color(0xFF2A2E39), topLeft = Offset(x + w * 0.34f, y + h * 0.84f), size = Size(w * 0.14f, u * 0.022f), cornerRadius = CornerRadius(u * 0.011f, u * 0.011f))
    drawRoundRect(color = Color(0xFF2A2E39), topLeft = Offset(x + w * 0.52f, y + h * 0.84f), size = Size(w * 0.14f, u * 0.022f), cornerRadius = CornerRadius(u * 0.011f, u * 0.011f))
}

internal fun DrawScope.drawGba2D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Original Horizontal Indigo Purple AGB-001 straight-on
    val x = ox + u * 0.06f
    val y = oy + u * 0.23f
    val w = u * 0.88f
    val h = u * 0.54f

    // Light-grey L & R shoulder bumpers peeking on top corners
    drawRoundRect(color = p.trimLight, topLeft = Offset(x + w * 0.05f, y - u * 0.03f), size = Size(w * 0.22f, u * 0.07f), cornerRadius = CornerRadius(u * 0.035f, u * 0.035f))
    drawRoundRect(color = p.trimLight, topLeft = Offset(x + w * 0.73f, y - u * 0.03f), size = Size(w * 0.22f, u * 0.07f), cornerRadius = CornerRadius(u * 0.035f, u * 0.035f))

    // Wide rounded Indigo Purple body
    drawFlatChassis(x, y, w, h, u * 0.18f, p.shellTop, p.shellFront, p)

    // Iconic dark charcoal screen lens + 3:2 reflective TFT screen
    val bzW = w * 0.50f
    val bzH = h * 0.74f
    val bzX = x + (w - bzW) * 0.5f
    val bzY = y + h * 0.12f
    drawRoundRect(color = Color(0xFF1A1D24), topLeft = Offset(bzX, bzY), size = Size(bzW, bzH), cornerRadius = CornerRadius(u * 0.05f, u * 0.05f))
    drawFlatScreen(bzX + bzW * 0.09f, bzY + bzH * 0.10f, bzW * 0.82f, bzH * 0.72f, u * 0.018f, p)
    drawGlowingLed(bzX + bzW + u * 0.035f, bzY + bzH * 0.16f, u * 0.015f, p.ledColor, p.isFocused)

    // Light-grey D-pad left & A/B buttons right
    drawFlatDPad(x + w * 0.135f, y + h * 0.42f, u * 0.13f, u * 0.044f, p.trimLight)
    drawFlatButton(x + w * 0.82f, y + h * 0.47f, u * 0.036f, p.trimLight)
    drawFlatButton(x + w * 0.90f, y + h * 0.37f, u * 0.036f, p.trimLight)
    // Start / Select dots below D-pad
    drawCircle(color = p.trimLight.copy(alpha = 0.75f), radius = u * 0.016f, center = Offset(x + w * 0.17f, y + h * 0.68f))
    drawCircle(color = p.trimLight.copy(alpha = 0.75f), radius = u * 0.016f, center = Offset(x + w * 0.17f, y + h * 0.78f))
}

internal fun DrawScope.drawNds2D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette, is3ds: Boolean = false) {
    // Open Dual-Screen Clamshell straight-on (DS Lite white / 3DS Aqua Blue)
    val w = u * 0.72f
    val halfH = u * 0.38f
    val x = ox + (u - w) * 0.5f
    val topY = oy + u * 0.09f
    val hingeH = u * 0.045f
    val botY = topY + halfH + hingeH

    // Upper lid
    drawFlatChassis(
        x = x,
        y = topY,
        w = w,
        h = halfH,
        radius = u * 0.055f,
        topColor = if (is3ds) Color(0xFF151922) else p.shellTop,
        bottomColor = if (is3ds) Color(0xFF0E1118) else p.shellFront,
        p = p,
        rimColor = if (is3ds) p.shellTop else p.outline
    )
    // Upper screen (wider 16:9 for 3DS, 4:3 for DS)
    val topScrW = if (is3ds) w * 0.72f else w * 0.56f
    val topScrH = halfH * 0.76f
    drawFlatScreen(x + (w - topScrW) * 0.5f, topY + (halfH - topScrH) * 0.5f, topScrW, topScrH, u * 0.016f, p)

    // Center hinge cylinder + glowing power LED
    drawRoundRect(
        color = lerp(p.shellFront, Color.Black, 0.25f),
        topLeft = Offset(x + u * 0.04f, topY + halfH),
        size = Size(w - u * 0.08f, hingeH),
        cornerRadius = CornerRadius(hingeH * 0.5f, hingeH * 0.5f)
    )
    drawGlowingLed(x + w * 0.88f, topY + halfH + hingeH * 0.5f, u * 0.013f, p.ledColor, p.isFocused)

    // Lower deck
    drawFlatChassis(x, botY, w, halfH, u * 0.055f, p.shellTop, p.shellFront, p)
    val botScrW = w * 0.52f
    val botScrH = halfH * 0.76f
    drawFlatScreen(x + (w - botScrW) * 0.5f, botY + (halfH - botScrH) * 0.5f, botScrW, botScrH, u * 0.016f, p)

    // Left controls (Circle Pad + D-Pad on 3DS, D-Pad on DS)
    if (is3ds) {
        drawCircle(color = p.trimLight, radius = u * 0.040f, center = Offset(x + w * 0.12f, botY + halfH * 0.34f))
        drawFlatDPad(x + w * 0.12f, botY + halfH * 0.72f, u * 0.085f, u * 0.028f, p.shellSide)
    } else {
        drawFlatDPad(x + w * 0.12f, botY + halfH * 0.48f, u * 0.11f, u * 0.036f, Color(0xFF94A3B8))
    }
    // Right ABXY diamond
    val rx = x + w * 0.88f
    val ry = botY + halfH * 0.48f
    val bo = u * 0.036f
    val br = u * 0.017f
    val btnCol = if (is3ds) Color(0xFF1F242D) else Color(0xFF94A3B8)
    drawFlatButton(rx, ry - bo, br, btnCol)
    drawFlatButton(rx, ry + bo, br, btnCol)
    drawFlatButton(rx - bo, ry, br, btnCol)
    drawFlatButton(rx + bo, ry, br, btnCol)
}

internal fun DrawScope.drawVirtualBoy2D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Crimson visor goggles on brushed silver bipod stand
    val cx = ox + u * 0.50f
    val vx = ox + u * 0.14f
    val vy = oy + u * 0.16f
    val vw = u * 0.72f
    val vh = u * 0.34f
    // Bipod legs
    drawLine(color = p.trimLight, start = Offset(cx - u * 0.05f, vy + vh), end = Offset(cx - u * 0.24f, oy + u * 0.86f), strokeWidth = u * 0.045f, cap = StrokeCap.Round)
    drawLine(color = p.trimLight, start = Offset(cx + u * 0.05f, vy + vh), end = Offset(cx + u * 0.24f, oy + u * 0.86f), strokeWidth = u * 0.045f, cap = StrokeCap.Round)
    drawLine(color = p.trimDark, start = Offset(cx - u * 0.28f, oy + u * 0.86f), end = Offset(cx + u * 0.28f, oy + u * 0.86f), strokeWidth = u * 0.032f, cap = StrokeCap.Round)
    // Crimson goggle housing + dark neoprene lens hood
    drawFlatChassis(vx, vy, vw, vh, u * 0.07f, p.shellTop, p.shellFront, p)
    drawRoundRect(color = Color(0xFF121318), topLeft = Offset(vx + vw * 0.12f, vy + vh * 0.22f), size = Size(vw * 0.76f, vh * 0.56f), cornerRadius = CornerRadius(u * 0.04f, u * 0.04f))
    // Glowing crimson twin stereo lenses
    drawCircle(color = p.screenGlow.copy(alpha = 0.85f), radius = u * 0.055f, center = Offset(cx - vw * 0.18f, vy + vh * 0.50f))
    drawCircle(color = p.screenGlow.copy(alpha = 0.85f), radius = u * 0.055f, center = Offset(cx + vw * 0.18f, vy + vh * 0.50f))
}

internal fun DrawScope.drawPokeMini2D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    val w = u * 0.54f
    val h = u * 0.76f
    val x = ox + (u - w) * 0.5f
    val y = oy + u * 0.12f
    drawFlatChassis(x, y, w, h, u * 0.11f, p.shellTop, p.shellFront, p)
    drawRoundRect(color = p.trimLight, topLeft = Offset(x + w * 0.14f, y + h * 0.12f), size = Size(w * 0.72f, h * 0.36f), cornerRadius = CornerRadius(u * 0.04f, u * 0.04f))
    drawFlatScreen(x + w * 0.20f, y + h * 0.17f, w * 0.60f, h * 0.26f, u * 0.02f, p)
    drawFlatDPad(x + w * 0.28f, y + h * 0.70f, u * 0.14f, u * 0.044f, p.trimLight)
    drawFlatButton(x + w * 0.70f, y + h * 0.68f, u * 0.040f, p.trimLight)
    drawFlatButton(x + w * 0.80f, y + h * 0.78f, u * 0.036f, p.trimLight)
}

// =============================================================================
// SONY PLAYSTATION FAMILY (Flat 2D Straight-On)
// =============================================================================

internal fun DrawScope.drawPs12D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Classic Cool-Grey PlayStation 1 Top-Front Flat Silhouette
    val x = ox + u * 0.09f
    val y = oy + u * 0.19f
    val w = u * 0.82f
    val h = u * 0.60f
    drawFlatChassis(x, y, w, h, u * 0.045f, p.shellTop, p.shellFront, p)

    // Large centered circular CD lid
    val cx = x + w * 0.50f
    val lidCy = y + h * 0.44f
    val lidR = h * 0.33f
    drawCircle(color = lerp(p.shellFront, Color.White, 0.10f), radius = lidR, center = Offset(cx, lidCy))
    drawCircle(color = Color(0xFF6B7280), radius = lidR, center = Offset(cx, lidCy), style = Stroke(width = p.strokePx * 1.1f))
    drawCircle(color = Color(0xFF94A3B8), radius = lidR * 0.26f, center = Offset(cx, lidCy))

    // Left circular Power & Reset buttons + Green LED; Right circular Open button
    drawFlatButton(x + w * 0.14f, y + h * 0.56f, u * 0.042f, Color(0xFF9BA1AE))
    drawGlowingLed(x + w * 0.14f, y + h * 0.26f, u * 0.015f, p.ledColor, p.isFocused)
    drawFlatButton(x + w * 0.86f, y + h * 0.56f, u * 0.042f, Color(0xFF9BA1AE))

    // Twin front Memory Card & Controller port bays along bottom edge
    drawRoundRect(color = Color(0xFF3E4451), topLeft = Offset(x + w * 0.14f, y + h * 0.83f), size = Size(w * 0.28f, h * 0.10f), cornerRadius = CornerRadius(u * 0.012f, u * 0.012f))
    drawRoundRect(color = Color(0xFF3E4451), topLeft = Offset(x + w * 0.58f, y + h * 0.83f), size = Size(w * 0.28f, h * 0.10f), cornerRadius = CornerRadius(u * 0.012f, u * 0.012f))
}

internal fun DrawScope.drawPs22D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Iconic Matte-Black Ribbed Launch PS2 Monolith straight-on
    val x = ox + u * 0.08f
    val y = oy + u * 0.28f
    val w = u * 0.84f
    val upperH = u * 0.22f
    val lowerH = u * 0.20f

    // Recessed lower tier
    drawFlatChassis(x + u * 0.05f, y + upperH, w - u * 0.05f, lowerH, u * 0.018f, Color(0xFF1A1D24), Color(0xFF0E1015), p)
    // Upper matte-black ribbed monolith
    drawFlatChassis(x, y, w, upperH, u * 0.02f, p.shellTop, p.shellFront, p)

    // Iconic horizontal front vent ribs on left 60%
    for (i in 0..3) {
        val ly = y + upperH * (0.20f + i * 0.20f)
        drawLine(
            color = Color(0xFF0C0E13),
            start = Offset(x + w * 0.05f, ly),
            end = Offset(x + w * 0.54f, ly),
            strokeWidth = p.strokePx * 1.1f,
            cap = StrokeCap.Round
        )
    }

    // Iconic PlayStation 2 Electric-Blue vertical badge accent + DVD tray + Green/Blue LEDs
    drawRoundRect(
        color = p.primaryAccent,
        topLeft = Offset(x + w * 0.58f, y + upperH * 0.16f),
        size = Size(w * 0.045f, upperH * 0.68f),
        cornerRadius = CornerRadius(u * 0.008f, u * 0.008f)
    )
    drawRoundRect(
        color = Color(0xFF0D1016),
        topLeft = Offset(x + w * 0.66f, y + upperH * 0.26f),
        size = Size(w * 0.28f, upperH * 0.44f),
        cornerRadius = CornerRadius(u * 0.01f, u * 0.01f)
    )
    drawGlowingLed(x + w * 0.90f, y + upperH + lowerH * 0.34f, u * 0.014f, p.ledColor, p.isFocused)
    drawGlowingLed(x + w * 0.90f, y + upperH + lowerH * 0.68f, u * 0.014f, p.primaryAccent, p.isFocused)

    // Twin front controller/memory card slots on lower tier
    drawRoundRect(color = Color(0xFF282D38), topLeft = Offset(x + w * 0.14f, y + upperH + lowerH * 0.28f), size = Size(w * 0.24f, lowerH * 0.44f), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))
    drawRoundRect(color = Color(0xFF282D38), topLeft = Offset(x + w * 0.44f, y + upperH + lowerH * 0.28f), size = Size(w * 0.24f, lowerH * 0.44f), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))
}

internal fun DrawScope.drawPs32D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Glossy Piano-Black Curved Fat PS3 with Brushed Chrome Trim Strip
    val x = ox + u * 0.08f
    val y = oy + u * 0.26f
    val w = u * 0.84f
    val h = u * 0.44f

    // Smooth arched glossy dome top
    val domePath = Path().apply {
        moveTo(x, y + h * 0.42f)
        quadraticTo(x + w * 0.50f, y - h * 0.10f, x + w, y + h * 0.42f)
        lineTo(x + w, y + h)
        lineTo(x, y + h)
        close()
    }
    drawPath(
        domePath,
        brush = Brush.verticalGradient(listOf(Color(0xFF343945), Color(0xFF14171E), Color(0xFF0A0C10)), startY = y, endY = y + h)
    )
    drawPath(domePath, color = p.outline, style = Stroke(width = p.strokePx))

    // Signature brushed chrome horizontal trim bar + slot-loading disc slit
    val trimY = y + h * 0.56f
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(Color(0xFF94A3B8), Color(0xFFF1F5F9), Color(0xFF94A3B8))),
        topLeft = Offset(x + w * 0.04f, trimY),
        size = Size(w * 0.92f, h * 0.14f),
        cornerRadius = CornerRadius(u * 0.015f, u * 0.015f)
    )
    drawLine(
        color = Color(0xFF0A0C10),
        start = Offset(x + w * 0.12f, trimY + h * 0.07f),
        end = Offset(x + w * 0.62f, trimY + h * 0.07f),
        strokeWidth = p.strokePx * 1.3f,
        cap = StrokeCap.Round
    )
    drawGlowingLed(x + w * 0.78f, y + h * 0.84f, u * 0.014f, p.ledColor, p.isFocused)
    drawGlowingLed(x + w * 0.88f, y + h * 0.84f, u * 0.014f, p.primaryAccent, p.isFocused)
}

internal fun DrawScope.drawPs42D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Sleek Jet-Black Two-Tier PS4 Slab with Signature Glowing Blue Light Bar
    val x = ox + u * 0.07f
    val y = oy + u * 0.30f
    val w = u * 0.86f
    val h = u * 0.36f
    val midY = y + h * 0.48f

    drawFlatChassis(x, y, w, h, u * 0.025f, p.shellTop, p.shellFront, p)
    // Recessed horizontal split groove
    drawRect(color = Color(0xFF07080B), topLeft = Offset(x, midY - u * 0.016f), size = Size(w, u * 0.032f))
    // Glowing electric-blue light bar across right two-thirds
    drawLine(
        color = p.primaryAccent.copy(alpha = if (p.isFocused) 0.45f else 0.24f),
        start = Offset(x + w * 0.30f, midY),
        end = Offset(x + w * 0.94f, midY),
        strokeWidth = u * 0.042f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = p.primaryAccent,
        start = Offset(x + w * 0.32f, midY),
        end = Offset(x + w * 0.92f, midY),
        strokeWidth = u * 0.016f,
        cap = StrokeCap.Round
    )
}

internal fun DrawScope.drawPs52D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Tall Iconic White Dual-Collar PlayStation 5 with Glowing Blue V-Core
    val cx = ox + u * 0.50f
    val y = oy + u * 0.10f
    val h = u * 0.80f
    val coreW = u * 0.22f

    // Glossy black center core monolith
    drawFlatChassis(cx - coreW * 0.5f, y + u * 0.04f, coreW, h - u * 0.04f, u * 0.04f, Color(0xFF222732), Color(0xFF0D1016), p)

    // Left curved white flaring faceplate wing
    val leftWing = Path().apply {
        moveTo(cx - coreW * 0.46f, y + u * 0.02f)
        quadraticTo(cx - u * 0.26f, y + h * 0.18f, cx - u * 0.21f, y + h * 0.55f)
        lineTo(cx - u * 0.18f, y + h)
        lineTo(cx - coreW * 0.42f, y + h)
        close()
    }
    // Right curved white flaring faceplate wing
    val rightWing = Path().apply {
        moveTo(cx + coreW * 0.46f, y + u * 0.02f)
        quadraticTo(cx + u * 0.26f, y + h * 0.18f, cx + u * 0.21f, y + h * 0.55f)
        lineTo(cx + u * 0.18f, y + h)
        lineTo(cx + coreW * 0.42f, y + h)
        close()
    }
    val whiteBrush = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFE2E8F0)), startY = y, endY = y + h)
    drawPath(leftWing, brush = whiteBrush)
    drawPath(rightWing, brush = whiteBrush)
    drawPath(leftWing, color = Color(0xFF94A3B8), style = Stroke(width = p.strokePx * 0.85f))
    drawPath(rightWing, color = Color(0xFF94A3B8), style = Stroke(width = p.strokePx * 0.85f))

    // Glowing PlayStation-Blue twin inner collar LED strips
    drawLine(color = p.primaryAccent, start = Offset(cx - coreW * 0.42f, y + u * 0.08f), end = Offset(cx - coreW * 0.42f, y + h * 0.46f), strokeWidth = p.strokePx * 1.5f, cap = StrokeCap.Round)
    drawLine(color = p.primaryAccent, start = Offset(cx + coreW * 0.42f, y + u * 0.08f), end = Offset(cx + coreW * 0.42f, y + h * 0.46f), strokeWidth = p.strokePx * 1.5f, cap = StrokeCap.Round)
}

internal fun DrawScope.drawPsp2D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette, isVita: Boolean = false) {
    // Sleek Piano-Black Widescreen Pill Handheld (PSP / PS Vita)
    val x = ox + u * 0.05f
    val y = oy + u * 0.27f
    val w = u * 0.90f
    val h = u * 0.46f
    drawFlatChassis(
        x = x,
        y = y,
        w = w,
        h = h,
        radius = h * 0.48f,
        topColor = p.shellTop,
        bottomColor = p.shellFront,
        p = p,
        rimColor = if (isVita) Color(0xFFCBD5E1) else p.outline
    )
    // Wide glowing 16:9 widescreen OLED/LCD
    val sw = w * 0.54f
    val sh = h * 0.68f
    drawFlatScreen(x + (w - sw) * 0.5f, y + (h - sh) * 0.5f, sw, sh, u * 0.02f, p)

    // Left D-pad & analog nub/stick
    drawFlatDPad(x + w * 0.13f, y + h * (if (isVita) 0.34f else 0.40f), u * 0.11f, u * 0.034f, Color(0xFF3E4452))
    drawCircle(color = Color(0xFF2B303B), radius = u * 0.036f, center = Offset(x + w * 0.13f, y + h * 0.72f))

    // Right PlayStation face buttons (+ second thumbstick on PS Vita)
    val rx = x + w * 0.87f
    val ry = y + h * (if (isVita) 0.34f else 0.48f)
    val bo = u * 0.038f
    val br = u * 0.017f
    drawFlatButton(rx, ry - bo, br, Color(0xFF34D399)) // Triangle green
    drawFlatButton(rx + bo, ry, br, Color(0xFFFB7185)) // Circle red
    drawFlatButton(rx, ry + bo, br, Color(0xFF38BDF8)) // Cross blue
    drawFlatButton(rx - bo, ry, br, Color(0xFFE879F9)) // Square pink
    if (isVita) {
        drawCircle(color = Color(0xFF2B303B), radius = u * 0.036f, center = Offset(rx, y + h * 0.72f))
    }
    drawGlowingLed(x + w * 0.93f, y + h * 0.62f, u * 0.012f, p.ledColor, p.isFocused)
}

// =============================================================================
// SEGA FAMILY (Flat 2D Straight-On)
// =============================================================================

internal fun DrawScope.drawGenesis2D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Matte-Black Sega Genesis Model 1 Flat Straight-On Elevation
    val x = ox + u * 0.07f
    val y = oy + u * 0.22f
    val w = u * 0.86f
    val h = u * 0.54f
    drawFlatChassis(x, y, w, h, u * 0.055f, p.shellTop, p.shellFront, p)

    // Left vent bars + crimson volume slider
    for (i in 0..3) {
        val ly = y + h * (0.16f + i * 0.08f)
        drawLine(color = p.recess, start = Offset(x + w * 0.08f, ly), end = Offset(x + w * 0.26f, ly), strokeWidth = p.strokePx, cap = StrokeCap.Round)
    }
    drawLine(color = p.primaryAccent, start = Offset(x + w * 0.14f, y + h * 0.56f), end = Offset(x + w * 0.14f, y + h * 0.78f), strokeWidth = p.strokePx * 1.8f, cap = StrokeCap.Round)

    // Iconic giant raised circular ring + cartridge slot + crimson/white trim arc
    val ringCx = x + w * 0.58f
    val ringCy = y + h * 0.48f
    val ringR = h * 0.38f
    drawCircle(color = Color(0xFF262A34), radius = ringR, center = Offset(ringCx, ringCy))
    drawCircle(color = Color(0xFF474E5E), radius = ringR, center = Offset(ringCx, ringCy), style = Stroke(width = p.strokePx * 1.1f))
    drawArc(
        color = Color(0xFFE2E8F0).copy(alpha = 0.75f),
        startAngle = 210f,
        sweepAngle = 120f,
        useCenter = false,
        topLeft = Offset(ringCx - ringR * 0.84f, ringCy - ringR * 0.84f),
        size = Size(ringR * 1.68f, ringR * 1.68f),
        style = Stroke(width = p.strokePx * 1.1f, cap = StrokeCap.Round)
    )
    drawRoundRect(
        color = p.recess,
        topLeft = Offset(ringCx - ringR * 0.62f, ringCy - u * 0.030f),
        size = Size(ringR * 1.24f, u * 0.060f),
        cornerRadius = CornerRadius(u * 0.015f, u * 0.015f)
    )
    drawGlowingLed(x + w * 0.30f, y + h * 0.72f, u * 0.015f, p.ledColor, p.isFocused)
    drawRoundRect(color = Color(0xFFE2E8F0), topLeft = Offset(x + w * 0.23f, y + h * 0.78f), size = Size(w * 0.08f, u * 0.032f), cornerRadius = CornerRadius(u * 0.012f, u * 0.012f))
}

internal fun DrawScope.drawSegaCd2D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    val x = ox + u * 0.06f
    val y = oy + u * 0.26f
    val w = u * 0.88f
    val h = u * 0.46f
    // Left Genesis 2 + Right Sega CD Sidecar unified flat chassis
    drawFlatChassis(x, y, w * 0.46f, h, u * 0.045f, p.shellTop, p.shellFront, p)
    drawFlatChassis(x + w * 0.44f, y + u * 0.03f, w * 0.56f, h - u * 0.03f, u * 0.045f, Color(0xFF20242E), Color(0xFF12151C), p)
    // Cartridge slot left
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.08f, y + h * 0.34f), size = Size(w * 0.30f, u * 0.055f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
    drawFlatButton(x + w * 0.14f, y + h * 0.72f, u * 0.028f, p.primaryAccent)
    // Circular CD lid right + glowing emerald Access LED
    val cdCx = x + w * 0.73f
    val cdCy = y + h * 0.50f
    drawCircle(color = Color(0xFF2A303D), radius = h * 0.34f, center = Offset(cdCx, cdCy))
    drawCircle(color = p.outline, radius = h * 0.34f, center = Offset(cdCx, cdCy), style = Stroke(width = p.strokePx))
    drawGlowingLed(x + w * 0.90f, y + h * 0.80f, u * 0.015f, p.ledColor, p.isFocused)
}

internal fun DrawScope.drawSega32x2D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Lower Genesis base + Bulbous 32X Mushroom Booster Tower on top
    val bx = ox + u * 0.08f
    val by = oy + u * 0.50f
    val bw = u * 0.84f
    val bh = u * 0.28f
    drawFlatChassis(bx, by, bw, bh, u * 0.045f, p.shellTop, p.shellFront, p)
    drawGlowingLed(bx + bw * 0.18f, by + bh * 0.50f, u * 0.014f, p.ledColor, p.isFocused)

    // Stem + Bulbous 32X Booster Crown
    drawRect(color = Color(0xFF151820), topLeft = Offset(ox + u * 0.36f, oy + u * 0.38f), size = Size(u * 0.28f, u * 0.14f))
    drawFlatChassis(ox + u * 0.20f, oy + u * 0.16f, u * 0.60f, u * 0.26f, u * 0.11f, Color(0xFF333845), Color(0xFF1C2029), p)
    drawRoundRect(color = p.recess, topLeft = Offset(ox + u * 0.31f, oy + u * 0.22f), size = Size(u * 0.38f, u * 0.055f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
    drawLine(color = Color(0xFFF97316), start = Offset(ox + u * 0.34f, oy + u * 0.34f), end = Offset(ox + u * 0.66f, oy + u * 0.34f), strokeWidth = p.strokePx * 1.8f, cap = StrokeCap.Round)
}

internal fun DrawScope.drawSaturn2D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    val x = ox + u * 0.08f
    val y = oy + u * 0.22f
    val w = u * 0.84f
    val h = u * 0.54f
    drawFlatChassis(x, y, w, h, u * 0.05f, p.shellTop, p.shellFront, p)
    // Iconic sculpted left & right wing seams
    drawLine(color = p.recess, start = Offset(x + w * 0.20f, y + u * 0.02f), end = Offset(x + w * 0.20f, y + h - u * 0.02f), strokeWidth = p.strokePx * 1.2f)
    drawLine(color = p.recess, start = Offset(x + w * 0.80f, y + u * 0.02f), end = Offset(x + w * 0.80f, y + h - u * 0.02f), strokeWidth = p.strokePx * 1.2f)
    // Centered circular CD lid
    val cx = x + w * 0.50f
    val cy = y + h * 0.48f
    drawCircle(color = Color(0xFF2B303C), radius = h * 0.34f, center = Offset(cx, cy))
    drawCircle(color = p.outline, radius = h * 0.34f, center = Offset(cx, cy), style = Stroke(width = p.strokePx))
    // Oval Power button + Green LED
    drawOval(color = p.primaryAccent, topLeft = Offset(x + w * 0.06f, y + h * 0.64f), size = Size(w * 0.09f, h * 0.14f))
    drawGlowingLed(x + w * 0.105f, y + h * 0.44f, u * 0.015f, p.ledColor, p.isFocused)
}

internal fun DrawScope.drawDreamcast2D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Crisp White Sega Dreamcast Square Front-Top Elevation
    val s = u * 0.70f
    val x = ox + (u - s) * 0.5f
    val y = oy + u * 0.14f
    drawFlatChassis(x, y, s, s, u * 0.06f, p.shellTop, p.shellFront, p)

    // Centered circular GD-ROM lid
    val cx = x + s * 0.50f
    val lidCy = y + s * 0.42f
    val lidR = s * 0.30f
    drawCircle(color = Color(0xFFF8FAFC), radius = lidR, center = Offset(cx, lidCy))
    drawCircle(color = Color(0xFFCBD5E1), radius = lidR, center = Offset(cx, lidCy), style = Stroke(width = p.strokePx * 1.1f))
    // Subtle iconic orange swirl arc inside lid
    drawArc(
        color = p.primaryAccent,
        startAngle = 30f,
        sweepAngle = 260f,
        useCenter = false,
        topLeft = Offset(cx - lidR * 0.30f, lidCy - lidR * 0.30f),
        size = Size(lidR * 0.60f, lidR * 0.60f),
        style = Stroke(width = p.strokePx * 1.4f, cap = StrokeCap.Round)
    )

    // Unmistakable Glowing Orange Triangle Power LED + Twin Oval Power/Open Buttons
    val triY = y + s * 0.78f
    val tri = Path().apply {
        moveTo(cx, triY + u * 0.025f)
        lineTo(cx - u * 0.036f, triY - u * 0.032f)
        lineTo(cx + u * 0.036f, triY - u * 0.032f)
        close()
    }
    drawPath(tri, color = p.primaryAccent)
    drawGlowingLed(cx, triY - u * 0.010f, u * 0.012f, p.ledColor, p.isFocused)
    drawOval(color = Color(0xFFCBD5E1), topLeft = Offset(x + s * 0.09f, y + s * 0.60f), size = Size(s * 0.14f, s * 0.10f))
    drawOval(color = Color(0xFFCBD5E1), topLeft = Offset(x + s * 0.77f, y + s * 0.60f), size = Size(s * 0.14f, s * 0.10f))

    // Grey lower apron with 4 controller sockets
    val apY = y + s * 0.85f
    val apH = s * 0.12f
    drawRoundRect(color = Color(0xFF94A3B8), topLeft = Offset(x + s * 0.08f, apY), size = Size(s * 0.84f, apH), cornerRadius = CornerRadius(u * 0.016f, u * 0.016f))
    listOf(0.20f, 0.40f, 0.60f, 0.80f).forEach { frac ->
        drawRoundRect(color = Color(0xFF282E3A), topLeft = Offset(x + s * frac - u * 0.032f, apY + apH * 0.25f), size = Size(u * 0.064f, apH * 0.50f), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))
    }
}

internal fun DrawScope.drawMasterSystem2D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    val x = ox + u * 0.07f
    val y = oy + u * 0.26f
    val w = u * 0.86f
    val h = u * 0.44f
    drawFlatChassis(x, y, w, h, u * 0.035f, p.shellTop, p.shellFront, p)
    // Classic 80s crimson geometric stripes + cartridge slot
    drawLine(color = p.primaryAccent, start = Offset(x + w * 0.46f, y + h * 0.24f), end = Offset(x + w * 0.93f, y + h * 0.24f), strokeWidth = p.strokePx * 1.8f)
    drawLine(color = p.primaryAccent, start = Offset(x + w * 0.46f, y + h * 0.76f), end = Offset(x + w * 0.93f, y + h * 0.76f), strokeWidth = p.strokePx * 1.5f)
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.08f, y + h * 0.26f), size = Size(w * 0.32f, h * 0.26f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
    drawGlowingLed(x + w * 0.52f, y + h * 0.52f, u * 0.015f, p.ledColor, p.isFocused)
}

internal fun DrawScope.drawGameGear2D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    val x = ox + u * 0.06f
    val y = oy + u * 0.23f
    val w = u * 0.88f
    val h = u * 0.54f
    drawFlatChassis(x, y, w, h, u * 0.20f, p.shellTop, p.shellFront, p)

    // Backlit 4:3 color LCD
    val sw = w * 0.44f
    val sh = h * 0.62f
    val sx = x + (w - sw) * 0.5f
    val sy = y + h * 0.14f
    drawRoundRect(color = Color(0xFF14171F), topLeft = Offset(sx - u * 0.025f, sy - u * 0.025f), size = Size(sw + u * 0.05f, sh + u * 0.05f), cornerRadius = CornerRadius(u * 0.03f, u * 0.03f))
    drawFlatScreen(sx, sy, sw, sh, u * 0.016f, p)

    // Iconic RGB Game Gear color stripes beneath screen
    val stripeY = sy + sh + u * 0.048f
    drawLine(color = Color(0xFFEF4444), start = Offset(sx + sw * 0.24f, stripeY), end = Offset(sx + sw * 0.40f, stripeY), strokeWidth = p.strokePx * 2.0f, cap = StrokeCap.Round)
    drawLine(color = Color(0xFF22C55E), start = Offset(sx + sw * 0.44f, stripeY), end = Offset(sx + sw * 0.60f, stripeY), strokeWidth = p.strokePx * 2.0f, cap = StrokeCap.Round)
    drawLine(color = Color(0xFF3B82F6), start = Offset(sx + sw * 0.64f, stripeY), end = Offset(sx + sw * 0.80f, stripeY), strokeWidth = p.strokePx * 2.0f, cap = StrokeCap.Round)

    drawFlatDPad(x + w * 0.15f, y + h * 0.52f, u * 0.13f, u * 0.044f, Color(0xFF151820))
    drawOval(color = Color(0xFF2563EB), topLeft = Offset(x + w * 0.78f, y + h * 0.24f), size = Size(u * 0.09f, u * 0.045f))
    drawFlatButton(x + w * 0.79f, y + h * 0.58f, u * 0.038f, Color(0xFF151820))
    drawFlatButton(x + w * 0.89f, y + h * 0.48f, u * 0.038f, Color(0xFF151820))
}

// =============================================================================
// MICROSOFT XBOX FAMILY (Flat 2D Straight-On)
// =============================================================================

internal fun DrawScope.drawXbox2D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Matte-Black Original Xbox with Bold X-Grooves & Glowing Emerald Jewel
    val x = ox + u * 0.07f
    val y = oy + u * 0.22f
    val w = u * 0.86f
    val h = u * 0.54f
    drawFlatChassis(x, y, w, h, u * 0.05f, p.shellTop, p.shellFront, p)

    // Bold diagonal X contours across face
    drawLine(color = Color(0xFF0E1015), start = Offset(x + w * 0.06f, y + h * 0.08f), end = Offset(x + w * 0.94f, y + h * 0.92f), strokeWidth = u * 0.055f, cap = StrokeCap.Round)
    drawLine(color = Color(0xFF0E1015), start = Offset(x + w * 0.94f, y + h * 0.08f), end = Offset(x + w * 0.06f, y + h * 0.92f), strokeWidth = u * 0.055f, cap = StrokeCap.Round)

    // Iconic glowing emerald-green circular Xbox jewel center
    val cx = x + w * 0.50f
    val cy = y + h * 0.50f
    drawCircle(color = p.ledColor.copy(alpha = if (p.isFocused) 0.42f else 0.22f), radius = u * 0.145f, center = Offset(cx, cy))
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFF4ADE80), Color(0xFF15803D), Color(0xFF052E16)), center = Offset(cx, cy), radius = u * 0.105f),
        radius = u * 0.105f,
        center = Offset(cx, cy)
    )
    // Silver X inside jewel
    drawLine(color = Color(0xFFE2E8F0), start = Offset(cx - u * 0.048f, cy - u * 0.048f), end = Offset(cx + u * 0.048f, cy + u * 0.048f), strokeWidth = p.strokePx * 1.4f, cap = StrokeCap.Round)
    drawLine(color = Color(0xFFE2E8F0), start = Offset(cx + u * 0.048f, cy - u * 0.048f), end = Offset(cx - u * 0.048f, cy + u * 0.048f), strokeWidth = p.strokePx * 1.4f, cap = StrokeCap.Round)
}

internal fun DrawScope.drawXbox3602D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Sleek Concave Pearl-White Vertical Xbox 360 Tower + Glowing Green Ring of Light
    val w = u * 0.38f
    val h = u * 0.78f
    val x = ox + (u - w) * 0.5f
    val y = oy + u * 0.11f
    val tower = Path().apply {
        moveTo(x, y)
        lineTo(x + w, y)
        quadraticTo(x + w * 0.90f, y + h * 0.50f, x + w, y + h)
        lineTo(x, y + h)
        quadraticTo(x + w * 0.10f, y + h * 0.50f, x, y)
        close()
    }
    drawPath(tower, brush = Brush.verticalGradient(listOf(p.shellTop, p.shellFront), startY = y, endY = y + h))
    drawPath(tower, color = p.outline, style = Stroke(width = p.strokePx))

    // Chrome disc tray bezel
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(Color(0xFF94A3B8), Color(0xFFF8FAFC), Color(0xFF94A3B8))),
        topLeft = Offset(x + w * 0.18f, y + h * 0.10f),
        size = Size(w * 0.64f, h * 0.08f),
        cornerRadius = CornerRadius(u * 0.015f, u * 0.015f)
    )
    // Unmistakable Glowing Green Ring of Light power button
    val cx = x + w * 0.50f
    val ringY = y + h * 0.42f
    drawCircle(color = p.ledColor.copy(alpha = if (p.isFocused) 0.42f else 0.22f), radius = u * 0.095f, center = Offset(cx, ringY))
    drawCircle(color = Color(0xFFE2E8F0), radius = u * 0.055f, center = Offset(cx, ringY))
    drawCircle(color = p.ledColor, radius = u * 0.068f, center = Offset(cx, ringY), style = Stroke(width = p.strokePx * 2.0f))
    // Memory card slots lower
    drawRoundRect(color = Color(0xFF94A3B8), topLeft = Offset(x + w * 0.22f, y + h * 0.66f), size = Size(w * 0.56f, h * 0.055f), cornerRadius = CornerRadius(u * 0.012f, u * 0.012f))
    drawRoundRect(color = Color(0xFF94A3B8), topLeft = Offset(x + w * 0.22f, y + h * 0.75f), size = Size(w * 0.56f, h * 0.055f), cornerRadius = CornerRadius(u * 0.012f, u * 0.012f))
}

// =============================================================================
// ATARI, SNK, NEC, BANDAI, ARCADE & COMPUTERS (Flat 2D Straight-On)
// =============================================================================

internal fun DrawScope.drawAtari26002D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    val x = ox + u * 0.07f
    val y = oy + u * 0.24f
    val w = u * 0.86f
    val h = u * 0.50f
    drawFlatChassis(x, y, w, h, u * 0.04f, Color(0xFF23262E), Color(0xFF13151A), p)
    // Horizontal ribbed upper section + cartridge slot
    for (i in 0..3) {
        val ly = y + h * (0.14f + i * 0.11f)
        drawLine(color = Color(0xFF3A3F4B), start = Offset(x + w * 0.06f, ly), end = Offset(x + w * 0.94f, ly), strokeWidth = p.strokePx * 0.9f)
    }
    drawRoundRect(color = Color(0xFF0A0C10), topLeft = Offset(x + w * 0.30f, y + h * 0.20f), size = Size(w * 0.40f, h * 0.20f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
    // Warm Walnut Woodgrain Front Panel!
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(Color(0xFF78350F), Color(0xFFB45309), Color(0xFF78350F))),
        topLeft = Offset(x + w * 0.03f, y + h * 0.62f),
        size = Size(w * 0.94f, h * 0.33f),
        cornerRadius = CornerRadius(u * 0.025f, u * 0.025f)
    )
    // 4 Chrome toggle switches
    listOf(0.16f, 0.28f, 0.72f, 0.84f).forEach { frac ->
        drawRoundRect(color = Color(0xFFE2E8F0), topLeft = Offset(x + w * frac - u * 0.016f, y + h * 0.46f), size = Size(u * 0.032f, h * 0.14f), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))
    }
}

internal fun DrawScope.drawAtariModern2D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette, isJaguar: Boolean = false, withCd: Boolean = false) {
    val x = ox + u * 0.08f
    val y = oy + u * (if (withCd) 0.32f else 0.26f)
    val w = u * 0.84f
    val h = u * 0.46f
    drawFlatChassis(x, y, w, h, u * (if (isJaguar) 0.14f else 0.045f), p.shellTop, p.shellFront, p)
    if (withCd) {
        drawFlatChassis(ox + u * 0.28f, oy + u * 0.14f, u * 0.44f, u * 0.22f, u * 0.09f, Color(0xFF282D37), Color(0xFF151820), p)
        drawCircle(color = Color(0xFF1F242E), radius = u * 0.075f, center = Offset(ox + u * 0.50f, oy + u * 0.25f))
    }
    if (!isJaguar) {
        // Brushed aluminum strip + Atari rainbow accent bar
        drawRect(color = Color(0xFFCBD5E1), topLeft = Offset(x + w * 0.04f, y + h * 0.46f), size = Size(w * 0.92f, h * 0.14f))
        drawLine(color = p.primaryAccent, start = Offset(x + w * 0.08f, y + h * 0.66f), end = Offset(x + w * 0.92f, y + h * 0.66f), strokeWidth = p.strokePx * 1.8f)
    } else {
        drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.26f, y + h * 0.24f), size = Size(w * 0.48f, h * 0.20f), cornerRadius = CornerRadius(u * 0.02f, u * 0.02f))
        drawGlowingLed(x + w * 0.50f, y + h * 0.72f, u * 0.018f, p.ledColor, p.isFocused)
    }
}

internal fun DrawScope.drawAtariLynx2D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    val x = ox + u * 0.05f
    val y = oy + u * 0.28f
    val w = u * 0.90f
    val h = u * 0.44f
    drawFlatChassis(x, y, w, h, u * 0.09f, p.shellTop, p.shellFront, p)
    val sw = w * 0.44f
    val sh = h * 0.62f
    drawFlatScreen(x + (w - sw) * 0.5f, y + (h - sh) * 0.5f, sw, sh, u * 0.018f, p)
    drawFlatDPad(x + w * 0.14f, y + h * 0.52f, u * 0.12f, u * 0.040f, Color(0xFF14171F))
    drawFlatButton(x + w * 0.80f, y + h * 0.42f, u * 0.032f, Color(0xFF14171F))
    drawFlatButton(x + w * 0.89f, y + h * 0.58f, u * 0.032f, Color(0xFF14171F))
    drawGlowingLed(x + w * 0.24f, y + h * 0.24f, u * 0.013f, p.ledColor, p.isFocused)
}

internal fun DrawScope.drawNeoGeo2D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette, isCd: Boolean = false) {
    val x = ox + u * 0.08f
    val y = oy + u * 0.24f
    val w = u * 0.84f
    val h = u * 0.50f
    drawFlatChassis(x, y, w, h, u * 0.05f, p.shellTop, p.shellFront, p)
    if (isCd) {
        drawCircle(color = Color(0xFF282D38), radius = h * 0.34f, center = Offset(x + w * 0.50f, y + h * 0.44f))
        drawCircle(color = p.primaryAccent, radius = h * 0.34f, center = Offset(x + w * 0.50f, y + h * 0.44f), style = Stroke(width = p.strokePx))
    } else {
        drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.22f, y + h * 0.22f), size = Size(w * 0.56f, h * 0.20f), cornerRadius = CornerRadius(u * 0.02f, u * 0.02f))
    }
    // Signature SNK Neo Geo Gold accent bar
    drawLine(
        color = p.primaryAccent,
        start = Offset(x + w * 0.14f, y + h * 0.72f),
        end = Offset(x + w * 0.86f, y + h * 0.72f),
        strokeWidth = p.strokePx * 2.0f,
        cap = StrokeCap.Round
    )
    drawGlowingLed(x + w * 0.18f, y + h * 0.85f, u * 0.014f, p.ledColor, p.isFocused)
}

internal fun DrawScope.drawNeoGeoPocket2D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    val x = ox + u * 0.07f
    val y = oy + u * 0.24f
    val w = u * 0.86f
    val h = u * 0.52f
    drawFlatChassis(x, y, w, h, u * 0.12f, p.shellTop, p.shellFront, p)
    val sw = w * 0.44f
    val sh = h * 0.66f
    drawRoundRect(color = Color(0xFF14171F), topLeft = Offset(x + (w - sw) * 0.5f - u * 0.025f, y + (h - sh) * 0.5f - u * 0.02f), size = Size(sw + u * 0.05f, sh + u * 0.04f), cornerRadius = CornerRadius(u * 0.028f, u * 0.028f))
    drawFlatScreen(x + (w - sw) * 0.5f, y + (h - sh) * 0.5f, sw, sh, u * 0.015f, p)
    // Iconic clicky micro-stick left + A/B right
    drawCircle(color = Color(0xFF1F242E), radius = u * 0.062f, center = Offset(x + w * 0.14f, y + h * 0.52f))
    drawCircle(color = Color(0xFF64748B), radius = u * 0.036f, center = Offset(x + w * 0.14f, y + h * 0.52f))
    drawFlatButton(x + w * 0.80f, y + h * 0.56f, u * 0.038f, p.primaryAccent)
    drawFlatButton(x + w * 0.90f, y + h * 0.44f, u * 0.038f, p.secondaryAccent)
}

internal fun DrawScope.drawWonderSwan2D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    val x = ox + u * 0.06f
    val y = oy + u * 0.25f
    val w = u * 0.88f
    val h = u * 0.50f
    drawFlatChassis(x, y, w, h, u * 0.10f, p.shellTop, p.shellFront, p)
    val sw = w * 0.48f
    val sh = h * 0.64f
    drawFlatScreen(x + w * 0.28f, y + (h - sh) * 0.5f, sw, sh, u * 0.016f, p)
    // Twin 4-way X/Y clusters on left + A/B on right
    drawFlatDPad(x + w * 0.14f, y + h * 0.34f, u * 0.095f, u * 0.030f, Color(0xFF1C2029))
    drawFlatDPad(x + w * 0.14f, y + h * 0.68f, u * 0.095f, u * 0.030f, Color(0xFF1C2029))
    drawFlatButton(x + w * 0.86f, y + h * 0.42f, u * 0.034f, p.primaryAccent)
    drawFlatButton(x + w * 0.86f, y + h * 0.64f, u * 0.034f, p.secondaryAccent)
}

internal fun DrawScope.drawPcEngine2D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette, isCd: Boolean = false) {
    val x = ox + u * 0.12f
    val y = oy + u * 0.22f
    val w = u * 0.76f
    val h = u * 0.56f
    drawFlatChassis(x, y, w, h, u * 0.045f, p.shellTop, p.shellFront, p)
    // Vibrant orange/crimson HuCard slot + CD lid if TG-CD
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.16f, y + h * 0.24f), size = Size(w * 0.68f, h * 0.12f), cornerRadius = CornerRadius(u * 0.012f, u * 0.012f))
    if (isCd) {
        drawCircle(color = Color(0xFF2B303C), radius = h * 0.22f, center = Offset(x + w * 0.50f, y + h * 0.66f))
        drawCircle(color = p.primaryAccent, radius = h * 0.22f, center = Offset(x + w * 0.50f, y + h * 0.66f), style = Stroke(width = p.strokePx))
    } else {
        drawLine(color = p.primaryAccent, start = Offset(x + w * 0.18f, y + h * 0.66f), end = Offset(x + w * 0.82f, y + h * 0.66f), strokeWidth = p.strokePx * 2.2f, cap = StrokeCap.Round)
    }
    drawGlowingLed(x + w * 0.20f, y + h * 0.82f, u * 0.015f, p.ledColor, p.isFocused)
}

internal fun DrawScope.drawArcade2D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette, isCandyCab: Boolean = false) {
    // Straight-On Classic Upright Arcade / Japanese Candy Cab
    val w = u * 0.62f
    val h = u * 0.84f
    val x = ox + (u - w) * 0.5f
    val y = oy + u * 0.08f
    drawFlatChassis(
        x = x,
        y = y,
        w = w,
        h = h,
        radius = u * (if (isCandyCab) 0.10f else 0.04f),
        topColor = if (isCandyCab) Color(0xFFF8FAFC) else p.shellTop,
        bottomColor = if (isCandyCab) Color(0xFFE2E8F0) else p.shellFront,
        p = p
    )
    // Illuminated Marquee header
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(p.primaryAccent, p.secondaryAccent)),
        topLeft = Offset(x + w * 0.09f, y + h * 0.055f),
        size = Size(w * 0.82f, h * 0.11f),
        cornerRadius = CornerRadius(u * 0.02f, u * 0.02f)
    )
    // Recessed 4:3 CRT Monitor
    drawRoundRect(color = Color(0xFF0E1118), topLeft = Offset(x + w * 0.10f, y + h * 0.20f), size = Size(w * 0.80f, h * 0.34f), cornerRadius = CornerRadius(u * 0.03f, u * 0.03f))
    drawFlatScreen(x + w * 0.15f, y + h * 0.23f, w * 0.70f, h * 0.28f, u * 0.025f, p)

    // Control deck shelf with ball-top joystick & colored buttons
    val deckY = y + h * 0.58f
    drawRoundRect(
        color = if (isCandyCab) Color(0xFF22C55E) else Color(0xFF272C38),
        topLeft = Offset(x + w * 0.05f, deckY),
        size = Size(w * 0.90f, h * 0.11f),
        cornerRadius = CornerRadius(u * 0.02f, u * 0.02f)
    )
    drawCircle(color = Color(0xFFEF4444), radius = u * 0.030f, center = Offset(x + w * 0.26f, deckY + h * 0.045f))
    drawFlatButton(x + w * 0.56f, deckY + h * 0.055f, u * 0.020f, Color(0xFF38BDF8))
    drawFlatButton(x + w * 0.68f, deckY + h * 0.055f, u * 0.020f, Color(0xFFFACC15))
    drawFlatButton(x + w * 0.80f, deckY + h * 0.055f, u * 0.020f, Color(0xFFEC4899))

    // Twin illuminated red coin return slots
    drawRoundRect(color = Color(0xFF14171F), topLeft = Offset(x + w * 0.26f, y + h * 0.75f), size = Size(w * 0.48f, h * 0.18f), cornerRadius = CornerRadius(u * 0.02f, u * 0.02f))
    drawRoundRect(color = Color(0xFFEF4444), topLeft = Offset(x + w * 0.36f, y + h * 0.79f), size = Size(w * 0.10f, h * 0.07f), cornerRadius = CornerRadius(2f, 2f))
    drawRoundRect(color = Color(0xFFEF4444), topLeft = Offset(x + w * 0.54f, y + h * 0.79f), size = Size(w * 0.10f, h * 0.07f), cornerRadius = CornerRadius(2f, 2f))
}

internal fun DrawScope.drawClassicConsole2D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    val x = ox + u * 0.08f
    val y = oy + u * 0.26f
    val w = u * 0.84f
    val h = u * 0.46f
    drawFlatChassis(x, y, w, h, u * 0.045f, p.shellTop, p.shellFront, p)
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.16f, y + h * 0.24f), size = Size(w * 0.68f, h * 0.20f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
    drawLine(color = p.primaryAccent, start = Offset(x + w * 0.12f, y + h * 0.66f), end = Offset(x + w * 0.88f, y + h * 0.66f), strokeWidth = p.strokePx * 1.8f, cap = StrokeCap.Round)
    drawGlowingLed(x + w * 0.18f, y + h * 0.82f, u * 0.015f, p.ledColor, p.isFocused)
}

internal fun DrawScope.drawVectrex2D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    val w = u * 0.62f
    val h = u * 0.82f
    val x = ox + (u - w) * 0.5f
    val y = oy + u * 0.09f
    drawFlatChassis(x, y, w, h, u * 0.06f, p.shellTop, p.shellFront, p)
    // Tall portrait vector CRT + crisp glowing vector grid star
    val sx = x + w * 0.14f
    val sy = y + h * 0.10f
    val sw = w * 0.72f
    val sh = h * 0.56f
    drawFlatScreen(sx, sy, sw, sh, u * 0.035f, p)
    val cx = sx + sw * 0.5f
    val cy = sy + sh * 0.5f
    drawLine(color = p.screenGlow, start = Offset(cx, sy + sh * 0.18f), end = Offset(cx, sy + sh * 0.82f), strokeWidth = p.strokePx)
    drawLine(color = p.screenGlow, start = Offset(sx + sw * 0.18f, cy), end = Offset(sx + sw * 0.82f, cy), strokeWidth = p.strokePx)
    // Lower docked controller bay
    drawRoundRect(color = Color(0xFF14171F), topLeft = Offset(x + w * 0.14f, y + h * 0.74f), size = Size(w * 0.72f, h * 0.16f), cornerRadius = CornerRadius(u * 0.02f, u * 0.02f))
}

internal fun DrawScope.drawDesktopPc2D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Classic straight-on CRT monitor over horizontal desktop box + keyboard
    val mx = ox + u * 0.18f
    val my = oy + u * 0.10f
    val mw = u * 0.64f
    val mh = u * 0.44f
    drawFlatChassis(mx, my, mw, mh, u * 0.045f, p.shellTop, p.shellFront, p)
    drawFlatScreen(mx + mw * 0.10f, my + mh * 0.12f, mw * 0.80f, mh * 0.72f, u * 0.025f, p)
    // Desktop horizontal tower box
    val bx = ox + u * 0.12f
    val by = oy + u * 0.58f
    val bw = u * 0.76f
    val bh = u * 0.24f
    drawFlatChassis(bx, by, bw, bh, u * 0.03f, p.shellTop, p.shellFront, p)
    drawRoundRect(color = Color(0xFF1E222B), topLeft = Offset(bx + bw * 0.52f, by + bh * 0.30f), size = Size(bw * 0.36f, bh * 0.24f), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))
    drawGlowingLed(bx + bw * 0.14f, by + bh * 0.50f, u * 0.016f, p.ledColor, p.isFocused)
}

internal fun DrawScope.drawHomeComputer2D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Classic retro wedge home computer (C64 / Amiga / MSX / ZX) with crisp key matrix
    val x = ox + u * 0.07f
    val y = oy + u * 0.24f
    val w = u * 0.86f
    val h = u * 0.50f
    drawFlatChassis(x, y, w, h, u * 0.045f, p.shellTop, p.shellFront, p)
    // Rainbow / accent badge stripe top-right
    drawLine(color = p.primaryAccent, start = Offset(x + w * 0.62f, y + h * 0.14f), end = Offset(x + w * 0.90f, y + h * 0.14f), strokeWidth = p.strokePx * 2.0f, cap = StrokeCap.Round)
    drawGlowingLed(x + w * 0.12f, y + h * 0.14f, u * 0.015f, p.ledColor, p.isFocused)
    // Clean 4-row keyboard keycap grid
    val kx = x + w * 0.08f
    val ky = y + h * 0.28f
    val kw = w * 0.84f
    val kh = h * 0.58f
    drawRoundRect(color = Color(0xFF1F232C), topLeft = Offset(kx, ky), size = Size(kw, kh), cornerRadius = CornerRadius(u * 0.02f, u * 0.02f))
    for (row in 0..3) {
        val ry = ky + kh * (0.10f + row * 0.22f)
        val cols = if (row == 3) 4 else 8
        for (col in 0 until cols) {
            val cellW = (kw * 0.88f) / cols
            drawRoundRect(
                color = Color(0xFF474E5E),
                topLeft = Offset(kx + kw * 0.06f + col * cellW + 1.5f, ry),
                size = Size(cellW - 3f, kh * 0.15f),
                cornerRadius = CornerRadius(2f, 2f)
            )
        }
    }
}

internal fun DrawScope.drawFantasyConsole2D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Vibrant compact square-screen fantasy console (PICO-8 / TIC-80)
    val w = u * 0.60f
    val h = u * 0.80f
    val x = ox + (u - w) * 0.5f
    val y = oy + u * 0.10f
    drawFlatChassis(x, y, w, h, u * 0.07f, p.shellTop, p.shellFront, p)
    val sw = w * 0.76f
    drawFlatScreen(x + (w - sw) * 0.5f, y + h * 0.09f, sw, sw * 0.82f, u * 0.025f, p)
    drawFlatDPad(x + w * 0.27f, y + h * 0.76f, u * 0.14f, u * 0.044f, Color(0xFF1A1D24))
    drawFlatButton(x + w * 0.68f, y + h * 0.79f, u * 0.040f, Color(0xFFFF004D))
    drawFlatButton(x + w * 0.82f, y + h * 0.71f, u * 0.040f, Color(0xFF29ADFF))
}
