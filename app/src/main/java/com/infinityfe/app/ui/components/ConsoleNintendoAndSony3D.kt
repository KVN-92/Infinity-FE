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
// NINTENDO HOME CONSOLES (Angled 3/4 3D Deck + Paired Signature Controller)
// =============================================================================

internal fun DrawScope.drawNes3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    drawStudioFloorShadow(ox + u * 0.48f, oy + u * 0.84f, u * 0.43f, u * 0.08f, alpha = 0.52f)

    // 1. Tapered darker grey lower plinth in 3/4 3D
    val fx = ox + u * 0.06f
    val upperY = oy + u * 0.30f
    val w = u * 0.72f
    val upperH = u * 0.19f
    val lowerH = u * 0.16f
    val dx = u * 0.13f
    val dy = u * 0.14f

    draw3DExtrudedDeck(
        frontX = fx + u * 0.03f,
        frontY = upperY + upperH,
        frontW = w - u * 0.06f,
        frontH = lowerH,
        depthX = dx * 0.90f,
        depthY = dy * 0.45f,
        p = p,
        topColorOverride = Color(0xFF7D8391),
        frontColorOverride = Color(0xFF6B717E),
        sideColorOverride = Color(0xFF474C57)
    )

    // 2. Iconic overhanging light-grey upper NES "toaster" shell
    draw3DExtrudedDeck(
        frontX = fx,
        frontY = upperY,
        frontW = w,
        frontH = upperH,
        depthX = dx,
        depthY = dy,
        p = p
    )

    // 3. Signature black vertical vent band wrapping top deck AND front face on right third
    val stripeFrontX = fx + w * 0.63f
    val stripeW = w * 0.19f
    val topStripe = Path().apply {
        moveTo(stripeFrontX + dx, upperY - dy)
        lineTo(stripeFrontX + stripeW + dx, upperY - dy)
        lineTo(stripeFrontX + stripeW, upperY)
        lineTo(stripeFrontX, upperY)
        close()
    }
    drawPath(topStripe, color = Color(0xFF171A21))
    drawVentSlats(
        x = stripeFrontX + stripeW * 0.14f,
        y = upperY - dy * 0.86f,
        w = stripeW * 0.72f,
        h = dy * 0.74f,
        count = 5,
        horizontal = true,
        color = Color(0xFF3E4350),
        strokeWidth = p.strokePx * 0.7f,
        skewX = dx * 0.74f
    )
    drawRect(
        color = Color(0xFF15181F),
        topLeft = Offset(stripeFrontX, upperY + p.strokePx * 0.5f),
        size = Size(stripeW, upperH + lowerH - p.strokePx)
    )

    // 4. Front-loading hinged cartridge door + red Nintendo text accent stripe
    val doorX = fx + w * 0.06f
    val doorY = upperY + upperH * 0.16f
    val doorW = w * 0.52f
    val doorH = upperH * 0.72f
    drawRoundRect(
        color = Color(0xFF555B68),
        topLeft = Offset(doorX, doorY),
        size = Size(doorW, doorH),
        cornerRadius = CornerRadius(u * 0.01f, u * 0.01f),
        style = Stroke(width = p.strokePx * 0.95f)
    )
    drawLine(
        color = p.primaryAccent,
        start = Offset(doorX + doorW * 0.08f, doorY + doorH * 0.68f),
        end = Offset(doorX + doorW * 0.52f, doorY + doorH * 0.68f),
        strokeWidth = p.strokePx * 1.15f,
        cap = StrokeCap.Round
    )

    // 5. Lower plinth: Red square Power LED + POWER & RESET rectangular buttons + twin 7-pin ports
    val lowY = upperY + upperH + lowerH * 0.34f
    drawGlowingLed(fx + w * 0.10f, lowY + lowerH * 0.18f, u * 0.015f, p.ledColor, p.isFocused)
    drawRoundRect(color = Color(0xFF343842), topLeft = Offset(fx + w * 0.15f, lowY), size = Size(w * 0.12f, lowerH * 0.38f), cornerRadius = CornerRadius(u * 0.008f, u * 0.008f))
    drawRoundRect(color = Color(0xFF343842), topLeft = Offset(fx + w * 0.30f, lowY), size = Size(w * 0.12f, lowerH * 0.38f), cornerRadius = CornerRadius(u * 0.008f, u * 0.008f))
    // Twin dark 7-pin controller sockets inside black band
    drawRoundRect(color = Color(0xFF2E333E), topLeft = Offset(stripeFrontX + stripeW * 0.12f, upperY + upperH + lowerH * 0.18f), size = Size(stripeW * 0.33f, lowerH * 0.58f), cornerRadius = CornerRadius(u * 0.008f, u * 0.008f))
    drawRoundRect(color = Color(0xFF2E333E), topLeft = Offset(stripeFrontX + stripeW * 0.55f, upperY + upperH + lowerH * 0.18f), size = Size(stripeW * 0.33f, lowerH * 0.58f), cornerRadius = CornerRadius(u * 0.008f, u * 0.008f))

    // 6. Paired Foreground NES Rectangular Controller
    drawNesController3D(
        x = ox + u * 0.50f,
        y = oy + u * 0.61f,
        w = u * 0.42f,
        h = u * 0.20f,
        p = p
    )
}

internal fun DrawScope.drawFds3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    drawStudioFloorShadow(ox + u * 0.48f, oy + u * 0.85f, u * 0.42f, u * 0.08f)

    // Lower Crimson Famicom Disk System 3/4 Deck
    val bx = ox + u * 0.08f
    val by = oy + u * 0.53f
    val bw = u * 0.72f
    val bh = u * 0.20f
    draw3DExtrudedDeck(
        frontX = bx,
        frontY = by,
        frontW = bw,
        frontH = bh,
        depthX = u * 0.12f,
        depthY = u * 0.11f,
        p = p,
        topColorOverride = Color(0xFFB91C1C),
        frontColorOverride = Color(0xFF991B1B),
        sideColorOverride = Color(0xFF631010)
    )
    // Yellow Quick-Disk slot & drive LED
    drawRoundRect(color = Color(0xFF14161D), topLeft = Offset(bx + bw * 0.38f, by + bh * 0.30f), size = Size(bw * 0.48f, bh * 0.28f), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))
    drawLine(color = p.secondaryAccent, start = Offset(bx + bw * 0.40f, by + bh * 0.26f), end = Offset(bx + bw * 0.84f, by + bh * 0.26f), strokeWidth = p.strokePx * 1.1f)
    drawGlowingLed(bx + bw * 0.18f, by + bh * 0.48f, u * 0.015f, p.ledColor, p.isFocused)

    // Upper Cream & Maroon Famicom Deck
    val fx = ox + u * 0.13f
    val fy = oy + u * 0.30f
    val fw = u * 0.62f
    val fh = u * 0.18f
    draw3DExtrudedDeck(
        frontX = fx,
        frontY = fy,
        frontW = fw,
        frontH = fh,
        depthX = u * 0.11f,
        depthY = u * 0.12f,
        p = p
    )
    // Maroon cartridge slot & front eject slider
    drawRoundRect(color = Color(0xFF991B1B), topLeft = Offset(fx + fw * 0.24f, fy - u * 0.09f), size = Size(fw * 0.56f, u * 0.055f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
    drawRoundRect(color = Color(0xFF991B1B), topLeft = Offset(fx + fw * 0.36f, fy + fh * 0.28f), size = Size(fw * 0.28f, fh * 0.42f), cornerRadius = CornerRadius(u * 0.012f, u * 0.012f))

    // Foreground Gold & Maroon Famicom Controller
    val cx = ox + u * 0.52f
    val cy = oy + u * 0.64f
    val cw = u * 0.40f
    val ch = u * 0.18f
    val cr = CornerRadius(ch * 0.24f, ch * 0.24f)
    drawRoundRect(color = Color.Black.copy(alpha = 0.68f), topLeft = Offset(cx - p.strokePx, cy), size = Size(cw + p.strokePx * 2f, ch + u * 0.03f), cornerRadius = cr)
    drawRoundRect(color = Color(0xFF881337), topLeft = Offset(cx, cy), size = Size(cw, ch), cornerRadius = cr)
    drawRoundRect(color = Color(0xFFD4AF37), topLeft = Offset(cx + cw * 0.06f, cy + ch * 0.14f), size = Size(cw * 0.88f, ch * 0.72f), cornerRadius = CornerRadius(ch * 0.14f, ch * 0.14f))
    draw3DDPad(cx + cw * 0.22f, cy + ch * 0.50f, ch * 0.48f, ch * 0.16f, Color(0xFF181A20))
    draw3DButtonCap(cx + cw * 0.70f, cy + ch * 0.52f, ch * 0.14f, Color(0xFF181A20))
    draw3DButtonCap(cx + cw * 0.83f, cy + ch * 0.52f, ch * 0.14f, Color(0xFF181A20))
}

internal fun DrawScope.drawSnesNa3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // 100% Authentic North American Boxy Grey & Purple SNES + Foreground NA SNES Controller
    drawStudioFloorShadow(ox + u * 0.48f, oy + u * 0.85f, u * 0.44f, u * 0.085f, alpha = 0.54f)

    val fx = ox + u * 0.05f
    val fy = oy + u * 0.36f
    val fw = u * 0.72f
    val fh = u * 0.22f
    val dx = u * 0.14f
    val dy = u * 0.20f

    // 1. Main boxy pebble-grey NA SNES outer deck in angled 3/4 3D
    draw3DExtrudedDeck(
        frontX = fx,
        frontY = fy,
        frontW = fw,
        frontH = fh,
        depthX = dx,
        depthY = dy,
        p = p
    )

    // 2. Iconic darker slate-grey raised center ridge / cylindrical cartridge crown
    val ridgeX = fx + fw * 0.17f
    val ridgeW = fw * 0.66f
    draw3DExtrudedDeck(
        frontX = ridgeX,
        frontY = fy - dy * 0.16f,
        frontW = ridgeW,
        frontH = u * 0.045f,
        depthX = dx * 0.82f,
        depthY = dy * 0.82f,
        p = p,
        topColorOverride = Color(0xFF8E93A2),
        frontColorOverride = Color(0xFF757A88),
        sideColorOverride = Color(0xFF585C68)
    )
    // Wide horizontal SNES cartridge slot flap on raised slate crown
    val slotPath = Path().apply {
        val sx = ridgeX + ridgeW * 0.10f + dx * 0.44f
        val sy = fy - dy * 0.68f
        moveTo(sx, sy)
        lineTo(sx + ridgeW * 0.80f, sy)
        lineTo(sx + ridgeW * 0.80f - dx * 0.16f, sy + dy * 0.20f)
        lineTo(sx - dx * 0.16f, sy + dy * 0.20f)
        close()
    }
    drawPath(slotPath, color = Color(0xFF1F222A))

    // 3. Twin iconic Dark-Purple NA SNES POWER & RESET slide switches + center sloped grey EJECT bar
    val swY = fy - dy * 0.26f
    val purpleSwitch = p.primaryAccent // #6D4AFF
    drawRoundRect(
        color = purpleSwitch,
        topLeft = Offset(fx + fw * 0.08f + dx * 0.16f, swY),
        size = Size(fw * 0.15f, u * 0.052f),
        cornerRadius = CornerRadius(u * 0.012f, u * 0.012f)
    )
    drawRoundRect(
        color = Color(0xFFA0A5B3),
        topLeft = Offset(fx + fw * 0.36f + dx * 0.16f, swY + u * 0.006f),
        size = Size(fw * 0.28f, u * 0.044f),
        cornerRadius = CornerRadius(u * 0.01f, u * 0.01f)
    )
    drawRoundRect(
        color = purpleSwitch,
        topLeft = Offset(fx + fw * 0.77f + dx * 0.16f, swY),
        size = Size(fw * 0.15f, u * 0.052f),
        cornerRadius = CornerRadius(u * 0.012f, u * 0.012f)
    )

    // 4. Front recessed dark-slate controller port apron + Red Power LED + twin 7-pin D-shaped ports
    drawGlowingLed(fx + fw * 0.10f, fy + fh * 0.30f, u * 0.013f, p.ledColor, p.isFocused)
    val apronX = fx + fw * 0.14f
    val apronY = fy + fh * 0.42f
    val apronW = fw * 0.72f
    val apronH = fh * 0.44f
    drawRoundRect(
        color = Color(0xFF565B68),
        topLeft = Offset(apronX, apronY),
        size = Size(apronW, apronH),
        cornerRadius = CornerRadius(u * 0.015f, u * 0.015f)
    )
    drawRoundRect(
        color = Color(0xFF1A1D24),
        topLeft = Offset(apronX + apronW * 0.08f, apronY + apronH * 0.20f),
        size = Size(apronW * 0.32f, apronH * 0.60f),
        cornerRadius = CornerRadius(u * 0.02f, u * 0.02f)
    )
    drawRoundRect(
        color = Color(0xFF1A1D24),
        topLeft = Offset(apronX + apronW * 0.60f, apronY + apronH * 0.20f),
        size = Size(apronW * 0.32f, apronH * 0.60f),
        cornerRadius = CornerRadius(u * 0.02f, u * 0.02f)
    )

    // 5. Paired Foreground Dog-Bone NA SNES Controller (Grey + Lavender/Purple Buttons)
    drawSnesNaController3D(
        x = ox + u * 0.47f,
        y = oy + u * 0.59f,
        w = u * 0.46f,
        h = u * 0.21f,
        p = p
    )
}

