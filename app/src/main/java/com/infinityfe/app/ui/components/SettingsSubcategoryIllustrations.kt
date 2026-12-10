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
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.ui.theme.InfinityColors
import kotlin.math.cos
import kotlin.math.sin

internal data class SubArtPalette(
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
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

internal fun subcategoryColorTriad(subcategory: SettingsSubcategory): Triple<Color, Color, Color> =
    categoryColorTriad(SettingsCategory.parentOf(subcategory))

/**
 * Multi-tone calibrated Canvas illustrations for every
 * Level 2 Settings subcategory card (108 items across 18 categories).
 * Scales responsively across 6.0" primary and 3.92" compact displays.
 */
@Composable
fun SettingsSubcategoryIllustration(
    subcategory: SettingsSubcategory,
    accentColor: Color,
    isFocused: Boolean,
    modifier: Modifier = Modifier,
    secondaryColor: Color = Color.Unspecified
) {
    val (defaultPrimary, defaultSecondary, defaultTertiary) = subcategoryColorTriad(subcategory)
    val resolvedPrimary = if (accentColor != Color.Unspecified) accentColor else defaultPrimary
    val resolvedSecondary = if (secondaryColor != Color.Unspecified) secondaryColor else defaultSecondary

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val unit = minOf(w * 0.72f, h).coerceAtLeast(1f)
        if (unit <= 1f) return@Canvas

        val cx = w * 0.5f
        val cy = h * 0.5f
        val alphaBoost = if (isFocused) 1f else 0.85f

        val p = SubArtPalette(
            primary = resolvedPrimary.copy(alpha = alphaBoost),
            secondary = resolvedSecondary.copy(alpha = alphaBoost),
            tertiary = defaultTertiary.copy(alpha = if (isFocused) 0.94f else 0.76f),
            silverLight = if (isFocused) InfinityColors.BrushedSilverLight else InfinityColors.BrushedSilverLight.copy(alpha = 0.80f),
            silverMid = if (isFocused) InfinityColors.BrushedSilverMid else InfinityColors.BrushedSilverMid.copy(alpha = 0.74f),
            highlight = Color.White.copy(alpha = if (isFocused) 0.84f else 0.48f),
            shellTop = lerp(Color(0xFF20253A), resolvedPrimary, if (isFocused) 0.16f else 0.09f),
            shellBottom = Color(0xFF0A0D18),
            recess = Color(0xFF060711),
            rim = lerp(InfinityColors.BrushedSilverMid, resolvedPrimary, if (isFocused) 0.42f else 0.24f)
                .copy(alpha = if (isFocused) 0.76f else 0.46f),
            strokePx = (unit * 0.024f).coerceIn(1.2f, 2.2f),
            isFocused = isFocused
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    p.primary.copy(alpha = if (isFocused) 0.22f else 0.10f),
                    p.secondary.copy(alpha = if (isFocused) 0.10f else 0.04f),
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
            SettingsSubcategory.MEDIA_STORAGE -> drawMediaStorageArt(cx, cy, unit, p)
            SettingsSubcategory.PLATFORM_FOLDERS -> drawPlatformFoldersArt(cx, cy, unit, p)
            SettingsSubcategory.LIBRARY_SCANNING -> drawLibraryScanningArt(cx, cy, unit, p)
            SettingsSubcategory.LIBRARY_VISIBILITY -> drawLibraryVisibilityArt(cx, cy, unit, p)
            SettingsSubcategory.BACKUP_AND_RESTORE -> drawBackupRestoreArt(cx, cy, unit, p)
            SettingsSubcategory.DISPLAY_MODE -> drawDisplayModeArt(cx, cy, unit, p)
            SettingsSubcategory.SCREEN_SWAP -> drawScreenSwapArt(cx, cy, unit, p)
            SettingsSubcategory.IN_GAME_COMPANION -> drawInGameCompanionArt(cx, cy, unit, p)
            SettingsSubcategory.OLED_PROTECTION -> drawOledProtectionArt(cx, cy, unit, p)
            SettingsSubcategory.SECONDARY_BOTTOM_DOCK -> drawBottomDockArt(cx, cy, unit, p)
            SettingsSubcategory.DISPLAY_DIAGNOSTICS -> drawDisplayDiagnosticsArt(cx, cy, unit, p)
            SettingsSubcategory.ROMM_ACCOUNT -> drawRommServerArt(cx, cy, unit, p)
            SettingsSubcategory.ROMM_SYNC_OPTIONS -> drawRommSyncOptionsArt(cx, cy, unit, p)
            SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT -> drawRetroAchievementsArt(cx, cy, unit, p)
            SettingsSubcategory.ARTWORK_SCRAPERS -> drawScraperKeysArt(cx, cy, unit, p)
            SettingsSubcategory.STEAMGRIDDB_SCRAPER -> drawSteamGridDbArt(cx, cy, unit, p)
            SettingsSubcategory.ARTWORK_AND_SCRAPING -> drawArtworkScrapingArt(cx, cy, unit, p)
            SettingsSubcategory.EMULATOR_AUTO_SETUP -> drawEmulatorAutoSetupArt(cx, cy, unit, p)
            SettingsSubcategory.MANAGE_ALL_EMULATORS -> drawManageEmulatorsArt(cx, cy, unit, p)
            SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS -> drawAndroidGamesArt(cx, cy, unit, p)
            SettingsSubcategory.CUSTOM_APP_FOLDERS -> drawCustomAppFoldersArt(cx, cy, unit, p)
            SettingsSubcategory.SYSTEM_PERMISSIONS -> drawPermissionsShieldArt(cx, cy, unit, p)
            SettingsSubcategory.SYSTEM_LAUNCHER -> drawHomeLauncherArt(cx, cy, unit, p)
            SettingsSubcategory.CONTROLLER_MAPPING -> drawControllerMappingArt(cx, cy, unit, p)
            SettingsSubcategory.INPUT_AND_HAPTICS -> drawInputAndHapticsArt(cx, cy, unit, p)
            SettingsSubcategory.ANALOG_SENSITIVITY -> drawAnalogSensitivityArt(cx, cy, unit, p)
            SettingsSubcategory.APPEARANCE_AND_THEME -> drawAppearanceThemeArt(cx, cy, unit, p)
            SettingsSubcategory.DYNAMIC_BACKDROP_GLOW -> drawDynamicBackdropGlowArt(cx, cy, unit, p)
            SettingsSubcategory.SETUP_WIZARD_RESET -> drawSetupWizardResetArt(cx, cy, unit, p)
            SettingsSubcategory.ABOUT_APP_VERSION -> drawAboutAppVersionArt(cx, cy, unit, p)
            SettingsSubcategory.ABOUT_LIBRARY_STATS -> drawAboutLibraryStatsArt(cx, cy, unit, p)
            SettingsSubcategory.ABOUT_DEVICE_TELEMETRY -> drawAboutDeviceTelemetryArt(cx, cy, unit, p)
            SettingsSubcategory.ABOUT_CRASH_LOGS -> drawAboutCrashLogsArt(cx, cy, unit, p)
            SettingsSubcategory.DIAGNOSTICS_LOGS -> drawDiagnosticsLogsArt(cx, cy, unit, p)
            SettingsSubcategory.ABOUT_STORAGE_HEALTH -> drawAboutStorageHealthArt(cx, cy, unit, p)
            else -> drawExpandedSubcategoryArt(subcategory, cx, cy, unit, p)
        }
    }
}

internal fun DrawScope.drawFolderBody(
    left: Float,
    top: Float,
    w: Float,
    h: Float,
    fillTop: Color,
    fillBottom: Color,
    borderBrush: Brush,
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
        brush = borderBrush,
        style = Stroke(width = strokePx, join = StrokeJoin.Round)
    )
}

// ---------------------------------------------------------------------------
// 1. LIBRARY & STORAGE
// ---------------------------------------------------------------------------

internal fun DrawScope.drawStorageFoldersArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val fw = u * 0.86f
    val fh = u * 0.62f
    val fx = cx - fw * 0.58f
    val fy = cy - fh * 0.48f
    drawFolderBody(
        left = fx, top = fy, w = fw, h = fh,
        fillTop = p.shellTop,
        fillBottom = p.shellBottom,
        borderBrush = Brush.linearGradient(listOf(p.primary, p.secondary)),
        strokePx = p.strokePx * 1.05f
    )
    drawLine(
        brush = Brush.horizontalGradient(listOf(p.secondary, p.tertiary)),
        start = Offset(fx + fw * 0.12f, fy + fh * 0.38f),
        end = Offset(fx + fw * 0.62f, fy + fh * 0.38f),
        strokeWidth = p.strokePx * 1.15f,
        cap = StrokeCap.Round
    )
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
    drawRoundRect(Color.Black.copy(alpha = 0.52f), Offset(sdX - u * 0.02f, sdY + u * 0.03f), Size(sdW + u * 0.02f, sdH), CornerRadius(u * 0.04f))
    drawPath(sdPath, Brush.verticalGradient(listOf(lerp(p.shellTop, p.tertiary, 0.22f), Color(0xFF0A0D18)), sdY, sdY + sdH))
    for (i in 0..3) {
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(InfinityColors.RaAccent, InfinityColors.RaSecondary)),
            topLeft = Offset(sdX + u * 0.055f + i * (sdW * 0.16f), sdY + u * 0.05f),
            size = Size(sdW * 0.095f, sdH * 0.18f),
            cornerRadius = CornerRadius(u * 0.015f)
        )
    }
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(p.primary, p.secondary, p.tertiary)),
        topLeft = Offset(sdX + u * 0.055f, sdY + sdH * 0.52f),
        size = Size(sdW - u * 0.11f, sdH * 0.34f),
        cornerRadius = CornerRadius(u * 0.025f)
    )
    drawPath(
        path = sdPath,
        brush = Brush.linearGradient(listOf(p.highlight, p.tertiary, p.secondary)),
        style = Stroke(width = p.strokePx * 1.05f, join = StrokeJoin.Round)
    )
}

