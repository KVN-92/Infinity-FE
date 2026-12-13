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
    val altShellTop: Color,
    val altShellBottom: Color,
    val tertiaryShellTop: Color,
    val tertiaryShellBottom: Color,
    val recess: Color,
    val rim: Color,
    val hollowTop: Color,
    val hollowBottom: Color,
    val monoLight: Color,
    val monoMid: Color,
    val strokePx: Float,
    val fillProgress: Float,
    val isFocused: Boolean
) {
    fun detailFillTop(vividColor: Color, lighten: Float = 0.22f): Color =
        lerp(hollowTop, lerp(vividColor, Color.White, lighten), fillProgress)

    fun detailFillBottom(vividColor: Color, darken: Float = 0.28f): Color =
        lerp(hollowBottom, lerp(vividColor, Color(0xFF070A12), darken), fillProgress)

    fun detailFillBrush(topColor: Color, bottomColor: Color = topColor): Brush =
        Brush.verticalGradient(
            listOf(
                detailFillTop(topColor),
                detailFillBottom(bottomColor)
            )
        )

    fun detailStroke(vividColor: Color, useMidMono: Boolean = false): Color =
        lerp(if (useMidMono) monoMid else monoLight, vividColor, fillProgress)
}

internal fun subcategoryColorTriad(subcategory: SettingsSubcategory): Triple<Color, Color, Color> = when (subcategory) {
    SettingsSubcategory.ROMM_ACCOUNT -> Triple(Color(0xFFA855F7), Color(0xFF6366F1), Color(0xFFC084FC))
    SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT -> Triple(Color(0xFFFACC15), Color(0xFFFB923C), Color(0xFFFDE047))
    SettingsSubcategory.CHILD_AND_GUEST_MODE -> Triple(Color(0xFF38BDF8), Color(0xFFA855F7), Color(0xFFFBBF24))
    else -> categoryColorTriad(SettingsCategory.parentOf(subcategory))
}

/**
 * Multi-tone calibrated Canvas illustrations for every Level 2 Settings subcategory card.
 *
 * - At `fillProgress = 0f`: crisp dimmed silver-grey monochrome outlines with hollow dark interiors.
 * - At `fillProgress = 1f`: rich shaded solid color fills across every object body paired with
 *   natural detail colors (gold pins/trophies, emerald Android, colored buttons/swatches).
 */
@Composable
fun SettingsSubcategoryIllustration(
    subcategory: SettingsSubcategory,
    accentColor: Color,
    isFocused: Boolean,
    modifier: Modifier = Modifier,
    secondaryColor: Color = Color.Unspecified,
    fillProgress: Float = 1f,
    isSingleScreenMode: Boolean = false
) {
    val fp = fillProgress.coerceIn(0f, 1f)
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

        val hollowTop = Color(0xFF080A11)
        val hollowBottom = Color(0xFF06080D)
        val monoLight = Color(0xFF9EA8BA).copy(alpha = 0.74f)
        val monoMid = Color(0xFF737D90).copy(alpha = 0.68f)
        val monoSoft = Color(0xFF596274).copy(alpha = 0.62f)

        val vividPrimaryTop = lerp(resolvedPrimary, Color.White, 0.20f)
        val vividPrimaryBot = lerp(resolvedSecondary, Color(0xFF080C18), 0.32f)
        val vividAltTop = lerp(resolvedSecondary, Color.White, 0.18f)
        val vividAltBot = lerp(resolvedPrimary, Color(0xFF080C18), 0.36f)
        val vividTertTop = lerp(defaultTertiary, Color.White, 0.18f)
        val vividTertBot = lerp(resolvedSecondary, Color(0xFF080C18), 0.36f)

        val p = SubArtPalette(
            primary = lerp(monoLight, resolvedPrimary, fp),
            secondary = lerp(monoMid, resolvedSecondary, fp),
            tertiary = lerp(monoSoft, defaultTertiary, fp),
            silverLight = lerp(monoLight, InfinityColors.BrushedSilverLight, fp),
            silverMid = lerp(monoMid, InfinityColors.BrushedSilverMid, fp),
            highlight = lerp(monoLight, Color.White.copy(alpha = 0.92f), fp),
            shellTop = lerp(hollowTop, vividPrimaryTop, fp),
            shellBottom = lerp(hollowBottom, vividPrimaryBot, fp),
            altShellTop = lerp(hollowTop, vividAltTop, fp),
            altShellBottom = lerp(hollowBottom, vividAltBot, fp),
            tertiaryShellTop = lerp(hollowTop, vividTertTop, fp),
            tertiaryShellBottom = lerp(hollowBottom, vividTertBot, fp),
            recess = Color(0xFF06080E),
            rim = lerp(monoMid, lerp(Color.White, resolvedPrimary, 0.55f), fp),
            hollowTop = hollowTop,
            hollowBottom = hollowBottom,
            monoLight = monoLight,
            monoMid = monoMid,
            strokePx = (unit * 0.024f).coerceIn(1.2f, 2.25f),
            fillProgress = fp,
            isFocused = isFocused
        )

        if (fp > 0.02f) {
            val auraBoost = if (isFocused) 0.24f else 0.16f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        resolvedPrimary.copy(alpha = auraBoost * fp),
                        resolvedSecondary.copy(alpha = (auraBoost * 0.48f) * fp),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = unit * 0.78f
                ),
                radius = unit * 0.78f,
                center = Offset(cx, cy)
            )
        }

        when (subcategory) {
            SettingsSubcategory.STORAGE_AND_FOLDERS -> drawStorageFoldersArt(cx, cy, unit, p)
            SettingsSubcategory.PLATFORM_FOLDERS -> drawPlatformFoldersArt(cx, cy, unit, p)
            SettingsSubcategory.LIBRARY_SCANNING -> drawLibraryScanningArt(cx, cy, unit, p)
            SettingsSubcategory.BACKUP_AND_RESTORE -> drawBackupRestoreArt(cx, cy, unit, p)
            SettingsSubcategory.DISPLAY_MODE -> drawDisplayModeArt(cx, cy, unit, p, isSingleScreenMode = isSingleScreenMode)
            SettingsSubcategory.IN_GAME_COMPANION -> drawInGameCompanionArt(cx, cy, unit, p)
            SettingsSubcategory.SECONDARY_BOTTOM_DOCK -> drawBottomDockArt(cx, cy, unit, p)
            SettingsSubcategory.ROMM_ACCOUNT -> drawRommServerArt(cx, cy, unit, p)
            SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT -> drawRetroAchievementsArt(cx, cy, unit, p)
            SettingsSubcategory.ARTWORK_SCRAPERS -> drawScraperKeysArt(cx, cy, unit, p)
            SettingsSubcategory.ARTWORK_AND_SCRAPING -> drawArtworkScrapingArt(cx, cy, unit, p)
            SettingsSubcategory.EMULATOR_AUTO_SETUP -> drawEmulatorAutoSetupArt(cx, cy, unit, p)
            SettingsSubcategory.MANAGE_ALL_EMULATORS -> drawManageEmulatorsArt(cx, cy, unit, p)
            SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS -> drawAndroidGamesArt(cx, cy, unit, p)
            SettingsSubcategory.SYSTEM_PERMISSIONS -> drawPermissionsShieldArt(cx, cy, unit, p)
            SettingsSubcategory.CONTROLLER_MAPPING -> drawControllerMappingArt(cx, cy, unit, p)
            SettingsSubcategory.ANALOG_SENSITIVITY -> drawAnalogSensitivityArt(cx, cy, unit, p)
            SettingsSubcategory.APPEARANCE_AND_THEME -> drawAppearanceThemeArt(cx, cy, unit, p)
            SettingsSubcategory.CHILD_AND_GUEST_MODE -> drawChildAndGuestModeArt(cx, cy, unit, p)
            SettingsSubcategory.SETUP_WIZARD_RESET -> drawSetupWizardResetArt(cx, cy, unit, p)
            SettingsSubcategory.ABOUT_OVERVIEW -> drawAboutAppVersionArt(cx, cy, unit, p)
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
        borderBrush = Brush.linearGradient(listOf(p.highlight, p.primary, p.secondary)),
        strokePx = p.strokePx * 1.05f
    )
    drawLine(
        brush = Brush.horizontalGradient(listOf(p.highlight, p.tertiary)),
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
    drawRoundRect(Color.Black.copy(alpha = 0.48f), Offset(sdX - u * 0.02f, sdY + u * 0.03f), Size(sdW + u * 0.02f, sdH), CornerRadius(u * 0.04f))
    drawPath(sdPath, Brush.verticalGradient(listOf(p.altShellTop, p.altShellBottom), sdY, sdY + sdH))
    for (i in 0..3) {
        val pinTl = Offset(sdX + u * 0.055f + i * (sdW * 0.16f), sdY + u * 0.05f)
        val pinSz = Size(sdW * 0.095f, sdH * 0.18f)
        drawRoundRect(
            brush = p.detailFillBrush(NaturalGoldTop, NaturalGoldBottom),
            topLeft = pinTl,
            size = pinSz,
            cornerRadius = CornerRadius(u * 0.015f)
        )
        drawRoundRect(
            color = p.detailStroke(NaturalGoldMid, useMidMono = true),
            topLeft = pinTl,
            size = pinSz,
            cornerRadius = CornerRadius(u * 0.015f),
            style = Stroke(width = p.strokePx * 0.55f)
        )
    }
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(p.tertiaryShellTop, p.shellTop)),
        topLeft = Offset(sdX + u * 0.055f, sdY + sdH * 0.52f),
        size = Size(sdW - u * 0.11f, sdH * 0.34f),
        cornerRadius = CornerRadius(u * 0.025f)
    )
    drawRoundRect(
        color = p.highlight.copy(alpha = 0.7f),
        topLeft = Offset(sdX + u * 0.055f, sdY + sdH * 0.52f),
        size = Size(sdW - u * 0.11f, sdH * 0.34f),
        cornerRadius = CornerRadius(u * 0.025f),
        style = Stroke(width = p.strokePx * 0.65f)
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
        borderBrush = Brush.linearGradient(listOf(p.highlight, p.primary, p.tertiary)),
        strokePx = p.strokePx
    )

    val cardW = u * 0.62f
    val cardH = u * 0.54f
    val ax = cx - u * 0.06f
    val ay = cy - u * 0.10f
    drawRoundRect(Color.Black.copy(alpha = 0.46f), Offset(ax - u * 0.02f, ay + u * 0.03f), Size(cardW, cardH), CornerRadius(u * 0.06f))
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.altShellTop, p.altShellBottom), Offset(ax, ay), Offset(ax + cardW, ay + cardH)),
        topLeft = Offset(ax, ay),
        size = Size(cardW, cardH),
        cornerRadius = CornerRadius(u * 0.06f)
    )
    val sunC = Offset(ax + cardW * 0.72f, ay + cardH * 0.30f)
    drawCircle(
        brush = p.detailFillBrush(NaturalGoldTop, NaturalGoldBottom),
        radius = cardW * 0.13f,
        center = sunC
    )
    drawCircle(p.detailStroke(NaturalGoldMid), cardW * 0.13f, sunC, style = Stroke(p.strokePx * 0.7f))
    val mtn = Path().apply {
        moveTo(ax + cardW * 0.10f, ay + cardH * 0.84f)
        lineTo(ax + cardW * 0.38f, ay + cardH * 0.44f)
        lineTo(ax + cardW * 0.58f, ay + cardH * 0.66f)
        lineTo(ax + cardW * 0.76f, ay + cardH * 0.52f)
        lineTo(ax + cardW * 0.90f, ay + cardH * 0.84f)
        close()
    }
    drawPath(mtn, brush = Brush.verticalGradient(listOf(p.tertiaryShellTop, p.shellBottom)))
    drawPath(mtn, color = p.highlight, style = Stroke(p.strokePx * 0.75f, join = StrokeJoin.Round))
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.highlight, p.secondary, p.tertiary)),
        topLeft = Offset(ax, ay),
        size = Size(cardW, cardH),
        cornerRadius = CornerRadius(u * 0.06f),
        style = Stroke(width = p.strokePx * 1.15f)
    )
}

