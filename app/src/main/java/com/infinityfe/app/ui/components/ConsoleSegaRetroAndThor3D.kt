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

// =============================================================================
// SEGA FAMILY (Angled 3/4 3D Hardware + Paired Signature Controllers)
// =============================================================================

internal fun DrawScope.drawGenesisModel13D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Unmistakable Matte-Black Sega Genesis Model 1 with Raised Circular Ring, Crimson/White Trim & Curved Pad
    drawStudioFloorShadow(ox + u * 0.49f, oy + u * 0.85f, u * 0.44f, u * 0.08f, alpha = 0.56f)

    val fx = ox + u * 0.05f
    val fy = oy + u * 0.42f
    val fw = u * 0.72f
    val fh = u * 0.16f
    val dx = u * 0.14f
    val dy = u * 0.24f

    draw3DExtrudedDeck(frontX = fx, frontY = fy, frontW = fw, frontH = fh, depthX = dx, depthY = dy, p = p)

    // Left Rear Vent Slats + Red-Accented Headphone Volume Slider
    drawVentSlats(fx + fw * 0.06f + dx * 0.55f, fy - dy * 0.86f, fw * 0.22f, dy * 0.34f, 4, true, p.recess, p.strokePx * 0.8f, skewX = dx * 0.22f)
    drawLine(color = p.primaryAccent, start = Offset(fx + fw * 0.11f + dx * 0.22f, fy - dy * 0.46f), end = Offset(fx + fw * 0.09f + dx * 0.08f, fy - dy * 0.14f), strokeWidth = p.strokePx * 1.4f, cap = StrokeCap.Round)

    // Iconic Giant Raised Circular Ring on Right-Center Top Deck ("HIGH DEFINITION GRAPHICS")
    val ringCx = fx + fw * 0.57f + dx * 0.48f
    val ringCy = fy - dy * 0.50f
    draw3DDiscLid(ringCx, ringCy, rx = u * 0.20f, ry = u * 0.105f, p = p)
    // White & Crimson Arc Accent Along Upper Rim of Ring
    drawArc(
        color = p.secondaryAccent.copy(alpha = 0.78f),
        startAngle = 205f,
        sweepAngle = 130f,
        useCenter = false,
        topLeft = Offset(ringCx - u * 0.175f, ringCy - u * 0.09f),
        size = Size(u * 0.35f, u * 0.18f),
        style = Stroke(width = p.strokePx * 0.9f)
    )
    // Cartridge Slot Cutting Across Center of Circular Ring + White Reset Button + Red Power LED
    drawRoundRect(
        color = p.recess,
        topLeft = Offset(ringCx - u * 0.13f, ringCy - u * 0.025f),
        size = Size(u * 0.26f, u * 0.052f),
        cornerRadius = CornerRadius(u * 0.012f, u * 0.012f)
    )
    drawGlowingLed(fx + fw * 0.30f + dx * 0.18f, fy - dy * 0.18f, u * 0.011f, p.ledColor, p.isFocused)
    drawOval(color = Color(0xFFE2E8F0), topLeft = Offset(fx + fw * 0.21f + dx * 0.12f, fy - dy * 0.18f), size = Size(u * 0.052f, u * 0.028f))

    // Paired Foreground Sega Genesis Curved 3/6-Button Pad
    drawGenesisController3D(x = ox + u * 0.50f, y = oy + u * 0.58f, w = u * 0.44f, h = u * 0.27f, p = p)
}

internal fun DrawScope.drawSegaCd3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    drawStudioFloorShadow(ox + u * 0.49f, oy + u * 0.85f, u * 0.45f, u * 0.08f, alpha = 0.56f)

    // Right Sega CD Model 2 Side-Car 3/4 Deck
    draw3DExtrudedDeck(
        frontX = ox + u * 0.36f,
        frontY = oy + u * 0.43f,
        frontW = u * 0.44f,
        frontH = u * 0.14f,
        depthX = u * 0.12f,
        depthY = u * 0.20f,
        p = p,
        topColorOverride = Color(0xFF20242D)
    )
    draw3DDiscLid(ox + u * 0.64f, oy + u * 0.33f, rx = u * 0.15f, ry = u * 0.082f, p = p)
    drawGlowingLed(ox + u * 0.72f, oy + u * 0.49f, u * 0.011f, p.ledColor, p.isFocused)

    // Left Docked Genesis Model 2 Deck
    draw3DExtrudedDeck(
        frontX = ox + u * 0.05f,
        frontY = oy + u * 0.41f,
        frontW = u * 0.35f,
        frontH = u * 0.16f,
        depthX = u * 0.11f,
        depthY = u * 0.21f,
        p = p
    )
    drawRoundRect(color = p.recess, topLeft = Offset(ox + u * 0.16f, oy + u * 0.28f), size = Size(u * 0.22f, u * 0.052f), cornerRadius = CornerRadius(u * 0.012f, u * 0.012f))
    draw3DButtonCap(ox + u * 0.14f, oy + u * 0.37f, u * 0.020f, p.primaryAccent)

    drawGenesisController3D(x = ox + u * 0.50f, y = oy + u * 0.59f, w = u * 0.43f, h = u * 0.26f, p = p)
}

internal fun DrawScope.drawSega32x3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    drawStudioFloorShadow(ox + u * 0.49f, oy + u * 0.85f, u * 0.44f, u * 0.08f, alpha = 0.56f)

    // Lower Genesis Deck
    draw3DExtrudedDeck(
        frontX = ox + u * 0.06f,
        frontY = oy + u * 0.48f,
        frontW = u * 0.70f,
        frontH = u * 0.15f,
        depthX = u * 0.13f,
        depthY = u * 0.18f,
        p = p
    )
    // Iconic Bulbous 32X "Mushroom" Booster Tower Plugged Into Top Cartridge Slot!
    drawRoundRect(color = Color(0xFF171A21), topLeft = Offset(ox + u * 0.33f, oy + u * 0.30f), size = Size(u * 0.26f, u * 0.12f), cornerRadius = CornerRadius(u * 0.02f, u * 0.02f))
    val domeCr = CornerRadius(u * 0.09f, u * 0.09f)
    drawRoundRect(color = p.shellSide, topLeft = Offset(ox + u * 0.24f, oy + u * 0.14f), size = Size(u * 0.46f, u * 0.20f), cornerRadius = domeCr)
    drawRoundRect(brush = p.topDeckBrush(oy + u * 0.13f, oy + u * 0.33f), topLeft = Offset(ox + u * 0.21f, oy + u * 0.13f), size = Size(u * 0.46f, u * 0.20f), cornerRadius = domeCr)
    drawRoundRect(color = p.outline, topLeft = Offset(ox + u * 0.21f, oy + u * 0.13f), size = Size(u * 0.46f, u * 0.20f), cornerRadius = domeCr, style = Stroke(width = p.strokePx * 0.9f))
    drawRoundRect(color = p.recess, topLeft = Offset(ox + u * 0.30f, oy + u * 0.18f), size = Size(u * 0.28f, u * 0.052f), cornerRadius = CornerRadius(u * 0.012f, u * 0.012f))
    drawLine(color = Color(0xFFF97316), start = Offset(ox + u * 0.35f, oy + u * 0.28f), end = Offset(ox + u * 0.53f, oy + u * 0.28f), strokeWidth = p.strokePx * 1.4f, cap = StrokeCap.Round)

    drawGenesisController3D(x = ox + u * 0.50f, y = oy + u * 0.60f, w = u * 0.43f, h = u * 0.26f, p = p)
}

internal fun DrawScope.drawSaturn3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    drawStudioFloorShadow(ox + u * 0.49f, oy + u * 0.85f, u * 0.44f, u * 0.08f, alpha = 0.56f)

    val fx = ox + u * 0.06f
    val fy = oy + u * 0.43f
    val fw = u * 0.72f
    val fh = u * 0.16f
    val dx = u * 0.14f
    val dy = u * 0.24f

    draw3DExtrudedDeck(frontX = fx, frontY = fy, frontW = fw, frontH = fh, depthX = dx, depthY = dy, p = p)
    // Flanking Saturn Wing Seams + Rear Cartridge Slot + Central Oval CD Lid
    drawLine(color = p.recess, start = Offset(fx + fw * 0.21f + dx, fy - dy), end = Offset(fx + fw * 0.21f, fy), strokeWidth = p.strokePx * 1.1f)
    drawLine(color = p.recess, start = Offset(fx + fw * 0.79f + dx, fy - dy), end = Offset(fx + fw * 0.79f, fy), strokeWidth = p.strokePx * 1.1f)
    draw3DDiscLid(fx + fw * 0.50f + dx * 0.45f, fy - dy * 0.46f, rx = u * 0.175f, ry = u * 0.095f, p = p)
    // Oval Power & Reset Buttons + Green Access LED + Twin Front Ports
    drawOval(color = p.primaryAccent, topLeft = Offset(fx + fw * 0.07f + dx * 0.18f, fy - dy * 0.34f), size = Size(u * 0.065f, u * 0.038f))
    drawGlowingLed(fx + fw * 0.11f + dx * 0.35f, fy - dy * 0.52f, u * 0.010f, p.ledColor, p.isFocused)
    drawRoundRect(color = p.recess, topLeft = Offset(fx + fw * 0.18f, fy + fh * 0.28f), size = Size(fw * 0.22f, fh * 0.46f), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))
    drawRoundRect(color = p.recess, topLeft = Offset(fx + fw * 0.52f, fy + fh * 0.28f), size = Size(fw * 0.22f, fh * 0.46f), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))

    drawGenesisController3D(x = ox + u * 0.50f, y = oy + u * 0.58f, w = u * 0.44f, h = u * 0.27f, p = p, saturnStyle = true)
}

internal fun DrawScope.drawDreamcast3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Unmistakable Crisp White Sega Dreamcast in 3/4 3D: GD-ROM Lid, Glowing Orange Triangle LED, 4 Ports + VMU Controller
    drawStudioFloorShadow(ox + u * 0.48f, oy + u * 0.85f, u * 0.44f, u * 0.08f, alpha = 0.52f)

    val fx = ox + u * 0.07f
    val fy = oy + u * 0.42f
    val fw = u * 0.64f
    val fh = u * 0.17f
    val dx = u * 0.16f
    val dy = u * 0.25f

    draw3DExtrudedDeck(frontX = fx, frontY = fy, frontW = fw, frontH = fh, depthX = dx, depthY = dy, p = p)
    draw3DDiscLid(fx + fw * 0.50f + dx * 0.50f, fy - dy * 0.52f, rx = u * 0.20f, ry = u * 0.11f, p = p)

    // Signature Dreamcast Orange Triangle Power LED + Twin Oval Power/Open Buttons!
    val triCx = fx + fw * 0.50f + dx * 0.12f
    val triY = fy - dy * 0.10f
    val tri = Path().apply {
        moveTo(triCx, triY + u * 0.012f)
        lineTo(triCx - u * 0.028f, triY - u * 0.032f)
        lineTo(triCx + u * 0.028f, triY - u * 0.032f)
        close()
    }
    drawPath(tri, color = p.primaryAccent)
    drawGlowingLed(triCx, triY - u * 0.012f, u * 0.010f, p.ledColor, p.isFocused)
    drawOval(color = Color(0xFFB4BCCB), topLeft = Offset(fx + fw * 0.09f + dx * 0.16f, fy - dy * 0.28f), size = Size(u * 0.075f, u * 0.042f))
    drawOval(color = Color(0xFFB4BCCB), topLeft = Offset(fx + fw * 0.78f + dx * 0.16f, fy - dy * 0.28f), size = Size(u * 0.075f, u * 0.042f))

    // Grey Front Apron with 4 Controller Ports
    drawRoundRect(color = Color(0xFF9EA6B5), topLeft = Offset(fx + fw * 0.08f, fy + fh * 0.22f), size = Size(fw * 0.84f, fh * 0.58f), cornerRadius = CornerRadius(u * 0.012f, u * 0.012f))
    listOf(0.18f, 0.38f, 0.58f, 0.78f).forEach { frac ->
        drawRoundRect(color = Color(0xFF282D38), topLeft = Offset(fx + fw * frac, fy + fh * 0.36f), size = Size(u * 0.055f, fh * 0.30f), cornerRadius = CornerRadius(u * 0.008f, u * 0.008f))
    }

    // Paired Foreground White Dreamcast Controller with VMU LCD Window
    drawDreamcastController3D(x = ox + u * 0.52f, y = oy + u * 0.54f, w = u * 0.42f, h = u * 0.32f, p = p)
}

