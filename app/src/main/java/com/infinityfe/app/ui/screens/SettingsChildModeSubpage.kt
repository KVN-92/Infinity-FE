package com.infinityfe.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAlarm
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.automirrored.rounded.PlaylistAddCheck
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.prefs.CHILD_PROFILE_COLOR_SWATCHES
import com.infinityfe.app.data.prefs.ChildProfileConfig
import com.infinityfe.app.data.prefs.ChildProfileIcon
import com.infinityfe.app.data.prefs.KidOsWorld
import com.infinityfe.app.data.prefs.MAX_CHILD_PROFILES
import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.session.ChildActivityStatsStore
import com.infinityfe.app.ui.components.ConsoleActionRow
import com.infinityfe.app.ui.components.ConsoleFocusRowShell
import com.infinityfe.app.ui.components.ConsoleScrollIndicatorsBox
import com.infinityfe.app.ui.components.ConsoleSettingsSectionHeader
import com.infinityfe.app.ui.components.ConsoleStepperRow
import com.infinityfe.app.ui.components.ConsoleToggleRow
import com.infinityfe.app.ui.components.ControllerTextFieldRow
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.components.ShoulderBumperStepCap
import com.infinityfe.app.ui.input.ControllerFeedback
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.theme.neonAmbientBackdrop
import com.infinityfe.app.ui.viewmodel.ChildAllowlistCountsSummary
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChildAndGuestModeSubpage(
    uiState: InfinityUiState,
    actions: SettingsActions,
    isActivePane: Boolean,
    modalOverlayActive: Boolean,
    modifier: Modifier = Modifier,
    onRequestConfirm: (SettingsConfirmRequest) -> Unit = {}
) {
    val coord = uiState.coordinator
    val view = LocalView.current
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER
    val glyphs = buttonGlyphsFor(uiState.settings.resolvedGlyphGeneration)
    val profiles = uiState.settings.childProfiles
    val selectedTab = coord.selectedChildSettingsTabIndex.coerceIn(0, (profiles.size - 1).coerceAtLeast(0))
    val activeProfile = profiles.getOrElse(selectedTab) {
        ChildProfileConfig(index = selectedTab, name = "Child ${selectedTab + 1}")
    }
    val profileAccent = DynamicPaletteExtractor.parseColorSafe(
        activeProfile.accentHex,
        Color(0xFF38BDF8)
    )

    val registry = remember { SettingsDetailFocusRegistry() }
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

    // Handle fallback settingsJumpNonce in case jumpSettingsDetail was triggered externally
    var handledJumpNonce by remember { mutableIntStateOf(coord.settingsJumpNonce) }
    LaunchedEffect(coord.settingsJumpNonce) {
        if (coord.settingsJumpNonce > handledJumpNonce) {
            handledJumpNonce = coord.settingsJumpNonce
            val moved = actions.onStepChildSettingsTabClamped(coord.settingsJumpDelta)
            if (!moved) {
                ControllerFeedback.dispatchBoundaryBump(
                    view = view,
                    hapticsEnabled = uiState.settings.hapticFeedbackEnabled,
                    audioTickEnabled = uiState.settings.uiSoundVolume > 0.005f
                )
            }
        }
    }

    val scrollState = rememberScrollState()

    ConsoleScrollIndicatorsBox(
        scrollState = scrollState,
        modifier = modifier
            .fillMaxSize()
            .neonAmbientBackdrop(profileAccent)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(
                    horizontal = UiTokens.SettingsListHorizontalPadding,
                    vertical = UiTokens.SettingsListVerticalPadding
                ),
            verticalArrangement = Arrangement.spacedBy(UiTokens.SettingsItemSpacing)
        ) {
            // ── 1. Global Parental Handoff, PIN, Midnight Reset & Guest Mode Lock ─────────
            ConsoleSettingsSectionHeader(
                title = "Child Mode & Guest Lock Hub",
                subtitle = "Switch into the kid-friendly Console OS, set your 4-digit Parent PIN, or lock edits for guests"
            )

            val fChildHandoff = focusScope.item(
                key = "child_handoff",
                order = 10,
                meta = FocusedSettingsItemMeta(
                    key = "child_handoff",
                    title = "Hand Off Device to Child Mode",
                    description = "Choose Child 1, 2, or 3 and transform Infinity FE into their cheerful Kid OS World with approved games & apps only.",
                    currentValue = if (uiState.settings.hasParentPin) "PIN Ready" else "Setup PIN First",
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Hand Off"
                )
            ) { actions.onOpenChildModeHandoff() }
            ConsoleActionRow(
                title = "Hand Off Device to Child Mode",
                subtitle = "Launch Child 1–3 into their Kid OS World with approved games, apps & timer",
                valueBadge = if (uiState.settings.hasParentPin) "Ready" else "Set PIN",
                icon = Icons.Rounded.ChildCare,
                isFocused = fChildHandoff,
                actionBadgeLabel = "${glyphs.confirm} Start",
                onClick = {
                    actions.onTouchInput()
                    actions.onOpenChildModeHandoff()
                },
                modifier = Modifier.testTag("settings_child_mode_handoff_btn")
            )

            val fChangePin = focusScope.item(
                key = "child_set_pin",
                order = 15,
                meta = FocusedSettingsItemMeta(
                    key = "child_set_pin",
                    title = if (uiState.settings.hasParentPin) "Change 4-Digit Parent PIN" else "Set 4-Digit Parent PIN",
                    description = "Salted SHA-256 PIN stored in Infinity's AES-256-GCM vault. Editing settings here stays open freely while you are in Parent Mode.",
                    currentValue = if (uiState.settings.hasParentPin) "PIN Configured" else "Not Set",
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = if (uiState.settings.hasParentPin) "Change PIN" else "Set PIN"
                )
            ) { actions.onOpenChangeParentPin() }
            ConsoleActionRow(
                title = if (uiState.settings.hasParentPin) "Change 4-Digit Parent PIN" else "Set 4-Digit Parent PIN",
                subtitle = "Required to exit Child Mode or unlock Bedtime Star bonus time",
                valueBadge = if (uiState.settings.hasParentPin) "PIN Set" else "No PIN",
                icon = Icons.Rounded.Lock,
                isFocused = fChangePin,
                actionBadgeLabel = "${glyphs.confirm} PIN",
                onClick = {
                    actions.onTouchInput()
                    actions.onOpenChangeParentPin()
                },
                modifier = Modifier.testTag("settings_parent_pin_btn")
            )

            val autoMidnight = uiState.settings.childAutoMidnightResetEnabled
            val fMidnight = focusScope.item(
                key = "child_auto_midnight",
                order = 20,
                meta = FocusedSettingsItemMeta(
                    key = "child_auto_midnight",
                    title = "Auto-Reset Daily Screen Time at Midnight",
                    description = "Automatically refills each child's daily screen-time allowance at midnight on each new calendar day.",
                    currentValue = if (autoMidnight) "On" else "Off",
                    kind = SettingsControlKind.TOGGLE,
                    confirmLabel = "Toggle"
                )
            ) { actions.onSetChildAutoMidnightResetEnabled(!autoMidnight) }
            ConsoleToggleRow(
                title = "Auto-Reset Daily Screen Time at Midnight",
                subtitle = "Refills each child's daily play timer automatically every new morning",
                checked = autoMidnight,
                onCheckedChange = {
                    actions.onTouchInput()
                    actions.onSetChildAutoMidnightResetEnabled(it)
                },
                isFocused = fMidnight,
                confirmGlyph = glyphs.confirm,
                modifier = Modifier.testTag("settings_child_auto_midnight_toggle")
            )

            val guestLocked = uiState.settings.guestModeLocked
            val fGuestLock = focusScope.item(
                key = "guest_mode_lock",
                order = 25,
                meta = FocusedSettingsItemMeta(
                    key = "guest_mode_lock",
                    title = "Guest Mode Edit Lock",
                    description = "Keeps your full library playable for friends while hiding ROM deletion, metadata edits, and destructive resets (4-button chord: L1 + R1 + Select + Start).",
                    currentValue = if (guestLocked) "Locked" else "Unlocked",
                    kind = SettingsControlKind.TOGGLE,
                    confirmLabel = "Toggle"
                )
            ) { actions.onSetGuestModeLocked(!guestLocked) }
            ConsoleToggleRow(
                title = "Guest Mode Edit Lock",
                subtitle = "Hide destructive menus for friends (Chord toggle: L1 + R1 + Select + Start)",
                checked = guestLocked,
                onCheckedChange = {
                    actions.onTouchInput()
                    actions.onSetGuestModeLocked(it)
                },
                isFocused = fGuestLock,
                confirmGlyph = glyphs.confirm,
                modifier = Modifier.testTag("settings_guest_mode_toggle")
            )

            // Family All-Kids Summary Card
            FamilyKidsOverviewCard(
                profiles = profiles,
                ledger = uiState.childActivityLedger
            )

            // ── 2. Top Profile Switcher Strip ([LB] Child 1 | Child 2 | Child 3 [RB]) ─────
            ConsoleSettingsSectionHeader(
                title = "Child Profiles (${glyphs.leftBumper} / ${glyphs.rightBumper} Switch Tabs)",
                subtitle = "Personalize look, Kid OS World, approved content, daily limits, and view isolated stats per child"
            )

            val stepTabClamped: (Int) -> Unit = { delta ->
                val moved = actions.onStepChildSettingsTabClamped(delta)
                if (!moved) {
                    ControllerFeedback.dispatchBoundaryBump(
                        view = view,
                        hapticsEnabled = uiState.settings.hapticFeedbackEnabled,
                        audioTickEnabled = uiState.settings.uiSoundVolume > 0.005f
                    )
                }
            }
            val fTabs = focusScope.item(
                key = "child_profile_tabs",
                order = 30,
                meta = FocusedSettingsItemMeta(
                    key = "child_profile_tabs",
                    title = "Active Child Profile Tab: ${activeProfile.name}",
                    description = "Use ${glyphs.leftBumper}/${glyphs.rightBumper} or D-pad Left/Right to switch between Child 1, Child 2, and Child 3.",
                    currentValue = "${activeProfile.name} (${activeProfile.resolvedKidWorld.displayLabel})",
                    kind = SettingsControlKind.STEPPER,
                    confirmLabel = "Next Child"
                ),
                onStep = stepTabClamped
            ) {
                actions.onSelectChildSettingsTab((selectedTab + 1) % MAX_CHILD_PROFILES)
            }

            ConsoleFocusRowShell(
                isFocused = fTabs,
                accent = profileAccent,
                onClick = {
                    actions.onTouchInput()
                    actions.onSelectChildSettingsTab((selectedTab + 1) % MAX_CHILD_PROFILES)
                },
                modifier = Modifier.testTag("child_profile_tabs_strip")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ShoulderBumperStepCap(
                        isLeft = true,
                        canStep = selectedTab > 0,
                        accent = profileAccent,
                        onStep = {
                            actions.onTouchInput()
                            stepTabClamped(-1)
                        },
                        testTag = "child_profile_tab_lb"
                    )
                    profiles.forEachIndexed { idx, child ->
                        val isSelected = idx == selectedTab
                        val tabAccent = DynamicPaletteExtractor.parseColorSafe(
                            child.accentHex,
                            Color(0xFF38BDF8)
                        )
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) tabAccent.copy(alpha = 0.24f)
                                    else InfinityColors.SurfaceElevated.copy(alpha = 0.55f)
                                )
                                .border(
                                    width = if (isSelected) 1.6.dp else 1.dp,
                                    color = if (isSelected) tabAccent else InfinityColors.BorderSubtle,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    actions.onTouchInput()
                                    actions.onSelectChildSettingsTab(idx)
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("child_profile_tab_$idx"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = childProfileIconVector(child.resolvedIcon),
                                contentDescription = null,
                                tint = if (isSelected) tabAccent else InfinityColors.TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = child.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isSelected) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = child.resolvedKidWorld.shortLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) tabAccent else InfinityColors.TextMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    ShoulderBumperStepCap(
                        isLeft = false,
                        canStep = selectedTab < profiles.lastIndex,
                        accent = profileAccent,
                        onStep = {
                            actions.onTouchInput()
                            stepTabClamped(1)
                        },
                        testTag = "child_profile_tab_rb"
                    )
                }
            }

            // ── 3. Per-Child Personalization & Kid OS World ───────────────────────────────
            var nameDraft by remember(selectedTab, activeProfile.name) {
                mutableStateOf(activeProfile.name)
            }
            val nameFieldId = "settings_child_profile_name_$selectedTab"
            val fName = focusScope.item(
                key = "child_profile_name_$selectedTab",
                order = 40,
                meta = FocusedSettingsItemMeta(
                    key = "child_profile_name_$selectedTab",
                    title = "${activeProfile.name} Display Name",
                    description = "Displayed in the Kid OS greeting header, handoff sheet, and Bedtime Star break screen.",
                    currentValue = nameDraft,
                    kind = SettingsControlKind.TEXT_FIELD,
                    confirmLabel = "Rename",
                    fieldId = nameFieldId
                )
            ) { actions.onBeginTextEdit(nameFieldId) }
            ControllerTextFieldRow(
                fieldId = nameFieldId,
                label = "Child ${selectedTab + 1} Display Name",
                value = nameDraft,
                onValueChange = { next ->
                    nameDraft = next
                    val trimmed = next.trim().take(24)
                    if (trimmed.isNotEmpty()) {
                        actions.onUpdateChildProfileConfig(selectedTab, activeProfile.copy(name = trimmed))
                    }
                },
                placeholder = "Child ${selectedTab + 1}",
                activeTextEditId = coord.activeTextEditId,
                onBeginEdit = actions.onBeginTextEdit,
                onEndEdit = actions.onEndTextEdit,
                isFocused = fName,
                accent = profileAccent,
                buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                onTouchInput = actions.onTouchInput,
                modifier = Modifier.testTag("settings_child_name_input_$selectedTab")
            )

            // Kid Icon Badge Picker
            val allIcons = ChildProfileIcon.entries
            val currentIcon = activeProfile.resolvedIcon
            val stepIcon: (Int) -> Unit = { delta ->
                val nextIcon = allIcons[(allIcons.indexOf(currentIcon) + delta).mod(allIcons.size)]
                actions.onUpdateChildProfileConfig(selectedTab, activeProfile.copy(iconKey = nextIcon.name))
            }
            val fIcon = focusScope.item(
                key = "child_profile_icon_$selectedTab",
                order = 45,
                meta = FocusedSettingsItemMeta(
                    key = "child_profile_icon_$selectedTab",
                    title = "Kid Avatar Icon Badge",
                    description = "Pick ${activeProfile.name}'s signature avatar badge shown in the top greeting bar and profile switcher.",
                    currentValue = currentIcon.displayLabel,
                    kind = SettingsControlKind.STEPPER,
                    confirmLabel = "Cycle Icon"
                ),
                onStep = stepIcon
            ) { stepIcon(1) }
            ConsoleFocusRowShell(
                isFocused = fIcon,
                accent = profileAccent,
                onClick = {
                    actions.onTouchInput()
                    stepIcon(1)
                },
                modifier = Modifier.testTag("settings_child_icon_row_$selectedTab")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = UiTokens.SettingsItemHorizontalPadding, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Kid Avatar Icon Badge",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = InfinityColors.TextPrimary
                        )
                        Text(
                            text = currentIcon.displayLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = profileAccent
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        allIcons.forEach { candidate ->
                            val chosen = candidate == currentIcon
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (chosen) profileAccent.copy(alpha = 0.25f)
                                        else InfinityColors.SurfaceElevated
                                    )
                                    .border(
                                        width = if (chosen) 1.6.dp else 1.dp,
                                        color = if (chosen) profileAccent else InfinityColors.BorderSubtle,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        actions.onTouchInput()
                                        actions.onUpdateChildProfileConfig(
                                            selectedTab,
                                            activeProfile.copy(iconKey = candidate.name)
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = childProfileIconVector(candidate),
                                    contentDescription = candidate.displayLabel,
                                    tint = if (chosen) profileAccent else InfinityColors.TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Accent Color Swatch Picker
            val currentSwatchIdx = CHILD_PROFILE_COLOR_SWATCHES.indexOfFirst { (hex, _) ->
                hex.equals(activeProfile.accentHex, ignoreCase = true)
            }.let { if (it >= 0) it else 0 }
            val currentSwatchName = CHILD_PROFILE_COLOR_SWATCHES[currentSwatchIdx].second
            val stepColor: (Int) -> Unit = { delta ->
                val nextPair = CHILD_PROFILE_COLOR_SWATCHES[
                    (currentSwatchIdx + delta).mod(CHILD_PROFILE_COLOR_SWATCHES.size)
                ]
                actions.onUpdateChildProfileConfig(selectedTab, activeProfile.copy(accentHex = nextPair.first))
            }
            val fColor = focusScope.item(
                key = "child_profile_color_$selectedTab",
                order = 50,
                meta = FocusedSettingsItemMeta(
                    key = "child_profile_color_$selectedTab",
                    title = "Profile Accent Color",
                    description = "Sets ${activeProfile.name}'s glowing card borders, time bar, and playtime chart color.",
                    currentValue = currentSwatchName,
                    kind = SettingsControlKind.STEPPER,
                    confirmLabel = "Next Color"
                ),
                onStep = stepColor
            ) { stepColor(1) }
            ConsoleFocusRowShell(
                isFocused = fColor,
                accent = profileAccent,
                onClick = {
                    actions.onTouchInput()
                    stepColor(1)
                },
                modifier = Modifier.testTag("settings_child_color_row_$selectedTab")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = UiTokens.SettingsItemHorizontalPadding, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Profile Accent Color",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = InfinityColors.TextPrimary
                        )
                        Text(
                            text = currentSwatchName,
                            style = MaterialTheme.typography.bodySmall,
                            color = profileAccent
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CHILD_PROFILE_COLOR_SWATCHES.forEach { (hex, label) ->
                            val swatchColor = DynamicPaletteExtractor.parseColorSafe(hex, profileAccent)
                            val chosen = hex.equals(activeProfile.accentHex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        width = if (chosen) 2.2.dp else 1.dp,
                                        color = if (chosen) Color.White else Color.Black.copy(alpha = 0.4f),
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        actions.onTouchInput()
                                        actions.onUpdateChildProfileConfig(
                                            selectedTab,
                                            activeProfile.copy(accentHex = hex)
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (chosen) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = label,
                                        tint = Color(0xFF060913),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Kid OS Visual World Selector
            val allWorlds = KidOsWorld.entries
            val currentWorld = activeProfile.resolvedKidWorld
            val stepWorld: (Int) -> Unit = { delta ->
                val nextWorld = allWorlds[(allWorlds.indexOf(currentWorld) + delta).mod(allWorlds.size)]
                actions.onUpdateChildProfileConfig(selectedTab, activeProfile.copy(kidWorldKey = nextWorld.name))
            }
            val fWorld = focusScope.item(
                key = "child_profile_world_$selectedTab",
                order = 55,
                meta = FocusedSettingsItemMeta(
                    key = "child_profile_world_$selectedTab",
                    title = "Kid OS Visual World",
                    description = currentWorld.subtitle,
                    currentValue = currentWorld.displayLabel,
                    kind = SettingsControlKind.STEPPER,
                    confirmLabel = "Switch World"
                ),
                onStep = stepWorld
            ) { stepWorld(1) }
            ConsoleFocusRowShell(
                isFocused = fWorld,
                accent = profileAccent,
                onClick = {
                    actions.onTouchInput()
                    stepWorld(1)
                },
                modifier = Modifier.testTag("settings_child_world_row_$selectedTab")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = UiTokens.SettingsItemHorizontalPadding, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Kid OS Visual World",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = InfinityColors.TextPrimary
                            )
                            Text(
                                text = currentWorld.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = InfinityColors.TextSecondary
                            )
                        }
                        InfinityPillBadge(
                            text = currentWorld.displayLabel,
                            accent = DynamicPaletteExtractor.parseColorSafe(currentWorld.primaryHex, profileAccent),
                            filled = true
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        allWorlds.forEach { world ->
                            val worldColor = DynamicPaletteExtractor.parseColorSafe(world.primaryHex, profileAccent)
                            val chosen = world == currentWorld
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(
                                        if (chosen) worldColor.copy(alpha = 0.24f)
                                        else InfinityColors.SurfaceElevated
                                    )
                                    .border(
                                        width = if (chosen) 1.5.dp else 1.dp,
                                        color = if (chosen) worldColor else InfinityColors.BorderSubtle,
                                        shape = RoundedCornerShape(9.dp)
                                    )
                                    .clickable {
                                        actions.onTouchInput()
                                        actions.onUpdateChildProfileConfig(
                                            selectedTab,
                                            activeProfile.copy(kidWorldKey = world.name)
                                        )
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = world.displayLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium,
                                    color = if (chosen) worldColor else InfinityColors.TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // ── 4. Approved Content Summary -> Full Checklist Modal ───────────────────────
            val counts = uiState.childAllowlistSummaries.getOrElse(selectedTab) {
                ChildAllowlistCountsSummary(profileIndex = selectedTab)
            }
            val allowlistSummaryText = "${counts.consolesCount} Consoles • ${counts.collectionsCount} Lists • " +
                "${counts.individualGamesCount} Games • ${counts.androidAppsCount} Apps"
            val playableBadge = "${counts.totalPlayableGamesCount} Games • ${counts.androidAppsCount} Apps"
            val fAllowlist = focusScope.item(
                key = "child_profile_allowlist_$selectedTab",
                order = 60,
                meta = FocusedSettingsItemMeta(
                    key = "child_profile_allowlist_$selectedTab",
                    title = "${activeProfile.name}'s Approved Games, Consoles & Apps",
                    description = "Opens the batch checklist pre-selected to ${activeProfile.name}. Currently: $allowlistSummaryText.",
                    currentValue = playableBadge,
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Edit Checklist"
                )
            ) { actions.onOpenChildBatchAllowlistForProfile(selectedTab) }
            ConsoleActionRow(
                title = "Approved Games, Consoles & Apps",
                subtitle = allowlistSummaryText,
                valueBadge = playableBadge,
                icon = Icons.AutoMirrored.Rounded.PlaylistAddCheck,
                isFocused = fAllowlist,
                actionBadgeLabel = "${glyphs.confirm} Checklist",
                onClick = {
                    actions.onTouchInput()
                    actions.onOpenChildBatchAllowlistForProfile(selectedTab)
                },
                modifier = Modifier.testTag("settings_child_allowlist_btn_$selectedTab")
            )

            // ── 5. Daily Screen-Time Limit, Reset Now & +15m Bonus ────────────────────────
            ConsoleSettingsSectionHeader(
                title = "${activeProfile.name}'s Screen Time & Safety Controls",
                subtitle = "Daily play allowance, instant top-ups, safe volume ceiling, brightness lock & night dim"
            )

            val limitPresets = listOf(0, 15, 30, 45, 60, 90, 120)
            val curLimitIdx = limitPresets.indexOf(activeProfile.playtimeLimitMinutes).let {
                if (it >= 0) it else limitPresets.indices.minByOrNull { i ->
                    abs(limitPresets[i] - activeProfile.playtimeLimitMinutes)
                } ?: 0
            }
            val limitLabel = if (activeProfile.playtimeLimitMinutes <= 0) {
                "Unlimited"
            } else {
                "${activeProfile.playtimeLimitMinutes} min / day"
            }
            val stepLimit: (Int) -> Unit = { delta ->
                val nextMins = limitPresets[(curLimitIdx + delta).mod(limitPresets.size)]
                actions.onUpdateChildProfileConfig(
                    selectedTab,
                    activeProfile.copy(
                        playtimeLimitMinutes = nextMins,
                        remainingSeconds = nextMins * 60L
                    )
                )
            }
            val fLimit = focusScope.item(
                key = "child_profile_limit_$selectedTab",
                order = 65,
                meta = FocusedSettingsItemMeta(
                    key = "child_profile_limit_$selectedTab",
                    title = "Daily Screen-Time Limit",
                    description = "Shows a 5-minute heads-up, a 60-second save grace alert, then transitions gently to the Bedtime Star screen.",
                    currentValue = limitLabel,
                    kind = SettingsControlKind.STEPPER,
                    confirmLabel = "Cycle"
                ),
                onStep = stepLimit
            ) { stepLimit(1) }
            ConsoleStepperRow(
                title = "Daily Screen-Time Limit",
                subtitle = "5m warning + 60s save grace before gentle Bedtime Star break screen",
                currentValue = limitLabel,
                isFocused = fLimit,
                onStep = { delta ->
                    actions.onTouchInput()
                    stepLimit(delta)
                },
                modifier = Modifier.testTag("settings_child_limit_stepper_$selectedTab")
            )

            val remainingBadge = if (activeProfile.hasPlaytimeLimit) {
                "${ChildActivityStatsStore.formatChildDuration(activeProfile.remainingSeconds)} left"
            } else {
                "Unlimited"
            }
            val fResetNow = focusScope.item(
                key = "child_profile_reset_now_$selectedTab",
                order = 70,
                meta = FocusedSettingsItemMeta(
                    key = "child_profile_reset_now_$selectedTab",
                    title = "Reset Remaining Time Now",
                    description = "Refills ${activeProfile.name}'s remaining time back to their full daily allowance immediately.",
                    currentValue = remainingBadge,
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Reset Now"
                )
            ) { actions.onResetChildProfileTimeNow(selectedTab) }
            ConsoleActionRow(
                title = "Reset Remaining Time Now",
                subtitle = "Refill ${activeProfile.name}'s timer back to full allowance for today",
                valueBadge = remainingBadge,
                icon = Icons.Rounded.RestartAlt,
                isFocused = fResetNow,
                actionBadgeLabel = "${glyphs.confirm} Refill",
                onClick = {
                    actions.onTouchInput()
                    actions.onResetChildProfileTimeNow(selectedTab)
                },
                modifier = Modifier.testTag("settings_child_reset_time_btn_$selectedTab")
            )

            val fBonus15 = focusScope.item(
                key = "child_profile_bonus_15_$selectedTab",
                order = 75,
                meta = FocusedSettingsItemMeta(
                    key = "child_profile_bonus_15_$selectedTab",
                    title = "Grant +15 Minutes Bonus Time",
                    description = "Adds 15 extra minutes on top of ${activeProfile.name}'s current remaining time for today.",
                    currentValue = remainingBadge,
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "+15 Min"
                )
            ) { actions.onAddChildProfileBonusMinutes(selectedTab, 15) }
            ConsoleActionRow(
                title = "Grant +15 Minutes Bonus Time",
                subtitle = "One-tap +15m screen-time top-up for ${activeProfile.name} right now",
                valueBadge = "+15m",
                icon = Icons.Rounded.AddAlarm,
                isFocused = fBonus15,
                actionBadgeLabel = "${glyphs.confirm} +15m",
                onClick = {
                    actions.onTouchInput()
                    actions.onAddChildProfileBonusMinutes(selectedTab, 15)
                },
                modifier = Modifier.testTag("settings_child_bonus_15_btn_$selectedTab")
            )

            // ── 6. Extra Kid-Safe Hardware Controls ───────────────────────────────────────
            val volumePresets = listOf(100, 85, 75, 65, 50)
            val effectiveCap = if (activeProfile.hasVolumeCap) activeProfile.maxVolumePercent else 100
            val curVolIdx = volumePresets.indices.minByOrNull { i ->
                abs(volumePresets[i] - effectiveCap)
            } ?: 0
            val capLabel = if (effectiveCap >= 100) "Uncapped (100%)" else "Max $effectiveCap%"
            val stepCap: (Int) -> Unit = { delta ->
                val nextCap = volumePresets[(curVolIdx + delta).mod(volumePresets.size)]
                actions.onUpdateChildProfileConfig(selectedTab, activeProfile.copy(maxVolumePercent = nextCap))
            }
            val fVolCap = focusScope.item(
                key = "child_profile_safe_vol_$selectedTab",
                order = 80,
                meta = FocusedSettingsItemMeta(
                    key = "child_profile_safe_vol_$selectedTab",
                    title = "Safe Volume Cap",
                    description = "Clamps maximum speaker and headphone media loudness while ${activeProfile.name} is playing.",
                    currentValue = capLabel,
                    kind = SettingsControlKind.STEPPER,
                    confirmLabel = "Cycle"
                ),
                onStep = stepCap
            ) { stepCap(1) }
            ConsoleStepperRow(
                title = "Safe Volume Cap",
                subtitle = "Protect young ears by capping maximum speaker & headphone volume",
                currentValue = capLabel,
                isFocused = fVolCap,
                onStep = { delta ->
                    actions.onTouchInput()
                    stepCap(delta)
                },
                modifier = Modifier.testTag("settings_child_safe_vol_stepper_$selectedTab")
            )

            val lockBrightness = activeProfile.lockBrightnessSlider
            val fLockBright = focusScope.item(
                key = "child_profile_lock_brightness_$selectedTab",
                order = 85,
                meta = FocusedSettingsItemMeta(
                    key = "child_profile_lock_brightness_$selectedTab",
                    title = "Lock Brightness Slider in Child Mode",
                    description = "Locks the Bottom Kid Deck and In-Game Companion brightness sliders so kids cannot crank screen brightness.",
                    currentValue = if (lockBrightness) "Locked" else "Adjustable",
                    kind = SettingsControlKind.TOGGLE,
                    confirmLabel = "Toggle"
                )
            ) {
                actions.onUpdateChildProfileConfig(
                    selectedTab,
                    activeProfile.copy(lockBrightnessSlider = !lockBrightness)
                )
            }
            ConsoleToggleRow(
                title = "Lock Brightness Slider in Child Mode",
                subtitle = "Disable touchscreen brightness slider changes while ${activeProfile.name} plays",
                checked = lockBrightness,
                onCheckedChange = { next ->
                    actions.onTouchInput()
                    actions.onUpdateChildProfileConfig(
                        selectedTab,
                        activeProfile.copy(lockBrightnessSlider = next)
                    )
                },
                isFocused = fLockBright,
                confirmGlyph = glyphs.confirm,
                modifier = Modifier.testTag("settings_child_lock_brightness_toggle_$selectedTab")
            )

            val childNightDim = activeProfile.nightDimEnabled
            val fNightDim = focusScope.item(
                key = "child_profile_night_dim_$selectedTab",
                order = 90,
                meta = FocusedSettingsItemMeta(
                    key = "child_profile_night_dim_$selectedTab",
                    title = "Auto Extra-Dim Night Filter",
                    description = "Automatically enables Infinity's gentle sub-zero dark OLED filter whenever ${activeProfile.name} is active.",
                    currentValue = if (childNightDim) "On" else "Off",
                    kind = SettingsControlKind.TOGGLE,
                    confirmLabel = "Toggle"
                )
            ) {
                actions.onUpdateChildProfileConfig(
                    selectedTab,
                    activeProfile.copy(nightDimEnabled = !childNightDim)
                )
            }
            ConsoleToggleRow(
                title = "Auto Extra-Dim Night Filter",
                subtitle = "Apply soothing dark-room OLED dimming automatically for ${activeProfile.name}",
                checked = childNightDim,
                onCheckedChange = { next ->
                    actions.onTouchInput()
                    actions.onUpdateChildProfileConfig(
                        selectedTab,
                        activeProfile.copy(nightDimEnabled = next)
                    )
                },
                isFocused = fNightDim,
                confirmGlyph = glyphs.confirm,
                modifier = Modifier.testTag("settings_child_night_dim_toggle_$selectedTab")
            )

            // ── 7. Per-Child Playtime & Activity Stats Dashboard ──────────────────────────
            val profileStatsSummary = remember(
                uiState.childActivityLedger,
                selectedTab,
                activeProfile.playtimeLimitMinutes
            ) {
                ChildActivityStatsStore.buildProfileStatsSummary(
                    ledger = uiState.childActivityLedger,
                    profileIndex = selectedTab,
                    dailyLimitMinutes = activeProfile.playtimeLimitMinutes
                )
            }

            ChildProfileStatsDashboard(
                profileIndex = selectedTab,
                profile = activeProfile,
                summary = profileStatsSummary,
                accent = profileAccent,
                glyphs = glyphs,
                focusScope = focusScope,
                baseOrder = 100,
                onTouchInput = actions.onTouchInput,
                onRequestResetStats = {
                    onRequestConfirm(
                        SettingsConfirmRequest(
                            title = "Reset ${activeProfile.name}'s Kids Stats",
                            message = "Clear all recorded Kids Stats, 7-day playtime bars, and recent session history for ${activeProfile.name}? Your Parent backlog and game stats will not be touched.",
                            confirmLabel = "Reset Kids Stats",
                            isDestructive = true,
                            onConfirm = { actions.onResetChildProfileStats(selectedTab) }
                        )
                    )
                }
            )

            Spacer(Modifier.height(8.dp))
        }
    }

    BindSettingsFocusEffects(
        paneKey = Pair(SettingsSubcategory.CHILD_AND_GUEST_MODE, selectedTab),
        registry = registry,
        uiState = uiState,
        actions = actions,
        isActivePane = isActivePane,
        modalOverlayActive = modalOverlayActive
    )
}
