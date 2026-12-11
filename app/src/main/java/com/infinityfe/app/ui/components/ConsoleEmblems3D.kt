package com.infinityfe.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.infinityfe.app.display.ALL_GAMES_FOLDER_ID
import com.infinityfe.app.display.ANDROID_APPS_PLATFORM_ID
import com.infinityfe.app.display.COLLECTIONS_FOLDER_ID
import com.infinityfe.app.display.CONSOLES_FOLDER_ID
import com.infinityfe.app.display.ConsoleCategory
import com.infinityfe.app.display.FAVORITES_FOLDER_ID
import com.infinityfe.app.display.RECENT_FOLDER_ID
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.viewmodel.ConsoleTileKind
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Clean 3D-shaded holographic console/platform emblems for the Infinity Coverflow showcase.
 * Designed for crisp recognition against translucent colored glass cards without extra chrome.
 */
@Composable
fun ConsoleEmblem3D(
    consoleId: String,
    shortName: String,
    kind: ConsoleTileKind,
    rimTint: Color,
    emblemTint: Color,
    isFocused: Boolean,
    modifier: Modifier = Modifier
) {
    val key = resolveEmblem3dKey(consoleId, kind)
    val textMeasurer = rememberTextMeasurer()

    Canvas(modifier = modifier) {
        val unit = minOf(size.width, size.height)
        if (unit <= 2f) return@Canvas
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val primaryGlow = if (isFocused) lerp(emblemTint, Color.White, 0.25f) else emblemTint.copy(alpha = 0.88f)
        val shadowFace = lerp(rimTint, Color(0xFF060A18), 0.62f)
        val midFace = lerp(rimTint, Color.White, 0.18f)
        val highlightFace = lerp(emblemTint, Color.White, 0.58f)

        // Subtle volumetric back glow behind emblem
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    rimTint.copy(alpha = if (isFocused) 0.28f else 0.14f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = unit * 0.48f
            ),
            radius = unit * 0.48f,
            center = Offset(cx, cy)
        )

        when (key) {
            "gc" -> drawIsometricGameCubeEmblem(cx, cy, unit, highlightFace, midFace, shadowFace)
            "ps2", "psx", "ps3" -> drawPlayStation3DEmblem(
                label = if (key == "ps2") "PS2" else if (key == "ps3") "PS3" else "PS",
                cx = cx,
                cy = cy,
                unit = unit,
                highlight = highlightFace,
                rimTint = rimTint,
                textMeasurer = textMeasurer
            )
            "n3ds", "nds" -> drawClamshell3dEmblem(
                cx = cx,
                cy = cy,
                unit = unit,
                highlight = highlightFace,
                midFace = midFace,
                shadowFace = shadowFace,
                screenGlow = rimTint
            )
            "psp", "psvita" -> drawHandheldTypeEmblem(
                label = if (key == "psvita") "VITA" else "PSP",
                cx = cx,
                cy = cy,
                unit = unit,
                highlight = highlightFace,
                rimTint = rimTint,
                textMeasurer = textMeasurer
            )
            "dreamcast" -> drawSpiral3dEmblem(
                cx = cx,
                cy = cy,
                unit = unit,
                spiralTint = primaryGlow,
                accentGlow = rimTint
            )
            "switch" -> drawSwitch3dEmblem(cx, cy, unit, highlightFace, rimTint, shadowFace)
            "n64" -> drawN643dCubeEmblem(cx, cy, unit, highlightFace, rimTint, shadowFace)
            "snes", "sfc" -> drawSnesDiamond3dEmblem(cx, cy, unit, highlightFace, rimTint, shadowFace)
            "nes", "fc" -> drawNesDpad3dEmblem(cx, cy, unit, highlightFace, rimTint, shadowFace)
            "gba", "gbc", "gb" -> drawGameBoy3dEmblem(cx, cy, unit, highlightFace, rimTint, shadowFace, wide = key == "gba")
            "wii", "wiiu" -> drawWiiSlashEmblem(cx, cy, unit, highlightFace, rimTint, shadowFace)
            "xbox", "xbox360" -> drawXboxSphere3dEmblem(cx, cy, unit, highlightFace, rimTint, shadowFace)
            "megadrive", "genesis", "saturn", "gamegear", "mastersystem" ->
                drawSegaSpeedCrestEmblem(cx, cy, unit, highlightFace, rimTint)
            "arcade", "mame", "fba", "neogeo" -> drawArcadeJoystick3dEmblem(cx, cy, unit, highlightFace, rimTint, shadowFace)
            "atari2600", "atari5200", "atari7800", "atarilynx", "atarijaguar" ->
                drawAtariWing3dEmblem(cx, cy, unit, highlightFace, rimTint)
            "android" -> drawAndroidSparkEmblem(cx, cy, unit, highlightFace, rimTint, shadowFace)
            "favorites" -> drawHeartCrystal3dEmblem(cx, cy, unit, highlightFace, rimTint, shadowFace)
            "recent" -> drawOrbitalClock3dEmblem(cx, cy, unit, highlightFace, rimTint)
            "collections" -> drawCardStack3dEmblem(cx, cy, unit, highlightFace, midFace, shadowFace)
            "consoles_folder", "custom_folder" -> drawMultiDeckEmblem(cx, cy, unit, highlightFace, midFace, shadowFace)
            else -> drawMonogramBadge3dEmblem(
                badgeText = shortName.uppercase().take(4).ifBlank { "SYS" },
                cx = cx,
                cy = cy,
                unit = unit,
                highlight = highlightFace,
                rimTint = rimTint,
                textMeasurer = textMeasurer
            )
        }
    }
}

