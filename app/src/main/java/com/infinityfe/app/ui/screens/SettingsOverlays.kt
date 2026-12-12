package com.infinityfe.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.ModalGamepadCommand
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.ui.components.ConsoleActionBadge
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.ControllerTextFieldRow
import com.infinityfe.app.ui.components.InfinityIconBadge
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.smartCenterScrollToItem
import com.infinityfe.app.ui.viewmodel.InfinityUiState

data class SettingsConfirmRequest(
    val title: String,
    val message: String,
    val confirmLabel: String = "Confirm",
    val cancelLabel: String = "Cancel",
    val isDestructive: Boolean = true,
    val onConfirm: () -> Unit
)

@Composable
internal fun SettingsConfirmActionOverlay(
    request: SettingsConfirmRequest,
    uiState: InfinityUiState,
    actions: SettingsActions,
    onDismiss: () -> Unit
) {
    val coord = uiState.coordinator
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER
    val glyphs = buttonGlyphsFor(uiState.settings.resolvedGlyphGeneration)
    val accent = if (request.isDestructive) InfinityColors.Danger else InfinityColors.SettingsAccent
    var buttonFocusIndex by remember(request) { mutableIntStateOf(0) } // 0 = Cancel, 1 = Confirm

    val latestRequest by rememberUpdatedState(request)
    val latestDismiss by rememberUpdatedState(onDismiss)

    DisposableEffect(request) {
        actions.onSetActiveOverlayModal("settings_confirm_modal")
        onDispose { actions.onSetActiveOverlayModal(null) }
    }

    var handledNonce by remember(request) { mutableIntStateOf(coord.overlayModalActionNonce) }
    LaunchedEffect(coord.overlayModalActionNonce) {
        if (coord.overlayModalActionNonce > handledNonce) {
            handledNonce = coord.overlayModalActionNonce
            when (coord.overlayModalLastAction) {
                ModalGamepadCommand.LEFT,
                ModalGamepadCommand.UP -> buttonFocusIndex = 0
                ModalGamepadCommand.RIGHT,
                ModalGamepadCommand.DOWN -> buttonFocusIndex = 1
                ModalGamepadCommand.CONFIRM -> {
                    val req = latestRequest
                    latestDismiss()
                    if (buttonFocusIndex == 1) {
                        req.onConfirm()
                    }
                }
                ModalGamepadCommand.BACK -> latestDismiss()
                else -> Unit
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(InfinityColors.ModalScrim)
            .clickable {
                actions.onTouchInput()
                onDismiss()
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = InfinityColors.ModalSurfaceTop,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.75f)),
            modifier = Modifier
                .widthIn(min = 320.dp, max = 520.dp)
                .padding(20.dp)
                .clickable(enabled = false) {}
                .testTag("settings_confirm_overlay")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InfinityIconBadge(
                        icon = Icons.Rounded.WarningAmber,
                        accent = accent,
                        size = 34.dp,
                        iconSize = 18.dp,
                        shape = RoundedCornerShape(9.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = request.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary
                        )
                        Text(
                            text = "Confirm Action",
                            style = MaterialTheme.typography.labelMedium,
                            color = accent
                        )
                    }
                    ConsoleActionBadge(
                        text = glyphs.back,
                        accent = InfinityColors.TextSecondary,
                        solid = false
                    )
                }

                Text(
                    text = request.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = InfinityColors.TextSecondary
                )

                HorizontalDivider(color = InfinityColors.HairlineBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)
                ) {
                    ConsoleOsActionButton(
                        label = request.cancelLabel,
                        accent = InfinityColors.TextSecondary,
                        primary = isControllerMode && buttonFocusIndex == 0,
                        compact = false,
                        onClick = {
                            actions.onTouchInput()
                            onDismiss()
                        },
                        modifier = Modifier
                            .focusProperties { canFocus = false }
                            .testTag("settings_confirm_cancel_button")
                    )
                    ConsoleOsActionButton(
                        label = request.confirmLabel,
                        accent = accent,
                        primary = !isControllerMode || buttonFocusIndex == 1,
                        compact = false,
                        onClick = {
                            actions.onTouchInput()
                            onDismiss()
                            request.onConfirm()
                        },
                        modifier = Modifier
                            .focusProperties { canFocus = false }
                            .testTag("settings_confirm_accept_button")
                    )
                }
            }
        }
    }
}

