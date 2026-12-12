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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Collector-Grade Smart Library Folder Emblems (Favorites, Recent, Collections, All Games, Custom Folder).
 */

internal fun DrawScope.drawFavoritesEmblem(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    val cx = ox + u * 0.50f
    val cy = oy + u * 0.52f
    val heartW = u * 0.64f
    val heartH = u * 0.62f
    val top = cy - heartH * 0.50f
    val topCleftY = top + heartH * 0.24f
    val bottomTipY = top + heartH * 0.94f

    val roseGlow = Color(0xFFFB7185)
    val rosePrimary = Color(0xFFF43F5E)
    val roseDeep = Color(0xFFBE123C)

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                rosePrimary.copy(alpha = if (p.isFocused) 0.36f else 0.20f),
                roseGlow.copy(alpha = if (p.isFocused) 0.12f else 0.05f),
                Color.Transparent
            ),
            center = Offset(cx, cy),
            radius = u * 0.45f
        ),
        radius = u * 0.45f,
        center = Offset(cx, cy)
    )

    val heartPath = Path().apply {
        moveTo(cx, topCleftY)
        cubicTo(
            cx + heartW * 0.16f, top,
            cx + heartW * 0.54f, top + heartH * 0.08f,
            cx + heartW * 0.48f, top + heartH * 0.42f
        )
        cubicTo(
            cx + heartW * 0.44f, top + heartH * 0.64f,
            cx + heartW * 0.18f, top + heartH * 0.80f,
            cx, bottomTipY
        )
        cubicTo(
            cx - heartW * 0.18f, top + heartH * 0.80f,
            cx - heartW * 0.44f, top + heartH * 0.64f,
            cx - heartW * 0.48f, top + heartH * 0.42f
        )
        cubicTo(
            cx - heartW * 0.54f, top + heartH * 0.08f,
            cx - heartW * 0.16f, top,
            cx, topCleftY
        )
        close()
    }

    drawPath(
        path = heartPath,
        color = rosePrimary.copy(alpha = if (p.isFocused) 0.36f else 0.20f),
        style = Stroke(width = u * 0.052f, join = StrokeJoin.Round)
    )

    drawPath(
        path = heartPath,
        brush = Brush.verticalGradient(
            colors = listOf(roseGlow, rosePrimary, roseDeep),
            startY = top,
            endY = bottomTipY
        )
    )

    drawPath(
        path = heartPath,
        color = if (p.isFocused) Color.White.copy(alpha = 0.88f) else roseGlow.copy(alpha = 0.85f),
        style = Stroke(width = (u * 0.022f).coerceAtLeast(p.strokePx * 1.15f), join = StrokeJoin.Round)
    )

    val glint = Path().apply {
        moveTo(cx - heartW * 0.30f, top + heartH * 0.34f)
        quadraticTo(
            cx - heartW * 0.28f, top + heartH * 0.18f,
            cx - heartW * 0.14f, top + heartH * 0.17f
        )
    }
    drawPath(
        path = glint,
        color = Color.White.copy(alpha = if (p.isFocused) 0.55f else 0.36f),
        style = Stroke(width = (u * 0.024f).coerceAtLeast(1.4f), cap = StrokeCap.Round)
    )
}

