package com.infinityfe.app.ui.components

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.display.LaunchFallbackState
import com.infinityfe.app.emulator.LaunchFailureKind
import com.infinityfe.app.emulator.ResolvedEmulator
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor

sealed interface FallbackDialogAction {
    val id: String
    val label: String
    val subtitle: String?
}

data class LaunchWithProfileAction(
    val candidate: ResolvedEmulator,
    override val id: String = "launch_${candidate.profile.id}",
    override val label: String = "Launch with ${candidate.profile.name}",
    override val subtitle: String? = "Installed (${candidate.installedPackageName ?: candidate.profile.packageName})"
) : FallbackDialogAction

data class OpenStoreForPackageAction(
    val packageName: String,
    val displayName: String,
    override val id: String = "store_$packageName",
    override val label: String = "Get $displayName on Play Store",
    override val subtitle: String? = packageName
) : FallbackDialogAction

data class OpenStorageSettingsAction(
    override val id: String = "open_storage_settings",
    override val label: String = "Open ROM & Storage Settings",
    override val subtitle: String? = "Grant folder permissions or rescan your ROM root"
) : FallbackDialogAction

data class OpenGameDetailsAction(
    val gameId: Long,
    override val id: String = "open_game_details",
    override val label: String = "Open Game Details & Verify ROM",
    override val subtitle: String? = "Check file access, compute CRC32/MD5/SHA-1, or change emulator"
) : FallbackDialogAction

data class DismissFallbackAction(
    override val id: String = "dismiss_fallback",
    override val label: String = "Dismiss",
    override val subtitle: String? = null
) : FallbackDialogAction

fun buildFallbackActionItems(fallback: LaunchFallbackState): List<FallbackDialogAction> {
    val items = mutableListOf<FallbackDialogAction>()

    when (fallback.failureKind) {
        LaunchFailureKind.MISSING_ROM,
        LaunchFailureKind.ROM_UNREADABLE -> {
            items += OpenStorageSettingsAction()
        }
        LaunchFailureKind.EMULATOR_NOT_INSTALLED,
        LaunchFailureKind.NO_EMULATOR_CONFIGURED,
        LaunchFailureKind.INTENT_REJECTED -> {
            val installedCandidates = fallback.fallbackCandidates.filter { it.isInstalled }
            installedCandidates.forEach { candidate ->
                items += LaunchWithProfileAction(candidate = candidate)
            }

            val addedStorePackages = mutableSetOf<String>()
            val primaryMissing = fallback.missingPackage?.takeIf { it.isNotBlank() }
            if (primaryMissing != null) {
                addedStorePackages += primaryMissing
                items += OpenStoreForPackageAction(
                    packageName = primaryMissing,
                    displayName = fallback.missingEmulatorName ?: primaryMissing
                )
            } else {
                fallback.fallbackCandidates
                    .filter { !it.isInstalled && it.profile.packageName.isNotBlank() }
                    .forEach { candidate ->
                        if (addedStorePackages.size < 3 && addedStorePackages.add(candidate.profile.packageName)) {
                            items += OpenStoreForPackageAction(
                                packageName = candidate.profile.packageName,
                                displayName = candidate.profile.name
                            )
                        }
                    }
            }
        }
    }

    items += OpenGameDetailsAction(gameId = fallback.gameId)
    items += DismissFallbackAction()
    return items
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LaunchFallbackDialog(
    fallback: LaunchFallbackState,
    focusIndex: Int,
    isControllerMode: Boolean,
    buttonGlyphStyle: ButtonGlyphStyle,
    onExecuteAction: (FallbackDialogAction) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val actions = remember(fallback) { buildFallbackActionItems(fallback) }
    val glyphs = remember(buttonGlyphStyle) { buttonGlyphsFor(buttonGlyphStyle) }
    val scrollState = rememberScrollState()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = InfinityColors.SurfaceObsidian,
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.75f)),
            modifier = modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 560.dp)
                .heightIn(max = 540.dp)
                .testTag("launch_fallback_dialog")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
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
                            text = "Launch Issue • ${fallback.platformName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = InfinityColors.Warning,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = fallback.gameTitle,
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
                            modifier = Modifier.testTag("fallback_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss",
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
                        text = fallback.failureReason,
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
                    actions.forEachIndexed { idx, action ->
                        val focused = isControllerMode && focusIndex == idx
                        val bringIntoView = remember(action.id) { BringIntoViewRequester() }
                        LaunchedEffect(isControllerMode, focusIndex, actions.size) {
                            if (focused) {
                                bringIntoView.bringIntoView()
                            }
                        }

                        val icon = when (action) {
                            is LaunchWithProfileAction -> Icons.Rounded.PlayArrow
                            is OpenStoreForPackageAction -> Icons.AutoMirrored.Rounded.OpenInNew
                            is OpenStorageSettingsAction -> Icons.Rounded.FolderOpen
                            is OpenGameDetailsAction -> Icons.Rounded.Info
                            is DismissFallbackAction -> Icons.Rounded.Close
                        }
                        val tint = when (action) {
                            is LaunchWithProfileAction -> accent
                            is OpenStoreForPackageAction -> InfinityColors.Warning
                            is OpenStorageSettingsAction -> accent
                            is OpenGameDetailsAction -> InfinityColors.TextPrimary
                            is DismissFallbackAction -> InfinityColors.TextMuted
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (focused) {
                                accent.copy(alpha = 0.22f)
                            } else {
                                InfinityColors.SurfaceElevated
                            },
                            border = BorderStroke(
                                width = if (focused) 2.dp else 1.dp,
                                color = if (focused) accent else InfinityColors.BorderSubtle
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .bringIntoViewRequester(bringIntoView)
                                .clip(RoundedCornerShape(10.dp))
                                .focusProperties { canFocus = false }
                                .semantics {
                                    role = Role.Button
                                    selected = focused
                                }
                                .clickable { onExecuteAction(action) }
                                .testTag("fallback_action_${action.id}")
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
                                        text = action.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (focused) InfinityColors.TextPrimary else tint,
                                        fontWeight = if (focused || action is LaunchWithProfileAction) {
                                            FontWeight.Bold
                                        } else {
                                            FontWeight.Medium
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val sub = action.subtitle
                                    if (!sub.isNullOrBlank()) {
                                        Text(
                                            text = sub,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InfinityColors.TextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (focused) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = accent
                                    ) {
                                        Text(
                                            text = glyphs.confirm,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InfinityColors.OledBlack,
                                            fontWeight = FontWeight.Black,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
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
                            ButtonPrompt("D-Pad", "Choose Option"),
                            ButtonPrompt(glyphs.back, "Dismiss")
                        )
                    )
                }
            }
        }
    }
}
