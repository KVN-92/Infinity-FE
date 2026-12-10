package com.infinityfe.app.ui.screens

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.BuildConfig
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.data.prefs.normalizeBottomDockSlotCount
import com.infinityfe.app.diagnostics.LogCategory
import com.infinityfe.app.diagnostics.LogLevel
import com.infinityfe.app.display.DualScreenUiState
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.SettingsCategoryIllustration
import com.infinityfe.app.ui.components.SettingsSubcategoryIllustration
import com.infinityfe.app.ui.components.categoryColorTriad
import com.infinityfe.app.ui.components.formatBytes
import com.infinityfe.app.ui.components.subcategoryColorTriad
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.CYBERPUNK_THEME_SWATCHES
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

sealed interface CompanionBackdropArt {
    data class CategoryArt(val category: SettingsCategory) : CompanionBackdropArt
    data class SubcategoryArt(val subcategory: SettingsSubcategory) : CompanionBackdropArt
}

fun resolveCompanionSettingsBackdropArt(coord: DualScreenUiState): CompanionBackdropArt {
    coord.selectedSettingsSubcategory?.let { openSub ->
        return CompanionBackdropArt.SubcategoryArt(openSub)
    }
    coord.selectedSettingsCategory?.let { openCategory ->
        val hoveredSub = openCategory.subcategories.getOrNull(coord.focusedSettingsItemIndex)
        return if (hoveredSub != null) {
            CompanionBackdropArt.SubcategoryArt(hoveredSub)
        } else {
            CompanionBackdropArt.CategoryArt(openCategory)
        }
    }
    return CompanionBackdropArt.CategoryArt(coord.focusedSettingsCategory)
}

private const val COMPANION_CARD_SURFACE_ALPHA = 0.76f

