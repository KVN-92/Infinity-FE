package com.infinityfe.app.ui.components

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
import com.infinityfe.app.ui.theme.InfinityColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun DrawScope.drawRomFoldersCategoryArt(
    cx: Float,
    cy: Float,
    u: Float,
    p: CategoryArtPalette
) {
    val fw = u * 0.96f
    val fh = u * 0.68f
    val fx = cx - fw * 0.54f
    val fy = cy - fh * 0.50f
    val backPath = Path().apply {
        val bx = fx - u * 0.06f
        val by = fy - u * 0.08f
        moveTo(bx, by + fh * 0.20f)
        lineTo(bx + fw * 0.08f, by)
        lineTo(bx + fw * 0.42f, by)
        lineTo(bx + fw * 0.50f, by + fh * 0.16f)
        lineTo(bx + fw, by + fh * 0.16f)
        lineTo(bx + fw, by + fh)
        lineTo(bx, by + fh)
        close()
    }
    drawPath(backPath, Brush.verticalGradient(listOf(lerp(p.shellTop, p.tertiary, 0.22f), p.shellBottom)))
    drawPath(backPath, color = p.tertiary.copy(alpha = 0.55f), style = Stroke(p.strokePx * 0.9f, join = StrokeJoin.Round))

    val frontPath = Path().apply {
        moveTo(fx, fy + fh * 0.20f)
        lineTo(fx + fw * 0.08f, fy)
        lineTo(fx + fw * 0.44f, fy)
        lineTo(fx + fw * 0.52f, fy + fh * 0.18f)
        lineTo(fx + fw, fy + fh * 0.18f)
        lineTo(fx + fw, fy + fh)
        lineTo(fx, fy + fh)
        close()
    }
    drawPath(frontPath, Brush.verticalGradient(listOf(lerp(p.shellTop, p.primary, 0.24f), p.shellBottom)))
    drawPath(
        frontPath,
        Brush.linearGradient(listOf(p.primary, p.secondary, p.tertiary)),
        style = Stroke(p.strokePx * 1.15f, join = StrokeJoin.Round)
    )

    // Gold microSD card peeking out on the bottom-right
    val sdW = u * 0.44f
    val sdH = u * 0.54f
    val sdX = cx + u * 0.18f
    val sdY = cy - u * 0.04f
    val ch = sdW * 0.28f
    val sdPath = Path().apply {
        moveTo(sdX + u * 0.04f, sdY)
        lineTo(sdX + sdW - ch, sdY)
        lineTo(sdX + sdW, sdY + ch)
        lineTo(sdX + sdW, sdY + sdH)
        lineTo(sdX, sdY + sdH)
        lineTo(sdX, sdY + u * 0.04f)
        close()
    }
    drawPath(sdPath, Brush.verticalGradient(listOf(lerp(p.shellTop, p.tertiary, 0.24f), p.recess)))
    for (i in 0..3) {
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(InfinityColors.RaAccent, InfinityColors.RaSecondary)),
            topLeft = Offset(sdX + u * 0.06f + i * (sdW * 0.155f), sdY + u * 0.055f),
            size = Size(sdW * 0.095f, sdH * 0.17f),
            cornerRadius = CornerRadius(u * 0.015f)
        )
    }
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(p.primary, p.tertiary)),
        topLeft = Offset(sdX + u * 0.06f, sdY + sdH * 0.48f),
        size = Size(sdW - u * 0.12f, sdH * 0.36f),
        cornerRadius = CornerRadius(u * 0.03f)
    )
    drawPath(sdPath, Brush.linearGradient(listOf(p.highlight, p.tertiary, p.primary)), style = Stroke(p.strokePx * 1.05f, join = StrokeJoin.Round))
}