private fun DrawScope.drawIsometricGameCubeEmblem(
    cx: Float,
    cy: Float,
    unit: Float,
    highlight: Color,
    mid: Color,
    shadow: Color
) {
    val r = unit * 0.34f
    val dx = r * 0.866f
    val dy = r * 0.5f

    val top = Offset(cx, cy - r)
    val topRight = Offset(cx + dx, cy - dy)
    val topLeft = Offset(cx - dx, cy - dy)
    val center = Offset(cx, cy)
    val bottomRight = Offset(cx + dx, cy + dy)
    val bottomLeft = Offset(cx - dx, cy + dy)
    val bottom = Offset(cx, cy + r)

    // Left shaded face
    val leftFace = Path().apply {
        moveTo(topLeft.x, topLeft.y)
        lineTo(center.x, center.y)
        lineTo(bottom.x, bottom.y)
        lineTo(bottomLeft.x, bottomLeft.y)
        close()
    }
    drawPath(leftFace, Brush.verticalGradient(listOf(mid.copy(alpha = 0.72f), shadow.copy(alpha = 0.92f))))

    // Right mid face with signature GameCube notch opening
    val rightFace = Path().apply {
        moveTo(center.x, center.y)
        lineTo(topRight.x, topRight.y)
        lineTo(bottomRight.x, bottomRight.y)
        lineTo(bottom.x, bottom.y)
        close()
    }
    drawPath(rightFace, Brush.verticalGradient(listOf(mid, shadow)))

    // Top bright face
    val topFace = Path().apply {
        moveTo(top.x, top.y)
        lineTo(topRight.x, topRight.y)
        lineTo(center.x, center.y)
        lineTo(topLeft.x, topLeft.y)
        close()
    }
    drawPath(topFace, Brush.linearGradient(listOf(highlight, mid)))

    // Sculpted outer GameCube "G" beveled band & inner shadow block
    val innerR = r * 0.44f
    val innerDx = innerR * 0.866f
    val innerDy = innerR * 0.5f
    val innerCenter = Path().apply {
        moveTo(cx, cy - innerR)
        lineTo(cx + innerDx, cy - innerDy)
        lineTo(cx, cy)
        lineTo(cx - innerDx, cy - innerDy)
        close()
    }
    drawPath(innerCenter, shadow.copy(alpha = 0.90f))
    val outerStroke = Stroke(width = (unit * 0.032f).coerceAtLeast(2f), join = StrokeJoin.Round)
    drawPath(topFace, highlight.copy(alpha = 0.9f), style = outerStroke)
    drawPath(leftFace, highlight.copy(alpha = 0.55f), style = outerStroke)
    drawPath(rightFace, highlight.copy(alpha = 0.72f), style = outerStroke)

    // Signature top-right G gap slit
    drawLine(
        color = shadow.copy(alpha = 0.95f),
        start = Offset(cx + innerDx * 0.65f, cy - innerDy * 0.25f),
        end = Offset(cx + dx * 0.94f, cy - dy * 0.05f),
        strokeWidth = unit * 0.068f,
        cap = StrokeCap.Butt
    )
    // Inner floating cube block
    val coreR = r * 0.28f
    val coreDx = coreR * 0.866f
    val coreDy = coreR * 0.5f
    val coreCube = Path().apply {
        moveTo(cx, cy - coreR + r * 0.04f)
        lineTo(cx + coreDx, cy - coreDy + r * 0.04f)
        lineTo(cx, cy + r * 0.04f)
        lineTo(cx - coreDx, cy - coreDy + r * 0.04f)
        close()
    }
    drawPath(coreCube, highlight)
}

private fun DrawScope.drawPlayStation3DEmblem(
    label: String,
    cx: Float,
    cy: Float,
    unit: Float,
    highlight: Color,
    rimTint: Color,
    textMeasurer: TextMeasurer
) {
    // 3D stacked geometric planes behind sleek angular PS mark
    val w = unit * 0.68f
    val h = unit * 0.42f
    drawRoundRect(
        brush = Brush.linearGradient(
            listOf(rimTint.copy(alpha = 0.26f), Color.Transparent)
        ),
        topLeft = Offset(cx - w * 0.5f, cy - h * 0.5f),
        size = Size(w, h),
        cornerRadius = CornerRadius(unit * 0.08f, unit * 0.08f),
        style = Stroke(width = (unit * 0.025f).coerceAtLeast(1.6f))
    )

    val style = TextStyle(
        fontFamily = InfinityDisplayFont,
        fontSize = (unit * 0.27f / density).sp,
        fontWeight = FontWeight.Black,
        letterSpacing = (-1.0).sp
    )
    val measured = textMeasurer.measure(label, style)
    val tx = cx - measured.size.width / 2f
    val ty = cy - measured.size.height / 2f
    // Extruded 3D shadow layer
    drawText(
        textLayoutResult = measured,
        color = rimTint.copy(alpha = 0.55f),
        topLeft = Offset(tx + unit * 0.022f, ty + unit * 0.024f)
    )
    drawText(
        textLayoutResult = measured,
        brush = Brush.verticalGradient(listOf(Color.White, highlight, rimTint)),
        topLeft = Offset(tx, ty)
    )
}

