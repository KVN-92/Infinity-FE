package com.infinityfe.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.db.PlatformWithCount
import com.infinityfe.app.display.ConsoleCategory
import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.emulator.BiosReadinessChecker
import com.infinityfe.app.emulator.BiosReadinessState
import com.infinityfe.app.emulator.DetectionSource
import com.infinityfe.app.emulator.buildGroupedEmulatorOptions
import com.infinityfe.app.emulator.formatReadableStoragePath
import com.infinityfe.app.ui.components.AnimatedNeonToggle
import com.infinityfe.app.ui.components.ConsoleActionBadge
import com.infinityfe.app.ui.components.ConsoleFocusRowShell
import com.infinityfe.app.ui.components.ConsoleOptionItem
import com.infinityfe.app.ui.components.ConsoleScrollIndicatorsBox
import com.infinityfe.app.ui.components.ControllerSearchBar
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.InfinityIconBadge
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.components.highContrastOnAccent
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.theme.neonAmbientBackdrop
import com.infinityfe.app.ui.theme.smartCenterScrollToItem
import com.infinityfe.app.ui.viewmodel.InfinityUiState

private enum class ManageEmulatorQuickFilter(val label: String) {
    ALL("All"),
    READY("Configured"),
    NEEDS_SETUP("No Emulator"),
    MANUAL("Manual Player"),
    CUSTOM_FOLDER("Custom Folder"),
    HANDHELD("Handheld"),
    HOME("Home"),
    ARCADE("Arcade"),
    COMPUTERS("Computers & Hybrid")
}

private data class ManageConsoleEmulatorModel(
    val pwc: PlatformWithCount,
    val assignedLabel: String,
    val badgeText: String,
    val subtitleText: String,
    val isInstalled: Boolean,
    val usesCore: Boolean,
    val hasExplicitOverride: Boolean,
    val hasCustomFolder: Boolean,
    val customFolderDisplay: String?,
    val category: ConsoleCategory,
    val biosState: BiosReadinessState = BiosReadinessState.NOT_REQUIRED
)

