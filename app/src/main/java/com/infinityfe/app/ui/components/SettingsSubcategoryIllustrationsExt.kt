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
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.ui.theme.InfinityColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun DrawScope.drawExpandedSubcategoryArt(
    subcategory: SettingsSubcategory,
    cx: Float,
    cy: Float,
    u: Float,
    p: SubArtPalette
) {
    when (subcategory) {
        // ROM Folders extras
        SettingsSubcategory.ESDE_MEDIA_IMPORT -> drawMediaStorageArt(cx, cy, u, p)
        SettingsSubcategory.CONSOLE_FOLDER_GROUPING -> drawPlatformFoldersArt(cx, cy, u, p)
        SettingsSubcategory.STORAGE_ACCESS_GRANT -> drawLockBadgeOverlay(cx, cy, u, p) { drawStorageFoldersArt(cx, cy, u, p) }

        // Library extras
        SettingsSubcategory.SCRAPE_MISSING_COVERS -> drawBadgeDotOverlay(cx, cy, u, p, InfinityColors.RaAccent) { drawArtworkScrapingArt(cx, cy, u, p) }
        SettingsSubcategory.RESCRAPE_FULL_LIBRARY -> drawRefreshRingOverlay(cx, cy, u, p) { drawArtworkScrapingArt(cx, cy, u, p) }
        SettingsSubcategory.SYSTEM_ROM_COUNTS -> drawAboutLibraryStatsArt(cx, cy, u, p)
        SettingsSubcategory.COLLECTIONS_FAVORITES -> drawStarCardArt(cx, cy, u, p)

        // Emulators extras
        SettingsSubcategory.DETECTED_RETROARCH_CORES -> drawMiniChip(cx, cy, u * 0.62f, p)
        SettingsSubcategory.STANDALONE_EMULATOR_APPS -> drawAndroidGamesArt(cx, cy, u, p)
        SettingsSubcategory.DUAL_SCREEN_EMULATOR_YIELD -> drawInGameCompanionArt(cx, cy, u, p)
        SettingsSubcategory.RESET_CONSOLE_OVERRIDES -> drawSetupWizardResetArt(cx, cy, u, p)

        // Display extras
        SettingsSubcategory.DECK_DENSITY_SCALING -> drawDisplayGridScaleArt(cx, cy, u, p)

        // Bottom Dock extras
        SettingsSubcategory.DOCK_AUTO_HIDE -> drawClockArcOverlay(cx, cy, u, p) { drawBottomDockArt(cx, cy, u, p) }
        SettingsSubcategory.DOCK_SLOT_COUNT -> drawSegmentedCountArt(cx, cy, u, p, activeCount = 4, totalCount = 6)
        SettingsSubcategory.DOCK_SLOTS_1_TO_3 -> drawSegmentedCountArt(cx, cy, u, p, activeCount = 3, totalCount = 6)
        SettingsSubcategory.DOCK_SLOTS_4_TO_6 -> drawSegmentedCountArt(cx, cy, u, p, activeCount = 6, totalCount = 6, reverseAccent = true)
        SettingsSubcategory.DOCK_CLEAR_SHORTCUTS -> drawTrashClearOverlay(cx, cy, u, p) { drawBottomDockArt(cx, cy, u, p) }

        // Controls extras
        SettingsSubcategory.BUTTON_ERA_STYLE -> drawControllerMappingArt(cx, cy, u, p)
        SettingsSubcategory.HAPTIC_FEEDBACK -> drawInputAndHapticsArt(cx, cy, u, p)
        SettingsSubcategory.CONTROLLER_SHORTCUTS -> drawShortcutKeycapsArt(cx, cy, u, p)

        // Theme & Visuals extras
        SettingsSubcategory.FIXED_NEON_PRESETS -> drawAppearanceThemeArt(cx, cy, u, p)
        SettingsSubcategory.CARD_LIST_DENSITY -> drawCardSpacingGridArt(cx, cy, u, p)
        SettingsSubcategory.TYPOGRAPHY_BRAND_MARK -> drawAboutAppVersionArt(cx, cy, u, p)
        SettingsSubcategory.CLAMSHELL_PREVIEW -> drawDisplayModeArt(cx, cy, u, p)

        // Android Apps extras
        SettingsSubcategory.HIDDEN_SYSTEM_APPS -> drawLibraryVisibilityArt(cx, cy, u, p)
        SettingsSubcategory.PINNED_ANDROID_GAMES -> drawStarCardArt(cx, cy, u, p)
        SettingsSubcategory.SCREEN_LAUNCH_RULES -> drawScreenSwapArt(cx, cy, u, p)
        SettingsSubcategory.REFRESH_INSTALLED_APPS -> drawRefreshRingOverlay(cx, cy, u, p) { drawAndroidGamesArt(cx, cy, u, p) }

        // RomM extras
        SettingsSubcategory.ROMM_TOKEN_AUTH -> drawScraperKeysArt(cx, cy, u, p)
        SettingsSubcategory.ROMM_SERVER_STATUS -> drawWifiSignalArt(cx, cy, u, p)
        SettingsSubcategory.ROMM_REMOTE_SYSTEMS -> drawRommSyncOptionsArt(cx, cy, u, p)
        SettingsSubcategory.ROMM_DISCONNECT -> drawTrashClearOverlay(cx, cy, u, p) { drawRommServerArt(cx, cy, u, p) }

        // RetroAchievements extras
        SettingsSubcategory.RA_PROFILE_SUMMARY -> drawRetroAchievementsArt(cx, cy, u, p)
        SettingsSubcategory.RA_WANT_TO_PLAY -> drawChecklistArt(cx, cy, u, p)
        SettingsSubcategory.RA_RECENT_UNLOCKS -> drawStarCardArt(cx, cy, u, p)
        SettingsSubcategory.RA_RESYNC_PROGRESS -> drawRefreshRingOverlay(cx, cy, u, p) { drawRetroAchievementsArt(cx, cy, u, p) }
        SettingsSubcategory.RA_SIGN_OUT -> drawTrashClearOverlay(cx, cy, u, p) { drawRetroAchievementsArt(cx, cy, u, p) }

        // Artwork & Scrapers extras
        SettingsSubcategory.LIBRETRO_SCRAPER_STATUS -> drawMediaStorageArt(cx, cy, u, p)
        SettingsSubcategory.ESDE_GAMELIST_IMPORTER -> drawStorageFoldersArt(cx, cy, u, p)
        SettingsSubcategory.MISSING_ARTWORK_AUDIT -> drawBadgeDotOverlay(cx, cy, u, p, InfinityColors.Warning) { drawLibraryScanningArt(cx, cy, u, p) }

        // Launcher & Setup extras
        SettingsSubcategory.ANDROID_HOME_PICKER -> drawHomeLauncherArt(cx, cy, u, p)
        SettingsSubcategory.ONBOARDING_READINESS -> drawChecklistArt(cx, cy, u, p)
        SettingsSubcategory.LAUNCH_HANDOFF_GRACE -> drawInGameCompanionArt(cx, cy, u, p)
        SettingsSubcategory.THOR_SHORTCUT_LEGEND -> drawShortcutKeycapsArt(cx, cy, u, p)

        // Permissions extras
        SettingsSubcategory.PERMISSION_ALL_FILES -> drawLockBadgeOverlay(cx, cy, u, p) { drawStorageFoldersArt(cx, cy, u, p) }
        SettingsSubcategory.PERMISSION_HOME_OVERLAY -> drawHomeLauncherArt(cx, cy, u, p)
        SettingsSubcategory.PERMISSION_USAGE_STATS -> drawAboutLibraryStatsArt(cx, cy, u, p)
        SettingsSubcategory.PERMISSION_NOTIFICATIONS -> drawBellAlertArt(cx, cy, u, p)
        SettingsSubcategory.PERMISSION_BATTERY -> drawBatteryGaugeArt(cx, cy, u, p)

        // Backups & Vault extras
        SettingsSubcategory.EXPORT_CONFIG_JSON -> drawTransferArrowArt(cx, cy, u, p, up = true)
        SettingsSubcategory.IMPORT_CONFIG_JSON -> drawTransferArrowArt(cx, cy, u, p, up = false)
        SettingsSubcategory.VAULT_CRYPTO_STATUS -> drawVaultPadlockArt(cx, cy, u, p)
        SettingsSubcategory.ROOM_DATABASE_HEALTH -> drawAboutStorageHealthArt(cx, cy, u, p)
        SettingsSubcategory.SECRET_REDACTION_POLICY -> drawPermissionsShieldArt(cx, cy, u, p)

        // Downloads & Network extras
        SettingsSubcategory.DOWNLOADS_ACTIVE_QUEUE -> drawTransferArrowArt(cx, cy, u, p, up = false)
        SettingsSubcategory.DOWNLOADS_JOB_HISTORY -> drawChecklistArt(cx, cy, u, p)
        SettingsSubcategory.BACKGROUND_SCRAPE_WORKER -> drawArtworkScrapingArt(cx, cy, u, p)
        SettingsSubcategory.WIFI_LINK_READINESS -> drawWifiSignalArt(cx, cy, u, p)
        SettingsSubcategory.DOWNLOAD_AUTO_SCRAPE -> drawRommSyncOptionsArt(cx, cy, u, p)
        SettingsSubcategory.DOWNLOAD_TARGET_FOLDERS -> drawStorageFoldersArt(cx, cy, u, p)

        // Hardware Telemetry extras
        SettingsSubcategory.THOR_PANEL_SPECS -> drawDisplayModeArt(cx, cy, u, p)
        SettingsSubcategory.BATTERY_POWER_STATE -> drawBatteryGaugeArt(cx, cy, u, p)
        SettingsSubcategory.CPU_ABI_ANDROID_OS -> drawMiniChip(cx, cy, u * 0.62f, p)
        SettingsSubcategory.WIFI_TELEMETRY_PROBE -> drawWifiSignalArt(cx, cy, u, p)
        SettingsSubcategory.THOR_CLAMSHELL_PROFILE -> drawDisplayGridScaleArt(cx, cy, u, p)

        // Bug & Diagnostic Logs extras
        SettingsSubcategory.EMULATOR_LAUNCH_LOGS -> drawBadgeDotOverlay(cx, cy, u, p, InfinityColors.RaAccent) { drawDiagnosticsLogsArt(cx, cy, u, p) }
        SettingsSubcategory.SCANNER_SCRAPER_LOGS -> drawBadgeDotOverlay(cx, cy, u, p, InfinityColors.LocalLibraryAccent) { drawDiagnosticsLogsArt(cx, cy, u, p) }
        SettingsSubcategory.CLOUD_SYNC_LOGS -> drawBadgeDotOverlay(cx, cy, u, p, InfinityColors.RommAccent) { drawDiagnosticsLogsArt(cx, cy, u, p) }
        SettingsSubcategory.LOG_BUFFER_ACTIONS -> drawTransferArrowArt(cx, cy, u, p, up = true)

        // About extras
        SettingsSubcategory.ABOUT_DESIGN_TYPOGRAPHY -> drawAppearanceThemeArt(cx, cy, u, p)
        SettingsSubcategory.ABOUT_DUAL_SCREEN_ARCH -> drawDisplayModeArt(cx, cy, u, p)
        SettingsSubcategory.ABOUT_EXPORT_SUPPORT -> drawTransferArrowArt(cx, cy, u, p, up = true)

        else -> drawAboutAppVersionArt(cx, cy, u, p)
    }
}