internal fun DrawScope.drawN643D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette, withDd: Boolean) {
    drawStudioFloorShadow(ox + u * 0.48f, oy + u * 0.85f, u * 0.44f, u * 0.08f, alpha = 0.54f)
    val shiftY = if (withDd) -u * 0.06f else 0f
    val fx = ox + u * 0.05f
    val baseY = oy + u * 0.56f + shiftY
    val w = u * 0.74f

    if (withDd) {
        draw3DExtrudedDeck(
            frontX = fx + u * 0.04f,
            frontY = baseY - u * 0.01f,
            frontW = w - u * 0.08f,
            frontH = u * 0.13f,
            depthX = u * 0.10f,
            depthY = u * 0.05f,
            p = p
        )
        drawRoundRect(
            color = p.recess,
            topLeft = Offset(fx + w * 0.22f, baseY + u * 0.035f),
            size = Size(w * 0.48f, u * 0.045f),
            cornerRadius = CornerRadius(u * 0.01f, u * 0.01f)
        )
    }

    // Sculpted Charcoal N64 3/4 Wave-Pod Body with Twin Curved Feet Pods & Center Cartridge Crown
    val shell = Path().apply {
        moveTo(fx, baseY)
        cubicTo(fx - u * 0.02f, baseY - u * 0.22f, fx + u * 0.12f, baseY - u * 0.34f, fx + w * 0.30f, baseY - u * 0.34f)
        cubicTo(fx + w * 0.38f, baseY - u * 0.40f, fx + w * 0.72f, baseY - u * 0.40f, fx + w * 0.80f, baseY - u * 0.33f)
        cubicTo(fx + w * 1.02f, baseY - u * 0.32f, fx + w * 1.10f, baseY - u * 0.18f, fx + w * 1.02f, baseY - u * 0.02f)
        quadraticTo(fx + w * 0.88f, baseY + u * 0.05f, fx + w * 0.74f, baseY + u * 0.01f)
        quadraticTo(fx + w * 0.50f, baseY - u * 0.02f, fx + w * 0.26f, baseY + u * 0.02f)
        quadraticTo(fx + w * 0.10f, baseY + u * 0.05f, fx, baseY)
        close()
    }
    drawPath(shell, brush = p.topDeckBrush(baseY - u * 0.40f, baseY + u * 0.05f))
    drawPath(shell, color = p.outline, style = Stroke(width = p.strokePx, join = StrokeJoin.Round))

    // Curved Cartridge Slot + Expansion Pak Lid on Top Deck
    drawRoundRect(
        color = p.recess,
        topLeft = Offset(fx + w * 0.33f, baseY - u * 0.33f),
        size = Size(w * 0.42f, u * 0.065f),
        cornerRadius = CornerRadius(u * 0.02f, u * 0.02f)
    )
    drawRoundRect(
        color = Color(0xFF232730),
        topLeft = Offset(fx + w * 0.44f, baseY - u * 0.23f),
        size = Size(w * 0.18f, u * 0.055f),
        cornerRadius = CornerRadius(u * 0.015f, u * 0.015f)
    )
    // Grey Power Slider & Reset Button + Glowing Red Front LED
    drawRoundRect(color = p.trimLight, topLeft = Offset(fx + w * 0.18f, baseY - u * 0.24f), size = Size(u * 0.065f, u * 0.038f), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))
    drawCircle(color = p.trimLight, radius = u * 0.024f, center = Offset(fx + w * 0.82f, baseY - u * 0.22f))
    drawGlowingLed(fx + w * 0.50f, baseY - u * 0.14f, u * 0.016f, p.ledColor, p.isFocused)

    // 4 Iconic Light-Grey Semicircular Controller Ports Across Front Lip
    listOf(0.16f, 0.34f, 0.54f, 0.72f).forEach { frac ->
        val px = fx + w * frac
        drawRoundRect(
            color = p.trimLight,
            topLeft = Offset(px, baseY - u * 0.085f),
            size = Size(u * 0.075f, u * 0.058f),
            cornerRadius = CornerRadius(u * 0.022f, u * 0.022f)
        )
        drawRoundRect(
            color = p.recess,
            topLeft = Offset(px + u * 0.013f, baseY - u * 0.070f),
            size = Size(u * 0.049f, u * 0.034f),
            cornerRadius = CornerRadius(u * 0.012f, u * 0.012f)
        )
    }

    // Paired Foreground Three-Prong N64 Trident Controller
    drawN64TridentController3D(
        x = ox + u * 0.52f,
        y = oy + u * 0.53f,
        w = u * 0.42f,
        h = u * 0.34f,
        p = p
    )
}

internal fun DrawScope.drawGameCube3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    drawStudioFloorShadow(ox + u * 0.48f, oy + u * 0.86f, u * 0.43f, u * 0.085f, alpha = 0.55f)

    val fx = ox + u * 0.09f
    val fy = oy + u * 0.30f
    val fw = u * 0.48f
    val fh = u * 0.46f
    val dx = u * 0.16f
    val dy = u * 0.15f

    // Rear Grey Carrying Handle Loop Peeking Behind Cube
    drawRoundRect(
        color = Color(0xFF9EA4B3),
        topLeft = Offset(fx + dx + fw * 0.20f, fy - dy - u * 0.045f),
        size = Size(fw * 0.62f, u * 0.07f),
        cornerRadius = CornerRadius(u * 0.025f, u * 0.025f),
        style = Stroke(width = p.strokePx * 2.2f)
    )

    // True 3/4 3D Indigo Purple GameCube Chassis
    draw3DExtrudedDeck(
        frontX = fx,
        frontY = fy,
        frontW = fw,
        frontH = fh,
        depthX = dx,
        depthY = dy,
        p = p
    )

    // Top Black Circular Mini-DVD Lid & Jewel + Glowing Orange Power LED
    val topCx = fx + fw * 0.50f + dx * 0.52f
    val topCy = fy - dy * 0.52f
    drawOval(
        color = Color(0xFF181A22),
        topLeft = Offset(topCx - fw * 0.32f, topCy - dy * 0.34f),
        size = Size(fw * 0.64f, dy * 0.68f)
    )
    drawGlowingLed(fx + fw * 0.50f + dx * 0.15f, fy - dy * 0.14f, u * 0.015f, p.ledColor, p.isFocused)

    // Recessed Light-Grey Front Controller & Memory-Card Faceplate
    val faceX = fx + fw * 0.08f
    val faceY = fy + fh * 0.10f
    val faceW = fw * 0.84f
    val faceH = fh * 0.78f
    drawRoundRect(
        color = p.trimLight,
        topLeft = Offset(faceX, faceY),
        size = Size(faceW, faceH),
        cornerRadius = CornerRadius(u * 0.03f, u * 0.03f)
    )
    // Black central GameCube badge above Memory Slots
    drawRoundRect(
        color = Color(0xFF161820),
        topLeft = Offset(faceX + faceW * 0.34f, faceY - fh * 0.04f),
        size = Size(faceW * 0.32f, fh * 0.11f),
        cornerRadius = CornerRadius(u * 0.012f, u * 0.012f)
    )
    // 4 Circular Controller Ports Across Upper Faceplate
    val portY = faceY + faceH * 0.32f
    listOf(0.15f, 0.38f, 0.62f, 0.85f).forEach { frac ->
        drawCircle(color = Color(0xFF1E222B), radius = u * 0.033f, center = Offset(faceX + faceW * frac, portY))
        drawCircle(color = Color(0xFF6B7280), radius = u * 0.014f, center = Offset(faceX + faceW * frac, portY))
    }
    // Twin Horizontal Memory Card Slots A & B Below
    drawRoundRect(color = Color(0xFF2B303C), topLeft = Offset(faceX + faceW * 0.10f, faceY + faceH * 0.66f), size = Size(faceW * 0.34f, faceH * 0.16f), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))
    drawRoundRect(color = Color(0xFF2B303C), topLeft = Offset(faceX + faceW * 0.56f, faceY + faceH * 0.66f), size = Size(faceW * 0.34f, faceH * 0.16f), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))

    // Side cooling vent grid on right 3D face
    drawVentSlats(
        x = fx + fw + dx * 0.24f,
        y = fy + fh * 0.22f,
        w = dx * 0.50f,
        h = fh * 0.42f,
        count = 5,
        horizontal = true,
        color = Color(0xFF1A1347),
        strokeWidth = p.strokePx * 0.8f
    )

    // Paired Foreground Indigo GameCube Controller (with Yellow C-Stick!)
    drawGameCubeController3D(
        x = ox + u * 0.50f,
        y = oy + u * 0.55f,
        w = u * 0.44f,
        h = u * 0.31f,
        p = p
    )
}

