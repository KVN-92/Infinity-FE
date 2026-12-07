package com.infinityfe.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.db.CustomEmulatorEntity
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.display.ModalGamepadCommand
import com.infinityfe.app.emulator.LaunchUriMode
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import java.util.UUID

@Composable
fun CustomEmulatorDialog(
    initial: CustomEmulatorEntity? = null,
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
    var pathExtraKey by remember { mutableStateOf(initial?.pathExtraKey ?: "") }
    var corePath by remember { mutableStateOf(initial?.corePath ?: "") }
    var platformsCsv by remember { mutableStateOf(initial?.supportedPlatformIdsCsv ?: "") }
    var usesDualScreen by remember { mutableStateOf(initial?.usesDualScreen ?: false) }

    val itemKeys = remember(uriMode) {
        buildList {
            add("name")
            add("pkg")
            add("activity")
            add("action")
            add("uri_mode")
            if (uriMode == LaunchUriMode.POSIX_PATH_EXTRA || uriMode == LaunchUriMode.URI_STRING_EXTRA) {
                add("extra_key")
            }
            if (uriMode == LaunchUriMode.RETROARCH_CORE) {
                add("core_path")
            }
            add("platforms")
            add("dual_screen")
            add("save")
            add("cancel")
        }
    }
    var focusIndex by remember { mutableIntStateOf(0) }
    focusIndex = focusIndex.coerceIn(0, itemKeys.lastIndex)

    DisposableEffect(Unit) {
        onSetActiveOverlayModal("custom_emulator")
        onDispose { onSetActiveOverlayModal(null) }
    }

    var handledNonce by remember { mutableIntStateOf(modalActionNonce) }
    LaunchedEffect(modalActionNonce) {
        if (modalActionNonce > handledNonce) {
            handledNonce = modalActionNonce
            val key = itemKeys.getOrNull(focusIndex)
            when (modalLastAction) {
                ModalGamepadCommand.UP -> focusIndex = (focusIndex - 1).coerceAtLeast(0)
                ModalGamepadCommand.DOWN -> focusIndex = (focusIndex + 1).coerceAtMost(itemKeys.lastIndex)
                ModalGamepadCommand.LEFT -> if (key == "uri_mode") {
                    val modes = LaunchUriMode.entries
                    uriMode = modes[(modes.indexOf(uriMode) - 1).mod(modes.size)]
                }
                ModalGamepadCommand.RIGHT -> if (key == "uri_mode") {
                    val modes = LaunchUriMode.entries
                    uriMode = modes[(modes.indexOf(uriMode) + 1).mod(modes.size)]
                }
                ModalGamepadCommand.CONFIRM -> when (key) {
                    "name" -> onBeginTextEdit("custom_emu_name")
                    "pkg" -> onBeginTextEdit("custom_emu_pkg")
                    "activity" -> onBeginTextEdit("custom_emu_activity")
                    "action" -> onBeginTextEdit("custom_emu_action")
                    "uri_mode" -> {
                        val modes = LaunchUriMode.entries
                        uriMode = modes[(modes.indexOf(uriMode) + 1).mod(modes.size)]
                    }
                    "extra_key" -> onBeginTextEdit("custom_emu_extra_key")
                    "core_path" -> onBeginTextEdit("custom_emu_core_path")
                    "platforms" -> onBeginTextEdit("custom_emu_platforms")
                    "dual_screen" -> usesDualScreen = !usesDualScreen
                    "save" -> if (name.isNotBlank() && packageName.isNotBlank()) {
                        onSave(
                            CustomEmulatorEntity(
                                id = initial?.id ?: "custom_${UUID.randomUUID().toString().take(8)}",
                                name = name.trim(),
                                packageName = packageName.trim(),
                                activityName = activityName.trim(),
                                action = action.trim().ifEmpty { "android.intent.action.VIEW" },
                                uriMode = uriMode.name,
                                pathExtraKey = pathExtraKey.trim().takeIf { it.isNotEmpty() },
                                corePath = corePath.trim().takeIf { it.isNotEmpty() },
                                supportedPlatformIdsCsv = platformsCsv.trim(),
                                usesDualScreen = usesDualScreen
                            )
                        )
                    }
                    "cancel" -> onDismiss()
                }
                ModalGamepadCommand.BACK -> onDismiss()
                else -> Unit
            }
        }
    }

    val focusedKey = itemKeys.getOrNull(focusIndex)

    ConsoleModalBackdrop(
        onDismiss = onDismiss,
        onTouchInput = onTouchInput,
        maxWidthDp = 560,
        maxHeightFraction = 0.92f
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
                    text = if (initial == null) "Add Custom Emulator" else "Edit Custom Emulator",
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
                        modifier = Modifier
                            .size(32.dp)
                            .focusProperties { canFocus = false }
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
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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
                    placeholder = "e.g. Eden Emulator",
                    onTouchInput = onTouchInput
                )
                ControllerTextFieldRow(
                    fieldId = "custom_emu_pkg",
                    label = "Android Package Name",
                    value = packageName,
                    onValueChange = { packageName = it },
                    activeTextEditId = activeTextEditId,
                    onBeginEdit = onBeginTextEdit,
                    onEndEdit = onEndTextEdit,
                    isFocused = isControllerMode && focusedKey == "pkg",
                    buttonGlyphStyle = buttonGlyphStyle,
                    placeholder = "e.g. dev.eden.eden_emulator",
                    onTouchInput = onTouchInput
                )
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
                    placeholder = "Leave blank for default launcher activity",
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
                ConsoleStepperRow(
                    title = "URI / Path Mode",
                    currentValue = uriMode.name,
                    subtitle = "Use Left / Right to switch how ROM paths are passed",
                    isFocused = isControllerMode && focusedKey == "uri_mode",
                    accent = accent,
                    onStep = { delta ->
                        val modes = LaunchUriMode.entries
                        uriMode = modes[(modes.indexOf(uriMode) + delta).mod(modes.size)]
                    }
                )

                if (uriMode == LaunchUriMode.POSIX_PATH_EXTRA || uriMode == LaunchUriMode.URI_STRING_EXTRA) {
                    ControllerTextFieldRow(
                        fieldId = "custom_emu_extra_key",
                        label = "Extra Key Name",
                        value = pathExtraKey,
                        onValueChange = { pathExtraKey = it },
                        activeTextEditId = activeTextEditId,
                        onBeginEdit = onBeginTextEdit,
                        onEndEdit = onEndTextEdit,
                        isFocused = isControllerMode && focusedKey == "extra_key",
                        buttonGlyphStyle = buttonGlyphStyle,
                        placeholder = "e.g. AutoStartFile",
                        onTouchInput = onTouchInput
                    )
                }

                if (uriMode == LaunchUriMode.RETROARCH_CORE) {
                    ControllerTextFieldRow(
                        fieldId = "custom_emu_core_path",
                        label = "Libretro Core .so Path",
                        value = corePath,
                        onValueChange = { corePath = it },
                        activeTextEditId = activeTextEditId,
                        onBeginEdit = onBeginTextEdit,
                        onEndEdit = onEndTextEdit,
                        isFocused = isControllerMode && focusedKey == "core_path",
                        buttonGlyphStyle = buttonGlyphStyle,
                        placeholder = "/data/user/0/com.retroarch/cores/...",
                        onTouchInput = onTouchInput
                    )
                }

                ControllerTextFieldRow(
                    fieldId = "custom_emu_platforms",
                    label = "Platform IDs CSV (blank = all)",
                    value = platformsCsv,
                    onValueChange = { platformsCsv = it },
                    activeTextEditId = activeTextEditId,
                    onBeginEdit = onBeginTextEdit,
                    onEndEdit = onEndTextEdit,
                    isFocused = isControllerMode && focusedKey == "platforms",
                    buttonGlyphStyle = buttonGlyphStyle,
                    placeholder = "e.g. ps2,gc,wii",
                    onTouchInput = onTouchInput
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

                val canSave = name.isNotBlank() && packageName.isNotBlank()
                ConsoleActionRow(
                    title = "Save Custom Emulator",
                    subtitle = if (canSave) "Persist emulator profile" else "Enter Display Name and Package Name first",
                    icon = Icons.Rounded.Save,
                    isFocused = isControllerMode && focusedKey == "save",
                    enabled = canSave,
                    accent = accent,
                    actionBadgeLabel = "${glyphs.confirm} Save",
                    onClick = {
                        onTouchInput()
                        onSave(
                            CustomEmulatorEntity(
                                id = initial?.id ?: "custom_${UUID.randomUUID().toString().take(8)}",
                                name = name.trim(),
                                packageName = packageName.trim(),
                                activityName = activityName.trim(),
                                action = action.trim().ifEmpty { "android.intent.action.VIEW" },
                                uriMode = uriMode.name,
                                pathExtraKey = pathExtraKey.trim().takeIf { it.isNotEmpty() },
                                corePath = corePath.trim().takeIf { it.isNotEmpty() },
                                supportedPlatformIdsCsv = platformsCsv.trim(),
                                usesDualScreen = usesDualScreen
                            )
                        )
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

            if (isControllerMode) {
                ButtonPromptBar(
                    prompts = listOf(
                        ButtonPrompt(
                            glyphs.confirm,
                            when (focusedKey) {
                                "name", "pkg", "activity", "action", "extra_key", "core_path", "platforms" -> "Open Keyboard"
                                "uri_mode" -> "Next Mode"
                                "dual_screen" -> "Toggle"
                                "save" -> "Save"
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
