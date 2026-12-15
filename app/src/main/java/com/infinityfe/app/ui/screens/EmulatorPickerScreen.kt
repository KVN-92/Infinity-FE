package com.infinityfe.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.infinityfe.app.data.db.CustomEmulatorEntity
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.display.ModalGamepadCommand
import com.infinityfe.app.emulator.CompatibleRetroArchCoreChoice
import com.infinityfe.app.emulator.CompatibleRetroArchCoreOption
import com.infinityfe.app.emulator.DetectionSource
import com.infinityfe.app.emulator.EmulatorAutoDetector
import com.infinityfe.app.emulator.FilteredAndroidAppOption
import com.infinityfe.app.emulator.GroupedEmulatorOptions
import com.infinityfe.app.emulator.SystemEmulatorScanResult
import com.infinityfe.app.emulator.buildCompatibleRetroArchCoreOptions
import com.infinityfe.app.emulator.filterInstalledAppsForConsole
import com.infinityfe.app.ui.components.AnimatedNeonToggle
import com.infinityfe.app.ui.components.ButtonGlyphCap
import com.infinityfe.app.ui.components.ButtonPrompt
import com.infinityfe.app.ui.components.ButtonPromptBar
import com.infinityfe.app.ui.components.ConsoleActionBadge
import com.infinityfe.app.ui.components.ConsoleFocusRowShell
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.ConsoleScrollIndicatorsBox
import com.infinityfe.app.ui.components.ControllerSearchBar
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.InfinityIconBadge
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.components.InfinitySectionHeader
import com.infinityfe.app.ui.components.highContrastOnAccent
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalButtonGlyphGeneration
import com.infinityfe.app.ui.theme.LocalButtonGlyphStyle
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.theme.neonAmbientBackdrop
import com.infinityfe.app.ui.theme.smartCenterScrollToItem

enum class EmulatorPickerTab(val label: String, val tagSuffix: String) {
    CORE_SELECTOR("RetroArch Players", "core_selector"),
    APP_PICKER("Installed Apps", "app_picker")
}

private const val GRID_COLUMNS = 2

private sealed class PickerGridItem(
    val key: String,
    val fullSpan: Boolean,
    val selectable: Boolean
) {
    data class SectionHeader(val id: String, val title: String, val subtitle: String?) :
        PickerGridItem("hdr_$id", fullSpan = true, selectable = false)

    data object AutoRow :
        PickerGridItem("auto_default", fullSpan = true, selectable = true)

    data object ShowAllAppsToggleRow :
        PickerGridItem("show_all_apps_toggle", fullSpan = true, selectable = true)

    data class InfoBanner(val id: String, val message: String) :
        PickerGridItem("info_$id", fullSpan = true, selectable = false)

    data class CompatibleCoreTile(val coreOption: CompatibleRetroArchCoreOption) :
        PickerGridItem("core_${coreOption.id}", fullSpan = false, selectable = true)

    data class FilteredAppTile(val appOption: FilteredAndroidAppOption) :
        PickerGridItem("app_${appOption.app.packageName}", fullSpan = false, selectable = true)
}

/**
 * Dedicated full-screen Emulator/Core Selector & App Picker route used by
 * Settings -> Manage Emulators and Game Details (per-game override).
 *
 * Structured top-to-bottom on the app's full-screen OLED ambient backdrop:
 *  1. Top header bar: Back button (B), console title, subtitle, Assigned status pill,
 *     and Local-Library-style magnifying glass + [Y] search trigger + expandable search overlay
 *  2. Compact 2-tab bar: RetroArch Cores | Installed Apps (L1/R1 or D-pad)
 *  3. Compact 2-column LazyVerticalGrid with smooth 2D D-pad focus navigation
 *  4. Pinned bottom controller glyph bar: L1/R1, Y, X, B, A
 */