internal fun DrawScope.drawRecentEmblem(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    val cx = ox + u * 0.50f
    val cy = oy + u * 0.52f
    val r = u * 0.33f
    drawStudioFloorShadow(cx, oy + u * 0.90f, u * 0.29f, u * 0.05f, alpha = 0.48f)

    drawRoundRect(
        color = Color(0xFF64748B),
        topLeft = Offset(cx - u * 0.045f, cy - r - u * 0.075f),
        size = Size(u * 0.09f, u * 0.055f),
        cornerRadius = CornerRadius(u * 0.02f, u * 0.02f)
    )
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(Color(0xFFE0F2FE), Color(0xFF38BDF8), Color(0xFF0284C7))),
        topLeft = Offset(cx - u * 0.068f, cy - r - u * 0.105f),
        size = Size(u * 0.136f, u * 0.042f),
        cornerRadius = CornerRadius(u * 0.018f, u * 0.018f)
    )

    drawCircle(
        color = Color(0xFF082F49),
        radius = r,
        center = Offset(cx, cy + u * 0.024f)
    )

    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFE0F2FE), Color(0xFF38BDF8), Color(0xFF0369A1), Color(0xFF082F49)),
            start = Offset(cx - r, cy - r),
            end = Offset(cx + r, cy + r)
        ),
        radius = r,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = Color.White.copy(alpha = if (p.isFocused) 0.65f else 0.40f),
        radius = r,
        center = Offset(cx, cy),
        style = Stroke(width = p.strokePx * 1.1f)
    )

    val dialR = r * 0.82f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF102033), Color(0xFF070C16), Color(0xFF04070D)),
            center = Offset(cx - dialR * 0.15f, cy - dialR * 0.18f),
            radius = dialR * 1.15f
        ),
        radius = dialR,
        center = Offset(cx, cy)
    )

    for (h in 0 until 12) {
        val ang = (-90.0 + h * 30.0) * PI / 180.0
        val major = h % 3 == 0
        val rOuter = dialR * 0.90f
        val rInner = dialR * (if (major) 0.74f else 0.81f)
        drawLine(
            color = if (major) Color(0xFFBAE6FD) else Color(0xFF64748B),
            start = Offset(cx + (rInner * cos(ang)).toFloat(), cy + (rInner * sin(ang)).toFloat()),
            end = Offset(cx + (rOuter * cos(ang)).toFloat(), cy + (rOuter * sin(ang)).toFloat()),
            strokeWidth = if (major) p.strokePx * 1.25f else p.strokePx * 0.75f,
            cap = StrokeCap.Round
        )
    }

    val arcR = dialR * 0.62f
    drawArc(
        brush = Brush.sweepGradient(
            colors = listOf(Color(0xFF10F29A), Color(0xFF22D3EE), Color(0xFF38BDF8), Color(0xFF10F29A)),
            center = Offset(cx, cy)
        ),
        startAngle = -55f,
        sweepAngle = -230f,
        useCenter = false,
        topLeft = Offset(cx - arcR, cy - arcR),
        size = Size(arcR * 2f, arcR * 2f),
        style = Stroke(width = p.strokePx * 2.2f, cap = StrokeCap.Round)
    )
    val tipAngle = (-285.0) * PI / 180.0
    val tipX = cx + (arcR * cos(tipAngle)).toFloat()
    val tipY = cy + (arcR * sin(tipAngle)).toFloat()
    val arrowSize = u * 0.044f
    val arrow = Path().apply {
        moveTo(tipX + arrowSize * 0.75f, tipY - arrowSize * 0.15f)
        lineTo(tipX - arrowSize * 0.55f, tipY - arrowSize * 0.70f)
        lineTo(tipX - arrowSize * 0.35f, tipY + arrowSize * 0.65f)
        close()
    }
    drawPath(arrow, color = Color(0xFF22D3EE))

    drawLine(
        color = Color(0xFF10F29A),
        start = Offset(cx, cy),
        end = Offset(cx, cy - dialR * 0.54f),
        strokeWidth = p.strokePx * 2.1f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color.White,
        start = Offset(cx, cy),
        end = Offset(cx + dialR * 0.40f, cy + dialR * 0.20f),
        strokeWidth = p.strokePx * 1.8f,
        cap = StrokeCap.Round
    )
    drawGlowingLed(cx, cy, u * 0.026f, Color(0xFF22D3EE), p.isFocused)
}