internal fun DrawScope.drawPlatformFoldersArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val fills = listOf(
        p.tertiaryShellTop to p.tertiaryShellBottom,
        p.altShellTop to p.altShellBottom,
        p.shellTop to p.shellBottom
    )
    val borders = listOf(p.tertiary, p.secondary, p.primary)
    val fw = u * 0.72f
    val fh = u * 0.50f
    fills.forEachIndexed { idx, (topCol, botCol) ->
        val borderCol = borders[idx]
        val shiftX = (idx - 1) * u * 0.18f
        val shiftY = (idx - 1) * u * 0.12f
        val left = cx - fw * 0.5f + shiftX
        val top = cy - fh * 0.45f + shiftY
        drawFolderBody(
            left = left, top = top, w = fw, h = fh,
            fillTop = topCol,
            fillBottom = botCol,
            borderBrush = Brush.linearGradient(listOf(p.highlight, borderCol)),
            strokePx = p.strokePx * 1.05f
        )
        val badgeTl = Offset(left + fw * 0.14f, top + fh * 0.42f)
        val badgeSz = Size(fw * 0.34f, fh * 0.24f)
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(p.altShellTop, p.tertiaryShellTop)),
            topLeft = badgeTl,
            size = badgeSz,
            cornerRadius = CornerRadius(u * 0.025f)
        )
        drawRoundRect(
            color = p.highlight.copy(alpha = 0.75f),
            topLeft = badgeTl,
            size = badgeSz,
            cornerRadius = CornerRadius(u * 0.025f),
            style = Stroke(width = p.strokePx * 0.7f)
        )
        drawLine(
            color = p.highlight.copy(alpha = 0.8f),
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
        brush = Brush.linearGradient(listOf(p.highlight, p.primary, p.secondary)),
        topLeft = Offset(cardX, cardY),
        size = Size(cardW, cardH),
        cornerRadius = CornerRadius(u * 0.05f),
        style = Stroke(width = p.strokePx)
    )
    val rowCols = listOf(p.highlight, p.silverLight, p.tertiary)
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
        brush = Brush.linearGradient(listOf(p.detailStroke(NaturalGoldTop), p.detailStroke(NaturalGoldBottom, useMidMono = true))),
        start = Offset(lensCx + lensR * 0.68f, lensCy + lensR * 0.68f),
        end = Offset(lensCx + lensR * 1.38f, lensCy + lensR * 1.38f),
        strokeWidth = p.strokePx * 3.0f,
        cap = StrokeCap.Round
    )
    drawCircle(
        brush = Brush.radialGradient(
            listOf(
                lerp(p.hollowTop, p.tertiaryShellTop.copy(alpha = 0.72f), p.fillProgress),
                lerp(p.hollowBottom, p.altShellBottom.copy(alpha = 0.88f), p.fillProgress)
            ),
            Offset(lensCx, lensCy),
            lensR
        ),
        radius = lensR,
        center = Offset(lensCx, lensCy)
    )
    drawArc(
        color = p.highlight,
        startAngle = -55f,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = Offset(lensCx - lensR * 0.62f, lensCy - lensR * 0.62f),
        size = Size(lensR * 1.24f, lensR * 1.24f),
        style = Stroke(width = p.strokePx * 1.25f, cap = StrokeCap.Round)
    )
    drawCircle(p.detailFillTop(NaturalGoldMid), u * 0.052f, Offset(lensCx, lensCy))
    drawCircle(p.detailStroke(NaturalGoldMid), u * 0.052f, Offset(lensCx, lensCy), style = Stroke(p.strokePx * 0.7f))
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
        brush = Brush.horizontalGradient(listOf(p.highlight, p.primary, p.secondary)),
        style = Stroke(width = p.strokePx * 1.45f, join = StrokeJoin.Round)
    )

    val irisR = u * 0.22f
    drawCircle(
        brush = Brush.radialGradient(listOf(p.tertiaryShellTop, p.altShellBottom), Offset(cx, cy), irisR),
        radius = irisR,
        center = Offset(cx, cy)
    )
    drawCircle(p.recess, irisR * 0.44f, Offset(cx, cy))
    drawCircle(p.highlight, irisR * 0.18f, Offset(cx - irisR * 0.30f, cy - irisR * 0.30f))
    drawCircle(p.highlight, irisR, Offset(cx, cy), style = Stroke(width = p.strokePx))

    drawMiniSparkle(Offset(cx + u * 0.44f, cy - u * 0.26f), u * 0.08f, p.detailStroke(NaturalGoldMid), p.fillProgress)
}

internal fun DrawScope.drawBackupRestoreArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val boxW = u * 0.62f
    val boxH = u * 0.52f
    val bx = cx - boxW * 0.5f
    val by = cy - boxH * 0.46f
    drawRoundRect(Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)), Offset(bx, by), Size(boxW, boxH), CornerRadius(u * 0.07f))
    drawLine(p.highlight.copy(alpha = 0.78f), Offset(bx + u * 0.04f, by + boxH * 0.30f), Offset(bx + boxW - u * 0.04f, by + boxH * 0.30f), p.strokePx)
    val claspTl = Offset(cx - u * 0.10f, by + boxH * 0.22f)
    val claspSz = Size(u * 0.20f, u * 0.13f)
    drawRoundRect(
        brush = p.detailFillBrush(NaturalGoldTop, NaturalGoldBottom),
        topLeft = claspTl,
        size = claspSz,
        cornerRadius = CornerRadius(u * 0.03f)
    )
    drawRoundRect(
        color = p.detailStroke(NaturalGoldMid),
        topLeft = claspTl,
        size = claspSz,
        cornerRadius = CornerRadius(u * 0.03f),
        style = Stroke(width = p.strokePx * 0.7f)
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
    drawCircle(p.detailFillTop(NaturalGoldMid), u * 0.046f, Offset(cx + orbitR * 0.82f, cy - orbitR * 0.42f))
    drawCircle(p.detailStroke(NaturalGoldMid), u * 0.046f, Offset(cx + orbitR * 0.82f, cy - orbitR * 0.42f), style = Stroke(p.strokePx * 0.65f))
    drawCircle(p.detailFillTop(NaturalCyan), u * 0.046f, Offset(cx - orbitR * 0.82f, cy + orbitR * 0.42f))
    drawCircle(p.detailStroke(NaturalCyan), u * 0.046f, Offset(cx - orbitR * 0.82f, cy + orbitR * 0.42f), style = Stroke(p.strokePx * 0.65f))
}

// ---------------------------------------------------------------------------
// 2. DISPLAY & DUAL-SCREEN (AYN THOR vs. AYN ODIN 3 REACTIVE ART)
// ---------------------------------------------------------------------------

internal fun DrawScope.drawDisplayModeArt(
    cx: Float,
    cy: Float,
    u: Float,
    p: SubArtPalette,
    isSingleScreenMode: Boolean = false
) {
    val screensLit = p.fillProgress > 0.35f
    val factoryKey = if (isSingleScreenMode) "android_odin3" else "android"
    val factory = resolveFactoryHardwareColors(factoryKey, NaturalCyan)
    val hwPalette = Hardware3DPalette(
        shellTop = lerp(factory.shellTop, p.shellTop, 0.28f),
        shellFront = lerp(factory.shellFront, p.shellBottom, 0.25f),
        shellSide = factory.shellSide,
        trimLight = factory.trimLight,
        trimDark = factory.trimDark,
        recess = p.recess,
        outline = p.rim,
        specular = p.highlight,
        primaryAccent = NaturalCyan,
        secondaryAccent = p.primary,
        ledColor = NaturalCyan,
        screenTop = factory.screenTop,
        screenBottom = factory.screenBottom,
        screenGlow = NaturalCyan,
        strokePx = p.strokePx,
        isFocused = p.isFocused
    )
    val unit = u * 1.12f
    val ox = cx - unit * 0.50f
    val oy = cy - unit * 0.50f
    if (isSingleScreenMode) {
        drawAynOdin3StraightOn(
            ox = ox,
            oy = oy,
            u = unit,
            p = hwPalette,
            screensLit = screensLit,
            showScreenLayoutPreview = true,
            fillProgress = p.fillProgress
        )
    } else {
        drawAynThorStraightOn(
            ox = ox,
            oy = oy,
            u = unit,
            p = hwPalette,
            screensLit = screensLit,
            showScreenLayoutPreview = true,
            fillProgress = p.fillProgress
        )
    }
}

