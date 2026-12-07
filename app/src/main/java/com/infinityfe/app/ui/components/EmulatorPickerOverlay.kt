package com.infinityfe.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.display.ModalGamepadCommand
import com.infinityfe.app.emulator.DetectedRetroArchCore
import com.infinityfe.app.emulator.DetectedStandaloneEmulator
import com.infinityfe.app.emulator.DetectionSource
import com.infinityfe.app.emulator.EmulatorPickerItem
import com.infinityfe.app.emulator.GroupedEmulatorOptions
import com.infinityfe.app.emulator.RetroArchCorePreset
import com.infinityfe.app.emulator.SystemEmulatorScanResult
import com.infinityfe.app.emulator.builtInRetroArchCorePresets
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.smartCenterScrollToItem

enum class EmulatorPickerTab(val label: String, val tagSuffix: String) {
    RECOMMENDED("Auto & Detected", "recommended"),
    CORE_SELECTOR("Core Selector", "core_selector"),
    APP_PICKER("App Picker", "app_picker")
}

private sealed class PickerRow(val key: String) {
    data object AutoRow : PickerRow("auto_default")
    data class SectionHeader(val id: String, val title: String, val subtitle: String?) : PickerRow("hdr_$id")
    data class InfoBanner(val id: String, val message: String) : PickerRow("info_$id")
    data class EmulatorRow(val item: EmulatorPickerItem, val keyPrefix: String = "emu") : PickerRow("${keyPrefix}_${item.profile.id}")
    data class DetectedCoreRow(val core: DetectedRetroArchCore, val matchesPlatform: Boolean) : PickerRow("det_core_${core.coreBaseName}")
    data class CorePresetRow(val preset: RetroArchCorePreset) : PickerRow("preset_${preset.id}")
    data object BrowseCoreFileRow : PickerRow("browse_core_so")
    data class DetectedStandaloneRow(val standalone: DetectedStandaloneEmulator, val matchesPlatform: Boolean) : PickerRow("det_sa_${standalone.profileId}")
    data class AndroidAppRow(val app: AndroidAppInfo, val isKnownEmulator: Boolean) : PickerRow("app_${app.packageName}")
}

/**
 * Shared controller-first emulator selector overlay used by both
 * Settings → Emulators (platform default) and Game Details (per-game override).
 *
 * Provides 3 tabs switchable via tap or L1/R1 / Left/Right:
 *  1) Auto & Detected: Live Auto (RetroArch Core -> Standalone App) + grouped catalog options
 *  2) Core Selector: Detected on-disk RetroArch `.so` cores, recommended cores, SAF `.so` file picker, and all built-in cores
 *  3) App Picker: Detected standalone emulators (Azahar, Eden Duo, Dolphin, etc.) + all installed Android apps
 */
