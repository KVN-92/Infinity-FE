package com.infinityfe.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.data.db.PlatformWithCount
import com.infinityfe.app.display.ConsoleCategory
import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.emulator.DetectionSource
import com.infinityfe.app.emulator.GroupedEmulatorOptions
import com.infinityfe.app.emulator.buildGroupedEmulatorOptions
import com.infinityfe.app.ui.components.ConsoleActionRow
import com.infinityfe.app.ui.components.ControllerSearchBar
import com.infinityfe.app.ui.components.EmulatorPickerOverlay
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.neonAmbientBackdrop
import com.infinityfe.app.ui.theme.smartCenterScrollToItem
import com.infinityfe.app.ui.viewmodel.InfinityUiState

internal sealed class PlatformScopeFilter(val label: String, val shortLabel: String) {
    data object Populated : PlatformScopeFilter("Populated Consoles", "Populated")
    data class Category(val cat: ConsoleCategory) : PlatformScopeFilter(cat.displayName, cat.displayName)
    data object All : PlatformScopeFilter("All 85 Consoles", "All 85")

    companion object {
        val ordered: List<PlatformScopeFilter> = listOf(Populated) +
            ConsoleCategory.entries.map(::Category) +
            listOf(All)
    }
}

private data class PlatformEmulatorRowModel(
    val pwc: PlatformWithCount,
    val options: GroupedEmulatorOptions,
    val badgeLabel: String,
    val subtitleText: String,
    val hasExplicitOverride: Boolean,
    val usesCore: Boolean
)

/**
 * Controller-first Per-Console Emulator Selector:
 * - Slot 0: Auto-Detect & Assign All button (RetroArch cores first -> standalone apps like Azahar / Eden Duo)
 * - Slot 1: Search bar
 * - Slots 2..N+1: Per-console rows showing Core vs App status
 * - Pressing [A] opens the 3-tab EmulatorPickerOverlay (Auto & Detected, Core Selector, App Picker)
 * - Pressing [X] resets an explicit assignment back to Auto
 */
