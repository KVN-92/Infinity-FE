package com.infinityfe.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Memory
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
import androidx.compose.ui.zIndex
import com.infinityfe.app.data.db.CustomEmulatorEntity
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
import com.infinityfe.app.ui.components.ButtonPrompt
import com.infinityfe.app.ui.components.ButtonPromptBar
import com.infinityfe.app.ui.components.ConsoleActionBadge
import com.infinityfe.app.ui.components.ConsoleScrollIndicatorsBox
import com.infinityfe.app.ui.components.ConsoleSettingsSectionHeader
import com.infinityfe.app.ui.components.ConsoleToggleRow
import com.infinityfe.app.ui.components.ControllerSearchBar
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.theme.neonAmbientBackdrop
import com.infinityfe.app.ui.theme.smartCenterScrollToItem

enum class EmulatorPickerTab(val label: String, val tagSuffix: String) {
    ALL("All Options", "all"),
    CORE_SELECTOR("RetroArch Cores", "core_selector"),
    APP_PICKER("Installed Apps", "app_picker")
}

private sealed class PickerRow(val key: String) {
    data object AutoRow : PickerRow("auto_default")
    data class SectionHeader(val id: String, val title: String, val subtitle: String?) : PickerRow("hdr_$id")
    data class InfoBanner(val id: String, val message: String) : PickerRow("info_$id")
    data class CompatibleCoreRow(val coreOption: CompatibleRetroArchCoreOption) : PickerRow("core_${coreOption.id}")
    data object ShowAllAppsToggleRow : PickerRow("show_all_apps_toggle")
    data class FilteredAppRow(val appOption: FilteredAndroidAppOption) : PickerRow("app_${appOption.app.packageName}")
}

private const val TAB_BAR_SLOT = 0
private const val SEARCH_SLOT = 1
private const val LIST_START_SLOT = 2

/**
 * Dedicated full-screen Emulator/Core Selector & App Picker route used by
 * Settings -> Manage Emulators and Game Details (per-game override).
 *
 * Structured top-to-bottom on the app's full-screen OLED ambient backdrop:
 *  1. Top header bar: Back button (B), console title, subtitle, right-aligned Assigned status pill
 *  2. Compact horizontal tab bar: All Options, RetroArch Cores, Installed Apps (L1/R1 or D-pad)
 *  3. Compact [Y] search bar
 *  4. Scrollable content: Auto-Detect (Core -> App), Compatible RetroArch Cores, Installed Apps
 *  5. Pinned bottom controller glyph bar: L1/R1, Y, X, B, A
 */
