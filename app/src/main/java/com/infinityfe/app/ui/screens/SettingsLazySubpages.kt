package com.infinityfe.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SportsEsports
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.infinityfe.app.diagnostics.LogCategory
import com.infinityfe.app.diagnostics.LogLevel
import com.infinityfe.app.display.ConsoleCategory
import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.emulator.formatReadableStoragePath
import com.infinityfe.app.ui.components.ConsoleActionRow
import com.infinityfe.app.ui.components.ConsoleOptionItem
import com.infinityfe.app.ui.components.ConsoleScrollIndicatorsBox
import com.infinityfe.app.ui.components.ConsoleSettingsSectionHeader
import com.infinityfe.app.ui.components.ConsoleStepperRow
import com.infinityfe.app.ui.components.ControllerSearchBar
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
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

internal enum class InstalledAppScopeFilter(val label: String) {
    ALL("All Installed Apps"),
    GAMES_PINNED("Detected & Pinned Games"),
    HIDDEN("Hidden Apps")
}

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
        val folderAccentHex: String? = null,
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

internal sealed class PlatformScopeFilter(val label: String, val shortLabel: String) {
    data object Populated : PlatformScopeFilter("Consoles with Games", "With Games")
    data class Category(val cat: ConsoleCategory) : PlatformScopeFilter(cat.displayName, cat.displayName)
    data object All : PlatformScopeFilter("All 85 Consoles", "All 85")

    companion object {
        val ordered: List<PlatformScopeFilter> = listOf(Populated) +
            ConsoleCategory.entries.map(::Category) +
            listOf(All)
    }
}