private fun DrawScope.drawClamshell3dEmblem(
    cx: Float,
    cy: Float,
    unit: Float,
    highlight: Color,
    midFace: Color,
    shadowFace: Color,
    screenGlow: Color
) {
    val lidW = unit * 0.62f
    val lidH = unit * 0.34f
    val baseH = unit * 0.24f

    // Top angled clamshell lid
    val lidLeft = cx - lidW * 0.5f
    val lidTop = cy - unit * 0.31f
    val lidPath = Path().apply {
        moveTo(lidLeft + lidW * 0.06f, lidTop)
        lineTo(lidLeft + lidW * 0.94f, lidTop)
        lineTo(lidLeft + lidW, lidTop + lidH)
        lineTo(lidLeft, lidTop + lidH)
        close()
    }
    drawPath(lidPath, Brush.verticalGradient(listOf(midFace, shadowFace)))
    drawPath(lidPath, highlight.copy(alpha = 0.85f), style = Stroke(width = (unit * 0.024f).coerceAtLeast(1.6f), join = StrokeJoin.Round))

    // Glowing wide top 3DS screen
    val scrMarginX = lidW * 0.14f
    val scrMarginY = lidH * 0.14f
    drawRoundRect(
        brush = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.92f), screenGlow)),
        topLeft = Offset(lidLeft + scrMarginX, lidTop + scrMarginY),
        size = Size(lidW - scrMarginX * 2f, lidH - scrMarginY * 2f),
        cornerRadius = CornerRadius(unit * 0.025f, unit * 0.025f)
    )

    // Center metallic hinge cylinder
    val hingeY = lidTop + lidH
    drawRoundRect(
        color = highlight.copy(alpha = 0.78f),
        topLeft = Offset(lidLeft + unit * 0.01f, hingeY - unit * 0.02f),
        size = Size(lidW - unit * 0.02f, unit * 0.045f),
        cornerRadius = CornerRadius(unit * 0.02f, unit * 0.02f)
    )

    // Bottom angled console deck
    val deckTop = hingeY + unit * 0.02f
    val deckPath = Path().apply {
        moveTo(lidLeft, deckTop)
        lineTo(lidLeft + lidW, deckTop)
        lineTo(lidLeft + lidW * 1.07f, deckTop + baseH)
        lineTo(lidLeft - lidW * 0.07f, deckTop + baseH)
        close()
    }
    drawPath(deckPath, Brush.verticalGradient(listOf(midFace.copy(alpha = 0.9f), shadowFace)))
    drawPath(deckPath, highlight.copy(alpha = 0.75f), style = Stroke(width = (unit * 0.022f).coerceAtLeast(1.5f), join = StrokeJoin.Round))

    // Bottom touchscreen glow + thumbstick / buttons
    val botScrW = lidW * 0.50f
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(screenGlow.copy(alpha = 0.85f), highlight.copy(alpha = 0.55f))),
        topLeft = Offset(cx - botScrW * 0.5f, deckTop + baseH * 0.18f),
        size = Size(botScrW, baseH * 0.64f),
        cornerRadius = CornerRadius(unit * 0.02f, unit * 0.02f)
    )
    drawCircle(
        color = highlight,
        radius = unit * 0.032f,
        center = Offset(lidLeft + lidW * 0.13f, deckTop + baseH * 0.48f)
    )
    drawCircle(
        color = highlight,
        radius = unit * 0.022f,
        center = Offset(lidLeft + lidW * 0.88f, deckTop + baseH * 0.42f)
    )
}

private fun DrawScope.drawHandheldTypeEmblem(
    label: String,
    cx: Float,
    cy: Float,
    unit: Float,
    highlight: Color,
    rimTint: Color,
    textMeasurer: TextMeasurer
) {
    // Sleek sculpted wide handheld silhouette contour framing stylized metallic typography
    val w = unit * 0.78f
    val h = unit * 0.36f
    val r = h * 0.5f
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(rimTint.copy(alpha = 0.25f), Color.Transparent)),
        topLeft = Offset(cx - w * 0.5f, cy - h * 0.5f),
        size = Size(w, h),
        cornerRadius = CornerRadius(r, r)
    )
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(highlight.copy(alpha = 0.88f), rimTint, highlight.copy(alpha = 0.88f))),
        topLeft = Offset(cx - w * 0.5f, cy - h * 0.5f),
        size = Size(w, h),
        cornerRadius = CornerRadius(r, r),
        style = Stroke(width = (unit * 0.026f).coerceAtLeast(1.8f))
    )

    val style = TextStyle(
        fontFamily = InfinityDisplayFont,
        fontSize = (unit * 0.20f / density).sp,
        fontWeight = FontWeight.Black,
        letterSpacing = 1.4.sp
    )
    val measured = textMeasurer.measure(label, style)
    val tx = cx - measured.size.width / 2f
    val ty = cy - measured.size.height / 2f
    drawText(
        textLayoutResult = measured,
        color = Color.Black.copy(alpha = 0.45f),
        topLeft = Offset(tx + 2f, ty + 2f)
    )
    drawText(
        textLayoutResult = measured,
        brush = Brush.verticalGradient(listOf(Color.White, highlight)),
        topLeft = Offset(tx, ty)
    )
}

