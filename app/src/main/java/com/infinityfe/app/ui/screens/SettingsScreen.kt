package com.infinityfe.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.prefs.RommAuthMode
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.ModalGamepadCommand
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.ui.components.ConsoleOptionItem
import com.infinityfe.app.ui.components.ConsoleOptionsOverlay
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.HeaderShortcutIconButton
import com.infinityfe.app.ui.components.InfinityIconBadge
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.CYBERPUNK_THEME_SWATCHES
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalButtonGlyphGeneration
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.theme.neonAmbientBackdrop
import com.infinityfe.app.ui.viewmodel.AppFolderInfo
import com.infinityfe.app.ui.viewmodel.InfinityUiState

internal val NEON_THEME_SWATCHES: List<Pair<String, String>> = CYBERPUNK_THEME_SWATCHES

data class SettingsActions(
    val onSelectCategory: (SettingsCategory?) -> Unit,
    val onFocusCategory: (SettingsCategory) -> Unit = {},
    val onSetSettingsCategoryGridColumns: (Int) -> Unit = {},
    val onSelectSubcategory: (SettingsSubcategory?) -> Unit,
    val onFocusSettingsDetailItem: (Int) -> Unit = {},
    val onNavigateBack: () -> Unit,
    val onSetSettingsDetailItemCount: (Int) -> Unit,
    val onPickRomRootTree: () -> Unit,
    val onPickSecondaryRomRootTree: () -> Unit = {},
    val onClearSecondaryRomRoot: () -> Unit = {},
    val onSetRommDownloadTargetSlot: (Int) -> Unit = {},
    val onPickMediaRootTree: () -> Unit,
    val onClearMediaRoot: () -> Unit,
    val onPickPlatformFolder: (platformId: String) -> Unit,
    val onClearPlatformFolder: (platformId: String) -> Unit = {},
    val onSetUseSortedConsolesFolder: (Boolean) -> Unit = {},
    val onRequestDefaultHomeRole: () -> Unit = {},
    val onRequestAllFilesAccess: () -> Unit,
    val onRequestOverlayPermission: () -> Unit = {},
    val onRequestUsageStatsPermission: () -> Unit = {},
    val onRequestNotificationPermission: () -> Unit = {},
    val onRequestUnrestrictedBattery: () -> Unit = {},
    val onRefreshPermissions: () -> Unit = {},
    val onTriggerScan: () -> Unit,
    val onTriggerFullRescan: () -> Unit,
    val onCancelScan: () -> Unit,
    val onSetScreenMode: (ScreenMode) -> Unit,
    val onOpenDockSlotPicker: (Int) -> Unit = {},
    val onClearBottomDockSlot: (Int) -> Unit = {},
    val onClearAllBottomDockSlots: () -> Unit = {},
    val onSetBottomDockEnabled: (Boolean) -> Unit = {},
    val onSetAutoHideBottomDock: (Boolean) -> Unit = {},
    val onSetBottomDockSlotCount: (Int) -> Unit = {},
    val onSetPreferredSecondaryDisplayId: (Int?) -> Unit,
    val onReopenSecondaryScreen: () -> Unit,
    val onSetCompanionEnabled: (Boolean) -> Unit,
    val onSetAutoYieldDualScreenEmulators: (Boolean) -> Unit,
    val onSetConfirmGameSwitch: (Boolean) -> Unit = {},
    val onSetCompanionDimOled: (Boolean) -> Unit,
    val onSetCompanionTelemetryBarEnabled: (Boolean) -> Unit = {},
    val onSetCompanionTelemetryMetricEnabled: (com.infinityfe.app.data.prefs.CompanionTelemetryMetric, Boolean) -> Unit = { _, _ -> },
    val onSetAutoImportLocalMedia: (Boolean) -> Unit,
    val onSaveScraperCredentials: (steamGridKey: String, ssUser: String, ssPass: String) -> Unit,
    val onTestAndSaveSteamGridDb: (steamGridKey: String, ssUser: String, ssPass: String) -> Unit = { _, _, _ -> },
    val onTestAndSaveScreenScraper: (steamGridKey: String, ssUser: String, ssPass: String) -> Unit = { _, _, _ -> },
    val onTriggerBatchScrape: (onlyMissing: Boolean) -> Unit,
    val onCancelBatchScrape: () -> Unit,
    val onSetPlatformDefaultEmulator: (platformId: String, emulatorId: String?) -> Unit,
    val onOpenPlatformEmulatorPicker: (platformId: String) -> Unit = {},
    val onAutoDetectEmulators: () -> Unit = {},
    val onAssignManualAppToPlatform: (platformId: String, app: AndroidAppInfo) -> Unit = { _, _ -> },
    val onAssignManualCoreToPlatform: (platformId: String, corePath: String, coreLabel: String?) -> Unit = { _, _, _ -> },
    val onResetAllPlatformEmulatorOverrides: () -> Unit = {},
    val onRefreshInstalledApps: () -> Unit,
    val onSetAppPinnedGame: (packageName: String, pinned: Boolean) -> Unit,
    val onToggleAppHidden: (packageName: String) -> Unit,
    val onCreateAppFolder: (name: String, accentHex: String) -> Unit,
    val onRenameAppFolder: (folderId: Long, name: String, accentHex: String) -> Unit,
    val onDeleteAppFolder: (folderId: Long) -> Unit,
    val onSetAppInFolder: (folderId: Long, packageName: String, member: Boolean) -> Unit,
    val onSetButtonGlyphStyle: (ButtonGlyphStyle) -> Unit,
    val onSetButtonGlyphGeneration: (ButtonGlyphGeneration) -> Unit = {},
    val onSetSwapConfirmBackButtons: (Boolean) -> Unit = {},
    val onSetHapticFeedbackEnabled: (Boolean) -> Unit = {},
    val onSetHapticVibrationStrength: (Float) -> Unit = {},
    val onSetUiSoundVolume: (Float) -> Unit = {},
    val onSetMusicVolume: (Float) -> Unit = {},
    val onSetHomeMusicEnabled: (Boolean) -> Unit = {},
    val onSetAnalogDeadzone: (Float) -> Unit = {},
    val onSetDynamicAccentEnabled: (Boolean) -> Unit,
    val onSetFixedAccentHex: (String) -> Unit,
    val onSetShowHiddenGames: (Boolean) -> Unit,
    val onOpenSystemHomeSettings: () -> Unit,
    val onConnectRomm: (String, RommAuthMode, String, String, String) -> Unit,
    val onDisconnectRomm: () -> Unit,
    val onSetRommAutoScrapeAfterDownload: (Boolean) -> Unit,
    val onLoginRa: (String, String) -> Unit,
    val onLogoutRa: () -> Unit,
    val onRefreshRa: () -> Unit = {},
    val onRetryDownload: (Long) -> Unit = {},
    val onClearFinishedDownloads: () -> Unit = {},
    val onClearScrapeHistory: () -> Unit = {},
    val onExportBackup: () -> Unit,
    val onImportBackup: () -> Unit,
    val onExportDiagnosticsLog: () -> Unit,
    val onClearDiagnosticLogs: () -> Unit,
    val onTouchInput: () -> Unit,
    val onBeginTextEdit: (String) -> Unit = {},
    val onEndTextEdit: (String?) -> Unit = {},
    val onUpdateFocusedSettingsMeta: (FocusedSettingsItemMeta?) -> Unit = {},
    val onUpdateSettingsGridPositions: (Map<Int, Pair<Int, Int>>?) -> Unit = {},
    val onUpdateAsymmetricSettingsGridPositions: (Map<Int, Pair<Int, Int>>?) -> Unit = onUpdateSettingsGridPositions,
    val onSetActiveOverlayModal: (String?) -> Unit = {},
    val onResetAndRerunWizard: () -> Unit = {},
    val onOpenSettingsSearch: () -> Unit = {},
    val onCloseSettingsSearch: () -> Unit = {},
    val onSetSettingsSearchQuery: (String) -> Unit = {},
    val onSetSettingsSearchFocusIndex: (Int, Int) -> Unit = { _, _ -> },
    val onMoveSettingsSearchFocus: (Int, Int) -> Unit = { _, _ -> },
    val onJumpToSettingsSearchSubcategory: (SettingsSubcategory) -> Unit = {},
    val onRunLibraryHealthAudit: () -> Unit = {},
    val onCleanMissingRoms: () -> Unit = {},
    val onPurgeOrphanedArtwork: () -> Unit = {},
    val onExportEsdeGamelists: () -> Unit = {},
    val onExportSaveVaultZip: () -> Unit = {},
    val onRestoreSaveVaultZip: () -> Unit = {},
    val onSetSaveVaultFoldersCsv: (String) -> Unit = {},
    val onRefreshBiosReadiness: () -> Unit = {},
    val onOpenChildModeHandoff: () -> Unit = {},
    val onOpenChangeParentPin: () -> Unit = {},
    val onOpenChildBatchAllowlist: () -> Unit = {},
    val onOpenChildBatchAllowlistForProfile: (Int) -> Unit = {},
    val onSelectChildSettingsTab: (Int) -> Unit = {},
    val onStepChildSettingsTabClamped: (Int) -> Boolean = { false },
    val onOpenKidsStatsPage: (Int) -> Unit = {},
    val onCloseKidsStatsPage: () -> Unit = {},
    val onSelectKidsStatsTab: (Int) -> Unit = {},
    val onStepKidsStatsTabClamped: (Int) -> Boolean = { false },
    val onExportKidsStatsExcel: () -> Unit = {},
    val onSetChildAutoMidnightResetEnabled: (Boolean) -> Unit = {},
    val onResetChildProfileTimeNow: (Int) -> Unit = {},
    val onAddChildProfileBonusMinutes: (Int, Int) -> Unit = { _, _ -> },
    val onResetChildProfileStats: (Int) -> Unit = {},
    val onUpdateChildProfileConfig: (Int, com.infinityfe.app.data.prefs.ChildProfileConfig) -> Unit = { _, _ -> },
    val onSetKidMusicEnabled: (Boolean) -> Unit = {},
    val onSetKidMusicVolume: (Float) -> Unit = {},
    val onAutoFillChildGamesByRating: (Int) -> Unit = {},
    val onSetGuestModeLocked: (Boolean) -> Unit = {},
    val onSetHomeMusicSource: (com.infinityfe.app.data.prefs.HomeMusicSource) -> Unit = {},
    val onPickCustomMusicFolder: () -> Unit = {},
    val onClearCustomMusicFolder: () -> Unit = {},
    val onSetLaunchZoomAnimationEnabled: (Boolean) -> Unit = {},
    val onSetAmoledSaverTimeoutMinutes: (Int) -> Unit = {},
    val onSetNightModeDimEnabled: (Boolean) -> Unit = {},
    val onSetSessionBreakTimerMinutes: (Int) -> Unit = {},
    val onOpenThorShortcutMap: () -> Unit = {},
    val onOpenLibraryStatsModal: () -> Unit = {}
)