@Composable
internal fun ManageAllEmulatorsSubpage(
    uiState: InfinityUiState,
    actions: SettingsActions,
    isActivePane: Boolean,
    modalOverlayActive: Boolean,
    modifier: Modifier = Modifier,
    onShowRowOptions: (RowOptionsState) -> Unit = {},
    onRequestConfirm: (SettingsConfirmRequest) -> Unit = {}
) {
    val accent = LocalAccentColor.current
    val coord = uiState.coordinator
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER
    val glyphs = buttonGlyphsFor(uiState.settings.resolvedGlyphGeneration)
    val scan = uiState.emulatorScanResult
    val quickFilters = ManageEmulatorQuickFilter.entries

    var ownedGamesOnly by rememberSaveable { mutableStateOf(true) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var quickFilter by rememberSaveable { mutableStateOf(ManageEmulatorQuickFilter.ALL) }

    var handledJumpNonce by remember { mutableIntStateOf(coord.settingsJumpNonce) }
    LaunchedEffect(coord.settingsJumpNonce) {
        if (coord.settingsJumpNonce > handledJumpNonce) {
            handledJumpNonce = coord.settingsJumpNonce
            val curIdx = quickFilters.indexOf(quickFilter).coerceAtLeast(0)
            quickFilter = quickFilters[(curIdx + coord.settingsJumpDelta).mod(quickFilters.size)]
        }
    }

    val trackedBiosSpecs = BiosReadinessChecker.PLATFORM_BIOS_SPECS
    val readyBiosCount = remember(uiState.biosReadinessByPlatform) {
        trackedBiosSpecs.keys.count { uiState.biosReadinessByPlatform[it]?.state == BiosReadinessState.READY }
    }
    val missingBiosCount = remember(uiState.biosReadinessByPlatform) {
        trackedBiosSpecs.keys.count { uiState.biosReadinessByPlatform[it]?.state == BiosReadinessState.MISSING }
    }
    val manualOverrideCount = remember(uiState.platforms) {
        uiState.platforms.count { it.platform.defaultEmulatorId != null }
    }

    val allBaseModels = remember(
        uiState.platforms,
        uiState.customEmulators,
        uiState.installedPackages,
        scan,
        uiState.biosReadinessByPlatform
    ) {
        uiState.platforms
            .sortedBy { it.platform.displayName.lowercase() }
            .map { pwc ->
                val p = pwc.platform
                val options = buildGroupedEmulatorOptions(
                    platformId = p.id,
                    customEmulators = uiState.customEmulators,
                    installedPackages = uiState.installedPackages,
                    platformDefaultId = null,
                    autoTitle = "Automatic (Built-In → App)",
                    scanResult = scan
                )
                val overrideItem = options.findItem(p.defaultEmulatorId)
                val resolvedAuto = options.resolvedAutoItem
                val overrideReady = overrideItem != null && (
                    overrideItem.isInstalled ||
                        (overrideItem.isRetroArch && (overrideItem.matchedPackage != null || scan.hasRetroArchInstalled))
                    )
                val hasExplicitOverride = overrideItem != null
                val activeItem = if (hasExplicitOverride) overrideItem else resolvedAuto
                val usesCore = activeItem?.isRetroArch == true
                val isInstalled = activeItem != null && (overrideReady || (!hasExplicitOverride && activeItem.isInstalled))
                val cleanCoreOrAppName = activeItem?.profile?.name
                    ?.removePrefix("RetroArch (")
                    ?.removeSuffix(")")
                    ?.trim()
                val assignedLabel = when {
                    hasExplicitOverride && cleanCoreOrAppName != null ->
                        if (usesCore) "Built-In: $cleanCoreOrAppName" else cleanCoreOrAppName
                    resolvedAuto != null && resolvedAuto.isCoreDetectedOnDisk && cleanCoreOrAppName != null ->
                        "Auto • $cleanCoreOrAppName"
                    resolvedAuto != null && resolvedAuto.isInstalled && cleanCoreOrAppName != null ->
                        "Auto • $cleanCoreOrAppName"
                    else -> "None"
                }
                val badgeText = when {
                    hasExplicitOverride && cleanCoreOrAppName != null -> cleanCoreOrAppName
                    isInstalled && cleanCoreOrAppName != null -> cleanCoreOrAppName
                    else -> "None"
                }
                val modeTag = when {
                    hasExplicitOverride && usesCore -> if (overrideReady) "Custom Core" else "Core (Install RA)"
                    hasExplicitOverride -> if (overrideReady) "Custom App" else "App Missing"
                    resolvedAuto?.detectionSource == DetectionSource.RETROARCH_CORE -> "Auto Core"
                    resolvedAuto?.detectionSource == DetectionSource.STANDALONE_APP -> "Auto App"
                    resolvedAuto?.isInstalled == true -> "Ready"
                    else -> "No Player"
                }
                val hasCustomFolder = p.customFolderPath != null || p.customTreeUri != null
                val customFolderDisplay = if (hasCustomFolder) {
                    formatReadableStoragePath(p.customFolderPath, p.customTreeUri, "Custom Folder")
                } else {
                    null
                }
                val biosState = uiState.biosReadinessByPlatform[p.id]?.state ?: BiosReadinessState.NOT_REQUIRED
                val biosSuffix = if (biosState != BiosReadinessState.NOT_REQUIRED) " • ${biosState.badgeLabel}" else ""
                val folderSuffix = if (hasCustomFolder) " • Custom Folder" else ""
                val gameWord = if (pwc.gameCount == 1) "game" else "games"
                val subtitleText = "${pwc.gameCount} $gameWord • $modeTag$biosSuffix$folderSuffix"
                ManageConsoleEmulatorModel(
                    pwc = pwc,
                    assignedLabel = assignedLabel,
                    badgeText = badgeText,
                    subtitleText = subtitleText,
                    isInstalled = isInstalled,
                    usesCore = usesCore,
                    hasExplicitOverride = hasExplicitOverride,
                    hasCustomFolder = hasCustomFolder,
                    customFolderDisplay = customFolderDisplay,
                    category = ConsoleCategory.categoryForPlatform(p.id),
                    biosState = biosState
                )
            }
    }

    val ownedCount = remember(allBaseModels) { allBaseModels.count { it.pwc.gameCount > 0 } }

    val baseAfterOwnedAndSearch = remember(allBaseModels, ownedGamesOnly, searchQuery) {
        val q = searchQuery.trim()
        allBaseModels.filter { model ->
            val matchesOwned = !ownedGamesOnly || model.pwc.gameCount > 0 || model.hasCustomFolder
            val matchesSearch = q.isEmpty() ||
                model.pwc.platform.displayName.contains(q, ignoreCase = true) ||
                model.pwc.platform.id.contains(q, ignoreCase = true) ||
                model.pwc.platform.folderNamesCsv.contains(q, ignoreCase = true) ||
                model.assignedLabel.contains(q, ignoreCase = true) ||
                model.badgeText.contains(q, ignoreCase = true) ||
                (model.customFolderDisplay?.contains(q, ignoreCase = true) == true)
            matchesOwned && matchesSearch
        }
    }

    fun matchesQuickFilter(model: ManageConsoleEmulatorModel, filter: ManageEmulatorQuickFilter): Boolean {
        return when (filter) {
            ManageEmulatorQuickFilter.ALL -> true
            ManageEmulatorQuickFilter.READY -> model.isInstalled
            ManageEmulatorQuickFilter.NEEDS_SETUP -> !model.isInstalled
            ManageEmulatorQuickFilter.MANUAL -> model.hasExplicitOverride
            ManageEmulatorQuickFilter.CUSTOM_FOLDER -> model.hasCustomFolder
            ManageEmulatorQuickFilter.HANDHELD -> model.category == ConsoleCategory.HANDHELD
            ManageEmulatorQuickFilter.HOME -> model.category == ConsoleCategory.HOME_CONSOLE
            ManageEmulatorQuickFilter.ARCADE -> model.category == ConsoleCategory.ARCADE
            ManageEmulatorQuickFilter.COMPUTERS ->
                model.category == ConsoleCategory.COMPUTERS_PORTS || model.category == ConsoleCategory.HYBRID
        }
    }

    val quickFilterCounts = remember(baseAfterOwnedAndSearch) {
        quickFilters.associateWith { f ->
            baseAfterOwnedAndSearch.count { matchesQuickFilter(it, f) }
        }
    }

    val rowModels = remember(baseAfterOwnedAndSearch, quickFilter) {
        baseAfterOwnedAndSearch
            .filter { matchesQuickFilter(it, quickFilter) }
            .distinctBy { it.pwc.platform.id }
    }

    fun openConsoleSetupSheet(row: ManageConsoleEmulatorModel) {
        val p = row.pwc.platform
        val opts = buildList {
            add(
                ConsoleOptionItem(
                    id = "pick_emulator",
                    label = "Choose Default Game Player",
                    subtitle = "Current: ${row.assignedLabel}"
                )
            )
            add(
                ConsoleOptionItem(
                    id = "pick_folder",
                    label = "Pick Custom ROM Folder",
                    subtitle = row.customFolderDisplay ?: "Standard subfolder: ${p.primaryEsdeFolder()}"
                )
            )
            if (row.hasExplicitOverride) {
                add(
                    ConsoleOptionItem(
                        id = "reset_emulator",
                        label = "Reset Game Player to Auto",
                        subtitle = "Return ${p.displayName} to automatic matching"
                    )
                )
            }
            if (row.hasCustomFolder) {
                add(
                    ConsoleOptionItem(
                        id = "reset_folder",
                        label = "Reset Folder to Standard",
                        subtitle = "Use standard ${p.primaryEsdeFolder()} folder inside your ROM root"
                    )
                )
            }
        }
        onShowRowOptions(
            RowOptionsState(
                title = p.displayName,
                subtitle = row.subtitleText,
                options = opts,
                onSelect = { chosen ->
                    when (chosen.id) {
                        "pick_emulator" -> actions.onOpenPlatformEmulatorPicker(p.id)
                        "pick_folder" -> actions.onPickPlatformFolder(p.id)
                        "reset_emulator" -> actions.onSetPlatformDefaultEmulator(p.id, null)
                        "reset_folder" -> actions.onClearPlatformFolder(p.id)
                    }
                }
            )
        )
    }

    val confirmResetAllManual = {
        onRequestConfirm(
            SettingsConfirmRequest(
                title = "Reset Manual Player Picks",
                message = "Clear all $manualOverrideCount manual console player choices and return to automatic player matching?",
                confirmLabel = "Reset Picks",
                isDestructive = true,
                onConfirm = actions.onResetAllPlatformEmulatorOverrides
            )
        )
    }

    // Focus layout:
    // Row 0: [0] Auto-Pick Game Players | [1] Ask Before Switching Running Games
    // Row 1: [2] Recheck BIOS Readiness | [3] Owned Games Only
    // Row 2: [4] Search Consoles & Players | (optional [5] Reset Manual Picks when manualOverrideCount > 0)
    // Row 3: Quick Filter pills
    // Row 4+: 2-Column Per-Console Setup Grid
    val searchFieldId = "settings_manage_emulators_search"
    val hasResetManualSlot = manualOverrideCount > 0
    val quickFilterStartIdx = if (hasResetManualSlot) 6 else 5
    val consolesStartIdx = quickFilterStartIdx + quickFilters.size
    val totalFocusCount = consolesStartIdx + rowModels.size
    val effectiveModalActive = modalOverlayActive || coord.emulatorPickerTarget != null
    val safeFocusIdx = coord.focusedSettingsItemIndex.coerceIn(0, (totalFocusCount - 1).coerceAtLeast(0))

    LaunchedEffect(isActivePane, totalFocusCount) {
        if (isActivePane) {
            actions.onSetSettingsDetailItemCount(totalFocusCount)
        }
    }

    val currentMeta = remember(
        isActivePane,
        coord.settingsDetailFocused,
        safeFocusIdx,
        rowModels,
        glyphs,
        effectiveModalActive,
        ownedGamesOnly,
        searchQuery,
        quickFilter,
        ownedCount,
        uiState.platforms.size,
        uiState.settings.confirmGameSwitch,
        readyBiosCount,
        missingBiosCount,
        manualOverrideCount,
        hasResetManualSlot
    ) {
        if (!isActivePane || !coord.settingsDetailFocused || effectiveModalActive) {
            null
        } else when {
            safeFocusIdx == 0 -> FocusedSettingsItemMeta(
                key = "emu_auto_detect",
                title = "Auto-Pick Game Players",
                description = "Scans installed RetroArch cores and standalone emulator apps and assigns clean defaults automatically.",
                currentValue = "${scan.detectedCoreCount} cores • ${scan.detectedStandaloneCount} apps",
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Auto-Pick"
            )
            safeFocusIdx == 1 -> FocusedSettingsItemMeta(
                key = "emu_confirm_game_switch",
                title = "Ask Before Switching Running Games",
                description = "Confirms before launching another game while one is paused in the background.",
                currentValue = if (uiState.settings.confirmGameSwitch) "On" else "Off",
                kind = SettingsControlKind.TOGGLE,
                confirmLabel = "Toggle",
                secondaryLabel = if (!uiState.settings.confirmGameSwitch) "Reset" else null
            )
            safeFocusIdx == 2 -> FocusedSettingsItemMeta(
                key = "emu_recheck_bios",
                title = "BIOS & Firmware Readiness",
                description = "Checks RetroArch system, standalone emulator folders, and your ROM/BIOS directories for required firmware.",
                currentValue = "$readyBiosCount/${trackedBiosSpecs.size} Ready • $missingBiosCount Missing",
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Recheck"
            )
            safeFocusIdx == 3 -> FocusedSettingsItemMeta(
                key = "manage_emulators_toggle_all",
                title = "Owned Games Only",
                description = "Switch between consoles with games found ($ownedCount) or all ${uiState.platforms.size} supported consoles.",
                currentValue = if (ownedGamesOnly) "Owned ($ownedCount)" else "All (${uiState.platforms.size})",
                kind = SettingsControlKind.TOGGLE,
                confirmLabel = "Toggle",
                secondaryLabel = if (!ownedGamesOnly) "Reset" else null
            )
            safeFocusIdx == 4 -> FocusedSettingsItemMeta(
                key = "manage_emulators_search",
                title = "Search Consoles, Players & Folders",
                description = "Filter consoles by system name, assigned player, or folder path.",
                currentValue = searchQuery.ifBlank { "All" },
                kind = SettingsControlKind.TEXT_FIELD,
                confirmLabel = "Keyboard",
                secondaryLabel = if (searchQuery.isNotBlank()) "Clear" else null,
                fieldId = searchFieldId
            )
            hasResetManualSlot && safeFocusIdx == 5 -> FocusedSettingsItemMeta(
                key = "emu_reset_overrides",
                title = "Reset Manual Player Picks",
                description = "Clears all $manualOverrideCount manual player overrides so Infinity matches players automatically.",
                currentValue = "$manualOverrideCount custom",
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Reset"
            )
            safeFocusIdx in quickFilterStartIdx until consolesStartIdx -> {
                val filter = quickFilters[safeFocusIdx - quickFilterStartIdx]
                FocusedSettingsItemMeta(
                    key = "manage_emulators_filter_${filter.name.lowercase()}",
                    title = "Filter: ${filter.label}",
                    description = "Press ${glyphs.confirm} to apply ${filter.label}, or step filters with L1/R1.",
                    currentValue = "${quickFilterCounts[filter] ?: 0} consoles",
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = if (filter == quickFilter) "Active" else "Apply"
                )
            }
            else -> {
                rowModels.getOrNull(safeFocusIdx - consolesStartIdx)?.let { row ->
                    FocusedSettingsItemMeta(
                        key = "emu_console_${row.pwc.platform.id}",
                        title = row.pwc.platform.displayName,
                        description = "Press ${glyphs.confirm} to pick the default game player, or press ${glyphs.favorite} for Custom ROM Folder & Reset options.",
                        currentValue = row.assignedLabel,
                        kind = SettingsControlKind.ACTION,
                        confirmLabel = "Player",
                        secondaryLabel = "Folder / Options"
                    )
                }
            }
        }
    }

    LaunchedEffect(isActivePane, currentMeta) {
        if (isActivePane) {
            actions.onUpdateFocusedSettingsMeta(currentMeta)
        }
    }

    val groupedConsoles = remember(rowModels) {
        rowModels.groupBy { row ->
            val ch = row.pwc.platform.displayName.trim().firstOrNull()?.uppercaseChar() ?: '#'
            if (ch in 'A'..'Z') ch else '#'
        }.toSortedMap(compareBy { if (it == '#') '{' else it })
    }

    val gridItems = remember(groupedConsoles) {
        buildList<ManageEmulatorGridItem> {
            groupedConsoles.forEach { (letter, rowsForLetter) ->
                add(ManageEmulatorGridItem.Header(letter, rowsForLetter.size))
                rowsForLetter.forEach { row ->
                    add(ManageEmulatorGridItem.Console(row))
                }
            }
        }
    }

    val gridPositions = remember(groupedConsoles, rowModels, quickFilters, hasResetManualSlot) {
        val modelIndexMap = rowModels.mapIndexed { idx, row -> row.pwc.platform.id to idx }.toMap()
        val positions = mutableMapOf<Int, Pair<Int, Int>>()
        positions[0] = Pair(0, 0)
        positions[1] = Pair(0, 1)
        positions[2] = Pair(1, 0)
        positions[3] = Pair(1, 1)
        positions[4] = Pair(2, 0)
        if (hasResetManualSlot) {
            positions[5] = Pair(2, 1)
        }
        quickFilters.forEachIndexed { i, _ ->
            positions[quickFilterStartIdx + i] = Pair(3, i)
        }
        var currentRow = 3
        groupedConsoles.forEach { (_, rowsForLetter) ->
            currentRow++
            rowsForLetter.forEachIndexed { i, row ->
                val col = i % 2
                val rowWithinGroup = i / 2
                val absRow = currentRow + rowWithinGroup
                val modelIdx = modelIndexMap[row.pwc.platform.id]
                if (modelIdx != null) {
                    positions[consolesStartIdx + modelIdx] = Pair(absRow, col)
                }
            }
            val rowsUsed = (rowsForLetter.size + 1) / 2
            currentRow += rowsUsed
        }
        positions
    }

    DisposableEffect(isActivePane, gridPositions) {
        if (isActivePane) {
            actions.onUpdateSettingsGridPositions(gridPositions)
        }
        onDispose {
            actions.onUpdateSettingsGridPositions(null)
        }
    }

    val gridState = rememberLazyGridState()
    val quickFilterListState = rememberLazyListState()

    LaunchedEffect(
        isActivePane,
        coord.settingsDetailFocused,
        safeFocusIdx,
        gridItems.size,
        effectiveModalActive
    ) {
        if (!isActivePane || !coord.settingsDetailFocused || effectiveModalActive) return@LaunchedEffect
        when {
            safeFocusIdx < quickFilterStartIdx -> {
                if (gridItems.isNotEmpty()) {
                    gridState.animateScrollToItem(0)
                }
            }
            safeFocusIdx in quickFilterStartIdx until consolesStartIdx -> {
                quickFilterListState.smartCenterScrollToItem(safeFocusIdx - quickFilterStartIdx)
            }
            rowModels.isNotEmpty() -> {
                val focusedRow = rowModels.getOrNull(safeFocusIdx - consolesStartIdx)
                val targetGridIdx = gridItems.indexOfFirst { it is ManageEmulatorGridItem.Console && it.row == focusedRow }
                if (targetGridIdx >= 0) {
                    gridState.smartCenterScrollToItem(targetGridIdx)
                }
            }
        }
    }

    val currentIsActive by rememberUpdatedState(isActivePane)
    val currentEffectiveModal by rememberUpdatedState(effectiveModalActive)
    val currentSafeFocus by rememberUpdatedState(safeFocusIdx)
    val currentRows by rememberUpdatedState(rowModels)
    val currentHasResetSlot by rememberUpdatedState(hasResetManualSlot)

    var handledActivateNonce by remember { mutableIntStateOf(coord.settingsActivateNonce) }
    LaunchedEffect(coord.settingsActivateNonce) {
        if (coord.settingsActivateNonce > handledActivateNonce) {
            handledActivateNonce = coord.settingsActivateNonce
            if (currentIsActive && !currentEffectiveModal) {
                when {
                    currentSafeFocus == 0 -> actions.onAutoDetectEmulators()
                    currentSafeFocus == 1 -> actions.onSetConfirmGameSwitch(!uiState.settings.confirmGameSwitch)
                    currentSafeFocus == 2 -> actions.onRefreshBiosReadiness()
                    currentSafeFocus == 3 -> ownedGamesOnly = !ownedGamesOnly
                    currentSafeFocus == 4 -> actions.onBeginTextEdit(searchFieldId)
                    currentHasResetSlot && currentSafeFocus == 5 -> confirmResetAllManual()
                    currentSafeFocus in quickFilterStartIdx until consolesStartIdx -> {
                        quickFilter = quickFilters[currentSafeFocus - quickFilterStartIdx]
                    }
                    else -> {
                        currentRows.getOrNull(currentSafeFocus - consolesStartIdx)?.let { row ->
                            actions.onOpenPlatformEmulatorPicker(row.pwc.platform.id)
                        }
                    }
                }
            }
        }
    }

    var handledSecondaryNonce by remember { mutableIntStateOf(coord.settingsSecondaryNonce) }
    LaunchedEffect(coord.settingsSecondaryNonce) {
        if (coord.settingsSecondaryNonce > handledSecondaryNonce) {
            handledSecondaryNonce = coord.settingsSecondaryNonce
            if (currentIsActive && !currentEffectiveModal) {
                when {
                    currentSafeFocus == 1 -> actions.onSetConfirmGameSwitch(true)
                    currentSafeFocus == 3 -> ownedGamesOnly = true
                    currentSafeFocus == 4 && searchQuery.isNotBlank() -> searchQuery = ""
                    currentSafeFocus >= consolesStartIdx -> {
                        currentRows.getOrNull(currentSafeFocus - consolesStartIdx)?.let { row ->
                            openConsoleSetupSheet(row)
                        }
                    }
                }
            }
        }
    }

    var handledOptionsNonce by remember { mutableIntStateOf(coord.settingsOptionsNonce) }
    LaunchedEffect(coord.settingsOptionsNonce) {
        if (coord.settingsOptionsNonce > handledOptionsNonce) {
            handledOptionsNonce = coord.settingsOptionsNonce
            if (currentIsActive && !currentEffectiveModal && currentSafeFocus >= consolesStartIdx) {
                currentRows.getOrNull(currentSafeFocus - consolesStartIdx)?.let { row ->
                    openConsoleSetupSheet(row)
                }
            }
        }
    }

    val detailFocusActive = isActivePane && isControllerMode && coord.settingsDetailFocused && !effectiveModalActive

    Column(
        modifier = modifier
            .fillMaxSize()
            .neonAmbientBackdrop(accent)
            .testTag("settings_manage_all_emulators_page")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = UiTokens.SettingsListHorizontalPadding,
                    vertical = UiTokens.SettingsListVerticalPadding
                ),
            verticalArrangement = Arrangement.spacedBy(UiTokens.SettingsItemSpacing)
        ) {
            // Row 0: Auto-Pick Game Players | Ask Before Switching Running Games
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val autoFocused = detailFocusActive && safeFocusIdx == 0
                ConsoleFocusRowShell(
                    isFocused = autoFocused,
                    accent = accent,
                    bringIntoViewOnFocus = false,
                    onClick = {
                        actions.onTouchInput()
                        actions.onAutoDetectEmulators()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = UiTokens.SettingsItemMinHeight)
                        .testTag("settings_auto_detect_emulators_btn")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InfinityIconBadge(
                            icon = Icons.Rounded.AutoAwesome,
                            accent = accent,
                            isFocused = autoFocused,
                            size = 26.dp,
                            iconSize = 14.dp,
                            shape = RoundedCornerShape(7.dp)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (uiState.isScanningEmulators) "Scanning Game Players..." else "Auto-Pick Game Players",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (autoFocused) FontWeight.Bold else FontWeight.SemiBold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (uiState.isScanningEmulators) {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            } else {
                                Text(
                                    text = "${scan.detectedCoreCount} cores • ${scan.detectedStandaloneCount} standalone apps",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InfinityColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (autoFocused) {
                            ConsoleActionBadge(text = "${glyphs.confirm} Auto", accent = accent, solid = true)
                        }
                    }
                }

                val confirmSwitchFocused = detailFocusActive && safeFocusIdx == 1
                ConsoleFocusRowShell(
                    isFocused = confirmSwitchFocused,
                    accent = accent,
                    bringIntoViewOnFocus = false,
                    onClick = {
                        actions.onTouchInput()
                        actions.onSetConfirmGameSwitch(!uiState.settings.confirmGameSwitch)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = UiTokens.SettingsItemMinHeight)
                        .testTag("settings_confirm_game_switch_toggle")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "Ask Before Switching Games",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (confirmSwitchFocused) FontWeight.Bold else FontWeight.SemiBold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Warn before closing a paused background game",
                                style = MaterialTheme.typography.labelSmall,
                                color = InfinityColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        AnimatedNeonToggle(
                            checked = uiState.settings.confirmGameSwitch,
                            enabled = true,
                            accent = InfinityColors.EnabledGreen,
                            onCheckedChange = {
                                actions.onTouchInput()
                                actions.onSetConfirmGameSwitch(it)
                            }
                        )
                    }
                }
            }

            // Row 1: BIOS & Firmware Readiness | Owned Games Only
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val biosFocused = detailFocusActive && safeFocusIdx == 2
                val biosAccent = if (missingBiosCount == 0 && readyBiosCount > 0) InfinityColors.Success else accent
                ConsoleFocusRowShell(
                    isFocused = biosFocused,
                    accent = biosAccent,
                    bringIntoViewOnFocus = false,
                    onClick = {
                        actions.onTouchInput()
                        actions.onRefreshBiosReadiness()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = UiTokens.SettingsItemMinHeight)
                        .testTag("settings_recheck_bios_btn")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InfinityIconBadge(
                            icon = Icons.Rounded.Memory,
                            accent = biosAccent,
                            isFocused = biosFocused,
                            size = 26.dp,
                            iconSize = 14.dp,
                            shape = RoundedCornerShape(7.dp)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "BIOS Readiness ($readyBiosCount/${trackedBiosSpecs.size} Ready)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (biosFocused) FontWeight.Bold else FontWeight.SemiBold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (missingBiosCount == 0) {
                                    "All checked firmware directories ready"
                                } else {
                                    "$missingBiosCount systems missing BIOS • Tap to rescan"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = InfinityColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        InfinityPillBadge(
                            text = if (biosFocused) "${glyphs.confirm} Check" else "$readyBiosCount/${trackedBiosSpecs.size}",
                            accent = biosAccent,
                            filled = biosFocused,
                            compact = true
                        )
                    }
                }

                val toggleFocused = detailFocusActive && safeFocusIdx == 3
                ConsoleFocusRowShell(
                    isFocused = toggleFocused,
                    accent = accent,
                    bringIntoViewOnFocus = false,
                    onClick = {
                        actions.onTouchInput()
                        ownedGamesOnly = !ownedGamesOnly
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = UiTokens.SettingsItemMinHeight)
                        .semantics {
                            role = Role.Switch
                            selected = toggleFocused
                        }
                        .testTag("manage_emulators_owned_toggle")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = if (ownedGamesOnly) "Owned Games Only" else "Showing All Consoles",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (toggleFocused) FontWeight.Bold else FontWeight.SemiBold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (ownedGamesOnly) {
                                    "$ownedCount consoles with games found"
                                } else {
                                    "All ${uiState.platforms.size} supported consoles"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = InfinityColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        AnimatedNeonToggle(
                            checked = ownedGamesOnly,
                            enabled = true,
                            accent = InfinityColors.EnabledGreen,
                            onCheckedChange = {
                                actions.onTouchInput()
                                ownedGamesOnly = it
                            }
                        )
                    }
                }
            }

            // Row 2: Search Bar + optional Reset Manual Player Picks
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ControllerSearchBar(
                    fieldId = searchFieldId,
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Search consoles, players, or folders...",
                    activeTextEditId = coord.activeTextEditId,
                    onBeginEdit = actions.onBeginTextEdit,
                    onEndEdit = actions.onEndTextEdit,
                    isFocused = detailFocusActive && safeFocusIdx == 4,
                    buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                    onTouchInput = actions.onTouchInput,
                    modifier = Modifier
                        .weight(1.25f)
                        .testTag("manage_emulators_search")
                )

                if (hasResetManualSlot) {
                    val resetFocused = detailFocusActive && safeFocusIdx == 5
                    ConsoleFocusRowShell(
                        isFocused = resetFocused,
                        accent = InfinityColors.Danger,
                        bringIntoViewOnFocus = false,
                        onClick = {
                            actions.onTouchInput()
                            confirmResetAllManual()
                        },
                        modifier = Modifier
                            .weight(0.85f)
                            .heightIn(min = UiTokens.SettingsItemMinHeight)
                            .testTag("manage_emulators_reset_all_btn")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            InfinityIconBadge(
                                icon = Icons.Rounded.RestartAlt,
                                accent = InfinityColors.Danger,
                                isFocused = resetFocused,
                                size = 24.dp,
                                iconSize = 14.dp,
                                shape = RoundedCornerShape(6.dp)
                            )
                            Text(
                                text = "Reset $manualOverrideCount Manual",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            LazyRow(
                state = quickFilterListState,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("manage_emulators_quick_filters")
            ) {
                itemsIndexed(
                    items = quickFilters,
                    key = { _, f -> f.name },
                    contentType = { _, _ -> "filter_chip" }
                ) { idx, filter ->
                    val slotIdx = quickFilterStartIdx + idx
                    val isChipFocused = detailFocusActive && safeFocusIdx == slotIdx
                    val isSelectedFilter = filter == quickFilter
                    val count = quickFilterCounts[filter] ?: 0
                    val chipShape = RoundedCornerShape(999.dp)
                    Surface(
                        shape = chipShape,
                        color = when {
                            isChipFocused -> accent
                            isSelectedFilter -> accent.copy(alpha = 0.22f)
                            else -> InfinityColors.GlassSurfaceTop
                        },
                        border = BorderStroke(
                            width = if (isChipFocused) 2.dp else 1.dp,
                            color = when {
                                isChipFocused -> InfinityColors.TextPrimary
                                isSelectedFilter -> accent.copy(alpha = 0.72f)
                                else -> InfinityColors.BorderSubtle
                            }
                        ),
                        modifier = Modifier
                            .heightIn(min = 32.dp)
                            .clip(chipShape)
                            .focusProperties { canFocus = false }
                            .semantics {
                                role = Role.Tab
                                selected = isSelectedFilter || isChipFocused
                            }
                            .clickable {
                                actions.onTouchInput()
                                quickFilter = filter
                            }
                            .testTag("manage_emulators_filter_${filter.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isChipFocused || isSelectedFilter) FontWeight.Bold else FontWeight.Medium,
                                color = when {
                                    isChipFocused -> highContrastOnAccent(accent)
                                    isSelectedFilter -> accent
                                    else -> InfinityColors.TextSecondary
                                },
                                maxLines = 1
                            )
                            Text(
                                text = count.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    isChipFocused -> highContrastOnAccent(accent).copy(alpha = 0.85f)
                                    isSelectedFilter -> accent
                                    else -> InfinityColors.TextMuted
                                }
                            )
                        }
                    }
                }
            }
        }

        ConsoleScrollIndicatorsBox(
            gridState = gridState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (rowModels.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    InfinityCard(
                        accent = accent,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = when {
                                    searchQuery.isNotBlank() -> "No consoles match \"$searchQuery\""
                                    quickFilter != ManageEmulatorQuickFilter.ALL -> "No consoles match \"${quickFilter.label}\""
                                    else -> "No consoles with games found"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary
                            )
                            Text(
                                text = "Try changing your search, switching filters with L1/R1, or turning off 'Owned Games Only'.",
                                style = MaterialTheme.typography.labelMedium,
                                color = InfinityColors.TextSecondary
                            )
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    state = gridState,
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 26.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("manage_emulators_2col_grid")
                ) {
                    items(
                        count = gridItems.size,
                        span = { idx ->
                            when (gridItems.getOrNull(idx)) {
                                is ManageEmulatorGridItem.Header -> GridItemSpan(2)
                                is ManageEmulatorGridItem.Console -> GridItemSpan(1)
                                null -> GridItemSpan(1)
                            }
                        },
                        key = { idx ->
                            when (val item = gridItems.getOrNull(idx)) {
                                is ManageEmulatorGridItem.Header -> "hdr_${item.letter}"
                                is ManageEmulatorGridItem.Console -> "console_${item.row.pwc.platform.id}"
                                null -> "manage_emu_missing_$idx"
                            }
                        },
                        contentType = { idx ->
                            when (gridItems.getOrNull(idx)) {
                                is ManageEmulatorGridItem.Header -> "header"
                                is ManageEmulatorGridItem.Console -> "console"
                                null -> "unknown"
                            }
                        }
                    ) { idx ->
                        when (val item = gridItems.getOrNull(idx) ?: return@items) {
                            is ManageEmulatorGridItem.Header -> {
                                InfinityCard(
                                    accent = accent,
                                    shape = RoundedCornerShape(7.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 2.dp, bottom = 1.dp)
                                ) {
                                    Text(
                                        text = "${item.letter} (${item.count})",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = accent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            is ManageEmulatorGridItem.Console -> {
                                val rowIdx = rowModels.indexOf(item.row)
                                ManageConsoleEmulatorCard(
                                    row = item.row,
                                    isFocused = detailFocusActive && safeFocusIdx == (consolesStartIdx + rowIdx),
                                    accent = accent,
                                    secondaryGlyph = glyphs.favorite,
                                    onOpenPicker = {
                                        actions.onTouchInput()
                                        actions.onOpenPlatformEmulatorPicker(item.row.pwc.platform.id)
                                    },
                                    onOpenSetupSheet = {
                                        actions.onTouchInput()
                                        openConsoleSetupSheet(item.row)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private sealed class ManageEmulatorGridItem {
    data class Header(val letter: Char, val count: Int) : ManageEmulatorGridItem()
    data class Console(val row: ManageConsoleEmulatorModel) : ManageEmulatorGridItem()
}

@Composable
private fun ManageConsoleEmulatorCard(
    row: ManageConsoleEmulatorModel,
    isFocused: Boolean,
    accent: Color,
    secondaryGlyph: String,
    onOpenPicker: () -> Unit,
    onOpenSetupSheet: () -> Unit
) {
    val p = row.pwc.platform
    val icon = when {
        row.usesCore -> Icons.Rounded.Memory
        row.isInstalled -> Icons.Rounded.SportsEsports
        else -> Icons.Rounded.AutoAwesome
    }
    val badgeTint = when {
        !row.isInstalled -> InfinityColors.TextMuted
        row.hasExplicitOverride -> accent
        row.usesCore -> InfinityColors.Success
        else -> accent
    }

    ConsoleFocusRowShell(
        isFocused = isFocused,
        accent = accent,
        bringIntoViewOnFocus = false,
        onClick = onOpenPicker,
        modifier = Modifier
            .heightIn(min = 50.dp)
            .semantics {
                role = Role.Button
                selected = isFocused
            }
            .testTag("emu_console_card_${p.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            InfinityIconBadge(
                icon = icon,
                accent = accent,
                isFocused = isFocused,
                size = 26.dp,
                iconSize = 14.dp,
                shape = RoundedCornerShape(7.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = p.displayName,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isFocused) FontWeight.Bold else FontWeight.SemiBold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = row.subtitleText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isFocused) InfinityColors.TextPrimary.copy(alpha = 0.85f) else InfinityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isFocused) {
                ConsoleActionBadge(
                    text = "$secondaryGlyph Folder",
                    accent = accent,
                    solid = false
                )
            }

            IconButton(
                onClick = onOpenSetupSheet,
                modifier = Modifier
                    .size(28.dp)
                    .focusProperties { canFocus = false }
                    .testTag("emu_console_folder_btn_${p.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderSpecial,
                    contentDescription = "Custom ROM Folder & Options",
                    tint = if (row.hasCustomFolder) accent else InfinityColors.TextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }

            InfinityPillBadge(
                text = row.badgeText,
                accent = badgeTint,
                filled = isFocused && row.isInstalled,
                leadingIcon = if (row.isInstalled) {
                    if (row.usesCore) Icons.Rounded.Memory else Icons.Rounded.SportsEsports
                } else null,
                shape = RoundedCornerShape(7.dp),
                modifier = Modifier
                    .widthIn(max = 126.dp)
                    .testTag("emu_console_badge_${p.id}")
            )
        }
    }
}
