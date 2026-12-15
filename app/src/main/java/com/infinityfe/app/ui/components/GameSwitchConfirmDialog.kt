package com.infinityfe.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.display.GameSwitchPromptState
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalButtonGlyphGeneration
import com.infinityfe.app.ui.theme.LocalButtonGlyphStyle

private data class GameSwitchOptionItem(
    val index: Int,
    val tag: String,
    val label: String,
    val subtitle: String
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GameSwitchConfirmDialog(
    prompt: GameSwitchPromptState,
    focusIndex: Int,
    isControllerMode: Boolean,
    buttonGlyphStyle: ButtonGlyphStyle,
    onExecuteAction: (Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val prev = prompt.suspendedSession
    val options = remember(prompt) {
        listOf(
            GameSwitchOptionItem(
                index = 0,
                tag = "switch",
                label = "Close ${prev.emulatorName} & Launch ${prompt.nextGameTitle}",
                subtitle = "Clears ${prev.gameTitle} and loads ${prompt.nextGameTitle} fresh"
            ),
            GameSwitchOptionItem(
                index = 1,
                tag = "resume",
                label = "Resume ${prev.gameTitle}",
                subtitle = "Jump back into ${prev.emulatorName} so you can save first"
            ),
            GameSwitchOptionItem(
                index = 2,
                tag = "cancel",
                label = "Cancel",
                subtitle = "Stay here and keep ${prev.gameTitle} paused"
            )
        )
    }
    val glyphGeneration = if (buttonGlyphStyle == LocalButtonGlyphStyle.current) {
        LocalButtonGlyphGeneration.current
    } else {
        ButtonGlyphGeneration.defaultFor(buttonGlyphStyle)
    }
    val swapConfirmBack = com.infinityfe.app.ui.theme.LocalSwapConfirmBackButtons.current
    val glyphs = remember(glyphGeneration, swapConfirmBack) {
        buttonGlyphsFor(glyphGeneration, swapConfirmBack = swapConfirmBack)
    }
    val scrollState = rememberScrollState()

    ConsoleModalBackdrop(
        onDismiss = onDismiss,
        maxWidthDp = 540,
        maxHeightFraction = 0.88f,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("game_switch_confirm_dialog"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(InfinityColors.Warning.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = InfinityColors.Warning,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Game Still Paused in Background",
                        style = MaterialTheme.typography.labelMedium,
                        color = InfinityColors.Warning,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Switch to ${prompt.nextGameTitle}?",
                        style = MaterialTheme.typography.titleMedium,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() }
                    )
                }
                if (!isControllerMode) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("game_switch_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cancel",
                            tint = InfinityColors.TextMuted
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = InfinityColors.SurfaceElevated,
                border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${prev.gameTitle} is still paused in ${prev.emulatorName}. Switching now will close it immediately and any unsaved progress may be lost.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InfinityColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                options.forEach { item ->
                    val focused = isControllerMode && focusIndex == item.index
                    val bringIntoView = remember(item.tag) { BringIntoViewRequester() }
                    LaunchedEffect(isControllerMode, focusIndex) {
                        if (focused) {
                            bringIntoView.bringIntoView()
                        }
                    }

                    val icon = when (item.index) {
                        0 -> Icons.Rounded.SwapHoriz
                        1 -> Icons.Rounded.PlayArrow
                        else -> Icons.Rounded.Close
                    }
                    val tint = when (item.index) {
                        0 -> InfinityColors.Warning
                        1 -> accent
                        else -> InfinityColors.TextMuted
                    }
                    val focusAccent = when (item.index) {
                        0 -> InfinityColors.Warning
                        else -> accent
                    }

                    val rowScale by animateFloatAsState(
                        targetValue = if (focused) 1.015f else 1f,
                        animationSpec = ConsoleMotion.FocusSpring,
                        label = "gameSwitchRowScale"
                    )
                    val rowBg by animateColorAsState(
                        targetValue = if (focused) focusAccent.copy(alpha = 0.22f) else InfinityColors.SurfaceElevated,
                        animationSpec = ConsoleMotion.MicroColorSpec,
                        label = "gameSwitchRowBg"
                    )
                    val rowBorder by animateColorAsState(
                        targetValue = if (focused) focusAccent else InfinityColors.BorderSubtle,
                        animationSpec = ConsoleMotion.MicroColorSpec,
                        label = "gameSwitchRowBorder"
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = rowBg,
                        border = BorderStroke(
                            width = if (focused) 2.dp else 1.dp,
                            color = rowBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                scaleX = rowScale
                                scaleY = rowScale
                            }
                            .bringIntoViewRequester(bringIntoView)
                            .clip(RoundedCornerShape(10.dp))
                            .focusProperties { canFocus = false }
                            .semantics {
                                role = Role.Button
                                selected = focused
                            }
                            .clickable { onExecuteAction(item.index) }
                            .testTag("game_switch_action_${item.tag}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (focused) InfinityColors.TextPrimary else tint,
                                    fontWeight = if (focused || item.index == 0) {
                                        FontWeight.Bold
                                    } else {
                                        FontWeight.Medium
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InfinityColors.TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (focused) {
                                ButtonGlyphCap(
                                    key = glyphs.confirm,
                                    style = buttonGlyphStyle,
                                    accent = focusAccent,
                                    highlighted = true,
                                    capSize = 18.dp,
                                    compact = true
                                )
                            } else {
                                Spacer(Modifier.width(4.dp))
                            }
                        }
                    }
                }
            }

            if (isControllerMode) {
                ButtonPromptBar(
                    prompts = listOf(
                        ButtonPrompt(glyphs.confirm, "Select", highlighted = true),
                        ButtonPrompt("D-Pad", "Choose"),
                        ButtonPrompt(glyphs.back, "Cancel")
                    )
                )
            }
        }
    }
}