internal fun DrawScope.drawCollectionsEmblem(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    val cx = ox + u * 0.50f
    val cy = oy + u * 0.52f
    val violetGlow = Color(0xFFA855F7)
    val cyanGlow = Color(0xFF38BDF8)
    val violetBright = Color(0xFFD8B4FE)

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                violetGlow.copy(alpha = if (p.isFocused) 0.34f else 0.18f),
                cyanGlow.copy(alpha = if (p.isFocused) 0.12f else 0.05f),
                Color.Transparent
            ),
            center = Offset(cx, cy),
            radius = u * 0.46f
        ),
        radius = u * 0.46f,
        center = Offset(cx, cy)
    )

    val cardW = u * 0.54f
    val cardH = u * 0.38f
    val cr = CornerRadius(u * 0.068f, u * 0.068f)
    val rimW = (u * 0.022f).coerceAtLeast(p.strokePx * 1.15f)

    val backW = cardW * 0.78f
    val backX = cx - backW * 0.5f
    val backY = cy - cardH * 0.76f
    drawRoundRect(
        color = violetGlow.copy(alpha = 0.32f),
        topLeft = Offset(backX, backY),
        size = Size(backW, cardH * 0.60f),
        cornerRadius = cr
    )
    drawRoundRect(
        color = violetBright.copy(alpha = if (p.isFocused) 0.65f else 0.42f),
        topLeft = Offset(backX, backY),
        size = Size(backW, cardH * 0.60f),
        cornerRadius = cr,
        style = Stroke(width = rimW * 0.85f)
    )

    val midW = cardW * 0.90f
    val midX = cx - midW * 0.5f
    val midY = cy - cardH * 0.50f
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFF4C1D95).copy(alpha = 0.88f), Color(0xFF1E3A8A).copy(alpha = 0.88f)),
            startX = midX,
            endX = midX + midW
        ),
        topLeft = Offset(midX, midY),
        size = Size(midW, cardH * 0.78f),
        cornerRadius = cr
    )
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(violetBright.copy(alpha = 0.75f), cyanGlow.copy(alpha = 0.75f)),
            startX = midX,
            endX = midX + midW
        ),
        topLeft = Offset(midX, midY),
        size = Size(midW, cardH * 0.78f),
        cornerRadius = cr,
        style = Stroke(width = rimW * 0.95f)
    )

    val frontX = cx - cardW * 0.5f
    val frontY = cy - cardH * 0.18f
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFA855F7), Color(0xFF7C3AED), Color(0xFF38BDF8)),
            start = Offset(frontX, frontY),
            end = Offset(frontX + cardW, frontY + cardH)
        ),
        topLeft = Offset(frontX, frontY),
        size = Size(cardW, cardH),
        cornerRadius = cr
    )
    drawRoundRect(
        color = if (p.isFocused) Color.White.copy(alpha = 0.88f) else violetBright.copy(alpha = 0.82f),
        topLeft = Offset(frontX, frontY),
        size = Size(cardW, cardH),
        cornerRadius = cr,
        style = Stroke(width = rimW)
    )

    drawLine(
        color = Color.White.copy(alpha = if (p.isFocused) 0.78f else 0.52f),
        start = Offset(cx - cardW * 0.18f, frontY + cardH * 0.48f),
        end = Offset(cx + cardW * 0.18f, frontY + cardH * 0.48f),
        strokeWidth = (u * 0.028f).coerceAtLeast(1.8f),
        cap = StrokeCap.Round
    )
}

internal fun DrawScope.drawConsolesFolderEmblem(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    drawSculptedMobiusInfinityMark(
        center = Offset(ox + u * 0.50f, oy + u * 0.52f),
        markWidth = u * 0.80f,
        markHeight = u * 0.44f,
        showAmbientHalo = true,
        haloIntensity = if (p.isFocused) 1.15f else 0.72f
    )
}

