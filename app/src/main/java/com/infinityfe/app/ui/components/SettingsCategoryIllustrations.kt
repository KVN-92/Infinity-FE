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
import com.infinityfe.app.ui.theme.InfinityColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal data class CategoryArtPalette(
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

internal fun categoryColorTriad(category: SettingsCategory): Triple<Color, Color, Color> = when (category) {
    SettingsCategory.ROM_FOLDERS -> Triple(InfinityColors.LocalLibraryAccent, InfinityColors.DownloadsAccent, InfinityColors.RaAccent)
    SettingsCategory.LIBRARY -> Triple(InfinityColors.LocalLibraryAccent, InfinityColors.LocalLibrarySecondary, InfinityColors.DownloadsAccent)
    SettingsCategory.EMULATORS -> Triple(InfinityColors.RaAccent, InfinityColors.RaSecondary, InfinityColors.SettingsAccent)
    SettingsCategory.DISPLAY -> Triple(InfinityColors.DownloadsAccent, InfinityColors.DownloadsSecondary, InfinityColors.LocalLibraryAccent)
    SettingsCategory.BOTTOM_DOCK -> Triple(InfinityColors.DownloadsAccent, InfinityColors.SettingsAccent, InfinityColors.LocalLibraryAccent)
    SettingsCategory.CONTROLS -> Triple(InfinityColors.LocalLibrarySecondary, InfinityColors.LocalLibraryAccent, InfinityColors.DownloadsAccent)
    SettingsCategory.THEME_VISUALS -> Triple(InfinityColors.LocalLibraryAccent, InfinityColors.RommAccent, InfinityColors.DownloadsAccent)
    SettingsCategory.ANDROID_APPS -> Triple(InfinityColors.SettingsAccent, InfinityColors.DownloadsAccent, InfinityColors.LocalLibraryAccent)
    SettingsCategory.ACCOUNTS -> Triple(InfinityColors.RommAccent, InfinityColors.RommSecondary, InfinityColors.DownloadsAccent)
    SettingsCategory.RETROACHIEVEMENTS -> Triple(InfinityColors.RaAccent, InfinityColors.RaSecondary, InfinityColors.RommAccent)
    SettingsCategory.ARTWORK_SCRAPERS -> Triple(InfinityColors.RommAccent, InfinityColors.RaAccent, InfinityColors.DownloadsAccent)
    SettingsCategory.LAUNCHER_SETUP -> Triple(InfinityColors.DownloadsAccent, InfinityColors.SettingsAccent, InfinityColors.RaAccent)
    SettingsCategory.PERMISSIONS_ROLES -> Triple(InfinityColors.SettingsAccent, InfinityColors.DownloadsAccent, InfinityColors.RaAccent)
    SettingsCategory.BACKUPS_VAULT -> Triple(InfinityColors.LocalLibraryAccent, InfinityColors.SettingsAccent, InfinityColors.DownloadsAccent)
    SettingsCategory.DOWNLOADS_NETWORK -> Triple(InfinityColors.DownloadsAccent, InfinityColors.DownloadsSecondary, InfinityColors.SettingsAccent)
    SettingsCategory.DEVICE_TELEMETRY -> Triple(InfinityColors.SettingsAccent, InfinityColors.DownloadsAccent, InfinityColors.RaAccent)
    SettingsCategory.DIAGNOSTICS_LOGS -> Triple(InfinityColors.RaAccent, InfinityColors.RommAccent, InfinityColors.DownloadsAccent)
    SettingsCategory.ABOUT -> Triple(InfinityColors.SettingsAccent, InfinityColors.DownloadsAccent, InfinityColors.LocalLibraryAccent)
}

/**
 * Multi-tone calibrated Canvas illustrations for each of the
 * 18 Level 1 Settings category cards across 3x2 views.
 * Scales responsively across 6.0" primary and 3.92" compact displays.
 */
@Composable
fun SettingsCategoryIllustration(
    category: SettingsCategory,
    accentColor: Color,
    isFocused: Boolean,
    modifier: Modifier = Modifier,
    secondaryColor: Color = Color.Unspecified
) {
    val (defaultPrimary, defaultSecondary, defaultTertiary) = categoryColorTriad(category)
    val resolvedPrimary = if (accentColor != Color.Unspecified) accentColor else defaultPrimary
    val resolvedSecondary = if (secondaryColor != Color.Unspecified) secondaryColor else defaultSecondary

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val unit = minOf(w * 0.72f, h).coerceAtLeast(1f)
        if (unit <= 1f) return@Canvas

        val cx = w * 0.5f
        val cy = h * 0.5f

        val alphaBoost = if (isFocused) 1f else 0.84f
        val palette = CategoryArtPalette(
            primary = resolvedPrimary.copy(alpha = alphaBoost),
            secondary = resolvedSecondary.copy(alpha = alphaBoost),
            tertiary = defaultTertiary.copy(alpha = if (isFocused) 0.94f else 0.76f),
            silverLight = if (isFocused) InfinityColors.BrushedSilverLight else InfinityColors.BrushedSilverLight.copy(alpha = 0.80f),
            silverMid = if (isFocused) InfinityColors.BrushedSilverMid else InfinityColors.BrushedSilverMid.copy(alpha = 0.74f),
            highlight = Color.White.copy(alpha = if (isFocused) 0.84f else 0.50f),
            shellTop = lerp(Color(0xFF20253A), resolvedPrimary, if (isFocused) 0.16f else 0.09f),
            shellBottom = Color(0xFF0A0D18),
            recess = Color(0xFF060711),
            rim = lerp(InfinityColors.BrushedSilverMid, resolvedPrimary, if (isFocused) 0.42f else 0.25f)
                .copy(alpha = if (isFocused) 0.78f else 0.46f),
            strokePx = (unit * 0.023f).coerceIn(1.3f, 2.3f),
            isFocused = isFocused
        )

        // Dual-tone electric cyberpunk radial aura behind artwork
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.primary.copy(alpha = if (isFocused) 0.26f else 0.12f),
                    palette.secondary.copy(alpha = if (isFocused) 0.12f else 0.05f),
                    Color.Transparent
                ),
                center = Offset(cx - unit * 0.08f, cy - unit * 0.06f),
                radius = unit * 0.78f
            ),
            radius = unit * 0.78f,
            center = Offset(cx - unit * 0.08f, cy - unit * 0.06f)
        )

        when (category) {
            SettingsCategory.ROM_FOLDERS -> drawRomFoldersCategoryArt(cx, cy, unit, palette)
            SettingsCategory.LIBRARY -> drawLibraryStorageArt(cx, cy, unit, palette)
            SettingsCategory.EMULATORS -> drawChipAndroidGearArt(cx, cy, unit, palette)
            SettingsCategory.DISPLAY -> drawDualScreenClamshellArt(cx, cy, unit, palette)
            SettingsCategory.BOTTOM_DOCK -> drawBottomDockCategoryArt(cx, cy, unit, palette)
            SettingsCategory.CONTROLS -> drawGamepadSwatchesArt(cx, cy, unit, palette)
            SettingsCategory.THEME_VISUALS -> drawThemeVisualsCategoryArt(cx, cy, unit, palette)
            SettingsCategory.ANDROID_APPS -> drawAndroidAppsCategoryArt(cx, cy, unit, palette)
            SettingsCategory.ACCOUNTS -> drawCloudTrophyShieldArt(cx, cy, unit, palette)
            SettingsCategory.RETROACHIEVEMENTS -> drawRetroAchievementsCategoryArt(cx, cy, unit, palette)
            SettingsCategory.ARTWORK_SCRAPERS -> drawArtworkScrapersCategoryArt(cx, cy, unit, palette)
            SettingsCategory.LAUNCHER_SETUP -> drawLauncherSetupCategoryArt(cx, cy, unit, palette)
            SettingsCategory.PERMISSIONS_ROLES -> drawPermissionsRolesCategoryArt(cx, cy, unit, palette)
            SettingsCategory.BACKUPS_VAULT -> drawBackupsVaultCategoryArt(cx, cy, unit, palette)
            SettingsCategory.DOWNLOADS_NETWORK -> drawDownloadsNetworkCategoryArt(cx, cy, unit, palette)
            SettingsCategory.DEVICE_TELEMETRY -> drawDeviceTelemetryCategoryArt(cx, cy, unit, palette)
            SettingsCategory.DIAGNOSTICS_LOGS -> drawDiagnosticsLogsCategoryArt(cx, cy, unit, palette)
            SettingsCategory.ABOUT -> drawAboutDiagnosticsArt(cx, cy, unit, palette)
        }
    }
}