internal fun DrawScope.drawMediaStorageArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val fw = u * 0.84f
    val fh = u * 0.56f
    val fx = cx - fw * 0.58f
    val fy = cy - fh * 0.52f
    drawFolderBody(
        left = fx, top = fy, w = fw, h = fh,
        fillTop = p.shellTop,
        fillBottom = p.shellBottom,
        borderBrush = Brush.linearGradient(listOf(p.primary, p.tertiary)),
        strokePx = p.strokePx
    )

    // Front-right neon Artwork Gallery Card
    val cardW = u * 0.62f
    val cardH = u * 0.54f
    val ax = cx - u * 0.06f
    val ay = cy - u * 0.10f
    drawRoundRect(Color.Black.copy(alpha = 0.50f), Offset(ax - u * 0.02f, ay + u * 0.03f), Size(cardW, cardH), CornerRadius(u * 0.06f))
    drawRoundRect(
        brush = Brush.linearGradient(listOf(lerp(p.shellTop, p.secondary, 0.36f), p.shellBottom), Offset(ax, ay), Offset(ax + cardW, ay + cardH)),
        topLeft = Offset(ax, ay),
        size = Size(cardW, cardH),
        cornerRadius = CornerRadius(u * 0.06f)
    )
    drawCircle(
        brush = Brush.radialGradient(listOf(InfinityColors.RaAccent, InfinityColors.RommAccent)),
        radius = cardW * 0.13f,
        center = Offset(ax + cardW * 0.72f, ay + cardH * 0.30f)
    )
    val mtn = Path().apply {
        moveTo(ax + cardW * 0.10f, ay + cardH * 0.84f)
        lineTo(ax + cardW * 0.38f, ay + cardH * 0.44f)
        lineTo(ax + cardW * 0.58f, ay + cardH * 0.66f)
        lineTo(ax + cardW * 0.76f, ay + cardH * 0.52f)
        lineTo(ax + cardW * 0.90f, ay + cardH * 0.84f)
        close()
    }
    drawPath(mtn, brush = Brush.horizontalGradient(listOf(p.primary, p.tertiary)))
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.highlight, p.secondary, p.tertiary)),
        topLeft = Offset(ax, ay),
        size = Size(cardW, cardH),
        cornerRadius = CornerRadius(u * 0.06f),
        style = Stroke(width = p.strokePx * 1.15f)
    )
}

internal fun DrawScope.drawPlatformFoldersArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val tones = listOf(p.tertiary, p.secondary, p.primary)
    val fw = u * 0.72f
    val fh = u * 0.50f
    tones.forEachIndexed { idx, col ->
        val shiftX = (idx - 1) * u * 0.18f
        val shiftY = (idx - 1) * u * 0.12f
        val left = cx - fw * 0.5f + shiftX
        val top = cy - fh * 0.45f + shiftY
        drawFolderBody(
            left = left, top = top, w = fw, h = fh,
            fillTop = lerp(p.shellTop, col, 0.24f),
            fillBottom = p.shellBottom,
            borderBrush = Brush.linearGradient(listOf(col, lerp(col, Color.White, 0.25f))),
            strokePx = p.strokePx * 1.05f
        )
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(col, tones[(idx + 1) % tones.size])),
            topLeft = Offset(left + fw * 0.14f, top + fh * 0.42f),
            size = Size(fw * 0.34f, fh * 0.24f),
            cornerRadius = CornerRadius(u * 0.025f)
        )
        drawLine(
            color = p.silverLight.copy(alpha = 0.65f),
            start = Offset(left + fw * 0.56f, top + fh * 0.54f),
            end = Offset(left + fw * 0.86f, top + fh * 0.54f),
            strokeWidth = p.strokePx * 0.9f,
            cap = StrokeCap.Round
        )
    }
}

internal fun DrawScope.drawLibraryScanningArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val cardW = u * 0.44f
    val cardH = u * 0.54f
    val cardX = cx - u * 0.48f
    val cardY = cy - u * 0.30f
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)),
        topLeft = Offset(cardX, cardY),
        size = Size(cardW, cardH),
        cornerRadius = CornerRadius(u * 0.05f)
    )
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.primary, p.secondary)),
        topLeft = Offset(cardX, cardY),
        size = Size(cardW, cardH),
        cornerRadius = CornerRadius(u * 0.05f),
        style = Stroke(width = p.strokePx)
    )
    val rowCols = listOf(p.tertiary, p.primary, p.secondary)
    for (i in 0..2) {
        val ly = cardY + cardH * (0.28f + i * 0.22f)
        drawLine(
            color = rowCols[i],
            start = Offset(cardX + u * 0.07f, ly),
            end = Offset(cardX + cardW - u * 0.07f, ly),
            strokeWidth = p.strokePx * 1.15f,
            cap = StrokeCap.Round
        )
    }

    val lensCx = cx + u * 0.10f
    val lensCy = cy - u * 0.04f
    val lensR = u * 0.30f
    drawLine(
        brush = Brush.linearGradient(listOf(p.tertiary, p.primary)),
        start = Offset(lensCx + lensR * 0.68f, lensCy + lensR * 0.68f),
        end = Offset(lensCx + lensR * 1.38f, lensCy + lensR * 1.38f),
        strokeWidth = p.strokePx * 3.0f,
        cap = StrokeCap.Round
    )
    drawCircle(
        brush = Brush.radialGradient(listOf(p.tertiary.copy(alpha = 0.32f), p.recess.copy(alpha = 0.92f)), Offset(lensCx, lensCy), lensR),
        radius = lensR,
        center = Offset(lensCx, lensCy)
    )
    drawArc(
        color = p.secondary,
        startAngle = -55f,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = Offset(lensCx - lensR * 0.62f, lensCy - lensR * 0.62f),
        size = Size(lensR * 1.24f, lensR * 1.24f),
        style = Stroke(width = p.strokePx * 1.25f, cap = StrokeCap.Round)
    )
    drawCircle(p.tertiary, u * 0.048f, Offset(lensCx, lensCy))
    drawCircle(
        brush = Brush.linearGradient(listOf(p.highlight, p.tertiary, p.primary)),
        radius = lensR,
        center = Offset(lensCx, lensCy),
        style = Stroke(width = p.strokePx * 1.4f)
    )
}

internal fun DrawScope.drawLibraryVisibilityArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val eyeW = u * 1.04f
    val eyeH = u * 0.58f
    val eyePath = Path().apply {
        moveTo(cx - eyeW * 0.5f, cy)
        cubicTo(cx - eyeW * 0.25f, cy - eyeH * 0.66f, cx + eyeW * 0.25f, cy - eyeH * 0.66f, cx + eyeW * 0.5f, cy)
        cubicTo(cx + eyeW * 0.25f, cy + eyeH * 0.66f, cx - eyeW * 0.25f, cy + eyeH * 0.66f, cx - eyeW * 0.5f, cy)
        close()
    }
    drawPath(eyePath, brush = Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)))
    drawPath(
        eyePath,
        brush = Brush.horizontalGradient(listOf(p.primary, p.secondary, p.tertiary)),
        style = Stroke(width = p.strokePx * 1.45f, join = StrokeJoin.Round)
    )

    val irisR = u * 0.22f
    drawCircle(
        brush = Brush.radialGradient(listOf(p.tertiary, p.primary, p.recess), Offset(cx, cy), irisR),
        radius = irisR,
        center = Offset(cx, cy)
    )
    drawCircle(p.recess, irisR * 0.44f, Offset(cx, cy))
    drawCircle(Color.White.copy(alpha = 0.90f), irisR * 0.18f, Offset(cx - irisR * 0.30f, cy - irisR * 0.30f))
    drawCircle(p.tertiary, irisR, Offset(cx, cy), style = Stroke(width = p.strokePx))

    drawMiniSparkle(Offset(cx + u * 0.44f, cy - u * 0.26f), u * 0.08f, p.secondary)
}

