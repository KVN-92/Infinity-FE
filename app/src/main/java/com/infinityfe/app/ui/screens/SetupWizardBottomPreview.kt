package com.infinityfe.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.emulator.formatReadableStoragePath
import com.infinityfe.app.ui.components.InfinityBrandMark
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.InfinityIconBadge
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.theme.neonAmbientBackdrop
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import com.infinityfe.app.ui.viewmodel.InfinityViewModel

/**
 * Secondary bottom display (3.92" 1240x1080) live preview card during Startup Setup Wizard.
 * Touch-only & controller-focus-neutral: tracks current step progress and configured values live.
 */
@Composable
fun SetupWizardBottomPreview(
    uiState: InfinityUiState,
    modifier: Modifier = Modifier
) {
    val metrics = LocalThorDisplayMetrics.current
    val compact = metrics.isCompactDisplay || metrics.isCompactHeight
    val wiz = uiState.coordinator.setupWizard
    val accent = LocalAccentColor.current
    val step = wiz.currentStep.coerceIn(1, 7)
    val meta = wizardStepMetaFor(step, accent)
    val settings = uiState.settings
    val perms = uiState.systemPermissions
    val detectedConsoles = remember(uiState.platforms) { uiState.platforms.count { it.gameCount > 0 } }
    val romPath = remember(settings.romRootPath, settings.romRootTreeUri) {
        formatReadableStoragePath(settings.romRootPath ?: InfinityViewModel.DEFAULT_ROM_ROOT_PATH, settings.romRootTreeUri)
    }
    val mediaPath = remember(settings.mediaRootPath, settings.mediaRootTreeUri) {
        formatReadableStoragePath(settings.mediaRootPath ?: InfinityViewModel.DEFAULT_MEDIA_ROOT_PATH, settings.mediaRootTreeUri)
    }

    Box(
        modifier = modifier
            .testTag("setup_wizard_bottom_preview")
            .fillMaxSize()
            .neonAmbientBackdrop(accent = accent)
            .padding(if (compact) 12.dp else 16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header Card with live step progress
            InfinityCard(
                isHighlighted = true,
                accent = meta.accent,
                cornerRadius = 16.dp,
                contentPadding = PaddingValues(if (compact) 10.dp else 12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        InfinityBrandMark(
                            width = 22.dp,
                            height = 12.dp,
                            accent = meta.accent
                        )
                        Text(
                            text = "COMPANION HUD • SETUP PREVIEW",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = InfinityMonoFont,
                                letterSpacing = 1.0.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = meta.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InfinityIconBadge(
                            icon = meta.icon,
                            accent = meta.accent,
                            isFocused = true,
                            size = if (compact) 32.dp else 36.dp,
                            iconSize = 18.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Setup Preview",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1
                            )
                            Text(
                                text = "Step $step of 7 — ${meta.title}",
                                style = MaterialTheme.typography.labelSmall,
                                color = meta.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        InfinityPillBadge(
                            text = "${(step * 100) / 7}%",
                            accent = meta.accent,
                            filled = true,
                            compact = true,
                            monospace = true
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (idx in 1..7) {
                            val stepBrush = when {
                                idx == step -> Brush.horizontalGradient(
                                    listOf(meta.accent, InfinityColors.HolographicViolet)
                                )
                                idx < step -> Brush.horizontalGradient(
                                    listOf(meta.accent.copy(alpha = 0.55f), meta.accent.copy(alpha = 0.40f))
                                )
                                else -> Brush.horizontalGradient(
                                    listOf(InfinityColors.HairlineBorder, InfinityColors.HairlineBorder)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(stepBrush)
                            )
                        }
                    }
                }
            }

            // Live Configuration Snapshot Grid
            InfinityCard(
                isHighlighted = false,
                accent = accent,
                cornerRadius = 14.dp,
                contentPadding = PaddingValues(if (compact) 10.dp else 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 9.dp)
                ) {
                    PreviewStatusRow(
                        icon = Icons.Rounded.DisplaySettings,
                        label = "Screens & Home",
                        value = "${if (settings.screenMode == ScreenMode.AUTO_DUAL) "Dual-Screen" else "Single"} • Bottom Bar ${if (settings.autoHideBottomDock) "Auto-Hide" else "Always On"} • Home ${if (uiState.isDefaultHomeLauncher) "Active" else "Not Set"}",
                        accent = InfinityColors.DownloadsAccent,
                        highlighted = step == 2
                    )
                    PreviewStatusRow(
                        icon = Icons.Rounded.Security,
                        label = "Permissions",
                        value = "Folder Access: ${if (perms.allFilesAccess) "Allowed" else "Needed"} (${perms.grantedCount}/${perms.totalCount} total)",
                        accent = if (perms.allFilesAccess) InfinityColors.SettingsAccent else InfinityColors.Warning,
                        highlighted = step == 3
                    )
                    PreviewStatusRow(
                        icon = Icons.Rounded.FolderCopy,
                        label = "Games & Artwork",
                        value = "$romPath • $mediaPath",
                        accent = InfinityColors.LocalLibraryAccent,
                        highlighted = step == 4
                    )
                    PreviewStatusRow(
                        icon = Icons.Rounded.SportsEsports,
                        label = "Consoles & Players",
                        value = "$detectedConsoles console(s) with games • Auto-pick ready",
                        accent = InfinityColors.RaAccent,
                        highlighted = step == 5
                    )
                    PreviewStatusRow(
                        icon = Icons.Rounded.CloudDone,
                        label = "Online Accounts",
                        value = "RomM: ${if (uiState.rommState.isConnected) "Connected" else "Optional"} • RA: ${if (uiState.raState.isLoggedIn) uiState.raState.username else "Optional"}",
                        accent = InfinityColors.RommAccent,
                        highlighted = step == 6
                    )
                }
            }

            // Bottom Companion Hint Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    InfinityBrandMark(
                        width = 24.dp,
                        height = 14.dp,
                        accent = accent
                    )
                    Text(
                        text = "Controller controls top display",
                        style = MaterialTheme.typography.labelSmall,
                        color = InfinityColors.TextSecondary,
                        maxLines = 1
                    )
                }
                Text(
                    text = "Hold [Select] 2s to Swap",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = InfinityMonoFont,
                    color = InfinityColors.TextMuted,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun PreviewStatusRow(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    highlighted: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        InfinityIconBadge(
            icon = icon,
            accent = accent,
            isFocused = highlighted,
            size = 28.dp,
            iconSize = 14.dp
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 2.dp, end = 4.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (highlighted) FontWeight.Bold else FontWeight.SemiBold,
                color = if (highlighted) InfinityColors.TextPrimary else InfinityColors.TextSecondary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall.copy(lineHeight = 13.5.sp),
                color = if (highlighted) accent else InfinityColors.TextMuted
            )
        }
    }
}