internal fun DrawScope.drawScreenSwapArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val topW = u * 0.78f
    val topH = u * 0.34f
    val topX = cx - topW * 0.56f
    val topY = cy - u * 0.44f
    drawRoundRect(Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)), Offset(topX, topY), Size(topW, topH), CornerRadius(u * 0.05f))
    drawRoundRect(p.primary, Offset(topX, topY), Size(topW, topH), CornerRadius(u * 0.05f), style = Stroke(p.strokePx * 1.15f))

    val botW = u * 0.62f
    val botH = u * 0.34f
    val botX = cx - botW * 0.44f
    val botY = cy + u * 0.10f
    drawRoundRect(Brush.verticalGradient(listOf(p.altShellTop, p.altShellBottom)), Offset(botX, botY), Size(botW, botH), CornerRadius(u * 0.05f))
    drawRoundRect(p.tertiary, Offset(botX, botY), Size(botW, botH), CornerRadius(u * 0.05f), style = Stroke(p.strokePx * 1.15f))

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
    drawPath(playPath, brush = p.detailFillBrush(NaturalEmeraldTop, NaturalEmeraldBottom))
    drawPath(playPath, color = p.detailStroke(NaturalEmeraldTop), style = Stroke(p.strokePx * 0.85f, join = StrokeJoin.Round))
    drawRoundRect(p.highlight, Offset(topX, topY), Size(topW, topH), CornerRadius(u * 0.055f), style = Stroke(p.strokePx))

    val botW = u * 0.72f
    val botH = u * 0.36f
    val botX = cx - botW * 0.5f
    val botY = cy + u * 0.08f
    drawRoundRect(Brush.verticalGradient(listOf(p.altShellTop, p.altShellBottom)), Offset(botX, botY), Size(botW, botH), CornerRadius(u * 0.05f))
    drawRoundRect(Brush.linearGradient(listOf(p.highlight, p.primary, p.tertiary)), Offset(botX, botY), Size(botW, botH), CornerRadius(u * 0.05f), style = Stroke(p.strokePx * 1.1f))
    val barCols = listOf(NaturalCyan, NaturalEmeraldTop, NaturalViolet)
    for (i in 0..2) {
        val barH = botH * (0.34f + (i % 2) * 0.24f)
        val tl = Offset(botX + u * 0.10f + i * u * 0.11f, botY + botH - u * 0.06f - barH)
        val sz = Size(u * 0.065f, barH)
        drawRoundRect(
            brush = p.detailFillBrush(barCols[i], barCols[i]),
            topLeft = tl,
            size = sz,
            cornerRadius = CornerRadius(u * 0.02f)
        )
        drawRoundRect(
            color = p.detailStroke(barCols[i], useMidMono = true),
            topLeft = tl,
            size = sz,
            cornerRadius = CornerRadius(u * 0.02f),
            style = Stroke(p.strokePx * 0.55f)
        )
    }
    val moonC = Offset(botX + botW - u * 0.15f, botY + botH * 0.5f)
    drawCircle(p.detailFillTop(NaturalGoldMid), u * 0.085f, moonC)
    drawCircle(p.detailStroke(NaturalGoldMid), u * 0.085f, moonC, style = Stroke(p.strokePx * 0.75f))
}

internal fun DrawScope.drawOledProtectionArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val panelW = u * 0.96f
    val panelH = u * 0.68f
    val px = cx - panelW * 0.5f
    val py = cy - panelH * 0.5f

    drawRoundRect(Brush.verticalGradient(listOf(p.altShellBottom, p.recess)), Offset(px, py), Size(panelW, panelH), CornerRadius(u * 0.08f))
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.highlight, p.primary, p.secondary)),
        topLeft = Offset(px, py),
        size = Size(panelW, panelH),
        cornerRadius = CornerRadius(u * 0.08f),
        style = Stroke(width = p.strokePx * 1.2f)
    )

    val moonCenter = Offset(cx - u * 0.04f, cy)
    val moonR = u * 0.21f
    drawCircle(
        brush = p.detailFillBrush(NaturalGoldTop, NaturalGoldBottom),
        radius = moonR,
        center = moonCenter
    )
    drawCircle(p.detailStroke(NaturalGoldMid), moonR, moonCenter, style = Stroke(p.strokePx * 0.8f))
    drawCircle(p.recess, moonR * 0.78f, Offset(moonCenter.x + u * 0.10f, moonCenter.y - u * 0.06f))
    drawMiniSparkle(Offset(cx + u * 0.24f, cy - u * 0.14f), u * 0.08f, p.detailStroke(NaturalGoldMid), p.fillProgress)
    drawMiniSparkle(Offset(cx + u * 0.18f, cy + u * 0.16f), u * 0.055f, p.tertiary, p.fillProgress)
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
    drawPath(chevPath, color = p.highlight, style = Stroke(p.strokePx * 1.3f, cap = StrokeCap.Round, join = StrokeJoin.Round))

    drawRoundRect(Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)), Offset(dx, dy), Size(dockW, dockH), CornerRadius(dockH * 0.45f))
    drawRoundRect(Brush.linearGradient(listOf(p.highlight, p.primary, p.secondary)), Offset(dx, dy), Size(dockW, dockH), CornerRadius(dockH * 0.45f), style = Stroke(p.strokePx * 1.15f))

    val tileColors = listOf(
        NaturalCyan,
        NaturalEmeraldTop,
        NaturalRose,
        NaturalGoldMid
    )
    val tileSize = dockH * 0.58f
    val step = (dockW - u * 0.18f) / 5f
    val ty = dy + (dockH - tileSize) * 0.5f
    tileColors.forEachIndexed { i, col ->
        val tx = dx + u * 0.10f + i * step
        drawRoundRect(
            brush = p.detailFillBrush(col, col),
            topLeft = Offset(tx, ty),
            size = Size(tileSize, tileSize),
            cornerRadius = CornerRadius(tileSize * 0.28f)
        )
        drawRoundRect(
            color = p.detailStroke(col),
            topLeft = Offset(tx, ty),
            size = Size(tileSize, tileSize),
            cornerRadius = CornerRadius(tileSize * 0.28f),
            style = Stroke(p.strokePx * 0.65f)
        )
    }
    val gx = dx + u * 0.10f + 4 * step
    val dotS = tileSize * 0.36f
    val dotGap = tileSize * 0.16f
    for (r in 0..1) {
        for (c in 0..1) {
            drawRoundRect(
                color = p.highlight,
                topLeft = Offset(gx + u * 0.01f + c * (dotS + dotGap), ty + u * 0.01f + r * (dotS + dotGap)),
                size = Size(dotS, dotS),
                cornerRadius = CornerRadius(dotS * 0.25f)
            )
        }
    }
}

internal fun DrawScope.drawDisplayDiagnosticsArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val monW = u * 1.00f
    val monH = u * 0.64f
    val mx = cx - monW * 0.5f
    val my = cy - monH * 0.54f
    drawRoundRect(Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)), Offset(mx, my), Size(monW, monH), CornerRadius(u * 0.07f))
    drawRoundRect(Brush.verticalGradient(listOf(p.altShellBottom, p.recess)), Offset(mx + u * 0.06f, my + u * 0.06f), Size(monW - u * 0.12f, monH - u * 0.12f), CornerRadius(u * 0.04f))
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
        brush = Brush.horizontalGradient(listOf(p.highlight, p.detailStroke(NaturalEmeraldTop), p.tertiary)),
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

    val fills = listOf(
        p.shellTop to p.shellBottom,
        p.altShellTop to p.altShellBottom,
        p.tertiaryShellTop to p.tertiaryShellBottom
    )
    val ledVivid = listOf(NaturalCyan, NaturalEmeraldTop, NaturalGoldMid)
    for (i in 0..2) {
        val by = startY + i * (bladeH + gap)
        val (fTop, fBot) = fills[i]
        drawRoundRect(Brush.verticalGradient(listOf(fTop, fBot)), Offset(left, by), Size(bladeW, bladeH), CornerRadius(u * 0.045f))
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(p.highlight, p.primary)),
            topLeft = Offset(left, by),
            size = Size(bladeW, bladeH),
            cornerRadius = CornerRadius(u * 0.045f),
            style = Stroke(width = p.strokePx)
        )
        val ledPos = Offset(left + u * 0.09f, by + bladeH * 0.5f)
        drawCircle(p.detailFillTop(ledVivid[i]), u * 0.030f, ledPos)
        drawCircle(p.detailStroke(ledVivid[i]), u * 0.030f, ledPos, style = Stroke(p.strokePx * 0.55f))
        val led2Pos = Offset(left + u * 0.17f, by + bladeH * 0.5f)
        drawCircle(p.detailFillTop(NaturalEmeraldTop), u * 0.022f, led2Pos)
        drawCircle(p.detailStroke(NaturalEmeraldTop), u * 0.022f, led2Pos, style = Stroke(p.strokePx * 0.5f))
        drawLine(
            color = p.highlight.copy(alpha = 0.80f),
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
        brush = Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)),
        topLeft = Offset(cloudCx - cw * 0.5f, cloudCy - ch * 0.5f),
        size = Size(cw, ch),
        cornerRadius = CornerRadius(ch * 0.5f)
    )
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(p.highlight, p.primary)),
        topLeft = Offset(cloudCx - cw * 0.5f, cloudCy - ch * 0.5f),
        size = Size(cw, ch),
        cornerRadius = CornerRadius(ch * 0.5f),
        style = Stroke(p.strokePx * 1.1f)
    )

    val orbitR = u * 0.38f
    drawArc(p.tertiary, -35f, 115f, false, Offset(cx - orbitR, cy - orbitR), Size(orbitR * 2f, orbitR * 2f), style = Stroke(p.strokePx * 1.45f, cap = StrokeCap.Round))
    drawArc(p.primary, 145f, 115f, false, Offset(cx - orbitR, cy - orbitR), Size(orbitR * 2f, orbitR * 2f), style = Stroke(p.strokePx * 1.45f, cap = StrokeCap.Round))

    val cartW = u * 0.38f
    val cartH = u * 0.44f
    val cartX = cx + u * 0.08f
    val cartY = cy - u * 0.02f
    drawRoundRect(Brush.verticalGradient(listOf(p.altShellTop, p.altShellBottom)), Offset(cartX, cartY), Size(cartW, cartH), CornerRadius(u * 0.045f))
    drawRoundRect(Brush.linearGradient(listOf(p.tertiaryShellTop, p.shellTop)), Offset(cartX + u * 0.06f, cartY + u * 0.08f), Size(cartW - u * 0.12f, cartH * 0.52f), CornerRadius(u * 0.025f))
    drawRoundRect(p.highlight, Offset(cartX, cartY), Size(cartW, cartH), CornerRadius(u * 0.045f), style = Stroke(p.strokePx * 1.05f))
    drawMiniSparkle(Offset(cx + u * 0.44f, cy - u * 0.28f), u * 0.085f, p.detailStroke(NaturalGoldMid), p.fillProgress)
}