@Composable
fun EmulatorPickerOverlay(
    title: String,
    subtitle: String,
    options: GroupedEmulatorOptions,
    selectedEmulatorId: String?,
    isControllerMode: Boolean,
    buttonGlyphStyle: ButtonGlyphStyle,
    scanResult: SystemEmulatorScanResult = SystemEmulatorScanResult(),
    installedAndroidApps: List<AndroidAppInfo> = emptyList(),
    modalKey: String = "emulator_picker",
    modalActionNonce: Int = 0,
    modalLastAction: ModalGamepadCommand? = null,
    onSetActiveOverlayModal: (String?) -> Unit = {},
    onTouchInput: () -> Unit = {},
    onSelect: (String?) -> Unit,
    onSelectManualCore: ((corePath: String, coreLabel: String?) -> Unit)? = null,
    onSelectManualApp: ((AndroidAppInfo) -> Unit)? = null,
    onBrowseCoreFile: (((String) -> Unit) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val accent = LocalAccentColor.current
    val glyphs = buttonGlyphsFor(buttonGlyphStyle)
    val listState = rememberLazyListState()
    var activeTab by remember(options.platformId) { mutableStateOf(EmulatorPickerTab.RECOMMENDED) }

    val allBuiltInCorePresets = remember { builtInRetroArchCorePresets() }

    val knownStandalonePackages = remember(scanResult) {
        scanResult.detectedStandaloneApps.map { it.packageName }.toSet()
    }

    val rows = remember(
        activeTab,
        options,
        scanResult,
        installedAndroidApps,
        allBuiltInCorePresets,
        onBrowseCoreFile != null,
        onSelectManualCore != null
    ) {
        when (activeTab) {
            EmulatorPickerTab.RECOMMENDED -> buildList<PickerRow> {
                add(PickerRow.AutoRow)
                options.groups.forEach { group ->
                    add(PickerRow.SectionHeader(group.id, group.title, group.subtitle))
                    group.items.forEach { item ->
                        add(PickerRow.EmulatorRow(item, keyPrefix = "rec"))
                    }
                }
            }

            EmulatorPickerTab.CORE_SELECTOR -> buildList<PickerRow> {
                if (scanResult.retroArchSandboxRestricted) {
                    add(
                        PickerRow.InfoBanner(
                            id = "ra_sandbox",
                            message = "Android hides RetroArch's private cores folder from other apps. Pick any core preset below or browse for a .so file on storage."
                        )
                    )
                }

                if (scanResult.detectedCores.isNotEmpty()) {
                    val sortedDetected = scanResult.detectedCores.sortedByDescending {
                        options.platformId in it.supportedPlatformIds
                    }
                    add(
                        PickerRow.SectionHeader(
                            id = "detected_cores",
                            title = "Detected RetroArch Cores on Device",
                            subtitle = "${sortedDetected.size} core${if (sortedDetected.size == 1) "" else "s"} discovered"
                        )
                    )
                    sortedDetected.forEach { core ->
                        add(
                            PickerRow.DetectedCoreRow(
                                core = core,
                                matchesPlatform = options.platformId in core.supportedPlatformIds
                            )
                        )
                    }
                }

                val compatibleCores = options.flatItems.filter { it.isRetroArch }
                if (compatibleCores.isNotEmpty()) {
                    add(
                        PickerRow.SectionHeader(
                            id = "compat_cores",
                            title = "Recommended Cores for This Console",
                            subtitle = if (scanResult.hasRetroArchInstalled) {
                                "RetroArch installed (${scanResult.preferredRetroArchPackage})"
                            } else {
                                "Install RetroArch to launch these cores"
                            }
                        )
                    )
                    compatibleCores.forEach { item ->
                        add(PickerRow.EmulatorRow(item, keyPrefix = "core"))
                    }
                }

                if (onBrowseCoreFile != null && onSelectManualCore != null) {
                    add(
                        PickerRow.SectionHeader(
                            id = "browse_so_hdr",
                            title = "Manual .so Core File",
                            subtitle = "Pick any libretro .so file from internal storage or SD card"
                        )
                    )
                    add(PickerRow.BrowseCoreFileRow)
                }

                val compatibleProfileIds = compatibleCores.map { it.profile.id }.toSet()
                val otherPresets = allBuiltInCorePresets.filter { it.id !in compatibleProfileIds }
                if (otherPresets.isNotEmpty()) {
                    add(
                        PickerRow.SectionHeader(
                            id = "all_cores",
                            title = "All Built-In RetroArch Cores",
                            subtitle = "${otherPresets.size} additional cores available"
                        )
                    )
                    otherPresets.forEach { preset ->
                        add(PickerRow.CorePresetRow(preset))
                    }
                }
            }

            EmulatorPickerTab.APP_PICKER -> buildList<PickerRow> {
                val installedStandaloneItems = options.flatItems.filter { it.isInstalled && !it.isRetroArch }
                if (installedStandaloneItems.isNotEmpty()) {
                    add(
                        PickerRow.SectionHeader(
                            id = "compat_apps",
                            title = "Compatible Standalone Emulators (Installed)",
                            subtitle = "${installedStandaloneItems.size} ready for this console"
                        )
                    )
                    installedStandaloneItems.forEach { item ->
                        add(PickerRow.EmulatorRow(item, keyPrefix = "sa"))
                    }
                }

                val shownStandaloneIds = installedStandaloneItems.map { it.profile.id }.toSet()
                val otherDetectedStandalones = scanResult.detectedStandaloneApps.filter { it.profileId !in shownStandaloneIds }
                if (otherDetectedStandalones.isNotEmpty()) {
                    add(
                        PickerRow.SectionHeader(
                            id = "other_sa",
                            title = "Other Detected Standalone Emulators",
                            subtitle = "Installed on this device (e.g. Azahar, Eden Duo, Dolphin)"
                        )
                    )
                    otherDetectedStandalones.forEach { sa ->
                        add(
                            PickerRow.DetectedStandaloneRow(
                                standalone = sa,
                                matchesPlatform = options.platformId in sa.supportedPlatformIds
                            )
                        )
                    }
                }

                val sortedApps = installedAndroidApps.sortedWith(
                    compareByDescending<AndroidAppInfo> { it.packageName in knownStandalonePackages }
                        .thenBy { it.label.lowercase() }
                )
                add(
                    PickerRow.SectionHeader(
                        id = "all_android_apps",
                        title = "All Installed Android Apps",
                        subtitle = if (sortedApps.isEmpty()) {
                            "No launchable Android apps indexed"
                        } else {
                            "${sortedApps.size} apps • pick any emulator or fork"
                        }
                    )
                )
                sortedApps.forEach { app ->
                    add(
                        PickerRow.AndroidAppRow(
                            app = app,
                            isKnownEmulator = app.packageName in knownStandalonePackages
                        )
                    )
                }
            }
        }
    }

    val selectableRowIndices = remember(rows) {
        rows.mapIndexedNotNull { idx, row ->
            if (row is PickerRow.SectionHeader || row is PickerRow.InfoBanner) null else idx
        }
    }

    val initialSelectionSlot = remember(activeTab, options, selectedEmulatorId, selectableRowIndices) {
        if (activeTab == EmulatorPickerTab.RECOMMENDED && selectedEmulatorId == null) {
            0
        } else if (selectedEmulatorId != null) {
            val matchRowIdx = rows.indexOfFirst { row ->
                (row is PickerRow.EmulatorRow && row.item.profile.id == selectedEmulatorId) ||
                    (row is PickerRow.DetectedCoreRow && row.core.matchedProfileId == selectedEmulatorId) ||
                    (row is PickerRow.CorePresetRow && row.preset.id == selectedEmulatorId) ||
                    (row is PickerRow.DetectedStandaloneRow && row.standalone.profileId == selectedEmulatorId)
            }
            selectableRowIndices.indexOf(matchRowIdx).coerceAtLeast(0)
        } else {
            0
        }
    }

    var focusSlot by remember(options.platformId, activeTab, selectedEmulatorId) {
        mutableIntStateOf(initialSelectionSlot)
    }
    val maxSlot = (selectableRowIndices.size - 1).coerceAtLeast(0)
    focusSlot = focusSlot.coerceIn(0, maxSlot)

    fun activateRow(row: PickerRow?) {
        when (row) {
            is PickerRow.AutoRow -> {
                onSelect(null)
                onDismiss()
            }
            is PickerRow.EmulatorRow -> {
                onSelect(row.item.profile.id)
                onDismiss()
            }
            is PickerRow.DetectedCoreRow -> {
                val matchedId = row.core.matchedProfileId
                if (matchedId != null && row.matchesPlatform) {
                    onSelect(matchedId)
                } else if (onSelectManualCore != null) {
                    onSelectManualCore(row.core.corePath, row.core.displayName)
                } else if (matchedId != null) {
                    onSelect(matchedId)
                }
                onDismiss()
            }
            is PickerRow.CorePresetRow -> {
                if (options.platformId in row.preset.platformIds || onSelectManualCore == null) {
                    onSelect(row.preset.id)
                } else {
                    onSelectManualCore(row.preset.corePath, "RetroArch (${row.preset.displayName})")
                }
                onDismiss()
            }
            is PickerRow.BrowseCoreFileRow -> {
                if (onBrowseCoreFile != null && onSelectManualCore != null) {
                    onBrowseCoreFile { pickedPath ->
                        onSelectManualCore(pickedPath, null)
                        onDismiss()
                    }
                }
            }
            is PickerRow.DetectedStandaloneRow -> {
                if (row.matchesPlatform || onSelectManualApp == null) {
                    onSelect(row.standalone.profileId)
                } else {
                    val matchedApp = installedAndroidApps.firstOrNull { it.packageName == row.standalone.packageName }
                        ?: AndroidAppInfo(
                            packageName = row.standalone.packageName,
                            label = row.standalone.displayName,
                            isAutoDetectedGame = false,
                            isGame = false,
                            icon = null,
                            isFavorite = false,
                            isHidden = false,
                            isPinnedGame = false,
                            preferredDisplayMode = "AUTO",
                            launchCount = 0,
                            lastLaunchedAt = 0L
                        )
                    onSelectManualApp(matchedApp)
                }
                onDismiss()
            }
            is PickerRow.AndroidAppRow -> {
                if (onSelectManualApp != null) {
                    onSelectManualApp(row.app)
                    onDismiss()
                }
            }
            else -> Unit
        }
    }

    fun switchTab(delta: Int) {
        val tabs = EmulatorPickerTab.entries
        val next = (tabs.indexOf(activeTab) + delta).mod(tabs.size)
        activeTab = tabs[next]
    }

    DisposableEffect(modalKey) {
        onSetActiveOverlayModal(modalKey)
        onDispose { onSetActiveOverlayModal(null) }
    }

    LaunchedEffect(focusSlot, isControllerMode, rows.size, activeTab) {
        val lazyIdx = selectableRowIndices.getOrNull(focusSlot) ?: return@LaunchedEffect
        if (isControllerMode) {
            listState.smartCenterScrollToItem(lazyIdx)
        }
    }

    var handledNonce by remember { mutableIntStateOf(modalActionNonce) }
    LaunchedEffect(modalActionNonce) {
        if (modalActionNonce > handledNonce) {
            handledNonce = modalActionNonce
            when (modalLastAction) {
                ModalGamepadCommand.UP -> {
                    focusSlot = (focusSlot - 1).coerceAtLeast(0)
                }
                ModalGamepadCommand.DOWN -> {
                    focusSlot = (focusSlot + 1).coerceAtMost(maxSlot)
                }
                ModalGamepadCommand.PREV_TAB, ModalGamepadCommand.LEFT -> {
                    switchTab(-1)
                }
                ModalGamepadCommand.NEXT_TAB, ModalGamepadCommand.RIGHT -> {
                    switchTab(1)
                }
                ModalGamepadCommand.CONFIRM -> {
                    val rowIdx = selectableRowIndices.getOrNull(focusSlot)
                    activateRow(rowIdx?.let { rows.getOrNull(it) })
                }
                ModalGamepadCommand.SECONDARY -> {
                    onSelect(null)
                    onDismiss()
                }
                ModalGamepadCommand.BACK -> onDismiss()
                else -> Unit
            }
        }
    }

    val focusedLazyIdx = selectableRowIndices.getOrNull(focusSlot)

    ConsoleModalBackdrop(
        onDismiss = onDismiss,
        onTouchInput = onTouchInput,
        maxWidthDp = 660,
        maxHeightFraction = 0.90f
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("emulator_picker_overlay")
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() }
                    )
                    val summaryLine = buildString {
                        append(subtitle)
                        if (scanResult.detectedCoreCount > 0) {
                            append(" • ${scanResult.detectedCoreCount} core${if (scanResult.detectedCoreCount == 1) "" else "s"} detected")
                        }
                        append(" • ${options.installedCount} ready")
                    }
                    Text(
                        text = summaryLine,
                        style = MaterialTheme.typography.labelMedium,
                        color = InfinityColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!isControllerMode) {
                    IconButton(
                        onClick = {
                            onTouchInput()
                            onDismiss()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("emulator_picker_close")
                            .focusProperties { canFocus = false }
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = InfinityColors.TextSecondary)
                    }
                }
            }

            // 3-Tab Strip: Auto & Detected | Core Selector | App Picker
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EmulatorPickerTab.entries.forEach { tab ->
                    val isSelectedTab = tab == activeTab
                    val shape = RoundedCornerShape(9.dp)
                    val tabIcon = when (tab) {
                        EmulatorPickerTab.RECOMMENDED -> Icons.Rounded.AutoAwesome
                        EmulatorPickerTab.CORE_SELECTOR -> Icons.Rounded.Memory
                        EmulatorPickerTab.APP_PICKER -> Icons.Rounded.Apps
                    }
                    Surface(
                        shape = shape,
                        color = if (isSelectedTab) accent.copy(alpha = 0.22f) else InfinityColors.SurfaceElevated,
                        border = BorderStroke(
                            width = if (isSelectedTab) 1.5.dp else 1.dp,
                            color = if (isSelectedTab) accent else InfinityColors.BorderSubtle
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(shape)
                            .testTag("emulator_picker_tab_${tab.tagSuffix}")
                            .focusProperties { canFocus = false }
                            .semantics {
                                role = Role.Tab
                                selected = isSelectedTab
                            }
                            .clickable {
                                onTouchInput()
                                activeTab = tab
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = tabIcon,
                                contentDescription = null,
                                tint = if (isSelectedTab) accent else InfinityColors.TextSecondary,
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .size(16.dp)
                            )
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelectedTab) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelectedTab) accent else InfinityColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                itemsIndexed(rows, key = { _, row -> row.key }) { rowIdx, row ->
                    val isFocused = isControllerMode && focusedLazyIdx == rowIdx
                    when (row) {
                        is PickerRow.AutoRow -> {
                            val isSelected = selectedEmulatorId == null
                            val resolved = options.resolvedAutoItem
                            val resolvedSubtitle = when {
                                resolved != null && resolved.isCoreDetectedOnDisk ->
                                    "Auto Core: ${resolved.profile.name} ✓"
                                resolved != null && resolved.isInstalled ->
                                    "Auto App: ${resolved.profile.name} ✓"
                                resolved != null ->
                                    "Fallback: ${resolved.profile.name} (Not installed)"
                                else -> "No compatible emulator profile detected"
                            }
                            EmulatorPickerRowCard(
                                title = options.autoTitle,
                                subtitle = resolvedSubtitle,
                                subtitleColor = if (resolved?.isInstalled == true) InfinityColors.Success else InfinityColors.TextSecondary,
                                isSelected = isSelected,
                                isFocused = isFocused,
                                leadingIcon = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.AutoAwesome,
                                badges = buildList {
                                    if (isSelected) add("ACTIVE" to accent)
                                    when (resolved?.detectionSource) {
                                        DetectionSource.RETROARCH_CORE -> add("DETECTED CORE" to InfinityColors.Success)
                                        DetectionSource.STANDALONE_APP -> add("STANDALONE APP" to InfinityColors.NeonCyan)
                                        DetectionSource.CUSTOM_EMULATOR -> add("CUSTOM" to InfinityColors.TextSecondary)
                                        else -> if (resolved?.isInstalled == true) add("READY" to InfinityColors.Success)
                                    }
                                },
                                accent = accent,
                                confirmGlyph = glyphs.confirm,
                                onClick = {
                                    onTouchInput()
                                    activateRow(row)
                                },
                                modifier = Modifier.testTag("emulator_picker_auto_row")
                            )
                        }

                        is PickerRow.SectionHeader -> {
                            ConsoleSettingsSectionHeader(
                                title = row.title,
                                subtitle = row.subtitle,
                                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                            )
                        }

                        is PickerRow.InfoBanner -> {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = InfinityColors.SurfaceElevated,
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = row.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InfinityColors.TextSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }

                        is PickerRow.EmulatorRow -> {
                            val item = row.item
                            val isSelected = selectedEmulatorId == item.profile.id
                            val sub = buildString {
                                append(item.matchedPackage ?: item.profile.packageName)
                                item.coreDisplayName?.let { append(" • $it") }
                            }
                            val badges = buildList<Pair<String, Color>> {
                                if (isSelected) add("ACTIVE" to accent)
                                when {
                                    item.isCoreDetectedOnDisk -> add("DETECTED CORE" to InfinityColors.Success)
                                    item.isInstalled -> add("INSTALLED" to InfinityColors.Success)
                                    else -> add("NOT INSTALLED" to InfinityColors.TextMuted)
                                }
                                if (item.profile.usesDualScreen) {
                                    add("DUAL-SCREEN" to InfinityColors.NeonCyan)
                                }
                                add(item.kindLabel.uppercase() to InfinityColors.TextSecondary)
                            }
                            EmulatorPickerRowCard(
                                title = item.profile.name,
                                subtitle = sub,
                                subtitleColor = InfinityColors.TextMuted,
                                isSelected = isSelected,
                                isFocused = isFocused,
                                leadingIcon = when {
                                    isSelected -> Icons.Rounded.CheckCircle
                                    item.isRetroArch -> Icons.Rounded.Memory
                                    else -> Icons.Rounded.SportsEsports
                                },
                                badges = badges,
                                accent = accent,
                                confirmGlyph = glyphs.confirm,
                                onClick = {
                                    onTouchInput()
                                    activateRow(row)
                                },
                                modifier = Modifier.testTag("emulator_picker_item_${item.profile.id}")
                            )
                        }

                        is PickerRow.DetectedCoreRow -> {
                            val core = row.core
                            val isSelected = core.matchedProfileId != null && selectedEmulatorId == core.matchedProfileId
                            val badges = buildList<Pair<String, Color>> {
                                if (isSelected) add("ACTIVE" to accent)
                                add("DETECTED CORE" to InfinityColors.Success)
                                if (row.matchesPlatform) add("MATCHES SYSTEM" to InfinityColors.NeonCyan)
                                add(core.sourceLabel.uppercase() to InfinityColors.TextSecondary)
                            }
                            EmulatorPickerRowCard(
                                title = core.displayName,
                                subtitle = core.coreFileName,
                                subtitleColor = InfinityColors.TextSecondary,
                                isSelected = isSelected,
                                isFocused = isFocused,
                                leadingIcon = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.Memory,
                                badges = badges,
                                accent = accent,
                                confirmGlyph = glyphs.confirm,
                                onClick = {
                                    onTouchInput()
                                    activateRow(row)
                                },
                                modifier = Modifier.testTag("emulator_picker_detected_core_${core.coreBaseName}")
                            )
                        }

                        is PickerRow.BrowseCoreFileRow -> {
                            EmulatorPickerRowCard(
                                title = "Browse for .so Core File",
                                subtitle = "Select any libretro .so file from internal storage or SD card",
                                subtitleColor = InfinityColors.TextSecondary,
                                isSelected = false,
                                isFocused = isFocused,
                                leadingIcon = Icons.Rounded.FolderOpen,
                                badges = listOf("STORAGE PICKER" to accent),
                                accent = accent,
                                confirmGlyph = glyphs.confirm,
                                onClick = {
                                    onTouchInput()
                                    activateRow(row)
                                },
                                modifier = Modifier.testTag("emulator_picker_browse_core_file")
                            )
                        }

                        is PickerRow.CorePresetRow -> {
                            val preset = row.preset
                            val isSelected = selectedEmulatorId == preset.id
                            val badges = buildList<Pair<String, Color>> {
                                if (isSelected) add("ACTIVE" to accent)
                                if (preset.id in scanResult.detectedCoreProfileIds) {
                                    add("DETECTED CORE" to InfinityColors.Success)
                                } else {
                                    add("LIBRETRO CORE" to InfinityColors.TextSecondary)
                                }
                            }
                            EmulatorPickerRowCard(
                                title = "RetroArch (${preset.displayName})",
                                subtitle = preset.coreFileName,
                                subtitleColor = InfinityColors.TextMuted,
                                isSelected = isSelected,
                                isFocused = isFocused,
                                leadingIcon = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.Memory,
                                badges = badges,
                                accent = accent,
                                confirmGlyph = glyphs.confirm,
                                onClick = {
                                    onTouchInput()
                                    activateRow(row)
                                },
                                modifier = Modifier.testTag("emulator_picker_preset_${preset.id}")
                            )
                        }

                        is PickerRow.DetectedStandaloneRow -> {
                            val sa = row.standalone
                            val isSelected = selectedEmulatorId == sa.profileId
                            val badges = buildList<Pair<String, Color>> {
                                if (isSelected) add("ACTIVE" to accent)
                                add("INSTALLED" to InfinityColors.Success)
                                if (sa.usesDualScreen) add("DUAL-SCREEN" to InfinityColors.NeonCyan)
                                add("STANDALONE" to InfinityColors.TextSecondary)
                            }
                            EmulatorPickerRowCard(
                                title = sa.displayName,
                                subtitle = sa.packageName,
                                subtitleColor = InfinityColors.TextMuted,
                                isSelected = isSelected,
                                isFocused = isFocused,
                                leadingIcon = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.SportsEsports,
                                badges = badges,
                                accent = accent,
                                confirmGlyph = glyphs.confirm,
                                onClick = {
                                    onTouchInput()
                                    activateRow(row)
                                },
                                modifier = Modifier.testTag("emulator_picker_standalone_${sa.profileId}")
                            )
                        }

                        is PickerRow.AndroidAppRow -> {
                            val app = row.app
                            val badges = buildList<Pair<String, Color>> {
                                if (row.isKnownEmulator) {
                                    add("EMULATOR" to InfinityColors.NeonCyan)
                                }
                                add("INSTALLED APP" to InfinityColors.Success)
                            }
                            EmulatorPickerRowCard(
                                title = app.label.ifBlank { app.packageName },
                                subtitle = app.packageName,
                                subtitleColor = InfinityColors.TextMuted,
                                isSelected = false,
                                isFocused = isFocused,
                                leadingIcon = Icons.Rounded.Apps,
                                badges = badges,
                                accent = accent,
                                confirmGlyph = glyphs.confirm,
                                onClick = {
                                    onTouchInput()
                                    activateRow(row)
                                },
                                modifier = Modifier.testTag("emulator_picker_android_app_${app.packageName}")
                            )
                        }
                    }
                }
            }

            if (isControllerMode) {
                ButtonPromptBar(
                    prompts = listOf(
                        ButtonPrompt(glyphs.confirm, "Select", highlighted = true),
                        ButtonPrompt("L1/R1", "Switch Tab"),
                        ButtonPrompt(glyphs.favorite, "Auto Default"),
                        ButtonPrompt(glyphs.back, "Cancel")
                    )
                )
            }
        }
    }
}