internal fun DrawScope.drawMasterSystem3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    drawStudioFloorShadow(ox + u * 0.49f, oy + u * 0.84f, u * 0.44f, u * 0.075f)
    val fx = ox + u * 0.05f
    val fy = oy + u * 0.42f
    val fw = u * 0.74f
    val fh = u * 0.15f
    val dx = u * 0.13f
    val dy = u * 0.20f

    draw3DExtrudedDeck(frontX = fx, frontY = fy, frontW = fw, frontH = fh, depthX = dx, depthY = dy, p = p)
    // Iconic Angular 80s Red Geometric Diamond/Pin-Stripe + Cartridge & Sega Card Slots
    drawLine(color = p.primaryAccent, start = Offset(fx + fw * 0.48f + dx * 0.75f, fy - dy * 0.75f), end = Offset(fx + fw * 0.92f + dx * 0.75f, fy - dy * 0.75f), strokeWidth = p.strokePx * 1.6f)
    drawLine(color = p.primaryAccent, start = Offset(fx + fw * 0.48f + dx * 0.20f, fy - dy * 0.20f), end = Offset(fx + fw * 0.92f + dx * 0.20f, fy - dy * 0.20f), strokeWidth = p.strokePx * 1.4f)
    drawRoundRect(color = p.recess, topLeft = Offset(fx + fw * 0.10f + dx * 0.45f, fy - dy * 0.65f), size = Size(fw * 0.32f, u * 0.055f), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))
    drawGlowingLed(fx + fw * 0.52f, fy + fh * 0.45f, u * 0.010f, p.ledColor, p.isFocused)

    // Paired Rectangular 2-Button Master System Pad
    val cx = ox + u * 0.52f
    val cy = oy + u * 0.61f
    val cw = u * 0.40f
    val ch = u * 0.19f
    val cr = CornerRadius(u * 0.022f, u * 0.022f)
    drawRoundRect(color = Color.Black.copy(alpha = 0.7f), topLeft = Offset(cx - p.strokePx, cy), size = Size(cw + p.strokePx * 2f, ch + u * 0.03f), cornerRadius = cr)
    drawRoundRect(color = Color(0xFF1E222B), topLeft = Offset(cx, cy), size = Size(cw, ch), cornerRadius = cr)
    drawRoundRect(color = p.primaryAccent, topLeft = Offset(cx + cw * 0.07f, cy + ch * 0.15f), size = Size(cw * 0.86f, ch * 0.70f), cornerRadius = cr, style = Stroke(width = p.strokePx * 0.9f))
    drawRoundRect(color = Color(0xFFCBD5E1), topLeft = Offset(cx + cw * 0.13f, cy + ch * 0.25f), size = Size(ch * 0.50f, ch * 0.50f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
    draw3DButtonCap(cx + cw * 0.67f, cy + ch * 0.52f, ch * 0.13f, Color(0xFF111318))
    draw3DButtonCap(cx + cw * 0.82f, cy + ch * 0.52f, ch * 0.13f, Color(0xFF111318))
}

internal fun DrawScope.drawSg10003D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    drawMasterSystem3D(ox, oy, u, p)
}

internal fun DrawScope.drawGameGear3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Angled 3/4 3D Sega Game Gear: Chunky Curved Charcoal Handheld, Backlit 4:3 LCD, RGB Logo Dots & Blue Oval START!
    drawStudioFloorShadow(ox + u * 0.51f, oy + u * 0.84f, u * 0.45f, u * 0.075f, alpha = 0.56f)

    val x = ox + u * 0.05f
    val y = oy + u * 0.22f
    val w = u * 0.89f
    val h = u * 0.55f
    val cx = x + w * 0.50f

    fun ggPath(dx: Float, dy: Float) = Path().apply {
        moveTo(x + w * 0.14f + dx, y + h * 0.05f + dy)
        quadraticTo(cx + dx, y - h * 0.05f + dy, x + w * 0.86f + dx, y + h * 0.05f + dy)
        cubicTo(x + w * 1.03f + dx, y + h * 0.15f + dy, x + w * 1.03f + dx, y + h * 0.85f + dy, x + w * 0.86f + dx, y + h * 0.95f + dy)
        quadraticTo(cx + dx, y + h * 1.05f + dy, x + w * 0.14f + dx, y + h * 0.95f + dy)
        cubicTo(x - w * 0.03f + dx, y + h * 0.85f + dy, x - w * 0.03f + dx, y + h * 0.15f + dy, x + w * 0.14f + dx, y + h * 0.05f + dy)
        close()
    }

    drawPath(ggPath(u * 0.022f, u * 0.036f), color = p.shellSide)
    val front = ggPath(0f, 0f)
    drawPath(front, brush = p.topDeckBrush(y, y + h))
    drawPath(front, color = p.outline, style = Stroke(width = p.strokePx))

    // Curved Dark Lens + Backlit 4:3 Color LCD + Red/Green/Blue Game Gear Swatch Dots + Red Battery LED
    drawRoundRect(color = Color(0xFF14171E), topLeft = Offset(cx - w * 0.25f, y + h * 0.13f), size = Size(w * 0.50f, h * 0.74f), cornerRadius = CornerRadius(u * 0.065f, u * 0.065f))
    drawEraBacklitScreen(cx - w * 0.195f, y + h * 0.21f, w * 0.39f, h * 0.54f, u * 0.015f, p)
    drawGlowingLed(cx - w * 0.22f, y + h * 0.22f, u * 0.009f, p.ledColor, p.isFocused)
    drawCircle(color = Color(0xFFEF4444), radius = u * 0.009f, center = Offset(cx - u * 0.024f, y + h * 0.81f))
    drawCircle(color = Color(0xFF22C55E), radius = u * 0.009f, center = Offset(cx, y + h * 0.81f))
    drawCircle(color = Color(0xFF3B82F6), radius = u * 0.009f, center = Offset(cx + u * 0.024f, y + h * 0.81f))

    // Left Circular 8-Way Sega Pad; Right Iconic Blue Oval START + Diagonal Grey 1 & 2 Buttons
    drawCircle(color = Color(0xFF14171E), radius = u * 0.078f, center = Offset(x + w * 0.13f, y + h * 0.50f))
    draw3DDPad(x + w * 0.13f, y + h * 0.50f, u * 0.105f, u * 0.034f, Color(0xFF475063))
    drawRoundRect(color = p.primaryAccent, topLeft = Offset(x + w * 0.80f, y + h * 0.22f), size = Size(u * 0.068f, u * 0.032f), cornerRadius = CornerRadius(u * 0.02f, u * 0.02f))
    draw3DButtonCap(x + w * 0.89f, y + h * 0.51f, u * 0.035f, Color(0xFF475063))
    draw3DButtonCap(x + w * 0.80f, y + h * 0.61f, u * 0.035f, Color(0xFF475063))
}

internal fun DrawScope.drawCandyCab3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // 3/4 3D Sega Astro City / NAOMI Japanese Sit-Down White Candy Cabinet with Lime Marquee & Pink/Green Sanwa Deck
    drawStudioFloorShadow(ox + u * 0.50f, oy + u * 0.93f, u * 0.34f, u * 0.055f, alpha = 0.54f)

    val x = ox + u * 0.21f
    val y = oy + u * 0.08f
    val w = u * 0.54f
    val h = u * 0.82f
    val cr = CornerRadius(u * 0.11f, u * 0.11f)

    // 3D Right Side Fiberglass Body Extrusion
    drawRoundRect(color = p.shellSide, topLeft = Offset(x + u * 0.06f, y + u * 0.01f), size = Size(w, h), cornerRadius = cr)
    drawRoundRect(brush = p.topDeckBrush(y, y + h), topLeft = Offset(x, y), size = Size(w, h), cornerRadius = cr)
    drawRoundRect(color = p.outline, topLeft = Offset(x, y), size = Size(w, h), cornerRadius = cr, style = Stroke(width = p.strokePx))

    // Astro City Lime-Green Upper Speaker/Marquee Header + Curved 29" CRT Screen
    drawRoundRect(color = p.primaryAccent, topLeft = Offset(x + w * 0.14f, y + h * 0.04f), size = Size(w * 0.72f, h * 0.08f), cornerRadius = CornerRadius(u * 0.03f, u * 0.03f))
    drawEraBacklitScreen(x + w * 0.11f, y + h * 0.15f, w * 0.78f, h * 0.35f, u * 0.04f, p)

    // Protruding 3/4 2-Player Sanwa Control Panel (1P Lime Green, 2P Hot Pink!)
    draw3DExtrudedDeck(
        frontX = x - u * 0.05f,
        frontY = y + h * 0.57f,
        frontW = w + u * 0.08f,
        frontH = u * 0.065f,
        depthX = u * 0.05f,
        depthY = u * 0.06f,
        p = p,
        topColorOverride = Color(0xFFF8FAFC)
    )
    draw3DButtonCap(x + w * 0.18f, y + h * 0.53f, u * 0.025f, p.primaryAccent)
    draw3DButtonCap(x + w * 0.32f, y + h * 0.54f, u * 0.012f, p.primaryAccent)
    draw3DButtonCap(x + w * 0.38f, y + h * 0.54f, u * 0.012f, p.primaryAccent)
    draw3DButtonCap(x + w * 0.60f, y + h * 0.53f, u * 0.025f, p.secondaryAccent)
    draw3DButtonCap(x + w * 0.74f, y + h * 0.54f, u * 0.012f, p.secondaryAccent)
    draw3DButtonCap(x + w * 0.80f, y + h * 0.54f, u * 0.012f, p.secondaryAccent)

    // Lower Coin Box Door
    drawRoundRect(color = Color(0xFF334155), topLeft = Offset(x + w * 0.28f, y + h * 0.71f), size = Size(w * 0.44f, h * 0.20f), cornerRadius = CornerRadius(u * 0.02f, u * 0.02f))
}

// =============================================================================
// MICROSOFT XBOX FAMILY
// =============================================================================

internal fun DrawScope.drawOriginalXbox3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Original Matte-Black Xbox in 3/4 3D: Molded Giant X Channels, Glowing Lime Jewel, 4 Ports + Controller S
    drawStudioFloorShadow(ox + u * 0.49f, oy + u * 0.85f, u * 0.45f, u * 0.08f, alpha = 0.58f)

    val fx = ox + u * 0.05f
    val fy = oy + u * 0.39f
    val fw = u * 0.74f
    val fh = u * 0.20f
    val dx = u * 0.14f
    val dy = u * 0.22f

    draw3DExtrudedDeck(frontX = fx, frontY = fy, frontW = fw, frontH = fh, depthX = dx, depthY = dy, p = p)

    // Giant Molded X Channels Across Top Deck + Glowing Translucent Lime Xbox Jewel!
    drawLine(color = p.recess, start = Offset(fx + fw * 0.06f + dx * 0.90f, fy - dy * 0.90f), end = Offset(fx + fw * 0.94f + dx * 0.10f, fy - dy * 0.10f), strokeWidth = p.strokePx * 3.2f, cap = StrokeCap.Round)
    drawLine(color = p.recess, start = Offset(fx + fw * 0.94f + dx * 0.90f, fy - dy * 0.90f), end = Offset(fx + fw * 0.06f + dx * 0.10f, fy - dy * 0.10f), strokeWidth = p.strokePx * 3.2f, cap = StrokeCap.Round)
    val jCx = fx + fw * 0.50f + dx * 0.50f
    val jCy = fy - dy * 0.50f
    drawOval(color = Color(0xFF0A140A), topLeft = Offset(jCx - u * 0.095f, jCy - u * 0.055f), size = Size(u * 0.19f, u * 0.11f))
    drawOval(color = p.primaryAccent, topLeft = Offset(jCx - u * 0.072f, jCy - u * 0.042f), size = Size(u * 0.144f, u * 0.084f))
    drawGlowingLed(jCx, jCy, u * 0.022f, p.ledColor, p.isFocused)

    // Front DVD Tray + Silver Power/Eject Circle + 4 Oval Controller Ports
    drawRoundRect(color = p.recess, topLeft = Offset(fx + fw * 0.22f, fy + fh * 0.20f), size = Size(fw * 0.36f, fh * 0.34f), cornerRadius = CornerRadius(u * 0.008f, u * 0.008f))
    listOf(0.14f, 0.34f, 0.62f, 0.80f).forEach { frac ->
        drawOval(color = p.recess, topLeft = Offset(fx + fw * frac, fy + fh * 0.64f), size = Size(u * 0.062f, fh * 0.24f))
    }

    drawXboxController3D(x = ox + u * 0.50f, y = oy + u * 0.56f, w = u * 0.44f, h = u * 0.30f, white360 = false, p = p)
}