internal fun DrawScope.drawBackupRestoreArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val boxW = u * 0.62f
    val boxH = u * 0.52f
    val bx = cx - boxW * 0.5f
    val by = cy - boxH * 0.46f
    drawRoundRect(Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)), Offset(bx, by), Size(boxW, boxH), CornerRadius(u * 0.07f))
    drawLine(p.tertiary.copy(alpha = 0.78f), Offset(bx + u * 0.04f, by + boxH * 0.30f), Offset(bx + boxW - u * 0.04f, by + boxH * 0.30f), p.strokePx)
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(p.primary, p.secondary)),
        topLeft = Offset(cx - u * 0.10f, by + boxH * 0.22f),
        size = Size(u * 0.20f, u * 0.13f),
        cornerRadius = CornerRadius(u * 0.03f)
    )
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.highlight, p.primary, p.tertiary)),
        topLeft = Offset(bx, by),
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(u * 0.07f),
        style = Stroke(width = p.strokePx * 1.15f)
    )

    val orbitR = u * 0.44f
    drawArc(p.primary, -140f, 115f, false, Offset(cx - orbitR, cy - orbitR), Size(orbitR * 2f, orbitR * 2f), style = Stroke(p.strokePx * 1.4f, cap = StrokeCap.Round))
    drawArc(p.tertiary, 40f, 115f, false, Offset(cx - orbitR, cy - orbitR), Size(orbitR * 2f, orbitR * 2f), style = Stroke(p.strokePx * 1.4f, cap = StrokeCap.Round))
    drawCircle(p.secondary, u * 0.046f, Offset(cx + orbitR * 0.82f, cy - orbitR * 0.42f))
    drawCircle(p.tertiary, u * 0.046f, Offset(cx - orbitR * 0.82f, cy + orbitR * 0.42f))
}

// ---------------------------------------------------------------------------
// 2. DISPLAY & DUAL-SCREEN
// ---------------------------------------------------------------------------

internal fun DrawScope.drawDisplayModeArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val topW = u * 0.96f
    val topH = u * 0.40f
    val topX = cx - topW * 0.5f
    val topY = cy - u * 0.44f
    drawRoundRect(Brush.linearGradient(listOf(lerp(p.shellTop, p.primary, 0.34f), p.shellBottom)), Offset(topX, topY), Size(topW, topH), CornerRadius(u * 0.055f))
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(p.primary, p.secondary, p.tertiary)),
        topLeft = Offset(topX, topY),
        size = Size(topW, topH),
        cornerRadius = CornerRadius(u * 0.055f),
        style = Stroke(width = p.strokePx * 1.15f)
    )

    val botW = u * 0.62f
    val botH = u * 0.36f
    val botX = cx - botW * 0.5f
    val botY = cy + u * 0.08f
    drawRoundRect(Brush.linearGradient(listOf(lerp(p.shellTop, p.tertiary, 0.22f), p.shellBottom)), Offset(botX, botY), Size(botW, botH), CornerRadius(u * 0.05f))
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(p.secondary, p.tertiary)),
        topLeft = Offset(botX, botY),
        size = Size(botW, botH),
        cornerRadius = CornerRadius(u * 0.05f),
        style = Stroke(width = p.strokePx * 1.05f)
    )

    val badgeR = u * 0.11f
    drawCircle(p.recess, badgeR, Offset(cx, cy + u * 0.02f))
    drawCircle(Brush.linearGradient(listOf(p.primary, p.tertiary)), badgeR, Offset(cx, cy + u * 0.02f), style = Stroke(width = p.strokePx * 1.1f))
    drawLine(p.primary, Offset(cx - u * 0.032f, cy - u * 0.03f), Offset(cx - u * 0.032f, cy + u * 0.07f), p.strokePx * 1.1f, StrokeCap.Round)
    drawLine(p.tertiary, Offset(cx + u * 0.032f, cy - u * 0.03f), Offset(cx + u * 0.032f, cy + u * 0.07f), p.strokePx * 1.1f, StrokeCap.Round)
}

internal fun DrawScope.drawScreenSwapArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val topW = u * 0.78f
    val topH = u * 0.34f
    val topX = cx - topW * 0.56f
    val topY = cy - u * 0.44f
    drawRoundRect(Brush.verticalGradient(listOf(lerp(p.shellTop, p.primary, 0.28f), p.shellBottom)), Offset(topX, topY), Size(topW, topH), CornerRadius(u * 0.05f))
    drawRoundRect(p.primary, Offset(topX, topY), Size(topW, topH), CornerRadius(u * 0.05f), style = Stroke(p.strokePx * 1.15f))

    val botW = u * 0.62f
    val botH = u * 0.34f
    val botX = cx - botW * 0.44f
    val botY = cy + u * 0.10f
    drawRoundRect(Brush.verticalGradient(listOf(lerp(p.shellTop, p.tertiary, 0.28f), p.shellBottom)), Offset(botX, botY), Size(botW, botH), CornerRadius(u * 0.05f))
    drawRoundRect(p.tertiary, Offset(botX, botY), Size(botW, botH), CornerRadius(u * 0.05f), style = Stroke(p.strokePx * 1.15f))

    // Left up arrow & right down arrow
    val leftAx = cx - u * 0.40f
    drawLine(p.tertiary, Offset(leftAx, cy + u * 0.18f), Offset(leftAx, cy - u * 0.16f), p.strokePx * 1.4f, StrokeCap.Round)
    drawLine(p.tertiary, Offset(leftAx - u * 0.07f, cy - u * 0.08f), Offset(leftAx, cy - u * 0.17f), p.strokePx * 1.4f, StrokeCap.Round)
    drawLine(p.tertiary, Offset(leftAx + u * 0.07f, cy - u * 0.08f), Offset(leftAx, cy - u * 0.17f), p.strokePx * 1.4f, StrokeCap.Round)

    val rightAx = cx + u * 0.40f
    drawLine(p.primary, Offset(rightAx, cy - u * 0.18f), Offset(rightAx, cy + u * 0.16f), p.strokePx * 1.4f, StrokeCap.Round)
    drawLine(p.primary, Offset(rightAx - u * 0.07f, cy + u * 0.08f), Offset(rightAx, cy + u * 0.17f), p.strokePx * 1.4f, StrokeCap.Round)
    drawLine(p.primary, Offset(rightAx + u * 0.07f, cy + u * 0.08f), Offset(rightAx, cy + u * 0.17f), p.strokePx * 1.4f, StrokeCap.Round)
}

internal fun DrawScope.drawInGameCompanionArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val topW = u * 0.90f
    val topH = u * 0.42f
    val topX = cx - topW * 0.5f
    val topY = cy - u * 0.45f
    drawRoundRect(Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)), Offset(topX, topY), Size(topW, topH), CornerRadius(u * 0.055f))
    val playPath = Path().apply {
        moveTo(cx - u * 0.07f, topY + topH * 0.28f)
        lineTo(cx + u * 0.11f, topY + topH * 0.50f)
        lineTo(cx - u * 0.07f, topY + topH * 0.72f)
        close()
    }
    drawPath(playPath, brush = Brush.linearGradient(listOf(p.primary, InfinityColors.SettingsAccent)))
    drawRoundRect(p.primary.copy(alpha = 0.75f), Offset(topX, topY), Size(topW, topH), CornerRadius(u * 0.055f), style = Stroke(p.strokePx))

    val botW = u * 0.72f
    val botH = u * 0.36f
    val botX = cx - botW * 0.5f
    val botY = cy + u * 0.08f
    drawRoundRect(p.recess, Offset(botX, botY), Size(botW, botH), CornerRadius(u * 0.05f))
    drawRoundRect(Brush.linearGradient(listOf(p.primary, p.tertiary)), Offset(botX, botY), Size(botW, botH), CornerRadius(u * 0.05f), style = Stroke(p.strokePx * 1.1f))
    val barCols = listOf(p.primary, InfinityColors.SettingsAccent, p.tertiary)
    for (i in 0..2) {
        val barH = botH * (0.34f + (i % 2) * 0.24f)
        drawRoundRect(
            color = barCols[i],
            topLeft = Offset(botX + u * 0.10f + i * u * 0.11f, botY + botH - u * 0.06f - barH),
            size = Size(u * 0.065f, barH),
            cornerRadius = CornerRadius(u * 0.02f)
        )
    }
    val moonC = Offset(botX + botW - u * 0.15f, botY + botH * 0.5f)
    drawCircle(InfinityColors.RaAccent, u * 0.09f, moonC)
    drawCircle(p.recess, u * 0.075f, Offset(moonC.x + u * 0.045f, moonC.y - u * 0.025f))
}

internal fun DrawScope.drawOledProtectionArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val panelW = u * 0.96f
    val panelH = u * 0.68f
    val px = cx - panelW * 0.5f
    val py = cy - panelH * 0.5f

    drawRoundRect(Color.Black, Offset(px, py), Size(panelW, panelH), CornerRadius(u * 0.08f))
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.primary, p.secondary, p.tertiary)),
        topLeft = Offset(px, py),
        size = Size(panelW, panelH),
        cornerRadius = CornerRadius(u * 0.08f),
        style = Stroke(width = p.strokePx * 1.2f)
    )

    val moonCenter = Offset(cx - u * 0.04f, cy)
    val moonR = u * 0.21f
    drawCircle(
        brush = Brush.radialGradient(listOf(p.primary, p.secondary), moonCenter, moonR),
        radius = moonR,
        center = moonCenter
    )
    drawCircle(Color.Black, moonR * 0.82f, Offset(moonCenter.x + u * 0.10f, moonCenter.y - u * 0.06f))
    drawMiniSparkle(Offset(cx + u * 0.24f, cy - u * 0.14f), u * 0.08f, p.tertiary)
    drawMiniSparkle(Offset(cx + u * 0.18f, cy + u * 0.16f), u * 0.055f, InfinityColors.SettingsAccent)
}