private inline fun DrawScope.drawBadgeDotOverlay(
    cx: Float,
    cy: Float,
    u: Float,
    p: SubArtPalette,
    dotColor: Color,
    content: () -> Unit
) {
    content()
    val bx = cx + u * 0.34f
    val by = cy - u * 0.30f
    drawCircle(p.recess, u * 0.105f, Offset(bx, by))
    drawCircle(dotColor, u * 0.072f, Offset(bx, by))
}

private inline fun DrawScope.drawLockBadgeOverlay(
    cx: Float,
    cy: Float,
    u: Float,
    p: SubArtPalette,
    content: () -> Unit
) {
    content()
    val bx = cx + u * 0.30f
    val by = cy + u * 0.22f
    val r = u * 0.14f
    drawCircle(p.recess, r, Offset(bx, by))
    drawCircle(p.primary, r, Offset(bx, by), style = Stroke(p.strokePx * 1.1f))
    drawArc(p.tertiary, 180f, 180f, false, Offset(bx - r * 0.45f, by - r * 0.65f), Size(r * 0.9f, r * 0.7f), style = Stroke(p.strokePx))
}

private inline fun DrawScope.drawRefreshRingOverlay(
    cx: Float,
    cy: Float,
    u: Float,
    p: SubArtPalette,
    content: () -> Unit
) {
    content()
    val r = u * 0.14f
    val bx = cx + u * 0.32f
    val by = cy - u * 0.28f
    drawCircle(p.recess, r, Offset(bx, by))
    drawArc(p.primary, -35f, 265f, false, Offset(bx - r * 0.65f, by - r * 0.65f), Size(r * 1.3f, r * 1.3f), style = Stroke(p.strokePx * 1.35f, cap = StrokeCap.Round))
}