private fun DrawScope.drawSpiral3dEmblem(
    cx: Float,
    cy: Float,
    unit: Float,
    spiralTint: Color,
    accentGlow: Color
) {
    val maxR = unit * 0.36f
    val steps = 110
    val turns = 2.65f
    val spiralPath = Path()
    for (i in 0..steps) {
        val t = i.toFloat() / steps.toFloat()
        val angle = (t * turns * 2f * PI).toFloat() - 0.6f
        val rad = maxR * (0.08f + 0.92f * t)
        val x = cx + cos(angle) * rad
        val y = cy + sin(angle) * rad * 0.92f
        if (i == 0) spiralPath.moveTo(x, y) else spiralPath.lineTo(x, y)
    }
    drawPath(
        path = spiralPath,
        color = accentGlow.copy(alpha = 0.35f),
        style = Stroke(width = unit * 0.095f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = spiralPath,
        brush = Brush.sweepGradient(
            listOf(spiralTint, Color.White, accentGlow, spiralTint),
            center = Offset(cx, cy)
        ),
        style = Stroke(width = unit * 0.056f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawSwitch3dEmblem(
    cx: Float,
    cy: Float,
    unit: Float,
    highlight: Color,
    rimTint: Color,
    shadow: Color
) {
    val halfW = unit * 0.24f
    val totalH = unit * 0.60f
    val gap = unit * 0.05f
    val corner = unit * 0.14f

    val leftRectTop = Offset(cx - halfW - gap * 0.5f, cy - totalH * 0.5f)
    val rightRectTop = Offset(cx + gap * 0.5f, cy - totalH * 0.5f)
    val leftPath = Path().apply {
        moveTo(leftRectTop.x + corner, leftRectTop.y)
        lineTo(leftRectTop.x + halfW, leftRectTop.y)
        lineTo(leftRectTop.x + halfW, leftRectTop.y + totalH)
        lineTo(leftRectTop.x + corner, leftRectTop.y + totalH)
        quadraticTo(leftRectTop.x, leftRectTop.y + totalH, leftRectTop.x, leftRectTop.y + totalH - corner)
        lineTo(leftRectTop.x, leftRectTop.y + corner)
        quadraticTo(leftRectTop.x, leftRectTop.y, leftRectTop.x + corner, leftRectTop.y)
        close()
    }
    drawPath(leftPath, Brush.verticalGradient(listOf(highlight, rimTint)))
    drawCircle(
        color = shadow,
        radius = unit * 0.055f,
        center = Offset(leftRectTop.x + halfW * 0.5f, cy - totalH * 0.18f)
    )

    val rightPath = Path().apply {
        moveTo(rightRectTop.x, rightRectTop.y)
        lineTo(rightRectTop.x + halfW - corner, rightRectTop.y)
        quadraticTo(rightRectTop.x + halfW, rightRectTop.y, rightRectTop.x + halfW, rightRectTop.y + corner)
        lineTo(rightRectTop.x + halfW, rightRectTop.y + totalH - corner)
        quadraticTo(rightRectTop.x + halfW, rightRectTop.y + totalH, rightRectTop.x + halfW - corner, rightRectTop.y + totalH)
        lineTo(rightRectTop.x, rightRectTop.y + totalH)
        close()
    }
    drawPath(rightPath, Brush.verticalGradient(listOf(highlight.copy(alpha = 0.85f), shadow)))
    drawPath(rightPath, highlight, style = Stroke(width = (unit * 0.025f).coerceAtLeast(1.6f)))
    drawCircle(
        color = highlight,
        radius = unit * 0.055f,
        center = Offset(rightRectTop.x + halfW * 0.5f, cy + totalH * 0.14f)
    )
}

private fun DrawScope.drawN643dCubeEmblem(
    cx: Float,
    cy: Float,
    unit: Float,
    highlight: Color,
    rimTint: Color,
    shadow: Color
) {
    val w = unit * 0.56f
    val h = unit * 0.56f
    val leftX = cx - w * 0.5f
    val rightX = cx + w * 0.5f
    val topY = cy - h * 0.5f
    val botY = cy + h * 0.5f
    val colW = w * 0.24f

    // Left N pillar & right N pillar
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(highlight, rimTint)),
        topLeft = Offset(leftX, topY),
        size = Size(colW, h),
        cornerRadius = CornerRadius(unit * 0.025f, unit * 0.025f)
    )
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(highlight, rimTint)),
        topLeft = Offset(rightX - colW, topY),
        size = Size(colW, h),
        cornerRadius = CornerRadius(unit * 0.025f, unit * 0.025f)
    )
    val diag = Path().apply {
        moveTo(leftX, topY)
        lineTo(leftX + colW, topY)
        lineTo(rightX, botY)
        lineTo(rightX - colW, botY)
        close()
    }
    drawPath(diag, Brush.linearGradient(listOf(Color.White, rimTint, shadow)))
}

