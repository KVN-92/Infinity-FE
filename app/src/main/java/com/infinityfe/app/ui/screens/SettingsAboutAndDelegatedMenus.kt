package com.infinityfe.app.ui.screens

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.infinityfe.app.BuildConfig
import com.infinityfe.app.diagnostics.LogCategory
import com.infinityfe.app.diagnostics.LogLevel
import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.ui.components.ConsoleActionRow
import com.infinityfe.app.ui.components.ConsoleSettingsSectionHeader
import com.infinityfe.app.ui.components.InfinityBrandMark
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.components.formatPlaytime
import com.infinityfe.app.ui.input.ButtonGlyphLabels
import com.infinityfe.app.ui.theme.InfinityColors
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

@OptIn(ExperimentalLayoutApi::class)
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
    val neutralAccent = InfinityColors.SteamCoolBlue

    InfinityCard(
        accent = accent,
        isHighlighted = true,
        contentPadding = PaddingValues(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .focusProperties { canFocus = false }
            .testTag("settings_about_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                InfinityBrandMark(
                    width = 48.dp,
                    height = 28.dp,
                    accent = Color.White,
                    showAmbientHalo = false,
                    contentDescriptionText = "Infinity Launcher Mark"
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Infinity Launcher",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary
                        )
                        InfinityPillBadge(
                            text = "v${BuildConfig.VERSION_NAME}",
                            accent = neutralAccent,
                            filled = false,
                            compact = true,
                            monospace = true
                        )
                        InfinityPillBadge(
                            text = "Build ${BuildConfig.VERSION_CODE}",
                            accent = InfinityColors.SteamSteel,
                            compact = true,
                            monospace = true
                        )
                    }
                    Text(
                        text = "$deviceName • Android ${Build.VERSION.RELEASE} • ${if (uiState.isDualScreenActive) "Dual-Screen Active" else "Single-Screen"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = InfinityColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                InfinityPillBadge(
                    text = "${uiState.allGamesCount} Games • $populatedConsoles Consoles",
                    accent = neutralAccent,
                    compact = true
                )
                InfinityPillBadge(
                    text = "${formatPlaytime(totalPlaySeconds)} Played",
                    accent = InfinityColors.SteamSteel,
                    compact = true
                )
                InfinityPillBadge(
                    text = "${t.batteryPercent}%${if (t.isCharging) " Charging" else ""} • ${if (t.isWifiConnected) "Wi-Fi" else "Offline"}",
                    accent = neutralAccent,
                    compact = true
                )
                InfinityPillBadge(
                    text = if (crashCount == 0) "0 Errors" else "$crashCount Errors",
                    accent = if (crashCount == 0) InfinityColors.Success else InfinityColors.Danger,
                    filled = crashCount > 0,
                    compact = true
                )
                InfinityPillBadge(
                    text = "AES-256 Vault",
                    accent = InfinityColors.SteamSteel,
                    compact = true
                )
            }
        }
    }
}