internal fun DrawScope.drawBottomDockArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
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
    drawPath(chevPath, color = p.primary, style = Stroke(p.strokePx * 1.3f, cap = StrokeCap.Round, join = StrokeJoin.Round))

    drawRoundRect(Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)), Offset(dx, dy), Size(dockW, dockH), CornerRadius(dockH * 0.45f))
    drawRoundRect(Brush.linearGradient(listOf(p.primary, p.secondary, p.tertiary)), Offset(dx, dy), Size(dockW, dockH), CornerRadius(dockH * 0.45f), style = Stroke(p.strokePx * 1.15f))

    val tileColors = listOf(
        InfinityColors.DownloadsAccent,
        InfinityColors.LocalLibraryAccent,
        InfinityColors.RommAccent,
        InfinityColors.SettingsAccent
    )
    val tileSize = dockH * 0.58f
    val step = (dockW - u * 0.18f) / 5f
    val ty = dy + (dockH - tileSize) * 0.5f
    tileColors.forEachIndexed { i, col ->
        val tx = dx + u * 0.10f + i * step
        drawRoundRect(Brush.verticalGradient(listOf(lerp(col, Color.White, 0.22f), col)), Offset(tx, ty), Size(tileSize, tileSize), CornerRadius(tileSize * 0.28f))
    }
    val gx = dx + u * 0.10f + 4 * step
    val dotS = tileSize * 0.36f
    val dotGap = tileSize * 0.16f
    for (r in 0..1) {
        for (c in 0..1) {
            drawRoundRect(p.silverLight, Offset(gx + u * 0.01f + c * (dotS + dotGap), ty + u * 0.01f + r * (dotS + dotGap)), Size(dotS, dotS), CornerRadius(dotS * 0.25f))
        }
    }
}

internal fun DrawScope.drawDisplayDiagnosticsArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val monW = u * 1.00f
    val monH = u * 0.64f
    val mx = cx - monW * 0.5f
    val my = cy - monH * 0.54f
    drawRoundRect(Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)), Offset(mx, my), Size(monW, monH), CornerRadius(u * 0.07f))
    drawRoundRect(p.recess, Offset(mx + u * 0.06f, my + u * 0.06f), Size(monW - u * 0.12f, monH - u * 0.12f), CornerRadius(u * 0.04f))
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
        brush = Brush.horizontalGradient(listOf(p.primary, InfinityColors.SettingsAccent, p.tertiary)),
        style = Stroke(width = p.strokePx * 1.65f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawRoundRect(Brush.linearGradient(listOf(p.highlight, p.primary, p.tertiary)), Offset(mx, my), Size(monW, monH), CornerRadius(u * 0.07f), style = Stroke(p.strokePx * 1.1f))
    drawLine(p.primary, Offset(cx, my + monH), Offset(cx, my + monH + u * 0.13f), p.strokePx * 2.0f)
    drawLine(p.secondary, Offset(cx - u * 0.22f, my + monH + u * 0.13f), Offset(cx + u * 0.22f, my + monH + u * 0.13f), p.strokePx * 1.8f, StrokeCap.Round)
}

// ---------------------------------------------------------------------------
// 3. ACCOUNTS & SERVICES
// ---------------------------------------------------------------------------

internal fun DrawScope.drawRommServerArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val bladeW = u * 0.88f
    val bladeH = u * 0.21f
    val gap = u * 0.075f
    val startY = cy - (bladeH * 3 + gap * 2) * 0.5f + u * 0.06f
    val left = cx - bladeW * 0.5f

    for (i in 0..1) {
        val r = u * (0.16f + i * 0.11f)
        drawArc(
            color = if (i == 0) p.tertiary else p.primary,
            startAngle = 225f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(cx - r, startY - u * 0.06f - r * 0.7f),
            size = Size(r * 2f, r * 2f),
            style = Stroke(width = p.strokePx * 1.2f, cap = StrokeCap.Round)
        )
    }

    val ledCols = listOf(p.primary, p.secondary, p.tertiary)
    for (i in 0..2) {
        val by = startY + i * (bladeH + gap)
        drawRoundRect(Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)), Offset(left, by), Size(bladeW, bladeH), CornerRadius(u * 0.045f))
        drawRoundRect(
            color = ledCols[i].copy(alpha = 0.82f),
            topLeft = Offset(left, by),
            size = Size(bladeW, bladeH),
            cornerRadius = CornerRadius(u * 0.045f),
            style = Stroke(width = p.strokePx)
        )
        drawCircle(ledCols[i], u * 0.030f, Offset(left + u * 0.09f, by + bladeH * 0.5f))
        drawCircle(InfinityColors.SettingsAccent, u * 0.022f, Offset(left + u * 0.17f, by + bladeH * 0.5f))
        drawLine(
            brush = Brush.horizontalGradient(listOf(ledCols[i].copy(alpha = 0.75f), p.silverMid.copy(alpha = 0.45f))),
            start = Offset(left + u * 0.28f, by + bladeH * 0.5f),
            end = Offset(left + bladeW - u * 0.09f, by + bladeH * 0.5f),
            strokeWidth = p.strokePx,
            cap = StrokeCap.Round
        )
    }
}

internal fun DrawScope.drawRommSyncOptionsArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val cloudCx = cx - u * 0.20f
    val cloudCy = cy - u * 0.12f
    val cw = u * 0.56f
    val ch = u * 0.34f
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(lerp(p.shellTop, p.primary, 0.26f), p.shellBottom)),
        topLeft = Offset(cloudCx - cw * 0.5f, cloudCy - ch * 0.5f),
        size = Size(cw, ch),
        cornerRadius = CornerRadius(ch * 0.5f)
    )
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(p.primary, p.secondary)),
        topLeft = Offset(cloudCx - cw * 0.5f, cloudCy - ch * 0.5f),
        size = Size(cw, ch),
        cornerRadius = CornerRadius(ch * 0.5f),
        style = Stroke(p.strokePx * 1.1f)
    )

    // Sync Orbit Arcs connecting Cloud -> Cartridge
    val orbitR = u * 0.38f
    drawArc(p.tertiary, -35f, 115f, false, Offset(cx - orbitR, cy - orbitR), Size(orbitR * 2f, orbitR * 2f), style = Stroke(p.strokePx * 1.45f, cap = StrokeCap.Round))
    drawArc(p.primary, 145f, 115f, false, Offset(cx - orbitR, cy - orbitR), Size(orbitR * 2f, orbitR * 2f), style = Stroke(p.strokePx * 1.45f, cap = StrokeCap.Round))

    // Mini synced cartridge bottom-right
    val cartW = u * 0.38f
    val cartH = u * 0.44f
    val cartX = cx + u * 0.08f
    val cartY = cy - u * 0.02f
    drawRoundRect(Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)), Offset(cartX, cartY), Size(cartW, cartH), CornerRadius(u * 0.045f))
    drawRoundRect(Brush.linearGradient(listOf(p.tertiary, p.primary)), Offset(cartX + u * 0.06f, cartY + u * 0.08f), Size(cartW - u * 0.12f, cartH * 0.52f), CornerRadius(u * 0.025f))
    drawRoundRect(p.tertiary, Offset(cartX, cartY), Size(cartW, cartH), CornerRadius(u * 0.045f), style = Stroke(p.strokePx * 1.05f))
    drawMiniSparkle(Offset(cx + u * 0.44f, cy - u * 0.28f), u * 0.085f, InfinityColors.RaAccent)
}

internal fun DrawScope.drawRetroAchievementsArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val cupW = u * 0.54f
    val cupH = u * 0.40f
    val cupTop = cy - u * 0.36f
    val goldBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFFFFF5BA), InfinityColors.RaAccent, InfinityColors.RommSecondary),
        startY = cupTop,
        endY = cy + u * 0.40f
    )
    drawArc(goldBrush, 90f, 180f, false, Offset(cx - cupW * 0.78f, cupTop + cupH * 0.10f), Size(cupW * 0.40f, cupH * 0.62f), style = Stroke(p.strokePx * 1.4f, cap = StrokeCap.Round))
    drawArc(goldBrush, -90f, 180f, false, Offset(cx + cupW * 0.38f, cupTop + cupH * 0.10f), Size(cupW * 0.40f, cupH * 0.62f), style = Stroke(p.strokePx * 1.4f, cap = StrokeCap.Round))
    val cupPath = Path().apply {
        moveTo(cx - cupW * 0.5f, cupTop)
        lineTo(cx + cupW * 0.5f, cupTop)
        lineTo(cx + cupW * 0.36f, cupTop + cupH * 0.75f)
        cubicTo(cx + cupW * 0.24f, cupTop + cupH, cx - cupW * 0.24f, cupTop + cupH, cx - cupW * 0.36f, cupTop + cupH * 0.75f)
        close()
    }
    drawPath(cupPath, brush = goldBrush)
    drawPath(cupPath, color = Color.White.copy(alpha = 0.60f), style = Stroke(p.strokePx * 0.85f))
    drawLine(goldBrush, Offset(cx, cupTop + cupH * 0.94f), Offset(cx, cupTop + cupH * 1.48f), p.strokePx * 2.5f, StrokeCap.Round)
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(p.primary, InfinityColors.RaAccent, p.tertiary)),
        topLeft = Offset(cx - cupW * 0.40f, cupTop + cupH * 1.44f),
        size = Size(cupW * 0.80f, u * 0.10f),
        cornerRadius = CornerRadius(u * 0.035f)
    )
    drawMiniSparkle(Offset(cx + u * 0.38f, cy - u * 0.30f), u * 0.11f, InfinityColors.RaAccent)
    drawMiniSparkle(Offset(cx - u * 0.40f, cy + u * 0.16f), u * 0.085f, p.tertiary)
}

