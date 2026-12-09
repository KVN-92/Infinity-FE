package com.infinityfe.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.db.PlatformWithCount
import com.infinityfe.app.data.prefs.BOTTOM_DOCK_SLOT_COUNT
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.prefs.RommAuthMode
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.diagnostics.LogCategory
import com.infinityfe.app.diagnostics.LogLevel
import com.infinityfe.app.display.ConsoleCategory
import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.ModalGamepadCommand
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.display.classifyThorDisplay
import com.infinityfe.app.emulator.DetectionSource
import com.infinityfe.app.emulator.buildGroupedEmulatorOptions
import com.infinityfe.app.emulator.formatReadableStoragePath
import com.infinityfe.app.ui.components.AnimatedNeonToggle
import com.infinityfe.app.ui.components.ButtonPrompt
import com.infinityfe.app.ui.components.ButtonPromptBar
import com.infinityfe.app.ui.components.ConsoleActionBadge
import com.infinityfe.app.ui.components.ConsoleActionRow
import com.infinityfe.app.ui.components.ConsoleFocusRowShell
import com.infinityfe.app.ui.components.ConsoleModalBackdrop
import com.infinityfe.app.ui.components.ConsoleOptionItem
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.ConsoleScrollIndicatorsBox
import com.infinityfe.app.ui.components.ConsoleSettingsSectionHeader
import com.infinityfe.app.ui.components.ConsoleStepperRow
import com.infinityfe.app.ui.components.ConsoleToggleRow
import com.infinityfe.app.ui.components.ControllerSearchBar
import com.infinityfe.app.ui.components.ControllerTextFieldRow
import com.infinityfe.app.ui.components.highContrastOnAccent
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.theme.neonAmbientBackdrop
import com.infinityfe.app.ui.theme.smartCenterScrollToItem
import com.infinityfe.app.ui.viewmodel.AppFolderInfo
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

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
internal fun SettingsStandardDetailSubcategory(
    subcategory: SettingsSubcategory,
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
    val registry = remember(subcategory) { SettingsDetailFocusRegistry() }
    val focusScope = remember(
        registry,
        isControllerMode,
        coord.settingsDetailFocused,
        coord.focusedSettingsItemIndex,
        isActivePane,
        modalOverlayActive
    ) {
        DetailFocusScope(
            registry = registry,
            isControllerMode = isControllerMode,
            settingsDetailFocused = isActivePane && coord.settingsDetailFocused && !modalOverlayActive,
            focusedItemIndex = coord.focusedSettingsItemIndex
        )
    }
    val detailScrollState = rememberScrollState()
    LaunchedEffect(subcategory) {
        detailScrollState.scrollTo(0)
    }

    ConsoleScrollIndicatorsBox(
        scrollState = detailScrollState,
        modifier = modifier
            .fillMaxSize()
            .neonAmbientBackdrop(accent)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(detailScrollState)
                .padding(
                    horizontal = UiTokens.SettingsListHorizontalPadding,
                    vertical = UiTokens.SettingsListVerticalPadding
                ),
            verticalArrangement = Arrangement.spacedBy(UiTokens.SettingsItemSpacing)
        ) {
        when (subcategory) {
            SettingsSubcategory.SECONDARY_BOTTOM_DOCK -> {
                val slotCount = uiState.settings.bottomDockSlotCount.coerceIn(
                    UiTokens.MIN_DOCK_SLOTS,
                    UiTokens.MAX_DOCK_SLOTS
                )
                val autoHide = uiState.settings.autoHideBottomDock
                ConsoleSettingsSectionHeader(
                    title = "Secondary Bottom Deck ($slotCount Shortcuts)",
                    subtitle = "Configure auto-hide, ${UiTokens.MIN_DOCK_SLOTS}–${UiTokens.MAX_DOCK_SLOTS} dock slots, and tap a slot to open the Top-screen app picker"
                )

                val fAutoHide = focusScope.item(
                    "dock_auto_hide", 5,
                    meta = FocusedSettingsItemMeta(
                        key = "dock_auto_hide",
                        title = "Auto-Hide Dock",
                        description = "Automatically hides the bottom shortcut dock after brief inactivity; swipe up or tap the bottom pill to reveal.",
                        currentValue = if (autoHide) "Enabled" else "Always Visible",
                        kind = SettingsControlKind.TOGGLE,
                        confirmLabel = "Toggle"
                    ),
                    onStep = { _ -> actions.onSetAutoHideBottomDock(!autoHide) }
                ) { actions.onSetAutoHideBottomDock(!autoHide) }
                ConsoleToggleRow(
                    title = "Auto-Hide Dock",
                    subtitle = "Fades out the bottom dock when idle; tap or swipe up the edge pill to reveal",
                    checked = autoHide,
                    onCheckedChange = { enabled ->
                        actions.onTouchInput()
                        actions.onSetAutoHideBottomDock(enabled)
                    },
                    isFocused = fAutoHide,
                    confirmGlyph = glyphs.confirm,
                    modifier = Modifier.testTag("settings_dock_auto_hide_toggle")
                )

                val fSlotCount = focusScope.item(
                    "dock_slot_count", 7,
                    meta = FocusedSettingsItemMeta(
                        key = "dock_slot_count",
                        title = "Dock Slot Count",
                        description = "Choose between ${UiTokens.MIN_DOCK_SLOTS} and ${UiTokens.MAX_DOCK_SLOTS} customizable app shortcut slots (default ${UiTokens.DEFAULT_DOCK_SLOTS}).",
                        currentValue = "$slotCount slots",
                        kind = SettingsControlKind.STEPPER,
                        confirmLabel = "+1 Slot"
                    ),
                    onStep = { delta ->
                        val next = (slotCount + delta).coerceIn(
                            UiTokens.MIN_DOCK_SLOTS,
                            UiTokens.MAX_DOCK_SLOTS
                        )
                        actions.onSetBottomDockSlotCount(next)
                    }
                ) {
                    val next = if (slotCount >= UiTokens.MAX_DOCK_SLOTS) {
                        UiTokens.MIN_DOCK_SLOTS
                    } else {
                        slotCount + 1
                    }
                    actions.onSetBottomDockSlotCount(next)
                }
                ConsoleStepperRow(
                    title = "Dock Slot Count",
                    currentValue = "$slotCount slots",
                    subtitle = "Active circular shortcut slots shown beside Apps (${UiTokens.MIN_DOCK_SLOTS}–${UiTokens.MAX_DOCK_SLOTS}, default ${UiTokens.DEFAULT_DOCK_SLOTS})",
                    isFocused = fSlotCount,
                    onStep = { delta ->
                        actions.onTouchInput()
                        val next = (slotCount + delta).coerceIn(
                            UiTokens.MIN_DOCK_SLOTS,
                            UiTokens.MAX_DOCK_SLOTS
                        )
                        actions.onSetBottomDockSlotCount(next)
                    },
                    modifier = Modifier.testTag("settings_dock_slot_count_stepper")
                )

                val appsByPkg = remember(uiState.androidApps) {
                    uiState.androidApps.associateBy { it.packageName }
                }
                val dockSlots = uiState.settings.bottomDockPackages.take(slotCount)
                for (slot in 0 until slotCount) {
                    val pkg = dockSlots.getOrNull(slot).orEmpty()
                    val assignedApp = pkg.takeIf { it.isNotBlank() }?.let { appsByPkg[it] }
                    val appLabel = assignedApp?.label ?: pkg.ifBlank { "Empty" }
                    val fSlot = focusScope.item(
                        "dock_slot_$slot", 10 + slot * 5,
                        meta = FocusedSettingsItemMeta(
                            key = "dock_slot_$slot",
                            title = "Bottom Dock Slot ${slot + 1}",
                            description = "Press ${glyphs.confirm} to open the Top-screen App Picker and pin an app to Slot ${slot + 1}.",
                            currentValue = appLabel,
                            kind = SettingsControlKind.ACTION,
                            confirmLabel = if (pkg.isNotBlank()) "Change App" else "Pin App",
                            secondaryLabel = if (pkg.isNotBlank()) "Clear Slot" else null
                        ),
                        onSecondary = if (pkg.isNotBlank()) { -> actions.onClearBottomDockSlot(slot) } else null
                    ) { actions.onOpenDockSlotPicker(slot) }

                    ConsoleActionRow(
                        title = "Slot ${slot + 1}: $appLabel",
                        subtitle = pkg.ifBlank { "No shortcut assigned • Opens picker on Top screen" },
                        valueBadge = if (pkg.isNotBlank()) "Pinned" else "Empty",
                        icon = Icons.Rounded.Apps,
                        isFocused = fSlot,
                        actionBadgeLabel = "${glyphs.confirm} ${if (pkg.isNotBlank()) "Change" else "Pin"}",
                        secondaryBadgeLabel = if (pkg.isNotBlank()) "${glyphs.favorite} Clear" else null,
                        onClick = {
                            actions.onTouchInput()
                            actions.onOpenDockSlotPicker(slot)
                        },
                        modifier = Modifier.testTag("settings_dock_slot_$slot")
                    )
                }

                if (dockSlots.any { it.isNotBlank() }) {
                    val fClearAll = focusScope.item(
                        "dock_clear_all", 100,
                        meta = FocusedSettingsItemMeta(
                            key = "dock_clear_all",
                            title = "Clear All Dock Shortcuts",
                            description = "Empties every customizable shortcut slot on the Secondary Bottom Deck.",
                            currentValue = "${dockSlots.count { it.isNotBlank() }} pinned",
                            kind = SettingsControlKind.ACTION,
                            confirmLabel = "Clear All"
                        )
                    ) { actions.onClearAllBottomDockSlots() }
                    ConsoleActionRow(
                        title = "Clear All Dock Shortcuts",
                        subtitle = "Remove every pinned shortcut from the bottom deck",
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
                            text = "Viewport: ${metrics.widthDp}×${metrics.heightDp} dp • ${metrics.screenClass.label}" +
                                if (uiState.isVerticalTestActive) " • Portrait Dual Test" else "",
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

            SettingsSubcategory.ROMM_ACCOUNT -> {
                var serverUrl by remember(uiState.settings.rommServerUrl) {
                    mutableStateOf(uiState.settings.rommServerUrl)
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
                        currentValue = serverUrl.ifBlank { "Not set" },
                        kind = SettingsControlKind.TEXT_FIELD,
                        confirmLabel = "Keyboard",
                        hint = "Example: ${UiTokens.RommUrlPlaceholder} (bare IP/host:port allowed) or https://romm.domain.com",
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
                    placeholder = UiTokens.RommUrlPlaceholder,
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
                        description = if (serverUrl.isNotBlank()) {
                            "Authenticates against $serverUrl and refreshes your remote platforms."
                        } else {
                            "Enter your RomM server URL (${UiTokens.RommUrlPlaceholder}) to connect."
                        },
                        currentValue = serverUrl.ifBlank { "Not set" },
                        kind = SettingsControlKind.ACTION,
                        confirmLabel = if (romm.isConnected) "Reconnect" else "Connect"
                    )
                ) { actions.onConnectRomm(serverUrl, authMode, username, password, token) }
                ConsoleActionRow(
                    title = if (romm.isConnected) "Reconnect RomM Server" else "Connect to RomM Server",
                    subtitle = serverUrl.ifBlank { "Enter your RomM server URL above" },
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
                    title = "Online Scraper API Credentials",
                    subtitle = "Libretro Thumbnails works zero-config. Optional keys unlock SteamGridDB & ScreenScraper."
                )

                val fSgdb = focusScope.item(
                    "scraper_sgdb_field", 10,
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
                    "scraper_ss_user_field", 20,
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
                    "scraper_ss_pass_field", 30,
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
                    "scraper_save_creds", 40,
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
            }

            else -> Unit
        }
        Spacer(Modifier.height(10.dp))
        }
    }

    BindSettingsFocusEffects(
        paneKey = subcategory,
        registry = registry,
        uiState = uiState,
        actions = actions,
        isActivePane = isActivePane,
        modalOverlayActive = modalOverlayActive
    )
}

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
    modifier: Modifier = Modifier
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
                                description = "Press ${glyphs.confirm} to filter systems by name or ES-DE folder.",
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
                            subtitle = "Left/Right or L1/R1 switches Populated, Categories, or All 85 Consoles",
                            meta = FocusedSettingsItemMeta(
                                key = "plat_folder_scope",
                                title = "Console Filter Scope",
                                description = "Switch between Populated consoles, hardware categories, or All 85 Consoles.",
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
                                "ES-DE: ${p.primaryEsdeFolder()} • Aliases: ${p.folderNamesCsv}"
                            }
                            add(
                                LazyDetailEntry.Action(
                                    id = "plat_folder_${p.id}",
                                    title = "${p.displayName} (${pwc.gameCount})",
                                    subtitle = subText,
                                    valueBadge = if (hasCustom) "Custom" else "ES-DE Default",
                                    secondaryBadge = if (hasCustom) "${glyphs.favorite} Reset" else null,
                                    iconKind = "folder",
                                    badgeText = "${glyphs.confirm} Pick",
                                    meta = FocusedSettingsItemMeta(
                                        key = "plat_folder_${p.id}",
                                        title = p.displayName,
                                        description = subText,
                                        currentValue = if (hasCustom) "Custom Override" else p.primaryEsdeFolder(),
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
    }

    val focusableEntries = remember(entries) {
        entries.filter { it !is LazyDetailEntry.Header && it !is LazyDetailEntry.Info }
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

    LaunchedEffect(isActivePane, coord.settingsDetailFocused, focusedEntry?.id, entries.size) {
        if (isActivePane && coord.settingsDetailFocused && focusedEntry != null) {
            val lazyIdx = entries.indexOfFirst { it.id == focusedEntry.id }
            if (lazyIdx >= 0) {
                lazyListState.smartCenterScrollToItem(lazyIdx)
            }
        }
    }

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
                    SettingsSubcategory.DIAGNOSTICS_LOGS -> {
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

    val deduplicatedEntries = remember(entries) { entries.distinctBy { it.id } }
    ConsoleScrollIndicatorsBox(
        listState = lazyListState,
        modifier = modifier
            .fillMaxSize()
            .neonAmbientBackdrop(accent)
    ) {
        LazyColumn(
            state = lazyListState,
            contentPadding = PaddingValues(
                horizontal = UiTokens.SettingsListHorizontalPadding,
                vertical = UiTokens.SettingsListVerticalPadding
            ),
            verticalArrangement = Arrangement.spacedBy(UiTokens.SettingsItemSpacing),
            modifier = Modifier.fillMaxSize()
        ) {
        itemsIndexed(deduplicatedEntries, key = { _, e -> "detail_${e.id}" }) { _, entry ->
            val isFocused = isActivePane && isControllerMode && coord.settingsDetailFocused && !modalOverlayActive && focusedEntry?.id == entry.id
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
    }
}
}

@Composable
internal fun FolderEditorDialog(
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
    val glyphGeneration = if (buttonGlyphStyle == com.infinityfe.app.ui.theme.LocalButtonGlyphStyle.current) {
        com.infinityfe.app.ui.theme.LocalButtonGlyphGeneration.current
    } else {
        ButtonGlyphGeneration.defaultFor(buttonGlyphStyle)
    }
    val glyphs = buttonGlyphsFor(glyphGeneration)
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
internal fun FolderAppPickerDialog(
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
    val glyphGeneration = if (buttonGlyphStyle == com.infinityfe.app.ui.theme.LocalButtonGlyphStyle.current) {
        com.infinityfe.app.ui.theme.LocalButtonGlyphGeneration.current
    } else {
        ButtonGlyphGeneration.defaultFor(buttonGlyphStyle)
    }
    val glyphs = buttonGlyphsFor(glyphGeneration)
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
            listState.smartCenterScrollToItem(focusIndex - 2)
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

                val deduplicatedFiltered = remember(filtered) { filtered.distinctBy { it.packageName } }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    itemsIndexed(deduplicatedFiltered, key = { _, app -> "folder_app_${app.packageName}" }) { idx, app ->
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
    val category: ConsoleCategory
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
        scan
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
                    autoTitle = "Auto-Detect (Core → App)",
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
                        if (usesCore) "Core: $cleanCoreOrAppName" else cleanCoreOrAppName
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
                    hasExplicitOverride && usesCore -> if (overrideReady) "Manual Core" else "Core (Install RA)"
                    hasExplicitOverride -> if (overrideReady) "Manual App" else "App Missing"
                    resolvedAuto?.detectionSource == DetectionSource.RETROARCH_CORE -> "Auto Core"
                    resolvedAuto?.detectionSource == DetectionSource.STANDALONE_APP -> "Standalone"
                    resolvedAuto?.isInstalled == true -> "Ready"
                    else -> "None Installed"
                }
                val romWord = if (pwc.gameCount == 1) "ROM" else "ROMs"
                val subtitleText = "${pwc.gameCount} $romWord • $modeTag"
                ManageConsoleEmulatorModel(
                    pwc = pwc,
                    assignedLabel = assignedLabel,
                    badgeText = badgeText,
                    subtitleText = subtitleText,
                    isInstalled = isInstalled,
                    usesCore = usesCore,
                    hasExplicitOverride = hasExplicitOverride,
                    category = ConsoleCategory.categoryForPlatform(p.id)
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
        baseAfterOwnedAndSearch.filter { matchesQuickFilter(it, quickFilter) }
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
                description = "Switch between consoles with scanned ROMs on your device ($ownedCount) or all ${uiState.platforms.size} supported platforms.",
                currentValue = if (ownedGamesOnly) "Owned Games Only ($ownedCount)" else "Show All (${uiState.platforms.size})",
                kind = SettingsControlKind.TOGGLE,
                confirmLabel = "Toggle"
            )
            safeFocusIdx == 1 -> FocusedSettingsItemMeta(
                key = "manage_emulators_search",
                title = "Search Consoles & Emulators",
                description = "Filter consoles by name, platform ID, or assigned RetroArch core / standalone emulator.",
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
                    description = "Press ${glyphs.confirm} to apply the ${filter.label} quick filter, or use L1/R1 anytime.",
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
                        description = "Active core or emulator appears right-aligned on this row. Press ${glyphs.confirm} to pick a RetroArch core or compatible installed app.",
                        currentValue = row.assignedLabel,
                        kind = SettingsControlKind.ACTION,
                        confirmLabel = "Select Core / App",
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
                val toggleShape = RoundedCornerShape(10.dp)
                Surface(
                    shape = toggleShape,
                    color = when {
                        toggleFocused -> accent.copy(alpha = 0.22f)
                        ownedGamesOnly -> accent.copy(alpha = 0.10f)
                        else -> InfinityColors.SurfaceElevated
                    },
                    border = BorderStroke(
                        width = if (toggleFocused) 2.dp else 1.dp,
                        color = when {
                            toggleFocused -> accent
                            ownedGamesOnly -> accent.copy(alpha = 0.50f)
                            else -> InfinityColors.BorderSubtle
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = UiTokens.SettingsItemMinHeight)
                        .clip(toggleShape)
                        .focusProperties { canFocus = false }
                        .semantics {
                            role = Role.Switch
                            selected = toggleFocused
                        }
                        .clickable {
                            actions.onTouchInput()
                            ownedGamesOnly = !ownedGamesOnly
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
                                    "$ownedCount consoles with scanned ROMs"
                                } else {
                                    "All ${uiState.platforms.size} supported platforms"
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
                    placeholder = "Search consoles or cores...",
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
                itemsIndexed(quickFilters, key = { _, f -> "qf_${f.name}" }) { idx, filter ->
                    val slotIdx = quickFilterStartIdx + idx
                    val isChipFocused = detailFocusActive && safeFocusIdx == slotIdx
                    val isSelectedFilter = filter == quickFilter
                    val count = quickFilterCounts[filter] ?: 0
                    val chipShape = RoundedCornerShape(999.dp)
                    Surface(
                        shape = chipShape,
                        color = when {
                            isChipFocused -> accent
                            isSelectedFilter -> accent.copy(alpha = 0.20f)
                            else -> InfinityColors.SurfaceElevated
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
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = InfinityColors.SurfaceElevated,
                        border = BorderStroke(1.dp, InfinityColors.BorderSubtle)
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
                                    else -> "No consoles with scanned ROMs found"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary
                            )
                            Text(
                                text = "Adjust the search bar, switch quick filters with L1/R1, or turn off 'Owned Games Only' above.",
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
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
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
                        }
                    ) { idx ->
                        when (val item = gridItems.getOrNull(idx) ?: return@items) {
                            is ManageEmulatorGridItem.Header -> {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = accent.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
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
        else -> InfinityColors.NeonCyan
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
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (isFocused) accent else accent.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isFocused) highContrastOnAccent(accent) else accent,
                    modifier = Modifier
                        .padding(4.dp)
                        .size(14.dp)
                )
            }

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
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = badgeTint.copy(alpha = if (isFocused) 0.24f else 0.13f),
                border = BorderStroke(1.dp, badgeTint.copy(alpha = 0.48f)),
                modifier = Modifier
                    .widthIn(max = 132.dp)
                    .testTag("emu_console_badge_${p.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (row.isInstalled) {
                        Icon(
                            imageVector = if (row.usesCore) Icons.Rounded.Memory else Icons.Rounded.SportsEsports,
                            contentDescription = null,
                            tint = badgeTint,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                    Text(
                        text = row.badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (row.isInstalled) badgeTint else InfinityColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}