internal fun DrawScope.drawBottomDockCategoryArt(
    cx: Float,
    cy: Float,
    u: Float,
    p: CategoryArtPalette
) {
    val dockW = u * 1.16f
    val dockH = u * 0.44f
    val dx = cx - dockW * 0.5f
    val dy = cy - dockH * 0.22f
    val chevY = dy - u * 0.18f
    val chev = Path().apply {
        moveTo(cx - u * 0.13f, chevY + u * 0.07f)
        lineTo(cx, chevY)
        lineTo(cx + u * 0.13f, chevY + u * 0.07f)
    }
    drawPath(chev, p.primary, style = Stroke(p.strokePx * 1.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawRoundRect(Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)), Offset(dx, dy), Size(dockW, dockH), CornerRadius(dockH * 0.46f))
    drawRoundRect(Brush.linearGradient(listOf(p.primary, p.secondary, p.tertiary)), Offset(dx, dy), Size(dockW, dockH), CornerRadius(dockH * 0.46f), style = Stroke(p.strokePx * 1.15f))

    val cols = listOf(InfinityColors.DownloadsAccent, InfinityColors.LocalLibraryAccent, InfinityColors.RommAccent, InfinityColors.SettingsAccent)
    val tileS = dockH * 0.58f
    val step = (dockW - u * 0.18f) / 5f
    val ty = dy + (dockH - tileS) * 0.5f
    cols.forEachIndexed { idx, col ->
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(lerp(col, Color.White, 0.22f), col)),
            topLeft = Offset(dx + u * 0.10f + idx * step, ty),
            size = Size(tileS, tileS),
            cornerRadius = CornerRadius(tileS * 0.26f)
        )
    }
    val gx = dx + u * 0.10f + 4 * step
    val dotS = tileS * 0.36f
    val gap = tileS * 0.16f
    for (r in 0..1) {
        for (c in 0..1) {
            drawRoundRect(p.silverLight, Offset(gx + c * (dotS + gap), ty + r * (dotS + gap)), Size(dotS, dotS), CornerRadius(dotS * 0.24f))
        }
    }
}

internal fun DrawScope.drawThemeVisualsCategoryArt(
    cx: Float,
    cy: Float,
    u: Float,
    p: CategoryArtPalette
) {
    val pivot = Offset(cx, cy + u * 0.36f)
    val swW = u * 0.26f
    val swH = u * 0.66f
    val swatches = listOf(
        -44f to InfinityColors.LocalLibraryAccent,
        -22f to InfinityColors.RommAccent,
        0f to InfinityColors.RaAccent,
        22f to InfinityColors.DownloadsAccent,
        44f to InfinityColors.SettingsAccent
    )
    swatches.forEach { (deg, col) ->
        rotate(degrees = deg, pivot = pivot) {
            val tl = Offset(pivot.x - swW * 0.5f, pivot.y - swH)
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(lerp(col, Color.White, 0.24f), col, lerp(col, Color(0xFF0A0B0F), 0.35f))),
                topLeft = tl,
                size = Size(swW, swH),
                cornerRadius = CornerRadius(u * 0.055f)
            )
            drawRoundRect(Color.White.copy(alpha = 0.60f), tl, Size(swW, swH), CornerRadius(u * 0.055f), style = Stroke(p.strokePx * 0.78f))
        }
    }
    drawCircle(p.recess, u * 0.06f, pivot)
    drawCircle(p.highlight, u * 0.06f, pivot, style = Stroke(p.strokePx * 0.95f))
    drawSparkleStar(Offset(cx - u * 0.44f, cy - u * 0.30f), u * 0.08f, p.primary)
    drawSparkleStar(Offset(cx + u * 0.44f, cy - u * 0.26f), u * 0.075f, p.tertiary)
}

