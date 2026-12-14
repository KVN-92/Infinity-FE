package com.infinityfe.app.ui.screens

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infinityfe.app.BuildConfig
import com.infinityfe.app.diagnostics.LogCategory
import com.infinityfe.app.diagnostics.LogLevel
import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.ui.components.ConsoleActionRow
import com.infinityfe.app.ui.components.ConsoleSettingsSectionHeader
import com.infinityfe.app.ui.components.FramelessHairlineDivider
import com.infinityfe.app.ui.components.FramelessHairlineStatStrip
import com.infinityfe.app.ui.components.InfinityFullLogoLockup
import com.infinityfe.app.ui.components.formatPlaytime
import com.infinityfe.app.ui.input.ButtonGlyphLabels
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.viewmodel.InfinityUiState

@Composable
internal fun SetupWizardResetMenu(
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels,
    onRequestConfirm: (SettingsConfirmRequest) -> Unit = {}
) {
    ConsoleSettingsSectionHeader(
        title = "Startup Setup Guide",
        subtitle = "Re-run the 8-step setup guide or restore the starting Infinity Launcher folders"
    )
    val confirmWizardReset = {
        onRequestConfirm(
            SettingsConfirmRequest(
                title = "Reset & Re-run Setup Guide",
                message = "Restore starting folder paths and reopen the 8-step setup guide from Step 1?",
                confirmLabel = "Re-run Guide",
                isDestructive = true,
                onConfirm = actions.onResetAndRerunWizard
            )
        )
    }
    val fResetWizard = focusScope.item(
        "disp_reset_wizard", 10,
        meta = FocusedSettingsItemMeta(
            key = "disp_reset_wizard",
            title = "Reset & Re-run Setup Guide",
            description = "Resets Setup Guide choices back to the starting defaults (/storage/emulated/0/Infinity Launcher) and opens Step 1.",
            currentValue = "8-Step Guide",
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Re-run"
        )
    ) { confirmWizardReset() }
    ConsoleActionRow(
        title = "Reset & Re-run Setup Guide",
        subtitle = "Restore default folders (/storage/emulated/0/Infinity Launcher) and start Step 1",
        valueBadge = "Steps 1–8",
        icon = Icons.Rounded.RestartAlt,
        isFocused = fResetWizard,
        actionBadgeLabel = "${glyphs.confirm} Start",
        onClick = {
            actions.onTouchInput()
            confirmWizardReset()
        }
    )
}

@Composable
internal fun AboutOverviewSummaryCard(
    uiState: InfinityUiState,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val populatedConsoles = remember(uiState.platforms) { uiState.platforms.count { it.gameCount > 0 } }
    val totalPlaySeconds = remember(uiState.allGames) { uiState.allGames.sumOf { it.playtimeSeconds } }
    val crashCount = remember(uiState.diagnosticLogs) {
        uiState.diagnosticLogs.count { it.category == LogCategory.CRASH || it.level == LogLevel.ERROR }
    }
    val t = uiState.telemetry
    val deviceName = remember { "${Build.MANUFACTURER} ${Build.MODEL}".trim() }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .focusProperties { canFocus = false }
            .testTag("settings_about_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            InfinityFullLogoLockup(
                width = 128.dp,
                showAmbientHalo = true,
                haloAlpha = 0.22f,
                contentDescriptionText = "Infinity Launcher Logo"
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = InfinityMonoFont,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                    Text(
                        text = "BUILD ${BuildConfig.VERSION_CODE}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InfinityMonoFont,
                            fontSize = 10.5.sp,
                            letterSpacing = 0.7.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = InfinityColors.TextMuted
                    )
                }
                Text(
                    text = "$deviceName · Android ${Build.VERSION.RELEASE}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${if (uiState.isDualScreenActive) "Dual-Screen Active" else "Single-Screen"} · AES-256 Credential Vault",
                    style = MaterialTheme.typography.bodySmall,
                    color = InfinityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        FramelessHairlineDivider(accent = accent, alpha = 0.12f)

        FramelessHairlineStatStrip(
            stats = listOf(
                Triple("Library", "${uiState.allGamesCount} Games · $populatedConsoles Sys", null),
                Triple("Playtime", formatPlaytime(totalPlaySeconds), null),
                Triple(
                    "Device",
                    "${t.batteryPercent}%${if (t.isCharging) " ⚡" else ""} · ${if (t.isWifiConnected) "Wi-Fi" else "Offline"}",
                    accent
                ),
                Triple(
                    "Health",
                    if (crashCount == 0) "0 Errors" else "$crashCount Errors",
                    if (crashCount == 0) InfinityColors.Success else InfinityColors.Danger
                )
            ),
            compact = false,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        FramelessHairlineDivider(alpha = 0.08f)
    }
}
