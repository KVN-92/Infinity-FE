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
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.ui.theme.InfinityColors

private data class SubArtPalette(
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
 * highlight for every Level 2 Settings subcategory card (21 items).
 * Scales responsively from DrawScope bounds across 6.0" primary and 3.92" compact displays.
 */
@Composable
fun SettingsSubcategoryIllustration(
    subcategory: SettingsSubcategory,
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

        val p = SubArtPalette(
            primary = if (isFocused) accentColor else accentColor.copy(alpha = 0.78f),
            silverLight = if (isFocused) InfinityColors.BrushedSilverLight else InfinityColors.BrushedSilverLight.copy(alpha = 0.78f),
            silverMid = if (isFocused) InfinityColors.BrushedSilverMid else InfinityColors.BrushedSilverMid.copy(alpha = 0.72f),
            highlight = Color.White.copy(alpha = if (isFocused) 0.76f else 0.42f),
            shellTop = if (isFocused) Color(0xFF282B34) else Color(0xFF1F222A),
            shellBottom = Color(0xFF101218),
            recess = Color(0xFF07080B),
            rim = if (isFocused) InfinityColors.BrushedSilverLight.copy(alpha = 0.62f) else InfinityColors.BrushedSilverMid.copy(alpha = 0.34f),
            strokePx = (unit * 0.024f).coerceIn(1.2f, 2.2f),
            isFocused = isFocused
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    p.primary.copy(alpha = if (isFocused) 0.16f else 0.06f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = unit * 0.76f
            ),
            radius = unit * 0.76f,
            center = Offset(cx, cy)
        )

        when (subcategory) {
            SettingsSubcategory.STORAGE_AND_FOLDERS -> drawStorageFoldersArt(cx, cy, unit, p)
            SettingsSubcategory.PLATFORM_FOLDERS -> drawPlatformFoldersArt(cx, cy, unit, p)
            SettingsSubcategory.LIBRARY_SCANNING -> drawLibraryScanningArt(cx, cy, unit, p)
            SettingsSubcategory.ARTWORK_AND_SCRAPING -> drawArtworkScrapingArt(cx, cy, unit, p)
            SettingsSubcategory.BACKUP_AND_RESTORE -> drawBackupRestoreArt(cx, cy, unit, p)
            SettingsSubcategory.DISPLAY_MODE -> drawDisplayModeArt(cx, cy, unit, p)
            SettingsSubcategory.IN_GAME_COMPANION -> drawInGameCompanionArt(cx, cy, unit, p)
            SettingsSubcategory.SECONDARY_BOTTOM_DOCK -> drawBottomDockArt(cx, cy, unit, p)
            SettingsSubcategory.DISPLAY_DIAGNOSTICS -> drawDisplayDiagnosticsArt(cx, cy, unit, p)
            SettingsSubcategory.ROMM_ACCOUNT -> drawRommServerArt(cx, cy, unit, p)
            SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT -> drawRetroAchievementsArt(cx, cy, unit, p)
            SettingsSubcategory.ARTWORK_SCRAPERS -> drawScraperKeysArt(cx, cy, unit, p)
            SettingsSubcategory.EMULATOR_AUTO_SETUP -> drawEmulatorAutoSetupArt(cx, cy, unit, p)
            SettingsSubcategory.MANAGE_ALL_EMULATORS -> drawManageEmulatorsArt(cx, cy, unit, p)
            SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS -> drawAndroidGamesArt(cx, cy, unit, p)
            SettingsSubcategory.SYSTEM_PERMISSIONS -> drawPermissionsShieldArt(cx, cy, unit, p)
            SettingsSubcategory.SYSTEM_LAUNCHER -> drawHomeLauncherArt(cx, cy, unit, p)
            SettingsSubcategory.DIAGNOSTICS_LOGS -> drawDiagnosticsLogsArt(cx, cy, unit, p)
            SettingsSubcategory.CONTROLLER_MAPPING -> drawControllerMappingArt(cx, cy, unit, p)
            SettingsSubcategory.ANALOG_SENSITIVITY -> drawAnalogSensitivityArt(cx, cy, unit, p)
            SettingsSubcategory.APPEARANCE_AND_THEME -> drawAppearanceThemeArt(cx, cy, unit, p)
        }
    }
}