internal fun DrawScope.drawWii3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    drawStudioFloorShadow(ox + u * 0.48f, oy + u * 0.87f, u * 0.38f, u * 0.075f)

    // Angled 3/4 Silver Wii Stand Base
    val stand = Path().apply {
        moveTo(ox + u * 0.16f, oy + u * 0.84f)
        lineTo(ox + u * 0.58f, oy + u * 0.84f)
        lineTo(ox + u * 0.68f, oy + u * 0.76f)
        lineTo(ox + u * 0.26f, oy + u * 0.76f)
        close()
    }
    drawPath(stand, color = Color(0xFFB4BCCB))
    drawPath(stand, color = p.outline, style = Stroke(width = p.strokePx * 0.85f))

    // Canted Gloss-White 3/4 Wii Monolith (Front Face + Angled Right Depth Plane + Top Cap)
    val frontFace = Path().apply {
        moveTo(ox + u * 0.28f, oy + u * 0.12f)
        lineTo(ox + u * 0.46f, oy + u * 0.12f)
        lineTo(ox + u * 0.41f, oy + u * 0.79f)
        lineTo(ox + u * 0.23f, oy + u * 0.79f)
        close()
    }
    val sideFace = Path().apply {
        moveTo(ox + u * 0.46f, oy + u * 0.12f)
        lineTo(ox + u * 0.62f, oy + u * 0.08f)
        lineTo(ox + u * 0.57f, oy + u * 0.74f)
        lineTo(ox + u * 0.41f, oy + u * 0.79f)
        close()
    }
    val topFace = Path().apply {
        moveTo(ox + u * 0.28f, oy + u * 0.12f)
        lineTo(ox + u * 0.44f, oy + u * 0.08f)
        lineTo(ox + u * 0.62f, oy + u * 0.08f)
        lineTo(ox + u * 0.46f, oy + u * 0.12f)
        close()
    }
    drawPath(sideFace, color = Color(0xFFCBD5E1))
    drawPath(topFace, color = Color.White)
    drawPath(frontFace, brush = p.frontFaceBrush(oy + u * 0.12f, oy + u * 0.79f))
    drawPath(frontFace, color = p.outline, style = Stroke(width = p.strokePx * 0.85f))
    drawPath(sideFace, color = p.outline, style = Stroke(width = p.strokePx * 0.80f))

    // Signature Glowing Cyan-Blue Vertical Disc Drive Slot!
    drawLine(
        color = p.primaryAccent.copy(alpha = 0.40f),
        start = Offset(ox + u * 0.41f, oy + u * 0.18f),
        end = Offset(ox + u * 0.375f, oy + u * 0.58f),
        strokeWidth = p.strokePx * 4.2f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = p.primaryAccent,
        start = Offset(ox + u * 0.41f, oy + u * 0.18f),
        end = Offset(ox + u * 0.375f, oy + u * 0.58f),
        strokeWidth = p.strokePx * 1.9f,
        cap = StrokeCap.Round
    )
    // Green Power LED + Reset + SD Flap
    drawGlowingLed(ox + u * 0.315f, oy + u * 0.18f, u * 0.012f, p.ledColor, p.isFocused)
    drawRoundRect(
        color = Color(0xFFCBD5E1),
        topLeft = Offset(ox + u * 0.28f, oy + u * 0.36f),
        size = Size(u * 0.045f, u * 0.18f),
        cornerRadius = CornerRadius(u * 0.01f, u * 0.01f)
    )

    // Paired Foreground Gloss-White Wii Remote
    drawWiiRemote3D(
        x = ox + u * 0.65f,
        y = oy + u * 0.28f,
        w = u * 0.17f,
        h = u * 0.56f,
        p = p
    )
}

internal fun DrawScope.drawWiiU3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    drawStudioFloorShadow(ox + u * 0.50f, oy + u * 0.85f, u * 0.44f, u * 0.075f)

    // Background Slim Pill-Rounded Black Wii U Console Deck in 3/4 View
    draw3DExtrudedDeck(
        frontX = ox + u * 0.18f,
        frontY = oy + u * 0.20f,
        frontW = u * 0.58f,
        frontH = u * 0.12f,
        depthX = u * 0.12f,
        depthY = u * 0.08f,
        p = p
    )
    drawLine(color = p.recess, start = Offset(ox + u * 0.26f, oy + u * 0.26f), end = Offset(ox + u * 0.58f, oy + u * 0.26f), strokeWidth = p.strokePx * 1.4f, cap = StrokeCap.Round)
    drawGlowingLed(ox + u * 0.69f, oy + u * 0.26f, u * 0.012f, p.ledColor, p.isFocused)

    // Foreground Iconic Wii U GamePad Tablet Controller with 3D Shell Depth
    val gx = ox + u * 0.07f
    val gy = oy + u * 0.35f
    val gw = u * 0.86f
    val gh = u * 0.46f
    val cr = CornerRadius(u * 0.10f, u * 0.10f)
    drawRoundRect(color = Color.Black.copy(alpha = 0.7f), topLeft = Offset(gx - p.strokePx, gy), size = Size(gw + p.strokePx * 2f, gh + u * 0.045f), cornerRadius = cr)
    drawRoundRect(color = p.shellSide, topLeft = Offset(gx + u * 0.012f, gy + u * 0.032f), size = Size(gw, gh), cornerRadius = cr)
    drawRoundRect(brush = p.topDeckBrush(gy, gy + gh), topLeft = Offset(gx, gy), size = Size(gw, gh), cornerRadius = cr)
    drawRoundRect(color = p.outline, topLeft = Offset(gx, gy), size = Size(gw, gh), cornerRadius = cr, style = Stroke(width = p.strokePx))

    // Wide 16:9 Backlit Central Screen + Camera Dot + Blue Home Ring
    drawEraBacklitScreen(gx + gw * 0.23f, gy + gh * 0.15f, gw * 0.54f, gh * 0.65f, u * 0.022f, p)
    drawCircle(color = p.recess, radius = u * 0.011f, center = Offset(gx + gw * 0.50f, gy + gh * 0.075f))
    drawGlowingLed(gx + gw * 0.50f, gy + gh * 0.89f, u * 0.014f, p.primaryAccent, p.isFocused)

    // Signature Top-Mounted Symmetrical Dual Thumbsticks + Lower D-Pad & ABXY
    draw3DThumbstick(gx + gw * 0.115f, gy + gh * 0.30f, u * 0.048f, Color(0xFF2D323E), p)
    draw3DThumbstick(gx + gw * 0.885f, gy + gh * 0.30f, u * 0.048f, Color(0xFF2D323E), p)
    draw3DDPad(gx + gw * 0.115f, gy + gh * 0.65f, u * 0.09f, u * 0.030f, Color(0xFF2D323E))
    val rx = gx + gw * 0.885f
    val ry = gy + gh * 0.65f
    val sp = u * 0.035f
    draw3DButtonCap(rx, ry - sp, u * 0.015f, Color(0xFF2D323E))
    draw3DButtonCap(rx + sp, ry, u * 0.015f, Color(0xFF2D323E))
    draw3DButtonCap(rx, ry + sp, u * 0.015f, Color(0xFF2D323E))
    draw3DButtonCap(rx - sp, ry, u * 0.015f, Color(0xFF2D323E))
}

internal fun DrawScope.drawSwitch3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Angled 3/4 3D Nintendo Switch with Neon Blue Left Joy-Con & Neon Red Right Joy-Con
    drawStudioFloorShadow(ox + u * 0.50f, oy + u * 0.80f, u * 0.45f, u * 0.07f, alpha = 0.52f)

    val x = ox + u * 0.05f
    val y = oy + u * 0.25f
    val w = u * 0.90f
    val h = u * 0.46f
    val joyW = w * 0.175f
    val tabX = x + joyW
    val tabW = w - joyW * 2f
    val cr = u * 0.105f
    val depthX = u * 0.018f
    val depthY = u * 0.032f

    val neonBlue = Color(0xFF00C3E3)
    val neonBlueDark = Color(0xFF007E99)
    val neonRed = Color(0xFFFF4554)
    val neonRedDark = Color(0xFFA8202C)

    // Dark L & R Shoulder Bumpers Peeking at Top Corners
    drawRoundRect(color = Color(0xFF1A1D24), topLeft = Offset(x + u * 0.02f, y - u * 0.022f), size = Size(joyW * 0.82f, u * 0.04f), cornerRadius = CornerRadius(u * 0.02f, u * 0.02f))
    drawRoundRect(color = Color(0xFF1A1D24), topLeft = Offset(x + w - joyW * 0.82f - u * 0.02f, y - u * 0.022f), size = Size(joyW * 0.82f, u * 0.04f), cornerRadius = CornerRadius(u * 0.02f, u * 0.02f))

    fun leftJoyPath(dx: Float, dy: Float) = Path().apply {
        moveTo(tabX + dx, y + dy)
        lineTo(x + cr + dx, y + dy)
        quadraticTo(x + dx, y + dy, x + dx, y + cr + dy)
        lineTo(x + dx, y + h - cr + dy)
        quadraticTo(x + dx, y + h + dy, x + cr + dx, y + h + dy)
        lineTo(tabX + dx, y + h + dy)
        close()
    }
    fun rightJoyPath(dx: Float, dy: Float) = Path().apply {
        moveTo(tabX + tabW + dx, y + dy)
        lineTo(x + w - cr + dx, y + dy)
        quadraticTo(x + w + dx, y + dy, x + w + dx, y + cr + dy)
        lineTo(x + w + dx, y + h - cr + dy)
        quadraticTo(x + w + dx, y + h + dy, x + w - cr + dx, y + h + dy)
        lineTo(tabX + tabW + dx, y + h + dy)
        close()
    }

    // 3D Bottom/Side Extrusion Depth
    drawPath(leftJoyPath(depthX, depthY), color = neonBlueDark)
    drawRect(color = p.shellSide, topLeft = Offset(tabX + depthX, y + depthY), size = Size(tabW, h))
    drawPath(rightJoyPath(depthX, depthY), color = neonRedDark)

    // Front Neon Blue Left Joy-Con
    val leftFront = leftJoyPath(0f, 0f)
    drawPath(leftFront, brush = Brush.verticalGradient(listOf(lerp(neonBlue, Color.White, 0.14f), neonBlue), startY = y, endY = y + h))
    drawPath(leftFront, color = Color.White.copy(alpha = 0.40f), style = Stroke(width = p.strokePx * 0.85f))

    // Front Neon Red Right Joy-Con
    val rightFront = rightJoyPath(0f, 0f)
    drawPath(rightFront, brush = Brush.verticalGradient(listOf(lerp(neonRed, Color.White, 0.14f), neonRed), startY = y, endY = y + h))
    drawPath(rightFront, color = Color.White.copy(alpha = 0.40f), style = Stroke(width = p.strokePx * 0.85f))

    // Matte-Black Center Switch Tablet & Vivid 16:9 Backlit Screen
    drawRect(brush = p.topDeckBrush(y, y + h), topLeft = Offset(tabX, y), size = Size(tabW, h))
    drawRect(color = p.outline, topLeft = Offset(tabX, y), size = Size(tabW, h), style = Stroke(width = p.strokePx * 0.9f))
    drawEraBacklitScreen(tabX + tabW * 0.065f, y + h * 0.09f, tabW * 0.87f, h * 0.82f, u * 0.02f, p)

    // Left Joy-Con Controls: - Bar, Upper Stick, Lower 4-Button Directional Diamond, Capture Square
    val lx = x + joyW * 0.52f
    drawLine(color = Color(0xFF1A1E26), start = Offset(lx + joyW * 0.08f, y + h * 0.13f), end = Offset(lx + joyW * 0.28f, y + h * 0.13f), strokeWidth = p.strokePx * 1.3f, cap = StrokeCap.Round)
    draw3DThumbstick(lx, y + h * 0.31f, u * 0.043f, Color(0xFF20242E), p)
    val sp = u * 0.030f
    draw3DButtonCap(lx, y + h * 0.62f - sp, u * 0.013f, Color(0xFF20242E))
    draw3DButtonCap(lx + sp, y + h * 0.62f, u * 0.013f, Color(0xFF20242E))
    draw3DButtonCap(lx, y + h * 0.62f + sp, u * 0.013f, Color(0xFF20242E))
    draw3DButtonCap(lx - sp, y + h * 0.62f, u * 0.013f, Color(0xFF20242E))
    drawRect(color = Color(0xFF20242E), topLeft = Offset(lx + joyW * 0.05f, y + h * 0.81f), size = Size(u * 0.022f, u * 0.022f))

    // Right Joy-Con Controls: + Cross, Upper ABXY, Lower Stick, Home Ring
    val rx = x + w - joyW * 0.52f
    draw3DDPad(rx - joyW * 0.18f, y + h * 0.13f, u * 0.032f, u * 0.011f, Color(0xFF20242E))
    draw3DButtonCap(rx, y + h * 0.31f - sp, u * 0.013f, Color(0xFF20242E))
    draw3DButtonCap(rx + sp, y + h * 0.31f, u * 0.013f, Color(0xFF20242E))
    draw3DButtonCap(rx, y + h * 0.31f + sp, u * 0.013f, Color(0xFF20242E))
    draw3DButtonCap(rx - sp, y + h * 0.31f, u * 0.013f, Color(0xFF20242E))
    draw3DThumbstick(rx, y + h * 0.63f, u * 0.043f, Color(0xFF20242E), p)
    drawCircle(color = Color(0xFF20242E), radius = u * 0.015f, center = Offset(rx - joyW * 0.14f, y + h * 0.82f))
}