internal fun DrawScope.drawXbox3603D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Concave Hourglass Creamy-White Vertical Xbox 360 Tower in 3/4 3D + Glowing Green Ring of Light + Wireless Pad
    drawStudioFloorShadow(ox + u * 0.47f, oy + u * 0.88f, u * 0.41f, u * 0.075f, alpha = 0.54f)

    val cx = ox + u * 0.31f
    val topY = oy + u * 0.10f
    val botY = oy + u * 0.85f
    val halfW = u * 0.16f
    val waistW = u * 0.125f
    val sideDepth = u * 0.13f

    // 3D Right Side Grey Vent Extrusion Plane
    val sidePlane = Path().apply {
        moveTo(cx + halfW, topY)
        lineTo(cx + halfW + sideDepth, topY - u * 0.04f)
        quadraticTo(cx + waistW + sideDepth, oy + u * 0.46f, cx + halfW + sideDepth, botY - u * 0.04f)
        lineTo(cx + halfW, botY)
        quadraticTo(cx + waistW, oy + u * 0.48f, cx + halfW, topY)
        close()
    }
    drawPath(sidePlane, color = p.shellSide)
    drawPath(sidePlane, color = p.outline, style = Stroke(width = p.strokePx * 0.8f))

    // Concave Hourglass Front Face
    val frontFace = Path().apply {
        moveTo(cx - halfW, topY)
        lineTo(cx + halfW, topY)
        quadraticTo(cx + waistW, oy + u * 0.48f, cx + halfW, botY)
        lineTo(cx - halfW, botY)
        quadraticTo(cx - waistW, oy + u * 0.48f, cx - halfW, topY)
        close()
    }
    drawPath(frontFace, brush = p.topDeckBrush(topY, botY))
    drawPath(frontFace, color = p.outline, style = Stroke(width = p.strokePx * 0.9f))

    // Chrome Vertical Disc Tray + Glowing 4-Quadrant Green Ring of Light!
    drawRoundRect(color = p.trimLight, topLeft = Offset(cx - u * 0.08f, topY + u * 0.10f), size = Size(u * 0.07f, u * 0.28f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
    val rolY = oy + u * 0.62f
    drawCircle(color = Color(0xFF64748B), radius = u * 0.056f, center = Offset(cx, rolY))
    drawCircle(color = p.primaryAccent, radius = u * 0.044f, center = Offset(cx, rolY), style = Stroke(width = p.strokePx * 1.8f))
    drawGlowingLed(cx, rolY, u * 0.016f, p.ledColor, p.isFocused)

    drawXboxController3D(x = ox + u * 0.49f, y = oy + u * 0.56f, w = u * 0.44f, h = u * 0.30f, white360 = true, p = p)
}

// =============================================================================
// ATARI, SNK, BANDAI & NEC
// =============================================================================

internal fun DrawScope.drawAtari2600Woody3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Iconic Atari 2600 "Woody" in 3/4 3D: Ribbed Black Top Deck, 6 Silver Toggle Switches, Sloped Walnut Woodgrain Front + CX40 Joystick!
    drawStudioFloorShadow(ox + u * 0.49f, oy + u * 0.85f, u * 0.45f, u * 0.08f, alpha = 0.56f)

    val fx = ox + u * 0.05f
    val fy = oy + u * 0.44f
    val fw = u * 0.72f
    val fh = u * 0.17f
    val dx = u * 0.14f
    val dy = u * 0.22f

    // Ribbed Black 3D Top Deck + Sloped Walnut Woodgrain Front Fascia!
    draw3DExtrudedDeck(
        frontX = fx,
        frontY = fy,
        frontW = fw,
        frontH = fh,
        depthX = dx,
        depthY = dy,
        p = p,
        topColorOverride = Color(0xFF24272F),
        frontColorOverride = Color(0xFF9A5220),
        sideColorOverride = Color(0xFF13151A)
    )
    // Ribbed Vent Grooves Across Upper Top Deck + Central Cartridge Slot + Orange Trim Bezel
    drawVentSlats(fx + fw * 0.06f, fy - dy * 0.90f, fw * 0.88f, dy * 0.45f, 5, true, Color(0xFF0E1015), p.strokePx * 1.0f, skewX = dx * 0.50f)
    drawRoundRect(color = Color(0xFF0A0C10), topLeft = Offset(fx + fw * 0.35f + dx * 0.52f, fy - dy * 0.62f), size = Size(fw * 0.30f, u * 0.052f), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))
    // 6 Metallic Silver Toggle Switches (3 Left, 3 Right)
    listOf(0.14f, 0.24f, 0.34f, 0.66f, 0.76f, 0.86f).forEach { frac ->
        drawRoundRect(color = p.trimLight, topLeft = Offset(fx + fw * frac + dx * 0.18f, fy - dy * 0.28f), size = Size(u * 0.026f, u * 0.052f), cornerRadius = CornerRadius(u * 0.008f, u * 0.008f))
    }
    // Woodgrain horizontal grain lines & black inner border on front fascia
    drawRoundRect(
        color = Color(0xFF15171C),
        topLeft = Offset(fx + u * 0.02f, fy + u * 0.02f),
        size = Size(fw - u * 0.04f, fh - u * 0.04f),
        cornerRadius = CornerRadius(u * 0.01f, u * 0.01f),
        style = Stroke(width = p.strokePx * 1.2f)
    )

    // Paired Foreground Atari CX40 Red-Button Joystick!
    drawAtariCx40Joystick3D(x = ox + u * 0.58f, y = oy + u * 0.46f, w = u * 0.34f, h = u * 0.39f, p = p)
}

internal fun DrawScope.drawAtari52003D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    drawAtari78003D(ox, oy, u, p)
}

internal fun DrawScope.drawAtari78003D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    drawStudioFloorShadow(ox + u * 0.49f, oy + u * 0.85f, u * 0.44f, u * 0.08f)
    val fx = ox + u * 0.05f
    val fy = oy + u * 0.43f
    val fw = u * 0.72f
    val fh = u * 0.15f
    val dx = u * 0.14f
    val dy = u * 0.22f

    draw3DExtrudedDeck(frontX = fx, frontY = fy, frontW = fw, frontH = fh, depthX = dx, depthY = dy, p = p)
    // Brushed Aluminum Horizontal Band + Rainbow Stripe + Center Cart Slot
    drawRect(color = p.trimLight, topLeft = Offset(fx + u * 0.02f, fy + u * 0.02f), size = Size(fw - u * 0.04f, fh * 0.40f))
    drawLine(color = p.primaryAccent, start = Offset(fx + u * 0.03f, fy + fh * 0.46f), end = Offset(fx + fw - u * 0.03f, fy + fh * 0.46f), strokeWidth = p.strokePx * 1.4f)
    drawRoundRect(color = p.recess, topLeft = Offset(fx + fw * 0.34f + dx * 0.50f, fy - dy * 0.58f), size = Size(fw * 0.32f, u * 0.055f), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))

    drawAtariCx40Joystick3D(x = ox + u * 0.58f, y = oy + u * 0.46f, w = u * 0.34f, h = u * 0.39f, p = p)
}

internal fun DrawScope.drawAtariLynx3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Angled 3/4 3D Ambidextrous Atari Lynx Handheld with Backlit LCD & Dual Upper/Lower Yellow-Orange A/B Pairs
    drawStudioFloorShadow(ox + u * 0.51f, oy + u * 0.78f, u * 0.46f, u * 0.065f, alpha = 0.54f)
    val x = ox + u * 0.04f
    val y = oy + u * 0.28f
    val w = u * 0.91f
    val h = u * 0.41f
    val cr = CornerRadius(u * 0.08f, u * 0.08f)

    drawRoundRect(color = p.shellSide, topLeft = Offset(x + u * 0.020f, y + u * 0.032f), size = Size(w, h), cornerRadius = cr)
    drawRoundRect(brush = p.topDeckBrush(y, y + h), topLeft = Offset(x, y), size = Size(w, h), cornerRadius = cr)
    drawRoundRect(color = p.outline, topLeft = Offset(x, y), size = Size(w, h), cornerRadius = cr, style = Stroke(width = p.strokePx))

    drawEraBacklitScreen(ox + u * 0.31f, y + h * 0.16f, u * 0.36f, h * 0.68f, u * 0.016f, p)
    draw3DDPad(x + w * 0.13f, y + h * 0.50f, u * 0.105f, u * 0.034f, Color(0xFF181B22))
    // Ambidextrous Upper & Lower Yellow/Orange A/B Button Pairs
    draw3DButtonCap(x + w * 0.83f, y + h * 0.27f, u * 0.024f, p.primaryAccent)
    draw3DButtonCap(x + w * 0.90f, y + h * 0.27f, u * 0.024f, p.secondaryAccent)
    draw3DButtonCap(x + w * 0.83f, y + h * 0.73f, u * 0.024f, p.primaryAccent)
    draw3DButtonCap(x + w * 0.90f, y + h * 0.73f, u * 0.024f, p.secondaryAccent)
}

internal fun DrawScope.drawAtariJaguar3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette, withCd: Boolean) {
    drawStudioFloorShadow(ox + u * 0.49f, oy + u * 0.85f, u * 0.44f, u * 0.08f)
    val fx = ox + u * 0.06f
    val fy = oy + u * 0.46f
    val fw = u * 0.72f
    val fh = u * 0.14f
    draw3DExtrudedDeck(frontX = fx, frontY = fy, frontW = fw, frontH = fh, depthX = u * 0.13f, depthY = u * 0.19f, p = p)
    drawRoundRect(color = p.recess, topLeft = Offset(fx + fw * 0.30f + u * 0.06f, fy - u * 0.12f), size = Size(fw * 0.40f, u * 0.055f), cornerRadius = CornerRadius(u * 0.02f, u * 0.02f))
    drawGlowingLed(fx + fw * 0.16f, fy + fh * 0.48f, u * 0.012f, p.ledColor, p.isFocused)

    if (withCd) {
        val cdCr = CornerRadius(u * 0.10f, u * 0.10f)
        drawRoundRect(color = p.shellTop, topLeft = Offset(ox + u * 0.26f, oy + u * 0.15f), size = Size(u * 0.40f, u * 0.22f), cornerRadius = cdCr)
        draw3DDiscLid(ox + u * 0.46f, oy + u * 0.26f, rx = u * 0.13f, ry = u * 0.07f, p = p)
    }

    // Jaguar Wide Keypad Controller in Foreground
    drawGenesisController3D(x = ox + u * 0.51f, y = oy + u * 0.59f, w = u * 0.42f, h = u * 0.27f, p = p)
}

internal fun DrawScope.drawNeoGeoAes3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Luxury Matte-Black SNK Neo Geo AES in 3/4 3D with Gold Trim + 4-Color Arcade Fight Stick!
    drawStudioFloorShadow(ox + u * 0.49f, oy + u * 0.85f, u * 0.45f, u * 0.08f, alpha = 0.58f)

    val fx = ox + u * 0.05f
    val fy = oy + u * 0.42f
    val fw = u * 0.74f
    val fh = u * 0.15f
    val dx = u * 0.14f
    val dy = u * 0.22f

    draw3DExtrudedDeck(frontX = fx, frontY = fy, frontW = fw, frontH = fh, depthX = dx, depthY = dy, p = p)
    // Wide Arched Neo Geo Cartridge Slot + Gold NEO-GEO Front Trim Bar + Twin DB-15 Ports
    drawRoundRect(color = p.recess, topLeft = Offset(fx + fw * 0.22f + dx * 0.48f, fy - dy * 0.62f), size = Size(fw * 0.54f, u * 0.065f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
    drawLine(color = p.trimLight, start = Offset(fx + fw * 0.24f + dx * 0.16f, fy - dy * 0.18f), end = Offset(fx + fw * 0.76f + dx * 0.16f, fy - dy * 0.18f), strokeWidth = p.strokePx * 1.6f, cap = StrokeCap.Round)
    drawRoundRect(color = p.recess, topLeft = Offset(fx + fw * 0.16f, fy + fh * 0.28f), size = Size(fw * 0.22f, fh * 0.46f), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))
    drawRoundRect(color = p.recess, topLeft = Offset(fx + fw * 0.46f, fy + fh * 0.28f), size = Size(fw * 0.22f, fh * 0.46f), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))

    // Paired Foreground Neo Geo AES 4-Button Arcade Stick (Red/Yellow/Green/Blue!)
    drawNeoGeoArcadeStick3D(x = ox + u * 0.50f, y = oy + u * 0.54f, w = u * 0.44f, h = u * 0.31f, p = p)
}

internal fun DrawScope.drawNeoGeoCd3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    drawStudioFloorShadow(ox + u * 0.49f, oy + u * 0.85f, u * 0.44f, u * 0.08f)
    val fx = ox + u * 0.06f
    val fy = oy + u * 0.43f
    val fw = u * 0.70f
    val fh = u * 0.16f
    val dx = u * 0.14f
    val dy = u * 0.23f
    draw3DExtrudedDeck(frontX = fx, frontY = fy, frontW = fw, frontH = fh, depthX = dx, depthY = dy, p = p)
    draw3DDiscLid(fx + fw * 0.50f + dx * 0.50f, fy - dy * 0.50f, rx = u * 0.19f, ry = u * 0.10f, p = p, centerJewelColor = p.trimLight)
    drawNeoGeoArcadeStick3D(x = ox + u * 0.50f, y = oy + u * 0.54f, w = u * 0.44f, h = u * 0.31f, p = p)
}

internal fun DrawScope.drawNeoGeoPocket3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    drawStudioFloorShadow(ox + u * 0.51f, oy + u * 0.81f, u * 0.43f, u * 0.07f)
    val x = ox + u * 0.07f
    val y = oy + u * 0.24f
    val w = u * 0.85f
    val h = u * 0.50f
    val cr = CornerRadius(u * 0.13f, u * 0.13f)

    drawRoundRect(color = p.shellSide, topLeft = Offset(x + u * 0.022f, y + u * 0.034f), size = Size(w, h), cornerRadius = cr)
    drawRoundRect(brush = p.topDeckBrush(y, y + h), topLeft = Offset(x, y), size = Size(w, h), cornerRadius = cr)
    drawRoundRect(color = p.outline, topLeft = Offset(x, y), size = Size(w, h), cornerRadius = cr, style = Stroke(width = p.strokePx))

    drawRoundRect(color = p.trimDark, topLeft = Offset(ox + u * 0.26f, y + h * 0.11f), size = Size(u * 0.46f, h * 0.78f), cornerRadius = CornerRadius(u * 0.035f, u * 0.035f))
    drawEraBacklitScreen(ox + u * 0.30f, y + h * 0.17f, u * 0.38f, h * 0.64f, u * 0.016f, p)
    // Signature Clicky Microswitch Thumbstick + Angled A/B Buttons
    draw3DThumbstick(x + w * 0.14f, y + h * 0.52f, u * 0.062f, Color(0xFF1E293B), p)
    draw3DButtonCap(x + w * 0.88f, y + h * 0.45f, u * 0.034f, p.primaryAccent)
    draw3DButtonCap(x + w * 0.79f, y + h * 0.57f, u * 0.034f, Color(0xFF1E293B))
}

