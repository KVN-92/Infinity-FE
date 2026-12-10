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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.prefs.BOTTOM_DOCK_SLOT_COUNT
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.prefs.RommAuthMode
import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.display.classifyThorDisplay
import com.infinityfe.app.emulator.formatReadableStoragePath
import com.infinityfe.app.ui.components.ConsoleActionRow
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.ConsoleScrollIndicatorsBox
import com.infinityfe.app.ui.components.ConsoleSettingsSectionHeader
import com.infinityfe.app.ui.components.ConsoleStepperRow
import com.infinityfe.app.ui.components.ConsoleToggleRow
import com.infinityfe.app.ui.components.ControllerTextFieldRow
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.theme.neonAmbientBackdrop
import com.infinityfe.app.ui.viewmodel.InfinityUiState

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

                InfinityCard(
                    isHighlighted = true,
                    accent = accent,
                    shape = RoundedCornerShape(12.dp),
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