/**
 * 1. Library & Storage: Electric Violet/Magenta cartridge + Cyan microSD card + neon folder stack.
 */
private fun DrawScope.drawLibraryStorageArt(
    cx: Float,
    cy: Float,
    u: Float,
    p: CategoryArtPalette
) {
    val folderLeft = cx - u * 0.62f
    val folderTop = cy - u * 0.26f
    val folderW = u * 0.56f
    val folderH = u * 0.48f

    val backTabPath = Path().apply {
        val x = folderLeft - u * 0.05f
        val y = folderTop - u * 0.08f
        moveTo(x, y + folderH * 0.18f)
        lineTo(x + folderW * 0.08f, y)
        lineTo(x + folderW * 0.42f, y)
        lineTo(x + folderW * 0.50f, y + folderH * 0.16f)
        lineTo(x + folderW, y + folderH * 0.16f)
        lineTo(x + folderW, y + folderH)
        lineTo(x, y + folderH)
        close()
    }
    drawPath(
        path = backTabPath,
        brush = Brush.verticalGradient(
            colors = listOf(lerp(p.shellTop, p.tertiary, 0.22f), p.shellBottom),
            startY = folderTop - u * 0.08f,
            endY = folderTop + folderH
        )
    )
    drawPath(
        path = backTabPath,
        color = p.tertiary.copy(alpha = 0.56f),
        style = Stroke(width = p.strokePx * 0.85f, join = StrokeJoin.Round)
    )

    val frontFolderPath = Path().apply {
        val x = folderLeft
        val y = folderTop
        moveTo(x, y + folderH * 0.20f)
        lineTo(x + folderW * 0.07f, y)
        lineTo(x + folderW * 0.44f, y)
        lineTo(x + folderW * 0.52f, y + folderH * 0.18f)
        lineTo(x + folderW, y + folderH * 0.18f)
        lineTo(x + folderW, y + folderH)
        lineTo(x, y + folderH)
        close()
    }
    drawPath(
        path = frontFolderPath,
        brush = Brush.verticalGradient(
            colors = listOf(lerp(p.shellTop, p.primary, 0.26f), p.shellBottom),
            startY = folderTop,
            endY = folderTop + folderH
        )
    )
    drawPath(
        path = frontFolderPath,
        brush = Brush.linearGradient(
            colors = listOf(p.secondary, p.primary, p.tertiary),
            start = Offset(folderLeft, folderTop),
            end = Offset(folderLeft + folderW, folderTop + folderH)
        ),
        style = Stroke(width = p.strokePx, join = StrokeJoin.Round)
    )
    drawLine(
        brush = Brush.horizontalGradient(listOf(p.tertiary, p.secondary)),
        start = Offset(folderLeft + folderW * 0.14f, folderTop + folderH * 0.34f),
        end = Offset(folderLeft + folderW * 0.78f, folderTop + folderH * 0.34f),
        strokeWidth = p.strokePx * 1.1f,
        cap = StrokeCap.Round
    )

    // Center Hero: Cyberpunk Game Cartridge
    val cartW = u * 0.62f
    val cartH = u * 0.74f
    val cartLeft = cx - cartW * 0.52f
    val cartTop = cy - cartH * 0.52f
    val notch = u * 0.10f

    val cartPath = Path().apply {
        moveTo(cartLeft + u * 0.05f, cartTop)
        lineTo(cartLeft + cartW - notch, cartTop)
        lineTo(cartLeft + cartW, cartTop + notch)
        lineTo(cartLeft + cartW, cartTop + cartH - u * 0.05f)
        lineTo(cartLeft + cartW - u * 0.05f, cartTop + cartH)
        lineTo(cartLeft + u * 0.05f, cartTop + cartH)
        lineTo(cartLeft, cartTop + cartH - u * 0.05f)
        lineTo(cartLeft, cartTop + u * 0.05f)
        close()
    }
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.54f),
        topLeft = Offset(cartLeft - u * 0.02f, cartTop + u * 0.04f),
        size = Size(cartW + u * 0.04f, cartH),
        cornerRadius = CornerRadius(u * 0.06f)
    )
    drawPath(
        path = cartPath,
        brush = Brush.verticalGradient(
            colors = listOf(p.shellTop, p.shellBottom),
            startY = cartTop,
            endY = cartTop + cartH
        )
    )
    for (i in 0..2) {
        val gy = cartTop + u * (0.065f + i * 0.042f)
        drawLine(
            color = if (i == 0) p.primary.copy(alpha = 0.75f) else p.silverMid.copy(alpha = 0.55f),
            start = Offset(cartLeft + u * 0.08f, gy),
            end = Offset(cartLeft + cartW - notch - u * 0.04f, gy),
            strokeWidth = p.strokePx * 0.85f,
            cap = StrokeCap.Round
        )
    }

    val lblX = cartLeft + u * 0.08f
    val lblY = cartTop + u * 0.22f
    val lblW = cartW - u * 0.16f
    val lblH = cartH * 0.46f
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(p.primary, p.secondary, p.tertiary.copy(alpha = 0.88f)),
            start = Offset(lblX, lblY),
            end = Offset(lblX + lblW, lblY + lblH)
        ),
        topLeft = Offset(lblX, lblY),
        size = Size(lblW, lblH),
        cornerRadius = CornerRadius(u * 0.045f)
    )
    drawRoundRect(
        color = p.recess.copy(alpha = 0.46f),
        topLeft = Offset(lblX + lblW * 0.08f, lblY + lblH * 0.56f),
        size = Size(lblW * 0.84f, lblH * 0.32f),
        cornerRadius = CornerRadius(u * 0.02f)
    )
    drawCircle(
        color = InfinityColors.RaAccent.copy(alpha = 0.94f),
        radius = lblH * 0.16f,
        center = Offset(lblX + lblW * 0.28f, lblY + lblH * 0.34f)
    )
    drawLine(
        color = Color.White.copy(alpha = 0.92f),
        start = Offset(lblX + lblW * 0.50f, lblY + lblH * 0.28f),
        end = Offset(lblX + lblW * 0.86f, lblY + lblH * 0.28f),
        strokeWidth = p.strokePx * 1.15f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = p.silverLight.copy(alpha = 0.80f),
        start = Offset(lblX + lblW * 0.50f, lblY + lblH * 0.44f),
        end = Offset(lblX + lblW * 0.76f, lblY + lblH * 0.44f),
        strokeWidth = p.strokePx * 0.9f,
        cap = StrokeCap.Round
    )

    // Gold-plated cartridge pins
    val pinStripY = cartTop + cartH - u * 0.11f
    val pinCount = 6
    val pinSpan = cartW - u * 0.20f
    val pinStep = pinSpan / pinCount
    for (i in 0 until pinCount) {
        val px = cartLeft + u * 0.11f + i * pinStep
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(InfinityColors.RaAccent, InfinityColors.RaSecondary)),
            topLeft = Offset(px, pinStripY),
            size = Size(pinStep * 0.58f, u * 0.08f),
            cornerRadius = CornerRadius(u * 0.015f)
        )
    }
    drawPath(
        path = cartPath,
        brush = Brush.linearGradient(
            colors = listOf(p.highlight, p.secondary, p.primary),
            start = Offset(cartLeft, cartTop),
            end = Offset(cartLeft + cartW, cartTop + cartH)
        ),
        style = Stroke(width = p.strokePx * 1.1f, join = StrokeJoin.Round)
    )

    // Front-right overlap: Electric Cyan microSD Card
    val sdW = u * 0.42f
    val sdH = u * 0.52f
    val sdLeft = cx + u * 0.20f
    val sdTop = cy - u * 0.06f
    val sdChamfer = sdW * 0.28f

    val sdPath = Path().apply {
        moveTo(sdLeft + u * 0.04f, sdTop)
        lineTo(sdLeft + sdW - sdChamfer, sdTop)
        lineTo(sdLeft + sdW, sdTop + sdChamfer)
        lineTo(sdLeft + sdW, sdTop + sdH - u * 0.04f)
        lineTo(sdLeft + sdW - u * 0.04f, sdTop + sdH)
        lineTo(sdLeft + u * 0.04f, sdTop + sdH)
        lineTo(sdLeft, sdTop + sdH - u * 0.04f)
        lineTo(sdLeft, sdTop + sdH * 0.42f)
        lineTo(sdLeft + u * 0.03f, sdTop + sdH * 0.36f)
        lineTo(sdLeft + u * 0.03f, sdTop + sdH * 0.22f)
        lineTo(sdLeft, sdTop + sdH * 0.18f)
        lineTo(sdLeft, sdTop + u * 0.04f)
        close()
    }
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.55f),
        topLeft = Offset(sdLeft - u * 0.03f, sdTop + u * 0.03f),
        size = Size(sdW + u * 0.02f, sdH),
        cornerRadius = CornerRadius(u * 0.05f)
    )
    drawPath(
        path = sdPath,
        brush = Brush.verticalGradient(
            colors = listOf(lerp(p.shellTop, p.tertiary, 0.22f), Color(0xFF0A0D18)),
            startY = sdTop,
            endY = sdTop + sdH
        )
    )
    for (i in 0..3) {
        val cxPin = sdLeft + u * 0.065f + i * (sdW * 0.155f)
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(InfinityColors.RaAccent, InfinityColors.RaSecondary)),
            topLeft = Offset(cxPin, sdTop + u * 0.05f),
            size = Size(sdW * 0.095f, sdH * 0.18f),
            cornerRadius = CornerRadius(u * 0.015f)
        )
    }
    drawRoundRect(
        brush = Brush.horizontalGradient(colors = listOf(p.tertiary, p.primary, p.secondary)),
        topLeft = Offset(sdLeft + u * 0.06f, sdTop + sdH * 0.48f),
        size = Size(sdW - u * 0.12f, sdH * 0.36f),
        cornerRadius = CornerRadius(u * 0.03f)
    )
    drawLine(
        color = Color.White.copy(alpha = 0.85f),
        start = Offset(sdLeft + u * 0.11f, sdTop + sdH * 0.61f),
        end = Offset(sdLeft + sdW - u * 0.11f, sdTop + sdH * 0.61f),
        strokeWidth = p.strokePx * 1.1f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color.White.copy(alpha = 0.60f),
        start = Offset(sdLeft + u * 0.11f, sdTop + sdH * 0.73f),
        end = Offset(sdLeft + sdW - u * 0.19f, sdTop + sdH * 0.73f),
        strokeWidth = p.strokePx * 0.9f,
        cap = StrokeCap.Round
    )
    drawPath(
        path = sdPath,
        brush = Brush.linearGradient(
            colors = listOf(p.highlight, p.tertiary, p.secondary),
            start = Offset(sdLeft, sdTop),
            end = Offset(sdLeft + sdW, sdTop + sdH)
        ),
        style = Stroke(width = p.strokePx * 1.05f, join = StrokeJoin.Round)
    )
}

