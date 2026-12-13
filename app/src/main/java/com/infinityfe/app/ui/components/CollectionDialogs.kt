package com.infinityfe.app.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.db.CollectionWithCount
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.display.ModalGamepadCommand
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalButtonGlyphGeneration
import com.infinityfe.app.ui.theme.LocalButtonGlyphStyle
import com.infinityfe.app.ui.theme.smartCenterScrollToItem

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

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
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
    var showCreate by remember { mutableStateOf(false) }
    var editingTarget by remember { mutableStateOf<CollectionWithCount?>(null) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        if (!isEditLocked) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accent.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .clip(RoundedCornerShape(10.dp))
                    .focusProperties { canFocus = false }
                    .clickable {
                        onTouchInput()
                        showCreate = true
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New", style = MaterialTheme.typography.labelLarge, color = accent)
                }
            }
        }

        val deduplicatedCollections = remember(collections) { collections.distinctBy { it.collection.id } }
        val selectedIndex = remember(deduplicatedCollections, selectedCollectionId) {
            deduplicatedCollections.indexOfFirst { it.collection.id == selectedCollectionId }.coerceAtLeast(0)
        }
        val pillListState = rememberLazyListState()
        LaunchedEffect(selectedIndex, deduplicatedCollections.size) {
            if (deduplicatedCollections.isNotEmpty()) {
                pillListState.smartCenterScrollToItem(selectedIndex)
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = if (!isEditLocked) 78.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (deduplicatedCollections.isNotEmpty()) {
                ShoulderBumperStepCap(
                    isLeft = true,
                    canStep = selectedIndex > 0,
                    accent = accent,
                    glyphStyle = buttonGlyphStyle,
                    onStep = {
                        if (selectedIndex > 0) {
                            onSelectCollection(deduplicatedCollections[selectedIndex - 1].collection.id)
                        }
                    },
                    testTag = "collections_strip_lb"
                )
                Spacer(Modifier.width(6.dp))
            }

            LazyRow(
                state = pillListState,
                contentPadding = PaddingValues(horizontal = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .focusProperties { canFocus = false }
            ) {
                items(deduplicatedCollections, key = { LazyLayoutKeys.collectionPill(it.collection.id) }, contentType = { "collection_pill" }) { item ->
                    val selected = item.collection.id == selectedCollectionId
                    val isSmart = com.infinityfe.app.domain.isSmartCollectionId(item.collection.id)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) accent.copy(alpha = 0.22f) else InfinityColors.SurfaceElevated,
                        border = BorderStroke(
                            if (selected) 1.5.dp else 1.dp,
                            if (selected) accent else InfinityColors.BorderSubtle
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .focusProperties { canFocus = false }
                            .clickable {
                                onTouchInput()
                                onSelectCollection(item.collection.id)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderSpecial,
                                contentDescription = null,
                                tint = if (selected) accent else InfinityColors.TextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "${item.collection.name} (${item.gameCount})",
                                style = MaterialTheme.typography.labelLarge,
                                color = InfinityColors.TextPrimary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                            if (selected && !isEditLocked && !isSmart) {
                                Spacer(Modifier.width(4.dp))
                                IconButton(
                                    onClick = {
                                        onTouchInput()
                                        editingTarget = item
                                    },
                                    modifier = Modifier
                                        .size(20.dp)
                                        .focusProperties { canFocus = false }
                                ) {
                                    Icon(
                                        Icons.Rounded.Edit,
                                        contentDescription = "Rename",
                                        tint = InfinityColors.TextSecondary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        onTouchInput()
                                        onDeleteCollection(item.collection.id)
                                    },
                                    modifier = Modifier
                                        .size(20.dp)
                                        .focusProperties { canFocus = false }
                                ) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "Delete",
                                        tint = InfinityColors.Danger,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (deduplicatedCollections.isNotEmpty()) {
                Spacer(Modifier.width(6.dp))
                ShoulderBumperStepCap(
                    isLeft = false,
                    canStep = selectedIndex < deduplicatedCollections.lastIndex,
                    accent = accent,
                    glyphStyle = buttonGlyphStyle,
                    onStep = {
                        if (selectedIndex < deduplicatedCollections.lastIndex) {
                            onSelectCollection(deduplicatedCollections[selectedIndex + 1].collection.id)
                        }
                    },
                    testTag = "collections_strip_rb"
                )
            }
        }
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