@Composable
private fun EmulatorPickerRowCard(
    title: String,
    subtitle: String,
    subtitleColor: Color,
    isSelected: Boolean,
    isFocused: Boolean,
    leadingIcon: ImageVector,
    badges: List<Pair<String, Color>>,
    accent: Color,
    confirmGlyph: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(10.dp)
    val bgColor = when {
        isFocused -> accent.copy(alpha = 0.20f)
        isSelected -> accent.copy(alpha = 0.10f)
        else -> InfinityColors.SurfaceElevated
    }
    val borderColor = when {
        isFocused -> accent
        isSelected -> accent.copy(alpha = 0.55f)
        else -> InfinityColors.BorderSubtle
    }

    Surface(
        shape = shape,
        color = bgColor,
        border = BorderStroke(if (isFocused) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(shape)
            .focusProperties { canFocus = false }
            .semantics {
                role = Role.Button
                selected = isSelected || isFocused
            }
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = when {
                    isSelected || isFocused -> accent
                    else -> InfinityColors.TextSecondary
                },
                modifier = Modifier.size(20.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isFocused || isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (badges.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        badges.forEach { (label, badgeColor) ->
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = badgeColor.copy(alpha = 0.15f),
                                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (isFocused) {
                ConsoleActionBadge(
                    text = "$confirmGlyph Select",
                    accent = accent,
                    solid = true
                )
            }
        }
    }
}