internal fun DrawScope.drawCustomFolderEmblem(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    drawStudioFloorShadow(ox + u * 0.50f, oy + u * 0.89f, u * 0.36f, u * 0.052f, alpha = 0.46f)

    val x = ox + u * 0.12f
    val backY = oy + u * 0.24f
    val w = u * 0.76f
    val h = u * 0.56f
    val cr = CornerRadius(u * 0.06f, u * 0.06f)

    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(p.primaryAccent, lerp(p.primaryAccent, Color(0xFF1E1B4B), 0.55f)),
            startY = backY - u * 0.09f,
            endY = backY + u * 0.08f
        ),
        topLeft = Offset(x + u * 0.02f, backY - u * 0.085f),
        size = Size(w * 0.40f, u * 0.16f),
        cornerRadius = CornerRadius(u * 0.042f, u * 0.042f)
    )
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(lerp(p.shellFront, p.primaryAccent, 0.35f), Color(0xFF0E1322)),
            startY = backY,
            endY = backY + h
        ),
        topLeft = Offset(x + u * 0.02f, backY),
        size = Size(w - u * 0.04f, h * 0.92f),
        cornerRadius = cr
    )

    data class MiniTile(val tx: Float, val ty: Float, val topC: Color, val botC: Color)
    val tiles = listOf(
        MiniTile(x + w * 0.12f, backY + u * 0.06f, Color(0xFF38BDF8), Color(0xFF1D4ED8)),
        MiniTile(x + w * 0.38f, backY + u * 0.01f, Color(0xFFE879F9), Color(0xFF7E22CE)),
        MiniTile(x + w * 0.63f, backY + u * 0.07f, Color(0xFF34D399), Color(0xFF047857))
    )
    val tileSize = u * 0.19f
    val tileCr = CornerRadius(u * 0.042f, u * 0.042f)
    tiles.forEach { t ->
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.55f),
            topLeft = Offset(t.tx + u * 0.01f, t.ty + u * 0.015f),
            size = Size(tileSize, tileSize),
            cornerRadius = tileCr
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(t.topC, t.botC), startY = t.ty, endY = t.ty + tileSize),
            topLeft = Offset(t.tx, t.ty),
            size = Size(tileSize, tileSize),
            cornerRadius = tileCr
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.55f),
            topLeft = Offset(t.tx, t.ty),
            size = Size(tileSize, tileSize),
            cornerRadius = tileCr,
            style = Stroke(width = p.strokePx * 0.8f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.82f),
            radius = tileSize * 0.20f,
            center = Offset(t.tx + tileSize * 0.50f, t.ty + tileSize * 0.44f)
        )
    }

    val flapTopY = backY + h * 0.30f
    val flapBotY = backY + h
    val flap = Path().apply {
        moveTo(x - u * 0.015f, flapTopY)
        lineTo(x + w + u * 0.015f, flapTopY)
        lineTo(x + w - u * 0.02f, flapBotY)
        lineTo(x + u * 0.02f, flapBotY)
        close()
    }
    drawPath(
        flap,
        brush = Brush.verticalGradient(
            colors = listOf(
                lerp(p.shellTop, Color.White, 0.24f).copy(alpha = 0.90f),
                lerp(p.shellFront, p.primaryAccent, 0.28f).copy(alpha = 0.94f),
                Color(0xFF0D1220).copy(alpha = 0.96f)
            ),
            startY = flapTopY,
            endY = flapBotY
        )
    )
    drawPath(
        flap,
        color = Color.White.copy(alpha = if (p.isFocused) 0.62f else 0.38f),
        style = Stroke(width = p.strokePx * 1.1f, join = StrokeJoin.Round)
    )
    drawLine(
        color = Color.White.copy(alpha = if (p.isFocused) 0.78f else 0.50f),
        start = Offset(x + u * 0.04f, flapTopY + p.strokePx),
        end = Offset(x + w - u * 0.04f, flapTopY + p.strokePx),
        strokeWidth = p.strokePx * 1.25f,
        cap = StrokeCap.Round
    )
}
