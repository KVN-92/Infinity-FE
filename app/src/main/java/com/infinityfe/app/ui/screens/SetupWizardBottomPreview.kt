package com.infinityfe.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.infinityfe.app.ui.components.FramelessHairlineDivider
import com.infinityfe.app.ui.components.InfinityBrandMark
import com.infinityfe.app.ui.components.companionHingeBridgedBackdrop
import com.infinityfe.app.ui.theme.InfinityBodyFont
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import com.infinityfe.app.ui.viewmodel.InfinityViewModel

/**
 * Secondary bottom display (3.92" 1240x1080) Frameless Zero-Scroll Setup Checklist during
 * Startup Setup Wizard. Strictly touch-only (`canFocus = false`) so Display 1 never steals
 * Top-screen controller focus, with tap-to-jump on unlocked steps and seamless cross-hinge glow.
 */
@Composable
fun SetupWizardBottomPreview(
    uiState: InfinityUiState,
    onJumpToStep: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val metrics = LocalThorDisplayMetrics.current
    val compact = metrics.isCompactDisplay || metrics.isCompactHeight
    val wiz = uiState.coordinator.setupWizard
    val step = wiz.currentStep.coerceIn(1, SetupWizardUiState.TOTAL_STEPS)
    val meta = wizardStepMetaFor(step)
    val animatedAccent by animateColorAsState(
        targetValue = meta.accent,
        animationSpec = tween(380),
        label = "companion_wizard_accent"
    )
    val animatedSecondary by animateColorAsState(
        targetValue = meta.secondaryAccent,
        animationSpec = tween(380),
        label = "companion_wizard_secondary"
    )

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
        "Top game showcase paired with this live bottom deck"
    } else {
        "Side-by-side single-screen layout on primary display"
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
            append("Allow Full Folder Access to unlock Steps 4–8")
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
                settings.hasSecondaryRomRoot -> "Primary + 2nd Game Folder configured"
                hasCustomStorage -> "Custom game & media folders ready"
                else -> "Default Infinity Launcher folders"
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
        "$detectedConsoles ${if (detectedConsoles == 1) "console" else "consoles"} matched & ready to launch"
    } else {
        "Auto-Assign matches emulators once games are scanned"
    }

    val onlineShort = when {
        uiState.rommState.isConnected && uiState.raState.isLoggedIn -> "RomM + RA"
        uiState.rommState.isConnected -> "RomM Ready"
        uiState.raState.isLoggedIn -> "RA Ready"
        step > 6 -> "Skipped"
        else -> "Optional"
    }
    val onlineExpanded = when {
        uiState.rommState.isConnected && uiState.raState.isLoggedIn -> "RomM Server & RetroAchievements linked"
        uiState.rommState.isConnected -> "RomM Server connected for cloud downloads"
        uiState.raState.isLoggedIn -> "RetroAchievements (${uiState.raState.username})"
        step > 6 -> "Optional — skipped for now, link anytime in Settings"
        else -> "Link RomM Server or RetroAchievements (optional)"
    }

    val musicActive = settings.homeMusicEnabled && settings.musicVolume > 0.005f
    val soundShort = "${glyphStyleDisplayName(settings.buttonGlyphStyle)} • ${
        if (musicActive) "${(settings.musicVolume * 100f).toInt()}%" else "Off"
    }"
    val soundExpanded = "${
        if (musicActive) "Music ${(settings.musicVolume * 100f).toInt()}%" else "Music Off"
    } • ${glyphStyleDisplayName(settings.buttonGlyphStyle)} controller glyphs"

    val horizontalPad = if (compact) 14.dp else 18.dp

    Box(
        modifier = modifier
            .testTag("setup_wizard_bottom_preview")
            .fillMaxSize()
            .focusProperties { canFocus = false }
            .companionHingeBridgedBackdrop(
                accent = animatedAccent,
                secondaryAccent = animatedSecondary,
                topGlowStrength = 0.24f
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .focusProperties { canFocus = false }
        ) {
            // Edge-to-edge 8-segment hairline progress bar synced to Top Screen
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                for (idx in 1..SetupWizardUiState.TOTAL_STEPS) {
                    val segMeta = wizardStepMetaFor(idx)
                    val segBrush = when {
                        idx == step -> Brush.horizontalGradient(listOf(animatedAccent, animatedSecondary))
                        idx < step -> Brush.horizontalGradient(
                            listOf(
                                segMeta.accent.copy(alpha = 0.72f),
                                segMeta.secondaryAccent.copy(alpha = 0.56f)
                            )
                        )
                        else -> Brush.horizontalGradient(
                            listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.06f))
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(segBrush)
                    )
                }
            }

            // Slim frameless brand + step counter header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = horizontalPad,
                        vertical = if (compact) 8.dp else 10.dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    InfinityBrandMark(
                        width = if (compact) 24.dp else 28.dp,
                        height = if (compact) 13.dp else 15.dp,
                        showAmbientHalo = true
                    )
                    Text(
                        text = "INFINITY SETUP",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = InfinityDisplayFont,
                            fontSize = if (compact) 12.sp else 13.sp,
                            letterSpacing = 1.1.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = "STEP $step / ${SetupWizardUiState.TOTAL_STEPS}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityMonoFont,
                        fontSize = if (compact) 10.5.sp else 11.5.sp,
                        letterSpacing = 0.7.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = animatedAccent,
                    maxLines = 1
                )
            }

            FramelessHairlineDivider(
                accent = animatedAccent,
                alpha = 0.14f
            )

            // Welcome companion banner when on Step 1
            if (step == 1) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    animatedAccent.copy(alpha = 0.14f),
                                    animatedAccent.copy(alpha = 0.04f),
                                    Color.Transparent
                                )
                            )
                        )
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .width(3.dp)
                            .height(if (compact) 38.dp else 44.dp)
                            .background(
                                Brush.verticalGradient(listOf(animatedAccent, animatedSecondary))
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = horizontalPad,
                                end = horizontalPad,
                                top = if (compact) 7.dp else 9.dp,
                                bottom = if (compact) 7.dp else 9.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = "WELCOME",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = InfinityDisplayFont,
                                    fontSize = if (compact) 11.sp else 12.sp,
                                    letterSpacing = 0.9.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = InfinityColors.TextPrimary,
                                maxLines = 1
                            )
                            Text(
                                text = "Tap Start Setup above, or tap an unlocked step below.",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = InfinityBodyFont,
                                    fontSize = if (compact) 10.5.sp else 11.5.sp
                                ),
                                color = InfinityColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "ACTIVE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = InfinityMonoFont,
                                fontSize = 9.5.sp,
                                letterSpacing = 0.8.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = animatedAccent
                        )
                    }
                }
                FramelessHairlineDivider(alpha = 0.08f)
            }

            // Zero-scroll frameless hairline checklist for Steps 2 through 8
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("setup_wizard_companion_zero_scroll_list")
                    .focusProperties { canFocus = false }
            ) {
                val rows = listOf(
                    CompanionChecklistEntry(
                        stepNumber = 2,
                        icon = Icons.Rounded.DisplaySettings,
                        title = "Screen Mode",
                        shortStatus = screenModeSummary,
                        expandedStatus = screenModeExpanded,
                        accent = wizardStepMetaFor(2).accent,
                        secondaryAccent = wizardStepMetaFor(2).secondaryAccent,
                        isCompleted = step > 2,
                        isCurrent = step == 2,
                        isUnlocked = true
                    ),
                    CompanionChecklistEntry(
                        stepNumber = 3,
                        icon = Icons.Rounded.Security,
                        title = "Permissions & Home",
                        shortStatus = permsShort,
                        expandedStatus = permsExpanded,
                        accent = if (perms.allFilesAccess) InfinityColors.Success else InfinityColors.Danger,
                        secondaryAccent = wizardStepMetaFor(3).secondaryAccent,
                        isCompleted = perms.allFilesAccess && step > 3,
                        isCurrent = step == 3,
                        isUnlocked = true,
                        requiredAlert = !perms.allFilesAccess && step >= 3
                    ),
                    CompanionChecklistEntry(
                        stepNumber = 4,
                        icon = Icons.Rounded.FolderCopy,
                        title = "Game Folders",
                        shortStatus = foldersShort,
                        expandedStatus = foldersExpanded,
                        accent = wizardStepMetaFor(4).accent,
                        secondaryAccent = wizardStepMetaFor(4).secondaryAccent,
                        isCompleted = step > 4,
                        isCurrent = step == 4,
                        isUnlocked = perms.allFilesAccess
                    ),
                    CompanionChecklistEntry(
                        stepNumber = 5,
                        icon = Icons.Rounded.SportsEsports,
                        title = "Game Players",
                        shortStatus = playersShort,
                        expandedStatus = playersExpanded,
                        accent = wizardStepMetaFor(5).accent,
                        secondaryAccent = wizardStepMetaFor(5).secondaryAccent,
                        isCompleted = step > 5,
                        isCurrent = step == 5,
                        isUnlocked = perms.allFilesAccess
                    ),
                    CompanionChecklistEntry(
                        stepNumber = 6,
                        icon = Icons.Rounded.CloudDone,
                        title = "Online Accounts",
                        shortStatus = onlineShort,
                        expandedStatus = onlineExpanded,
                        accent = if (uiState.rommState.isConnected || uiState.raState.isLoggedIn) {
                            InfinityColors.Success
                        } else {
                            wizardStepMetaFor(6).accent
                        },
                        secondaryAccent = wizardStepMetaFor(6).secondaryAccent,
                        isCompleted = step > 6 || uiState.rommState.isConnected || uiState.raState.isLoggedIn,
                        isCurrent = step == 6,
                        isUnlocked = perms.allFilesAccess
                    ),
                    CompanionChecklistEntry(
                        stepNumber = 7,
                        icon = Icons.Rounded.Tune,
                        title = "Sound & Controls",
                        shortStatus = soundShort,
                        expandedStatus = soundExpanded,
                        accent = wizardStepMetaFor(7).accent,
                        secondaryAccent = wizardStepMetaFor(7).secondaryAccent,
                        isCompleted = step > 7,
                        isCurrent = step == 7,
                        isUnlocked = perms.allFilesAccess
                    ),
                    CompanionChecklistEntry(
                        stepNumber = 8,
                        icon = Icons.Rounded.RocketLaunch,
                        title = "Ready to Play",
                        shortStatus = if (step == SetupWizardUiState.TOTAL_STEPS) "Launch" else "Final",
                        expandedStatus = "Review your choices and launch your game library",
                        accent = wizardStepMetaFor(8).accent,
                        secondaryAccent = wizardStepMetaFor(8).secondaryAccent,
                        isCompleted = false,
                        isCurrent = step == SetupWizardUiState.TOTAL_STEPS,
                        isUnlocked = perms.allFilesAccess
                    )
                )

                rows.forEachIndexed { index, entry ->
                    CompanionFramelessChecklistRow(
                        entry = entry,
                        horizontalPad = horizontalPad,
                        compact = compact,
                        onTap = { onJumpToStep(entry.stepNumber) },
                        modifier = Modifier.weight(
                            when {
                                entry.isCurrent -> 1.72f
                                else -> 1f
                            }
                        )
                    )
                    if (index < rows.lastIndex) {
                        FramelessHairlineDivider(
                            accent = if (entry.isCurrent) entry.accent else null,
                            alpha = if (entry.isCurrent) 0.14f else 0.07f
                        )
                    }
                }
            }
        }
    }
}

