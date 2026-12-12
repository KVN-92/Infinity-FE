package com.infinityfe.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Save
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.display.ModalGamepadCommand
import com.infinityfe.app.ui.components.ButtonPrompt
import com.infinityfe.app.ui.components.ButtonPromptBar
import com.infinityfe.app.ui.components.ConsoleActionBadge
import com.infinityfe.app.ui.components.ConsoleActionRow
import com.infinityfe.app.ui.components.ConsoleModalBackdrop
import com.infinityfe.app.ui.components.ConsoleStepperRow
import com.infinityfe.app.ui.components.ControllerSearchBar
import com.infinityfe.app.ui.components.ControllerTextFieldRow
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalButtonGlyphGeneration
import com.infinityfe.app.ui.theme.LocalButtonGlyphStyle
import com.infinityfe.app.ui.theme.smartCenterScrollToItem
import com.infinityfe.app.ui.viewmodel.AppFolderInfo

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
    val glyphGeneration = if (buttonGlyphStyle == LocalButtonGlyphStyle.current) {
        LocalButtonGlyphGeneration.current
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
                    title = "Highlight Color",
                    currentValue = currentColorTuple.second,
                    subtitle = "Choose a color tag for this folder",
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
    val glyphGeneration = if (buttonGlyphStyle == LocalButtonGlyphStyle.current) {
        LocalButtonGlyphGeneration.current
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
                    itemsIndexed(
                        items = deduplicatedFiltered,
                        key = { _, app -> com.infinityfe.app.ui.components.LazyLayoutKeys.folderMemberAppRow(app.packageName) },
                        contentType = { _, _ -> "folder_app_item" }
                    ) { idx, app ->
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
