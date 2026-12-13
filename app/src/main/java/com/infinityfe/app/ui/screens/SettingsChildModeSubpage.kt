package com.infinityfe.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAddCheck
import androidx.compose.material.icons.rounded.AddAlarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.prefs.ChildProfileConfig
import com.infinityfe.app.data.prefs.DEFAULT_KID_MUSIC_VOLUME
import com.infinityfe.app.data.prefs.KidAgeRatingTier
import com.infinityfe.app.data.prefs.KidRatingAutoFillEngine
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
import com.infinityfe.app.ui.components.ConsoleSliderRow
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
import kotlin.math.roundToInt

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

    var showKidLookModal by remember(selectedTab) { mutableStateOf(false) }
    val effectiveModalActive = modalOverlayActive || showKidLookModal

    val registry = remember { SettingsDetailFocusRegistry() }
    val focusScope = remember(
        registry,
        isControllerMode,
        coord.settingsDetailFocused,
        coord.focusedSettingsItemIndex,
        isActivePane,
        effectiveModalActive
    ) {
        DetailFocusScope(
            registry = registry,
            isControllerMode = isControllerMode,
            settingsDetailFocused = isActivePane && coord.settingsDetailFocused && !effectiveModalActive,
            focusedItemIndex = coord.focusedSettingsItemIndex
        )
    }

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

    // Pre-compute live Auto-Fill match count preview for the active child's tier & unrated rule
    val selectedTier = activeProfile.resolvedAutoFillMaxRating
    val allowUnratedGenres = activeProfile.autoFillAllowUnratedKidGenres
    val autoFillPreviewCount = remember(
        uiState.rawUnfilteredGames,
        selectedTab,
        selectedTier,
        allowUnratedGenres
    ) {
        val bit = 1 shl selectedTab
        uiState.rawUnfilteredGames.count { g ->
            val manuallyBlocked = (g.childManualBlockMask and bit) != 0
            val manuallyAllowed = (g.childManualAllowMask and bit) != 0
            !manuallyBlocked && (
                manuallyAllowed || KidRatingAutoFillEngine.matchesAutoFillRule(
                    ageRating = g.ageRating,
                    genre = g.genre,
                    maxTier = selectedTier,
                    allowUnratedKidGenres = allowUnratedGenres
                )
            )
        }
    }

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

    DisposableEffect(isActivePane) {
        onDispose {
            if (isActivePane) {
                actions.onUpdateSettingsGridPositions(null)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .neonAmbientBackdrop(profileAccent)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isTwoPane = maxWidth >= 600.dp

            // Deterministic 2D focus coordinate map built directly from registered order bands:
            // order < 20: top jump pills across Row 0 (cols 0, 1, 2, 3)
            // order 20..199: Left pane profile/safety/music controls (col 0, rows 1..N)
            // order >= 200: Right pane Kids Stats actions (col 1, rows 1..M)
            val twoPaneGridMap: Map<Int, Pair<Int, Int>>? = remember(isTwoPane, registry.version) {
                if (!isTwoPane) {
                    null
                } else {
                    val orders = registry.sortedOrders()
                    if (orders.isEmpty()) {
                        null
                    } else {
                        val map = LinkedHashMap<Int, Pair<Int, Int>>(orders.size)
                        var pillCol = 0
                        var leftRow = 1
                        var rightRow = 1
                        orders.forEachIndexed { idx, order ->
                            when {
                                order < 20 -> {
                                    map[idx] = Pair(0, pillCol)
                                    pillCol++
                                }
                                order >= 200 -> {
                                    map[idx] = Pair(rightRow, 1)
                                    rightRow++
                                }
                                else -> {
                                    map[idx] = Pair(leftRow, 0)
                                    leftRow++
                                }
                            }
                        }
                        map
                    }
                }
            }

            LaunchedEffect(isActivePane, twoPaneGridMap) {
                if (isActivePane) {
                    actions.onUpdateAsymmetricSettingsGridPositions(twoPaneGridMap)
                }
            }

            CompositionLocalProvider(LocalSettingsTwoColumnMode provides isTwoPane) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            horizontal = UiTokens.SettingsListHorizontalPadding,
                            vertical = 6.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // ── 1. Top Bar: True-Centered [LB] Child 1 | Child 2 | Child 3 [RB] + Compact Jump Pills ──
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .testTag("child_profile_tabs_strip"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (isSelected) tabAccent.copy(alpha = 0.24f)
                                            else InfinityColors.SurfaceElevated.copy(alpha = 0.65f)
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
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                        .testTag("child_profile_tab_$idx"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = childProfileIconVector(child.resolvedIcon),
                                        contentDescription = null,
                                        tint = if (isSelected) tabAccent else InfinityColors.TextSecondary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = child.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (isSelected) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isSelected) {
                                        InfinityPillBadge(
                                            text = child.resolvedKidWorld.shortLabel,
                                            accent = tabAccent,
                                            compact = true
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

                    // Compact Global Jump Pills Row (Enter Child Mode, Parent PIN, Guest Lock, Midnight Reset)
                    val autoMidnight = uiState.settings.childAutoMidnightResetEnabled
                    val guestLocked = uiState.settings.guestModeLocked

                    val fChildHandoff = focusScope.item(
                        key = "child_handoff",
                        order = 10,
                        meta = FocusedSettingsItemMeta(
                            key = "child_handoff",
                            title = "Enter Child Mode",
                            description = "Hand off device to Child 1, 2, or 3 with approved games, apps & screen timer.",
                            currentValue = if (uiState.settings.hasParentPin) "PIN Ready" else "Setup PIN",
                            kind = SettingsControlKind.ACTION,
                            confirmLabel = "Hand Off"
                        )
                    ) { actions.onOpenChildModeHandoff() }

                    val fChangePin = focusScope.item(
                        key = "child_set_pin",
                        order = 12,
                        meta = FocusedSettingsItemMeta(
                            key = "child_set_pin",
                            title = if (uiState.settings.hasParentPin) "Change Parent PIN" else "Set Parent PIN",
                            description = "4-digit salted SHA-256 PIN stored in Infinity's AES-256-GCM vault.",
                            currentValue = if (uiState.settings.hasParentPin) "Set" else "None",
                            kind = SettingsControlKind.ACTION,
                            confirmLabel = "PIN"
                        )
                    ) { actions.onOpenChangeParentPin() }

                    val fGuestLock = focusScope.item(
                        key = "guest_mode_lock",
                        order = 14,
                        meta = FocusedSettingsItemMeta(
                            key = "guest_mode_lock",
                            title = "Guest Edit Lock",
                            description = "Hides ROM deletion and destructive edits for guests (Chord: L1+R1+Select+Start).",
                            currentValue = if (guestLocked) "Locked" else "Off",
                            kind = SettingsControlKind.TOGGLE,
                            confirmLabel = "Toggle"
                        )
                    ) { actions.onSetGuestModeLocked(!guestLocked) }

                    val fMidnight = focusScope.item(
                        key = "child_auto_midnight",
                        order = 16,
                        meta = FocusedSettingsItemMeta(
                            key = "child_auto_midnight",
                            title = "Auto Midnight Reset",
                            description = "Refills each child's daily screen-time allowance automatically every morning.",
                            currentValue = if (autoMidnight) "On" else "Off",
                            kind = SettingsControlKind.TOGGLE,
                            confirmLabel = "Toggle"
                        )
                    ) { actions.onSetChildAutoMidnightResetEnabled(!autoMidnight) }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ChildHubQuickJumpPill(
                            label = "Enter Child Mode",
                            status = if (uiState.settings.hasParentPin) "Ready" else "Set PIN",
                            icon = Icons.Rounded.ChildCare,
                            accent = profileAccent,
                            active = true,
                            isFocused = fChildHandoff,
                            onClick = {
                                actions.onTouchInput()
                                actions.onOpenChildModeHandoff()
                            },
                            modifier = Modifier
                                .weight(1.15f)
                                .testTag("settings_child_mode_handoff_btn")
                        )
                        ChildHubQuickJumpPill(
                            label = "Parent PIN",
                            status = if (uiState.settings.hasParentPin) "Set" else "None",
                            icon = Icons.Rounded.Lock,
                            accent = InfinityColors.SettingsAccent,
                            active = uiState.settings.hasParentPin,
                            isFocused = fChangePin,
                            onClick = {
                                actions.onTouchInput()
                                actions.onOpenChangeParentPin()
                            },
                            modifier = Modifier
                                .weight(0.95f)
                                .testTag("settings_parent_pin_btn")
                        )
                        ChildHubQuickJumpPill(
                            label = "Guest Lock",
                            status = if (guestLocked) "ON" else "OFF",
                            icon = Icons.Rounded.Shield,
                            accent = if (guestLocked) InfinityColors.EnabledGreen else InfinityColors.TextSecondary,
                            active = guestLocked,
                            isFocused = fGuestLock,
                            onClick = {
                                actions.onTouchInput()
                                actions.onSetGuestModeLocked(!guestLocked)
                            },
                            modifier = Modifier
                                .weight(0.95f)
                                .testTag("settings_guest_mode_toggle")
                        )
                        ChildHubQuickJumpPill(
                            label = "Midnight Reset",
                            status = if (autoMidnight) "ON" else "OFF",
                            icon = Icons.Rounded.NightsStay,
                            accent = if (autoMidnight) InfinityColors.EnabledGreen else InfinityColors.TextSecondary,
                            active = autoMidnight,
                            isFocused = fMidnight,
                            onClick = {
                                actions.onTouchInput()
                                actions.onSetChildAutoMidnightResetEnabled(!autoMidnight)
                            },
                            modifier = Modifier
                                .weight(0.95f)
                                .testTag("settings_child_auto_midnight_toggle")
                        )
                    }

                    // ── 2. Body: 2-Column Balanced Controls (Left: Profile & Library, Right: Kids Stats Entry + Screen Time + Music) ──
                    val leftPaneContent: @Composable () -> Unit = {
                        ChildHubLeftControlsPaneContent(
                            selectedTab = selectedTab,
                            activeProfile = activeProfile,
                            profileAccent = profileAccent,
                            autoFillPreviewCount = autoFillPreviewCount,
                            uiState = uiState,
                            actions = actions,
                            focusScope = focusScope,
                            glyphs = glyphs,
                            onOpenKidLookModal = { showKidLookModal = true }
                        )
                    }

                    val rightPaneContent: @Composable () -> Unit = {
                        ChildHubRightControlsPaneContent(
                            selectedTab = selectedTab,
                            activeProfile = activeProfile,
                            profileAccent = profileAccent,
                            profileStatsSummary = profileStatsSummary,
                            uiState = uiState,
                            actions = actions,
                            focusScope = focusScope,
                            glyphs = glyphs
                        )
                    }

                    if (isTwoPane) {
                        val leftScroll = rememberScrollState()
                        val rightScroll = rememberScrollState()
                        LaunchedEffect(selectedTab) {
                            leftScroll.scrollTo(0)
                            rightScroll.scrollTo(0)
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ConsoleScrollIndicatorsBox(
                                scrollState = leftScroll,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(leftScroll)
                                        .padding(end = 2.dp, bottom = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(UiTokens.SettingsItemSpacing)
                                ) {
                                    leftPaneContent()
                                }
                            }
                            ConsoleScrollIndicatorsBox(
                                scrollState = rightScroll,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rightScroll)
                                        .padding(start = 2.dp, bottom = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(UiTokens.SettingsItemSpacing)
                                ) {
                                    rightPaneContent()
                                }
                            }
                        }
                    } else {
                        val singleScroll = rememberScrollState()
                        LaunchedEffect(selectedTab) {
                            singleScroll.scrollTo(0)
                        }
                        ConsoleScrollIndicatorsBox(
                            scrollState = singleScroll,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(singleScroll)
                                    .padding(bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(UiTokens.SettingsItemSpacing)
                            ) {
                                leftPaneContent()
                                Spacer(Modifier.height(4.dp))
                                rightPaneContent()
                            }
                        }
                    }
                }
            }
        }

        if (showKidLookModal) {
            KidLookCustomizationModal(
                profile = activeProfile,
                isControllerMode = isControllerMode,
                glyphs = glyphs,
                modalActionNonce = coord.overlayModalActionNonce,
                modalLastAction = coord.overlayModalLastAction,
                onSetActiveOverlayModal = actions.onSetActiveOverlayModal,
                onTouchInput = actions.onTouchInput,
                onUpdateProfile = { updated ->
                    actions.onUpdateChildProfileConfig(selectedTab, updated)
                },
                onDismiss = { showKidLookModal = false }
            )
        }
    }

    BindSettingsFocusEffects(
        paneKey = Pair(SettingsSubcategory.CHILD_AND_GUEST_MODE, selectedTab),
        registry = registry,
        uiState = uiState,
        actions = actions,
        isActivePane = isActivePane,
        modalOverlayActive = effectiveModalActive
    )
}

