package com.infinityfe.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SportsEsports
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.display.ModalGamepadCommand
import com.infinityfe.app.emulator.EmulatorPickerItem
import com.infinityfe.app.emulator.GroupedEmulatorOptions
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.smartCenterScrollToItem

private sealed class PickerRow(val key: String) {
    data object AutoRow : PickerRow("auto_default")
    data class SectionHeader(val id: String, val title: String, val subtitle: String?) : PickerRow("hdr_$id")
    data class EmulatorRow(val item: EmulatorPickerItem) : PickerRow("emu_${item.profile.id}")
}

/**
 * Shared controller-first grouped emulator selector overlay used by both
 * Settings → Emulators (platform default) and Game Details (per-game override).
 */
@Composable
fun EmulatorPickerOverlay(
    title: String,
    subtitle: String,
    options: GroupedEmulatorOptions,
    selectedEmulatorId: String?,
    isControllerMode: Boolean,
    buttonGlyphStyle: ButtonGlyphStyle,
    modalKey: String = "emulator_picker",
    modalActionNonce: Int = 0,
    modalLastAction: ModalGamepadCommand? = null,
    onSetActiveOverlayModal: (String?) -> Unit = {},
    onTouchInput: () -> Unit = {},
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalAccentColor.current
    val glyphs = buttonGlyphsFor(buttonGlyphStyle)
    val listState = rememberLazyListState()

    val rows = remember(options) {
        buildList<PickerRow> {
            add(PickerRow.AutoRow)
            options.groups.forEach { group ->
                add(PickerRow.SectionHeader(group.id, group.title, group.subtitle))
                group.items.forEach { item ->
                    add(PickerRow.EmulatorRow(item))
                }
            }
        }
    }

    val selectableRowIndices = remember(rows) {
        rows.mapIndexedNotNull { idx, row ->
            if (row is PickerRow.SectionHeader) null else idx
        }
    }

    val initialSelectionSlot = remember(options, selectedEmulatorId, selectableRowIndices) {
        if (selectedEmulatorId == null) {
            0
        } else {
            val matchRowIdx = rows.indexOfFirst {
                it is PickerRow.EmulatorRow && it.item.profile.id == selectedEmulatorId
            }
            selectableRowIndices.indexOf(matchRowIdx).coerceAtLeast(0)
        }
    }

    var focusSlot by remember(options.platformId, selectedEmulatorId) {
        mutableIntStateOf(initialSelectionSlot)
    }
    val maxSlot = (selectableRowIndices.size - 1).coerceAtLeast(0)
    focusSlot = focusSlot.coerceIn(0, maxSlot)

    DisposableEffect(modalKey) {
        onSetActiveOverlayModal(modalKey)
        onDispose { onSetActiveOverlayModal(null) }
    }

    LaunchedEffect(focusSlot, isControllerMode, rows.size) {
        val lazyIdx = selectableRowIndices.getOrNull(focusSlot) ?: return@LaunchedEffect
        if (isControllerMode) {
            listState.smartCenterScrollToItem(lazyIdx)
        }
    }

    var handledNonce by remember { mutableIntStateOf(modalActionNonce) }
    LaunchedEffect(modalActionNonce) {
        if (modalActionNonce > handledNonce) {
            handledNonce = modalActionNonce
            when (modalLastAction) {
                ModalGamepadCommand.UP -> {
                    focusSlot = (focusSlot - 1).coerceAtLeast(0)
                }
                ModalGamepadCommand.DOWN -> {
                    focusSlot = (focusSlot + 1).coerceAtMost(maxSlot)
                }
                ModalGamepadCommand.CONFIRM -> {
                    val rowIdx = selectableRowIndices.getOrNull(focusSlot)
                    when (val row = rowIdx?.let { rows.getOrNull(it) }) {
                        is PickerRow.AutoRow -> {
                            onSelect(null)
                            onDismiss()
                        }
                        is PickerRow.EmulatorRow -> {
                            onSelect(row.item.profile.id)
                            onDismiss()
                        }
                        else -> Unit
                    }
                }
                ModalGamepadCommand.SECONDARY -> {
                    onSelect(null)
                    onDismiss()
                }
                ModalGamepadCommand.BACK -> onDismiss()
                else -> Unit
            }
        }
    }

    val focusedLazyIdx = selectableRowIndices.getOrNull(focusSlot)

    ConsoleModalBackdrop(
        onDismiss = onDismiss,
        onTouchInput = onTouchInput,
        maxWidthDp = 620,
        maxHeightFraction = 0.88f
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("emulator_picker_overlay")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "$subtitle • ${options.installedCount} installed of ${options.totalCount}",
                        style = MaterialTheme.typography.labelMedium,
                        color = InfinityColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!isControllerMode) {
                    IconButton(
                        onClick = {
                            onTouchInput()
                            onDismiss()
                        },
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("emulator_picker_close")
                            .focusProperties { canFocus = false }
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = InfinityColors.TextSecondary)
                    }
                }
            }

            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                items(rows, key = { it.key }) { row ->
                    val rowIdx = rows.indexOf(row)
                    val isFocused = isControllerMode && focusedLazyIdx == rowIdx
                    when (row) {
                        is PickerRow.AutoRow -> {
                            val isSelected = selectedEmulatorId == null
                            val resolved = options.resolvedAutoItem
                            val resolvedSubtitle = when {
                                resolved != null && resolved.isInstalled ->
                                    "Resolves to: ${resolved.profile.name} ✓"
                                resolved != null ->
                                    "Fallback: ${resolved.profile.name} (Not installed)"
                                else -> "No compatible emulator profile found"
                            }
                            EmulatorPickerRowCard(
                                title = options.autoTitle,
                                subtitle = resolvedSubtitle,
                                subtitleColor = if (resolved?.isInstalled == true) InfinityColors.Success else InfinityColors.TextSecondary,
                                isSelected = isSelected,
                                isFocused = isFocused,
                                isAuto = true,
                                badges = buildList {
                                    if (isSelected) add("ACTIVE" to accent)
                                    if (resolved?.isInstalled == true) add("READY" to InfinityColors.Success)
                                },
                                accent = accent,
                                confirmGlyph = glyphs.confirm,
                                onClick = {
                                    onTouchInput()
                                    onSelect(null)
                                    onDismiss()
                                },
                                modifier = Modifier.testTag("emulator_picker_auto_row")
                            )
                        }

                        is PickerRow.SectionHeader -> {
                            ConsoleSettingsSectionHeader(
                                title = row.title,
                                subtitle = row.subtitle,
                                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                            )
                        }

                        is PickerRow.EmulatorRow -> {
                            val item = row.item
                            val isSelected = selectedEmulatorId == item.profile.id
                            val sub = buildString {
                                append(item.matchedPackage ?: item.profile.packageName)
                                item.coreDisplayName?.let { append(" • $it") }
                            }
                            val badges = buildList<Pair<String, Color>> {
                                if (isSelected) add("ACTIVE" to accent)
                                if (item.isInstalled) {
                                    add("INSTALLED" to InfinityColors.Success)
                                } else {
                                    add("NOT INSTALLED" to InfinityColors.TextMuted)
                                }
                                if (item.profile.usesDualScreen) {
                                    add("DUAL-SCREEN" to InfinityColors.NeonCyan)
                                }
                                add(item.kindLabel.uppercase() to InfinityColors.TextSecondary)
                            }
                            EmulatorPickerRowCard(
                                title = item.profile.name,
                                subtitle = sub,
                                subtitleColor = InfinityColors.TextMuted,
                                isSelected = isSelected,
                                isFocused = isFocused,
                                isAuto = false,
                                badges = badges,
                                accent = accent,
                                confirmGlyph = glyphs.confirm,
                                onClick = {
                                    onTouchInput()
                                    onSelect(item.profile.id)
                                    onDismiss()
                                },
                                modifier = Modifier.testTag("emulator_picker_item_${item.profile.id}")
                            )
                        }
                    }
                }
            }

            if (isControllerMode) {
                ButtonPromptBar(
                    prompts = listOf(
                        ButtonPrompt(glyphs.confirm, "Select", highlighted = true),
                        ButtonPrompt(glyphs.favorite, "Auto Default"),
                        ButtonPrompt("D-Pad", "Navigate"),
                        ButtonPrompt(glyphs.back, "Cancel")
                    )
                )
            }
        }
    }
}