/**
 * 2. Display & Dual-Screen: High-voltage Cyan/Plasma clamshell with multi-color card showcase & RGB ABXY.
 */
private fun DrawScope.drawDualScreenClamshellArt(
    cx: Float,
    cy: Float,
    u: Float,
    p: CategoryArtPalette
) {
    val topShellW = u * 1.10f
    val topShellH = u * 0.46f
    val topLeft = Offset(cx - topShellW * 0.5f, cy - u * 0.46f)

    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(p.shellTop, p.shellBottom),
            startY = topLeft.y,
            endY = topLeft.y + topShellH
        ),
        topLeft = topLeft,
        size = Size(topShellW, topShellH),
        cornerRadius = CornerRadius(u * 0.09f)
    )
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(p.highlight, p.primary, p.secondary, p.tertiary),
            start = topLeft,
            end = Offset(topLeft.x + topShellW, topLeft.y + topShellH)
        ),
        topLeft = topLeft,
        size = Size(topShellW, topShellH),
        cornerRadius = CornerRadius(u * 0.09f),
        style = Stroke(width = p.strokePx * 1.1f)
    )

    val topScrPadX = u * 0.08f
    val topScrPadY = u * 0.055f
    val topScrPos = Offset(topLeft.x + topScrPadX, topLeft.y + topScrPadY)
    val topScrSize = Size(topShellW - topScrPadX * 2f, topShellH - topScrPadY * 2f)
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                p.recess,
                lerp(p.recess, p.primary, if (p.isFocused) 0.34f else 0.20f),
                lerp(p.recess, p.tertiary, if (p.isFocused) 0.24f else 0.14f)
            ),
            start = topScrPos,
            end = Offset(topScrPos.x + topScrSize.width, topScrPos.y + topScrSize.height)
        ),
        topLeft = topScrPos,
        size = topScrSize,
        cornerRadius = CornerRadius(u * 0.045f)
    )
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(p.primary, p.secondary, p.tertiary)),
        topLeft = topScrPos,
        size = topScrSize,
        cornerRadius = CornerRadius(u * 0.045f),
        style = Stroke(width = p.strokePx * 0.85f)
    )
    val miniCardH = topScrSize.height * 0.56f
    val miniCardW = topScrSize.width * 0.22f
    val miniY = topScrPos.y + topScrSize.height * 0.24f
    val cardAccents = listOf(InfinityColors.LocalLibraryAccent, p.primary, InfinityColors.RommAccent)
    for (i in -1..1) {
        val isCenter = i == 0
        val cardScale = if (isCenter) 1.16f else 0.88f
        val cw = miniCardW * cardScale
        val ch = miniCardH * cardScale
        val mx = cx + i * (miniCardW * 1.25f) - cw * 0.5f
        val my = miniY + (miniCardH - ch) * 0.5f
        val cCol = cardAccents[i + 1]
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(lerp(cCol, Color.White, 0.2f), cCol.copy(alpha = 0.72f))),
            topLeft = Offset(mx, my),
            size = Size(cw, ch),
            cornerRadius = CornerRadius(u * 0.022f)
        )
    }

    // Central Cylindrical Hinge
    val hingeW = topShellW * 0.90f
    val hingeH = u * 0.085f
    val hingePos = Offset(cx - hingeW * 0.5f, topLeft.y + topShellH - u * 0.01f)
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(lerp(Color(0xFF333C56), p.primary, 0.20f), Color(0xFF151A2B), Color(0xFF0A0D18)),
            startY = hingePos.y,
            endY = hingePos.y + hingeH
        ),
        topLeft = hingePos,
        size = Size(hingeW, hingeH),
        cornerRadius = CornerRadius(hingeH * 0.5f)
    )
    drawLine(
        brush = Brush.horizontalGradient(listOf(p.primary.copy(alpha = 0.65f), p.silverLight, p.tertiary.copy(alpha = 0.65f))),
        start = Offset(hingePos.x + u * 0.08f, hingePos.y + hingeH * 0.30f),
        end = Offset(hingePos.x + hingeW - u * 0.08f, hingePos.y + hingeH * 0.30f),
        strokeWidth = p.strokePx * 0.7f,
        cap = StrokeCap.Round
    )
    drawCircle(p.primary, u * 0.022f, Offset(hingePos.x + hingeW - u * 0.08f, hingePos.y + hingeH * 0.52f))
    drawCircle(InfinityColors.SettingsAccent, u * 0.018f, Offset(hingePos.x + hingeW - u * 0.14f, hingePos.y + hingeH * 0.52f))

    // Bottom Clamshell Deck
    val botShellW = u * 1.14f
    val botShellH = u * 0.42f
    val botLeft = Offset(cx - botShellW * 0.5f, hingePos.y + hingeH - u * 0.01f)
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(p.shellTop, p.shellBottom),
            startY = botLeft.y,
            endY = botLeft.y + botShellH
        ),
        topLeft = botLeft,
        size = Size(botShellW, botShellH),
        cornerRadius = CornerRadius(u * 0.10f)
    )
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(p.secondary, p.primary, p.tertiary),
            start = botLeft,
            end = Offset(botLeft.x + botShellW, botLeft.y + botShellH)
        ),
        topLeft = botLeft,
        size = Size(botShellW, botShellH),
        cornerRadius = CornerRadius(u * 0.10f),
        style = Stroke(width = p.strokePx * 1.05f)
    )

    // Bottom 31:27 Companion Screen with multi-color bento tiles
    val botScrW = botShellW * 0.44f
    val botScrH = botShellH * 0.78f
    val botScrPos = Offset(cx - botScrW * 0.5f, botLeft.y + (botShellH - botScrH) * 0.5f)
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(p.recess, lerp(p.recess, p.secondary, 0.24f)),
            start = botScrPos,
            end = Offset(botScrPos.x + botScrW, botScrPos.y + botScrH)
        ),
        topLeft = botScrPos,
        size = Size(botScrW, botScrH),
        cornerRadius = CornerRadius(u * 0.04f)
    )
    drawRoundRect(
        color = p.primary.copy(alpha = 0.75f),
        topLeft = botScrPos,
        size = Size(botScrW, botScrH),
        cornerRadius = CornerRadius(u * 0.04f),
        style = Stroke(width = p.strokePx * 0.75f)
    )
    val tileW = botScrW * 0.39f
    val tileH = botScrH * 0.34f
    val tilePadX = botScrW * 0.08f
    val tilePadY = botScrH * 0.11f
    val bentoColors = listOf(
        p.primary,
        InfinityColors.LocalLibraryAccent,
        InfinityColors.RommAccent,
        InfinityColors.SettingsAccent
    )
    for (r in 0..1) {
        for (c in 0..1) {
            val col = bentoColors[r * 2 + c]
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(col, col.copy(alpha = 0.55f))),
                topLeft = Offset(
                    botScrPos.x + tilePadX + c * (tileW + botScrW * 0.06f),
                    botScrPos.y + tilePadY + r * (tileH + botScrH * 0.09f)
                ),
                size = Size(tileW, tileH),
                cornerRadius = CornerRadius(u * 0.015f)
            )
        }
    }

    // Left controls
    val leftControlX = botLeft.x + botShellW * 0.145f
    val dpadY = botLeft.y + botShellH * 0.36f
    val arm = u * 0.075f
    val thick = u * 0.032f
    drawRoundRect(p.silverLight, Offset(leftControlX - arm, dpadY - thick * 0.5f), Size(arm * 2f, thick), CornerRadius(thick * 0.35f))
    drawRoundRect(p.silverLight, Offset(leftControlX - thick * 0.5f, dpadY - arm), Size(thick, arm * 2f), CornerRadius(thick * 0.35f))
    val leftStickCenter = Offset(leftControlX + u * 0.055f, botLeft.y + botShellH * 0.72f)
    drawCircle(p.recess, u * 0.056f, leftStickCenter)
    drawCircle(p.primary, u * 0.056f, leftStickCenter, style = Stroke(width = p.strokePx * 0.9f))

    // Right controls: Multi-color cyberpunk ABXY + neon ring stick
    val rightControlX = botLeft.x + botShellW * 0.855f
    val abxyY = botLeft.y + botShellH * 0.36f
    val btnR = u * 0.025f
    val btnSpread = u * 0.060f
    drawCircle(InfinityColors.RaAccent, btnR, Offset(rightControlX, abxyY - btnSpread))
    drawCircle(InfinityColors.SettingsAccent, btnR, Offset(rightControlX, abxyY + btnSpread))
    drawCircle(InfinityColors.DownloadsSecondary, btnR, Offset(rightControlX - btnSpread, abxyY))
    drawCircle(InfinityColors.RommAccent, btnR, Offset(rightControlX + btnSpread, abxyY))
    val rightStickCenter = Offset(rightControlX - u * 0.055f, botLeft.y + botShellH * 0.72f)
    drawCircle(p.recess, u * 0.056f, rightStickCenter)
    drawCircle(p.tertiary, u * 0.056f, rightStickCenter, style = Stroke(width = p.strokePx * 0.9f))
}