internal data class RowOptionsState(
    val title: String,
    val subtitle: String? = null,
    val options: List<ConsoleOptionItem>,
    val onSelect: (ConsoleOptionItem) -> Unit
)

internal class SettingsDetailFocusRegistry {
    private data class Entry(
        val key: String,
        val order: Int,
        val meta: FocusedSettingsItemMeta?,
        val action: () -> Unit,
        val onStep: ((Int) -> Unit)? = null,
        val onSecondary: (() -> Unit)? = null,
        val onOptions: (() -> Unit)? = null
    )

    private val entries = linkedMapOf<String, Entry>()
    private var sortedKeys: List<String> = emptyList()

    var version by mutableIntStateOf(0)
        private set

    val itemCount: Int
        get() = sortedKeys.size

    fun register(
        key: String,
        order: Int,
        meta: FocusedSettingsItemMeta? = null,
        onStep: ((Int) -> Unit)? = null,
        onSecondary: (() -> Unit)? = null,
        onOptions: (() -> Unit)? = null,
        action: () -> Unit
    ) {
        val prev = entries[key]
        entries[key] = Entry(
            key = key,
            order = order,
            meta = meta,
            action = action,
            onStep = onStep,
            onSecondary = onSecondary,
            onOptions = onOptions
        )
        if (prev == null || prev.order != order) {
            rebuildOrder()
        }
    }

