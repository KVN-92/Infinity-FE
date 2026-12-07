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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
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
    val hasExplicitOverride: Boolean
)

/**
 * Rewritten controller-first Per-Console Emulator Selector:
 * - L1/R1 category filter bar (Populated, Handheld, Home Console, Hybrid, Arcade, Computers, All 85)
 * - Memoized grouped emulator resolution showing live "Auto → Emulator ✓" status
 * - Pressing [A] opens the shared grouped EmulatorPickerOverlay (Installed first)
 * - Pressing [X] resets an explicit override straight back to Auto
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
                    autoTitle = "Auto (Best Installed)"
                )
                val overrideItem = options.findItem(p.defaultEmulatorId)
                val resolvedAuto = options.resolvedAutoItem
                val badgeLabel = when {
                    overrideItem != null && overrideItem.isInstalled -> "${overrideItem.profile.name} ✓"
                    overrideItem != null -> "${overrideItem.profile.name} (Missing)"
                    resolvedAuto != null && resolvedAuto.isInstalled -> "Auto → ${resolvedAuto.profile.name} ✓"
                    else -> "Auto (None Installed)"
                }
                val subtitleText = buildString {
                    append("${pwc.gameCount} ${if (pwc.gameCount == 1) "game" else "games"}")
                    append(" • ${options.installedCount}/${options.totalCount} installed")
                    if (overrideItem != null) append(" • Custom Override")
                }
                PlatformEmulatorRowModel(
                    pwc = pwc,
                    options = options,
                    badgeLabel = badgeLabel,
                    subtitleText = subtitleText,
                    hasExplicitOverride = overrideItem != null
                )
            }
    }

    // Slot 0 = Search bar; slots 1..rowModels.size = platform rows
    val totalFocusCount = 1 + rowModels.size
    val safeFocusIdx = coord.focusedSettingsItemIndex.coerceIn(0, (totalFocusCount - 1).coerceAtLeast(0))
    val isPickerOpen = pickingPlatform != null
    val effectiveModalActive = modalOverlayActive || isPickerOpen

    LaunchedEffect(isActivePane, totalFocusCount) {
        if (isActivePane) {
            actions.onSetSettingsDetailItemCount(totalFocusCount)
        }
    }

    val currentMeta = remember(isActivePane, coord.settingsDetailFocused, safeFocusIdx, rowModels, searchQuery, effectiveModalActive) {
        if (!isActivePane || !coord.settingsDetailFocused || effectiveModalActive) {
            null
        } else if (safeFocusIdx == 0) {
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
            rowModels.getOrNull(safeFocusIdx - 1)?.let { row ->
                FocusedSettingsItemMeta(
                    key = "emu_sel_${row.pwc.platform.id}",
                    title = "${row.pwc.platform.displayName} Emulator",
                    description = "Press ${glyphs.confirm} to open the grouped emulator selector (${row.options.installedCount} installed, ${row.options.totalCount} total).",
                    currentValue = row.badgeLabel,
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Choose Emulator",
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
        if (isActivePane && coord.settingsDetailFocused && safeFocusIdx >= 1) {
            lazyListState.smartCenterScrollToItem(safeFocusIdx - 1)
        }
    }

    val currentIsActive by rememberUpdatedState(isActivePane)
    val currentEffectiveModal by rememberUpdatedState(effectiveModalActive)
    val currentSafeFocus by rememberUpdatedState(safeFocusIdx)
    val currentRows by rememberUpdatedState(rowModels)
    val currentScope by rememberUpdatedState(scope)
    val currentJumpDelta by rememberUpdatedState(coord.settingsJumpDelta)

    var handledActivateNonce by remember { mutableIntStateOf(coord.settingsActivateNonce) }
    LaunchedEffect(coord.settingsActivateNonce) {
        if (coord.settingsActivateNonce > handledActivateNonce) {
            handledActivateNonce = coord.settingsActivateNonce
            if (currentIsActive && !currentEffectiveModal) {
                if (currentSafeFocus == 0) {
                    actions.onBeginTextEdit("settings_plat_emu_search")
                } else {
                    currentRows.getOrNull(currentSafeFocus - 1)?.let { row ->
                        pickingPlatform = row.pwc.platform
                    }
                }
            }
        }
    }

    var handledSecondaryNonce by remember { mutableIntStateOf(coord.settingsSecondaryNonce) }
    LaunchedEffect(coord.settingsSecondaryNonce) {
        if (coord.settingsSecondaryNonce > handledSecondaryNonce) {
            handledSecondaryNonce = coord.settingsSecondaryNonce
            if (currentIsActive && !currentEffectiveModal && currentSafeFocus >= 1) {
                currentRows.getOrNull(currentSafeFocus - 1)?.let { row ->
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

        ControllerSearchBar(
            fieldId = "settings_plat_emu_search",
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            placeholder = "Search ${scope.label} (${rowModels.size})...",
            activeTextEditId = coord.activeTextEditId,
            onBeginEdit = actions.onBeginTextEdit,
            onEndEdit = actions.onEndTextEdit,
            isFocused = isActivePane && isControllerMode && coord.settingsDetailFocused && !effectiveModalActive && safeFocusIdx == 0,
            buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
            onTouchInput = actions.onTouchInput,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp)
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
                items(rowModels, key = { it.pwc.platform.id }) { row ->
                    val p = row.pwc.platform
                    val itemSlot = rowModels.indexOf(row) + 1
                    val isFocused = isActivePane && isControllerMode && coord.settingsDetailFocused && !effectiveModalActive && safeFocusIdx == itemSlot
                    ConsoleActionRow(
                        title = "${p.displayName} (${p.shortName})",
                        subtitle = row.subtitleText,
                        valueBadge = row.badgeLabel,
                        icon = if (row.hasExplicitOverride) Icons.Rounded.SportsEsports else Icons.Rounded.AutoAwesome,
                        isFocused = isFocused,
                        accent = accent,
                        actionBadgeLabel = "${glyphs.confirm} Choose",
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
        val options = remember(latestPlatform.id, uiState.customEmulators, uiState.installedPackages) {
            buildGroupedEmulatorOptions(
                platformId = latestPlatform.id,
                customEmulators = uiState.customEmulators,
                installedPackages = uiState.installedPackages,
                platformDefaultId = null,
                autoTitle = "Auto (Best Installed)"
            )
        }
        EmulatorPickerOverlay(
            title = latestPlatform.displayName,
            subtitle = "Default Emulator",
            options = options,
            selectedEmulatorId = latestPlatform.defaultEmulatorId,
            isControllerMode = isControllerMode,
            buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
            modalKey = "settings_emulator_picker",
            modalActionNonce = coord.overlayModalActionNonce,
            modalLastAction = coord.overlayModalLastAction,
            onSetActiveOverlayModal = actions.onSetActiveOverlayModal,
            onTouchInput = actions.onTouchInput,
            onSelect = { chosenId ->
                actions.onSetPlatformDefaultEmulator(latestPlatform.id, chosenId)
            },
            onDismiss = { pickingPlatform = null }
        )
    }
}