/**
 * 3. Accounts & Services: Coral-Orange/Amber cloud rack + glowing Trophy Gold shield & chalice.
 */
private fun DrawScope.drawCloudTrophyShieldArt(
    cx: Float,
    cy: Float,
    u: Float,
    p: CategoryArtPalette
) {
    val cloudCx = cx - u * 0.16f
    val cloudCy = cy - u * 0.08f
    val cloudW = u * 0.94f
    val cloudH = u * 0.56f

    for (i in 0..1) {
        val arcR = u * (0.14f + i * 0.085f)
        drawArc(
            color = if (i == 0) p.tertiary else p.primary.copy(alpha = 0.72f),
            startAngle = 205f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = Offset(cloudCx - cloudW * 0.42f - arcR * 0.5f, cloudCy - cloudH * 0.52f - arcR * 0.5f),
            size = Size(arcR, arcR),
            style = Stroke(width = p.strokePx * 1.0f, cap = StrokeCap.Round)
        )
    }

    val cloudPath = Path().apply {
        val baseY = cloudCy + cloudH * 0.36f
        val leftX = cloudCx - cloudW * 0.44f
        val rightX = cloudCx + cloudW * 0.42f
        moveTo(leftX + u * 0.12f, baseY)
        lineTo(rightX - u * 0.10f, baseY)
        cubicTo(rightX + u * 0.08f, baseY, rightX + u * 0.08f, baseY - u * 0.24f, rightX - u * 0.10f, baseY - u * 0.26f)
        cubicTo(rightX - u * 0.08f, cloudCy - cloudH * 0.46f, cloudCx + u * 0.08f, cloudCy - cloudH * 0.54f, cloudCx - u * 0.04f, cloudCy - cloudH * 0.38f)
        cubicTo(cloudCx - u * 0.24f, cloudCy - cloudH * 0.52f, leftX + u * 0.02f, cloudCy - cloudH * 0.24f, leftX + u * 0.04f, baseY - u * 0.22f)
        cubicTo(leftX - u * 0.10f, baseY - u * 0.20f, leftX - u * 0.10f, baseY, leftX + u * 0.12f, baseY)
        close()
    }
    drawPath(
        path = cloudPath,
        brush = Brush.verticalGradient(
            colors = listOf(p.shellTop, p.shellBottom),
            startY = cloudCy - cloudH * 0.52f,
            endY = cloudCy + cloudH * 0.38f
        )
    )
    drawPath(
        path = cloudPath,
        brush = Brush.linearGradient(
            colors = listOf(p.primary, p.secondary, p.tertiary),
            start = Offset(cloudCx - cloudW * 0.5f, cloudCy - cloudH * 0.5f),
            end = Offset(cloudCx + cloudW * 0.5f, cloudCy + cloudH * 0.4f)
        ),
        style = Stroke(width = p.strokePx * 1.1f, join = StrokeJoin.Round)
    )

    val rackW = u * 0.52f
    val rackH = u * 0.13f
    val rackX = cloudCx - rackW * 0.56f
    for (r in 0..1) {
        val ry = cloudCy - u * 0.09f + r * (rackH + u * 0.055f)
        drawRoundRect(p.recess.copy(alpha = 0.90f), Offset(rackX, ry), Size(rackW, rackH), CornerRadius(u * 0.03f))
        drawRoundRect(
            color = if (r == 0) p.primary.copy(alpha = 0.60f) else p.tertiary.copy(alpha = 0.55f),
            topLeft = Offset(rackX, ry),
            size = Size(rackW, rackH),
            cornerRadius = CornerRadius(u * 0.03f),
            style = Stroke(width = p.strokePx * 0.7f)
        )
        drawCircle(if (r == 0) p.primary else p.tertiary, u * 0.022f, Offset(rackX + u * 0.065f, ry + rackH * 0.5f))
        drawCircle(InfinityColors.SettingsAccent, u * 0.017f, Offset(rackX + u * 0.125f, ry + rackH * 0.5f))
        drawLine(
            brush = Brush.horizontalGradient(listOf(p.secondary.copy(alpha = 0.72f), p.silverMid.copy(alpha = 0.4f))),
            start = Offset(rackX + u * 0.20f, ry + rackH * 0.5f),
            end = Offset(rackX + rackW - u * 0.06f, ry + rackH * 0.5f),
            strokeWidth = p.strokePx * 0.9f,
            cap = StrokeCap.Round
        )
    }

    // Front-right Hero: Trophy / Achievement Shield Emblem
    val shCx = cx + u * 0.30f
    val shCy = cy + u * 0.12f
    val shW = u * 0.54f
    val shH = u * 0.62f

    val shieldPath = Path().apply {
        val topY = shCy - shH * 0.50f
        moveTo(shCx, topY)
        lineTo(shCx + shW * 0.48f, topY + shH * 0.14f)
        lineTo(shCx + shW * 0.44f, shCy + shH * 0.08f)
        cubicTo(shCx + shW * 0.38f, shCy + shH * 0.34f, shCx + shW * 0.14f, shCy + shH * 0.44f, shCx, shCy + shH * 0.52f)
        cubicTo(shCx - shW * 0.14f, shCy + shH * 0.44f, shCx - shW * 0.38f, shCy + shH * 0.34f, shCx - shW * 0.44f, shCy + shH * 0.08f)
        lineTo(shCx - shW * 0.48f, topY + shH * 0.14f)
        close()
    }
    drawCircle(Color.Black.copy(alpha = 0.54f), shW * 0.54f, Offset(shCx - u * 0.02f, shCy + u * 0.03f))
    drawPath(
        path = shieldPath,
        brush = Brush.verticalGradient(
            colors = listOf(lerp(Color(0xFF232638), p.primary, 0.20f), Color(0xFF0A0D18)),
            startY = shCy - shH * 0.5f,
            endY = shCy + shH * 0.52f
        )
    )
    drawPath(
        path = shieldPath,
        brush = Brush.linearGradient(
            colors = listOf(p.highlight, InfinityColors.RaAccent, p.primary),
            start = Offset(shCx - shW * 0.45f, shCy - shH * 0.45f),
            end = Offset(shCx + shW * 0.45f, shCy + shH * 0.50f)
        ),
        style = Stroke(width = p.strokePx * 1.2f, join = StrokeJoin.Round)
    )

    // Radiant Gold Trophy Chalice
    val cupTop = shCy - shH * 0.24f
    val cupW = shW * 0.42f
    val cupH = shH * 0.27f
    val goldBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFFFFF3B0), InfinityColors.RaAccent, InfinityColors.RommSecondary),
        startY = cupTop,
        endY = shCy + shH * 0.30f
    )
    drawArc(
        brush = goldBrush,
        startAngle = 90f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(shCx - cupW * 0.82f, cupTop + cupH * 0.10f),
        size = Size(cupW * 0.42f, cupH * 0.62f),
        style = Stroke(width = p.strokePx * 1.0f, cap = StrokeCap.Round)
    )
    drawArc(
        brush = goldBrush,
        startAngle = -90f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(shCx + cupW * 0.40f, cupTop + cupH * 0.10f),
        size = Size(cupW * 0.42f, cupH * 0.62f),
        style = Stroke(width = p.strokePx * 1.0f, cap = StrokeCap.Round)
    )
    val cupPath = Path().apply {
        moveTo(shCx - cupW * 0.5f, cupTop)
        lineTo(shCx + cupW * 0.5f, cupTop)
        lineTo(shCx + cupW * 0.36f, cupTop + cupH * 0.72f)
        cubicTo(shCx + cupW * 0.26f, cupTop + cupH, shCx - cupW * 0.26f, cupTop + cupH, shCx - cupW * 0.36f, cupTop + cupH * 0.72f)
        close()
    }
    drawPath(path = cupPath, brush = goldBrush)
    drawLine(
        brush = goldBrush,
        start = Offset(shCx, cupTop + cupH * 0.95f),
        end = Offset(shCx, cupTop + cupH * 1.48f),
        strokeWidth = p.strokePx * 1.6f,
        cap = StrokeCap.Round
    )
    drawRoundRect(
        brush = goldBrush,
        topLeft = Offset(shCx - cupW * 0.38f, cupTop + cupH * 1.42f),
        size = Size(cupW * 0.76f, u * 0.055f),
        cornerRadius = CornerRadius(u * 0.02f)
    )
    drawSparkleStar(Offset(shCx + shW * 0.44f, shCy - shH * 0.42f), u * 0.085f, InfinityColors.RaAccent)
    drawSparkleStar(Offset(cloudCx - cloudW * 0.44f, cloudCy - cloudH * 0.20f), u * 0.06f, p.tertiary)
}

