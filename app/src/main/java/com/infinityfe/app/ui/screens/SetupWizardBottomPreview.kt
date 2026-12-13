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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.display.SetupWizardUiState
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.InfinityIconBadge
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.theme.InfinityBodyFont
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.theme.neonAmbientBackdrop
import com.infinityfe.app.ui.viewmodel.InfinityUiState

/**
 * Secondary bottom display (3.92" 1240x1080) Large-Text Setup Checklist during Startup Setup Wizard.
 * Strictly touch-only & controller-focus-neutral: shows bold, easy-to-read completed setup milestones.
 */
@Composable
fun SetupWizardBottomPreview(
    uiState: InfinityUiState,
    modifier: Modifier = Modifier
) {
    val metrics = LocalThorDisplayMetrics.current
    val compact = metrics.isCompactDisplay || metrics.isCompactHeight
    val wiz = uiState.coordinator.setupWizard
    val step = wiz.currentStep.coerceIn(1, SetupWizardUiState.TOTAL_STEPS)
    val meta = wizardStepMetaFor(step)
    val settings = uiState.settings
    val perms = uiState.systemPermissions
    val detectedConsoles = remember(uiState.platforms) { uiState.platforms.count { it.gameCount > 0 } }
    val hasCustomStorage = !settings.romRootPath.isNullOrBlank() ||
        !settings.romRootTreeUri.isNullOrBlank() ||
        !settings.mediaRootPath.isNullOrBlank() ||
        !settings.mediaRootTreeUri.isNullOrBlank()

    val onlineSummary = when {
        uiState.rommState.isConnected && uiState.raState.isLoggedIn -> "RomM & RetroAchievements Ready"
        uiState.rommState.isConnected -> "RomM Server Connected"
        uiState.raState.isLoggedIn -> "RetroAchievements (${uiState.raState.username})"
        step > 6 -> "Optional — Skipped for Now"
        else -> "Optional Home Server & Trophies"
    }
    val onlineAccent = when {
        uiState.raState.isLoggedIn && !uiState.rommState.isConnected -> InfinityColors.TrophyGold
        else -> InfinityColors.CyberPurple
    }

    Box(
        modifier = modifier
            .testTag("setup_wizard_bottom_preview")
            .fillMaxSize()
            .focusProperties { canFocus = false }
            .neonAmbientBackdrop(accent = meta.accent)
            .padding(horizontal = if (compact) 14.dp else 18.dp, vertical = if (compact) 12.dp else 16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 12.dp)
        ) {
            // Bold Large-Text Progress Header (No COMPANION HUD bar)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Step $step of ${SetupWizardUiState.TOTAL_STEPS} — ${meta.title}",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = InfinityDisplayFont,
                            fontSize = if (compact) 19.sp else 21.sp,
                            lineHeight = if (compact) 23.sp else 25.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    )
                    InfinityPillBadge(
                        text = "SETUP CHECKLIST",
                        accent = meta.accent,
                        filled = true,
                        compact = false
                    )
                }

                // Sleek thin segmented light bar matching top wizard display
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (idx in 1..SetupWizardUiState.TOTAL_STEPS) {
                        val idxMeta = wizardStepMetaFor(idx)
                        val isCurrent = idx == step
                        val stepBrush = when {
                            isCurrent -> Brush.horizontalGradient(
                                listOf(meta.accent, meta.secondaryAccent)
                            )
                            idx < step -> Brush.horizontalGradient(
                                listOf(idxMeta.accent.copy(alpha = 0.80f), idxMeta.secondaryAccent.copy(alpha = 0.68f))
                            )
                            else -> Brush.horizontalGradient(
                                listOf(Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.08f))
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(if (isCurrent) 1.45f else 1f)
                                .height(if (isCurrent) 3.5.dp else 2.5.dp)
                                .clip(CircleShape)
                                .background(stepBrush)
                        )
                    }
                }
            }

            // Large-Text Checklist of Setup Steps
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
            ) {
                val dockSummary = if (settings.screenMode == ScreenMode.AUTO_DUAL) {
                    when {
                        !settings.bottomDockEnabled -> "Dual-Screen • Dock Off"
                        settings.autoHideBottomDock -> "Dual-Screen • Auto-Hide Dock"
                        else -> "Dual-Screen • Dock Always On"
                    }
                } else {
                    "Single-Screen Split Layout"
                }
                LargeWizardChecklistCard(
                    icon = Icons.Rounded.DisplaySettings,
                    title = "Screens & Dock",
                    statusText = dockSummary,
                    accent = InfinityColors.WizardSky,
                    isCompleted = step > 2,
                    isCurrent = step == 2
                )
                LargeWizardChecklistCard(
                    icon = Icons.Rounded.Security,
                    title = "Permissions & Home",
                    statusText = buildString {
                        if (perms.allFilesAccess) {
                            append("Folder Access Allowed (${perms.grantedCount}/${perms.totalCount})")
                        } else {
                            append("Folder Access Needed")
                        }
                        if (uiState.isDefaultHomeLauncher) {
                            append(" • Default Home Active")
                        }
                    },
                    accent = if (perms.allFilesAccess) InfinityColors.Success else InfinityColors.Warning,
                    isCompleted = perms.allFilesAccess && step >= 3,
                    isCurrent = step == 3,
                    emeraldTintWhenDone = perms.allFilesAccess
                )
                LargeWizardChecklistCard(
                    icon = Icons.Rounded.FolderCopy,
                    title = "Game Folders",
                    statusText = buildString {
                        append(
                            when {
                                settings.hasSecondaryRomRoot -> "2 Game Folders Ready (Primary + Folder 2)"
                                hasCustomStorage -> "Custom Folders Selected"
                                else -> "Default Infinity FE Folders"
                            }
                        )
                        if (wiz.createConsoleSubfolders) {
                            append(" • ES-DE Folders On")
                        }
                    },
                    accent = InfinityColors.WizardTeal,
                    isCompleted = step > 4,
                    isCurrent = step == 4
                )
                LargeWizardChecklistCard(
                    icon = Icons.Rounded.SportsEsports,
                    title = "Game Players",
                    statusText = if (detectedConsoles > 0) {
                        "$detectedConsoles ${if (detectedConsoles == 1) "Console" else "Consoles"} Ready"
                    } else {
                        "Auto-Assign Ready for Games"
                    },
                    accent = InfinityColors.WizardCoral,
                    isCompleted = step > 5,
                    isCurrent = step == 5
                )
                LargeWizardChecklistCard(
                    icon = Icons.Rounded.CloudDone,
                    title = "Online Accounts",
                    statusText = onlineSummary,
                    accent = onlineAccent,
                    isCompleted = step > 6 || uiState.rommState.isConnected || uiState.raState.isLoggedIn,
                    isCurrent = step == 6
                )
                LargeWizardChecklistCard(
                    icon = Icons.Rounded.Tune,
                    title = "Sound & Controls",
                    statusText = "${if (settings.homeMusicEnabled) "Music ${(settings.musicVolume * 100f).toInt()}%" else "Music Off"} • ${glyphStyleDisplayName(settings.buttonGlyphStyle)} Glyphs",
                    accent = InfinityColors.WizardRose,
                    isCompleted = step > 7,
                    isCurrent = step == 7
                )
                LargeWizardChecklistCard(
                    icon = Icons.Rounded.RocketLaunch,
                    title = "Ready to Play",
                    statusText = if (step == SetupWizardUiState.TOTAL_STEPS) {
                        "Review & Launch • Auto-Scans Games"
                    } else {
                        "Finish Setup to Start Playing"
                    },
                    accent = InfinityColors.NeonCyan,
                    isCompleted = false,
                    isCurrent = step == SetupWizardUiState.TOTAL_STEPS
                )
            }
        }
    }
}