internal fun DrawScope.drawRetroAchievementsArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val cupW = u * 0.54f
    val cupH = u * 0.40f
    val cupTop = cy - u * 0.36f
    val goldStroke = Brush.verticalGradient(
        colors = listOf(
            p.detailStroke(NaturalGoldTop),
            p.detailStroke(NaturalGoldMid),
            p.detailStroke(NaturalGoldBottom, useMidMono = true)
        ),
        startY = cupTop,
        endY = cy + u * 0.40f
    )
    drawArc(goldStroke, 90f, 180f, false, Offset(cx - cupW * 0.78f, cupTop + cupH * 0.10f), Size(cupW * 0.40f, cupH * 0.62f), style = Stroke(p.strokePx * 1.4f, cap = StrokeCap.Round))
    drawArc(goldStroke, -90f, 180f, false, Offset(cx + cupW * 0.38f, cupTop + cupH * 0.10f), Size(cupW * 0.40f, cupH * 0.62f), style = Stroke(p.strokePx * 1.4f, cap = StrokeCap.Round))
    val cupPath = Path().apply {
        moveTo(cx - cupW * 0.5f, cupTop)
        lineTo(cx + cupW * 0.5f, cupTop)
        lineTo(cx + cupW * 0.36f, cupTop + cupH * 0.75f)
        cubicTo(cx + cupW * 0.24f, cupTop + cupH, cx - cupW * 0.24f, cupTop + cupH, cx - cupW * 0.36f, cupTop + cupH * 0.75f)
        close()
    }
    drawPath(cupPath, brush = p.detailFillBrush(NaturalGoldTop, NaturalGoldBottom))
    drawPath(cupPath, brush = goldStroke, style = Stroke(p.strokePx * 1.05f, join = StrokeJoin.Round))
    drawLine(goldStroke, Offset(cx, cupTop + cupH * 0.94f), Offset(cx, cupTop + cupH * 1.48f), p.strokePx * 2.5f, StrokeCap.Round)
    val baseTl = Offset(cx - cupW * 0.40f, cupTop + cupH * 1.44f)
    val baseSz = Size(cupW * 0.80f, u * 0.10f)
    drawRoundRect(
        brush = p.detailFillBrush(NaturalGoldMid, NaturalGoldBottom),
        topLeft = baseTl,
        size = baseSz,
        cornerRadius = CornerRadius(u * 0.035f)
    )
    drawRoundRect(
        brush = goldStroke,
        topLeft = baseTl,
        size = baseSz,
        cornerRadius = CornerRadius(u * 0.035f),
        style = Stroke(p.strokePx * 0.85f)
    )
    drawMiniSparkle(Offset(cx + u * 0.38f, cy - u * 0.30f), u * 0.11f, p.detailStroke(NaturalGoldTop), p.fillProgress)
    drawMiniSparkle(Offset(cx - u * 0.40f, cy + u * 0.16f), u * 0.085f, p.tertiary, p.fillProgress)
}

internal fun DrawScope.drawScraperKeysArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val cardW = u * 0.58f
    val cardH = u * 0.48f
    val bx = cx - u * 0.48f
    val by = cy - u * 0.34f
    drawRoundRect(Brush.linearGradient(listOf(p.shellTop, p.shellBottom)), Offset(bx, by), Size(cardW, cardH), CornerRadius(u * 0.06f))
    drawRoundRect(Brush.linearGradient(listOf(p.highlight, p.primary, p.tertiary)), Offset(bx, by), Size(cardW, cardH), CornerRadius(u * 0.06f), style = Stroke(p.strokePx * 1.05f))
    val sunC = Offset(bx + cardW * 0.28f, by + cardH * 0.34f)
    drawCircle(p.detailFillTop(NaturalGoldMid), u * 0.06f, sunC)
    drawCircle(p.detailStroke(NaturalGoldMid), u * 0.06f, sunC, style = Stroke(p.strokePx * 0.65f))
    drawLine(p.highlight, Offset(bx + cardW * 0.14f, by + cardH * 0.72f), Offset(bx + cardW * 0.74f, by + cardH * 0.72f), p.strokePx * 1.1f, StrokeCap.Round)

    val keyCx = cx + u * 0.02f
    val keyCy = cy + u * 0.12f
    val bowR = u * 0.18f
    drawCircle(p.detailFillBrush(NaturalGoldTop, NaturalGoldBottom), bowR, Offset(keyCx, keyCy))
    drawCircle(p.recess, bowR * 0.46f, Offset(keyCx, keyCy))
    val keyStroke = Brush.linearGradient(listOf(p.detailStroke(NaturalGoldTop), p.detailStroke(NaturalGoldBottom, useMidMono = true)))
    drawCircle(keyStroke, bowR, Offset(keyCx, keyCy), style = Stroke(p.strokePx * 1.35f))
    drawLine(keyStroke, Offset(keyCx + bowR, keyCy), Offset(keyCx + bowR + u * 0.36f, keyCy), p.strokePx * 2.1f, StrokeCap.Round)
    drawLine(keyStroke, Offset(keyCx + bowR + u * 0.18f, keyCy), Offset(keyCx + bowR + u * 0.18f, keyCy + u * 0.12f), p.strokePx * 1.8f, StrokeCap.Round)
    drawLine(keyStroke, Offset(keyCx + bowR + u * 0.30f, keyCy), Offset(keyCx + bowR + u * 0.30f, keyCy + u * 0.15f), p.strokePx * 1.8f, StrokeCap.Round)
}

internal fun DrawScope.drawSteamGridDbArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val bw = u * 1.04f
    val bh = u * 0.56f
    val bx = cx - bw * 0.5f
    val by = cy - bh * 0.5f
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.shellTop, p.shellBottom)),
        topLeft = Offset(bx, by),
        size = Size(bw, bh),
        cornerRadius = CornerRadius(u * 0.065f)
    )
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(p.highlight, p.primary, p.tertiary)),
        topLeft = Offset(bx, by),
        size = Size(bw, bh),
        cornerRadius = CornerRadius(u * 0.065f),
        style = Stroke(width = p.strokePx * 1.2f)
    )
    drawLine(p.highlight.copy(alpha = 0.40f), Offset(bx + bw * 0.34f, by + u * 0.04f), Offset(bx + bw * 0.34f, by + bh - u * 0.04f), p.strokePx * 0.8f)
    drawLine(p.highlight.copy(alpha = 0.40f), Offset(bx + bw * 0.68f, by + u * 0.04f), Offset(bx + bw * 0.68f, by + bh - u * 0.04f), p.strokePx * 0.8f)

    val ribbonTl = Offset(bx + u * 0.12f, cy - u * 0.07f)
    val ribbonSz = Size(bw - u * 0.24f, u * 0.14f)
    drawRoundRect(
        brush = p.detailFillBrush(NaturalGoldTop, NaturalGoldBottom),
        topLeft = ribbonTl,
        size = ribbonSz,
        cornerRadius = CornerRadius(u * 0.04f)
    )
    drawRoundRect(
        color = p.detailStroke(NaturalGoldMid),
        topLeft = ribbonTl,
        size = ribbonSz,
        cornerRadius = CornerRadius(u * 0.04f),
        style = Stroke(p.strokePx * 0.75f)
    )
    drawMiniSparkle(Offset(bx + bw - u * 0.12f, by + u * 0.10f), u * 0.08f, p.detailStroke(NaturalGoldMid), p.fillProgress)
}