private inline fun DrawScope.drawClockArcOverlay(
    cx: Float,
    cy: Float,
    u: Float,
    p: SubArtPalette,
    content: () -> Unit
) {
    content()
    val r = u * 0.14f
    val bx = cx + u * 0.34f
    val by = cy - u * 0.28f
    drawCircle(p.recess, r, Offset(bx, by))
    drawCircle(p.primary, r, Offset(bx, by), style = Stroke(p.strokePx * 1.15f))
    drawLine(p.tertiary, Offset(bx, by), Offset(bx, by - r * 0.55f), p.strokePx, StrokeCap.Round)
    drawLine(p.primary, Offset(bx, by), Offset(bx + r * 0.45f, by), p.strokePx, StrokeCap.Round)
}

private inline fun DrawScope.drawTrashClearOverlay(
    cx: Float,
    cy: Float,
    u: Float,
    p: SubArtPalette,
    content: () -> Unit
) {
    content()
    val r = u * 0.135f
    val bx = cx + u * 0.34f
    val by = cy + u * 0.24f
    drawCircle(p.recess, r, Offset(bx, by))
    drawCircle(InfinityColors.Danger, r, Offset(bx, by), style = Stroke(p.strokePx * 1.2f))
    drawLine(InfinityColors.Danger, Offset(bx - r * 0.42f, by - r * 0.42f), Offset(bx + r * 0.42f, by + r * 0.42f), p.strokePx * 1.25f, StrokeCap.Round)
    drawLine(InfinityColors.Danger, Offset(bx + r * 0.42f, by - r * 0.42f), Offset(bx - r * 0.42f, by + r * 0.42f), p.strokePx * 1.25f, StrokeCap.Round)
}