internal fun DrawScope.drawWonderSwan3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    drawStudioFloorShadow(ox + u * 0.51f, oy + u * 0.80f, u * 0.44f, u * 0.07f)
    val x = ox + u * 0.06f
    val y = oy + u * 0.26f
    val w = u * 0.87f
    val h = u * 0.46f
    val cr = CornerRadius(u * 0.07f, u * 0.07f)

    drawRoundRect(color = p.shellSide, topLeft = Offset(x + u * 0.022f, y + u * 0.034f), size = Size(w, h), cornerRadius = cr)
    drawRoundRect(brush = p.topDeckBrush(y, y + h), topLeft = Offset(x, y), size = Size(w, h), cornerRadius = cr)
    drawRoundRect(color = p.outline, topLeft = Offset(x, y), size = Size(w, h), cornerRadius = cr, style = Stroke(width = p.strokePx))

    drawRoundRect(color = p.trimDark, topLeft = Offset(ox + u * 0.29f, y + h * 0.11f), size = Size(u * 0.44f, h * 0.72f), cornerRadius = CornerRadius(u * 0.03f, u * 0.03f))
    drawEraBacklitScreen(ox + u * 0.33f, y + h * 0.17f, u * 0.36f, h * 0.58f, u * 0.015f, p)
    // Dual Left X1-X4 & Y1-Y4 Directional Button Clusters!
    val sp = u * 0.026f
    listOf(y + h * 0.29f, y + h * 0.68f).forEach { cy ->
        val cx = x + w * 0.15f
        draw3DButtonCap(cx, cy - sp, u * 0.012f, p.trimLight)
        draw3DButtonCap(cx + sp, cy, u * 0.012f, p.trimLight)
        draw3DButtonCap(cx, cy + sp, u * 0.012f, p.trimLight)
        draw3DButtonCap(cx - sp, cy, u * 0.012f, p.trimLight)
    }
    draw3DButtonCap(x + w * 0.88f, y + h * 0.52f, u * 0.028f, p.primaryAccent)
    draw3DButtonCap(x + w * 0.81f, y + h * 0.64f, u * 0.028f, p.trimLight)
}

internal fun DrawScope.drawPcEngine3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    drawStudioFloorShadow(ox + u * 0.49f, oy + u * 0.85f, u * 0.44f, u * 0.08f)
    val fx = ox + u * 0.07f
    val fy = oy + u * 0.42f
    val fw = u * 0.68f
    val fh = u * 0.16f
    val dx = u * 0.14f
    val dy = u * 0.22f

    draw3DExtrudedDeck(frontX = fx, frontY = fy, frontW = fw, frontH = fh, depthX = dx, depthY = dy, p = p)
    drawVentSlats(fx + fw * 0.08f + dx * 0.45f, fy - dy * 0.86f, fw * 0.84f, dy * 0.38f, 5, true, p.recess, p.strokePx * 0.9f, skewX = dx * 0.42f)
    // Front HuCard Slot + Orange TurboGrafx-16 Stripe + DIN Controller Port
    drawRoundRect(color = p.recess, topLeft = Offset(fx + fw * 0.18f, fy + fh * 0.24f), size = Size(fw * 0.46f, fh * 0.30f), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))
    drawLine(color = p.primaryAccent, start = Offset(fx + fw * 0.16f, fy - u * 0.02f), end = Offset(fx + fw * 0.76f, fy - u * 0.02f), strokeWidth = p.strokePx * 1.5f, cap = StrokeCap.Round)
    drawCircle(color = p.recess, radius = u * 0.030f, center = Offset(fx + fw * 0.82f, fy + fh * 0.50f))

    drawPceController3D(x = ox + u * 0.52f, y = oy + u * 0.60f, w = u * 0.41f, h = u * 0.20f, p = p)
}

internal fun DrawScope.drawTgCd3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    drawStudioFloorShadow(ox + u * 0.49f, oy + u * 0.85f, u * 0.45f, u * 0.08f)
    val fx = ox + u * 0.05f
    val fy = oy + u * 0.42f
    val fw = u * 0.74f
    val fh = u * 0.15f
    val dx = u * 0.14f
    val dy = u * 0.22f
    draw3DExtrudedDeck(frontX = fx, frontY = fy, frontW = fw, frontH = fh, depthX = dx, depthY = dy, p = p)
    draw3DDiscLid(fx + fw * 0.66f + dx * 0.48f, fy - dy * 0.48f, rx = u * 0.16f, ry = u * 0.088f, p = p)
    drawRoundRect(color = p.recess, topLeft = Offset(fx + fw * 0.10f, fy + fh * 0.28f), size = Size(fw * 0.30f, fh * 0.30f), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))
    drawPceController3D(x = ox + u * 0.52f, y = oy + u * 0.60f, w = u * 0.41f, h = u * 0.20f, p = p)
}

internal fun DrawScope.drawPcFx3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    drawStudioFloorShadow(ox + u * 0.48f, oy + u * 0.88f, u * 0.38f, u * 0.07f)
    draw3DExtrudedDeck(
        frontX = ox + u * 0.20f,
        frontY = oy + u * 0.14f,
        frontW = u * 0.34f,
        frontH = u * 0.70f,
        depthX = u * 0.16f,
        depthY = u * 0.06f,
        p = p
    )
    drawRoundRect(color = p.trimLight, topLeft = Offset(ox + u * 0.24f, oy + u * 0.20f), size = Size(u * 0.26f, u * 0.32f), cornerRadius = CornerRadius(u * 0.02f, u * 0.02f))
    drawLine(color = p.primaryAccent, start = Offset(ox + u * 0.24f, oy + u * 0.58f), end = Offset(ox + u * 0.50f, oy + u * 0.58f), strokeWidth = p.strokePx * 1.6f)
    drawPceController3D(x = ox + u * 0.48f, y = oy + u * 0.65f, w = u * 0.42f, h = u * 0.20f, p = p)
}

// =============================================================================
// ARCADE, CLASSICS, RETRO COMPUTERS & FANTASY CONSOLES
// =============================================================================

internal fun DrawScope.drawArcadeCabinet3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // True 3/4 3D Classic Upright Arcade Cabinet: Blue Painted Side Panel + T-Molding, Overhanging Illuminated Marquee, CRT, Joystick & Glowing Coin Door!
    drawStudioFloorShadow(ox + u * 0.50f, oy + u * 0.93f, u * 0.34f, u * 0.055f, alpha = 0.56f)

    val fx = ox + u * 0.18f
    val fw = u * 0.44f
    val topY = oy + u * 0.08f
    val botY = oy + u * 0.90f
    val dx = u * 0.16f

    // 1. Angled 3D Right Side Cabinet Profile with T-Molding Outline
    val sideCab = Path().apply {
        moveTo(fx + fw, topY)
        lineTo(fx + fw + dx, topY + u * 0.04f)
        lineTo(fx + fw + dx, botY - u * 0.04f)
        lineTo(fx + fw, botY)
        lineTo(fx + fw, topY + u * 0.48f)
        lineTo(fx + fw - u * 0.03f, topY + u * 0.44f)
        lineTo(fx + fw - u * 0.03f, topY + u * 0.16f)
        close()
    }
    drawPath(sideCab, color = p.shellSide)
    drawPath(sideCab, color = p.trimLight, style = Stroke(width = p.strokePx * 1.0f, join = StrokeJoin.Round))

    // 2. Front Cabinet Upper Marquee + Recessed CRT Monitor + Lower Coin Base
    drawRect(color = p.shellFront, topLeft = Offset(fx, topY), size = Size(fw, botY - topY))
    drawRect(color = p.trimLight, topLeft = Offset(fx, topY), size = Size(fw, botY - topY), style = Stroke(width = p.strokePx * 0.9f))

    // Illuminated Golden Marquee Header
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(p.primaryAccent, Color(0xFFFF8C24))),
        topLeft = Offset(fx + fw * 0.08f, topY + u * 0.03f),
        size = Size(fw * 0.84f, u * 0.10f),
        cornerRadius = CornerRadius(u * 0.015f, u * 0.015f)
    )

    // Recessed Angled 4:3 CRT Monitor with Phosphor Backlight Glow
    drawEraBacklitScreen(fx + fw * 0.10f, topY + u * 0.17f, fw * 0.80f, u * 0.25f, u * 0.025f, p)

    // 3. Protruding 3/4 Control Panel Deck with Red Ball-Top Joystick & 6 Colored Buttons
    val deckY = topY + u * 0.46f
    draw3DExtrudedDeck(
        frontX = fx - u * 0.04f,
        frontY = deckY,
        frontW = fw + u * 0.06f,
        frontH = u * 0.06f,
        depthX = u * 0.05f,
        depthY = u * 0.05f,
        p = p,
        topColorOverride = Color(0xFF282E3D)
    )
    drawLine(color = Color(0xFFCBD5E1), start = Offset(fx + fw * 0.24f, deckY - u * 0.02f), end = Offset(fx + fw * 0.24f, deckY - u * 0.07f), strokeWidth = p.strokePx * 1.4f, cap = StrokeCap.Round)
    draw3DButtonCap(fx + fw * 0.24f, deckY - u * 0.078f, u * 0.024f, p.secondaryAccent)
    val btnCols = listOf(Color(0xFFEF4444), Color(0xFFFACC15), Color(0xFF38BDF8))
    btnCols.forEachIndexed { c, col ->
        draw3DButtonCap(fx + fw * (0.50f + c * 0.13f), deckY - u * 0.025f, u * 0.013f, col)
    }

    // 4. Lower Metal Coin Door with Twin Glowing Orange-Red Coin Return Buttons!
    val coinY = deckY + u * 0.11f
    drawRoundRect(color = Color(0xFF0C0E13), topLeft = Offset(fx + fw * 0.20f, coinY), size = Size(fw * 0.60f, u * 0.18f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
    drawGlowingLed(fx + fw * 0.36f, coinY + u * 0.065f, u * 0.016f, p.ledColor, p.isFocused)
    drawGlowingLed(fx + fw * 0.64f, coinY + u * 0.065f, u * 0.016f, p.ledColor, p.isFocused)
}

internal fun DrawScope.draw3doCdi3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    drawStudioFloorShadow(ox + u * 0.49f, oy + u * 0.85f, u * 0.44f, u * 0.08f)
    val fx = ox + u * 0.06f
    val fy = oy + u * 0.40f
    val fw = u * 0.72f
    val fh = u * 0.18f
    draw3DExtrudedDeck(frontX = fx, frontY = fy, frontW = fw, frontH = fh, depthX = u * 0.14f, depthY = u * 0.18f, p = p)
    drawRoundRect(color = p.recess, topLeft = Offset(fx + fw * 0.18f, fy + fh * 0.24f), size = Size(fw * 0.52f, fh * 0.36f), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))
    drawGlowingLed(fx + fw * 0.80f, fy + fh * 0.42f, u * 0.012f, p.ledColor, p.isFocused)
    drawGenesisController3D(x = ox + u * 0.51f, y = oy + u * 0.59f, w = u * 0.42f, h = u * 0.26f, p = p)
}

