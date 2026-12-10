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
    val secondary: Color,
    val highlight: Color,
    val shellTop: Color,
    val shellBottom: Color,
    val recess: Color,
    val rim: Color,
    val strokePx: Float,
    val isFocused: Boolean
)

/**
 * Bespoke multi-layered Canvas pictured illustrations for every Level 2 Settings subcategory card.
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

        val secondary = when (subcategory) {
            SettingsSubcategory.STORAGE_AND_FOLDERS -> InfinityColors.NeonCyan
            SettingsSubcategory.PLATFORM_FOLDERS -> InfinityColors.AuroraViolet
            SettingsSubcategory.LIBRARY_SCANNING -> InfinityColors.AuroraEmerald
            SettingsSubcategory.ARTWORK_AND_SCRAPING -> InfinityColors.AuroraGold
            SettingsSubcategory.BACKUP_AND_RESTORE -> InfinityColors.AuroraEmerald
            SettingsSubcategory.DISPLAY_MODE -> InfinityColors.AuroraViolet
            SettingsSubcategory.IN_GAME_COMPANION -> InfinityColors.NeonCyan
            SettingsSubcategory.SECONDARY_BOTTOM_DOCK -> InfinityColors.NeonMagenta
            SettingsSubcategory.DISPLAY_DIAGNOSTICS -> InfinityColors.NeonCyan
            SettingsSubcategory.ROMM_ACCOUNT -> InfinityColors.NeonCyan
            SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT -> InfinityColors.NeonMagenta
            SettingsSubcategory.ARTWORK_SCRAPERS -> InfinityColors.NeonCyan
            SettingsSubcategory.EMULATOR_AUTO_SETUP -> InfinityColors.AuroraGold
            SettingsSubcategory.MANAGE_ALL_EMULATORS -> InfinityColors.NeonCyan
            SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS -> InfinityColors.NeonCyan
            SettingsSubcategory.SYSTEM_PERMISSIONS -> InfinityColors.AuroraGold
            SettingsSubcategory.SYSTEM_LAUNCHER -> InfinityColors.AuroraViolet
            SettingsSubcategory.DIAGNOSTICS_LOGS -> InfinityColors.AuroraEmerald
            SettingsSubcategory.CONTROLLER_MAPPING -> InfinityColors.NeonCyan
            SettingsSubcategory.ANALOG_SENSITIVITY -> InfinityColors.AuroraGold
            SettingsSubcategory.APPEARANCE_AND_THEME -> InfinityColors.AuroraGold
        }

        val p = SubArtPalette(
            primary = if (isFocused) accentColor else accentColor.copy(alpha = 0.86f),
            secondary = if (isFocused) secondary else secondary.copy(alpha = 0.78f),
            highlight = Color.White.copy(alpha = if (isFocused) 0.88f else 0.54f),
            shellTop = if (isFocused) {
                lerp(Color(0xFF283A60), accentColor, 0.24f)
            } else {
                lerp(Color(0xFF1D2B4B), accentColor, 0.14f)
            },
            shellBottom = Color(0xFF0E162B),
            recess = Color(0xFF090F1E),
            rim = if (isFocused) Color.White.copy(alpha = 0.72f) else Color(0xFFCBD5E1).copy(alpha = 0.36f),
            strokePx = (unit * 0.024f).coerceIn(1.2f, 2.3f),
            isFocused = isFocused
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    p.primary.copy(alpha = if (isFocused) 0.30f else 0.16f),
                    p.secondary.copy(alpha = if (isFocused) 0.14f else 0.07f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = unit * 0.78f
            ),
            radius = unit * 0.78f,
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
        fillTop = lerp(p.shellTop, p.primary, 0.36f),
        fillBottom = p.shellBottom,
        borderColor = p.primary.copy(alpha = 0.88f),
        strokePx = p.strokePx * 1.05f
    )
    drawLine(
        color = p.highlight.copy(alpha = 0.55f),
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
        color = Color.Black.copy(alpha = 0.45f),
        topLeft = Offset(sdX - u * 0.02f, sdY + u * 0.03f),
        size = Size(sdW + u * 0.02f, sdH),
        cornerRadius = CornerRadius(u * 0.04f)
    )
    drawPath(
        path = sdPath,
        brush = Brush.verticalGradient(listOf(Color(0xFF1F3354), Color(0xFF0C1528)), sdY, sdY + sdH)
    )
    for (i in 0..3) {
        drawRoundRect(
            color = InfinityColors.AuroraGold,
            topLeft = Offset(sdX + u * 0.055f + i * (sdW * 0.16f), sdY + u * 0.05f),
            size = Size(sdW * 0.095f, sdH * 0.18f),
            cornerRadius = CornerRadius(u * 0.015f)
        )
    }
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(p.secondary, p.primary)),
        topLeft = Offset(sdX + u * 0.055f, sdY + sdH * 0.52f),
        size = Size(sdW - u * 0.11f, sdH * 0.34f),
        cornerRadius = CornerRadius(u * 0.025f)
    )
    drawPath(
        path = sdPath,
        brush = Brush.linearGradient(listOf(p.highlight, p.secondary, p.primary)),
        style = Stroke(width = p.strokePx * 1.05f, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawPlatformFoldersArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val colors = listOf(InfinityColors.AuroraViolet, InfinityColors.NeonCyan, p.primary)
    val fw = u * 0.72f
    val fh = u * 0.50f
    colors.forEachIndexed { idx, col ->
        val shiftX = (idx - 1) * u * 0.18f
        val shiftY = (idx - 1) * u * 0.12f
        val left = cx - fw * 0.5f + shiftX
        val top = cy - fh * 0.45f + shiftY
        drawFolderBody(
            left = left, top = top, w = fw, h = fh,
            fillTop = lerp(p.shellTop, col, 0.38f),
            fillBottom = p.shellBottom,
            borderColor = col.copy(alpha = 0.9f),
            strokePx = p.strokePx
        )
        // Mini cartridge badge inside each console folder
        drawRoundRect(
            color = col.copy(alpha = 0.85f),
            topLeft = Offset(left + fw * 0.14f, top + fh * 0.42f),
            size = Size(fw * 0.34f, fh * 0.24f),
            cornerRadius = CornerRadius(u * 0.025f)
        )
        drawLine(
            color = Color.White.copy(alpha = 0.6f),
            start = Offset(left + fw * 0.56f, top + fh * 0.54f),
            end = Offset(left + fw * 0.86f, top + fh * 0.54f),
            strokeWidth = p.strokePx * 0.9f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawLibraryScanningArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    // Stacked ROM cards behind radar lens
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
        color = p.secondary.copy(alpha = 0.7f),
        topLeft = Offset(cardX, cardY),
        size = Size(cardW, cardH),
        cornerRadius = CornerRadius(u * 0.05f),
        style = Stroke(width = p.strokePx)
    )
    // Scan lines across card
    for (i in 0..2) {
        val ly = cardY + cardH * (0.28f + i * 0.22f)
        drawLine(
            color = p.primary.copy(alpha = 0.75f),
            start = Offset(cardX + u * 0.07f, ly),
            end = Offset(cardX + cardW - u * 0.07f, ly),
            strokeWidth = p.strokePx,
            cap = StrokeCap.Round
        )
    }

    // Glowing magnifying scanner lens front-right
    val lensCx = cx + u * 0.10f
    val lensCy = cy - u * 0.04f
    val lensR = u * 0.30f
    // Handle
    drawLine(
        brush = Brush.linearGradient(listOf(p.primary, p.secondary)),
        start = Offset(lensCx + lensR * 0.68f, lensCy + lensR * 0.68f),
        end = Offset(lensCx + lensR * 1.38f, lensCy + lensR * 1.38f),
        strokeWidth = p.strokePx * 3.0f,
        cap = StrokeCap.Round
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(p.primary.copy(alpha = 0.35f), p.recess.copy(alpha = 0.85f)),
            center = Offset(lensCx, lensCy),
            radius = lensR
        ),
        radius = lensR,
        center = Offset(lensCx, lensCy)
    )
    // Radar sweep arc inside lens
    drawArc(
        color = p.secondary,
        startAngle = -55f,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = Offset(lensCx - lensR * 0.62f, lensCy - lensR * 0.62f),
        size = Size(lensR * 1.24f, lensR * 1.24f),
        style = Stroke(width = p.strokePx * 1.1f, cap = StrokeCap.Round)
    )
    drawCircle(p.highlight, u * 0.045f, Offset(lensCx, lensCy))
    drawCircle(
        brush = Brush.linearGradient(listOf(p.highlight, p.primary, p.secondary)),
        radius = lensR,
        center = Offset(lensCx, lensCy),
        style = Stroke(width = p.strokePx * 1.4f)
    )
}

private fun DrawScope.drawArtworkScrapingArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    // Back tilted box-art card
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
            color = InfinityColors.NeonCyan.copy(alpha = 0.65f),
            topLeft = Offset(bx, by),
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(u * 0.06f),
            style = Stroke(width = p.strokePx * 0.9f)
        )
    }

    // Front Hero Box-Art Frame
    val fx = cx - cardW * 0.36f
    val fy = cy - cardH * 0.44f
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.45f),
        topLeft = Offset(fx - u * 0.02f, fy + u * 0.03f),
        size = Size(cardW, cardH),
        cornerRadius = CornerRadius(u * 0.06f)
    )
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(p.primary.copy(alpha = 0.9f), InfinityColors.AuroraViolet.copy(alpha = 0.85f), p.shellBottom),
            start = Offset(fx, fy),
            end = Offset(fx + cardW, fy + cardH)
        ),
        topLeft = Offset(fx, fy),
        size = Size(cardW, cardH),
        cornerRadius = CornerRadius(u * 0.06f)
    )
    // Stylized mountain landscape + sun inside cover art
    drawCircle(
        color = InfinityColors.AuroraGold,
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
    drawPath(mtnPath, color = p.recess.copy(alpha = 0.72f))
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.highlight, p.primary, p.secondary)),
        topLeft = Offset(fx, fy),
        size = Size(cardW, cardH),
        cornerRadius = CornerRadius(u * 0.06f),
        style = Stroke(width = p.strokePx * 1.15f)
    )
    // Sparkle stars for auto-scrape magic
    drawMiniSparkle(Offset(cx + u * 0.42f, cy - u * 0.32f), u * 0.11f, InfinityColors.AuroraGold)
    drawMiniSparkle(Offset(cx - u * 0.46f, cy + u * 0.28f), u * 0.075f, InfinityColors.NeonCyan)
}

private fun DrawScope.drawBackupRestoreArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    // Central armored archive vault cube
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
    // Top vault lid seam
    drawLine(
        color = p.primary.copy(alpha = 0.75f),
        start = Offset(bx + u * 0.04f, by + boxH * 0.30f),
        end = Offset(bx + boxW - u * 0.04f, by + boxH * 0.30f),
        strokeWidth = p.strokePx
    )
    // Center clasp pill
    drawRoundRect(
        color = p.secondary,
        topLeft = Offset(cx - u * 0.09f, by + boxH * 0.23f),
        size = Size(u * 0.18f, u * 0.12f),
        cornerRadius = CornerRadius(u * 0.03f)
    )
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.highlight, p.primary, p.secondary)),
        topLeft = Offset(bx, by),
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(u * 0.07f),
        style = Stroke(width = p.strokePx * 1.1f)
    )

    // Bidirectional circular sync arrows orbiting vault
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
        color = p.secondary,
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
    // Top 16:9 glowing display + bottom 31:27 glowing display + swap arrows
    val topW = u * 0.96f
    val topH = u * 0.40f
    val topX = cx - topW * 0.5f
    val topY = cy - u * 0.44f
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.primary.copy(alpha = 0.88f), p.secondary.copy(alpha = 0.72f))),
        topLeft = Offset(topX, topY),
        size = Size(topW, topH),
        cornerRadius = CornerRadius(u * 0.055f)
    )
    drawRoundRect(
        color = p.highlight,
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
        brush = Brush.linearGradient(listOf(p.secondary.copy(alpha = 0.85f), p.primary.copy(alpha = 0.65f))),
        topLeft = Offset(botX, botY),
        size = Size(botW, botH),
        cornerRadius = CornerRadius(u * 0.05f)
    )
    drawRoundRect(
        color = p.rim,
        topLeft = Offset(botX, botY),
        size = Size(botW, botH),
        cornerRadius = CornerRadius(u * 0.05f),
        style = Stroke(width = p.strokePx)
    )

    // Luminous vertical swap pill badge between screens
    val badgeR = u * 0.11f
    drawCircle(p.recess, badgeR, Offset(cx, cy + u * 0.02f))
    drawCircle(p.highlight, badgeR, Offset(cx, cy + u * 0.02f), style = Stroke(width = p.strokePx))
    drawLine(
        color = InfinityColors.AuroraGold,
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
    // Top gameplay screen + bottom dimmed companion OLED telemetry screen
    val topW = u * 0.90f
    val topH = u * 0.42f
    val topX = cx - topW * 0.5f
    val topY = cy - u * 0.45f
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(p.primary.copy(alpha = 0.85f), p.shellBottom)),
        topLeft = Offset(topX, topY),
        size = Size(topW, topH),
        cornerRadius = CornerRadius(u * 0.055f)
    )
    // Play triangle icon in top gameplay screen
    val playPath = Path().apply {
        moveTo(cx - u * 0.07f, topY + topH * 0.28f)
        lineTo(cx + u * 0.11f, topY + topH * 0.50f)
        lineTo(cx - u * 0.07f, topY + topH * 0.72f)
        close()
    }
    drawPath(playPath, color = Color.White.copy(alpha = 0.92f))
    drawRoundRect(
        color = p.primary,
        topLeft = Offset(topX, topY),
        size = Size(topW, topH),
        cornerRadius = CornerRadius(u * 0.055f),
        style = Stroke(width = p.strokePx)
    )

    // Bottom dark OLED companion panel with telemetry bars + moon crescent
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
        brush = Brush.linearGradient(listOf(p.secondary, p.primary)),
        topLeft = Offset(botX, botY),
        size = Size(botW, botH),
        cornerRadius = CornerRadius(u * 0.05f),
        style = Stroke(width = p.strokePx * 1.05f)
    )
    // Telemetry HUD bars inside bottom screen
    for (i in 0..2) {
        val barH = botH * (0.34f + (i % 2) * 0.24f)
        drawRoundRect(
            color = if (i == 1) p.secondary else p.primary.copy(alpha = 0.75f),
            topLeft = Offset(botX + u * 0.10f + i * u * 0.11f, botY + botH - u * 0.06f - barH),
            size = Size(u * 0.065f, barH),
            cornerRadius = CornerRadius(u * 0.02f)
        )
    }
    // OLED crescent moon symbol right side
    val moonC = Offset(botX + botW - u * 0.15f, botY + botH * 0.5f)
    drawCircle(InfinityColors.AuroraGold, u * 0.09f, moonC)
    drawCircle(p.recess, u * 0.075f, Offset(moonC.x + u * 0.045f, moonC.y - u * 0.025f))
}

private fun DrawScope.drawBottomDockArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    // Glass pill dock container with 4 colorful glossy app squircles + 4-dot apps launcher
    val dockW = u * 1.12f
    val dockH = u * 0.42f
    val dx = cx - dockW * 0.5f
    val dy = cy - dockH * 0.25f

    // Subtle auto-hide up-chevron above dock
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
        brush = Brush.linearGradient(listOf(p.highlight, p.primary, p.secondary)),
        topLeft = Offset(dx, dy),
        size = Size(dockW, dockH),
        cornerRadius = CornerRadius(dockH * 0.45f),
        style = Stroke(width = p.strokePx * 1.1f)
    )

    val tileColors = listOf(
        InfinityColors.NeonCyan,
        InfinityColors.AuroraViolet,
        InfinityColors.NeonMagenta,
        InfinityColors.AuroraGold
    )
    val tileSize = dockH * 0.58f
    val step = (dockW - u * 0.18f) / 5f
    val ty = dy + (dockH - tileSize) * 0.5f
    tileColors.forEachIndexed { i, col ->
        val tx = dx + u * 0.10f + i * step
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(lerp(col, Color.White, 0.25f), col)),
            topLeft = Offset(tx, ty),
            size = Size(tileSize, tileSize),
            cornerRadius = CornerRadius(tileSize * 0.28f)
        )
    }
    // 5th slot: 2x2 Apps Grid glyph
    val gx = dx + u * 0.10f + 4 * step
    val dotS = tileSize * 0.36f
    val dotGap = tileSize * 0.16f
    for (r in 0..1) {
        for (c in 0..1) {
            drawRoundRect(
                color = Color.White.copy(alpha = 0.9f),
                topLeft = Offset(gx + u * 0.01f + c * (dotS + dotGap), ty + u * 0.01f + r * (dotS + dotGap)),
                size = Size(dotS, dotS),
                cornerRadius = CornerRadius(dotS * 0.25f)
            )
        }
    }
}

private fun DrawScope.drawDisplayDiagnosticsArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    // Monitor chassis with live green heartbeat / refresh oscilloscope wave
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
    // Live diagnostic pulse waveform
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
        brush = Brush.horizontalGradient(listOf(p.secondary, p.primary, InfinityColors.AuroraGold)),
        style = Stroke(width = p.strokePx * 1.55f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.highlight, p.primary, p.secondary)),
        topLeft = Offset(mx, my),
        size = Size(monW, monH),
        cornerRadius = CornerRadius(u * 0.07f),
        style = Stroke(width = p.strokePx * 1.05f)
    )
    // Monitor stand neck + base
    drawLine(
        color = p.rim,
        start = Offset(cx, my + monH),
        end = Offset(cx, my + monH + u * 0.13f),
        strokeWidth = p.strokePx * 2.0f
    )
    drawLine(
        color = p.primary,
        start = Offset(cx - u * 0.22f, my + monH + u * 0.13f),
        end = Offset(cx + u * 0.22f, my + monH + u * 0.13f),
        strokeWidth = p.strokePx * 1.8f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawRommServerArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    // 3 stacked glowing server blades + uplink arcs
    val bladeW = u * 0.88f
    val bladeH = u * 0.21f
    val gap = u * 0.075f
    val startY = cy - (bladeH * 3 + gap * 2) * 0.5f + u * 0.06f
    val left = cx - bladeW * 0.5f

    // Uplink signal arcs above top blade
    for (i in 0..1) {
        val r = u * (0.16f + i * 0.11f)
        drawArc(
            color = p.secondary.copy(alpha = 0.85f - i * 0.25f),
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
            color = if (i == 0) p.primary else p.secondary.copy(alpha = 0.75f),
            topLeft = Offset(left, by),
            size = Size(bladeW, bladeH),
            cornerRadius = CornerRadius(u * 0.045f),
            style = Stroke(width = p.strokePx)
        )
        drawCircle(
            color = if (i == 0) InfinityColors.AuroraEmerald else p.primary,
            radius = u * 0.030f,
            center = Offset(left + u * 0.09f, by + bladeH * 0.5f)
        )
        drawCircle(
            color = p.secondary,
            radius = u * 0.022f,
            center = Offset(left + u * 0.17f, by + bladeH * 0.5f)
        )
        drawLine(
            color = Color.White.copy(alpha = 0.45f),
            start = Offset(left + u * 0.28f, by + bladeH * 0.5f),
            end = Offset(left + bladeW - u * 0.09f, by + bladeH * 0.5f),
            strokeWidth = p.strokePx,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawRetroAchievementsArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    // Golden trophy chalice inside glowing emblem halo + sparkle stars
    val cupW = u * 0.54f
    val cupH = u * 0.40f
    val cupTop = cy - u * 0.36f
    val goldBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFFFEF08A), InfinityColors.AuroraGold, Color(0xFFD97706)),
        startY = cupTop,
        endY = cy + u * 0.40f
    )
    // Trophy handles
    drawArc(
        brush = goldBrush,
        startAngle = 90f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(cx - cupW * 0.78f, cupTop + cupH * 0.10f),
        size = Size(cupW * 0.40f, cupH * 0.62f),
        style = Stroke(width = p.strokePx * 1.4f, cap = StrokeCap.Round)
    )
    drawArc(
        brush = goldBrush,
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
    drawPath(cupPath, brush = goldBrush)
    drawPath(cupPath, color = Color.White.copy(alpha = 0.65f), style = Stroke(width = p.strokePx * 0.85f))
    // Stem + pedestal
    drawLine(
        brush = goldBrush,
        start = Offset(cx, cupTop + cupH * 0.94f),
        end = Offset(cx, cupTop + cupH * 1.48f),
        strokeWidth = p.strokePx * 2.5f,
        cap = StrokeCap.Round
    )
    drawRoundRect(
        brush = goldBrush,
        topLeft = Offset(cx - cupW * 0.40f, cupTop + cupH * 1.44f),
        size = Size(cupW * 0.80f, u * 0.10f),
        cornerRadius = CornerRadius(u * 0.035f)
    )
    drawMiniSparkle(Offset(cx + u * 0.38f, cy - u * 0.30f), u * 0.11f, Color(0xFFFEF08A))
    drawMiniSparkle(Offset(cx - u * 0.40f, cy + u * 0.16f), u * 0.08f, p.secondary)
}

private fun DrawScope.drawScraperKeysArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    // Framed artwork card back-left + luminous API key emblem front-right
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
        color = p.secondary.copy(alpha = 0.85f),
        topLeft = Offset(bx, by),
        size = Size(cardW, cardH),
        cornerRadius = CornerRadius(u * 0.06f),
        style = Stroke(width = p.strokePx)
    )
    drawCircle(InfinityColors.AuroraGold, u * 0.06f, Offset(bx + cardW * 0.28f, by + cardH * 0.34f))
    drawLine(
        color = p.highlight.copy(alpha = 0.6f),
        start = Offset(bx + cardW * 0.14f, by + cardH * 0.72f),
        end = Offset(bx + cardW * 0.74f, by + cardH * 0.72f),
        strokeWidth = p.strokePx,
        cap = StrokeCap.Round
    )

    // Illuminated Golden/Neon Key front-right
    val keyCx = cx + u * 0.02f
    val keyCy = cy + u * 0.12f
    val bowR = u * 0.18f
    drawCircle(p.recess, bowR, Offset(keyCx, keyCy))
    drawCircle(
        brush = Brush.linearGradient(listOf(p.highlight, InfinityColors.AuroraGold, p.primary)),
        radius = bowR,
        center = Offset(keyCx, keyCy),
        style = Stroke(width = p.strokePx * 2.1f)
    )
    drawLine(
        brush = Brush.horizontalGradient(listOf(InfinityColors.AuroraGold, p.primary)),
        start = Offset(keyCx + bowR, keyCy),
        end = Offset(keyCx + bowR + u * 0.36f, keyCy),
        strokeWidth = p.strokePx * 2.0f,
        cap = StrokeCap.Round
    )
    // Key teeth
    drawLine(
        color = p.primary,
        start = Offset(keyCx + bowR + u * 0.18f, keyCy),
        end = Offset(keyCx + bowR + u * 0.18f, keyCy + u * 0.12f),
        strokeWidth = p.strokePx * 1.7f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = InfinityColors.AuroraGold,
        start = Offset(keyCx + bowR + u * 0.30f, keyCy),
        end = Offset(keyCx + bowR + u * 0.30f, keyCy + u * 0.15f),
        strokeWidth = p.strokePx * 1.7f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawEmulatorAutoSetupArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    // Glowing processor chip with auto-assign magic sparkles
    drawMiniChip(cx - u * 0.06f, cy + u * 0.04f, u * 0.56f, p)
    drawMiniSparkle(Offset(cx + u * 0.34f, cy - u * 0.28f), u * 0.13f, InfinityColors.AuroraGold)
    drawMiniSparkle(Offset(cx - u * 0.40f, cy - u * 0.26f), u * 0.08f, InfinityColors.NeonCyan)
    drawMiniSparkle(Offset(cx + u * 0.40f, cy + u * 0.24f), u * 0.075f, p.primary)
}

private fun DrawScope.drawManageEmulatorsArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    // Twin console processor cores + tuning slider bar
    drawMiniChip(cx - u * 0.22f, cy - u * 0.04f, u * 0.48f, p)
    // Assigned core matrix card front-right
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
        brush = Brush.linearGradient(listOf(p.highlight, p.secondary, p.primary)),
        topLeft = Offset(mx, my),
        size = Size(mw, mh),
        cornerRadius = CornerRadius(u * 0.06f),
        style = Stroke(width = p.strokePx * 1.05f)
    )
    for (r in 0..2) {
        val ry = my + mh * (0.24f + r * 0.26f)
        drawCircle(
            color = if (r == 0) InfinityColors.AuroraEmerald else p.secondary,
            radius = u * 0.032f,
            center = Offset(mx + u * 0.09f, ry)
        )
        drawLine(
            color = Color.White.copy(alpha = if (r == 0) 0.85f else 0.45f),
            start = Offset(mx + u * 0.17f, ry),
            end = Offset(mx + mw - u * 0.08f, ry),
            strokeWidth = p.strokePx,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawAndroidGamesArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    // Emerald Android robot dome left + 2x2 glossy app grid right
    val headCx = cx - u * 0.24f
    val headR = u * 0.24f
    val headBaseY = cy + u * 0.10f
    val green = InfinityColors.AuroraEmerald
    drawLine(
        color = green,
        start = Offset(headCx - headR * 0.40f, headBaseY - headR * 0.72f),
        end = Offset(headCx - headR * 0.72f, headBaseY - headR * 1.22f),
        strokeWidth = p.strokePx * 1.3f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = green,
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
    drawPath(dome, brush = Brush.verticalGradient(listOf(Color(0xFF4ADE80), green)))
    drawCircle(p.recess, headR * 0.13f, Offset(headCx - headR * 0.36f, headBaseY - headR * 0.36f))
    drawCircle(p.recess, headR * 0.13f, Offset(headCx + headR * 0.36f, headBaseY - headR * 0.36f))

    // 2x2 colorful app tiles on right
    val tileS = u * 0.20f
    val gap = u * 0.06f
    val gx = cx + u * 0.08f
    val gy = cy - u * 0.23f
    val cols = listOf(
        InfinityColors.NeonCyan,
        InfinityColors.AuroraViolet,
        InfinityColors.AuroraGold,
        InfinityColors.NeonMagenta
    )
    for (idx in 0..3) {
        val r = idx / 2
        val c = idx % 2
        val col = cols[idx]
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(lerp(col, Color.White, 0.22f), col)),
            topLeft = Offset(gx + c * (tileS + gap), gy + r * (tileS + gap)),
            size = Size(tileS, tileS),
            cornerRadius = CornerRadius(u * 0.05f)
        )
    }
}

private fun DrawScope.drawPermissionsShieldArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    // Holographic security shield with luminous checkmark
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
        brush = Brush.verticalGradient(listOf(lerp(p.shellTop, p.primary, 0.28f), p.shellBottom))
    )
    drawPath(
        shield,
        brush = Brush.linearGradient(listOf(p.highlight, p.primary, p.secondary)),
        style = Stroke(width = p.strokePx * 1.3f, join = StrokeJoin.Round)
    )
    // Glowing checkmark inside shield
    val check = Path().apply {
        moveTo(cx - shW * 0.18f, cy + u * 0.01f)
        lineTo(cx - shW * 0.04f, cy + u * 0.14f)
        lineTo(cx + shW * 0.20f, cy - u * 0.14f)
    }
    drawPath(
        check,
        color = InfinityColors.AuroraEmerald,
        style = Stroke(width = p.strokePx * 2.0f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawHomeLauncherArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    // Sleek neon Home house frame enclosing mini console launcher dock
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
        brush = Brush.linearGradient(listOf(p.highlight, p.primary, p.secondary)),
        style = Stroke(width = p.strokePx * 1.25f, join = StrokeJoin.Round)
    )
    // Glowing inner launcher screen portal
    val scrW = hw * 0.44f
    val scrH = hh * 0.34f
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(p.primary.copy(alpha = 0.85f), p.secondary.copy(alpha = 0.85f))),
        topLeft = Offset(cx - scrW * 0.5f, topY + hh * 0.50f),
        size = Size(scrW, scrH),
        cornerRadius = CornerRadius(u * 0.04f)
    )
}

private fun DrawScope.drawDiagnosticsLogsArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    // Dark terminal window with color-coded log lines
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
    // Header traffic-light dots
    val dotY = ty + u * 0.095f
    drawCircle(InfinityColors.AuroraCoral, u * 0.025f, Offset(tx + u * 0.10f, dotY))
    drawCircle(InfinityColors.AuroraGold, u * 0.025f, Offset(tx + u * 0.18f, dotY))
    drawCircle(InfinityColors.AuroraEmerald, u * 0.025f, Offset(tx + u * 0.26f, dotY))
    drawLine(
        color = p.rim.copy(alpha = 0.35f),
        start = Offset(tx, ty + u * 0.18f),
        end = Offset(tx + tw, ty + u * 0.18f),
        strokeWidth = p.strokePx * 0.8f
    )
    // Log event rows
    val lineSpecs = listOf(
        Triple(0.32f, 0.72f, InfinityColors.NeonCyan),
        Triple(0.49f, 0.56f, InfinityColors.AuroraEmerald),
        Triple(0.66f, 0.80f, InfinityColors.AuroraGold),
        Triple(0.83f, 0.44f, p.primary)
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
        brush = Brush.linearGradient(listOf(p.highlight, p.primary, p.secondary)),
        topLeft = Offset(tx, ty),
        size = Size(tw, th),
        cornerRadius = CornerRadius(u * 0.07f),
        style = Stroke(width = p.strokePx * 1.1f)
    )
}

private fun DrawScope.drawControllerMappingArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    // Glowing D-pad left + vibrant ABXY diamond cluster right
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
        color = p.highlight,
        topLeft = Offset(dpadCx - arm, cy - thick * 0.5f),
        size = Size(arm * 2f, thick),
        cornerRadius = CornerRadius(thick * 0.3f),
        style = Stroke(width = p.strokePx * 0.9f)
    )
    drawRoundRect(
        color = p.highlight,
        topLeft = Offset(dpadCx - thick * 0.5f, cy - arm),
        size = Size(thick, arm * 2f),
        cornerRadius = CornerRadius(thick * 0.3f),
        style = Stroke(width = p.strokePx * 0.9f)
    )

    // Illuminated ABXY face buttons on right
    val abxyCx = cx + u * 0.28f
    val btnR = u * 0.095f
    val spread = u * 0.21f
    val buttons = listOf(
        Offset(abxyCx, cy - spread) to InfinityColors.AuroraGold,
        Offset(abxyCx, cy + spread) to InfinityColors.AuroraLime,
        Offset(abxyCx - spread, cy) to InfinityColors.NeonCyan,
        Offset(abxyCx + spread, cy) to InfinityColors.AuroraCoral
    )
    buttons.forEach { (pos, col) ->
        drawCircle(col.copy(alpha = 0.28f), btnR * 1.35f, pos)
        drawCircle(
            brush = Brush.radialGradient(listOf(lerp(col, Color.White, 0.3f), col), pos, btnR),
            radius = btnR,
            center = pos
        )
        drawCircle(Color.White.copy(alpha = 0.72f), btnR, pos, style = Stroke(width = p.strokePx * 0.8f))
    }
}

private fun DrawScope.drawAnalogSensitivityArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    // Precision concentric deadzone rings + crosshair axes + 3D thumbstick dome
    val outerR = u * 0.40f
    val midR = u * 0.26f
    val stickR = u * 0.14f

    drawCircle(
        color = p.primary.copy(alpha = 0.45f),
        radius = outerR,
        center = Offset(cx, cy),
        style = Stroke(width = p.strokePx)
    )
    drawCircle(
        color = p.secondary.copy(alpha = 0.75f),
        radius = midR,
        center = Offset(cx, cy),
        style = Stroke(width = p.strokePx * 1.2f)
    )
    // Calibrated sweep arc
    drawArc(
        color = p.primary,
        startAngle = -65f,
        sweepAngle = 145f,
        useCenter = false,
        topLeft = Offset(cx - outerR, cy - outerR),
        size = Size(outerR * 2f, outerR * 2f),
        style = Stroke(width = p.strokePx * 2.0f, cap = StrokeCap.Round)
    )
    // Axis crosshairs
    drawLine(
        color = p.rim.copy(alpha = 0.45f),
        start = Offset(cx - outerR * 1.15f, cy),
        end = Offset(cx + outerR * 1.15f, cy),
        strokeWidth = p.strokePx * 0.8f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = p.rim.copy(alpha = 0.45f),
        start = Offset(cx, cy - outerR * 1.15f),
        end = Offset(cx, cy + outerR * 1.15f),
        strokeWidth = p.strokePx * 0.8f,
        cap = StrokeCap.Round
    )
    // 3D thumbstick cap slightly deflected up-right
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
    drawCircle(p.highlight.copy(alpha = 0.45f), stickR * 0.42f, capPos)
}

private fun DrawScope.drawAppearanceThemeArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    // Fanned neon OLED theme swatches deck
    val pivot = Offset(cx, cy + u * 0.34f)
    val swW = u * 0.25f
    val swH = u * 0.62f
    val swatches = listOf(
        -42f to InfinityColors.NeonCyan,
        -21f to InfinityColors.AuroraViolet,
        0f to InfinityColors.NeonMagenta,
        21f to InfinityColors.AuroraLime,
        42f to InfinityColors.AuroraGold
    )
    swatches.forEach { (deg, col) ->
        rotate(degrees = deg, pivot = pivot) {
            val tl = Offset(pivot.x - swW * 0.5f, pivot.y - swH)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(lerp(col, Color.White, 0.22f), col, lerp(col, Color(0xFF0F172A), 0.38f)),
                    startY = tl.y,
                    endY = tl.y + swH
                ),
                topLeft = tl,
                size = Size(swW, swH),
                cornerRadius = CornerRadius(u * 0.055f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.62f),
                topLeft = tl,
                size = Size(swW, swH),
                cornerRadius = CornerRadius(u * 0.055f),
                style = Stroke(width = p.strokePx * 0.72f)
            )
        }
    }
    drawCircle(p.recess, u * 0.055f, pivot)
    drawCircle(Color.White.copy(alpha = 0.85f), u * 0.055f, pivot, style = Stroke(width = p.strokePx * 0.9f))
}

private fun DrawScope.drawMiniChip(cx: Float, cy: Float, chipSize: Float, p: SubArtPalette) {
    val left = cx - chipSize * 0.5f
    val top = cy - chipSize * 0.5f
    val pinLen = chipSize * 0.15f
    val pinStep = (chipSize * 0.64f) / 2f
    val pinStart = chipSize * 0.18f
    val pinCol = lerp(InfinityColors.NeonCyan, p.primary, 0.45f)
    for (i in 0..2) {
        val off = pinStart + i * pinStep
        drawLine(pinCol, Offset(left + off, top - pinLen), Offset(left + off, top), p.strokePx * 1.2f, StrokeCap.Round)
        drawLine(pinCol, Offset(left + off, top + chipSize), Offset(left + off, top + chipSize + pinLen), p.strokePx * 1.2f, StrokeCap.Round)
        drawLine(pinCol, Offset(left - pinLen, top + off), Offset(left, top + off), p.strokePx * 1.2f, StrokeCap.Round)
        drawLine(pinCol, Offset(left + chipSize, top + off), Offset(left + chipSize + pinLen, top + off), p.strokePx * 1.2f, StrokeCap.Round)
    }
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF27345A), Color(0xFF0E1528))),
        topLeft = Offset(left, top),
        size = Size(chipSize, chipSize),
        cornerRadius = CornerRadius(chipSize * 0.12f)
    )
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.highlight, p.primary, InfinityColors.NeonCyan)),
        topLeft = Offset(left, top),
        size = Size(chipSize, chipSize),
        cornerRadius = CornerRadius(chipSize * 0.12f),
        style = Stroke(width = p.strokePx * 1.05f)
    )
    val dieS = chipSize * 0.50f
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.primary, InfinityColors.NeonCyan)),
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