internal fun DrawScope.drawScraperKeysArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val cardW = u * 0.58f
    val cardH = u * 0.48f
    val bx = cx - u * 0.48f
    val by = cy - u * 0.34f
    drawRoundRect(Brush.linearGradient(listOf(p.shellTop, p.shellBottom)), Offset(bx, by), Size(cardW, cardH), CornerRadius(u * 0.06f))
    drawRoundRect(Brush.linearGradient(listOf(p.primary, p.tertiary)), Offset(bx, by), Size(cardW, cardH), CornerRadius(u * 0.06f), style = Stroke(p.strokePx * 1.05f))
    drawCircle(InfinityColors.RaAccent, u * 0.06f, Offset(bx + cardW * 0.28f, by + cardH * 0.34f))
    drawLine(p.tertiary, Offset(bx + cardW * 0.14f, by + cardH * 0.72f), Offset(bx + cardW * 0.74f, by + cardH * 0.72f), p.strokePx * 1.1f, StrokeCap.Round)

    val keyCx = cx + u * 0.02f
    val keyCy = cy + u * 0.12f
    val bowR = u * 0.18f
    drawCircle(p.recess, bowR, Offset(keyCx, keyCy))
    drawCircle(Brush.linearGradient(listOf(InfinityColors.RaAccent, p.primary, p.secondary)), bowR, Offset(keyCx, keyCy), style = Stroke(p.strokePx * 2.1f))
    drawLine(Brush.horizontalGradient(listOf(InfinityColors.RaAccent, p.primary)), Offset(keyCx + bowR, keyCy), Offset(keyCx + bowR + u * 0.36f, keyCy), p.strokePx * 2.0f, StrokeCap.Round)
    drawLine(p.primary, Offset(keyCx + bowR + u * 0.18f, keyCy), Offset(keyCx + bowR + u * 0.18f, keyCy + u * 0.12f), p.strokePx * 1.7f, StrokeCap.Round)
    drawLine(InfinityColors.RaAccent, Offset(keyCx + bowR + u * 0.30f, keyCy), Offset(keyCx + bowR + u * 0.30f, keyCy + u * 0.15f), p.strokePx * 1.7f, StrokeCap.Round)
}

internal fun DrawScope.drawSteamGridDbArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    // 16:9 Widescreen Hero Banner Frame + Stacked Clear Logo Ribbon
    val bw = u * 1.04f
    val bh = u * 0.56f
    val bx = cx - bw * 0.5f
    val by = cy - bh * 0.5f
    drawRoundRect(
        brush = Brush.linearGradient(listOf(lerp(p.shellTop, p.primary, 0.30f), lerp(p.shellBottom, p.tertiary, 0.20f))),
        topLeft = Offset(bx, by),
        size = Size(bw, bh),
        cornerRadius = CornerRadius(u * 0.065f)
    )
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(p.primary, p.secondary, p.tertiary)),
        topLeft = Offset(bx, by),
        size = Size(bw, bh),
        cornerRadius = CornerRadius(u * 0.065f),
        style = Stroke(width = p.strokePx * 1.2f)
    )
    // Grid lines + vivid clear-logo bar
    drawLine(p.tertiary.copy(alpha = 0.40f), Offset(bx + bw * 0.34f, by + u * 0.04f), Offset(bx + bw * 0.34f, by + bh - u * 0.04f), p.strokePx * 0.8f)
    drawLine(p.primary.copy(alpha = 0.40f), Offset(bx + bw * 0.68f, by + u * 0.04f), Offset(bx + bw * 0.68f, by + bh - u * 0.04f), p.strokePx * 0.8f)

    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(p.primary, InfinityColors.RaAccent, p.tertiary)),
        topLeft = Offset(bx + u * 0.12f, cy - u * 0.07f),
        size = Size(bw - u * 0.24f, u * 0.14f),
        cornerRadius = CornerRadius(u * 0.04f)
    )
    drawMiniSparkle(Offset(bx + bw - u * 0.12f, by + u * 0.10f), u * 0.08f, InfinityColors.RaAccent)
}

internal fun DrawScope.drawArtworkScrapingArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val cardW = u * 0.56f
    val cardH = u * 0.72f
    rotate(degrees = -10f, pivot = Offset(cx - u * 0.14f, cy)) {
        val bx = cx - cardW * 0.68f
        val by = cy - cardH * 0.48f
        drawRoundRect(Brush.verticalGradient(listOf(lerp(p.shellTop, p.tertiary, 0.26f), p.shellBottom)), Offset(bx, by), Size(cardW, cardH), CornerRadius(u * 0.06f))
        drawRoundRect(p.tertiary.copy(alpha = 0.75f), Offset(bx, by), Size(cardW, cardH), CornerRadius(u * 0.06f), style = Stroke(p.strokePx * 0.95f))
    }

    val fx = cx - cardW * 0.36f
    val fy = cy - cardH * 0.44f
    drawRoundRect(Color.Black.copy(alpha = 0.52f), Offset(fx - u * 0.02f, fy + u * 0.03f), Size(cardW, cardH), CornerRadius(u * 0.06f))
    drawRoundRect(
        brush = Brush.linearGradient(listOf(lerp(p.shellTop, p.primary, 0.42f), p.shellTop, p.shellBottom), Offset(fx, fy), Offset(fx + cardW, fy + cardH)),
        topLeft = Offset(fx, fy),
        size = Size(cardW, cardH),
        cornerRadius = CornerRadius(u * 0.06f)
    )
    drawCircle(InfinityColors.RaAccent, cardW * 0.14f, Offset(fx + cardW * 0.70f, fy + cardH * 0.28f))
    val mtnPath = Path().apply {
        moveTo(fx + cardW * 0.08f, fy + cardH * 0.84f)
        lineTo(fx + cardW * 0.36f, fy + cardH * 0.46f)
        lineTo(fx + cardW * 0.58f, fy + cardH * 0.68f)
        lineTo(fx + cardW * 0.76f, fy + cardH * 0.50f)
        lineTo(fx + cardW * 0.92f, fy + cardH * 0.84f)
        close()
    }
    drawPath(mtnPath, brush = Brush.horizontalGradient(listOf(p.primary, p.secondary, p.tertiary)))
    drawRoundRect(Brush.linearGradient(listOf(p.highlight, p.primary, p.tertiary)), Offset(fx, fy), Size(cardW, cardH), CornerRadius(u * 0.06f), style = Stroke(p.strokePx * 1.15f))
    drawMiniSparkle(Offset(cx + u * 0.42f, cy - u * 0.32f), u * 0.11f, InfinityColors.RaAccent)
    drawMiniSparkle(Offset(cx - u * 0.46f, cy + u * 0.28f), u * 0.075f, p.tertiary)
}

// ---------------------------------------------------------------------------
// 4. EMULATORS & ANDROID
// ---------------------------------------------------------------------------

internal fun DrawScope.drawEmulatorAutoSetupArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    drawMiniChip(cx - u * 0.06f, cy + u * 0.04f, u * 0.56f, p)
    drawMiniSparkle(Offset(cx + u * 0.34f, cy - u * 0.28f), u * 0.13f, p.primary)
    drawMiniSparkle(Offset(cx - u * 0.40f, cy - u * 0.26f), u * 0.085f, p.tertiary)
    drawMiniSparkle(Offset(cx + u * 0.40f, cy + u * 0.24f), u * 0.075f, InfinityColors.DownloadsAccent)
}

internal fun DrawScope.drawManageEmulatorsArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    drawMiniChip(cx - u * 0.22f, cy - u * 0.04f, u * 0.48f, p)
    val mx = cx + u * 0.06f
    val my = cy - u * 0.24f
    val mw = u * 0.48f
    val mh = u * 0.54f
    drawRoundRect(Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)), Offset(mx, my), Size(mw, mh), CornerRadius(u * 0.06f))
    drawRoundRect(Brush.linearGradient(listOf(p.primary, p.secondary, p.tertiary)), Offset(mx, my), Size(mw, mh), CornerRadius(u * 0.06f), style = Stroke(p.strokePx * 1.05f))
    val dotCols = listOf(p.tertiary, p.primary, InfinityColors.DownloadsAccent)
    for (r in 0..2) {
        val ry = my + mh * (0.24f + r * 0.26f)
        drawCircle(dotCols[r], u * 0.032f, Offset(mx + u * 0.09f, ry))
        drawLine(dotCols[r].copy(alpha = 0.78f), Offset(mx + u * 0.17f, ry), Offset(mx + mw - u * 0.08f, ry), p.strokePx, StrokeCap.Round)
    }
}

