package com.infinityfe.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderSpecial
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.db.CollectionWithCount
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.display.ModalGamepadCommand
import com.infinityfe.app.domain.isSmartCollectionId
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalButtonGlyphGeneration
import com.infinityfe.app.ui.theme.LocalButtonGlyphStyle
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor

@Composable
fun CollectionEditorDialog(
    title: String,
    initialName: String,
    initialDescription: String,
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
    onConfirm: (name: String, description: String) -> Unit
) {
    val accent = LocalAccentColor.current
    val glyphGeneration = if (buttonGlyphStyle == LocalButtonGlyphStyle.current) {
        LocalButtonGlyphGeneration.current
    } else {
        ButtonGlyphGeneration.defaultFor(buttonGlyphStyle)
    }
    val glyphs = buttonGlyphsFor(glyphGeneration)
    var name by remember { mutableStateOf(initialName) }
    var description by remember { mutableStateOf(initialDescription) }
    var focusIndex by remember { mutableIntStateOf(0) }

    DisposableEffect(Unit) {
        onSetActiveOverlayModal("collection_editor")
        onDispose { onSetActiveOverlayModal(null) }
    }

    var handledNonce by remember { mutableIntStateOf(modalActionNonce) }
    LaunchedEffect(modalActionNonce) {
        if (modalActionNonce > handledNonce) {
            handledNonce = modalActionNonce
            when (modalLastAction) {
                ModalGamepadCommand.UP -> focusIndex = (focusIndex - 1).coerceAtLeast(0)
                ModalGamepadCommand.DOWN -> focusIndex = (focusIndex + 1).coerceAtMost(3)
                ModalGamepadCommand.CONFIRM -> when (focusIndex) {
                    0 -> onBeginTextEdit("collection_name")
                    1 -> onBeginTextEdit("collection_desc")
                    2 -> if (name.isNotBlank()) onConfirm(name.trim(), description.trim())
                    else -> onDismiss()
                }
                ModalGamepadCommand.BACK -> onDismiss()
                else -> Unit
            }
        }
    }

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
                        modifier = Modifier
                            .size(30.dp)
                            .focusProperties { canFocus = false }
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = InfinityColors.TextSecondary)
                    }
                }
            }
            FramelessHairlineDivider(accent = accent, alpha = 0.08f)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ControllerTextFieldRow(
                    fieldId = "collection_name",
                    label = "Collection Name",
                    value = name,
                    onValueChange = { name = it },
                    activeTextEditId = activeTextEditId,
                    onBeginEdit = onBeginTextEdit,
                    onEndEdit = onEndTextEdit,
                    isFocused = isControllerMode && focusIndex == 0,
                    buttonGlyphStyle = buttonGlyphStyle,
                    placeholder = "e.g. Weekend RPGs",
                    onTouchInput = onTouchInput
                )
                ControllerTextFieldRow(
                    fieldId = "collection_desc",
                    label = "Description (optional)",
                    value = description,
                    onValueChange = { description = it },
                    activeTextEditId = activeTextEditId,
                    onBeginEdit = onBeginTextEdit,
                    onEndEdit = onEndTextEdit,
                    isFocused = isControllerMode && focusIndex == 1,
                    buttonGlyphStyle = buttonGlyphStyle,
                    placeholder = "Add notes about this collection...",
                    singleLine = false,
                    minLines = 2,
                    maxLines = 3,
                    onTouchInput = onTouchInput
                )
                ConsoleActionRow(
                    title = "Save Collection",
                    icon = Icons.Rounded.Save,
                    isFocused = isControllerMode && focusIndex == 2,
                    enabled = name.isNotBlank(),
                    accent = accent,
                    actionBadgeLabel = "${glyphs.confirm} Save",
                    onClick = {
                        onTouchInput()
                        onConfirm(name.trim(), description.trim())
                    }
                )
                ConsoleActionRow(
                    title = "Cancel",
                    icon = Icons.Rounded.Close,
                    isFocused = isControllerMode && focusIndex == 3,
                    accent = accent,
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
                                0, 1 -> "Open Keyboard"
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
fun CollectionsHeaderStrip(
    collections: List<CollectionWithCount>,
    selectedCollectionId: Long?,
    onSelectCollection: (Long) -> Unit,
    onCreateCollection: (String, String) -> Unit,
    onRenameCollection: (Long, String, String) -> Unit,
    onDeleteCollection: (Long) -> Unit,
    modifier: Modifier = Modifier,
    isControllerMode: Boolean = false,
    buttonGlyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.XBOX,
    activeTextEditId: String? = null,
    modalActionNonce: Int = 0,
    modalLastAction: ModalGamepadCommand? = null,
    onSetActiveOverlayModal: (String?) -> Unit = {},
    onBeginTextEdit: (String) -> Unit = {},
    onEndTextEdit: (String?) -> Unit = {},
    onTouchInput: () -> Unit = {},
    isEditLocked: Boolean = false
) {
    val accent = LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current
    var showCreate by remember { mutableStateOf(false) }
    var editingTarget by remember { mutableStateOf<CollectionWithCount?>(null) }

    val deduplicatedCollections = remember(collections) { collections.distinctBy { it.collection.id } }
    val selectedIndex = remember(deduplicatedCollections, selectedCollectionId) {
        deduplicatedCollections.indexOfFirst { it.collection.id == selectedCollectionId }.coerceAtLeast(0)
    }
    val activeItem = deduplicatedCollections.getOrNull(selectedIndex)
    val editableActiveItem = activeItem?.takeIf { !isEditLocked && !isSmartCollectionId(it.collection.id) }

    val tabs = remember(deduplicatedCollections) {
        deduplicatedCollections.map { item ->
            FramelessTabItem(
                id = item.collection.id,
                label = item.collection.name,
                countText = "${item.gameCount}",
                icon = Icons.Rounded.FolderSpecial,
                testTag = "collection_pill_${item.collection.id}"
            )
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!isEditLocked) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent.copy(alpha = 0.12f))
                        .focusProperties { canFocus = false }
                        .clickable {
                            onTouchInput()
                            showCreate = true
                        }
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "New",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = accent
                    )
                }
            }

            if (tabs.isNotEmpty()) {
                val effectiveSelectedId = activeItem?.collection?.id ?: tabs.first().id
                FramelessUnderlineTabBar(
                    tabs = tabs,
                    selectedId = effectiveSelectedId,
                    onSelect = { id ->
                        onTouchInput()
                        onSelectCollection(id)
                    },
                    accent = accent,
                    secondaryAccent = secondaryAccent,
                    showShoulderBumpers = true,
                    onStepPrevious = {
                        if (selectedIndex > 0) {
                            onSelectCollection(deduplicatedCollections[selectedIndex - 1].collection.id)
                        }
                    },
                    onStepNext = {
                        if (selectedIndex < deduplicatedCollections.lastIndex) {
                            onSelectCollection(deduplicatedCollections[selectedIndex + 1].collection.id)
                        }
                    },
                    lbTestTag = "collections_strip_lb",
                    rbTestTag = "collections_strip_rb",
                    compact = true,
                    modifier = Modifier.weight(1f)
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            if (editableActiveItem != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = {
                            onTouchInput()
                            editingTarget = editableActiveItem
                        },
                        modifier = Modifier
                            .size(28.dp)
                            .focusProperties { canFocus = false }
                    ) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = "Rename",
                            tint = InfinityColors.TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            onTouchInput()
                            onDeleteCollection(editableActiveItem.collection.id)
                        },
                        modifier = Modifier
                            .size(28.dp)
                            .focusProperties { canFocus = false }
                    ) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = "Delete",
                            tint = InfinityColors.Danger,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
        FramelessHairlineDivider(alpha = 0.08f)
    }

    if (showCreate) {
        CollectionEditorDialog(
            title = "Create Collection",
            initialName = "",
            initialDescription = "",
            isControllerMode = isControllerMode,
            buttonGlyphStyle = buttonGlyphStyle,
            activeTextEditId = activeTextEditId,
            modalActionNonce = modalActionNonce,
            modalLastAction = modalLastAction,
            onSetActiveOverlayModal = onSetActiveOverlayModal,
            onBeginTextEdit = onBeginTextEdit,
            onEndTextEdit = onEndTextEdit,
            onTouchInput = onTouchInput,
            onDismiss = { showCreate = false },
            onConfirm = { name, desc ->
                onCreateCollection(name, desc)
                showCreate = false
            }
        )
    }

    editingTarget?.let { target ->
        CollectionEditorDialog(
            title = "Edit Collection",
            initialName = target.collection.name,
            initialDescription = target.collection.description,
            isControllerMode = isControllerMode,
            buttonGlyphStyle = buttonGlyphStyle,
            activeTextEditId = activeTextEditId,
            modalActionNonce = modalActionNonce,
            modalLastAction = modalLastAction,
            onSetActiveOverlayModal = onSetActiveOverlayModal,
            onBeginTextEdit = onBeginTextEdit,
            onEndTextEdit = onEndTextEdit,
            onTouchInput = onTouchInput,
            onDismiss = { editingTarget = null },
            onConfirm = { name, desc ->
                onRenameCollection(target.collection.id, name, desc)
                editingTarget = null
            }
        )
    }
}