private fun DrawScope.drawSnesDiamond3dEmblem(
    cx: Float,
    cy: Float,
    unit: Float,
    highlight: Color,
    rimTint: Color,
    shadow: Color
) {
    val ovalW = unit * 0.72f
    val ovalH = unit * 0.44f
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(rimTint.copy(alpha = 0.26f), shadow.copy(alpha = 0.8f))),
        topLeft = Offset(cx - ovalW * 0.5f, cy - ovalH * 0.5f),
        size = Size(ovalW, ovalH),
        cornerRadius = CornerRadius(ovalH * 0.5f, ovalH * 0.5f),
        style = Stroke(width = (unit * 0.026f).coerceAtLeast(1.8f))
    )
    val d = unit * 0.15f
    val btnR = unit * 0.068f
    drawCircle(Color(0xFF60A5FA), btnR, Offset(cx, cy - d))
    drawCircle(Color(0xFFFACC15), btnR, Offset(cx, cy + d))
    drawCircle(Color(0xFF34D399), btnR, Offset(cx - d, cy))
    drawCircle(Color(0xFFF43F5E), btnR, Offset(cx + d, cy))
    drawCircle(highlight.copy(alpha = 0.4f), btnR * 1.15f, Offset(cx + d, cy), style = Stroke(width = 1.2f))
}

private fun DrawScope.drawNesDpad3dEmblem(
    cx: Float,
    cy: Float,
    unit: Float,
    highlight: Color,
    rimTint: Color,
    shadow: Color
) {
    val w = unit * 0.74f
    val h = unit * 0.40f
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(rimTint.copy(alpha = 0.26f), shadow.copy(alpha = 0.75f))),
        topLeft = Offset(cx - w * 0.5f, cy - h * 0.5f),
        size = Size(w, h),
        cornerRadius = CornerRadius(unit * 0.05f, unit * 0.05f),
        style = Stroke(width = (unit * 0.024f).coerceAtLeast(1.6f))
    )
    val dpadCx = cx - w * 0.25f
    val armLen = unit * 0.18f
    val armThick = unit * 0.062f
    drawRoundRect(
        color = highlight,
        topLeft = Offset(dpadCx - armLen * 0.5f, cy - armThick * 0.5f),
        size = Size(armLen, armThick),
        cornerRadius = CornerRadius(2f, 2f)
    )
    drawRoundRect(
        color = highlight,
        topLeft = Offset(dpadCx - armThick * 0.5f, cy - armLen * 0.5f),
        size = Size(armThick, armLen),
        cornerRadius = CornerRadius(2f, 2f)
    )
    drawCircle(Color(0xFFF43F5E), unit * 0.055f, Offset(cx + w * 0.16f, cy + unit * 0.02f))
    drawCircle(Color(0xFFF43F5E), unit * 0.055f, Offset(cx + w * 0.32f, cy - unit * 0.02f))
}

private fun DrawScope.drawGameBoy3dEmblem(
    cx: Float,
    cy: Float,
    unit: Float,
    highlight: Color,
    rimTint: Color,
    shadow: Color,
    wide: Boolean
) {
    val w = unit * if (wide) 0.72f else 0.44f
    val h = unit * if (wide) 0.40f else 0.64f
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(rimTint.copy(alpha = 0.34f), shadow.copy(alpha = 0.88f))),
        topLeft = Offset(cx - w * 0.5f, cy - h * 0.5f),
        size = Size(w, h),
        cornerRadius = CornerRadius(unit * 0.07f, unit * 0.07f)
    )
    drawRoundRect(
        color = highlight.copy(alpha = 0.85f),
        topLeft = Offset(cx - w * 0.5f, cy - h * 0.5f),
        size = Size(w, h),
        cornerRadius = CornerRadius(unit * 0.07f, unit * 0.07f),
        style = Stroke(width = (unit * 0.024f).coerceAtLeast(1.6f))
    )
    val scrW = w * if (wide) 0.50f else 0.74f
    val scrH = h * if (wide) 0.66f else 0.40f
    val scrTop = if (wide) cy - scrH * 0.5f else cy - h * 0.40f
    drawRoundRect(
        brush = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.9f), rimTint)),
        topLeft = Offset(cx - scrW * 0.5f, scrTop),
        size = Size(scrW, scrH),
        cornerRadius = CornerRadius(unit * 0.02f, unit * 0.02f)
    )
}

