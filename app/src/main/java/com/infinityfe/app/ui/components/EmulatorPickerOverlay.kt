package com.infinityfe.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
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
import com.infinityfe.app.emulator.EmulatorAutoDetector
import com.infinityfe.app.emulator.EmulatorPickerItem
import com.infinityfe.app.emulator.GroupedEmulatorOptions
import com.infinityfe.app.emulator.RetroArchCorePreset
import com.infinityfe.app.emulator.SystemEmulatorScanResult
import com.infinityfe.app.emulator.builtInRetroArchCorePresets
import com.infinityfe.app.emulator.filterAndroidApps
import com.infinityfe.app.emulator.filterCorePresets
import com.infinityfe.app.emulator.filterDetectedCores
import com.infinityfe.app.emulator.filterDetectedStandalones
import com.infinityfe.app.emulator.filterPickerItems
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.neonAmbientBackdrop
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
    data class DetectedStandaloneRow(val standalone: DetectedStandaloneEmulator, val matchesPlatform: Boolean) : PickerRow("det_sa_${standalone.profileId}")
    data class AndroidAppRow(val app: AndroidAppInfo, val isKnownEmulator: Boolean) : PickerRow("app_${app.packageName}")
}

/**
 * Full-screen Top-display controller-first & touch-friendly emulator/core/app selector window
 * used by both Settings -> Emulators (platform default) and Game Details (per-game override).
 *
 * Provides 3 tabs switchable via tap or L1/R1 / Left/Right:
 *  1) Auto & Detected: Live Auto (RetroArch Core -> Standalone App) + grouped catalog options
 *  2) Core Selector: Searchable list of detected RetroArch cores on device, recommended cores, and all built-in cores
 *  3) App Picker: Searchable list of detected standalone emulators (Azahar, Eden Duo, Dolphin, etc.) + all installed Android apps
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
    closeOnSelect: Boolean = false,
    confirmExitToSettings: Boolean = false,
    activeTextEditId: String? = null,
    modalActionNonce: Int = 0,
    modalLastAction: ModalGamepadCommand? = null,
    onSetActiveOverlayModal: (String?) -> Unit = {},
    onBeginTextEdit: (String) -> Unit = {},
    onEndTextEdit: (String?) -> Unit = {},
    onTouchInput: () -> Unit = {},
    onSelect: (String?) -> Unit,
    onSelectManualCore: ((corePath: String, coreLabel: String?) -> Unit)? = null,
    onSelectManualApp: ((AndroidAppInfo) -> Unit)? = null,
    onFocusedItemChanged: (title: String, subtitle: String) -> Unit = { _, _ -> },
    onDismiss: () -> Unit
) {
    val accent = LocalAccentColor.current
    val glyphs = buttonGlyphsFor(buttonGlyphStyle)
    val listState = rememberLazyListState()
    var activeTab by remember(options.platformId) { mutableStateOf(EmulatorPickerTab.RECOMMENDED) }
    var searchQuery by remember(options.platformId, activeTab) { mutableStateOf("") }
    var showExitConfirmation by remember(modalKey, options.platformId) { mutableStateOf(false) }

    val hasSearchBar = activeTab == EmulatorPickerTab.CORE_SELECTOR || activeTab == EmulatorPickerTab.APP_PICKER
    val searchFieldId = "${modalKey}_${activeTab.tagSuffix}_search"

    val allBuiltInCorePresets = remember { builtInRetroArchCorePresets() }

    val knownStandalonePackages = remember(scanResult) {
        scanResult.detectedStandaloneApps.map { it.packageName }.toSet()
    }
    val activeSelectedItem = remember(options, selectedEmulatorId) {
        options.findItem(selectedEmulatorId)
    }
    val activeSelectedCoreBase = remember(activeSelectedItem) {
        activeSelectedItem?.profile?.corePath?.let(EmulatorAutoDetector::extractCoreBaseName)
    }
    val currentAssignedSummary = remember(activeSelectedItem, options, selectedEmulatorId) {
        when {
            activeSelectedItem != null -> activeSelectedItem.profile.name
            selectedEmulatorId == null ->
                options.resolvedAutoItem?.let { "Auto → ${it.profile.name}" } ?: options.autoTitle
            else -> selectedEmulatorId
        }
    }

    val rows = remember(
        activeTab,
        searchQuery,
        options,
        scanResult,
        installedAndroidApps,
        allBuiltInCorePresets,
        knownStandalonePackages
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
                if (scanResult.retroArchSandboxRestricted && searchQuery.isBlank()) {
                    add(
                        PickerRow.InfoBanner(
                            id = "ra_sandbox",
                            message = "Android hides RetroArch's private cores folder from other apps. Pick any detected or built-in core below, or switch to App Picker for standalone emulators."
                        )
                    )
                }

                val filteredDetected = filterDetectedCores(scanResult.detectedCores, searchQuery)
                if (filteredDetected.isNotEmpty()) {
                    val sortedDetected = filteredDetected.sortedByDescending {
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

                val compatibleCores = filterPickerItems(
                    options.flatItems.filter { it.isRetroArch },
                    searchQuery
                )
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

                val compatibleProfileIds = options.flatItems.filter { it.isRetroArch }.map { it.profile.id }.toSet()
                val otherPresets = filterCorePresets(
                    allBuiltInCorePresets.filter { it.id !in compatibleProfileIds },
                    searchQuery
                )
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

                if (filteredDetected.isEmpty() && compatibleCores.isEmpty() && otherPresets.isEmpty()) {
                    add(
                        PickerRow.InfoBanner(
                            id = "empty_cores_search",
                            message = "No RetroArch cores match \"${searchQuery.trim()}\". Clear search to browse all cores."
                        )
                    )
                }
            }

            EmulatorPickerTab.APP_PICKER -> buildList<PickerRow> {
                val installedStandaloneItems = filterPickerItems(
                    options.flatItems.filter { it.isInstalled && !it.isRetroArch },
                    searchQuery
                )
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

                val shownStandaloneIds = options.flatItems.filter { it.isInstalled && !it.isRetroArch }
                    .map { it.profile.id }
                    .toSet()
                val otherDetectedStandalones = filterDetectedStandalones(
                    scanResult.detectedStandaloneApps.filter { it.profileId !in shownStandaloneIds },
                    searchQuery
                )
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

                val sortedApps = filterAndroidApps(installedAndroidApps, searchQuery).sortedWith(
                    compareByDescending<AndroidAppInfo> { it.packageName in knownStandalonePackages }
                        .thenBy { it.label.lowercase() }
                )
                if (sortedApps.isNotEmpty() || searchQuery.isBlank()) {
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

                if (installedStandaloneItems.isEmpty() && otherDetectedStandalones.isEmpty() && sortedApps.isEmpty() && searchQuery.isNotBlank()) {
                    add(
                        PickerRow.InfoBanner(
                            id = "empty_apps_search",
                            message = "No installed apps or emulators match \"${searchQuery.trim()}\"."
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

    val selectableOffset = if (hasSearchBar) 1 else 0

    val initialSelectionSlot = remember(activeTab, options, selectedEmulatorId, selectableRowIndices, hasSearchBar) {
        if (activeTab == EmulatorPickerTab.RECOMMENDED && selectedEmulatorId == null) {
            0
        } else if (selectedEmulatorId != null) {
            val matchRowIdx = rows.indexOfFirst { row ->
                (row is PickerRow.EmulatorRow && row.item.profile.id == selectedEmulatorId) ||
                    (row is PickerRow.DetectedCoreRow && row.core.matchedProfileId == selectedEmulatorId) ||
                    (row is PickerRow.CorePresetRow && row.preset.id == selectedEmulatorId) ||
                    (row is PickerRow.DetectedStandaloneRow && row.standalone.profileId == selectedEmulatorId)
            }
            val listSlot = selectableRowIndices.indexOf(matchRowIdx)
            if (listSlot >= 0) selectableOffset + listSlot else if (hasSearchBar && selectableRowIndices.isNotEmpty()) 1 else 0
        } else {
            if (hasSearchBar && selectableRowIndices.isNotEmpty()) 1 else 0
        }
    }

    var focusSlot by remember(options.platformId, activeTab, selectedEmulatorId) {
        mutableIntStateOf(initialSelectionSlot)
    }
    val maxSlot = (selectableOffset + selectableRowIndices.size - 1).coerceAtLeast(0)
    focusSlot = focusSlot.coerceIn(0, maxSlot)

    fun activateRow(row: PickerRow?) {
        var applied = false
        when (row) {
            is PickerRow.AutoRow -> {
                onSelect(null)
                applied = true
            }
            is PickerRow.EmulatorRow -> {
                onSelect(row.item.profile.id)
                applied = true
            }
            is PickerRow.DetectedCoreRow -> {
                val matchedId = row.core.matchedProfileId
                if (matchedId != null && row.matchesPlatform) {
                    onSelect(matchedId)
                    applied = true
                } else if (onSelectManualCore != null) {
                    onSelectManualCore(row.core.corePath, row.core.displayName)
                    applied = true
                } else if (matchedId != null) {
                    onSelect(matchedId)
                    applied = true
                }
            }
            is PickerRow.CorePresetRow -> {
                if (options.platformId in row.preset.platformIds || onSelectManualCore == null) {
                    onSelect(row.preset.id)
                } else {
                    onSelectManualCore(row.preset.corePath, "RetroArch (${row.preset.displayName})")
                }
                applied = true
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
                applied = true
            }
            is PickerRow.AndroidAppRow -> {
                if (onSelectManualApp != null) {
                    onSelectManualApp(row.app)
                    applied = true
                }
            }
            else -> Unit
        }
        if (applied && closeOnSelect) {
            onDismiss()
        }
    }

    fun requestBackExit() {
        onEndTextEdit(null)
        if (confirmExitToSettings) {
            showExitConfirmation = true
        } else {
            onDismiss()
        }
    }

    fun switchTab(delta: Int) {
        onEndTextEdit(null)
        val tabs = EmulatorPickerTab.entries
        val next = (tabs.indexOf(activeTab) + delta).mod(tabs.size)
        activeTab = tabs[next]
    }

    DisposableEffect(modalKey) {
        onSetActiveOverlayModal(modalKey)
        onDispose {
            onEndTextEdit(null)
            onSetActiveOverlayModal(null)
        }
    }

    val focusedRow = remember(rows, focusSlot, selectableOffset, selectableRowIndices, hasSearchBar) {
        val lazyIdx = if (hasSearchBar && focusSlot == 0) null else selectableRowIndices.getOrNull(focusSlot - selectableOffset)
        lazyIdx?.let { rows.getOrNull(it) }
    }
    LaunchedEffect(focusedRow, title, subtitle) {
        when (val r = focusedRow) {
            is PickerRow.AutoRow -> onFocusedItemChanged(options.autoTitle, "Auto-Detect Core or Standalone App")
            is PickerRow.EmulatorRow -> onFocusedItemChanged(r.item.profile.name, r.item.matchedPackage ?: r.item.profile.packageName)
            is PickerRow.DetectedCoreRow -> onFocusedItemChanged(r.core.displayName, r.core.coreFileName)
            is PickerRow.CorePresetRow -> onFocusedItemChanged("RetroArch (${r.preset.displayName})", r.preset.coreFileName)
            is PickerRow.DetectedStandaloneRow -> onFocusedItemChanged(r.standalone.displayName, r.standalone.packageName)
            is PickerRow.AndroidAppRow -> onFocusedItemChanged(r.app.label, r.app.packageName)
            else -> onFocusedItemChanged(title, subtitle)
        }
    }

    LaunchedEffect(focusSlot, isControllerMode, rows.size, activeTab) {
        if (!isControllerMode) return@LaunchedEffect
        if (hasSearchBar && focusSlot == 0) {
            listState.animateScrollToItem(0)
        } else {
            val lazyIdx = selectableRowIndices.getOrNull(focusSlot - selectableOffset) ?: return@LaunchedEffect
            listState.smartCenterScrollToItem(lazyIdx)
        }
    }

    var handledNonce by remember { mutableIntStateOf(modalActionNonce) }
    LaunchedEffect(modalActionNonce) {
        if (modalActionNonce > handledNonce) {
            handledNonce = modalActionNonce
            if (showExitConfirmation) {
                when (modalLastAction) {
                    ModalGamepadCommand.CONFIRM -> {
                        showExitConfirmation = false
                        onDismiss()
                    }
                    ModalGamepadCommand.BACK -> {
                        showExitConfirmation = false
                    }
                    else -> Unit
                }
                return@LaunchedEffect
            }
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
                    if (hasSearchBar && focusSlot == 0) {
                        onBeginTextEdit(searchFieldId)
                    } else {
                        val rowIdx = selectableRowIndices.getOrNull(focusSlot - selectableOffset)
                        activateRow(rowIdx?.let { rows.getOrNull(it) })
                    }
                }
                ModalGamepadCommand.SECONDARY -> {
                    onSelect(null)
                    if (closeOnSelect) {
                        onDismiss()
                    }
                }
                ModalGamepadCommand.BACK -> requestBackExit()
                else -> Unit
            }
        }
    }

    val focusedLazyIdx = if (focusSlot >= selectableOffset) {
        selectableRowIndices.getOrNull(focusSlot - selectableOffset)
    } else {
        null
    }
    val consumeBackdropInteraction = remember { MutableInteractionSource() }

    Surface(
        color = InfinityColors.ObsidianBase,
        modifier = Modifier
            .fillMaxSize()
            .neonAmbientBackdrop(accent)
            .clickable(
                interactionSource = consumeBackdropInteraction,
                indication = null
            ) {
                onTouchInput()
            }
            .testTag("emulator_picker_overlay")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // Full-Screen Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconButton(
                        onClick = {
                            onTouchInput()
                            requestBackExit()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("emulator_picker_close")
                            .focusProperties { canFocus = false }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = InfinityColors.TextPrimary
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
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

                    // Live Active Assignment Pill (updates immediately when user picks a core or emulator)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                        modifier = Modifier.testTag("emulator_picker_active_pill")
                    ) {
                        Text(
                            text = "Assigned: $currentAssignedSummary",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

            // 3-Tab Strip: Auto & Detected | Core Selector | App Picker
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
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
                                onEndTextEdit(null)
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

            if (hasSearchBar) {
                ControllerSearchBar(
                    fieldId = searchFieldId,
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = if (activeTab == EmulatorPickerTab.CORE_SELECTOR) {
                        "Search detected & built-in RetroArch cores..."
                    } else {
                        "Search standalone emulators & installed apps..."
                    },
                    activeTextEditId = activeTextEditId,
                    onBeginEdit = onBeginTextEdit,
                    onEndEdit = onEndTextEdit,
                    isFocused = isControllerMode && focusSlot == 0,
                    buttonGlyphStyle = buttonGlyphStyle,
                    onTouchInput = onTouchInput,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("emulator_picker_search_${activeTab.tagSuffix}")
                )
            }

            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("emulator_picker_list")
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
                            val isSelected = (core.matchedProfileId != null && selectedEmulatorId == core.matchedProfileId) ||
                                (activeSelectedCoreBase != null && activeSelectedCoreBase == core.coreBaseName)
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

                        is PickerRow.CorePresetRow -> {
                            val preset = row.preset
                            val presetBase = EmulatorAutoDetector.extractCoreBaseName(preset.corePath)
                            val isSelected = selectedEmulatorId == preset.id ||
                                (activeSelectedCoreBase != null && activeSelectedCoreBase == presetBase)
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
                            val isSelected = selectedEmulatorId == sa.profileId ||
                                (activeSelectedItem != null && !activeSelectedItem.isRetroArch && sa.packageName in activeSelectedItem.profile.allCandidatePackages())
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
                            val isSelected = activeSelectedItem != null &&
                                !activeSelectedItem.isRetroArch &&
                                app.packageName in activeSelectedItem.profile.allCandidatePackages()
                            val badges = buildList<Pair<String, Color>> {
                                if (isSelected) add("ACTIVE" to accent)
                                if (row.isKnownEmulator) {
                                    add("EMULATOR" to InfinityColors.NeonCyan)
                                }
                                add("INSTALLED APP" to InfinityColors.Success)
                            }
                            EmulatorPickerRowCard(
                                title = app.label.ifBlank { app.packageName },
                                subtitle = app.packageName,
                                subtitleColor = InfinityColors.TextMuted,
                                isSelected = isSelected,
                                isFocused = isFocused,
                                leadingIcon = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.Apps,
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
                        ButtonPrompt(
                            glyphs.confirm,
                            if (hasSearchBar && focusSlot == 0) "Open Keyboard" else "Select",
                            highlighted = true
                        ),
                        ButtonPrompt("L1/R1", "Switch Tab"),
                        ButtonPrompt(glyphs.favorite, "Auto Default"),
                        ButtonPrompt(
                            glyphs.back,
                            when {
                                activeTextEditId != null -> "Close Keyboard"
                                confirmExitToSettings -> "Back to Settings"
                                else -> "Back"
                            }
                        )
                    )
                )
            }
        }

            if (showExitConfirmation) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(InfinityColors.SpaceBase.copy(alpha = 0.82f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            onTouchInput()
                            showExitConfirmation = false
                        }
                        .padding(20.dp)
                        .testTag("emulator_picker_exit_confirm_dialog"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = InfinityColors.SurfaceObsidian.copy(alpha = 0.98f),
                        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.78f)),
                        modifier = Modifier
                            .widthIn(max = 460.dp)
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { /* consume click inside dialog */ }
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = accent.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier
                                            .padding(8.dp)
                                            .size(20.dp)
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Return to Settings?",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = InfinityColors.TextPrimary,
                                        modifier = Modifier.semantics { heading() }
                                    )
                                    Text(
                                        text = "$title • $currentAssignedSummary",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = accent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Text(
                                text = "Are you sure you want to go back to the Settings page? Press ${glyphs.confirm} to confirm, or press ${glyphs.back} to continue changing emulators.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InfinityColors.TextSecondary
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ConsoleOsActionButton(
                                    label = "Continue Changing",
                                    onClick = {
                                        onTouchInput()
                                        showExitConfirmation = false
                                    },
                                    accent = accent,
                                    primary = false,
                                    buttonGlyph = glyphs.back,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("emulator_picker_exit_cancel")
                                )
                                ConsoleOsActionButton(
                                    label = "Go Back",
                                    onClick = {
                                        onTouchInput()
                                        showExitConfirmation = false
                                        onDismiss()
                                    },
                                    accent = accent,
                                    primary = true,
                                    buttonGlyph = glyphs.confirm,
                                    isFocused = isControllerMode,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("emulator_picker_exit_confirm")
                                )
                            }
                        }
                    }
                }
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