// =============================================================================
// NINTENDO HANDHELDS (100% Instant Hardware Accuracy in 3/4 3D View)
// =============================================================================

/**
 * 100% Unmistakable Original Horizontal Indigo Purple Game Boy Advance (AGB-001):
 * - Swooping Indigo purple horizontal wings with 3D bottom/right shell thickness
 * - Curved light-grey L & R shoulder triggers + sculpted light-grey outer side bumper trim
 * - Exact dark-charcoal TRAPEZOIDAL screen lens (wide top, tapered curved chin with silver GBA bar)
 * - Recessed 3:2 era-tinted reflective color TFT screen + glowing green power LED on right bezel
 * - Raised light-grey cross D-pad + stacked vertical START/SELECT ovals on left; angled light-grey B/A + speaker slots on right
 */
internal fun DrawScope.drawIndigoGba3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    drawStudioFloorShadow(ox + u * 0.51f, oy + u * 0.84f, u * 0.44f, u * 0.075f, alpha = 0.55f)

    val cx = ox + u * 0.49f
    val cy = oy + u * 0.48f
    val w = u * 0.89f
    val h = u * 0.53f
    val x = cx - w / 2f
    val y = cy - h / 2f
    val depthX = u * 0.022f
    val depthY = u * 0.036f
    val lightGrey = Color(0xFFD2D7E2)
    val midGrey = Color(0xFF98A0B0)

    // 1. Top Game Boy Advance Cartridge Lip Peeking Behind Center Spine
    drawRoundRect(
        color = Color(0xFF3A3F4B),
        topLeft = Offset(cx - w * 0.19f, y - u * 0.022f),
        size = Size(w * 0.38f, u * 0.05f),
        cornerRadius = CornerRadius(u * 0.015f, u * 0.015f)
    )

    // 2. Signature Curved Light-Grey L & R Shoulder Bumpers
    val leftShoulder = Path().apply {
        moveTo(x + w * 0.05f, y + h * 0.13f)
        quadraticTo(x + w * 0.10f, y - h * 0.06f, x + w * 0.28f, y + h * 0.02f)
        lineTo(x + w * 0.28f, y + h * 0.12f)
        close()
    }
    val rightShoulder = Path().apply {
        moveTo(x + w * 0.72f, y + h * 0.02f)
        quadraticTo(x + w * 0.90f, y - h * 0.06f, x + w * 0.95f, y + h * 0.13f)
        lineTo(x + w * 0.72f, y + h * 0.12f)
        close()
    }
    drawPath(leftShoulder, color = lightGrey)
    drawPath(leftShoulder, color = midGrey, style = Stroke(width = p.strokePx * 0.75f))
    drawPath(rightShoulder, color = lightGrey)
    drawPath(rightShoulder, color = midGrey, style = Stroke(width = p.strokePx * 0.75f))

    fun gbaBodyPath(dx: Float, dy: Float) = Path().apply {
        // Gentle concave top center waist between L & R shoulders
        moveTo(x + w * 0.13f + dx, y + h * 0.06f + dy)
        quadraticTo(cx + dx, y + h * 0.01f + dy, x + w * 0.87f + dx, y + h * 0.06f + dy)
        // Flared ergonomic right wing
        cubicTo(
            x + w * 1.03f + dx, y + h * 0.14f + dy,
            x + w * 1.02f + dx, y + h * 0.84f + dy,
            x + w * 0.83f + dx, y + h * 0.93f + dy
        )
        // Curved bottom chin under trapezoidal lens
        quadraticTo(cx + dx, y + h * 1.03f + dy, x + w * 0.17f + dx, y + h * 0.93f + dy)
        // Flared ergonomic left wing
        cubicTo(
            x - w * 0.02f + dx, y + h * 0.84f + dy,
            x - w * 0.03f + dx, y + h * 0.14f + dy,
            x + w * 0.13f + dx, y + h * 0.06f + dy
        )
        close()
    }

    // 3. Angled 3/4 3D Bottom & Right Dark-Indigo Shell Extrusion + Grey Side Bumper Seam
    val extrusion = gbaBodyPath(depthX, depthY)
    drawPath(extrusion, color = p.shellSide)
    drawPath(
        gbaBodyPath(depthX * 0.5f, depthY * 0.5f),
        color = midGrey.copy(alpha = 0.75f),
        style = Stroke(width = p.strokePx * 1.3f)
    )

    // 4. Main Indigo Purple AGB-001 Contoured Front Shell
    val frontBody = gbaBodyPath(0f, 0f)
    drawPath(
        frontBody,
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF6354CE),
                p.shellTop,
                p.shellFront
            ),
            startY = y,
            endY = y + h
        )
    )

    // Sculpted Light-Grey Outer Side Grip Bumper Strips (Authentic AGB-001 Side Trim!)
    drawArc(
        color = lightGrey,
        startAngle = 148f,
        sweepAngle = 64f,
        useCenter = false,
        topLeft = Offset(x - u * 0.005f, y + h * 0.12f),
        size = Size(w * 0.22f, h * 0.76f),
        style = Stroke(width = p.strokePx * 1.8f, cap = StrokeCap.Round)
    )
    drawArc(
        color = lightGrey,
        startAngle = -32f,
        sweepAngle = 64f,
        useCenter = false,
        topLeft = Offset(x + w * 0.78f + u * 0.005f, y + h * 0.12f),
        size = Size(w * 0.22f, h * 0.76f),
        style = Stroke(width = p.strokePx * 1.8f, cap = StrokeCap.Round)
    )

    drawPath(frontBody, color = p.outline, style = Stroke(width = p.strokePx * 0.95f))

    // 5. SIGNATURE AGB-001 DARK-CHARCOAL TRAPEZOIDAL SCREEN LENS BEZEL
    // Wider across top, angled inward down left/right sides to a curved lower chin!
    val lensTopHalfW = w * 0.275f
    val lensBotHalfW = w * 0.215f
    val lensTopY = y + h * 0.10f
    val lensBotY = y + h * 0.87f
    val lensPath = Path().apply {
        moveTo(cx - lensTopHalfW + u * 0.03f, lensTopY)
        quadraticTo(cx, lensTopY - h * 0.015f, cx + lensTopHalfW - u * 0.03f, lensTopY)
        quadraticTo(cx + lensTopHalfW, lensTopY, cx + lensTopHalfW - u * 0.005f, lensTopY + u * 0.035f)
        lineTo(cx + lensBotHalfW, lensBotY - u * 0.045f)
        // Curved GBA bottom chin
        quadraticTo(cx, lensBotY + h * 0.055f, cx - lensBotHalfW, lensBotY - u * 0.045f)
        lineTo(cx - lensTopHalfW + u * 0.005f, lensTopY + u * 0.035f)
        quadraticTo(cx - lensTopHalfW, lensTopY, cx - lensTopHalfW + u * 0.03f, lensTopY)
        close()
    }
    drawPath(
        lensPath,
        brush = Brush.verticalGradient(
            listOf(Color(0xFF262A34), Color(0xFF161920)),
            startY = lensTopY,
            endY = lensBotY
        )
    )
    drawPath(
        lensPath,
        color = Color.White.copy(alpha = 0.20f),
        style = Stroke(width = p.strokePx * 0.75f, join = StrokeJoin.Round)
    )

    // 6. Recessed 3:2 Era-Tinted Reflective Color TFT Screen + Silver "GAME BOY ADVANCE" Chin Bar + Green Power LED
    val scrW = w * 0.42f
    val scrH = h * 0.54f
    drawEraBacklitScreen(cx - scrW / 2f, y + h * 0.18f, scrW, scrH, u * 0.014f, p)
    // Silver holographic "GAME BOY ADVANCE" logo bar centered in curved lower lens chin
    drawLine(
        color = Color(0xFFBFC6D6).copy(alpha = 0.78f),
        start = Offset(cx - w * 0.10f, y + h * 0.805f),
        end = Offset(cx + w * 0.10f, y + h * 0.805f),
        strokeWidth = p.strokePx * 1.45f,
        cap = StrokeCap.Round
    )
    // Iconic Green GBA Power LED on Right Bezel Frame
    drawGlowingLed(cx + scrW * 0.56f, y + h * 0.30f, u * 0.011f, p.ledColor, p.isFocused)

    // 7. Left Wing: Raised 3D Light-Grey Cross D-Pad + Stacked Small Grey START / SELECT Ovals
    draw3DDPad(x + w * 0.125f, y + h * 0.42f, u * 0.122f, u * 0.040f, lightGrey, Color(0xFF1E1752))
    drawOval(color = lightGrey, topLeft = Offset(x + w * 0.155f, y + h * 0.66f), size = Size(u * 0.026f, u * 0.042f))
    drawOval(color = lightGrey, topLeft = Offset(x + w * 0.175f, y + h * 0.77f), size = Size(u * 0.026f, u * 0.042f))

    // 8. Right Wing: Slightly Angled Raised Light-Grey B & A Circular Buttons + Speaker Pinhole Slits Below
    draw3DButtonCap(x + w * 0.895f, y + h * 0.38f, u * 0.034f, lightGrey) // A (upper-right)
    draw3DButtonCap(x + w * 0.805f, y + h * 0.46f, u * 0.034f, lightGrey) // B (lower-left)

    // Molded AGB-001 Speaker Grille Slots on Lower-Right Wing
    for (i in 0..4) {
        val sx = x + w * (0.78f + i * 0.024f)
        drawLine(
            color = Color(0xFF1D164E),
            start = Offset(sx, y + h * 0.65f),
            end = Offset(sx - u * 0.015f, y + h * 0.78f),
            strokeWidth = p.strokePx * 0.85f,
            cap = StrokeCap.Round
        )
    }
}