@Composable
fun EmulatorPickerScreen(
    title: String,
    subtitle: String,
    options: GroupedEmulatorOptions,
    selectedEmulatorId: String?,
    isControllerMode: Boolean,
    buttonGlyphStyle: ButtonGlyphStyle,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    scanResult: SystemEmulatorScanResult = SystemEmulatorScanResult(),
    installedAndroidApps: List<AndroidAppInfo> = emptyList(),
    customEmulators: List<CustomEmulatorEntity> = emptyList(),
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
    onSelectManualCore: ((corePath: String, coreLabel: String?) -> Unit)? = null,
    onSelectManualApp: ((AndroidAppInfo) -> Unit)? = null,
    onFocusedItemChanged: (title: String, subtitle: String) -> Unit = { _, _ -> },
    biosReadiness: com.infinityfe.app.emulator.PlatformBiosReadiness? = null
) {
    val accent = LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current
    val metrics = LocalThorDisplayMetrics.current
    val glyphGeneration = if (buttonGlyphStyle == LocalButtonGlyphStyle.current) {
        LocalButtonGlyphGeneration.current
    } else {
        ButtonGlyphGeneration.defaultFor(buttonGlyphStyle)
    }
    val glyphs = buttonGlyphsFor(
        generation = glyphGeneration,
        swapConfirmBack = com.infinityfe.app.ui.theme.LocalSwapConfirmBackButtons.current
    )
    val gridState = rememberLazyGridState()
    val searchFieldId = "emulator_picker_search"
    val narrowLayout = metrics.widthDp < 520

    val activeSelectedItem = remember(options, selectedEmulatorId) {
        options.findItem(selectedEmulatorId)
    }
    val activeSelectedCoreBase = remember(activeSelectedItem) {
        activeSelectedItem?.profile?.corePath?.let(EmulatorAutoDetector::extractCoreBaseName)
    }

    val initialTab = remember(options.platformId, selectedEmulatorId) {
        when {
            activeSelectedItem != null && !activeSelectedItem.isRetroArch -> EmulatorPickerTab.APP_PICKER
            activeSelectedItem != null && activeSelectedItem.isRetroArch -> EmulatorPickerTab.CORE_SELECTOR
            else -> {
                val hasCores = buildCompatibleRetroArchCoreOptions(
                    platformId = options.platformId,
                    options = options,
                    scanResult = scanResult,
                    searchQuery = ""
                ).isNotEmpty()
                if (hasCores) EmulatorPickerTab.CORE_SELECTOR else EmulatorPickerTab.APP_PICKER
            }
        }
    }

    var activeTab by remember(options.platformId) { mutableStateOf(initialTab) }
    var searchQuery by remember(options.platformId) { mutableStateOf("") }
    var isSearchOpen by remember(options.platformId) { mutableStateOf(false) }
    var wasEditingSearch by remember(options.platformId) { mutableStateOf(false) }
    var showAllApps by rememberSaveable(options.platformId) { mutableStateOf(false) }

    LaunchedEffect(activeTextEditId) {
        if (activeTextEditId == searchFieldId) {
            isSearchOpen = true
            wasEditingSearch = true
        } else if (wasEditingSearch) {
            wasEditingSearch = false
            isSearchOpen = false
        }
    }

    val compatibleCores = remember(options, scanResult, searchQuery) {
        buildCompatibleRetroArchCoreOptions(
            platformId = options.platformId,
            options = options,
            scanResult = scanResult,
            searchQuery = searchQuery
        )
    }

    val filteredApps = remember(
        options.platformId,
        installedAndroidApps,
        customEmulators,
        scanResult,
        showAllApps,
        searchQuery
    ) {
        filterInstalledAppsForConsole(
            platformId = options.platformId,
            installedAndroidApps = installedAndroidApps,
            customEmulators = customEmulators,
            scanResult = scanResult,
            showAllApps = showAllApps,
            searchQuery = searchQuery
        )
    }

    val capableAppsCount = remember(options.platformId, installedAndroidApps, customEmulators, scanResult) {
        filterInstalledAppsForConsole(
            platformId = options.platformId,
            installedAndroidApps = installedAndroidApps,
            customEmulators = customEmulators,
            scanResult = scanResult,
            showAllApps = false,
            searchQuery = ""
        ).size
    }

    val currentAssignedSummary = remember(activeSelectedItem, options, selectedEmulatorId) {
        when {
            activeSelectedItem != null -> activeSelectedItem.profile.name
            selectedEmulatorId == null ->
                options.resolvedAutoItem?.let { "Auto → ${it.profile.name}" } ?: "None Installed"
            else -> selectedEmulatorId
        }
    }

    val gridItems = remember(
        activeTab,
        searchQuery,
        showAllApps,
        compatibleCores,
        filteredApps,
        capableAppsCount,
        scanResult.hasRetroArchInstalled,
        biosReadiness
    ) {
        buildList<PickerGridItem> {
            if (biosReadiness != null &&
                biosReadiness.state == com.infinityfe.app.emulator.BiosReadinessState.MISSING &&
                biosReadiness.missingGroupLabels.isNotEmpty()
            ) {
                add(
                    PickerGridItem.InfoBanner(
                        id = "missing_bios",
                        message = "Missing BIOS: ${biosReadiness.missingGroupLabels.joinToString(", ")}. ${biosReadiness.hintText}"
                    )
                )
            }
            when (activeTab) {
                EmulatorPickerTab.CORE_SELECTOR -> {
                    val detectedCount = compatibleCores.count { it.isDetectedOnDisk }
                    val coreSubtitle = when {
                        compatibleCores.isEmpty() -> "No RetroArch players fit this console"
                        detectedCount > 0 && scanResult.hasRetroArchInstalled ->
                            "$detectedCount ready • ${compatibleCores.size} compatible"
                        scanResult.hasRetroArchInstalled ->
                            "RetroArch installed • ${compatibleCores.size} compatible"
                        else ->
                            "${compatibleCores.size} compatible (Install RetroArch to play)"
                    }
                    add(
                        PickerGridItem.SectionHeader(
                            id = "compatible_cores",
                            title = "RetroArch Players",
                            subtitle = coreSubtitle
                        )
                    )
                    if (searchQuery.isBlank()) {
                        add(PickerGridItem.AutoRow)
                    }
                    if (compatibleCores.isNotEmpty()) {
                        compatibleCores.forEach { coreOpt ->
                            add(PickerGridItem.CompatibleCoreTile(coreOpt))
                        }
                    } else {
                        add(
                            PickerGridItem.InfoBanner(
                                id = "empty_cores",
                                message = if (searchQuery.isNotBlank()) {
                                    "No compatible RetroArch players match \"$searchQuery\"."
                                } else {
                                    "No RetroArch players fit this console. Switch to Installed Apps (R1) to pick a standalone app."
                                }
                            )
                        )
                    }
                }

                EmulatorPickerTab.APP_PICKER -> {
                    val appsSubtitle = if (showAllApps) {
                        "All ${filteredApps.size} installed apps"
                    } else {
                        "$capableAppsCount compatible game app${if (capableAppsCount == 1) "" else "s"}"
                    }
                    add(
                        PickerGridItem.SectionHeader(
                            id = "installed_apps",
                            title = "Installed Apps",
                            subtitle = appsSubtitle
                        )
                    )
                    if (searchQuery.isBlank()) {
                        add(PickerGridItem.AutoRow)
                    }
                    add(PickerGridItem.ShowAllAppsToggleRow)
                    if (filteredApps.isNotEmpty()) {
                        filteredApps.forEach { appOpt ->
                            add(PickerGridItem.FilteredAppTile(appOpt))
                        }
                    } else {
                        add(
                            PickerGridItem.InfoBanner(
                                id = "empty_apps",
                                message = when {
                                    searchQuery.isNotBlank() && !showAllApps ->
                                        "No compatible game apps match \"$searchQuery\". Turn on 'Show All Installed Apps' above to search every app on your device."
                                    searchQuery.isNotBlank() ->
                                        "No installed apps match \"$searchQuery\"."
                                    else ->
                                        "No compatible standalone game apps found. Turn on 'Show All Installed Apps' above to pick any installed Android app."
                                }
                            )
                        )
                    }
                }
            }
        }.distinctBy { it.key }
    }

    // Build 2D visual rows of selectable grid indices for smooth Left/Right/Up/Down navigation
    val selectableRows = remember(gridItems) {
        val rowsList = mutableListOf<List<Int>>()
        var pendingPair = mutableListOf<Int>()
        fun flushPair() {
            if (pendingPair.isNotEmpty()) {
                rowsList += pendingPair.toList()
                pendingPair = mutableListOf()
            }
        }
        gridItems.forEachIndexed { idx, item ->
            if (!item.selectable) {
                flushPair()
            } else if (item.fullSpan) {
                flushPair()
                rowsList += listOf(idx)
            } else {
                pendingPair += idx
                if (pendingPair.size == GRID_COLUMNS) {
                    flushPair()
                }
            }
        }
        flushPair()
        rowsList.toList()
    }

    val selectableIndexSet = remember(selectableRows) {
        selectableRows.flatten().toSet()
    }

    fun findInitialGridIndex(): Int {
        val firstSelectable = selectableRows.firstOrNull()?.firstOrNull() ?: -1
        if (firstSelectable < 0) return -1
        if (selectedEmulatorId == null) return firstSelectable
        val matched = gridItems.indexOfFirst { item ->
            when (item) {
                is PickerGridItem.CompatibleCoreTile -> item.coreOption.id == selectedEmulatorId ||
                    (activeSelectedCoreBase != null && activeSelectedCoreBase.equals(item.coreOption.coreBaseName, ignoreCase = true))
                is PickerGridItem.FilteredAppTile -> activeSelectedItem != null &&
                    !activeSelectedItem.isRetroArch &&
                    (activeSelectedItem.matchedPackage?.equals(item.appOption.app.packageName, ignoreCase = true) == true ||
                        item.appOption.app.packageName in activeSelectedItem.profile.allCandidatePackages())
                else -> false
            }
        }
        return if (matched >= 0) matched else firstSelectable
    }

    var focusInTabBar by remember(options.platformId, selectedEmulatorId) {
        mutableStateOf(selectableRows.isEmpty())
    }
    var focusedGridIndex by remember(options.platformId, selectedEmulatorId) {
        mutableIntStateOf(findInitialGridIndex())
    }
    var preferredColumn by remember(options.platformId, selectedEmulatorId) {
        mutableIntStateOf(0)
    }

    // Keep focus valid whenever search results, tab, or toggle change
    if (selectableRows.isEmpty()) {
        focusInTabBar = true
        focusedGridIndex = -1
    } else if (!focusInTabBar && focusedGridIndex !in selectableIndexSet) {
        focusedGridIndex = selectableRows.first().first()
    }

    fun locateFocusIn2D(): Pair<Int, Int>? {
        if (focusInTabBar || focusedGridIndex < 0) return null
        selectableRows.forEachIndexed { rIdx, row ->
            val cIdx = row.indexOf(focusedGridIndex)
            if (cIdx >= 0) return rIdx to cIdx
        }
        return null
    }

    LaunchedEffect(activeTab) {
        gridState.scrollToItem(0)
    }

    fun openSearchOverlay() {
        isSearchOpen = true
        onBeginTextEdit(searchFieldId)
    }

    fun closeSearchOverlay() {
        isSearchOpen = false
        onEndTextEdit(null)
    }

    fun activateItem(item: PickerGridItem?) {
        var applied = false
        when (item) {
            is PickerGridItem.AutoRow -> {
                onSelect(null)
                applied = true
            }
            is PickerGridItem.CompatibleCoreTile -> {
                when (val choice = item.coreOption.choice) {
                    is CompatibleRetroArchCoreChoice.CatalogProfile -> {
                        onSelect(choice.item.profile.id)
                        applied = true
                    }
                    is CompatibleRetroArchCoreChoice.DetectedCore -> {
                        val matchedId = choice.core.matchedProfileId
                        if (matchedId != null && options.platformId in choice.core.supportedPlatformIds) {
                            onSelect(matchedId)
                            applied = true
                        } else if (onSelectManualCore != null) {
                            onSelectManualCore(choice.core.corePath, choice.core.displayName)
                            applied = true
                        } else if (matchedId != null) {
                            onSelect(matchedId)
                            applied = true
                        }
                    }
                    is CompatibleRetroArchCoreChoice.PresetCore -> {
                        if (options.findItem(choice.preset.id) != null) {
                            onSelect(choice.preset.id)
                            applied = true
                        } else if (onSelectManualCore != null) {
                            onSelectManualCore(choice.preset.corePath, "RetroArch (${choice.preset.displayName})")
                            applied = true
                        } else {
                            onSelect(choice.preset.id)
                            applied = true
                        }
                    }
                }
            }
            is PickerGridItem.ShowAllAppsToggleRow -> {
                showAllApps = !showAllApps
            }
            is PickerGridItem.FilteredAppTile -> {
                val app = item.appOption.app
                val exactProfileMatch = options.flatItems.firstOrNull { optItem ->
                    !optItem.isRetroArch && (
                        optItem.matchedPackage?.equals(app.packageName, ignoreCase = true) == true ||
                            optItem.profile.allCandidatePackages().any { it.equals(app.packageName, ignoreCase = true) }
                        )
                }
                if (exactProfileMatch != null && (exactProfileMatch.matchedPackage == null || exactProfileMatch.matchedPackage.equals(app.packageName, ignoreCase = true))) {
                    onSelect(exactProfileMatch.profile.id)
                    applied = true
                } else if (onSelectManualApp != null) {
                    onSelectManualApp(app)
                    applied = true
                } else if (exactProfileMatch != null) {
                    onSelect(exactProfileMatch.profile.id)
                    applied = true
                }
            }
            else -> Unit
        }
        if (applied) {
            onDismiss()
        }
    }

    fun requestBackExit() {
        when {
            isSearchOpen -> closeSearchOverlay()
            searchQuery.isNotEmpty() -> {
                searchQuery = ""
            }
            else -> {
                onEndTextEdit(null)
                onDismiss()
            }
        }
    }

    fun switchTab(targetTab: EmulatorPickerTab, keepTabBarFocus: Boolean = false) {
        if (isSearchOpen) {
            closeSearchOverlay()
        }
        activeTab = targetTab
        preferredColumn = 0
        focusInTabBar = keepTabBarFocus
        focusedGridIndex = -1
    }

    fun cycleTab(delta: Int, keepTabBarFocus: Boolean = false) {
        val tabs = EmulatorPickerTab.entries
        val step = com.infinityfe.app.ui.input.stepClampedIndex(
            currentIndex = tabs.indexOf(activeTab).coerceAtLeast(0),
            itemCount = tabs.size,
            delta = delta
        )
        if (step.didMove) {
            switchTab(tabs[step.nextIndex], keepTabBarFocus = keepTabBarFocus)
        } else {
            com.infinityfe.app.ui.input.ControllerFeedback.markBoundaryBump()
        }
    }

    BackHandler(enabled = activeTextEditId == null) {
        requestBackExit()
    }

    DisposableEffect(modalKey) {
        onSetActiveOverlayModal(modalKey)
        onDispose {
            onEndTextEdit(null)
            onSetActiveOverlayModal(null)
        }
    }

    val focusedItem = remember(gridItems, focusInTabBar, focusedGridIndex) {
        if (focusInTabBar) null else gridItems.getOrNull(focusedGridIndex)
    }

    LaunchedEffect(focusedItem, focusInTabBar, activeTab, title, subtitle, showAllApps) {
        if (focusInTabBar) {
            onFocusedItemChanged(
                activeTab.label,
                "Switch tabs with L1/R1 or D-pad Left/Right"
            )
        } else {
            when (val item = focusedItem) {
                is PickerGridItem.AutoRow -> onFocusedItemChanged(options.autoTitle, "Auto-Pick Best Player or App")
                is PickerGridItem.CompatibleCoreTile -> onFocusedItemChanged(item.coreOption.displayName, item.coreOption.coreFileName)
                is PickerGridItem.ShowAllAppsToggleRow -> onFocusedItemChanged(
                    "Show All Installed Apps",
                    if (showAllApps) "Showing all installed Android apps" else "Showing compatible game apps"
                )
                is PickerGridItem.FilteredAppTile -> onFocusedItemChanged(
                    item.appOption.app.label.ifBlank { item.appOption.app.packageName },
                    item.appOption.app.packageName
                )
                else -> onFocusedItemChanged(title, subtitle)
            }
        }
    }

    LaunchedEffect(focusInTabBar, focusedGridIndex, isControllerMode, gridItems.size, activeTab) {
        if (!isControllerMode) return@LaunchedEffect
        if (focusInTabBar || focusedGridIndex < 0) {
            gridState.animateScrollToItem(0)
        } else {
            gridState.smartCenterScrollToItem(focusedGridIndex)
        }
    }

    var handledNonce by remember { mutableIntStateOf(modalActionNonce) }
    LaunchedEffect(modalActionNonce) {
        if (modalActionNonce > handledNonce) {
            handledNonce = modalActionNonce
            when (modalLastAction) {
                ModalGamepadCommand.UP -> {
                    if (!focusInTabBar) {
                        val pos = locateFocusIn2D()
                        if (pos == null || pos.first == 0) {
                            focusInTabBar = true
                        } else {
                            val prevRow = selectableRows[pos.first - 1]
                            val targetCol = preferredColumn.coerceIn(0, prevRow.lastIndex)
                            focusedGridIndex = prevRow[targetCol]
                        }
                    }
                }
                ModalGamepadCommand.DOWN -> {
                    if (focusInTabBar) {
                        val firstRow = selectableRows.firstOrNull()
                        if (firstRow != null) {
                            focusInTabBar = false
                            val targetCol = preferredColumn.coerceIn(0, firstRow.lastIndex)
                            focusedGridIndex = firstRow[targetCol]
                        }
                    } else {
                        val pos = locateFocusIn2D()
                        if (pos != null && pos.first + 1 < selectableRows.size) {
                            val nextRow = selectableRows[pos.first + 1]
                            val targetCol = preferredColumn.coerceIn(0, nextRow.lastIndex)
                            focusedGridIndex = nextRow[targetCol]
                        }
                    }
                }
                ModalGamepadCommand.LEFT -> {
                    when {
                        focusInTabBar -> cycleTab(-1, keepTabBarFocus = true)
                        focusedItem is PickerGridItem.ShowAllAppsToggleRow -> showAllApps = !showAllApps
                        else -> {
                            val pos = locateFocusIn2D()
                            if (pos != null && pos.second > 0) {
                                val nextCol = pos.second - 1
                                preferredColumn = nextCol
                                focusedGridIndex = selectableRows[pos.first][nextCol]
                            }
                        }
                    }
                }
                ModalGamepadCommand.RIGHT -> {
                    when {
                        focusInTabBar -> cycleTab(1, keepTabBarFocus = true)
                        focusedItem is PickerGridItem.ShowAllAppsToggleRow -> showAllApps = !showAllApps
                        else -> {
                            val pos = locateFocusIn2D()
                            if (pos != null && pos.second + 1 < selectableRows[pos.first].size) {
                                val nextCol = pos.second + 1
                                preferredColumn = nextCol
                                focusedGridIndex = selectableRows[pos.first][nextCol]
                            }
                        }
                    }
                }
                ModalGamepadCommand.PREV_TAB -> cycleTab(-1, keepTabBarFocus = focusInTabBar)
                ModalGamepadCommand.NEXT_TAB -> cycleTab(1, keepTabBarFocus = focusInTabBar)
                ModalGamepadCommand.CONFIRM -> {
                    if (focusInTabBar) {
                        val firstRow = selectableRows.firstOrNull()
                        if (firstRow != null) {
                            focusInTabBar = false
                            focusedGridIndex = firstRow.first()
                            preferredColumn = 0
                        }
                    } else {
                        activateItem(focusedItem)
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

    val horizontalInset = UiTokens.SettingsListHorizontalPadding
    val isQueryActive = searchQuery.isNotBlank()

    // Dedicated full-screen route container matching the app's OLED ambient backdrop
    Box(
        modifier = modifier
            .fillMaxSize()
            .neonAmbientBackdrop(accent)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onTouchInput() }
            .testTag("emulator_picker_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Top Header Bar: Back button (B), console title, subtitle, Assigned pill,
            //    and Local-Library-style magnifying glass + [Y] search trigger & expandable search overlay
            Surface(
                color = InfinityColors.GlassSurfaceTop,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalInset, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val backShape = RoundedCornerShape(8.dp)
                        Surface(
                            shape = backShape,
                            color = InfinityColors.SurfaceElevated,
                            border = BorderStroke(
                                width = 1.dp,
                                brush = Brush.linearGradient(
                                    listOf(accent.copy(alpha = 0.48f), secondaryAccent.copy(alpha = 0.30f))
                                )
                            ),
                            modifier = Modifier
                                .heightIn(min = 30.dp)
                                .clip(backShape)
                                .testTag("emulator_picker_close")
                                .focusProperties { canFocus = false }
                                .semantics { role = Role.Button }
                                .clickable {
                                    onTouchInput()
                                    requestBackExit()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    tint = InfinityColors.TextPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Back",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = InfinityColors.TextPrimary,
                                    maxLines = 1
                                )
                                ButtonGlyphCap(
                                    key = glyphs.back,
                                    style = buttonGlyphStyle,
                                    accent = accent,
                                    highlighted = true,
                                    capSize = 16.dp,
                                    compact = true
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(0.dp)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.semantics { heading() }
                            )
                            val summaryLine = "$subtitle • ${compatibleCores.size} player${if (compatibleCores.size == 1) "" else "s"} • $capableAppsCount game app${if (capableAppsCount == 1) "" else "s"}"
                            Text(
                                text = summaryLine,
                                style = MaterialTheme.typography.labelSmall,
                                color = InfinityColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (biosReadiness != null &&
                            biosReadiness.state != com.infinityfe.app.emulator.BiosReadinessState.NOT_REQUIRED
                        ) {
                            val biosColor = if (biosReadiness.state == com.infinityfe.app.emulator.BiosReadinessState.READY) {
                                InfinityColors.Success
                            } else {
                                InfinityColors.Warning
                            }
                            InfinityPillBadge(
                                text = biosReadiness.state.badgeLabel,
                                accent = biosColor,
                                filled = false,
                                compact = true,
                                modifier = Modifier.testTag("emulator_picker_bios_pill")
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = accent.copy(alpha = 0.14f),
                            border = BorderStroke(
                                width = 1.dp,
                                brush = Brush.linearGradient(
                                    listOf(accent.copy(alpha = 0.65f), secondaryAccent.copy(alpha = 0.45f))
                                )
                            ),
                            modifier = Modifier
                                .widthIn(max = if (narrowLayout) 128.dp else 210.dp)
                                .testTag("emulator_picker_active_pill")
                        ) {
                            Text(
                                text = "Using: $currentAssignedSummary",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }

                        // Top-Right Local-Library-Style Search Trigger (Magnifying glass + Y button glyph)
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isSearchOpen || isQueryActive) {
                                accent.copy(alpha = 0.22f)
                            } else {
                                InfinityColors.ObsidianContainer.copy(alpha = 0.88f)
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                brush = if (isSearchOpen || isQueryActive) {
                                    Brush.linearGradient(listOf(accent, secondaryAccent))
                                } else {
                                    Brush.linearGradient(
                                        listOf(accent.copy(alpha = 0.48f), secondaryAccent.copy(alpha = 0.28f))
                                    )
                                }
                            ),
                            modifier = Modifier
                                .testTag("emulator_picker_search_trigger")
                                .clip(RoundedCornerShape(999.dp))
                                .focusProperties { canFocus = false }
                                .semantics { role = Role.Button }
                                .clickable {
                                    onTouchInput()
                                    if (isSearchOpen) closeSearchOverlay() else openSearchOverlay()
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Search",
                                    tint = if (isSearchOpen || isQueryActive) accent else InfinityColors.TextSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                ButtonGlyphCap(
                                    key = glyphs.search,
                                    style = buttonGlyphStyle,
                                    accent = accent,
                                    highlighted = isSearchOpen || isQueryActive,
                                    capSize = 16.dp,
                                    compact = true
                                )
                                if (isQueryActive && !isSearchOpen) {
                                    Text(
                                        text = searchQuery,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = 88.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Expandable Search Input Overlay toggled by pressing [Y] or tapping the search trigger
                    AnimatedVisibility(
                        visible = isSearchOpen,
                        enter = expandVertically(animationSpec = ConsoleMotion.IntSizeSpring) +
                            fadeIn(tween(160, easing = ConsoleMotion.GentleEase)),
                        exit = shrinkVertically(animationSpec = tween(160, easing = ConsoleMotion.EmphasizedEase)) +
                            fadeOut(tween(130, easing = ConsoleMotion.GentleEase))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = horizontalInset, end = horizontalInset, top = 2.dp, bottom = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ControllerSearchBar(
                                fieldId = searchFieldId,
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                placeholder = when (activeTab) {
                                    EmulatorPickerTab.CORE_SELECTOR -> "Search compatible RetroArch players..."
                                    EmulatorPickerTab.APP_PICKER -> if (showAllApps) {
                                        "Search all installed Android apps..."
                                    } else {
                                        "Search compatible game apps..."
                                    }
                                },
                                activeTextEditId = activeTextEditId,
                                onBeginEdit = onBeginTextEdit,
                                onEndEdit = { id ->
                                    onEndTextEdit(id)
                                    isSearchOpen = false
                                },
                                isFocused = isControllerMode,
                                buttonGlyphStyle = buttonGlyphStyle,
                                onTouchInput = onTouchInput,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("emulator_picker_search")
                            )
                            ConsoleOsActionButton(
                                label = if (searchQuery.isNotBlank()) "Clear" else "Close",
                                onClick = {
                                    onTouchInput()
                                    if (searchQuery.isNotBlank()) {
                                        searchQuery = ""
                                    }
                                    closeSearchOverlay()
                                },
                                accent = accent,
                                primary = false,
                                compact = true,
                                leadingIcon = Icons.Rounded.Close,
                                modifier = Modifier.testTag("emulator_picker_search_close")
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        accent.copy(alpha = 0.72f),
                                        secondaryAccent.copy(alpha = 0.42f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                }
            }

            // 2. Compact 2-Tab Bar (RetroArch Cores | Installed Apps) via L1/R1 or D-pad
            val tabBarFocused = isControllerMode && focusInTabBar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = horizontalInset, end = horizontalInset, top = 5.dp, bottom = 3.dp)
                    .testTag("emulator_picker_tab_bar"),
                horizontalArrangement = Arrangement.spacedBy(if (narrowLayout) 5.dp else 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PickerBumperHint(
                    label = glyphs.leftBumper,
                    buttonGlyphStyle = buttonGlyphStyle,
                    accent = accent,
                    highlighted = tabBarFocused
                )

                EmulatorPickerTab.entries.forEach { tab ->
                    val isSelectedTab = tab == activeTab
                    val isFocusedTab = tabBarFocused && isSelectedTab
                    val shape = RoundedCornerShape(8.dp)
                    val tabIcon = when (tab) {
                        EmulatorPickerTab.CORE_SELECTOR -> Icons.Rounded.Memory
                        EmulatorPickerTab.APP_PICKER -> Icons.Rounded.Apps
                    }
                    val tabCount = when (tab) {
                        EmulatorPickerTab.CORE_SELECTOR -> compatibleCores.size
                        EmulatorPickerTab.APP_PICKER -> filteredApps.size
                    }
                    val tabBg by animateColorAsState(
                        targetValue = when {
                            isFocusedTab -> accent.copy(alpha = 0.28f)
                            isSelectedTab -> accent.copy(alpha = 0.18f)
                            else -> InfinityColors.SurfaceElevated
                        },
                        animationSpec = ConsoleMotion.MicroColorSpec,
                        label = "pickerTabBg"
                    )
                    val tabBorderColor by animateColorAsState(
                        targetValue = when {
                            isFocusedTab -> accent
                            isSelectedTab -> accent.copy(alpha = 0.72f)
                            else -> InfinityColors.BorderSubtle
                        },
                        animationSpec = ConsoleMotion.MicroColorSpec,
                        label = "pickerTabBorder"
                    )
                    val tabBorderBrush = if (isFocusedTab || isSelectedTab) {
                        Brush.linearGradient(
                            listOf(
                                tabBorderColor,
                                secondaryAccent.copy(alpha = if (isFocusedTab) 0.90f else 0.56f)
                            )
                        )
                    } else {
                        Brush.linearGradient(listOf(tabBorderColor, tabBorderColor))
                    }
                    Surface(
                        shape = shape,
                        color = tabBg,
                        border = BorderStroke(
                            width = if (isFocusedTab) 2.dp else if (isSelectedTab) 1.5.dp else 1.dp,
                            brush = tabBorderBrush
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 30.dp)
                            .clip(shape)
                            .testTag("emulator_picker_tab_${tab.tagSuffix}")
                            .focusProperties { canFocus = false }
                            .semantics {
                                role = Role.Tab
                                selected = isSelectedTab
                            }
                            .clickable {
                                onTouchInput()
                                switchTab(tab, keepTabBarFocus = false)
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = if (narrowLayout) 6.dp else 10.dp,
                                    vertical = 4.dp
                                ),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = tabIcon,
                                contentDescription = null,
                                tint = if (isSelectedTab) accent else InfinityColors.TextSecondary,
                                modifier = Modifier
                                    .padding(end = 5.dp)
                                    .size(14.dp)
                            )
                            Text(
                                text = "${tab.label} ($tabCount)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelectedTab) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelectedTab) accent else InfinityColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                PickerBumperHint(
                    label = glyphs.rightBumper,
                    buttonGlyphStyle = buttonGlyphStyle,
                    accent = accent,
                    highlighted = tabBarFocused
                )
            }

            // 3. Compact 2-Column Grid for RetroArch Cores & Installed Apps
            ConsoleScrollIndicatorsBox(
                gridState = gridState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(GRID_COLUMNS),
                    state = gridState,
                    contentPadding = PaddingValues(
                        horizontal = horizontalInset + UiTokens.GameListFocusInset,
                        vertical = 4.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("emulator_picker_list")
                ) {
                    itemsIndexed(
                        items = gridItems,
                        key = { _, item -> item.key },
                        contentType = { _, item -> item.javaClass.simpleName },
                        span = { _, item ->
                            if (item.fullSpan) GridItemSpan(GRID_COLUMNS) else GridItemSpan(1)
                        }
                    ) { itemIdx, item ->
                        val isFocused = isControllerMode && !focusInTabBar && focusedGridIndex == itemIdx
                        when (item) {
                            is PickerGridItem.SectionHeader -> {
                                CompactPickerSectionHeader(
                                    title = item.title,
                                    subtitle = item.subtitle,
                                    accent = accent
                                )
                            }

                            is PickerGridItem.AutoRow -> {
                                val isSelected = selectedEmulatorId == null
                                val resolved = options.resolvedAutoItem
                                val resolvedSubtitle = when {
                                    resolved != null && resolved.isCoreDetectedOnDisk ->
                                        "Auto Player: ${resolved.profile.name} ✓"
                                    resolved != null && resolved.isInstalled ->
                                        "Auto App: ${resolved.profile.name} ✓"
                                    else -> "None (No game players installed)"
                                }
                                val primaryBadge = when {
                                    isSelected -> "ACTIVE" to accent
                                    resolved?.detectionSource == DetectionSource.RETROARCH_CORE ->
                                        "READY" to InfinityColors.Success
                                    resolved?.detectionSource == DetectionSource.STANDALONE_APP ->
                                        "STANDALONE" to accent
                                    resolved?.isInstalled == true -> "READY" to InfinityColors.Success
                                    else -> null
                                }
                                CompactFullSpanAutoCard(
                                    title = options.autoTitle,
                                    subtitle = resolvedSubtitle,
                                    subtitleColor = if (resolved?.isInstalled == true) {
                                        InfinityColors.Success
                                    } else {
                                        InfinityColors.TextSecondary
                                    },
                                    isSelected = isSelected,
                                    isFocused = isFocused,
                                    leadingIcon = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.AutoAwesome,
                                    badge = primaryBadge,
                                    accent = accent,
                                    confirmGlyph = glyphs.confirm,
                                    onClick = {
                                        onTouchInput()
                                        activateItem(item)
                                    },
                                    modifier = Modifier.testTag("emulator_picker_auto_row")
                                )
                            }

                            is PickerGridItem.ShowAllAppsToggleRow -> {
                                CompactShowAllAppsToggle(
                                    checked = showAllApps,
                                    subtitle = if (showAllApps) {
                                        "Showing all ${filteredApps.size} installed Android apps"
                                    } else {
                                        "Showing $capableAppsCount compatible game app${if (capableAppsCount == 1) "" else "s"}"
                                    },
                                    isFocused = isFocused,
                                    accent = accent,
                                    confirmGlyph = glyphs.confirm,
                                    onCheckedChange = { checked ->
                                        onTouchInput()
                                        showAllApps = checked
                                    },
                                    modifier = Modifier.testTag("emulator_picker_show_all_apps_toggle")
                                )
                            }

                            is PickerGridItem.InfoBanner -> {
                                InfinityCard(
                                    accent = accent,
                                    cornerRadius = 11.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = item.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InfinityColors.TextSecondary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    )
                                }
                            }

                            is PickerGridItem.CompatibleCoreTile -> {
                                val coreOpt = item.coreOption
                                val isSelected = (selectedEmulatorId != null && selectedEmulatorId == coreOpt.id) ||
                                    (activeSelectedCoreBase != null && activeSelectedCoreBase.equals(coreOpt.coreBaseName, ignoreCase = true))
                                val statusBadge: Pair<String, Color> = when {
                                    isSelected -> "ACTIVE" to accent
                                    coreOpt.isDetectedOnDisk -> "READY" to InfinityColors.Success
                                    scanResult.hasRetroArchInstalled -> "PLAYER" to accent
                                    else -> "NEED RA" to InfinityColors.TextMuted
                                }
                                EmulatorPickerGridCard(
                                    title = coreOpt.displayName,
                                    subtitle = coreOpt.coreFileName.ifBlank { coreOpt.coreBaseName },
                                    subtitleColor = if (coreOpt.isDetectedOnDisk) InfinityColors.TextSecondary else InfinityColors.TextMuted,
                                    isSelected = isSelected,
                                    isFocused = isFocused,
                                    leadingIcon = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.Memory,
                                    statusBadge = statusBadge,
                                    accent = accent,
                                    confirmGlyph = glyphs.confirm,
                                    buttonGlyphStyle = buttonGlyphStyle,
                                    onClick = {
                                        onTouchInput()
                                        activateItem(item)
                                    },
                                    modifier = Modifier.testTag("emulator_picker_core_${coreOpt.coreBaseName}")
                                )
                            }

                            is PickerGridItem.FilteredAppTile -> {
                                val appOpt = item.appOption
                                val app = appOpt.app
                                val isSelected = activeSelectedItem != null &&
                                    !activeSelectedItem.isRetroArch &&
                                    (activeSelectedItem.matchedPackage?.equals(app.packageName, ignoreCase = true) == true ||
                                        app.packageName in activeSelectedItem.profile.allCandidatePackages())
                                val statusBadge: Pair<String, Color> = when {
                                    isSelected -> "ACTIVE" to accent
                                    appOpt.isCapableForPlatform -> "FIT" to accent
                                    else -> "APP" to InfinityColors.TextSecondary
                                }
                                EmulatorPickerGridCard(
                                    title = app.label.ifBlank { app.packageName },
                                    subtitle = app.packageName,
                                    subtitleColor = InfinityColors.TextMuted,
                                    isSelected = isSelected,
                                    isFocused = isFocused,
                                    leadingIcon = when {
                                        isSelected -> Icons.Rounded.CheckCircle
                                        appOpt.isCapableForPlatform -> Icons.Rounded.SportsEsports
                                        else -> Icons.Rounded.Apps
                                    },
                                    statusBadge = statusBadge,
                                    accent = accent,
                                    confirmGlyph = glyphs.confirm,
                                    buttonGlyphStyle = buttonGlyphStyle,
                                    onClick = {
                                        onTouchInput()
                                        activateItem(item)
                                    },
                                    modifier = Modifier.testTag("emulator_picker_android_app_${app.packageName}")
                                )
                            }
                        }
                    }
                }
            }

            // 4. Pinned Bottom Controller Glyph Bar
            ButtonPromptBar(
                prompts = buildList {
                    add(ButtonPrompt(glyphs.bumpers, "Tab"))
                    add(ButtonPrompt(glyphs.search, if (isSearchOpen) "Hide Search" else "Search"))
                    add(ButtonPrompt(glyphs.favorite, "Auto"))
                    add(
                        ButtonPrompt(
                            glyphs.back,
                            when {
                                isSearchOpen -> "Done"
                                searchQuery.isNotEmpty() -> "Clear"
                                confirmExitToSettings -> "Back"
                                else -> "Back"
                            }
                        )
                    )
                    add(
                        ButtonPrompt(
                            glyphs.confirm,
                            when {
                                focusInTabBar -> "Enter Grid"
                                focusedItem is PickerGridItem.ShowAllAppsToggleRow -> "Toggle"
                                else -> "Select"
                            },
                            highlighted = true
                        )
                    )
                }
            )
        }
    }
}

@Composable
private fun CompactPickerSectionHeader(
    title: String,
    subtitle: String?,
    accent: Color
) {
    InfinitySectionHeader(
        title = title,
        accent = accent,
        subtitle = subtitle,
        modifier = Modifier.padding(top = 1.dp, bottom = 1.dp)
    )
}

@Composable
private fun CompactShowAllAppsToggle(
    checked: Boolean,
    subtitle: String,
    isFocused: Boolean,
    accent: Color,
    confirmGlyph: String,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    ConsoleFocusRowShell(
        isFocused = isFocused,
        accent = accent,
        bringIntoViewOnFocus = false,
        onClick = { onCheckedChange(!checked) },
        modifier = modifier.semantics {
            role = Role.Switch
            selected = isFocused
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 36.dp)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Show All Installed Apps",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isFocused) FontWeight.Bold else FontWeight.SemiBold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "• $subtitle",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isFocused) InfinityColors.TextPrimary.copy(alpha = 0.82f) else InfinityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
            if (isFocused) {
                ConsoleActionBadge(
                    text = "$confirmGlyph ${if (checked) "Off" else "On"}",
                    accent = accent,
                    solid = true
                )
            }
            AnimatedNeonToggle(
                checked = checked,
                enabled = true,
                accent = accent,
                onCheckedChange = onCheckedChange
            )
        }
    }
}

@Composable
private fun CompactFullSpanAutoCard(
    title: String,
    subtitle: String,
    subtitleColor: Color,
    isSelected: Boolean,
    isFocused: Boolean,
    leadingIcon: ImageVector,
    badge: Pair<String, Color>?,
    accent: Color,
    confirmGlyph: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scaleState = animateFloatAsState(
        targetValue = if (isFocused) UiTokens.GameListFocusedScale else 1f,
        animationSpec = ConsoleMotion.FocusSpring,
        label = "pickerAutoScale"
    )

    InfinityCard(
        isFocused = isFocused,
        isSelected = isSelected,
        accent = accent,
        cornerRadius = 11.dp,
        modifier = modifier
            .fillMaxWidth()
            .zIndex(if (isFocused) 1f else 0f)
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
            .heightIn(min = 38.dp)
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
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            InfinityIconBadge(
                icon = leadingIcon,
                accent = accent,
                isFocused = isFocused || isSelected,
                size = 24.dp,
                iconSize = 14.dp,
                cornerRadius = 7.dp
            )
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isFocused || isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "• $subtitle",
                    style = MaterialTheme.typography.labelSmall,
                    color = subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
            if (badge != null) {
                PickerCompactBadge(label = badge.first, badgeColor = badge.second)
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

@Composable
private fun EmulatorPickerGridCard(
    title: String,
    subtitle: String,
    subtitleColor: Color,
    isSelected: Boolean,
    isFocused: Boolean,
    leadingIcon: ImageVector,
    statusBadge: Pair<String, Color>,
    accent: Color,
    confirmGlyph: String,
    buttonGlyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.XBOX,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scaleState = animateFloatAsState(
        targetValue = if (isFocused) UiTokens.GameListFocusedScale else 1f,
        animationSpec = ConsoleMotion.FocusSpring,
        label = "pickerGridCardScale"
    )

    InfinityCard(
        isFocused = isFocused,
        isSelected = isSelected,
        accent = accent,
        cornerRadius = 11.dp,
        modifier = modifier
            .fillMaxWidth()
            .zIndex(if (isFocused) 1f else 0f)
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
            .heightIn(min = 46.dp)
            .focusProperties { canFocus = false }
            .semantics {
                role = Role.Button
                selected = isSelected || isFocused
            }
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 9.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                InfinityIconBadge(
                    icon = leadingIcon,
                    accent = accent,
                    isFocused = isFocused || isSelected,
                    size = 22.dp,
                    iconSize = 13.dp,
                    cornerRadius = 6.dp
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isFocused || isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                PickerCompactBadge(label = statusBadge.first, badgeColor = statusBadge.second)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isFocused) {
                    ButtonGlyphCap(
                        key = confirmGlyph,
                        style = buttonGlyphStyle,
                        accent = accent,
                        highlighted = true,
                        capSize = 16.dp,
                        compact = true
                    )
                }
            }
        }
    }
}

@Composable
private fun PickerBumperHint(
    label: String,
    buttonGlyphStyle: ButtonGlyphStyle,
    accent: Color,
    highlighted: Boolean
) {
    ButtonGlyphCap(
        key = label,
        style = buttonGlyphStyle,
        accent = accent,
        highlighted = highlighted,
        compact = true
    )
}

@Composable
private fun PickerCompactBadge(
    label: String,
    badgeColor: Color
) {
    InfinityPillBadge(
        text = label,
        accent = badgeColor,
        filled = true,
        compact = true
    )
}