internal fun DrawScope.drawAndroidGamesArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val headCx = cx - u * 0.24f
    val headR = u * 0.24f
    val headBaseY = cy + u * 0.10f
    drawLine(p.tertiary, Offset(headCx - headR * 0.40f, headBaseY - headR * 0.72f), Offset(headCx - headR * 0.72f, headBaseY - headR * 1.22f), p.strokePx * 1.3f, StrokeCap.Round)
    drawLine(p.tertiary, Offset(headCx + headR * 0.40f, headBaseY - headR * 0.72f), Offset(headCx + headR * 0.72f, headBaseY - headR * 1.22f), p.strokePx * 1.3f, StrokeCap.Round)
    val dome = Path().apply {
        arcTo(Rect(headCx - headR, headBaseY - headR, headCx + headR, headBaseY + headR), 180f, 180f, false)
        close()
    }
    drawPath(dome, brush = Brush.verticalGradient(listOf(InfinityColors.SettingsAccent, InfinityColors.SettingsSecondary)))
    drawCircle(p.recess, headR * 0.13f, Offset(headCx - headR * 0.36f, headBaseY - headR * 0.36f))
    drawCircle(p.recess, headR * 0.13f, Offset(headCx + headR * 0.36f, headBaseY - headR * 0.36f))

    val tileS = u * 0.20f
    val gap = u * 0.06f
    val gx = cx + u * 0.08f
    val gy = cy - u * 0.23f
    val cols = listOf(p.primary, InfinityColors.DownloadsAccent, InfinityColors.LocalLibraryAccent, InfinityColors.RommAccent)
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

internal fun DrawScope.drawCustomAppFoldersArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val cols = listOf(InfinityColors.DownloadsAccent, p.primary, InfinityColors.SettingsAccent)
    val fw = u * 0.68f
    val fh = u * 0.46f
    cols.forEachIndexed { idx, col ->
        val left = cx - fw * 0.5f + (idx - 1) * u * 0.15f
        val top = cy - fh * 0.46f + (idx - 1) * u * 0.12f
        drawFolderBody(
            left = left, top = top, w = fw, h = fh,
            fillTop = lerp(p.shellTop, col, 0.28f),
            fillBottom = p.shellBottom,
            borderBrush = Brush.linearGradient(listOf(col, Color.White.copy(alpha = 0.65f))),
            strokePx = p.strokePx * 1.05f
        )
    }
    // Neon "+" badge bottom-right
    val plusC = Offset(cx + u * 0.28f, cy + u * 0.20f)
    val plusR = u * 0.15f
    drawCircle(p.recess, plusR, plusC)
    drawCircle(Brush.linearGradient(listOf(p.primary, p.tertiary)), plusR, plusC, style = Stroke(p.strokePx * 1.2f))
    drawLine(p.primary, Offset(plusC.x - plusR * 0.45f, plusC.y), Offset(plusC.x + plusR * 0.45f, plusC.y), p.strokePx * 1.4f, StrokeCap.Round)
    drawLine(p.tertiary, Offset(plusC.x, plusC.y - plusR * 0.45f), Offset(plusC.x, plusC.y + plusR * 0.45f), p.strokePx * 1.4f, StrokeCap.Round)
}

internal fun DrawScope.drawPermissionsShieldArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val shW = u * 0.72f
    val shH = u * 0.82f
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
    drawPath(shield, brush = Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)))
    drawPath(shield, brush = Brush.linearGradient(listOf(p.primary, p.tertiary, InfinityColors.DownloadsAccent)), style = Stroke(p.strokePx * 1.3f, join = StrokeJoin.Round))
    val check = Path().apply {
        moveTo(cx - shW * 0.18f, cy + u * 0.01f)
        lineTo(cx - shW * 0.04f, cy + u * 0.14f)
        lineTo(cx + shW * 0.20f, cy - u * 0.14f)
    }
    drawPath(check, brush = Brush.horizontalGradient(listOf(p.tertiary, InfinityColors.DownloadsAccent)), style = Stroke(p.strokePx * 2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

internal fun DrawScope.drawHomeLauncherArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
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
    drawPath(house, brush = Brush.linearGradient(listOf(p.primary, p.secondary, p.tertiary)), style = Stroke(p.strokePx * 1.25f, join = StrokeJoin.Round))
    val scrW = hw * 0.44f
    val scrH = hh * 0.34f
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(p.primary, p.secondary, p.tertiary)),
        topLeft = Offset(cx - scrW * 0.5f, topY + hh * 0.50f),
        size = Size(scrW, scrH),
        cornerRadius = CornerRadius(u * 0.04f)
    )
}

// ---------------------------------------------------------------------------
// 5. CONTROLS & APPEARANCE
// ---------------------------------------------------------------------------

internal fun DrawScope.drawControllerMappingArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val dpadCx = cx - u * 0.30f
    val arm = u * 0.20f
    val thick = u * 0.10f
    drawRoundRect(Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)), Offset(dpadCx - arm, cy - thick * 0.5f), Size(arm * 2f, thick), CornerRadius(thick * 0.3f))
    drawRoundRect(Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)), Offset(dpadCx - thick * 0.5f, cy - arm), Size(thick, arm * 2f), CornerRadius(thick * 0.3f))
    drawRoundRect(p.tertiary, Offset(dpadCx - arm, cy - thick * 0.5f), Size(arm * 2f, thick), CornerRadius(thick * 0.3f), style = Stroke(p.strokePx * 0.95f))
    drawRoundRect(p.primary, Offset(dpadCx - thick * 0.5f, cy - arm), Size(thick, arm * 2f), CornerRadius(thick * 0.3f), style = Stroke(p.strokePx * 0.95f))

    val abxyCx = cx + u * 0.28f
    val btnR = u * 0.095f
    val spread = u * 0.21f
    val buttons = listOf(
        Offset(abxyCx, cy - spread) to InfinityColors.RaAccent,
        Offset(abxyCx, cy + spread) to InfinityColors.SettingsAccent,
        Offset(abxyCx - spread, cy) to InfinityColors.DownloadsAccent,
        Offset(abxyCx + spread, cy) to InfinityColors.RommAccent
    )
    buttons.forEach { (pos, col) ->
        drawCircle(col.copy(alpha = 0.22f), btnR * 1.28f, pos)
        drawCircle(Brush.radialGradient(listOf(lerp(col, Color.White, 0.28f), col), pos, btnR), btnR, pos)
        drawCircle(Color.White.copy(alpha = 0.65f), btnR, pos, style = Stroke(p.strokePx * 0.8f))
    }
}

internal fun DrawScope.drawInputAndHapticsArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    // Two glowing face buttons (A/B) with curved swap arcs + tactile haptic vibration arcs
    val leftPos = Offset(cx - u * 0.24f, cy)
    val rightPos = Offset(cx + u * 0.24f, cy)
    val r = u * 0.15f

    // Tactile vibration ripples on left & right outer edges
    for (i in 0..1) {
        val rr = r * (1.45f + i * 0.45f)
        drawArc(p.tertiary.copy(alpha = 0.72f - i * 0.26f), 135f, 90f, false, Offset(leftPos.x - rr, leftPos.y - rr), Size(rr * 2f, rr * 2f), style = Stroke(p.strokePx * 1.05f, cap = StrokeCap.Round))
        drawArc(p.primary.copy(alpha = 0.72f - i * 0.26f), -45f, 90f, false, Offset(rightPos.x - rr, rightPos.y - rr), Size(rr * 2f, rr * 2f), style = Stroke(p.strokePx * 1.05f, cap = StrokeCap.Round))
    }

    drawCircle(Brush.radialGradient(listOf(InfinityColors.SettingsAccent, InfinityColors.DownloadsAccent), leftPos, r), r, leftPos)
    drawCircle(Color.White.copy(alpha = 0.7f), r, leftPos, style = Stroke(p.strokePx))

    drawCircle(Brush.radialGradient(listOf(InfinityColors.RommAccent, p.primary), rightPos, r), r, rightPos)
    drawCircle(Color.White.copy(alpha = 0.7f), r, rightPos, style = Stroke(p.strokePx))

    // Top & bottom curved swap arrows
    drawArc(p.tertiary, -140f, 100f, false, Offset(cx - u * 0.24f, cy - u * 0.34f), Size(u * 0.48f, u * 0.34f), style = Stroke(p.strokePx * 1.3f, cap = StrokeCap.Round))
    drawArc(p.primary, 40f, 100f, false, Offset(cx - u * 0.24f, cy), Size(u * 0.48f, u * 0.34f), style = Stroke(p.strokePx * 1.3f, cap = StrokeCap.Round))
}

internal fun DrawScope.drawAnalogSensitivityArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val outerR = u * 0.40f
    val midR = u * 0.26f
    val stickR = u * 0.14f

    drawCircle(p.secondary.copy(alpha = 0.48f), outerR, Offset(cx, cy), style = Stroke(p.strokePx))
    drawCircle(p.tertiary.copy(alpha = 0.72f), midR, Offset(cx, cy), style = Stroke(p.strokePx * 1.15f))
    drawArc(
        brush = Brush.sweepGradient(listOf(p.primary, p.tertiary, p.primary)),
        startAngle = -65f,
        sweepAngle = 155f,
        useCenter = false,
        topLeft = Offset(cx - outerR, cy - outerR),
        size = Size(outerR * 2f, outerR * 2f),
        style = Stroke(width = p.strokePx * 2.0f, cap = StrokeCap.Round)
    )
    drawLine(p.tertiary.copy(alpha = 0.45f), Offset(cx - outerR * 1.15f, cy), Offset(cx + outerR * 1.15f, cy), p.strokePx * 0.8f, StrokeCap.Round)
    drawLine(p.primary.copy(alpha = 0.45f), Offset(cx, cy - outerR * 1.15f), Offset(cx, cy + outerR * 1.15f), p.strokePx * 0.8f, StrokeCap.Round)
    val capPos = Offset(cx + u * 0.06f, cy - u * 0.05f)
    drawCircle(Brush.radialGradient(listOf(p.shellTop, p.recess), capPos, stickR), stickR, capPos)
    drawCircle(Brush.linearGradient(listOf(p.tertiary, p.primary)), stickR, capPos, style = Stroke(p.strokePx * 1.35f))
    drawCircle(p.tertiary.copy(alpha = 0.55f), stickR * 0.42f, capPos)
}