internal fun DrawScope.drawAndroidAppsCategoryArt(
    cx: Float,
    cy: Float,
    u: Float,
    p: CategoryArtPalette
) {
    val headCx = cx - u * 0.24f
    val headR = u * 0.25f
    val headBaseY = cy + u * 0.12f
    drawLine(p.tertiary, Offset(headCx - headR * 0.4f, headBaseY - headR * 0.72f), Offset(headCx - headR * 0.74f, headBaseY - headR * 1.24f), p.strokePx * 1.3f, StrokeCap.Round)
    drawLine(p.tertiary, Offset(headCx + headR * 0.4f, headBaseY - headR * 0.72f), Offset(headCx + headR * 0.74f, headBaseY - headR * 1.24f), p.strokePx * 1.3f, StrokeCap.Round)
    val dome = Path().apply {
        arcTo(Rect(headCx - headR, headBaseY - headR, headCx + headR, headBaseY + headR), 180f, 180f, false)
        close()
    }
    drawPath(dome, Brush.verticalGradient(listOf(InfinityColors.SettingsAccent, InfinityColors.SettingsSecondary)))
    drawCircle(p.recess, headR * 0.13f, Offset(headCx - headR * 0.36f, headBaseY - headR * 0.36f))
    drawCircle(p.recess, headR * 0.13f, Offset(headCx + headR * 0.36f, headBaseY - headR * 0.36f))

    val tileS = u * 0.22f
    val gap = u * 0.065f
    val gx = cx + u * 0.07f
    val gy = cy - u * 0.25f
    val cols = listOf(p.primary, InfinityColors.DownloadsAccent, InfinityColors.LocalLibraryAccent, InfinityColors.RommAccent)
    for (idx in 0..3) {
        val r = idx / 2
        val c = idx % 2
        val col = cols[idx]
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(lerp(col, Color.White, 0.22f), col)),
            topLeft = Offset(gx + c * (tileS + gap), gy + r * (tileS + gap)),
            size = Size(tileS, tileS),
            cornerRadius = CornerRadius(u * 0.055f)
        )
    }
}

internal fun DrawScope.drawRetroAchievementsCategoryArt(
    cx: Float,
    cy: Float,
    u: Float,
    p: CategoryArtPalette
) {
    val cupW = u * 0.56f
    val cupH = u * 0.42f
    val cupTop = cy - u * 0.38f
    val goldBrush = Brush.verticalGradient(listOf(Color(0xFFFFF5BA), InfinityColors.RaAccent, InfinityColors.RommSecondary))
    drawArc(goldBrush, 90f, 180f, false, Offset(cx - cupW * 0.78f, cupTop + cupH * 0.10f), Size(cupW * 0.40f, cupH * 0.62f), style = Stroke(p.strokePx * 1.45f, cap = StrokeCap.Round))
    drawArc(goldBrush, -90f, 180f, false, Offset(cx + cupW * 0.38f, cupTop + cupH * 0.10f), Size(cupW * 0.40f, cupH * 0.62f), style = Stroke(p.strokePx * 1.45f, cap = StrokeCap.Round))
    val cup = Path().apply {
        moveTo(cx - cupW * 0.5f, cupTop)
        lineTo(cx + cupW * 0.5f, cupTop)
        lineTo(cx + cupW * 0.36f, cupTop + cupH * 0.75f)
        cubicTo(cx + cupW * 0.24f, cupTop + cupH, cx - cupW * 0.24f, cupTop + cupH, cx - cupW * 0.36f, cupTop + cupH * 0.75f)
        close()
    }
    drawPath(cup, goldBrush)
    drawPath(cup, Color.White.copy(alpha = 0.60f), style = Stroke(p.strokePx * 0.85f))
    drawLine(goldBrush, Offset(cx, cupTop + cupH * 0.94f), Offset(cx, cupTop + cupH * 1.48f), p.strokePx * 2.5f, StrokeCap.Round)
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(p.primary, InfinityColors.RaAccent, p.tertiary)),
        topLeft = Offset(cx - cupW * 0.42f, cupTop + cupH * 1.44f),
        size = Size(cupW * 0.84f, u * 0.10f),
        cornerRadius = CornerRadius(u * 0.035f)
    )
    drawSparkleStar(Offset(cx + u * 0.40f, cy - u * 0.30f), u * 0.11f, InfinityColors.RaAccent)
    drawSparkleStar(Offset(cx - u * 0.42f, cy + u * 0.14f), u * 0.085f, p.tertiary)
}