@Composable
private fun ChildHubQuickJumpPill(
    label: String,
    status: String,
    icon: ImageVector,
    accent: Color,
    active: Boolean,
    isFocused: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ConsoleFocusRowShell(
        isFocused = isFocused,
        accent = accent,
        onClick = onClick,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 9.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active || isFocused) accent else InfinityColors.TextSecondary,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isFocused) FontWeight.Bold else FontWeight.SemiBold,
                color = InfinityColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            InfinityPillBadge(
                text = status,
                accent = accent,
                filled = isFocused || active,
                compact = true
            )
        }
    }
}

@Composable
private fun ChildHubLeftControlsPaneContent(
    selectedTab: Int,
    activeProfile: ChildProfileConfig,
    profileAccent: Color,
    autoFillPreviewCount: Int,
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: com.infinityfe.app.ui.input.ButtonGlyphLabels,
    onOpenKidLookModal: () -> Unit
) {
    val coord = uiState.coordinator

    // ── A. Profile & Compact Kid Look Row ────────────────────────────────────────
    ConsoleSettingsSectionHeader(
        title = "${activeProfile.name} • Profile & Look",
        subtitle = "Rename profile or open Kid Look to customize avatar, accent, and Kid World",
        accent = profileAccent
    )

    var nameDraft by remember(selectedTab, activeProfile.name) {
        mutableStateOf(activeProfile.name)
    }
    val nameFieldId = "settings_child_profile_name_$selectedTab"
    val fName = focusScope.item(
        key = "child_profile_name_$selectedTab",
        order = 30,
        meta = FocusedSettingsItemMeta(
            key = "child_profile_name_$selectedTab",
            title = "${activeProfile.name} Display Name",
            description = "Displayed in the Kid OS greeting header, handoff sheet, and Bedtime Star screen.",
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

    val currentIcon = activeProfile.resolvedIcon
    val currentWorld = activeProfile.resolvedKidWorld
    val worldAccent = DynamicPaletteExtractor.parseColorSafe(currentWorld.primaryHex, profileAccent)
    val fKidLook = focusScope.item(
        key = "child_profile_look_$selectedTab",
        order = 35,
        meta = FocusedSettingsItemMeta(
            key = "child_profile_look_$selectedTab",
            title = "Customize Kid Look",
            description = "Opens a clean popup to pick ${activeProfile.name}'s Avatar Badge, Accent Color, and Kid OS Visual World.",
            currentValue = "${currentIcon.displayLabel} • ${currentWorld.shortLabel}",
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Customize"
        )
    ) { onOpenKidLookModal() }
    ConsoleFocusRowShell(
        isFocused = fKidLook,
        accent = profileAccent,
        onClick = {
            actions.onTouchInput()
            onOpenKidLookModal()
        },
        modifier = Modifier.testTag("settings_child_kid_look_row_$selectedTab")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = UiTokens.SettingsItemHorizontalPadding, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(profileAccent.copy(alpha = 0.22f))
                    .border(1.3.dp, profileAccent, RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = childProfileIconVector(currentIcon),
                    contentDescription = currentIcon.displayLabel,
                    tint = profileAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Kid Look & World",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (fKidLook) FontWeight.Bold else FontWeight.SemiBold,
                    color = InfinityColors.TextPrimary
                )
                Text(
                    text = "${currentIcon.displayLabel} • ${currentWorld.displayLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = InfinityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(profileAccent)
                    .border(1.2.dp, Color.White.copy(alpha = 0.85f), CircleShape)
            )
            InfinityPillBadge(
                text = currentWorld.shortLabel,
                accent = worldAccent,
                filled = fKidLook,
                compact = true
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Customize",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (fKidLook) profileAccent else InfinityColors.TextSecondary
                )
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = if (fKidLook) profileAccent else InfinityColors.TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }

    // ── B. Age-Rating Auto-Fill & Approved Library ───────────────────────────────
    ConsoleSettingsSectionHeader(
        title = "Auto-Add by Game Rating & Allowlist",
        subtitle = "Auto-fill scraped ROMs by ESRB/PEGI tier — manual allow/block overrides always win",
        accent = profileAccent
    )

    val allTiers = KidAgeRatingTier.entries
    val currentTier = activeProfile.resolvedAutoFillMaxRating
    val stepTier: (Int) -> Unit = { delta ->
        val next = allTiers[(allTiers.indexOf(currentTier) + delta).mod(allTiers.size)]
        actions.onUpdateChildProfileConfig(
            selectedTab,
            activeProfile.copy(autoFillMaxRatingKey = next.name)
        )
    }
    val fRatingTier = focusScope.item(
        key = "child_autofill_tier_$selectedTab",
        order = 40,
        meta = FocusedSettingsItemMeta(
            key = "child_autofill_tier_$selectedTab",
            title = "Auto-Add Max Age Rating",
            description = "Choose the highest age rating (EC, E, E10+, or T) included when you click Auto-Fill by Rating.",
            currentValue = currentTier.displayLabel,
            kind = SettingsControlKind.STEPPER,
            confirmLabel = "Adjust Tier"
        ),
        onStep = stepTier
    ) { stepTier(1) }
    ConsoleStepperRow(
        title = "Max Age Rating",
        subtitle = "Scraped ESRB / PEGI ceiling for Auto-Fill",
        currentValue = currentTier.shortLabel,
        isFocused = fRatingTier,
        accent = profileAccent,
        onStep = { delta ->
            actions.onTouchInput()
            stepTier(delta)
        },
        modifier = Modifier.testTag("settings_child_autofill_tier_stepper_$selectedTab")
    )

    val allowUnrated = activeProfile.autoFillAllowUnratedKidGenres
    val fUnrated = focusScope.item(
        key = "child_autofill_unrated_$selectedTab",
        order = 45,
        meta = FocusedSettingsItemMeta(
            key = "child_autofill_unrated_$selectedTab",
            title = "Include Unrated Kid-Genre Games",
            description = "Unrated games stay hidden by default. Turn on to also match unrated games with kid-friendly genres (Puzzle, Platformer, Racing, Family).",
            currentValue = if (allowUnrated) "Kid Genres On" else "Unrated Hidden",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle"
        )
    ) {
        actions.onUpdateChildProfileConfig(
            selectedTab,
            activeProfile.copy(autoFillAllowUnratedKidGenres = !allowUnrated)
        )
    }
    ConsoleToggleRow(
        title = "Include Unrated Kid-Genre Games",
        subtitle = if (allowUnrated) "Also matches unrated Family, Puzzle & Platformer titles" else "Unrated ROMs stay hidden unless manually allowed",
        checked = allowUnrated,
        onCheckedChange = { next ->
            actions.onTouchInput()
            actions.onUpdateChildProfileConfig(
                selectedTab,
                activeProfile.copy(autoFillAllowUnratedKidGenres = next)
            )
        },
        isFocused = fUnrated,
        accent = profileAccent,
        confirmGlyph = glyphs.confirm,
        modifier = Modifier.testTag("settings_child_autofill_unrated_toggle_$selectedTab")
    )

    val fRunAutoFill = focusScope.item(
        key = "child_autofill_run_$selectedTab",
        order = 50,
        meta = FocusedSettingsItemMeta(
            key = "child_autofill_run_$selectedTab",
            title = "Auto-Fill by Rating (${currentTier.canonicalCode})",
            description = "Adds all scraped ROMs rated up to ${currentTier.displayLabel} into ${activeProfile.name}'s library while preserving every manual allow or block override.",
            currentValue = "$autoFillPreviewCount match",
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Auto-Fill"
        )
    ) { actions.onAutoFillChildGamesByRating(selectedTab) }
    ConsoleActionRow(
        title = "Auto-Fill by Rating",
        subtitle = "Matches $autoFillPreviewCount scraped ROMs ≤ ${currentTier.canonicalCode} • Keeps manual overrides",
        valueBadge = "$autoFillPreviewCount Match",
        icon = Icons.Rounded.AutoAwesome,
        isFocused = fRunAutoFill,
        accent = profileAccent,
        actionBadgeLabel = "${glyphs.confirm} Run",
        onClick = {
            actions.onTouchInput()
            actions.onAutoFillChildGamesByRating(selectedTab)
        },
        modifier = Modifier.testTag("settings_child_autofill_run_btn_$selectedTab")
    )

    val counts = uiState.childAllowlistSummaries.getOrElse(selectedTab) {
        ChildAllowlistCountsSummary(profileIndex = selectedTab)
    }
    val allowlistSummaryText = "${counts.consolesCount} Consoles • ${counts.collectionsCount} Lists • " +
        "${counts.individualGamesCount} Games • ${counts.androidAppsCount} Apps"
    val playableBadge = "${counts.totalPlayableGamesCount} Games • ${counts.androidAppsCount} Apps"
    val fAllowlist = focusScope.item(
        key = "child_profile_allowlist_$selectedTab",
        order = 55,
        meta = FocusedSettingsItemMeta(
            key = "child_profile_allowlist_$selectedTab",
            title = "${activeProfile.name}'s Manual Checklist",
            description = "Manually allow or block specific games, consoles, collections & Android apps. Manual decisions always override Auto-Fill.",
            currentValue = playableBadge,
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Checklist"
        )
    ) { actions.onOpenChildBatchAllowlistForProfile(selectedTab) }
    ConsoleActionRow(
        title = "Manual Games, Consoles & Apps Checklist",
        subtitle = allowlistSummaryText,
        valueBadge = playableBadge,
        icon = Icons.AutoMirrored.Rounded.PlaylistAddCheck,
        isFocused = fAllowlist,
        accent = profileAccent,
        actionBadgeLabel = "${glyphs.confirm} Edit",
        onClick = {
            actions.onTouchInput()
            actions.onOpenChildBatchAllowlistForProfile(selectedTab)
        },
        modifier = Modifier.testTag("settings_child_allowlist_btn_$selectedTab")
    )

}

@Composable
private fun ChildHubRightControlsPaneContent(
    selectedTab: Int,
    activeProfile: ChildProfileConfig,
    profileAccent: Color,
    profileStatsSummary: com.infinityfe.app.session.ChildProfileStatsSummary,
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: com.infinityfe.app.ui.input.ButtonGlyphLabels
) {
    // ── C. Dedicated Kids Stats & Excel Export Page Entry ────────────────────────
    ConsoleSettingsSectionHeader(
        title = "Kids Stats & Activity Report",
        subtitle = "Open the full-screen Family & per-child dashboard or export to an Excel (.xlsx) sheet",
        accent = Color(0xFF38BDF8)
    )

    val todayText = ChildActivityStatsStore.formatChildDuration(profileStatsSummary.todayPlayedSeconds)
    val weekText = ChildActivityStatsStore.formatChildDuration(profileStatsSummary.weekTotalSeconds)
    val fViewStats = focusScope.item(
        key = "child_open_kids_stats_page_$selectedTab",
        order = 200,
        meta = FocusedSettingsItemMeta(
            key = "child_open_kids_stats_page_$selectedTab",
            title = "View Kids Stats & Export Excel",
            description = "Opens the dedicated Kids Stats page with All Kids summary, Child 1–3 tabs, 7-day charts, top games, and native .xlsx Excel export.",
            currentValue = "Today $todayText • 7d $weekText",
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Open Stats",
            opensSubpage = true
        )
    ) { actions.onOpenKidsStatsPage(selectedTab + 1) }

    ConsoleActionRow(
        title = "View Kids Stats",
        subtitle = "${activeProfile.name}: Today $todayText • 7d $weekText • Export to Excel (.xlsx)",
        valueBadge = "${profileStatsSummary.allTimeSessions} Plays",
        icon = Icons.Rounded.BarChart,
        isFocused = fViewStats,
        accent = Color(0xFF38BDF8),
        actionBadgeLabel = "${glyphs.confirm} Open",
        onClick = {
            actions.onTouchInput()
            actions.onOpenKidsStatsPage(selectedTab + 1)
        },
        modifier = Modifier.testTag("settings_child_view_stats_btn_$selectedTab")
    )

    // ── D. Daily Screen-Time Limit & Kid-Safe Hardware Controls ──────────────────
    ConsoleSettingsSectionHeader(
        title = "${activeProfile.name}'s Screen Time & Safety",
        subtitle = "Daily play allowance, bonus time, safe volume cap, brightness lock & night dim",
        accent = profileAccent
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
        order = 210,
        meta = FocusedSettingsItemMeta(
            key = "child_profile_limit_$selectedTab",
            title = "Daily Screen-Time Limit",
            description = "5-minute heads-up + 60-second save grace before the friendly Bedtime Star break screen.",
            currentValue = limitLabel,
            kind = SettingsControlKind.STEPPER,
            confirmLabel = "Adjust"
        ),
        onStep = stepLimit
    ) { stepLimit(1) }
    ConsoleStepperRow(
        title = "Daily Screen-Time Limit",
        subtitle = "5m warning + 60s save grace before Bedtime Star",
        currentValue = limitLabel,
        isFocused = fLimit,
        accent = profileAccent,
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
        order = 215,
        meta = FocusedSettingsItemMeta(
            key = "child_profile_reset_now_$selectedTab",
            title = "Reset Remaining Time Now",
            description = "Refills ${activeProfile.name}'s timer back to their full daily allowance immediately.",
            currentValue = remainingBadge,
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Reset"
        )
    ) { actions.onResetChildProfileTimeNow(selectedTab) }
    ConsoleActionRow(
        title = "Reset Remaining Time Now",
        subtitle = "Refill ${activeProfile.name}'s timer back to full allowance",
        valueBadge = remainingBadge,
        icon = Icons.Rounded.RestartAlt,
        isFocused = fResetNow,
        accent = profileAccent,
        actionBadgeLabel = "${glyphs.confirm} Refill",
        onClick = {
            actions.onTouchInput()
            actions.onResetChildProfileTimeNow(selectedTab)
        },
        modifier = Modifier.testTag("settings_child_reset_time_btn_$selectedTab")
    )

    val fBonus15 = focusScope.item(
        key = "child_profile_bonus_15_$selectedTab",
        order = 220,
        meta = FocusedSettingsItemMeta(
            key = "child_profile_bonus_15_$selectedTab",
            title = "Grant +15 Minutes Bonus Time",
            description = "Adds 15 extra minutes on top of ${activeProfile.name}'s current remaining time.",
            currentValue = remainingBadge,
            kind = SettingsControlKind.ACTION,
            confirmLabel = "+15 Min"
        )
    ) { actions.onAddChildProfileBonusMinutes(selectedTab, 15) }
    ConsoleActionRow(
        title = "Grant +15 Minutes Bonus Time",
        subtitle = "One-tap +15m top-up for ${activeProfile.name} right now",
        valueBadge = "+15m",
        icon = Icons.Rounded.AddAlarm,
        isFocused = fBonus15,
        accent = profileAccent,
        actionBadgeLabel = "${glyphs.confirm} +15m",
        onClick = {
            actions.onTouchInput()
            actions.onAddChildProfileBonusMinutes(selectedTab, 15)
        },
        modifier = Modifier.testTag("settings_child_bonus_15_btn_$selectedTab")
    )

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
        order = 225,
        meta = FocusedSettingsItemMeta(
            key = "child_profile_safe_vol_$selectedTab",
            title = "Safe Volume Cap",
            description = "Clamps maximum speaker and headphone loudness while ${activeProfile.name} is playing.",
            currentValue = capLabel,
            kind = SettingsControlKind.STEPPER,
            confirmLabel = "Adjust"
        ),
        onStep = stepCap
    ) { stepCap(1) }
    ConsoleStepperRow(
        title = "Safe Volume Cap",
        subtitle = "Protect young ears by capping speaker & headphone volume",
        currentValue = capLabel,
        isFocused = fVolCap,
        accent = profileAccent,
        onStep = { delta ->
            actions.onTouchInput()
            stepCap(delta)
        },
        modifier = Modifier.testTag("settings_child_safe_vol_stepper_$selectedTab")
    )

    val lockBrightness = activeProfile.lockBrightnessSlider
    val fLockBright = focusScope.item(
        key = "child_profile_lock_brightness_$selectedTab",
        order = 230,
        meta = FocusedSettingsItemMeta(
            key = "child_profile_lock_brightness_$selectedTab",
            title = "Lock Brightness Slider",
            description = "Locks Bottom Kid Deck and Companion brightness sliders while ${activeProfile.name} plays.",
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
        subtitle = "Prevent accidental touchscreen brightness changes",
        checked = lockBrightness,
        onCheckedChange = { next ->
            actions.onTouchInput()
            actions.onUpdateChildProfileConfig(
                selectedTab,
                activeProfile.copy(lockBrightnessSlider = next)
            )
        },
        isFocused = fLockBright,
        accent = profileAccent,
        confirmGlyph = glyphs.confirm,
        modifier = Modifier.testTag("settings_child_lock_brightness_toggle_$selectedTab")
    )

    val childNightDim = activeProfile.nightDimEnabled
    val fNightDim = focusScope.item(
        key = "child_profile_night_dim_$selectedTab",
        order = 235,
        meta = FocusedSettingsItemMeta(
            key = "child_profile_night_dim_$selectedTab",
            title = "Auto Extra-Dim Night Filter",
            description = "Enables Infinity's gentle dark-room OLED dimming automatically for ${activeProfile.name}.",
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
        subtitle = "Apply soothing dark-room OLED dimming automatically",
        checked = childNightDim,
        onCheckedChange = { next ->
            actions.onTouchInput()
            actions.onUpdateChildProfileConfig(
                selectedTab,
                activeProfile.copy(nightDimEnabled = next)
            )
        },
        isFocused = fNightDim,
        accent = profileAccent,
        confirmGlyph = glyphs.confirm,
        modifier = Modifier.testTag("settings_child_night_dim_toggle_$selectedTab")
    )

    // ── E. Global Kid OS Lullaby Music ───────────────────────────────────────────
    ConsoleSettingsSectionHeader(
        title = "Kid OS Calm Music (Global)",
        subtitle = "Stops main Infinity menu audio in Child Mode and plays the gentle 72 BPM lullaby box",
        accent = profileAccent
    )

    val kidMusicOn = uiState.settings.kidMusicEnabled
    val fKidMusicToggle = focusScope.item(
        key = "child_global_music_toggle",
        order = 240,
        meta = FocusedSettingsItemMeta(
            key = "child_global_music_toggle",
            title = "Kid OS Lullaby Music",
            description = "Plays the soft, slow 72 BPM lullaby music-box and warm Rhodes theme inside Kid OS (applies to all child profiles).",
            currentValue = if (kidMusicOn) "On" else "Off",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle"
        )
    ) { actions.onSetKidMusicEnabled(!kidMusicOn) }
    ConsoleToggleRow(
        title = "Kid OS Lullaby Music",
        subtitle = "Soft 72 BPM music-box & warm Rhodes theme (Parent music always muted in Child Mode)",
        checked = kidMusicOn,
        onCheckedChange = { next ->
            actions.onTouchInput()
            actions.onSetKidMusicEnabled(next)
        },
        isFocused = fKidMusicToggle,
        accent = profileAccent,
        confirmGlyph = glyphs.confirm,
        modifier = Modifier.testTag("settings_kid_music_enabled_toggle")
    )

    val kidVol = uiState.settings.kidMusicVolume.coerceIn(0f, 1f)
    var lastNonZeroKidVol by remember {
        mutableFloatStateOf(if (kidVol > 0.01f) kidVol else DEFAULT_KID_MUSIC_VOLUME)
    }
    LaunchedEffect(kidVol) {
        if (kidVol > 0.01f) lastNonZeroKidVol = kidVol
    }
    val kidVolLabel = if (kidVol <= 0.005f) "Off" else "${(kidVol * 100f).roundToInt()}%"
    val toggleKidVolMute = {
        val next = if (kidVol > 0.005f) 0f else lastNonZeroKidVol.coerceIn(0.10f, 1f)
        actions.onSetKidMusicVolume(next)
    }
    val stepKidVol: (Int) -> Unit = { delta ->
        val stepped = (((kidVol + delta * 0.05f) * 20f).roundToInt() / 20f).coerceIn(0f, 1f)
        actions.onSetKidMusicVolume(stepped)
    }
    val fKidVol = focusScope.item(
        key = "child_global_music_volume",
        order = 245,
        meta = FocusedSettingsItemMeta(
            key = "child_global_music_volume",
            title = "Kid OS Music Volume",
            description = "Controls the gentle lullaby loudness in Kid OS (defaults to a calm 25%).",
            currentValue = kidVolLabel,
            kind = SettingsControlKind.STEPPER,
            confirmLabel = "Adjust"
        ),
        onStep = stepKidVol
    ) { toggleKidVolMute() }
    ConsoleSliderRow(
        title = "Kid OS Music Volume",
        subtitle = "Calm default 25% • Independent from Parent music volume",
        value = kidVol,
        leadingIcon = Icons.Rounded.MusicNote,
        isFocused = fKidVol,
        accent = profileAccent,
        confirmGlyph = glyphs.confirm,
        stepFraction = 0.05f,
        onValueChange = { next ->
            actions.onTouchInput()
            actions.onSetKidMusicVolume(next)
        },
        onToggleMute = {
            actions.onTouchInput()
            toggleKidVolMute()
        },
        modifier = Modifier.testTag("settings_kid_music_volume_slider")
    )
}