internal fun DrawScope.drawClassicConsole3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    drawStudioFloorShadow(ox + u * 0.49f, oy + u * 0.85f, u * 0.44f, u * 0.08f)
    val fx = ox + u * 0.06f
    val fy = oy + u * 0.42f
    val fw = u * 0.72f
    val fh = u * 0.17f
    val dx = u * 0.14f
    val dy = u * 0.22f
    draw3DExtrudedDeck(frontX = fx, frontY = fy, frontW = fw, frontH = fh, depthX = dx, depthY = dy, p = p)
    // Gold/Wood Trim + Twin Docked Keypad Controller Bays
    drawRoundRect(color = p.trimLight, topLeft = Offset(fx + fw * 0.10f + dx * 0.35f, fy - dy * 0.72f), size = Size(fw * 0.22f, dy * 0.52f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
    drawRoundRect(color = p.trimLight, topLeft = Offset(fx + fw * 0.68f + dx * 0.35f, fy - dy * 0.72f), size = Size(fw * 0.22f, dy * 0.52f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
    drawAtariCx40Joystick3D(x = ox + u * 0.58f, y = oy + u * 0.46f, w = u * 0.34f, h = u * 0.39f, p = p)
}

internal fun DrawScope.drawVectrex3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Unmistakable 3/4 3D Self-Contained Portrait CRT GCE Vectrex with Glowing Vector Wireframe & Docked Base Pad
    drawStudioFloorShadow(ox + u * 0.50f, oy + u * 0.93f, u * 0.32f, u * 0.055f)

    val fx = ox + u * 0.21f
    val fy = oy + u * 0.08f
    val fw = u * 0.46f
    val fh = u * 0.72f
    draw3DExtrudedDeck(frontX = fx, frontY = fy, frontW = fw, frontH = fh, depthX = u * 0.13f, depthY = u * 0.05f, p = p)

    // Portrait 9" Vector CRT + Crisp Glowing Vector Wireframe Ship!
    val sx = fx + fw * 0.11f
    val sy = fy + fh * 0.09f
    val sw = fw * 0.78f
    val sh = fh * 0.64f
    drawEraBacklitScreen(sx, sy, sw, sh, u * 0.035f, p)
    val vcx = sx + sw * 0.50f
    val vcy = sy + sh * 0.48f
    val ship = Path().apply {
        moveTo(vcx, vcy - sh * 0.24f)
        lineTo(vcx + sw * 0.26f, vcy + sh * 0.20f)
        lineTo(vcx, vcy + sh * 0.09f)
        lineTo(vcx - sw * 0.26f, vcy + sh * 0.20f)
        close()
    }
    drawPath(ship, color = p.screenGlow.copy(alpha = 0.95f), style = Stroke(width = p.strokePx * 1.15f, join = StrokeJoin.Round))

    // Foreground Docked 4-Button Analog Vectrex Base Controller
    draw3DExtrudedDeck(
        frontX = fx - u * 0.02f,
        frontY = fy + fh - u * 0.02f,
        frontW = fw + u * 0.04f,
        frontH = u * 0.10f,
        depthX = u * 0.05f,
        depthY = u * 0.05f,
        p = p,
        topColorOverride = Color(0xFF333846)
    )
    draw3DThumbstick(fx + fw * 0.22f, fy + fh + u * 0.02f, u * 0.036f, p.trimLight, p)
    for (i in 0..3) {
        draw3DButtonCap(fx + fw * (0.46f + i * 0.12f), fy + fh + u * 0.025f, u * 0.015f, p.trimLight)
    }
}

internal fun DrawScope.drawNGage3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    drawStudioFloorShadow(ox + u * 0.51f, oy + u * 0.80f, u * 0.44f, u * 0.07f)
    val x = ox + u * 0.06f
    val y = oy + u * 0.25f
    val w = u * 0.87f
    val h = u * 0.48f
    val cr = CornerRadius(h * 0.48f, h * 0.48f)
    drawRoundRect(color = p.shellSide, topLeft = Offset(x + u * 0.022f, y + u * 0.034f), size = Size(w, h), cornerRadius = cr)
    drawRoundRect(brush = p.topDeckBrush(y, y + h), topLeft = Offset(x, y), size = Size(w, h), cornerRadius = cr)
    drawRoundRect(color = p.outline, topLeft = Offset(x, y), size = Size(w, h), cornerRadius = cr, style = Stroke(width = p.strokePx))
    drawEraBacklitScreen(ox + u * 0.37f, y + h * 0.15f, u * 0.25f, h * 0.70f, u * 0.02f, p)
    draw3DDPad(x + w * 0.17f, y + h * 0.50f, u * 0.105f, u * 0.034f, p.trimLight)
    for (r in 0..3) {
        for (c in 0..2) {
            draw3DButtonCap(
                x + w * (0.74f + c * 0.065f),
                y + h * (0.28f + r * 0.145f),
                u * 0.013f,
                if (r == 1 && c == 1) p.primaryAccent else p.trimDark
            )
        }
    }
}

internal fun DrawScope.drawDesktopPc3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Vintage 3/4 3D Beige CRT Monitor (with Phosphor Green DOS Glow) Atop Desktop PC Case + Mechanical Keyboard
    drawStudioFloorShadow(ox + u * 0.50f, oy + u * 0.91f, u * 0.43f, u * 0.065f)

    // 1. Desktop Horizontal Computer Case
    draw3DExtrudedDeck(
        frontX = ox + u * 0.11f,
        frontY = oy + u * 0.58f,
        frontW = u * 0.66f,
        frontH = u * 0.16f,
        depthX = u * 0.12f,
        depthY = u * 0.10f,
        p = p
    )
    drawRoundRect(color = p.trimDark, topLeft = Offset(ox + u * 0.46f, oy + u * 0.62f), size = Size(u * 0.24f, u * 0.045f), cornerRadius = CornerRadius(u * 0.008f, u * 0.008f))
    drawGlowingLed(ox + u * 0.18f, oy + u * 0.66f, u * 0.012f, p.ledColor, p.isFocused)

    // 2. 3/4 3D CRT Monitor with Green Phosphor Screen
    draw3DExtrudedDeck(
        frontX = ox + u * 0.20f,
        frontY = oy + u * 0.13f,
        frontW = u * 0.48f,
        frontH = u * 0.39f,
        depthX = u * 0.12f,
        depthY = u * 0.06f,
        p = p
    )
    drawEraBacklitScreen(ox + u * 0.25f, oy + u * 0.18f, u * 0.38f, u * 0.28f, u * 0.025f, p)
    // Crisp Green DOS Prompt Line `C:\>_`
    drawLine(color = p.primaryAccent, start = Offset(ox + u * 0.29f, oy + u * 0.25f), end = Offset(ox + u * 0.41f, oy + u * 0.25f), strokeWidth = p.strokePx * 1.3f, cap = StrokeCap.Round)

    // 3. Foreground Angled Mechanical Keyboard
    draw3DExtrudedDeck(
        frontX = ox + u * 0.18f,
        frontY = oy + u * 0.82f,
        frontW = u * 0.64f,
        frontH = u * 0.05f,
        depthX = u * 0.07f,
        depthY = u * 0.07f,
        p = p,
        topColorOverride = p.trimLight
    )
}

internal fun DrawScope.drawHomeComputer3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Classic 3/4 3D Wedge Keyboard Microcomputer (Commodore 64 Breadbin / Amiga 500) with Rainbow Badge & Brown Keycaps
    drawStudioFloorShadow(ox + u * 0.50f, oy + u * 0.84f, u * 0.45f, u * 0.075f)

    val fx = ox + u * 0.06f
    val fy = oy + u * 0.54f
    val fw = u * 0.76f
    val fh = u * 0.15f
    val dx = u * 0.12f
    val dy = u * 0.28f

    draw3DExtrudedDeck(frontX = fx, frontY = fy, frontW = fw, frontH = fh, depthX = dx, depthY = dy, p = p)
    // Rainbow Badge + Red Power LED on Upper Right Deck
    drawLine(color = Color(0xFFEF4444), start = Offset(fx + fw * 0.72f + dx * 0.76f, fy - dy * 0.76f), end = Offset(fx + fw * 0.90f + dx * 0.76f, fy - dy * 0.76f), strokeWidth = p.strokePx * 1.3f)
    drawLine(color = Color(0xFF38BDF8), start = Offset(fx + fw * 0.72f + dx * 0.70f, fy - dy * 0.70f), end = Offset(fx + fw * 0.90f + dx * 0.70f, fy - dy * 0.70f), strokeWidth = p.strokePx * 1.3f)
    drawGlowingLed(fx + fw * 0.91f + dx * 0.52f, fy - dy * 0.52f, u * 0.010f, p.ledColor, p.isFocused)

    // Recessed Mechanical Keyboard Well with Perspective Keycap Rows + Spacebar
    val kbPoly = Path().apply {
        moveTo(fx + fw * 0.07f + dx * 0.58f, fy - dy * 0.58f)
        lineTo(fx + fw * 0.92f + dx * 0.58f, fy - dy * 0.58f)
        lineTo(fx + fw * 0.92f + dx * 0.12f, fy - dy * 0.12f)
        lineTo(fx + fw * 0.07f + dx * 0.12f, fy - dy * 0.12f)
        close()
    }
    drawPath(kbPoly, color = p.trimDark)
    for (r in 0..2) {
        val t = 0.50f - r * 0.14f
        val rowY = fy - dy * t
        val rowSkew = dx * t
        for (c in 0..8) {
            drawRoundRect(
                color = p.trimLight,
                topLeft = Offset(fx + fw * (0.10f + c * 0.088f) + rowSkew, rowY),
                size = Size(u * 0.048f, u * 0.025f),
                cornerRadius = CornerRadius(u * 0.006f, u * 0.006f)
            )
        }
    }
}

internal fun DrawScope.drawX680003D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Unmistakable 3/4 3D Sharp X68000 Twin-Tower "Manhattan" Monolith
    drawStudioFloorShadow(ox + u * 0.50f, oy + u * 0.90f, u * 0.36f, u * 0.065f)
    // Connecting Center Bridge
    drawRect(color = Color(0xFF14171E), topLeft = Offset(ox + u * 0.38f, oy + u * 0.24f), size = Size(u * 0.14f, u * 0.54f))
    // Left Tower
    draw3DExtrudedDeck(frontX = ox + u * 0.18f, frontY = oy + u * 0.14f, frontW = u * 0.21f, frontH = u * 0.70f, depthX = u * 0.10f, depthY = u * 0.06f, p = p)
    // Right Tower with Dual Vertical 5.25" Floppy Drive Slots + Glowing LED
    draw3DExtrudedDeck(frontX = ox + u * 0.46f, frontY = oy + u * 0.14f, frontW = u * 0.22f, frontH = u * 0.70f, depthX = u * 0.12f, depthY = u * 0.06f, p = p)
    drawRoundRect(color = p.recess, topLeft = Offset(ox + u * 0.51f, oy + u * 0.26f), size = Size(u * 0.036f, u * 0.34f), cornerRadius = CornerRadius(u * 0.008f, u * 0.008f))
    drawRoundRect(color = p.recess, topLeft = Offset(ox + u * 0.59f, oy + u * 0.26f), size = Size(u * 0.036f, u * 0.34f), cornerRadius = CornerRadius(u * 0.008f, u * 0.008f))
    drawGlowingLed(ox + u * 0.57f, oy + u * 0.71f, u * 0.012f, p.ledColor, p.isFocused)
}

internal fun DrawScope.drawFantasyConsole3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // 3/4 3D PICO-8 / TIC-80 Notched Cartridge with Glowing Pixel-Art Label Screen
    drawStudioFloorShadow(ox + u * 0.51f, oy + u * 0.91f, u * 0.30f, u * 0.055f)
    val x = ox + u * 0.20f
    val y = oy + u * 0.12f
    val w = u * 0.56f
    val h = u * 0.74f
    val cr = CornerRadius(u * 0.045f, u * 0.045f)
    drawRoundRect(color = p.shellSide, topLeft = Offset(x + u * 0.038f, y + u * 0.022f), size = Size(w, h), cornerRadius = cr)
    drawRoundRect(brush = p.topDeckBrush(y, y + h), topLeft = Offset(x, y), size = Size(w, h), cornerRadius = cr)
    drawRoundRect(color = p.outline, topLeft = Offset(x, y), size = Size(w, h), cornerRadius = cr, style = Stroke(width = p.strokePx))
    drawEraBacklitScreen(x + w * 0.13f, y + h * 0.18f, w * 0.74f, h * 0.48f, u * 0.025f, p)
    // Crisp PICO-8 Pixel Sprite Inside Label Screen
    val px = u * 0.042f
    val cx = x + w * 0.50f
    val cy = y + h * 0.42f
    drawRect(color = p.primaryAccent, topLeft = Offset(cx - px * 0.5f, cy - px * 1.5f), size = Size(px, px))
    drawRect(color = p.trimLight, topLeft = Offset(cx - px * 1.5f, cy - px * 0.5f), size = Size(px * 3f, px))
    drawRect(color = p.secondaryAccent, topLeft = Offset(cx - px * 0.5f, cy + px * 0.5f), size = Size(px, px))
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.20f, y + h * 0.78f), size = Size(w * 0.60f, h * 0.12f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
}

// =============================================================================
// STRAIGHT-ON FRONT VIEW: AYN THOR (DUAL-SCREEN) & AYN ODIN 3 (SINGLE-SCREEN)
// =============================================================================

/**
 * Reusable hero hardware illustration for Dual-Screen (AYN Thor) vs. Single-Screen (AYN Odin 3)
 * selection cards in Setup Wizard Step 2 and Settings -> Display Mode.
 *
 * - When [isActiveOrFocused] is true: AMOLED screen(s) illuminate with a subtle glowing dual-screen
 *   vs. single-screen split layout preview and signature cyan Hall-stick RGB LED rings light up.
 * - When [isActiveOrFocused] is false: chassis is slightly dimmed and screen(s) + LED rings power off.
 */
@androidx.compose.runtime.Composable
fun AynHandheldModeIllustration(
    isDualThor: Boolean,
    isActiveOrFocused: Boolean,
    accentColor: Color = Color(0xFF22D3EE),
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier
) {
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val unit = minOf(size.width, size.height)
        if (unit <= 1f) return@Canvas
        val ox = (size.width - unit) / 2f
        val oy = (size.height - unit) / 2f

        val key = if (isDualThor) "android" else "android_odin3"
        val spec = resolveFactoryHardwareColors(key, accentColor)
        val dimFactor = if (isActiveOrFocused) 0f else 0.30f
        fun tone(c: Color): Color = if (dimFactor <= 0f) c else androidx.compose.ui.graphics.lerp(c, Color(0xFF07090E), dimFactor)

        val palette = Hardware3DPalette(
            shellTop = tone(spec.shellTop),
            shellFront = tone(spec.shellFront),
            shellSide = tone(spec.shellSide),
            trimLight = tone(spec.trimLight),
            trimDark = spec.trimDark,
            recess = Color(0xFF06080D),
            outline = if (isActiveOrFocused) {
                androidx.compose.ui.graphics.lerp(spec.shellTop, accentColor, 0.38f).copy(alpha = 0.84f)
            } else {
                Color(0xFF475063).copy(alpha = 0.48f)
            },
            specular = Color.White.copy(alpha = if (isActiveOrFocused) 0.42f else 0.16f),
            primaryAccent = accentColor,
            secondaryAccent = tone(spec.secondaryAccent),
            ledColor = spec.ledColor,
            screenTop = spec.screenTop,
            screenBottom = spec.screenBottom,
            screenGlow = accentColor.copy(alpha = if (isActiveOrFocused) 0.42f else 0f),
            strokePx = (unit * 0.012f).coerceAtLeast(1.1f),
            isFocused = isActiveOrFocused
        )

        if (isDualThor) {
            drawAynThorStraightOn(
                ox = ox,
                oy = oy,
                u = unit,
                p = palette,
                screensLit = isActiveOrFocused,
                showScreenLayoutPreview = isActiveOrFocused,
                fillProgress = 1f
            )
        } else {
            drawAynOdin3StraightOn(
                ox = ox,
                oy = oy,
                u = unit,
                p = palette,
                screensLit = isActiveOrFocused,
                showScreenLayoutPreview = isActiveOrFocused,
                fillProgress = 1f
            )
        }
    }
}