private fun DrawScope.drawFolderBody(
    left: Float,
    top: Float,
    w: Float,
    h: Float,
    fillTop: Color,
    fillBottom: Color,
    borderColor: Color,
    strokePx: Float
) {
    val path = Path().apply {
        moveTo(left, top + h * 0.22f)
        lineTo(left + w * 0.08f, top)
        lineTo(left + w * 0.42f, top)
        lineTo(left + w * 0.50f, top + h * 0.18f)
        lineTo(left + w, top + h * 0.18f)
        lineTo(left + w, top + h)
        lineTo(left, top + h)
        close()
    }
    drawPath(
        path = path,
        brush = Brush.verticalGradient(listOf(fillTop, fillBottom), startY = top, endY = top + h)
    )
    drawPath(
        path = path,
        color = borderColor,
        style = Stroke(width = strokePx, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawStorageFoldersArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val fw = u * 0.86f
    val fh = u * 0.62f
    val fx = cx - fw * 0.58f
    val fy = cy - fh * 0.48f
    drawFolderBody(
        left = fx, top = fy, w = fw, h = fh,
        fillTop = p.shellTop,
        fillBottom = p.shellBottom,
        borderColor = p.silverMid.copy(alpha = 0.80f),
        strokePx = p.strokePx * 1.05f
    )
    drawLine(
        color = p.silverLight.copy(alpha = 0.50f),
        start = Offset(fx + fw * 0.12f, fy + fh * 0.38f),
        end = Offset(fx + fw * 0.62f, fy + fh * 0.38f),
        strokeWidth = p.strokePx,
        cap = StrokeCap.Round
    )
    // Overlapping microSD card front-right
    val sdW = u * 0.44f
    val sdH = u * 0.54f
    val sdX = cx + u * 0.14f
    val sdY = cy - u * 0.08f
    val chamfer = sdW * 0.28f
    val sdPath = Path().apply {
        moveTo(sdX + u * 0.03f, sdY)
        lineTo(sdX + sdW - chamfer, sdY)
        lineTo(sdX + sdW, sdY + chamfer)
        lineTo(sdX + sdW, sdY + sdH)
        lineTo(sdX, sdY + sdH)
        lineTo(sdX, sdY + u * 0.03f)
        close()
    }
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.52f),
        topLeft = Offset(sdX - u * 0.02f, sdY + u * 0.03f),
        size = Size(sdW + u * 0.02f, sdH),
        cornerRadius = CornerRadius(u * 0.04f)
    )
    drawPath(
        path = sdPath,
        brush = Brush.verticalGradient(listOf(Color(0xFF23262F), Color(0xFF0C0E13)), sdY, sdY + sdH)
    )
    for (i in 0..3) {
        drawRoundRect(
            color = p.silverLight.copy(alpha = 0.85f),
            topLeft = Offset(sdX + u * 0.055f + i * (sdW * 0.16f), sdY + u * 0.05f),
            size = Size(sdW * 0.095f, sdH * 0.18f),
            cornerRadius = CornerRadius(u * 0.015f)
        )
    }
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(p.primary.copy(alpha = 0.88f), p.silverMid)),
        topLeft = Offset(sdX + u * 0.055f, sdY + sdH * 0.52f),
        size = Size(sdW - u * 0.11f, sdH * 0.34f),
        cornerRadius = CornerRadius(u * 0.025f)
    )
    drawPath(
        path = sdPath,
        brush = Brush.linearGradient(listOf(p.highlight, p.silverLight, p.primary.copy(alpha = 0.72f))),
        style = Stroke(width = p.strokePx * 1.05f, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawPlatformFoldersArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val tones = listOf(Color(0xFF454A58), p.silverMid, p.primary)
    val fw = u * 0.72f
    val fh = u * 0.50f
    tones.forEachIndexed { idx, col ->
        val shiftX = (idx - 1) * u * 0.18f
        val shiftY = (idx - 1) * u * 0.12f
        val left = cx - fw * 0.5f + shiftX
        val top = cy - fh * 0.45f + shiftY
        drawFolderBody(
            left = left, top = top, w = fw, h = fh,
            fillTop = if (idx == 2) lerp(p.shellTop, p.primary, 0.22f) else p.shellTop,
            fillBottom = p.shellBottom,
            borderColor = if (idx == 2) p.primary.copy(alpha = 0.88f) else col.copy(alpha = 0.75f),
            strokePx = p.strokePx
        )
        drawRoundRect(
            color = if (idx == 2) p.primary.copy(alpha = 0.85f) else col.copy(alpha = 0.55f),
            topLeft = Offset(left + fw * 0.14f, top + fh * 0.42f),
            size = Size(fw * 0.34f, fh * 0.24f),
            cornerRadius = CornerRadius(u * 0.025f)
        )
        drawLine(
            color = p.silverLight.copy(alpha = 0.52f),
            start = Offset(left + fw * 0.56f, top + fh * 0.54f),
            end = Offset(left + fw * 0.86f, top + fh * 0.54f),
            strokeWidth = p.strokePx * 0.9f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawLibraryScanningArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val cardW = u * 0.42f
    val cardH = u * 0.52f
    val cardX = cx - u * 0.48f
    val cardY = cy - u * 0.30f
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)),
        topLeft = Offset(cardX, cardY),
        size = Size(cardW, cardH),
        cornerRadius = CornerRadius(u * 0.05f)
    )
    drawRoundRect(
        color = p.silverMid.copy(alpha = 0.65f),
        topLeft = Offset(cardX, cardY),
        size = Size(cardW, cardH),
        cornerRadius = CornerRadius(u * 0.05f),
        style = Stroke(width = p.strokePx)
    )
    for (i in 0..2) {
        val ly = cardY + cardH * (0.28f + i * 0.22f)
        drawLine(
            color = if (i == 1) p.primary.copy(alpha = 0.82f) else p.silverMid.copy(alpha = 0.55f),
            start = Offset(cardX + u * 0.07f, ly),
            end = Offset(cardX + cardW - u * 0.07f, ly),
            strokeWidth = p.strokePx,
            cap = StrokeCap.Round
        )
    }

    val lensCx = cx + u * 0.10f
    val lensCy = cy - u * 0.04f
    val lensR = u * 0.30f
    drawLine(
        brush = Brush.linearGradient(listOf(p.silverLight, p.silverMid)),
        start = Offset(lensCx + lensR * 0.68f, lensCy + lensR * 0.68f),
        end = Offset(lensCx + lensR * 1.38f, lensCy + lensR * 1.38f),
        strokeWidth = p.strokePx * 3.0f,
        cap = StrokeCap.Round
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(p.primary.copy(alpha = 0.26f), p.recess.copy(alpha = 0.90f)),
            center = Offset(lensCx, lensCy),
            radius = lensR
        ),
        radius = lensR,
        center = Offset(lensCx, lensCy)
    )
    drawArc(
        color = p.primary,
        startAngle = -55f,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = Offset(lensCx - lensR * 0.62f, lensCy - lensR * 0.62f),
        size = Size(lensR * 1.24f, lensR * 1.24f),
        style = Stroke(width = p.strokePx * 1.1f, cap = StrokeCap.Round)
    )
    drawCircle(p.highlight, u * 0.045f, Offset(lensCx, lensCy))
    drawCircle(
        brush = Brush.linearGradient(listOf(p.highlight, p.silverLight, p.primary)),
        radius = lensR,
        center = Offset(lensCx, lensCy),
        style = Stroke(width = p.strokePx * 1.35f)
    )
}