internal fun DrawScope.drawArtworkScrapersCategoryArt(
    cx: Float,
    cy: Float,
    u: Float,
    p: CategoryArtPalette
) {
    val cardW = u * 0.58f
    val cardH = u * 0.72f
    rotate(degrees = -10f, pivot = Offset(cx - u * 0.14f, cy)) {
        val bx = cx - cardW * 0.68f
        val by = cy - cardH * 0.48f
        drawRoundRect(Brush.verticalGradient(listOf(lerp(p.shellTop, p.tertiary, 0.26f), p.shellBottom)), Offset(bx, by), Size(cardW, cardH), CornerRadius(u * 0.06f))
        drawRoundRect(p.tertiary.copy(alpha = 0.75f), Offset(bx, by), Size(cardW, cardH), CornerRadius(u * 0.06f), style = Stroke(p.strokePx))
    }
    val fx = cx - cardW * 0.34f
    val fy = cy - cardH * 0.44f
    drawRoundRect(Brush.linearGradient(listOf(lerp(p.shellTop, p.primary, 0.38f), p.shellBottom)), Offset(fx, fy), Size(cardW, cardH), CornerRadius(u * 0.06f))
    drawCircle(InfinityColors.RaAccent, cardW * 0.14f, Offset(fx + cardW * 0.70f, fy + cardH * 0.28f))
    val mtn = Path().apply {
        moveTo(fx + cardW * 0.08f, fy + cardH * 0.84f)
        lineTo(fx + cardW * 0.36f, fy + cardH * 0.46f)
        lineTo(fx + cardW * 0.58f, fy + cardH * 0.68f)
        lineTo(fx + cardW * 0.76f, fy + cardH * 0.50f)
        lineTo(fx + cardW * 0.92f, fy + cardH * 0.84f)
        close()
    }
    drawPath(mtn, Brush.horizontalGradient(listOf(p.primary, p.secondary, p.tertiary)))
    drawRoundRect(Brush.linearGradient(listOf(p.highlight, p.primary, p.tertiary)), Offset(fx, fy), Size(cardW, cardH), CornerRadius(u * 0.06f), style = Stroke(p.strokePx * 1.15f))
    drawSparkleStar(Offset(cx + u * 0.42f, cy - u * 0.32f), u * 0.10f, InfinityColors.RaAccent)
}

internal fun DrawScope.drawLauncherSetupCategoryArt(
    cx: Float,
    cy: Float,
    u: Float,
    p: CategoryArtPalette
) {
    val hw = u * 0.88f
    val hh = u * 0.80f
    val topY = cy - hh * 0.50f
    val house = Path().apply {
        moveTo(cx, topY)
        lineTo(cx + hw * 0.50f, topY + hh * 0.42f)
        lineTo(cx + hw * 0.36f, topY + hh * 0.42f)
        lineTo(cx + hw * 0.36f, topY + hh)
        lineTo(cx - hw * 0.36f, topY + hh)
        lineTo(cx - hw * 0.36f, topY + hh * 0.42f)
        lineTo(cx - hw * 0.50f, topY + hh * 0.42f)
        close()
    }
    drawPath(house, Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)))
    drawPath(house, Brush.linearGradient(listOf(p.primary, p.secondary, p.tertiary)), style = Stroke(p.strokePx * 1.25f, join = StrokeJoin.Round))
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(p.primary, p.secondary, p.tertiary)),
        topLeft = Offset(cx - hw * 0.22f, topY + hh * 0.50f),
        size = Size(hw * 0.44f, hh * 0.34f),
        cornerRadius = CornerRadius(u * 0.04f)
    )
    drawSparkleStar(Offset(cx + hw * 0.44f, topY + hh * 0.14f), u * 0.08f, p.primary)
}