/**
 * Straight-on front view of the open matte-black clamshell **AYN Thor** (6.0" Top + 3.92" Bottom):
 * - Symmetric slim-bezel 6.0" 16:9 upper AMOLED clamshell lid
 * - Sculpted cylindrical center hinge barrel with status LED + L1/R1 shoulder bumpers
 * - Contoured matte-black lower control deck housing the centered 3.92" near-square companion AMOLED,
 *   signature cyan RGB LED-ringed Hall-effect thumbsticks, tactile left D-pad, right ABXY diamond,
 *   system micro-buttons, and front-edge stereo speaker slits.
 * - Supports [fillProgress] (`0f` = hollow silver-grey monochrome outline, `1f` = rich shaded fill).
 */
internal fun DrawScope.drawAynThorStraightOn(
    ox: Float,
    oy: Float,
    u: Float,
    p: Hardware3DPalette,
    screensLit: Boolean = true,
    showScreenLayoutPreview: Boolean = false,
    fillProgress: Float = 1f,
    showAndroidLogo: Boolean = false
) {
    val fp = fillProgress.coerceIn(0f, 1f)
    val monoStroke = Color(0xFF8E97A8).copy(alpha = 0.74f)
    val monoSubStroke = Color(0xFF646D7E).copy(alpha = 0.62f)
    val contourColor = androidx.compose.ui.graphics.lerp(monoStroke, p.outline, fp)
    val subContourColor = androidx.compose.ui.graphics.lerp(monoSubStroke, p.trimLight.copy(alpha = 0.75f), fp)
    val strokeW = p.strokePx * (1.08f - 0.12f * fp)
    val cyanRing = Color(0xFF22D3EE)

    if (fp > 0.02f) {
        drawStudioFloorShadow(ox + u * 0.50f, oy + u * 0.93f, u * 0.40f, u * 0.052f, alpha = 0.54f * fp)
    }

    val cx = ox + u * 0.50f

    // 1. Upper 6.0" 16:9 Clamshell Lid (Straight-On Symmetric Front View)
    val lidW = u * 0.78f
    val lidH = u * 0.40f
    val lidX = cx - lidW / 2f
    val lidY = oy + u * 0.055f
    val lidCr = CornerRadius(u * 0.046f, u * 0.046f)

    if (fp > 0.01f) {
        // Outer subtle 3D bottom rim depth
        drawRoundRect(
            color = p.shellSide.copy(alpha = fp),
            topLeft = Offset(lidX, lidY + u * 0.010f),
            size = Size(lidW, lidH),
            cornerRadius = lidCr
        )
        // Matte-black upper clamshell lid body
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    androidx.compose.ui.graphics.lerp(p.shellTop, Color.White, 0.10f).copy(alpha = fp),
                    p.shellTop.copy(alpha = fp),
                    p.shellFront.copy(alpha = fp)
                ),
                startY = lidY,
                endY = lidY + lidH
            ),
            topLeft = Offset(lidX, lidY),
            size = Size(lidW, lidH),
            cornerRadius = lidCr
        )
    } else {
        drawRoundRect(
            color = Color(0xFF07090F),
            topLeft = Offset(lidX, lidY),
            size = Size(lidW, lidH),
            cornerRadius = lidCr
        )
    }
    drawRoundRect(
        color = contourColor,
        topLeft = Offset(lidX, lidY),
        size = Size(lidW, lidH),
        cornerRadius = lidCr,
        style = Stroke(width = strokeW)
    )

    // Top 6.0" 16:9 AMOLED Panel
    val topScrW = lidW * 0.88f
    val topScrH = lidH * 0.80f
    val topScrX = cx - topScrW / 2f
    val topScrY = lidY + (lidH - topScrH) / 2f
    drawHandheldAmoledPanel(
        x = topScrX,
        y = topScrY,
        w = topScrW,
        h = topScrH,
        radius = u * 0.022f,
        p = p,
        isLit = screensLit,
        fillProgress = fp,
        subContour = subContourColor
    )

    if (screensLit && showAndroidLogo && fp > 0.05f) {
        drawClassicGreenAndroidHead(
            cx = topScrX + topScrW * 0.50f,
            cy = topScrY + topScrH * 0.58f,
            headRadius = topScrH * 0.34f,
            alpha = fp,
            isFocused = p.isFocused
        )
    } else if (screensLit && showScreenLayoutPreview && fp > 0.05f) {
        // Dual-screen Top Showcase UI Preview (slim HUD bar + 3D Coverflow trio)
        val uiAlpha = 0.85f * fp
        drawRoundRect(
            color = cyanRing.copy(alpha = 0.28f * uiAlpha),
            topLeft = Offset(topScrX + topScrW * 0.30f, topScrY + topScrH * 0.09f),
            size = Size(topScrW * 0.40f, topScrH * 0.09f),
            cornerRadius = CornerRadius(u * 0.015f, u * 0.015f)
        )
        // Left & right side coverflow cards
        val sideW = topScrW * 0.18f
        val sideH = topScrH * 0.44f
        val sideY = topScrY + topScrH * 0.32f
        drawRoundRect(
            color = Color(0xFFA855F7).copy(alpha = 0.30f * uiAlpha),
            topLeft = Offset(topScrX + topScrW * 0.14f, sideY),
            size = Size(sideW, sideH),
            cornerRadius = CornerRadius(u * 0.014f, u * 0.014f)
        )
        drawRoundRect(
            color = Color(0xFFA855F7).copy(alpha = 0.30f * uiAlpha),
            topLeft = Offset(topScrX + topScrW * 0.68f, sideY),
            size = Size(sideW, sideH),
            cornerRadius = CornerRadius(u * 0.014f, u * 0.014f)
        )
        // Center hero showcase card
        val heroW = topScrW * 0.26f
        val heroH = topScrH * 0.54f
        val heroX = cx - heroW / 2f
        val heroY = topScrY + topScrH * 0.26f
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(cyanRing.copy(alpha = 0.52f * uiAlpha), Color(0xFF3B82F6).copy(alpha = 0.32f * uiAlpha)),
                startY = heroY,
                endY = heroY + heroH
            ),
            topLeft = Offset(heroX, heroY),
            size = Size(heroW, heroH),
            cornerRadius = CornerRadius(u * 0.016f, u * 0.016f)
        )
        drawRoundRect(
            color = cyanRing.copy(alpha = 0.85f * uiAlpha),
            topLeft = Offset(heroX, heroY),
            size = Size(heroW, heroH),
            cornerRadius = CornerRadius(u * 0.016f, u * 0.016f),
            style = Stroke(width = p.strokePx * 0.85f)
        )
    }

    // 2. Symmetric L1/R1 Shoulder Bumpers + Center Cylindrical Hinge Barrel
    val hingeY = lidY + lidH - u * 0.004f
    val hingeH = u * 0.046f
    val shoulderW = u * 0.14f
    val shoulderH = u * 0.032f
    val shoulderCr = CornerRadius(u * 0.014f, u * 0.014f)

    listOf(lidX + u * 0.015f, lidX + lidW - shoulderW - u * 0.015f).forEach { sx ->
        if (fp > 0.01f) {
            drawRoundRect(
                color = Color(0xFF323948).copy(alpha = fp),
                topLeft = Offset(sx, hingeY + u * 0.007f),
                size = Size(shoulderW, shoulderH),
                cornerRadius = shoulderCr
            )
        }
        drawRoundRect(
            color = subContourColor,
            topLeft = Offset(sx, hingeY + u * 0.007f),
            size = Size(shoulderW, shoulderH),
            cornerRadius = shoulderCr,
            style = Stroke(width = strokeW * 0.8f)
        )
    }

    val barrelW = lidW * 0.72f
    val barrelX = cx - barrelW / 2f
    val barrelCr = CornerRadius(hingeH * 0.5f, hingeH * 0.5f)
    if (fp > 0.01f) {
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(
                    Color(0xFF394152).copy(alpha = fp),
                    Color(0xFF1A1E28).copy(alpha = fp),
                    Color(0xFF0E1117).copy(alpha = fp)
                ),
                startY = hingeY,
                endY = hingeY + hingeH
            ),
            topLeft = Offset(barrelX, hingeY),
            size = Size(barrelW, hingeH),
            cornerRadius = barrelCr
        )
    } else {
        drawRoundRect(
            color = Color(0xFF07090F),
            topLeft = Offset(barrelX, hingeY),
            size = Size(barrelW, hingeH),
            cornerRadius = barrelCr
        )
    }
    drawRoundRect(
        color = contourColor,
        topLeft = Offset(barrelX, hingeY),
        size = Size(barrelW, hingeH),
        cornerRadius = barrelCr,
        style = Stroke(width = strokeW * 0.9f)
    )
    if (screensLit && fp > 0.1f) {
        drawGlowingLed(cx, hingeY + hingeH * 0.50f, u * 0.0085f, p.ledColor.copy(alpha = fp), p.isFocused)
    } else {
        drawCircle(
            color = subContourColor,
            radius = u * 0.007f,
            center = Offset(cx, hingeY + hingeH * 0.50f),
            style = Stroke(width = strokeW * 0.7f)
        )
    }

    // 3. Lower Matte-Black Control Deck (Straight-On Front View)
    val deckW = u * 0.80f
    val deckH = u * 0.405f
    val deckX = cx - deckW / 2f
    val deckY = hingeY + hingeH - u * 0.003f
    val deckCr = CornerRadius(u * 0.068f, u * 0.068f)

    if (fp > 0.01f) {
        drawRoundRect(
            color = p.shellSide.copy(alpha = fp),
            topLeft = Offset(deckX, deckY + u * 0.016f),
            size = Size(deckW, deckH),
            cornerRadius = deckCr
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    androidx.compose.ui.graphics.lerp(p.shellTop, Color.White, 0.08f).copy(alpha = fp),
                    p.shellFront.copy(alpha = fp),
                    androidx.compose.ui.graphics.lerp(p.shellFront, p.shellSide, 0.55f).copy(alpha = fp)
                ),
                startY = deckY,
                endY = deckY + deckH
            ),
            topLeft = Offset(deckX, deckY),
            size = Size(deckW, deckH),
            cornerRadius = deckCr
        )
    } else {
        drawRoundRect(
            color = Color(0xFF07090F),
            topLeft = Offset(deckX, deckY),
            size = Size(deckW, deckH),
            cornerRadius = deckCr
        )
    }
    drawRoundRect(
        color = contourColor,
        topLeft = Offset(deckX, deckY),
        size = Size(deckW, deckH),
        cornerRadius = deckCr,
        style = Stroke(width = strokeW)
    )

    // Centered 3.92" Near-Square Companion AMOLED Touchscreen (1240x1080 ~ 1.15:1)
    val botScrH = deckH * 0.76f
    val botScrW = botScrH * 1.15f
    val botScrX = cx - botScrW / 2f
    val botScrY = deckY + (deckH - botScrH) * 0.44f
    drawHandheldAmoledPanel(
        x = botScrX,
        y = botScrY,
        w = botScrW,
        h = botScrH,
        radius = u * 0.020f,
        p = p,
        isLit = screensLit,
        fillProgress = fp,
        subContour = subContourColor
    )

    if (screensLit && showAndroidLogo && fp > 0.05f) {
        drawClassicGreenAndroidHead(
            cx = topScrX + topScrW * 0.50f,
            cy = topScrY + topScrH * 0.58f,
            headRadius = topScrH * 0.34f,
            alpha = fp,
            isFocused = p.isFocused
        )
    } else if (screensLit && showScreenLayoutPreview && fp > 0.05f) {
        // Companion Bento + Floating Bottom Dock UI Preview
        val uiAlpha = 0.85f * fp
        drawRoundRect(
            color = cyanRing.copy(alpha = 0.26f * uiAlpha),
            topLeft = Offset(botScrX + botScrW * 0.10f, botScrY + botScrH * 0.12f),
            size = Size(botScrW * 0.80f, botScrH * 0.24f),
            cornerRadius = CornerRadius(u * 0.012f, u * 0.012f)
        )
        drawRoundRect(
            color = Color(0xFFA855F7).copy(alpha = 0.26f * uiAlpha),
            topLeft = Offset(botScrX + botScrW * 0.10f, botScrY + botScrH * 0.42f),
            size = Size(botScrW * 0.37f, botScrH * 0.26f),
            cornerRadius = CornerRadius(u * 0.012f, u * 0.012f)
        )
        drawRoundRect(
            color = Color(0xFF38BDF8).copy(alpha = 0.26f * uiAlpha),
            topLeft = Offset(botScrX + botScrW * 0.53f, botScrY + botScrH * 0.42f),
            size = Size(botScrW * 0.37f, botScrH * 0.26f),
            cornerRadius = CornerRadius(u * 0.012f, u * 0.012f)
        )
        // Floating dock pill
        drawRoundRect(
            color = cyanRing.copy(alpha = 0.44f * uiAlpha),
            topLeft = Offset(botScrX + botScrW * 0.20f, botScrY + botScrH * 0.76f),
            size = Size(botScrW * 0.60f, botScrH * 0.13f),
            cornerRadius = CornerRadius(u * 0.02f, u * 0.02f)
        )
    }

    // Left Controls: Upper Cyan-LED Hall Stick + Lower Cross D-Pad
    val leftColX = deckX + (botScrX - deckX) * 0.50f
    drawStraightOnHallStick(
        cx = leftColX,
        cy = deckY + deckH * 0.32f,
        outerR = u * 0.050f,
        ringColor = cyanRing,
        ringLit = screensLit,
        fillProgress = fp,
        strokePx = strokeW,
        subContour = subContourColor
    )
    drawStraightOnDPad(
        cx = leftColX,
        cy = deckY + deckH * 0.69f,
        armLen = u * 0.088f,
        armThick = u * 0.028f,
        fillProgress = fp,
        strokePx = strokeW,
        subContour = subContourColor
    )

    // Right Controls: Upper ABXY Diamond + Lower Cyan-LED Hall Stick
    val rightColX = botScrX + botScrW + (deckX + deckW - (botScrX + botScrW)) * 0.50f
    drawStraightOnAbxyDiamond(
        cx = rightColX,
        cy = deckY + deckH * 0.32f,
        spread = u * 0.036f,
        btnR = u * 0.0145f,
        fillProgress = fp,
        strokePx = strokeW,
        subContour = subContourColor
    )
    drawStraightOnHallStick(
        cx = rightColX,
        cy = deckY + deckH * 0.69f,
        outerR = u * 0.050f,
        ringColor = cyanRing,
        ringLit = screensLit,
        fillProgress = fp,
        strokePx = strokeW,
        subContour = subContourColor
    )

    // Front-lip stereo speaker slits
    val slitY = deckY + deckH * 0.92f
    val slitColor = if (fp > 0.01f) Color(0xFF394152).copy(alpha = 0.4f + 0.6f * fp) else subContourColor
    drawLine(
        color = slitColor,
        start = Offset(deckX + deckW * 0.16f, slitY),
        end = Offset(deckX + deckW * 0.25f, slitY),
        strokeWidth = strokeW * 0.95f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = slitColor,
        start = Offset(deckX + deckW * 0.75f, slitY),
        end = Offset(deckX + deckW * 0.84f, slitY),
        strokeWidth = strokeW * 0.95f,
        cap = StrokeCap.Round
    )
}