@Composable
internal fun SettingsSearchOverlay(
    uiState: InfinityUiState,
    actions: SettingsActions
) {
    val coord = uiState.coordinator
    if (!coord.isSettingsSearchOpen) return

    val query = coord.settingsSearchQuery
    val includeDock = uiState.settings.screenMode == com.infinityfe.app.data.prefs.ScreenMode.AUTO_DUAL
    val results = remember(query, includeDock) { SettingsSubcategory.search(query, includeDock = includeDock) }
    val focusIndex = coord.settingsSearchFocusIndex.coerceIn(0, (results.size - 1).coerceAtLeast(0))
    val listState = rememberLazyListState()
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER
    val glyphs = buttonGlyphsFor(uiState.settings.resolvedGlyphGeneration)
    val accent = InfinityColors.SettingsAccent

    val latestResults by rememberUpdatedState(results)
    val latestFocusIndex by rememberUpdatedState(focusIndex)

    DisposableEffect(Unit) {
        actions.onSetActiveOverlayModal("settings_search_modal")
        onDispose {
            if (uiState.coordinator.activeOverlayModalKey == "settings_search_modal") {
                actions.onSetActiveOverlayModal(null)
            }
        }
    }

    LaunchedEffect(focusIndex, results.size, isControllerMode) {
        if (isControllerMode && results.isNotEmpty()) {
            listState.smartCenterScrollToItem(focusIndex)
        }
    }

    var handledNonce by remember { mutableIntStateOf(coord.overlayModalActionNonce) }
    LaunchedEffect(coord.overlayModalActionNonce) {
        if (coord.overlayModalActionNonce > handledNonce) {
            handledNonce = coord.overlayModalActionNonce
            val currentResults = latestResults
            when (coord.overlayModalLastAction) {
                ModalGamepadCommand.UP -> actions.onMoveSettingsSearchFocus(-1, currentResults.size)
                ModalGamepadCommand.DOWN -> actions.onMoveSettingsSearchFocus(1, currentResults.size)
                ModalGamepadCommand.CONFIRM -> {
                    currentResults.getOrNull(latestFocusIndex)?.let { chosen ->
                        actions.onJumpToSettingsSearchSubcategory(chosen)
                    }
                }
                ModalGamepadCommand.BACK -> actions.onCloseSettingsSearch()
                else -> Unit
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(InfinityColors.ModalScrim)
            .clickable {
                actions.onTouchInput()
                actions.onCloseSettingsSearch()
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = InfinityColors.ModalSurfaceTop,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.2.dp, accent.copy(alpha = 0.65f)),
            modifier = Modifier
                .widthIn(min = 340.dp, max = 620.dp)
                .heightIn(min = 260.dp, max = 460.dp)
                .padding(16.dp)
                .clickable(enabled = false) {}
                .testTag("settings_search_overlay")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InfinityIconBadge(
                        icon = Icons.Rounded.Search,
                        accent = accent,
                        size = 30.dp,
                        iconSize = 17.dp,
                        shape = RoundedCornerShape(8.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Settings Search",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary
                        )
                        Text(
                            text = "${results.size} of ${SettingsSubcategory.entries.size} menus • Press ${glyphs.search} to type",
                            style = MaterialTheme.typography.bodySmall,
                            color = InfinityColors.TextSecondary
                        )
                    }
                    InfinityPillBadge(
                        text = "${glyphs.confirm} OPEN  •  ${glyphs.back} CLOSE",
                        accent = accent,
                        filled = false
                    )
                }

                ControllerTextFieldRow(
                    label = "Search all ${SettingsSubcategory.entries.size} Settings",
                    value = query,
                    onValueChange = { next -> actions.onSetSettingsSearchQuery(next) },
                    placeholder = "Type a word (e.g. players, bottom bar, Wi-Fi, logs, trophies)",
                    fieldId = "settings_global_search",
                    activeTextEditId = coord.activeTextEditId,
                    isFocused = isControllerMode && coord.activeTextEditId == "settings_global_search",
                    onBeginEdit = actions.onBeginTextEdit,
                    onEndEdit = actions.onEndTextEdit,
                    onTouchInput = actions.onTouchInput
                )

                HorizontalDivider(color = InfinityColors.HairlineBorder)

                if (results.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No settings match \"$query\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InfinityColors.TextMuted
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(top = 2.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("settings_search_results_list")
                    ) {
                        itemsIndexed(
                            items = results.distinctBy { it.name },
                            key = { _, sub -> com.infinityfe.app.ui.components.LazyLayoutKeys.settingsSearchResult(sub.name) }
                        ) { index, sub ->
                            val parentCat = SettingsCategory.parentOf(sub)
                            val isSelected = index == focusIndex
                            val border = if (isSelected) {
                                BorderStroke(1.5.dp, accent)
                            } else {
                                BorderStroke(1.dp, InfinityColors.HairlineBorder)
                            }
                            Surface(
                                color = if (isSelected) InfinityColors.GlassSurfaceFocusedTop else InfinityColors.GlassSurfaceTop,
                                shape = RoundedCornerShape(10.dp),
                                border = border,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusProperties { canFocus = false }
                                    .clickable {
                                        actions.onTouchInput()
                                        actions.onJumpToSettingsSearchSubcategory(sub)
                                    }
                                    .testTag("settings_search_row_${sub.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    InfinityIconBadge(
                                        icon = settingsSubcategoryIcon(sub),
                                        accent = accent,
                                        size = 28.dp,
                                        iconSize = 15.dp,
                                        shape = RoundedCornerShape(7.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = sub.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = InfinityColors.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${parentCat.label} • ${sub.description}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InfinityColors.TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (isSelected) {
                                        ConsoleActionBadge(
                                            text = glyphs.confirm,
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
    }
}