private fun DrawScope.drawWiiSlashEmblem(
    cx: Float,
    cy: Float,
    unit: Float,
    highlight: Color,
    rimTint: Color,
    shadow: Color
) {
    val w = unit * 0.54f
    val h = unit * 0.46f
    val base = Path().apply {
        moveTo(cx - w * 0.38f, cy + h * 0.5f)
        lineTo(cx + w * 0.38f, cy + h * 0.5f)
        lineTo(cx + w * 0.5f, cy - h * 0.45f)
        lineTo(cx - w * 0.5f, cy - h * 0.45f)
        close()
    }
    drawPath(base, Brush.verticalGradient(listOf(highlight.copy(alpha = 0.3f), shadow)))
    drawPath(base, highlight, style = Stroke(width = (unit * 0.025f).coerceAtLeast(1.6f), join = StrokeJoin.Round))
    drawLine(
        brush = Brush.horizontalGradient(listOf(highlight, rimTint)),
        start = Offset(cx - w * 0.25f, cy - h * 0.1f),
        end = Offset(cx + w * 0.25f, cy - h * 0.1f),
        strokeWidth = unit * 0.045f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawXboxSphere3dEmblem(
    cx: Float,
    cy: Float,
    unit: Float,
    highlight: Color,
    rimTint: Color,
    shadow: Color
) {
    val r = unit * 0.33f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(highlight.copy(alpha = 0.85f), rimTint.copy(alpha = 0.45f), shadow),
            center = Offset(cx - r * 0.22f, cy - r * 0.25f),
            radius = r * 1.4f
        ),
        radius = r,
        center = Offset(cx, cy)
    )
    val stroke = Stroke(width = unit * 0.06f, cap = StrokeCap.Round)
    val arc1 = Path().apply {
        moveTo(cx - r * 0.55f, cy - r * 0.55f)
        quadraticTo(cx, cy, cx + r * 0.55f, cy + r * 0.55f)
    }
    val arc2 = Path().apply {
        moveTo(cx + r * 0.55f, cy - r * 0.55f)
        quadraticTo(cx, cy, cx - r * 0.55f, cy + r * 0.55f)
    }
    drawPath(arc1, Color.White, style = stroke)
    drawPath(arc2, Color.White, style = stroke)
}

private fun DrawScope.drawSegaSpeedCrestEmblem(
    cx: Float,
    cy: Float,
    unit: Float,
    highlight: Color,
    rimTint: Color
) {
    val stroke = Stroke(width = unit * 0.045f, cap = StrokeCap.Round)
    val ringR = unit * 0.33f
    drawCircle(
        brush = Brush.linearGradient(listOf(highlight, rimTint)),
        radius = ringR,
        center = Offset(cx, cy),
        style = Stroke(width = unit * 0.028f)
    )
    listOf(-0.26f, 0f, 0.26f).forEach { dyFactor ->
        val y = cy + unit * dyFactor * 0.42f
        val lineW = unit * 0.44f
        drawLine(
            brush = Brush.horizontalGradient(listOf(rimTint, highlight, Color.White)),
            start = Offset(cx - lineW * 0.5f, y),
            end = Offset(cx + lineW * 0.5f, y - unit * 0.06f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawArcadeJoystick3dEmblem(
    cx: Float,
    cy: Float,
    unit: Float,
    highlight: Color,
    rimTint: Color,
    shadow: Color
) {
    val baseW = unit * 0.64f
    val baseH = unit * 0.16f
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(rimTint.copy(alpha = 0.6f), shadow)),
        topLeft = Offset(cx - baseW * 0.5f, cy + unit * 0.14f),
        size = Size(baseW, baseH),
        cornerRadius = CornerRadius(unit * 0.04f, unit * 0.04f)
    )
    drawLine(
        color = highlight,
        start = Offset(cx - unit * 0.08f, cy + unit * 0.14f),
        end = Offset(cx - unit * 0.12f, cy - unit * 0.14f),
        strokeWidth = unit * 0.045f,
        cap = StrokeCap.Round
    )
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color.White, highlight, rimTint),
            center = Offset(cx - unit * 0.15f, cy - unit * 0.21f),
            radius = unit * 0.14f
        ),
        radius = unit * 0.11f,
        center = Offset(cx - unit * 0.12f, cy - unit * 0.18f)
    )
    drawCircle(rimTint, unit * 0.06f, Offset(cx + unit * 0.18f, cy + unit * 0.09f))
}

private fun DrawScope.drawAtariWing3dEmblem(
    cx: Float,
    cy: Float,
    unit: Float,
    highlight: Color,
    rimTint: Color
) {
    val strokeW = (unit * 0.055f).coerceAtLeast(2.4f)
    drawLine(
        brush = Brush.verticalGradient(listOf(Color.White, highlight)),
        start = Offset(cx, cy - unit * 0.30f),
        end = Offset(cx, cy + unit * 0.30f),
        strokeWidth = strokeW,
        cap = StrokeCap.Round
    )
    val leftWing = Path().apply {
        moveTo(cx - unit * 0.09f, cy - unit * 0.28f)
        quadraticTo(cx - unit * 0.10f, cy + unit * 0.08f, cx - unit * 0.30f, cy + unit * 0.28f)
    }
    val rightWing = Path().apply {
        moveTo(cx + unit * 0.09f, cy - unit * 0.28f)
        quadraticTo(cx + unit * 0.10f, cy + unit * 0.08f, cx + unit * 0.30f, cy + unit * 0.28f)
    }
    val wingStroke = Stroke(width = strokeW, cap = StrokeCap.Round)
    drawPath(leftWing, Brush.verticalGradient(listOf(highlight, rimTint)), style = wingStroke)
    drawPath(rightWing, Brush.verticalGradient(listOf(highlight, rimTint)), style = wingStroke)
}

