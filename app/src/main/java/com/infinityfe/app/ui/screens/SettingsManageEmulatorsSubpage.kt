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
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.SportsEsports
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
import com.infinityfe.app.emulator.DetectionSource
import com.infinityfe.app.emulator.buildGroupedEmulatorOptions
import com.infinityfe.app.ui.components.AnimatedNeonToggle
import com.infinityfe.app.ui.components.ConsoleFocusRowShell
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
    MANUAL("Manual"),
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
    val category: ConsoleCategory,
    val biosState: com.infinityfe.app.emulator.BiosReadinessState = com.infinityfe.app.emulator.BiosReadinessState.NOT_REQUIRED
)

@Composable
internal fun ManageAllEmulatorsSubpage(
    uiState: InfinityUiState,
    actions: SettingsActions,
    isActivePane: Boolean,
    modalOverlayActive: Boolean,
    modifier: Modifier = Modifier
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
                // Respect manual RetroArch core selections whenever RetroArch itself is installed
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
                    hasExplicitOverride && usesCore -> if (overrideReady) "Custom Built-In" else "Built-In (Install RA)"
                    hasExplicitOverride -> if (overrideReady) "Custom App" else "App Missing"
                    resolvedAuto?.detectionSource == DetectionSource.RETROARCH_CORE -> "Auto Built-In"
                    resolvedAuto?.detectionSource == DetectionSource.STANDALONE_APP -> "Game App"
                    resolvedAuto?.isInstalled == true -> "Ready"
                    else -> "None Installed"
                }
                val biosState = uiState.biosReadinessByPlatform[p.id]?.state
                    ?: com.infinityfe.app.emulator.BiosReadinessState.NOT_REQUIRED
                val biosSuffix = if (biosState != com.infinityfe.app.emulator.BiosReadinessState.NOT_REQUIRED) {
                    " • ${biosState.badgeLabel}"
                } else {
                    ""
                }
                val gameWord = if (pwc.gameCount == 1) "game" else "games"
                val subtitleText = "${pwc.gameCount} $gameWord • $modeTag$biosSuffix"
                ManageConsoleEmulatorModel(
                    pwc = pwc,
                    assignedLabel = assignedLabel,
                    badgeText = badgeText,
                    subtitleText = subtitleText,
                    isInstalled = isInstalled,
                    usesCore = usesCore,
                    hasExplicitOverride = hasExplicitOverride,
                    category = ConsoleCategory.categoryForPlatform(p.id),
                    biosState = biosState
                )
            }
    }

    val ownedCount = remember(allBaseModels) { allBaseModels.count { it.pwc.gameCount > 0 } }

    val baseAfterOwnedAndSearch = remember(allBaseModels, ownedGamesOnly, searchQuery) {
        val q = searchQuery.trim()
        allBaseModels.filter { model ->
            val matchesOwned = !ownedGamesOnly || model.pwc.gameCount > 0
            val matchesSearch = q.isEmpty() ||
                model.pwc.platform.displayName.contains(q, ignoreCase = true) ||
                model.pwc.platform.id.contains(q, ignoreCase = true) ||
                model.assignedLabel.contains(q, ignoreCase = true) ||
                model.badgeText.contains(q, ignoreCase = true)
            matchesOwned && matchesSearch
        }
    }

    fun matchesQuickFilter(model: ManageConsoleEmulatorModel, filter: ManageEmulatorQuickFilter): Boolean {
        return when (filter) {
            ManageEmulatorQuickFilter.ALL -> true
            ManageEmulatorQuickFilter.READY -> model.isInstalled
            ManageEmulatorQuickFilter.NEEDS_SETUP -> !model.isInstalled
            ManageEmulatorQuickFilter.MANUAL -> model.hasExplicitOverride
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

    val searchFieldId = "settings_manage_emulators_search"
    val quickFilterStartIdx = 2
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
        uiState.platforms.size
    ) {
        if (!isActivePane || !coord.settingsDetailFocused || effectiveModalActive) {
            null
        } else when {
            safeFocusIdx == 0 -> FocusedSettingsItemMeta(
                key = "manage_emulators_toggle_all",
                title = "Owned Games Only",
                description = "Switch between consoles with games found on your device ($ownedCount) or all ${uiState.platforms.size} supported consoles.",
                currentValue = if (ownedGamesOnly) "Owned Games Only ($ownedCount)" else "Show All (${uiState.platforms.size})",
                kind = SettingsControlKind.TOGGLE,
                confirmLabel = "Toggle"
            )
            safeFocusIdx == 1 -> FocusedSettingsItemMeta(
                key = "manage_emulators_search",
                title = "Search Consoles & Game Players",
                description = "Filter consoles by name or by which game player opens them.",
                currentValue = searchQuery.ifBlank { "All" },
                kind = SettingsControlKind.TEXT_FIELD,
                confirmLabel = "Keyboard",
                secondaryLabel = if (searchQuery.isNotBlank()) "Clear Search" else null,
                fieldId = searchFieldId
            )
            safeFocusIdx in quickFilterStartIdx until consolesStartIdx -> {
                val filter = quickFilters[safeFocusIdx - quickFilterStartIdx]
                FocusedSettingsItemMeta(
                    key = "manage_emulators_filter_${filter.name.lowercase()}",
                    title = "Quick Filter: ${filter.label}",
                    description = "Press ${glyphs.confirm} to apply the ${filter.label} filter, or use L1/R1 anytime.",
                    currentValue = "${quickFilterCounts[filter] ?: 0} consoles",
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = if (filter == quickFilter) "Active" else "Apply Filter"
                )
            }
            else -> {
                rowModels.getOrNull(safeFocusIdx - consolesStartIdx)?.let { row ->
                    FocusedSettingsItemMeta(
                        key = "emu_console_${row.pwc.platform.id}",
                        title = row.pwc.platform.displayName,
                        description = "The active game player shows on the right of this row. Press ${glyphs.confirm} to pick a RetroArch built-in player or installed game app.",
                        currentValue = row.assignedLabel,
                        kind = SettingsControlKind.ACTION,
                        confirmLabel = "Choose Player",
                        secondaryLabel = if (row.hasExplicitOverride) "Reset Auto" else null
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

    val gridPositions = remember(groupedConsoles, rowModels, quickFilters) {
        val modelIndexMap = rowModels.mapIndexed { idx, row -> row.pwc.platform.id to idx }.toMap()
        val positions = mutableMapOf<Int, Pair<Int, Int>>()
        // Row 0: Owned Games Only Toggle (0, 0) | Search Bar (0, 1)
        positions[0] = Pair(0, 0)
        positions[1] = Pair(0, 1)
        // Row 1: Quick Filter pills (1, 0..N-1)
        quickFilters.forEachIndexed { i, _ ->
            positions[quickFilterStartIdx + i] = Pair(1, i)
        }
        // Row 2+: 2-Column Console Grid
        var currentRow = 1
        groupedConsoles.forEach { (_, rowsForLetter) ->
            currentRow++ // letter section row boundary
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

    var handledActivateNonce by remember { mutableIntStateOf(coord.settingsActivateNonce) }
    LaunchedEffect(coord.settingsActivateNonce) {
        if (coord.settingsActivateNonce > handledActivateNonce) {
            handledActivateNonce = coord.settingsActivateNonce
            if (currentIsActive && !currentEffectiveModal) {
                when {
                    currentSafeFocus == 0 -> ownedGamesOnly = !ownedGamesOnly
                    currentSafeFocus == 1 -> actions.onBeginTextEdit(searchFieldId)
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
                if (currentSafeFocus == 1 && searchQuery.isNotBlank()) {
                    searchQuery = ""
                } else if (currentSafeFocus >= consolesStartIdx) {
                    currentRows.getOrNull(currentSafeFocus - consolesStartIdx)?.let { row ->
                        if (row.hasExplicitOverride) {
                            actions.onSetPlatformDefaultEmulator(row.pwc.platform.id, null)
                        }
                    }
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
        // Top Controls Section: Owned Games Only Toggle, Search Bar & Quick Filters
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = UiTokens.SettingsListHorizontalPadding,
                    vertical = UiTokens.SettingsListVerticalPadding
                ),
            verticalArrangement = Arrangement.spacedBy(UiTokens.SettingsItemSpacing)
        ) {
            // Row 0: Controller-Focusable Owned Games Only Toggle + Search Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Owned Games Only vs Show All controller-focusable toggle card (Slot 0)
                val toggleFocused = detailFocusActive && safeFocusIdx == 0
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
                            accent = accent,
                            onCheckedChange = {
                                actions.onTouchInput()
                                ownedGamesOnly = it
                            }
                        )
                    }
                }

                // Controller-focusable Search Bar (Slot 1)
                ControllerSearchBar(
                    fieldId = searchFieldId,
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Search consoles or players...",
                    activeTextEditId = coord.activeTextEditId,
                    onBeginEdit = actions.onBeginTextEdit,
                    onEndEdit = actions.onEndTextEdit,
                    isFocused = detailFocusActive && safeFocusIdx == 1,
                    buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                    onTouchInput = actions.onTouchInput,
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("manage_emulators_search")
                )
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
                                text = "Try changing your search, switching quick filters with L1/R1, or turning off 'Owned Games Only' above.",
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
                                    onOpenPicker = {
                                        actions.onTouchInput()
                                        actions.onOpenPlatformEmulatorPicker(item.row.pwc.platform.id)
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
    onOpenPicker: () -> Unit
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
            .heightIn(min = 48.dp)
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
            horizontalArrangement = Arrangement.spacedBy(8.dp)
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

            // Right-aligned active emulator or RetroArch core badge
            InfinityPillBadge(
                text = row.badgeText,
                accent = badgeTint,
                filled = isFocused && row.isInstalled,
                leadingIcon = if (row.isInstalled) {
                    if (row.usesCore) Icons.Rounded.Memory else Icons.Rounded.SportsEsports
                } else null,
                shape = RoundedCornerShape(7.dp),
                modifier = Modifier
                    .widthIn(max = 132.dp)
                    .testTag("emu_console_badge_${p.id}")
            )
        }
    }
}