private fun DrawScope.drawStarCardArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val cw = u * 0.64f
    val ch = u * 0.78f
    val x = cx - cw * 0.5f
    val y = cy - ch * 0.5f
    drawRoundRect(Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)), Offset(x, y), Size(cw, ch), CornerRadius(u * 0.07f))
    drawRoundRect(Brush.linearGradient(listOf(p.primary, p.secondary, p.tertiary)), Offset(x, y), Size(cw, ch), CornerRadius(u * 0.07f), style = Stroke(p.strokePx * 1.2f))
    drawMiniSparkle(Offset(cx, cy), u * 0.20f, InfinityColors.RaAccent)
    drawMiniSparkle(Offset(cx, cy), u * 0.10f, Color.White)
}

private fun DrawScope.drawDisplayGridScaleArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val boxW = u * 0.94f
    val boxH = u * 0.68f
    val x = cx - boxW * 0.5f
    val y = cy - boxH * 0.5f
    drawRoundRect(Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)), Offset(x, y), Size(boxW, boxH), CornerRadius(u * 0.07f))
    drawRoundRect(Brush.linearGradient(listOf(p.primary, p.secondary)), Offset(x, y), Size(boxW, boxH), CornerRadius(u * 0.07f), style = Stroke(p.strokePx * 1.15f))
    val cellW = (boxW - u * 0.28f) / 3f
    val cellH = (boxH - u * 0.24f) / 2f
    for (r in 0..1) {
        for (c in 0..2) {
            val col = if ((r + c) % 2 == 0) p.primary else p.tertiary
            drawRoundRect(
                color = col.copy(alpha = 0.72f),
                topLeft = Offset(x + u * 0.09f + c * (cellW + u * 0.05f), y + u * 0.08f + r * (cellH + u * 0.06f)),
                size = Size(cellW, cellH),
                cornerRadius = CornerRadius(u * 0.03f)
            )
        }
    }
}