internal fun DrawScope.drawArtworkScrapingArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val cardW = u * 0.56f
    val cardH = u * 0.72f
    rotate(degrees = -10f, pivot = Offset(cx - u * 0.14f, cy)) {
        val bx = cx - cardW * 0.68f
        val by = cy - cardH * 0.48f
        drawRoundRect(Brush.verticalGradient(listOf(p.tertiaryShellTop, p.tertiaryShellBottom)), Offset(bx, by), Size(cardW, cardH), CornerRadius(u * 0.06f))
        drawRoundRect(p.tertiary, Offset(bx, by), Size(cardW, cardH), CornerRadius(u * 0.06f), style = Stroke(p.strokePx * 0.95f))
    }

    val fx = cx - cardW * 0.36f
    val fy = cy - cardH * 0.44f
    drawRoundRect(Color.Black.copy(alpha = 0.48f), Offset(fx - u * 0.02f, fy + u * 0.03f), Size(cardW, cardH), CornerRadius(u * 0.06f))
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.shellTop, p.altShellBottom), Offset(fx, fy), Offset(fx + cardW, fy + cardH)),
        topLeft = Offset(fx, fy),
        size = Size(cardW, cardH),
        cornerRadius = CornerRadius(u * 0.06f)
    )
    val sunC = Offset(fx + cardW * 0.70f, fy + cardH * 0.28f)
    drawCircle(p.detailFillBrush(NaturalGoldTop, NaturalGoldBottom), cardW * 0.14f, sunC)
    drawCircle(p.detailStroke(NaturalGoldMid), cardW * 0.14f, sunC, style = Stroke(p.strokePx * 0.7f))
    val mtnPath = Path().apply {
        moveTo(fx + cardW * 0.08f, fy + cardH * 0.84f)
        lineTo(fx + cardW * 0.36f, fy + cardH * 0.46f)
        lineTo(fx + cardW * 0.58f, fy + cardH * 0.68f)
        lineTo(fx + cardW * 0.76f, fy + cardH * 0.50f)
        lineTo(fx + cardW * 0.92f, fy + cardH * 0.84f)
        close()
    }
    drawPath(mtnPath, brush = Brush.verticalGradient(listOf(p.altShellTop, p.shellBottom)))
    drawPath(mtnPath, color = p.highlight, style = Stroke(p.strokePx * 0.8f, join = StrokeJoin.Round))
    drawRoundRect(Brush.linearGradient(listOf(p.highlight, p.primary, p.tertiary)), Offset(fx, fy), Size(cardW, cardH), CornerRadius(u * 0.06f), style = Stroke(p.strokePx * 1.15f))
    drawMiniSparkle(Offset(cx + u * 0.42f, cy - u * 0.32f), u * 0.11f, p.detailStroke(NaturalGoldMid), p.fillProgress)
    drawMiniSparkle(Offset(cx - u * 0.46f, cy + u * 0.28f), u * 0.075f, p.tertiary, p.fillProgress)
}

// ---------------------------------------------------------------------------
// 4. EMULATORS & ANDROID
// ---------------------------------------------------------------------------

internal fun DrawScope.drawEmulatorAutoSetupArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    drawMiniChip(cx - u * 0.06f, cy + u * 0.04f, u * 0.56f, p)
    drawMiniSparkle(Offset(cx + u * 0.34f, cy - u * 0.28f), u * 0.13f, p.detailStroke(NaturalGoldMid), p.fillProgress)
    drawMiniSparkle(Offset(cx - u * 0.40f, cy - u * 0.26f), u * 0.085f, p.tertiary, p.fillProgress)
    drawMiniSparkle(Offset(cx + u * 0.40f, cy + u * 0.24f), u * 0.075f, p.primary, p.fillProgress)
}

internal fun DrawScope.drawManageEmulatorsArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    drawMiniChip(cx - u * 0.22f, cy - u * 0.04f, u * 0.48f, p)
    val mx = cx + u * 0.06f
    val my = cy - u * 0.24f
    val mw = u * 0.48f
    val mh = u * 0.54f
    drawRoundRect(Brush.verticalGradient(listOf(p.altShellTop, p.altShellBottom)), Offset(mx, my), Size(mw, mh), CornerRadius(u * 0.06f))
    drawRoundRect(Brush.linearGradient(listOf(p.highlight, p.primary, p.secondary)), Offset(mx, my), Size(mw, mh), CornerRadius(u * 0.06f), style = Stroke(p.strokePx * 1.05f))
    val dotVivids = listOf(NaturalGoldMid, NaturalEmeraldTop, NaturalCyan)
    for (r in 0..2) {
        val ry = my + mh * (0.24f + r * 0.26f)
        val cPos = Offset(mx + u * 0.09f, ry)
        drawCircle(p.detailFillTop(dotVivids[r]), u * 0.032f, cPos)
        drawCircle(p.detailStroke(dotVivids[r]), u * 0.032f, cPos, style = Stroke(p.strokePx * 0.55f))
        drawLine(p.highlight.copy(alpha = 0.82f), Offset(mx + u * 0.17f, ry), Offset(mx + mw - u * 0.08f, ry), p.strokePx, StrokeCap.Round)
    }
}

internal fun DrawScope.drawAndroidGamesArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val headCx = cx - u * 0.24f
    val headR = u * 0.24f
    val headBaseY = cy + u * 0.10f
    drawLine(p.detailStroke(NaturalEmeraldTop), Offset(headCx - headR * 0.40f, headBaseY - headR * 0.72f), Offset(headCx - headR * 0.72f, headBaseY - headR * 1.22f), p.strokePx * 1.3f, StrokeCap.Round)
    drawLine(p.detailStroke(NaturalEmeraldTop), Offset(headCx + headR * 0.40f, headBaseY - headR * 0.72f), Offset(headCx + headR * 0.72f, headBaseY - headR * 1.22f), p.strokePx * 1.3f, StrokeCap.Round)
    val dome = Path().apply {
        arcTo(Rect(headCx - headR, headBaseY - headR, headCx + headR, headBaseY + headR), 180f, 180f, false)
        close()
    }
    drawPath(dome, brush = p.detailFillBrush(NaturalEmeraldTop, NaturalEmeraldBottom))
    drawPath(dome, color = p.detailStroke(NaturalEmeraldTop), style = Stroke(p.strokePx * 1.05f, join = StrokeJoin.Round))
    drawCircle(p.highlight, headR * 0.13f, Offset(headCx - headR * 0.36f, headBaseY - headR * 0.36f))
    drawCircle(p.highlight, headR * 0.13f, Offset(headCx + headR * 0.36f, headBaseY - headR * 0.36f))

    val tileS = u * 0.20f
    val gap = u * 0.06f
    val gx = cx + u * 0.08f
    val gy = cy - u * 0.23f
    val cols = listOf(NaturalEmeraldTop, NaturalCyan, NaturalViolet, NaturalGoldMid)
    for (idx in 0..3) {
        val r = idx / 2
        val c = idx % 2
        val col = cols[idx]
        val tl = Offset(gx + c * (tileS + gap), gy + r * (tileS + gap))
        drawRoundRect(
            brush = p.detailFillBrush(col, col),
            topLeft = tl,
            size = Size(tileS, tileS),
            cornerRadius = CornerRadius(u * 0.05f)
        )
        drawRoundRect(
            color = p.detailStroke(col),
            topLeft = tl,
            size = Size(tileS, tileS),
            cornerRadius = CornerRadius(u * 0.05f),
            style = Stroke(p.strokePx * 0.75f)
        )
    }
}

internal fun DrawScope.drawCustomAppFoldersArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val fills = listOf(
        p.tertiaryShellTop to p.tertiaryShellBottom,
        p.altShellTop to p.altShellBottom,
        p.shellTop to p.shellBottom
    )
    val borders = listOf(p.tertiary, p.secondary, p.primary)
    val fw = u * 0.68f
    val fh = u * 0.46f
    fills.forEachIndexed { idx, (fTop, fBot) ->
        val left = cx - fw * 0.5f + (idx - 1) * u * 0.15f
        val top = cy - fh * 0.46f + (idx - 1) * u * 0.12f
        drawFolderBody(
            left = left, top = top, w = fw, h = fh,
            fillTop = fTop,
            fillBottom = fBot,
            borderBrush = Brush.linearGradient(listOf(p.highlight, borders[idx])),
            strokePx = p.strokePx * 1.05f
        )
    }
    val plusC = Offset(cx + u * 0.28f, cy + u * 0.20f)
    val plusR = u * 0.15f
    drawCircle(Brush.verticalGradient(listOf(p.altShellTop, p.altShellBottom)), plusR, plusC)
    drawCircle(Brush.linearGradient(listOf(p.highlight, p.primary)), plusR, plusC, style = Stroke(p.strokePx * 1.2f))
    drawLine(p.highlight, Offset(plusC.x - plusR * 0.45f, plusC.y), Offset(plusC.x + plusR * 0.45f, plusC.y), p.strokePx * 1.4f, StrokeCap.Round)
    drawLine(p.highlight, Offset(plusC.x, plusC.y - plusR * 0.45f), Offset(plusC.x, plusC.y + plusR * 0.45f), p.strokePx * 1.4f, StrokeCap.Round)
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
    drawPath(shield, brush = Brush.linearGradient(listOf(p.highlight, p.primary, p.secondary)), style = Stroke(p.strokePx * 1.3f, join = StrokeJoin.Round))
    val check = Path().apply {
        moveTo(cx - shW * 0.18f, cy + u * 0.01f)
        lineTo(cx - shW * 0.04f, cy + u * 0.14f)
        lineTo(cx + shW * 0.20f, cy - u * 0.14f)
    }
    drawPath(check, brush = Brush.horizontalGradient(listOf(p.highlight, p.detailStroke(NaturalGoldTop))), style = Stroke(p.strokePx * 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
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
    drawPath(house, brush = Brush.linearGradient(listOf(p.highlight, p.primary, p.secondary)), style = Stroke(p.strokePx * 1.25f, join = StrokeJoin.Round))
    val scrW = hw * 0.44f
    val scrH = hh * 0.34f
    val doorTl = Offset(cx - scrW * 0.5f, topY + hh * 0.50f)
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(p.altShellTop, p.altShellBottom)),
        topLeft = doorTl,
        size = Size(scrW, scrH),
        cornerRadius = CornerRadius(u * 0.04f)
    )
    drawRoundRect(
        color = p.highlight,
        topLeft = doorTl,
        size = Size(scrW, scrH),
        cornerRadius = CornerRadius(u * 0.04f),
        style = Stroke(p.strokePx * 0.85f)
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
    drawRoundRect(p.highlight, Offset(dpadCx - arm, cy - thick * 0.5f), Size(arm * 2f, thick), CornerRadius(thick * 0.3f), style = Stroke(p.strokePx * 0.95f))
    drawRoundRect(p.primary, Offset(dpadCx - thick * 0.5f, cy - arm), Size(thick, arm * 2f), CornerRadius(thick * 0.3f), style = Stroke(p.strokePx * 0.95f))

    val abxyCx = cx + u * 0.28f
    val btnR = u * 0.095f
    val spread = u * 0.21f
    val buttons = listOf(
        Offset(abxyCx, cy - spread) to NaturalGoldMid,
        Offset(abxyCx, cy + spread) to NaturalEmeraldTop,
        Offset(abxyCx - spread, cy) to NaturalBlue,
        Offset(abxyCx + spread, cy) to NaturalRose
    )
    buttons.forEach { (pos, col) ->
        if (p.fillProgress > 0.02f) {
            drawCircle(col.copy(alpha = 0.22f * p.fillProgress), btnR * 1.28f, pos)
        }
        drawCircle(p.detailFillBrush(col, col), btnR, pos)
        drawCircle(p.detailStroke(Color.White.copy(alpha = 0.85f)), btnR, pos, style = Stroke(p.strokePx * 0.85f))
    }
}