/**
 * 4. Emulators & Android: Gold-plated silicon processor + Cyber Emerald Android gear badge.
 */
private fun DrawScope.drawChipAndroidGearArt(
    cx: Float,
    cy: Float,
    u: Float,
    p: CategoryArtPalette
) {
    val chipSize = u * 0.64f
    val chipCx = cx - u * 0.18f
    val chipCy = cy - u * 0.02f
    val chipLeft = chipCx - chipSize * 0.5f
    val chipTop = chipCy - chipSize * 0.5f

    val pinCount = 4
    val pinLen = u * 0.095f
    val pinStep = (chipSize * 0.66f) / (pinCount - 1).coerceAtLeast(1)
    val pinStartOffset = chipSize * 0.17f
    val pinBrush = Brush.linearGradient(listOf(p.primary, p.secondary))
    for (i in 0 until pinCount) {
        val offset = pinStartOffset + i * pinStep
        drawLine(pinBrush, Offset(chipLeft + offset, chipTop - pinLen), Offset(chipLeft + offset, chipTop), p.strokePx * 1.25f, StrokeCap.Round)
        drawLine(pinBrush, Offset(chipLeft + offset, chipTop + chipSize), Offset(chipLeft + offset, chipTop + chipSize + pinLen), p.strokePx * 1.25f, StrokeCap.Round)
        drawLine(pinBrush, Offset(chipLeft - pinLen, chipTop + offset), Offset(chipLeft, chipTop + offset), p.strokePx * 1.25f, StrokeCap.Round)
        drawLine(pinBrush, Offset(chipLeft + chipSize, chipTop + offset), Offset(chipLeft + chipSize + pinLen, chipTop + offset), p.strokePx * 1.25f, StrokeCap.Round)
    }

    drawRoundRect(
        brush = Brush.verticalGradient(colors = listOf(p.shellTop, p.shellBottom), startY = chipTop, endY = chipTop + chipSize),
        topLeft = Offset(chipLeft, chipTop),
        size = Size(chipSize, chipSize),
        cornerRadius = CornerRadius(u * 0.075f)
    )
    drawRoundRect(
        brush = Brush.linearGradient(colors = listOf(p.highlight, p.primary, p.secondary), start = Offset(chipLeft, chipTop), end = Offset(chipLeft + chipSize, chipTop + chipSize)),
        topLeft = Offset(chipLeft, chipTop),
        size = Size(chipSize, chipSize),
        cornerRadius = CornerRadius(u * 0.075f),
        style = Stroke(width = p.strokePx * 1.1f)
    )

    val dieSize = chipSize * 0.52f
    val diePos = Offset(chipCx - dieSize * 0.5f, chipCy - dieSize * 0.5f)
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(p.primary, p.secondary, InfinityColors.RommAccent.copy(alpha = 0.85f)),
            start = diePos,
            end = Offset(diePos.x + dieSize, diePos.y + dieSize)
        ),
        topLeft = diePos,
        size = Size(dieSize, dieSize),
        cornerRadius = CornerRadius(u * 0.045f)
    )
    drawLine(
        color = Color.White.copy(alpha = 0.78f),
        start = Offset(diePos.x + dieSize * 0.22f, diePos.y + dieSize * 0.76f),
        end = Offset(diePos.x + dieSize * 0.76f, diePos.y + dieSize * 0.22f),
        strokeWidth = p.strokePx * 1.15f,
        cap = StrokeCap.Round
    )
    drawCircle(p.tertiary, u * 0.032f, Offset(chipLeft + chipSize * 0.16f, chipTop + chipSize * 0.16f))

    // Front-right Hero: Metallic Gear + Cyber Emerald Android Robot Head
    val gearCx = cx + u * 0.30f
    val gearCy = cy + u * 0.13f
    val gearOuterR = u * 0.31f
    val gearInnerR = u * 0.23f

    drawCircle(Color.Black.copy(alpha = 0.54f), gearOuterR * 1.05f, Offset(gearCx - u * 0.02f, gearCy + u * 0.03f))

    val teeth = 8
    val gearPath = Path()
    for (i in 0 until teeth) {
        val baseAngle = (i * 2.0 * PI / teeth)
        val step = (2.0 * PI / teeth)
        val a0 = baseAngle
        val a1 = baseAngle + step * 0.18
        val a2 = baseAngle + step * 0.44
        val a3 = baseAngle + step * 0.62
        val pts = listOf(
            Offset(gearCx + (gearInnerR * cos(a0)).toFloat(), gearCy + (gearInnerR * sin(a0)).toFloat()),
            Offset(gearCx + (gearOuterR * cos(a1)).toFloat(), gearCy + (gearOuterR * sin(a1)).toFloat()),
            Offset(gearCx + (gearOuterR * cos(a2)).toFloat(), gearCy + (gearOuterR * sin(a2)).toFloat()),
            Offset(gearCx + (gearInnerR * cos(a3)).toFloat(), gearCy + (gearInnerR * sin(a3)).toFloat())
        )
        if (i == 0) gearPath.moveTo(pts[0].x, pts[0].y) else gearPath.lineTo(pts[0].x, pts[0].y)
        gearPath.lineTo(pts[1].x, pts[1].y)
        gearPath.lineTo(pts[2].x, pts[2].y)
        gearPath.lineTo(pts[3].x, pts[3].y)
    }
    gearPath.close()

    drawPath(
        path = gearPath,
        brush = Brush.verticalGradient(colors = listOf(Color(0xFF2D3348), Color(0xFF121622)), startY = gearCy - gearOuterR, endY = gearCy + gearOuterR)
    )
    drawPath(
        path = gearPath,
        brush = Brush.linearGradient(colors = listOf(p.primary, p.tertiary, p.silverLight), start = Offset(gearCx - gearOuterR, gearCy - gearOuterR), end = Offset(gearCx + gearOuterR, gearCy + gearOuterR)),
        style = Stroke(width = p.strokePx * 1.05f, join = StrokeJoin.Round)
    )
    drawCircle(p.recess, gearInnerR * 0.84f, Offset(gearCx, gearCy))

    val headR = gearInnerR * 0.56f
    val headBaseY = gearCy + headR * 0.36f
    drawLine(p.tertiary, Offset(gearCx - headR * 0.42f, headBaseY - headR * 0.72f), Offset(gearCx - headR * 0.72f, headBaseY - headR * 1.18f), p.strokePx * 1.1f, StrokeCap.Round)
    drawLine(p.tertiary, Offset(gearCx + headR * 0.42f, headBaseY - headR * 0.72f), Offset(gearCx + headR * 0.72f, headBaseY - headR * 1.18f), p.strokePx * 1.1f, StrokeCap.Round)
    val domePath = Path().apply {
        arcTo(Rect(gearCx - headR, headBaseY - headR, gearCx + headR, headBaseY + headR), 180f, 180f, false)
        close()
    }
    drawPath(
        path = domePath,
        brush = Brush.verticalGradient(colors = listOf(InfinityColors.SettingsAccent, InfinityColors.SettingsSecondary), startY = headBaseY - headR, endY = headBaseY)
    )
    drawCircle(p.recess, headR * 0.14f, Offset(gearCx - headR * 0.38f, headBaseY - headR * 0.36f))
    drawCircle(p.recess, headR * 0.14f, Offset(gearCx + headR * 0.38f, headBaseY - headR * 0.36f))
}