private fun DrawScope.drawCardSpacingGridArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val barW = u * 0.88f
    val barH = u * 0.16f
    val cols = listOf(p.primary, p.secondary, p.tertiary)
    for (i in 0..2) {
        val by = cy - u * 0.30f + i * (barH + u * 0.09f)
        drawRoundRect(Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)), Offset(cx - barW * 0.5f, by), Size(barW, barH), CornerRadius(u * 0.04f))
        drawRoundRect(cols[i].copy(alpha = 0.85f), Offset(cx - barW * 0.5f, by), Size(barW, barH), CornerRadius(u * 0.04f), style = Stroke(p.strokePx))
        drawCircle(cols[i], u * 0.035f, Offset(cx - barW * 0.38f, by + barH * 0.5f))
    }
}

private fun DrawScope.drawSegmentedCountArt(
    cx: Float,
    cy: Float,
    u: Float,
    p: SubArtPalette,
    activeCount: Int,
    totalCount: Int,
    reverseAccent: Boolean = false
) {
    val totalW = u * 1.04f
    val segW = (totalW - u * 0.06f * (totalCount - 1)) / totalCount
    val segH = u * 0.36f
    val x0 = cx - totalW * 0.5f
    val y0 = cy - segH * 0.5f
    for (i in 0 until totalCount) {
        val lit = if (reverseAccent) i >= totalCount - 3 else i < activeCount
        val fill = if (lit) p.primary else p.shellTop
        drawRoundRect(
            color = fill.copy(alpha = if (lit) 0.88f else 0.45f),
            topLeft = Offset(x0 + i * (segW + u * 0.06f), y0),
            size = Size(segW, segH),
            cornerRadius = CornerRadius(u * 0.04f)
        )
    }
}

private fun DrawScope.drawShortcutKeycapsArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val capW = u * 0.34f
    val capH = u * 0.24f
    val gap = u * 0.12f
    val positions = listOf(
        Offset(cx - capW - gap * 0.5f, cy - capH - gap * 0.4f) to p.primary,
        Offset(cx + gap * 0.5f, cy - capH - gap * 0.4f) to p.secondary,
        Offset(cx - capW - gap * 0.5f, cy + gap * 0.4f) to InfinityColors.RaAccent,
        Offset(cx + gap * 0.5f, cy + gap * 0.4f) to p.tertiary
    )
    positions.forEach { (pos, col) ->
        drawRoundRect(Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)), pos, Size(capW, capH), CornerRadius(u * 0.05f))
        drawRoundRect(col, pos, Size(capW, capH), CornerRadius(u * 0.05f), style = Stroke(p.strokePx * 1.15f))
    }
}

private fun DrawScope.drawWifiSignalArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val base = Offset(cx, cy + u * 0.26f)
    drawCircle(p.primary, u * 0.06f, base)
    for (i in 1..3) {
        val r = u * (0.14f + i * 0.11f)
        drawArc(
            color = if (i == 3) p.tertiary else p.primary,
            startAngle = 225f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(base.x - r, base.y - r),
            size = Size(r * 2f, r * 2f),
            style = Stroke(p.strokePx * 1.5f, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawChecklistArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val cw = u * 0.72f
    val ch = u * 0.84f
    val x = cx - cw * 0.5f
    val y = cy - ch * 0.5f
    drawRoundRect(Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)), Offset(x, y), Size(cw, ch), CornerRadius(u * 0.07f))
    drawRoundRect(Brush.linearGradient(listOf(p.primary, p.tertiary)), Offset(x, y), Size(cw, ch), CornerRadius(u * 0.07f), style = Stroke(p.strokePx * 1.1f))
    for (r in 0..2) {
        val ry = y + ch * (0.28f + r * 0.23f)
        drawCircle(if (r < 2) InfinityColors.SettingsAccent else p.primary, u * 0.042f, Offset(x + cw * 0.22f, ry))
        drawLine(p.silverLight.copy(alpha = 0.82f), Offset(x + cw * 0.38f, ry), Offset(x + cw * 0.82f, ry), p.strokePx * 1.25f, StrokeCap.Round)
    }
}