internal fun DrawScope.drawInputAndHapticsArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val leftPos = Offset(cx - u * 0.24f, cy)
    val rightPos = Offset(cx + u * 0.24f, cy)
    val r = u * 0.15f

    for (i in 0..1) {
        val rr = r * (1.45f + i * 0.45f)
        drawArc(p.tertiary.copy(alpha = 0.72f - i * 0.26f), 135f, 90f, false, Offset(leftPos.x - rr, leftPos.y - rr), Size(rr * 2f, rr * 2f), style = Stroke(p.strokePx * 1.05f, cap = StrokeCap.Round))
        drawArc(p.primary.copy(alpha = 0.72f - i * 0.26f), -45f, 90f, false, Offset(rightPos.x - rr, rightPos.y - rr), Size(rr * 2f, rr * 2f), style = Stroke(p.strokePx * 1.05f, cap = StrokeCap.Round))
    }

    drawCircle(p.detailFillBrush(NaturalEmeraldTop, NaturalEmeraldBottom), r, leftPos)
    drawCircle(p.detailStroke(NaturalEmeraldTop), r, leftPos, style = Stroke(p.strokePx))

    drawCircle(p.detailFillBrush(NaturalRose, NaturalRose), r, rightPos)
    drawCircle(p.detailStroke(NaturalRose), r, rightPos, style = Stroke(p.strokePx))

    drawArc(p.tertiary, -140f, 100f, false, Offset(cx - u * 0.24f, cy - u * 0.34f), Size(u * 0.48f, u * 0.34f), style = Stroke(p.strokePx * 1.3f, cap = StrokeCap.Round))
    drawArc(p.primary, 40f, 100f, false, Offset(cx - u * 0.24f, cy), Size(u * 0.48f, u * 0.34f), style = Stroke(p.strokePx * 1.3f, cap = StrokeCap.Round))
}

internal fun DrawScope.drawAnalogSensitivityArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val outerR = u * 0.40f
    val midR = u * 0.26f
    val stickR = u * 0.15f

    drawCircle(Brush.radialGradient(listOf(p.altShellBottom, p.recess), Offset(cx, cy), outerR), outerR, Offset(cx, cy))
    drawCircle(p.secondary.copy(alpha = 0.65f), outerR, Offset(cx, cy), style = Stroke(p.strokePx))
    drawCircle(p.tertiary.copy(alpha = 0.80f), midR, Offset(cx, cy), style = Stroke(p.strokePx * 1.15f))
    drawArc(
        brush = Brush.sweepGradient(listOf(p.primary, p.detailStroke(NaturalCyan), p.primary)),
        startAngle = -65f,
        sweepAngle = 155f,
        useCenter = false,
        topLeft = Offset(cx - outerR, cy - outerR),
        size = Size(outerR * 2f, outerR * 2f),
        style = Stroke(width = p.strokePx * 2.0f, cap = StrokeCap.Round)
    )
    drawLine(p.tertiary.copy(alpha = 0.50f), Offset(cx - outerR * 1.15f, cy), Offset(cx + outerR * 1.15f, cy), p.strokePx * 0.8f, StrokeCap.Round)
    drawLine(p.primary.copy(alpha = 0.50f), Offset(cx, cy - outerR * 1.15f), Offset(cx, cy + outerR * 1.15f), p.strokePx * 0.8f, StrokeCap.Round)
    val capPos = Offset(cx + u * 0.06f, cy - u * 0.05f)
    drawCircle(Brush.radialGradient(listOf(p.shellTop, p.shellBottom), capPos, stickR), stickR, capPos)
    drawCircle(Brush.linearGradient(listOf(p.highlight, p.detailStroke(NaturalCyan))), stickR, capPos, style = Stroke(p.strokePx * 1.35f))
    drawCircle(p.detailFillTop(NaturalCyan), stickR * 0.42f, capPos)
}

internal fun DrawScope.drawAppearanceThemeArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val pivot = Offset(cx, cy + u * 0.34f)
    val swW = u * 0.25f
    val swH = u * 0.62f
    val swatches = listOf(
        -42f to NaturalCyan,
        -21f to NaturalViolet,
        0f to NaturalGoldMid,
        21f to NaturalRose,
        42f to NaturalEmeraldTop
    )
    swatches.forEach { (deg, col) ->
        rotate(degrees = deg, pivot = pivot) {
            val tl = Offset(pivot.x - swW * 0.5f, pivot.y - swH)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        p.detailFillTop(col, lighten = 0.24f),
                        p.detailFillBottom(col, darken = 0.30f)
                    ),
                    startY = tl.y,
                    endY = tl.y + swH
                ),
                topLeft = tl,
                size = Size(swW, swH),
                cornerRadius = CornerRadius(u * 0.055f)
            )
            drawRoundRect(
                color = p.detailStroke(Color.White.copy(alpha = 0.78f)),
                topLeft = tl,
                size = Size(swW, swH),
                cornerRadius = CornerRadius(u * 0.055f),
                style = Stroke(width = p.strokePx * 0.75f)
            )
        }
    }
    drawCircle(p.recess, u * 0.055f, pivot)
    drawCircle(p.highlight, u * 0.055f, pivot, style = Stroke(p.strokePx * 0.9f))
}

internal fun DrawScope.drawDynamicBackdropGlowArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    if (p.fillProgress > 0.02f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(p.primary.copy(alpha = 0.55f * p.fillProgress), p.tertiary.copy(alpha = 0.22f * p.fillProgress), Color.Transparent),
                center = Offset(cx, cy),
                radius = u * 0.54f
            ),
            radius = u * 0.54f,
            center = Offset(cx, cy)
        )
    }
    drawCircle(p.tertiary.copy(alpha = 0.65f), u * 0.44f, Offset(cx, cy), style = Stroke(p.strokePx * 0.95f))

    val cw = u * 0.48f
    val ch = u * 0.62f
    val x = cx - cw * 0.5f
    val y = cy - ch * 0.5f
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.shellTop, p.altShellBottom), Offset(x, y), Offset(x + cw, y + ch)),
        topLeft = Offset(x, y),
        size = Size(cw, ch),
        cornerRadius = CornerRadius(u * 0.06f)
    )
    drawRoundRect(p.highlight, Offset(x, y), Size(cw, ch), CornerRadius(u * 0.06f), style = Stroke(p.strokePx * 1.1f))
    drawMiniSparkle(Offset(cx - u * 0.38f, cy - u * 0.28f), u * 0.085f, p.detailStroke(NaturalGoldMid), p.fillProgress)
    drawMiniSparkle(Offset(cx + u * 0.38f, cy + u * 0.26f), u * 0.085f, p.tertiary, p.fillProgress)
}

internal fun DrawScope.drawSetupWizardResetArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val arcR = u * 0.38f
    drawCircle(
        brush = Brush.radialGradient(listOf(p.altShellTop, p.shellBottom), Offset(cx, cy), arcR * 0.85f),
        radius = arcR * 0.85f,
        center = Offset(cx, cy)
    )
    drawArc(
        brush = Brush.sweepGradient(listOf(p.primary, p.tertiary, p.detailStroke(NaturalGoldMid), p.primary)),
        startAngle = -50f,
        sweepAngle = 275f,
        useCenter = false,
        topLeft = Offset(cx - arcR, cy - arcR),
        size = Size(arcR * 2f, arcR * 2f),
        style = Stroke(width = p.strokePx * 1.8f, cap = StrokeCap.Round)
    )
    val tipX = cx + arcR * 0.65f
    val tipY = cy - arcR * 0.76f
    drawLine(p.highlight, Offset(tipX - u * 0.08f, tipY - u * 0.03f), Offset(tipX, tipY), p.strokePx * 1.6f, StrokeCap.Round)
    drawLine(p.highlight, Offset(tipX + u * 0.02f, tipY - u * 0.10f), Offset(tipX, tipY), p.strokePx * 1.6f, StrokeCap.Round)

    drawMiniSparkle(Offset(cx, cy), u * 0.22f, p.detailStroke(NaturalGoldTop), p.fillProgress)
    drawMiniSparkle(Offset(cx, cy), u * 0.11f, p.highlight, p.fillProgress)
}