private fun DrawScope.drawArtworkScrapingArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val cardW = u * 0.56f
    val cardH = u * 0.72f
    rotate(degrees = -10f, pivot = Offset(cx - u * 0.14f, cy)) {
        val bx = cx - cardW * 0.68f
        val by = cy - cardH * 0.48f
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)),
            topLeft = Offset(bx, by),
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(u * 0.06f)
        )
        drawRoundRect(
            color = p.silverMid.copy(alpha = 0.55f),
            topLeft = Offset(bx, by),
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(u * 0.06f),
            style = Stroke(width = p.strokePx * 0.9f)
        )
    }

    val fx = cx - cardW * 0.36f
    val fy = cy - cardH * 0.44f
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.52f),
        topLeft = Offset(fx - u * 0.02f, fy + u * 0.03f),
        size = Size(cardW, cardH),
        cornerRadius = CornerRadius(u * 0.06f)
    )
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(lerp(p.shellTop, p.primary, 0.34f), p.shellTop, p.shellBottom),
            start = Offset(fx, fy),
            end = Offset(fx + cardW, fy + cardH)
        ),
        topLeft = Offset(fx, fy),
        size = Size(cardW, cardH),
        cornerRadius = CornerRadius(u * 0.06f)
    )
    drawCircle(
        color = p.primary,
        radius = cardW * 0.14f,
        center = Offset(fx + cardW * 0.70f, fy + cardH * 0.28f)
    )
    val mtnPath = Path().apply {
        moveTo(fx + cardW * 0.08f, fy + cardH * 0.84f)
        lineTo(fx + cardW * 0.36f, fy + cardH * 0.46f)
        lineTo(fx + cardW * 0.58f, fy + cardH * 0.68f)
        lineTo(fx + cardW * 0.76f, fy + cardH * 0.50f)
        lineTo(fx + cardW * 0.92f, fy + cardH * 0.84f)
        close()
    }
    drawPath(mtnPath, color = p.recess.copy(alpha = 0.82f))
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.highlight, p.silverLight, p.primary)),
        topLeft = Offset(fx, fy),
        size = Size(cardW, cardH),
        cornerRadius = CornerRadius(u * 0.06f),
        style = Stroke(width = p.strokePx * 1.15f)
    )
    drawMiniSparkle(Offset(cx + u * 0.42f, cy - u * 0.32f), u * 0.11f, p.primary)
    drawMiniSparkle(Offset(cx - u * 0.46f, cy + u * 0.28f), u * 0.075f, p.silverLight)
}

private fun DrawScope.drawBackupRestoreArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val boxW = u * 0.62f
    val boxH = u * 0.52f
    val bx = cx - boxW * 0.5f
    val by = cy - boxH * 0.46f
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)),
        topLeft = Offset(bx, by),
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(u * 0.07f)
    )
    drawLine(
        color = p.silverMid.copy(alpha = 0.75f),
        start = Offset(bx + u * 0.04f, by + boxH * 0.30f),
        end = Offset(bx + boxW - u * 0.04f, by + boxH * 0.30f),
        strokeWidth = p.strokePx
    )
    drawRoundRect(
        color = p.primary,
        topLeft = Offset(cx - u * 0.09f, by + boxH * 0.23f),
        size = Size(u * 0.18f, u * 0.12f),
        cornerRadius = CornerRadius(u * 0.03f)
    )
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.highlight, p.silverLight, p.silverMid)),
        topLeft = Offset(bx, by),
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(u * 0.07f),
        style = Stroke(width = p.strokePx * 1.1f)
    )

    val orbitR = u * 0.44f
    drawArc(
        color = p.primary,
        startAngle = -140f,
        sweepAngle = 115f,
        useCenter = false,
        topLeft = Offset(cx - orbitR, cy - orbitR),
        size = Size(orbitR * 2f, orbitR * 2f),
        style = Stroke(width = p.strokePx * 1.35f, cap = StrokeCap.Round)
    )
    drawArc(
        color = p.silverLight,
        startAngle = 40f,
        sweepAngle = 115f,
        useCenter = false,
        topLeft = Offset(cx - orbitR, cy - orbitR),
        size = Size(orbitR * 2f, orbitR * 2f),
        style = Stroke(width = p.strokePx * 1.35f, cap = StrokeCap.Round)
    )
    drawCircle(p.highlight, u * 0.042f, Offset(cx + orbitR * 0.82f, cy - orbitR * 0.42f))
    drawCircle(p.highlight, u * 0.042f, Offset(cx - orbitR * 0.82f, cy + orbitR * 0.42f))
}