@Composable
internal fun SettingsEmulatorSelectorPane(
    uiState: InfinityUiState,
    actions: SettingsActions,
    isActivePane: Boolean,
    modalOverlayActive: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val coord = uiState.coordinator
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER
    val glyphs = buttonGlyphsFor(uiState.settings.buttonGlyphStyle)
    val lazyListState = rememberLazyListState()
    val scanResult = uiState.emulatorScanResult

    val hasAnyPopulated = remember(uiState.platforms) {
        uiState.platforms.any { it.gameCount > 0 }
    }
    var scope by remember {
        mutableStateOf<PlatformScopeFilter>(
            if (hasAnyPopulated) PlatformScopeFilter.Populated else PlatformScopeFilter.All
        )
    }
    var searchQuery by remember { mutableStateOf("") }
    var pickingPlatform by remember { mutableStateOf<PlatformEntity?>(null) }

    val rowModels = remember(
        uiState.platforms,
        uiState.customEmulators,
        uiState.installedPackages,
        scanResult,
        scope,
        searchQuery
    ) {
        val q = searchQuery.trim()
        uiState.platforms
            .filter { pwc ->
                val matchesScope = when (val s = scope) {
                    PlatformScopeFilter.Populated -> pwc.gameCount > 0
                    PlatformScopeFilter.All -> true
                    is PlatformScopeFilter.Category -> ConsoleCategory.categoryForPlatform(pwc.platform.id) == s.cat
                }
                val matchesQuery = q.isEmpty() ||
                    pwc.platform.displayName.contains(q, ignoreCase = true) ||
                    pwc.platform.shortName.contains(q, ignoreCase = true) ||
                    pwc.platform.id.contains(q, ignoreCase = true)
                matchesScope && matchesQuery
            }
            .map { pwc ->
                val p = pwc.platform
                val options = buildGroupedEmulatorOptions(
                    platformId = p.id,
                    customEmulators = uiState.customEmulators,
                    installedPackages = uiState.installedPackages,
                    platformDefaultId = null,
                    autoTitle = "Auto-Detect (Core → App)",
                    scanResult = scanResult
                )
                val overrideItem = options.findItem(p.defaultEmulatorId)
                val resolvedAuto = options.resolvedAutoItem
                val recommended = scanResult.assignmentFor(p.id)
                val activeItem = overrideItem ?: resolvedAuto
                val usesCore = activeItem?.isRetroArch == true
                val matchesAutoRecommendation = overrideItem != null &&
                    recommended != null &&
                    recommended.emulatorId == overrideItem.profile.id

                val badgeLabel = when {
                    overrideItem != null && overrideItem.isInstalled -> {
                        val prefix = if (overrideItem.isRetroArch) "Core: " else "App: "
                        val cleanName = overrideItem.profile.name
                            .removePrefix("RetroArch (")
                            .removeSuffix(")")
                        "$prefix$cleanName ✓"
                    }
                    overrideItem != null -> "${overrideItem.profile.name} (Missing)"
                    resolvedAuto != null && resolvedAuto.isCoreDetectedOnDisk -> {
                        val cleanName = resolvedAuto.profile.name
                            .removePrefix("RetroArch (")
                            .removeSuffix(")")
                        "Auto Core → $cleanName ✓"
                    }
                    resolvedAuto != null && resolvedAuto.isInstalled ->
                        "Auto App → ${resolvedAuto.profile.name} ✓"
                    else -> "Auto (None Installed)"
                }
                val subtitleText = buildString {
                    append("${pwc.gameCount} ${if (pwc.gameCount == 1) "game" else "games"}")
                    append(" • ${options.installedCount}/${options.totalCount} ready")
                    when {
                        matchesAutoRecommendation -> append(" • Auto-Detected")
                        overrideItem != null -> append(" • Manual Pick")
                        resolvedAuto?.detectionSource == DetectionSource.RETROARCH_CORE -> append(" • Core Ready")
                        resolvedAuto?.detectionSource == DetectionSource.STANDALONE_APP -> append(" • Standalone Ready")
                    }
                }
                PlatformEmulatorRowModel(
                    pwc = pwc,
                    options = options,
                    badgeLabel = badgeLabel,
                    subtitleText = subtitleText,
                    hasExplicitOverride = overrideItem != null,
                    usesCore = usesCore
                )
            }
    }

    // Slot 0 = Auto-Detect All button; Slot 1 = Search bar; Slots 2..rowModels.size + 1 = platform rows
    val totalFocusCount = 2 + rowModels.size
    val safeFocusIdx = coord.focusedSettingsItemIndex.coerceIn(0, (totalFocusCount - 1).coerceAtLeast(0))
    val isPickerOpen = pickingPlatform != null
    val effectiveModalActive = modalOverlayActive || isPickerOpen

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
        searchQuery,
        scanResult,
        uiState.isScanningEmulators,
        effectiveModalActive
    ) {
        if (!isActivePane || !coord.settingsDetailFocused || effectiveModalActive) {
            null
        } else if (safeFocusIdx == 0) {
            FocusedSettingsItemMeta(
                key = "emu_sel_auto_detect",
                title = "Auto-Detect & Assign All Emulators",
                description = "Scans your device for installed RetroArch cores first, then falls back to standalone emulator apps like Azahar or Eden Duo and applies them automatically.",
                currentValue = "${scanResult.detectedCoreCount} cores • ${scanResult.detectedStandaloneCount} apps",
                kind = SettingsControlKind.ACTION,
                confirmLabel = if (uiState.isScanningEmulators) "Scanning" else "Auto-Detect"
            )
        } else if (safeFocusIdx == 1) {
            FocusedSettingsItemMeta(
                key = "emu_sel_search",
                title = "Search Consoles",
                description = "Press ${glyphs.confirm} to filter systems by name, or use L1/R1 to jump between console categories.",
                currentValue = searchQuery.ifBlank { scope.label },
                kind = SettingsControlKind.TEXT_FIELD,
                confirmLabel = "Keyboard",
                fieldId = "settings_plat_emu_search"
            )
        } else {
            rowModels.getOrNull(safeFocusIdx - 2)?.let { row ->
                FocusedSettingsItemMeta(
                    key = "emu_sel_${row.pwc.platform.id}",
                    title = "${row.pwc.platform.displayName} Emulator",
                    description = "Press ${glyphs.confirm} to open the Core Selector & App Picker for ${row.pwc.platform.displayName} (${row.options.installedCount} ready).",
                    currentValue = row.badgeLabel,
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Pick Core / App",
                    secondaryLabel = if (row.hasExplicitOverride) "Reset Auto" else null
                )
            }
        }
    }
    LaunchedEffect(isActivePane, currentMeta) {
        if (isActivePane) {
            actions.onUpdateFocusedSettingsMeta(currentMeta)
        }
    }

    LaunchedEffect(isActivePane, coord.settingsDetailFocused, safeFocusIdx, rowModels.size) {
        if (isActivePane && coord.settingsDetailFocused && safeFocusIdx >= 2) {
            lazyListState.smartCenterScrollToItem(safeFocusIdx - 2)
        }
    }

    val currentIsActive by rememberUpdatedState(isActivePane)
    val currentEffectiveModal by rememberUpdatedState(effectiveModalActive)
    val currentSafeFocus by rememberUpdatedState(safeFocusIdx)
    val currentRows by rememberUpdatedState(rowModels)
    val currentScope by rememberUpdatedState(scope)
    val currentJumpDelta by rememberUpdatedState(coord.settingsJumpDelta)
    val currentScanning by rememberUpdatedState(uiState.isScanningEmulators)

    var handledActivateNonce by remember { mutableIntStateOf(coord.settingsActivateNonce) }
    LaunchedEffect(coord.settingsActivateNonce) {
        if (coord.settingsActivateNonce > handledActivateNonce) {
            handledActivateNonce = coord.settingsActivateNonce
            if (currentIsActive && !currentEffectiveModal) {
                when (currentSafeFocus) {
                    0 -> if (!currentScanning) actions.onAutoDetectEmulators()
                    1 -> actions.onBeginTextEdit("settings_plat_emu_search")
                    else -> {
                        currentRows.getOrNull(currentSafeFocus - 2)?.let { row ->
                            pickingPlatform = row.pwc.platform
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
            if (currentIsActive && !currentEffectiveModal && currentSafeFocus >= 2) {
                currentRows.getOrNull(currentSafeFocus - 2)?.let { row ->
                    if (row.hasExplicitOverride) {
                        actions.onSetPlatformDefaultEmulator(row.pwc.platform.id, null)
                    }
                }
            }
        }
    }

    var handledJumpNonce by remember { mutableIntStateOf(coord.settingsJumpNonce) }
    LaunchedEffect(coord.settingsJumpNonce) {
        if (coord.settingsJumpNonce > handledJumpNonce) {
            handledJumpNonce = coord.settingsJumpNonce
            if (currentIsActive && !currentEffectiveModal) {
                val scopes = PlatformScopeFilter.ordered
                val idx = scopes.indexOf(currentScope).coerceAtLeast(0)
                scope = scopes[(idx + currentJumpDelta).mod(scopes.size)]
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .neonAmbientBackdrop(accent)
            .testTag("settings_emulator_selector_pane")
    ) {
        // Horizontal L1/R1 Category Scope Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlatformScopeFilter.ordered.forEach { candidate ->
                val selected = candidate == scope
                val shape = RoundedCornerShape(8.dp)
                Surface(
                    shape = shape,
                    color = if (selected) accent.copy(alpha = 0.22f) else InfinityColors.SurfaceElevated,
                    border = BorderStroke(
                        if (selected) 1.5.dp else 1.dp,
                        if (selected) accent else InfinityColors.BorderSubtle
                    ),
                    modifier = Modifier
                        .clip(shape)
                        .focusProperties { canFocus = false }
                        .clickable {
                            actions.onTouchInput()
                            scope = candidate
                        }
                ) {
                    Text(
                        text = candidate.shortLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) accent else InfinityColors.TextSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Slot 0: Auto-Detect & Assign All
        val autoDetectFocused = isActivePane && isControllerMode && coord.settingsDetailFocused && !effectiveModalActive && safeFocusIdx == 0
        ConsoleActionRow(
            title = if (uiState.isScanningEmulators) "Scanning RetroArch Cores & Apps..." else "Auto-Detect & Assign All Emulators",
            subtitle = "${scanResult.detectedCoreCount} RetroArch cores • ${scanResult.detectedStandaloneCount} standalone apps detected",
            valueBadge = if (uiState.isScanningEmulators) "Scanning" else "Auto-Assign",
            icon = Icons.Rounded.AutoAwesome,
            isFocused = autoDetectFocused,
            enabled = !uiState.isScanningEmulators,
            accent = accent,
            actionBadgeLabel = "${glyphs.confirm} Detect",
            bringIntoViewOnFocus = false,
            onClick = {
                actions.onTouchInput()
                actions.onAutoDetectEmulators()
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp)
                .testTag("emu_selector_auto_detect_btn")
        )

        // Slot 1: Search Bar
        ControllerSearchBar(
            fieldId = "settings_plat_emu_search",
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            placeholder = "Search ${scope.label} (${rowModels.size})...",
            activeTextEditId = coord.activeTextEditId,
            onBeginEdit = actions.onBeginTextEdit,
            onEndEdit = actions.onEndTextEdit,
            isFocused = isActivePane && isControllerMode && coord.settingsDetailFocused && !effectiveModalActive && safeFocusIdx == 1,
            buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
            onTouchInput = actions.onTouchInput,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        )

        if (rowModels.isEmpty()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (scope == PlatformScopeFilter.Populated && searchQuery.isBlank()) {
                        "No populated consoles indexed yet."
                    } else {
                        "No consoles match the current filter."
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = InfinityColors.TextPrimary
                )
                Text(
                    text = "Press L1 / R1 to switch to All 85 Consoles or a hardware category.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InfinityColors.TextMuted
                )
            }
        } else {
            LazyColumn(
                state = lazyListState,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                itemsIndexed(rowModels, key = { _, row -> row.pwc.platform.id }) { idx, row ->
                    val p = row.pwc.platform
                    val itemSlot = idx + 2
                    val isFocused = isActivePane && isControllerMode && coord.settingsDetailFocused && !effectiveModalActive && safeFocusIdx == itemSlot
                    ConsoleActionRow(
                        title = "${p.displayName} (${p.shortName})",
                        subtitle = row.subtitleText,
                        valueBadge = row.badgeLabel,
                        icon = when {
                            row.usesCore -> Icons.Rounded.Memory
                            row.hasExplicitOverride -> Icons.Rounded.SportsEsports
                            else -> Icons.Rounded.AutoAwesome
                        },
                        isFocused = isFocused,
                        accent = accent,
                        actionBadgeLabel = "${glyphs.confirm} Pick",
                        secondaryBadgeLabel = if (row.hasExplicitOverride) "${glyphs.favorite} Auto" else null,
                        bringIntoViewOnFocus = false,
                        onClick = {
                            actions.onTouchInput()
                            pickingPlatform = p
                        },
                        modifier = Modifier.testTag("emu_selector_platform_${p.id}")
                    )
                }
            }
        }
    }

    val activeTarget = pickingPlatform
    if (activeTarget != null) {
        val latestPlatform = uiState.platforms
            .firstOrNull { it.platform.id == activeTarget.id }
            ?.platform ?: activeTarget
        val options = remember(latestPlatform.id, uiState.customEmulators, uiState.installedPackages, scanResult) {
            buildGroupedEmulatorOptions(
                platformId = latestPlatform.id,
                customEmulators = uiState.customEmulators,
                installedPackages = uiState.installedPackages,
                platformDefaultId = null,
                autoTitle = "Auto-Detect (Core → App)",
                scanResult = scanResult
            )
        }
        EmulatorPickerOverlay(
            title = latestPlatform.displayName,
            subtitle = "Core Selector & App Picker",
            options = options,
            selectedEmulatorId = latestPlatform.defaultEmulatorId,
            isControllerMode = isControllerMode,
            buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
            scanResult = scanResult,
            installedAndroidApps = uiState.androidApps,
            modalKey = "settings_emulator_picker",
            modalActionNonce = coord.overlayModalActionNonce,
            modalLastAction = coord.overlayModalLastAction,
            onSetActiveOverlayModal = actions.onSetActiveOverlayModal,
            onTouchInput = actions.onTouchInput,
            onSelect = { chosenId ->
                actions.onSetPlatformDefaultEmulator(latestPlatform.id, chosenId)
            },
            onSelectManualCore = { corePath, coreLabel ->
                actions.onAssignManualCoreToPlatform(latestPlatform.id, corePath, coreLabel)
            },
            onSelectManualApp = { app ->
                actions.onAssignManualAppToPlatform(latestPlatform.id, app)
            },
            onBrowseCoreFile = actions.onPickCoreFile,
            onDismiss = { pickingPlatform = null }
        )
    }
}