internal fun DrawScope.drawGameBoyDmg3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Angled 3/4 3D Classic Putty-Grey DMG-01 with Pea-Green LCD & Burgundy A/B Buttons
    drawStudioFloorShadow(ox + u * 0.52f, oy + u * 0.93f, u * 0.30f, u * 0.055f, alpha = 0.54f)

    val x = ox + u * 0.22f
    val y = oy + u * 0.06f
    val w = u * 0.52f
    val h = u * 0.84f
    val sm = u * 0.038f
    val bigR = u * 0.15f
    val depthX = u * 0.038f
    val depthY = u * 0.024f

    fun dmgPath(dx: Float, dy: Float) = Path().apply {
        moveTo(x + sm + dx, y + dy)
        lineTo(x + w - sm + dx, y + dy)
        quadraticTo(x + w + dx, y + dy, x + w + dx, y + sm + dy)
        lineTo(x + w + dx, y + h - bigR + dy)
        quadraticTo(x + w + dx, y + h + dy, x + w - bigR + dx, y + h + dy)
        lineTo(x + sm + dx, y + h + dy)
        quadraticTo(x + dx, y + h + dy, x + dx, y + h - sm + dy)
        lineTo(x + dx, y + sm + dy)
        quadraticTo(x + dx, y + dy, x + sm + dx, y + dy)
        close()
    }

    // 3D Right/Bottom Shell Thickness
    drawPath(dmgPath(depthX, depthY), color = p.shellSide)

    // Front Putty-Grey DMG-01 Shell
    val front = dmgPath(0f, 0f)
    drawPath(front, brush = p.topDeckBrush(y, y + h))
    drawPath(front, color = p.outline, style = Stroke(width = p.strokePx * 0.95f))

    // Molded Horizontal Groove Near Top Edge
    drawLine(color = p.shellSide, start = Offset(x + u * 0.02f, y + h * 0.045f), end = Offset(x + w - u * 0.02f, y + h * 0.045f), strokeWidth = p.strokePx * 0.8f)

    // Dark Slate Screen Lens Bezel (with rounded bottom-right corner matching shell!) + Maroon/Navy Border Lines
    val lx = x + w * 0.09f
    val ly = y + h * 0.08f
    val lw = w * 0.82f
    val lh = h * 0.38f
    drawRoundRect(color = Color(0xFF545864), topLeft = Offset(lx, ly), size = Size(lw, lh), cornerRadius = CornerRadius(u * 0.035f, u * 0.035f))
    drawLine(color = p.primaryAccent, start = Offset(lx + lw * 0.06f, ly + lh * 0.10f), end = Offset(lx + lw * 0.94f, ly + lh * 0.10f), strokeWidth = p.strokePx * 0.75f)
    drawGlowingLed(lx + lw * 0.08f, ly + lh * 0.48f, u * 0.011f, p.ledColor, p.isFocused)

    // Authentic Pea-Green Dot-Matrix Backlit LCD!
    drawEraBacklitScreen(lx + lw * 0.16f, ly + lh * 0.16f, lw * 0.68f, lh * 0.70f, u * 0.012f, p, dotMatrixGrid = true)

    // Black Cross D-Pad + Angled Burgundy/Magenta B & A Buttons + Angled Rubber Select/Start
    draw3DDPad(x + w * 0.25f, y + h * 0.63f, u * 0.135f, u * 0.044f, Color(0xFF1A1D24))
    draw3DButtonCap(x + w * 0.80f, y + h * 0.59f, u * 0.040f, p.primaryAccent) // A
    draw3DButtonCap(x + w * 0.63f, y + h * 0.66f, u * 0.040f, p.primaryAccent) // B
    drawLine(color = Color(0xFF5D616E), start = Offset(x + w * 0.31f, y + h * 0.82f), end = Offset(x + w * 0.43f, y + h * 0.78f), strokeWidth = p.strokePx * 1.9f, cap = StrokeCap.Round)
    drawLine(color = Color(0xFF5D616E), start = Offset(x + w * 0.49f, y + h * 0.82f), end = Offset(x + w * 0.61f, y + h * 0.78f), strokeWidth = p.strokePx * 1.9f, cap = StrokeCap.Round)

    // 6 Diagonal Speaker Slots in Rounded Bottom-Right Corner
    for (i in 0..5) {
        val sx = x + w * (0.66f + i * 0.042f)
        drawLine(color = Color(0xFF47463F), start = Offset(sx, y + h * 0.84f), end = Offset(sx + u * 0.038f, y + h * 0.92f), strokeWidth = p.strokePx * 0.85f, cap = StrokeCap.Round)
    }
}

internal fun DrawScope.drawGameBoyColor3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    drawStudioFloorShadow(ox + u * 0.52f, oy + u * 0.93f, u * 0.28f, u * 0.055f)
    val x = ox + u * 0.24f
    val y = oy + u * 0.07f
    val w = u * 0.49f
    val h = u * 0.83f
    val topR = u * 0.045f
    val botR = u * 0.11f

    fun gbcPath(dx: Float, dy: Float) = Path().apply {
        moveTo(x + topR + dx, y + dy)
        lineTo(x + w - topR + dx, y + dy)
        quadraticTo(x + w + dx, y + dy, x + w + dx, y + topR + dy)
        lineTo(x + w + dx, y + h - botR + dy)
        quadraticTo(x + w + dx, y + h + dy, x + w - botR * 0.7f + dx, y + h + dy)
        quadraticTo(x + w * 0.5f + dx, y + h * 1.03f + dy, x + botR * 0.7f + dx, y + h + dy)
        quadraticTo(x + dx, y + h + dy, x + dx, y + h - botR + dy)
        lineTo(x + dx, y + topR + dy)
        quadraticTo(x + dx, y + dy, x + topR + dx, y + dy)
        close()
    }

    drawPath(gbcPath(u * 0.034f, u * 0.022f), color = p.shellSide)
    val front = gbcPath(0f, 0f)
    drawPath(front, brush = p.topDeckBrush(y, y + h))
    drawPath(front, color = p.outline, style = Stroke(width = p.strokePx * 0.95f))

    // Dark Curved-Chin GBC Lens + Multi-Color "COLOR" Dots + Color TFT Screen
    val lx = x + w * 0.09f
    val ly = y + h * 0.07f
    val lw = w * 0.82f
    val lh = h * 0.42f
    drawRoundRect(color = Color(0xFF1E212B), topLeft = Offset(lx, ly), size = Size(lw, lh), cornerRadius = CornerRadius(u * 0.04f, u * 0.04f))
    drawEraBacklitScreen(lx + lw * 0.14f, ly + lh * 0.13f, lw * 0.72f, lh * 0.68f, u * 0.014f, p)
    drawGlowingLed(lx + lw * 0.07f, ly + lh * 0.42f, u * 0.010f, p.ledColor, p.isFocused)
    // Iconic 5-color "C O L O R" logo micro-dots on lower lens bezel
    val cDots = listOf(Color(0xFFEF4444), Color(0xFFA855F7), Color(0xFF84CC16), Color(0xFFFACC15), Color(0xFF38BDF8))
    cDots.forEachIndexed { idx, col ->
        drawCircle(color = col, radius = u * 0.008f, center = Offset(lx + lw * (0.46f + idx * 0.055f), ly + lh * 0.90f))
    }

    draw3DDPad(x + w * 0.25f, y + h * 0.64f, u * 0.125f, u * 0.042f, Color(0xFF1B1E26))
    draw3DButtonCap(x + w * 0.79f, y + h * 0.60f, u * 0.038f, Color(0xFF1B1E26))
    draw3DButtonCap(x + w * 0.63f, y + h * 0.67f, u * 0.038f, Color(0xFF1B1E26))
    drawLine(color = Color(0xFF1B1E26), start = Offset(x + w * 0.34f, y + h * 0.83f), end = Offset(x + w * 0.45f, y + h * 0.83f), strokeWidth = p.strokePx * 1.8f, cap = StrokeCap.Round)
    drawLine(color = Color(0xFF1B1E26), start = Offset(x + w * 0.55f, y + h * 0.83f), end = Offset(x + w * 0.66f, y + h * 0.83f), strokeWidth = p.strokePx * 1.8f, cap = StrokeCap.Round)
}

internal fun DrawScope.drawNdsLite3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Angled 3/4 Open-Clamshell Polar-White Nintendo DS Lite
    drawStudioFloorShadow(ox + u * 0.50f, oy + u * 0.91f, u * 0.40f, u * 0.06f, alpha = 0.52f)

    // 1. Tilted Upper Screen Lid
    val lidW = u * 0.70f
    val lidH = u * 0.35f
    val lidX = ox + u * 0.17f
    val lidY = oy + u * 0.08f
    val cr = CornerRadius(u * 0.045f, u * 0.045f)
    drawRoundRect(color = p.shellSide, topLeft = Offset(lidX + u * 0.018f, lidY - u * 0.010f), size = Size(lidW, lidH), cornerRadius = cr)
    drawRoundRect(brush = p.topDeckBrush(lidY, lidY + lidH), topLeft = Offset(lidX, lidY), size = Size(lidW, lidH), cornerRadius = cr)
    drawRoundRect(color = p.outline, topLeft = Offset(lidX, lidY), size = Size(lidW, lidH), cornerRadius = cr, style = Stroke(width = p.strokePx * 0.9f))
    drawEraBacklitScreen(lidX + lidW * 0.22f, lidY + lidH * 0.14f, lidW * 0.56f, lidH * 0.72f, u * 0.014f, p)
    // Twin 6-dot stereo speaker clusters
    listOf(lidX + lidW * 0.11f, lidX + lidW * 0.89f).forEach { sx ->
        for (dot in -1..1) {
            drawCircle(color = Color(0xFF475569), radius = u * 0.007f, center = Offset(sx + dot * u * 0.018f, lidY + lidH * 0.50f))
        }
    }

    // 2. Cylindrical Center Hinge Barrel + Glowing Green Power LED
    val hingeY = lidY + lidH - u * 0.01f
    val hingeH = u * 0.052f
    drawRoundRect(color = Color(0xFFB8C2D1), topLeft = Offset(lidX + lidW * 0.04f, hingeY), size = Size(lidW * 0.92f, hingeH), cornerRadius = CornerRadius(hingeH * 0.5f, hingeH * 0.5f))
    drawGlowingLed(lidX + lidW * 0.87f, hingeY + hingeH * 0.50f, u * 0.011f, p.ledColor, p.isFocused)

    // 3. Forward-Angled 3/4 Lower Control Deck (Wider Perspective Trapezoid + Front Thickness Lip)
    val topDeckY = hingeY + hingeH
    val botDeckY = oy + u * 0.85f
    val frontLipH = u * 0.040f
    val lowerTopLeftX = lidX
    val lowerTopRightX = lidX + lidW
    val lowerBotLeftX = ox + u * 0.09f
    val lowerBotRightX = ox + u * 0.87f

    val frontLip = Path().apply {
        moveTo(lowerBotLeftX, botDeckY)
        lineTo(lowerBotRightX, botDeckY)
        lineTo(lowerBotRightX, botDeckY + frontLipH)
        lineTo(lowerBotLeftX, botDeckY + frontLipH)
        close()
    }
    val sideLip = Path().apply {
        moveTo(lowerTopRightX, topDeckY)
        lineTo(lowerBotRightX, botDeckY)
        lineTo(lowerBotRightX, botDeckY + frontLipH)
        lineTo(lowerTopRightX, topDeckY + frontLipH * 0.7f)
        close()
    }
    val deckFace = Path().apply {
        moveTo(lowerTopLeftX, topDeckY)
        lineTo(lowerTopRightX, topDeckY)
        lineTo(lowerBotRightX, botDeckY)
        lineTo(lowerBotLeftX, botDeckY)
        close()
    }
    drawPath(sideLip, color = p.shellSide)
    drawPath(frontLip, color = p.shellFront)
    drawPath(deckFace, brush = p.topDeckBrush(topDeckY, botDeckY))
    drawPath(deckFace, color = p.outline, style = Stroke(width = p.strokePx * 0.9f, join = StrokeJoin.Round))

    // Lower 4:3 Touchscreen + Left D-Pad + Right ABXY + Start/Select
    val deckH = botDeckY - topDeckY
    drawEraBacklitScreen(ox + u * 0.29f, topDeckY + deckH * 0.13f, u * 0.39f, deckH * 0.72f, u * 0.014f, p)
    draw3DDPad(ox + u * 0.19f, topDeckY + deckH * 0.48f, u * 0.092f, u * 0.030f, Color(0xFFCBD5E1), Color(0xFF64748B))
    val rx = ox + u * 0.77f
    val ry = topDeckY + deckH * 0.46f
    val sp = u * 0.034f
    draw3DButtonCap(rx, ry - sp, u * 0.015f, Color(0xFFE2E8F0))
    draw3DButtonCap(rx + sp, ry, u * 0.015f, Color(0xFFE2E8F0))
    draw3DButtonCap(rx, ry + sp, u * 0.015f, Color(0xFFE2E8F0))
    draw3DButtonCap(rx - sp, ry, u * 0.015f, Color(0xFFE2E8F0))
}