private fun DrawScope.drawDisplayModeArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val topW = u * 0.96f
    val topH = u * 0.40f
    val topX = cx - topW * 0.5f
    val topY = cy - u * 0.44f
    drawRoundRect(
        brush = Brush.linearGradient(listOf(lerp(p.shellTop, p.primary, 0.30f), p.shellBottom)),
        topLeft = Offset(topX, topY),
        size = Size(topW, topH),
        cornerRadius = CornerRadius(u * 0.055f)
    )
    drawRoundRect(
        color = p.primary.copy(alpha = 0.85f),
        topLeft = Offset(topX, topY),
        size = Size(topW, topH),
        cornerRadius = CornerRadius(u * 0.055f),
        style = Stroke(width = p.strokePx * 1.05f)
    )

    val botW = u * 0.62f
    val botH = u * 0.36f
    val botX = cx - botW * 0.5f
    val botY = cy + u * 0.08f
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.shellTop, p.shellBottom)),
        topLeft = Offset(botX, botY),
        size = Size(botW, botH),
        cornerRadius = CornerRadius(u * 0.05f)
    )
    drawRoundRect(
        color = p.silverMid,
        topLeft = Offset(botX, botY),
        size = Size(botW, botH),
        cornerRadius = CornerRadius(u * 0.05f),
        style = Stroke(width = p.strokePx)
    )

    val badgeR = u * 0.11f
    drawCircle(p.recess, badgeR, Offset(cx, cy + u * 0.02f))
    drawCircle(p.silverLight, badgeR, Offset(cx, cy + u * 0.02f), style = Stroke(width = p.strokePx))
    drawLine(
        color = p.silverLight,
        start = Offset(cx - u * 0.032f, cy - u * 0.03f),
        end = Offset(cx - u * 0.032f, cy + u * 0.07f),
        strokeWidth = p.strokePx * 1.1f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = p.primary,
        start = Offset(cx + u * 0.032f, cy - u * 0.03f),
        end = Offset(cx + u * 0.032f, cy + u * 0.07f),
        strokeWidth = p.strokePx * 1.1f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawInGameCompanionArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val topW = u * 0.90f
    val topH = u * 0.42f
    val topX = cx - topW * 0.5f
    val topY = cy - u * 0.45f
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)),
        topLeft = Offset(topX, topY),
        size = Size(topW, topH),
        cornerRadius = CornerRadius(u * 0.055f)
    )
    val playPath = Path().apply {
        moveTo(cx - u * 0.07f, topY + topH * 0.28f)
        lineTo(cx + u * 0.11f, topY + topH * 0.50f)
        lineTo(cx - u * 0.07f, topY + topH * 0.72f)
        close()
    }
    drawPath(playPath, color = p.primary)
    drawRoundRect(
        color = p.silverMid,
        topLeft = Offset(topX, topY),
        size = Size(topW, topH),
        cornerRadius = CornerRadius(u * 0.055f),
        style = Stroke(width = p.strokePx)
    )

    val botW = u * 0.72f
    val botH = u * 0.36f
    val botX = cx - botW * 0.5f
    val botY = cy + u * 0.08f
    drawRoundRect(
        color = p.recess,
        topLeft = Offset(botX, botY),
        size = Size(botW, botH),
        cornerRadius = CornerRadius(u * 0.05f)
    )
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.silverLight, p.primary)),
        topLeft = Offset(botX, botY),
        size = Size(botW, botH),
        cornerRadius = CornerRadius(u * 0.05f),
        style = Stroke(width = p.strokePx * 1.05f)
    )
    for (i in 0..2) {
        val barH = botH * (0.34f + (i % 2) * 0.24f)
        drawRoundRect(
            color = if (i == 1) p.primary else p.silverMid.copy(alpha = 0.65f),
            topLeft = Offset(botX + u * 0.10f + i * u * 0.11f, botY + botH - u * 0.06f - barH),
            size = Size(u * 0.065f, barH),
            cornerRadius = CornerRadius(u * 0.02f)
        )
    }
    val moonC = Offset(botX + botW - u * 0.15f, botY + botH * 0.5f)
    drawCircle(p.silverLight, u * 0.09f, moonC)
    drawCircle(p.recess, u * 0.075f, Offset(moonC.x + u * 0.045f, moonC.y - u * 0.025f))
}

private fun DrawScope.drawBottomDockArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val dockW = u * 1.12f
    val dockH = u * 0.42f
    val dx = cx - dockW * 0.5f
    val dy = cy - dockH * 0.25f

    val chevY = dy - u * 0.16f
    val chevPath = Path().apply {
        moveTo(cx - u * 0.12f, chevY + u * 0.06f)
        lineTo(cx, chevY)
        lineTo(cx + u * 0.12f, chevY + u * 0.06f)
    }
    drawPath(
        chevPath,
        color = p.primary.copy(alpha = 0.85f),
        style = Stroke(width = p.strokePx * 1.3f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    drawRoundRect(
        brush = Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)),
        topLeft = Offset(dx, dy),
        size = Size(dockW, dockH),
        cornerRadius = CornerRadius(dockH * 0.45f)
    )
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.highlight, p.silverMid, p.rim)),
        topLeft = Offset(dx, dy),
        size = Size(dockW, dockH),
        cornerRadius = CornerRadius(dockH * 0.45f),
        style = Stroke(width = p.strokePx * 1.1f)
    )

    val tileColors = listOf(
        p.primary,
        Color(0xFF4C5262),
        Color(0xFF7B8294),
        Color(0xFFB4BAC8)
    )
    val tileSize = dockH * 0.58f
    val step = (dockW - u * 0.18f) / 5f
    val ty = dy + (dockH - tileSize) * 0.5f
    tileColors.forEachIndexed { i, col ->
        val tx = dx + u * 0.10f + i * step
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(lerp(col, Color.White, 0.18f), col)),
            topLeft = Offset(tx, ty),
            size = Size(tileSize, tileSize),
            cornerRadius = CornerRadius(tileSize * 0.28f)
        )
    }
    val gx = dx + u * 0.10f + 4 * step
    val dotS = tileSize * 0.36f
    val dotGap = tileSize * 0.16f
    for (r in 0..1) {
        for (c in 0..1) {
            drawRoundRect(
                color = p.silverLight.copy(alpha = 0.90f),
                topLeft = Offset(gx + u * 0.01f + c * (dotS + dotGap), ty + u * 0.01f + r * (dotS + dotGap)),
                size = Size(dotS, dotS),
                cornerRadius = CornerRadius(dotS * 0.25f)
            )
        }
    }
}

