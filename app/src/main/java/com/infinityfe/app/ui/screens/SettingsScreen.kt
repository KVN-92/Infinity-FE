package com.infinityfe.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.db.CustomEmulatorEntity
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.prefs.RommAuthMode
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.ui.components.ConsoleActionBadge
import com.infinityfe.app.ui.components.ConsoleOptionItem
import com.infinityfe.app.ui.components.ConsoleOptionsOverlay
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.CustomEmulatorDialog
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.neonAmbientBackdrop
import com.infinityfe.app.ui.viewmodel.AppFolderInfo
import com.infinityfe.app.ui.viewmodel.InfinityUiState

internal val NEON_THEME_SWATCHES = listOf(
    "#22D3EE" to "Neon Cyan",
    "#A855F7" to "Neon Violet",
    "#E879F9" to "Neon Magenta",
    "#22C55E" to "Neon Lime",
    "#F59E0B" to "Amber Gold",
    "#EF4444" to "Crimson Edge"
)

data class SettingsActions(
    val onSelectCategory: (SettingsCategory?) -> Unit,
    val onSelectSubcategory: (SettingsSubcategory?) -> Unit,
    val onNavigateBack: () -> Unit,
    val onSetSettingsDetailItemCount: (Int) -> Unit,
    val onPickRomRootTree: () -> Unit,
    val onPickMediaRootTree: () -> Unit,
    val onClearMediaRoot: () -> Unit,
    val onPickPlatformFolder: (platformId: String) -> Unit,
    val onClearPlatformFolder: (platformId: String) -> Unit = {},
    val onRequestAllFilesAccess: () -> Unit,
    val onTriggerScan: () -> Unit,
    val onTriggerFullRescan: () -> Unit,
    val onCancelScan: () -> Unit,
    val onSetScreenMode: (ScreenMode) -> Unit,
    val onToggleScreenSwap: () -> Unit,
    val onOpenDockSlotPicker: (Int) -> Unit = {},
    val onClearBottomDockSlot: (Int) -> Unit = {},
    val onClearAllBottomDockSlots: () -> Unit = {},
    val onSetPreferredSecondaryDisplayId: (Int?) -> Unit,
    val onReopenSecondaryScreen: () -> Unit,
    val onSetCompanionEnabled: (Boolean) -> Unit,
    val onSetAutoYieldDualScreenEmulators: (Boolean) -> Unit,
    val onSetCompanionDimOled: (Boolean) -> Unit,
    val onSetAutoImportLocalMedia: (Boolean) -> Unit,
    val onSaveScraperCredentials: (steamGridKey: String, ssUser: String, ssPass: String) -> Unit,
    val onTriggerBatchScrape: (onlyMissing: Boolean) -> Unit,
    val onCancelBatchScrape: () -> Unit,
    val onSetPlatformDefaultEmulator: (platformId: String, emulatorId: String?) -> Unit,
    val onOpenPlatformEmulatorPicker: (platformId: String) -> Unit = {},
    val onAutoDetectEmulators: () -> Unit = {},
    val onAssignManualAppToPlatform: (platformId: String, app: AndroidAppInfo) -> Unit = { _, _ -> },
    val onAssignManualCoreToPlatform: (platformId: String, corePath: String, coreLabel: String?) -> Unit = { _, _, _ -> },
    val onSaveCustomEmulator: (CustomEmulatorEntity) -> Unit,
    val onDeleteCustomEmulator: (String) -> Unit,
    val onRefreshInstalledApps: () -> Unit,
    val onSetAppPinnedGame: (packageName: String, pinned: Boolean) -> Unit,
    val onToggleAppHidden: (packageName: String) -> Unit,
    val onCreateAppFolder: (name: String, accentHex: String) -> Unit,
    val onRenameAppFolder: (folderId: Long, name: String, accentHex: String) -> Unit,
    val onDeleteAppFolder: (folderId: Long) -> Unit,
    val onSetAppInFolder: (folderId: Long, packageName: String, member: Boolean) -> Unit,
    val onSetButtonGlyphStyle: (ButtonGlyphStyle) -> Unit,
    val onSetSwapConfirmBackButtons: (Boolean) -> Unit = {},
    val onSetHapticFeedbackEnabled: (Boolean) -> Unit = {},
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
    val onExportBackup: () -> Unit,
    val onImportBackup: () -> Unit,
    val onExportDiagnosticsLog: () -> Unit,
    val onClearDiagnosticLogs: () -> Unit,
    val onTouchInput: () -> Unit,
    val onBeginTextEdit: (String) -> Unit = {},
    val onEndTextEdit: (String?) -> Unit = {},
    val onUpdateFocusedSettingsMeta: (FocusedSettingsItemMeta?) -> Unit = {},
    val onSetActiveOverlayModal: (String?) -> Unit = {}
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

    fun indexOf(key: String): Int = sortedKeys.indexOf(key)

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
        @Suppress("UNUSED_EXPRESSION")
        registry.version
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
    LaunchedEffect(isActivePane, coord.settingsDetailFocused, coord.focusedSettingsItemIndex, registry.version, currentMeta, modalOverlayActive) {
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

@Composable
fun SettingsHostScreen(
    uiState: InfinityUiState,
    actions: SettingsActions,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val coord = uiState.coordinator
    val selectedCategory = coord.selectedSettingsCategory
    val selectedSubcategory = coord.selectedSettingsSubcategory
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER

    // Single unified modal host across both inline categories and slide-in subpages
    var showCreateCustomEmu by remember { mutableStateOf(false) }
    var editingCustomEmu by remember { mutableStateOf<CustomEmulatorEntity?>(null) }
    var showCreateFolder by remember { mutableStateOf(false) }
    var editingFolder by remember { mutableStateOf<AppFolderInfo?>(null) }
    var pickingAppsForFolderId by remember { mutableStateOf<Long?>(null) }
    var rowOptions by remember { mutableStateOf<RowOptionsState?>(null) }

    val modalOverlayActive = showCreateCustomEmu ||
        editingCustomEmu != null ||
        showCreateFolder ||
        editingFolder != null ||
        pickingAppsForFolderId != null ||
        rowOptions != null

    Box(
        modifier = modifier
            .fillMaxSize()
            .neonAmbientBackdrop(accent)
    ) {
        AnimatedContent(
            targetState = selectedSubcategory,
            transitionSpec = {
                when {
                    initialState == null && targetState != null -> ConsoleMotion.drillTransition(forward = true)
                    initialState != null && targetState == null -> ConsoleMotion.drillTransition(forward = false)
                    else -> ConsoleMotion.crossfadeTransition()
                }
            },
            label = "settingsSubpageSlideTransition"
        ) { targetSubcategory ->
            if (targetSubcategory != null) {
                val parentCat = SettingsCategory.parentOf(targetSubcategory)
                Column(modifier = Modifier.fillMaxSize()) {
                    SettingsDetailTopHeader(
                        parentCategory = parentCat,
                        subcategory = targetSubcategory,
                        isControllerMode = isControllerMode,
                        isEditingText = coord.activeTextEditId != null,
                        onBackToSubcategories = {
                            actions.onTouchInput()
                            actions.onSelectSubcategory(null)
                        }
                    )
                    SettingsSubcategoryContent(
                        subcategory = targetSubcategory,
                        uiState = uiState,
                        actions = actions,
                        isActivePane = (targetSubcategory == selectedSubcategory),
                        modalOverlayActive = modalOverlayActive,
                        onShowCreateFolder = { showCreateFolder = true },
                        onEditFolder = { editingFolder = it },
                        onPickFolderApps = { pickingAppsForFolderId = it },
                        onShowRowOptions = { rowOptions = it },
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                }
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val activeCategory = selectedCategory ?: coord.focusedSettingsCategory
                    val isCompact = maxWidth < 560.dp
                    val collapseSidebar = isCompact || (isControllerMode && coord.settingsDetailFocused)

                    Row(modifier = Modifier.fillMaxSize()) {
                        SettingsAnimatedSidebar(
                            uiState = uiState,
                            activeCategory = activeCategory,
                            collapsed = collapseSidebar,
                            onSelectCategory = { cat ->
                                actions.onTouchInput()
                                actions.onSelectCategory(cat)
                            }
                        )
                        VerticalDivider(
                            thickness = 1.dp,
                            color = InfinityColors.BorderSubtle,
                            modifier = Modifier.fillMaxHeight().width(1.dp)
                        )
                        AnimatedContent(
                            targetState = activeCategory,
                            transitionSpec = {
                                val dir = targetState.ordinal.compareTo(initialState.ordinal).let {
                                    if (it == 0) 1 else it
                                }
                                (slideInVertically(animationSpec = ConsoleMotion.IntOffsetSpring) { dir * (it * 0.12f).toInt().coerceAtLeast(18) } +
                                    fadeIn(animationSpec = tween(140)))
                                    .togetherWith(
                                        slideOutVertically(animationSpec = tween(105)) { -dir * (it * 0.08f).toInt().coerceAtLeast(12) } +
                                            fadeOut(animationSpec = tween(95))
                                    )
                                    .using(SizeTransform(clip = false))
                            },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            label = "settingsCategoryInlineContent"
                        ) { targetCategory ->
                            SettingsCategoryInlinePane(
                                category = targetCategory,
                                uiState = uiState,
                                actions = actions,
                                isActivePane = (targetCategory == activeCategory && selectedSubcategory == null),
                                dimUnfocused = isControllerMode && !coord.settingsDetailFocused,
                                modalOverlayActive = modalOverlayActive,
                                onShowCreateCustomEmu = { showCreateCustomEmu = true },
                                onEditCustomEmu = { editingCustomEmu = it },
                                onShowRowOptions = { rowOptions = it },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }

        // Unified Settings Modal Host
        SettingsModalsOverlay(
            uiState = uiState,
            actions = actions,
            showCreateCustomEmu = showCreateCustomEmu,
            editingCustomEmu = editingCustomEmu,
            showCreateFolder = showCreateFolder,
            editingFolder = editingFolder,
            pickingAppsForFolderId = pickingAppsForFolderId,
            rowOptions = rowOptions,
            onDismissCustomEmu = {
                showCreateCustomEmu = false
                editingCustomEmu = null
            },
            onDismissFolderEditor = {
                showCreateFolder = false
                editingFolder = null
            },
            onDismissFolderPicker = { pickingAppsForFolderId = null },
            onDismissRowOptions = { rowOptions = null }
        )
    }
}

@Composable
fun SettingsCategoryNavigatorPane(
    uiState: InfinityUiState,
    actions: SettingsActions,
    @Suppress("UNUSED_PARAMETER") inlineDetail: Boolean = true,
    modifier: Modifier = Modifier
) {
    SettingsHostScreen(uiState = uiState, actions = actions, modifier = modifier)
}

@Composable
fun SettingsSubcategoryDetailPane(
    uiState: InfinityUiState,
    actions: SettingsActions,
    subcategoryOverride: SettingsSubcategory? = null,
    isActivePane: Boolean = true,
    modifier: Modifier = Modifier
) {
    val targetSub = subcategoryOverride ?: uiState.coordinator.selectedSettingsSubcategory ?: return
    var showCreateFolder by remember { mutableStateOf(false) }
    var editingFolder by remember { mutableStateOf<AppFolderInfo?>(null) }
    var pickingAppsForFolderId by remember { mutableStateOf<Long?>(null) }
    var rowOptions by remember { mutableStateOf<RowOptionsState?>(null) }

    val modalOverlayActive = showCreateFolder ||
        editingFolder != null ||
        pickingAppsForFolderId != null ||
        rowOptions != null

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
            modifier = Modifier.fillMaxSize()
        )
        SettingsModalsOverlay(
            uiState = uiState,
            actions = actions,
            showCreateCustomEmu = false,
            editingCustomEmu = null,
            showCreateFolder = showCreateFolder,
            editingFolder = editingFolder,
            pickingAppsForFolderId = pickingAppsForFolderId,
            rowOptions = rowOptions,
            onDismissCustomEmu = {},
            onDismissFolderEditor = {
                showCreateFolder = false
                editingFolder = null
            },
            onDismissFolderPicker = { pickingAppsForFolderId = null },
            onDismissRowOptions = { rowOptions = null }
        )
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
    modifier: Modifier = Modifier
) {
    when (subcategory) {
        SettingsSubcategory.PLATFORM_EMULATORS -> {
            SettingsEmulatorSelectorPane(
                uiState = uiState,
                actions = actions,
                isActivePane = isActivePane,
                modalOverlayActive = modalOverlayActive,
                modifier = modifier
            )
        }

        SettingsSubcategory.PLATFORM_FOLDERS,
        SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS,
        SettingsSubcategory.DIAGNOSTICS_LOGS -> {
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
                modifier = modifier
            )
        }

        else -> {
            SettingsStandardDetailSubcategory(
                subcategory = subcategory,
                uiState = uiState,
                actions = actions,
                isActivePane = isActivePane,
                modalOverlayActive = modalOverlayActive,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun SettingsModalsOverlay(
    uiState: InfinityUiState,
    actions: SettingsActions,
    showCreateCustomEmu: Boolean,
    editingCustomEmu: CustomEmulatorEntity?,
    showCreateFolder: Boolean,
    editingFolder: AppFolderInfo?,
    pickingAppsForFolderId: Long?,
    rowOptions: RowOptionsState?,
    onDismissCustomEmu: () -> Unit,
    onDismissFolderEditor: () -> Unit,
    onDismissFolderPicker: () -> Unit,
    onDismissRowOptions: () -> Unit
) {
    val coord = uiState.coordinator
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER
    val platformsList = remember(uiState.platforms) { uiState.platforms.map { it.platform } }

    if (showCreateCustomEmu || editingCustomEmu != null) {
        CustomEmulatorDialog(
            initial = editingCustomEmu,
            installedApps = uiState.androidApps,
            detectedCores = uiState.emulatorScanResult.detectedCores,
            platforms = platformsList,
            isControllerMode = isControllerMode,
            buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
            activeTextEditId = coord.activeTextEditId,
            modalActionNonce = coord.overlayModalActionNonce,
            modalLastAction = coord.overlayModalLastAction,
            onSetActiveOverlayModal = actions.onSetActiveOverlayModal,
            onBeginTextEdit = actions.onBeginTextEdit,
            onEndTextEdit = actions.onEndTextEdit,
            onTouchInput = actions.onTouchInput,
            onDismiss = onDismissCustomEmu,
            onSave = { entity ->
                actions.onSaveCustomEmulator(entity)
                onDismissCustomEmu()
            }
        )
    }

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
                    com.infinityfe.app.display.ModalGamepadCommand.UP ->
                        optFocus = (optFocus - 1).coerceAtLeast(0)
                    com.infinityfe.app.display.ModalGamepadCommand.DOWN ->
                        optFocus = (optFocus + 1).coerceAtMost((activeOptions.options.size - 1).coerceAtLeast(0))
                    com.infinityfe.app.display.ModalGamepadCommand.CONFIRM -> {
                        activeOptions.options.getOrNull(optFocus)?.let { chosen ->
                            onDismissRowOptions()
                            activeOptions.onSelect(chosen)
                        }
                    }
                    com.infinityfe.app.display.ModalGamepadCommand.BACK -> onDismissRowOptions()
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
}

@Composable
private fun SettingsDetailTopHeader(
    parentCategory: SettingsCategory,
    subcategory: SettingsSubcategory,
    isControllerMode: Boolean,
    isEditingText: Boolean,
    onBackToSubcategories: () -> Unit
) {
    val accent = LocalAccentColor.current
    Surface(
        color = InfinityColors.SurfaceObsidian,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isControllerMode) {
                    ConsoleOsActionButton(
                        label = parentCategory.label,
                        leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                        accent = accent,
                        primary = false,
                        compact = true,
                        onClick = onBackToSubcategories,
                        modifier = Modifier.testTag("settings_inline_back_button")
                    )
                }
                Icon(Icons.Rounded.Settings, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Text(
                    text = parentCategory.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = InfinityColors.TextSecondary,
                    maxLines = 1
                )
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = InfinityColors.TextMuted,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = subcategory.label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isEditingText) {
                    ConsoleActionBadge(text = "EDITING", accent = accent, solid = true)
                }
            }
            HorizontalDivider(thickness = 1.dp, color = InfinityColors.BorderSubtle)
        }
    }
}

private fun settingsCategoryIcon(category: SettingsCategory): ImageVector = when (category) {
    SettingsCategory.LIBRARY -> Icons.Rounded.FolderOpen
    SettingsCategory.EMULATORS -> Icons.Rounded.SportsEsports
    SettingsCategory.DISPLAY -> Icons.Rounded.Devices
    SettingsCategory.CONTROLS -> Icons.Rounded.Gamepad
    SettingsCategory.ACCOUNTS -> Icons.Rounded.AccountCircle
    SettingsCategory.SYSTEM -> Icons.Rounded.Settings
}

@Composable
private fun SettingsAnimatedSidebar(
    uiState: InfinityUiState,
    activeCategory: SettingsCategory,
    collapsed: Boolean,
    onSelectCategory: (SettingsCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val coord = uiState.coordinator
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER
    val sidebarHasFocus = isControllerMode && !coord.settingsDetailFocused

    val sidebarWidth by animateDpAsState(
        targetValue = if (collapsed) 60.dp else 216.dp,
        animationSpec = ConsoleMotion.DpFocusSpring,
        label = "settingsSidebarWidth"
    )

    // Memoize sidebar summary badges outside focus index changes for zero frame drops
    val summaries = remember(
        uiState.allGamesCount,
        uiState.platforms,
        uiState.customEmulators.size,
        uiState.emulatorScanResult,
        uiState.settings.screenMode,
        uiState.isVerticalTestActive,
        uiState.settings.dynamicAccentEnabled,
        uiState.settings.buttonGlyphStyle,
        uiState.rommState.isConnected,
        uiState.raState.isLoggedIn,
        uiState.androidApps.size,
        uiState.diagnosticLogs.size
    ) {
        val emuOverrides = uiState.platforms.count { it.platform.defaultEmulatorId != null }
        val scan = uiState.emulatorScanResult
        val connectedServices = (if (uiState.rommState.isConnected) 1 else 0) + (if (uiState.raState.isLoggedIn) 1 else 0)
        mapOf(
            SettingsCategory.LIBRARY to "${uiState.allGamesCount} ROMs indexed",
            SettingsCategory.EMULATORS to when {
                scan.detectedCoreCount > 0 -> "${scan.detectedCoreCount} cores • ${scan.detectedStandaloneCount} apps"
                scan.detectedStandaloneCount > 0 -> "${scan.detectedStandaloneCount} apps • $emuOverrides set"
                emuOverrides > 0 -> "$emuOverrides assigned"
                else -> "Auto • ${uiState.customEmulators.size} custom"
            },
            SettingsCategory.DISPLAY to when {
                uiState.isVerticalTestActive -> "Portrait Test"
                uiState.settings.screenMode == ScreenMode.AUTO_DUAL -> "Dual Screen"
                else -> "Single Screen"
            },
            SettingsCategory.CONTROLS to if (uiState.settings.buttonGlyphStyle == ButtonGlyphStyle.XBOX) "Xbox Glyphs" else "Nintendo Glyphs",
            SettingsCategory.ACCOUNTS to if (connectedServices > 0) "$connectedServices connected" else "Setup services",
            SettingsCategory.SYSTEM to "${uiState.androidApps.size} apps • ${uiState.diagnosticLogs.size} logs"
        )
    }

    Column(
        modifier = modifier
            .width(sidebarWidth)
            .fillMaxHeight()
            .background(InfinityColors.ObsidianBase.copy(alpha = 0.92f))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = if (collapsed) 8.dp else 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        SettingsCategory.entries.forEach { category ->
            val isActive = category == activeCategory
            val isFocused = sidebarHasFocus && isActive
            val bgColor by animateColorAsState(
                targetValue = when {
                    isFocused -> accent.copy(alpha = 0.22f)
                    isActive -> accent.copy(alpha = 0.13f)
                    else -> Color.Transparent
                },
                animationSpec = ConsoleMotion.MicroColorSpec,
                label = "sidebarItemBg"
            )
            val borderColor by animateColorAsState(
                targetValue = when {
                    isFocused -> accent
                    isActive -> accent.copy(alpha = 0.50f)
                    else -> Color.Transparent
                },
                animationSpec = ConsoleMotion.MicroColorSpec,
                label = "sidebarItemBorder"
            )
            val shape = RoundedCornerShape(10.dp)

            Surface(
                shape = shape,
                color = bgColor,
                border = BorderStroke(if (isFocused) 1.5.dp else 1.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .testTag("settings_category_${category.name.lowercase()}")
                    .semantics {
                        role = Role.Tab
                        selected = isActive
                    }
                    .focusProperties { canFocus = false }
                    .clickable { onSelectCategory(category) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (collapsed) 0.dp else 10.dp,
                            vertical = 10.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.spacedBy(10.dp)
                ) {
                    if (isActive && !collapsed) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(22.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(accent)
                        )
                    }
                    Icon(
                        imageVector = settingsCategoryIcon(category),
                        contentDescription = category.label,
                        tint = if (isActive) accent else InfinityColors.TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    AnimatedVisibility(
                        visible = !collapsed,
                        enter = fadeIn(tween(130)) + expandHorizontally(tween(150)),
                        exit = fadeOut(tween(90)) + shrinkHorizontally(tween(120))
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = category.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (isActive) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = summaries[category].orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isActive) accent.copy(alpha = 0.9f) else InfinityColors.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
