package com.infinityfe.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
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
import com.infinityfe.app.ui.viewmodel.InfinityViewModel

/**
 * Secondary bottom display (3.92" 1240x1080) Zero-Scroll Setup Checklist during Startup Setup Wizard.
 * Fits Steps 2 through 8 simultaneously without scrolling: slim single-line rows for non-current steps
 * and an expanded spotlight card for the active step.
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
    val hasCustomStorage = !settings.romRootTreeUri.isNullOrBlank() ||
        (!settings.romRootPath.isNullOrBlank() && settings.romRootPath != InfinityViewModel.DEFAULT_ROM_ROOT_PATH) ||
        !settings.mediaRootTreeUri.isNullOrBlank() ||
        (!settings.mediaRootPath.isNullOrBlank() && settings.mediaRootPath != InfinityViewModel.DEFAULT_MEDIA_ROOT_PATH)

    val screenModeSummary = if (settings.screenMode == ScreenMode.AUTO_DUAL) {
        "Dual-Screen"
    } else {
        "Single-Screen"
    }
    val screenModeExpanded = if (settings.screenMode == ScreenMode.AUTO_DUAL) {
        "Dual-Screen • Top game showcase + bottom companion"
    } else {
        "Single-Screen • Side-by-side layout on one display"
    }

    val permsShort = if (perms.allFilesAccess) {
        "${perms.grantedCount}/${perms.totalCount} Allowed"
    } else {
        "Required"
    }
    val permsExpanded = buildString {
        if (perms.allFilesAccess) {
            append("Folder Access Allowed (${perms.grantedCount}/${perms.totalCount})")
        } else {
            append("Full Folder Access Required to Continue")
        }
        if (uiState.isDefaultHomeLauncher) {
            append(" • Default Home Active")
        }
    }

    val foldersShort = when {
        settings.hasSecondaryRomRoot -> "2 Folders"
        hasCustomStorage -> "Custom"
        else -> "Default"
    }
    val foldersExpanded = buildString {
        append(
            when {
                settings.hasSecondaryRomRoot -> "2 Game Folders Ready (Primary + Folder 2)"
                hasCustomStorage -> "Custom Folders Selected"
                else -> "Default Infinity Launcher Folders"
            }
        )
        if (wiz.createConsoleSubfolders) {
            append(" • ES-DE Folders On")
        }
    }

    val playersShort = if (detectedConsoles > 0) {
        "$detectedConsoles ${if (detectedConsoles == 1) "Console" else "Consoles"}"
    } else {
        "Auto-Assign"
    }
    val playersExpanded = if (detectedConsoles > 0) {
        "$detectedConsoles ${if (detectedConsoles == 1) "Console" else "Consoles"} Matched & Ready"
    } else {
        "Auto-Assign Ready When Games Are Scanned"
    }

    val onlineShort = when {
        uiState.rommState.isConnected && uiState.raState.isLoggedIn -> "RomM + RA"
        uiState.rommState.isConnected -> "RomM Ready"
        uiState.raState.isLoggedIn -> "RA Ready"
        step > 6 -> "Skipped"
        else -> "Optional"
    }
    val onlineExpanded = when {
        uiState.rommState.isConnected && uiState.raState.isLoggedIn -> "RomM & RetroAchievements Connected"
        uiState.rommState.isConnected -> "RomM Server Connected"
        uiState.raState.isLoggedIn -> "RetroAchievements (${uiState.raState.username})"
        step > 6 -> "Optional — Skipped for Now"
        else -> "Optional RomM Server & RetroAchievements"
    }
    val onlineAccent = if (uiState.rommState.isConnected || uiState.raState.isLoggedIn) {
        InfinityColors.Success
    } else {
        InfinityColors.SteamCoolBlue
    }

    val musicActive = settings.homeMusicEnabled && settings.musicVolume > 0.005f
    val soundShort = "${glyphStyleDisplayName(settings.buttonGlyphStyle)} • ${
        if (musicActive) "${(settings.musicVolume * 100f).toInt()}%" else "Off"
    }"
    val soundExpanded = "${
        if (musicActive) "Music ${(settings.musicVolume * 100f).toInt()}%" else "Music Off"
    } • ${glyphStyleDisplayName(settings.buttonGlyphStyle)} Glyphs"

    Box(
        modifier = modifier
            .testTag("setup_wizard_bottom_preview")
            .fillMaxSize()
            .focusProperties { canFocus = false }
            .neonAmbientBackdrop(accent = meta.accent)
            .padding(horizontal = if (compact) 12.dp else 16.dp, vertical = if (compact) 8.dp else 11.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
        ) {
            // Compact Header + 8-segment light bar
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Step $step of ${SetupWizardUiState.TOTAL_STEPS} — ${meta.title}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = InfinityDisplayFont,
                            fontSize = if (compact) 16.sp else 18.sp,
                            lineHeight = if (compact) 19.sp else 21.sp,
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
                        compact = true
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (idx in 1..SetupWizardUiState.TOTAL_STEPS) {
                        val idxMeta = wizardStepMetaFor(idx)
                        val isCurrent = idx == step
                        val stepBrush = when {
                            isCurrent -> Brush.horizontalGradient(listOf(meta.accent, meta.secondaryAccent))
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
                                .height(if (isCurrent) 3.dp else 2.dp)
                                .clip(CircleShape)
                                .background(stepBrush)
                        )
                    }
                }
            }

            // Zero-scroll checklist: Steps 2 through 8, slim list with only current step expanded
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("setup_wizard_companion_zero_scroll_list"),
                verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 5.dp)
            ) {
                CompanionWizardChecklistRow(
                    stepNumber = 2,
                    icon = Icons.Rounded.DisplaySettings,
                    title = "Screen Mode",
                    shortStatus = screenModeSummary,
                    expandedStatus = screenModeExpanded,
                    accent = InfinityColors.SteamCoolBlue,
                    isCompleted = step > 2,
                    isCurrent = step == 2,
                    modifier = Modifier.weight(if (step == 2) 1.75f else 1f)
                )
                CompanionWizardChecklistRow(
                    stepNumber = 3,
                    icon = Icons.Rounded.Security,
                    title = "Permissions & Home",
                    shortStatus = permsShort,
                    expandedStatus = permsExpanded,
                    accent = if (perms.allFilesAccess) InfinityColors.Success else InfinityColors.Danger,
                    isCompleted = perms.allFilesAccess && step > 3,
                    isCurrent = step == 3,
                    emeraldTintWhenDone = perms.allFilesAccess,
                    requiredAlert = !perms.allFilesAccess && step >= 3,
                    modifier = Modifier.weight(if (step == 3) 1.75f else 1f)
                )
                CompanionWizardChecklistRow(
                    stepNumber = 4,
                    icon = Icons.Rounded.FolderCopy,
                    title = "Game Folders",
                    shortStatus = foldersShort,
                    expandedStatus = foldersExpanded,
                    accent = InfinityColors.SteamCoolBlue,
                    isCompleted = step > 4,
                    isCurrent = step == 4,
                    modifier = Modifier.weight(if (step == 4) 1.75f else 1f)
                )
                CompanionWizardChecklistRow(
                    stepNumber = 5,
                    icon = Icons.Rounded.SportsEsports,
                    title = "Game Players",
                    shortStatus = playersShort,
                    expandedStatus = playersExpanded,
                    accent = InfinityColors.SteamCoolBlue,
                    isCompleted = step > 5,
                    isCurrent = step == 5,
                    modifier = Modifier.weight(if (step == 5) 1.75f else 1f)
                )
                CompanionWizardChecklistRow(
                    stepNumber = 6,
                    icon = Icons.Rounded.CloudDone,
                    title = "Online Accounts",
                    shortStatus = onlineShort,
                    expandedStatus = onlineExpanded,
                    accent = onlineAccent,
                    isCompleted = step > 6 || uiState.rommState.isConnected || uiState.raState.isLoggedIn,
                    isCurrent = step == 6,
                    modifier = Modifier.weight(if (step == 6) 1.75f else 1f)
                )
                CompanionWizardChecklistRow(
                    stepNumber = 7,
                    icon = Icons.Rounded.Tune,
                    title = "Sound & Controls",
                    shortStatus = soundShort,
                    expandedStatus = soundExpanded,
                    accent = InfinityColors.SteamCoolBlue,
                    isCompleted = step > 7,
                    isCurrent = step == 7,
                    modifier = Modifier.weight(if (step == 7) 1.75f else 1f)
                )
                CompanionWizardChecklistRow(
                    stepNumber = 8,
                    icon = Icons.Rounded.RocketLaunch,
                    title = "Ready to Play",
                    shortStatus = if (step == SetupWizardUiState.TOTAL_STEPS) "Launch" else "Final Step",
                    expandedStatus = "Review your setup & open your game library",
                    accent = InfinityColors.SteamCoolBlue,
                    isCompleted = false,
                    isCurrent = step == SetupWizardUiState.TOTAL_STEPS,
                    modifier = Modifier.weight(if (step == SetupWizardUiState.TOTAL_STEPS) 1.75f else 1f)
                )
            }
        }
    }
}

@Composable
private fun CompanionWizardChecklistRow(
    stepNumber: Int,
    icon: ImageVector,
    title: String,
    shortStatus: String,
    expandedStatus: String,
    accent: Color,
    isCompleted: Boolean,
    isCurrent: Boolean,
    emeraldTintWhenDone: Boolean = false,
    requiredAlert: Boolean = false,
    modifier: Modifier = Modifier
) {
    val badgeColor = when {
        requiredAlert -> InfinityColors.Danger
        isCompleted -> InfinityColors.Success
        else -> accent
    }
    val tintColor = when {
        requiredAlert -> InfinityColors.Danger
        emeraldTintWhenDone -> InfinityColors.Success
        isCurrent -> accent
        isCompleted -> InfinityColors.Success
        else -> null
    }
    val tintStrength = when {
        requiredAlert -> 0.24f
        isCurrent -> 0.26f
        emeraldTintWhenDone -> 0.16f
        isCompleted -> 0.10f
        else -> 0f
    }

    InfinityCard(
        isHighlighted = isCurrent || requiredAlert,
        accent = badgeColor,
        cornerRadius = if (isCurrent) 13.dp else 10.dp,
        containerColor = if (tintColor != null) {
            InfinityColors.semanticGlassTop(tintColor, tintStrength)
        } else {
            InfinityColors.SmokedGlassTop
        },
        containerBottomColor = if (tintColor != null) {
            InfinityColors.semanticGlassBottom(tintColor, strength = tintStrength * 0.6f)
        } else {
            InfinityColors.SmokedGlassBottom
        },
        restingBorderColor = when {
            requiredAlert -> InfinityColors.Danger.copy(alpha = 0.72f)
            isCurrent -> accent.copy(alpha = 0.76f)
            emeraldTintWhenDone || isCompleted -> InfinityColors.Success.copy(alpha = 0.36f)
            else -> InfinityColors.TopLitGlassEdge
        },
        contentPadding = PaddingValues(
            horizontal = if (isCurrent) 11.dp else 9.dp,
            vertical = if (isCurrent) 6.dp else 3.dp
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("companion_wizard_step_${stepNumber}_row")
    ) {
        if (isCurrent) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                InfinityIconBadge(
                    icon = if (isCompleted) Icons.Rounded.CheckCircle else icon,
                    accent = badgeColor,
                    isFocused = true,
                    size = 30.dp,
                    iconSize = 16.dp,
                    cornerRadius = 9.dp
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = InfinityDisplayFont,
                            fontSize = 14.5.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = expandedStatus,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = InfinityBodyFont,
                            fontSize = 11.5.sp,
                            lineHeight = 14.5.sp
                        ),
                        color = when {
                            requiredAlert -> Color(0xFFFECACA)
                            emeraldTintWhenDone -> Color(0xFFD1FAE5)
                            else -> InfinityColors.TextPrimary.copy(alpha = 0.92f)
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                InfinityPillBadge(
                    text = if (requiredAlert) "REQUIRED" else "NOW",
                    accent = if (requiredAlert) InfinityColors.Danger else accent,
                    filled = true,
                    compact = true
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InfinityIconBadge(
                    icon = if (isCompleted) Icons.Rounded.CheckCircle else icon,
                    accent = badgeColor,
                    isFocused = isCompleted,
                    size = 22.dp,
                    iconSize = 12.dp,
                    cornerRadius = 7.dp
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = InfinityDisplayFont,
                        fontSize = 12.5.sp,
                        lineHeight = 15.sp,
                        fontWeight = if (isCompleted) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    color = if (isCompleted) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = shortStatus,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityBodyFont,
                        fontSize = 11.sp,
                        lineHeight = 13.sp
                    ),
                    color = when {
                        requiredAlert -> InfinityColors.Danger
                        isCompleted -> Color(0xFFA7F3D0)
                        else -> InfinityColors.TextMuted
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isCompleted) {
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
}