internal fun DrawScope.drawChildAndGuestModeArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    // 1. Protective Guardian Shield Crest (left-center)
    val shCx = cx - u * 0.12f
    val shTop = cy - u * 0.44f
    val shW = u * 0.78f
    val shH = u * 0.86f
    val shieldPath = Path().apply {
        moveTo(shCx, shTop)
        lineTo(shCx + shW * 0.48f, shTop + shH * 0.15f)
        lineTo(shCx + shW * 0.44f, shTop + shH * 0.54f)
        cubicTo(
            shCx + shW * 0.38f, shTop + shH * 0.78f,
            shCx + shW * 0.16f, shTop + shH * 0.93f,
            shCx, shTop + shH
        )
        cubicTo(
            shCx - shW * 0.16f, shTop + shH * 0.93f,
            shCx - shW * 0.38f, shTop + shH * 0.78f,
            shCx - shW * 0.44f, shTop + shH * 0.54f
        )
        lineTo(shCx - shW * 0.48f, shTop + shH * 0.15f)
        close()
    }
    drawPath(
        path = shieldPath,
        brush = Brush.verticalGradient(
            colors = listOf(p.shellTop, p.altShellBottom),
            startY = shTop,
            endY = shTop + shH
        )
    )
    drawPath(
        path = shieldPath,
        brush = Brush.linearGradient(listOf(p.highlight, p.primary, p.secondary)),
        style = Stroke(width = p.strokePx * 1.35f, join = StrokeJoin.Round)
    )

    // 2. Mini Dual-Screen Clamshell Handheld nestled safely inside the Shield
    val hhW = shW * 0.50f
    val topScrH = shH * 0.22f
    val botDeckH = shH * 0.24f
    val hhLeft = shCx - hhW * 0.5f
    val topScrY = shTop + shH * 0.24f
    val botDeckY = topScrY + topScrH + u * 0.03f

    // Top Screen lid
    drawRoundRect(
        brush = p.detailFillBrush(NaturalCyan, NaturalBlue),
        topLeft = Offset(hhLeft, topScrY),
        size = Size(hhW, topScrH),
        cornerRadius = CornerRadius(u * 0.035f)
    )
    drawRoundRect(
        color = p.highlight,
        topLeft = Offset(hhLeft, topScrY),
        size = Size(hhW, topScrH),
        cornerRadius = CornerRadius(u * 0.035f),
        style = Stroke(width = p.strokePx * 0.8f)
    )
    // Friendly gold star emblem on top screen
    drawMiniSparkle(
        center = Offset(shCx, topScrY + topScrH * 0.5f),
        radius = u * 0.058f,
        color = p.detailStroke(NaturalGoldTop),
        fillProgress = p.fillProgress
    )

    // Bottom Clamshell Base (D-pad + Companion screen + colorful buttons)
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(p.tertiaryShellTop, p.shellBottom)),
        topLeft = Offset(hhLeft - u * 0.015f, botDeckY),
        size = Size(hhW + u * 0.03f, botDeckH),
        cornerRadius = CornerRadius(u * 0.04f)
    )
    drawRoundRect(
        color = p.primary,
        topLeft = Offset(hhLeft - u * 0.015f, botDeckY),
        size = Size(hhW + u * 0.03f, botDeckH),
        cornerRadius = CornerRadius(u * 0.04f),
        style = Stroke(width = p.strokePx * 0.78f)
    )
    val subScrW = hhW * 0.44f
    val subScrH = botDeckH * 0.58f
    drawRoundRect(
        brush = p.detailFillBrush(NaturalViolet, NaturalBlue),
        topLeft = Offset(shCx - subScrW * 0.5f, botDeckY + (botDeckH - subScrH) * 0.5f),
        size = Size(subScrW, subScrH),
        cornerRadius = CornerRadius(u * 0.02f)
    )
    drawCircle(
        color = p.detailStroke(NaturalEmeraldTop),
        radius = u * 0.022f,
        center = Offset(hhLeft + hhW * 0.84f, botDeckY + botDeckH * 0.42f)
    )
    drawCircle(
        color = p.detailStroke(NaturalRose),
        radius = u * 0.022f,
        center = Offset(hhLeft + hhW * 0.90f, botDeckY + botDeckH * 0.58f)
    )

    // 3. Overlapping 4-Dot Parent PIN Pad Card (bottom-right)
    val padW = u * 0.46f
    val padH = u * 0.52f
    val padX = cx + u * 0.06f
    val padY = cy - u * 0.04f
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.50f),
        topLeft = Offset(padX - u * 0.015f, padY + u * 0.025f),
        size = Size(padW, padH),
        cornerRadius = CornerRadius(u * 0.065f)
    )
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(p.altShellTop, p.recess)),
        topLeft = Offset(padX, padY),
        size = Size(padW, padH),
        cornerRadius = CornerRadius(u * 0.065f)
    )
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.highlight, p.detailStroke(NaturalGoldMid), p.secondary)),
        topLeft = Offset(padX, padY),
        size = Size(padW, padH),
        cornerRadius = CornerRadius(u * 0.065f),
        style = Stroke(width = p.strokePx * 1.15f)
    )

    // Top 4 PIN Entry Dots inside recessed header pill
    val pillMargin = u * 0.045f
    val pillH = padH * 0.24f
    drawRoundRect(
        color = p.recess,
        topLeft = Offset(padX + pillMargin, padY + pillMargin),
        size = Size(padW - pillMargin * 2f, pillH),
        cornerRadius = CornerRadius(pillH * 0.5f)
    )
    val dotSpan = padW - pillMargin * 3.1f
    for (i in 0..3) {
        val dx = padX + pillMargin * 1.55f + (dotSpan / 3f) * i
        val dy = padY + pillMargin + pillH * 0.5f
        val dotCol = if (i < 3) NaturalGoldTop else NaturalEmeraldTop
        drawCircle(p.detailFillTop(dotCol), u * 0.024f, Offset(dx, dy))
        drawCircle(p.detailStroke(dotCol), u * 0.024f, Offset(dx, dy), style = Stroke(p.strokePx * 0.5f))
    }

    // 3x2 tactile keypad buttons underneath the 4-dot PIN strip
    val keyStartX = padX + padW * 0.22f
    val keyStepX = padW * 0.28f
    val keyStartY = padY + padH * 0.54f
    val keyStepY = padH * 0.22f
    for (r in 0..1) {
        for (c in 0..2) {
            val kx = keyStartX + c * keyStepX
            val ky = keyStartY + r * keyStepY
            drawRoundRect(
                color = p.highlight.copy(alpha = 0.80f),
                topLeft = Offset(kx - u * 0.032f, ky - u * 0.024f),
                size = Size(u * 0.064f, u * 0.048f),
                cornerRadius = CornerRadius(u * 0.015f)
            )
        }
    }
    drawMiniSparkle(Offset(cx + u * 0.44f, cy - u * 0.32f), u * 0.085f, p.detailStroke(NaturalGoldTop), p.fillProgress)
}

// ---------------------------------------------------------------------------
// 6. ABOUT & DIAGNOSTICS
// ---------------------------------------------------------------------------

internal fun DrawScope.drawAboutAppVersionArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val bw = u * 0.96f
    val bh = u * 0.66f
    val bx = cx - bw * 0.5f
    val by = cy - bh * 0.5f
    drawRoundRect(Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)), Offset(bx, by), Size(bw, bh), CornerRadius(u * 0.11f))
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.highlight, p.primary, p.secondary)),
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
    val ribbonColors = InfinityColors.PrismaticRibbonColors.map { vivid ->
        p.detailStroke(lerp(vivid, Color.White, 0.20f))
    }
    drawPath(
        path = infPath,
        brush = Brush.horizontalGradient(ribbonColors, cx - infW, cx + infW),
        style = Stroke(width = p.strokePx * 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawLine(
        brush = Brush.horizontalGradient(listOf(p.highlight, p.tertiary)),
        start = Offset(cx - bw * 0.24f, cy + bh * 0.28f),
        end = Offset(cx + bw * 0.24f, cy + bh * 0.28f),
        strokeWidth = p.strokePx * 1.3f,
        cap = StrokeCap.Round
    )
}

internal fun DrawScope.drawAboutLibraryStatsArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val chartW = u * 0.96f
    val chartH = u * 0.68f
    val cx0 = cx - chartW * 0.5f
    val cy0 = cy - chartH * 0.5f

    drawRoundRect(Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)), Offset(cx0, cy0), Size(chartW, chartH), CornerRadius(u * 0.08f))
    drawRoundRect(Brush.linearGradient(listOf(p.highlight, p.primary, p.secondary)), Offset(cx0, cy0), Size(chartW, chartH), CornerRadius(u * 0.08f), style = Stroke(p.strokePx * 1.1f))

    val barColors = listOf(NaturalCyan, NaturalBlue, NaturalViolet, NaturalGoldMid, NaturalEmeraldTop)
    val barFracs = listOf(0.36f, 0.58f, 0.46f, 0.78f, 0.68f)
    val barW = (chartW - u * 0.26f) / 6.2f
    val step = (chartW - u * 0.20f) / 5f
    val baseLineY = cy0 + chartH - u * 0.10f
    val maxBarH = chartH - u * 0.24f

    barColors.forEachIndexed { idx, col ->
        val bh = maxBarH * barFracs[idx]
        val bx = cx0 + u * 0.12f + idx * step
        val tl = Offset(bx, baseLineY - bh)
        val sz = Size(barW, bh)
        drawRoundRect(
            brush = p.detailFillBrush(col, col),
            topLeft = tl,
            size = sz,
            cornerRadius = CornerRadius(u * 0.025f)
        )
        drawRoundRect(
            color = p.detailStroke(col),
            topLeft = tl,
            size = sz,
            cornerRadius = CornerRadius(u * 0.025f),
            style = Stroke(p.strokePx * 0.6f)
        )
    }
    val trend = Path().apply {
        moveTo(cx0 + u * 0.15f, baseLineY - maxBarH * 0.42f)
        lineTo(cx0 + u * 0.15f + step * 1.5f, baseLineY - maxBarH * 0.68f)
        lineTo(cx0 + u * 0.15f + step * 2.5f, baseLineY - maxBarH * 0.55f)
        lineTo(cx0 + u * 0.15f + step * 4.2f, baseLineY - maxBarH * 0.88f)
    }
    drawPath(trend, color = p.highlight, style = Stroke(p.strokePx * 1.25f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

internal fun DrawScope.drawAboutDeviceTelemetryArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val gaugeR = u * 0.44f
    val gaugeCy = cy + u * 0.14f
    drawArc(
        color = p.shellBottom,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(cx - gaugeR, gaugeCy - gaugeR),
        size = Size(gaugeR * 2f, gaugeR * 2f),
        style = Stroke(width = u * 0.11f, cap = StrokeCap.Round)
    )
    drawArc(
        brush = Brush.horizontalGradient(
            listOf(p.primary, p.secondary, p.detailStroke(NaturalGoldMid), p.detailStroke(NaturalRose))
        ),
        startAngle = 180f,
        sweepAngle = 148f,
        useCenter = false,
        topLeft = Offset(cx - gaugeR, gaugeCy - gaugeR),
        size = Size(gaugeR * 2f, gaugeR * 2f),
        style = Stroke(width = u * 0.095f, cap = StrokeCap.Round)
    )
    for (deg in listOf(200.0, 235.0, 270.0, 305.0, 340.0)) {
        val rad = Math.toRadians(deg)
        drawCircle(
            color = p.highlight,
            radius = u * 0.018f,
            center = Offset(cx + (gaugeR * 0.72f * cos(rad)).toFloat(), gaugeCy + (gaugeR * 0.72f * sin(rad)).toFloat())
        )
    }
    val needleRad = Math.toRadians(315.0)
    drawLine(
        brush = Brush.linearGradient(listOf(p.highlight, p.secondary)),
        start = Offset(cx, gaugeCy),
        end = Offset(cx + (gaugeR * 0.68f * cos(needleRad)).toFloat(), gaugeCy + (gaugeR * 0.68f * sin(needleRad)).toFloat()),
        strokeWidth = p.strokePx * 1.7f,
        cap = StrokeCap.Round
    )
    drawCircle(p.primary, u * 0.065f, Offset(cx, gaugeCy))
    drawCircle(p.highlight, u * 0.030f, Offset(cx, gaugeCy))
}

internal fun DrawScope.drawAboutCrashLogsArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val r = u * 0.39f
    drawCircle(Brush.radialGradient(listOf(p.shellTop, p.shellBottom), Offset(cx, cy), r), r, Offset(cx, cy))
    drawCircle(Brush.linearGradient(listOf(p.highlight, p.primary, p.secondary)), r, Offset(cx, cy), style = Stroke(p.strokePx * 1.3f))

    val bodyW = u * 0.24f
    val bodyH = u * 0.30f
    val bodyTl = Offset(cx - bodyW * 0.5f, cy - bodyH * 0.35f)
    drawRoundRect(
        brush = p.detailFillBrush(NaturalGoldMid, NaturalRose),
        topLeft = bodyTl,
        size = Size(bodyW, bodyH),
        cornerRadius = CornerRadius(bodyW * 0.5f)
    )
    drawRoundRect(
        color = p.detailStroke(NaturalGoldMid),
        topLeft = bodyTl,
        size = Size(bodyW, bodyH),
        cornerRadius = CornerRadius(bodyW * 0.5f),
        style = Stroke(p.strokePx * 0.8f)
    )
    drawLine(p.detailStroke(NaturalGoldMid), Offset(cx - bodyW * 0.25f, cy - bodyH * 0.35f), Offset(cx - bodyW * 0.55f, cy - bodyH * 0.62f), p.strokePx * 1.1f, StrokeCap.Round)
    drawLine(p.detailStroke(NaturalGoldMid), Offset(cx + bodyW * 0.25f, cy - bodyH * 0.35f), Offset(cx + bodyW * 0.55f, cy - bodyH * 0.62f), p.strokePx * 1.1f, StrokeCap.Round)
    for (row in -1..1) {
        val ly = cy + row * u * 0.085f + u * 0.03f
        drawLine(p.highlight, Offset(cx - bodyW * 0.5f, ly), Offset(cx - bodyW * 0.92f, ly + row * u * 0.02f), p.strokePx * 1.0f, StrokeCap.Round)
        drawLine(p.highlight, Offset(cx + bodyW * 0.5f, ly), Offset(cx + bodyW * 0.92f, ly + row * u * 0.02f), p.strokePx * 1.0f, StrokeCap.Round)
    }
    val okPos = Offset(cx + r * 0.68f, cy - r * 0.68f)
    drawCircle(p.detailFillTop(NaturalEmeraldTop), u * 0.07f, okPos)
    drawCircle(p.detailStroke(NaturalEmeraldTop), u * 0.07f, okPos, style = Stroke(p.strokePx * 0.7f))
}