private fun DrawScope.drawDisplayDiagnosticsArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val monW = u * 1.00f
    val monH = u * 0.64f
    val mx = cx - monW * 0.5f
    val my = cy - monH * 0.54f
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)),
        topLeft = Offset(mx, my),
        size = Size(monW, monH),
        cornerRadius = CornerRadius(u * 0.07f)
    )
    drawRoundRect(
        color = p.recess,
        topLeft = Offset(mx + u * 0.06f, my + u * 0.06f),
        size = Size(monW - u * 0.12f, monH - u * 0.12f),
        cornerRadius = CornerRadius(u * 0.04f)
    )
    val waveY = my + monH * 0.52f
    val wavePath = Path().apply {
        moveTo(mx + u * 0.12f, waveY)
        lineTo(mx + monW * 0.30f, waveY)
        lineTo(mx + monW * 0.38f, waveY - monH * 0.24f)
        lineTo(mx + monW * 0.48f, waveY + monH * 0.22f)
        lineTo(mx + monW * 0.58f, waveY - monH * 0.14f)
        lineTo(mx + monW * 0.66f, waveY)
        lineTo(mx + monW - u * 0.12f, waveY)
    }
    drawPath(
        path = wavePath,
        brush = Brush.horizontalGradient(listOf(p.silverMid, p.primary, p.silverLight)),
        style = Stroke(width = p.strokePx * 1.55f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.highlight, p.silverMid, p.rim)),
        topLeft = Offset(mx, my),
        size = Size(monW, monH),
        cornerRadius = CornerRadius(u * 0.07f),
        style = Stroke(width = p.strokePx * 1.05f)
    )
    drawLine(
        color = p.silverMid,
        start = Offset(cx, my + monH),
        end = Offset(cx, my + monH + u * 0.13f),
        strokeWidth = p.strokePx * 2.0f
    )
    drawLine(
        color = p.silverLight,
        start = Offset(cx - u * 0.22f, my + monH + u * 0.13f),
        end = Offset(cx + u * 0.22f, my + monH + u * 0.13f),
        strokeWidth = p.strokePx * 1.8f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawRommServerArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val bladeW = u * 0.88f
    val bladeH = u * 0.21f
    val gap = u * 0.075f
    val startY = cy - (bladeH * 3 + gap * 2) * 0.5f + u * 0.06f
    val left = cx - bladeW * 0.5f

    for (i in 0..1) {
        val r = u * (0.16f + i * 0.11f)
        drawArc(
            color = p.primary.copy(alpha = 0.85f - i * 0.28f),
            startAngle = 225f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(cx - r, startY - u * 0.06f - r * 0.7f),
            size = Size(r * 2f, r * 2f),
            style = Stroke(width = p.strokePx * 1.15f, cap = StrokeCap.Round)
        )
    }

    for (i in 0..2) {
        val by = startY + i * (bladeH + gap)
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)),
            topLeft = Offset(left, by),
            size = Size(bladeW, bladeH),
            cornerRadius = CornerRadius(u * 0.045f)
        )
        drawRoundRect(
            color = if (i == 0) p.primary.copy(alpha = 0.85f) else p.silverMid.copy(alpha = 0.55f),
            topLeft = Offset(left, by),
            size = Size(bladeW, bladeH),
            cornerRadius = CornerRadius(u * 0.045f),
            style = Stroke(width = p.strokePx)
        )
        drawCircle(
            color = if (i == 0) p.primary else p.silverLight,
            radius = u * 0.030f,
            center = Offset(left + u * 0.09f, by + bladeH * 0.5f)
        )
        drawCircle(
            color = p.silverMid,
            radius = u * 0.022f,
            center = Offset(left + u * 0.17f, by + bladeH * 0.5f)
        )
        drawLine(
            color = p.silverMid.copy(alpha = 0.52f),
            start = Offset(left + u * 0.28f, by + bladeH * 0.5f),
            end = Offset(left + bladeW - u * 0.09f, by + bladeH * 0.5f),
            strokeWidth = p.strokePx,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawRetroAchievementsArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val cupW = u * 0.54f
    val cupH = u * 0.40f
    val cupTop = cy - u * 0.36f
    val silverBrush = Brush.verticalGradient(
        colors = listOf(Color.White.copy(alpha = 0.94f), p.silverLight, p.silverMid),
        startY = cupTop,
        endY = cy + u * 0.40f
    )
    drawArc(
        brush = silverBrush,
        startAngle = 90f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(cx - cupW * 0.78f, cupTop + cupH * 0.10f),
        size = Size(cupW * 0.40f, cupH * 0.62f),
        style = Stroke(width = p.strokePx * 1.4f, cap = StrokeCap.Round)
    )
    drawArc(
        brush = silverBrush,
        startAngle = -90f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(cx + cupW * 0.38f, cupTop + cupH * 0.10f),
        size = Size(cupW * 0.40f, cupH * 0.62f),
        style = Stroke(width = p.strokePx * 1.4f, cap = StrokeCap.Round)
    )
    val cupPath = Path().apply {
        moveTo(cx - cupW * 0.5f, cupTop)
        lineTo(cx + cupW * 0.5f, cupTop)
        lineTo(cx + cupW * 0.36f, cupTop + cupH * 0.75f)
        cubicTo(
            cx + cupW * 0.24f, cupTop + cupH,
            cx - cupW * 0.24f, cupTop + cupH,
            cx - cupW * 0.36f, cupTop + cupH * 0.75f
        )
        close()
    }
    drawPath(cupPath, brush = silverBrush)
    drawPath(cupPath, color = Color.White.copy(alpha = 0.55f), style = Stroke(width = p.strokePx * 0.85f))
    drawLine(
        brush = silverBrush,
        start = Offset(cx, cupTop + cupH * 0.94f),
        end = Offset(cx, cupTop + cupH * 1.48f),
        strokeWidth = p.strokePx * 2.5f,
        cap = StrokeCap.Round
    )
    drawRoundRect(
        color = p.primary,
        topLeft = Offset(cx - cupW * 0.40f, cupTop + cupH * 1.44f),
        size = Size(cupW * 0.80f, u * 0.10f),
        cornerRadius = CornerRadius(u * 0.035f)
    )
    drawMiniSparkle(Offset(cx + u * 0.38f, cy - u * 0.30f), u * 0.11f, p.primary)
    drawMiniSparkle(Offset(cx - u * 0.40f, cy + u * 0.16f), u * 0.08f, p.silverLight)
}