@Composable
fun EmulatorPickerScreen(
    title: String,
    subtitle: String,
    options: GroupedEmulatorOptions,
    selectedEmulatorId: String?,
    isControllerMode: Boolean,
    buttonGlyphStyle: ButtonGlyphStyle,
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
    onSelect: (String?) -> Unit,
    onSelectManualCore: ((corePath: String, coreLabel: String?) -> Unit)? = null,
    onSelectManualApp: ((AndroidAppInfo) -> Unit)? = null,
    onFocusedItemChanged: (title: String, subtitle: String) -> Unit = { _, _ -> },
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val metrics = LocalThorDisplayMetrics.current
    val glyphs = buttonGlyphsFor(buttonGlyphStyle)
    val listState = rememberLazyListState()
    var activeTab by remember(options.platformId) { mutableStateOf(EmulatorPickerTab.ALL) }
    var searchQuery by remember(options.platformId) { mutableStateOf("") }
    var showAllApps by rememberSaveable(options.platformId) { mutableStateOf(false) }

    val searchFieldId = "emulator_picker_search"
    val narrowLayout = metrics.widthDp < 520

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
                options.resolvedAutoItem?.let { "Auto → ${it.profile.name}" } ?: "None Installed"
            else -> selectedEmulatorId
        }
    }

    val rows = remember(
        activeTab,
        searchQuery,
        showAllApps,
        compatibleCores,
        filteredApps,
        capableAppsCount,
        scanResult.hasRetroArchInstalled
    ) {
        buildList<PickerRow> {
            if (activeTab == EmulatorPickerTab.ALL) {
                add(PickerRow.AutoRow)
            }

            if (activeTab == EmulatorPickerTab.ALL || activeTab == EmulatorPickerTab.CORE_SELECTOR) {
                val detectedCount = compatibleCores.count { it.isDetectedOnDisk }
                val coreSubtitle = when {
                    compatibleCores.isEmpty() -> "No RetroArch cores mapped for this console"
                    detectedCount > 0 && scanResult.hasRetroArchInstalled ->
                        "$detectedCount detected on device • ${compatibleCores.size} compatible"
                    scanResult.hasRetroArchInstalled ->
                        "RetroArch installed • ${compatibleCores.size} compatible core${if (compatibleCores.size == 1) "" else "s"}"
                    else ->
                        "${compatibleCores.size} compatible core${if (compatibleCores.size == 1) "" else "s"} (Install RetroArch to run)"
                }
                add(
                    PickerRow.SectionHeader(
                        id = "compatible_cores",
                        title = "Compatible RetroArch Cores",
                        subtitle = coreSubtitle
                    )
                )
                if (compatibleCores.isNotEmpty()) {
                    compatibleCores.forEach { coreOpt ->
                        add(PickerRow.CompatibleCoreRow(coreOpt))
                    }
                } else {
                    add(
                        PickerRow.InfoBanner(
                            id = "empty_cores",
                            message = if (searchQuery.isNotBlank()) {
                                "No compatible RetroArch cores match \"$searchQuery\"."
                            } else {
                                "No compatible RetroArch cores apply to this console. Choose an installed standalone app below."
                            }
                        )
                    )
                }
            }

            if (activeTab == EmulatorPickerTab.ALL || activeTab == EmulatorPickerTab.APP_PICKER) {
                val appsSubtitle = if (showAllApps) {
                    "Showing all ${filteredApps.size} installed Android apps"
                } else {
                    "$capableAppsCount capable emulator app${if (capableAppsCount == 1) "" else "s"} installed"
                }
                add(
                    PickerRow.SectionHeader(
                        id = "installed_apps",
                        title = "Installed Apps",
                        subtitle = appsSubtitle
                    )
                )
                add(PickerRow.ShowAllAppsToggleRow)
                if (filteredApps.isNotEmpty()) {
                    filteredApps.forEach { appOpt ->
                        add(PickerRow.FilteredAppRow(appOpt))
                    }
                } else {
                    add(
                        PickerRow.InfoBanner(
                            id = "empty_apps",
                            message = when {
                                searchQuery.isNotBlank() && !showAllApps ->
                                    "No compatible emulator apps match \"$searchQuery\". Turn on 'Show All Installed Apps' above to search every installed app."
                                searchQuery.isNotBlank() ->
                                    "No installed apps match \"$searchQuery\"."
                                else ->
                                    "No compatible standalone emulator apps detected on this device. Turn on 'Show All Installed Apps' above to pick any installed Android app."
                            }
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
        when {
            activeTab == EmulatorPickerTab.ALL && selectedEmulatorId == null ->
                if (selectableRowIndices.isNotEmpty()) LIST_START_SLOT else SEARCH_SLOT
            selectedEmulatorId != null -> {
                val matchRowIdx = rows.indexOfFirst { row ->
                    when (row) {
                        is PickerRow.CompatibleCoreRow -> row.coreOption.id == selectedEmulatorId ||
                            (activeSelectedCoreBase != null && activeSelectedCoreBase.equals(row.coreOption.coreBaseName, ignoreCase = true))
                        is PickerRow.FilteredAppRow -> activeSelectedItem != null &&
                            !activeSelectedItem.isRetroArch &&
                            (activeSelectedItem.matchedPackage?.equals(row.appOption.app.packageName, ignoreCase = true) == true ||
                                row.appOption.app.packageName in activeSelectedItem.profile.allCandidatePackages())
                        else -> false
                    }
                }
                val listSlot = selectableRowIndices.indexOf(matchRowIdx)
                if (listSlot >= 0) LIST_START_SLOT + listSlot
                else if (selectableRowIndices.isNotEmpty()) LIST_START_SLOT else SEARCH_SLOT
            }
            selectableRowIndices.isNotEmpty() -> LIST_START_SLOT
            else -> SEARCH_SLOT
        }
    }

    var focusSlot by remember(options.platformId, selectedEmulatorId) {
        mutableIntStateOf(initialSelectionSlot)
    }
    val maxSlot = (LIST_START_SLOT + selectableRowIndices.size - 1).coerceAtLeast(SEARCH_SLOT)
    focusSlot = focusSlot.coerceIn(TAB_BAR_SLOT, maxSlot)

    LaunchedEffect(activeTextEditId) {
        if (activeTextEditId == searchFieldId) {
            focusSlot = SEARCH_SLOT
        }
    }

    LaunchedEffect(activeTab) {
        listState.scrollToItem(0)
    }

    fun activateRow(row: PickerRow?) {
        var applied = false
        when (row) {
            is PickerRow.AutoRow -> {
                onSelect(null)
                applied = true
            }
            is PickerRow.CompatibleCoreRow -> {
                when (val choice = row.coreOption.choice) {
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
            is PickerRow.ShowAllAppsToggleRow -> {
                showAllApps = !showAllApps
            }
            is PickerRow.FilteredAppRow -> {
                val app = row.appOption.app
                val exactProfileMatch = options.flatItems.firstOrNull { item ->
                    !item.isRetroArch && (
                        item.matchedPackage?.equals(app.packageName, ignoreCase = true) == true ||
                            item.profile.allCandidatePackages().any { it.equals(app.packageName, ignoreCase = true) }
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
        onEndTextEdit(null)
        onDismiss()
    }

    fun switchTab(delta: Int, keepTabBarFocus: Boolean = false) {
        onEndTextEdit(null)
        val tabs = EmulatorPickerTab.entries
        val next = (tabs.indexOf(activeTab) + delta).mod(tabs.size)
        activeTab = tabs[next]
        focusSlot = if (keepTabBarFocus) TAB_BAR_SLOT else LIST_START_SLOT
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

    val focusedRow = remember(rows, focusSlot, selectableRowIndices) {
        val lazyIdx = if (focusSlot < LIST_START_SLOT) null else selectableRowIndices.getOrNull(focusSlot - LIST_START_SLOT)
        lazyIdx?.let { rows.getOrNull(it) }
    }

    LaunchedEffect(focusedRow, focusSlot, activeTab, title, subtitle, showAllApps) {
        when {
            focusSlot == TAB_BAR_SLOT -> onFocusedItemChanged(
                activeTab.label,
                "Switch view with L1/R1 or D-pad Left/Right"
            )
            focusSlot == SEARCH_SLOT -> onFocusedItemChanged(
                "Search $title",
                "Filter RetroArch cores and installed Android apps"
            )
            else -> when (val r = focusedRow) {
                is PickerRow.AutoRow -> onFocusedItemChanged(options.autoTitle, "Auto-Detect Core or Standalone App")
                is PickerRow.CompatibleCoreRow -> onFocusedItemChanged(r.coreOption.displayName, r.coreOption.coreFileName)
                is PickerRow.ShowAllAppsToggleRow -> onFocusedItemChanged(
                    "Show All Installed Apps",
                    if (showAllApps) "Showing all installed Android apps" else "Filtered to capable emulator apps"
                )
                is PickerRow.FilteredAppRow -> onFocusedItemChanged(
                    r.appOption.app.label.ifBlank { r.appOption.app.packageName },
                    r.appOption.app.packageName
                )
                else -> onFocusedItemChanged(title, subtitle)
            }
        }
    }

    LaunchedEffect(focusSlot, isControllerMode, rows.size, activeTab) {
        if (!isControllerMode) return@LaunchedEffect
        if (focusSlot < LIST_START_SLOT) {
            listState.animateScrollToItem(0)
        } else {
            val lazyIdx = selectableRowIndices.getOrNull(focusSlot - LIST_START_SLOT) ?: return@LaunchedEffect
            listState.smartCenterScrollToItem(lazyIdx)
        }
    }

    var handledNonce by remember { mutableIntStateOf(modalActionNonce) }
    LaunchedEffect(modalActionNonce) {
        if (modalActionNonce > handledNonce) {
            handledNonce = modalActionNonce
            when (modalLastAction) {
                ModalGamepadCommand.UP -> {
                    focusSlot = (focusSlot - 1).coerceAtLeast(TAB_BAR_SLOT)
                }
                ModalGamepadCommand.DOWN -> {
                    focusSlot = (focusSlot + 1).coerceAtMost(maxSlot)
                }
                ModalGamepadCommand.PREV_TAB -> switchTab(-1, keepTabBarFocus = focusSlot == TAB_BAR_SLOT)
                ModalGamepadCommand.NEXT_TAB -> switchTab(1, keepTabBarFocus = focusSlot == TAB_BAR_SLOT)
                ModalGamepadCommand.LEFT -> {
                    if (focusedRow is PickerRow.ShowAllAppsToggleRow) {
                        showAllApps = !showAllApps
                    } else {
                        switchTab(-1, keepTabBarFocus = focusSlot == TAB_BAR_SLOT)
                    }
                }
                ModalGamepadCommand.RIGHT -> {
                    if (focusedRow is PickerRow.ShowAllAppsToggleRow) {
                        showAllApps = !showAllApps
                    } else {
                        switchTab(1, keepTabBarFocus = focusSlot == TAB_BAR_SLOT)
                    }
                }
                ModalGamepadCommand.CONFIRM -> {
                    when (focusSlot) {
                        TAB_BAR_SLOT -> {
                            focusSlot = if (selectableRowIndices.isNotEmpty()) LIST_START_SLOT else SEARCH_SLOT
                        }
                        SEARCH_SLOT -> {
                            onBeginTextEdit(searchFieldId)
                        }
                        else -> {
                            val rowIdx = selectableRowIndices.getOrNull(focusSlot - LIST_START_SLOT)
                            activateRow(rowIdx?.let { rows.getOrNull(it) })
                        }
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

    val focusedLazyIdx = if (focusSlot >= LIST_START_SLOT) {
        selectableRowIndices.getOrNull(focusSlot - LIST_START_SLOT)
    } else {
        null
    }

    val horizontalInset = UiTokens.SettingsListHorizontalPadding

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
            // 1. Top Header Bar: Back button (B), console title, subtitle, and right-aligned Assigned status pill
            Surface(
                color = InfinityColors.SurfaceObsidian,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalInset, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val backShape = RoundedCornerShape(8.dp)
                        Surface(
                            shape = backShape,
                            color = InfinityColors.SurfaceElevated,
                            border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
                            modifier = Modifier
                                .heightIn(min = 34.dp)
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
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    tint = InfinityColors.TextPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Back",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = InfinityColors.TextPrimary,
                                    maxLines = 1
                                )
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = InfinityColors.SurfaceCard,
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        text = glyphs.back,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = accent,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.semantics { heading() }
                            )
                            val summaryLine = "$subtitle • ${compatibleCores.size} core${if (compatibleCores.size == 1) "" else "s"} • $capableAppsCount capable app${if (capableAppsCount == 1) "" else "s"}"
                            Text(
                                text = summaryLine,
                                style = MaterialTheme.typography.labelSmall,
                                color = InfinityColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = accent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .widthIn(max = if (narrowLayout) 168.dp else 256.dp)
                                .testTag("emulator_picker_active_pill")
                        ) {
                            Text(
                                text = "Assigned: $currentAssignedSummary",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                    HorizontalDivider(thickness = 1.dp, color = InfinityColors.HairlineBorder)
                }
            }

            // 2. Compact Horizontal Tab Bar (All Options, RetroArch Cores, Installed Apps) via L1/R1 or D-pad
            val tabBarFocused = isControllerMode && focusSlot == TAB_BAR_SLOT
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = horizontalInset, end = horizontalInset, top = 6.dp, bottom = 3.dp)
                    .testTag("emulator_picker_tab_bar"),
                horizontalArrangement = Arrangement.spacedBy(if (narrowLayout) 4.dp else 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PickerBumperHint(label = "L1", accent = accent, highlighted = tabBarFocused)

                EmulatorPickerTab.entries.forEach { tab ->
                    val isSelectedTab = tab == activeTab
                    val isFocusedTab = tabBarFocused && isSelectedTab
                    val shape = RoundedCornerShape(8.dp)
                    val tabIcon = when (tab) {
                        EmulatorPickerTab.ALL -> Icons.Rounded.Layers
                        EmulatorPickerTab.CORE_SELECTOR -> Icons.Rounded.Memory
                        EmulatorPickerTab.APP_PICKER -> Icons.Rounded.Apps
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
                    Surface(
                        shape = shape,
                        color = tabBg,
                        border = BorderStroke(
                            width = if (isFocusedTab) 2.dp else if (isSelectedTab) 1.5.dp else 1.dp,
                            color = tabBorderColor
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 34.dp)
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
                                focusSlot = LIST_START_SLOT
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = if (narrowLayout) 5.dp else 8.dp,
                                    vertical = 6.dp
                                ),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = tabIcon,
                                contentDescription = null,
                                tint = if (isSelectedTab) accent else InfinityColors.TextSecondary,
                                modifier = Modifier
                                    .padding(end = if (narrowLayout) 3.dp else 5.dp)
                                    .size(if (narrowLayout) 13.dp else 14.dp)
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

                PickerBumperHint(label = "R1", accent = accent, highlighted = tabBarFocused)
            }

            // 3. Compact [Y] Search Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalInset, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val searchBadgeShape = RoundedCornerShape(6.dp)
                Surface(
                    shape = searchBadgeShape,
                    color = if (focusSlot == SEARCH_SLOT || activeTextEditId == searchFieldId) {
                        accent.copy(alpha = 0.22f)
                    } else {
                        InfinityColors.SurfaceCard
                    },
                    border = BorderStroke(
                        1.dp,
                        if (focusSlot == SEARCH_SLOT || activeTextEditId == searchFieldId) accent else accent.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .clip(searchBadgeShape)
                        .focusProperties { canFocus = false }
                        .clickable {
                            onTouchInput()
                            focusSlot = SEARCH_SLOT
                            onBeginTextEdit(searchFieldId)
                        }
                ) {
                    Text(
                        text = glyphs.search,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }

                ControllerSearchBar(
                    fieldId = searchFieldId,
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = when (activeTab) {
                        EmulatorPickerTab.ALL -> "Search compatible RetroArch cores & installed apps..."
                        EmulatorPickerTab.CORE_SELECTOR -> "Search compatible RetroArch cores..."
                        EmulatorPickerTab.APP_PICKER -> if (showAllApps) "Search all installed Android apps..." else "Search capable emulator apps..."
                    },
                    activeTextEditId = activeTextEditId,
                    onBeginEdit = onBeginTextEdit,
                    onEndEdit = onEndTextEdit,
                    isFocused = isControllerMode && focusSlot == SEARCH_SLOT,
                    buttonGlyphStyle = buttonGlyphStyle,
                    onTouchInput = onTouchInput,
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .testTag("emulator_picker_search")
                )
            }

            // 4. Scrollable Content Area (Auto-Detect, Compatible RetroArch Cores, Installed Apps)
            ConsoleScrollIndicatorsBox(
                listState = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(
                        horizontal = horizontalInset + UiTokens.GameListFocusInset,
                        vertical = 6.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxSize()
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
                                    else -> "None (No cores or emulators installed on device)"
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
                                    narrowLayout = narrowLayout,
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
                                    modifier = Modifier.padding(
                                        top = if (rowIdx == 0) 2.dp else 8.dp,
                                        bottom = 2.dp
                                    )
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
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                    )
                                }
                            }

                            is PickerRow.CompatibleCoreRow -> {
                                val coreOpt = row.coreOption
                                val isSelected = (selectedEmulatorId != null && selectedEmulatorId == coreOpt.id) ||
                                    (activeSelectedCoreBase != null && activeSelectedCoreBase.equals(coreOpt.coreBaseName, ignoreCase = true))
                                val badges = buildList<Pair<String, Color>> {
                                    if (isSelected) add("ACTIVE" to accent)
                                    when {
                                        coreOpt.isDetectedOnDisk -> add("DETECTED CORE" to InfinityColors.Success)
                                        scanResult.hasRetroArchInstalled -> add("COMPATIBLE CORE" to InfinityColors.NeonCyan)
                                        else -> add("REQUIRES RETROARCH" to InfinityColors.TextMuted)
                                    }
                                    coreOpt.sourceLabel?.takeIf { it != "Detected" }?.let {
                                        add(it.uppercase() to InfinityColors.TextSecondary)
                                    }
                                }
                                EmulatorPickerRowCard(
                                    title = coreOpt.displayName,
                                    subtitle = coreOpt.coreFileName.ifBlank { coreOpt.coreBaseName },
                                    subtitleColor = if (coreOpt.isDetectedOnDisk) InfinityColors.TextSecondary else InfinityColors.TextMuted,
                                    isSelected = isSelected,
                                    isFocused = isFocused,
                                    leadingIcon = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.Memory,
                                    badges = badges,
                                    accent = accent,
                                    confirmGlyph = glyphs.confirm,
                                    narrowLayout = narrowLayout,
                                    onClick = {
                                        onTouchInput()
                                        activateRow(row)
                                    },
                                    modifier = Modifier.testTag("emulator_picker_core_${coreOpt.coreBaseName}")
                                )
                            }

                            is PickerRow.ShowAllAppsToggleRow -> {
                                ConsoleToggleRow(
                                    title = "Show All Installed Apps",
                                    subtitle = if (showAllApps) {
                                        "Fallback active: listing all installed Android apps (${filteredApps.size})"
                                    } else {
                                        "Filtered to apps capable of launching this console's ROMs ($capableAppsCount found)"
                                    },
                                    checked = showAllApps,
                                    onCheckedChange = { checked ->
                                        onTouchInput()
                                        showAllApps = checked
                                    },
                                    isFocused = isFocused,
                                    accent = accent,
                                    confirmGlyph = glyphs.confirm,
                                    bringIntoViewOnFocus = false,
                                    modifier = Modifier.testTag("emulator_picker_show_all_apps_toggle")
                                )
                            }

                            is PickerRow.FilteredAppRow -> {
                                val appOpt = row.appOption
                                val app = appOpt.app
                                val isSelected = activeSelectedItem != null &&
                                    !activeSelectedItem.isRetroArch &&
                                    (activeSelectedItem.matchedPackage?.equals(app.packageName, ignoreCase = true) == true ||
                                        app.packageName in activeSelectedItem.profile.allCandidatePackages())
                                val badges = buildList<Pair<String, Color>> {
                                    if (isSelected) add("ACTIVE" to accent)
                                    if (appOpt.isCapableForPlatform) {
                                        add("COMPATIBLE" to InfinityColors.NeonCyan)
                                    } else {
                                        add("ALL APPS" to InfinityColors.TextSecondary)
                                    }
                                    add("INSTALLED" to InfinityColors.Success)
                                }
                                EmulatorPickerRowCard(
                                    title = app.label.ifBlank { app.packageName },
                                    subtitle = app.packageName,
                                    subtitleColor = InfinityColors.TextMuted,
                                    isSelected = isSelected,
                                    isFocused = isFocused,
                                    leadingIcon = if (isSelected) Icons.Rounded.CheckCircle else if (appOpt.isCapableForPlatform) Icons.Rounded.SportsEsports else Icons.Rounded.Apps,
                                    badges = badges,
                                    accent = accent,
                                    confirmGlyph = glyphs.confirm,
                                    narrowLayout = narrowLayout,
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
            }

            // 5. Pinned Bottom Controller Glyph Bar (L1/R1, Y, X, B, A)
            ButtonPromptBar(
                prompts = buildList {
                    add(ButtonPrompt("L1/R1", "Tab"))
                    add(ButtonPrompt(glyphs.search, "Search"))
                    add(ButtonPrompt(glyphs.favorite, "Auto"))
                    add(
                        ButtonPrompt(
                            glyphs.back,
                            when {
                                activeTextEditId != null -> "Done"
                                confirmExitToSettings -> "Back"
                                else -> "Back"
                            }
                        )
                    )
                    add(
                        ButtonPrompt(
                            glyphs.confirm,
                            when {
                                focusSlot == TAB_BAR_SLOT -> "Enter List"
                                focusSlot == SEARCH_SLOT -> "Keyboard"
                                focusedRow is PickerRow.ShowAllAppsToggleRow -> "Toggle"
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
private fun PickerBumperHint(
    label: String,
    accent: Color,
    highlighted: Boolean
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (highlighted) accent.copy(alpha = 0.22f) else InfinityColors.SurfaceCard,
        border = BorderStroke(
            width = 1.dp,
            color = if (highlighted) accent else InfinityColors.BorderSubtle
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (highlighted) accent else InfinityColors.TextSecondary,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
        )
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
    narrowLayout: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(10.dp)
    val scale by animateFloatAsState(
        targetValue = if (isFocused) UiTokens.GameListFocusedScale else 1f,
        animationSpec = ConsoleMotion.FocusSpring,
        label = "pickerRowScale"
    )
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
            .zIndex(if (isFocused) 1f else 0f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .drawBehind {
                if (isFocused) {
                    val outline = shape.createOutline(size, layoutDirection, this)
                    drawOutline(
                        outline = outline,
                        color = accent.copy(alpha = 0.24f),
                        style = Stroke(width = 4.dp.toPx())
                    )
                }
            }
            .heightIn(min = 48.dp)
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
                .padding(horizontal = 12.dp, vertical = 8.dp),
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
                modifier = Modifier.size(18.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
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
                if (narrowLayout && badges.isNotEmpty()) {
                    PickerBadgeRow(badges = badges)
                }
            }

            if (!narrowLayout && badges.isNotEmpty()) {
                PickerBadgeRow(badges = badges)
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
private fun PickerBadgeRow(
    badges: List<Pair<String, Color>>
) {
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
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                )
            }
        }
    }
}
