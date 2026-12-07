package com.infinityfe.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.db.CustomEmulatorEntity
import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.display.ModalGamepadCommand
import com.infinityfe.app.emulator.DetectedRetroArchCore
import com.infinityfe.app.emulator.LaunchUriMode
import com.infinityfe.app.emulator.RetroArchCorePreset
import com.infinityfe.app.emulator.builtInRetroArchCorePresets
import com.infinityfe.app.emulator.filterCorePresets
import com.infinityfe.app.emulator.filterDetectedCores
import com.infinityfe.app.emulator.formatReadableStoragePath
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.smartCenterScrollToItem
import java.util.UUID

private enum class CustomEmuSubPicker {
    NONE,
    APP_PICKER,
    CORE_PICKER,
    PLATFORM_PICKER
}

private sealed class CustomCoreEntry(
    val key: String,
    val title: String,
    val subtitle: String,
    val corePath: String,
    val badge: String,
    val defaultProfileName: String
) {
    class Detected(core: DetectedRetroArchCore) : CustomCoreEntry(
        key = "det_${core.coreBaseName}_${core.coreFileName}",
        title = core.displayName,
        subtitle = "${core.coreFileName} • ${core.sourceLabel}",
        corePath = core.corePath,
        badge = "Detected",
        defaultProfileName = core.displayName
    )

    class Preset(preset: RetroArchCorePreset) : CustomCoreEntry(
        key = "pre_${preset.id}",
        title = preset.displayName,
        subtitle = "${preset.coreFileName} • ${preset.platformIds.take(4).joinToString(", ").uppercase()}",
        corePath = preset.corePath,
        badge = "Preset",
        defaultProfileName = "RetroArch (${preset.displayName})"
    )
}

private val COMMON_EXTRA_KEYS = listOf(
    "AutoStartFile",
    "bootPath",
    "GAMEPATH",
    "GamePath",
    "ROM",
    "AppStartParameters"
)

private fun uriModeDisplayName(mode: LaunchUriMode): String = when (mode) {
    LaunchUriMode.CONTENT_URI_DATA -> "Content URI (Standard)"
    LaunchUriMode.POSIX_PATH_EXTRA -> "POSIX Path Extra"
    LaunchUriMode.URI_STRING_EXTRA -> "URI String Extra"
    LaunchUriMode.RETROARCH_CORE -> "RetroArch Libretro Core"
}

/**
 * Controller-first Custom Emulator profile editor with zero manual path, package ID,
 * or CSV slug typing: uses an Installed App Picker, an in-app RetroArch Core Selector
 * (detected on-device cores + built-in core presets), and a multi-select Console Checklist.
 */