    fun updateMeta(key: String, meta: FocusedSettingsItemMeta?) {
        val prev = entries[key] ?: return
        if (prev.meta != meta) {
            entries[key] = prev.copy(meta = meta)
        }
    }

    fun unregister(key: String) {
        if (entries.remove(key) != null) {
            rebuildOrder()
        }
    }

    fun indexOf(key: String): Int {
        // Read Compose state `version` so callers recomposing on registry changes stay in sync.
        return if (version >= 0) sortedKeys.indexOf(key) else -1
    }

    fun sortedOrders(): List<Int> {
        return if (version >= 0) sortedKeys.mapNotNull { entries[it]?.order } else emptyList()
    }

    fun metaAt(index: Int): FocusedSettingsItemMeta? {
        val key = sortedKeys.getOrNull(index) ?: return null
        return entries[key]?.meta
    }

    fun activate(index: Int): Boolean {
        val key = sortedKeys.getOrNull(index) ?: return false
        val entry = entries[key] ?: return false
        entry.action()
        return true
    }

    fun step(index: Int, delta: Int): Boolean {
        val key = sortedKeys.getOrNull(index) ?: return false
        val stepFn = entries[key]?.onStep ?: return false
        stepFn(delta)
        return true
    }

    fun secondary(index: Int): Boolean {
        val key = sortedKeys.getOrNull(index) ?: return false
        val secFn = entries[key]?.onSecondary ?: return false
        secFn()
        return true
    }

    fun options(index: Int): Boolean {
        val key = sortedKeys.getOrNull(index) ?: return false
        val optFn = entries[key]?.onOptions ?: return false
        optFn()
        return true
    }

    private fun rebuildOrder() {
        sortedKeys = entries.values
            .sortedWith(compareBy<Entry> { it.order }.thenBy { it.key })
            .map { it.key }
        version++
    }
}

internal class DetailFocusScope(
    val registry: SettingsDetailFocusRegistry,
    val isControllerMode: Boolean,
    val settingsDetailFocused: Boolean,
    val focusedItemIndex: Int,
    val orderBase: Int = 0
) {
    @Composable
    fun item(
        key: String,
        order: Int,
        meta: FocusedSettingsItemMeta? = null,
        onStep: ((Int) -> Unit)? = null,
        onSecondary: (() -> Unit)? = null,
        onOptions: (() -> Unit)? = null,
        onActivate: () -> Unit
    ): Boolean {
        val currentActivate by rememberUpdatedState(onActivate)
        val currentStep by rememberUpdatedState(onStep)
        val currentSecondary by rememberUpdatedState(onSecondary)
        val currentOptions by rememberUpdatedState(onOptions)
        val currentMeta by rememberUpdatedState(meta)
        val effectiveOrder = orderBase + order

        DisposableEffect(registry, key, effectiveOrder) {
            registry.register(
                key = key,
                order = effectiveOrder,
                meta = currentMeta,
                onStep = if (onStep != null) { delta -> currentStep?.invoke(delta) } else null,
                onSecondary = if (onSecondary != null) { -> currentSecondary?.invoke() } else null,
                onOptions = if (onOptions != null) { -> currentOptions?.invoke() } else null,
                action = { currentActivate() }
            )
            onDispose {
                registry.unregister(key)
            }
        }
        SideEffect {
            registry.updateMeta(key, currentMeta)
        }
        val idx = registry.indexOf(key)
        return isControllerMode && settingsDetailFocused && idx >= 0 && focusedItemIndex == idx
    }
}