internal fun DrawScope.drawPermissionsRolesCategoryArt(
    cx: Float,
    cy: Float,
    u: Float,
    p: CategoryArtPalette
) {
    val shW = u * 0.74f
    val shH = u * 0.84f
    val topY = cy - shH * 0.50f
    val shield = Path().apply {
        moveTo(cx, topY)
        lineTo(cx + shW * 0.48f, topY + shH * 0.16f)
        lineTo(cx + shW * 0.44f, cy + shH * 0.08f)
        cubicTo(cx + shW * 0.36f, cy + shH * 0.34f, cx + shW * 0.14f, cy + shH * 0.44f, cx, cy + shH * 0.50f)
        cubicTo(cx - shW * 0.14f, cy + shH * 0.44f, cx - shW * 0.36f, cy + shH * 0.34f, cx - shW * 0.44f, cy + shH * 0.08f)
        lineTo(cx - shW * 0.48f, topY + shH * 0.16f)
        close()
    }
    drawPath(shield, Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)))
    drawPath(shield, Brush.linearGradient(listOf(p.primary, p.tertiary, InfinityColors.DownloadsAccent)), style = Stroke(p.strokePx * 1.3f, join = StrokeJoin.Round))
    val check = Path().apply {
        moveTo(cx - shW * 0.18f, cy + u * 0.01f)
        lineTo(cx - shW * 0.04f, cy + u * 0.14f)
        lineTo(cx + shW * 0.22f, cy - u * 0.15f)
    }
    drawPath(check, Brush.horizontalGradient(listOf(p.primary, p.tertiary)), style = Stroke(p.strokePx * 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

internal fun DrawScope.drawBackupsVaultCategoryArt(
    cx: Float,
    cy: Float,
    u: Float,
    p: CategoryArtPalette
) {
    val boxW = u * 0.64f
    val boxH = u * 0.52f
    val bx = cx - boxW * 0.5f
    val by = cy - boxH * 0.38f
    drawArc(
        color = p.tertiary,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(cx - u * 0.18f, by - u * 0.20f),
        size = Size(u * 0.36f, u * 0.36f),
        style = Stroke(p.strokePx * 2.0f, cap = StrokeCap.Round)
    )
    drawRoundRect(Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)), Offset(bx, by), Size(boxW, boxH), CornerRadius(u * 0.075f))
    drawRoundRect(Brush.linearGradient(listOf(p.highlight, p.primary, p.tertiary)), Offset(bx, by), Size(boxW, boxH), CornerRadius(u * 0.075f), style = Stroke(p.strokePx * 1.2f))
    drawCircle(p.primary, u * 0.065f, Offset(cx, by + boxH * 0.44f))
    drawLine(p.tertiary, Offset(cx, by + boxH * 0.50f), Offset(cx, by + boxH * 0.72f), p.strokePx * 1.8f, StrokeCap.Round)
}