/**
 * 5. Controls & Appearance: Magenta/Violet ergonomic controller + 5-color prismatic swatch deck.
 */
private fun DrawScope.drawGamepadSwatchesArt(
    cx: Float,
    cy: Float,
    u: Float,
    p: CategoryArtPalette
) {
    val pivot = Offset(cx + u * 0.34f, cy + u * 0.30f)
    val swatchW = u * 0.24f
    val swatchH = u * 0.56f
    val swatches = listOf(
        -42f to InfinityColors.LocalLibraryAccent,
        -22f to InfinityColors.RommAccent,
        -2f to InfinityColors.RaAccent,
        18f to InfinityColors.DownloadsAccent,
        36f to InfinityColors.SettingsAccent
    )
    swatches.forEach { (angleDeg, swatchColor) ->
        rotate(degrees = angleDeg, pivot = pivot) {
            val topLeft = Offset(pivot.x - swatchW * 0.5f, pivot.y - swatchH)
            drawRoundRect(Color.Black.copy(alpha = 0.38f), Offset(topLeft.x + u * 0.015f, topLeft.y + u * 0.02f), Size(swatchW, swatchH), CornerRadius(u * 0.055f))
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(lerp(swatchColor, Color.White, 0.24f), swatchColor, lerp(swatchColor, Color(0xFF0A0B0F), 0.35f)),
                    startY = topLeft.y,
                    endY = topLeft.y + swatchH
                ),
                topLeft = topLeft,
                size = Size(swatchW, swatchH),
                cornerRadius = CornerRadius(u * 0.055f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.55f),
                topLeft = topLeft,
                size = Size(swatchW, swatchH),
                cornerRadius = CornerRadius(u * 0.055f),
                style = Stroke(width = p.strokePx * 0.72f)
            )
            drawLine(
                color = Color.White.copy(alpha = 0.72f),
                start = Offset(topLeft.x + swatchW * 0.26f, topLeft.y + u * 0.075f),
                end = Offset(topLeft.x + swatchW * 0.74f, topLeft.y + u * 0.075f),
                strokeWidth = p.strokePx * 0.85f,
                cap = StrokeCap.Round
            )
        }
    }
    drawCircle(p.recess, u * 0.045f, pivot)
    drawCircle(p.highlight, u * 0.045f, pivot, style = Stroke(width = p.strokePx * 0.8f))

    // Center-left Hero: Cyberpunk Controller
    val padCx = cx - u * 0.16f
    val padCy = cy + u * 0.04f
    val padW = u * 0.92f
    val padH = u * 0.58f

    drawRoundRect(p.secondary.copy(alpha = 0.65f), Offset(padCx - padW * 0.38f, padCy - padH * 0.56f), Size(padW * 0.24f, padH * 0.16f), CornerRadius(u * 0.04f))
    drawRoundRect(p.tertiary.copy(alpha = 0.65f), Offset(padCx + padW * 0.14f, padCy - padH * 0.56f), Size(padW * 0.24f, padH * 0.16f), CornerRadius(u * 0.04f))

    val padPath = Path().apply {
        val topY = padCy - padH * 0.44f
        val midBotY = padCy + padH * 0.20f
        val gripBotY = padCy + padH * 0.54f
        moveTo(padCx - padW * 0.30f, topY)
        lineTo(padCx + padW * 0.30f, topY)
        cubicTo(padCx + padW * 0.46f, topY, padCx + padW * 0.52f, padCy - padH * 0.10f, padCx + padW * 0.46f, gripBotY - u * 0.04f)
        cubicTo(padCx + padW * 0.42f, gripBotY + u * 0.08f, padCx + padW * 0.26f, gripBotY + u * 0.04f, padCx + padW * 0.19f, midBotY)
        lineTo(padCx - padW * 0.19f, midBotY)
        cubicTo(padCx - padW * 0.26f, gripBotY + u * 0.04f, padCx - padW * 0.42f, gripBotY + u * 0.08f, padCx - padW * 0.46f, gripBotY - u * 0.04f)
        cubicTo(padCx - padW * 0.52f, padCy - padH * 0.10f, padCx - padW * 0.46f, topY, padCx - padW * 0.30f, topY)
        close()
    }
    drawRoundRect(Color.Black.copy(alpha = 0.52f), Offset(padCx - padW * 0.46f, padCy - padH * 0.40f), Size(padW * 0.92f, padH * 0.78f), CornerRadius(u * 0.18f))
    drawPath(
        path = padPath,
        brush = Brush.verticalGradient(colors = listOf(p.shellTop, p.shellBottom), startY = padCy - padH * 0.45f, endY = padCy + padH * 0.58f)
    )
    drawPath(
        path = padPath,
        brush = Brush.linearGradient(colors = listOf(p.primary, p.secondary, p.tertiary), start = Offset(padCx - padW * 0.48f, padCy - padH * 0.44f), end = Offset(padCx + padW * 0.48f, padCy + padH * 0.54f)),
        style = Stroke(width = p.strokePx * 1.15f, join = StrokeJoin.Round)
    )

    val dpadX = padCx - padW * 0.27f
    val dpadY = padCy - padH * 0.07f
    val arm = u * 0.082f
    val bar = u * 0.036f
    drawRoundRect(p.silverLight, Offset(dpadX - arm, dpadY - bar * 0.5f), Size(arm * 2f, bar), CornerRadius(bar * 0.35f))
    drawRoundRect(p.silverLight, Offset(dpadX - bar * 0.5f, dpadY - arm), Size(bar, arm * 2f), CornerRadius(bar * 0.35f))

    val stickY = padCy + padH * 0.08f
    val stickR = u * 0.058f
    val leftStick = Offset(padCx - padW * 0.12f, stickY)
    val rightStick = Offset(padCx + padW * 0.12f, stickY)
    drawCircle(p.recess, stickR, leftStick)
    drawCircle(p.tertiary, stickR, leftStick, style = Stroke(width = p.strokePx * 0.95f))
    drawCircle(p.tertiary.copy(alpha = 0.45f), stickR * 0.42f, leftStick)

    drawCircle(p.recess, stickR, rightStick)
    drawCircle(p.primary, stickR, rightStick, style = Stroke(width = p.strokePx * 0.95f))
    drawCircle(p.primary.copy(alpha = 0.45f), stickR * 0.42f, rightStick)

    drawRoundRect(
        brush = Brush.horizontalGradient(InfinityColors.PrismaticRibbonColors),
        topLeft = Offset(padCx - u * 0.055f, padCy - padH * 0.24f),
        size = Size(u * 0.11f, u * 0.034f),
        cornerRadius = CornerRadius(u * 0.02f)
    )

    val abxyX = padCx + padW * 0.27f
    val abxyY = padCy - padH * 0.08f
    val btnR = u * 0.030f
    val spread = u * 0.072f
    drawCircle(InfinityColors.RaAccent, btnR, Offset(abxyX, abxyY - spread))
    drawCircle(InfinityColors.SettingsAccent, btnR, Offset(abxyX, abxyY + spread))
    drawCircle(InfinityColors.DownloadsAccent, btnR, Offset(abxyX - spread, abxyY))
    drawCircle(InfinityColors.RommAccent, btnR, Offset(abxyX + spread, abxyY))
}