@Composable
internal fun BindSettingsFocusEffects(
    paneKey: Any,
    registry: SettingsDetailFocusRegistry,
    uiState: InfinityUiState,
    actions: SettingsActions,
    isActivePane: Boolean,
    modalOverlayActive: Boolean
) {
    val coord = uiState.coordinator
    val currentIsActivePane by rememberUpdatedState(isActivePane)
    val currentModalOverlayActive by rememberUpdatedState(modalOverlayActive)
    val currentFocusedIdx by rememberUpdatedState(coord.focusedSettingsItemIndex)
    val currentStepDelta by rememberUpdatedState(coord.settingsStepDelta)

    LaunchedEffect(isActivePane, paneKey, registry.version) {
        if (isActivePane) {
            actions.onSetSettingsDetailItemCount(registry.itemCount)
        }
    }

    val currentMeta = if (isActivePane && coord.settingsDetailFocused && !modalOverlayActive) {
        registry.metaAt(coord.focusedSettingsItemIndex)
    } else {
        null
    }
    LaunchedEffect(
        isActivePane,
        coord.settingsDetailFocused,
        coord.focusedSettingsItemIndex,
        registry.version,
        currentMeta,
        modalOverlayActive
    ) {
        if (isActivePane) {
            actions.onUpdateFocusedSettingsMeta(currentMeta)
        }
    }

    var handledActivateNonce by remember { mutableIntStateOf(coord.settingsActivateNonce) }
    LaunchedEffect(coord.settingsActivateNonce) {
        if (coord.settingsActivateNonce > handledActivateNonce) {
            handledActivateNonce = coord.settingsActivateNonce
            if (currentIsActivePane && !currentModalOverlayActive) {
                registry.activate(currentFocusedIdx)
            }
        }
    }

    var handledStepNonce by remember { mutableIntStateOf(coord.settingsStepNonce) }
    LaunchedEffect(coord.settingsStepNonce) {
        if (coord.settingsStepNonce > handledStepNonce) {
            handledStepNonce = coord.settingsStepNonce
            if (currentIsActivePane && !currentModalOverlayActive) {
                registry.step(currentFocusedIdx, currentStepDelta)
            }
        }
    }

    var handledSecondaryNonce by remember { mutableIntStateOf(coord.settingsSecondaryNonce) }
    LaunchedEffect(coord.settingsSecondaryNonce) {
        if (coord.settingsSecondaryNonce > handledSecondaryNonce) {
            handledSecondaryNonce = coord.settingsSecondaryNonce
            if (currentIsActivePane && !currentModalOverlayActive) {
                registry.secondary(currentFocusedIdx)
            }
        }
    }

    var handledOptionsNonce by remember { mutableIntStateOf(coord.settingsOptionsNonce) }
    LaunchedEffect(coord.settingsOptionsNonce) {
        if (coord.settingsOptionsNonce > handledOptionsNonce) {
            handledOptionsNonce = coord.settingsOptionsNonce
            if (currentIsActivePane && !currentModalOverlayActive) {
                registry.options(currentFocusedIdx)
            }
        }
    }
}

private sealed interface SettingsDrillTarget {
    val depth: Int

    data object Categories : SettingsDrillTarget {
        override val depth: Int = 0
    }

    data class Subcategories(val category: SettingsCategory) : SettingsDrillTarget {
        override val depth: Int = 1
    }

    data class Options(val subcategory: SettingsSubcategory) : SettingsDrillTarget {
        override val depth: Int = 2
    }

    data object KidsStats : SettingsDrillTarget {
        override val depth: Int = 3
    }
}