internal fun DrawScope.drawDownloadsNetworkCategoryArt(
    cx: Float,
    cy: Float,
    u: Float,
    p: CategoryArtPalette
) {
    val ringR = u * 0.42f
    drawCircle(Brush.radialGradient(listOf(p.shellTop, p.recess)), ringR, Offset(cx, cy))
    drawCircle(Brush.linearGradient(listOf(p.primary, p.secondary, p.tertiary)), ringR, Offset(cx, cy), style = Stroke(p.strokePx * 1.35f))
    drawLine(p.primary, Offset(cx, cy - u * 0.20f), Offset(cx, cy + u * 0.14f), p.strokePx * 2.2f, StrokeCap.Round)
    val arrow = Path().apply {
        moveTo(cx - u * 0.14f, cy + u * 0.02f)
        lineTo(cx, cy + u * 0.17f)
        lineTo(cx + u * 0.14f, cy + u * 0.02f)
    }
    drawPath(arrow, p.tertiary, style = Stroke(p.strokePx * 2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawLine(p.secondary, Offset(cx - u * 0.18f, cy + u * 0.25f), Offset(cx + u * 0.18f, cy + u * 0.25f), p.strokePx * 1.6f, StrokeCap.Round)
}

internal fun DrawScope.drawDeviceTelemetryCategoryArt(
    cx: Float,
    cy: Float,
    u: Float,
    p: CategoryArtPalette
) {
    val r = u * 0.44f
    val gy = cy + u * 0.14f
    drawArc(p.shellTop, 180f, 180f, false, Offset(cx - r, gy - r), Size(r * 2f, r * 2f), style = Stroke(u * 0.11f, cap = StrokeCap.Round))
    drawArc(
        brush = Brush.horizontalGradient(listOf(p.primary, p.secondary, InfinityColors.RaAccent, InfinityColors.RommAccent)),
        startAngle = 180f,
        sweepAngle = 145f,
        useCenter = false,
        topLeft = Offset(cx - r, gy - r),
        size = Size(r * 2f, r * 2f),
        style = Stroke(u * 0.09f, cap = StrokeCap.Round)
    )
    for (deg in listOf(200.0, 235.0, 270.0, 305.0, 340.0)) {
        val rad = deg * PI / 180.0
        drawCircle(Color.White.copy(alpha = 0.8f), u * 0.02f, Offset(cx + (r * 0.72f * cos(rad)).toFloat(), gy + (r * 0.72f * sin(rad)).toFloat()))
    }
    val needleRad = 315.0 * PI / 180.0
    drawLine(p.highlight, Offset(cx, gy), Offset(cx + (r * 0.68f * cos(needleRad)).toFloat(), gy + (r * 0.68f * sin(needleRad)).toFloat()), p.strokePx * 1.7f, StrokeCap.Round)
    drawCircle(p.primary, u * 0.065f, Offset(cx, gy))
}

internal fun DrawScope.drawDiagnosticsLogsCategoryArt(
    cx: Float,
    cy: Float,
    u: Float,
    p: CategoryArtPalette
) {
    val tw = u * 0.96f
    val th = u * 0.72f
    val tx = cx - tw * 0.5f
    val ty = cy - th * 0.5f
    drawRoundRect(Brush.verticalGradient(listOf(p.shellTop, p.recess)), Offset(tx, ty), Size(tw, th), CornerRadius(u * 0.075f))
    val dotY = ty + u * 0.095f
    drawCircle(InfinityColors.RommAccent, u * 0.024f, Offset(tx + u * 0.10f, dotY))
    drawCircle(InfinityColors.RaAccent, u * 0.024f, Offset(tx + u * 0.18f, dotY))
    drawCircle(p.primary, u * 0.024f, Offset(tx + u * 0.26f, dotY))
    drawLine(p.secondary.copy(alpha = 0.45f), Offset(tx, ty + u * 0.18f), Offset(tx + tw, ty + u * 0.18f), p.strokePx * 0.8f)

    val specs = listOf(0.32f to 0.74f, 0.49f to 0.54f, 0.66f to 0.80f, 0.83f to 0.42f)
    val cols = listOf(p.primary, p.secondary, InfinityColors.RaAccent, p.tertiary)
    specs.forEachIndexed { idx, (yFrac, wFrac) ->
        val ly = ty + th * yFrac
        drawLine(cols[idx], Offset(tx + u * 0.11f, ly), Offset(tx + u * 0.11f + (tw - u * 0.22f) * wFrac, ly), p.strokePx * 1.45f, StrokeCap.Round)
    }
    drawRoundRect(Brush.linearGradient(listOf(p.highlight, p.primary, p.secondary)), Offset(tx, ty), Size(tw, th), CornerRadius(u * 0.075f), style = Stroke(p.strokePx * 1.15f))
}