internal fun DrawScope.drawAppearanceThemeArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val pivot = Offset(cx, cy + u * 0.34f)
    val swW = u * 0.25f
    val swH = u * 0.62f
    val swatches = listOf(
        -42f to InfinityColors.LocalLibraryAccent,
        -21f to InfinityColors.RommAccent,
        0f to InfinityColors.RaAccent,
        21f to InfinityColors.DownloadsAccent,
        42f to InfinityColors.SettingsAccent
    )
    swatches.forEach { (deg, col) ->
        rotate(degrees = deg, pivot = pivot) {
            val tl = Offset(pivot.x - swW * 0.5f, pivot.y - swH)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(lerp(col, Color.White, 0.24f), col, lerp(col, Color(0xFF0A0B0F), 0.35f)),
                    startY = tl.y,
                    endY = tl.y + swH
                ),
                topLeft = tl,
                size = Size(swW, swH),
                cornerRadius = CornerRadius(u * 0.055f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.58f),
                topLeft = tl,
                size = Size(swW, swH),
                cornerRadius = CornerRadius(u * 0.055f),
                style = Stroke(width = p.strokePx * 0.72f)
            )
        }
    }
    drawCircle(p.recess, u * 0.055f, pivot)
    drawCircle(p.highlight, u * 0.055f, pivot, style = Stroke(p.strokePx * 0.9f))
}

internal fun DrawScope.drawDynamicBackdropGlowArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    // Concentric cyberpunk halo rings radiating behind a glowing box-art card
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(p.primary.copy(alpha = 0.55f), p.tertiary.copy(alpha = 0.22f), Color.Transparent),
            center = Offset(cx, cy),
            radius = u * 0.54f
        ),
        radius = u * 0.54f,
        center = Offset(cx, cy)
    )
    drawCircle(p.tertiary.copy(alpha = 0.55f), u * 0.44f, Offset(cx, cy), style = Stroke(p.strokePx * 0.95f))

    val cw = u * 0.48f
    val ch = u * 0.62f
    val x = cx - cw * 0.5f
    val y = cy - ch * 0.5f
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.primary, p.secondary, p.tertiary), Offset(x, y), Offset(x + cw, y + ch)),
        topLeft = Offset(x, y),
        size = Size(cw, ch),
        cornerRadius = CornerRadius(u * 0.06f)
    )
    drawRoundRect(Color.White.copy(alpha = 0.75f), Offset(x, y), Size(cw, ch), CornerRadius(u * 0.06f), style = Stroke(p.strokePx * 1.1f))
    drawMiniSparkle(Offset(cx - u * 0.38f, cy - u * 0.28f), u * 0.085f, InfinityColors.RaAccent)
    drawMiniSparkle(Offset(cx + u * 0.38f, cy + u * 0.26f), u * 0.085f, p.tertiary)
}

internal fun DrawScope.drawSetupWizardResetArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    // Circular reset arc + stepped 3-node compass trail & prism star
    val arcR = u * 0.38f
    drawArc(
        brush = Brush.sweepGradient(listOf(p.primary, p.tertiary, InfinityColors.RaAccent, p.primary)),
        startAngle = -50f,
        sweepAngle = 275f,
        useCenter = false,
        topLeft = Offset(cx - arcR, cy - arcR),
        size = Size(arcR * 2f, arcR * 2f),
        style = Stroke(width = p.strokePx * 1.8f, cap = StrokeCap.Round)
    )
    // Arrowhead at top-right of arc
    val tipX = cx + arcR * 0.65f
    val tipY = cy - arcR * 0.76f
    drawLine(p.primary, Offset(tipX - u * 0.08f, tipY - u * 0.03f), Offset(tipX, tipY), p.strokePx * 1.6f, StrokeCap.Round)
    drawLine(p.primary, Offset(tipX + u * 0.02f, tipY - u * 0.10f), Offset(tipX, tipY), p.strokePx * 1.6f, StrokeCap.Round)

    drawMiniSparkle(Offset(cx, cy), u * 0.22f, InfinityColors.RaAccent)
    drawMiniSparkle(Offset(cx, cy), u * 0.11f, Color.White)
}

// ---------------------------------------------------------------------------
// 6. ABOUT & DIAGNOSTICS (6 BESPOKE CYBERPUNK ILLUSTRATIONS)
// ---------------------------------------------------------------------------

internal fun DrawScope.drawAboutAppVersionArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    // Hexagonal/pill emblem housing the Prismatic 5-Color Infinity Ribbon
    val bw = u * 0.96f
    val bh = u * 0.66f
    val bx = cx - bw * 0.5f
    val by = cy - bh * 0.5f
    drawRoundRect(Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)), Offset(bx, by), Size(bw, bh), CornerRadius(u * 0.11f))
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.primary, p.secondary, p.tertiary)),
        topLeft = Offset(bx, by),
        size = Size(bw, bh),
        cornerRadius = CornerRadius(u * 0.11f),
        style = Stroke(width = p.strokePx * 1.25f)
    )

    val infW = bw * 0.34f
    val infH = bh * 0.18f
    val infCy = cy - u * 0.06f
    val infPath = Path().apply {
        moveTo(cx, infCy)
        cubicTo(cx + infW * 0.55f, infCy - infH * 1.45f, cx + infW * 1.15f, infCy - infH * 0.90f, cx + infW * 0.92f, infCy)
        cubicTo(cx + infW * 1.15f, infCy + infH * 0.90f, cx + infW * 0.55f, infCy + infH * 1.45f, cx, infCy)
        cubicTo(cx - infW * 0.55f, infCy - infH * 1.45f, cx - infW * 1.15f, infCy - infH * 0.90f, cx - infW * 0.92f, infCy)
        cubicTo(cx - infW * 1.15f, infCy + infH * 0.90f, cx - infW * 0.55f, infCy + infH * 1.45f, cx, infCy)
    }
    drawPath(
        path = infPath,
        brush = Brush.horizontalGradient(InfinityColors.PrismaticRibbonColors, cx - infW, cx + infW),
        style = Stroke(width = p.strokePx * 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawLine(
        brush = Brush.horizontalGradient(listOf(p.primary, p.secondary)),
        start = Offset(cx - bw * 0.24f, cy + bh * 0.28f),
        end = Offset(cx + bw * 0.24f, cy + bh * 0.28f),
        strokeWidth = p.strokePx * 1.3f,
        cap = StrokeCap.Round
    )
}

internal fun DrawScope.drawAboutLibraryStatsArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    // 5-Color Cyberpunk Telemetry Bar Chart + Ascending Trend Line
    val chartW = u * 0.96f
    val chartH = u * 0.68f
    val cx0 = cx - chartW * 0.5f
    val cy0 = cy - chartH * 0.5f

    drawRoundRect(Brush.verticalGradient(listOf(p.shellTop, p.recess)), Offset(cx0, cy0), Size(chartW, chartH), CornerRadius(u * 0.08f))
    drawRoundRect(Brush.linearGradient(listOf(p.primary, p.secondary)), Offset(cx0, cy0), Size(chartW, chartH), CornerRadius(u * 0.08f), style = Stroke(p.strokePx * 1.1f))

    val barColors = InfinityColors.PrismaticRibbonColors
    val barFracs = listOf(0.36f, 0.58f, 0.46f, 0.78f, 0.68f)
    val barW = (chartW - u * 0.26f) / 6.2f
    val step = (chartW - u * 0.20f) / 5f
    val baseLineY = cy0 + chartH - u * 0.10f
    val maxBarH = chartH - u * 0.24f

    barColors.forEachIndexed { idx, col ->
        val bh = maxBarH * barFracs[idx]
        val bx = cx0 + u * 0.12f + idx * step
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(lerp(col, Color.White, 0.22f), col)),
            topLeft = Offset(bx, baseLineY - bh),
            size = Size(barW, bh),
            cornerRadius = CornerRadius(u * 0.025f)
        )
    }
    // Trend pulse line across tops
    val trend = Path().apply {
        moveTo(cx0 + u * 0.15f, baseLineY - maxBarH * 0.42f)
        lineTo(cx0 + u * 0.15f + step * 1.5f, baseLineY - maxBarH * 0.68f)
        lineTo(cx0 + u * 0.15f + step * 2.5f, baseLineY - maxBarH * 0.55f)
        lineTo(cx0 + u * 0.15f + step * 4.2f, baseLineY - maxBarH * 0.88f)
    }
    drawPath(trend, color = Color.White.copy(alpha = 0.88f), style = Stroke(p.strokePx * 1.25f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

internal fun DrawScope.drawAboutDeviceTelemetryArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    // Semi-circular Cyberpunk Hardware Speedometer / Thermal Gauge
    val gaugeR = u * 0.44f
    val gaugeCy = cy + u * 0.14f
    drawArc(
        color = p.shellTop,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(cx - gaugeR, gaugeCy - gaugeR),
        size = Size(gaugeR * 2f, gaugeR * 2f),
        style = Stroke(width = u * 0.11f, cap = StrokeCap.Round)
    )
    drawArc(
        brush = Brush.horizontalGradient(listOf(p.primary, p.secondary, InfinityColors.RaAccent, InfinityColors.RommAccent)),
        startAngle = 180f,
        sweepAngle = 148f,
        useCenter = false,
        topLeft = Offset(cx - gaugeR, gaugeCy - gaugeR),
        size = Size(gaugeR * 2f, gaugeR * 2f),
        style = Stroke(width = u * 0.095f, cap = StrokeCap.Round)
    )
    // Gauge ticks + needle
    for (deg in listOf(200.0, 235.0, 270.0, 305.0, 340.0)) {
        val rad = Math.toRadians(deg)
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = u * 0.018f,
            center = Offset(cx + (gaugeR * 0.72f * cos(rad)).toFloat(), gaugeCy + (gaugeR * 0.72f * sin(rad)).toFloat())
        )
    }
    val needleRad = Math.toRadians(315.0)
    drawLine(
        brush = Brush.linearGradient(listOf(Color.White, p.secondary)),
        start = Offset(cx, gaugeCy),
        end = Offset(cx + (gaugeR * 0.68f * cos(needleRad)).toFloat(), gaugeCy + (gaugeR * 0.68f * sin(needleRad)).toFloat()),
        strokeWidth = p.strokePx * 1.7f,
        cap = StrokeCap.Round
    )
    drawCircle(p.primary, u * 0.065f, Offset(cx, gaugeCy))
    drawCircle(Color.White, u * 0.030f, Offset(cx, gaugeCy))
}