@Composable
internal fun SettingsLazyDetailSubcategory(
    subcategory: SettingsSubcategory,
    uiState: InfinityUiState,
    actions: SettingsActions,
    isActivePane: Boolean,
    modalOverlayActive: Boolean,
    onShowCreateFolder: () -> Unit,
    onEditFolder: (AppFolderInfo) -> Unit,
    onPickFolderApps: (Long) -> Unit,
    onShowRowOptions: (RowOptionsState) -> Unit,
    modifier: Modifier = Modifier,
    onRequestConfirm: (SettingsConfirmRequest) -> Unit = {}
) {
    val accent = LocalAccentColor.current
    val coord = uiState.coordinator
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER
    val glyphs = buttonGlyphsFor(uiState.settings.resolvedGlyphGeneration)
    val lazyListState = rememberLazyListState()

    val hasAnyPopulated = remember(uiState.platforms) { uiState.platforms.any { it.gameCount > 0 } }
    var platformQuery by remember(subcategory) { mutableStateOf("") }
    var platformScope by remember(subcategory) {
        mutableStateOf<PlatformScopeFilter>(
            if (hasAnyPopulated) PlatformScopeFilter.Populated else PlatformScopeFilter.All
        )
    }
    var logQuery by remember(subcategory) { mutableStateOf("") }
    var logFilter by remember(subcategory) { mutableStateOf<LogCategory?>(null) }
    var expandedLogId by remember(subcategory) { mutableStateOf<String?>(null) }
    var appQuery by remember(subcategory) { mutableStateOf("") }
    var appScope by remember(subcategory) { mutableStateOf(InstalledAppScopeFilter.ALL) }

    val timeFormatter = remember {
        DateTimeFormatter.ofPattern("MM-dd HH:mm:ss").withZone(ZoneId.systemDefault())
    }

    val entries: List<LazyDetailEntry> = remember(
        subcategory,
        uiState.platforms,
        uiState.diagnosticLogs,
        uiState.androidApps,
        uiState.appFolders,
        platformQuery,
        platformScope,
        logQuery,
        logFilter,
        expandedLogId,
        appQuery,
        appScope,
        glyphs
    ) {
        when (subcategory) {
            SettingsSubcategory.PLATFORM_FOLDERS -> {
                val scopes = PlatformScopeFilter.ordered
                val q = platformQuery.trim()
                val filteredPlatforms = uiState.platforms.filter { pwc ->
                    val matchesScope = when (val s = platformScope) {
                        PlatformScopeFilter.Populated -> pwc.gameCount > 0
                        PlatformScopeFilter.All -> true
                        is PlatformScopeFilter.Category -> ConsoleCategory.categoryForPlatform(pwc.platform.id) == s.cat
                    }
                    val matchesSearch = q.isEmpty() ||
                        pwc.platform.displayName.contains(q, ignoreCase = true) ||
                        pwc.platform.id.contains(q, ignoreCase = true) ||
                        pwc.platform.folderNamesCsv.contains(q, ignoreCase = true)
                    matchesScope && matchesSearch
                }
                buildList {
                    add(
                        LazyDetailEntry.Search(
                            id = "plat_folder_search",
                            fieldId = "settings_plat_folder_search",
                            query = platformQuery,
                            placeholder = "Filter consoles (${filteredPlatforms.size})...",
                            onQueryChange = { platformQuery = it },
                            meta = FocusedSettingsItemMeta(
                                key = "plat_folder_search",
                                title = "Filter Consoles",
                                description = "Press ${glyphs.confirm} to filter consoles by name or folder name.",
                                currentValue = platformQuery.ifBlank { "All" },
                                kind = SettingsControlKind.TEXT_FIELD,
                                confirmLabel = "Keyboard",
                                fieldId = "settings_plat_folder_search"
                            ),
                            onActivate = { actions.onBeginTextEdit("settings_plat_folder_search") }
                        )
                    )
                    add(
                        LazyDetailEntry.Stepper(
                            id = "plat_folder_scope",
                            title = "Console Filter",
                            value = platformScope.label,
                            subtitle = "Left/Right or L1/R1 switches Consoles with Games, Categories, or All 85 Consoles",
                            meta = FocusedSettingsItemMeta(
                                key = "plat_folder_scope",
                                title = "Console Filter",
                                description = "Switch between consoles that have games, console categories, or All 85 Consoles.",
                                currentValue = platformScope.label,
                                kind = SettingsControlKind.STEPPER,
                                confirmLabel = "Next Filter"
                            ),
                            onStep = { delta ->
                                val idx = scopes.indexOf(platformScope).coerceAtLeast(0)
                                platformScope = scopes[(idx + delta).mod(scopes.size)]
                            }
                        )
                    )
                    if (filteredPlatforms.isEmpty()) {
                        add(
                            LazyDetailEntry.Info(
                                id = "plat_folder_empty",
                                text = "No consoles match the current filter. Press L1/R1 to view All 85 Consoles."
                            )
                        )
                    } else {
                        filteredPlatforms.forEach { pwc ->
                            val p = pwc.platform
                            val hasCustom = p.customFolderPath != null || p.customTreeUri != null
                            val subText = if (hasCustom) {
                                formatReadableStoragePath(p.customFolderPath, p.customTreeUri, "Custom Folder")
                            } else {
                                "Standard folder: ${p.primaryEsdeFolder()} • Also checks: ${p.folderNamesCsv}"
                            }
                            add(
                                LazyDetailEntry.Action(
                                    id = "plat_folder_${p.id}",
                                    title = "${p.displayName} (${pwc.gameCount})",
                                    subtitle = subText,
                                    valueBadge = if (hasCustom) "Custom" else "Standard",
                                    secondaryBadge = if (hasCustom) "${glyphs.favorite} Reset" else null,
                                    iconKind = "folder",
                                    badgeText = "${glyphs.confirm} Pick",
                                    meta = FocusedSettingsItemMeta(
                                        key = "plat_folder_${p.id}",
                                        title = p.displayName,
                                        description = subText,
                                        currentValue = if (hasCustom) "Custom Folder" else p.primaryEsdeFolder(),
                                        kind = SettingsControlKind.ACTION,
                                        confirmLabel = "Pick Folder",
                                        secondaryLabel = if (hasCustom) "Reset Default" else null
                                    ),
                                    onActivate = { actions.onPickPlatformFolder(p.id) },
                                    onSecondary = if (hasCustom) {
                                        { actions.onClearPlatformFolder(p.id) }
                                    } else null
                                )
                            )
                        }
                    }
                }
            }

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
                            subtitle = "Save a password-free help report, export a settings backup, or inspect recent activity"
                        )
                    )
                    add(
                        LazyDetailEntry.Action(
                            id = "diag_export",
                            title = "Save Safe Help Report (.txt)",
                            subtitle = "${uiState.diagnosticLogs.size} / 250 recent notes (all passwords removed)",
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
                            subtitle = "Export your settings, game lists, favorites, and dock shortcuts",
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

            SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS -> {
                val q = appQuery.trim()
                val appScopes = InstalledAppScopeFilter.entries
                val filteredApps = uiState.androidApps.filter { app ->
                    val matchesScope = when (appScope) {
                        InstalledAppScopeFilter.ALL -> true
                        InstalledAppScopeFilter.GAMES_PINNED -> app.isAutoDetectedGame || app.isPinnedGame
                        InstalledAppScopeFilter.HIDDEN -> app.isHidden
                    }
                    val matchesQuery = q.isEmpty() ||
                        app.label.contains(q, ignoreCase = true) ||
                        app.packageName.contains(q, ignoreCase = true)
                    matchesScope && matchesQuery
                }
                buildList {
                    add(
                        LazyDetailEntry.Header(
                            id = "android_folders_header",
                            title = "Custom Console Menu Folders",
                            subtitle = "Folders appear on the Local Library console menu once 1+ app is added."
                        )
                    )
                    add(
                        LazyDetailEntry.Action(
                            id = "android_create_folder",
                            title = "Create Console Menu Folder",
                            subtitle = "Group favorite Android apps cleanly into a custom carousel tile",
                            iconKind = "add",
                            badgeText = "${glyphs.confirm} Create",
                            meta = FocusedSettingsItemMeta(
                                key = "android_create_folder",
                                title = "Create Custom Folder",
                                description = "Opens the folder creator to pick a folder name and highlight color.",
                                currentValue = "${uiState.appFolders.size} folders",
                                kind = SettingsControlKind.ACTION,
                                confirmLabel = "Create"
                            ),
                            onActivate = onShowCreateFolder
                        )
                    )
                    if (uiState.appFolders.isEmpty()) {
                        add(LazyDetailEntry.Info("android_folders_empty", "No custom folders created yet."))
                    } else {
                        uiState.appFolders.forEach { folderInfo ->
                            val f = folderInfo.entity
                            val openFolderOptions = {
                                onShowRowOptions(
                                    RowOptionsState(
                                        title = f.name,
                                        subtitle = "${folderInfo.visibleAppCount} apps in folder",
                                        options = listOf(
                                            ConsoleOptionItem("apps", "Manage Folder Apps", "Add or remove apps in ${f.name}"),
                                            ConsoleOptionItem("rename", "Rename & Color", "Change folder name or accent swatch"),
                                            ConsoleOptionItem("delete", "Delete Folder", "Remove ${f.name}", isDestructive = true),
                                            ConsoleOptionItem("cancel", "Close")
                                        ),
                                        onSelect = { opt ->
                                            when (opt.id) {
                                                "apps" -> onPickFolderApps(f.id)
                                                "rename" -> onEditFolder(folderInfo)
                                                "delete" -> onRequestConfirm(
                                                    SettingsConfirmRequest(
                                                        title = "Delete Folder",
                                                        message = "Delete custom console folder \"${f.name}\"? Installed apps stay on your device.",
                                                        confirmLabel = "Delete",
                                                        isDestructive = true,
                                                        onConfirm = { actions.onDeleteAppFolder(f.id) }
                                                    )
                                                )
                                            }
                                        }
                                    )
                                )
                            }
                            add(
                                LazyDetailEntry.Action(
                                    id = "android_folder_${f.id}",
                                    title = f.name,
                                    subtitle = if (folderInfo.visibleAppCount == 0) {
                                        "0 apps (add 1+ app to show on console menu)"
                                    } else {
                                        "${folderInfo.visibleAppCount} ${if (folderInfo.visibleAppCount == 1) "app" else "apps"}"
                                    },
                                    valueBadge = "Folder",
                                    secondaryBadge = "${glyphs.favorite} Edit",
                                    iconKind = "folder_color",
                                    folderAccentHex = f.accentHex,
                                    badgeText = "${glyphs.confirm} Apps",
                                    meta = FocusedSettingsItemMeta(
                                        key = "android_folder_${f.id}",
                                        title = f.name,
                                        description = "${glyphs.confirm}: Pick Apps • ${glyphs.favorite}: Rename/Color",
                                        currentValue = "${folderInfo.visibleAppCount} apps",
                                        kind = SettingsControlKind.ACTION,
                                        confirmLabel = "Pick Apps",
                                        secondaryLabel = "Rename"
                                    ),
                                    onActivate = { onPickFolderApps(f.id) },
                                    onSecondary = { onEditFolder(folderInfo) },
                                    onOptions = openFolderOptions
                                )
                            )
                        }
                    }

                    add(
                        LazyDetailEntry.Header(
                            id = "android_apps_header",
                            title = "Installed Apps (${filteredApps.size})",
                            subtitle = "${glyphs.confirm}: Pin/Unpin in Android Games • ${glyphs.favorite}: Hide/Unhide app"
                        )
                    )
                    add(
                        LazyDetailEntry.Search(
                            id = "android_app_search",
                            fieldId = "settings_android_app_search",
                            query = appQuery,
                            placeholder = "Filter installed apps...",
                            onQueryChange = { appQuery = it },
                            meta = FocusedSettingsItemMeta(
                                key = "android_app_search",
                                title = "Filter Installed Apps",
                                description = "Press A to open the keyboard and search installed Android apps.",
                                currentValue = appQuery.ifBlank { "All" },
                                kind = SettingsControlKind.TEXT_FIELD,
                                confirmLabel = "Keyboard",
                                fieldId = "settings_android_app_search"
                            ),
                            onActivate = { actions.onBeginTextEdit("settings_android_app_search") }
                        )
                    )
                    add(
                        LazyDetailEntry.Action(
                            id = "android_refresh_apps",
                            title = "Refresh Installed Apps",
                            subtitle = "${uiState.androidApps.size} installed Android apps found",
                            iconKind = "refresh",
                            badgeText = "${glyphs.confirm} Refresh",
                            meta = FocusedSettingsItemMeta(
                                key = "android_refresh_apps",
                                title = "Refresh Installed Apps",
                                description = "Refreshes your list of installed Android apps.",
                                currentValue = "${uiState.androidApps.size} apps",
                                kind = SettingsControlKind.ACTION,
                                confirmLabel = "Refresh"
                            ),
                            onActivate = actions.onRefreshInstalledApps
                        )
                    )
                    add(
                        LazyDetailEntry.Stepper(
                            id = "android_app_scope",
                            title = "App List Filter",
                            value = appScope.label,
                            subtitle = "Left/Right or L1/R1 switches All, Games/Pinned, or Hidden",
                            meta = FocusedSettingsItemMeta(
                                key = "android_app_scope",
                                title = "Installed App Filter",
                                description = "Quickly filter between All Apps, Auto/Pinned Games, or Hidden Apps.",
                                currentValue = appScope.label,
                                kind = SettingsControlKind.STEPPER,
                                confirmLabel = "Next Filter"
                            ),
                            onStep = { delta ->
                                val idx = appScopes.indexOf(appScope).coerceAtLeast(0)
                                appScope = appScopes[(idx + delta).mod(appScopes.size)]
                            }
                        )
                    )
                    if (filteredApps.isEmpty()) {
                        add(LazyDetailEntry.Info("android_apps_empty", "No matching installed apps found."))
                    } else {
                        filteredApps.forEach { app ->
                            val included = app.isAutoDetectedGame || app.isPinnedGame
                            val statusBadge = when {
                                app.isHidden -> "Hidden"
                                app.isAutoDetectedGame -> "Auto Game"
                                app.isPinnedGame -> "Pinned Game"
                                else -> "App"
                            }
                            add(
                                LazyDetailEntry.Action(
                                    id = "android_app_${app.packageName}",
                                    title = app.label,
                                    subtitle = app.packageName,
                                    valueBadge = statusBadge,
                                    secondaryBadge = "${glyphs.favorite} ${if (app.isHidden) "Unhide" else "Hide"}",
                                    iconKind = if (included) "game" else "app",
                                    badgeText = when {
                                        app.isAutoDetectedGame -> "${glyphs.confirm} ${if (app.isHidden) "Unhide" else "Hide"}"
                                        app.isPinnedGame -> "${glyphs.confirm} Unpin"
                                        else -> "${glyphs.confirm} Pin Game"
                                    },
                                    meta = FocusedSettingsItemMeta(
                                        key = "android_app_${app.packageName}",
                                        title = app.label,
                                        description = "${app.packageName}\nStatus: $statusBadge",
                                        currentValue = statusBadge,
                                        kind = SettingsControlKind.ACTION,
                                        confirmLabel = if (!app.isAutoDetectedGame) (if (app.isPinnedGame) "Unpin" else "Pin Game") else (if (app.isHidden) "Unhide" else "Hide"),
                                        secondaryLabel = if (app.isHidden) "Unhide" else "Hide"
                                    ),
                                    onActivate = {
                                        if (!app.isAutoDetectedGame) {
                                            actions.onSetAppPinnedGame(app.packageName, !app.isPinnedGame)
                                        } else {
                                            actions.onToggleAppHidden(app.packageName)
                                        }
                                    },
                                    onSecondary = { actions.onToggleAppHidden(app.packageName) }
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
    val currentPlatformScope by rememberUpdatedState(platformScope)
    val currentLogFilter by rememberUpdatedState(logFilter)
    val currentAppScope by rememberUpdatedState(appScope)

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
            if (currentIsActivePane && !currentModalOverlayActive) {
                val delta = currentJumpDelta
                when (subcategory) {
                    SettingsSubcategory.PLATFORM_FOLDERS -> {
                        val scopes = PlatformScopeFilter.ordered
                        val idx = scopes.indexOf(currentPlatformScope).coerceAtLeast(0)
                        platformScope = scopes[(idx + delta).mod(scopes.size)]
                    }
                    SettingsSubcategory.ABOUT_OVERVIEW -> {
                        val cats: List<LogCategory?> = listOf(null) + LogCategory.entries
                        val idx = cats.indexOf(currentLogFilter).let { if (it >= 0) it else 0 }
                        logFilter = cats[(idx + delta).mod(cats.size)]
                    }
                    SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS -> {
                        val appScopes = InstalledAppScopeFilter.entries
                        val idx = appScopes.indexOf(currentAppScope).coerceAtLeast(0)
                        appScope = appScopes[(idx + delta).mod(appScopes.size)]
                    }
                    else -> Unit
                }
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
                "add" -> Icons.Rounded.Add
                "folder", "folder_color" -> Icons.Rounded.FolderSpecial
                "refresh" -> Icons.Rounded.Refresh
                "export" -> Icons.Rounded.Description
                "backup" -> Icons.Rounded.Upload
                "delete" -> Icons.Rounded.Delete
                "info" -> Icons.Rounded.Info
                "game" -> Icons.Rounded.SportsEsports
                "app" -> Icons.Rounded.Apps
                else -> null
            }
            val rowModifier = if (entry.id == "android_create_folder") {
                modifier.testTag("create_custom_folder_button")
            } else {
                modifier
            }
            ConsoleActionRow(
                title = entry.title,
                subtitle = entry.subtitle,
                valueBadge = entry.valueBadge,
                icon = iconVec,
                isFocused = isFocused,
                enabled = entry.enabled,
                isDestructive = entry.isDestructive,
                accent = entry.folderAccentHex?.let { DynamicPaletteExtractor.parseColorSafe(it, accent) } ?: accent,
                actionBadgeLabel = entry.badgeText ?: "${glyphs.confirm} Open",
                secondaryBadgeLabel = entry.secondaryBadge,
                bringIntoViewOnFocus = false,
                onClick = {
                    actions.onTouchInput()
                    entry.onActivate()
                },
                modifier = rowModifier
            )
        }
    }
}