/**
 * Straight-on front view of the **AYN Odin 3** single-screen horizontal flagship handheld:
 * - Matte-black contoured ergonomic body with top L1/R1 shoulder bumpers & L2/R2 trigger tips
 * - Seamless edge-to-edge 2.5D curved all-glass front faceplate spanning controls + screen
 * - Centered 6.0" 16:9 AMOLED display flush beneath the all-glass front
 * - Signature cyan (`#22D3EE`) RGB LED rings around asymmetric Hall-effect thumbsticks matching the Thor,
 *   tactile cross D-pad, ABXY diamond, Home/Back/Start/Select micro-pills, and front speaker slits.
 * - Supports [fillProgress] (`0f` = hollow silver-grey monochrome outline, `1f` = rich shaded fill).
 */
internal fun DrawScope.drawAynOdin3StraightOn(
    ox: Float,
    oy: Float,
    u: Float,
    p: Hardware3DPalette,
    screensLit: Boolean = true,
    showScreenLayoutPreview: Boolean = false,
    fillProgress: Float = 1f,
    showAndroidLogo: Boolean = false
) {
    val fp = fillProgress.coerceIn(0f, 1f)
    val monoStroke = Color(0xFF8E97A8).copy(alpha = 0.74f)
    val monoSubStroke = Color(0xFF646D7E).copy(alpha = 0.62f)
    val contourColor = androidx.compose.ui.graphics.lerp(monoStroke, p.outline, fp)
    val subContourColor = androidx.compose.ui.graphics.lerp(monoSubStroke, p.trimLight.copy(alpha = 0.75f), fp)
    val strokeW = p.strokePx * (1.08f - 0.12f * fp)
    val cyanRing = Color(0xFF22D3EE)

    val cx = ox + u * 0.50f
    val bodyW = u * 0.92f
    val bodyH = u * 0.42f
    val bodyX = cx - bodyW / 2f
    val bodyY = oy + u * 0.29f
    val pillRadius = bodyH * 0.46f
    val bodyCr = CornerRadius(pillRadius, pillRadius)

    if (fp > 0.02f) {
        drawStudioFloorShadow(cx, bodyY + bodyH + u * 0.09f, u * 0.44f, u * 0.052f, alpha = 0.54f * fp)
    }

    // 1. Top L1/R1 Shoulder Bumpers + Subtle Inner L2/R2 Trigger Tips
    val bumperW = u * 0.165f
    val bumperH = u * 0.036f
    val bumperY = bodyY - u * 0.017f
    val bumperCr = CornerRadius(u * 0.018f, u * 0.018f)
    listOf(bodyX + u * 0.085f, bodyX + bodyW - bumperW - u * 0.085f).forEach { bx ->
        if (fp > 0.01f) {
            drawRoundRect(
                color = Color(0xFF2D3342).copy(alpha = fp),
                topLeft = Offset(bx, bumperY),
                size = Size(bumperW, bumperH),
                cornerRadius = bumperCr
            )
        }
        drawRoundRect(
            color = subContourColor,
            topLeft = Offset(bx, bumperY),
            size = Size(bumperW, bumperH),
            cornerRadius = bumperCr,
            style = Stroke(width = strokeW * 0.82f)
        )
    }

    // 2. Matte-Black Ergonomic Outer Chassis + Lower Grip Rim
    if (fp > 0.01f) {
        drawRoundRect(
            color = p.shellSide.copy(alpha = fp),
            topLeft = Offset(bodyX, bodyY + u * 0.016f),
            size = Size(bodyW, bodyH),
            cornerRadius = bodyCr
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF2A303D).copy(alpha = fp),
                    Color(0xFF161A23).copy(alpha = fp),
                    Color(0xFF0C0F15).copy(alpha = fp)
                ),
                startY = bodyY,
                endY = bodyY + bodyH
            ),
            topLeft = Offset(bodyX, bodyY),
            size = Size(bodyW, bodyH),
            cornerRadius = bodyCr
        )

        // 3. Seamless Edge-to-Edge 2.5D All-Glass Front Faceplate Inset
        val glassInset = u * 0.013f
        val glassW = bodyW - glassInset * 2f
        val glassH = bodyH - glassInset * 2f
        val glassX = bodyX + glassInset
        val glassY = bodyY + glassInset
        val glassCr = CornerRadius(pillRadius - glassInset, pillRadius - glassInset)

        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF181D27).copy(alpha = 0.96f * fp),
                    Color(0xFF0D1017).copy(alpha = 0.98f * fp),
                    Color(0xFF090B10).copy(alpha = 0.98f * fp)
                ),
                startY = glassY,
                endY = glassY + glassH
            ),
            topLeft = Offset(glassX, glassY),
            size = Size(glassW, glassH),
            cornerRadius = glassCr
        )

        // Subtle continuous all-glass diagonal reflection sweep across the front face
        val frontSheen = Path().apply {
            moveTo(glassX + glassW * 0.16f, glassY)
            lineTo(glassX + glassW * 0.30f, glassY)
            lineTo(glassX + glassW * 0.18f, glassY + glassH)
            lineTo(glassX + glassW * 0.06f, glassY + glassH)
            close()
        }
        drawPath(
            frontSheen,
            color = Color.White.copy(alpha = (if (screensLit) 0.065f else 0.032f) * fp)
        )
        // Fine 2.5D curved glass inner specular rim
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = (if (screensLit) 0.24f else 0.11f) * fp),
                    cyanRing.copy(alpha = (if (screensLit) 0.14f else 0.03f) * fp),
                    Color.Transparent
                ),
                startY = glassY,
                endY = glassY + glassH
            ),
            topLeft = Offset(glassX, glassY),
            size = Size(glassW, glassH),
            cornerRadius = glassCr,
            style = Stroke(width = p.strokePx * 0.75f)
        )
    } else {
        drawRoundRect(
            color = Color(0xFF07090F),
            topLeft = Offset(bodyX, bodyY),
            size = Size(bodyW, bodyH),
            cornerRadius = bodyCr
        )
        val glassInset = u * 0.015f
        drawRoundRect(
            color = monoSubStroke.copy(alpha = 0.38f),
            topLeft = Offset(bodyX + glassInset, bodyY + glassInset),
            size = Size(bodyW - glassInset * 2f, bodyH - glassInset * 2f),
            cornerRadius = CornerRadius(pillRadius - glassInset, pillRadius - glassInset),
            style = Stroke(width = strokeW * 0.65f)
        )
    }

    drawRoundRect(
        color = contourColor,
        topLeft = Offset(bodyX, bodyY),
        size = Size(bodyW, bodyH),
        cornerRadius = bodyCr,
        style = Stroke(width = strokeW)
    )

    // 4. Centered 6.0" 16:9 AMOLED Display Flush Under Seamless All-Glass Front
    val scrH = bodyH * 0.80f
    val scrW = scrH * 1.66f
    val scrX = cx - scrW / 2f
    val scrY = bodyY + (bodyH - scrH) / 2f
    drawHandheldAmoledPanel(
        x = scrX,
        y = scrY,
        w = scrW,
        h = scrH,
        radius = u * 0.020f,
        p = p,
        isLit = screensLit,
        fillProgress = fp,
        subContour = subContourColor
    )

    if (screensLit && showAndroidLogo && fp > 0.05f) {
        drawClassicGreenAndroidHead(
            cx = scrX + scrW * 0.50f,
            cy = scrY + scrH * 0.58f,
            headRadius = scrH * 0.34f,
            alpha = fp,
            isFocused = p.isFocused
        )
    } else if (screensLit && showScreenLayoutPreview && fp > 0.05f) {
        // Single-Screen Split-Pane Layout Preview (Top HUD + Left Hero Art Pane + Right Scrollable Grid/List Pane)
        val uiAlpha = 0.85f * fp
        drawRoundRect(
            color = cyanRing.copy(alpha = 0.28f * uiAlpha),
            topLeft = Offset(scrX + scrW * 0.26f, scrY + scrH * 0.08f),
            size = Size(scrW * 0.48f, scrH * 0.09f),
            cornerRadius = CornerRadius(u * 0.014f, u * 0.014f)
        )
        // Left showcase pane
        val paneY = scrY + scrH * 0.23f
        val paneH = scrH * 0.66f
        val leftW = scrW * 0.38f
        val leftX = scrX + scrW * 0.07f
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(cyanRing.copy(alpha = 0.46f * uiAlpha), Color(0xFF3B82F6).copy(alpha = 0.26f * uiAlpha)),
                startY = paneY,
                endY = paneY + paneH
            ),
            topLeft = Offset(leftX, paneY),
            size = Size(leftW, paneH),
            cornerRadius = CornerRadius(u * 0.015f, u * 0.015f)
        )
        drawRoundRect(
            color = cyanRing.copy(alpha = 0.80f * uiAlpha),
            topLeft = Offset(leftX, paneY),
            size = Size(leftW, paneH),
            cornerRadius = CornerRadius(u * 0.015f, u * 0.015f),
            style = Stroke(width = p.strokePx * 0.8f)
        )
        // Right split grid/rows pane
        val rightX = scrX + scrW * 0.50f
        val rightW = scrW * 0.43f
        val rowH = paneH * 0.27f
        for (row in 0..2) {
            val ry = paneY + row * (rowH + paneH * 0.09f)
            drawRoundRect(
                color = (if (row == 0) cyanRing else Color(0xFFA855F7)).copy(alpha = (if (row == 0) 0.38f else 0.22f) * uiAlpha),
                topLeft = Offset(rightX, ry),
                size = Size(rightW, rowH),
                cornerRadius = CornerRadius(u * 0.011f, u * 0.011f)
            )
        }
    }

    // 5. Left Side Controls (Upper Cyan-LED Hall Stick + Lower Cross D-Pad + Micro System Pills)
    val leftWingCenter = bodyX + (scrX - bodyX) * 0.53f
    drawStraightOnHallStick(
        cx = leftWingCenter,
        cy = bodyY + bodyH * 0.33f,
        outerR = u * 0.048f,
        ringColor = cyanRing,
        ringLit = screensLit,
        fillProgress = fp,
        strokePx = strokeW,
        subContour = subContourColor
    )
    drawStraightOnDPad(
        cx = leftWingCenter + u * 0.006f,
        cy = bodyY + bodyH * 0.68f,
        armLen = u * 0.082f,
        armThick = u * 0.026f,
        fillProgress = fp,
        strokePx = strokeW,
        subContour = subContourColor
    )
    // Back / Home micro pills beside screen bezel
    val pillColor = if (fp > 0.01f) Color(0xFF343C4D).copy(alpha = fp) else Color.Transparent
    listOf(bodyY + bodyH * 0.22f, bodyY + bodyH * 0.80f).forEach { py ->
        drawCircle(color = pillColor, radius = u * 0.0085f, center = Offset(scrX - u * 0.022f, py))
        drawCircle(color = subContourColor, radius = u * 0.0085f, center = Offset(scrX - u * 0.022f, py), style = Stroke(width = strokeW * 0.65f))
    }

    // 6. Right Side Controls (Upper ABXY Diamond + Lower Cyan-LED Hall Stick + Start/Select Micro Pills)
    val rightWingCenter = scrX + scrW + (bodyX + bodyW - (scrX + scrW)) * 0.47f
    drawStraightOnAbxyDiamond(
        cx = rightWingCenter,
        cy = bodyY + bodyH * 0.33f,
        spread = u * 0.035f,
        btnR = u * 0.014f,
        fillProgress = fp,
        strokePx = strokeW,
        subContour = subContourColor
    )
    drawStraightOnHallStick(
        cx = rightWingCenter - u * 0.006f,
        cy = bodyY + bodyH * 0.68f,
        outerR = u * 0.048f,
        ringColor = cyanRing,
        ringLit = screensLit,
        fillProgress = fp,
        strokePx = strokeW,
        subContour = subContourColor
    )
    listOf(bodyY + bodyH * 0.22f, bodyY + bodyH * 0.80f).forEach { py ->
        drawCircle(color = pillColor, radius = u * 0.0085f, center = Offset(scrX + scrW + u * 0.022f, py))
        drawCircle(color = subContourColor, radius = u * 0.0085f, center = Offset(scrX + scrW + u * 0.022f, py), style = Stroke(width = strokeW * 0.65f))
    }

    // Front stereo speaker slits along lower curved glass chin
    val slitY = bodyY + bodyH * 0.90f
    val slitColor = if (fp > 0.01f) Color(0xFF384052).copy(alpha = 0.4f + 0.6f * fp) else subContourColor
    drawLine(
        color = slitColor,
        start = Offset(leftWingCenter - u * 0.028f, slitY),
        end = Offset(leftWingCenter + u * 0.028f, slitY),
        strokeWidth = strokeW * 0.9f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = slitColor,
        start = Offset(rightWingCenter - u * 0.028f, slitY),
        end = Offset(rightWingCenter + u * 0.028f, slitY),
        strokeWidth = strokeW * 0.9f,
        cap = StrokeCap.Round
    )
}