private fun DrawScope.drawScraperKeysArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val cardW = u * 0.58f
    val cardH = u * 0.48f
    val bx = cx - u * 0.48f
    val by = cy - u * 0.34f
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.shellTop, p.shellBottom)),
        topLeft = Offset(bx, by),
        size = Size(cardW, cardH),
        cornerRadius = CornerRadius(u * 0.06f)
    )
    drawRoundRect(
        color = p.silverMid.copy(alpha = 0.75f),
        topLeft = Offset(bx, by),
        size = Size(cardW, cardH),
        cornerRadius = CornerRadius(u * 0.06f),
        style = Stroke(width = p.strokePx)
    )
    drawCircle(p.silverLight, u * 0.06f, Offset(bx + cardW * 0.28f, by + cardH * 0.34f))
    drawLine(
        color = p.silverMid.copy(alpha = 0.65f),
        start = Offset(bx + cardW * 0.14f, by + cardH * 0.72f),
        end = Offset(bx + cardW * 0.74f, by + cardH * 0.72f),
        strokeWidth = p.strokePx,
        cap = StrokeCap.Round
    )

    val keyCx = cx + u * 0.02f
    val keyCy = cy + u * 0.12f
    val bowR = u * 0.18f
    drawCircle(p.recess, bowR, Offset(keyCx, keyCy))
    drawCircle(
        brush = Brush.linearGradient(listOf(p.highlight, p.silverLight, p.primary)),
        radius = bowR,
        center = Offset(keyCx, keyCy),
        style = Stroke(width = p.strokePx * 2.1f)
    )
    drawLine(
        brush = Brush.horizontalGradient(listOf(p.silverLight, p.primary)),
        start = Offset(keyCx + bowR, keyCy),
        end = Offset(keyCx + bowR + u * 0.36f, keyCy),
        strokeWidth = p.strokePx * 2.0f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = p.primary,
        start = Offset(keyCx + bowR + u * 0.18f, keyCy),
        end = Offset(keyCx + bowR + u * 0.18f, keyCy + u * 0.12f),
        strokeWidth = p.strokePx * 1.7f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = p.primary,
        start = Offset(keyCx + bowR + u * 0.30f, keyCy),
        end = Offset(keyCx + bowR + u * 0.30f, keyCy + u * 0.15f),
        strokeWidth = p.strokePx * 1.7f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawEmulatorAutoSetupArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    drawMiniChip(cx - u * 0.06f, cy + u * 0.04f, u * 0.56f, p)
    drawMiniSparkle(Offset(cx + u * 0.34f, cy - u * 0.28f), u * 0.13f, p.primary)
    drawMiniSparkle(Offset(cx - u * 0.40f, cy - u * 0.26f), u * 0.08f, p.silverLight)
    drawMiniSparkle(Offset(cx + u * 0.40f, cy + u * 0.24f), u * 0.075f, p.silverMid)
}

private fun DrawScope.drawManageEmulatorsArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    drawMiniChip(cx - u * 0.22f, cy - u * 0.04f, u * 0.48f, p)
    val mx = cx + u * 0.06f
    val my = cy - u * 0.24f
    val mw = u * 0.48f
    val mh = u * 0.54f
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)),
        topLeft = Offset(mx, my),
        size = Size(mw, mh),
        cornerRadius = CornerRadius(u * 0.06f)
    )
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.highlight, p.silverMid, p.rim)),
        topLeft = Offset(mx, my),
        size = Size(mw, mh),
        cornerRadius = CornerRadius(u * 0.06f),
        style = Stroke(width = p.strokePx * 1.05f)
    )
    for (r in 0..2) {
        val ry = my + mh * (0.24f + r * 0.26f)
        drawCircle(
            color = if (r == 0) p.primary else p.silverMid,
            radius = u * 0.032f,
            center = Offset(mx + u * 0.09f, ry)
        )
        drawLine(
            color = p.silverLight.copy(alpha = if (r == 0) 0.85f else 0.45f),
            start = Offset(mx + u * 0.17f, ry),
            end = Offset(mx + mw - u * 0.08f, ry),
            strokeWidth = p.strokePx,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawAndroidGamesArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val headCx = cx - u * 0.24f
    val headR = u * 0.24f
    val headBaseY = cy + u * 0.10f
    drawLine(
        color = p.silverLight,
        start = Offset(headCx - headR * 0.40f, headBaseY - headR * 0.72f),
        end = Offset(headCx - headR * 0.72f, headBaseY - headR * 1.22f),
        strokeWidth = p.strokePx * 1.3f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = p.silverLight,
        start = Offset(headCx + headR * 0.40f, headBaseY - headR * 0.72f),
        end = Offset(headCx + headR * 0.72f, headBaseY - headR * 1.22f),
        strokeWidth = p.strokePx * 1.3f,
        cap = StrokeCap.Round
    )
    val dome = Path().apply {
        arcTo(
            Rect(headCx - headR, headBaseY - headR, headCx + headR, headBaseY + headR),
            180f, 180f, false
        )
        close()
    }
    drawPath(dome, brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.90f), p.silverMid)))
    drawCircle(p.recess, headR * 0.13f, Offset(headCx - headR * 0.36f, headBaseY - headR * 0.36f))
    drawCircle(p.recess, headR * 0.13f, Offset(headCx + headR * 0.36f, headBaseY - headR * 0.36f))

    val tileS = u * 0.20f
    val gap = u * 0.06f
    val gx = cx + u * 0.08f
    val gy = cy - u * 0.23f
    val cols = listOf(
        p.primary,
        Color(0xFF4C5262),
        Color(0xFF7B8294),
        Color(0xFFB4BAC8)
    )
    for (idx in 0..3) {
        val r = idx / 2
        val c = idx % 2
        val col = cols[idx]
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(lerp(col, Color.White, 0.18f), col)),
            topLeft = Offset(gx + c * (tileS + gap), gy + r * (tileS + gap)),
            size = Size(tileS, tileS),
            cornerRadius = CornerRadius(u * 0.05f)
        )
    }
}