@Composable
private fun LargeWizardChecklistCard(
    icon: ImageVector,
    title: String,
    statusText: String,
    accent: Color,
    isCompleted: Boolean,
    isCurrent: Boolean,
    emeraldTintWhenDone: Boolean = false
) {
    val badgeColor = if (isCompleted) InfinityColors.Success else accent
    val tintColor = when {
        emeraldTintWhenDone -> InfinityColors.Success
        isCurrent -> accent
        isCompleted -> accent
        else -> null
    }
    val tintStrength = when {
        emeraldTintWhenDone -> 0.24f
        isCurrent -> 0.24f
        isCompleted -> 0.14f
        else -> 0f
    }

    InfinityCard(
        isHighlighted = isCurrent || emeraldTintWhenDone,
        accent = if (emeraldTintWhenDone) InfinityColors.Success else accent,
        cornerRadius = 14.dp,
        containerColor = if (tintColor != null) {
            InfinityColors.semanticGlassTop(tintColor, tintStrength * 0.75f)
        } else {
            InfinityColors.SmokedGlassTop
        },
        containerBottomColor = if (tintColor != null) {
            InfinityColors.semanticGlassBottom(tintColor, strength = tintStrength * 0.45f)
        } else {
            InfinityColors.SmokedGlassBottom
        },
        restingBorderColor = when {
            emeraldTintWhenDone -> InfinityColors.Success.copy(alpha = 0.62f)
            isCurrent -> accent.copy(alpha = 0.72f)
            isCompleted -> InfinityColors.Success.copy(alpha = 0.38f)
            else -> InfinityColors.TopLitGlassEdge
        },
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            InfinityIconBadge(
                icon = if (isCompleted) Icons.Rounded.CheckCircle else icon,
                accent = badgeColor,
                isFocused = isCurrent || isCompleted,
                size = 34.dp,
                iconSize = 18.dp,
                cornerRadius = 10.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = InfinityDisplayFont,
                        fontSize = 15.5.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (isCurrent || isCompleted) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = InfinityBodyFont,
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp
                    ),
                    color = when {
                        emeraldTintWhenDone -> Color(0xFFD1FAE5)
                        isCurrent -> InfinityColors.TextPrimary.copy(alpha = 0.92f)
                        isCompleted -> InfinityColors.TextSecondary
                        else -> InfinityColors.TextMuted
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isCurrent) {
                InfinityPillBadge(
                    text = "NOW",
                    accent = accent,
                    filled = true,
                    compact = true
                )
            } else if (isCompleted) {
                InfinityPillBadge(
                    text = "DONE",
                    accent = InfinityColors.Success,
                    filled = false,
                    compact = true
                )
            }
        }
    }
}
