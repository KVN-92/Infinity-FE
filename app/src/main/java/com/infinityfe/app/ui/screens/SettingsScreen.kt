package com.infinityfe.app.ui.screens

import android.os.Build
import android.os.Environment
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.db.CustomEmulatorEntity
import com.infinityfe.app.data.prefs.BOTTOM_DOCK_SLOT_COUNT
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.prefs.RommAuthMode
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.diagnostics.LogCategory
import com.infinityfe.app.display.ConsoleCategory
import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.ModalGamepadCommand
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.display.classifyThorDisplay
import com.infinityfe.app.emulator.EmulatorCatalog
import com.infinityfe.app.ui.components.ButtonPrompt
import com.infinityfe.app.ui.components.ButtonPromptBar
import com.infinityfe.app.ui.components.ConsoleActionBadge
import com.infinityfe.app.ui.components.ConsoleActionRow
import com.infinityfe.app.ui.components.ConsoleModalBackdrop
import com.infinityfe.app.ui.components.ConsoleOptionItem
import com.infinityfe.app.ui.components.ConsoleOptionsOverlay
import com.infinityfe.app.ui.components.ConsoleSettingsSectionHeader
import com.infinityfe.app.ui.components.ConsoleStepperRow
import com.infinityfe.app.ui.components.ConsoleToggleRow
import com.infinityfe.app.ui.components.ControllerSearchBar
import com.infinityfe.app.ui.components.ControllerTextFieldRow
import com.infinityfe.app.ui.components.CustomEmulatorDialog
import com.infinityfe.app.ui.components.highContrastOnAccent
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.viewmodel.AppFolderInfo
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class SettingsActions(
    val onSelectCategory: (SettingsCategory?) -> Unit,
    val onSelectSubcategory: (SettingsSubcategory?) -> Unit,
    val onNavigateBack: () -> Unit,
    val onSetSettingsDetailItemCount: (Int) -> Unit,
    val onPickRomRootTree: () -> Unit,
    val onSetManualRomRootPath: (String) -> Unit,
    val onPickMediaRootTree: () -> Unit,
    val onSetManualMediaRootPath: (String) -> Unit,
    val onClearMediaRoot: () -> Unit,
    val onPickPlatformFolder: (platformId: String) -> Unit,
    val onRequestAllFilesAccess: () -> Unit,
    val onTriggerScan: () -> Unit,
    val onTriggerFullRescan: () -> Unit,
    val onCancelScan: () -> Unit,
    val onSetUseSortedConsolesFolder: (Boolean) -> Unit,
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
    val onSetDeckCompactListMode: (Boolean) -> Unit = {},
    val onSetHomeLauncherEnabled: (Boolean) -> Unit,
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

    fun register(key: String, order: Int, action: () -> Unit) {
        register(
            key = key,
            order = order,
            meta = null,
            onStep = null,
            onSecondary = null,
            onOptions = null,
            action = action
        )
    }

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

private class DetailFocusScope(
    val registry: SettingsDetailFocusRegistry,
    val isControllerMode: Boolean,
    val settingsDetailFocused: Boolean,
    val focusedItemIndex: Int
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

        DisposableEffect(registry, key, order, meta) {
            registry.register(
                key = key,
                order = order,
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
        @Suppress("UNUSED_EXPRESSION")
        registry.version
        val idx = registry.indexOf(key)
        return isControllerMode && settingsDetailFocused && idx >= 0 && focusedItemIndex == idx
    }
}

private sealed class PlatformScopeFilter(val label: String) {
    data object Populated : PlatformScopeFilter("Populated Consoles")
    data object All : PlatformScopeFilter("All 85 Consoles")
    data class Category(val cat: ConsoleCategory) : PlatformScopeFilter(cat.displayName)

    companion object {
        val ordered: List<PlatformScopeFilter> = listOf(Populated, All) + ConsoleCategory.entries.map(::Category)
    }
}

private enum class InstalledAppScopeFilter(val label: String) {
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
        val badgeText: String = "A Open",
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
fun SettingsHostScreen(
    uiState: InfinityUiState,
    actions: SettingsActions,
    modifier: Modifier = Modifier
) {
    val coord = uiState.coordinator
    val selectedCategory = coord.selectedSettingsCategory
    val selectedSubcategory = coord.selectedSettingsSubcategory
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER

    if (selectedSubcategory != null) {
        val parentCat = SettingsCategory.parentOf(selectedSubcategory)
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(InfinityColors.OledBlack)
        ) {
            SettingsDetailTopHeader(
                parentCategory = parentCat,
                subcategory = selectedSubcategory,
                isControllerMode = isControllerMode,
                isEditingText = coord.activeTextEditId != null,
                onBackToSubcategories = {
                    actions.onTouchInput()
                    actions.onSelectSubcategory(null)
                }
            )
            SettingsSubcategoryDetailPane(
                uiState = uiState,
                actions = actions,
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
        }
        return
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(InfinityColors.OledBlack)
    ) {
        val useMasterDetail = maxWidth >= 560.dp
        if (useMasterDetail) {
            val activeCategory = selectedCategory ?: coord.focusedSettingsCategory
            val leftActive = !isControllerMode || selectedCategory == null
            val rightActive = !isControllerMode || (selectedCategory != null && !coord.settingsDetailFocused)

            Row(modifier = Modifier.fillMaxSize()) {
                SettingsCategoriesListPane(
                    uiState = uiState,
                    activeCategory = activeCategory,
                    dimUnfocused = isControllerMode && !leftActive,
                    onSelectCategory = { cat ->
                        actions.onTouchInput()
                        actions.onSelectCategory(cat)
                    },
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight()
                )
                VerticalDivider(
                    thickness = 1.dp,
                    color = InfinityColors.BorderSubtle,
                    modifier = Modifier.fillMaxHeight().width(1.dp)
                )
                SettingsSubcategoriesListPane(
                    uiState = uiState,
                    category = activeCategory,
                    showBackButton = false,
                    dimUnfocused = isControllerMode && !rightActive,
                    onBackToCategories = {
                        actions.onTouchInput()
                        actions.onSelectCategory(null)
                    },
                    onSelectSubcategory = { sub ->
                        actions.onTouchInput()
                        actions.onSelectSubcategory(sub)
                    },
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight()
                )
            }
        } else {
            if (selectedCategory == null) {
                SettingsCategoriesListPane(
                    uiState = uiState,
                    activeCategory = coord.focusedSettingsCategory,
                    dimUnfocused = false,
                    onSelectCategory = { cat ->
                        actions.onTouchInput()
                        actions.onSelectCategory(cat)
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                SettingsSubcategoriesListPane(
                    uiState = uiState,
                    category = selectedCategory,
                    showBackButton = !isControllerMode,
                    dimUnfocused = false,
                    onBackToCategories = {
                        actions.onTouchInput()
                        actions.onSelectCategory(null)
                    },
                    onSelectSubcategory = { sub ->
                        actions.onTouchInput()
                        actions.onSelectSubcategory(sub)
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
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
                    OutlinedButton(
                        onClick = onBackToSubcategories,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .testTag("settings_inline_back_button")
                            .focusProperties { canFocus = false }
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(parentCategory.label)
                    }
                }
                Icon(Icons.Rounded.Settings, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Text("Settings", style = MaterialTheme.typography.labelMedium, color = InfinityColors.TextMuted)
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = InfinityColors.TextMuted, modifier = Modifier.size(14.dp))
                Text(parentCategory.label, style = MaterialTheme.typography.labelMedium, color = InfinityColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = InfinityColors.TextMuted, modifier = Modifier.size(14.dp))
                Text(
                    text = subcategory.label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).semantics { heading() }
                )
                if (isEditingText) {
                    ConsoleActionBadge(text = "EDITING TEXT", accent = accent, solid = true)
                } else if (isControllerMode) {
                    ConsoleActionBadge(text = "ACTIVE", accent = accent, solid = false)
                }
            }
            HorizontalDivider(color = InfinityColors.BorderSubtle)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SettingsCategoriesListPane(
    uiState: InfinityUiState,
    activeCategory: SettingsCategory,
    dimUnfocused: Boolean,
    onSelectCategory: (SettingsCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val coord = uiState.coordinator
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER
    val glyphs = buttonGlyphsFor(uiState.settings.buttonGlyphStyle)
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .alpha(if (dimUnfocused) 0.58f else 1f)
            .verticalScroll(scrollState)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = InfinityColors.TextPrimary,
            modifier = Modifier.padding(horizontal = 4.dp).semantics { heading() }
        )

        SettingsCategory.entries.forEach { category ->
            val isHighlighted = category == activeCategory
            val isFocused = isControllerMode && coord.selectedSettingsCategory == null && category == activeCategory
            val requester = remember(category) { BringIntoViewRequester() }
            LaunchedEffect(isFocused) {
                if (isFocused) {
                    requester.bringIntoView()
                }
            }
            val catIcon = when (category) {
                SettingsCategory.LIBRARY_STORAGE -> Icons.Rounded.Storage
                SettingsCategory.DISPLAY_DUAL_SCREEN -> Icons.Rounded.Devices
                SettingsCategory.ACCOUNTS_SERVICES -> Icons.Rounded.AccountCircle
                SettingsCategory.EMULATORS_APPS -> Icons.Rounded.Gamepad
                SettingsCategory.CONTROLS_APPEARANCE -> Icons.Rounded.Palette
            }
            val catSummary = categorySummary(category, uiState)
            val shape = RoundedCornerShape(14.dp)

            Surface(
                shape = shape,
                color = when {
                    isFocused -> accent.copy(alpha = 0.22f)
                    isHighlighted -> accent.copy(alpha = 0.10f)
                    else -> InfinityColors.SurfaceObsidian
                },
                border = BorderStroke(
                    width = if (isFocused) 2.dp else if (isHighlighted) 1.5.dp else 1.dp,
                    color = when {
                        isFocused -> accent
                        isHighlighted -> accent.copy(alpha = 0.55f)
                        else -> InfinityColors.BorderSubtle
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_category_${category.name.lowercase()}")
                    .bringIntoViewRequester(requester)
                    .clip(shape)
                    .focusProperties { canFocus = false }
                    .clickable { onSelectCategory(category) }
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isFocused) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(34.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(accent)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isFocused) accent else accent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
                    ) {
                        Icon(
                            imageVector = catIcon,
                            contentDescription = null,
                            tint = if (isFocused) highContrastOnAccent(accent) else accent,
                            modifier = Modifier.padding(9.dp).size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = category.label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isFocused || isHighlighted) accent else InfinityColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = catSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = InfinityColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isFocused) {
                        ConsoleActionBadge(text = "${glyphs.confirm} / ▶", accent = accent, solid = true)
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = if (isHighlighted) accent else InfinityColors.TextMuted
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SettingsSubcategoriesListPane(
    uiState: InfinityUiState,
    category: SettingsCategory,
    showBackButton: Boolean,
    dimUnfocused: Boolean,
    onBackToCategories: () -> Unit,
    onSelectSubcategory: (SettingsSubcategory) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val coord = uiState.coordinator
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER
    val glyphs = buttonGlyphsFor(uiState.settings.buttonGlyphStyle)
    val scrollState = rememberScrollState()
    LaunchedEffect(category) {
        scrollState.scrollTo(0)
    }

    val highlightedSub = coord.focusedSettingsSubcategory?.takeIf { it in category.subcategories }
        ?: coord.rememberedSubcategoryByCategory[category]?.takeIf { it in category.subcategories }
        ?: category.subcategories.firstOrNull()

    Column(
        modifier = modifier
            .fillMaxSize()
            .alpha(if (dimUnfocused) 0.58f else 1f)
            .verticalScroll(scrollState)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (showBackButton) {
                OutlinedButton(
                    onClick = onBackToCategories,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .testTag("settings_categories_back_button")
                        .focusProperties { canFocus = false }
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Categories", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Categories")
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.label,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary
                )
                Text(
                    text = category.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = InfinityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        category.subcategories.forEach { sub ->
            val isPaneActive = !isControllerMode || coord.selectedSettingsCategory == category
            val isFocused = isControllerMode && isPaneActive && !coord.settingsDetailFocused && sub == highlightedSub
            val isRememberedPreview = isControllerMode && !isPaneActive && sub == highlightedSub
            val requester = remember(sub) { BringIntoViewRequester() }
            LaunchedEffect(isFocused) {
                if (isFocused) {
                    requester.bringIntoView()
                }
            }
            val liveStatus = subcategoryStatusSummary(sub, uiState)
            val shape = RoundedCornerShape(13.dp)

            Surface(
                shape = shape,
                color = when {
                    isFocused -> accent.copy(alpha = 0.22f)
                    isRememberedPreview -> accent.copy(alpha = 0.08f)
                    else -> InfinityColors.SurfaceObsidian
                },
                border = BorderStroke(
                    width = if (isFocused) 2.dp else 1.dp,
                    color = when {
                        isFocused -> accent
                        isRememberedPreview -> accent.copy(alpha = 0.45f)
                        else -> InfinityColors.BorderSubtle
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_subcategory_${sub.name.lowercase()}")
                    .bringIntoViewRequester(requester)
                    .clip(shape)
                    .focusProperties { canFocus = false }
                    .clickable { onSelectSubcategory(sub) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isFocused) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(36.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(accent)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = sub.label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isFocused) accent else InfinityColors.TextPrimary
                        )
                        Text(
                            text = sub.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = InfinityColors.TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = liveStatus,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isFocused) {
                        ConsoleActionBadge(text = "${glyphs.confirm} Open", accent = accent, solid = true)
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = if (isRememberedPreview) accent else InfinityColors.TextMuted
                        )
                    }
                }
            }
        }
    }
}

private fun categorySummary(category: SettingsCategory, uiState: InfinityUiState): String {
    val populatedCount = uiState.platforms.count { it.gameCount > 0 }
    return when (category) {
        SettingsCategory.LIBRARY_STORAGE -> "${uiState.allGamesCount} games across $populatedCount systems"
        SettingsCategory.DISPLAY_DUAL_SCREEN -> {
            val mode = when (uiState.settings.screenMode) {
                ScreenMode.AUTO_DUAL -> if (uiState.isDualScreenActive) "Dual Active" else "Auto Dual"
                ScreenMode.FORCE_SINGLE -> "Single Screen"
                ScreenMode.SPLIT_PREVIEW -> "Split Preview"
            }
            val pins = uiState.settings.bottomDockPackages.count { it.isNotBlank() }
            "$mode • $pins/5 dock apps"
        }
        SettingsCategory.ACCOUNTS_SERVICES -> buildList {
            add(if (uiState.rommState.isConnected) "RomM On" else "RomM Off")
            add(if (uiState.raState.isLoggedIn) "RA On" else "RA Off")
        }.joinToString(" • ")
        SettingsCategory.EMULATORS_APPS -> "${uiState.customEmulators.size} custom emus • ${uiState.appFolders.size} folders"
        SettingsCategory.CONTROLS_APPEARANCE -> {
            val glyphs = if (uiState.settings.buttonGlyphStyle == ButtonGlyphStyle.XBOX) "Xbox" else "Nintendo"
            "$glyphs • ${if (uiState.settings.dynamicAccentEnabled) "Dynamic" else "Fixed"} OLED"
        }
    }
}

private fun subcategoryStatusSummary(sub: SettingsSubcategory, uiState: InfinityUiState): String {
    val s = uiState.settings
    return when (sub) {
        SettingsSubcategory.STORAGE_PERMISSIONS_ROOT -> {
            val rom = s.romRootPath ?: s.romRootTreeUri ?: "Not set"
            "ROM Root: $rom"
        }
        SettingsSubcategory.PLATFORM_FOLDERS -> {
            val customCount = uiState.platforms.count { it.platform.customFolderPath != null || it.platform.customTreeUri != null }
            val pop = uiState.platforms.count { it.gameCount > 0 }
            "$pop populated systems • $customCount custom folder overrides"
        }
        SettingsSubcategory.LIBRARY_SCANNING_VISIBILITY ->
            "${if (s.useSortedConsolesFolder) "Sorted Categories" else "Flat Consoles"} • ${uiState.allGamesCount} ROMs"
        SettingsSubcategory.BACKUP_RESTORE ->
            "${uiState.collections.size} collections • ${uiState.customEmulators.size} custom emus"
        SettingsSubcategory.DISPLAY_DIAGNOSTICS ->
            "${uiState.topology.allDisplays.size} displays • Bottom ${if (uiState.coordinator.secondaryActivityAlive) "Active" else "Inactive"}"
        SettingsSubcategory.DUAL_SCREEN_LAYOUT -> {
            val pins = s.bottomDockPackages.count { it.isNotBlank() }
            val mode = when (s.screenMode) {
                ScreenMode.AUTO_DUAL -> "Auto Dual"
                ScreenMode.FORCE_SINGLE -> "Force Single"
                ScreenMode.SPLIT_PREVIEW -> "Split Preview"
            }
            "$mode${if (s.isScreenSwapped) " (Swapped)" else ""} • $pins/5 dock pinned"
        }
        SettingsSubcategory.IN_GAME_COMPANION ->
            if (!s.companionEnabled) "Disabled"
            else if (s.companionDimOled) "Enabled (Starts Blackout)"
            else "Enabled (Auto-Yield: ${if (s.autoYieldDualScreenEmulators) "On" else "Off"})"
        SettingsSubcategory.DIAGNOSTICS_LOGS ->
            "${uiState.diagnosticLogs.size} / 250 diagnostic events recorded"
        SettingsSubcategory.ROMM_ACCOUNT ->
            if (uiState.rommState.isConnected) "Connected as ${uiState.rommState.user?.username ?: "User"}" else "Not connected"
        SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT ->
            if (uiState.raState.isLoggedIn) "Signed in: ${uiState.raState.username} (${uiState.raState.profile?.totalPoints ?: 0} pts)" else "Not signed in"
        SettingsSubcategory.ARTWORK_SCRAPERS ->
            "Auto ES-DE import: ${if (s.autoImportLocalMedia) "On" else "Off"} • Libretro ready"
        SettingsSubcategory.PLATFORM_EMULATORS -> {
            val overrides = uiState.platforms.count { it.platform.defaultEmulatorId != null }
            "$overrides explicit emulator assignments"
        }
        SettingsSubcategory.CUSTOM_EMULATORS ->
            "${uiState.customEmulators.size} custom Android Intent profiles"
        SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS ->
            "${uiState.appFolders.size} custom folders • ${uiState.androidApps.size} installed apps"
        SettingsSubcategory.ANDROID_HOME_LAUNCHER ->
            if (s.homeLauncherEnabled) "Home Launcher option Enabled" else "Disabled (standard app mode)"
        SettingsSubcategory.GAMEPAD_PROMPTS ->
            "${if (s.buttonGlyphStyle == ButtonGlyphStyle.XBOX) "Xbox" else "Nintendo"} • Deadzone ${(s.analogDeadzone * 100).toInt()}%"
        SettingsSubcategory.THEME_ACCENTS ->
            if (s.dynamicAccentEnabled) "Dynamic box-art palette" else "Fixed Accent: ${s.fixedAccentHex}"
    }
}

private data class RowOptionsState(
    val title: String,
    val subtitle: String? = null,
    val options: List<ConsoleOptionItem>,
    val onSelect: (ConsoleOptionItem) -> Unit
)

@Composable
fun SettingsSubcategoryDetailPane(
    uiState: InfinityUiState,
    actions: SettingsActions,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val coord = uiState.coordinator
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER
    val glyphs = buttonGlyphsFor(uiState.settings.buttonGlyphStyle)
    val category = coord.selectedSettingsCategory ?: coord.focusedSettingsCategory
    val subcategory = coord.selectedSettingsSubcategory
        ?: coord.focusedSettingsSubcategory?.takeIf { it in category.subcategories }
        ?: category.subcategories.first()

    var editingCustomEmu by remember { mutableStateOf<CustomEmulatorEntity?>(null) }
    var showCreateCustomEmu by remember { mutableStateOf(false) }
    var showCreateAppFolder by remember { mutableStateOf(false) }
    var editingAppFolder by remember { mutableStateOf<AppFolderInfo?>(null) }
    var pickingAppsForFolderId by remember { mutableStateOf<Long?>(null) }
    var rowOptionsOverlay by remember { mutableStateOf<RowOptionsState?>(null) }
    var rowOptionsFocusIndex by remember { mutableIntStateOf(0) }

    val modalOverlayActive = rowOptionsOverlay != null ||
        showCreateCustomEmu ||
        editingCustomEmu != null ||
        showCreateAppFolder ||
        editingAppFolder != null ||
        pickingAppsForFolderId != null

    // Handle controller navigation inside Row Options Overlay cleanly via in-window modal dispatch
    if (rowOptionsOverlay != null) {
        val currentRowOpts = rowOptionsOverlay!!
        DisposableEffect(currentRowOpts) {
            actions.onSetActiveOverlayModal("settings_row_options")
            onDispose { actions.onSetActiveOverlayModal(null) }
        }
        var handledOptsNonce by remember { mutableIntStateOf(coord.overlayModalActionNonce) }
        LaunchedEffect(coord.overlayModalActionNonce) {
            if (coord.overlayModalActionNonce > handledOptsNonce) {
                handledOptsNonce = coord.overlayModalActionNonce
                when (coord.overlayModalLastAction) {
                    ModalGamepadCommand.UP -> rowOptionsFocusIndex = (rowOptionsFocusIndex - 1).mod(currentRowOpts.options.size)
                    ModalGamepadCommand.DOWN -> rowOptionsFocusIndex = (rowOptionsFocusIndex + 1).mod(currentRowOpts.options.size)
                    ModalGamepadCommand.CONFIRM -> {
                        val chosen = currentRowOpts.options.getOrNull(rowOptionsFocusIndex)
                        rowOptionsOverlay = null
                        if (chosen != null) currentRowOpts.onSelect(chosen)
                    }
                    ModalGamepadCommand.BACK, ModalGamepadCommand.OPTIONS -> rowOptionsOverlay = null
                    else -> Unit
                }
            }
        }
    }

    val isLazyDetail = subcategory == SettingsSubcategory.PLATFORM_FOLDERS ||
        subcategory == SettingsSubcategory.PLATFORM_EMULATORS ||
        subcategory == SettingsSubcategory.DIAGNOSTICS_LOGS ||
        subcategory == SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS

    if (isLazyDetail) {
        SettingsLazyDetailSubcategory(
            subcategory = subcategory,
            uiState = uiState,
            actions = actions,
            modalOverlayActive = modalOverlayActive,
            onShowCreateFolder = { showCreateAppFolder = true },
            onEditFolder = { editingAppFolder = it },
            onPickFolderApps = { pickingAppsForFolderId = it },
            onShowRowOptions = { opts ->
                rowOptionsFocusIndex = 0
                rowOptionsOverlay = opts
            },
            modifier = modifier
        )
    } else {
        SettingsStandardDetailSubcategory(
            subcategory = subcategory,
            uiState = uiState,
            actions = actions,
            modalOverlayActive = modalOverlayActive,
            onShowCreateCustomEmu = { showCreateCustomEmu = true },
            onEditCustomEmu = { editingCustomEmu = it },
            onShowRowOptions = { opts ->
                rowOptionsFocusIndex = 0
                rowOptionsOverlay = opts
            },
            modifier = modifier
        )
    }

    if (showCreateCustomEmu) {
        CustomEmulatorDialog(
            isControllerMode = isControllerMode,
            buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
            activeTextEditId = coord.activeTextEditId,
            modalActionNonce = coord.overlayModalActionNonce,
            modalLastAction = coord.overlayModalLastAction,
            onSetActiveOverlayModal = actions.onSetActiveOverlayModal,
            onBeginTextEdit = actions.onBeginTextEdit,
            onEndTextEdit = actions.onEndTextEdit,
            onTouchInput = actions.onTouchInput,
            onDismiss = { showCreateCustomEmu = false },
            onSave = {
                actions.onSaveCustomEmulator(it)
                showCreateCustomEmu = false
            }
        )
    }

    editingCustomEmu?.let { target ->
        CustomEmulatorDialog(
            initial = target,
            isControllerMode = isControllerMode,
            buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
            activeTextEditId = coord.activeTextEditId,
            modalActionNonce = coord.overlayModalActionNonce,
            modalLastAction = coord.overlayModalLastAction,
            onSetActiveOverlayModal = actions.onSetActiveOverlayModal,
            onBeginTextEdit = actions.onBeginTextEdit,
            onEndTextEdit = actions.onEndTextEdit,
            onTouchInput = actions.onTouchInput,
            onDismiss = { editingCustomEmu = null },
            onSave = {
                actions.onSaveCustomEmulator(it)
                editingCustomEmu = null
            }
        )
    }

    if (showCreateAppFolder) {
        FolderEditorDialog(
            title = "Create Console Menu Folder",
            initialName = "",
            initialAccentHex = "#38BDF8",
            isControllerMode = isControllerMode,
            buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
            activeTextEditId = coord.activeTextEditId,
            modalActionNonce = coord.overlayModalActionNonce,
            modalLastAction = coord.overlayModalLastAction,
            onSetActiveOverlayModal = actions.onSetActiveOverlayModal,
            onBeginTextEdit = actions.onBeginTextEdit,
            onEndTextEdit = actions.onEndTextEdit,
            onTouchInput = actions.onTouchInput,
            onDismiss = { showCreateAppFolder = false },
            onSave = { name, colorHex ->
                actions.onCreateAppFolder(name, colorHex)
                showCreateAppFolder = false
            }
        )
    }

    editingAppFolder?.let { target ->
        FolderEditorDialog(
            title = "Edit Folder",
            initialName = target.entity.name,
            initialAccentHex = target.entity.accentHex,
            isControllerMode = isControllerMode,
            buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
            activeTextEditId = coord.activeTextEditId,
            modalActionNonce = coord.overlayModalActionNonce,
            modalLastAction = coord.overlayModalLastAction,
            onSetActiveOverlayModal = actions.onSetActiveOverlayModal,
            onBeginTextEdit = actions.onBeginTextEdit,
            onEndTextEdit = actions.onEndTextEdit,
            onTouchInput = actions.onTouchInput,
            onDismiss = { editingAppFolder = null },
            onSave = { name, colorHex ->
                actions.onRenameAppFolder(target.entity.id, name, colorHex)
                editingAppFolder = null
            }
        )
    }

    pickingAppsForFolderId?.let { targetFolderId ->
        val folderInfo = uiState.appFolders.firstOrNull { it.entity.id == targetFolderId }
        if (folderInfo != null) {
            FolderAppPickerDialog(
                folderInfo = folderInfo,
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
                onToggleApp = { packageName, member ->
                    actions.onSetAppInFolder(targetFolderId, packageName, member)
                },
                onDismiss = { pickingAppsForFolderId = null }
            )
        }
    }

    rowOptionsOverlay?.let { opts ->
        ConsoleOptionsOverlay(
            title = opts.title,
            subtitle = opts.subtitle,
            options = opts.options,
            isControllerMode = isControllerMode,
            focusedIndex = rowOptionsFocusIndex,
            buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
            onSelectOption = { chosen ->
                rowOptionsOverlay = null
                opts.onSelect(chosen)
            },
            onDismiss = { rowOptionsOverlay = null },
            onTouchInput = actions.onTouchInput
        )
    }
}

@Composable
private fun SettingsStandardDetailSubcategory(
    subcategory: SettingsSubcategory,
    uiState: InfinityUiState,
    actions: SettingsActions,
    modalOverlayActive: Boolean,
    onShowCreateCustomEmu: () -> Unit,
    onEditCustomEmu: (CustomEmulatorEntity) -> Unit,
    onShowRowOptions: (RowOptionsState) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val coord = uiState.coordinator
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER
    val glyphs = buttonGlyphsFor(uiState.settings.buttonGlyphStyle)
    val registry = remember(subcategory) { SettingsDetailFocusRegistry() }
    val focusScope = remember(
        registry,
        isControllerMode,
        coord.settingsDetailFocused,
        coord.focusedSettingsItemIndex
    ) {
        DetailFocusScope(
            registry = registry,
            isControllerMode = isControllerMode,
            settingsDetailFocused = coord.settingsDetailFocused,
            focusedItemIndex = coord.focusedSettingsItemIndex
        )
    }
    val detailScrollState = rememberScrollState()
    LaunchedEffect(subcategory) {
        detailScrollState.scrollTo(0)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(InfinityColors.OledBlack)
            .verticalScroll(detailScrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        when (subcategory) {
            SettingsSubcategory.STORAGE_PERMISSIONS_ROOT -> {
                val hasAllFiles = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Environment.isExternalStorageManager()
                } else {
                    true
                }
                var manualPath by remember(uiState.settings.romRootPath) {
                    mutableStateOf(uiState.settings.romRootPath ?: "/storage/emulated/0/ROMs")
                }
                var manualMediaPath by remember(uiState.settings.mediaRootPath) {
                    mutableStateOf(uiState.settings.mediaRootPath ?: "/storage/emulated/0/InfinityFE/Media")
                }
                val romRootDisplay = uiState.settings.romRootPath ?: uiState.settings.romRootTreeUri ?: "Not configured"
                val mediaRootDisplay = uiState.settings.mediaRootPath ?: uiState.settings.mediaRootTreeUri ?: "App-private storage (default)"
                val hasCustomMedia = uiState.settings.mediaRootPath != null || uiState.settings.mediaRootTreeUri != null

                ConsoleSettingsSectionHeader(
                    title = "Storage Permissions & ROM Root",
                    subtitle = "Current ROM Root: $romRootDisplay"
                )
                if (!hasAllFiles) {
                    val fGrant = focusScope.item(
                        "storage_grant", 10,
                        meta = FocusedSettingsItemMeta(
                            key = "storage_grant",
                            title = "All Files Access (Direct POSIX Paths)",
                            description = "Recommended for fastest ES-DE scanning, local gamelist.xml import, and direct emulator paths.",
                            currentValue = "Not Granted",
                            kind = SettingsControlKind.ACTION,
                            confirmLabel = "Grant"
                        )
                    ) { actions.onRequestAllFilesAccess() }
                    ConsoleActionRow(
                        title = "All Files Access (Direct POSIX Paths)",
                        subtitle = "Recommended for fast scanning & ES-DE media discovery",
                        valueBadge = "Grant Access",
                        icon = Icons.Rounded.Lock,
                        isFocused = fGrant,
                        actionBadgeLabel = "${glyphs.confirm} Grant",
                        onClick = {
                            actions.onTouchInput()
                            actions.onRequestAllFilesAccess()
                        }
                    )
                }

                val fPickRom = focusScope.item(
                    "storage_pick_rom", 20,
                    meta = FocusedSettingsItemMeta(
                        key = "storage_pick_rom",
                        title = "Pick ROM Directory",
                        description = "Choose the top-level ROMs folder (containing ES-DE system subfolders like snes, gba, ps2).",
                        currentValue = romRootDisplay,
                        kind = SettingsControlKind.ACTION,
                        confirmLabel = "Browse"
                    )
                ) { actions.onPickRomRootTree() }
                ConsoleActionRow(
                    title = "Pick ROM Folder",
                    subtitle = "Choose your ES-DE ROMs folder via Android system picker",
                    valueBadge = if (uiState.settings.romRootPath != null || uiState.settings.romRootTreeUri != null) "Configured" else "Unset",
                    icon = Icons.Rounded.FolderOpen,
                    isFocused = fPickRom,
                    actionBadgeLabel = "${glyphs.confirm} Browse",
                    onClick = {
                        actions.onTouchInput()
                        actions.onPickRomRootTree()
                    },
                    modifier = Modifier.testTag("pick_rom_folder_button")
                )

                val fRescan = if (!uiState.scanProgress.isScanning) {
                    focusScope.item(
                        "storage_rescan", 30,
                        meta = FocusedSettingsItemMeta(
                            key = "storage_rescan",
                            title = "Rescan Library",
                            description = "Incrementally indexes new/modified ROMs and imports local media.",
                            currentValue = "${uiState.allGamesCount} ROMs",
                            kind = SettingsControlKind.ACTION,
                            confirmLabel = "Scan"
                        )
                    ) { actions.onTriggerScan() }
                } else false
                ConsoleActionRow(
                    title = if (uiState.scanProgress.isScanning) "Library Scan Running..." else "Rescan Library",
                    subtitle = "${uiState.allGamesCount} games currently indexed",
                    icon = Icons.Rounded.Refresh,
                    isFocused = fRescan,
                    enabled = !uiState.scanProgress.isScanning,
                    actionBadgeLabel = "${glyphs.confirm} Scan",
                    onClick = {
                        actions.onTouchInput()
                        actions.onTriggerScan()
                    }
                )

                val fManualRomField = focusScope.item(
                    "storage_manual_rom_field", 40,
                    meta = FocusedSettingsItemMeta(
                        key = "storage_manual_rom_field",
                        title = "Direct ROM Folder Path",
                        description = "Hover and press A to type a direct POSIX storage path.",
                        currentValue = manualPath,
                        kind = SettingsControlKind.TEXT_FIELD,
                        confirmLabel = "Keyboard",
                        hint = "Example: /storage/emulated/0/ROMs or /storage/SDCARD/ROMs",
                        fieldId = "settings_manual_rom_path"
                    )
                ) { actions.onBeginTextEdit("settings_manual_rom_path") }
                ControllerTextFieldRow(
                    fieldId = "settings_manual_rom_path",
                    label = "Direct ROM Folder Path",
                    value = manualPath,
                    onValueChange = { manualPath = it },
                    activeTextEditId = coord.activeTextEditId,
                    onBeginEdit = actions.onBeginTextEdit,
                    onEndEdit = actions.onEndTextEdit,
                    isFocused = fManualRomField,
                    buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                    placeholder = "/storage/emulated/0/ROMs",
                    onDone = { actions.onSetManualRomRootPath(manualPath) },
                    onTouchInput = actions.onTouchInput
                )

                val fManualRomApply = focusScope.item(
                    "storage_use_scan", 50,
                    meta = FocusedSettingsItemMeta(
                        key = "storage_use_scan",
                        title = "Use Direct ROM Path & Scan",
                        description = "Applies the typed ROM directory path and immediately runs an incremental scan.",
                        currentValue = manualPath,
                        kind = SettingsControlKind.ACTION,
                        confirmLabel = "Apply"
                    )
                ) { actions.onSetManualRomRootPath(manualPath) }
                ConsoleActionRow(
                    title = "Use Direct ROM Path & Scan",
                    subtitle = manualPath,
                    icon = Icons.Rounded.Save,
                    isFocused = fManualRomApply,
                    actionBadgeLabel = "${glyphs.confirm} Apply",
                    onClick = {
                        actions.onTouchInput()
                        actions.onSetManualRomRootPath(manualPath)
                    }
                )

                Spacer(Modifier.height(4.dp))
                ConsoleSettingsSectionHeader(
                    title = "Scraped Media Folder",
                    subtitle = "Current Media Root: $mediaRootDisplay"
                )
                val fPickMedia = focusScope.item(
                    "storage_pick_media", 60,
                    meta = FocusedSettingsItemMeta(
                        key = "storage_pick_media",
                        title = "Pick Scraped Media Folder",
                        description = "Stores downloaded covers/heroes and imports existing ES-DE/Daijisho downloaded_media.",
                        currentValue = mediaRootDisplay,
                        kind = SettingsControlKind.ACTION,
                        confirmLabel = "Browse"
                    )
                ) { actions.onPickMediaRootTree() }
                ConsoleActionRow(
                    title = "Pick Scraped Media Folder",
                    subtitle = "Select custom media root directory via system picker",
                    valueBadge = if (hasCustomMedia) "Custom" else "App Default",
                    icon = Icons.Rounded.PhotoLibrary,
                    isFocused = fPickMedia,
                    actionBadgeLabel = "${glyphs.confirm} Browse",
                    onClick = {
                        actions.onTouchInput()
                        actions.onPickMediaRootTree()
                    },
                    modifier = Modifier.testTag("pick_media_folder_button")
                )

                val fClearMedia = if (hasCustomMedia) {
                    focusScope.item(
                        "storage_clear_media", 70,
                        meta = FocusedSettingsItemMeta(
                            key = "storage_clear_media",
                            title = "Clear Custom Media Folder",
                            description = "Resets scraped artwork storage back to app-private directory.",
                            currentValue = mediaRootDisplay,
                            kind = SettingsControlKind.ACTION,
                            confirmLabel = "Clear"
                        )
                    ) { actions.onClearMediaRoot() }
                } else false
                ConsoleActionRow(
                    title = "Clear Custom Media Folder",
                    subtitle = "Revert to app-private media storage",
                    icon = Icons.Rounded.Clear,
                    isFocused = fClearMedia,
                    enabled = hasCustomMedia,
                    actionBadgeLabel = "${glyphs.confirm} Clear",
                    onClick = {
                        actions.onTouchInput()
                        actions.onClearMediaRoot()
                    }
                )

                val fManualMediaField = focusScope.item(
                    "storage_manual_media_field", 80,
                    meta = FocusedSettingsItemMeta(
                        key = "storage_manual_media_field",
                        title = "Direct Scraped Media Path",
                        description = "Hover and press A to enter a direct ES-DE or InfinityFE media folder path.",
                        currentValue = manualMediaPath,
                        kind = SettingsControlKind.TEXT_FIELD,
                        confirmLabel = "Keyboard",
                        hint = "Example: /storage/emulated/0/ES-DE/downloaded_media",
                        fieldId = "settings_manual_media_path"
                    )
                ) { actions.onBeginTextEdit("settings_manual_media_path") }
                ControllerTextFieldRow(
                    fieldId = "settings_manual_media_path",
                    label = "Direct Scraped Media Path",
                    value = manualMediaPath,
                    onValueChange = { manualMediaPath = it },
                    activeTextEditId = coord.activeTextEditId,
                    onBeginEdit = actions.onBeginTextEdit,
                    onEndEdit = actions.onEndTextEdit,
                    isFocused = fManualMediaField,
                    buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                    placeholder = "/storage/emulated/0/InfinityFE/Media",
                    onDone = { actions.onSetManualMediaRootPath(manualMediaPath) },
                    onTouchInput = actions.onTouchInput
                )

                val fSaveMedia = focusScope.item(
                    "storage_save_media", 90,
                    meta = FocusedSettingsItemMeta(
                        key = "storage_save_media",
                        title = "Save Direct Media Path",
                        description = "Applies the typed Scraped Media root path and refreshes artwork.",
                        currentValue = manualMediaPath,
                        kind = SettingsControlKind.ACTION,
                        confirmLabel = "Save"
                    )
                ) { actions.onSetManualMediaRootPath(manualMediaPath) }
                ConsoleActionRow(
                    title = "Save Direct Media Path",
                    subtitle = manualMediaPath,
                    icon = Icons.Rounded.Save,
                    isFocused = fSaveMedia,
                    actionBadgeLabel = "${glyphs.confirm} Save",
                    onClick = {
                        actions.onTouchInput()
                        actions.onSetManualMediaRootPath(manualMediaPath)
                    }
                )
            }

            SettingsSubcategory.LIBRARY_SCANNING_VISIBILITY -> {
                ConsoleSettingsSectionHeader(title = "Library Scanning")
                if (uiState.scanProgress.isScanning || !uiState.scanProgress.lastMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = InfinityColors.SurfaceObsidian,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (uiState.scanProgress.isScanning) {
                                val sp = uiState.scanProgress
                                val frac = if (sp.totalPlatforms > 0) (sp.scannedPlatforms.toFloat() / sp.totalPlatforms.toFloat()).coerceIn(0f, 1f) else 0f
                                LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth())
                                Text(
                                    text = "${sp.scannedPlatforms}/${sp.totalPlatforms.coerceAtLeast(1)} platforms • ${sp.scannedFiles} files (${sp.skippedUnchangedGames} unchanged): ${sp.currentPlatform}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent
                                )
                            } else {
                                Text(
                                    text = uiState.scanProgress.lastMessage.orEmpty(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InfinityColors.Success
                                )
                            }
                        }
                    }
                }

                val fQuick = if (!uiState.scanProgress.isScanning) {
                    focusScope.item(
                        "scan_trigger", 10,
                        meta = FocusedSettingsItemMeta(
                            key = "scan_trigger",
                            title = "Quick Scan (Incremental)",
                            description = "Compares file size and modification timestamp so unchanged ROMs are skipped in milliseconds.",
                            currentValue = "${uiState.allGamesCount} ROMs",
                            kind = SettingsControlKind.ACTION,
                            confirmLabel = "Quick Scan"
                        )
                    ) { actions.onTriggerScan() }
                } else false
                ConsoleActionRow(
                    title = if (uiState.scanProgress.isScanning) "Scanning..." else "Quick Scan (Incremental)",
                    subtitle = "Fast delta scan skipping unchanged ROMs by fingerprint",
                    icon = Icons.Rounded.Refresh,
                    isFocused = fQuick,
                    enabled = !uiState.scanProgress.isScanning,
                    actionBadgeLabel = "${glyphs.confirm} Scan",
                    onClick = {
                        actions.onTouchInput()
                        actions.onTriggerScan()
                    }
                )

                if (uiState.scanProgress.isScanning) {
                    val fCancel = focusScope.item(
                        "scan_cancel", 15,
                        meta = FocusedSettingsItemMeta(
                            key = "scan_cancel",
                            title = "Cancel Active Scan",
                            description = "Stops the currently running library scan cleanly without corrupting indexed data.",
                            currentValue = "Scanning",
                            kind = SettingsControlKind.ACTION,
                            confirmLabel = "Cancel"
                        )
                    ) { actions.onCancelScan() }
                    ConsoleActionRow(
                        title = "Cancel Active Scan",
                        subtitle = "Stop the running library scan",
                        icon = Icons.Rounded.Close,
                        isFocused = fCancel,
                        isDestructive = true,
                        actionBadgeLabel = "${glyphs.confirm} Cancel",
                        onClick = {
                            actions.onTouchInput()
                            actions.onCancelScan()
                        }
                    )
                } else {
                    val fFull = focusScope.item(
                        "scan_full_rescan", 15,
                        meta = FocusedSettingsItemMeta(
                            key = "scan_full_rescan",
                            title = "Full Rescan",
                            description = "Forces re-reading every ROM folder, gamelist.xml entry, and local artwork asset.",
                            currentValue = "All Systems",
                            kind = SettingsControlKind.ACTION,
                            confirmLabel = "Full Rescan"
                        )
                    ) { actions.onTriggerFullRescan() }
                    ConsoleActionRow(
                        title = "Full Rescan",
                        subtitle = "Re-index every ROM and re-import local artwork",
                        icon = Icons.Rounded.Refresh,
                        isFocused = fFull,
                        actionBadgeLabel = "${glyphs.confirm} Rescan",
                        onClick = {
                            actions.onTouchInput()
                            actions.onTriggerFullRescan()
                        }
                    )
                }

                ConsoleSettingsSectionHeader(title = "Library Layout & Visibility")
                val fSorted = focusScope.item(
                    "scan_sorted_consoles", 20,
                    meta = FocusedSettingsItemMeta(
                        key = "scan_sorted_consoles",
                        title = "Group Consoles in Sorted Folders",
                        description = "Organizes consoles inside Handheld, Home Console, Hybrid, Arcade & Computers folders instead of one flat list.",
                        currentValue = if (uiState.settings.useSortedConsolesFolder) "Sorted" else "Flat",
                        kind = SettingsControlKind.TOGGLE,
                        confirmLabel = "Toggle"
                    )
                ) { actions.onSetUseSortedConsolesFolder(!uiState.settings.useSortedConsolesFolder) }
                ConsoleToggleRow(
                    title = "Group Consoles in Sorted Folders",
                    subtitle = "Shows Consoles › Category folders, or turn off to show all populated consoles flat",
                    checked = uiState.settings.useSortedConsolesFolder,
                    onCheckedChange = {
                        actions.onTouchInput()
                        actions.onSetUseSortedConsolesFolder(it)
                    },
                    isFocused = fSorted,
                    confirmGlyph = glyphs.confirm
                )

                val fHidden = focusScope.item(
                    "scan_show_hidden", 30,
                    meta = FocusedSettingsItemMeta(
                        key = "scan_show_hidden",
                        title = "Show Hidden Games",
                        description = "Reveals ROMs previously marked hidden in Local Library lists.",
                        currentValue = if (uiState.settings.showHiddenGames) "Shown" else "Hidden",
                        kind = SettingsControlKind.TOGGLE,
                        confirmLabel = "Toggle"
                    )
                ) { actions.onSetShowHiddenGames(!uiState.settings.showHiddenGames) }
                ConsoleToggleRow(
                    title = "Show Hidden Games",
                    subtitle = "Reveal games hidden from the main Local Library",
                    checked = uiState.settings.showHiddenGames,
                    onCheckedChange = {
                        actions.onTouchInput()
                        actions.onSetShowHiddenGames(it)
                    },
                    isFocused = fHidden,
                    confirmGlyph = glyphs.confirm
                )
            }

            SettingsSubcategory.BACKUP_RESTORE -> {
                val platformOverrideCount = uiState.platforms.count {
                    it.platform.customFolderPath != null || it.platform.defaultEmulatorId != null
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = InfinityColors.SurfaceObsidian,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                        Text(
                            text = "Passwords, API keys, and tokens (RomM, RetroAchievements, SteamGridDB, ScreenScraper) stay stored in Android Keystore on this device and are NEVER included in backup files.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InfinityColors.TextSecondary
                        )
                    }
                }

                ConsoleSettingsSectionHeader(
                    title = "Non-Secret Backup & Restore",
                    subtitle = "Includes settings, $platformOverrideCount platform overrides, ${uiState.customEmulators.size} custom emus, ${uiState.collections.size} collections, app folders & ${uiState.raState.plannedAchievements.size} RA plans."
                )

                val fExport = focusScope.item(
                    "backup_export_btn", 10,
                    meta = FocusedSettingsItemMeta(
                        key = "backup_export_btn",
                        title = "Export Backup JSON",
                        description = "Writes versioned non-secret settings, collections, favorites, playtime, custom emulators, and dock shortcuts to JSON.",
                        currentValue = "${uiState.collections.size} collections",
                        kind = SettingsControlKind.ACTION,
                        confirmLabel = "Export"
                    )
                ) { actions.onExportBackup() }
                ConsoleActionRow(
                    title = "Export Backup JSON",
                    subtitle = "Save portable configuration & game metadata JSON via SAF",
                    icon = Icons.Rounded.Upload,
                    isFocused = fExport,
                    actionBadgeLabel = "${glyphs.confirm} Export",
                    onClick = {
                        actions.onTouchInput()
                        actions.onExportBackup()
                    }
                )

                val fImport = focusScope.item(
                    "backup_import_btn", 20,
                    meta = FocusedSettingsItemMeta(
                        key = "backup_import_btn",
                        title = "Import Backup JSON",
                        description = "Restores non-secret settings and matches games cleanly by canonical uniqueKey.",
                        currentValue = "SAF Document",
                        kind = SettingsControlKind.ACTION,
                        confirmLabel = "Import"
                    )
                ) { actions.onImportBackup() }
                ConsoleActionRow(
                    title = "Import Backup JSON",
                    subtitle = "Restore configuration from an Infinity-FE backup file",
                    icon = Icons.Rounded.Download,
                    isFocused = fImport,
                    actionBadgeLabel = "${glyphs.confirm} Import",
                    onClick = {
                        actions.onTouchInput()
                        actions.onImportBackup()
                    }
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = InfinityColors.SurfaceObsidian,
                    border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Security & Network Policy", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("• Credentials & Tokens: AES-256-GCM encrypted in Android Keystore (excluded from cloud backups).", style = MaterialTheme.typography.bodySmall, color = InfinityColors.TextSecondary)
                        Text("• Public APIs: RetroAchievements, SteamGridDB, ScreenScraper, Libretro & GitHub enforce HTTPS.", style = MaterialTheme.typography.bodySmall, color = InfinityColors.TextSecondary)
                        Text("• Self-Hosted RomM: Local LAN / private RFC1918 HTTP remains allowed.", style = MaterialTheme.typography.bodySmall, color = InfinityColors.TextSecondary)
                    }
                }
            }

            SettingsSubcategory.DISPLAY_DIAGNOSTICS -> {
                val metrics = LocalThorDisplayMetrics.current
                val secAlive = uiState.coordinator.secondaryActivityAlive

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = InfinityColors.SurfaceObsidian,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Viewport: ${metrics.widthDp}×${metrics.heightDp} dp • ${metrics.screenClass.label} • Landscape Locked",
                            style = MaterialTheme.typography.labelLarge,
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Bottom Screen Status: ${if (secAlive) "Active" else "Inactive"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (secAlive) InfinityColors.Success else InfinityColors.Warning
                        )
                    }
                }

                ConsoleSettingsSectionHeader(title = "Detected Hardware Displays")
                if (uiState.topology.allDisplays.isEmpty()) {
                    Text("Detecting displays...", color = InfinityColors.TextMuted)
                } else {
                    uiState.topology.allDisplays.forEachIndexed { idx, d ->
                        val isChosenSecondary = uiState.topology.secondaryDisplay?.id == d.id
                        val thorRole = classifyThorDisplay(d)
                        val title = "Display ${d.id}: ${d.name}" +
                            (if (d.isDefault) " [PRIMARY]" else "") +
                            (if (isChosenSecondary) " [ACTIVE 2ND]" else "")
                        val spec = "${d.landscapeWidthPx}×${d.landscapeHeightPx} (${d.aspectLabel}) @ ${d.refreshRateHz.toInt()}Hz • ${d.densityDpi}dpi • ${if (d.isOn) "ON" else "OFF"}"
                        val dispFocused = if (!d.isDefault) {
                            focusScope.item(
                                "disp_${d.id}", idx,
                                meta = FocusedSettingsItemMeta(
                                    key = "disp_${d.id}",
                                    title = title,
                                    description = "Press Confirm to lock SecondaryDisplayActivity onto Display ${d.id}.",
                                    currentValue = thorRole.label,
                                    kind = SettingsControlKind.ACTION,
                                    confirmLabel = "Select 2nd"
                                )
                            ) { actions.onSetPreferredSecondaryDisplayId(d.id) }
                        } else false

                        ConsoleActionRow(
                            title = title,
                            subtitle = spec,
                            valueBadge = thorRole.label,
                            icon = Icons.Rounded.Devices,
                            isFocused = dispFocused,
                            enabled = !d.isDefault,
                            actionBadgeLabel = "${glyphs.confirm} Use 2nd",
                            onClick = {
                                if (!d.isDefault) {
                                    actions.onTouchInput()
                                    actions.onSetPreferredSecondaryDisplayId(d.id)
                                }
                            }
                        )
                    }
                }

                ConsoleSettingsSectionHeader(title = "Secondary Screen Controls")
                val fAuto = focusScope.item(
                    "disp_auto_2nd", 1000,
                    meta = FocusedSettingsItemMeta(
                        key = "disp_auto_2nd",
                        title = "Auto Select 2nd Display",
                        description = "Clears any preferred display ID override so the system chooses the active built-in/external 2nd panel automatically.",
                        currentValue = uiState.settings.preferredSecondaryDisplayId?.let { "Display $it" } ?: "Auto",
                        kind = SettingsControlKind.ACTION,
                        confirmLabel = "Reset"
                    )
                ) { actions.onSetPreferredSecondaryDisplayId(null) }
                ConsoleActionRow(
                    title = "Auto Select 2nd Display",
                    subtitle = "Clear manual secondary display override",
                    icon = Icons.Rounded.Devices,
                    isFocused = fAuto,
                    actionBadgeLabel = "${glyphs.confirm} Auto",
                    onClick = {
                        actions.onTouchInput()
                        actions.onSetPreferredSecondaryDisplayId(null)
                    }
                )

                val fReopen = focusScope.item(
                    "disp_reopen_bottom", 1010,
                    meta = FocusedSettingsItemMeta(
                        key = "disp_reopen_bottom",
                        title = "Reopen Bottom Screen",
                        description = "Re-launches SecondaryDisplayActivity on the secondary OLED panel if closed or sleeping.",
                        currentValue = if (secAlive) "Active" else "Inactive",
                        kind = SettingsControlKind.ACTION,
                        confirmLabel = "Reopen"
                    )
                ) { actions.onReopenSecondaryScreen() }
                ConsoleActionRow(
                    title = "Reopen Bottom Screen",
                    subtitle = "Force-reassert SecondaryDisplayActivity on the 2nd panel",
                    icon = Icons.Rounded.Refresh,
                    isFocused = fReopen,
                    actionBadgeLabel = "${glyphs.confirm} Reopen",
                    onClick = {
                        actions.onTouchInput()
                        actions.onReopenSecondaryScreen()
                    }
                )
            }

            SettingsSubcategory.DUAL_SCREEN_LAYOUT -> {
                ConsoleSettingsSectionHeader(title = "Screen Mode & Display Role")
                val modeOptions = ScreenMode.entries
                val currentModeLabel = when (uiState.settings.screenMode) {
                    ScreenMode.AUTO_DUAL -> "Auto Dual-Screen"
                    ScreenMode.FORCE_SINGLE -> "Force Single-Screen"
                    ScreenMode.SPLIT_PREVIEW -> "Single-Screen Split Preview"
                }
                val fMode = focusScope.item(
                    "layout_mode_stepper", 10,
                    meta = FocusedSettingsItemMeta(
                        key = "layout_mode_stepper",
                        title = "Display Mode",
                        description = "Switch between automatic dual-screen hardware hosting, single-screen fallback, and landscape Split Preview.",
                        currentValue = currentModeLabel,
                        kind = SettingsControlKind.STEPPER,
                        confirmLabel = "Cycle"
                    ),
                    onStep = { delta ->
                        val nextIdx = (modeOptions.indexOf(uiState.settings.screenMode) + delta).mod(modeOptions.size)
                        actions.onSetScreenMode(modeOptions[nextIdx])
                    }
                ) {
                    val nextIdx = (modeOptions.indexOf(uiState.settings.screenMode) + 1).mod(modeOptions.size)
                    actions.onSetScreenMode(modeOptions[nextIdx])
                }
                ConsoleStepperRow(
                    title = "Display Mode",
                    currentValue = currentModeLabel,
                    subtitle = "Left / Right cycles Auto Dual, Force Single & Split Preview",
                    isFocused = fMode,
                    onStep = { delta ->
                        actions.onTouchInput()
                        val nextIdx = (modeOptions.indexOf(uiState.settings.screenMode) + delta).mod(modeOptions.size)
                        actions.onSetScreenMode(modeOptions[nextIdx])
                    }
                )

                val fSwap = focusScope.item(
                    "layout_swap", 20,
                    meta = FocusedSettingsItemMeta(
                        key = "layout_swap",
                        title = "Swap Top & Bottom Screens",
                        description = "Flips which display renders the Primary navigator vs the Secondary Companion + Bottom Dock.",
                        currentValue = if (uiState.settings.isScreenSwapped) "Swapped" else "Standard",
                        kind = SettingsControlKind.TOGGLE,
                        confirmLabel = "Toggle"
                    )
                ) { actions.onToggleScreenSwap() }
                ConsoleToggleRow(
                    title = "Swap Top & Bottom Screens",
                    subtitle = "Flips Primary UI and Secondary Companion roles across displays",
                    checked = uiState.settings.isScreenSwapped,
                    onCheckedChange = {
                        actions.onTouchInput()
                        actions.onToggleScreenSwap()
                    },
                    isFocused = fSwap,
                    confirmGlyph = glyphs.confirm
                )

                ConsoleSettingsSectionHeader(
                    title = "Secondary Bottom Dock (5 Shortcuts)",
                    subtitle = "Pin up to 5 Android apps beside the Apps drawer button"
                )
                val appsByPkg = uiState.androidApps.associateBy { it.packageName }
                val dockSlots = uiState.settings.bottomDockPackages
                for (slot in 0 until BOTTOM_DOCK_SLOT_COUNT) {
                    val pkg = dockSlots.getOrNull(slot).orEmpty()
                    val assignedApp = pkg.takeIf { it.isNotBlank() }?.let { appsByPkg[it] }
                    val appLabel = assignedApp?.label ?: pkg.ifBlank { "Empty" }
                    val fSlot = focusScope.item(
                        "dock_slot_$slot", 30 + slot * 5,
                        meta = FocusedSettingsItemMeta(
                            key = "dock_slot_$slot",
                            title = "Bottom Dock Slot ${slot + 1}",
                            description = "Press ${glyphs.confirm} to pick or replace the app pinned to Dock Slot ${slot + 1}.",
                            currentValue = appLabel,
                            kind = SettingsControlKind.ACTION,
                            confirmLabel = if (pkg.isNotBlank()) "Change App" else "Pin App",
                            secondaryLabel = if (pkg.isNotBlank()) "Clear Slot" else null
                        ),
                        onSecondary = if (pkg.isNotBlank()) { -> actions.onClearBottomDockSlot(slot) } else null
                    ) { actions.onOpenDockSlotPicker(slot) }

                    ConsoleActionRow(
                        title = "Slot ${slot + 1}: $appLabel",
                        subtitle = pkg.ifBlank { "No shortcut assigned" },
                        valueBadge = if (pkg.isNotBlank()) "Pinned" else "Empty",
                        icon = Icons.Rounded.Apps,
                        isFocused = fSlot,
                        actionBadgeLabel = "${glyphs.confirm} ${if (pkg.isNotBlank()) "Change" else "Pin"}",
                        secondaryBadgeLabel = if (pkg.isNotBlank()) "${glyphs.favorite} Clear" else null,
                        onClick = {
                            actions.onTouchInput()
                            actions.onOpenDockSlotPicker(slot)
                        }
                    )
                }

                if (dockSlots.any { it.isNotBlank() }) {
                    val fClearAll = focusScope.item(
                        "dock_clear_all", 100,
                        meta = FocusedSettingsItemMeta(
                            key = "dock_clear_all",
                            title = "Clear All Dock Shortcuts",
                            description = "Empties all 5 customizable shortcut slots on the Secondary Bottom Dock.",
                            currentValue = "${dockSlots.count { it.isNotBlank() }} pinned",
                            kind = SettingsControlKind.ACTION,
                            confirmLabel = "Clear All"
                        )
                    ) { actions.onClearAllBottomDockSlots() }
                    ConsoleActionRow(
                        title = "Clear All Dock Shortcuts",
                        subtitle = "Remove every shortcut from Slots 1–5",
                        icon = Icons.Rounded.Delete,
                        isFocused = fClearAll,
                        isDestructive = true,
                        actionBadgeLabel = "${glyphs.confirm} Clear All",
                        onClick = {
                            actions.onTouchInput()
                            actions.onClearAllBottomDockSlots()
                        }
                    )
                }
            }

            SettingsSubcategory.IN_GAME_COMPANION -> {
                ConsoleSettingsSectionHeader(title = "In-Game Bottom Companion")
                val f0 = focusScope.item(
                    "companion_enabled", 10,
                    meta = FocusedSettingsItemMeta(
                        key = "companion_enabled",
                        title = "Enable In-Game Companion",
                        description = "Shows artwork, live timer, device telemetry, and editable notes on bottom during single-screen gameplay.",
                        currentValue = if (uiState.settings.companionEnabled) "Enabled" else "Disabled",
                        kind = SettingsControlKind.TOGGLE,
                        confirmLabel = "Toggle"
                    )
                ) { actions.onSetCompanionEnabled(!uiState.settings.companionEnabled) }
                ConsoleToggleRow(
                    title = "Enable In-Game Companion",
                    subtitle = "Shows cover, session timer, telemetry, and game notes on bottom while playing single-screen games",
                    checked = uiState.settings.companionEnabled,
                    onCheckedChange = {
                        actions.onTouchInput()
                        actions.onSetCompanionEnabled(it)
                    },
                    isFocused = f0,
                    confirmGlyph = glyphs.confirm
                )

                val f1 = focusScope.item(
                    "companion_auto_yield", 20,
                    meta = FocusedSettingsItemMeta(
                        key = "companion_auto_yield",
                        title = "Auto-Yield for Dual-Screen Emulators",
                        description = "Automatically hides Bottom Companion when launching dual-screen emulators like MelonDS, Azahar, DraStic, or Cemu.",
                        currentValue = if (uiState.settings.autoYieldDualScreenEmulators) "Enabled" else "Disabled",
                        kind = SettingsControlKind.TOGGLE,
                        confirmLabel = "Toggle"
                    )
                ) { actions.onSetAutoYieldDualScreenEmulators(!uiState.settings.autoYieldDualScreenEmulators) }
                ConsoleToggleRow(
                    title = "Auto-yield for Dual-Screen Emulators",
                    subtitle = "Automatically minimizes bottom companion when launching MelonDS, Azahar, DraStic, or Cemu",
                    checked = uiState.settings.autoYieldDualScreenEmulators,
                    onCheckedChange = {
                        actions.onTouchInput()
                        actions.onSetAutoYieldDualScreenEmulators(it)
                    },
                    isFocused = f1,
                    confirmGlyph = glyphs.confirm
                )

                val f2 = focusScope.item(
                    "companion_dim_oled", 30,
                    meta = FocusedSettingsItemMeta(
                        key = "companion_dim_oled",
                        title = "Start Companion in OLED Blackout",
                        description = "Starts the bottom panel pure black (#000000) to maximize battery; double-tap or press Start to wake.",
                        currentValue = if (uiState.settings.companionDimOled) "Blackout" else "Active",
                        kind = SettingsControlKind.TOGGLE,
                        confirmLabel = "Toggle"
                    )
                ) { actions.onSetCompanionDimOled(!uiState.settings.companionDimOled) }
                ConsoleToggleRow(
                    title = "Start Companion in OLED Blackout",
                    subtitle = "Launches bottom screen dimmed black (#000000) to save battery; double-tap wakes UI",
                    checked = uiState.settings.companionDimOled,
                    onCheckedChange = {
                        actions.onTouchInput()
                        actions.onSetCompanionDimOled(it)
                    },
                    isFocused = f2,
                    confirmGlyph = glyphs.confirm
                )
            }

            SettingsSubcategory.ROMM_ACCOUNT -> {
                var serverUrl by remember(uiState.settings.rommServerUrl) {
                    mutableStateOf(uiState.settings.rommServerUrl.ifBlank { "http://192.168.1.50:3000" })
                }
                var authMode by remember(uiState.settings.rommAuthMode) { mutableStateOf(uiState.settings.rommAuthMode) }
                var username by remember(uiState.settings.rommUsername) { mutableStateOf(uiState.settings.rommUsername) }
                var password by remember(uiState.settings.rommPassword) { mutableStateOf(uiState.settings.rommPassword) }
                var token by remember(uiState.settings.rommApiToken) { mutableStateOf(uiState.settings.rommApiToken) }
                val romm = uiState.rommState

                ConsoleSettingsSectionHeader(
                    title = "RomM Server Connection",
                    subtitle = if (romm.isConnected) "Connected as ${romm.user?.username ?: "User"} (${romm.serverUrl})" else "Not connected"
                )

                val fUrl = focusScope.item(
                    "romm_url_field", 10,
                    meta = FocusedSettingsItemMeta(
                        key = "romm_url_field",
                        title = "RomM Server URL",
                        description = "Base URL of your self-hosted RomM instance.",
                        currentValue = serverUrl,
                        kind = SettingsControlKind.TEXT_FIELD,
                        confirmLabel = "Keyboard",
                        hint = "Example: http://192.168.1.50:3000 (LAN HTTP allowed) or https://romm.domain.com",
                        fieldId = "settings_romm_url"
                    )
                ) { actions.onBeginTextEdit("settings_romm_url") }
                ControllerTextFieldRow(
                    fieldId = "settings_romm_url",
                    label = "RomM Server URL",
                    value = serverUrl,
                    onValueChange = { serverUrl = it },
                    activeTextEditId = coord.activeTextEditId,
                    onBeginEdit = actions.onBeginTextEdit,
                    onEndEdit = actions.onEndTextEdit,
                    isFocused = fUrl,
                    buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                    placeholder = "http://192.168.1.50:3000",
                    onTouchInput = actions.onTouchInput
                )

                val authModes = RommAuthMode.entries
                val authLabel = if (authMode == RommAuthMode.CREDENTIALS) "Username & Password" else "Client API Token"
                val fAuth = focusScope.item(
                    "romm_auth_mode", 20,
                    meta = FocusedSettingsItemMeta(
                        key = "romm_auth_mode",
                        title = "Authentication Mode",
                        description = "Choose OAuth2/Basic username login or a RomM Client API Token (rmm_...).",
                        currentValue = authLabel,
                        kind = SettingsControlKind.STEPPER,
                        confirmLabel = "Switch Mode"
                    ),
                    onStep = { delta ->
                        authMode = authModes[(authModes.indexOf(authMode) + delta).mod(authModes.size)]
                    }
                ) {
                    authMode = authModes[(authModes.indexOf(authMode) + 1).mod(authModes.size)]
                }
                ConsoleStepperRow(
                    title = "Authentication Mode",
                    currentValue = authLabel,
                    subtitle = "Left / Right toggles Credentials vs API Token",
                    isFocused = fAuth,
                    onStep = { delta ->
                        actions.onTouchInput()
                        authMode = authModes[(authModes.indexOf(authMode) + delta).mod(authModes.size)]
                    }
                )

                if (authMode == RommAuthMode.CREDENTIALS) {
                    val fUser = focusScope.item(
                        "romm_user_field", 30,
                        meta = FocusedSettingsItemMeta(
                            key = "romm_user_field",
                            title = "RomM Username",
                            description = "Hover and press A to type your RomM username.",
                            currentValue = username.ifBlank { "Empty" },
                            kind = SettingsControlKind.TEXT_FIELD,
                            confirmLabel = "Keyboard",
                            fieldId = "settings_romm_user"
                        )
                    ) { actions.onBeginTextEdit("settings_romm_user") }
                    ControllerTextFieldRow(
                        fieldId = "settings_romm_user",
                        label = "Username",
                        value = username,
                        onValueChange = { username = it },
                        activeTextEditId = coord.activeTextEditId,
                        onBeginEdit = actions.onBeginTextEdit,
                        onEndEdit = actions.onEndTextEdit,
                        isFocused = fUser,
                        buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                        placeholder = "RomM username",
                        onTouchInput = actions.onTouchInput
                    )

                    val fPass = focusScope.item(
                        "romm_pass_field", 40,
                        meta = FocusedSettingsItemMeta(
                            key = "romm_pass_field",
                            title = "RomM Password",
                            description = "Stored encrypted with AES-256-GCM in Android Keystore.",
                            currentValue = if (password.isNotEmpty()) "Configured" else "Empty",
                            kind = SettingsControlKind.TEXT_FIELD,
                            confirmLabel = "Keyboard",
                            fieldId = "settings_romm_pass"
                        )
                    ) { actions.onBeginTextEdit("settings_romm_pass") }
                    ControllerTextFieldRow(
                        fieldId = "settings_romm_pass",
                        label = "Password",
                        value = password,
                        onValueChange = { password = it },
                        activeTextEditId = coord.activeTextEditId,
                        onBeginEdit = actions.onBeginTextEdit,
                        onEndEdit = actions.onEndTextEdit,
                        isFocused = fPass,
                        buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                        isPassword = true,
                        placeholder = "Enter password",
                        onDone = { actions.onConnectRomm(serverUrl, authMode, username, password, token) },
                        onTouchInput = actions.onTouchInput
                    )
                } else {
                    val fTok = focusScope.item(
                        "romm_token_field", 30,
                        meta = FocusedSettingsItemMeta(
                            key = "romm_token_field",
                            title = "Client API Token",
                            description = "Paste or type a RomM Client API Token (rmm_...). Encrypted at rest.",
                            currentValue = if (token.isNotEmpty()) "Configured" else "Empty",
                            kind = SettingsControlKind.TEXT_FIELD,
                            confirmLabel = "Keyboard",
                            hint = "Create in RomM Web UI -> Profile -> API Tokens",
                            fieldId = "settings_romm_token"
                        )
                    ) { actions.onBeginTextEdit("settings_romm_token") }
                    ControllerTextFieldRow(
                        fieldId = "settings_romm_token",
                        label = "Client API Token",
                        value = token,
                        onValueChange = { token = it },
                        activeTextEditId = coord.activeTextEditId,
                        onBeginEdit = actions.onBeginTextEdit,
                        onEndEdit = actions.onEndTextEdit,
                        isFocused = fTok,
                        buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                        isPassword = true,
                        placeholder = "rmm_...",
                        onDone = { actions.onConnectRomm(serverUrl, authMode, username, password, token) },
                        onTouchInput = actions.onTouchInput
                    )
                }

                val fConnect = focusScope.item(
                    "romm_connect", 60,
                    meta = FocusedSettingsItemMeta(
                        key = "romm_connect",
                        title = if (romm.isConnected) "Reconnect RomM Server" else "Connect to RomM Server",
                        description = "Authenticates against $serverUrl and refreshes your remote platforms.",
                        currentValue = serverUrl,
                        kind = SettingsControlKind.ACTION,
                        confirmLabel = if (romm.isConnected) "Reconnect" else "Connect"
                    )
                ) { actions.onConnectRomm(serverUrl, authMode, username, password, token) }
                ConsoleActionRow(
                    title = if (romm.isConnected) "Reconnect RomM Server" else "Connect to RomM Server",
                    subtitle = serverUrl,
                    icon = Icons.Rounded.AccountCircle,
                    isFocused = fConnect,
                    actionBadgeLabel = "${glyphs.confirm} ${if (romm.isConnected) "Reconnect" else "Connect"}",
                    onClick = {
                        actions.onTouchInput()
                        actions.onConnectRomm(serverUrl, authMode, username, password, token)
                    }
                )

                if (romm.isConnected) {
                    val fDisconnect = focusScope.item(
                        "romm_disconnect", 70,
                        meta = FocusedSettingsItemMeta(
                            key = "romm_disconnect",
                            title = "Disconnect RomM Server",
                            description = "Clears active session state from RomM Server.",
                            currentValue = "Connected",
                            kind = SettingsControlKind.ACTION,
                            confirmLabel = "Disconnect"
                        )
                    ) { actions.onDisconnectRomm() }
                    ConsoleActionRow(
                        title = "Disconnect",
                        subtitle = "Sign out of RomM Server",
                        icon = Icons.Rounded.Close,
                        isFocused = fDisconnect,
                        isDestructive = true,
                        actionBadgeLabel = "${glyphs.confirm} Disconnect",
                        onClick = {
                            actions.onTouchInput()
                            actions.onDisconnectRomm()
                        }
                    )
                }

                val fAutoScrape = focusScope.item(
                    "romm_auto_scrape", 80,
                    meta = FocusedSettingsItemMeta(
                        key = "romm_auto_scrape",
                        title = "Auto-Scrape Media After ROM Download",
                        description = "Automatically enriches downloaded ROMs with covers and hero art into your Scraped Media folder.",
                        currentValue = if (uiState.settings.rommAutoScrapeAfterDownload) "On" else "Off",
                        kind = SettingsControlKind.TOGGLE,
                        confirmLabel = "Toggle"
                    )
                ) { actions.onSetRommAutoScrapeAfterDownload(!uiState.settings.rommAutoScrapeAfterDownload) }
                ConsoleToggleRow(
                    title = "Auto-scrape media after ROM download",
                    subtitle = "Enriches newly downloaded RomM games with missing covers & heroes",
                    checked = uiState.settings.rommAutoScrapeAfterDownload,
                    onCheckedChange = {
                        actions.onTouchInput()
                        actions.onSetRommAutoScrapeAfterDownload(it)
                    },
                    isFocused = fAutoScrape,
                    confirmGlyph = glyphs.confirm
                )
            }

            SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT -> {
                var raUser by remember(uiState.settings.raUsername) { mutableStateOf(uiState.settings.raUsername) }
                var raKey by remember(uiState.settings.raWebApiKey) { mutableStateOf(uiState.settings.raWebApiKey) }
                val ra = uiState.raState

                ConsoleSettingsSectionHeader(
                    title = "RetroAchievements Account",
                    subtitle = if (ra.isLoggedIn) "Signed in as ${ra.username} (${ra.profile?.totalPoints ?: 0} pts)" else "Not signed in"
                )

                val fRaUser = focusScope.item(
                    "ra_user_field", 10,
                    meta = FocusedSettingsItemMeta(
                        key = "ra_user_field",
                        title = "RetroAchievements Username",
                        description = "Your public RetroAchievements.org account name.",
                        currentValue = raUser.ifBlank { "Empty" },
                        kind = SettingsControlKind.TEXT_FIELD,
                        confirmLabel = "Keyboard",
                        hint = "Case-insensitive RetroAchievements username",
                        fieldId = "settings_ra_user"
                    )
                ) { actions.onBeginTextEdit("settings_ra_user") }
                ControllerTextFieldRow(
                    fieldId = "settings_ra_user",
                    label = "Username",
                    value = raUser,
                    onValueChange = { raUser = it },
                    activeTextEditId = coord.activeTextEditId,
                    onBeginEdit = actions.onBeginTextEdit,
                    onEndEdit = actions.onEndTextEdit,
                    isFocused = fRaUser,
                    buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                    placeholder = "Enter RetroAchievements username",
                    onTouchInput = actions.onTouchInput
                )

                val fRaKey = focusScope.item(
                    "ra_key_field", 20,
                    meta = FocusedSettingsItemMeta(
                        key = "ra_key_field",
                        title = "Web API Key",
                        description = "Encrypted in Android Keystore and never included in backups.",
                        currentValue = if (raKey.isNotEmpty()) "Configured" else "Empty",
                        kind = SettingsControlKind.TEXT_FIELD,
                        confirmLabel = "Keyboard",
                        hint = "Found at RetroAchievements.org -> Settings -> Keys",
                        fieldId = "settings_ra_key"
                    )
                ) { actions.onBeginTextEdit("settings_ra_key") }
                ControllerTextFieldRow(
                    fieldId = "settings_ra_key",
                    label = "Web API Key",
                    value = raKey,
                    onValueChange = { raKey = it },
                    activeTextEditId = coord.activeTextEditId,
                    onBeginEdit = actions.onBeginTextEdit,
                    onEndEdit = actions.onEndTextEdit,
                    isFocused = fRaKey,
                    buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                    isPassword = true,
                    placeholder = "Paste Web API Key",
                    onDone = { actions.onLoginRa(raUser, raKey) },
                    onTouchInput = actions.onTouchInput
                )

                val fLogin = focusScope.item(
                    "ra_login", 30,
                    meta = FocusedSettingsItemMeta(
                        key = "ra_login",
                        title = if (ra.isLoggedIn) "Re-sync RetroAchievements" else "Sign In",
                        description = "Authenticates and syncs your completion progress and Want to Play list.",
                        currentValue = raUser.ifBlank { "Sign In" },
                        kind = SettingsControlKind.ACTION,
                        confirmLabel = if (ra.isLoggedIn) "Sync" else "Sign In"
                    )
                ) { actions.onLoginRa(raUser, raKey) }
                ConsoleActionRow(
                    title = if (ra.isLoggedIn) "Re-sync Account" else "Sign In",
                    subtitle = if (ra.isLoggedIn) "Refresh points, completion & planner sync" else "Connect to RetroAchievements.org",
                    icon = Icons.Rounded.AccountCircle,
                    isFocused = fLogin,
                    actionBadgeLabel = "${glyphs.confirm} ${if (ra.isLoggedIn) "Sync" else "Sign In"}",
                    onClick = {
                        actions.onTouchInput()
                        actions.onLoginRa(raUser, raKey)
                    }
                )

                if (ra.isLoggedIn) {
                    val fLogout = focusScope.item(
                        "ra_logout", 40,
                        meta = FocusedSettingsItemMeta(
                            key = "ra_logout",
                            title = "Sign Out",
                            description = "Disconnects your RetroAchievements session.",
                            currentValue = ra.username,
                            kind = SettingsControlKind.ACTION,
                            confirmLabel = "Sign Out"
                        )
                    ) { actions.onLogoutRa() }
                    ConsoleActionRow(
                        title = "Sign Out",
                        subtitle = "Clear stored RetroAchievements credentials",
                        icon = Icons.Rounded.Close,
                        isFocused = fLogout,
                        isDestructive = true,
                        actionBadgeLabel = "${glyphs.confirm} Sign Out",
                        onClick = {
                            actions.onTouchInput()
                            actions.onLogoutRa()
                        }
                    )
                }
            }

            SettingsSubcategory.ARTWORK_SCRAPERS -> {
                var sgdbKey by remember(uiState.settings.steamGridDbApiKey) { mutableStateOf(uiState.settings.steamGridDbApiKey) }
                var ssUser by remember(uiState.settings.screenScraperUser) { mutableStateOf(uiState.settings.screenScraperUser) }
                var ssPass by remember(uiState.settings.screenScraperPassword) { mutableStateOf(uiState.settings.screenScraperPassword) }

                ConsoleSettingsSectionHeader(
                    title = "Local Media & Online Scrapers",
                    subtitle = "Libretro Thumbnails works zero-config. Optional keys unlock SteamGridDB & ScreenScraper."
                )

                val fAutoImport = focusScope.item(
                    "scraper_auto_import", 10,
                    meta = FocusedSettingsItemMeta(
                        key = "scraper_auto_import",
                        title = "Auto-Import ES-DE / Daijisho Media & gamelist.xml",
                        description = "Reads local downloaded_media and gamelist.xml automatically during library scans.",
                        currentValue = if (uiState.settings.autoImportLocalMedia) "On" else "Off",
                        kind = SettingsControlKind.TOGGLE,
                        confirmLabel = "Toggle"
                    )
                ) { actions.onSetAutoImportLocalMedia(!uiState.settings.autoImportLocalMedia) }
                ConsoleToggleRow(
                    title = "Auto-import ES-DE / Daijisho Media & gamelist.xml",
                    subtitle = "Reads downloaded_media and gamelist.xml automatically during scans",
                    checked = uiState.settings.autoImportLocalMedia,
                    onCheckedChange = {
                        actions.onTouchInput()
                        actions.onSetAutoImportLocalMedia(it)
                    },
                    isFocused = fAutoImport,
                    confirmGlyph = glyphs.confirm
                )

                val fSgdb = focusScope.item(
                    "scraper_sgdb_field", 20,
                    meta = FocusedSettingsItemMeta(
                        key = "scraper_sgdb_field",
                        title = "SteamGridDB API Key (optional)",
                        description = "Unlocks wide 16:9 hero banners and transparent game logos.",
                        currentValue = if (sgdbKey.isNotEmpty()) "Configured" else "Unset",
                        kind = SettingsControlKind.TEXT_FIELD,
                        confirmLabel = "Keyboard",
                        hint = "Generate under SteamGridDB.com -> Preferences -> API",
                        fieldId = "settings_sgdb_key"
                    )
                ) { actions.onBeginTextEdit("settings_sgdb_key") }
                ControllerTextFieldRow(
                    fieldId = "settings_sgdb_key",
                    label = "SteamGridDB API Key (optional)",
                    value = sgdbKey,
                    onValueChange = { sgdbKey = it },
                    activeTextEditId = coord.activeTextEditId,
                    onBeginEdit = actions.onBeginTextEdit,
                    onEndEdit = actions.onEndTextEdit,
                    isFocused = fSgdb,
                    buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                    isPassword = true,
                    placeholder = "Optional API key",
                    onTouchInput = actions.onTouchInput
                )

                val fSsUser = focusScope.item(
                    "scraper_ss_user_field", 30,
                    meta = FocusedSettingsItemMeta(
                        key = "scraper_ss_user_field",
                        title = "ScreenScraper Username (optional)",
                        description = "Enables hash/name metadata, synopsis, and region lookup via ScreenScraper.fr.",
                        currentValue = ssUser.ifBlank { "Unset" },
                        kind = SettingsControlKind.TEXT_FIELD,
                        confirmLabel = "Keyboard",
                        fieldId = "settings_ss_user"
                    )
                ) { actions.onBeginTextEdit("settings_ss_user") }
                ControllerTextFieldRow(
                    fieldId = "settings_ss_user",
                    label = "ScreenScraper Username",
                    value = ssUser,
                    onValueChange = { ssUser = it },
                    activeTextEditId = coord.activeTextEditId,
                    onBeginEdit = actions.onBeginTextEdit,
                    onEndEdit = actions.onEndTextEdit,
                    isFocused = fSsUser,
                    buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                    placeholder = "Optional username",
                    onTouchInput = actions.onTouchInput
                )

                val fSsPass = focusScope.item(
                    "scraper_ss_pass_field", 40,
                    meta = FocusedSettingsItemMeta(
                        key = "scraper_ss_pass_field",
                        title = "ScreenScraper Password (optional)",
                        description = "Stored encrypted inside Android Keystore.",
                        currentValue = if (ssPass.isNotEmpty()) "Configured" else "Unset",
                        kind = SettingsControlKind.TEXT_FIELD,
                        confirmLabel = "Keyboard",
                        fieldId = "settings_ss_pass"
                    )
                ) { actions.onBeginTextEdit("settings_ss_pass") }
                ControllerTextFieldRow(
                    fieldId = "settings_ss_pass",
                    label = "ScreenScraper Password",
                    value = ssPass,
                    onValueChange = { ssPass = it },
                    activeTextEditId = coord.activeTextEditId,
                    onBeginEdit = actions.onBeginTextEdit,
                    onEndEdit = actions.onEndTextEdit,
                    isFocused = fSsPass,
                    buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                    isPassword = true,
                    placeholder = "Optional password",
                    onDone = { actions.onSaveScraperCredentials(sgdbKey, ssUser, ssPass) },
                    onTouchInput = actions.onTouchInput
                )

                val fSaveCred = focusScope.item(
                    "scraper_save_creds", 50,
                    meta = FocusedSettingsItemMeta(
                        key = "scraper_save_creds",
                        title = "Save Scraper Credentials",
                        description = "Encrypts and persists your SteamGridDB & ScreenScraper keys.",
                        currentValue = "Keystore Encrypted",
                        kind = SettingsControlKind.ACTION,
                        confirmLabel = "Save"
                    )
                ) { actions.onSaveScraperCredentials(sgdbKey, ssUser, ssPass) }
                ConsoleActionRow(
                    title = "Save Credentials",
                    subtitle = "Store SteamGridDB & ScreenScraper keys securely",
                    icon = Icons.Rounded.Save,
                    isFocused = fSaveCred,
                    actionBadgeLabel = "${glyphs.confirm} Save",
                    onClick = {
                        actions.onTouchInput()
                        actions.onSaveScraperCredentials(sgdbKey, ssUser, ssPass)
                    }
                )

                ConsoleSettingsSectionHeader(title = "Batch Artwork Scraping")
                if (uiState.scrapeProgress.isScraping || !uiState.scrapeProgress.lastMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = InfinityColors.SurfaceObsidian,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (uiState.scrapeProgress.isScraping) {
                                val total = uiState.scrapeProgress.total.coerceAtLeast(1)
                                LinearProgressIndicator(
                                    progress = { uiState.scrapeProgress.completed.toFloat() / total.toFloat() },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = "Scraping ${uiState.scrapeProgress.completed}/${uiState.scrapeProgress.total}: ${uiState.scrapeProgress.currentTitle}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent
                                )
                            } else {
                                Text(
                                    text = uiState.scrapeProgress.lastMessage.orEmpty(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InfinityColors.Success
                                )
                            }
                        }
                    }
                }

                val fMissing = if (!uiState.scrapeProgress.isScraping) {
                    focusScope.item(
                        "scraper_batch_missing", 60,
                        meta = FocusedSettingsItemMeta(
                            key = "scraper_batch_missing",
                            title = "Scrape Missing Covers",
                            description = "Runs a background WorkManager job to download missing artwork for your library.",
                            currentValue = "${uiState.allGamesCount} games",
                            kind = SettingsControlKind.ACTION,
                            confirmLabel = "Scrape"
                        )
                    ) { actions.onTriggerBatchScrape(true) }
                } else false
                ConsoleActionRow(
                    title = "Scrape Missing Covers",
                    subtitle = "Queue background WorkManager job for unscraped games",
                    icon = Icons.Rounded.PhotoLibrary,
                    isFocused = fMissing,
                    enabled = !uiState.scrapeProgress.isScraping,
                    actionBadgeLabel = "${glyphs.confirm} Start",
                    onClick = {
                        actions.onTouchInput()
                        actions.onTriggerBatchScrape(true)
                    }
                )

                val fAll = if (!uiState.scrapeProgress.isScraping) {
                    focusScope.item(
                        "scraper_batch_all", 70,
                        meta = FocusedSettingsItemMeta(
                            key = "scraper_batch_all",
                            title = "Rescrape All",
                            description = "Re-fetches artwork and metadata across every game in your library.",
                            currentValue = "Full Refresh",
                            kind = SettingsControlKind.ACTION,
                            confirmLabel = "Rescrape"
                        )
                    ) { actions.onTriggerBatchScrape(false) }
                } else false
                ConsoleActionRow(
                    title = "Rescrape All",
                    subtitle = "Refresh artwork across your entire library",
                    icon = Icons.Rounded.Refresh,
                    isFocused = fAll,
                    enabled = !uiState.scrapeProgress.isScraping,
                    actionBadgeLabel = "${glyphs.confirm} Rescrape",
                    onClick = {
                        actions.onTouchInput()
                        actions.onTriggerBatchScrape(false)
                    }
                )

                if (uiState.scrapeProgress.isScraping) {
                    val fCancel = focusScope.item(
                        "scraper_cancel", 80,
                        meta = FocusedSettingsItemMeta(
                            key = "scraper_cancel",
                            title = "Cancel Batch Scrape",
                            description = "Cancels the running artwork scraping worker.",
                            currentValue = "Running",
                            kind = SettingsControlKind.ACTION,
                            confirmLabel = "Cancel"
                        )
                    ) { actions.onCancelBatchScrape() }
                    ConsoleActionRow(
                        title = "Cancel Scrape",
                        subtitle = "Stop background artwork worker",
                        icon = Icons.Rounded.Close,
                        isFocused = fCancel,
                        isDestructive = true,
                        actionBadgeLabel = "${glyphs.confirm} Cancel",
                        onClick = {
                            actions.onTouchInput()
                            actions.onCancelBatchScrape()
                        }
                    )
                }
            }

            SettingsSubcategory.CUSTOM_EMULATORS -> {
                ConsoleSettingsSectionHeader(
                    title = "Custom Emulator Profiles",
                    subtitle = "Press ${glyphs.confirm} to edit, ${glyphs.favorite} to delete, or ${glyphs.details} for options."
                )
                val fAdd = focusScope.item(
                    "custom_emu_add", 10,
                    meta = FocusedSettingsItemMeta(
                        key = "custom_emu_add",
                        title = "Add Custom Emulator",
                        description = "Create a custom Android Intent launcher profile for standalone emulators or RetroArch cores.",
                        currentValue = "${uiState.customEmulators.size} defined",
                        kind = SettingsControlKind.ACTION,
                        confirmLabel = "Add"
                    )
                ) { onShowCreateCustomEmu() }
                ConsoleActionRow(
                    title = "Add Custom Emulator",
                    subtitle = "Create a custom package, action & URI launcher profile",
                    icon = Icons.Rounded.Add,
                    isFocused = fAdd,
                    actionBadgeLabel = "${glyphs.confirm} New",
                    onClick = {
                        actions.onTouchInput()
                        onShowCreateCustomEmu()
                    }
                )

                if (uiState.customEmulators.isEmpty()) {
                    Text(
                        text = "No custom emulators defined yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InfinityColors.TextMuted,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                } else {
                    uiState.customEmulators.forEachIndexed { idx, custom ->
                        val openRowOptions = {
                            onShowRowOptions(
                                RowOptionsState(
                                    title = custom.name,
                                    subtitle = "${custom.packageName} • ${custom.uriMode}",
                                    options = listOf(
                                        ConsoleOptionItem("edit", "Edit Profile", "Modify package, URI mode, or supported consoles"),
                                        ConsoleOptionItem("delete", "Delete Profile", "Remove ${custom.name} permanently", isDestructive = true),
                                        ConsoleOptionItem("cancel", "Close")
                                    ),
                                    onSelect = { opt ->
                                        when (opt.id) {
                                            "edit" -> onEditCustomEmu(custom)
                                            "delete" -> actions.onDeleteCustomEmulator(custom.id)
                                        }
                                    }
                                )
                            )
                        }
                        val rowFocused = focusScope.item(
                            "custom_emu_${custom.id}", 100 + idx,
                            meta = FocusedSettingsItemMeta(
                                key = "custom_emu_${custom.id}",
                                title = custom.name,
                                description = "${custom.packageName} • ${custom.uriMode}",
                                currentValue = custom.uriMode,
                                kind = SettingsControlKind.ACTION,
                                confirmLabel = "Edit",
                                secondaryLabel = "Delete",
                                optionsLabel = "Options"
                            ),
                            onSecondary = { actions.onDeleteCustomEmulator(custom.id) },
                            onOptions = openRowOptions
                        ) { onEditCustomEmu(custom) }

                        ConsoleActionRow(
                            title = custom.name,
                            subtitle = "${custom.packageName} • ${custom.uriMode}",
                            valueBadge = if (custom.usesDualScreen) "Dual-Screen" else null,
                            icon = Icons.Rounded.SportsEsports,
                            isFocused = rowFocused,
                            actionBadgeLabel = "${glyphs.confirm} Edit",
                            secondaryBadgeLabel = "${glyphs.favorite} Delete",
                            onClick = {
                                actions.onTouchInput()
                                openRowOptions()
                            }
                        )
                    }
                }
            }

            SettingsSubcategory.ANDROID_HOME_LAUNCHER -> {
                ConsoleSettingsSectionHeader(title = "Android Home Launcher Mode")
                val fToggle = focusScope.item(
                    "home_enable", 10,
                    meta = FocusedSettingsItemMeta(
                        key = "home_enable",
                        title = "Enable Infinity-FE as Home Launcher Option",
                        description = "Registers Infinity-FE in Android's Default Home chooser while preserving Secondary screen on Home button presses.",
                        currentValue = if (uiState.settings.homeLauncherEnabled) "Enabled" else "Disabled",
                        kind = SettingsControlKind.TOGGLE,
                        confirmLabel = "Toggle"
                    )
                ) { actions.onSetHomeLauncherEnabled(!uiState.settings.homeLauncherEnabled) }
                ConsoleToggleRow(
                    title = "Enable Infinity-FE as Home Launcher Option",
                    subtitle = "Disabled by default so it won't hijack your launcher until enabled",
                    checked = uiState.settings.homeLauncherEnabled,
                    onCheckedChange = {
                        actions.onTouchInput()
                        actions.onSetHomeLauncherEnabled(it)
                    },
                    isFocused = fToggle,
                    confirmGlyph = glyphs.confirm
                )

                val fSystem = focusScope.item(
                    "home_open_settings", 20,
                    meta = FocusedSettingsItemMeta(
                        key = "home_open_settings",
                        title = "Open Android Default Home Settings",
                        description = "Jumps directly to Android Settings to choose Infinity-FE as your active Home app.",
                        currentValue = "System Settings",
                        kind = SettingsControlKind.ACTION,
                        confirmLabel = "Open"
                    )
                ) { actions.onOpenSystemHomeSettings() }
                ConsoleActionRow(
                    title = "Open Android Default Home Settings",
                    subtitle = "Choose Infinity-FE in Android's Home App selector",
                    icon = Icons.Rounded.Home,
                    isFocused = fSystem,
                    actionBadgeLabel = "${glyphs.confirm} Open",
                    onClick = {
                        actions.onTouchInput()
                        actions.onOpenSystemHomeSettings()
                    }
                )
            }

            SettingsSubcategory.GAMEPAD_PROMPTS -> {
                ConsoleSettingsSectionHeader(title = "Prompts & Button Mapping")
                val glyphStyles = ButtonGlyphStyle.entries
                val currentGlyphText = if (uiState.settings.buttonGlyphStyle == ButtonGlyphStyle.XBOX) {
                    "Xbox (A / B)"
                } else {
                    "Nintendo (B / A)"
                }
                val fGlyph = focusScope.item(
                    "prompts_glyphs_stepper", 10,
                    meta = FocusedSettingsItemMeta(
                        key = "prompts_glyphs_stepper",
                        title = "Button Prompt Glyphs",
                        description = "Choose Xbox (A Confirm / B Back) or Nintendo (B Confirm / A Back) visual prompts across all bars and badges.",
                        currentValue = currentGlyphText,
                        kind = SettingsControlKind.STEPPER,
                        confirmLabel = "Switch"
                    ),
                    onStep = { delta ->
                        val next = glyphStyles[(glyphStyles.indexOf(uiState.settings.buttonGlyphStyle) + delta).mod(glyphStyles.size)]
                        actions.onSetButtonGlyphStyle(next)
                    }
                ) {
                    val next = glyphStyles[(glyphStyles.indexOf(uiState.settings.buttonGlyphStyle) + 1).mod(glyphStyles.size)]
                    actions.onSetButtonGlyphStyle(next)
                }
                ConsoleStepperRow(
                    title = "Gamepad Face Button Prompts",
                    currentValue = currentGlyphText,
                    subtitle = "Displayed glyph labels across HUD, prompts & badges",
                    isFocused = fGlyph,
                    onStep = { delta ->
                        actions.onTouchInput()
                        val next = glyphStyles[(glyphStyles.indexOf(uiState.settings.buttonGlyphStyle) + delta).mod(glyphStyles.size)]
                        actions.onSetButtonGlyphStyle(next)
                    }
                )

                val fSwapAb = focusScope.item(
                    "prompts_swap_ab", 20,
                    meta = FocusedSettingsItemMeta(
                        key = "prompts_swap_ab",
                        title = "Swap Confirm & Back (A ↔ B)",
                        description = "Flips physical South/East controller buttons independently from displayed glyphs.",
                        currentValue = if (uiState.settings.swapConfirmBackButtons) "Swapped" else "Standard",
                        kind = SettingsControlKind.TOGGLE,
                        confirmLabel = "Toggle"
                    )
                ) { actions.onSetSwapConfirmBackButtons(!uiState.settings.swapConfirmBackButtons) }
                ConsoleToggleRow(
                    title = "Swap Confirm & Back (A ↔ B)",
                    subtitle = "Flip physical South/East face buttons independently from glyphs",
                    checked = uiState.settings.swapConfirmBackButtons,
                    onCheckedChange = {
                        actions.onTouchInput()
                        actions.onSetSwapConfirmBackButtons(it)
                    },
                    isFocused = fSwapAb,
                    confirmGlyph = glyphs.confirm
                )

                val fHaptics = focusScope.item(
                    "prompts_haptics", 30,
                    meta = FocusedSettingsItemMeta(
                        key = "prompts_haptics",
                        title = "Controller Haptic Feedback",
                        description = "Subtle tactile click on controller navigation and confirms.",
                        currentValue = if (uiState.settings.hapticFeedbackEnabled) "Enabled" else "Off",
                        kind = SettingsControlKind.TOGGLE,
                        confirmLabel = "Toggle"
                    )
                ) { actions.onSetHapticFeedbackEnabled(!uiState.settings.hapticFeedbackEnabled) }
                ConsoleToggleRow(
                    title = "Controller Haptic Feedback",
                    subtitle = "Subtle tactile pulse when navigating or confirming with controller",
                    checked = uiState.settings.hapticFeedbackEnabled,
                    onCheckedChange = {
                        actions.onTouchInput()
                        actions.onSetHapticFeedbackEnabled(it)
                    },
                    isFocused = fHaptics,
                    confirmGlyph = glyphs.confirm
                )

                ConsoleSettingsSectionHeader(title = "Analog Stick Sensitivity")
                val dzPresets = listOf(
                    0.35f to "35% Tight",
                    0.45f to "45% Responsive",
                    0.55f to "55% Balanced",
                    0.70f to "70% Relaxed"
                )
                val nearestIdx = dzPresets.indices.minByOrNull { i ->
                    kotlin.math.abs(dzPresets[i].first - uiState.settings.analogDeadzone)
                } ?: 2
                val currentDz = dzPresets[nearestIdx]
                val fDeadzone = focusScope.item(
                    "prompts_deadzone_stepper", 40,
                    meta = FocusedSettingsItemMeta(
                        key = "prompts_deadzone_stepper",
                        title = "Analog Stick Deadzone",
                        description = "How far the thumbstick must tilt before menu cursor navigation fires.",
                        currentValue = currentDz.second,
                        kind = SettingsControlKind.STEPPER,
                        confirmLabel = "Cycle",
                        deadzoneFraction = currentDz.first
                    ),
                    onStep = { delta ->
                        val next = dzPresets[(nearestIdx + delta).mod(dzPresets.size)]
                        actions.onSetAnalogDeadzone(next.first)
                    }
                ) {
                    val next = dzPresets[(nearestIdx + 1).mod(dzPresets.size)]
                    actions.onSetAnalogDeadzone(next.first)
                }
                ConsoleStepperRow(
                    title = "Analog Stick Deadzone",
                    currentValue = currentDz.second,
                    subtitle = "Left / Right steps between 35% Tight and 70% Relaxed",
                    isFocused = fDeadzone,
                    onStep = { delta ->
                        actions.onTouchInput()
                        val next = dzPresets[(nearestIdx + delta).mod(dzPresets.size)]
                        actions.onSetAnalogDeadzone(next.first)
                    }
                )
            }

            SettingsSubcategory.THEME_ACCENTS -> {
                ConsoleSettingsSectionHeader(title = "OLED Theme & Accent Colors")
                val fDyn = focusScope.item(
                    "theme_dynamic", 10,
                    meta = FocusedSettingsItemMeta(
                        key = "theme_dynamic",
                        title = "Dynamic Box-Art Accent Color",
                        description = "Extracts an accent highlight directly from the highlighted console or box artwork on pure #000000 OLED.",
                        currentValue = if (uiState.settings.dynamicAccentEnabled) "Dynamic" else "Fixed",
                        kind = SettingsControlKind.TOGGLE,
                        confirmLabel = "Toggle",
                        accentHex = uiState.settings.fixedAccentHex
                    )
                ) { actions.onSetDynamicAccentEnabled(!uiState.settings.dynamicAccentEnabled) }
                ConsoleToggleRow(
                    title = "Dynamic Box-Art Accent Color",
                    subtitle = "Extracts vibrant highlights from cover art & console banners",
                    checked = uiState.settings.dynamicAccentEnabled,
                    onCheckedChange = {
                        actions.onTouchInput()
                        actions.onSetDynamicAccentEnabled(it)
                    },
                    isFocused = fDyn,
                    confirmGlyph = glyphs.confirm
                )

                if (!uiState.settings.dynamicAccentEnabled) {
                    val swatches = listOf(
                        "#38BDF8" to "Cyan Glow",
                        "#6366F1" to "Indigo Pulse",
                        "#EC4899" to "Neon Rose",
                        "#22C55E" to "Emerald OLED",
                        "#F59E0B" to "Amber Gold",
                        "#EF4444" to "Crimson Edge"
                    )
                    val curIdx = swatches.indexOfFirst { (hex, _) ->
                        uiState.settings.fixedAccentHex.equals(hex, ignoreCase = true)
                    }.let { if (it >= 0) it else 0 }
                    val currentSwatch = swatches[curIdx]
                    val fSwatch = focusScope.item(
                        "theme_fixed_stepper", 20,
                        meta = FocusedSettingsItemMeta(
                            key = "theme_fixed_stepper",
                            title = "Fixed OLED Accent Color",
                            description = "Left / Right cycles through curated high-contrast AMOLED accent swatches.",
                            currentValue = currentSwatch.second,
                            kind = SettingsControlKind.STEPPER,
                            confirmLabel = "Next Color",
                            accentHex = currentSwatch.first
                        ),
                        onStep = { delta ->
                            val next = swatches[(curIdx + delta).mod(swatches.size)]
                            actions.onSetFixedAccentHex(next.first)
                        }
                    ) {
                        val next = swatches[(curIdx + 1).mod(swatches.size)]
                        actions.onSetFixedAccentHex(next.first)
                    }
                    ConsoleStepperRow(
                        title = "Fixed Accent Color",
                        currentValue = currentSwatch.second,
                        subtitle = currentSwatch.first,
                        swatchColor = DynamicPaletteExtractor.parseColorSafe(currentSwatch.first, accent),
                        isFocused = fSwatch,
                        onStep = { delta ->
                            actions.onTouchInput()
                            val next = swatches[(curIdx + delta).mod(swatches.size)]
                            actions.onSetFixedAccentHex(next.first)
                        }
                    )
                }
            }

            else -> Unit
        }
    }

    LaunchedEffect(subcategory, registry.version) {
        actions.onSetSettingsDetailItemCount(registry.itemCount)
    }

    val currentMeta = if (coord.settingsDetailFocused && !modalOverlayActive) {
        registry.metaAt(coord.focusedSettingsItemIndex)
    } else {
        null
    }
    LaunchedEffect(coord.settingsDetailFocused, coord.focusedSettingsItemIndex, registry.version, currentMeta, modalOverlayActive) {
        actions.onUpdateFocusedSettingsMeta(currentMeta)
    }

    var handledActivateNonce by remember { mutableIntStateOf(coord.settingsActivateNonce) }
    LaunchedEffect(coord.settingsActivateNonce) {
        if (coord.settingsActivateNonce > handledActivateNonce) {
            handledActivateNonce = coord.settingsActivateNonce
            if (!modalOverlayActive) {
                registry.activate(coord.focusedSettingsItemIndex)
            }
        }
    }

    var handledStepNonce by remember { mutableIntStateOf(coord.settingsStepNonce) }
    LaunchedEffect(coord.settingsStepNonce) {
        if (coord.settingsStepNonce > handledStepNonce) {
            handledStepNonce = coord.settingsStepNonce
            if (!modalOverlayActive) {
                registry.step(coord.focusedSettingsItemIndex, coord.settingsStepDelta)
            }
        }
    }

    var handledSecondaryNonce by remember { mutableIntStateOf(coord.settingsSecondaryNonce) }
    LaunchedEffect(coord.settingsSecondaryNonce) {
        if (coord.settingsSecondaryNonce > handledSecondaryNonce) {
            handledSecondaryNonce = coord.settingsSecondaryNonce
            if (!modalOverlayActive) {
                registry.secondary(coord.focusedSettingsItemIndex)
            }
        }
    }

    var handledOptionsNonce by remember { mutableIntStateOf(coord.settingsOptionsNonce) }
    LaunchedEffect(coord.settingsOptionsNonce) {
        if (coord.settingsOptionsNonce > handledOptionsNonce) {
            handledOptionsNonce = coord.settingsOptionsNonce
            if (!modalOverlayActive) {
                registry.options(coord.focusedSettingsItemIndex)
            }
        }
    }
}

@Composable
private fun SettingsLazyDetailSubcategory(
    subcategory: SettingsSubcategory,
    uiState: InfinityUiState,
    actions: SettingsActions,
    modalOverlayActive: Boolean,
    onShowCreateFolder: () -> Unit,
    onEditFolder: (AppFolderInfo) -> Unit,
    onPickFolderApps: (Long) -> Unit,
    onShowRowOptions: (RowOptionsState) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val coord = uiState.coordinator
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER
    val glyphs = buttonGlyphsFor(uiState.settings.buttonGlyphStyle)
    val lazyListState = rememberLazyListState()

    var platformQuery by remember(subcategory) { mutableStateOf("") }
    var platformScope by remember(subcategory) { mutableStateOf<PlatformScopeFilter>(PlatformScopeFilter.Populated) }
    var logFilter by remember(subcategory) { mutableStateOf<LogCategory?>(null) }
    var expandedLogId by remember(subcategory) { mutableStateOf<String?>(null) }
    var appQuery by remember(subcategory) { mutableStateOf("") }
    var appScope by remember(subcategory) { mutableStateOf(InstalledAppScopeFilter.ALL) }

    val timeFormatter = remember {
        DateTimeFormatter.ofPattern("MM-dd HH:mm:ss").withZone(ZoneId.systemDefault())
    }

    val entries: List<LazyDetailEntry> = when (subcategory) {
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
                            description = "Press A to open keyboard and filter systems by name or ES-DE folder.",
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
                        title = "Console Filter Scope",
                        value = platformScope.label,
                        subtitle = "Left/Right or L1/R1 switches Populated vs All 85 Consoles or Categories",
                        meta = FocusedSettingsItemMeta(
                            key = "plat_folder_scope",
                            title = "Console Filter Scope",
                            description = "Defaults to Populated Consoles so systems you own stay right at the top.",
                            currentValue = platformScope.label,
                            kind = SettingsControlKind.STEPPER,
                            confirmLabel = "Next Scope"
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
                            text = if (platformScope == PlatformScopeFilter.Populated && platformQuery.isBlank()) {
                                "No populated consoles indexed yet. Step Console Filter Scope to All 85 Consoles or scan ROMs first."
                            } else {
                                "No consoles matching the current filter."
                            }
                        )
                    )
                } else {
                    filteredPlatforms.forEach { pwc ->
                        val p = pwc.platform
                        val hasCustom = p.customFolderPath != null || p.customTreeUri != null
                        val subText = p.customFolderPath ?: p.customTreeUri
                            ?: "ES-DE: ${p.primaryEsdeFolder()} • Aliases: ${p.folderNamesCsv}"
                        add(
                            LazyDetailEntry.Action(
                                id = "plat_folder_${p.id}",
                                title = "${p.displayName} (${pwc.gameCount})",
                                subtitle = subText,
                                valueBadge = if (hasCustom) "Custom" else "ES-DE Default",
                                iconKind = "folder",
                                badgeText = "${glyphs.confirm} Folder",
                                meta = FocusedSettingsItemMeta(
                                    key = "plat_folder_${p.id}",
                                    title = p.displayName,
                                    description = subText,
                                    currentValue = if (hasCustom) "Custom Override" else p.primaryEsdeFolder(),
                                    kind = SettingsControlKind.ACTION,
                                    confirmLabel = "Pick Folder"
                                ),
                                onActivate = { actions.onPickPlatformFolder(p.id) }
                            )
                        )
                    }
                }
            }
        }

        SettingsSubcategory.PLATFORM_EMULATORS -> {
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
                    pwc.platform.shortName.contains(q, ignoreCase = true) ||
                    pwc.platform.id.contains(q, ignoreCase = true)
                matchesScope && matchesSearch
            }
            buildList {
                add(
                    LazyDetailEntry.Search(
                        id = "plat_emu_search",
                        fieldId = "settings_plat_emu_search",
                        query = platformQuery,
                        placeholder = "Filter consoles (${filteredPlatforms.size})...",
                        onQueryChange = { platformQuery = it },
                        meta = FocusedSettingsItemMeta(
                            key = "plat_emu_search",
                            title = "Filter Consoles",
                            description = "Press A to open keyboard and search systems.",
                            currentValue = platformQuery.ifBlank { "All" },
                            kind = SettingsControlKind.TEXT_FIELD,
                            confirmLabel = "Keyboard",
                            fieldId = "settings_plat_emu_search"
                        ),
                        onActivate = { actions.onBeginTextEdit("settings_plat_emu_search") }
                    )
                )
                add(
                    LazyDetailEntry.Stepper(
                        id = "plat_emu_scope",
                        title = "Console Filter Scope",
                        value = platformScope.label,
                        subtitle = "Left/Right or L1/R1 cycles Populated vs All 85 Consoles or Categories",
                        meta = FocusedSettingsItemMeta(
                            key = "plat_emu_scope",
                            title = "Console Filter Scope",
                            description = "Defaults to Populated Consoles so systems you own appear first.",
                            currentValue = platformScope.label,
                            kind = SettingsControlKind.STEPPER,
                            confirmLabel = "Next Scope"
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
                            id = "plat_emu_empty",
                            text = if (platformScope == PlatformScopeFilter.Populated && platformQuery.isBlank()) {
                                "No populated consoles indexed yet. Step Console Filter Scope to All 85 Consoles."
                            } else {
                                "No consoles matching the current filter."
                            }
                        )
                    )
                } else {
                    filteredPlatforms.forEach { pwc ->
                        val p = pwc.platform
                        val compatible = EmulatorCatalog.profilesForPlatform(p.id, uiState.customEmulators)
                        val optionIds: List<String?> = listOf(null) + compatible.map { it.id }
                        val currentProfile = compatible.firstOrNull { it.id == p.defaultEmulatorId }
                        val installed = currentProfile?.allCandidatePackages()?.any { it in uiState.installedPackages } == true
                        val valueLabel = when {
                            currentProfile == null -> "Auto (Installed First)"
                            installed -> "${currentProfile.name} ✓"
                            else -> currentProfile.name
                        }
                        val subtitleText = buildString {
                            append("${pwc.gameCount} ${if (pwc.gameCount == 1) "game" else "games"}")
                            append(" • ${compatible.size} profiles")
                            if (currentProfile != null && !installed) append(" • Not installed")
                        }
                        add(
                            LazyDetailEntry.Stepper(
                                id = "plat_emu_${p.id}",
                                title = "${p.displayName} (${p.shortName})",
                                value = valueLabel,
                                subtitle = subtitleText,
                                secondaryBadge = if (p.defaultEmulatorId != null) "${glyphs.favorite} Auto" else null,
                                meta = FocusedSettingsItemMeta(
                                    key = "plat_emu_${p.id}",
                                    title = "${p.displayName} Default Emulator",
                                    description = "Left / Right cycles through ${compatible.size} compatible profiles (✓ = installed). Press ${glyphs.favorite} to reset to Auto.",
                                    currentValue = valueLabel,
                                    kind = SettingsControlKind.STEPPER,
                                    confirmLabel = "Next Emulator",
                                    secondaryLabel = if (p.defaultEmulatorId != null) "Auto Default" else null
                                ),
                                onStep = { delta ->
                                    val curIdx = optionIds.indexOf(p.defaultEmulatorId).let { if (it >= 0) it else 0 }
                                    val nextId = optionIds[(curIdx + delta).mod(optionIds.size)]
                                    actions.onSetPlatformDefaultEmulator(p.id, nextId)
                                },
                                onSecondary = if (p.defaultEmulatorId != null) {
                                    { actions.onSetPlatformDefaultEmulator(p.id, null) }
                                } else null
                            )
                        )
                    }
                }
            }
        }

        SettingsSubcategory.DIAGNOSTICS_LOGS -> {
            val cats: List<LogCategory?> = listOf(null) + LogCategory.entries
            val filteredLogs = if (logFilter == null) {
                uiState.diagnosticLogs
            } else {
                uiState.diagnosticLogs.filter { it.category == logFilter }
            }.take(60)
            buildList {
                add(
                    LazyDetailEntry.Action(
                        id = "diag_export",
                        title = "Export Log (.txt)",
                        subtitle = "${uiState.diagnosticLogs.size} / 250 local entries (secrets redacted)",
                        iconKind = "export",
                        badgeText = "${glyphs.confirm} Export",
                        meta = FocusedSettingsItemMeta(
                            key = "diag_export",
                            title = "Export Diagnostic Log (.txt)",
                            description = "Saves a secret-redacted diagnostic report via Android SAF.",
                            currentValue = "${uiState.diagnosticLogs.size} events",
                            kind = SettingsControlKind.ACTION,
                            confirmLabel = "Export"
                        ),
                        onActivate = actions.onExportDiagnosticsLog
                    )
                )
                add(
                    LazyDetailEntry.Action(
                        id = "diag_clear",
                        title = "Clear Diagnostic Log",
                        subtitle = "Removes all recorded local diagnostic events",
                        enabled = uiState.diagnosticLogs.isNotEmpty(),
                        isDestructive = true,
                        iconKind = "delete",
                        badgeText = "${glyphs.confirm} Clear",
                        meta = FocusedSettingsItemMeta(
                            key = "diag_clear",
                            title = "Clear Diagnostic Log",
                            description = "Wipes stored local crash, launch, and sync log entries.",
                            currentValue = "${uiState.diagnosticLogs.size} events",
                            kind = SettingsControlKind.ACTION,
                            confirmLabel = "Clear"
                        ),
                        onActivate = actions.onClearDiagnosticLogs
                    )
                )
                add(
                    LazyDetailEntry.Stepper(
                        id = "diag_filter_stepper",
                        title = "Filter by Subsystem",
                        value = logFilter?.displayName ?: "All (${uiState.diagnosticLogs.size})",
                        subtitle = "Left/Right or L1/R1 switches Crash, Launch, Scanner, RomM, RA, Downloads...",
                        meta = FocusedSettingsItemMeta(
                            key = "diag_filter_stepper",
                            title = "Filter Diagnostics",
                            description = "Cycles between All Events and specific subsystems.",
                            currentValue = logFilter?.displayName ?: "All Events",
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
                    add(LazyDetailEntry.Info("diag_empty", "No diagnostic events recorded for this filter yet."))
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
                                isDestructive = entry.level == com.infinityfe.app.diagnostics.LogLevel.ERROR,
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
                            description = "Opens the folder creator to set a folder name and OLED accent color.",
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
                                            "delete" -> actions.onDeleteAppFolder(f.id)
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
                                    description = "${glyphs.confirm}: Pick Apps • ${glyphs.favorite}: Rename/Color • ${glyphs.details}: Manage / Delete",
                                    currentValue = "${folderInfo.visibleAppCount} apps",
                                    kind = SettingsControlKind.ACTION,
                                    confirmLabel = "Pick Apps",
                                    secondaryLabel = "Rename",
                                    optionsLabel = "Delete / Edit"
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
                            description = "Press A to open keyboard and filter installed Android packages.",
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
                        title = "Rescan Installed Apps",
                        subtitle = "${uiState.androidApps.size} launcher packages detected",
                        iconKind = "refresh",
                        badgeText = "${glyphs.confirm} Scan",
                        meta = FocusedSettingsItemMeta(
                            key = "android_refresh_apps",
                            title = "Rescan Installed Apps",
                            description = "Refreshes Android launcher package list.",
                            currentValue = "${uiState.androidApps.size} apps",
                            kind = SettingsControlKind.ACTION,
                            confirmLabel = "Scan"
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

    val focusableEntries = remember(entries) {
        entries.filter { it !is LazyDetailEntry.Header && it !is LazyDetailEntry.Info }
    }
    val focusedEntry = focusableEntries.getOrNull(coord.focusedSettingsItemIndex.coerceIn(0, (focusableEntries.size - 1).coerceAtLeast(0)))

    LaunchedEffect(subcategory, focusableEntries.size) {
        actions.onSetSettingsDetailItemCount(focusableEntries.size)
    }

    val currentLazyMeta = if (coord.settingsDetailFocused && !modalOverlayActive) {
        focusedEntry?.meta
    } else {
        null
    }
    LaunchedEffect(coord.settingsDetailFocused, coord.focusedSettingsItemIndex, currentLazyMeta, modalOverlayActive) {
        actions.onUpdateFocusedSettingsMeta(currentLazyMeta)
    }

    LaunchedEffect(coord.settingsDetailFocused, focusedEntry?.id, entries.size) {
        if (coord.settingsDetailFocused && focusedEntry != null) {
            val lazyIdx = entries.indexOfFirst { it.id == focusedEntry.id }
            if (lazyIdx >= 0) {
                lazyListState.animateScrollToItem(lazyIdx)
            }
        }
    }

    var handledActivateNonce by remember { mutableIntStateOf(coord.settingsActivateNonce) }
    LaunchedEffect(coord.settingsActivateNonce) {
        if (coord.settingsActivateNonce > handledActivateNonce) {
            handledActivateNonce = coord.settingsActivateNonce
            if (!modalOverlayActive) focusedEntry?.onActivate?.invoke()
        }
    }

    var handledStepNonce by remember { mutableIntStateOf(coord.settingsStepNonce) }
    LaunchedEffect(coord.settingsStepNonce) {
        if (coord.settingsStepNonce > handledStepNonce) {
            handledStepNonce = coord.settingsStepNonce
            if (!modalOverlayActive) focusedEntry?.onStep?.invoke(coord.settingsStepDelta)
        }
    }

    var handledSecondaryNonce by remember { mutableIntStateOf(coord.settingsSecondaryNonce) }
    LaunchedEffect(coord.settingsSecondaryNonce) {
        if (coord.settingsSecondaryNonce > handledSecondaryNonce) {
            handledSecondaryNonce = coord.settingsSecondaryNonce
            if (!modalOverlayActive) focusedEntry?.onSecondary?.invoke()
        }
    }

    var handledOptionsNonce by remember { mutableIntStateOf(coord.settingsOptionsNonce) }
    LaunchedEffect(coord.settingsOptionsNonce) {
        if (coord.settingsOptionsNonce > handledOptionsNonce) {
            handledOptionsNonce = coord.settingsOptionsNonce
            if (!modalOverlayActive) focusedEntry?.onOptions?.invoke()
        }
    }

    var handledJumpNonce by remember { mutableIntStateOf(coord.settingsJumpNonce) }
    LaunchedEffect(coord.settingsJumpNonce) {
        if (coord.settingsJumpNonce > handledJumpNonce) {
            handledJumpNonce = coord.settingsJumpNonce
            if (!modalOverlayActive) {
                val delta = coord.settingsJumpDelta
                when (subcategory) {
                    SettingsSubcategory.PLATFORM_FOLDERS,
                    SettingsSubcategory.PLATFORM_EMULATORS -> {
                        val scopes = PlatformScopeFilter.ordered
                        val idx = scopes.indexOf(platformScope).coerceAtLeast(0)
                        platformScope = scopes[(idx + delta).mod(scopes.size)]
                    }
                    SettingsSubcategory.DIAGNOSTICS_LOGS -> {
                        val cats: List<LogCategory?> = listOf(null) + LogCategory.entries
                        val idx = cats.indexOf(logFilter).let { if (it >= 0) it else 0 }
                        logFilter = cats[(idx + delta).mod(cats.size)]
                    }
                    SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS -> {
                        val appScopes = InstalledAppScopeFilter.entries
                        val idx = appScopes.indexOf(appScope).coerceAtLeast(0)
                        appScope = appScopes[(idx + delta).mod(appScopes.size)]
                    }
                    else -> Unit
                }
            }
        }
    }

    LazyColumn(
        state = lazyListState,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxSize()
            .background(InfinityColors.OledBlack)
            .focusProperties { canFocus = false }
    ) {
        itemsIndexed(entries, key = { _, e -> e.id }) { _, entry ->
            val isFocused = isControllerMode && coord.settingsDetailFocused && focusedEntry?.id == entry.id
            when (entry) {
                is LazyDetailEntry.Header -> {
                    ConsoleSettingsSectionHeader(title = entry.title, subtitle = entry.subtitle)
                }
                is LazyDetailEntry.Info -> {
                    Text(
                        text = entry.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = entry.color,
                        modifier = Modifier.padding(vertical = 6.dp)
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
                        modifier = Modifier.fillMaxWidth()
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
                        }
                    )
                }
                is LazyDetailEntry.Action -> {
                    val iconVec = when (entry.iconKind) {
                        "add" -> Icons.Rounded.Add
                        "folder", "folder_color" -> Icons.Rounded.FolderSpecial
                        "refresh" -> Icons.Rounded.Refresh
                        "export" -> Icons.Rounded.Description
                        "delete" -> Icons.Rounded.Delete
                        "info" -> Icons.Rounded.Info
                        "game" -> Icons.Rounded.SportsEsports
                        "app" -> Icons.Rounded.Apps
                        else -> null
                    }
                    val rowModifier = if (entry.id == "android_create_folder") {
                        Modifier.testTag("create_custom_folder_button")
                    } else {
                        Modifier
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
                        actionBadgeLabel = entry.badgeText,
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
    }
}

@Composable
private fun FolderEditorDialog(
    title: String,
    initialName: String,
    initialAccentHex: String,
    isControllerMode: Boolean,
    buttonGlyphStyle: ButtonGlyphStyle,
    activeTextEditId: String?,
    modalActionNonce: Int,
    modalLastAction: ModalGamepadCommand?,
    onSetActiveOverlayModal: (String?) -> Unit,
    onBeginTextEdit: (String) -> Unit,
    onEndTextEdit: (String?) -> Unit,
    onTouchInput: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (name: String, accentHex: String) -> Unit
) {
    val accent = LocalAccentColor.current
    val glyphs = buttonGlyphsFor(buttonGlyphStyle)
    val palette = listOf(
        "#38BDF8" to "Cyan Glow",
        "#6366F1" to "Indigo",
        "#EC4899" to "Rose",
        "#22C55E" to "Emerald",
        "#F59E0B" to "Amber",
        "#EF4444" to "Crimson"
    )
    var name by remember { mutableStateOf(initialName) }
    var selectedHex by remember { mutableStateOf(initialAccentHex) }
    var focusIndex by remember { mutableIntStateOf(0) }

    DisposableEffect(Unit) {
        onSetActiveOverlayModal("folder_editor")
        onDispose { onSetActiveOverlayModal(null) }
    }

    var handledNonce by remember { mutableIntStateOf(modalActionNonce) }
    LaunchedEffect(modalActionNonce) {
        if (modalActionNonce > handledNonce) {
            handledNonce = modalActionNonce
            val curPaletteIdx = palette.indexOfFirst { it.first.equals(selectedHex, ignoreCase = true) }.let { if (it >= 0) it else 0 }
            when (modalLastAction) {
                ModalGamepadCommand.UP -> focusIndex = (focusIndex - 1).coerceAtLeast(0)
                ModalGamepadCommand.DOWN -> focusIndex = (focusIndex + 1).coerceAtMost(3)
                ModalGamepadCommand.LEFT -> if (focusIndex == 1) {
                    selectedHex = palette[(curPaletteIdx - 1).mod(palette.size)].first
                }
                ModalGamepadCommand.RIGHT -> if (focusIndex == 1) {
                    selectedHex = palette[(curPaletteIdx + 1).mod(palette.size)].first
                }
                ModalGamepadCommand.CONFIRM -> when (focusIndex) {
                    0 -> onBeginTextEdit("folder_editor_name")
                    1 -> selectedHex = palette[(curPaletteIdx + 1).mod(palette.size)].first
                    2 -> if (name.isNotBlank()) onSave(name.trim(), selectedHex)
                    else -> onDismiss()
                }
                ModalGamepadCommand.BACK -> onDismiss()
                else -> Unit
            }
        }
    }

    val currentColorTuple = palette.firstOrNull { it.first.equals(selectedHex, ignoreCase = true) } ?: palette.first()

    ConsoleModalBackdrop(
        onDismiss = onDismiss,
        onTouchInput = onTouchInput,
        maxWidthDp = 480,
        maxHeightFraction = 0.78f
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary,
                    modifier = Modifier.semantics { heading() }
                )
                if (!isControllerMode) {
                    IconButton(
                        onClick = {
                            onTouchInput()
                            onDismiss()
                        },
                        modifier = Modifier.size(30.dp).focusProperties { canFocus = false }
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = InfinityColors.TextSecondary)
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ControllerTextFieldRow(
                    fieldId = "folder_editor_name",
                    label = "Folder Name",
                    value = name,
                    onValueChange = { name = it },
                    activeTextEditId = activeTextEditId,
                    onBeginEdit = onBeginTextEdit,
                    onEndEdit = onEndTextEdit,
                    isFocused = isControllerMode && focusIndex == 0,
                    buttonGlyphStyle = buttonGlyphStyle,
                    placeholder = "e.g. Media & Streaming",
                    onTouchInput = onTouchInput
                )

                ConsoleStepperRow(
                    title = "Accent Color",
                    currentValue = currentColorTuple.second,
                    subtitle = currentColorTuple.first,
                    swatchColor = DynamicPaletteExtractor.parseColorSafe(currentColorTuple.first, accent),
                    isFocused = isControllerMode && focusIndex == 1,
                    onStep = { delta ->
                        onTouchInput()
                        val idx = palette.indexOfFirst { it.first.equals(selectedHex, ignoreCase = true) }.let { if (it >= 0) it else 0 }
                        selectedHex = palette[(idx + delta).mod(palette.size)].first
                    }
                )

                ConsoleActionRow(
                    title = "Save Folder",
                    icon = Icons.Rounded.Save,
                    isFocused = isControllerMode && focusIndex == 2,
                    enabled = name.isNotBlank(),
                    actionBadgeLabel = "${glyphs.confirm} Save",
                    onClick = {
                        onTouchInput()
                        onSave(name.trim(), selectedHex)
                    }
                )

                ConsoleActionRow(
                    title = "Cancel",
                    icon = Icons.Rounded.Close,
                    isFocused = isControllerMode && focusIndex == 3,
                    actionBadgeLabel = "${glyphs.confirm} Close",
                    onClick = {
                        onTouchInput()
                        onDismiss()
                    }
                )
            }

            if (isControllerMode) {
                ButtonPromptBar(
                    prompts = listOf(
                        ButtonPrompt(
                            glyphs.confirm,
                            when (focusIndex) {
                                0 -> "Open Keyboard"
                                1 -> "Next Color"
                                2 -> "Save"
                                else -> "Cancel"
                            },
                            highlighted = true
                        ),
                        ButtonPrompt("D-Pad", "Navigate"),
                        ButtonPrompt(glyphs.back, if (activeTextEditId != null) "Close Keyboard" else "Dismiss")
                    )
                )
            }
        }
    }
}

@Composable
private fun FolderAppPickerDialog(
    folderInfo: AppFolderInfo,
    allApps: List<AndroidAppInfo>,
    isControllerMode: Boolean,
    buttonGlyphStyle: ButtonGlyphStyle,
    activeTextEditId: String?,
    modalActionNonce: Int,
    modalLastAction: ModalGamepadCommand?,
    onSetActiveOverlayModal: (String?) -> Unit,
    onBeginTextEdit: (String) -> Unit,
    onEndTextEdit: (String?) -> Unit,
    onTouchInput: () -> Unit,
    onToggleApp: (packageName: String, member: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalAccentColor.current
    val glyphs = buttonGlyphsFor(buttonGlyphStyle)
    var query by remember { mutableStateOf("") }
    val filtered = remember(allApps, query) {
        val q = query.trim()
        allApps.filter { app ->
            q.isEmpty() ||
                app.label.contains(q, ignoreCase = true) ||
                app.packageName.contains(q, ignoreCase = true)
        }
    }
    var focusIndex by remember { mutableIntStateOf(0) }
    val totalCount = 2 + filtered.size
    focusIndex = focusIndex.coerceIn(0, (totalCount - 1).coerceAtLeast(0))
    val listState = rememberLazyListState()

    DisposableEffect(Unit) {
        onSetActiveOverlayModal("folder_app_picker")
        onDispose { onSetActiveOverlayModal(null) }
    }

    LaunchedEffect(focusIndex, isControllerMode) {
        if (isControllerMode && focusIndex >= 2) {
            listState.animateScrollToItem(focusIndex - 2)
        }
    }

    var handledNonce by remember { mutableIntStateOf(modalActionNonce) }
    LaunchedEffect(modalActionNonce) {
        if (modalActionNonce > handledNonce) {
            handledNonce = modalActionNonce
            when (modalLastAction) {
                ModalGamepadCommand.UP -> focusIndex = (focusIndex - 1).coerceAtLeast(0)
                ModalGamepadCommand.DOWN -> focusIndex = (focusIndex + 1).coerceAtMost((totalCount - 1).coerceAtLeast(0))
                ModalGamepadCommand.CONFIRM -> when (focusIndex) {
                    0 -> onBeginTextEdit("folder_picker_search")
                    1 -> onDismiss()
                    else -> {
                        val app = filtered.getOrNull(focusIndex - 2)
                        if (app != null) {
                            val isMember = folderInfo.entity.id in app.folderIds
                            onToggleApp(app.packageName, !isMember)
                        }
                    }
                }
                ModalGamepadCommand.BACK -> onDismiss()
                else -> Unit
            }
        }
    }

    ConsoleModalBackdrop(
        onDismiss = onDismiss,
        onTouchInput = onTouchInput,
        maxWidthDp = 560,
        maxHeightFraction = 0.90f
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Apps in ${folderInfo.entity.name}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary,
                    modifier = Modifier.semantics { heading() }
                )
                if (!isControllerMode) {
                    IconButton(
                        onClick = {
                            onTouchInput()
                            onDismiss()
                        },
                        modifier = Modifier.size(30.dp).focusProperties { canFocus = false }
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Done", tint = InfinityColors.TextSecondary)
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ControllerSearchBar(
                    fieldId = "folder_picker_search",
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "Search installed apps...",
                    activeTextEditId = activeTextEditId,
                    onBeginEdit = onBeginTextEdit,
                    onEndEdit = onEndTextEdit,
                    isFocused = isControllerMode && focusIndex == 0,
                    buttonGlyphStyle = buttonGlyphStyle,
                    onTouchInput = onTouchInput,
                    modifier = Modifier.fillMaxWidth()
                )

                ConsoleActionRow(
                    title = "Done",
                    subtitle = "${folderInfo.visibleAppCount} apps currently in ${folderInfo.entity.name}",
                    icon = Icons.Rounded.CheckCircle,
                    isFocused = isControllerMode && focusIndex == 1,
                    actionBadgeLabel = "${glyphs.confirm} Done",
                    onClick = {
                        onTouchInput()
                        onDismiss()
                    }
                )

                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    itemsIndexed(filtered, key = { _, app -> app.packageName }) { idx, app ->
                        val isMember = folderInfo.entity.id in app.folderIds
                        val isFocused = isControllerMode && focusIndex == (2 + idx)
                        val shape = RoundedCornerShape(10.dp)
                        Surface(
                            shape = shape,
                            color = if (isFocused) accent.copy(alpha = 0.22f) else InfinityColors.SurfaceElevated,
                            border = BorderStroke(if (isFocused) 2.dp else 1.dp, if (isFocused) accent else InfinityColors.BorderSubtle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .focusProperties { canFocus = false }
                                .clickable {
                                    onTouchInput()
                                    onToggleApp(app.packageName, !isMember)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Checkbox(
                                    checked = isMember,
                                    onCheckedChange = { checked ->
                                        onTouchInput()
                                        onToggleApp(app.packageName, checked)
                                    },
                                    modifier = Modifier.focusProperties { canFocus = false }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium,
                                        color = InfinityColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = app.packageName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InfinityColors.TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isFocused) {
                                    ConsoleActionBadge(
                                        text = "${glyphs.confirm} ${if (isMember) "Remove" else "Add"}",
                                        accent = accent,
                                        solid = true
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (isControllerMode) {
                ButtonPromptBar(
                    prompts = listOf(
                        ButtonPrompt(
                            glyphs.confirm,
                            when (focusIndex) {
                                0 -> "Open Search"
                                1 -> "Done"
                                else -> "Toggle App"
                            },
                            highlighted = true
                        ),
                        ButtonPrompt("D-Pad", "Navigate"),
                        ButtonPrompt(glyphs.back, if (activeTextEditId != null) "Close Keyboard" else "Done")
                    )
                )
            }
        }
    }
}
