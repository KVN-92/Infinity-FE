package com.infinityfe.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PlaylistAddCheck
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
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
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.prefs.HomeMusicSource
import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.emulator.BiosReadinessChecker
import com.infinityfe.app.emulator.BiosReadinessState
import com.infinityfe.app.emulator.formatReadableStoragePath
import com.infinityfe.app.storage.SaveVaultManager
import com.infinityfe.app.ui.components.ConsoleActionRow
import com.infinityfe.app.ui.components.ConsoleSettingsSectionHeader
import com.infinityfe.app.ui.components.ConsoleStepperRow
import com.infinityfe.app.ui.components.ConsoleToggleRow
import com.infinityfe.app.ui.components.ControllerTextFieldRow
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.components.formatBytes
import com.infinityfe.app.ui.input.ButtonGlyphLabels
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.viewmodel.InfinityUiState

@Composable
internal fun SettingsLibraryHealthAndEsdeSection(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels,
    accent: Color,
    onRequestConfirm: (SettingsConfirmRequest) -> Unit = {}
) {
    val locked = uiState.settings.isDestructiveActionsLocked

    ConsoleSettingsSectionHeader(
        title = "Library Stats & ES-DE XML Sync",
        subtitle = "View playtime analytics or export ES-DE gamelist.xml metadata into console folders"
    )

    val fStats = focusScope.item(
        "lib_open_stats_modal", 70,
        meta = FocusedSettingsItemMeta(
            key = "lib_open_stats_modal",
            title = "Library & Playtime Stats Recap",
            description = "Opens your full playtime breakdown, top consoles, most-played games, and backlog completion progress.",
            currentValue = "${uiState.allGamesCount} games",
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Open"
        )
    ) { actions.onOpenLibraryStatsModal() }
    ConsoleActionRow(
        title = "Library & Playtime Stats Recap",
        subtitle = "Top consoles, most-played games, and played vs backlog breakdown",
        icon = Icons.Rounded.BarChart,
        isFocused = fStats,
        actionBadgeLabel = "${glyphs.confirm} View",
        onClick = {
            actions.onTouchInput()
            actions.onOpenLibraryStatsModal()
        },
        modifier = Modifier.testTag("settings_open_library_stats_btn")
    )

    val fEsdeExport = focusScope.item(
        "lib_export_esde_xml", 75,
        meta = FocusedSettingsItemMeta(
            key = "lib_export_esde_xml",
            title = "Export ES-DE gamelist.xml Metadata",
            description = "Writes titles, synopses, genres, release years, developers, play counts, and favorites to gamelist.xml per console folder (ES-DE XML is imported automatically during scans).",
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

    ConsoleSettingsSectionHeader(
        title = "Library Health & Cleanup Doctor",
        subtitle = "Find missing ROM files, duplicate regional/revision dumps, and unused cached art"
    )

    if (uiState.isAuditingLibraryHealth) {
        InfinityCard(
            isHighlighted = true,
            accent = accent,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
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
                description = "Checks every indexed ROM file on disk, groups duplicate dumps on the same console, and measures orphaned cached artwork.",
                currentValue = auditBadge,
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Audit"
            )
        ) { actions.onRunLibraryHealthAudit() }
        ConsoleActionRow(
            title = "Run Library Health Audit",
            subtitle = "Check missing ROM entries, duplicate dumps, and orphaned artwork cache",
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
                            text = if (report.isHealthy) "HEALTHY" else "NEEDS ATTENTION",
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
                        description = "Removes broken library entries whose ROM files were moved or deleted outside Infinity FE.",
                        currentValue = "${report.missingRomGames.size} missing",
                        kind = SettingsControlKind.ACTION,
                        confirmLabel = "Clean"
                    )
                ) { confirmCleanMissing() }
                ConsoleActionRow(
                    title = "Clean Missing ROM Entries (${report.missingRomGames.size})",
                    subtitle = "Remove library entries pointing to deleted or unmounted ROM files",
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

@Composable
internal fun SettingsSaveVaultAndParentalSection(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels,
    onRequestConfirm: (SettingsConfirmRequest) -> Unit
) {
    val coord = uiState.coordinator
    val locked = uiState.settings.isDestructiveActionsLocked

    ConsoleSettingsSectionHeader(
        title = "Save File .ZIP Backup Vault",
        subtitle = "One-tap ZIP archive & restore for RetroArch, PPSSPP, DuckStation & Dolphin save folders"
    )

    val activeSaveDirs = remember(uiState.settings.saveVaultFoldersCsv) {
        SaveVaultManager.resolveActiveSaveDirectories(uiState.settings)
    }
    val fExportSaves = focusScope.item(
        "sys_save_vault_export", 60,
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
        subtitle = "${activeSaveDirs.size} readable save/state folder(s) detected on device",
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
            "sys_save_vault_restore", 65,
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

        var saveCsvDraft by remember(uiState.settings.saveVaultFoldersCsv) {
            mutableStateOf(uiState.settings.saveVaultFoldersCsv)
        }
        val saveCsvFieldId = "settings_save_vault_csv"
        val fSaveCsv = focusScope.item(
            "sys_save_vault_csv", 70,
            meta = FocusedSettingsItemMeta(
                key = "sys_save_vault_csv",
                title = "Custom Save Folders (Optional CSV)",
                description = "Leave blank to auto-scan standard RetroArch, PPSSPP, DuckStation, and Dolphin save folders, or enter semicolon/comma-separated paths.",
                currentValue = saveCsvDraft.ifBlank { "Auto-Detect Defaults" },
                kind = SettingsControlKind.TEXT_FIELD,
                confirmLabel = "Edit",
                fieldId = saveCsvFieldId
            )
        ) { actions.onBeginTextEdit(saveCsvFieldId) }
        ControllerTextFieldRow(
            fieldId = saveCsvFieldId,
            label = "Custom Save Folders (blank = standard defaults)",
            value = saveCsvDraft,
            onValueChange = { next ->
                saveCsvDraft = next
                actions.onSetSaveVaultFoldersCsv(next)
            },
            placeholder = "/storage/emulated/0/RetroArch/saves;/storage/emulated/0/PSP/SAVEDATA",
            activeTextEditId = coord.activeTextEditId,
            onBeginEdit = actions.onBeginTextEdit,
            onEndEdit = actions.onEndTextEdit,
            isFocused = fSaveCsv,
            buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
            onTouchInput = actions.onTouchInput,
            modifier = Modifier.testTag("settings_save_vault_csv_input")
        )
    }

    ConsoleSettingsSectionHeader(
        title = "Guest Mode Edit Lock",
        subtitle = "Hide destructive delete/move/metadata menus when handing the device to friends"
    )

    val fGuestLock = focusScope.item(
        "sys_guest_mode_lock", 80,
        meta = FocusedSettingsItemMeta(
            key = "sys_guest_mode_lock",
            title = "Guest Mode Lock",
            description = "Hides ROM deletion, storage moves, metadata editing, and destructive resets. Toggle anytime here or press L1 + R1 + Select + Start together.",
            currentValue = if (uiState.settings.guestModeLocked) "Locked" else "Unlocked",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle"
        )
    ) { actions.onSetGuestModeLocked(!uiState.settings.guestModeLocked) }
    ConsoleToggleRow(
        title = "Guest Mode Lock",
        subtitle = "Hide destructive menus (4-button chord unlock: L1 + R1 + Select + Start)",
        checked = uiState.settings.guestModeLocked,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetGuestModeLocked(it)
        },
        isFocused = fGuestLock,
        confirmGlyph = glyphs.confirm,
        modifier = Modifier.testTag("settings_guest_mode_toggle")
    )

    ConsoleSettingsSectionHeader(
        title = "Parental Child Mode (Up to 3 Profiles)",
        subtitle = "4-digit Parent PIN sandbox, approved games/consoles/apps only, screen-time limits & safe volume caps"
    )

    val fChildHandoff = focusScope.item(
        "sys_child_handoff", 90,
        meta = FocusedSettingsItemMeta(
            key = "sys_child_handoff",
            title = "Hand Off Device to Child Mode",
            description = "Pick one of 3 Child Profiles, verify Default Home protection, and lock Infinity FE into a kid-safe sandbox across reboots.",
            currentValue = if (uiState.settings.hasParentPin) "PIN Ready" else "Setup PIN First",
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Hand Off"
        )
    ) { actions.onOpenChildModeHandoff() }
    ConsoleActionRow(
        title = "Hand Off Device to Child Mode",
        subtitle = "Choose Child 1–3 and lock into Local Library with approved games & apps only",
        valueBadge = if (uiState.settings.hasParentPin) "Ready" else "Set PIN",
        icon = Icons.Rounded.ChildCare,
        isFocused = fChildHandoff,
        actionBadgeLabel = "${glyphs.confirm} Start",
        onClick = {
            actions.onTouchInput()
            actions.onOpenChildModeHandoff()
        },
        modifier = Modifier.testTag("settings_child_mode_handoff_btn")
    )

    val fChangePin = focusScope.item(
        "sys_child_change_pin", 95,
        meta = FocusedSettingsItemMeta(
            key = "sys_child_change_pin",
            title = if (uiState.settings.hasParentPin) "Change 4-Digit Parent PIN" else "Set 4-Digit Parent PIN",
            description = "Stored with salted SHA-256 inside Infinity's AES-256-GCM encrypted vault and never exported in backups.",
            currentValue = if (uiState.settings.hasParentPin) "Configured" else "Not Set",
            kind = SettingsControlKind.ACTION,
            confirmLabel = if (uiState.settings.hasParentPin) "Change PIN" else "Set PIN"
        )
    ) { actions.onOpenChangeParentPin() }
    ConsoleActionRow(
        title = if (uiState.settings.hasParentPin) "Change 4-Digit Parent PIN" else "Set 4-Digit Parent PIN",
        subtitle = "Salted SHA-256 PIN stored in encrypted vault (5-try / 30s brute-force cooldown)",
        valueBadge = if (uiState.settings.hasParentPin) "PIN Set" else "No PIN",
        icon = Icons.Rounded.Lock,
        isFocused = fChangePin,
        actionBadgeLabel = "${glyphs.confirm} PIN",
        onClick = {
            actions.onTouchInput()
            actions.onOpenChangeParentPin()
        },
        modifier = Modifier.testTag("settings_parent_pin_btn")
    )

    val fBatchAllowlist = focusScope.item(
        "sys_child_batch_allowlist", 100,
        meta = FocusedSettingsItemMeta(
            key = "sys_child_batch_allowlist",
            title = "Batch Approved Games, Consoles & Apps",
            description = "Approve whole consoles, collections, individual games, or Android apps per Child Profile in one checklist.",
            currentValue = "3 Profiles",
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Manage"
        )
    ) { actions.onOpenChildBatchAllowlist() }
    ConsoleActionRow(
        title = "Batch Approved Games, Consoles & Apps",
        subtitle = "Checklist manager for consoles, collections, games, and Android apps per child",
        icon = Icons.Rounded.PlaylistAddCheck,
        isFocused = fBatchAllowlist,
        actionBadgeLabel = "${glyphs.confirm} Manage",
        onClick = {
            actions.onTouchInput()
            actions.onOpenChildBatchAllowlist()
        },
        modifier = Modifier.testTag("settings_child_batch_allowlist_btn")
    )

    val limitPresets = listOf(0, 15, 30, 45, 60, 90, 120)
    val volumePresets = listOf(100, 85, 75, 65, 50)

    uiState.settings.childProfiles.forEachIndexed { idx, profile ->
        val profileAccent = DynamicPaletteExtractor.parseColorSafe(profile.accentHex, InfinityColors.LocalLibraryAccent)
        val baseOrder = 110 + idx * 20

        ConsoleSettingsSectionHeader(
            title = "Profile ${idx + 1}: ${profile.name}",
            subtitle = "Independent allowlist, favorites, daily timer, and safe speaker/headphone ceiling"
        )

        var nameDraft by remember(profile.name) { mutableStateOf(profile.name) }
        val nameFieldId = "settings_child_profile_name_$idx"
        val fName = focusScope.item(
            "sys_child_name_$idx", baseOrder,
            meta = FocusedSettingsItemMeta(
                key = "sys_child_name_$idx",
                title = "Child ${idx + 1} Display Name",
                description = "Shown in the Start handoff sheet, top sandbox capsule, and Kid Companion screen.",
                currentValue = nameDraft,
                kind = SettingsControlKind.TEXT_FIELD,
                confirmLabel = "Rename",
                fieldId = nameFieldId
            )
        ) { actions.onBeginTextEdit(nameFieldId) }
        ControllerTextFieldRow(
            fieldId = nameFieldId,
            label = "Profile ${idx + 1} Name",
            value = nameDraft,
            onValueChange = { next ->
                nameDraft = next
                val trimmed = next.trim().take(24)
                if (trimmed.isNotEmpty()) {
                    actions.onUpdateChildProfileConfig(idx, profile.copy(name = trimmed))
                }
            },
            placeholder = "Child ${idx + 1}",
            activeTextEditId = coord.activeTextEditId,
            onBeginEdit = actions.onBeginTextEdit,
            onEndEdit = actions.onEndTextEdit,
            isFocused = fName,
            accent = profileAccent,
            buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
            onTouchInput = actions.onTouchInput
        )

        val curLimitIdx = limitPresets.indexOf(profile.playtimeLimitMinutes).let {
            if (it >= 0) it else limitPresets.indices.minByOrNull { i ->
                kotlin.math.abs(limitPresets[i] - profile.playtimeLimitMinutes)
            } ?: 0
        }
        val limitLabel = if (profile.playtimeLimitMinutes <= 0) "Unlimited" else "${profile.playtimeLimitMinutes} min"
        val stepLimit: (Int) -> Unit = { delta ->
            val nextMins = limitPresets[(curLimitIdx + delta).mod(limitPresets.size)]
            actions.onUpdateChildProfileConfig(
                idx,
                profile.copy(
                    playtimeLimitMinutes = nextMins,
                    remainingSeconds = nextMins * 60L
                )
            )
        }
        val fLimit = focusScope.item(
            "sys_child_limit_$idx", baseOrder + 5,
            meta = FocusedSettingsItemMeta(
                key = "sys_child_limit_$idx",
                title = "${profile.name} Screen-Time Limit",
                description = "Shows a 5-minute warning banner, a 60-second 'Save Your Game!' grace alert in emulators, then locks new launches until a Parent PIN is entered.",
                currentValue = limitLabel,
                kind = SettingsControlKind.STEPPER,
                confirmLabel = "Cycle"
            ),
            onStep = stepLimit
        ) { stepLimit(1) }
        ConsoleStepperRow(
            title = "${profile.name} Screen-Time Limit",
            subtitle = "5m warning + 60s mid-game save grace before Parent PIN lock",
            currentValue = limitLabel,
            isFocused = fLimit,
            onStep = { delta ->
                actions.onTouchInput()
                stepLimit(delta)
            }
        )

        val effectiveCap = if (profile.hasVolumeCap) profile.maxVolumePercent else 100
        val curVolIdx = volumePresets.indices.minByOrNull { i ->
            kotlin.math.abs(volumePresets[i] - effectiveCap)
        } ?: 0
        val capLabel = if (effectiveCap >= 100) "Uncapped (100%)" else "Max $effectiveCap%"
        val stepCap: (Int) -> Unit = { delta ->
            val nextCap = volumePresets[(curVolIdx + delta).mod(volumePresets.size)]
            actions.onUpdateChildProfileConfig(idx, profile.copy(maxVolumePercent = nextCap))
        }
        val fVolCap = focusScope.item(
            "sys_child_vol_cap_$idx", baseOrder + 10,
            meta = FocusedSettingsItemMeta(
                key = "sys_child_vol_cap_$idx",
                title = "${profile.name} Safe Volume Cap",
                description = "Caps maximum speaker and headphone volume while ${profile.name} is playing in Child Mode.",
                currentValue = capLabel,
                kind = SettingsControlKind.STEPPER,
                confirmLabel = "Cycle"
            ),
            onStep = stepCap
        ) { stepCap(1) }
        ConsoleStepperRow(
            title = "${profile.name} Safe Volume Cap",
            subtitle = "Clamps maximum system media volume during Child Mode",
            currentValue = capLabel,
            isFocused = fVolCap,
            onStep = { delta ->
                actions.onTouchInput()
                stepCap(delta)
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsBiosReadinessSection(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels,
    accent: Color
) {
    val trackedSpecs = BiosReadinessChecker.PLATFORM_BIOS_SPECS
    val readyPlatforms = remember(uiState.biosReadinessByPlatform) {
        trackedSpecs.keys.filter { uiState.biosReadinessByPlatform[it]?.state == BiosReadinessState.READY }
    }
    val missingPlatforms = remember(uiState.biosReadinessByPlatform) {
        trackedSpecs.keys.filter { uiState.biosReadinessByPlatform[it]?.state == BiosReadinessState.MISSING }
    }

    ConsoleSettingsSectionHeader(
        title = "BIOS & System Firmware Readiness",
        subtitle = "${readyPlatforms.size}/${trackedSpecs.size} BIOS-dependent consoles ready • Checks RetroArch & standalone folders"
    )

    InfinityCard(
        accent = if (missingPlatforms.isEmpty() && readyPlatforms.isNotEmpty()) InfinityColors.Success else accent,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .focusProperties { canFocus = false }
            .testTag("settings_bios_readiness_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                trackedSpecs.keys.forEach { platformId ->
                    val status = uiState.biosReadinessByPlatform[platformId]?.state ?: BiosReadinessState.MISSING
                    val pillAccent = if (status == BiosReadinessState.READY) {
                        InfinityColors.Success
                    } else {
                        InfinityColors.Warning
                    }
                    val label = "${platformId.uppercase()} • ${if (status == BiosReadinessState.READY) "Ready" else "Missing"}"
                    InfinityPillBadge(
                        text = label,
                        accent = pillAccent,
                        compact = true
                    )
                }
            }
            if (missingPlatforms.isNotEmpty()) {
                val sampleHint = uiState.biosReadinessByPlatform[missingPlatforms.first()]?.hintText.orEmpty()
                if (sampleHint.isNotBlank()) {
                    Text(
                        text = "Tip: $sampleHint",
                        style = MaterialTheme.typography.labelSmall,
                        color = InfinityColors.TextSecondary
                    )
                }
            }
        }
    }

    val fRecheckBios = focusScope.item(
        "emu_recheck_bios", 50,
        meta = FocusedSettingsItemMeta(
            key = "emu_recheck_bios",
            title = "Recheck BIOS & Firmware Files",
            description = "Scans /RetroArch/system, standalone emulator folders (DuckStation, NetherSX2, MelonDS), and your ROM/BIOS folders.",
            currentValue = "${readyPlatforms.size} Ready • ${missingPlatforms.size} Missing",
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Recheck"
        )
    ) { actions.onRefreshBiosReadiness() }
    ConsoleActionRow(
        title = "Recheck BIOS & Firmware Files",
        subtitle = "Rescan RetroArch system and standalone BIOS directories",
        valueBadge = "${readyPlatforms.size}/${trackedSpecs.size} Ready",
        icon = Icons.Rounded.Memory,
        isFocused = fRecheckBios,
        actionBadgeLabel = "${glyphs.confirm} Scan",
        onClick = {
            actions.onTouchInput()
            actions.onRefreshBiosReadiness()
        },
        modifier = Modifier.testTag("settings_recheck_bios_btn")
    )
}

@Composable
internal fun SettingsCompanionBreakTimerSection(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope
) {
    val breakPresets = listOf(0, 30, 45, 60, 90)
    val curIdx = breakPresets.indexOf(uiState.settings.sessionBreakTimerMinutes).let {
        if (it >= 0) it else 0
    }
    val label = if (uiState.settings.sessionBreakTimerMinutes <= 0) {
        "Off"
    } else {
        "Every ${uiState.settings.sessionBreakTimerMinutes} min"
    }
    val stepBreak: (Int) -> Unit = { delta ->
        val next = breakPresets[(curIdx + delta).mod(breakPresets.size)]
        actions.onSetSessionBreakTimerMinutes(next)
    }

    val fBreak = focusScope.item(
        "disp_companion_break_timer", 35,
        meta = FocusedSettingsItemMeta(
            key = "disp_companion_break_timer",
            title = "In-Game Session Break Reminder",
            description = "Shows a subtle non-intrusive break reminder card on the Bottom In-Game Companion alongside estimated remaining battery playtime.",
            currentValue = label,
            kind = SettingsControlKind.STEPPER,
            confirmLabel = "Cycle"
        ),
        onStep = stepBreak
    ) { stepBreak(1) }
    ConsoleStepperRow(
        title = "In-Game Session Break Reminder",
        subtitle = "Optional gentle break banner on the Bottom Companion while playing",
        currentValue = label,
        isFocused = fBreak,
        onStep = { delta ->
            actions.onTouchInput()
            stepBreak(delta)
        },
        modifier = Modifier.testTag("settings_session_break_timer_stepper")
    )
}

@Composable
internal fun SettingsControllerShortcutsAndCustomMusicSection(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels
) {
    val fShortcuts = focusScope.item(
        "ctrl_thor_shortcut_map", 35,
        meta = FocusedSettingsItemMeta(
            key = "ctrl_thor_shortcut_map",
            title = "AYN Thor Controller Shortcut Map",
            description = "Opens the 1-screen visual reference for Start Quick Menu, R3 A–Z Jump, L1/R1 Fast Page Skip, Hold X Favorite, Hold Select Swap, and Guest Chord.",
            currentValue = "1-Screen Guide",
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Open Map"
        )
    ) { actions.onOpenThorShortcutMap() }
    ConsoleActionRow(
        title = "AYN Thor Controller Shortcut Map",
        subtitle = "Visual 1-screen guide to shoulder skips, thumbstick jumps & button holds",
        icon = Icons.Rounded.Gamepad,
        isFocused = fShortcuts,
        actionBadgeLabel = "${glyphs.confirm} View",
        onClick = {
            actions.onTouchInput()
            actions.onOpenThorShortcutMap()
        },
        modifier = Modifier.testTag("settings_open_thor_shortcut_map_btn")
    )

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
            confirmLabel = "Switch"
        ),
        onStep = stepSource
    ) { stepSource(1) }
    ConsoleStepperRow(
        title = "Home Menu Music Source",
        subtitle = "Built-in procedural lounge synth or your own MP3 / OGG / FLAC folder",
        currentValue = currentSource.displayLabel,
        isFocused = fMusicSource,
        onStep = { delta ->
            actions.onTouchInput()
            stepSource(delta)
        },
        modifier = Modifier.testTag("settings_home_music_source_stepper")
    )

    val customFolderRaw = uiState.settings.customMusicFolderPath
    val customFolderDisplay = remember(customFolderRaw) {
        if (customFolderRaw.isNullOrBlank()) {
            "Not selected (uses /Infinity FE/Music if present)"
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
            description = "Pick any folder with MP3, OGG, FLAC, M4A, or WAV tracks. Music softens inside Settings/modals and pauses automatically when launching games.",
            currentValue = customFolderDisplay,
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Browse"
        )
    ) { actions.onPickCustomMusicFolder() }
    ConsoleActionRow(
        title = "Custom Music Folder",
        subtitle = customFolderDisplay,
        valueBadge = if (!customFolderRaw.isNullOrBlank()) "Set" else "Optional",
        icon = Icons.Rounded.FolderOpen,
        isFocused = fPickMusicFolder,
        actionBadgeLabel = "${glyphs.confirm} Browse",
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
internal fun SettingsAmoledAndLaunchMotionSection(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels
) {
    ConsoleSettingsSectionHeader(
        title = "Launch Ignition & Dual-AMOLED Protection",
        subtitle = "Snappy 350ms cover-zoom launch transition, idle pure-black saver & late-night dim filter"
    )

    val zoomEnabled = uiState.settings.launchZoomAnimationEnabled
    val fZoom = focusScope.item(
        "disp_launch_zoom_anim", 80,
        meta = FocusedSettingsItemMeta(
            key = "disp_launch_zoom_anim",
            title = "Cover-Zoom Launch Ignition (350ms)",
            description = "Plays a snappy 350ms box-art zoom ignition when launching a game. Turn off for Instant (0ms) emulator handoff.",
            currentValue = if (zoomEnabled) "350ms Zoom" else "Instant (0ms)",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle"
        )
    ) { actions.onSetLaunchZoomAnimationEnabled(!zoomEnabled) }
    ConsoleToggleRow(
        title = "Cover-Zoom Launch Ignition",
        subtitle = if (zoomEnabled) "Snappy 350ms cover-zoom transition before opening emulator" else "Instant 0ms launch handoff",
        checked = zoomEnabled,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetLaunchZoomAnimationEnabled(it)
        },
        isFocused = fZoom,
        confirmGlyph = glyphs.confirm,
        modifier = Modifier.testTag("settings_launch_zoom_toggle")
    )

    val saverPresets = listOf(0, 3, 5, 10)
    val curSaverIdx = saverPresets.indexOf(uiState.settings.amoledSaverTimeoutMinutes).let {
        if (it >= 0) it else 2
    }
    val saverLabel = if (uiState.settings.amoledSaverTimeoutMinutes <= 0) {
        "Off"
    } else {
        "After ${uiState.settings.amoledSaverTimeoutMinutes} min"
    }
    val stepSaver: (Int) -> Unit = { delta ->
        val next = saverPresets[(curSaverIdx + delta).mod(saverPresets.size)]
        actions.onSetAmoledSaverTimeoutMinutes(next)
    }
    val fSaver = focusScope.item(
        "disp_amoled_idle_saver", 90,
        meta = FocusedSettingsItemMeta(
            key = "disp_amoled_idle_saver",
            title = "Idle AMOLED Blackout Screensaver",
            description = "Blanks both AMOLED screens to pure #000000 (0 FPS) and mutes ambient music when left open idle; wakes instantly on any button or tap.",
            currentValue = saverLabel,
            kind = SettingsControlKind.STEPPER,
            confirmLabel = "Cycle"
        ),
        onStep = stepSaver
    ) { stepSaver(1) }
    ConsoleStepperRow(
        title = "Idle AMOLED Blackout Screensaver",
        subtitle = "Pure #000000 pixel-off burn-in protection when idle (wake on any input)",
        currentValue = saverLabel,
        isFocused = fSaver,
        onStep = { delta ->
            actions.onTouchInput()
            stepSaver(delta)
        },
        modifier = Modifier.testTag("settings_amoled_saver_stepper")
    )

    val nightDim = uiState.settings.nightModeDimEnabled
    val fNight = focusScope.item(
        "disp_night_mode_dim", 100,
        meta = FocusedSettingsItemMeta(
            key = "disp_night_mode_dim",
            title = "Extra-Dim Night Mode Filter",
            description = "Applies a comfortable sub-zero dark OLED filter across both displays for playing in a pitch-dark room.",
            currentValue = if (nightDim) "On" else "Off",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle"
        )
    ) { actions.onSetNightModeDimEnabled(!nightDim) }
    ConsoleToggleRow(
        title = "Extra-Dim Night Mode Filter",
        subtitle = "Sub-zero dark OLED brightness filter for dark-room handheld sessions",
        checked = nightDim,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetNightModeDimEnabled(it)
        },
        isFocused = fNight,
        confirmGlyph = glyphs.confirm,
        modifier = Modifier.testTag("settings_night_mode_dim_toggle")
    )
}