private fun DrawScope.drawPermissionsShieldArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val shW = u * 0.72f
    val shH = u * 0.82f
    val topY = cy - shH * 0.50f
    val shield = Path().apply {
        moveTo(cx, topY)
        lineTo(cx + shW * 0.48f, topY + shH * 0.16f)
        lineTo(cx + shW * 0.44f, cy + shH * 0.08f)
        cubicTo(
            cx + shW * 0.36f, cy + shH * 0.34f,
            cx + shW * 0.14f, cy + shH * 0.44f,
            cx, cy + shH * 0.50f
        )
        cubicTo(
            cx - shW * 0.14f, cy + shH * 0.44f,
            cx - shW * 0.36f, cy + shH * 0.34f,
            cx - shW * 0.44f, cy + shH * 0.08f
        )
        lineTo(cx - shW * 0.48f, topY + shH * 0.16f)
        close()
    }
    drawPath(
        shield,
        brush = Brush.verticalGradient(listOf(p.shellTop, p.shellBottom))
    )
    drawPath(
        shield,
        brush = Brush.linearGradient(listOf(p.highlight, p.silverLight, p.silverMid)),
        style = Stroke(width = p.strokePx * 1.25f, join = StrokeJoin.Round)
    )
    val check = Path().apply {
        moveTo(cx - shW * 0.18f, cy + u * 0.01f)
        lineTo(cx - shW * 0.04f, cy + u * 0.14f)
        lineTo(cx + shW * 0.20f, cy - u * 0.14f)
    }
    drawPath(
        check,
        color = p.primary,
        style = Stroke(width = p.strokePx * 2.0f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawHomeLauncherArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val hw = u * 0.84f
    val hh = u * 0.78f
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
    drawPath(house, brush = Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)))
    drawPath(
        house,
        brush = Brush.linearGradient(listOf(p.highlight, p.silverLight, p.silverMid)),
        style = Stroke(width = p.strokePx * 1.2f, join = StrokeJoin.Round)
    )
    val scrW = hw * 0.44f
    val scrH = hh * 0.34f
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(p.primary.copy(alpha = 0.88f), lerp(p.primary, p.recess, 0.38f))),
        topLeft = Offset(cx - scrW * 0.5f, topY + hh * 0.50f),
        size = Size(scrW, scrH),
        cornerRadius = CornerRadius(u * 0.04f)
    )
}

private fun DrawScope.drawDiagnosticsLogsArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val tw = u * 0.96f
    val th = u * 0.72f
    val tx = cx - tw * 0.5f
    val ty = cy - th * 0.5f
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(p.shellTop, p.recess)),
        topLeft = Offset(tx, ty),
        size = Size(tw, th),
        cornerRadius = CornerRadius(u * 0.07f)
    )
    val dotY = ty + u * 0.095f
    drawCircle(p.silverMid, u * 0.024f, Offset(tx + u * 0.10f, dotY))
    drawCircle(p.silverLight, u * 0.024f, Offset(tx + u * 0.18f, dotY))
    drawCircle(p.primary, u * 0.024f, Offset(tx + u * 0.26f, dotY))
    drawLine(
        color = p.rim.copy(alpha = 0.35f),
        start = Offset(tx, ty + u * 0.18f),
        end = Offset(tx + tw, ty + u * 0.18f),
        strokeWidth = p.strokePx * 0.8f
    )
    val lineSpecs = listOf(
        Triple(0.32f, 0.72f, p.primary),
        Triple(0.49f, 0.56f, p.silverLight),
        Triple(0.66f, 0.80f, p.silverMid),
        Triple(0.83f, 0.44f, p.silverLight.copy(alpha = 0.70f))
    )
    lineSpecs.forEach { (yFrac, wFrac, col) ->
        val ly = ty + th * yFrac
        drawLine(
            color = col,
            start = Offset(tx + u * 0.11f, ly),
            end = Offset(tx + u * 0.11f + (tw - u * 0.22f) * wFrac, ly),
            strokeWidth = p.strokePx * 1.35f,
            cap = StrokeCap.Round
        )
    }
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.highlight, p.silverMid, p.rim)),
        topLeft = Offset(tx, ty),
        size = Size(tw, th),
        cornerRadius = CornerRadius(u * 0.07f),
        style = Stroke(width = p.strokePx * 1.1f)
    )
}

private fun DrawScope.drawControllerMappingArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val dpadCx = cx - u * 0.30f
    val arm = u * 0.20f
    val thick = u * 0.10f
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)),
        topLeft = Offset(dpadCx - arm, cy - thick * 0.5f),
        size = Size(arm * 2f, thick),
        cornerRadius = CornerRadius(thick * 0.3f)
    )
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)),
        topLeft = Offset(dpadCx - thick * 0.5f, cy - arm),
        size = Size(thick, arm * 2f),
        cornerRadius = CornerRadius(thick * 0.3f)
    )
    drawRoundRect(
        color = p.silverLight,
        topLeft = Offset(dpadCx - arm, cy - thick * 0.5f),
        size = Size(arm * 2f, thick),
        cornerRadius = CornerRadius(thick * 0.3f),
        style = Stroke(width = p.strokePx * 0.9f)
    )
    drawRoundRect(
        color = p.silverLight,
        topLeft = Offset(dpadCx - thick * 0.5f, cy - arm),
        size = Size(thick, arm * 2f),
        cornerRadius = CornerRadius(thick * 0.3f),
        style = Stroke(width = p.strokePx * 0.9f)
    )

    val abxyCx = cx + u * 0.28f
    val btnR = u * 0.095f
    val spread = u * 0.21f
    val buttons = listOf(
        Offset(abxyCx, cy - spread) to Color(0xFF4C5262),
        Offset(abxyCx, cy + spread) to p.primary,
        Offset(abxyCx - spread, cy) to Color(0xFF7B8294),
        Offset(abxyCx + spread, cy) to Color(0xFF5A6070)
    )
    buttons.forEach { (pos, col) ->
        if (col == p.primary) {
            drawCircle(col.copy(alpha = 0.22f), btnR * 1.32f, pos)
        }
        drawCircle(
            brush = Brush.radialGradient(listOf(lerp(col, Color.White, 0.22f), col), pos, btnR),
            radius = btnR,
            center = pos
        )
        drawCircle(p.silverLight.copy(alpha = 0.65f), btnR, pos, style = Stroke(width = p.strokePx * 0.8f))
    }
}