/**
 * 6. About & Diagnostics: Holographic Emerald/Cyan telemetry shield + prismatic infinity ribbon & radar wave.
 */
private fun DrawScope.drawAboutDiagnosticsArt(
    cx: Float,
    cy: Float,
    u: Float,
    p: CategoryArtPalette
) {
    // 1. Back-right Holographic Telemetry Panel
    val panelW = u * 0.72f
    val panelH = u * 0.56f
    val panelX = cx + u * 0.02f - panelW * 0.12f
    val panelY = cy - u * 0.34f
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.48f),
        topLeft = Offset(panelX + u * 0.02f, panelY + u * 0.03f),
        size = Size(panelW, panelH),
        cornerRadius = CornerRadius(u * 0.06f)
    )
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(lerp(p.shellTop, p.secondary, 0.20f), p.recess),
            startY = panelY,
            endY = panelY + panelH
        ),
        topLeft = Offset(panelX, panelY),
        size = Size(panelW, panelH),
        cornerRadius = CornerRadius(u * 0.06f)
    )
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.secondary, p.primary, p.tertiary)),
        topLeft = Offset(panelX, panelY),
        size = Size(panelW, panelH),
        cornerRadius = CornerRadius(u * 0.06f),
        style = Stroke(width = p.strokePx * 1.0f)
    )

    // Header traffic dots + pulse waveform
    val dotY = panelY + u * 0.085f
    drawCircle(InfinityColors.RommAccent, u * 0.022f, Offset(panelX + u * 0.09f, dotY))
    drawCircle(InfinityColors.RaAccent, u * 0.022f, Offset(panelX + u * 0.16f, dotY))
    drawCircle(p.primary, u * 0.022f, Offset(panelX + u * 0.23f, dotY))

    val waveY = panelY + panelH * 0.54f
    val wavePath = Path().apply {
        moveTo(panelX + u * 0.09f, waveY)
        lineTo(panelX + panelW * 0.28f, waveY)
        lineTo(panelX + panelW * 0.38f, waveY - panelH * 0.22f)
        lineTo(panelX + panelW * 0.50f, waveY + panelH * 0.20f)
        lineTo(panelX + panelW * 0.62f, waveY - panelH * 0.14f)
        lineTo(panelX + panelW * 0.72f, waveY)
        lineTo(panelX + panelW - u * 0.08f, waveY)
    }
    drawPath(
        path = wavePath,
        brush = Brush.horizontalGradient(listOf(p.primary, p.secondary, p.tertiary)),
        style = Stroke(width = p.strokePx * 1.45f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Mini telemetry bar readout bottom of panel
    val barCols = listOf(p.primary, p.secondary, InfinityColors.RaAccent, InfinityColors.RommAccent)
    barCols.forEachIndexed { idx, col ->
        val bx = panelX + u * 0.12f + idx * u * 0.14f
        val bh = u * (0.06f + ((idx % 2) + 1) * 0.035f)
        drawRoundRect(
            color = col.copy(alpha = 0.88f),
            topLeft = Offset(bx, panelY + panelH - u * 0.06f - bh),
            size = Size(u * 0.075f, bh),
            cornerRadius = CornerRadius(u * 0.018f)
        )
    }

    // 2. Front-left Hero: Diagnostic Core Shield with Prismatic Infinity Ribbon
    val shCx = cx - u * 0.22f
    val shCy = cy + u * 0.10f
    val shW = u * 0.64f
    val shH = u * 0.68f
    val shieldPath = Path().apply {
        val topY = shCy - shH * 0.50f
        moveTo(shCx, topY)
        lineTo(shCx + shW * 0.48f, topY + shH * 0.15f)
        lineTo(shCx + shW * 0.44f, shCy + shH * 0.10f)
        cubicTo(shCx + shW * 0.38f, shCy + shH * 0.34f, shCx + shW * 0.14f, shCy + shH * 0.44f, shCx, shCy + shH * 0.52f)
        cubicTo(shCx - shW * 0.14f, shCy + shH * 0.44f, shCx - shW * 0.38f, shCy + shH * 0.34f, shCx - shW * 0.44f, shCy + shH * 0.10f)
        lineTo(shCx - shW * 0.48f, topY + shH * 0.15f)
        close()
    }
    drawCircle(Color.Black.copy(alpha = 0.54f), shW * 0.56f, Offset(shCx - u * 0.02f, shCy + u * 0.03f))
    drawPath(
        path = shieldPath,
        brush = Brush.verticalGradient(
            colors = listOf(lerp(p.shellTop, p.primary, 0.22f), p.shellBottom),
            startY = shCy - shH * 0.5f,
            endY = shCy + shH * 0.52f
        )
    )
    drawPath(
        path = shieldPath,
        brush = Brush.linearGradient(
            colors = listOf(p.highlight, p.primary, p.secondary),
            start = Offset(shCx - shW * 0.45f, shCy - shH * 0.45f),
            end = Offset(shCx + shW * 0.45f, shCy + shH * 0.50f)
        ),
        style = Stroke(width = p.strokePx * 1.25f, join = StrokeJoin.Round)
    )

    // Prismatic Infinity Loop inside the Hero Shield
    val infW = shW * 0.36f
    val infH = shH * 0.15f
    val infCy = shCy - shH * 0.03f
    val infPath = Path().apply {
        moveTo(shCx, infCy)
        cubicTo(shCx + infW * 0.55f, infCy - infH * 1.45f, shCx + infW * 1.15f, infCy - infH * 0.90f, shCx + infW * 0.92f, infCy)
        cubicTo(shCx + infW * 1.15f, infCy + infH * 0.90f, shCx + infW * 0.55f, infCy + infH * 1.45f, shCx, infCy)
        cubicTo(shCx - infW * 0.55f, infCy - infH * 1.45f, shCx - infW * 1.15f, infCy - infH * 0.90f, shCx - infW * 0.92f, infCy)
        cubicTo(shCx - infW * 1.15f, infCy + infH * 0.90f, shCx - infW * 0.55f, infCy + infH * 1.45f, shCx, infCy)
    }
    drawPath(
        path = infPath,
        brush = Brush.horizontalGradient(
            colors = InfinityColors.PrismaticRibbonColors,
            startX = shCx - infW,
            endX = shCx + infW
        ),
        style = Stroke(width = p.strokePx * 2.15f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawSparkleStar(Offset(shCx + shW * 0.46f, shCy - shH * 0.40f), u * 0.075f, p.primary)
    drawSparkleStar(Offset(panelX + panelW - u * 0.06f, panelY - u * 0.04f), u * 0.065f, p.secondary)
}

internal fun DrawScope.drawSparkleStar(
    center: Offset,
    radius: Float,
    color: Color
) {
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
