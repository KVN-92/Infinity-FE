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
    onRequestConfirm: (SettingsConfirmRequest) -> Unit = {},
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
                    title = "Bottom App Bar ($slotCount Shortcuts)",
                    subtitle = "Hide automatically when idle, pick ${UiTokens.MIN_DOCK_SLOTS}–${UiTokens.MAX_DOCK_SLOTS} shortcut spots, and tap any spot to pick an app"
                )

                val fAutoHide = focusScope.item(
                    "dock_auto_hide", 5,
                    meta = FocusedSettingsItemMeta(
                        key = "dock_auto_hide",
                        title = "Auto-Hide App Bar",
                        description = "Hides the bottom shortcut bar after a short pause; swipe up or tap the bottom pill to bring it back.",
                        currentValue = if (autoHide) "Enabled" else "Always Visible",
                        kind = SettingsControlKind.TOGGLE,
                        confirmLabel = "Toggle"
                    ),
                    onStep = { _ -> actions.onSetAutoHideBottomDock(!autoHide) }
                ) { actions.onSetAutoHideBottomDock(!autoHide) }
                ConsoleToggleRow(
                    title = "Auto-Hide App Bar",
                    subtitle = "Fades out the bottom bar when idle; tap or swipe up the edge pill to show it",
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

            SettingsSubcategory.DOCK_SLOTS_1_TO_3,
            SettingsSubcategory.DOCK_SLOTS_4_TO_6 -> {
                val slotCount = uiState.settings.bottomDockSlotCount.coerceIn(
                    UiTokens.MIN_DOCK_SLOTS,
                    UiTokens.MAX_DOCK_SLOTS
                )
                val isFirstBank = subcategory == SettingsSubcategory.DOCK_SLOTS_1_TO_3
                val slotRange = if (isFirstBank) 0..2 else 3..5
                val appsByPkg = remember(uiState.androidApps) {
                    uiState.androidApps.associateBy { it.packageName }
                }
                ConsoleSettingsSectionHeader(
                    title = if (isFirstBank) "Left Shortcut Spots 1–3" else "Right Shortcut Spots 4–6",
                    subtitle = if (isFirstBank) {
                        "Pick quick-launch apps for the left side • $slotCount of ${UiTokens.MAX_DOCK_SLOTS} spots currently shown"
                    } else {
                        "Pick quick-launch apps for the right side • $slotCount of ${UiTokens.MAX_DOCK_SLOTS} spots currently shown"
                    }
                )
                slotRange.forEach { slot ->
                    val pkg = uiState.settings.bottomDockPackages.getOrNull(slot).orEmpty()
                    val assignedApp = pkg.takeIf { it.isNotBlank() }?.let { appsByPkg[it] }
                    val appLabel = assignedApp?.label ?: pkg.ifBlank { "Empty" }
                    val isVisibleOnDock = slot < slotCount
                    val statusBadge = when {
                        !isVisibleOnDock && pkg.isNotBlank() -> "Hidden (Spot > $slotCount)"
                        !isVisibleOnDock -> "Hidden ($slotCount active)"
                        pkg.isNotBlank() -> "Pinned"
                        else -> "Empty"
                    }
                    val fSlot = focusScope.item(
                        "dock_bank_slot_$slot", 10 + slot * 5,
                        meta = FocusedSettingsItemMeta(
                            key = "dock_slot_$slot",
                            title = "Bottom Bar Spot ${slot + 1}",
                            description = if (isVisibleOnDock) {
                                "Press ${glyphs.confirm} to pin an Android app to Spot ${slot + 1}."
                            } else {
                                "Spot ${slot + 1} is hidden while Shortcut Count is $slotCount. Raise Shortcut Count to ${slot + 1} or more to show it."
                            },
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
                        valueBadge = statusBadge,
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
                if (!isFirstBank && slotCount < UiTokens.MAX_DOCK_SLOTS) {
                    val fExpand = focusScope.item(
                        "dock_bank_expand", 100,
                        meta = FocusedSettingsItemMeta(
                            key = "dock_slot_count",
                            title = "Show All 6 Shortcut Spots",
                            description = "Expands the bottom app bar from $slotCount to ${UiTokens.MAX_DOCK_SLOTS} shortcut spots.",
                            currentValue = "$slotCount / 6 active",
                            kind = SettingsControlKind.ACTION,
                            confirmLabel = "Enable 6 Spots"
                        )
                    ) { actions.onSetBottomDockSlotCount(UiTokens.MAX_DOCK_SLOTS) }
                    ConsoleActionRow(
                        title = "Show All 6 Spots on Bottom Bar",
                        subtitle = "Currently showing $slotCount spots; tap to expand the bar to 6 shortcuts",
                        valueBadge = "$slotCount → 6",
                        icon = Icons.Rounded.Add,
                        isFocused = fExpand,
                        actionBadgeLabel = "${glyphs.confirm} Enable 6",
                        onClick = {
                            actions.onTouchInput()
                            actions.onSetBottomDockSlotCount(UiTokens.MAX_DOCK_SLOTS)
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
                            text = "Screen Size: ${metrics.widthDp}×${metrics.heightDp} • ${metrics.screenClass.label}" +
                                if (uiState.isVerticalTestActive) " • Tall Test Layout" else "",
                            style = MaterialTheme.typography.labelLarge,
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Bottom Screen Status: ${if (secAlive) "Active" else "Waiting"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (secAlive) InfinityColors.Success else InfinityColors.Warning
                        )
                    }
                }

                ConsoleSettingsSectionHeader(title = "Screens Found on This Device")
                if (uiState.topology.allDisplays.isEmpty()) {
                    Text("Checking connected screens...", color = InfinityColors.TextMuted)
                } else {
                    uiState.topology.allDisplays.forEachIndexed { idx, d ->
                        val isChosenSecondary = uiState.topology.secondaryDisplay?.id == d.id
                        val thorRole = classifyThorDisplay(d)
                        val title = "Screen ${d.id}: ${d.name}" +
                            (if (d.isDefault) " [MAIN]" else "") +
                            (if (isChosenSecondary) " [BOTTOM ACTIVE]" else "")
                        val spec = "${d.landscapeWidthPx}×${d.landscapeHeightPx} (${d.aspectLabel}) • ${d.refreshRateHz.toInt()}Hz • ${if (d.isOn) "ON" else "OFF"}"
                        val dispFocused = if (!d.isDefault) {
                            focusScope.item(
                                "disp_${d.id}", idx,
                                meta = FocusedSettingsItemMeta(
                                    key = "disp_${d.id}",
                                    title = title,
                                    description = "Press Confirm to lock the Bottom Companion onto Screen ${d.id}.",
                                    currentValue = thorRole.label,
                                    kind = SettingsControlKind.ACTION,
                                    confirmLabel = "Use Screen"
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

                ConsoleSettingsSectionHeader(title = "Bottom Screen Controls")
                val fAuto = focusScope.item(
                    "disp_auto_2nd", 1000,
                    meta = FocusedSettingsItemMeta(
                        key = "disp_auto_2nd",
                        title = "Pick Bottom Screen Automatically",
                        description = "Clears any manual screen choice so Infinity picks the right second screen for you automatically.",
                        currentValue = uiState.settings.preferredSecondaryDisplayId?.let { "Screen $it" } ?: "Auto",
                        kind = SettingsControlKind.ACTION,
                        confirmLabel = "Reset"
                    )
                ) { actions.onSetPreferredSecondaryDisplayId(null) }
                ConsoleActionRow(
                    title = "Pick Bottom Screen Automatically",
                    subtitle = "Clear any manual second-screen choice",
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
                        title = "Wake Up Bottom Screen",
                        description = "Reopens the companion screen on the bottom panel if it closed or fell asleep.",
                        currentValue = if (secAlive) "Active" else "Sleeping",
                        kind = SettingsControlKind.ACTION,
                        confirmLabel = "Reopen"
                    )
                ) { actions.onReopenSecondaryScreen() }
                ConsoleActionRow(
                    title = "Wake Up Bottom Screen",
                    subtitle = "Reopen the companion view on the bottom screen",
                    icon = Icons.Rounded.Refresh,
                    isFocused = fReopen,
                    actionBadgeLabel = "${glyphs.confirm} Reopen",
                    onClick = {
                        actions.onTouchInput()
                        actions.onReopenSecondaryScreen()
                    }
                )
            }

            SettingsSubcategory.ROMM_ACCOUNT,
            SettingsSubcategory.ROMM_TOKEN_AUTH -> {
                var serverUrl by remember(uiState.settings.rommServerUrl) {
                    mutableStateOf(uiState.settings.rommServerUrl)
                }
                val defaultAuthMode = if (subcategory == SettingsSubcategory.ROMM_TOKEN_AUTH) {
                    RommAuthMode.API_TOKEN
                } else {
                    uiState.settings.rommAuthMode
                }
                var authMode by remember(subcategory, uiState.settings.rommAuthMode) { mutableStateOf(defaultAuthMode) }
                var username by remember(uiState.settings.rommUsername) { mutableStateOf(uiState.settings.rommUsername) }
                var password by remember(uiState.settings.rommPassword) { mutableStateOf(uiState.settings.rommPassword) }
                var token by remember(uiState.settings.rommApiToken) { mutableStateOf(uiState.settings.rommApiToken) }
                val romm = uiState.rommState

                ConsoleSettingsSectionHeader(
                    title = if (subcategory == SettingsSubcategory.ROMM_TOKEN_AUTH) {
                        "RomM Sign-In Code"
                    } else {
                        "RomM Home Library Connection"
                    },
                    subtitle = if (romm.isConnected) "Connected as ${romm.user?.username ?: "User"} (${romm.serverUrl})" else "Not connected"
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
                            description = "Locked safely in your device's encrypted password vault.",
                            currentValue = if (password.isNotEmpty()) "Saved" else "Empty",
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
                            title = "Personal Access Code",
                            description = "Paste or type a RomM access code. Kept locked safely on your device.",
                            currentValue = if (token.isNotEmpty()) "Saved" else "Empty",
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
                        onDone = { actions.onConnectRomm(serverUrl, authMode, username, password, token) },
                        onTouchInput = actions.onTouchInput
                    )
                }

                val fConnect = focusScope.item(
                    "romm_connect", 60,
                    meta = FocusedSettingsItemMeta(
                        key = "romm_connect",
                        title = if (romm.isConnected) "Reconnect RomM Library" else "Connect to RomM Library",
                        description = if (serverUrl.isNotBlank()) {
                            "Signs into $serverUrl and loads your online game consoles."
                        } else {
                            "Enter your RomM web address (${UiTokens.RommUrlPlaceholder}) to connect."
                        },
                        currentValue = serverUrl.ifBlank { "Not set" },
                        kind = SettingsControlKind.ACTION,
                        confirmLabel = if (romm.isConnected) "Reconnect" else "Connect"
                    )
                ) { actions.onConnectRomm(serverUrl, authMode, username, password, token) }
                ConsoleActionRow(
                    title = if (romm.isConnected) "Reconnect RomM Library" else "Connect to RomM Library",
                    subtitle = serverUrl.ifBlank { "Enter your RomM web address above" },
                    icon = Icons.Rounded.AccountCircle,
                    isFocused = fConnect,
                    actionBadgeLabel = "${glyphs.confirm} ${if (romm.isConnected) "Reconnect" else "Connect"}",
                    onClick = {
                        actions.onTouchInput()
                        actions.onConnectRomm(serverUrl, authMode, username, password, token)
                    }
                )

                if (romm.isConnected) {
                    val confirmDisconnect = {
                        onRequestConfirm(
                            SettingsConfirmRequest(
                                title = "Sign Out of RomM",
                                message = "Sign out of ${romm.serverUrl.ifBlank { "your RomM library" }} and forget your active login?",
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
                            currentValue = "Connected",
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
                        description = "Your RetroAchievements.org account name.",
                        currentValue = raUser.ifBlank { "Empty" },
                        kind = SettingsControlKind.TEXT_FIELD,
                        confirmLabel = "Keyboard",
                        hint = "Your RetroAchievements username",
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
                        title = "Personal Sign-In Key",
                        description = "Kept locked safely on your device and never included in backups.",
                        currentValue = if (raKey.isNotEmpty()) "Saved" else "Empty",
                        kind = SettingsControlKind.TEXT_FIELD,
                        confirmLabel = "Keyboard",
                        hint = "Found at RetroAchievements.org under Settings -> Keys",
                        fieldId = "settings_ra_key"
                    )
                ) { actions.onBeginTextEdit("settings_ra_key") }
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
                    placeholder = "Paste personal sign-in key",
                    onDone = { actions.onLoginRa(raUser, raKey) },
                    onTouchInput = actions.onTouchInput
                )

                val fLogin = focusScope.item(
                    "ra_login", 30,
                    meta = FocusedSettingsItemMeta(
                        key = "ra_login",
                        title = if (ra.isLoggedIn) "Refresh RetroAchievements" else "Sign In",
                        description = "Signs in and updates your trophy progress and Want to Play list.",
                        currentValue = raUser.ifBlank { "Sign In" },
                        kind = SettingsControlKind.ACTION,
                        confirmLabel = if (ra.isLoggedIn) "Refresh" else "Sign In"
                    )
                ) { actions.onLoginRa(raUser, raKey) }
                ConsoleActionRow(
                    title = if (ra.isLoggedIn) "Refresh Account" else "Sign In",
                    subtitle = if (ra.isLoggedIn) "Update your points, trophies, and play list" else "Connect to RetroAchievements.org",
                    icon = Icons.Rounded.AccountCircle,
                    isFocused = fLogin,
                    actionBadgeLabel = "${glyphs.confirm} ${if (ra.isLoggedIn) "Refresh" else "Sign In"}",
                    onClick = {
                        actions.onTouchInput()
                        actions.onLoginRa(raUser, raKey)
                    }
                )

                if (ra.isLoggedIn) {
                    val confirmLogout = {
                        onRequestConfirm(
                            SettingsConfirmRequest(
                                title = "Sign Out of RetroAchievements",
                                message = "Sign out of \"${ra.username}\" and remove your saved sign-in key?",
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
                            description = "Disconnects your RetroAchievements account.",
                            currentValue = ra.username,
                            kind = SettingsControlKind.ACTION,
                            confirmLabel = "Sign Out"
                        )
                    ) { confirmLogout() }
                    ConsoleActionRow(
                        title = "Sign Out",
                        subtitle = "Forget saved RetroAchievements login",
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

                ConsoleSettingsSectionHeader(
                    title = "Optional Artwork Accounts",
                    subtitle = "Basic box art works automatically. Add SteamGridDB or ScreenScraper for wide banners and game summaries."
                )

                val fSgdb = focusScope.item(
                    "scraper_sgdb_field", 10,
                    meta = FocusedSettingsItemMeta(
                        key = "scraper_sgdb_field",
                        title = "SteamGridDB Key (optional)",
                        description = "Unlocks wide background banners and clear game logos.",
                        currentValue = if (sgdbKey.isNotEmpty()) "Saved" else "Not set",
                        kind = SettingsControlKind.TEXT_FIELD,
                        confirmLabel = "Keyboard",
                        hint = "Find yours at SteamGridDB.com under Preferences",
                        fieldId = "settings_sgdb_key"
                    )
                ) { actions.onBeginTextEdit("settings_sgdb_key") }
                ControllerTextFieldRow(
                    fieldId = "settings_sgdb_key",
                    label = "SteamGridDB Key (optional)",
                    value = sgdbKey,
                    onValueChange = { sgdbKey = it },
                    activeTextEditId = coord.activeTextEditId,
                    onBeginEdit = actions.onBeginTextEdit,
                    onEndEdit = actions.onEndTextEdit,
                    isFocused = fSgdb,
                    buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                    isPassword = true,
                    placeholder = "Optional key",
                    onTouchInput = actions.onTouchInput
                )

                val fSsUser = focusScope.item(
                    "scraper_ss_user_field", 20,
                    meta = FocusedSettingsItemMeta(
                        key = "scraper_ss_user_field",
                        title = "ScreenScraper Username (optional)",
                        description = "Adds game descriptions, release years, and creators from ScreenScraper.fr.",
                        currentValue = ssUser.ifBlank { "Not set" },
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
                        description = "Locked safely in your device's password vault.",
                        currentValue = if (ssPass.isNotEmpty()) "Saved" else "Not set",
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
                        title = "Save Artwork Logins",
                        description = "Locks and saves your SteamGridDB and ScreenScraper details.",
                        currentValue = "Locked Safely",
                        kind = SettingsControlKind.ACTION,
                        confirmLabel = "Save"
                    )
                ) { actions.onSaveScraperCredentials(sgdbKey, ssUser, ssPass) }
                ConsoleActionRow(
                    title = "Save Logins",
                    subtitle = "Save SteamGridDB & ScreenScraper details safely",
                    icon = Icons.Rounded.Save,
                    isFocused = fSaveCred,
                    actionBadgeLabel = "${glyphs.confirm} Save",
                    onClick = {
                        actions.onTouchInput()
                        actions.onSaveScraperCredentials(sgdbKey, ssUser, ssPass)
                    }
                )
            }

            SettingsSubcategory.STEAMGRIDDB_SCRAPER -> {
                var sgdbKey by remember(uiState.settings.steamGridDbApiKey) {
                    mutableStateOf(uiState.settings.steamGridDbApiKey)
                }
                val ssUser = uiState.settings.screenScraperUser
                val ssPass = uiState.settings.screenScraperPassword

                ConsoleSettingsSectionHeader(
                    title = "SteamGridDB High-Res Artwork",
                    subtitle = if (sgdbKey.isNotBlank()) "Key saved — wide banners and clear game logos are turned on" else "Optional free key for wide background banners and clear logos"
                )

                val fSgdb = focusScope.item(
                    "sgdb_only_key_field", 10,
                    meta = FocusedSettingsItemMeta(
                        key = "sgdb_only_key_field",
                        title = "SteamGridDB Key",
                        description = "Unlocks wide background banners, tall box covers, and clear game logos alongside standard box art.",
                        currentValue = if (sgdbKey.isNotEmpty()) "Saved" else "Not set",
                        kind = SettingsControlKind.TEXT_FIELD,
                        confirmLabel = "Keyboard",
                        hint = "Find yours at SteamGridDB.com under Preferences",
                        fieldId = "settings_sgdb_dedicated_key"
                    )
                ) { actions.onBeginTextEdit("settings_sgdb_dedicated_key") }
                ControllerTextFieldRow(
                    fieldId = "settings_sgdb_dedicated_key",
                    label = "SteamGridDB Key",
                    value = sgdbKey,
                    onValueChange = { sgdbKey = it },
                    activeTextEditId = coord.activeTextEditId,
                    onBeginEdit = actions.onBeginTextEdit,
                    onEndEdit = actions.onEndTextEdit,
                    isFocused = fSgdb,
                    buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                    isPassword = true,
                    placeholder = "Paste SteamGridDB key",
                    onDone = { actions.onSaveScraperCredentials(sgdbKey, ssUser, ssPass) },
                    onTouchInput = actions.onTouchInput
                )

                val fSaveSgdb = focusScope.item(
                    "sgdb_only_save", 20,
                    meta = FocusedSettingsItemMeta(
                        key = "sgdb_only_save",
                        title = "Save SteamGridDB Key",
                        description = "Locks and saves your SteamGridDB key on your device.",
                        currentValue = if (sgdbKey.isNotBlank()) "Saved Safely" else "Cleared",
                        kind = SettingsControlKind.ACTION,
                        confirmLabel = "Save"
                    )
                ) { actions.onSaveScraperCredentials(sgdbKey, ssUser, ssPass) }
                ConsoleActionRow(
                    title = "Save SteamGridDB Key",
                    subtitle = "Save and lock key on this device",
                    valueBadge = if (sgdbKey.isNotBlank()) "Saved" else "Optional",
                    icon = Icons.Rounded.Save,
                    isFocused = fSaveSgdb,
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


