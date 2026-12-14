package com.infinityfe.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.PlaylistAddCheck
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreTime
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.prefs.hasChildProfile
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.ModalGamepadCommand
import com.infinityfe.app.display.ParentalPinModalRequest
import com.infinityfe.app.display.ParentalPinPurpose
import com.infinityfe.app.domain.ChildPlaytimePhase
import com.infinityfe.app.domain.ChildPlaytimeStatus
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import com.infinityfe.app.ui.viewmodel.InfinityViewModel
import com.infinityfe.app.ui.viewmodel.activateChildModeProfile
import com.infinityfe.app.ui.viewmodel.dismissParentalPinModal
import com.infinityfe.app.ui.viewmodel.requestExtendChildScreenTimeWithPin
import com.infinityfe.app.ui.viewmodel.requestParentalPinModal
import com.infinityfe.app.ui.viewmodel.submitParentalPin
import com.infinityfe.app.ui.viewmodel.toggleAndroidAppChildAllowed
import com.infinityfe.app.ui.viewmodel.toggleCollectionChildAllowed
import com.infinityfe.app.ui.viewmodel.toggleGameChildAllowed
import com.infinityfe.app.ui.viewmodel.togglePlatformChildAllowed

@Composable
fun ParentPinPadHostModal(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel
) {
    val activeReq = uiState.coordinator.pinModalRequest
    var lastReq by remember { mutableStateOf<ParentalPinModalRequest?>(null) }
    if (activeReq != null) {
        lastReq = activeReq
    }

    AnimatedVisibility(
        visible = activeReq != null,
        enter = ConsoleMotion.backdropEnterTransition(),
        exit = ConsoleMotion.backdropExitTransition()
    ) {
        val req = lastReq ?: return@AnimatedVisibility
        BackHandler { viewModel.dismissParentalPinModal() }
        val accent = InfinityColors.WizardCoral
        val isControllerMode = uiState.coordinator.inputMode == InputMode.CONTROLLER
        var enteredPin by remember(req.purpose) { mutableStateOf("") }
        var focusedKeyIdx by remember { mutableIntStateOf(4) } // start centered on '5'

        val keys = remember {
            listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "CLR", "0", "OK")
        }

        fun pressKey(key: String) {
            when (key) {
                "CLR" -> if (enteredPin.isNotEmpty()) enteredPin = enteredPin.dropLast(1)
                "OK" -> viewModel.submitParentalPin(enteredPin)
                else -> {
                    if (enteredPin.length < 4) {
                        val next = enteredPin + key
                        enteredPin = next
                        if (next.length == 4) {
                            viewModel.submitParentalPin(next)
                            enteredPin = ""
                        }
                    }
                }
            }
        }

        LaunchedEffect(uiState.coordinator.overlayModalActionNonce) {
            if (uiState.coordinator.overlayModalActionNonce == 0 || activeReq == null) return@LaunchedEffect
            when (uiState.coordinator.overlayModalLastAction) {
                ModalGamepadCommand.LEFT -> focusedKeyIdx = (focusedKeyIdx - 1).mod(keys.size)
                ModalGamepadCommand.RIGHT -> focusedKeyIdx = (focusedKeyIdx + 1).mod(keys.size)
                ModalGamepadCommand.UP -> focusedKeyIdx = (focusedKeyIdx - 3).mod(keys.size)
                ModalGamepadCommand.DOWN -> focusedKeyIdx = (focusedKeyIdx + 3).mod(keys.size)
                ModalGamepadCommand.CONFIRM -> pressKey(keys[focusedKeyIdx])
                ModalGamepadCommand.SECONDARY -> pressKey("CLR")
                ModalGamepadCommand.BACK -> viewModel.dismissParentalPinModal()
                else -> Unit
            }
        }

        val (title, subtitle) = remember(req.purpose) {
            when (req.purpose) {
                ParentalPinPurpose.SETUP_PIN -> "CREATE 4-DIGIT PARENT PIN" to "Stored encrypted on device — never exported in plaintext backups"
                ParentalPinPurpose.CHANGE_PIN -> "VERIFY CURRENT PARENT PIN" to "Enter your existing 4-digit PIN first"
                ParentalPinPurpose.EXIT_CHILD_MODE -> "PARENT PIN TO EXIT CHILD MODE" to "Enter 4-digit Parent PIN to unlock full library & settings"
                ParentalPinPurpose.EXTEND_TIME_LOCK -> "PARENT PIN TO ADD SCREEN TIME" to "Unlock +${req.targetProfileIndex} minutes for Child Mode"
                ParentalPinPurpose.UNLOCK_KID_LAUNCH_ERROR_FIX -> "PARENT PIN TO FIX LAUNCH" to "Unlock emulator & ROM troubleshooting options"
                ParentalPinPurpose.ENTER_CHILD_HANDOFF,
                ParentalPinPurpose.UNLOCK_SETTINGS -> "ENTER 4-DIGIT PARENT PIN" to "Verify parent access"
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(InfinityColors.ModalScrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { viewModel.dismissParentalPinModal() }
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            InfinityCard(
                accent = accent,
                containerColor = InfinityColors.ModalSurfaceTop,
                containerBottomColor = InfinityColors.ModalSurfaceBottom,
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier
                    .widthIn(max = 380.dp)
                    .fillMaxWidth()
                    .clickable(enabled = false) {}
                    .testTag("parent_pin_pad_modal")
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            InfinityIconBadge(icon = Icons.Rounded.Lock, accent = accent, isFocused = true, size = 34.dp)
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary
                            )
                        }
                        InfinityCard(
                            onClick = { viewModel.dismissParentalPinModal() },
                            cornerRadius = 10.dp,
                            contentPadding = PaddingValues(7.dp),
                            modifier = Modifier.testTag("parent_pin_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Cancel PIN",
                                tint = InfinityColors.TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = InfinityColors.TextSecondary,
                        textAlign = TextAlign.Center
                    )

                    // 4 PIN Dots
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        repeat(4) { dotIdx ->
                            val filled = dotIdx < enteredPin.length
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(if (filled) accent else InfinityColors.ObsidianContainer)
                                    .border(1.5.dp, if (filled) accent else InfinityColors.HairlineBorder, CircleShape)
                            )
                        }
                    }

                    req.errorMessage?.takeIf { it.isNotBlank() }?.let { errMsg ->
                        Text(
                            text = errMsg,
                            style = MaterialTheme.typography.labelMedium,
                            color = InfinityColors.Warning,
                            textAlign = TextAlign.Center
                        )
                    }

                    // 3x4 Keypad
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (row in 0 until 4) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                for (col in 0 until 3) {
                                    val kIdx = row * 3 + col
                                    val label = keys[kIdx]
                                    val keyAccent = when (label) {
                                        "OK" -> InfinityColors.EnabledGreen
                                        "CLR" -> InfinityColors.Warning
                                        else -> accent
                                    }
                                    ConsoleFocusItem(
                                        focusKey = "pin_key_$label",
                                        isSelected = focusedKeyIdx == kIdx,
                                        isControllerMode = isControllerMode,
                                        accent = keyAccent,
                                        focusedScale = 1.05f,
                                        onFocused = { focusedKeyIdx = kIdx },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clickable {
                                                focusedKeyIdx = kIdx
                                                pressKey(label)
                                            }
                                            .testTag("pin_key_$label")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            when (label) {
                                                "CLR" -> Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                                    contentDescription = "Backspace",
                                                    tint = InfinityColors.Warning,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                "OK" -> Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = "Confirm PIN",
                                                    tint = InfinityColors.EnabledGreen,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                else -> Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontFamily = InfinityMonoFont,
                                                    fontWeight = FontWeight.Bold,
                                                    color = InfinityColors.TextPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChildModeHandoffHostModal(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel,
    onRequestDefaultHomeRole: () -> Unit
) {
    val visible = uiState.coordinator.activeOverlayModalKey == "child_handoff_modal"
    AnimatedVisibility(
        visible = visible,
        enter = ConsoleMotion.backdropEnterTransition(),
        exit = ConsoleMotion.backdropExitTransition()
    ) {
        BackHandler { viewModel.setActiveOverlayModal(null) }
        val accent = InfinityColors.WizardCoral
        val isControllerMode = uiState.coordinator.inputMode == InputMode.CONTROLLER
        val profiles = uiState.settings.childProfiles
        var selectedProfileIdx by remember { mutableIntStateOf(0) }
        var focusedRow by remember { mutableIntStateOf(0) } // 0..2 profiles, 3 = allowlist, 4 = start

        LaunchedEffect(uiState.coordinator.overlayModalActionNonce) {
            if (uiState.coordinator.overlayModalActionNonce == 0) return@LaunchedEffect
            when (uiState.coordinator.overlayModalLastAction) {
                ModalGamepadCommand.UP, ModalGamepadCommand.LEFT -> {
                    focusedRow = (focusedRow - 1).mod(5)
                    if (focusedRow in 0..2) selectedProfileIdx = focusedRow
                }
                ModalGamepadCommand.DOWN, ModalGamepadCommand.RIGHT -> {
                    focusedRow = (focusedRow + 1).mod(5)
                    if (focusedRow in 0..2) selectedProfileIdx = focusedRow
                }
                ModalGamepadCommand.CONFIRM -> {
                    when (focusedRow) {
                        in 0..2 -> {
                            selectedProfileIdx = focusedRow
                            viewModel.activateChildModeProfile(focusedRow)
                        }
                        3 -> viewModel.setActiveOverlayModal("child_batch_allowlist_modal")
                        4 -> viewModel.activateChildModeProfile(selectedProfileIdx)
                    }
                }
                ModalGamepadCommand.BACK -> viewModel.setActiveOverlayModal(null)
                else -> Unit
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(InfinityColors.ModalScrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { viewModel.setActiveOverlayModal(null) }
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            InfinityCard(
                accent = accent,
                containerColor = InfinityColors.ModalSurfaceTop,
                containerBottomColor = InfinityColors.ModalSurfaceBottom,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .clickable(enabled = false) {}
                    .testTag("child_mode_handoff_modal")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            InfinityIconBadge(icon = Icons.Rounded.ChildCare, accent = accent, isFocused = true)
                            Column {
                                Text(
                                    text = "HAND OFF TO CHILD MODE",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = InfinityColors.TextPrimary
                                )
                                Text(
                                    text = "Stays locked across reboots until unlocked with your 4-digit Parent PIN",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InfinityColors.TextSecondary
                                )
                            }
                        }
                        InfinityCard(
                            onClick = { viewModel.setActiveOverlayModal(null) },
                            cornerRadius = 10.dp,
                            contentPadding = PaddingValues(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close",
                                tint = InfinityColors.TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (!uiState.isDefaultHomeLauncher) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(InfinityColors.Warning.copy(alpha = 0.14f))
                                .border(1.dp, InfinityColors.Warning.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .padding(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = InfinityColors.Warning,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Home Button Escape Guard",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = InfinityColors.TextPrimary
                                )
                                Text(
                                    text = "Set Infinity Launcher as Default Home so pressing Home stays inside Child Mode.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InfinityColors.TextSecondary
                                )
                            }
                            InfinityCard(
                                onClick = onRequestDefaultHomeRole,
                                accent = InfinityColors.Warning,
                                cornerRadius = 999.dp,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("child_handoff_set_default_home")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Home,
                                        contentDescription = null,
                                        tint = InfinityColors.Warning,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Set Home",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = InfinityColors.TextPrimary
                                    )
                                }
                            }
                        }
                    }

                    profiles.forEachIndexed { idx, profile ->
                        val pAccent = InfinityColors.parseHexColorOrNull(profile.accentHex) ?: accent
                        val allowedGameCount = remember(
                            idx,
                            uiState.rawUnfilteredGames,
                            uiState.rawUnfilteredPlatforms,
                            uiState.rawUnfilteredCollections
                        ) {
                            val platSet = uiState.rawUnfilteredPlatforms
                                .filter { it.platform.childAllowedMask.hasChildProfile(idx) }
                                .map { it.platform.id }
                                .toSet()
                            uiState.rawUnfilteredGames.count {
                                !it.isHidden && (it.platformId in platSet || it.childAllowedMask.hasChildProfile(idx))
                            }
                        }
                        ConsoleFocusItem(
                            focusKey = "child_profile_handoff_$idx",
                            isSelected = focusedRow == idx,
                            isControllerMode = isControllerMode,
                            accent = pAccent,
                            focusedScale = 1.02f,
                            onFocused = {
                                focusedRow = idx
                                selectedProfileIdx = idx
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    focusedRow = idx
                                    selectedProfileIdx = idx
                                }
                                .testTag("child_handoff_profile_$idx")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                InfinityIconBadge(
                                    icon = childProfileAvatarIcon(profile.resolvedIcon),
                                    accent = pAccent,
                                    isFocused = selectedProfileIdx == idx,
                                    size = 38.dp,
                                    iconSize = 20.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = profile.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = InfinityColors.TextPrimary
                                        )
                                        InfinityPillBadge(
                                            text = profile.resolvedKidWorld.shortLabel,
                                            accent = pAccent,
                                            compact = true
                                        )
                                    }
                                    val limitLabel = if (profile.hasPlaytimeLimit) {
                                        "${profile.playtimeLimitMinutes}m screen time"
                                    } else {
                                        "Unlimited screen time"
                                    }
                                    val volLabel = if (profile.hasVolumeCap) {
                                        "Max ${profile.maxVolumePercent}% volume"
                                    } else {
                                        "No volume cap"
                                    }
                                    Text(
                                        text = "$limitLabel • $volLabel • $allowedGameCount+ approved games",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InfinityColors.TextSecondary
                                    )
                                }
                                InfinityPillBadge(
                                    text = if (selectedProfileIdx == idx) "SELECTED" else "SELECT",
                                    accent = pAccent,
                                    filled = selectedProfileIdx == idx
                                )
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ConsoleFocusItem(
                            focusKey = "child_manage_allowlist_btn",
                            isSelected = focusedRow == 3,
                            isControllerMode = isControllerMode,
                            accent = InfinityColors.HolographicCyan,
                            focusedScale = 1.02f,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { viewModel.setActiveOverlayModal("child_batch_allowlist_modal") }
                                .testTag("child_open_batch_allowlist_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 11.dp, horizontal = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.PlaylistAddCheck,
                                    contentDescription = null,
                                    tint = InfinityColors.HolographicCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Approved Games & Apps",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = InfinityColors.TextPrimary
                                )
                            }
                        }

                        NeonGradientActionPill(
                            label = "Start ${profiles.getOrNull(selectedProfileIdx)?.name ?: "Child Mode"}",
                            leadingIcon = Icons.Rounded.ChildCare,
                            buttonGlyph = "A",
                            accent = accent,
                            onClick = { viewModel.activateChildModeProfile(selectedProfileIdx) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("child_activate_handoff_button")
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ChildBatchAllowlistHostModal(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel
) {
    val visible = uiState.coordinator.activeOverlayModalKey == "child_batch_allowlist_modal"
    AnimatedVisibility(
        visible = visible,
        enter = ConsoleMotion.backdropEnterTransition(),
        exit = ConsoleMotion.backdropExitTransition()
    ) {
        val dismissTarget = if (uiState.coordinator.activeSection == FrontendSection.SETTINGS) {
            null
        } else {
            "child_handoff_modal"
        }
        BackHandler { viewModel.setActiveOverlayModal(dismissTarget) }
        val initialProfile = uiState.coordinator.childAllowlistInitialProfileIndex
            .coerceIn(0, (uiState.settings.childProfiles.size - 1).coerceAtLeast(0))
        var profileIdx by remember(initialProfile) { mutableIntStateOf(initialProfile) }
        var tabIdx by remember { mutableIntStateOf(0) } // 0=Consoles, 1=Collections, 2=Games, 3=Android Apps
        var focusedItemIdx by remember { mutableIntStateOf(0) }
        val isControllerMode = uiState.coordinator.inputMode == InputMode.CONTROLLER
        val profiles = uiState.settings.childProfiles
        val activeProfile = profiles.getOrNull(profileIdx)
        val accent = InfinityColors.parseHexColorOrNull(activeProfile?.accentHex) ?: InfinityColors.WizardCoral
        val tabTitles = remember { listOf("Consoles", "Collections", "Games", "Android Apps") }

        val consoles = remember(uiState.rawUnfilteredPlatforms) {
            uiState.rawUnfilteredPlatforms.filter { it.gameCount > 0 && it.platform.id != "android" }
        }
        val manualCollections = uiState.rawUnfilteredCollections
        val games = remember(uiState.rawUnfilteredGames) {
            uiState.rawUnfilteredGames.filter { !it.isHidden }.sortedBy { it.title.lowercase() }
        }
        val apps = remember(uiState.rawUnfilteredAndroidApps) {
            uiState.rawUnfilteredAndroidApps.filter { !it.isHidden }.sortedBy { it.label.lowercase() }
        }

        val currentCount = when (tabIdx) {
            0 -> consoles.size
            1 -> manualCollections.size
            2 -> games.size
            else -> apps.size
        }

        LaunchedEffect(tabIdx, profileIdx) {
            focusedItemIdx = 0
        }

        LaunchedEffect(uiState.coordinator.overlayModalActionNonce) {
            if (uiState.coordinator.overlayModalActionNonce == 0) return@LaunchedEffect
            when (uiState.coordinator.overlayModalLastAction) {
                ModalGamepadCommand.PREV_TAB, ModalGamepadCommand.LEFT -> {
                    val step = com.infinityfe.app.ui.input.stepClampedIndex(tabIdx, tabTitles.size, -1)
                    if (step.didMove) {
                        tabIdx = step.nextIndex
                    } else {
                        com.infinityfe.app.ui.input.ControllerFeedback.markBoundaryBump()
                    }
                }
                ModalGamepadCommand.NEXT_TAB, ModalGamepadCommand.RIGHT -> {
                    val step = com.infinityfe.app.ui.input.stepClampedIndex(tabIdx, tabTitles.size, 1)
                    if (step.didMove) {
                        tabIdx = step.nextIndex
                    } else {
                        com.infinityfe.app.ui.input.ControllerFeedback.markBoundaryBump()
                    }
                }
                ModalGamepadCommand.SECONDARY -> {
                    profileIdx = (profileIdx + 1).mod(profiles.size.coerceAtLeast(1))
                }
                ModalGamepadCommand.UP -> if (currentCount > 0) {
                    focusedItemIdx = (focusedItemIdx - 1).coerceAtLeast(0)
                }
                ModalGamepadCommand.DOWN -> if (currentCount > 0) {
                    focusedItemIdx = (focusedItemIdx + 1).coerceAtMost(currentCount - 1)
                }
                ModalGamepadCommand.CONFIRM -> {
                    when (tabIdx) {
                        0 -> consoles.getOrNull(focusedItemIdx)?.let {
                            viewModel.togglePlatformChildAllowed(it.platform.id, profileIdx)
                        }
                        1 -> manualCollections.getOrNull(focusedItemIdx)?.let {
                            viewModel.toggleCollectionChildAllowed(it.collection.id, profileIdx)
                        }
                        2 -> games.getOrNull(focusedItemIdx)?.let {
                            viewModel.toggleGameChildAllowed(it.id, profileIdx)
                        }
                        3 -> apps.getOrNull(focusedItemIdx)?.let {
                            viewModel.toggleAndroidAppChildAllowed(it.packageName, profileIdx)
                        }
                    }
                }
                ModalGamepadCommand.BACK -> viewModel.setActiveOverlayModal(dismissTarget)
                else -> Unit
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(InfinityColors.ModalScrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { viewModel.setActiveOverlayModal(null) }
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            InfinityCard(
                accent = accent,
                containerColor = InfinityColors.ModalSurfaceTop,
                containerBottomColor = InfinityColors.ModalSurfaceBottom,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .clickable(enabled = false) {}
                    .testTag("child_batch_allowlist_modal")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "APPROVED CHILD MODE CONTENT",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary
                            )
                            Text(
                                text = "Allow whole consoles, collections, individual games, or safe Android apps",
                                style = MaterialTheme.typography.bodySmall,
                                color = InfinityColors.TextSecondary
                            )
                        }
                        InfinityCard(
                            onClick = { viewModel.setActiveOverlayModal(dismissTarget) },
                            cornerRadius = 10.dp,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = "Done",
                                style = MaterialTheme.typography.labelLarge,
                                color = accent
                            )
                        }
                    }

                    // Profile Switcher
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        profiles.forEachIndexed { pIdx, p ->
                            val pColor = InfinityColors.parseHexColorOrNull(p.accentHex) ?: accent
                            InfinityCard(
                                isSelected = pIdx == profileIdx,
                                accent = pColor,
                                cornerRadius = 999.dp,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                onClick = { profileIdx = pIdx },
                                modifier = Modifier.testTag("allowlist_profile_tab_$pIdx")
                            ) {
                                Text(
                                    text = p.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (pIdx == profileIdx) pColor else InfinityColors.TextSecondary
                                )
                            }
                        }
                    }

                    // 4 Content Tier Tabs
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        tabTitles.forEachIndexed { tIdx, label ->
                            InfinityCard(
                                isSelected = tIdx == tabIdx,
                                accent = accent,
                                cornerRadius = 10.dp,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                onClick = { tabIdx = tIdx },
                                modifier = Modifier.testTag("allowlist_tier_tab_$tIdx")
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (tIdx == tabIdx) InfinityColors.TextPrimary else InfinityColors.TextSecondary
                                )
                            }
                        }
                    }

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 160.dp, max = 280.dp)
                    ) {
                        when (tabIdx) {
                            0 -> itemsIndexed(consoles, key = { _, c -> "allow_plat_${c.platform.id}" }) { idx, item ->
                                val checked = item.platform.childAllowedMask.hasChildProfile(profileIdx)
                                AllowlistCheckRow(
                                    key = "plat_${item.platform.id}",
                                    title = item.platform.displayName,
                                    subtitle = "${item.gameCount} games",
                                    checked = checked,
                                    isSelected = idx == focusedItemIdx,
                                    isControllerMode = isControllerMode,
                                    accent = accent,
                                    onToggle = {
                                        focusedItemIdx = idx
                                        viewModel.togglePlatformChildAllowed(item.platform.id, profileIdx)
                                    }
                                )
                            }
                            1 -> itemsIndexed(manualCollections, key = { _, c -> "allow_col_${c.collection.id}" }) { idx, item ->
                                val checked = item.collection.childAllowedMask.hasChildProfile(profileIdx)
                                AllowlistCheckRow(
                                    key = "col_${item.collection.id}",
                                    title = item.collection.name,
                                    subtitle = "${item.gameCount} games",
                                    checked = checked,
                                    isSelected = idx == focusedItemIdx,
                                    isControllerMode = isControllerMode,
                                    accent = accent,
                                    onToggle = {
                                        focusedItemIdx = idx
                                        viewModel.toggleCollectionChildAllowed(item.collection.id, profileIdx)
                                    }
                                )
                            }
                            2 -> itemsIndexed(games, key = { _, g -> "allow_game_${g.id}" }) { idx, g ->
                                val checked = g.childAllowedMask.hasChildProfile(profileIdx)
                                AllowlistCheckRow(
                                    key = "game_${g.id}",
                                    title = g.title,
                                    subtitle = g.platformId.uppercase(),
                                    checked = checked,
                                    isSelected = idx == focusedItemIdx,
                                    isControllerMode = isControllerMode,
                                    accent = accent,
                                    onToggle = {
                                        focusedItemIdx = idx
                                        viewModel.toggleGameChildAllowed(g.id, profileIdx)
                                    }
                                )
                            }
                            else -> itemsIndexed(apps, key = { _, a -> "allow_app_${a.packageName}" }) { idx, a ->
                                val checked = a.childAllowedMask.hasChildProfile(profileIdx)
                                AllowlistCheckRow(
                                    key = "app_${a.packageName}",
                                    title = a.label,
                                    subtitle = a.packageName,
                                    checked = checked,
                                    isSelected = idx == focusedItemIdx,
                                    isControllerMode = isControllerMode,
                                    accent = accent,
                                    onToggle = {
                                        focusedItemIdx = idx
                                        viewModel.toggleAndroidAppChildAllowed(a.packageName, profileIdx)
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

@Composable
private fun AllowlistCheckRow(
    key: String,
    title: String,
    subtitle: String,
    checked: Boolean,
    isSelected: Boolean,
    isControllerMode: Boolean,
    accent: Color,
    onToggle: () -> Unit
) {
    ConsoleFocusItem(
        focusKey = "allowlist_$key",
        isSelected = isSelected,
        isControllerMode = isControllerMode,
        accent = accent,
        focusedScale = 1.015f,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = if (checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                contentDescription = if (checked) "Allowed" else "Blocked",
                tint = if (checked) InfinityColors.EnabledGreen else InfinityColors.TextMuted,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = InfinityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (checked) {
                InfinityPillBadge(text = "ALLOWED", accent = InfinityColors.EnabledGreen, compact = true)
            }
        }
    }
}

@Composable
fun ChildScreenTimeWarningBanner(
    status: ChildPlaytimeStatus?,
    modifier: Modifier = Modifier
) {
    val visible = status != null && status.isWarningVisible
    AnimatedVisibility(visible = visible, modifier = modifier) {
        val current = status ?: return@AnimatedVisibility
        val isUrgent60s = current.phase == ChildPlaytimePhase.MID_EMULATOR_60S_SAVE_WARNING ||
            current.remainingSeconds <= 60L
        val tint = if (isUrgent60s) InfinityColors.Danger else InfinityColors.Warning
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(InfinityColors.OledBlack.copy(alpha = 0.88f))
                .border(1.5.dp, tint, RoundedCornerShape(999.dp))
                .padding(horizontal = 14.dp, vertical = 6.dp)
                .testTag("child_screen_time_warning_banner")
        ) {
            Icon(
                imageVector = Icons.Rounded.HourglassEmpty,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (isUrgent60s) {
                    "SAVE YOUR GAME! ${current.formattedRemaining()}"
                } else {
                    "${current.profileName}: ${current.formattedRemaining()}"
                },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = InfinityColors.TextPrimary
            )
        }
    }
}

@Composable
fun ChildScreenTimeLockedHostOverlay(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel
) {
    val locked = uiState.settings.isChildModeActive && uiState.childPlaytimeStatus?.isLockedOut == true
    AnimatedVisibility(
        visible = locked,
        enter = ConsoleMotion.backdropEnterTransition(),
        exit = ConsoleMotion.backdropExitTransition()
    ) {
        BackHandler {
            // Prevent child from backing out of screen-time lock without Parent PIN
        }
        val activeProfile = uiState.settings.activeChildProfile
        val profileName = activeProfile?.name ?: "Child Mode"
        val usesBedtimeKidTheme = activeProfile?.usesKidOsChrome == true
        val starGold = Color(0xFFFBBF24)
        val bedtimeNavyTop = Color(0xFF10193A)
        val bedtimeNavyBot = Color(0xFF070C1F)
        val accent = if (usesBedtimeKidTheme) starGold else InfinityColors.WizardCoral
        val isControllerMode = uiState.coordinator.inputMode == InputMode.CONTROLLER
        var focusedBtn by remember { mutableIntStateOf(0) } // 0 = +15m, 1 = +30m, 2 = Exit Child Mode

        LaunchedEffect(uiState.coordinator.overlayModalActionNonce) {
            if (uiState.coordinator.overlayModalActionNonce == 0 ||
                uiState.coordinator.pinModalRequest != null
            ) return@LaunchedEffect
            when (uiState.coordinator.overlayModalLastAction) {
                ModalGamepadCommand.LEFT, ModalGamepadCommand.UP -> focusedBtn = (focusedBtn - 1).mod(3)
                ModalGamepadCommand.RIGHT, ModalGamepadCommand.DOWN -> focusedBtn = (focusedBtn + 1).mod(3)
                ModalGamepadCommand.CONFIRM -> {
                    when (focusedBtn) {
                        0 -> viewModel.requestExtendChildScreenTimeWithPin(15)
                        1 -> viewModel.requestExtendChildScreenTimeWithPin(30)
                        2 -> viewModel.requestParentalPinModal(
                            ParentalPinPurpose.EXIT_CHILD_MODE,
                            uiState.settings.activeChildProfileIndex
                        )
                    }
                }
                else -> Unit
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (usesBedtimeKidTheme) bedtimeNavyBot.copy(alpha = 0.97f)
                    else InfinityColors.OledBlack.copy(alpha = 0.96f)
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
                .padding(24.dp)
                .testTag(if (usesBedtimeKidTheme) "child_bedtime_star_locked_overlay" else "child_screen_time_locked_overlay"),
            contentAlignment = Alignment.Center
        ) {
            if (usesBedtimeKidTheme) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                starGold.copy(alpha = 0.20f),
                                Color(0xFF818CF8).copy(alpha = 0.10f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.25f),
                            radius = size.maxDimension * 0.55f
                        ),
                        radius = size.maxDimension * 0.55f,
                        center = Offset(size.width * 0.5f, size.height * 0.25f)
                    )
                    val twinkleSpots = listOf(
                        0.12f to 0.18f, 0.22f to 0.34f, 0.16f to 0.72f,
                        0.84f to 0.20f, 0.76f to 0.36f, 0.88f to 0.70f,
                        0.34f to 0.14f, 0.66f to 0.16f
                    )
                    twinkleSpots.forEachIndexed { idx, (rx, ry) ->
                        val r = if (idx % 2 == 0) 6.dp.toPx() else 4.dp.toPx()
                        drawFourPointSparkle(
                            center = Offset(size.width * rx, size.height * ry),
                            radius = r,
                            color = starGold.copy(alpha = 0.42f)
                        )
                    }
                }
            }

            InfinityCard(
                accent = accent,
                containerColor = if (usesBedtimeKidTheme) bedtimeNavyTop else InfinityColors.ModalSurfaceTop,
                containerBottomColor = if (usesBedtimeKidTheme) bedtimeNavyBot else InfinityColors.ModalSurfaceBottom,
                cornerRadius = if (usesBedtimeKidTheme) 28.dp else 18.dp,
                contentPadding = PaddingValues(24.dp),
                modifier = Modifier
                    .widthIn(max = 540.dp)
                    .fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (usesBedtimeKidTheme) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(starGold.copy(alpha = 0.18f))
                                .border(2.5.dp, starGold.copy(alpha = 0.80f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NightsStay,
                                contentDescription = "Bedtime Star Moon",
                                tint = starGold,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                        Text(
                            text = "Great Playing, $profileName!",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Time for a Break — Your games are safely tucked in until next time.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color(0xFFCBD5E1),
                            textAlign = TextAlign.Center
                        )
                        InfinityPillBadge(
                            text = "ASK PARENT FOR PIN",
                            accent = starGold,
                            filled = false
                        )
                    } else {
                        InfinityIconBadge(
                            icon = Icons.Rounded.HourglassEmpty,
                            accent = accent,
                            isFocused = true,
                            size = 52.dp,
                            iconSize = 26.dp
                        )
                        Text(
                            text = "SCREEN TIME IS UP",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary
                        )
                        Text(
                            text = "$profileName's play timer has finished. Ask a parent to add more time or unlock the device.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InfinityColors.TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ConsoleFocusItem(
                            focusKey = "time_up_add_15",
                            isSelected = focusedBtn == 0,
                            isControllerMode = isControllerMode,
                            accent = InfinityColors.EnabledGreen,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { viewModel.requestExtendChildScreenTimeWithPin(15) }
                                .testTag("child_lock_extend_15_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 11.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreTime,
                                    contentDescription = null,
                                    tint = InfinityColors.EnabledGreen,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "+15 Min",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = InfinityColors.TextPrimary
                                )
                            }
                        }

                        ConsoleFocusItem(
                            focusKey = "time_up_add_30",
                            isSelected = focusedBtn == 1,
                            isControllerMode = isControllerMode,
                            accent = InfinityColors.HolographicCyan,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { viewModel.requestExtendChildScreenTimeWithPin(30) }
                                .testTag("child_lock_extend_30_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 11.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreTime,
                                    contentDescription = null,
                                    tint = InfinityColors.HolographicCyan,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "+30 Min",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = InfinityColors.TextPrimary
                                )
                            }
                        }

                        ConsoleFocusItem(
                            focusKey = "time_up_exit_child",
                            isSelected = focusedBtn == 2,
                            isControllerMode = isControllerMode,
                            accent = accent,
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    viewModel.requestParentalPinModal(
                                        ParentalPinPurpose.EXIT_CHILD_MODE,
                                        uiState.settings.activeChildProfileIndex
                                    )
                                }
                                .testTag("child_lock_exit_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 11.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LockOpen,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "Exit Child",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = InfinityColors.TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
