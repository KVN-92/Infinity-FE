package com.infinityfe.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.prefs.HomeMusicSource
import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.emulator.formatReadableStoragePath
import com.infinityfe.app.storage.SaveVaultManager
import com.infinityfe.app.ui.components.ConsoleActionRow
import com.infinityfe.app.ui.components.ConsoleSettingsSectionHeader
import com.infinityfe.app.ui.components.ConsoleStepperRow
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.components.formatBytes
import com.infinityfe.app.ui.input.ButtonGlyphLabels
import com.infinityfe.app.ui.input.LiveControllerInputBus
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsLiveControllerInputTesterCard(
    accent: Color,
    modifier: Modifier = Modifier
) {
    DisposableEffect(Unit) {
        LiveControllerInputBus.setMonitoring(true)
        onDispose {
            LiveControllerInputBus.setMonitoring(false)
        }
    }
    val snap by LiveControllerInputBus.state.collectAsState()

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = InfinityColors.ObsidianContainer.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
        modifier = modifier
            .fillMaxWidth()
            .settingsFullWidthSpan(focusableSlots = 0)
            .focusProperties { canFocus = false }
            .testTag("settings_live_input_tester_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Live Controller Input Tester",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary
                )
                Text(
                    text = if (snap.pressedButtons.isEmpty()) "Idle • Press buttons or tilt sticks" else "Active Input",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (snap.pressedButtons.isEmpty()) InfinityColors.TextMuted else accent
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AxisReadoutTile(
                    label = "L-Stick",
                    x = snap.leftStickX,
                    y = snap.leftStickY,
                    accent = accent,
                    modifier = Modifier.weight(1f)
                )
                AxisReadoutTile(
                    label = "R-Stick",
                    x = snap.rightStickX,
                    y = snap.rightStickY,
                    accent = accent,
                    modifier = Modifier.weight(1f)
                )
                TriggerReadoutTile(
                    label = "Triggers",
                    l2 = snap.leftTrigger,
                    r2 = snap.rightTrigger,
                    accent = accent,
                    modifier = Modifier.weight(1f)
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (snap.pressedButtons.isEmpty() && kotlin.math.abs(snap.hatX) < 0.1f && kotlin.math.abs(snap.hatY) < 0.1f) {
                    InfinityPillBadge(
                        text = "No buttons held",
                        accent = InfinityColors.TextMuted,
                        compact = true
                    )
                } else {
                    if (snap.hatY < -0.5f) InfinityPillBadge(text = "D-Pad Up", accent = accent, filled = true, compact = true)
                    if (snap.hatY > 0.5f) InfinityPillBadge(text = "D-Pad Down", accent = accent, filled = true, compact = true)
                    if (snap.hatX < -0.5f) InfinityPillBadge(text = "D-Pad Left", accent = accent, filled = true, compact = true)
                    if (snap.hatX > 0.5f) InfinityPillBadge(text = "D-Pad Right", accent = accent, filled = true, compact = true)
                    snap.pressedButtons.forEach { btn ->
                        InfinityPillBadge(
                            text = btn,
                            accent = accent,
                            filled = true,
                            compact = true
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AxisReadoutTile(
    label: String,
    x: Float,
    y: Float,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val active = kotlin.math.abs(x) > 0.08f || kotlin.math.abs(y) > 0.08f
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = InfinityColors.GlassSurfaceTop,
        border = BorderStroke(1.dp, if (active) accent.copy(alpha = 0.65f) else InfinityColors.HairlineBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = InfinityColors.TextSecondary
            )
            Text(
                text = String.format(Locale.US, "X %+.2f  Y %+.2f", x, y),
                style = MaterialTheme.typography.labelSmall,
                fontFamily = InfinityMonoFont,
                fontWeight = FontWeight.SemiBold,
                color = if (active) InfinityColors.TextPrimary else InfinityColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TriggerReadoutTile(
    label: String,
    l2: Float,
    r2: Float,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val active = l2 > 0.04f || r2 > 0.04f
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = InfinityColors.GlassSurfaceTop,
        border = BorderStroke(1.dp, if (active) accent.copy(alpha = 0.65f) else InfinityColors.HairlineBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = label, style = MaterialTheme.typography.labelSmall, color = InfinityColors.TextSecondary)
                Text(
                    text = String.format(Locale.US, "L%.0f%% R%.0f%%", l2 * 100f, r2 * 100f),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = InfinityMonoFont,
                    color = if (active) InfinityColors.TextPrimary else InfinityColors.TextMuted
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(InfinityColors.SurfaceElevated)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(l2.coerceIn(0f, 1f))
                            .height(4.dp)
                            .background(accent)
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(InfinityColors.SurfaceElevated)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(r2.coerceIn(0f, 1f))
                            .height(4.dp)
                            .background(accent)
                    )
                }
            }
        }
    }
}

@Composable
internal fun SettingsMusicSourceSection(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels
) {
    val sources = HomeMusicSource.entries
    val currentSource = uiState.settings.homeMusicSource
    val stepSource: (Int) -> Unit = { delta ->
        val next = sources[(sources.indexOf(currentSource) + delta).mod(sources.size)]
        actions.onSetHomeMusicSource(next)
    }
    val fMusicSource = focusScope.item(
        "ctrl_home_music_source", 70,
        meta = FocusedSettingsItemMeta(
            key = "ctrl_home_music_source",
            title = "Home Menu Music Source",
            description = "Switch between the built-in 87 BPM procedural Rhodes lounge synth or your own custom MP3 / OGG / FLAC / M4A / WAV music folder.",
            currentValue = currentSource.displayLabel,
            kind = SettingsControlKind.STEPPER,
            confirmLabel = "Switch",
            secondaryLabel = if (currentSource != HomeMusicSource.BUILT_IN_SYNTH) "Reset" else null
        ),
        onStep = stepSource,
        onSecondary = if (currentSource != HomeMusicSource.BUILT_IN_SYNTH) {
            { actions.onSetHomeMusicSource(HomeMusicSource.BUILT_IN_SYNTH) }
        } else null
    ) { stepSource(1) }
    ConsoleStepperRow(
        title = "Home Menu Music Source",
        subtitle = "Built-in procedural lounge synth or your own MP3 / OGG / FLAC folder",
        currentValue = currentSource.displayLabel,
        isFocused = fMusicSource,
        secondaryBadgeLabel = if (currentSource != HomeMusicSource.BUILT_IN_SYNTH) "${glyphs.favorite} Reset" else null,
        onStep = { delta ->
            actions.onTouchInput()
            stepSource(delta)
        },
        modifier = Modifier.testTag("settings_home_music_source_stepper")
    )

    val customFolderRaw = uiState.settings.customMusicFolderPath
    val customFolderDisplay = remember(customFolderRaw) {
        if (customFolderRaw.isNullOrBlank()) {
            "Not selected (uses /Infinity Launcher/Music if present)"
        } else if (customFolderRaw.startsWith("content://")) {
            formatReadableStoragePath(null, customFolderRaw, "Custom Music Folder")
        } else {
            formatReadableStoragePath(customFolderRaw, null, "Custom Music Folder")
        }
    }

    val fPickMusicFolder = focusScope.item(
        "ctrl_pick_custom_music_folder", 75,
        meta = FocusedSettingsItemMeta(
            key = "ctrl_pick_custom_music_folder",
            title = "Custom Music Folder",
            description = "Pick any folder with MP3, OGG, FLAC, M4A, or WAV tracks. Music gently fades out after 2 minutes idle and pauses on game launch.",
            currentValue = customFolderDisplay,
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Browse",
            secondaryLabel = if (!customFolderRaw.isNullOrBlank()) "Clear" else null
        ),
        onSecondary = if (!customFolderRaw.isNullOrBlank()) actions.onClearCustomMusicFolder else null
    ) { actions.onPickCustomMusicFolder() }
    ConsoleActionRow(
        title = "Custom Music Folder",
        subtitle = customFolderDisplay,
        valueBadge = if (!customFolderRaw.isNullOrBlank()) "Set" else "Optional",
        icon = Icons.Rounded.FolderOpen,
        isFocused = fPickMusicFolder,
        actionBadgeLabel = "${glyphs.confirm} Browse",
        secondaryBadgeLabel = if (!customFolderRaw.isNullOrBlank()) "${glyphs.favorite} Clear" else null,
        onClick = {
            actions.onTouchInput()
            actions.onPickCustomMusicFolder()
        },
        modifier = Modifier.testTag("settings_pick_custom_music_folder_btn")
    )

    if (!customFolderRaw.isNullOrBlank()) {
        val fClearMusic = focusScope.item(
            "ctrl_clear_custom_music_folder", 80,
            meta = FocusedSettingsItemMeta(
                key = "ctrl_clear_custom_music_folder",
                title = "Clear Custom Music Folder",
                description = "Switches Home Menu music back to the built-in procedural lounge synth.",
                currentValue = customFolderDisplay,
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Clear"
            )
        ) { actions.onClearCustomMusicFolder() }
        ConsoleActionRow(
            title = "Clear Custom Music Folder",
            subtitle = "Return to built-in Lounge Synth soundtrack",
            icon = Icons.Rounded.Clear,
            isFocused = fClearMusic,
            actionBadgeLabel = "${glyphs.confirm} Clear",
            onClick = {
                actions.onTouchInput()
                actions.onClearCustomMusicFolder()
            }
        )
    }
}

@Composable
internal fun SettingsSaveVaultSection(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels,
    onRequestConfirm: (SettingsConfirmRequest) -> Unit
) {
    val locked = uiState.settings.isDestructiveActionsLocked

    ConsoleSettingsSectionHeader(
        title = "Save File .ZIP Backup Vault",
        subtitle = "Keeps 3 rolling local post-session backups automatically • Manual ZIP export & restore"
    )

    val activeSaveDirs = remember(uiState.settings.saveVaultFoldersCsv) {
        SaveVaultManager.resolveActiveSaveDirectories(uiState.settings)
    }
    val fExportSaves = focusScope.item(
        "sys_save_vault_export", 30,
        meta = FocusedSettingsItemMeta(
            key = "sys_save_vault_export",
            title = "Backup Game Saves (.ZIP)",
            description = "Packs all readable battery saves, memory cards, and save states into a portable .ZIP archive.",
            currentValue = "${activeSaveDirs.size} active folder(s)",
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Export ZIP"
        )
    ) { actions.onExportSaveVaultZip() }
    ConsoleActionRow(
        title = "Backup Game Saves (.ZIP)",
        subtitle = "${activeSaveDirs.size} readable save/state folder(s) detected • 3 rolling backups maintained",
        valueBadge = "ZIP Vault",
        icon = Icons.Rounded.Archive,
        isFocused = fExportSaves,
        actionBadgeLabel = "${glyphs.confirm} Export",
        onClick = {
            actions.onTouchInput()
            actions.onExportSaveVaultZip()
        },
        modifier = Modifier.testTag("settings_export_save_vault_btn")
    )

    if (!locked) {
        val confirmRestoreSaves = {
            onRequestConfirm(
                SettingsConfirmRequest(
                    title = "Restore Save Vault (.ZIP)",
                    message = "Extract a saved Save Vault .ZIP into a safe RestoredSaves staging folder (with Zip-Slip path protection)?",
                    confirmLabel = "Choose ZIP",
                    isDestructive = false,
                    onConfirm = actions.onRestoreSaveVaultZip
                )
            )
        }
        val fRestoreSaves = focusScope.item(
            "sys_save_vault_restore", 35,
            meta = FocusedSettingsItemMeta(
                key = "sys_save_vault_restore",
                title = "Restore Game Saves (.ZIP)",
                description = "Safely unpacks a Save Vault .ZIP archive into RestoredSaves with canonical path-traversal protection.",
                currentValue = "Safe Staging",
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Restore ZIP"
            )
        ) { confirmRestoreSaves() }
        ConsoleActionRow(
            title = "Restore Game Saves (.ZIP)",
            subtitle = "Unpack a Save Vault .ZIP archive safely into RestoredSaves",
            icon = Icons.Rounded.Restore,
            isFocused = fRestoreSaves,
            actionBadgeLabel = "${glyphs.confirm} Restore",
            onClick = {
                actions.onTouchInput()
                confirmRestoreSaves()
            },
            modifier = Modifier.testTag("settings_restore_save_vault_btn")
        )

        val extraFolders = uiState.settings.saveVaultExtraFolders
        val fAddFolder = focusScope.item(
            "sys_save_vault_add_folder", 40,
            meta = FocusedSettingsItemMeta(
                key = "sys_save_vault_add_folder",
                title = "Add Custom Save Folder",
                description = "Standard RetroArch, PPSSPP, DuckStation, and Dolphin save folders are auto-detected. Pick an extra save folder if needed.",
                currentValue = if (extraFolders.isEmpty()) "Auto-Detect Defaults" else "${extraFolders.size} extra",
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Browse"
            )
        ) { actions.onPickSaveVaultFolder() }
        ConsoleActionRow(
            title = "Add Custom Save Folder",
            subtitle = "Standard RetroArch, PPSSPP, DuckStation & Dolphin folders are auto-included",
            valueBadge = if (extraFolders.isEmpty()) "Optional" else "${extraFolders.size} Added",
            icon = Icons.Rounded.Add,
            isFocused = fAddFolder,
            actionBadgeLabel = "${glyphs.confirm} Add",
            onClick = {
                actions.onTouchInput()
                actions.onPickSaveVaultFolder()
            },
            modifier = Modifier.testTag("settings_add_save_vault_folder_btn")
        )

        extraFolders.forEachIndexed { idx, folderPath ->
            val readable = remember(folderPath) {
                if (folderPath.startsWith("content://")) {
                    formatReadableStoragePath(null, folderPath, folderPath)
                } else {
                    formatReadableStoragePath(folderPath, null, folderPath)
                }
            }
            val removeThis = { actions.onRemoveSaveVaultFolder(folderPath) }
            val fExtra = focusScope.item(
                "sys_save_vault_extra_$idx", 42 + idx,
                meta = FocusedSettingsItemMeta(
                    key = "sys_save_vault_extra_$idx",
                    title = "Custom Save Folder ${idx + 1}",
                    description = "Press ${glyphs.confirm} or ${glyphs.favorite} to unlink $readable from Save Vault backups (files on disk are untouched).",
                    currentValue = readable,
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Remove",
                    secondaryLabel = "Remove"
                ),
                onSecondary = removeThis
            ) { removeThis() }
            ConsoleActionRow(
                title = "Custom Save Folder: $readable",
                subtitle = "Included in Save Vault .ZIP and rolling backups",
                icon = Icons.Rounded.FolderOpen,
                isFocused = fExtra,
                actionBadgeLabel = "${glyphs.confirm} Remove",
                onClick = {
                    actions.onTouchInput()
                    removeThis()
                }
            )
        }
    }
}

@Composable
internal fun SettingsLibraryHealthDoctorSection(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels,
    accent: Color,
    onRequestConfirm: (SettingsConfirmRequest) -> Unit = {}
) {
    val locked = uiState.settings.isDestructiveActionsLocked

    ConsoleSettingsSectionHeader(
        title = "Metadata Export & Library Health Doctor",
        subtitle = "Export ES-DE gamelist.xml files, audit missing ROMs, and preview orphan cached artwork"
    )

    val fEsdeExport = focusScope.item(
        "lib_export_esde_xml", 75,
        meta = FocusedSettingsItemMeta(
            key = "lib_export_esde_xml",
            title = "Export ES-DE gamelist.xml Metadata",
            description = "Writes titles, synopses, genres, release years, developers, play counts, and favorites to gamelist.xml per console folder.",
            currentValue = "ES-DE Compatible",
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Export"
        )
    ) { actions.onExportEsdeGamelists() }
    ConsoleActionRow(
        title = "Export ES-DE gamelist.xml Metadata",
        subtitle = "Save descriptions, genres, dates, and favorites to console gamelist.xml files",
        icon = Icons.Rounded.Description,
        isFocused = fEsdeExport,
        actionBadgeLabel = "${glyphs.confirm} Export",
        onClick = {
            actions.onTouchInput()
            actions.onExportEsdeGamelists()
        },
        modifier = Modifier.testTag("settings_export_esde_xml_btn")
    )

    if (uiState.isAuditingLibraryHealth) {
        InfinityCard(
            isHighlighted = true,
            accent = accent,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .settingsFullWidthSpan(focusableSlots = 0)
                .focusProperties { canFocus = false }
        ) {
            Column(
                modifier = Modifier.padding(
                    horizontal = UiTokens.SettingsItemHorizontalPadding,
                    vertical = UiTokens.SettingsItemVerticalPadding + 2.dp
                ),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(
                    text = "Auditing ROM paths, duplicate titles, and cached artwork...",
                    style = MaterialTheme.typography.labelMedium,
                    color = accent
                )
            }
        }
    } else {
        val report = uiState.libraryHealthReport
        val auditBadge = when {
            report == null -> "Not Checked"
            report.isHealthy -> "100% Clean"
            else -> "${report.missingRomGames.size + report.duplicateGroups.size + report.orphanedArtworkFiles.size} Findings"
        }
        val fAudit = focusScope.item(
            "lib_health_audit", 80,
            meta = FocusedSettingsItemMeta(
                key = "lib_health_audit",
                title = "Run Library Health Audit",
                description = "Checks every indexed ROM file on disk, groups duplicate dumps on the same console, and previews orphaned cached artwork.",
                currentValue = auditBadge,
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Audit"
            )
        ) { actions.onRunLibraryHealthAudit() }
        ConsoleActionRow(
            title = "Run Library Health Audit",
            subtitle = "Check missing ROM entries, duplicate dumps, and preview orphan artwork cache",
            valueBadge = auditBadge,
            icon = Icons.Rounded.HealthAndSafety,
            isFocused = fAudit,
            actionBadgeLabel = "${glyphs.confirm} Check",
            onClick = {
                actions.onTouchInput()
                actions.onRunLibraryHealthAudit()
            },
            modifier = Modifier.testTag("settings_run_health_audit_btn")
        )

        if (report != null) {
            InfinityCard(
                accent = if (report.isHealthy) InfinityColors.Success else InfinityColors.Warning,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .settingsFullWidthSpan(focusableSlots = 0)
                    .focusProperties { canFocus = false }
                    .testTag("settings_health_report_card")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Audited ${report.totalGamesAudited} ROM entries",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary
                        )
                        InfinityPillBadge(
                            text = if (report.isHealthy) "Healthy" else "Needs Review",
                            accent = if (report.isHealthy) InfinityColors.Success else InfinityColors.Warning,
                            compact = true
                        )
                    }
                    Text(
                        text = "• Missing ROM files: ${report.missingRomGames.size}\n" +
                            "• Duplicate dump groups: ${report.duplicateGroups.size} (${report.duplicateExtraRomCount} extra ROMs)\n" +
                            "• Orphaned cached artwork: ${report.orphanedArtworkFiles.size} (${formatBytes(report.orphanedArtworkBytes)})",
                        style = MaterialTheme.typography.bodySmall,
                        color = InfinityColors.TextSecondary
                    )
                    if (report.duplicateGroups.isNotEmpty()) {
                        val preview = report.duplicateGroups.take(3).joinToString(" • ") {
                            "${it.platformName}: ${it.canonicalTitle} (${it.games.size}x)"
                        }
                        Text(
                            text = "Duplicates: $preview",
                            style = MaterialTheme.typography.labelSmall,
                            color = InfinityColors.Warning
                        )
                    }
                    if (report.orphanedArtworkFiles.isNotEmpty()) {
                        val orphanPreview = report.orphanedArtworkFiles.take(5).joinToString(", ") { it.name }
                        val moreCount = (report.orphanedArtworkFiles.size - 5).coerceAtLeast(0)
                        val suffix = if (moreCount > 0) " (+$moreCount more)" else ""
                        Text(
                            text = "Orphan art preview: $orphanPreview$suffix",
                            style = MaterialTheme.typography.labelSmall,
                            color = InfinityColors.TextSecondary
                        )
                    }
                }
            }

            if (!locked && report.missingRomGames.isNotEmpty()) {
                val confirmCleanMissing = {
                    onRequestConfirm(
                        SettingsConfirmRequest(
                            title = "Clean Missing ROM Entries",
                            message = "Remove ${report.missingRomGames.size} database entries whose ROM files are no longer present on storage?",
                            confirmLabel = "Clean Entries",
                            isDestructive = true,
                            onConfirm = actions.onCleanMissingRoms
                        )
                    )
                }
                val fCleanMissing = focusScope.item(
                    "lib_health_clean_missing", 85,
                    meta = FocusedSettingsItemMeta(
                        key = "lib_health_clean_missing",
                        title = "Clean Missing ROM Entries",
                        description = "Removes broken library entries whose ROM files were deleted outside Infinity Launcher.",
                        currentValue = "${report.missingRomGames.size} missing",
                        kind = SettingsControlKind.ACTION,
                        confirmLabel = "Clean"
                    )
                ) { confirmCleanMissing() }
                ConsoleActionRow(
                    title = "Clean Missing ROM Entries (${report.missingRomGames.size})",
                    subtitle = "Remove library entries pointing to deleted ROM files",
                    icon = Icons.Rounded.DeleteSweep,
                    isFocused = fCleanMissing,
                    isDestructive = true,
                    actionBadgeLabel = "${glyphs.confirm} Clean",
                    onClick = {
                        actions.onTouchInput()
                        confirmCleanMissing()
                    },
                    modifier = Modifier.testTag("settings_clean_missing_roms_btn")
                )
            }

            if (!locked && report.orphanedArtworkFiles.isNotEmpty()) {
                val freedLabel = formatBytes(report.orphanedArtworkBytes)
                val confirmPurgeArt = {
                    onRequestConfirm(
                        SettingsConfirmRequest(
                            title = "Purge Orphaned Cached Art",
                            message = "Delete ${report.orphanedArtworkFiles.size} unused cached artwork files ($freedLabel) not referenced by any game?",
                            confirmLabel = "Purge Art",
                            isDestructive = true,
                            onConfirm = actions.onPurgeOrphanedArtwork
                        )
                    )
                }
                val fPurgeArt = focusScope.item(
                    "lib_health_purge_art", 90,
                    meta = FocusedSettingsItemMeta(
                        key = "lib_health_purge_art",
                        title = "Purge Orphaned Cached Art",
                        description = "Deletes unused scraped images in Infinity's private cache to free $freedLabel.",
                        currentValue = freedLabel,
                        kind = SettingsControlKind.ACTION,
                        confirmLabel = "Purge"
                    )
                ) { confirmPurgeArt() }
                ConsoleActionRow(
                    title = "Purge Orphaned Cached Art (${report.orphanedArtworkFiles.size})",
                    subtitle = "Free $freedLabel of unused cached box art and screenshots",
                    icon = Icons.Rounded.CleaningServices,
                    isFocused = fPurgeArt,
                    isDestructive = true,
                    actionBadgeLabel = "${glyphs.confirm} Purge",
                    onClick = {
                        actions.onTouchInput()
                        confirmPurgeArt()
                    },
                    modifier = Modifier.testTag("settings_purge_orphan_art_btn")
                )
            }
        }
    }
}