internal fun DrawScope.drawN3ds3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Angled 3/4 Open-Clamshell Launch Aqua-Blue Nintendo 3DS (Gloss-Black Upper Inner Lid, Wider 5:3 Top Screen, Circle Pad!)
    drawStudioFloorShadow(ox + u * 0.50f, oy + u * 0.91f, u * 0.41f, u * 0.06f, alpha = 0.54f)

    val lidW = u * 0.72f
    val lidH = u * 0.36f
    val lidX = ox + u * 0.16f
    val lidY = oy + u * 0.07f
    val cr = CornerRadius(u * 0.042f, u * 0.042f)

    // Aqua-Blue Outer Lid Thickness + Gloss-Black Inner Top Screen Lid!
    drawRoundRect(color = p.shellTop, topLeft = Offset(lidX + u * 0.020f, lidY - u * 0.012f), size = Size(lidW, lidH), cornerRadius = cr)
    drawRoundRect(color = Color(0xFF141820), topLeft = Offset(lidX, lidY), size = Size(lidW, lidH), cornerRadius = cr)
    drawRoundRect(color = p.outline, topLeft = Offset(lidX, lidY), size = Size(lidW, lidH), cornerRadius = cr, style = Stroke(width = p.strokePx * 0.9f))
    // Wider 5:3 Widescreen 3D Upper Display + Inner Camera + Silver 3D Depth Slider
    drawEraBacklitScreen(lidX + lidW * 0.13f, lidY + lidH * 0.15f, lidW * 0.74f, lidH * 0.72f, u * 0.015f, p)
    drawCircle(color = Color(0xFF334155), radius = u * 0.010f, center = Offset(lidX + lidW * 0.50f, lidY + lidH * 0.075f))
    drawLine(color = Color(0xFFCBD5E1), start = Offset(lidX + lidW * 0.93f, lidY + lidH * 0.30f), end = Offset(lidX + lidW * 0.93f, lidY + lidH * 0.58f), strokeWidth = p.strokePx * 1.4f, cap = StrokeCap.Round)

    // Hinge Barrel
    val hingeY = lidY + lidH - u * 0.01f
    val hingeH = u * 0.050f
    drawRoundRect(color = p.shellFront, topLeft = Offset(lidX + lidW * 0.03f, hingeY), size = Size(lidW * 0.94f, hingeH), cornerRadius = CornerRadius(hingeH * 0.5f, hingeH * 0.5f))
    drawGlowingLed(lidX + lidW * 0.88f, hingeY + hingeH * 0.50f, u * 0.011f, p.ledColor, p.isFocused)

    // Forward-Angled 3/4 Aqua-Blue Lower Deck
    val topDeckY = hingeY + hingeH
    val botDeckY = oy + u * 0.85f
    val frontLipH = u * 0.042f
    val botL = ox + u * 0.08f
    val botR = ox + u * 0.88f

    val deckFace = Path().apply {
        moveTo(lidX, topDeckY)
        lineTo(lidX + lidW, topDeckY)
        lineTo(botR, botDeckY)
        lineTo(botL, botDeckY)
        close()
    }
    drawRect(color = p.shellSide, topLeft = Offset(botL, botDeckY), size = Size(botR - botL, frontLipH))
    drawPath(deckFace, brush = p.topDeckBrush(topDeckY, botDeckY))
    drawPath(deckFace, color = p.outline, style = Stroke(width = p.strokePx * 0.9f, join = StrokeJoin.Round))

    val deckH = botDeckY - topDeckY
    // Narrower 4:3 Touchscreen + Select/Home/Start Bar Below
    drawEraBacklitScreen(ox + u * 0.30f, topDeckY + deckH * 0.11f, u * 0.36f, deckH * 0.66f, u * 0.014f, p)
    drawRoundRect(color = Color(0xFF073B46), topLeft = Offset(ox + u * 0.31f, topDeckY + deckH * 0.82f), size = Size(u * 0.34f, deckH * 0.10f), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))

    // Iconic Light-Grey Circle Pad ABOVE Cross D-Pad!
    draw3DThumbstick(ox + u * 0.19f, topDeckY + deckH * 0.33f, u * 0.046f, Color(0xFFD5DAE2), p)
    draw3DDPad(ox + u * 0.18f, topDeckY + deckH * 0.70f, u * 0.076f, u * 0.025f, Color(0xFF083D49))
    val rx = ox + u * 0.78f
    val ry = topDeckY + deckH * 0.45f
    val sp = u * 0.034f
    draw3DButtonCap(rx, ry - sp, u * 0.014f, Color(0xFF083D49))
    draw3DButtonCap(rx + sp, ry, u * 0.014f, Color(0xFF083D49))
    draw3DButtonCap(rx, ry + sp, u * 0.014f, Color(0xFF083D49))
    draw3DButtonCap(rx - sp, ry, u * 0.014f, Color(0xFF083D49))
}

internal fun DrawScope.drawVirtualBoy3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    drawStudioFloorShadow(ox + u * 0.50f, oy + u * 0.89f, u * 0.36f, u * 0.06f)

    val vx = ox + u * 0.18f
    val vy = oy + u * 0.14f
    val vw = u * 0.58f
    val vh = u * 0.36f

    // Brushed Silver Splayed Bipod Legs + Black Rubber Feet
    val legW = p.strokePx * 2.8f
    drawLine(color = p.trimLight, start = Offset(ox + u * 0.43f, vy + vh - u * 0.02f), end = Offset(ox + u * 0.24f, oy + u * 0.86f), strokeWidth = legW, cap = StrokeCap.Round)
    drawLine(color = p.trimLight, start = Offset(ox + u * 0.55f, vy + vh - u * 0.02f), end = Offset(ox + u * 0.76f, oy + u * 0.86f), strokeWidth = legW, cap = StrokeCap.Round)
    drawLine(color = Color(0xFF171920), start = Offset(ox + u * 0.18f, oy + u * 0.87f), end = Offset(ox + u * 0.30f, oy + u * 0.87f), strokeWidth = legW * 1.1f, cap = StrokeCap.Round)
    drawLine(color = Color(0xFF171920), start = Offset(ox + u * 0.70f, oy + u * 0.87f), end = Offset(ox + u * 0.82f, oy + u * 0.87f), strokeWidth = legW * 1.1f, cap = StrokeCap.Round)

    // 3/4 3D Crimson Virtual Boy Visor + Black Neoprene Eye Shield + Glowing Red Stereoscopic Lenses
    val cr = CornerRadius(u * 0.09f, u * 0.09f)
    drawRoundRect(color = p.shellSide, topLeft = Offset(vx + u * 0.05f, vy - u * 0.02f), size = Size(vw, vh), cornerRadius = cr)
    drawRoundRect(brush = p.topDeckBrush(vy, vy + vh), topLeft = Offset(vx, vy), size = Size(vw, vh), cornerRadius = cr)
    drawRoundRect(color = p.outline, topLeft = Offset(vx, vy), size = Size(vw, vh), cornerRadius = cr, style = Stroke(width = p.strokePx))
    // Black eye shield + twin glowing red LED eye lenses
    drawRoundRect(color = p.trimDark, topLeft = Offset(vx + vw * 0.10f, vy + vh * 0.24f), size = Size(vw * 0.80f, vh * 0.56f), cornerRadius = CornerRadius(u * 0.06f, u * 0.06f))
    drawEraBacklitScreen(vx + vw * 0.16f, vy + vh * 0.32f, vw * 0.28f, vh * 0.40f, u * 0.04f, p)
    drawEraBacklitScreen(vx + vw * 0.56f, vy + vh * 0.32f, vw * 0.28f, vh * 0.40f, u * 0.04f, p)
}

internal fun DrawScope.drawPokeMini3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    drawStudioFloorShadow(ox + u * 0.51f, oy + u * 0.90f, u * 0.25f, u * 0.05f)
    val x = ox + u * 0.28f
    val y = oy + u * 0.12f
    val w = u * 0.42f
    val h = u * 0.74f
    val cr = CornerRadius(u * 0.12f, u * 0.12f)
    drawRoundRect(color = p.shellSide, topLeft = Offset(x + u * 0.03f, y + u * 0.02f), size = Size(w, h), cornerRadius = cr)
    drawRoundRect(brush = p.topDeckBrush(y, y + h), topLeft = Offset(x, y), size = Size(w, h), cornerRadius = cr)
    drawRoundRect(color = p.outline, topLeft = Offset(x, y), size = Size(w, h), cornerRadius = cr, style = Stroke(width = p.strokePx))
    drawRoundRect(color = p.trimLight, topLeft = Offset(x + w * 0.12f, y + h * 0.10f), size = Size(w * 0.76f, h * 0.42f), cornerRadius = CornerRadius(u * 0.04f, u * 0.04f))
    drawEraBacklitScreen(x + w * 0.18f, y + h * 0.14f, w * 0.64f, h * 0.33f, u * 0.02f, p)
    draw3DDPad(x + w * 0.28f, y + h * 0.68f, u * 0.10f, u * 0.034f, p.trimLight)
    draw3DButtonCap(x + w * 0.75f, y + h * 0.65f, u * 0.032f, p.primaryAccent)
    draw3DButtonCap(x + w * 0.61f, y + h * 0.73f, u * 0.026f, p.trimDark)
}

// =============================================================================
// SONY PLAYSTATION FAMILY (Launch Fat PS1/PS2/PS3 + Distinct PS4/PS5 + PSP/Vita)
// =============================================================================

