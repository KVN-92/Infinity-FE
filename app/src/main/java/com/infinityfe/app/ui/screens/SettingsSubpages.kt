package com.infinityfe.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.prefs.RommAuthMode
import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.downloads.DownloadStatus
import com.infinityfe.app.ui.components.ConsoleActionRow
import com.infinityfe.app.ui.components.ConsoleScrollIndicatorsBox
import com.infinityfe.app.ui.components.ConsoleSettingsSectionHeader
import com.infinityfe.app.ui.components.ConsoleStepperRow
import com.infinityfe.app.ui.components.ConsoleToggleRow
import com.infinityfe.app.ui.components.ControllerTextFieldRow
import com.infinityfe.app.ui.components.InlineServiceConnectBar
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.theme.neonAmbientBackdrop
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import com.infinityfe.app.ui.viewmodel.toConnectionStatus

@Composable
internal fun SettingsStandardDetailSubcategory(
    subcategory: SettingsSubcategory,
    uiState: InfinityUiState,
    actions: SettingsActions,
    isActivePane: Boolean,
    modalOverlayActive: Boolean,
    modifier: Modifier = Modifier,
    onRequestConfirm: (SettingsConfirmRequest) -> Unit = {}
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
                )
        ) {
            SettingsResponsiveTwoColumnContainer(
                paneKey = subcategory,
                isActivePane = isActivePane,
                onGridPositionsChanged = actions.onUpdateSettingsGridPositions
            ) {
            when (subcategory) {
                SettingsSubcategory.SECONDARY_BOTTOM_DOCK -> {
                    val slotCount = uiState.settings.bottomDockSlotCount.coerceIn(
                        UiTokens.MIN_DOCK_SLOTS,
                        UiTokens.MAX_DOCK_SLOTS
                    )
                    val dockEnabled = uiState.settings.bottomDockEnabled
                    val autoHide = uiState.settings.autoHideBottomDock
                    ConsoleSettingsSectionHeader(
                        title = if (dockEnabled) "Bottom App Bar ($slotCount Shortcuts)" else "Bottom App Bar (Off)",
                        subtitle = if (dockEnabled) {
                            "Toggle the bottom dock, enable auto-hide, or pick ${UiTokens.MIN_DOCK_SLOTS}–${UiTokens.MAX_DOCK_SLOTS} shortcut spots"
                        } else {
                            "Bottom Dock is off — a small corner Apps button stays available on the Bottom screen"
                        }
                    )

                    val fDockEnabled = focusScope.item(
                        "dock_enabled", 2,
                        meta = FocusedSettingsItemMeta(
                            key = "dock_enabled",
                            title = "Bottom Dock",
                            description = "Show or hide the Bottom screen shortcut dock. When turned off, a small corner Apps button opens your App Drawer.",
                            currentValue = if (dockEnabled) "On" else "Off",
                            kind = SettingsControlKind.TOGGLE,
                            confirmLabel = "Toggle"
                        ),
                        onStep = { _ -> actions.onSetBottomDockEnabled(!dockEnabled) }
                    ) { actions.onSetBottomDockEnabled(!dockEnabled) }
                    ConsoleToggleRow(
                        title = "Bottom Dock",
                        subtitle = if (dockEnabled) {
                            "Shows quick-launch app shortcuts along the bottom of Display 1"
                        } else {
                            "Hidden — use the corner Apps button on Display 1 to open your App Drawer"
                        },
                        checked = dockEnabled,
                        onCheckedChange = { enabled ->
                            actions.onTouchInput()
                            actions.onSetBottomDockEnabled(enabled)
                        },
                        isFocused = fDockEnabled,
                        confirmGlyph = glyphs.confirm,
                        modifier = Modifier.testTag("settings_dock_enabled_toggle")
                    )

                    if (dockEnabled) {
                        val fAutoHide = focusScope.item(
                            "dock_auto_hide", 5,
                            meta = FocusedSettingsItemMeta(
                                key = "dock_auto_hide",
                                title = "Auto-Hide App Bar",
                                description = "Overlays and fades out the bottom shortcut bar after 4s idle. When off, the dock sits in reserved space below companion cards.",
                                currentValue = if (autoHide) "Auto-Hide" else "Always On (Reserved)",
                                kind = SettingsControlKind.TOGGLE,
                                confirmLabel = "Toggle"
                            ),
                            onStep = { _ -> actions.onSetAutoHideBottomDock(!autoHide) }
                        ) { actions.onSetAutoHideBottomDock(!autoHide) }
                        ConsoleToggleRow(
                            title = "Auto-Hide App Bar",
                            subtitle = if (autoHide) {
                                "Slides over content when revealed and fades out after 4s idle"
                            } else {
                                "Always visible in reserved space below companion cards (zero overlap)"
                            },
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
                                title = "Number of Shortcuts",
                                description = "Choose between ${UiTokens.MIN_DOCK_SLOTS} and ${UiTokens.MAX_DOCK_SLOTS} quick-launch app spots (default ${UiTokens.DEFAULT_DOCK_SLOTS}).",
                                currentValue = "$slotCount spots",
                                kind = SettingsControlKind.STEPPER,
                                confirmLabel = "+1 Spot"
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
                            title = "Number of Shortcuts",
                            currentValue = "$slotCount spots",
                            subtitle = "Quick-launch circles shown beside Apps (${UiTokens.MIN_DOCK_SLOTS}–${UiTokens.MAX_DOCK_SLOTS}, default ${UiTokens.DEFAULT_DOCK_SLOTS})",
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
                                    title = "Bottom Bar Spot ${slot + 1}",
                                    description = "Press ${glyphs.confirm} to pick an app on the Top screen and pin it to Spot ${slot + 1}.",
                                    currentValue = appLabel,
                                    kind = SettingsControlKind.ACTION,
                                    confirmLabel = if (pkg.isNotBlank()) "Change App" else "Pin App",
                                    secondaryLabel = if (pkg.isNotBlank()) "Clear Spot" else null
                                ),
                                onSecondary = if (pkg.isNotBlank()) { -> actions.onClearBottomDockSlot(slot) } else null
                            ) { actions.onOpenDockSlotPicker(slot) }

                            ConsoleActionRow(
                                title = "Spot ${slot + 1}: $appLabel",
                                subtitle = if (pkg.isNotBlank()) "Pinned to bottom app bar" else "No shortcut yet • Opens app list on Top screen",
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
                            val confirmClearAll = {
                                onRequestConfirm(
                                    SettingsConfirmRequest(
                                        title = "Clear All App Shortcuts",
                                        message = "Remove every pinned app shortcut from the bottom app bar?",
                                        confirmLabel = "Clear All",
                                        isDestructive = true,
                                        onConfirm = actions.onClearAllBottomDockSlots
                                    )
                                )
                            }
                            val fClearAll = focusScope.item(
                                "dock_clear_all", 100,
                                meta = FocusedSettingsItemMeta(
                                    key = "dock_clear_all",
                                    title = "Clear All App Shortcuts",
                                    description = "Empties every shortcut spot on the bottom app bar.",
                                    currentValue = "${dockSlots.count { it.isNotBlank() }} pinned",
                                    kind = SettingsControlKind.ACTION,
                                    confirmLabel = "Clear All"
                                )
                            ) { confirmClearAll() }
                            ConsoleActionRow(
                                title = "Clear All App Shortcuts",
                                subtitle = "Remove every pinned shortcut from the bottom bar",
                                icon = Icons.Rounded.Delete,
                                isFocused = fClearAll,
                                isDestructive = true,
                                actionBadgeLabel = "${glyphs.confirm} Clear All",
                                onClick = {
                                    actions.onTouchInput()
                                    confirmClearAll()
                                }
                            )
                        }
                    }
                }

                SettingsSubcategory.ROMM_ACCOUNT -> {
                    var serverUrl by remember(uiState.settings.rommServerUrl) {
                        mutableStateOf(uiState.settings.rommServerUrl)
                    }
                    var authMode by remember(uiState.settings.rommAuthMode) {
                        mutableStateOf(uiState.settings.rommAuthMode)
                    }
                    var username by remember(uiState.settings.rommUsername) { mutableStateOf(uiState.settings.rommUsername) }
                    var password by remember(uiState.settings.rommPassword) { mutableStateOf(uiState.settings.rommPassword) }
                    var token by remember(uiState.settings.rommApiToken) { mutableStateOf(uiState.settings.rommApiToken) }
                    val romm = uiState.rommState
                    val connectAction = {
                        actions.onConnectRomm(serverUrl, authMode, username, password, token)
                    }

                    ConsoleSettingsSectionHeader(
                        title = "Home Game Server Sign-In",
                        subtitle = if (romm.isConnected) {
                            "Connected as ${romm.user?.username ?: "User"} • ${romm.platforms.size} consoles ready"
                        } else {
                            "Connect to your personal RomM home game server"
                        }
                    )

                    val fUrl = focusScope.item(
                        "romm_url_field", 10,
                        meta = FocusedSettingsItemMeta(
                            key = "romm_url_field",
                            title = "RomM Web Address",
                            description = "The web address where your personal RomM game library lives.",
                            currentValue = serverUrl.ifBlank { "Not set" },
                            kind = SettingsControlKind.TEXT_FIELD,
                            confirmLabel = "Keyboard",
                            hint = "Example: ${UiTokens.RommUrlPlaceholder} or https://romm.domain.com",
                            fieldId = "settings_romm_url"
                        )
                    ) { actions.onBeginTextEdit("settings_romm_url") }
                    ControllerTextFieldRow(
                        fieldId = "settings_romm_url",
                        label = "RomM Web Address",
                        value = serverUrl,
                        onValueChange = { serverUrl = it },
                        activeTextEditId = coord.activeTextEditId,
                        onBeginEdit = actions.onBeginTextEdit,
                        onEndEdit = actions.onEndTextEdit,
                        isFocused = fUrl,
                        buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                        placeholder = UiTokens.RommUrlPlaceholder,
                        keyboardType = KeyboardType.Uri,
                        nextFieldId = if (authMode == RommAuthMode.CREDENTIALS) "settings_romm_user" else "settings_romm_token",
                        accent = InfinityColors.CyberPurple,
                        onTouchInput = actions.onTouchInput
                    )

                    val authModes = RommAuthMode.entries
                    val authLabel = if (authMode == RommAuthMode.CREDENTIALS) "Username & Password" else "Personal Access Code"
                    val fAuth = focusScope.item(
                        "romm_auth_mode", 20,
                        meta = FocusedSettingsItemMeta(
                            key = "romm_auth_mode",
                            title = "Sign-In Method",
                            description = "Choose between your regular username and password or a RomM personal access code.",
                            currentValue = authLabel,
                            kind = SettingsControlKind.STEPPER,
                            confirmLabel = "Switch Method"
                        ),
                        onStep = { delta ->
                            authMode = authModes[(authModes.indexOf(authMode) + delta).mod(authModes.size)]
                        }
                    ) {
                        authMode = authModes[(authModes.indexOf(authMode) + 1).mod(authModes.size)]
                    }
                    ConsoleStepperRow(
                        title = "Sign-In Method",
                        currentValue = authLabel,
                        subtitle = "Press Left or Right to switch between Password and Access Code",
                        isFocused = fAuth,
                        accent = InfinityColors.CyberPurple,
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
                                description = "Press Confirm to open the keyboard and type your RomM username.",
                                currentValue = username.ifBlank { "Empty" },
                                kind = SettingsControlKind.TEXT_FIELD,
                                confirmLabel = "Keyboard",
                                fieldId = "settings_romm_user"
                            )
                        ) { actions.onBeginTextEdit("settings_romm_user") }

                        val fPass = focusScope.item(
                            "romm_pass_field", 40,
                            meta = FocusedSettingsItemMeta(
                                key = "romm_pass_field",
                                title = "RomM Password",
                                description = "Tap the eye icon or press ${glyphs.favorite} anytime to see your password while typing.",
                                currentValue = if (password.isNotEmpty()) "Entered" else "Empty",
                                kind = SettingsControlKind.TEXT_FIELD,
                                confirmLabel = "Keyboard",
                                fieldId = "settings_romm_pass"
                            )
                        ) { actions.onBeginTextEdit("settings_romm_pass") }

                        Row(
                            modifier = Modifier
                                .settingsFullWidthSpan(focusableSlots = 2)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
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
                                nextFieldId = "settings_romm_pass",
                                accent = InfinityColors.CyberPurple,
                                onTouchInput = actions.onTouchInput,
                                modifier = Modifier.weight(1f)
                            )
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
                                accent = InfinityColors.CyberPurple,
                                onDone = connectAction,
                                onTouchInput = actions.onTouchInput,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        val fTok = focusScope.item(
                            "romm_token_field", 30,
                            meta = FocusedSettingsItemMeta(
                                key = "romm_token_field",
                                title = "Personal Access Code",
                                description = "Paste or type a RomM access code. Tap the eye icon or press ${glyphs.favorite} to reveal.",
                                currentValue = if (token.isNotEmpty()) "Entered" else "Empty",
                                kind = SettingsControlKind.TEXT_FIELD,
                                confirmLabel = "Keyboard",
                                hint = "Create one on the RomM website under Profile -> Access Codes",
                                fieldId = "settings_romm_token"
                            )
                        ) { actions.onBeginTextEdit("settings_romm_token") }
                        ControllerTextFieldRow(
                            fieldId = "settings_romm_token",
                            label = "Personal Access Code",
                            value = token,
                            onValueChange = { token = it },
                            activeTextEditId = coord.activeTextEditId,
                            onBeginEdit = actions.onBeginTextEdit,
                            onEndEdit = actions.onEndTextEdit,
                            isFocused = fTok,
                            buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                            isPassword = true,
                            placeholder = "Paste access code",
                            accent = InfinityColors.CyberPurple,
                            onDone = connectAction,
                            onTouchInput = actions.onTouchInput
                        )
                    }

                    val fConnect = focusScope.item(
                        "romm_connect", 60,
                        meta = FocusedSettingsItemMeta(
                            key = "romm_connect",
                            title = if (romm.isConnected) "Test & Reconnect RomM" else "Connect to RomM",
                            description = "Saves your RomM login immediately and tests the live server connection.",
                            currentValue = if (romm.isConnected) "Connected" else serverUrl.ifBlank { "Not set" },
                            kind = SettingsControlKind.ACTION,
                            confirmLabel = if (romm.isConnected) "Test" else "Connect"
                        )
                    ) { connectAction() }
                    InlineServiceConnectBar(
                        buttonLabel = if (romm.isConnected) "Test & Reconnect" else "Connect",
                        status = romm.toConnectionStatus(),
                        accent = InfinityColors.CyberPurple,
                        isFocused = fConnect,
                        confirmGlyph = glyphs.confirm,
                        onConnect = {
                            actions.onTouchInput()
                            connectAction()
                        },
                        modifier = Modifier.settingsFullWidthSpan(focusableSlots = 1)
                    )

                    if (romm.isConnected || uiState.settings.rommServerUrl.isNotBlank()) {
                        val confirmDisconnect = {
                            onRequestConfirm(
                                SettingsConfirmRequest(
                                    title = "Sign Out of RomM",
                                    message = "Sign out of ${romm.serverUrl.ifBlank { serverUrl.ifBlank { "your RomM library" } }} and clear your active login?",
                                    confirmLabel = "Sign Out",
                                    isDestructive = true,
                                    onConfirm = actions.onDisconnectRomm
                                )
                            )
                        }
                        val fDisconnect = focusScope.item(
                            "romm_disconnect", 70,
                            meta = FocusedSettingsItemMeta(
                                key = "romm_disconnect",
                                title = "Sign Out of RomM",
                                description = "Signs you out of your RomM home library.",
                                currentValue = if (romm.isConnected) "Connected" else "Saved",
                                kind = SettingsControlKind.ACTION,
                                confirmLabel = "Sign Out"
                            )
                        ) { confirmDisconnect() }
                        ConsoleActionRow(
                            title = "Sign Out",
                            subtitle = "Disconnect from your RomM library",
                            icon = Icons.Rounded.Close,
                            isFocused = fDisconnect,
                            isDestructive = true,
                            actionBadgeLabel = "${glyphs.confirm} Sign Out",
                            onClick = {
                                actions.onTouchInput()
                                confirmDisconnect()
                            }
                        )
                    }

                    ConsoleSettingsSectionHeader(
                        title = "Downloads & Artwork Sync",
                        subtitle = "Automatically fetch covers after downloading or clean up finished transfers"
                    )
                    val fAutoScrape = focusScope.item(
                        "romm_auto_scrape", 80,
                        meta = FocusedSettingsItemMeta(
                            key = "romm_auto_scrape",
                            title = "Auto-Fetch Art After Downloading",
                            description = "Automatically downloads box art and wide banners into your artwork folder right after a game finishes downloading.",
                            currentValue = if (uiState.settings.rommAutoScrapeAfterDownload) "On" else "Off",
                            kind = SettingsControlKind.TOGGLE,
                            confirmLabel = "Toggle"
                        )
                    ) { actions.onSetRommAutoScrapeAfterDownload(!uiState.settings.rommAutoScrapeAfterDownload) }
                    ConsoleToggleRow(
                        title = "Auto-fetch artwork after download",
                        subtitle = "Automatically adds box art and banners to newly downloaded games",
                        checked = uiState.settings.rommAutoScrapeAfterDownload,
                        onCheckedChange = {
                            actions.onTouchInput()
                            actions.onSetRommAutoScrapeAfterDownload(it)
                        },
                        isFocused = fAutoScrape,
                        confirmGlyph = glyphs.confirm
                    )

                    val finishedDownloads = remember(uiState.downloads) {
                        uiState.downloads.count {
                            it.statusEnum == DownloadStatus.COMPLETED ||
                                it.statusEnum == DownloadStatus.FAILED ||
                                it.statusEnum == DownloadStatus.CANCELLED
                        }
                    }
                    if (finishedDownloads > 0) {
                        val confirmClearDownloads = {
                            onRequestConfirm(
                                SettingsConfirmRequest(
                                    title = "Clear Finished Downloads",
                                    message = "Remove $finishedDownloads completed or stopped items from your download history? Downloaded game files stay safe.",
                                    confirmLabel = "Clear History",
                                    isDestructive = false,
                                    onConfirm = actions.onClearFinishedDownloads
                                )
                            )
                        }
                        val fClearFinished = focusScope.item(
                            "acc_clear_finished_downloads", 90,
                            meta = FocusedSettingsItemMeta(
                                key = "acc_clear_finished_downloads",
                                title = "Clear Finished Downloads",
                                description = "Clears completed, cancelled, and failed items from your download list without deleting any downloaded games.",
                                currentValue = "$finishedDownloads finished",
                                kind = SettingsControlKind.ACTION,
                                confirmLabel = "Clear"
                            )
                        ) { confirmClearDownloads() }
                        ConsoleActionRow(
                            title = "Clear Finished Downloads",
                            subtitle = "Clean up $finishedDownloads completed or stopped items from the Downloads list",
                            valueBadge = "$finishedDownloads Done",
                            icon = Icons.Rounded.Delete,
                            isFocused = fClearFinished,
                            actionBadgeLabel = "${glyphs.confirm} Clear",
                            onClick = {
                                actions.onTouchInput()
                                confirmClearDownloads()
                            }
                        )
                    }
                }

                SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT -> {
                    var raUser by remember(uiState.settings.raUsername) { mutableStateOf(uiState.settings.raUsername) }
                    var raKey by remember(uiState.settings.raWebApiKey) { mutableStateOf(uiState.settings.raWebApiKey) }
                    val ra = uiState.raState
                    val loginAction = { actions.onLoginRa(raUser, raKey) }

                    ConsoleSettingsSectionHeader(
                        title = "RetroAchievements Account",
                        subtitle = if (ra.isLoggedIn) {
                            "Signed in as ${ra.username} (${ra.profile?.totalPoints ?: 0} pts)"
                        } else {
                            "Sign in with your RetroAchievements username and Web API key"
                        }
                    )

                    val fRaUser = focusScope.item(
                        "ra_user_field", 10,
                        meta = FocusedSettingsItemMeta(
                            key = "ra_user_field",
                            title = "RetroAchievements Username",
                            description = "Your RetroAchievements.org account name.",
                            currentValue = raUser.ifBlank { "Empty" },
                            kind = SettingsControlKind.TEXT_FIELD,
                            confirmLabel = "Keyboard",
                            hint = "Your RetroAchievements username",
                            fieldId = "settings_ra_user"
                        )
                    ) { actions.onBeginTextEdit("settings_ra_user") }

                    val fRaKey = focusScope.item(
                        "ra_key_field", 20,
                        meta = FocusedSettingsItemMeta(
                            key = "ra_key_field",
                            title = "Personal Sign-In Key",
                            description = "Tap the eye icon or press ${glyphs.favorite} anytime to see your Web API key while typing.",
                            currentValue = if (raKey.isNotEmpty()) "Entered" else "Empty",
                            kind = SettingsControlKind.TEXT_FIELD,
                            confirmLabel = "Keyboard",
                            hint = "Found at RetroAchievements.org under Settings -> Keys",
                            fieldId = "settings_ra_key"
                        )
                    ) { actions.onBeginTextEdit("settings_ra_key") }

                    Row(
                        modifier = Modifier
                            .settingsFullWidthSpan(focusableSlots = 2)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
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
                            placeholder = "RA username",
                            nextFieldId = "settings_ra_key",
                            accent = InfinityColors.TrophyAmber,
                            onTouchInput = actions.onTouchInput,
                            modifier = Modifier.weight(1f)
                        )
                        ControllerTextFieldRow(
                            fieldId = "settings_ra_key",
                            label = "Personal Sign-In Key",
                            value = raKey,
                            onValueChange = { raKey = it },
                            activeTextEditId = coord.activeTextEditId,
                            onBeginEdit = actions.onBeginTextEdit,
                            onEndEdit = actions.onEndTextEdit,
                            isFocused = fRaKey,
                            buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                            isPassword = true,
                            placeholder = "Paste Web API key",
                            accent = InfinityColors.TrophyAmber,
                            onDone = loginAction,
                            onTouchInput = actions.onTouchInput,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    val fLogin = focusScope.item(
                        "ra_login", 30,
                        meta = FocusedSettingsItemMeta(
                            key = "ra_login",
                            title = if (ra.isLoggedIn) "Test & Refresh Account" else "Connect Account",
                            description = "Saves your username and key right away and verifies your RetroAchievements login.",
                            currentValue = if (ra.isLoggedIn) "${ra.profile?.totalPoints ?: 0} pts" else raUser.ifBlank { "Sign In" },
                            kind = SettingsControlKind.ACTION,
                            confirmLabel = if (ra.isLoggedIn) "Test" else "Connect"
                        )
                    ) { loginAction() }
                    InlineServiceConnectBar(
                        buttonLabel = if (ra.isLoggedIn) "Test & Refresh" else "Connect",
                        status = ra.toConnectionStatus(),
                        accent = InfinityColors.TrophyAmber,
                        isFocused = fLogin,
                        confirmGlyph = glyphs.confirm,
                        onConnect = {
                            actions.onTouchInput()
                            loginAction()
                        },
                        modifier = Modifier.settingsFullWidthSpan(focusableSlots = 1)
                    )

                    if (ra.isLoggedIn || uiState.settings.raUsername.isNotBlank()) {
                        val confirmLogout = {
                            onRequestConfirm(
                                SettingsConfirmRequest(
                                    title = "Sign Out of Achievements",
                                    message = "Sign out of \"${ra.username.ifBlank { raUser }}\" and remove your saved sign-in key?",
                                    confirmLabel = "Sign Out",
                                    isDestructive = true,
                                    onConfirm = actions.onLogoutRa
                                )
                            )
                        }
                        val fLogout = focusScope.item(
                            "ra_logout", 40,
                            meta = FocusedSettingsItemMeta(
                                key = "ra_logout",
                                title = "Sign Out",
                                description = "Disconnects your online achievements account.",
                                currentValue = ra.username.ifBlank { raUser },
                                kind = SettingsControlKind.ACTION,
                                confirmLabel = "Sign Out"
                            )
                        ) { confirmLogout() }
                        ConsoleActionRow(
                            title = "Sign Out",
                            subtitle = "Forget saved achievements login",
                            icon = Icons.Rounded.Close,
                            isFocused = fLogout,
                            isDestructive = true,
                            actionBadgeLabel = "${glyphs.confirm} Sign Out",
                            onClick = {
                                actions.onTouchInput()
                                confirmLogout()
                            }
                        )
                    }
                }

                SettingsSubcategory.ARTWORK_SCRAPERS -> {
                    var sgdbKey by remember(uiState.settings.steamGridDbApiKey) { mutableStateOf(uiState.settings.steamGridDbApiKey) }
                    var ssUser by remember(uiState.settings.screenScraperUser) { mutableStateOf(uiState.settings.screenScraperUser) }
                    var ssPass by remember(uiState.settings.screenScraperPassword) { mutableStateOf(uiState.settings.screenScraperPassword) }

                    val testSsAction = {
                        actions.onTestAndSaveScreenScraper(sgdbKey, ssUser, ssPass)
                    }
                    val testSgdbAction = {
                        actions.onTestAndSaveSteamGridDb(sgdbKey, ssUser, ssPass)
                    }

                    ConsoleSettingsSectionHeader(
                        title = "ScreenScraper Account (Optional)",
                        subtitle = "Adds game summaries, release years, developers, and regional box art"
                    )

                    val fSsUser = focusScope.item(
                        "scraper_ss_user_field", 10,
                        meta = FocusedSettingsItemMeta(
                            key = "scraper_ss_user_field",
                            title = "ScreenScraper Username",
                            description = "Your ScreenScraper.fr account username.",
                            currentValue = ssUser.ifBlank { "Not set" },
                            kind = SettingsControlKind.TEXT_FIELD,
                            confirmLabel = "Keyboard",
                            fieldId = "settings_ss_user"
                        )
                    ) { actions.onBeginTextEdit("settings_ss_user") }

                    val fSsPass = focusScope.item(
                        "scraper_ss_pass_field", 20,
                        meta = FocusedSettingsItemMeta(
                            key = "scraper_ss_pass_field",
                            title = "ScreenScraper Password",
                            description = "Tap the eye icon or press ${glyphs.favorite} anytime to see your password while typing.",
                            currentValue = if (ssPass.isNotEmpty()) "Entered" else "Not set",
                            kind = SettingsControlKind.TEXT_FIELD,
                            confirmLabel = "Keyboard",
                            fieldId = "settings_ss_pass"
                        )
                    ) { actions.onBeginTextEdit("settings_ss_pass") }

                    Row(
                        modifier = Modifier
                            .settingsFullWidthSpan(focusableSlots = 2)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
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
                            placeholder = "Username",
                            nextFieldId = "settings_ss_pass",
                            accent = InfinityColors.WizardTeal,
                            onTouchInput = actions.onTouchInput,
                            modifier = Modifier.weight(1f)
                        )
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
                            placeholder = "Password",
                            accent = InfinityColors.WizardTeal,
                            onDone = testSsAction,
                            onTouchInput = actions.onTouchInput,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    val fTestSs = focusScope.item(
                        "scraper_test_ss", 30,
                        meta = FocusedSettingsItemMeta(
                            key = "scraper_test_ss",
                            title = "Connect ScreenScraper",
                            description = "Saves your ScreenScraper login immediately and checks that your username and password work.",
                            currentValue = uiState.screenScraperTestStatus.message.ifBlank { "Ready to test" },
                            kind = SettingsControlKind.ACTION,
                            confirmLabel = "Connect"
                        )
                    ) { testSsAction() }
                    InlineServiceConnectBar(
                        buttonLabel = "Connect",
                        status = uiState.screenScraperTestStatus,
                        accent = InfinityColors.WizardTeal,
                        isFocused = fTestSs,
                        confirmGlyph = glyphs.confirm,
                        onConnect = {
                            actions.onTouchInput()
                            testSsAction()
                        },
                        modifier = Modifier.settingsFullWidthSpan(focusableSlots = 1)
                    )

                    ConsoleSettingsSectionHeader(
                        title = "SteamGridDB Key (Optional)",
                        subtitle = "Unlocks wide background banners, tall box covers, and crisp transparent logos"
                    )

                    val fSgdb = focusScope.item(
                        "scraper_sgdb_field", 40,
                        meta = FocusedSettingsItemMeta(
                            key = "scraper_sgdb_field",
                            title = "SteamGridDB Key",
                            description = "Tap the eye icon or press ${glyphs.favorite} anytime to check your key.",
                            currentValue = if (sgdbKey.isNotEmpty()) "Entered" else "Not set",
                            kind = SettingsControlKind.TEXT_FIELD,
                            confirmLabel = "Keyboard",
                            hint = "Find yours at SteamGridDB.com under Preferences -> API",
                            fieldId = "settings_sgdb_key"
                        )
                    ) { actions.onBeginTextEdit("settings_sgdb_key") }
                    ControllerTextFieldRow(
                        fieldId = "settings_sgdb_key",
                        label = "SteamGridDB Key",
                        value = sgdbKey,
                        onValueChange = { sgdbKey = it },
                        activeTextEditId = coord.activeTextEditId,
                        onBeginEdit = actions.onBeginTextEdit,
                        onEndEdit = actions.onEndTextEdit,
                        isFocused = fSgdb,
                        buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                        isPassword = true,
                        placeholder = "Paste SteamGridDB API key",
                        accent = InfinityColors.WizardSky,
                        onDone = testSgdbAction,
                        onTouchInput = actions.onTouchInput
                    )

                    val fTestSgdb = focusScope.item(
                        "scraper_test_sgdb", 50,
                        meta = FocusedSettingsItemMeta(
                            key = "scraper_test_sgdb",
                            title = "Connect SteamGridDB",
                            description = "Saves your SteamGridDB key immediately and verifies it online.",
                            currentValue = uiState.steamGridDbTestStatus.message.ifBlank { "Ready to test" },
                            kind = SettingsControlKind.ACTION,
                            confirmLabel = "Connect"
                        )
                    ) { testSgdbAction() }
                    InlineServiceConnectBar(
                        buttonLabel = "Connect",
                        status = uiState.steamGridDbTestStatus,
                        accent = InfinityColors.WizardSky,
                        isFocused = fTestSgdb,
                        confirmGlyph = glyphs.confirm,
                        onConnect = {
                            actions.onTouchInput()
                            testSgdbAction()
                        },
                        modifier = Modifier.settingsFullWidthSpan(focusableSlots = 1)
                    )
                }

                else -> Unit
            }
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