private fun DrawScope.drawAnalogSensitivityArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val outerR = u * 0.40f
    val midR = u * 0.26f
    val stickR = u * 0.14f

    drawCircle(
        color = p.silverMid.copy(alpha = 0.50f),
        radius = outerR,
        center = Offset(cx, cy),
        style = Stroke(width = p.strokePx)
    )
    drawCircle(
        color = p.silverLight.copy(alpha = 0.65f),
        radius = midR,
        center = Offset(cx, cy),
        style = Stroke(width = p.strokePx * 1.15f)
    )
    drawArc(
        color = p.primary,
        startAngle = -65f,
        sweepAngle = 145f,
        useCenter = false,
        topLeft = Offset(cx - outerR, cy - outerR),
        size = Size(outerR * 2f, outerR * 2f),
        style = Stroke(width = p.strokePx * 2.0f, cap = StrokeCap.Round)
    )
    drawLine(
        color = p.rim.copy(alpha = 0.40f),
        start = Offset(cx - outerR * 1.15f, cy),
        end = Offset(cx + outerR * 1.15f, cy),
        strokeWidth = p.strokePx * 0.8f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = p.rim.copy(alpha = 0.40f),
        start = Offset(cx, cy - outerR * 1.15f),
        end = Offset(cx, cy + outerR * 1.15f),
        strokeWidth = p.strokePx * 0.8f,
        cap = StrokeCap.Round
    )
    val capPos = Offset(cx + u * 0.06f, cy - u * 0.05f)
    drawCircle(
        brush = Brush.radialGradient(listOf(p.shellTop, p.recess), capPos, stickR),
        radius = stickR,
        center = capPos
    )
    drawCircle(
        brush = Brush.linearGradient(listOf(p.highlight, p.primary)),
        radius = stickR,
        center = capPos,
        style = Stroke(width = p.strokePx * 1.25f)
    )
    drawCircle(p.silverLight.copy(alpha = 0.45f), stickR * 0.42f, capPos)
}

private fun DrawScope.drawAppearanceThemeArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    // Fanned graphite/silver OLED swatch deck with the active unified accent in the center
    val pivot = Offset(cx, cy + u * 0.34f)
    val swW = u * 0.25f
    val swH = u * 0.62f
    val swatches = listOf(
        -42f to Color(0xFF1F222A),
        -21f to Color(0xFF3A3F4B),
        0f to p.primary,
        21f to Color(0xFF7B8294),
        42f to Color(0xFFC4CAD6)
    )
    swatches.forEach { (deg, col) ->
        rotate(degrees = deg, pivot = pivot) {
            val tl = Offset(pivot.x - swW * 0.5f, pivot.y - swH)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(lerp(col, Color.White, 0.16f), col, lerp(col, Color(0xFF0A0B0F), 0.38f)),
                    startY = tl.y,
                    endY = tl.y + swH
                ),
                topLeft = tl,
                size = Size(swW, swH),
                cornerRadius = CornerRadius(u * 0.055f)
            )
            drawRoundRect(
                color = p.silverLight.copy(alpha = 0.50f),
                topLeft = tl,
                size = Size(swW, swH),
                cornerRadius = CornerRadius(u * 0.055f),
                style = Stroke(width = p.strokePx * 0.72f)
            )
        }
    }
    drawCircle(p.recess, u * 0.055f, pivot)
    drawCircle(p.silverLight.copy(alpha = 0.85f), u * 0.055f, pivot, style = Stroke(width = p.strokePx * 0.9f))
}

private fun DrawScope.drawMiniChip(cx: Float, cy: Float, chipSize: Float, p: SubArtPalette) {
    val left = cx - chipSize * 0.5f
    val top = cy - chipSize * 0.5f
    val pinLen = chipSize * 0.15f
    val pinStep = (chipSize * 0.64f) / 2f
    val pinStart = chipSize * 0.18f
    val pinCol = p.silverMid
    for (i in 0..2) {
        val off = pinStart + i * pinStep
        drawLine(pinCol, Offset(left + off, top - pinLen), Offset(left + off, top), p.strokePx * 1.2f, StrokeCap.Round)
        drawLine(pinCol, Offset(left + off, top + chipSize), Offset(left + off, top + chipSize + pinLen), p.strokePx * 1.2f, StrokeCap.Round)
        drawLine(pinCol, Offset(left - pinLen, top + off), Offset(left, top + off), p.strokePx * 1.2f, StrokeCap.Round)
        drawLine(pinCol, Offset(left + chipSize, top + off), Offset(left + chipSize + pinLen, top + off), p.strokePx * 1.2f, StrokeCap.Round)
    }
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)),
        topLeft = Offset(left, top),
        size = Size(chipSize, chipSize),
        cornerRadius = CornerRadius(chipSize * 0.12f)
    )
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.highlight, p.silverMid, p.rim)),
        topLeft = Offset(left, top),
        size = Size(chipSize, chipSize),
        cornerRadius = CornerRadius(chipSize * 0.12f),
        style = Stroke(width = p.strokePx * 1.05f)
    )
    val dieS = chipSize * 0.50f
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.primary, lerp(p.primary, p.recess, 0.42f))),
        topLeft = Offset(cx - dieS * 0.5f, cy - dieS * 0.5f),
        size = Size(dieS, dieS),
        cornerRadius = CornerRadius(chipSize * 0.07f)
    )
}

private fun DrawScope.drawMiniSparkle(center: Offset, radius: Float, color: Color) {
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