internal fun DrawScope.drawPs1Fat3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Classic Launch SCPH-1001 Warm-Grey PS1 in 3/4 3D + Grey DualShock Controller
    drawStudioFloorShadow(ox + u * 0.48f, oy + u * 0.85f, u * 0.44f, u * 0.08f, alpha = 0.54f)

    val fx = ox + u * 0.06f
    val fy = oy + u * 0.44f
    val fw = u * 0.70f
    val fh = u * 0.16f
    val dx = u * 0.15f
    val dy = u * 0.26f

    draw3DExtrudedDeck(
        frontX = fx,
        frontY = fy,
        frontW = fw,
        frontH = fh,
        depthX = dx,
        depthY = dy,
        p = p
    )

    // Giant Centered Circular Top-Loader CD Lid in Perspective + PS Diamond Badge
    val lidCx = fx + fw * 0.50f + dx * 0.50f
    val lidCy = fy - dy * 0.52f
    draw3DDiscLid(lidCx, lidCy, rx = u * 0.21f, ry = u * 0.115f, p = p)
    drawGlowingLed(fx + fw * 0.49f + dx * 0.15f, fy - dy * 0.12f, u * 0.011f, Color(0xFFEF4444), p.isFocused)

    // Iconic Circular POWER (Left, with Green LED), Small RESET, and Circular OPEN (Right) Buttons!
    drawOval(color = Color(0xFF8E93A0), topLeft = Offset(fx + fw * 0.08f + dx * 0.18f, fy - dy * 0.38f), size = Size(u * 0.095f, u * 0.056f))
    drawGlowingLed(fx + fw * 0.13f + dx * 0.18f, fy - dy * 0.38f, u * 0.010f, p.ledColor, p.isFocused)
    drawOval(color = Color(0xFF8E93A0), topLeft = Offset(fx + fw * 0.12f + dx * 0.38f, fy - dy * 0.58f), size = Size(u * 0.050f, u * 0.032f))
    drawOval(color = Color(0xFF8E93A0), topLeft = Offset(fx + fw * 0.78f + dx * 0.18f, fy - dy * 0.38f), size = Size(u * 0.095f, u * 0.056f))

    // Twin Dark-Grey Front Controller + Memory Card Port Bays
    drawRoundRect(color = Color(0xFF2B2F3A), topLeft = Offset(fx + fw * 0.12f, fy + fh * 0.22f), size = Size(fw * 0.30f, fh * 0.56f), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))
    drawRoundRect(color = Color(0xFF2B2F3A), topLeft = Offset(fx + fw * 0.56f, fy + fh * 0.22f), size = Size(fw * 0.30f, fh * 0.56f), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))

    // Paired Foreground Warm-Grey PlayStation DualShock (with Colored △ ○ × □)
    drawDualShockController3D(
        x = ox + u * 0.50f,
        y = oy + u * 0.56f,
        w = u * 0.44f,
        h = u * 0.30f,
        bodyTop = Color(0xFFC8CCD6),
        bodyBottom = Color(0xFF9398A6),
        p = p
    )
}

internal fun DrawScope.drawPs2Fat3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Iconic Launch Fat PS2 (SCPH-30001): Two-Tier Stepped Matte-Black Monolith with Ribbed Overhang & Blue/Green LEDs
    drawStudioFloorShadow(ox + u * 0.49f, oy + u * 0.85f, u * 0.45f, u * 0.08f, alpha = 0.58f)

    val fx = ox + u * 0.05f
    val upperY = oy + u * 0.33f
    val fw = u * 0.74f
    val upperH = u * 0.15f
    val lowerH = u * 0.13f
    val dx = u * 0.15f
    val dy = u * 0.18f

    // 1. Narrower Recessed Lower Port Tier (with Cobalt-Blue PS2 Accent Shadow)
    draw3DExtrudedDeck(
        frontX = fx + u * 0.045f,
        frontY = upperY + upperH,
        frontW = fw - u * 0.07f,
        frontH = lowerH,
        depthX = dx * 0.90f,
        depthY = dy * 0.35f,
        p = p,
        topColorOverride = Color(0xFF171A22),
        frontColorOverride = Color(0xFF12151C),
        sideColorOverride = Color(0xFF0A0C10)
    )
    // Twin Controller/Memory Card Bays + Twin USB Ports in Recessed Lower Tier
    val lowY = upperY + upperH + lowerH * 0.22f
    drawRoundRect(color = Color(0xFF07090D), topLeft = Offset(fx + fw * 0.11f, lowY), size = Size(fw * 0.24f, lowerH * 0.56f), cornerRadius = CornerRadius(u * 0.008f, u * 0.008f))
    drawRoundRect(color = Color(0xFF07090D), topLeft = Offset(fx + fw * 0.39f, lowY), size = Size(fw * 0.24f, lowerH * 0.56f), cornerRadius = CornerRadius(u * 0.008f, u * 0.008f))
    drawRect(color = Color(0xFF07090D), topLeft = Offset(fx + fw * 0.70f, lowY + lowerH * 0.12f), size = Size(u * 0.035f, lowerH * 0.36f))
    drawRect(color = Color(0xFF07090D), topLeft = Offset(fx + fw * 0.76f, lowY + lowerH * 0.12f), size = Size(u * 0.035f, lowerH * 0.36f))

    // 2. Wider Overhanging Upper Monolith Tier
    draw3DExtrudedDeck(
        frontX = fx,
        frontY = upperY,
        frontW = fw,
        frontH = upperH,
        depthX = dx,
        depthY = dy,
        p = p
    )
    // Subtle Cobalt-Blue PS2 Monolith Spine Line Across Top Deck
    drawLine(
        color = p.primaryAccent.copy(alpha = 0.82f),
        start = Offset(fx + fw * 0.05f, upperY + p.strokePx),
        end = Offset(fx + fw * 0.48f, upperY + p.strokePx),
        strokeWidth = p.strokePx * 1.15f
    )
    // Signature Deep Horizontal Ribbed Cooling Louvers Across Left Front Overhang!
    drawVentSlats(
        x = fx + fw * 0.03f,
        y = upperY + upperH * 0.18f,
        w = fw * 0.45f,
        h = upperH * 0.68f,
        count = 5,
        horizontal = true,
        color = Color(0xFF080A0E),
        strokeWidth = p.strokePx * 1.15f
    )
    // Sliding DVD Disc Tray on Upper-Right + Tiny Rotated Blue PS Emblem + Glowing Green Reset & Blue Eject LEDs!
    drawRoundRect(
        color = Color(0xFF0A0C11),
        topLeft = Offset(fx + fw * 0.52f, upperY + upperH * 0.18f),
        size = Size(fw * 0.43f, upperH * 0.40f),
        cornerRadius = CornerRadius(u * 0.008f, u * 0.008f)
    )
    drawRect(color = p.primaryAccent, topLeft = Offset(fx + fw * 0.72f, upperY + upperH * 0.30f), size = Size(u * 0.018f, u * 0.018f))
    drawGlowingLed(fx + fw * 0.85f, upperY + upperH * 0.76f, u * 0.010f, Color(0xFF38BDF8), p.isFocused) // Blue Eject LED
    drawGlowingLed(fx + fw * 0.91f, upperY + upperH * 0.76f, u * 0.010f, Color(0xFF22C55E), p.isFocused) // Green Reset LED

    // 3. Paired Foreground Matte-Black DualShock 2 Controller
    drawDualShockController3D(
        x = ox + u * 0.50f,
        y = oy + u * 0.56f,
        w = u * 0.44f,
        h = u * 0.30f,
        bodyTop = Color(0xFF2D323E),
        bodyBottom = Color(0xFF151820),
        p = p
    )
}

internal fun DrawScope.drawPs3Fat3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Launch Fat CECHA01 Piano-Black Convex Domed Arch PS3 with Gleaming Chrome Trim + Sixaxis/DualShock 3
    drawStudioFloorShadow(ox + u * 0.49f, oy + u * 0.85f, u * 0.45f, u * 0.08f, alpha = 0.58f)

    val fx = ox + u * 0.05f
    val baseY = oy + u * 0.57f
    val fw = u * 0.74f
    val dx = u * 0.13f

    // Lower Flat Piano-Black Base Tier
    draw3DExtrudedDeck(
        frontX = fx + u * 0.02f,
        frontY = baseY - u * 0.09f,
        frontW = fw - u * 0.04f,
        frontH = u * 0.10f,
        depthX = dx * 0.85f,
        depthY = u * 0.05f,
        p = p,
        topColorOverride = Color(0xFF151820),
        frontColorOverride = Color(0xFF0E1016),
        sideColorOverride = Color(0xFF080A0E)
    )

    // Signature Convex Domed Piano-Black Upper Shell in 3/4 Perspective
    val dome = Path().apply {
        moveTo(fx, baseY - u * 0.09f)
        cubicTo(
            fx + fw * 0.12f, oy + u * 0.20f,
            fx + fw * 0.88f + dx, oy + u * 0.18f,
            fx + fw + dx, baseY - u * 0.14f
        )
        lineTo(fx + fw, baseY - u * 0.09f)
        close()
    }
    drawPath(
        dome,
        brush = Brush.verticalGradient(
            listOf(Color(0xFF3E4454), Color(0xFF1B1F29), Color(0xFF0E1016)),
            startY = oy + u * 0.18f,
            endY = baseY - u * 0.09f
        )
    )
    // Glossy Piano-Black Specular Arch Highlight
    val glossArc = Path().apply {
        moveTo(fx + fw * 0.10f, baseY - u * 0.13f)
        quadraticTo(fx + fw * 0.52f, oy + u * 0.24f, fx + fw * 0.94f, baseY - u * 0.13f)
    }
    drawPath(glossArc, color = Color.White.copy(alpha = 0.24f), style = Stroke(width = p.strokePx * 1.4f, cap = StrokeCap.Round))
    drawPath(dome, color = p.outline, style = Stroke(width = p.strokePx * 0.9f))

    // Gleaming Silver/Chrome Blu-ray Trim Bar + Slot-Loading Drive Slit + Green/Blue Touch LEDs
    drawLine(
        color = p.trimLight,
        start = Offset(fx + fw * 0.04f, baseY - u * 0.09f),
        end = Offset(fx + fw * 0.96f, baseY - u * 0.09f),
        strokeWidth = p.strokePx * 1.8f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color(0xFF05070A),
        start = Offset(fx + fw * 0.24f, baseY - u * 0.045f),
        end = Offset(fx + fw * 0.76f, baseY - u * 0.045f),
        strokeWidth = p.strokePx * 1.7f,
        cap = StrokeCap.Round
    )
    drawGlowingLed(fx + fw * 0.84f, baseY - u * 0.045f, u * 0.010f, Color(0xFF38BDF8), p.isFocused)
    drawGlowingLed(fx + fw * 0.90f, baseY - u * 0.045f, u * 0.010f, Color(0xFF22C55E), p.isFocused)

    // Paired Foreground Black DualShock 3
    drawDualShockController3D(
        x = ox + u * 0.50f,
        y = oy + u * 0.56f,
        w = u * 0.44f,
        h = u * 0.30f,
        bodyTop = Color(0xFF2B303C),
        bodyBottom = Color(0xFF13161E),
        p = p
    )
}

