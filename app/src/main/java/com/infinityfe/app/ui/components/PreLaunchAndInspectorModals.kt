package com.infinityfe.app.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAddCheck
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.PreLaunchPromptState
import com.infinityfe.app.emulator.LaunchCommandInspection
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import com.infinityfe.app.ui.viewmodel.InfinityViewModel
import com.infinityfe.app.ui.viewmodel.closeLaunchCommandInspector
import com.infinityfe.app.ui.viewmodel.confirmPreLaunchPrompt
import com.infinityfe.app.ui.viewmodel.dismissPreLaunchPrompt

private data class PreLaunchOptionUi(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color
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
        BackHandler { viewModel.dismissPreLaunchPrompt() }
        val isControllerMode = uiState.coordinator.inputMode == InputMode.CONTROLLER
        val focusIdx = uiState.coordinator.preLaunchPromptFocusIndex

        val (headerTitle, headerSub, headerIcon, headerAccent, options) = remember(prompt) {
            when (prompt) {
                is PreLaunchPromptState.LowBatteryWarning -> {
                    PromptHeaderBundle(
                        title = "LOW BATTERY LAUNCH GUARD (${prompt.batteryPercent}%)",
                        subtitle = "${prompt.gameTitle} • Unplugged battery is under 15%. Save often to avoid progress loss.",
                        icon = Icons.Rounded.BatteryAlert,
                        accent = InfinityColors.Warning,
                        options = listOf(
                            PreLaunchOptionUi(
                                title = "Launch Game Anyway",
                                subtitle = "Continue launching ${prompt.gameTitle}",
                                icon = Icons.Rounded.PlayArrow,
                                accent = InfinityColors.EnabledGreen
                            ),
                            PreLaunchOptionUi(
                                title = "Cancel Launch",
                                subtitle = "Stay on Infinity FE and plug in charger first",
                                icon = Icons.Rounded.Close,
                                accent = InfinityColors.Danger
                            )
                        )
                    )
                }
                is PreLaunchPromptState.StandaloneZipExtract -> {
                    PromptHeaderBundle(
                        title = "ZIPPED DISC ARCHIVE DETECTED",
                        subtitle = "${prompt.emulatorName} normally expects an extracted disc image instead of ${prompt.fileName}.",
                        icon = Icons.Rounded.FolderZip,
                        accent = InfinityColors.HolographicCyan,
                        options = listOf(
                            PreLaunchOptionUi(
                                title = "Extract in Folder & Launch",
                                subtitle = "Unpack disc image beside the .zip and update library path automatically",
                                icon = Icons.Rounded.FolderZip,
                                accent = InfinityColors.EnabledGreen
                            ),
                            PreLaunchOptionUi(
                                title = "Launch Zipped File Anyway",
                                subtitle = "Send ${prompt.fileName} directly to ${prompt.emulatorName}",
                                icon = Icons.Rounded.PlayArrow,
                                accent = InfinityColors.Warning
                            )
                        )
                    )
                }
                is PreLaunchPromptState.MultiDiscPicker -> {
                    val discRows = prompt.discs.map { disc ->
                        PreLaunchOptionUi(
                            title = "Launch Disc ${disc.discNumber}",
                            subtitle = disc.fileName,
                            icon = Icons.Rounded.Album,
                            accent = InfinityColors.HolographicCyan
                        )
                    } + PreLaunchOptionUi(
                        title = "Generate & Launch .M3U Multi-Disc Playlist",
                        subtitle = "Create a unified .m3u playlist for seamless in-emulator disc swapping",
                        icon = Icons.AutoMirrored.Rounded.PlaylistAddCheck,
                        accent = InfinityColors.EnabledGreen
                    )
                    PromptHeaderBundle(
                        title = "SELECT DISC • ${prompt.gameTitle.uppercase()}",
                        subtitle = "${prompt.discs.size} discs detected in folder",
                        icon = Icons.Rounded.Album,
                        accent = InfinityColors.HolographicCyan,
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
                    indication = null
                ) { viewModel.dismissPreLaunchPrompt() }
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            InfinityCard(
                accent = headerAccent,
                containerColor = InfinityColors.ModalSurfaceTop,
                containerBottomColor = InfinityColors.ModalSurfaceBottom,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier
                    .widthIn(max = 560.dp)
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
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary
                            )
                            Text(
                                text = headerSub,
                                style = MaterialTheme.typography.bodySmall,
                                color = InfinityColors.TextSecondary
                            )
                        }
                    }

                    options.forEachIndexed { idx, opt ->
                        ConsoleFocusItem(
                            focusKey = "pre_launch_opt_$idx",
                            isSelected = idx == focusIdx,
                            isControllerMode = isControllerMode,
                            accent = opt.accent,
                            focusedScale = 1.02f,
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
                                    size = 36.dp,
                                    iconSize = 18.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = opt.title,
                                        style = MaterialTheme.typography.labelLarge,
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

private data class PromptHeaderBundle(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val options: List<PreLaunchOptionUi>
)

@Composable
fun LaunchCommandInspectorHostModal(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel
) {
    val activeInspection = uiState.coordinator.launchCommandInspection
    var lastInspection by remember { mutableStateOf<LaunchCommandInspection?>(null) }
    if (activeInspection != null) {
        lastInspection = activeInspection
    }

    AnimatedVisibility(
        visible = activeInspection != null,
        enter = ConsoleMotion.backdropEnterTransition(),
        exit = ConsoleMotion.backdropExitTransition()
    ) {
        val inspection = lastInspection ?: return@AnimatedVisibility
        BackHandler { viewModel.closeLaunchCommandInspector() }
        val accent = LocalAccentColor.current
        val context = LocalContext.current

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(InfinityColors.ModalScrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { viewModel.closeLaunchCommandInspector() }
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            InfinityCard(
                accent = accent,
                containerColor = InfinityColors.ModalSurfaceTop,
                containerBottomColor = InfinityColors.ModalSurfaceBottom,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .clickable(enabled = false) {}
                    .testTag("launch_command_inspector_modal")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            InfinityIconBadge(icon = Icons.Rounded.Code, accent = accent, isFocused = true)
                            Column {
                                Text(
                                    text = "LAUNCH COMMAND INSPECTOR",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = InfinityColors.TextPrimary
                                )
                                Text(
                                    text = "${inspection.emulatorName} • ${if (inspection.isInstalled) "Installed" else "Not Installed"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (inspection.isInstalled) InfinityColors.EnabledGreen else InfinityColors.Warning
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            InfinityCard(
                                onClick = {
                                    runCatching {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("am start", inspection.amStartPreview))
                                        viewModel.coordinator.postStatus("Copied am start command to clipboard")
                                    }
                                },
                                cornerRadius = 10.dp,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                                modifier = Modifier.testTag("copy_am_start_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy am start",
                                        tint = accent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Copy",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = InfinityColors.TextPrimary
                                    )
                                }
                            }
                            InfinityCard(
                                onClick = { viewModel.closeLaunchCommandInspector() },
                                cornerRadius = 10.dp,
                                contentPadding = PaddingValues(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close Inspector",
                                    tint = InfinityColors.TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    InspectorKeyValueRow("Component", "${inspection.spec.packageName} / ${inspection.spec.activityName ?: "(default launcher)"}")
                    InspectorKeyValueRow("URI Mode & Action", "${inspection.uriModeLabel} • ${inspection.spec.action}")
                    InspectorKeyValueRow("Target Display", inspection.targetDisplaySummary)
                    InspectorKeyValueRow("Flags", inspection.flagsSummary)
                    inspection.spec.dataUri?.let { InspectorKeyValueRow("Data URI", it) }

                    if (inspection.spec.extras.isNotEmpty()) {
                        InfinitySectionHeader(title = "Intent Extras", accent = accent)
                        inspection.spec.extras.forEach { (k, v) ->
                            InspectorKeyValueRow(k, v)
                        }
                    }

                    InfinitySectionHeader(title = "ADB Preview", accent = accent)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(InfinityColors.OledBlack.copy(alpha = 0.75f))
                            .border(1.dp, InfinityColors.HairlineBorder, RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = inspection.amStartPreview,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = InfinityMonoFont,
                            color = accent
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InspectorKeyValueRow(label: String, value: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(InfinityColors.ObsidianContainer.copy(alpha = 0.74f))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = InfinityColors.TextSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = InfinityMonoFont,
            color = InfinityColors.TextPrimary
        )
    }
}
