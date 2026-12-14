package com.infinityfe.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.PreLaunchPromptState
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import com.infinityfe.app.ui.viewmodel.InfinityViewModel
import com.infinityfe.app.ui.viewmodel.confirmPreLaunchPrompt
import com.infinityfe.app.ui.viewmodel.dismissPreLaunchPrompt

private data class PreLaunchOptionUi(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color
)

private data class PromptHeaderBundle(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val options: List<PreLaunchOptionUi>
)

@Composable
fun PreLaunchPromptHostModal(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel
) {
    val activePrompt = uiState.coordinator.preLaunchPrompt
    var lastPrompt by remember { mutableStateOf<PreLaunchPromptState?>(null) }
    if (activePrompt != null) {
        lastPrompt = activePrompt
    }

    AnimatedVisibility(
        visible = activePrompt != null,
        enter = ConsoleMotion.backdropEnterTransition(),
        exit = ConsoleMotion.backdropExitTransition()
    ) {
        val prompt = lastPrompt ?: return@AnimatedVisibility
        val extractPercent = uiState.coordinator.standaloneZipExtractProgressPercent
        BackHandler(enabled = extractPercent == null) { viewModel.dismissPreLaunchPrompt() }
        val isControllerMode = uiState.coordinator.inputMode == InputMode.CONTROLLER
        val focusIdx = uiState.coordinator.preLaunchPromptFocusIndex
        val defaultAccent = LocalAccentColor.current

        val (headerTitle, headerSub, headerIcon, headerAccent, options) = remember(prompt, defaultAccent) {
            when (prompt) {
                is PreLaunchPromptState.LowBatteryWarning -> {
                    PromptHeaderBundle(
                        title = "Low Battery (${prompt.batteryPercent}%)",
                        subtitle = "${prompt.gameTitle} · Unplugged battery is under 15%. Save often to avoid losing progress.",
                        icon = Icons.Rounded.BatteryAlert,
                        accent = InfinityColors.Warning,
                        options = listOf(
                            PreLaunchOptionUi(
                                title = "Launch Game",
                                subtitle = "Continue launching ${prompt.gameTitle}",
                                icon = Icons.Rounded.PlayArrow,
                                accent = defaultAccent
                            ),
                            PreLaunchOptionUi(
                                title = "Cancel",
                                subtitle = "Stay in Infinity Launcher",
                                icon = Icons.Rounded.Close,
                                accent = InfinityColors.TextSecondary
                            )
                        )
                    )
                }
                is PreLaunchPromptState.StandaloneZipExtract -> {
                    PromptHeaderBundle(
                        title = "Zipped Disc Archive",
                        subtitle = "${prompt.emulatorName} requires an extracted disc image for ${prompt.fileName}.",
                        icon = Icons.Rounded.FolderZip,
                        accent = defaultAccent,
                        options = listOf(
                            PreLaunchOptionUi(
                                title = "Extract Once & Launch",
                                subtitle = "Unpack into cache or ROM folder with progress bar and reuse on future plays",
                                icon = Icons.Rounded.FolderZip,
                                accent = defaultAccent
                            ),
                            PreLaunchOptionUi(
                                title = "Send .zip Directly",
                                subtitle = "Pass ${prompt.fileName} as-is to ${prompt.emulatorName}",
                                icon = Icons.Rounded.PlayArrow,
                                accent = InfinityColors.TextSecondary
                            )
                        )
                    )
                }
                is PreLaunchPromptState.MultiDiscPicker -> {
                    val discRows = prompt.discs.map { disc ->
                        PreLaunchOptionUi(
                            title = "Disc ${disc.discNumber}",
                            subtitle = disc.fileName,
                            icon = Icons.Rounded.Album,
                            accent = defaultAccent
                        )
                    }
                    PromptHeaderBundle(
                        title = "Choose Disc · ${prompt.gameTitle}",
                        subtitle = "${prompt.discs.size} discs found",
                        icon = Icons.Rounded.Album,
                        accent = defaultAccent,
                        options = discRows
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(InfinityColors.ModalScrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = extractPercent == null
                ) { viewModel.dismissPreLaunchPrompt() }
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            InfinityCard(
                accent = headerAccent,
                containerColor = InfinityColors.ModalSurfaceTop,
                containerBottomColor = InfinityColors.ModalSurfaceBottom,
                cornerRadius = 14.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .clickable(enabled = false) {}
                    .testTag("pre_launch_prompt_modal")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        InfinityIconBadge(icon = headerIcon, accent = headerAccent, isFocused = true)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = headerTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = InfinityColors.TextPrimary
                            )
                            Text(
                                text = headerSub,
                                style = MaterialTheme.typography.bodySmall,
                                color = InfinityColors.TextSecondary
                            )
                        }
                    }

                    if (extractPercent != null) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                                .testTag("standalone_zip_extract_progress")
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Extracting disc image...",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InfinityColors.TextPrimary
                                )
                                Text(
                                    text = "${extractPercent.coerceIn(0, 100)}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = InfinityMonoFont,
                                    color = InfinityColors.TextSecondary
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (extractPercent.coerceIn(0, 100) / 100f) },
                                color = Color.White,
                                trackColor = InfinityColors.ObsidianElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                        }
                    } else {
                        options.forEachIndexed { idx, opt ->
                            ConsoleFocusItem(
                                focusKey = "pre_launch_opt_$idx",
                                isSelected = idx == focusIdx,
                                isControllerMode = isControllerMode,
                                accent = opt.accent,
                                focusedScale = 1.018f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.confirmPreLaunchPrompt(idx) }
                                    .testTag("pre_launch_option_$idx")
                            ) { isFocused ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    InfinityIconBadge(
                                        icon = opt.icon,
                                        accent = opt.accent,
                                        isFocused = isFocused,
                                        size = 34.dp,
                                        iconSize = 17.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = opt.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = InfinityColors.TextPrimary
                                        )
                                        Text(
                                            text = opt.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InfinityColors.TextSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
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