internal fun DrawScope.drawPs43D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Launch PS4 Slanted Two-Tier Parallelogram Deck with Glowing Blue Light-Bar Seam + DualShock 4
    drawStudioFloorShadow(ox + u * 0.49f, oy + u * 0.85f, u * 0.45f, u * 0.08f, alpha = 0.56f)

    val fx = ox + u * 0.06f
    val fy = oy + u * 0.36f
    val fw = u * 0.72f
    val slant = u * 0.045f
    val dx = u * 0.14f
    val dy = u * 0.19f

    // Lower Slanted Tier
    draw3DExtrudedDeck(
        frontX = fx - slant * 0.5f,
        frontY = fy + u * 0.11f,
        frontW = fw,
        frontH = u * 0.09f,
        depthX = dx,
        depthY = dy * 0.30f,
        p = p,
        topColorOverride = Color(0xFF191C24),
        frontColorOverride = Color(0xFF12151B),
        sideColorOverride = Color(0xFF0A0C10)
    )
    // Upper Slanted Tier (Split Matte Left + Gloss Right Divided by Glowing Blue Light Bar!)
    draw3DExtrudedDeck(
        frontX = fx,
        frontY = fy,
        frontW = fw,
        frontH = u * 0.09f,
        depthX = dx,
        depthY = dy,
        p = p
    )
    // Signature Glowing Blue PS4 Light-Bar Bisecting the Top Deck!
    val barFrontX = fx + fw * 0.34f
    val barBackX = barFrontX + dx
    drawLine(
        color = Color(0xFF38BDF8).copy(alpha = 0.45f),
        start = Offset(barBackX, fy - dy),
        end = Offset(barFrontX, fy + u * 0.04f),
        strokeWidth = p.strokePx * 3.8f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color(0xFF60A5FA),
        start = Offset(barBackX, fy - dy),
        end = Offset(barFrontX, fy + u * 0.04f),
        strokeWidth = p.strokePx * 1.6f,
        cap = StrokeCap.Round
    )

    // Paired Foreground DualShock 4 (with Touchpad & Blue Light-Bar)
    drawDualShockController3D(
        x = ox + u * 0.50f,
        y = oy + u * 0.56f,
        w = u * 0.44f,
        h = u * 0.30f,
        bodyTop = Color(0xFF2E3340),
        bodyBottom = Color(0xFF151821),
        p = p,
        withTouchpad = true,
        lightBarBlue = true
    )
}

internal fun DrawScope.drawPs53D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Sculpted White Winged-Collar PS5 Tower with Gloss-Black Inner Core & Blue V-Glow + DualSense
    drawStudioFloorShadow(ox + u * 0.46f, oy + u * 0.88f, u * 0.40f, u * 0.075f, alpha = 0.56f)

    // Circular Black Pedestal Stand
    drawOval(
        color = Color(0xFF14171F),
        topLeft = Offset(ox + u * 0.16f, oy + u * 0.80f),
        size = Size(u * 0.34f, u * 0.075f)
    )

    // Rear Right White Wing Collar
    val rightWing = Path().apply {
        moveTo(ox + u * 0.36f, oy + u * 0.14f)
        lineTo(ox + u * 0.50f, oy + u * 0.08f)
        quadraticTo(ox + u * 0.46f, oy + u * 0.46f, ox + u * 0.46f, oy + u * 0.82f)
        lineTo(ox + u * 0.34f, oy + u * 0.83f)
        close()
    }
    drawPath(rightWing, color = Color(0xFFD5DCE8))
    drawPath(rightWing, color = p.outline, style = Stroke(width = p.strokePx * 0.8f))

    // Tapered Glossy Black Center Core + Glowing Blue V-Accent Strips
    val blackCore = Path().apply {
        moveTo(ox + u * 0.25f, oy + u * 0.13f)
        lineTo(ox + u * 0.43f, oy + u * 0.12f)
        lineTo(ox + u * 0.39f, oy + u * 0.83f)
        lineTo(ox + u * 0.27f, oy + u * 0.83f)
        close()
    }
    drawPath(blackCore, color = Color(0xFF12151D))
    drawLine(color = Color(0xFF3B82F6), start = Offset(ox + u * 0.27f, oy + u * 0.15f), end = Offset(ox + u * 0.29f, oy + u * 0.62f), strokeWidth = p.strokePx * 1.4f, cap = StrokeCap.Round)
    drawLine(color = Color(0xFF3B82F6), start = Offset(ox + u * 0.41f, oy + u * 0.15f), end = Offset(ox + u * 0.38f, oy + u * 0.62f), strokeWidth = p.strokePx * 1.4f, cap = StrokeCap.Round)

    // Front Left Flared White Wing Faceplate
    val leftWing = Path().apply {
        moveTo(ox + u * 0.15f, oy + u * 0.08f)
        quadraticTo(ox + u * 0.26f, oy + u * 0.14f, ox + u * 0.31f, oy + u * 0.16f)
        lineTo(ox + u * 0.30f, oy + u * 0.83f)
        lineTo(ox + u * 0.19f, oy + u * 0.82f)
        quadraticTo(ox + u * 0.19f, oy + u * 0.45f, ox + u * 0.15f, oy + u * 0.08f)
        close()
    }
    drawPath(leftWing, brush = p.topDeckBrush(oy + u * 0.08f, oy + u * 0.83f))
    drawPath(leftWing, color = p.outline, style = Stroke(width = p.strokePx * 0.85f))

    // Paired Foreground Two-Tone White & Black PS5 DualSense Controller
    drawDualShockController3D(
        x = ox + u * 0.48f,
        y = oy + u * 0.56f,
        w = u * 0.45f,
        h = u * 0.31f,
        bodyTop = Color(0xFFF4F6FA),
        bodyBottom = Color(0xFFD5DCE8),
        p = p,
        withTouchpad = true,
        lightBarBlue = true,
        dualSenseTwoTone = true
    )
}

internal fun DrawScope.drawPsp10003D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Angled 3/4 3D Piano-Black PSP-1000 with Silver Side Rim, Clear Triggers, 16:9 LCD & Analog Nub
    drawStudioFloorShadow(ox + u * 0.51f, oy + u * 0.80f, u * 0.45f, u * 0.07f, alpha = 0.54f)

    val x = ox + u * 0.05f
    val y = oy + u * 0.26f
    val w = u * 0.89f
    val h = u * 0.46f
    val cr = CornerRadius(h * 0.48f, h * 0.48f)

    // Clear Silver L & R Shoulder Triggers + 3D Silver Side Rim Extrusion
    drawRoundRect(color = Color(0xFFCBD5E1).copy(alpha = 0.72f), topLeft = Offset(x + w * 0.08f, y - u * 0.018f), size = Size(w * 0.16f, u * 0.04f), cornerRadius = CornerRadius(u * 0.02f, u * 0.02f))
    drawRoundRect(color = Color(0xFFCBD5E1).copy(alpha = 0.72f), topLeft = Offset(x + w * 0.76f, y - u * 0.018f), size = Size(w * 0.16f, u * 0.04f), cornerRadius = CornerRadius(u * 0.02f, u * 0.02f))
    drawRoundRect(color = Color(0xFF94A3B8), topLeft = Offset(x + u * 0.020f, y + u * 0.032f), size = Size(w, h), cornerRadius = cr)
    drawRoundRect(color = p.shellSide, topLeft = Offset(x + u * 0.010f, y + u * 0.016f), size = Size(w, h), cornerRadius = cr)

    // Piano-Black PSP Front Shell + Wide 16:9 Backlit LCD
    drawRoundRect(brush = p.topDeckBrush(y, y + h), topLeft = Offset(x, y), size = Size(w, h), cornerRadius = cr)
    drawRoundRect(color = p.outline, topLeft = Offset(x, y), size = Size(w, h), cornerRadius = cr, style = Stroke(width = p.strokePx))
    drawEraBacklitScreen(x + w * 0.21f, y + h * 0.13f, w * 0.58f, h * 0.67f, u * 0.016f, p)

    // Left Segmented D-Pad + Iconic Single Lower-Left textured Analog Nub
    draw3DDPad(x + w * 0.115f, y + h * 0.38f, u * 0.092f, u * 0.030f, Color(0xFF333947))
    drawCircle(color = Color(0xFF14171E), radius = u * 0.033f, center = Offset(x + w * 0.125f, y + h * 0.71f))
    drawCircle(color = Color(0xFF3B4252), radius = u * 0.024f, center = Offset(x + w * 0.125f, y + h * 0.71f))

    // Right Colored PlayStation △ ○ × □ Buttons + Green Power LED + Bottom Function Bar
    val rx = x + w * 0.885f
    val ry = y + h * 0.43f
    val sp = u * 0.036f
    draw3DButtonCap(rx, ry - sp, u * 0.015f, Color(0xFF22C55E))
    draw3DButtonCap(rx + sp, ry, u * 0.015f, Color(0xFFEF4444))
    draw3DButtonCap(rx, ry + sp, u * 0.015f, Color(0xFF3B82F6))
    draw3DButtonCap(rx - sp, ry, u * 0.015f, Color(0xFFEC4899))
    drawGlowingLed(x + w * 0.94f, y + h * 0.68f, u * 0.009f, p.ledColor, p.isFocused)
    drawLine(color = Color(0xFF383E4C), start = Offset(x + w * 0.26f, y + h * 0.88f), end = Offset(x + w * 0.74f, y + h * 0.88f), strokeWidth = p.strokePx * 1.4f, cap = StrokeCap.Round)
}

internal fun DrawScope.drawPsVita3D(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    // Angled 3/4 3D OLED PS Vita PCH-1000 with Metallic Silver Outer Rim, 5" OLED & Dual Symmetrical Sticks
    drawStudioFloorShadow(ox + u * 0.51f, oy + u * 0.81f, u * 0.46f, u * 0.07f, alpha = 0.54f)

    val x = ox + u * 0.04f
    val y = oy + u * 0.25f
    val w = u * 0.91f
    val h = u * 0.48f
    val cr = CornerRadius(h * 0.50f, h * 0.50f)

    drawRoundRect(color = p.trimLight, topLeft = Offset(x + u * 0.018f, y + u * 0.030f), size = Size(w, h), cornerRadius = cr)
    drawRoundRect(brush = p.topDeckBrush(y, y + h), topLeft = Offset(x, y), size = Size(w, h), cornerRadius = cr)
    drawRoundRect(color = p.outline, topLeft = Offset(x, y), size = Size(w, h), cornerRadius = cr, style = Stroke(width = p.strokePx))

    // Large 5" Backlit OLED Display
    drawEraBacklitScreen(x + w * 0.22f, y + h * 0.13f, w * 0.56f, h * 0.74f, u * 0.020f, p)

    // Left D-Pad + Left Analog Stick + Glowing Blue Oval PS Button
    draw3DDPad(x + w * 0.115f, y + h * 0.33f, u * 0.086f, u * 0.028f, Color(0xFF343A48))
    draw3DThumbstick(x + w * 0.14f, y + h * 0.65f, u * 0.041f, Color(0xFF2F3542), p)
    drawGlowingLed(x + w * 0.12f, y + h * 0.83f, u * 0.011f, p.ledColor, p.isFocused)

    // Right △ ○ × □ Buttons + Right Symmetrical Analog Stick + Select/Start
    val rx = x + w * 0.885f
    val ry = y + h * 0.33f
    val sp = u * 0.034f
    draw3DButtonCap(rx, ry - sp, u * 0.014f, Color(0xFF343A48))
    draw3DButtonCap(rx + sp, ry, u * 0.014f, Color(0xFF343A48))
    draw3DButtonCap(rx, ry + sp, u * 0.014f, Color(0xFF343A48))
    draw3DButtonCap(rx - sp, ry, u * 0.014f, Color(0xFF343A48))
    draw3DThumbstick(x + w * 0.86f, y + h * 0.65f, u * 0.041f, Color(0xFF2F3542), p)
}