private data class CompanionChecklistEntry(
    val stepNumber: Int,
    val icon: ImageVector,
    val title: String,
    val shortStatus: String,
    val expandedStatus: String,
    val accent: Color,
    val secondaryAccent: Color,
    val isCompleted: Boolean,
    val isCurrent: Boolean,
    val isUnlocked: Boolean,
    val requiredAlert: Boolean = false
)

@Composable
private fun CompanionFramelessChecklistRow(
    entry: CompanionChecklistEntry,
    horizontalPad: androidx.compose.ui.unit.Dp,
    compact: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeAccent = when {
        entry.requiredAlert -> InfinityColors.Danger
        entry.isCompleted && !entry.isCurrent -> InfinityColors.Success
        else -> entry.accent
    }

    val rowFill = when {
        entry.isCurrent -> Brush.horizontalGradient(
            listOf(
                activeAccent.copy(alpha = 0.16f),
                activeAccent.copy(alpha = 0.05f),
                Color.Transparent
            )
        )
        entry.requiredAlert -> Brush.horizontalGradient(
            listOf(
                InfinityColors.Danger.copy(alpha = 0.10f),
                Color.Transparent
            )
        )
        entry.isCompleted -> Brush.horizontalGradient(
            listOf(
                InfinityColors.Success.copy(alpha = 0.05f),
                Color.Transparent
            )
        )
        else -> Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
    }

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("companion_wizard_step_${entry.stepNumber}_row")
            .focusProperties { canFocus = false }
            .background(rowFill)
            .clickable(
                enabled = !entry.isCurrent,
                interactionSource = interactionSource,
                indication = ripple(color = activeAccent.copy(alpha = 0.25f)),
                onClick = onTap
            )
    ) {
        // Slim glowing left accent bar for the current or alert step
        if (entry.isCurrent || entry.requiredAlert) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(
                        Brush.verticalGradient(
                            listOf(activeAccent, entry.secondaryAccent)
                        )
                    )
            )
        } else if (entry.isCompleted) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(2.dp)
                    .fillMaxHeight(0.56f)
                    .clip(RoundedCornerShape(topEnd = 2.dp, bottomEnd = 2.dp))
                    .background(InfinityColors.Success.copy(alpha = 0.72f))
            )
        }

        if (entry.isCurrent) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = horizontalPad, vertical = if (compact) 4.dp else 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (entry.isCompleted) Icons.Rounded.CheckCircle else entry.icon,
                    contentDescription = null,
                    tint = activeAccent,
                    modifier = Modifier.size(if (compact) 18.dp else 20.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = InfinityDisplayFont,
                            fontSize = if (compact) 12.5.sp else 13.5.sp,
                            letterSpacing = 0.45.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = entry.expandedStatus,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = InfinityBodyFont,
                            fontSize = if (compact) 10.5.sp else 11.5.sp,
                            lineHeight = if (compact) 13.5.sp else 14.5.sp
                        ),
                        color = when {
                            entry.requiredAlert -> Color(0xFFFECACA)
                            else -> InfinityColors.TextSecondary
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = if (entry.requiredAlert) "REQUIRED" else "NOW",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityMonoFont,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = activeAccent
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = horizontalPad),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                when {
                    entry.isCompleted -> {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = InfinityColors.Success,
                            modifier = Modifier.size(if (compact) 14.dp else 15.dp)
                        )
                    }
                    !entry.isUnlocked -> {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = InfinityColors.TextMuted.copy(alpha = 0.65f),
                            modifier = Modifier.size(if (compact) 13.dp else 14.dp)
                        )
                    }
                    else -> {
                        Icon(
                            imageVector = entry.icon,
                            contentDescription = null,
                            tint = if (entry.requiredAlert) {
                                InfinityColors.Danger
                            } else {
                                activeAccent.copy(alpha = 0.78f)
                            },
                            modifier = Modifier.size(if (compact) 14.dp else 15.dp)
                        )
                    }
                }

                Text(
                    text = "0${entry.stepNumber}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityMonoFont,
                        fontSize = if (compact) 10.sp else 10.5.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (entry.isUnlocked || entry.isCompleted) {
                        InfinityColors.TextMuted
                    } else {
                        InfinityColors.TextMuted.copy(alpha = 0.50f)
                    }
                )

                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = InfinityDisplayFont,
                        fontSize = if (compact) 11.sp else 11.8.sp,
                        letterSpacing = 0.35.sp,
                        fontWeight = if (entry.isCompleted) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = when {
                        entry.isCompleted -> InfinityColors.TextPrimary
                        entry.isUnlocked -> InfinityColors.TextSecondary
                        else -> InfinityColors.TextMuted.copy(alpha = 0.62f)
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(4.dp))

                Text(
                    text = entry.shortStatus,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityMonoFont,
                        fontSize = if (compact) 10.sp else 10.8.sp,
                        fontWeight = if (entry.isCompleted || entry.requiredAlert) {
                            FontWeight.SemiBold
                        } else {
                            FontWeight.Normal
                        },
                        fontFeatureSettings = "tnum"
                    ),
                    color = when {
                        entry.requiredAlert -> InfinityColors.Danger
                        entry.isCompleted -> InfinityColors.Success
                        entry.isUnlocked -> InfinityColors.TextSecondary.copy(alpha = 0.85f)
                        else -> InfinityColors.TextMuted.copy(alpha = 0.55f)
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