internal fun DrawScope.drawAboutCrashLogsArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    // Diagnostic Scanner Ring + Stylized Bug Node + Health Pulse
    val r = u * 0.39f
    drawCircle(Brush.radialGradient(listOf(p.shellTop, p.recess), Offset(cx, cy), r), r, Offset(cx, cy))
    drawCircle(Brush.linearGradient(listOf(p.primary, InfinityColors.RaAccent, InfinityColors.RommAccent)), r, Offset(cx, cy), style = Stroke(p.strokePx * 1.3f))

    // Stylized Bug / Circuit Core inside radar
    val bodyW = u * 0.24f
    val bodyH = u * 0.30f
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(InfinityColors.RommAccent, InfinityColors.RaAccent)),
        topLeft = Offset(cx - bodyW * 0.5f, cy - bodyH * 0.35f),
        size = Size(bodyW, bodyH),
        cornerRadius = CornerRadius(bodyW * 0.5f)
    )
    // Antennae & 6 legs
    drawLine(InfinityColors.RaAccent, Offset(cx - bodyW * 0.25f, cy - bodyH * 0.35f), Offset(cx - bodyW * 0.55f, cy - bodyH * 0.62f), p.strokePx * 1.1f, StrokeCap.Round)
    drawLine(InfinityColors.RaAccent, Offset(cx + bodyW * 0.25f, cy - bodyH * 0.35f), Offset(cx + bodyW * 0.55f, cy - bodyH * 0.62f), p.strokePx * 1.1f, StrokeCap.Round)
    for (row in -1..1) {
        val ly = cy + row * u * 0.085f + u * 0.03f
        drawLine(p.secondary, Offset(cx - bodyW * 0.5f, ly), Offset(cx - bodyW * 0.92f, ly + row * u * 0.02f), p.strokePx * 1.0f, StrokeCap.Round)
        drawLine(p.secondary, Offset(cx + bodyW * 0.5f, ly), Offset(cx + bodyW * 0.92f, ly + row * u * 0.02f), p.strokePx * 1.0f, StrokeCap.Round)
    }
    // Check/Clear overlay dot
    drawCircle(p.primary, u * 0.07f, Offset(cx + r * 0.68f, cy - r * 0.68f))
}

internal fun DrawScope.drawDiagnosticsLogsArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val tw = u * 0.96f
    val th = u * 0.72f
    val tx = cx - tw * 0.5f
    val ty = cy - th * 0.5f
    drawRoundRect(Brush.verticalGradient(listOf(p.shellTop, p.recess)), Offset(tx, ty), Size(tw, th), CornerRadius(u * 0.07f))
    val dotY = ty + u * 0.095f
    drawCircle(InfinityColors.RommAccent, u * 0.024f, Offset(tx + u * 0.10f, dotY))
    drawCircle(InfinityColors.RaAccent, u * 0.024f, Offset(tx + u * 0.18f, dotY))
    drawCircle(p.primary, u * 0.024f, Offset(tx + u * 0.26f, dotY))
    drawLine(p.secondary.copy(alpha = 0.45f), Offset(tx, ty + u * 0.18f), Offset(tx + tw, ty + u * 0.18f), p.strokePx * 0.8f)

    val lineSpecs = listOf(
        Triple(0.32f, 0.72f, p.primary),
        Triple(0.49f, 0.56f, p.secondary),
        Triple(0.66f, 0.80f, InfinityColors.RaAccent),
        Triple(0.83f, 0.44f, p.tertiary)
    )
    lineSpecs.forEach { (yFrac, wFrac, col) ->
        val ly = ty + th * yFrac
        drawLine(col, Offset(tx + u * 0.11f, ly), Offset(tx + u * 0.11f + (tw - u * 0.22f) * wFrac, ly), p.strokePx * 1.4f, StrokeCap.Round)
    }
    drawRoundRect(Brush.linearGradient(listOf(p.highlight, p.primary, p.secondary)), Offset(tx, ty), Size(tw, th), CornerRadius(u * 0.07f), style = Stroke(p.strokePx * 1.1f))
}

internal fun DrawScope.drawAboutStorageHealthArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    // Sleek Vault / NVMe Storage Module with Emerald Heartbeat Pulse + Cyan Lock Ring
    val vw = u * 0.90f
    val vh = u * 0.54f
    val vx = cx - vw * 0.5f
    val vy = cy - vh * 0.52f
    drawRoundRect(Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)), Offset(vx, vy), Size(vw, vh), CornerRadius(u * 0.08f))
    drawRoundRect(Brush.linearGradient(listOf(p.primary, p.secondary, p.tertiary)), Offset(vx, vy), Size(vw, vh), CornerRadius(u * 0.08f), style = Stroke(p.strokePx * 1.2f))

    // Gold contacts along bottom edge
    for (i in 0..4) {
        val px = vx + u * 0.14f + i * u * 0.14f
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(InfinityColors.RaAccent, InfinityColors.RaSecondary)),
            topLeft = Offset(px, vy + vh - u * 0.03f),
            size = Size(u * 0.08f, u * 0.065f),
            cornerRadius = CornerRadius(u * 0.015f)
        )
    }

    // Heartbeat pulse across center of drive
    val pulseY = vy + vh * 0.50f
    val pulse = Path().apply {
        moveTo(vx + u * 0.10f, pulseY)
        lineTo(vx + vw * 0.34f, pulseY)
        lineTo(vx + vw * 0.44f, pulseY - vh * 0.28f)
        lineTo(vx + vw * 0.54f, pulseY + vh * 0.24f)
        lineTo(vx + vw * 0.64f, pulseY - vh * 0.16f)
        lineTo(vx + vw * 0.72f, pulseY)
        lineTo(vx + vw - u * 0.10f, pulseY)
    }
    drawPath(pulse, brush = Brush.horizontalGradient(listOf(p.primary, p.secondary)), style = Stroke(p.strokePx * 1.55f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawCircle(p.primary, u * 0.032f, Offset(vx + vw - u * 0.11f, vy + u * 0.11f))
}

internal fun DrawScope.drawMiniChip(cx: Float, cy: Float, chipSize: Float, p: SubArtPalette) {
    val left = cx - chipSize * 0.5f
    val top = cy - chipSize * 0.5f
    val pinLen = chipSize * 0.15f
    val pinStep = (chipSize * 0.64f) / 2f
    val pinStart = chipSize * 0.18f
    val pinBrush = Brush.linearGradient(listOf(p.primary, p.secondary))
    for (i in 0..2) {
        val off = pinStart + i * pinStep
        drawLine(pinBrush, Offset(left + off, top - pinLen), Offset(left + off, top), p.strokePx * 1.2f, StrokeCap.Round)
        drawLine(pinBrush, Offset(left + off, top + chipSize), Offset(left + off, top + chipSize + pinLen), p.strokePx * 1.2f, StrokeCap.Round)
        drawLine(pinBrush, Offset(left - pinLen, top + off), Offset(left, top + off), p.strokePx * 1.2f, StrokeCap.Round)
        drawLine(pinBrush, Offset(left + chipSize, top + off), Offset(left + chipSize + pinLen, top + off), p.strokePx * 1.2f, StrokeCap.Round)
    }
    drawRoundRect(Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)), Offset(left, top), Size(chipSize, chipSize), CornerRadius(chipSize * 0.12f))
    drawRoundRect(Brush.linearGradient(listOf(p.highlight, p.primary, p.tertiary)), Offset(left, top), Size(chipSize, chipSize), CornerRadius(chipSize * 0.12f), style = Stroke(p.strokePx * 1.05f))
    val dieS = chipSize * 0.50f
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.primary, p.secondary, p.tertiary)),
        topLeft = Offset(cx - dieS * 0.5f, cy - dieS * 0.5f),
        size = Size(dieS, dieS),
        cornerRadius = CornerRadius(chipSize * 0.07f)
    )
}

internal fun DrawScope.drawMiniSparkle(center: Offset, radius: Float, color: Color) {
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