/**
 * Classic glowing green Android head silhouette (semicircular dome, angled antennae, and twin eyes)
 * rendered centered inside the AYN Thor top screen and AYN Odin 3 main screen for the Android folder card.
 */
private fun DrawScope.drawClassicGreenAndroidHead(
    cx: Float,
    cy: Float,
    headRadius: Float,
    alpha: Float,
    isFocused: Boolean
) {
    val androidGreenBright = Color(0xFF3DDC84)
    val androidGreenDeep = Color(0xFF16A34A)
    val glowAlpha = (if (isFocused) 0.42f else 0.28f) * alpha

    // Soft emerald screen aura behind the Android head
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                androidGreenBright.copy(alpha = glowAlpha),
                androidGreenDeep.copy(alpha = glowAlpha * 0.38f),
                Color.Transparent
            ),
            center = Offset(cx, cy - headRadius * 0.25f),
            radius = headRadius * 1.95f
        ),
        radius = headRadius * 1.95f,
        center = Offset(cx, cy - headRadius * 0.25f)
    )

    // Two classic angled antennae with rounded caps
    val antennaStroke = (headRadius * 0.145f).coerceAtLeast(1.4f)
    val antStartY = cy - headRadius * 0.72f
    val antEndY = cy - headRadius * 1.24f
    val antStartDx = headRadius * 0.36f
    val antEndDx = headRadius * 0.68f
    drawLine(
        color = androidGreenBright.copy(alpha = alpha),
        start = Offset(cx - antStartDx, antStartY),
        end = Offset(cx - antEndDx, antEndY),
        strokeWidth = antennaStroke,
        cap = StrokeCap.Round
    )
    drawLine(
        color = androidGreenBright.copy(alpha = alpha),
        start = Offset(cx + antStartDx, antStartY),
        end = Offset(cx + antEndDx, antEndY),
        strokeWidth = antennaStroke,
        cap = StrokeCap.Round
    )

    // Classic semicircular Android head dome (flat bottom edge, crisp semi-circle crown)
    val domeRect = androidx.compose.ui.geometry.Rect(
        left = cx - headRadius,
        top = cy - headRadius,
        right = cx + headRadius,
        bottom = cy + headRadius
    )
    val headPath = Path().apply {
        moveTo(cx - headRadius, cy + headRadius * 0.10f)
        arcTo(
            rect = domeRect,
            startAngleDegrees = 180f,
            sweepAngleDegrees = 180f,
            forceMoveTo = false
        )
        lineTo(cx + headRadius, cy + headRadius * 0.10f)
        close()
    }
    drawPath(
        path = headPath,
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF6EE7B7).copy(alpha = alpha),
                androidGreenBright.copy(alpha = alpha),
                androidGreenDeep.copy(alpha = alpha)
            ),
            startY = cy - headRadius,
            endY = cy + headRadius * 0.12f
        )
    )
    drawPath(
        path = headPath,
        color = Color(0xFFA7F3D0).copy(alpha = (if (isFocused) 0.78f else 0.50f) * alpha),
        style = Stroke(width = (headRadius * 0.07f).coerceAtLeast(0.8f), join = StrokeJoin.Round)
    )

    // Classic twin circular eyes
    val eyeR = (headRadius * 0.115f).coerceAtLeast(1.1f)
    val eyeY = cy - headRadius * 0.36f
    val eyeDx = headRadius * 0.42f
    drawCircle(color = Color(0xFF061018).copy(alpha = alpha), radius = eyeR, center = Offset(cx - eyeDx, eyeY))
    drawCircle(color = Color(0xFF061018).copy(alpha = alpha), radius = eyeR, center = Offset(cx + eyeDx, eyeY))
}

private fun DrawScope.drawHandheldAmoledPanel(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    radius: Float,
    p: Hardware3DPalette,
    isLit: Boolean,
    fillProgress: Float,
    subContour: Color
) {
    val tl = Offset(x, y)
    val sz = Size(w, h)
    val cr = CornerRadius(radius, radius)

    if (fillProgress > 0.01f) {
        drawRoundRect(
            color = Color(0xFF04060A).copy(alpha = fillProgress),
            topLeft = Offset(x - p.strokePx * 0.5f, y - p.strokePx * 0.5f),
            size = Size(w + p.strokePx, h + p.strokePx),
            cornerRadius = cr
        )
        if (isLit) {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        p.screenTop.copy(alpha = fillProgress),
                        p.screenBottom.copy(alpha = fillProgress)
                    ),
                    startY = y,
                    endY = y + h
                ),
                topLeft = tl,
                size = sz,
                cornerRadius = cr
            )
            drawRoundRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF22D3EE).copy(alpha = (if (p.isFocused) 0.30f else 0.18f) * fillProgress),
                        Color(0xFFA855F7).copy(alpha = (if (p.isFocused) 0.14f else 0.07f) * fillProgress),
                        Color.Transparent
                    ),
                    center = Offset(x + w * 0.50f, y + h * 0.48f),
                    radius = maxOf(w, h) * 0.72f
                ),
                topLeft = tl,
                size = sz,
                cornerRadius = cr
            )
        } else {
            // Powered-off matte dark AMOLED screen glass
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A0D13).copy(alpha = fillProgress),
                        Color(0xFF06080C).copy(alpha = fillProgress)
                    ),
                    startY = y,
                    endY = y + h
                ),
                topLeft = tl,
                size = sz,
                cornerRadius = cr
            )
        }

        // Subtle glass glare
        val glare = Path().apply {
            moveTo(x + w * 0.08f, y)
            lineTo(x + w * 0.30f, y)
            lineTo(x + w * 0.12f, y + h)
            lineTo(x, y + h)
            close()
        }
        drawPath(
            glare,
            color = Color.White.copy(alpha = (if (isLit) 0.10f else 0.035f) * fillProgress)
        )
    }

    drawRoundRect(
        color = if (fillProgress > 0.5f && isLit) Color(0xFF38BDF8).copy(alpha = 0.28f * fillProgress) else subContour,
        topLeft = tl,
        size = sz,
        cornerRadius = cr,
        style = Stroke(width = (p.strokePx * 0.75f).coerceAtLeast(0.9f))
    )
}

private fun DrawScope.drawStraightOnHallStick(
    cx: Float,
    cy: Float,
    outerR: Float,
    ringColor: Color,
    ringLit: Boolean,
    fillProgress: Float,
    strokePx: Float,
    subContour: Color
) {
    if (fillProgress > 0.01f) {
        // Recessed stick well
        drawCircle(
            color = Color(0xFF06080E).copy(alpha = fillProgress),
            radius = outerR,
            center = Offset(cx, cy)
        )
        if (ringLit) {
            // Soft outer cyan RGB LED halo + crisp glowing LED ring
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ringColor.copy(alpha = 0.42f * fillProgress),
                        ringColor.copy(alpha = 0.12f * fillProgress),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = outerR * 1.38f
                ),
                radius = outerR * 1.38f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = ringColor.copy(alpha = 0.94f * fillProgress),
                radius = outerR * 0.89f,
                center = Offset(cx, cy),
                style = Stroke(width = (strokePx * 1.05f).coerceAtLeast(1.1f))
            )
        } else {
            drawCircle(
                color = Color(0xFF283040).copy(alpha = fillProgress),
                radius = outerR * 0.88f,
                center = Offset(cx, cy),
                style = Stroke(width = strokePx * 0.75f)
            )
        }
        // Concave textured matte-black thumbstick cap
        drawCircle(
            color = Color(0xFF29303D).copy(alpha = fillProgress),
            radius = outerR * 0.66f,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = Color(0xFF1B202A).copy(alpha = fillProgress),
            radius = outerR * 0.44f,
            center = Offset(cx, cy)
        )
    } else {
        drawCircle(
            color = subContour,
            radius = outerR * 0.92f,
            center = Offset(cx, cy),
            style = Stroke(width = strokePx * 0.85f)
        )
        drawCircle(
            color = subContour.copy(alpha = 0.65f),
            radius = outerR * 0.56f,
            center = Offset(cx, cy),
            style = Stroke(width = strokePx * 0.70f)
        )
    }
}

private fun DrawScope.drawStraightOnDPad(
    cx: Float,
    cy: Float,
    armLen: Float,
    armThick: Float,
    fillProgress: Float,
    strokePx: Float,
    subContour: Color
) {
    val halfL = armLen / 2f
    val halfT = armThick / 2f
    val cross = Path().apply {
        moveTo(cx - halfT, cy - halfL)
        lineTo(cx + halfT, cy - halfL)
        lineTo(cx + halfT, cy - halfT)
        lineTo(cx + halfL, cy - halfT)
        lineTo(cx + halfL, cy + halfT)
        lineTo(cx + halfT, cy + halfT)
        lineTo(cx + halfT, cy + halfL)
        lineTo(cx - halfT, cy + halfL)
        lineTo(cx - halfT, cy + halfT)
        lineTo(cx - halfL, cy + halfT)
        lineTo(cx - halfL, cy - halfT)
        lineTo(cx - halfT, cy - halfT)
        close()
    }
    if (fillProgress > 0.01f) {
        drawPath(cross, color = Color(0xFF2E3544).copy(alpha = fillProgress))
        drawCircle(
            color = Color(0xFF1A1F29).copy(alpha = fillProgress),
            radius = armThick * 0.28f,
            center = Offset(cx, cy)
        )
    }
    drawPath(
        cross,
        color = if (fillProgress > 0.5f) Color(0xFF525D73).copy(alpha = 0.75f * fillProgress) else subContour,
        style = Stroke(width = strokePx * 0.78f, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawStraightOnAbxyDiamond(
    cx: Float,
    cy: Float,
    spread: Float,
    btnR: Float,
    fillProgress: Float,
    strokePx: Float,
    subContour: Color
) {
    val centers = listOf(
        Offset(cx, cy - spread) to Color(0xFF363E4F), // X / Top
        Offset(cx + spread, cy) to Color(0xFF363E4F), // A / Right
        Offset(cx, cy + spread) to Color(0xFF363E4F), // B / Bottom
        Offset(cx - spread, cy) to Color(0xFF363E4F)  // Y / Left
    )
    centers.forEach { (pt, capColor) ->
        if (fillProgress > 0.01f) {
            drawCircle(color = Color(0xFF07090F).copy(alpha = fillProgress), radius = btnR, center = Offset(pt.x, pt.y + btnR * 0.16f))
            drawCircle(color = capColor.copy(alpha = fillProgress), radius = btnR, center = pt)
            drawCircle(
                color = Color.White.copy(alpha = 0.22f * fillProgress),
                radius = btnR * 0.34f,
                center = Offset(pt.x - btnR * 0.22f, pt.y - btnR * 0.22f)
            )
        } else {
            drawCircle(
                color = subContour,
                radius = btnR,
                center = pt,
                style = Stroke(width = strokePx * 0.75f)
            )
        }
    }
}

