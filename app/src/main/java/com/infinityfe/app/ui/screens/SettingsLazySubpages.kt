package com.infinityfe.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.infinityfe.app.diagnostics.LogCategory
import com.infinityfe.app.diagnostics.LogLevel
import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.ui.components.ConsoleActionRow
import com.infinityfe.app.ui.components.ConsoleScrollIndicatorsBox
import com.infinityfe.app.ui.components.ConsoleSettingsSectionHeader
import com.infinityfe.app.ui.components.ConsoleStepperRow
import com.infinityfe.app.ui.components.ControllerSearchBar
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.theme.neonAmbientBackdrop
import com.infinityfe.app.ui.theme.smartCenterScrollToItem
import com.infinityfe.app.ui.viewmodel.AppFolderInfo
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private sealed class LazyDetailEntry(
    val id: String,
    val meta: FocusedSettingsItemMeta?,
    val onActivate: () -> Unit = {},
    val onStep: ((Int) -> Unit)? = null,
    val onSecondary: (() -> Unit)? = null,
    val onOptions: (() -> Unit)? = null
) {
    class AboutOverviewCard(id: String) : LazyDetailEntry(id, null)

    class Header(id: String, val title: String, val subtitle: String? = null) : LazyDetailEntry(id, null)

    class Search(
        id: String,
        val fieldId: String,
        val query: String,
        val placeholder: String,
        val onQueryChange: (String) -> Unit,
        meta: FocusedSettingsItemMeta,
        onActivate: () -> Unit
    ) : LazyDetailEntry(id, meta, onActivate)

    class Stepper(
        id: String,
        val title: String,
        val value: String,
        val subtitle: String? = null,
        val secondaryBadge: String? = null,
        meta: FocusedSettingsItemMeta,
        onStep: (Int) -> Unit,
        onSecondary: (() -> Unit)? = null
    ) : LazyDetailEntry(id, meta, onActivate = { onStep(1) }, onStep = onStep, onSecondary = onSecondary)

    class Action(
        id: String,
        val title: String,
        val subtitle: String? = null,
        val valueBadge: String? = null,
        val secondaryBadge: String? = null,
        val isDestructive: Boolean = false,
        val enabled: Boolean = true,
        val iconKind: String = "default",
        val badgeText: String? = null,
        meta: FocusedSettingsItemMeta,
        onActivate: () -> Unit,
        onSecondary: (() -> Unit)? = null,
        onOptions: (() -> Unit)? = null
    ) : LazyDetailEntry(id, meta, onActivate, null, onSecondary, onOptions)

    class Info(
        id: String,
        val text: String,
        val color: Color = InfinityColors.TextMuted
    ) : LazyDetailEntry(id, null)
}

