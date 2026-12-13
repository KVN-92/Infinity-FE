package com.infinityfe.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Palette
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.prefs.CHILD_PROFILE_COLOR_SWATCHES
import com.infinityfe.app.data.prefs.ChildProfileConfig
import com.infinityfe.app.data.prefs.ChildProfileIcon
import com.infinityfe.app.data.prefs.KidOsWorld
import com.infinityfe.app.display.ModalGamepadCommand
import com.infinityfe.app.ui.components.ConsoleActionBadge
import com.infinityfe.app.ui.components.ConsoleFocusRowShell
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.input.ButtonGlyphLabels
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors

/**
 * Clean controller-and-touch popup for customizing a child's Avatar Icon, Accent Color,
 * and Kid OS Visual World without cluttering the main 2-pane Child Hub.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun KidLookCustomizationModal(
    profile: ChildProfileConfig,
    isControllerMode: Boolean,
    glyphs: ButtonGlyphLabels,
    modalActionNonce: Int,
    modalLastAction: ModalGamepadCommand?,
    onSetActiveOverlayModal: (String?) -> Unit,
    onTouchInput: () -> Unit,
    onUpdateProfile: (ChildProfileConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val profileAccent = DynamicPaletteExtractor.parseColorSafe(profile.accentHex, Color(0xFF38BDF8))
    val allIcons = ChildProfileIcon.entries
    val allWorlds = KidOsWorld.entries
    val currentIcon = profile.resolvedIcon
    val currentWorld = profile.resolvedKidWorld
    val currentSwatchIdx = CHILD_PROFILE_COLOR_SWATCHES.indexOfFirst { (hex, _) ->
        hex.equals(profile.accentHex, ignoreCase = true)
    }.let { if (it >= 0) it else 0 }

    // 0 = Avatar, 1 = Accent Color, 2 = Kid World, 3 = Done button
    var focusedRow by remember { mutableIntStateOf(0) }

    DisposableEffect(Unit) {
        onSetActiveOverlayModal("kid_look_customization")
        onDispose { onSetActiveOverlayModal(null) }
    }

    var handledNonce by remember { mutableIntStateOf(modalActionNonce) }
    LaunchedEffect(modalActionNonce, profile) {
        if (modalActionNonce > handledNonce) {
            handledNonce = modalActionNonce
            when (modalLastAction) {
                ModalGamepadCommand.UP -> focusedRow = (focusedRow - 1).coerceAtLeast(0)
                ModalGamepadCommand.DOWN -> focusedRow = (focusedRow + 1).coerceAtMost(3)
                ModalGamepadCommand.LEFT -> when (focusedRow) {
                    0 -> {
                        val nextIcon = allIcons[(allIcons.indexOf(currentIcon) - 1).mod(allIcons.size)]
                        onUpdateProfile(profile.copy(iconKey = nextIcon.name))
                    }
                    1 -> {
                        val nextPair = CHILD_PROFILE_COLOR_SWATCHES[(currentSwatchIdx - 1).mod(CHILD_PROFILE_COLOR_SWATCHES.size)]
                        onUpdateProfile(profile.copy(accentHex = nextPair.first))
                    }
                    2 -> {
                        val nextWorld = allWorlds[(allWorlds.indexOf(currentWorld) - 1).mod(allWorlds.size)]
                        onUpdateProfile(profile.copy(kidWorldKey = nextWorld.name))
                    }
                    else -> Unit
                }
                ModalGamepadCommand.RIGHT -> when (focusedRow) {
                    0 -> {
                        val nextIcon = allIcons[(allIcons.indexOf(currentIcon) + 1).mod(allIcons.size)]
                        onUpdateProfile(profile.copy(iconKey = nextIcon.name))
                    }
                    1 -> {
                        val nextPair = CHILD_PROFILE_COLOR_SWATCHES[(currentSwatchIdx + 1).mod(CHILD_PROFILE_COLOR_SWATCHES.size)]
                        onUpdateProfile(profile.copy(accentHex = nextPair.first))
                    }
                    2 -> {
                        val nextWorld = allWorlds[(allWorlds.indexOf(currentWorld) + 1).mod(allWorlds.size)]
                        onUpdateProfile(profile.copy(kidWorldKey = nextWorld.name))
                    }
                    else -> Unit
                }
                ModalGamepadCommand.CONFIRM -> when (focusedRow) {
                    0 -> {
                        val nextIcon = allIcons[(allIcons.indexOf(currentIcon) + 1).mod(allIcons.size)]
                        onUpdateProfile(profile.copy(iconKey = nextIcon.name))
                    }
                    1 -> {
                        val nextPair = CHILD_PROFILE_COLOR_SWATCHES[(currentSwatchIdx + 1).mod(CHILD_PROFILE_COLOR_SWATCHES.size)]
                        onUpdateProfile(profile.copy(accentHex = nextPair.first))
                    }
                    2 -> {
                        val nextWorld = allWorlds[(allWorlds.indexOf(currentWorld) + 1).mod(allWorlds.size)]
                        onUpdateProfile(profile.copy(kidWorldKey = nextWorld.name))
                    }
                    else -> onDismiss()
                }
                ModalGamepadCommand.BACK -> onDismiss()
                else -> Unit
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD804060C))
            .clickable(onClick = {
                onTouchInput()
                onDismiss()
            })
            .testTag("kid_look_customization_modal"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = InfinityColors.ObsidianContainer,
            border = BorderStroke(1.5.dp, profileAccent.copy(alpha = 0.72f)),
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxWidth(0.92f)
                .clickable(enabled = false, onClick = {})
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                profileAccent.copy(alpha = 0.12f),
                                InfinityColors.ObsidianContainer
                            )
                        )
                    )
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header + Live Kid Look Preview
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(profileAccent.copy(alpha = 0.22f))
                            .border(1.6.dp, profileAccent, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = childProfileIconVector(currentIcon),
                            contentDescription = currentIcon.displayLabel,
                            tint = profileAccent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${profile.name}'s Kid Look",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${currentIcon.displayLabel} • ${CHILD_PROFILE_COLOR_SWATCHES[currentSwatchIdx].second} • ${currentWorld.displayLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = profileAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    InfinityPillBadge(
                        text = currentWorld.shortLabel,
                        accent = DynamicPaletteExtractor.parseColorSafe(currentWorld.primaryHex, profileAccent),
                        filled = true
                    )
                }

                // Row 0: Avatar Icon Picker
                ConsoleFocusRowShell(
                    isFocused = isControllerMode && focusedRow == 0,
                    accent = profileAccent,
                    onClick = {
                        onTouchInput()
                        val nextIcon = allIcons[(allIcons.indexOf(currentIcon) + 1).mod(allIcons.size)]
                        onUpdateProfile(profile.copy(iconKey = nextIcon.name))
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Avatar Badge",
                                style = MaterialTheme.typography.titleSmall,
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
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(
                                            if (chosen) profileAccent.copy(alpha = 0.28f)
                                            else InfinityColors.SurfaceElevated
                                        )
                                        .border(
                                            width = if (chosen) 1.6.dp else 1.dp,
                                            color = if (chosen) profileAccent else InfinityColors.BorderSubtle,
                                            shape = RoundedCornerShape(9.dp)
                                        )
                                        .clickable {
                                            onTouchInput()
                                            onUpdateProfile(profile.copy(iconKey = candidate.name))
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

                // Row 1: Accent Color Picker
                ConsoleFocusRowShell(
                    isFocused = isControllerMode && focusedRow == 1,
                    accent = profileAccent,
                    onClick = {
                        onTouchInput()
                        val nextPair = CHILD_PROFILE_COLOR_SWATCHES[(currentSwatchIdx + 1).mod(CHILD_PROFILE_COLOR_SWATCHES.size)]
                        onUpdateProfile(profile.copy(accentHex = nextPair.first))
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Accent Color",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = InfinityColors.TextPrimary
                            )
                            Text(
                                text = CHILD_PROFILE_COLOR_SWATCHES[currentSwatchIdx].second,
                                style = MaterialTheme.typography.bodySmall,
                                color = profileAccent
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CHILD_PROFILE_COLOR_SWATCHES.forEach { (hex, label) ->
                                val swatchColor = DynamicPaletteExtractor.parseColorSafe(hex, profileAccent)
                                val chosen = hex.equals(profile.accentHex, ignoreCase = true)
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
                                            onTouchInput()
                                            onUpdateProfile(profile.copy(accentHex = hex))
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

                // Row 2: Kid OS World Picker
                ConsoleFocusRowShell(
                    isFocused = isControllerMode && focusedRow == 2,
                    accent = profileAccent,
                    onClick = {
                        onTouchInput()
                        val nextWorld = allWorlds[(allWorlds.indexOf(currentWorld) + 1).mod(allWorlds.size)]
                        onUpdateProfile(profile.copy(kidWorldKey = nextWorld.name))
                    }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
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
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = InfinityColors.TextPrimary
                                )
                                Text(
                                    text = currentWorld.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InfinityColors.TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = profileAccent,
                                modifier = Modifier.size(18.dp)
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
                                            onTouchInput()
                                            onUpdateProfile(profile.copy(kidWorldKey = world.name))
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

                Spacer(Modifier.height(2.dp))

                // Footer Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    ConsoleActionBadge(
                        text = "◄ ► Change • ${glyphs.back} Done",
                        accent = profileAccent,
                        solid = false
                    )
                    ConsoleOsActionButton(
                        label = "Done",
                        leadingIcon = Icons.Rounded.Close,
                        accent = profileAccent,
                        primary = true,
                        isFocused = isControllerMode && focusedRow == 3,
                        onClick = {
                            onTouchInput()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("kid_look_modal_done_btn")
                    )
                }
            }
        }
    }
}