@Composable
fun CustomEmulatorDialog(
    initial: CustomEmulatorEntity? = null,
    installedApps: List<AndroidAppInfo> = emptyList(),
    detectedCores: List<DetectedRetroArchCore> = emptyList(),
    platforms: List<PlatformEntity> = emptyList(),
    isControllerMode: Boolean = false,
    buttonGlyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.XBOX,
    activeTextEditId: String? = null,
    modalActionNonce: Int = 0,
    modalLastAction: ModalGamepadCommand? = null,
    onSetActiveOverlayModal: (String?) -> Unit = {},
    onBeginTextEdit: (String) -> Unit = {},
    onEndTextEdit: (String?) -> Unit = {},
    onTouchInput: () -> Unit = {},
    onDismiss: () -> Unit,
    onSave: (CustomEmulatorEntity) -> Unit
) {
    val accent = LocalAccentColor.current
    val glyphs = buttonGlyphsFor(buttonGlyphStyle)

    var name by remember { mutableStateOf(initial?.name ?: "") }
    var packageName by remember { mutableStateOf(initial?.packageName ?: "") }
    var activityName by remember { mutableStateOf(initial?.activityName ?: "") }
    var action by remember { mutableStateOf(initial?.action ?: "android.intent.action.VIEW") }
    var uriMode by remember {
        mutableStateOf(
            runCatching { LaunchUriMode.valueOf(initial?.uriMode ?: "CONTENT_URI_DATA") }
                .getOrDefault(LaunchUriMode.CONTENT_URI_DATA)
        )
    }
    var pathExtraKey by remember { mutableStateOf(initial?.pathExtraKey ?: "AutoStartFile") }
    var corePath by remember { mutableStateOf(initial?.corePath ?: "") }
    var selectedPlatformIds by remember {
        mutableStateOf(
            initial?.supportedPlatformIdsCsv
                ?.split(',')
                ?.map { it.trim().lowercase() }
                ?.filter { it.isNotEmpty() }
                ?.toSet()
                ?: emptySet()
        )
    }
    var usesDualScreen by remember { mutableStateOf(initial?.usesDualScreen ?: false) }
    var showAdvancedIntent by remember {
        mutableStateOf(!initial?.activityName.isNullOrBlank())
    }

    var subPicker by remember { mutableStateOf(CustomEmuSubPicker.NONE) }
    var subSearchQuery by remember(subPicker) { mutableStateOf("") }
    var subFocusIndex by remember(subPicker) { mutableIntStateOf(0) }
    val subListState = rememberLazyListState()

    val corePresets = remember { builtInRetroArchCorePresets() }
    val sortedApps = remember(installedApps) {
        installedApps.sortedBy { it.label.lowercase() }
    }
    val sortedPlatforms = remember(platforms) {
        platforms.sortedBy { it.displayName.lowercase() }
    }

    val filteredApps = remember(sortedApps, subSearchQuery) {
        val q = subSearchQuery.trim()
        sortedApps.filter { app ->
            q.isEmpty() ||
                app.label.contains(q, ignoreCase = true) ||
                app.packageName.contains(q, ignoreCase = true)
        }
    }
    val combinedCores = remember(detectedCores, corePresets, subSearchQuery) {
        val filteredDetected = filterDetectedCores(detectedCores, subSearchQuery)
        val detectedFileNames = filteredDetected.map { it.coreFileName.lowercase() }.toSet()
        val filteredPresets = filterCorePresets(corePresets, subSearchQuery)
            .filterNot { it.coreFileName.lowercase() in detectedFileNames }
        filteredDetected.map(CustomCoreEntry::Detected) + filteredPresets.map(CustomCoreEntry::Preset)
    }
    val filteredPlatforms = remember(sortedPlatforms, subSearchQuery) {
        val q = subSearchQuery.trim()
        sortedPlatforms.filter { p ->
            q.isEmpty() ||
                p.displayName.contains(q, ignoreCase = true) ||
                p.shortName.contains(q, ignoreCase = true) ||
                p.id.contains(q, ignoreCase = true)
        }
    }

    val itemKeys = remember(uriMode, showAdvancedIntent) {
        buildList {
            add("app")
            add("name")
            add("uri_mode")
            if (uriMode == LaunchUriMode.POSIX_PATH_EXTRA || uriMode == LaunchUriMode.URI_STRING_EXTRA) {
                add("extra_key")
            }
            if (uriMode == LaunchUriMode.RETROARCH_CORE) {
                add("core_picker")
            }
            add("platforms")
            add("dual_screen")
            add("toggle_advanced")
            if (showAdvancedIntent) {
                add("activity")
                add("action")
            }
            add("save")
            add("cancel")
        }
    }

    var focusIndex by remember { mutableIntStateOf(0) }
    focusIndex = focusIndex.coerceIn(0, itemKeys.lastIndex)

    val subTotalCount = when (subPicker) {
        CustomEmuSubPicker.NONE -> 0
        CustomEmuSubPicker.APP_PICKER -> 1 + filteredApps.size
        CustomEmuSubPicker.CORE_PICKER -> 1 + combinedCores.size
        CustomEmuSubPicker.PLATFORM_PICKER -> 3 + filteredPlatforms.size
    }
    if (subTotalCount > 0) {
        subFocusIndex = subFocusIndex.coerceIn(0, subTotalCount - 1)
    }

    val saveProfile = {
        if (name.isNotBlank() && packageName.isNotBlank()) {
            onSave(
                CustomEmulatorEntity(
                    id = initial?.id ?: "custom_${UUID.randomUUID().toString().take(8)}",
                    name = name.trim(),
                    packageName = packageName.trim(),
                    activityName = activityName.trim(),
                    action = action.trim().ifEmpty { "android.intent.action.VIEW" },
                    uriMode = uriMode.name,
                    pathExtraKey = if (uriMode == LaunchUriMode.POSIX_PATH_EXTRA || uriMode == LaunchUriMode.URI_STRING_EXTRA) {
                        pathExtraKey.trim().takeIf { it.isNotEmpty() }
                    } else null,
                    corePath = if (uriMode == LaunchUriMode.RETROARCH_CORE) {
                        corePath.trim().takeIf { it.isNotEmpty() }
                    } else null,
                    supportedPlatformIdsCsv = selectedPlatformIds.sorted().joinToString(","),
                    usesDualScreen = usesDualScreen
                )
            )
        }
    }

    DisposableEffect(Unit) {
        onSetActiveOverlayModal("custom_emulator")
        onDispose { onSetActiveOverlayModal(null) }
    }

    LaunchedEffect(subPicker, subFocusIndex, isControllerMode) {
        if (isControllerMode && subPicker != CustomEmuSubPicker.NONE) {
            val headerOffset = when (subPicker) {
                CustomEmuSubPicker.APP_PICKER -> 1
                CustomEmuSubPicker.CORE_PICKER -> 1
                CustomEmuSubPicker.PLATFORM_PICKER -> 3
                CustomEmuSubPicker.NONE -> 0
            }
            val listIdx = subFocusIndex - headerOffset
            if (listIdx >= 0) {
                subListState.smartCenterScrollToItem(listIdx)
            }
        }
    }

    var handledNonce by remember { mutableIntStateOf(modalActionNonce) }
    LaunchedEffect(modalActionNonce) {
        if (modalActionNonce > handledNonce) {
            handledNonce = modalActionNonce
            if (subPicker != CustomEmuSubPicker.NONE) {
                when (modalLastAction) {
                    ModalGamepadCommand.UP -> subFocusIndex = (subFocusIndex - 1).coerceAtLeast(0)
                    ModalGamepadCommand.DOWN -> subFocusIndex = (subFocusIndex + 1).coerceAtMost((subTotalCount - 1).coerceAtLeast(0))
                    ModalGamepadCommand.BACK -> subPicker = CustomEmuSubPicker.NONE
                    ModalGamepadCommand.CONFIRM -> when (subPicker) {
                        CustomEmuSubPicker.APP_PICKER -> {
                            if (subFocusIndex == 0) {
                                onBeginTextEdit("custom_emu_sub_search")
                            } else {
                                filteredApps.getOrNull(subFocusIndex - 1)?.let { app ->
                                    packageName = app.packageName
                                    if (name.isBlank()) name = app.label
                                    subPicker = CustomEmuSubPicker.NONE
                                }
                            }
                        }
                        CustomEmuSubPicker.CORE_PICKER -> {
                            if (subFocusIndex == 0) {
                                onBeginTextEdit("custom_emu_sub_search")
                            } else {
                                combinedCores.getOrNull(subFocusIndex - 1)?.let { entry ->
                                    corePath = entry.corePath
                                    if (name.isBlank()) name = entry.defaultProfileName
                                    subPicker = CustomEmuSubPicker.NONE
                                }
                            }
                        }
                        CustomEmuSubPicker.PLATFORM_PICKER -> {
                            when (subFocusIndex) {
                                0 -> onBeginTextEdit("custom_emu_sub_search")
                                1 -> subPicker = CustomEmuSubPicker.NONE
                                2 -> selectedPlatformIds = emptySet()
                                else -> filteredPlatforms.getOrNull(subFocusIndex - 3)?.let { p ->
                                    selectedPlatformIds = if (p.id in selectedPlatformIds) {
                                        selectedPlatformIds - p.id
                                    } else {
                                        selectedPlatformIds + p.id
                                    }
                                }
                            }
                        }
                        CustomEmuSubPicker.NONE -> Unit
                    }
                    else -> Unit
                }
            } else {
                val key = itemKeys.getOrNull(focusIndex)
                when (modalLastAction) {
                    ModalGamepadCommand.UP -> focusIndex = (focusIndex - 1).coerceAtLeast(0)
                    ModalGamepadCommand.DOWN -> focusIndex = (focusIndex + 1).coerceAtMost(itemKeys.lastIndex)
                    ModalGamepadCommand.LEFT -> when (key) {
                        "uri_mode" -> {
                            val modes = LaunchUriMode.entries
                            uriMode = modes[(modes.indexOf(uriMode) - 1).mod(modes.size)]
                        }
                        "extra_key" -> {
                            val idx = COMMON_EXTRA_KEYS.indexOf(pathExtraKey).let { if (it >= 0) it else 0 }
                            pathExtraKey = COMMON_EXTRA_KEYS[(idx - 1).mod(COMMON_EXTRA_KEYS.size)]
                        }
                    }
                    ModalGamepadCommand.RIGHT -> when (key) {
                        "uri_mode" -> {
                            val modes = LaunchUriMode.entries
                            uriMode = modes[(modes.indexOf(uriMode) + 1).mod(modes.size)]
                        }
                        "extra_key" -> {
                            val idx = COMMON_EXTRA_KEYS.indexOf(pathExtraKey).let { if (it >= 0) it else 0 }
                            pathExtraKey = COMMON_EXTRA_KEYS[(idx + 1).mod(COMMON_EXTRA_KEYS.size)]
                        }
                    }
                    ModalGamepadCommand.CONFIRM -> when (key) {
                        "app" -> subPicker = CustomEmuSubPicker.APP_PICKER
                        "name" -> onBeginTextEdit("custom_emu_name")
                        "uri_mode" -> {
                            val modes = LaunchUriMode.entries
                            uriMode = modes[(modes.indexOf(uriMode) + 1).mod(modes.size)]
                        }
                        "extra_key" -> {
                            val idx = COMMON_EXTRA_KEYS.indexOf(pathExtraKey).let { if (it >= 0) it else 0 }
                            pathExtraKey = COMMON_EXTRA_KEYS[(idx + 1).mod(COMMON_EXTRA_KEYS.size)]
                        }
                        "core_picker" -> subPicker = CustomEmuSubPicker.CORE_PICKER
                        "platforms" -> subPicker = CustomEmuSubPicker.PLATFORM_PICKER
                        "dual_screen" -> usesDualScreen = !usesDualScreen
                        "toggle_advanced" -> showAdvancedIntent = !showAdvancedIntent
                        "activity" -> onBeginTextEdit("custom_emu_activity")
                        "action" -> onBeginTextEdit("custom_emu_action")
                        "save" -> saveProfile()
                        "cancel" -> onDismiss()
                    }
                    ModalGamepadCommand.BACK -> onDismiss()
                    else -> Unit
                }
            }
        }
    }

    val pickedAppLabel = remember(installedApps, packageName) {
        installedApps.firstOrNull { it.packageName == packageName }?.label
    }
    val platformSummary = remember(selectedPlatformIds, platforms) {
        when {
            selectedPlatformIds.isEmpty() -> "All Consoles"
            else -> {
                val names = platforms
                    .filter { it.id in selectedPlatformIds }
                    .map { it.shortName }
                val preview = names.take(4).joinToString(", ")
                if (names.size > 4) "$preview +${names.size - 4}" else preview
            }
        }
    }
    val coreSummary = remember(corePath) {
        if (corePath.isBlank()) {
            "Not selected — pick a RetroArch core"
        } else {
            val fileName = corePath.substringAfterLast('/')
            if (fileName.endsWith(".so", ignoreCase = true)) {
                fileName
            } else {
                formatReadableStoragePath(corePath, null, corePath)
            }
        }
    }

    val focusedKey = itemKeys.getOrNull(focusIndex)

    ConsoleModalBackdrop(
        onDismiss = {
            if (subPicker != CustomEmuSubPicker.NONE) {
                subPicker = CustomEmuSubPicker.NONE
            } else {
                onDismiss()
            }
        },
        onTouchInput = onTouchInput,
        maxWidthDp = 600,
        maxHeightFraction = 0.92f
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("custom_emulator_dialog")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (subPicker != CustomEmuSubPicker.NONE && !isControllerMode) {
                        IconButton(
                            onClick = {
                                onTouchInput()
                                subPicker = CustomEmuSubPicker.NONE
                            },
                            modifier = Modifier.size(30.dp).focusProperties { canFocus = false }
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = accent)
                        }
                    }
                    Text(
                        text = when (subPicker) {
                            CustomEmuSubPicker.NONE -> if (initial == null) "Add Custom Emulator" else "Edit Custom Emulator"
                            CustomEmuSubPicker.APP_PICKER -> "Choose Installed App"
                            CustomEmuSubPicker.CORE_PICKER -> "Choose RetroArch Core"
                            CustomEmuSubPicker.PLATFORM_PICKER -> "Select Supported Consoles"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() }
                    )
                }
                if (!isControllerMode) {
                    IconButton(
                        onClick = {
                            onTouchInput()
                            if (subPicker != CustomEmuSubPicker.NONE) {
                                subPicker = CustomEmuSubPicker.NONE
                            } else {
                                onDismiss()
                            }
                        },
                        modifier = Modifier
                            .size(32.dp)
                            .focusProperties { canFocus = false }
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = InfinityColors.TextSecondary)
                    }
                }
            }

            when (subPicker) {
                CustomEmuSubPicker.NONE -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ConsoleActionRow(
                            title = if (packageName.isBlank()) "Choose Installed App" else (pickedAppLabel ?: packageName),
                            subtitle = packageName.ifBlank { "Pick an emulator app installed on this device" },
                            valueBadge = if (packageName.isNotBlank()) "Selected" else "Required",
                            icon = Icons.Rounded.Apps,
                            isFocused = isControllerMode && focusedKey == "app",
                            accent = accent,
                            actionBadgeLabel = "${glyphs.confirm} Pick App",
                            onClick = {
                                onTouchInput()
                                subPicker = CustomEmuSubPicker.APP_PICKER
                            },
                            modifier = Modifier.testTag("custom_emu_pick_app_row")
                        )

                        ControllerTextFieldRow(
                            fieldId = "custom_emu_name",
                            label = "Display Name",
                            value = name,
                            onValueChange = { name = it },
                            activeTextEditId = activeTextEditId,
                            onBeginEdit = onBeginTextEdit,
                            onEndEdit = onEndTextEdit,
                            isFocused = isControllerMode && focusedKey == "name",
                            buttonGlyphStyle = buttonGlyphStyle,
                            placeholder = "Auto-filled from selected app",
                            onTouchInput = onTouchInput
                        )

                        ConsoleStepperRow(
                            title = "Launch Method",
                            currentValue = uriModeDisplayName(uriMode),
                            subtitle = "Left / Right switches how ROM files are passed to the emulator",
                            isFocused = isControllerMode && focusedKey == "uri_mode",
                            accent = accent,
                            onStep = { delta ->
                                onTouchInput()
                                val modes = LaunchUriMode.entries
                                uriMode = modes[(modes.indexOf(uriMode) + delta).mod(modes.size)]
                            }
                        )

                        if (uriMode == LaunchUriMode.POSIX_PATH_EXTRA || uriMode == LaunchUriMode.URI_STRING_EXTRA) {
                            ConsoleStepperRow(
                                title = "Intent Extra Key",
                                currentValue = pathExtraKey.ifBlank { "AutoStartFile" },
                                subtitle = "Left / Right cycles common emulator extra keys",
                                isFocused = isControllerMode && focusedKey == "extra_key",
                                accent = accent,
                                onStep = { delta ->
                                    onTouchInput()
                                    val idx = COMMON_EXTRA_KEYS.indexOf(pathExtraKey).let { if (it >= 0) it else 0 }
                                    pathExtraKey = COMMON_EXTRA_KEYS[(idx + delta).mod(COMMON_EXTRA_KEYS.size)]
                                }
                            )
                        }

                        if (uriMode == LaunchUriMode.RETROARCH_CORE) {
                            ConsoleActionRow(
                                title = "Libretro Core (.so)",
                                subtitle = coreSummary,
                                valueBadge = if (corePath.isNotBlank()) "Set" else "Pick Core",
                                icon = Icons.Rounded.Memory,
                                isFocused = isControllerMode && focusedKey == "core_picker",
                                accent = accent,
                                actionBadgeLabel = "${glyphs.confirm} Choose",
                                onClick = {
                                    onTouchInput()
                                    subPicker = CustomEmuSubPicker.CORE_PICKER
                                },
                                modifier = Modifier.testTag("custom_emu_pick_core_row")
                            )
                        }

                        ConsoleActionRow(
                            title = "Supported Consoles",
                            subtitle = platformSummary,
                            valueBadge = if (selectedPlatformIds.isEmpty()) "All" else "${selectedPlatformIds.size} selected",
                            icon = Icons.Rounded.SportsEsports,
                            isFocused = isControllerMode && focusedKey == "platforms",
                            accent = accent,
                            actionBadgeLabel = "${glyphs.confirm} Select",
                            onClick = {
                                onTouchInput()
                                subPicker = CustomEmuSubPicker.PLATFORM_PICKER
                            },
                            modifier = Modifier.testTag("custom_emu_pick_platforms_row")
                        )

                        ConsoleToggleRow(
                            title = "Emulator uses both screens",
                            subtitle = "Auto-yield bottom companion when this emulator launches",
                            checked = usesDualScreen,
                            onCheckedChange = {
                                onTouchInput()
                                usesDualScreen = it
                            },
                            isFocused = isControllerMode && focusedKey == "dual_screen",
                            accent = accent,
                            confirmGlyph = glyphs.confirm
                        )

                        ConsoleActionRow(
                            title = if (showAdvancedIntent) "Hide Advanced Intent Overrides" else "Advanced Intent Overrides (Optional)",
                            subtitle = if (activityName.isBlank()) "Using default launcher activity & $action" else activityName,
                            icon = Icons.Rounded.Tune,
                            isFocused = isControllerMode && focusedKey == "toggle_advanced",
                            accent = accent,
                            actionBadgeLabel = "${glyphs.confirm} ${if (showAdvancedIntent) "Hide" else "Show"}",
                            onClick = {
                                onTouchInput()
                                showAdvancedIntent = !showAdvancedIntent
                            }
                        )

                        if (showAdvancedIntent) {
                            ControllerTextFieldRow(
                                fieldId = "custom_emu_activity",
                                label = "Activity Class (optional)",
                                value = activityName,
                                onValueChange = { activityName = it },
                                activeTextEditId = activeTextEditId,
                                onBeginEdit = onBeginTextEdit,
                                onEndEdit = onEndTextEdit,
                                isFocused = isControllerMode && focusedKey == "activity",
                                buttonGlyphStyle = buttonGlyphStyle,
                                placeholder = "Leave blank for app's default activity",
                                onTouchInput = onTouchInput
                            )
                            ControllerTextFieldRow(
                                fieldId = "custom_emu_action",
                                label = "Intent Action",
                                value = action,
                                onValueChange = { action = it },
                                activeTextEditId = activeTextEditId,
                                onBeginEdit = onBeginTextEdit,
                                onEndEdit = onEndTextEdit,
                                isFocused = isControllerMode && focusedKey == "action",
                                buttonGlyphStyle = buttonGlyphStyle,
                                placeholder = "android.intent.action.VIEW",
                                onTouchInput = onTouchInput
                            )
                        }

                        val canSave = name.isNotBlank() && packageName.isNotBlank()
                        ConsoleActionRow(
                            title = "Save Custom Emulator",
                            subtitle = if (canSave) "Save $name ($packageName)" else "Pick an installed app and display name first",
                            icon = Icons.Rounded.Save,
                            isFocused = isControllerMode && focusedKey == "save",
                            enabled = canSave,
                            accent = accent,
                            actionBadgeLabel = "${glyphs.confirm} Save",
                            onClick = {
                                onTouchInput()
                                saveProfile()
                            }
                        )

                        ConsoleActionRow(
                            title = "Cancel",
                            icon = Icons.Rounded.Close,
                            isFocused = isControllerMode && focusedKey == "cancel",
                            accent = accent,
                            actionBadgeLabel = "${glyphs.confirm} Close",
                            onClick = {
                                onTouchInput()
                                onDismiss()
                            }
                        )
                        Spacer(Modifier.size(8.dp))
                    }
                }

                CustomEmuSubPicker.APP_PICKER -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ControllerSearchBar(
                            fieldId = "custom_emu_sub_search",
                            query = subSearchQuery,
                            onQueryChange = { subSearchQuery = it },
                            placeholder = "Filter installed apps (${filteredApps.size})...",
                            activeTextEditId = activeTextEditId,
                            onBeginEdit = onBeginTextEdit,
                            onEndEdit = onEndTextEdit,
                            isFocused = isControllerMode && subFocusIndex == 0,
                            buttonGlyphStyle = buttonGlyphStyle,
                            onTouchInput = onTouchInput,
                            modifier = Modifier.fillMaxWidth()
                        )
                        LazyColumn(
                            state = subListState,
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            itemsIndexed(filteredApps, key = { _, app -> app.packageName }) { idx, app ->
                                val isFocused = isControllerMode && subFocusIndex == (1 + idx)
                                val isSelected = app.packageName == packageName
                                ConsoleActionRow(
                                    title = app.label,
                                    subtitle = app.packageName,
                                    valueBadge = if (isSelected) "Current" else null,
                                    icon = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.Apps,
                                    isFocused = isFocused,
                                    accent = accent,
                                    actionBadgeLabel = "${glyphs.confirm} Use",
                                    bringIntoViewOnFocus = false,
                                    onClick = {
                                        onTouchInput()
                                        packageName = app.packageName
                                        if (name.isBlank()) name = app.label
                                        subPicker = CustomEmuSubPicker.NONE
                                    }
                                )
                            }
                        }
                    }
                }

                CustomEmuSubPicker.CORE_PICKER -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ControllerSearchBar(
                            fieldId = "custom_emu_sub_search",
                            query = subSearchQuery,
                            onQueryChange = { subSearchQuery = it },
                            placeholder = "Filter RetroArch cores (${combinedCores.size})...",
                            activeTextEditId = activeTextEditId,
                            onBeginEdit = onBeginTextEdit,
                            onEndEdit = onEndTextEdit,
                            isFocused = isControllerMode && subFocusIndex == 0,
                            buttonGlyphStyle = buttonGlyphStyle,
                            onTouchInput = onTouchInput,
                            modifier = Modifier.fillMaxWidth()
                        )
                        LazyColumn(
                            state = subListState,
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            itemsIndexed(combinedCores, key = { _, entry -> entry.key }) { idx, entry ->
                                val isFocused = isControllerMode && subFocusIndex == (1 + idx)
                                val entryFileName = entry.corePath.substringAfterLast('/')
                                val isSelected = corePath.isNotBlank() &&
                                    (corePath.equals(entry.corePath, ignoreCase = true) ||
                                        corePath.endsWith(entryFileName, ignoreCase = true))
                                ConsoleActionRow(
                                    title = entry.title,
                                    subtitle = entry.subtitle,
                                    valueBadge = if (isSelected) "Current" else entry.badge,
                                    icon = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.Memory,
                                    isFocused = isFocused,
                                    accent = accent,
                                    actionBadgeLabel = "${glyphs.confirm} Select",
                                    bringIntoViewOnFocus = false,
                                    onClick = {
                                        onTouchInput()
                                        corePath = entry.corePath
                                        if (name.isBlank()) name = entry.defaultProfileName
                                        subPicker = CustomEmuSubPicker.NONE
                                    }
                                )
                            }
                        }
                    }
                }

                CustomEmuSubPicker.PLATFORM_PICKER -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ControllerSearchBar(
                            fieldId = "custom_emu_sub_search",
                            query = subSearchQuery,
                            onQueryChange = { subSearchQuery = it },
                            placeholder = "Filter consoles (${filteredPlatforms.size})...",
                            activeTextEditId = activeTextEditId,
                            onBeginEdit = onBeginTextEdit,
                            onEndEdit = onEndTextEdit,
                            isFocused = isControllerMode && subFocusIndex == 0,
                            buttonGlyphStyle = buttonGlyphStyle,
                            onTouchInput = onTouchInput,
                            modifier = Modifier.fillMaxWidth()
                        )
                        ConsoleActionRow(
                            title = "Done",
                            subtitle = platformSummary,
                            icon = Icons.Rounded.CheckCircle,
                            isFocused = isControllerMode && subFocusIndex == 1,
                            accent = accent,
                            actionBadgeLabel = "${glyphs.confirm} Done",
                            onClick = {
                                onTouchInput()
                                subPicker = CustomEmuSubPicker.NONE
                            }
                        )
                        ConsoleActionRow(
                            title = "Allow All Consoles",
                            subtitle = "Clear specific console restrictions so this emulator appears for every system",
                            valueBadge = if (selectedPlatformIds.isEmpty()) "Active" else "Reset",
                            icon = Icons.Rounded.SportsEsports,
                            isFocused = isControllerMode && subFocusIndex == 2,
                            accent = accent,
                            actionBadgeLabel = "${glyphs.confirm} All",
                            onClick = {
                                onTouchInput()
                                selectedPlatformIds = emptySet()
                            }
                        )
                        LazyColumn(
                            state = subListState,
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            itemsIndexed(filteredPlatforms, key = { _, p -> p.id }) { idx, plat ->
                                val isChecked = plat.id in selectedPlatformIds
                                val isFocused = isControllerMode && subFocusIndex == (3 + idx)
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
                                            selectedPlatformIds = if (isChecked) {
                                                selectedPlatformIds - plat.id
                                            } else {
                                                selectedPlatformIds + plat.id
                                            }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Checkbox(
                                            checked = isChecked,
                                            onCheckedChange = { checked ->
                                                onTouchInput()
                                                selectedPlatformIds = if (checked) {
                                                    selectedPlatformIds + plat.id
                                                } else {
                                                    selectedPlatformIds - plat.id
                                                }
                                            },
                                            modifier = Modifier.focusProperties { canFocus = false }
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = plat.displayName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isFocused || isChecked) FontWeight.Bold else FontWeight.Medium,
                                                color = InfinityColors.TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${plat.shortName} • ${plat.manufacturer}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = InfinityColors.TextMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (isFocused) {
                                            ConsoleActionBadge(
                                                text = "${glyphs.confirm} ${if (isChecked) "Remove" else "Add"}",
                                                accent = accent,
                                                solid = true
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isControllerMode) {
                ButtonPromptBar(
                    prompts = if (subPicker != CustomEmuSubPicker.NONE) {
                        listOf(
                            ButtonPrompt(glyphs.confirm, "Select", highlighted = true),
                            ButtonPrompt("D-Pad", "Navigate"),
                            ButtonPrompt(glyphs.back, if (activeTextEditId != null) "Close Keyboard" else "Back")
                        )
                    } else {
                        listOf(
                            ButtonPrompt(
                                glyphs.confirm,
                                when (focusedKey) {
                                    "name", "activity", "action" -> "Open Keyboard"
                                    "app" -> "Pick App"
                                    "core_picker" -> "Pick Core"
                                    "platforms" -> "Pick Consoles"
                                    "uri_mode", "extra_key" -> "Next"
                                    "dual_screen", "toggle_advanced" -> "Toggle"
                                    "save" -> "Save"
                                    else -> "Cancel"
                                },
                                highlighted = true
                            ),
                            ButtonPrompt("D-Pad", "Navigate"),
                            ButtonPrompt(glyphs.back, if (activeTextEditId != null) "Close Keyboard" else "Dismiss")
                        )
                    }
                )
            }
        }
    }
}