@Composable
fun SettingsHostScreen(
    uiState: InfinityUiState,
    actions: SettingsActions,
    modifier: Modifier = Modifier
) {
    val accent = InfinityColors.SettingsAccent
    val coord = uiState.coordinator
    val selectedCategory = coord.selectedSettingsCategory
    val selectedSubcategory = coord.selectedSettingsSubcategory
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER
    val glyphs = buttonGlyphsFor(uiState.settings.resolvedGlyphGeneration)

    // Unified modal host across all 3 Settings levels
    var showCreateFolder by remember { mutableStateOf(false) }
    var editingFolder by remember { mutableStateOf<AppFolderInfo?>(null) }
    var pickingAppsForFolderId by remember { mutableStateOf<Long?>(null) }
    var rowOptions by remember { mutableStateOf<RowOptionsState?>(null) }
    var pendingConfirm by remember { mutableStateOf<SettingsConfirmRequest?>(null) }

    val modalOverlayActive = showCreateFolder ||
        editingFolder != null ||
        pickingAppsForFolderId != null ||
        rowOptions != null ||
        pendingConfirm != null ||
        coord.isSettingsSearchOpen

    val activeRailCategory = when {
        coord.isKidsStatsPageOpen -> SettingsCategory.CONTROLS
        selectedSubcategory != null -> SettingsCategory.parentOf(selectedSubcategory)
        selectedCategory != null -> selectedCategory
        else -> coord.focusedSettingsCategory
    }
    val isRailFocused = !coord.settingsDetailFocused && selectedSubcategory == null && !coord.isKidsStatsPageOpen && !modalOverlayActive

    val drillTarget: SettingsDrillTarget = when {
        coord.isKidsStatsPageOpen -> SettingsDrillTarget.KidsStats
        selectedSubcategory != null -> SettingsDrillTarget.Options(selectedSubcategory)
        else -> SettingsDrillTarget.Subcategories(activeRailCategory)
    }

    CompositionLocalProvider(LocalSettingsAdjustingControl provides coord.isAdjustingSettingsControl) {
    Box(
        modifier = modifier.fillMaxSize()
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            // Persistent slim smoked-glass Left Category Rail
            SettingsLeftCategoryRail(
                uiState = uiState,
                activeCategory = activeRailCategory,
                isRailFocused = isRailFocused,
                actions = actions
            )

            // Whisper-thin vertical hairline divider separating rail from detail pane
            Box(
                modifier = Modifier
                    .width(0.8.dp)
                    .fillMaxHeight()
                    .background(InfinityColors.TopLitRimWhite.copy(alpha = 0.16f))
            )

            // Full-height Right Detail Pane
            AnimatedContent(
                targetState = drillTarget,
                transitionSpec = {
                    when {
                        targetState.depth > initialState.depth -> ConsoleMotion.drillTransition(forward = true)
                        targetState.depth < initialState.depth -> ConsoleMotion.drillTransition(forward = false)
                        else -> ConsoleMotion.crossfadeTransition()
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                label = "settingsRailDetailTransition"
            ) { target ->
                when (target) {
                    SettingsDrillTarget.Categories -> {
                        SettingsCategorySubmenuPane(
                            category = activeRailCategory,
                            uiState = uiState,
                            actions = actions,
                            isActivePane = !modalOverlayActive,
                            modalOverlayActive = modalOverlayActive,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    is SettingsDrillTarget.Subcategories -> {
                        SettingsCategorySubmenuPane(
                            category = target.category,
                            uiState = uiState,
                            actions = actions,
                            isActivePane = (drillTarget == target),
                            modalOverlayActive = modalOverlayActive,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    is SettingsDrillTarget.Options -> {
                        val parentCat = SettingsCategory.parentOf(target.subcategory)
                        val isChildModeSubpage = target.subcategory == SettingsSubcategory.CHILD_AND_GUEST_MODE
                        Column(modifier = Modifier.fillMaxSize()) {
                            SettingsDetailTopHeader(
                                parentCategory = parentCat,
                                subcategory = target.subcategory,
                                titleOverride = if (isChildModeSubpage) "Child Mode" else null,
                                backLabelOverride = if (isChildModeSubpage) "Back" else null,
                                compactTitle = isChildModeSubpage,
                                centerContent = if (isChildModeSubpage) {
                                    {
                                        ChildProfileHeaderTabStrip(
                                            uiState = uiState,
                                            actions = actions
                                        )
                                    }
                                } else {
                                    null
                                },
                                isControllerMode = isControllerMode,
                                isEditingText = coord.activeTextEditId != null,
                                searchGlyph = glyphs.search,
                                onOpenSearch = {
                                    actions.onTouchInput()
                                    actions.onOpenSettingsSearch()
                                },
                                onBackToSubcategories = {
                                    actions.onTouchInput()
                                    actions.onNavigateBack()
                                }
                            )
                            SettingsSubcategoryContent(
                                subcategory = target.subcategory,
                                uiState = uiState,
                                actions = actions,
                                isActivePane = (drillTarget == target),
                                modalOverlayActive = modalOverlayActive,
                                onShowCreateFolder = { showCreateFolder = true },
                                onEditFolder = { editingFolder = it },
                                onPickFolderApps = { pickingAppsForFolderId = it },
                                onShowRowOptions = { rowOptions = it },
                                onRequestConfirm = { pendingConfirm = it },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                showInlineChildTabs = false
                            )
                        }
                    }

                    SettingsDrillTarget.KidsStats -> {
                        val parentCat = SettingsCategory.parentOf(SettingsSubcategory.CHILD_AND_GUEST_MODE)
                        Column(modifier = Modifier.fillMaxSize()) {
                            SettingsDetailTopHeader(
                                parentCategory = parentCat,
                                subcategory = SettingsSubcategory.CHILD_AND_GUEST_MODE,
                                titleOverride = "Kids Stats",
                                backLabelOverride = "Back",
                                compactTitle = true,
                                centerContent = {
                                    KidsStatsHeaderTabStrip(
                                        uiState = uiState,
                                        actions = actions
                                    )
                                },
                                isControllerMode = isControllerMode,
                                isEditingText = coord.activeTextEditId != null,
                                searchGlyph = glyphs.search,
                                onOpenSearch = {
                                    actions.onTouchInput()
                                    actions.onOpenSettingsSearch()
                                },
                                onBackToSubcategories = {
                                    actions.onTouchInput()
                                    actions.onCloseKidsStatsPage()
                                }
                            )
                            KidsStatsScreen(
                                uiState = uiState,
                                actions = actions,
                                isActivePane = (drillTarget == SettingsDrillTarget.KidsStats),
                                modalOverlayActive = modalOverlayActive,
                                onRequestConfirm = { pendingConfirm = it },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                showInlineTabBar = false
                            )
                        }
                    }
                }
            }
        }

        SettingsModalsOverlay(
            uiState = uiState,
            actions = actions,
            showCreateFolder = showCreateFolder,
            editingFolder = editingFolder,
            pickingAppsForFolderId = pickingAppsForFolderId,
            rowOptions = rowOptions,
            pendingConfirm = pendingConfirm,
            includeGlobalSearch = true,
            onDismissFolderEditor = {
                showCreateFolder = false
                editingFolder = null
            },
            onDismissFolderPicker = { pickingAppsForFolderId = null },
            onDismissRowOptions = { rowOptions = null },
            onDismissConfirm = { pendingConfirm = null }
        )
    }
    }
}

@Composable
fun SettingsCategoryNavigatorPane(
    uiState: InfinityUiState,
    actions: SettingsActions,
    modifier: Modifier = Modifier
) {
    SettingsHostScreen(uiState = uiState, actions = actions, modifier = modifier)
}

@Composable
fun SettingsSubcategoryDetailPane(
    uiState: InfinityUiState,
    actions: SettingsActions,
    modifier: Modifier = Modifier,
    subcategoryOverride: SettingsSubcategory? = null,
    isActivePane: Boolean = true
) {
    val targetSub = subcategoryOverride ?: uiState.coordinator.selectedSettingsSubcategory ?: return
    var showCreateFolder by remember { mutableStateOf(false) }
    var editingFolder by remember { mutableStateOf<AppFolderInfo?>(null) }
    var pickingAppsForFolderId by remember { mutableStateOf<Long?>(null) }
    var rowOptions by remember { mutableStateOf<RowOptionsState?>(null) }
    var pendingConfirm by remember { mutableStateOf<SettingsConfirmRequest?>(null) }

    val modalOverlayActive = showCreateFolder ||
        editingFolder != null ||
        pickingAppsForFolderId != null ||
        rowOptions != null ||
        pendingConfirm != null ||
        uiState.coordinator.isSettingsSearchOpen

    CompositionLocalProvider(LocalSettingsAdjustingControl provides uiState.coordinator.isAdjustingSettingsControl) {
    Box(modifier = modifier.fillMaxSize()) {
        SettingsSubcategoryContent(
            subcategory = targetSub,
            uiState = uiState,
            actions = actions,
            isActivePane = isActivePane,
            modalOverlayActive = modalOverlayActive,
            onShowCreateFolder = { showCreateFolder = true },
            onEditFolder = { editingFolder = it },
            onPickFolderApps = { pickingAppsForFolderId = it },
            onShowRowOptions = { rowOptions = it },
            onRequestConfirm = { pendingConfirm = it },
            modifier = Modifier.fillMaxSize(),
            showInlineChildTabs = true
        )
        SettingsModalsOverlay(
            uiState = uiState,
            actions = actions,
            showCreateFolder = showCreateFolder,
            editingFolder = editingFolder,
            pickingAppsForFolderId = pickingAppsForFolderId,
            rowOptions = rowOptions,
            pendingConfirm = pendingConfirm,
            includeGlobalSearch = false,
            onDismissFolderEditor = {
                showCreateFolder = false
                editingFolder = null
            },
            onDismissFolderPicker = { pickingAppsForFolderId = null },
            onDismissRowOptions = { rowOptions = null },
            onDismissConfirm = { pendingConfirm = null }
        )
    }
    }
}

@Composable
private fun SettingsSubcategoryContent(
    subcategory: SettingsSubcategory,
    uiState: InfinityUiState,
    actions: SettingsActions,
    isActivePane: Boolean,
    modalOverlayActive: Boolean,
    onShowCreateFolder: () -> Unit,
    onEditFolder: (AppFolderInfo) -> Unit,
    onPickFolderApps: (Long) -> Unit,
    onShowRowOptions: (RowOptionsState) -> Unit,
    onRequestConfirm: (SettingsConfirmRequest) -> Unit,
    modifier: Modifier = Modifier,
    showInlineChildTabs: Boolean = false
) {
    when (subcategory) {
        SettingsSubcategory.CHILD_AND_GUEST_MODE -> {
            if (uiState.coordinator.isKidsStatsPageOpen) {
                KidsStatsScreen(
                    uiState = uiState,
                    actions = actions,
                    isActivePane = isActivePane,
                    modalOverlayActive = modalOverlayActive,
                    onRequestConfirm = onRequestConfirm,
                    modifier = modifier,
                    showInlineTabBar = showInlineChildTabs
                )
            } else {
                ChildAndGuestModeSubpage(
                    uiState = uiState,
                    actions = actions,
                    isActivePane = isActivePane,
                    modalOverlayActive = modalOverlayActive,
                    modifier = modifier,
                    showInlineTabBar = showInlineChildTabs,
                    onRequestConfirm = onRequestConfirm
                )
            }
        }

        SettingsSubcategory.MANAGE_ALL_EMULATORS -> {
            ManageAllEmulatorsSubpage(
                uiState = uiState,
                actions = actions,
                isActivePane = isActivePane,
                modalOverlayActive = modalOverlayActive,
                modifier = modifier
            )
        }

        SettingsSubcategory.PLATFORM_FOLDERS,
        SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS,
        SettingsSubcategory.ABOUT_OVERVIEW -> {
            SettingsLazyDetailSubcategory(
                subcategory = subcategory,
                uiState = uiState,
                actions = actions,
                isActivePane = isActivePane,
                modalOverlayActive = modalOverlayActive,
                onShowCreateFolder = onShowCreateFolder,
                onEditFolder = onEditFolder,
                onPickFolderApps = onPickFolderApps,
                onShowRowOptions = onShowRowOptions,
                onRequestConfirm = onRequestConfirm,
                modifier = modifier
            )
        }

        SettingsSubcategory.SECONDARY_BOTTOM_DOCK,
        SettingsSubcategory.ROMM_ACCOUNT,
        SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT,
        SettingsSubcategory.ARTWORK_SCRAPERS -> {
            SettingsStandardDetailSubcategory(
                subcategory = subcategory,
                uiState = uiState,
                actions = actions,
                isActivePane = isActivePane,
                modalOverlayActive = modalOverlayActive,
                onRequestConfirm = onRequestConfirm,
                modifier = modifier
            )
        }

        SettingsSubcategory.STORAGE_AND_FOLDERS,
        SettingsSubcategory.LIBRARY_SCANNING,
        SettingsSubcategory.BACKUP_AND_RESTORE,
        SettingsSubcategory.DISPLAY_MODE,
        SettingsSubcategory.IN_GAME_COMPANION,
        SettingsSubcategory.ARTWORK_AND_SCRAPING,
        SettingsSubcategory.EMULATOR_AUTO_SETUP,
        SettingsSubcategory.SYSTEM_PERMISSIONS,
        SettingsSubcategory.CONTROLLER_MAPPING,
        SettingsSubcategory.ANALOG_SENSITIVITY,
        SettingsSubcategory.APPEARANCE_AND_THEME,
        SettingsSubcategory.SETUP_WIZARD_RESET -> {
            SettingsOptionMenuPane(
                subcategory = subcategory,
                uiState = uiState,
                actions = actions,
                isActivePane = isActivePane,
                modalOverlayActive = modalOverlayActive,
                onRequestConfirm = onRequestConfirm,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun SettingsModalsOverlay(
    uiState: InfinityUiState,
    actions: SettingsActions,
    showCreateFolder: Boolean,
    editingFolder: AppFolderInfo?,
    pickingAppsForFolderId: Long?,
    rowOptions: RowOptionsState?,
    pendingConfirm: SettingsConfirmRequest?,
    includeGlobalSearch: Boolean,
    onDismissFolderEditor: () -> Unit,
    onDismissFolderPicker: () -> Unit,
    onDismissRowOptions: () -> Unit,
    onDismissConfirm: () -> Unit
) {
    val coord = uiState.coordinator
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER

    if (showCreateFolder || editingFolder != null) {
        FolderEditorDialog(
            title = if (editingFolder == null) "Create Console Menu Folder" else "Edit Folder",
            initialName = editingFolder?.entity?.name.orEmpty(),
            initialAccentHex = editingFolder?.entity?.accentHex ?: "#38BDF8",
            isControllerMode = isControllerMode,
            buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
            activeTextEditId = coord.activeTextEditId,
            modalActionNonce = coord.overlayModalActionNonce,
            modalLastAction = coord.overlayModalLastAction,
            onSetActiveOverlayModal = actions.onSetActiveOverlayModal,
            onBeginTextEdit = actions.onBeginTextEdit,
            onEndTextEdit = actions.onEndTextEdit,
            onTouchInput = actions.onTouchInput,
            onDismiss = onDismissFolderEditor,
            onSave = { name, hex ->
                if (editingFolder == null) {
                    actions.onCreateAppFolder(name, hex)
                } else {
                    actions.onRenameAppFolder(editingFolder.entity.id, name, hex)
                }
                onDismissFolderEditor()
            }
        )
    }

    val folderToPick = pickingAppsForFolderId?.let { id ->
        uiState.appFolders.firstOrNull { it.entity.id == id }
    }
    if (folderToPick != null) {
        FolderAppPickerDialog(
            folderInfo = folderToPick,
            allApps = uiState.androidApps,
            isControllerMode = isControllerMode,
            buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
            activeTextEditId = coord.activeTextEditId,
            modalActionNonce = coord.overlayModalActionNonce,
            modalLastAction = coord.overlayModalLastAction,
            onSetActiveOverlayModal = actions.onSetActiveOverlayModal,
            onBeginTextEdit = actions.onBeginTextEdit,
            onEndTextEdit = actions.onEndTextEdit,
            onTouchInput = actions.onTouchInput,
            onToggleApp = { pkg, member ->
                actions.onSetAppInFolder(folderToPick.entity.id, pkg, member)
            },
            onDismiss = onDismissFolderPicker
        )
    }

    val activeOptions = rowOptions
    if (activeOptions != null) {
        var optFocus by remember(activeOptions) { mutableIntStateOf(0) }
        DisposableEffect(activeOptions) {
            actions.onSetActiveOverlayModal("settings_row_options")
            onDispose { actions.onSetActiveOverlayModal(null) }
        }
        var handledOptNonce by remember(activeOptions) { mutableIntStateOf(coord.overlayModalActionNonce) }
        LaunchedEffect(coord.overlayModalActionNonce) {
            if (coord.overlayModalActionNonce > handledOptNonce) {
                handledOptNonce = coord.overlayModalActionNonce
                when (coord.overlayModalLastAction) {
                    ModalGamepadCommand.UP ->
                        optFocus = (optFocus - 1).coerceAtLeast(0)
                    ModalGamepadCommand.DOWN ->
                        optFocus = (optFocus + 1).coerceAtMost((activeOptions.options.size - 1).coerceAtLeast(0))
                    ModalGamepadCommand.CONFIRM -> {
                        activeOptions.options.getOrNull(optFocus)?.let { chosen ->
                            onDismissRowOptions()
                            activeOptions.onSelect(chosen)
                        }
                    }
                    ModalGamepadCommand.BACK -> onDismissRowOptions()
                    else -> Unit
                }
            }
        }
        ConsoleOptionsOverlay(
            title = activeOptions.title,
            subtitle = activeOptions.subtitle,
            options = activeOptions.options,
            isControllerMode = isControllerMode,
            focusedIndex = optFocus,
            buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
            onSelectOption = { chosen ->
                onDismissRowOptions()
                activeOptions.onSelect(chosen)
            },
            onDismiss = onDismissRowOptions,
            onTouchInput = actions.onTouchInput
        )
    }

    val activeConfirm = pendingConfirm
    if (activeConfirm != null) {
        SettingsConfirmActionOverlay(
            request = activeConfirm,
            uiState = uiState,
            actions = actions,
            onDismiss = onDismissConfirm
        )
    }

    if (includeGlobalSearch && coord.isSettingsSearchOpen) {
        SettingsSearchOverlay(
            uiState = uiState,
            actions = actions
        )
    }
}

@Composable
private fun SettingsDetailTopHeader(
    parentCategory: SettingsCategory,
    subcategory: SettingsSubcategory,
    isControllerMode: Boolean,
    isEditingText: Boolean,
    searchGlyph: String,
    onOpenSearch: () -> Unit,
    onBackToSubcategories: () -> Unit,
    titleOverride: String? = null,
    backLabelOverride: String? = null,
    compactTitle: Boolean = false,
    centerContent: (@Composable () -> Unit)? = null
) {
    val accent = InfinityColors.SettingsAccent
    val secondary = InfinityColors.SettingsSecondary
    Surface(
        color = InfinityColors.SmokedGlassTop.copy(alpha = 0.72f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            if (centerContent == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = UiTokens.SettingsListHorizontalPadding,
                            end = 152.dp,
                            top = 8.dp,
                            bottom = 6.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!isControllerMode) {
                        ConsoleOsActionButton(
                            label = backLabelOverride ?: if (parentCategory.subcategories.size <= 1) "Settings" else parentCategory.label,
                            leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                            accent = accent,
                            primary = false,
                            compact = true,
                            onClick = onBackToSubcategories,
                            modifier = Modifier.testTag("settings_inline_back_button")
                        )
                    }
                    InfinityIconBadge(
                        icon = settingsCategoryIcon(parentCategory),
                        accent = accent,
                        size = 24.dp,
                        iconSize = 14.dp,
                        cornerRadius = 7.dp
                    )
                    Text(
                        text = parentCategory.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = accent.copy(alpha = 0.90f),
                        maxLines = 1
                    )
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = secondary.copy(alpha = 0.72f),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = titleOverride ?: subcategory.label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (isEditingText) {
                        InfinityPillBadge(text = "EDITING", accent = secondary, filled = true)
                    } else {
                        HeaderShortcutIconButton(
                            icon = Icons.Rounded.Search,
                            contentDescription = "Search Settings",
                            shortcutGlyph = searchGlyph,
                            glyphGeneration = LocalButtonGlyphGeneration.current,
                            accentColor = accent,
                            onClick = onOpenSearch
                        )
                    }
                }
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val useSingleLine = maxWidth >= 620.dp
                    if (useSingleLine) {
                        val sideReserve = if (!isControllerMode) 152.dp else 124.dp
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = UiTokens.SettingsListHorizontalPadding, vertical = 5.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .widthIn(max = sideReserve),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                if (!isControllerMode) {
                                    ConsoleOsActionButton(
                                        label = backLabelOverride ?: "Back",
                                        leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                                        accent = accent,
                                        primary = false,
                                        compact = true,
                                        onClick = onBackToSubcategories,
                                        modifier = Modifier.testTag("settings_inline_back_button")
                                    )
                                } else {
                                    InfinityIconBadge(
                                        icon = settingsCategoryIcon(parentCategory),
                                        accent = accent,
                                        size = 24.dp,
                                        iconSize = 14.dp,
                                        cornerRadius = 7.dp
                                    )
                                }
                                if (!compactTitle) {
                                    Text(
                                        text = parentCategory.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = accent.copy(alpha = 0.90f),
                                        maxLines = 1
                                    )
                                    Icon(
                                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = secondary.copy(alpha = 0.72f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = titleOverride ?: subcategory.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = InfinityColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = sideReserve + 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                centerContent()
                            }

                            Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                                if (isEditingText) {
                                    InfinityPillBadge(text = "EDITING", accent = secondary, filled = true)
                                } else {
                                    HeaderShortcutIconButton(
                                        icon = Icons.Rounded.Search,
                                        contentDescription = "Search Settings",
                                        shortcutGlyph = searchGlyph,
                                        glyphGeneration = LocalButtonGlyphGeneration.current,
                                        accentColor = accent,
                                        onClick = onOpenSearch
                                    )
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = UiTokens.SettingsListHorizontalPadding, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (!isControllerMode) {
                                    ConsoleOsActionButton(
                                        label = backLabelOverride ?: "Back",
                                        leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                                        accent = accent,
                                        primary = false,
                                        compact = true,
                                        onClick = onBackToSubcategories,
                                        modifier = Modifier.testTag("settings_inline_back_button")
                                    )
                                }
                                InfinityIconBadge(
                                    icon = settingsCategoryIcon(parentCategory),
                                    accent = accent,
                                    size = 24.dp,
                                    iconSize = 14.dp,
                                    cornerRadius = 7.dp
                                )
                                Text(
                                    text = titleOverride ?: subcategory.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = InfinityColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isEditingText) {
                                    InfinityPillBadge(text = "EDITING", accent = secondary, filled = true)
                                } else {
                                    HeaderShortcutIconButton(
                                        icon = Icons.Rounded.Search,
                                        contentDescription = "Search Settings",
                                        shortcutGlyph = searchGlyph,
                                        glyphGeneration = LocalButtonGlyphGeneration.current,
                                        accentColor = accent,
                                        onClick = onOpenSearch
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                centerContent()
                            }
                        }
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = InfinityColors.BorderSubtle)
        }
    }
}