@Composable
private fun EmulatorPickerRowCard(
    title: String,
    subtitle: String,
    subtitleColor: Color,
    isSelected: Boolean,
    isFocused: Boolean,
    isAuto: Boolean,
    badges: List<Pair<String, Color>>,
    accent: Color,
    confirmGlyph: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(10.dp)
    val bgColor = when {
        isFocused -> accent.copy(alpha = 0.20f)
        isSelected -> accent.copy(alpha = 0.10f)
        else -> InfinityColors.SurfaceElevated
    }
    val borderColor = when {
        isFocused -> accent
        isSelected -> accent.copy(alpha = 0.55f)
        else -> InfinityColors.BorderSubtle
    }

    Surface(
        shape = shape,
        color = bgColor,
        border = BorderStroke(if (isFocused) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .focusProperties { canFocus = false }
            .semantics {
                role = Role.Button
                selected = isSelected || isFocused
            }
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = when {
                    isSelected -> Icons.Rounded.CheckCircle
                    isAuto -> Icons.Rounded.AutoAwesome
                    else -> Icons.Rounded.SportsEsports
                },
                contentDescription = null,
                tint = when {
                    isSelected || isFocused -> accent
                    else -> InfinityColors.TextSecondary
                },
                modifier = Modifier.size(20.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isFocused || isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (badges.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        badges.forEach { (label, badgeColor) ->
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = badgeColor.copy(alpha = 0.15f),
                                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (isFocused) {
                ConsoleActionBadge(
                    text = "$confirmGlyph Select",
                    accent = accent,
                    solid = true
                )
            }
        }
    }
}