private fun DrawScope.drawAndroidSparkEmblem(
    cx: Float,
    cy: Float,
    unit: Float,
    highlight: Color,
    rimTint: Color,
    shadow: Color
) {
    val headR = unit * 0.24f
    drawArc(
        brush = Brush.verticalGradient(listOf(Color.White, highlight, rimTint)),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(cx - headR, cy - unit * 0.02f - headR),
        size = Size(headR * 2f, headR * 2f)
    )
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(highlight, shadow)),
        topLeft = Offset(cx - headR, cy + unit * 0.02f),
        size = Size(headR * 2f, unit * 0.22f),
        cornerRadius = CornerRadius(unit * 0.04f, unit * 0.04f)
    )
    drawCircle(shadow, unit * 0.026f, Offset(cx - headR * 0.42f, cy - headR * 0.42f))
    drawCircle(shadow, unit * 0.026f, Offset(cx + headR * 0.42f, cy - headR * 0.42f))
}

private fun DrawScope.drawHeartCrystal3dEmblem(
    cx: Float,
    cy: Float,
    unit: Float,
    highlight: Color,
    rimTint: Color,
    shadow: Color
) {
    val s = unit * 0.32f
    val heart = Path().apply {
        moveTo(cx, cy + s * 0.92f)
        cubicTo(cx - s * 1.4f, cy + s * 0.1f, cx - s * 1.1f, cy - s * 0.95f, cx, cy - s * 0.35f)
        cubicTo(cx + s * 1.1f, cy - s * 0.95f, cx + s * 1.4f, cy + s * 0.1f, cx, cy + s * 0.92f)
        close()
    }
    drawPath(heart, Brush.verticalGradient(listOf(highlight, rimTint, shadow)))
    drawPath(heart, Color.White.copy(alpha = 0.8f), style = Stroke(width = (unit * 0.024f).coerceAtLeast(1.6f)))
}

private fun DrawScope.drawOrbitalClock3dEmblem(
    cx: Float,
    cy: Float,
    unit: Float,
    highlight: Color,
    rimTint: Color
) {
    val r = unit * 0.30f
    drawCircle(
        brush = Brush.sweepGradient(listOf(highlight, rimTint, highlight), center = Offset(cx, cy)),
        radius = r,
        center = Offset(cx, cy),
        style = Stroke(width = unit * 0.045f)
    )
    drawLine(Color.White, Offset(cx, cy), Offset(cx, cy - r * 0.56f), strokeWidth = unit * 0.042f, cap = StrokeCap.Round)
    drawLine(highlight, Offset(cx, cy), Offset(cx + r * 0.42f, cy + r * 0.22f), strokeWidth = unit * 0.042f, cap = StrokeCap.Round)
}

private fun DrawScope.drawCardStack3dEmblem(
    cx: Float,
    cy: Float,
    unit: Float,
    highlight: Color,
    midFace: Color,
    shadowFace: Color
) {
    val w = unit * 0.46f
    val h = unit * 0.52f
    listOf(-1f, 0f, 1f).forEachIndexed { idx, step ->
        val ox = step * unit * 0.07f
        val oy = -step * unit * 0.04f
        val cardColor = when (idx) {
            0 -> shadowFace
            1 -> midFace
            else -> highlight
        }
        drawRoundRect(
            color = cardColor.copy(alpha = if (idx == 2) 0.92f else 0.72f),
            topLeft = Offset(cx - w * 0.5f + ox, cy - h * 0.5f + oy),
            size = Size(w, h),
            cornerRadius = CornerRadius(unit * 0.05f, unit * 0.05f),
            style = if (idx == 2) Stroke(width = (unit * 0.025f).coerceAtLeast(1.6f)) else Stroke(width = 1.5f)
        )
    }
}

private fun DrawScope.drawMultiDeckEmblem(
    cx: Float,
    cy: Float,
    unit: Float,
    highlight: Color,
    mid: Color,
    shadow: Color
) {
    val r = unit * 0.30f
    val dx = r * 0.866f
    val dy = r * 0.5f
    val hex = Path().apply {
        moveTo(cx, cy - r)
        lineTo(cx + dx, cy - dy)
        lineTo(cx + dx, cy + dy)
        lineTo(cx, cy + r)
        lineTo(cx - dx, cy + dy)
        lineTo(cx - dx, cy - dy)
        close()
    }
    drawPath(hex, Brush.verticalGradient(listOf(mid, shadow)))
    drawPath(hex, highlight, style = Stroke(width = (unit * 0.03f).coerceAtLeast(1.8f), join = StrokeJoin.Round))
    drawCircle(highlight, unit * 0.09f, Offset(cx, cy))
}