@Composable
fun SettingsTopShowcasePane(
    uiState: InfinityUiState,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val coord = uiState.coordinator
    val telemetry = uiState.telemetry
    val romRootPath = uiState.settings.romRootPath
    val freeBytes by produceState<Long?>(initialValue = null, key1 = romRootPath) {
        value = withContext(Dispatchers.IO) {
            readStorageHeadroom(romRootPath)?.first
        }
    }
    val focusedCategory = coord.selectedSettingsCategory ?: coord.focusedSettingsCategory
    val activeSubpage = coord.selectedSettingsSubcategory
    val meta = coord.focusedSettingsItemMeta
    val glyphs = buttonGlyphsFor(uiState.settings.resolvedGlyphGeneration)
    val isEditingText = coord.activeTextEditId != null && meta?.fieldId == coord.activeTextEditId
    val backdropArt = remember(
        coord.selectedSettingsCategory,
        coord.selectedSettingsSubcategory,
        coord.focusedSettingsCategory,
        coord.focusedSettingsItemIndex
    ) {
        resolveCompanionSettingsBackdropArt(coord)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .focusProperties { canFocus = false }
    ) {
        // Layer 1: Full-bleed slightly blurred Category or Subcategory illustration behind translucent cards
        AnimatedContent(
            targetState = backdropArt,
            transitionSpec = { ConsoleMotion.crossfadeTransition() },
            label = "companionSettingsBlurredBackdrop",
            modifier = Modifier
                .fillMaxSize()
                .testTag("companion_settings_blurred_backdrop")
        ) { targetArt ->
            val (artPrimary, artSecondary, _) = when (targetArt) {
                is CompanionBackdropArt.CategoryArt -> categoryColorTriad(targetArt.category)
                is CompanionBackdropArt.SubcategoryArt -> subcategoryColorTriad(targetArt.subcategory)
            }
            val blurRadius = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 13.dp else 0.dp
            val artAlpha = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.50f else 0.28f

            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    artPrimary.copy(alpha = 0.16f),
                                    artSecondary.copy(alpha = 0.08f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1.24f
                            scaleY = 1.24f
                        }
                        .blur(radius = blurRadius)
                        .alpha(artAlpha)
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when (targetArt) {
                        is CompanionBackdropArt.CategoryArt -> SettingsCategoryIllustration(
                            category = targetArt.category,
                            accentColor = Color.Unspecified,
                            isFocused = true,
                            modifier = Modifier.fillMaxSize()
                        )
                        is CompanionBackdropArt.SubcategoryArt -> SettingsSubcategoryIllustration(
                            subcategory = targetArt.subcategory,
                            accentColor = Color.Unspecified,
                            isFocused = true,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    InfinityColors.ObsidianBase.copy(alpha = 0.54f),
                                    InfinityColors.ObsidianBase.copy(alpha = 0.66f),
                                    InfinityColors.ObsidianBase.copy(alpha = 0.78f)
                                )
                            )
                        )
                )
            }
        }

        // Layer 2: Translucent foreground device bar, plain-English guide, and live status cards
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val batColor = when {
                    telemetry.batteryPercent <= 15 -> InfinityColors.Danger
                    telemetry.isCharging -> InfinityColors.Success
                    else -> InfinityColors.TextPrimary
                }
                CompanionTelemetryPill(
                    icon = Icons.Rounded.BatteryStd,
                    iconTint = if (telemetry.batteryPercent <= 15) InfinityColors.Danger else if (telemetry.isCharging) InfinityColors.Success else InfinityColors.BrushedSilverMid,
                    text = "${if (telemetry.isCharging) "CHG " else "BAT "}${telemetry.batteryPercent}%",
                    textColor = batColor,
                    surfaceAlpha = COMPANION_CARD_SURFACE_ALPHA
                )
                val tempColor = if (telemetry.batteryTempCelsius >= 45f) InfinityColors.Warning else InfinityColors.BrushedSilverMid
                CompanionTelemetryPill(
                    icon = Icons.Rounded.DeviceThermostat,
                    iconTint = tempColor,
                    text = String.format(Locale.US, "%.1f°C", telemetry.batteryTempCelsius),
                    textColor = if (telemetry.batteryTempCelsius >= 45f) InfinityColors.Warning else InfinityColors.TextPrimary,
                    surfaceAlpha = COMPANION_CARD_SURFACE_ALPHA
                )
                CompanionTelemetryPill(
                    icon = Icons.Rounded.Equalizer,
                    iconTint = InfinityColors.BrushedSilverMid,
                    text = if (telemetry.ramTotalMb > 0) "Memory ${telemetry.ramUsedMb}/${telemetry.ramTotalMb}" else "Memory —",
                    textColor = InfinityColors.TextPrimary,
                    surfaceAlpha = COMPANION_CARD_SURFACE_ALPHA,
                    modifier = Modifier.weight(1f)
                )
                freeBytes?.let { free ->
                    CompanionTelemetryPill(
                        icon = Icons.Rounded.Storage,
                        iconTint = InfinityColors.BrushedSilverMid,
                        text = "${formatBytes(free)} FREE",
                        textColor = InfinityColors.TextPrimary,
                        surfaceAlpha = COMPANION_CARD_SURFACE_ALPHA
                    )
                }
            }

            // Translucent Plain-English Live Guide Card
            val emulatorTarget = coord.emulatorPickerTarget
            val targetStateKey = Triple(emulatorTarget != null, coord.focusedEmulatorPickerTitle ?: "", Triple(focusedCategory, activeSubpage, meta?.key ?: ""))
            val guideAccent = if (isEditingText) InfinityColors.Success else accent
            val guideShape = RoundedCornerShape(14.dp)

            Surface(
                shape = guideShape,
                color = Color.Transparent,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isEditingText) InfinityColors.Success.copy(alpha = 0.65f) else InfinityColors.HairlineBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(guideShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                InfinityColors.GlassSurfaceFocusedTop.copy(alpha = 0.72f),
                                InfinityColors.GlassSurfaceFocusedBottom.copy(alpha = 0.80f)
                            )
                        )
                    )
                    .testTag("companion_settings_plain_english_guide")
            ) {
                AnimatedContent(
                    targetState = targetStateKey,
                    transitionSpec = { ConsoleMotion.crossfadeTransition() },
                    label = "companionSettingsInspector"
                ) { (_, _, _) ->
                    val guide = if (emulatorTarget != null) {
                        friendlyExplanationForEmulator(
                            title = coord.focusedEmulatorPickerTitle ?: "Game Player Choice",
                            subtitle = coord.focusedEmulatorPickerSubtitle ?: ""
                        )
                    } else {
                        plainEnglishGuideFor(
                            category = focusedCategory,
                            subcategory = activeSubpage,
                            focusedMeta = meta,
                            isDetailFocused = coord.settingsDetailFocused,
                            isEditingText = isEditingText,
                            glyphs = glyphs
                        )
                    }
                    val headerTitle = if (emulatorTarget != null) {
                        "Choose a Game Player"
                    } else {
                        buildString {
                            append(focusedCategory.label)
                            if (activeSubpage != null) append(" › ${activeSubpage.label}")
                        }
                    }
                    Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = guideAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = guide.headline.ifBlank { headerTitle },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (emulatorTarget != null) {
                                CompanionBadge(text = "PLAYER", color = guideAccent, filled = true)
                            } else if (coord.settingsDetailFocused && meta != null) {
                                val badgeLabel = when {
                                    isEditingText -> "TYPING"
                                    meta.opensSubpage -> "MENU"
                                    meta.kind == SettingsControlKind.TEXT_FIELD -> "TEXT"
                                    meta.kind == SettingsControlKind.STEPPER -> "CHOICE"
                                    meta.kind == SettingsControlKind.TOGGLE -> "SWITCH"
                                    meta.kind == SettingsControlKind.ACTION -> "BUTTON"
                                    else -> "INFO"
                                }
                                CompanionBadge(
                                    text = badgeLabel,
                                    color = if (isEditingText) InfinityColors.Success else guideAccent,
                                    filled = true
                                )
                            }
                        }

                        Text(
                            text = guide.explanation,
                            style = MaterialTheme.typography.bodySmall,
                            color = InfinityColors.TextPrimary.copy(alpha = 0.90f),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (coord.settingsDetailFocused && meta != null && meta.currentValue.isNotBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Current:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InfinityColors.TextMuted
                                )
                                CompanionBadge(
                                    text = meta.currentValue,
                                    color = guideAccent,
                                    filled = false
                                )
                            }
                        }

                        val tipLine = guide.tip
                        if (!tipLine.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = InfinityColors.ObsidianBase.copy(alpha = 0.56f),
                                border = BorderStroke(1.dp, guideAccent.copy(alpha = 0.42f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SportsEsports,
                                        contentDescription = null,
                                        tint = guideAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = tipLine,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InfinityColors.TextPrimary.copy(alpha = 0.92f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Translucent Live Visual Preview Card per Section (all 18 Settings Categories)
            AnimatedContent(
                targetState = focusedCategory,
                transitionSpec = { ConsoleMotion.crossfadeTransition() },
                label = "companionSettingsCategoryPreview"
            ) { previewCategory ->
                when (previewCategory) {
                    SettingsCategory.CONTROLS -> {
                        val deadzoneFraction = (meta?.deadzoneFraction ?: uiState.settings.analogDeadzone).coerceIn(0.05f, 0.90f)
                        val deadzonePct = (deadzoneFraction * 100f).toInt()
                        val glyphStyleLabel = uiState.settings.resolvedGlyphGeneration.shortLabel
                        InfinityCard(
                            accent = accent,
                            isSelected = true,
                            cornerRadius = 12.dp,
                            surfaceAlpha = COMPANION_CARD_SURFACE_ALPHA,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Canvas(modifier = Modifier.size(54.dp)) {
                                    val center = Offset(size.width / 2f, size.height / 2f)
                                    val outerRadius = size.minDimension / 2f - 4.dp.toPx()
                                    val dzRadius = outerRadius * deadzoneFraction
                                    drawCircle(
                                        color = InfinityColors.SurfaceElevated,
                                        radius = outerRadius,
                                        center = center
                                    )
                                    drawCircle(
                                        color = InfinityColors.BorderSubtle,
                                        radius = outerRadius,
                                        center = center,
                                        style = Stroke(width = 1.5.dp.toPx())
                                    )
                                    drawCircle(
                                        color = accent.copy(alpha = 0.26f),
                                        radius = dzRadius,
                                        center = center
                                    )
                                    drawCircle(
                                        color = accent,
                                        radius = dzRadius,
                                        center = center,
                                        style = Stroke(width = 2.dp.toPx())
                                    )
                                    drawLine(
                                        color = accent.copy(alpha = 0.65f),
                                        start = Offset(center.x - outerRadius, center.y),
                                        end = Offset(center.x + outerRadius, center.y),
                                        strokeWidth = 1.dp.toPx()
                                    )
                                    drawLine(
                                        color = accent.copy(alpha = 0.65f),
                                        start = Offset(center.x, center.y - outerRadius),
                                        end = Offset(center.x, center.y + outerRadius),
                                        strokeWidth = 1.dp.toPx()
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "$glyphStyleLabel Buttons • Stick Rest $deadzonePct%",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = InfinityColors.TextPrimary
                                        )
                                        if (uiState.settings.swapConfirmBackButtons) {
                                            CompanionBadge(text = "SWAPPED", color = InfinityColors.Warning, filled = false)
                                        }
                                    }
                                    LinearProgressIndicator(
                                        progress = { deadzoneFraction },
                                        color = accent,
                                        trackColor = InfinityColors.TrackGraphite,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        CompanionBadge(text = "${glyphs.confirm}: OK", color = accent, filled = true)
                                        CompanionBadge(text = "${glyphs.back}: Back", color = InfinityColors.TextSecondary, filled = false)
                                        CompanionBadge(text = "${glyphs.search}: Search", color = InfinityColors.TextSecondary, filled = false)
                                    }
                                }
                            }
                        }
                    }

                    SettingsCategory.DISPLAY,
                    SettingsCategory.BOTTOM_DOCK -> {
                        val activeSlotCount = normalizeBottomDockSlotCount(uiState.settings.bottomDockSlotCount)
                        val dockApps = uiState.settings.bottomDockPackages
                        val modeEnum = uiState.settings.screenMode
                        val swapped = uiState.settings.isScreenSwapped
                        val activeMode = when {
                            uiState.isVerticalTestActive -> "Portrait Test"
                            modeEnum == ScreenMode.AUTO_DUAL -> "Two Screens"
                            else -> "One Screen"
                        }
                        InfinityCard(
                            accent = accent,
                            isSelected = true,
                            cornerRadius = 12.dp,
                            surfaceAlpha = COMPANION_CARD_SURFACE_ALPHA,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Screens & $activeSlotCount Shortcut Slots",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = InfinityColors.TextPrimary
                                    )
                                    CompanionBadge(
                                        text = if (swapped) "$activeMode (Swapped)" else activeMode,
                                        color = accent,
                                        filled = true
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = accent.copy(alpha = 0.18f),
                                            border = BorderStroke(1.dp, accent),
                                            modifier = Modifier.size(width = 58.dp, height = 30.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = when {
                                                        uiState.isVerticalTestActive -> "TOP/BTM"
                                                        swapped -> "GUIDE"
                                                        else -> "MAIN"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = accent
                                                )
                                            }
                                        }
                                        val bottomActive = uiState.isDualSimulatedOrActive
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = if (bottomActive) InfinityColors.SurfaceElevated else InfinityColors.OledBlack,
                                            border = BorderStroke(
                                                1.dp,
                                                if (bottomActive) accent.copy(alpha = 0.7f) else InfinityColors.BorderSubtle.copy(alpha = 0.4f)
                                            ),
                                            modifier = Modifier.size(width = 46.dp, height = 26.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = when {
                                                        !bottomActive -> "OFF"
                                                        swapped -> "MAIN"
                                                        else -> if (uiState.settings.autoHideBottomDock) "AUTO" else "BAR"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (bottomActive) InfinityColors.TextPrimary else InfinityColors.TextMuted
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val previewSize = if (activeSlotCount > 6) 24.dp else 28.dp
                                        for (idx in 0 until activeSlotCount) {
                                            val pkg = dockApps.getOrNull(idx).orEmpty()
                                            val appLabel = uiState.androidApps.firstOrNull { it.packageName == pkg }?.label
                                            val isPinned = appLabel != null
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (isPinned) accent.copy(alpha = 0.22f) else InfinityColors.SurfaceElevated,
                                                    border = BorderStroke(
                                                        width = if (isPinned) 1.5.dp else 1.dp,
                                                        color = if (isPinned) accent else InfinityColors.BorderSubtle
                                                    ),
                                                    modifier = Modifier.size(previewSize)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = appLabel?.firstOrNull()?.uppercaseChar()?.toString() ?: "${idx + 1}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (isPinned) accent else InfinityColors.TextMuted
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SettingsCategory.THEME_VISUALS -> {
                        val activeHex = meta?.accentHex ?: uiState.settings.fixedAccentHex
                        InfinityCard(
                            accent = accent,
                            cornerRadius = 12.dp,
                            surfaceAlpha = COMPANION_CARD_SURFACE_ALPHA,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val activePresetLabel = if (InfinityColors.isPerPageAuto(activeHex)) {
                                "5-Color Auto"
                            } else {
                                CYBERPUNK_THEME_SWATCHES.firstOrNull { (hex, _) ->
                                    activeHex.equals(hex, ignoreCase = true)
                                }?.second ?: activeHex.uppercase()
                            }
                            Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (uiState.settings.dynamicAccentEnabled) {
                                            "Theme Colors • Cover Glow"
                                        } else {
                                            "5-Color Theme"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = InfinityColors.TextPrimary
                                    )
                                    CompanionBadge(
                                        text = activePresetLabel.uppercase(),
                                        color = accent,
                                        filled = true
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CYBERPUNK_THEME_SWATCHES.forEach { (hex, _) ->
                                        val isAuto = InfinityColors.isPerPageAuto(hex)
                                        val swatchColor = remember(hex, accent) {
                                            if (isAuto) accent else DynamicPaletteExtractor.parseColorSafe(hex, accent)
                                        }
                                        val selected = if (isAuto) {
                                            InfinityColors.isPerPageAuto(activeHex)
                                        } else {
                                            activeHex.equals(hex, ignoreCase = true)
                                        }
                                        val swatchScaleState = animateFloatAsState(
                                            targetValue = if (selected) 1f else 0.78f,
                                            animationSpec = ConsoleMotion.FocusSpring,
                                            label = "companionSwatchScale"
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .graphicsLayer {
                                                    val s = swatchScaleState.value
                                                    scaleX = s
                                                    scaleY = s
                                                }
                                                .clip(CircleShape)
                                                .then(
                                                    if (isAuto) {
                                                        Modifier.background(
                                                            Brush.sweepGradient(
                                                                InfinityColors.PrismaticRibbonColors +
                                                                    InfinityColors.PrismaticRibbonColors.first()
                                                            )
                                                        )
                                                    } else {
                                                        Modifier.background(swatchColor)
                                                    }
                                                )
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = Color.Transparent,
                                                border = BorderStroke(
                                                    width = if (selected) 2.dp else 1.dp,
                                                    color = if (selected) InfinityColors.TextPrimary else InfinityColors.HairlineBorder
                                                ),
                                                modifier = Modifier.fillMaxSize()
                                            ) {}
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SettingsCategory.ACCOUNTS,
                    SettingsCategory.RETROACHIEVEMENTS,
                    SettingsCategory.ARTWORK_SCRAPERS -> {
                        val hasScraperKeys = uiState.settings.steamGridDbApiKey.isNotBlank() ||
                            uiState.settings.screenScraperUser.isNotBlank()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            CompanionStatCard(
                                label = "Game Server",
                                value = if (uiState.rommState.isConnected) "Connected" else "Offline",
                                color = if (uiState.rommState.isConnected) InfinityColors.Success else InfinityColors.TextMuted,
                                icon = Icons.Rounded.CloudDownload,
                                surfaceAlpha = COMPANION_CARD_SURFACE_ALPHA,
                                modifier = Modifier.weight(1f)
                            )
                            CompanionStatCard(
                                label = "Trophies",
                                value = if (uiState.raState.isLoggedIn) "${uiState.raState.profile?.totalPoints ?: 0} pts" else "Signed Out",
                                color = if (uiState.raState.isLoggedIn) InfinityColors.RaAccent else InfinityColors.TextMuted,
                                icon = Icons.Rounded.EmojiEvents,
                                surfaceAlpha = COMPANION_CARD_SURFACE_ALPHA,
                                modifier = Modifier.weight(1f)
                            )
                            CompanionStatCard(
                                label = "Cover Finder",
                                value = if (hasScraperKeys) "Custom" else "Automatic",
                                color = accent,
                                icon = Icons.Rounded.Image,
                                surfaceAlpha = COMPANION_CARD_SURFACE_ALPHA,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    SettingsCategory.ROM_FOLDERS,
                    SettingsCategory.LIBRARY -> {
                        val populatedCount = uiState.platforms.count { it.gameCount > 0 }
                        val customFolders = uiState.platforms.count {
                            it.platform.customFolderPath != null || it.platform.customTreeUri != null
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            CompanionStatCard(
                                label = "Games",
                                value = "${uiState.allGamesCount}",
                                color = accent,
                                icon = Icons.Rounded.Folder,
                                trailingIcon = Icons.Rounded.Memory,
                                surfaceAlpha = COMPANION_CARD_SURFACE_ALPHA,
                                modifier = Modifier.weight(1f)
                            )
                            CompanionStatCard(
                                label = "Systems",
                                value = "$populatedCount / ${uiState.platforms.size}",
                                color = accent,
                                icon = Icons.Rounded.SportsEsports,
                                iconTint = accent,
                                badgeText = "SYSTEM",
                                surfaceAlpha = COMPANION_CARD_SURFACE_ALPHA,
                                modifier = Modifier.weight(1f)
                            )
                            CompanionStatCard(
                                label = "Custom Paths",
                                value = "$customFolders",
                                color = accent,
                                icon = Icons.Rounded.Memory,
                                iconTint = InfinityColors.BrushedSilverMid,
                                surfaceAlpha = COMPANION_CARD_SURFACE_ALPHA,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    SettingsCategory.EMULATORS,
                    SettingsCategory.ANDROID_APPS -> {
                        val explicitEmuCount = uiState.platforms.count { it.platform.defaultEmulatorId != null }
                        val scan = uiState.emulatorScanResult
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            CompanionStatCard(
                                label = "Built-In Players",
                                value = "${scan.detectedCoreCount}",
                                color = if (scan.detectedCoreCount > 0) InfinityColors.Success else InfinityColors.TextMuted,
                                icon = Icons.Rounded.Memory,
                                surfaceAlpha = COMPANION_CARD_SURFACE_ALPHA,
                                modifier = Modifier.weight(1f)
                            )
                            CompanionStatCard(
                                label = "Apps",
                                value = "${uiState.androidApps.size}",
                                color = accent,
                                icon = Icons.Rounded.SportsEsports,
                                surfaceAlpha = COMPANION_CARD_SURFACE_ALPHA,
                                modifier = Modifier.weight(1f)
                            )
                            CompanionStatCard(
                                label = "Chosen",
                                value = "$explicitEmuCount",
                                color = accent,
                                icon = Icons.Rounded.CheckCircle,
                                surfaceAlpha = COMPANION_CARD_SURFACE_ALPHA,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    SettingsCategory.LAUNCHER_SETUP,
                    SettingsCategory.PERMISSIONS_ROLES,
                    SettingsCategory.BACKUPS_VAULT -> {
                        val perms = uiState.systemPermissions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            CompanionStatCard(
                                label = "Permissions",
                                value = "${perms.grantedCount}/${perms.totalCount}",
                                color = if (perms.allFilesAccess) InfinityColors.Success else InfinityColors.Warning,
                                icon = Icons.Rounded.CheckCircle,
                                surfaceAlpha = COMPANION_CARD_SURFACE_ALPHA,
                                modifier = Modifier.weight(1f)
                            )
                            CompanionStatCard(
                                label = "Home Screen",
                                value = if (uiState.isDefaultHomeLauncher) "Active" else "Not Set",
                                color = if (uiState.isDefaultHomeLauncher) accent else InfinityColors.TextMuted,
                                icon = Icons.Rounded.SportsEsports,
                                surfaceAlpha = COMPANION_CARD_SURFACE_ALPHA,
                                modifier = Modifier.weight(1f)
                            )
                            CompanionStatCard(
                                label = "Lockbox",
                                value = "Protected",
                                color = InfinityColors.SettingsAccent,
                                icon = Icons.Rounded.Memory,
                                surfaceAlpha = COMPANION_CARD_SURFACE_ALPHA,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    SettingsCategory.DOWNLOADS_NETWORK -> {
                        val activeCount = uiState.downloads.count {
                            it.entity.status == "DOWNLOADING" || it.entity.status == "QUEUED"
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            CompanionStatCard(
                                label = "Wi-Fi",
                                value = if (telemetry.isWifiConnected) "Online" else "Offline",
                                color = if (telemetry.isWifiConnected) InfinityColors.Success else InfinityColors.Danger,
                                icon = Icons.Rounded.CloudDownload,
                                surfaceAlpha = COMPANION_CARD_SURFACE_ALPHA,
                                modifier = Modifier.weight(1f)
                            )
                            CompanionStatCard(
                                label = "Downloading",
                                value = "$activeCount active",
                                color = accent,
                                icon = Icons.Rounded.Storage,
                                surfaceAlpha = COMPANION_CARD_SURFACE_ALPHA,
                                modifier = Modifier.weight(1f)
                            )
                            CompanionStatCard(
                                label = "Total Items",
                                value = "${uiState.downloads.size}",
                                color = InfinityColors.DownloadsAccent,
                                icon = Icons.Rounded.Equalizer,
                                surfaceAlpha = COMPANION_CARD_SURFACE_ALPHA,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    SettingsCategory.DEVICE_TELEMETRY,
                    SettingsCategory.DIAGNOSTICS_LOGS,
                    SettingsCategory.ABOUT -> {
                        val crashOrErrorCount = uiState.diagnosticLogs.count {
                            it.category == LogCategory.CRASH || it.level == LogLevel.ERROR
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            CompanionStatCard(
                                label = "Version",
                                value = "v${BuildConfig.VERSION_NAME}",
                                color = InfinityColors.DownloadsAccent,
                                icon = Icons.Rounded.Info,
                                surfaceAlpha = COMPANION_CARD_SURFACE_ALPHA,
                                modifier = Modifier.weight(1f)
                            )
                            CompanionStatCard(
                                label = "Error Logs",
                                value = if (crashOrErrorCount == 0) "Clean" else "$crashOrErrorCount errs",
                                color = if (crashOrErrorCount == 0) InfinityColors.SettingsAccent else InfinityColors.Danger,
                                icon = Icons.Rounded.BugReport,
                                surfaceAlpha = COMPANION_CARD_SURFACE_ALPHA,
                                modifier = Modifier.weight(1f)
                            )
                            CompanionStatCard(
                                label = "Events",
                                value = "${uiState.diagnosticLogs.size}",
                                color = accent,
                                icon = Icons.Rounded.Equalizer,
                                surfaceAlpha = COMPANION_CARD_SURFACE_ALPHA,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