internal fun DrawScope.drawDiagnosticsLogsArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val tw = u * 0.96f
    val th = u * 0.72f
    val tx = cx - tw * 0.5f
    val ty = cy - th * 0.5f
    drawRoundRect(Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)), Offset(tx, ty), Size(tw, th), CornerRadius(u * 0.07f))
    val dotY = ty + u * 0.095f
    listOf(
        Offset(tx + u * 0.10f, dotY) to NaturalRose,
        Offset(tx + u * 0.18f, dotY) to NaturalGoldMid,
        Offset(tx + u * 0.26f, dotY) to NaturalEmeraldTop
    ).forEach { (pos, col) ->
        drawCircle(p.detailFillTop(col), u * 0.024f, pos)
        drawCircle(p.detailStroke(col), u * 0.024f, pos, style = Stroke(p.strokePx * 0.5f))
    }
    drawLine(p.highlight.copy(alpha = 0.45f), Offset(tx, ty + u * 0.18f), Offset(tx + tw, ty + u * 0.18f), p.strokePx * 0.8f)

    val lineSpecs = listOf(
        Triple(0.32f, 0.72f, p.highlight),
        Triple(0.49f, 0.56f, p.tertiary),
        Triple(0.66f, 0.80f, p.detailStroke(NaturalGoldTop)),
        Triple(0.83f, 0.44f, p.silverLight)
    )
    lineSpecs.forEach { (yFrac, wFrac, col) ->
        val ly = ty + th * yFrac
        drawLine(col, Offset(tx + u * 0.11f, ly), Offset(tx + u * 0.11f + (tw - u * 0.22f) * wFrac, ly), p.strokePx * 1.4f, StrokeCap.Round)
    }
    drawRoundRect(Brush.linearGradient(listOf(p.highlight, p.primary, p.secondary)), Offset(tx, ty), Size(tw, th), CornerRadius(u * 0.07f), style = Stroke(p.strokePx * 1.1f))
}

internal fun DrawScope.drawAboutStorageHealthArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val vw = u * 0.90f
    val vh = u * 0.54f
    val vx = cx - vw * 0.5f
    val vy = cy - vh * 0.52f
    drawRoundRect(Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)), Offset(vx, vy), Size(vw, vh), CornerRadius(u * 0.08f))
    drawRoundRect(Brush.linearGradient(listOf(p.highlight, p.primary, p.secondary)), Offset(vx, vy), Size(vw, vh), CornerRadius(u * 0.08f), style = Stroke(p.strokePx * 1.2f))

    for (i in 0..4) {
        val px = vx + u * 0.14f + i * u * 0.14f
        val tl = Offset(px, vy + vh - u * 0.03f)
        val sz = Size(u * 0.08f, u * 0.065f)
        drawRoundRect(
            brush = p.detailFillBrush(NaturalGoldTop, NaturalGoldBottom),
            topLeft = tl,
            size = sz,
            cornerRadius = CornerRadius(u * 0.015f)
        )
        drawRoundRect(
            color = p.detailStroke(NaturalGoldMid, useMidMono = true),
            topLeft = tl,
            size = sz,
            cornerRadius = CornerRadius(u * 0.015f),
            style = Stroke(p.strokePx * 0.55f)
        )
    }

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
    drawPath(pulse, brush = Brush.horizontalGradient(listOf(p.highlight, p.detailStroke(NaturalEmeraldTop))), style = Stroke(p.strokePx * 1.55f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawCircle(p.detailStroke(NaturalEmeraldTop), u * 0.032f, Offset(vx + vw - u * 0.11f, vy + u * 0.11f))
}

internal fun DrawScope.drawMiniChip(cx: Float, cy: Float, chipSize: Float, p: SubArtPalette) {
    val left = cx - chipSize * 0.5f
    val top = cy - chipSize * 0.5f
    val pinLen = chipSize * 0.15f
    val pinStep = (chipSize * 0.64f) / 2f
    val pinStart = chipSize * 0.18f
    val pinBrush = Brush.linearGradient(
        listOf(p.detailStroke(NaturalGoldTop), p.detailStroke(NaturalGoldBottom, useMidMono = true))
    )
    for (i in 0..2) {
        val off = pinStart + i * pinStep
        drawLine(pinBrush, Offset(left + off, top - pinLen), Offset(left + off, top), p.strokePx * 1.25f, StrokeCap.Round)
        drawLine(pinBrush, Offset(left + off, top + chipSize), Offset(left + off, top + chipSize + pinLen), p.strokePx * 1.25f, StrokeCap.Round)
        drawLine(pinBrush, Offset(left - pinLen, top + off), Offset(left, top + off), p.strokePx * 1.25f, StrokeCap.Round)
        drawLine(pinBrush, Offset(left + chipSize, top + off), Offset(left + chipSize + pinLen, top + off), p.strokePx * 1.25f, StrokeCap.Round)
    }
    drawRoundRect(Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)), Offset(left, top), Size(chipSize, chipSize), CornerRadius(chipSize * 0.12f))
    drawRoundRect(Brush.linearGradient(listOf(p.highlight, p.primary, p.tertiary)), Offset(left, top), Size(chipSize, chipSize), CornerRadius(chipSize * 0.12f), style = Stroke(p.strokePx * 1.05f))
    val dieS = chipSize * 0.50f
    val dieTl = Offset(cx - dieS * 0.5f, cy - dieS * 0.5f)
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.altShellTop, p.tertiaryShellTop, p.altShellBottom)),
        topLeft = dieTl,
        size = Size(dieS, dieS),
        cornerRadius = CornerRadius(chipSize * 0.07f)
    )
    drawRoundRect(
        color = p.highlight.copy(alpha = 0.78f),
        topLeft = dieTl,
        size = Size(dieS, dieS),
        cornerRadius = CornerRadius(chipSize * 0.07f),
        style = Stroke(p.strokePx * 0.75f)
    )
}

internal fun DrawScope.drawMiniSparkle(
    center: Offset,
    radius: Float,
    color: Color,
    fillProgress: Float = 1f
) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x, center.y, center.x + radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + radius)
        quadraticTo(center.x, center.y, center.x - radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - radius)
        close()
    }
    if (fillProgress > 0.05f) {
        drawPath(path = path, color = color.copy(alpha = color.alpha * fillProgress))
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = (radius * 0.18f).coerceAtLeast(1.05f), join = StrokeJoin.Round)
    )
}