private fun DrawScope.drawMonogramBadge3dEmblem(
    badgeText: String,
    cx: Float,
    cy: Float,
    unit: Float,
    highlight: Color,
    rimTint: Color,
    textMeasurer: TextMeasurer
) {
    val r = unit * 0.33f
    drawCircle(
        brush = Brush.radialGradient(listOf(rimTint.copy(alpha = 0.25f), Color.Transparent), center = Offset(cx, cy), radius = r),
        radius = r,
        center = Offset(cx, cy)
    )
    drawCircle(
        brush = Brush.linearGradient(listOf(highlight, rimTint)),
        radius = r,
        center = Offset(cx, cy),
        style = Stroke(width = (unit * 0.026f).coerceAtLeast(1.6f))
    )
    val style = TextStyle(
        fontFamily = InfinityDisplayFont,
        fontSize = (unit * 0.19f / density).sp,
        fontWeight = FontWeight.Black,
        letterSpacing = 0.6.sp
    )
    val measured = textMeasurer.measure(badgeText, style)
    val tx = cx - measured.size.width / 2f
    val ty = cy - measured.size.height / 2f
    drawText(measured, color = Color.Black.copy(alpha = 0.4f), topLeft = Offset(tx + 2f, ty + 2f))
    drawText(measured, brush = Brush.verticalGradient(listOf(Color.White, highlight)), topLeft = Offset(tx, ty))
}

private fun resolveEmblem3dKey(consoleId: String, kind: ConsoleTileKind): String {
    when (kind) {
        ConsoleTileKind.ALL_GAMES_FOLDER -> return "consoles_folder"
        ConsoleTileKind.FAVORITES_FOLDER -> return "favorites"
        ConsoleTileKind.RECENT_FOLDER -> return "recent"
        ConsoleTileKind.COLLECTIONS_FOLDER -> return "collections"
        ConsoleTileKind.CONSOLES_FOLDER -> return "consoles_folder"
        ConsoleTileKind.ANDROID_GAMES -> return "android"
        ConsoleTileKind.CUSTOM_FOLDER -> return "custom_folder"
        ConsoleTileKind.CONSOLE_CATEGORY -> return when (consoleId) {
            ConsoleCategory.HANDHELD.id -> "gba"
            ConsoleCategory.HOME_CONSOLE.id -> "snes"
            ConsoleCategory.HYBRID.id -> "switch"
            ConsoleCategory.ARCADE.id -> "arcade"
            ConsoleCategory.COMPUTERS_PORTS.id -> "custom_folder"
            else -> "consoles_folder"
        }
        ConsoleTileKind.ROM_PLATFORM -> Unit
    }

    val normalized = consoleId.lowercase().trim()
    return when {
        normalized == ANDROID_APPS_PLATFORM_ID || normalized == "android" -> "android"
        normalized == ALL_GAMES_FOLDER_ID || normalized == "all-platforms" || normalized == "all" -> "consoles_folder"
        normalized == FAVORITES_FOLDER_ID || normalized == "favorites" -> "favorites"
        normalized == RECENT_FOLDER_ID || normalized == "recent" -> "recent"
        normalized == COLLECTIONS_FOLDER_ID || normalized == "collections" -> "collections"
        normalized == CONSOLES_FOLDER_ID -> "consoles_folder"
        normalized.contains("ps2") -> "ps2"
        normalized.contains("ps3") -> "ps3"
        normalized.contains("psvita") || normalized.contains("vita") -> "psvita"
        normalized.contains("psp") -> "psp"
        normalized.contains("psx") || normalized.contains("ps1") || normalized.contains("playstation") -> "psx"
        normalized == "gc" || normalized.contains("gamecube") || normalized.contains("ngc") -> "gc"
        normalized.contains("3ds") || normalized.contains("n3ds") -> "n3ds"
        normalized == "nds" || normalized == "ds" || normalized.contains("dsi") -> "nds"
        normalized.contains("dreamcast") || normalized == "dc" -> "dreamcast"
        normalized.contains("switch") || normalized == "nsw" -> "switch"
        normalized.contains("n64") -> "n64"
        normalized.contains("wii") -> "wii"
        normalized.contains("snes") || normalized.contains("sfc") -> "snes"
        normalized == "nes" || normalized == "fc" || normalized.contains("famicom") -> "nes"
        normalized.contains("gba") -> "gba"
        normalized.contains("gbc") || normalized == "gb" -> "gbc"
        normalized.contains("xbox") -> "xbox"
        normalized.contains("genesis") || normalized.contains("megadrive") || normalized.contains("saturn") || normalized.contains("gamegear") -> "megadrive"
        normalized.contains("arcade") || normalized.contains("mame") || normalized.contains("fba") || normalized.contains("neogeo") -> "arcade"
        normalized.contains("atari") -> "atari2600"
        else -> normalized
    }
}