@Composable
internal fun SettingsLazyDetailSubcategory(
    subcategory: SettingsSubcategory,
    uiState: InfinityUiState,
    actions: SettingsActions,
    isActivePane: Boolean,
    modalOverlayActive: Boolean,
    @Suppress("UNUSED_PARAMETER") onShowCreateFolder: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onEditFolder: (AppFolderInfo) -> Unit,
    @Suppress("UNUSED_PARAMETER") onPickFolderApps: (Long) -> Unit,
    @Suppress("UNUSED_PARAMETER") onShowRowOptions: (RowOptionsState) -> Unit,
    modifier: Modifier = Modifier,
    onRequestConfirm: (SettingsConfirmRequest) -> Unit = {}
) {
    val accent = LocalAccentColor.current
    val coord = uiState.coordinator
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER
    val glyphs = buttonGlyphsFor(uiState.settings.resolvedGlyphGeneration)
    val lazyListState = rememberLazyListState()

    var logQuery by remember(subcategory) { mutableStateOf("") }
    var logFilter by remember(subcategory) { mutableStateOf<LogCategory?>(null) }
    var expandedLogId by remember(subcategory) { mutableStateOf<String?>(null) }

    val timeFormatter = remember {
        DateTimeFormatter.ofPattern("MM-dd HH:mm:ss").withZone(ZoneId.systemDefault())
    }

    val entries: List<LazyDetailEntry> = remember(
        subcategory,
        uiState.diagnosticLogs,
        logQuery,
        logFilter,
        expandedLogId,
        glyphs
    ) {
        when (subcategory) {
            SettingsSubcategory.ABOUT_OVERVIEW -> {
                val cats: List<LogCategory?> = listOf(null) + LogCategory.entries
                val q = logQuery.trim()
                val filteredLogs = uiState.diagnosticLogs.filter { entry ->
                    val matchesCat = logFilter == null || entry.category == logFilter
                    val matchesQuery = q.isEmpty() ||
                        entry.message.contains(q, ignoreCase = true) ||
                        entry.tag.contains(q, ignoreCase = true) ||
                        entry.details.contains(q, ignoreCase = true)
                    matchesCat && matchesQuery
                }.take(80)

                buildList {
                    add(LazyDetailEntry.AboutOverviewCard("about_overview_card"))
                    add(
                        LazyDetailEntry.Header(
                            id = "about_actions_header",
                            title = "Logs & Safe Backup",
                            subtitle = "Save a password-free help report, export a portable settings backup, or inspect recent activity"
                        )
                    )
                    add(
                        LazyDetailEntry.Action(
                            id = "diag_export",
                            title = "Save Safe Help Report (.txt)",
                            subtitle = "${uiState.diagnosticLogs.size} / 250 recent notes (all passwords & tokens scrubbed)",
                            iconKind = "export",
                            badgeText = "${glyphs.confirm} Save",
                            meta = FocusedSettingsItemMeta(
                                key = "diag_export",
                                title = "Save Safe Help Report (.txt)",
                                description = "Saves a password-free diagnostic report with launch, scan, and sync logs.",
                                currentValue = "${uiState.diagnosticLogs.size} notes",
                                kind = SettingsControlKind.ACTION,
                                confirmLabel = "Save"
                            ),
                            onActivate = actions.onExportDiagnosticsLog
                        )
                    )
                    add(
                        LazyDetailEntry.Action(
                            id = "about_export_backup",
                            title = "Save Settings Backup",
                            subtitle = "Export your settings, game lists, favorites, playtime, and dock shortcuts",
                            iconKind = "backup",
                            badgeText = "${glyphs.confirm} Backup",
                            meta = FocusedSettingsItemMeta(
                                key = "about_export_backup",
                                title = "Save Settings Backup",
                                description = "Saves your settings, game lists, and custom picks into a portable backup file (passwords excluded).",
                                currentValue = "Portable File",
                                kind = SettingsControlKind.ACTION,
                                confirmLabel = "Save"
                            ),
                            onActivate = actions.onExportBackup
                        )
                    )
                    if (uiState.diagnosticLogs.isNotEmpty()) {
                        add(
                            LazyDetailEntry.Action(
                                id = "diag_clear",
                                title = "Clear Activity Logs",
                                subtitle = "Remove all ${uiState.diagnosticLogs.size} saved crash, launch, and sync notes",
                                isDestructive = true,
                                iconKind = "delete",
                                badgeText = "${glyphs.confirm} Clear",
                                meta = FocusedSettingsItemMeta(
                                    key = "diag_clear",
                                    title = "Clear Activity Logs",
                                    description = "Erases saved crash, launch, and sync notes.",
                                    currentValue = "${uiState.diagnosticLogs.size} notes",
                                    kind = SettingsControlKind.ACTION,
                                    confirmLabel = "Clear"
                                ),
                                onActivate = {
                                    onRequestConfirm(
                                        SettingsConfirmRequest(
                                            title = "Clear Activity Logs",
                                            message = "Remove all ${uiState.diagnosticLogs.size} saved crash, launch, folder check, and sync notes?",
                                            confirmLabel = "Clear Logs",
                                            isDestructive = true,
                                            onConfirm = actions.onClearDiagnosticLogs
                                        )
                                    )
                                }
                            )
                        )
                    }
                    add(
                        LazyDetailEntry.Search(
                            id = "about_logs_search",
                            fieldId = "settings_about_logs_search",
                            query = logQuery,
                            placeholder = "Search activity logs...",
                            onQueryChange = { logQuery = it },
                            meta = FocusedSettingsItemMeta(
                                key = "about_logs_search",
                                title = "Search Activity Logs",
                                description = "Press ${glyphs.confirm} to filter saved activity notes by message or area.",
                                currentValue = logQuery.ifBlank { "All" },
                                kind = SettingsControlKind.TEXT_FIELD,
                                confirmLabel = "Keyboard",
                                fieldId = "settings_about_logs_search"
                            ),
                            onActivate = { actions.onBeginTextEdit("settings_about_logs_search") }
                        )
                    )
                    add(
                        LazyDetailEntry.Stepper(
                            id = "diag_filter_stepper",
                            title = "Filter by Area",
                            value = logFilter?.displayName ?: "All (${uiState.diagnosticLogs.size})",
                            subtitle = "Left/Right or L1/R1 switches Crashes, Launches, Folder Checks, RomM, RetroAchievements & Downloads",
                            meta = FocusedSettingsItemMeta(
                                key = "diag_filter_stepper",
                                title = "Filter Activity Notes",
                                description = "Switches between all notes and one specific area.",
                                currentValue = logFilter?.displayName ?: "All Notes",
                                kind = SettingsControlKind.STEPPER,
                                confirmLabel = "Next Filter"
                            ),
                            onStep = { delta ->
                                val curIdx = cats.indexOf(logFilter).let { if (it >= 0) it else 0 }
                                logFilter = cats[(curIdx + delta).mod(cats.size)]
                            }
                        )
                    )
                    if (filteredLogs.isEmpty()) {
                        add(LazyDetailEntry.Info("diag_empty", "No activity notes saved for this filter yet."))
                    } else {
                        filteredLogs.forEach { entry ->
                            val isExp = expandedLogId == entry.id
                            val timeText = timeFormatter.format(Instant.ofEpochMilli(entry.timestampMs))
                            val subtitle = if (isExp && entry.details.isNotBlank()) {
                                "${entry.message}\n${entry.details}"
                            } else if (entry.details.isNotBlank()) {
                                "${entry.message} (${glyphs.confirm}: expand details)"
                            } else {
                                entry.message
                            }
                            add(
                                LazyDetailEntry.Action(
                                    id = "diag_entry_${entry.id}",
                                    title = "[${entry.level.name}] ${entry.category.displayName} • ${entry.tag}",
                                    subtitle = subtitle,
                                    valueBadge = timeText,
                                    isDestructive = entry.level == LogLevel.ERROR,
                                    iconKind = "info",
                                    badgeText = if (entry.details.isNotBlank()) "${glyphs.confirm} ${if (isExp) "Collapse" else "Details"}" else "${glyphs.confirm} View",
                                    meta = FocusedSettingsItemMeta(
                                        key = "diag_entry_${entry.id}",
                                        title = "${entry.category.displayName} • ${entry.tag}",
                                        description = if (entry.details.isNotBlank()) "${entry.message}\n\n${entry.details}" else entry.message,
                                        currentValue = "${entry.level.name} • $timeText",
                                        kind = SettingsControlKind.ACTION,
                                        confirmLabel = if (entry.details.isNotBlank()) (if (isExp) "Collapse" else "Expand") else null
                                    ),
                                    onActivate = {
                                        if (entry.details.isNotBlank()) {
                                            expandedLogId = if (isExp) null else entry.id
                                        }
                                    }
                                )
                            )
                        }
                    }
                }
            }

            else -> emptyList()
        }
    }

    val focusableEntries = remember(entries) {
        entries.filter {
            it !is LazyDetailEntry.Header &&
                it !is LazyDetailEntry.Info &&
                it !is LazyDetailEntry.AboutOverviewCard
        }
    }
    val focusedEntry = focusableEntries.getOrNull(
        coord.focusedSettingsItemIndex.coerceIn(0, (focusableEntries.size - 1).coerceAtLeast(0))
    )

    LaunchedEffect(isActivePane, subcategory, focusableEntries.size) {
        if (isActivePane) {
            actions.onSetSettingsDetailItemCount(focusableEntries.size)
        }
    }

    val currentLazyMeta = if (isActivePane && coord.settingsDetailFocused && !modalOverlayActive) {
        focusedEntry?.meta
    } else {
        null
    }
    LaunchedEffect(isActivePane, coord.settingsDetailFocused, coord.focusedSettingsItemIndex, currentLazyMeta, modalOverlayActive) {
        if (isActivePane) {
            actions.onUpdateFocusedSettingsMeta(currentLazyMeta)
        }
    }

    val deduplicatedEntries = remember(entries) { entries.distinctBy { it.id } }

    val currentIsActivePane by rememberUpdatedState(isActivePane)
    val currentFocusedEntry by rememberUpdatedState(focusedEntry)
    val currentModalOverlayActive by rememberUpdatedState(modalOverlayActive)
    val currentStepDelta by rememberUpdatedState(coord.settingsStepDelta)
    val currentJumpDelta by rememberUpdatedState(coord.settingsJumpDelta)
    val currentLogFilter by rememberUpdatedState(logFilter)

    var handledActivateNonce by remember { mutableIntStateOf(coord.settingsActivateNonce) }
    LaunchedEffect(coord.settingsActivateNonce) {
        if (coord.settingsActivateNonce > handledActivateNonce) {
            handledActivateNonce = coord.settingsActivateNonce
            if (currentIsActivePane && !currentModalOverlayActive) currentFocusedEntry?.onActivate?.invoke()
        }
    }

    var handledStepNonce by remember { mutableIntStateOf(coord.settingsStepNonce) }
    LaunchedEffect(coord.settingsStepNonce) {
        if (coord.settingsStepNonce > handledStepNonce) {
            handledStepNonce = coord.settingsStepNonce
            if (currentIsActivePane && !currentModalOverlayActive) currentFocusedEntry?.onStep?.invoke(currentStepDelta)
        }
    }

    var handledSecondaryNonce by remember { mutableIntStateOf(coord.settingsSecondaryNonce) }
    LaunchedEffect(coord.settingsSecondaryNonce) {
        if (coord.settingsSecondaryNonce > handledSecondaryNonce) {
            handledSecondaryNonce = coord.settingsSecondaryNonce
            if (currentIsActivePane && !currentModalOverlayActive) currentFocusedEntry?.onSecondary?.invoke()
        }
    }

    var handledOptionsNonce by remember { mutableIntStateOf(coord.settingsOptionsNonce) }
    LaunchedEffect(coord.settingsOptionsNonce) {
        if (coord.settingsOptionsNonce > handledOptionsNonce) {
            handledOptionsNonce = coord.settingsOptionsNonce
            if (currentIsActivePane && !currentModalOverlayActive) currentFocusedEntry?.onOptions?.invoke()
        }
    }

    var handledJumpNonce by remember { mutableIntStateOf(coord.settingsJumpNonce) }
    LaunchedEffect(coord.settingsJumpNonce) {
        if (coord.settingsJumpNonce > handledJumpNonce) {
            handledJumpNonce = coord.settingsJumpNonce
            if (currentIsActivePane && !currentModalOverlayActive && subcategory == SettingsSubcategory.ABOUT_OVERVIEW) {
                val cats: List<LogCategory?> = listOf(null) + LogCategory.entries
                val idx = cats.indexOf(currentLogFilter).let { if (it >= 0) it else 0 }
                logFilter = cats[(idx + currentJumpDelta).mod(cats.size)]
            }
        }
    }

    DisposableEffect(subcategory, isActivePane) {
        onDispose {
            if (isActivePane) {
                actions.onUpdateSettingsGridPositions(null)
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .neonAmbientBackdrop(accent)
    ) {
        val isTwoColumn = maxWidth >= 600.dp

        val visualRows: List<List<LazyDetailEntry>> = remember(deduplicatedEntries, isTwoColumn) {
            if (!isTwoColumn) {
                deduplicatedEntries.map { listOf(it) }
            } else {
                buildList {
                    var i = 0
                    while (i < deduplicatedEntries.size) {
                        val e = deduplicatedEntries[i]
                        val pairable = e is LazyDetailEntry.Action || e is LazyDetailEntry.Stepper
                        val next = deduplicatedEntries.getOrNull(i + 1)
                        if (pairable && (next is LazyDetailEntry.Action || next is LazyDetailEntry.Stepper)) {
                            add(listOf(e, next))
                            i += 2
                        } else {
                            add(listOf(e))
                            i += 1
                        }
                    }
                }
            }
        }

        val gridPositions: Map<Int, Pair<Int, Int>>? = remember(visualRows, isTwoColumn) {
            if (!isTwoColumn) {
                null
            } else {
                val map = LinkedHashMap<Int, Pair<Int, Int>>()
                var focusIdx = 0
                var gridRow = 0
                visualRows.forEach { rowItems ->
                    val focusablesInRow = rowItems.filter {
                        it !is LazyDetailEntry.Header &&
                            it !is LazyDetailEntry.Info &&
                            it !is LazyDetailEntry.AboutOverviewCard
                    }
                    if (focusablesInRow.isNotEmpty()) {
                        focusablesInRow.forEachIndexed { col, _ ->
                            map[focusIdx + col] = Pair(gridRow, col)
                        }
                        focusIdx += focusablesInRow.size
                        gridRow += 1
                    }
                }
                map.takeIf { it.isNotEmpty() }
            }
        }

        LaunchedEffect(isActivePane, subcategory, gridPositions) {
            if (isActivePane) {
                actions.onUpdateSettingsGridPositions(gridPositions)
            }
        }

        LaunchedEffect(isActivePane, coord.settingsDetailFocused, focusedEntry?.id, visualRows.size) {
            if (isActivePane && coord.settingsDetailFocused && focusedEntry != null) {
                val rowIdx = visualRows.indexOfFirst { row -> row.any { it.id == focusedEntry.id } }
                if (rowIdx >= 0) {
                    if (coord.focusedSettingsItemIndex == 0 && deduplicatedEntries.firstOrNull() is LazyDetailEntry.AboutOverviewCard) {
                        lazyListState.scrollToItem(0)
                    } else {
                        lazyListState.smartCenterScrollToItem(rowIdx)
                    }
                }
            }
        }

        CompositionLocalProvider(LocalSettingsTwoColumnMode provides isTwoColumn) {
            ConsoleScrollIndicatorsBox(
                listState = lazyListState,
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(
                    state = lazyListState,
                    contentPadding = PaddingValues(
                        start = UiTokens.SettingsListHorizontalPadding,
                        end = UiTokens.SettingsListHorizontalPadding,
                        top = UiTokens.SettingsListVerticalPadding,
                        bottom = 26.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(UiTokens.SettingsItemSpacing),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(
                        items = visualRows,
                        key = { _, row -> "detail_row_${row.joinToString("_") { it.id }}" },
                        contentType = { _, row -> if (row.size == 2) "pair" else row.first().javaClass.simpleName }
                    ) { _, rowItems ->
                        if (rowItems.size == 2) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEach { entry ->
                                    val isFocused = isActivePane && isControllerMode && coord.settingsDetailFocused && !modalOverlayActive && focusedEntry?.id == entry.id
                                    LazyDetailEntryItem(
                                        entry = entry,
                                        isFocused = isFocused,
                                        uiState = uiState,
                                        actions = actions,
                                        accent = accent,
                                        glyphs = glyphs,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        } else {
                            val entry = rowItems.first()
                            val isFocused = isActivePane && isControllerMode && coord.settingsDetailFocused && !modalOverlayActive && focusedEntry?.id == entry.id
                            LazyDetailEntryItem(
                                entry = entry,
                                isFocused = isFocused,
                                uiState = uiState,
                                actions = actions,
                                accent = accent,
                                glyphs = glyphs,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LazyDetailEntryItem(
    entry: LazyDetailEntry,
    isFocused: Boolean,
    uiState: InfinityUiState,
    actions: SettingsActions,
    accent: Color,
    glyphs: com.infinityfe.app.ui.input.ButtonGlyphLabels,
    modifier: Modifier = Modifier
) {
    val coord = uiState.coordinator
    when (entry) {
        is LazyDetailEntry.AboutOverviewCard -> {
            AboutOverviewSummaryCard(
                uiState = uiState,
                accent = accent,
                modifier = modifier
            )
        }
        is LazyDetailEntry.Header -> {
            ConsoleSettingsSectionHeader(
                title = entry.title,
                subtitle = entry.subtitle,
                modifier = modifier
            )
        }
        is LazyDetailEntry.Info -> {
            Text(
                text = entry.text,
                style = MaterialTheme.typography.bodyMedium,
                color = entry.color,
                modifier = modifier.padding(vertical = 6.dp)
            )
        }
        is LazyDetailEntry.Search -> {
            ControllerSearchBar(
                fieldId = entry.fieldId,
                query = entry.query,
                onQueryChange = entry.onQueryChange,
                placeholder = entry.placeholder,
                activeTextEditId = coord.activeTextEditId,
                onBeginEdit = actions.onBeginTextEdit,
                onEndEdit = actions.onEndTextEdit,
                isFocused = isFocused,
                buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                onTouchInput = actions.onTouchInput,
                modifier = modifier.fillMaxWidth()
            )
        }
        is LazyDetailEntry.Stepper -> {
            ConsoleStepperRow(
                title = entry.title,
                currentValue = entry.value,
                subtitle = entry.subtitle,
                isFocused = isFocused,
                accent = accent,
                secondaryBadgeLabel = entry.secondaryBadge,
                bringIntoViewOnFocus = false,
                onStep = { delta ->
                    actions.onTouchInput()
                    entry.onStep?.invoke(delta)
                },
                modifier = modifier
            )
        }
        is LazyDetailEntry.Action -> {
            val iconVec = when (entry.iconKind) {
                "export" -> Icons.Rounded.Description
                "backup" -> Icons.Rounded.Upload
                "delete" -> Icons.Rounded.Delete
                "info" -> Icons.Rounded.Info
                else -> null
            }
            ConsoleActionRow(
                title = entry.title,
                subtitle = entry.subtitle,
                valueBadge = entry.valueBadge,
                icon = iconVec,
                isFocused = isFocused,
                enabled = entry.enabled,
                isDestructive = entry.isDestructive,
                accent = accent,
                actionBadgeLabel = entry.badgeText ?: "${glyphs.confirm} Open",
                secondaryBadgeLabel = entry.secondaryBadge,
                bringIntoViewOnFocus = false,
                onClick = {
                    actions.onTouchInput()
                    entry.onActivate()
                },
                modifier = modifier
            )
        }
    }
}