private fun DrawScope.drawBellAlertArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val r = u * 0.30f
    val bell = Path().apply {
        moveTo(cx, cy - r * 1.05f)
        cubicTo(cx + r * 0.9f, cy - r * 0.95f, cx + r * 0.85f, cy + r * 0.45f, cx + r * 1.08f, cy + r * 0.65f)
        lineTo(cx - r * 1.08f, cy + r * 0.65f)
        cubicTo(cx - r * 0.85f, cy + r * 0.45f, cx - r * 0.9f, cy - r * 0.95f, cx, cy - r * 1.05f)
        close()
    }
    drawPath(bell, Brush.verticalGradient(listOf(p.primary, p.secondary)))
    drawCircle(InfinityColors.RaAccent, u * 0.07f, Offset(cx, cy + r * 0.92f))
}

private fun DrawScope.drawBatteryGaugeArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val bw = u * 0.84f
    val bh = u * 0.46f
    val x = cx - bw * 0.5f - u * 0.03f
    val y = cy - bh * 0.5f
    drawRoundRect(Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)), Offset(x, y), Size(bw, bh), CornerRadius(u * 0.07f))
    drawRoundRect(p.primary, Offset(x, y), Size(bw, bh), CornerRadius(u * 0.07f), style = Stroke(p.strokePx * 1.2f))
    drawRoundRect(p.tertiary, Offset(x + bw + u * 0.02f, cy - bh * 0.22f), Size(u * 0.07f, bh * 0.44f), CornerRadius(u * 0.02f))
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(InfinityColors.SettingsAccent, p.tertiary)),
        topLeft = Offset(x + u * 0.08f, y + u * 0.08f),
        size = Size(bw * 0.68f, bh - u * 0.16f),
        cornerRadius = CornerRadius(u * 0.035f)
    )
}

private fun DrawScope.drawTransferArrowArt(cx: Float, cy: Float, u: Float, p: SubArtPalette, up: Boolean) {
    val ringR = u * 0.40f
    drawCircle(Brush.radialGradient(listOf(p.shellTop, p.recess)), ringR, Offset(cx, cy))
    drawCircle(Brush.linearGradient(listOf(p.primary, p.tertiary)), ringR, Offset(cx, cy), style = Stroke(p.strokePx * 1.25f))
    val tipY = if (up) cy - u * 0.18f else cy + u * 0.18f
    val tailY = if (up) cy + u * 0.18f else cy - u * 0.18f
    drawLine(p.primary, Offset(cx, tailY), Offset(cx, tipY), p.strokePx * 2.0f, StrokeCap.Round)
    val wingY = if (up) tipY + u * 0.12f else tipY - u * 0.12f
    drawLine(p.tertiary, Offset(cx - u * 0.12f, wingY), Offset(cx, tipY), p.strokePx * 2.0f, StrokeCap.Round)
    drawLine(p.tertiary, Offset(cx + u * 0.12f, wingY), Offset(cx, tipY), p.strokePx * 2.0f, StrokeCap.Round)
}

private fun DrawScope.drawVaultPadlockArt(cx: Float, cy: Float, u: Float, p: SubArtPalette) {
    val bw = u * 0.62f
    val bh = u * 0.48f
    val bx = cx - bw * 0.5f
    val by = cy - bh * 0.30f
    drawArc(p.tertiary, 180f, 180f, false, Offset(cx - u * 0.18f, by - u * 0.22f), Size(u * 0.36f, u * 0.36f), style = Stroke(p.strokePx * 1.85f, cap = StrokeCap.Round))
    drawRoundRect(Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)), Offset(bx, by), Size(bw, bh), CornerRadius(u * 0.07f))
    drawRoundRect(Brush.linearGradient(listOf(p.highlight, p.primary, p.tertiary)), Offset(bx, by), Size(bw, bh), CornerRadius(u * 0.07f), style = Stroke(p.strokePx * 1.2f))
    drawCircle(p.primary, u * 0.06f, Offset(cx, by + bh * 0.44f))
}
