package com.infinityfe.app.ui.screens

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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.data.prefs.normalizeBottomDockSlotCount
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.formatBytes
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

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

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(10.dp)
            .focusProperties { canFocus = false },
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        // 4-Pill Frosted Glass Hardware Telemetry Strip (Battery / Thermal / RAM / Storage Free)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val batColor = if (telemetry.batteryPercent <= 15) InfinityColors.Danger else InfinityColors.AuroraEmerald
            CompanionTelemetryPill(
                icon = Icons.Rounded.BatteryStd,
                iconTint = batColor,
                text = "${if (telemetry.isCharging) "CHG " else "BAT "}${telemetry.batteryPercent}%",
                textColor = batColor
            )
            val tempColor = if (telemetry.batteryTempCelsius >= 45f) InfinityColors.Warning else InfinityColors.AuroraCoral
            CompanionTelemetryPill(
                icon = Icons.Rounded.DeviceThermostat,
                iconTint = tempColor,
                text = String.format(Locale.US, "%.1f°C", telemetry.batteryTempCelsius),
                textColor = InfinityColors.TextPrimary
            )
            CompanionTelemetryPill(
                icon = Icons.Rounded.Equalizer,
                iconTint = InfinityColors.AuroraCyan,
                text = if (telemetry.ramTotalMb > 0) "RAM ${telemetry.ramUsedMb} / ${telemetry.ramTotalMb} MB" else "RAM —",
                textColor = InfinityColors.TextPrimary,
                modifier = Modifier.weight(1f)
            )
            freeBytes?.let { free ->
                CompanionTelemetryPill(
                    icon = Icons.Rounded.Storage,
                    iconTint = InfinityColors.AuroraCyan,
                    text = "${formatBytes(free)} FREE",
                    textColor = InfinityColors.TextPrimary
                )
            }
        }

        // Animated Plain-English Live Guide Inspector Card
        val emulatorTarget = coord.emulatorPickerTarget
        val targetStateKey = Triple(emulatorTarget != null, coord.focusedEmulatorPickerTitle ?: "", Triple(focusedCategory, activeSubpage, meta?.key ?: ""))
        val guideAccent = if (isEditingText) InfinityColors.AuroraEmerald else settingsCategoryAccentColor(focusedCategory)
        val guideShape = RoundedCornerShape(16.dp)

        Surface(
            shape = guideShape,
            color = Color.Transparent,
            border = BorderStroke(
                width = 1.6.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.58f),
                        guideAccent,
                        InfinityColors.AuroraCyan.copy(alpha = 0.72f)
                    )
                )
            ),
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                guideAccent.copy(alpha = 0.30f),
                                InfinityColors.AuroraCyan.copy(alpha = 0.16f)
                            )
                        ),
                        cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                        style = Stroke(width = 5.dp.toPx())
                    )
                }
                .clip(guideShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            InfinityColors.GlassSurfaceFocusedTop,
                            InfinityColors.GlassSurfaceFocusedBottom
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
                        title = coord.focusedEmulatorPickerTitle ?: "Emulator Core / App",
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
                    "Emulator Manager › Picker"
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
                            CompanionBadge(text = "EMULATOR", color = guideAccent, filled = true)
                        } else if (coord.settingsDetailFocused && meta != null) {
                            val badgeLabel = when {
                                isEditingText -> "EDITING"
                                meta.opensSubpage -> "SUB-PAGE"
                                meta.kind == SettingsControlKind.TEXT_FIELD -> "TEXT"
                                meta.kind == SettingsControlKind.STEPPER -> "STEPPER"
                                meta.kind == SettingsControlKind.TOGGLE -> "TOGGLE"
                                meta.kind == SettingsControlKind.ACTION -> "ACTION"
                                else -> "INFO"
                            }
                            CompanionBadge(
                                text = badgeLabel,
                                color = if (isEditingText) InfinityColors.AuroraEmerald else guideAccent,
                                filled = true
                            )
                        }
                    }

                    Text(
                        text = guide.explanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = InfinityColors.TextPrimary.copy(alpha = 0.88f),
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
                                text = "Value:",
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
                            color = InfinityColors.ObsidianBase.copy(alpha = 0.55f),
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

        // Animated Contextual Visual Preview Card per Section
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
                                        text = "$glyphStyleLabel Glyphs • Deadzone $deadzonePct%",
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
                                    trackColor = InfinityColors.SurfaceElevated,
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

                SettingsCategory.DISPLAY -> {
                    val activeHex = meta?.accentHex ?: uiState.settings.fixedAccentHex
                    val activeSlotCount = normalizeBottomDockSlotCount(uiState.settings.bottomDockSlotCount)
                    val dockApps = uiState.settings.bottomDockPackages
                    val modeEnum = uiState.settings.screenMode
                    val swapped = uiState.settings.isScreenSwapped
                    val activeMode = when {
                        uiState.isVerticalTestActive -> "Portrait Test"
                        modeEnum == ScreenMode.AUTO_DUAL -> "Dual Screen"
                        else -> "Single Screen"
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        InfinityCard(
                            accent = accent,
                            isSelected = true,
                            cornerRadius = 12.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Clamshell & ${activeSlotCount}-Slot Deck",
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
                                                        swapped -> "COMP"
                                                        else -> "PRIMARY"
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
                                                        else -> if (uiState.settings.autoHideBottomDock) "AUTO" else "DECK"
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

                        // Glowing Neon Accent Swatches Card
                        InfinityCard(
                            accent = accent,
                            cornerRadius = 12.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (uiState.settings.dynamicAccentEnabled) "Theme • Dynamic Artwork" else "OLED Neon Accent",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = InfinityColors.TextPrimary
                                    )
                                    CompanionBadge(
                                        text = if (uiState.settings.dynamicAccentEnabled) "DYNAMIC" else activeHex.uppercase(),
                                        color = accent,
                                        filled = true
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    NEON_THEME_SWATCHES.forEach { (hex, _) ->
                                        val swatchColor = remember(hex, accent) {
                                            DynamicPaletteExtractor.parseColorSafe(hex, accent)
                                        }
                                        val selected = !uiState.settings.dynamicAccentEnabled &&
                                            activeHex.equals(hex, ignoreCase = true)
                                        val swatchScaleState = animateFloatAsState(
                                            targetValue = if (selected) 1f else 0.75f,
                                            animationSpec = ConsoleMotion.FocusSpring,
                                            label = "companionSwatchScale"
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = swatchColor,
                                            border = BorderStroke(
                                                width = if (selected) 2.dp else 1.dp,
                                                color = if (selected) InfinityColors.TextPrimary else InfinityColors.BorderSubtle
                                            ),
                                            modifier = Modifier
                                                .size(24.dp)
                                                .graphicsLayer {
                                                    val s = swatchScaleState.value
                                                    scaleX = s
                                                    scaleY = s
                                                }
                                        ) {}
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsCategory.ACCOUNTS -> {
                    val hasScraperKeys = uiState.settings.steamGridDbApiKey.isNotBlank() ||
                        uiState.settings.screenScraperUser.isNotBlank()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        CompanionStatCard(
                            label = "RomM",
                            value = if (uiState.rommState.isConnected) "Online" else "Offline",
                            color = if (uiState.rommState.isConnected) InfinityColors.AuroraEmerald else InfinityColors.TextMuted,
                            icon = Icons.Rounded.CloudDownload,
                            modifier = Modifier.weight(1f)
                        )
                        CompanionStatCard(
                            label = "RA",
                            value = if (uiState.raState.isLoggedIn) "${uiState.raState.profile?.totalPoints ?: 0} pts" else "Signed Out",
                            color = if (uiState.raState.isLoggedIn) InfinityColors.AuroraGold else InfinityColors.TextMuted,
                            icon = Icons.Rounded.EmojiEvents,
                            modifier = Modifier.weight(1f)
                        )
                        CompanionStatCard(
                            label = "Scrapers",
                            value = if (hasScraperKeys) "Custom" else "Libretro",
                            color = InfinityColors.AuroraCyan,
                            icon = Icons.Rounded.Image,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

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
                            label = "ROMs",
                            value = "${uiState.allGamesCount}",
                            color = InfinityColors.AuroraEmerald,
                            icon = Icons.Rounded.Folder,
                            trailingIcon = Icons.Rounded.Memory,
                            modifier = Modifier.weight(1f)
                        )
                        CompanionStatCard(
                            label = "Systems",
                            value = "$populatedCount / ${uiState.platforms.size}",
                            color = InfinityColors.AuroraEmerald,
                            icon = Icons.Rounded.SportsEsports,
                            iconTint = InfinityColors.AuroraViolet,
                            badgeText = "SYSTEM",
                            modifier = Modifier.weight(1f)
                        )
                        CompanionStatCard(
                            label = "Overrides",
                            value = "$customFolders",
                            color = InfinityColors.AuroraEmerald,
                            icon = Icons.Rounded.Memory,
                            iconTint = InfinityColors.AuroraGold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                SettingsCategory.EMULATORS -> {
                    val explicitEmuCount = uiState.platforms.count { it.platform.defaultEmulatorId != null }
                    val scan = uiState.emulatorScanResult
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        CompanionStatCard(
                            label = "RA Cores",
                            value = "${scan.detectedCoreCount}",
                            color = if (scan.detectedCoreCount > 0) InfinityColors.AuroraEmerald else InfinityColors.TextMuted,
                            icon = Icons.Rounded.Memory,
                            modifier = Modifier.weight(1f)
                        )
                        CompanionStatCard(
                            label = "Android Apps",
                            value = "${uiState.androidApps.size}",
                            color = InfinityColors.AuroraCyan,
                            icon = Icons.Rounded.SportsEsports,
                            modifier = Modifier.weight(1f)
                        )
                        CompanionStatCard(
                            label = "Assigned",
                            value = "$explicitEmuCount",
                            color = InfinityColors.AuroraViolet,
                            icon = Icons.Rounded.CheckCircle,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
