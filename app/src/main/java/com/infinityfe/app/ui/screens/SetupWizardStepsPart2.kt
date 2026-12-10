package com.infinityfe.app.ui.screens

import android.net.Uri
import android.provider.DocumentsContract
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infinityfe.app.data.db.PlatformWithCount
import com.infinityfe.app.data.prefs.RommAuthMode
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.emulator.buildGroupedEmulatorOptions
import com.infinityfe.app.emulator.formatReadableStoragePath
import com.infinityfe.app.ui.ActivityCallbacks
import com.infinityfe.app.ui.components.ConsoleFocusItem
import com.infinityfe.app.ui.components.ControllerTextFieldRow
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.InfinityIconBadge
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.components.NeonGradientActionPill
import com.infinityfe.app.ui.components.StorageVolumeInfo
import com.infinityfe.app.ui.components.readAllStorageVolumes
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalButtonGlyphGeneration
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import com.infinityfe.app.ui.viewmodel.InfinityViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun WizardStorageStep(
    scope: WizardFocusScope,
    uiState: InfinityUiState,
    viewModel: InfinityViewModel,
    callbacks: ActivityCallbacks,
    compact: Boolean
) {
    val context = LocalContext.current
    val glyphs = buttonGlyphsFor(LocalButtonGlyphGeneration.current)
    val settings = uiState.settings
    val wiz = uiState.coordinator.setupWizard

    val storageVolumes by produceState<List<StorageVolumeInfo>>(
        initialValue = emptyList(),
        key1 = settings.romRootPath,
        key2 = settings.romRootTreeUri
    ) {
        value = withContext(Dispatchers.IO) {
            readAllStorageVolumes(context, settings.romRootPath, settings.romRootTreeUri)
        }
    }
    val sdVolume = remember(storageVolumes) { storageVolumes.firstOrNull { it.isRemovable } }
    val internalUri = remember {
        runCatching {
            DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", "primary:")
        }.getOrNull()
    }
    val sdUri = remember(sdVolume?.id) {
        sdVolume?.let { vol ->
            runCatching {
                DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", "${vol.id}:")
            }.getOrNull()
        }
    }

    val romDisplay = remember(settings.romRootPath, settings.romRootTreeUri) {
        formatReadableStoragePath(
            settings.romRootPath ?: InfinityViewModel.DEFAULT_ROM_ROOT_PATH,
            settings.romRootTreeUri,
            "Internal Storage / Infinity FE / ROMs"
        )
    }
    val mediaDisplay = remember(settings.mediaRootPath, settings.mediaRootTreeUri) {
        formatReadableStoragePath(
            settings.mediaRootPath ?: InfinityViewModel.DEFAULT_MEDIA_ROOT_PATH,
            settings.mediaRootTreeUri,
            "Internal Storage / Infinity FE / Media"
        )
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Card 1: ROMs Folder
        StorageDirectoryChoiceCard(
            title = "ROMs Folder",
            pathLabel = romDisplay,
            icon = Icons.Rounded.FolderOpen,
            accent = InfinityColors.AuroraGold,
            sdLabel = sdVolume?.label ?: "SD Card",
            hasSd = sdVolume != null,
            row = 0,
            keyPrefix = "wiz_rom",
            scope = scope,
            compact = compact,
            onTouchInput = viewModel::onTouchInput,
            onInternal = { callbacks.onPickRomRootForVolume(internalUri) },
            onSdCard = { callbacks.onPickRomRootForVolume(sdUri) },
            onResetDefault = { viewModel.resetWizardStoragePath(isRom = true) }
        )

        // Card 2: Downloaded Scraped Media Folder
        StorageDirectoryChoiceCard(
            title = "Downloaded Scraped Media",
            pathLabel = mediaDisplay,
            icon = Icons.Rounded.PhotoLibrary,
            accent = InfinityColors.AuroraCyan,
            sdLabel = sdVolume?.label ?: "SD Card",
            hasSd = sdVolume != null,
            row = 1,
            keyPrefix = "wiz_media",
            scope = scope,
            compact = compact,
            onTouchInput = viewModel::onTouchInput,
            onInternal = { callbacks.onPickMediaRootForVolume(internalUri) },
            onSdCard = { callbacks.onPickMediaRootForVolume(sdUri) },
            onResetDefault = { viewModel.resetWizardStoragePath(isRom = false) }
        )

        // Bottom Row: Create Console Subfolders toggle + Continue
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
        ) {
            val (idxSubfolders, focusSubfolders) = scope.register("wiz_subfolders", row = 2, col = 0) {
                viewModel.setWizardCreateConsoleSubfolders(!wiz.createConsoleSubfolders)
            }
            WizardCompactToggleCard(
                focusKey = "wiz_subfolders_toggle",
                title = "Create Console Subfolders",
                subtitle = "snes, gba, psx, nds, n3ds, psp inside ROMs",
                icon = Icons.Rounded.CreateNewFolder,
                checked = wiz.createConsoleSubfolders,
                isFocused = focusSubfolders,
                isControllerMode = scope.isControllerMode,
                accent = InfinityColors.AuroraGold,
                compact = compact,
                onFocused = { scope.onSelectIndex(idxSubfolders) },
                onToggle = {
                    viewModel.onTouchInput()
                    scope.onSelectIndex(idxSubfolders)
                    viewModel.setWizardCreateConsoleSubfolders(!wiz.createConsoleSubfolders)
                },
                modifier = Modifier.weight(1f)
            )

            val (idxNext, focusNext) = scope.register("wiz_storage_next", row = 2, col = 1) {
                viewModel.advanceWizardStep()
            }
            ConsoleFocusItem(
                focusKey = "wiz_storage_next_btn",
                isSelected = focusNext,
                isControllerMode = scope.isControllerMode,
                accent = InfinityColors.AuroraGold,
                shape = RoundedCornerShape(999.dp),
                focusedScale = 1.05f,
                onFocused = { scope.onSelectIndex(idxNext) }
            ) {
                NeonGradientActionPill(
                    label = "Scan & Next",
                    buttonGlyph = glyphs.confirm,
                    leadingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                    accent = InfinityColors.AuroraGold,
                    onClick = {
                        viewModel.onTouchInput()
                        scope.onSelectIndex(idxNext)
                        viewModel.advanceWizardStep()
                    }
                )
            }
        }
    }
}

@Composable
private fun StorageDirectoryChoiceCard(
    title: String,
    pathLabel: String,
    icon: ImageVector,
    accent: Color,
    sdLabel: String,
    hasSd: Boolean,
    row: Int,
    keyPrefix: String,
    scope: WizardFocusScope,
    compact: Boolean,
    onTouchInput: () -> Unit,
    onInternal: () -> Unit,
    onSdCard: () -> Unit,
    onResetDefault: () -> Unit
) {
    InfinityCard(
        isHighlighted = true,
        accent = accent,
        cornerRadius = 14.dp,
        contentPadding = PaddingValues(horizontal = if (compact) 10.dp else 12.dp, vertical = if (compact) 7.dp else 9.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 7.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InfinityIconBadge(
                    icon = icon,
                    accent = accent,
                    isFocused = true,
                    size = if (compact) 28.dp else 32.dp,
                    iconSize = 16.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1
                    )
                    Text(
                        text = pathLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = InfinityMonoFont,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
            ) {
                val (i0, f0) = scope.register("${keyPrefix}_internal", row = row, col = 0, action = onInternal)
                WizardCompactActionChip(
                    focusKey = "${keyPrefix}_int_btn",
                    label = "Change to Internal Folder",
                    compactLabel = "Internal Folder",
                    icon = Icons.Rounded.Smartphone,
                    accent = accent,
                    isFocused = f0,
                    isControllerMode = scope.isControllerMode,
                    compact = compact,
                    onFocused = { scope.onSelectIndex(i0) },
                    onClick = {
                        onTouchInput()
                        scope.onSelectIndex(i0)
                        onInternal()
                    },
                    modifier = Modifier.weight(1f)
                )

                val (i1, f1) = scope.register("${keyPrefix}_sd", row = row, col = 1, action = onSdCard)
                WizardCompactActionChip(
                    focusKey = "${keyPrefix}_sd_btn",
                    label = if (hasSd) "Change to SD Card Folder" else "SD Card (Browse)",
                    compactLabel = if (hasSd) "SD Card Folder" else "SD (Browse)",
                    icon = Icons.Rounded.SdStorage,
                    accent = if (hasSd) InfinityColors.AuroraCyan else InfinityColors.TextSecondary,
                    isFocused = f1,
                    isControllerMode = scope.isControllerMode,
                    compact = compact,
                    onFocused = { scope.onSelectIndex(i1) },
                    onClick = {
                        onTouchInput()
                        scope.onSelectIndex(i1)
                        onSdCard()
                    },
                    modifier = Modifier.weight(1f)
                )

                val (i2, f2) = scope.register("${keyPrefix}_reset", row = row, col = 2, action = onResetDefault)
                WizardCompactActionChip(
                    focusKey = "${keyPrefix}_reset_btn",
                    label = "Reset to Default",
                    compactLabel = "Default",
                    icon = Icons.Rounded.Restore,
                    accent = InfinityColors.AuroraViolet,
                    isFocused = f2,
                    isControllerMode = scope.isControllerMode,
                    compact = compact,
                    onFocused = { scope.onSelectIndex(i2) },
                    onClick = {
                        onTouchInput()
                        scope.onSelectIndex(i2)
                        onResetDefault()
                    },
                    modifier = Modifier.weight(0.82f)
                )
            }
        }
    }
}

@Composable
private fun WizardCompactActionChip(
    focusKey: String,
    label: String,
    compactLabel: String,
    icon: ImageVector,
    accent: Color,
    isFocused: Boolean,
    isControllerMode: Boolean,
    compact: Boolean,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ConsoleFocusItem(
        focusKey = focusKey,
        isSelected = isFocused,
        isControllerMode = isControllerMode,
        accent = accent,
        shape = RoundedCornerShape(10.dp),
        focusedScale = 1.03f,
        onFocused = onFocused,
        modifier = modifier.height(if (compact) 34.dp else 38.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .focusProperties { canFocus = false }
                .clickable(onClick = onClick)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isFocused) InfinityColors.TextPrimary else accent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (compact) compactLabel else label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = if (compact) 10.sp else 11.sp),
                fontWeight = FontWeight.SemiBold,
                color = if (isFocused) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun WizardEmulatorsStep(
    scope: WizardFocusScope,
    uiState: InfinityUiState,
    viewModel: InfinityViewModel,
    compact: Boolean
) {
    val glyphs = buttonGlyphsFor(LocalButtonGlyphGeneration.current)
    val wiz = uiState.coordinator.setupWizard
    val detectedPlatforms = remember(uiState.platforms) {
        uiState.platforms.filter { it.gameCount > 0 }
    }
    val editingId = wiz.editingPlatformId
    val editingPlatform = remember(editingId, uiState.platforms) {
        editingId?.let { id -> uiState.platforms.firstOrNull { it.platform.id == id }?.platform }
    }

    if (editingPlatform != null) {
        WizardInlinePlatformEmulatorModal(
            scope = scope,
            uiState = uiState,
            pwcPlatformId = editingPlatform.id,
            pwcDisplayName = editingPlatform.displayName,
            currentDefaultId = editingPlatform.defaultEmulatorId,
            compact = compact,
            onTouchInput = viewModel::onTouchInput,
            onSelectEmulator = { emuId ->
                viewModel.setPlatformDefaultEmulator(editingPlatform.id, emuId)
                viewModel.openWizardPlatformEditor(null)
            },
            onOpenFullPicker = {
                viewModel.openWizardPlatformEditor(null)
                viewModel.openEmulatorPickerForPlatform(editingPlatform.id)
            },
            onClose = { viewModel.openWizardPlatformEditor(null) }
        )
        return
    }

    val pageSize = if (compact) 4 else 6
    var page by remember(detectedPlatforms.size) { mutableIntStateOf(0) }
    val pageCount = ((detectedPlatforms.size + pageSize - 1) / pageSize).coerceAtLeast(1)
    val safePage = page.coerceIn(0, pageCount - 1)
    val visibleConsoles = detectedPlatforms.drop(safePage * pageSize).take(pageSize)

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InfinityPillBadge(
                    text = if (uiState.scanProgress.isScanning || uiState.isScanningEmulators) {
                        "SCANNING CORES & ROMS..."
                    } else {
                        "${detectedPlatforms.size} DETECTED CONSOLES"
                    },
                    accent = InfinityColors.AuroraCyan,
                    filled = uiState.scanProgress.isScanning,
                    compact = true
                )
                Text(
                    text = "Press [${glyphs.confirm}] on any console to change core/app",
                    style = MaterialTheme.typography.labelSmall,
                    color = InfinityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (pageCount > 1) {
                InfinityPillBadge(
                    text = "Page ${safePage + 1}/$pageCount",
                    accent = InfinityColors.AuroraViolet,
                    compact = true,
                    monospace = true
                )
            }
        }

        if (detectedPlatforms.isEmpty()) {
            InfinityCard(
                isHighlighted = false,
                accent = InfinityColors.AuroraCyan,
                cornerRadius = 16.dp,
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SportsEsports,
                        contentDescription = null,
                        tint = InfinityColors.AuroraCyan,
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = "No ROMs Detected Yet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary
                    )
                    Text(
                        text = "Add ROMs to Infinity FE/ROMs/<console> anytime and Infinity FE will auto-detect RetroArch cores & standalone emulators.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InfinityColors.TextSecondary
                    )
                }
            }
        } else {
            val cols = 2
            val rows = visibleConsoles.chunked(cols)
            Column(verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)) {
                rows.forEachIndexed { rIdx, pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
                    ) {
                        pair.forEachIndexed { cIdx, pwc ->
                            val assignedLabel = remember(
                                pwc.platform.id,
                                pwc.platform.defaultEmulatorId,
                                uiState.customEmulators,
                                uiState.installedPackages,
                                uiState.emulatorScanResult
                            ) {
                                resolveWizardPlatformEmulatorLabel(pwc, uiState)
                            }
                            val (idx, focused) = scope.register(
                                "emu_${pwc.platform.id}",
                                row = rIdx,
                                col = cIdx
                            ) {
                                viewModel.openWizardPlatformEditor(pwc.platform.id)
                            }
                            ConsoleFocusItem(
                                focusKey = "wiz_emu_${pwc.platform.id}",
                                isSelected = focused,
                                isControllerMode = scope.isControllerMode,
                                accent = InfinityColors.AuroraCyan,
                                focusedScale = 1.02f,
                                onFocused = { scope.onSelectIndex(idx) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(if (compact) 58.dp else 64.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .focusProperties { canFocus = false }
                                        .clickable {
                                            viewModel.onTouchInput()
                                            scope.onSelectIndex(idx)
                                            viewModel.openWizardPlatformEditor(pwc.platform.id)
                                        }
                                        .padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    InfinityPillBadge(
                                        text = pwc.platform.shortName,
                                        accent = InfinityColors.AuroraCyan,
                                        filled = true,
                                        compact = true,
                                        monospace = true
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${pwc.platform.displayName} (${pwc.gameCount})",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = InfinityColors.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = assignedLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (assignedLabel == "Not Assigned") InfinityColors.Warning else InfinityColors.Success,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    InfinityPillBadge(
                                        text = "${glyphs.confirm} Change",
                                        accent = if (focused) InfinityColors.AuroraCyan else InfinityColors.TextMuted,
                                        compact = true
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Bottom controls row
        val bottomRowIndex = if (detectedPlatforms.isEmpty()) 0 else ((visibleConsoles.size + 1) / 2)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                val (iScan, fScan) = scope.register("wiz_emu_rescan", row = bottomRowIndex, col = 0) {
                    viewModel.triggerLibraryScan()
                    viewModel.autoDetectAndAssignEmulators()
                }
                WizardCompactActionChip(
                    focusKey = "wiz_emu_rescan_btn",
                    label = "Re-scan Cores & ROMs",
                    compactLabel = "Re-scan",
                    icon = Icons.Rounded.Refresh,
                    accent = InfinityColors.AuroraCyan,
                    isFocused = fScan,
                    isControllerMode = scope.isControllerMode,
                    compact = compact,
                    onFocused = { scope.onSelectIndex(iScan) },
                    onClick = {
                        viewModel.onTouchInput()
                        scope.onSelectIndex(iScan)
                        viewModel.triggerLibraryScan()
                        viewModel.autoDetectAndAssignEmulators()
                    },
                    modifier = Modifier.padding(end = 2.dp)
                )
                if (pageCount > 1) {
                    val (iPage, fPage) = scope.register("wiz_emu_next_page", row = bottomRowIndex, col = 1) {
                        page = (safePage + 1) % pageCount
                    }
                    WizardCompactActionChip(
                        focusKey = "wiz_emu_page_btn",
                        label = "More Consoles (${safePage + 1}/$pageCount)",
                        compactLabel = "More (${safePage + 1}/$pageCount)",
                        icon = Icons.Rounded.Tune,
                        accent = InfinityColors.AuroraViolet,
                        isFocused = fPage,
                        isControllerMode = scope.isControllerMode,
                        compact = compact,
                        onFocused = { scope.onSelectIndex(iPage) },
                        onClick = {
                            viewModel.onTouchInput()
                            scope.onSelectIndex(iPage)
                            page = (safePage + 1) % pageCount
                        }
                    )
                }
            }

            val nextCol = if (pageCount > 1) 2 else 1
            val (iNext, fNext) = scope.register("wiz_emu_continue", row = bottomRowIndex, col = nextCol) {
                viewModel.advanceWizardStep()
            }
            ConsoleFocusItem(
                focusKey = "wiz_emu_next_btn",
                isSelected = fNext,
                isControllerMode = scope.isControllerMode,
                accent = InfinityColors.AuroraCyan,
                shape = RoundedCornerShape(999.dp),
                focusedScale = 1.05f,
                onFocused = { scope.onSelectIndex(iNext) }
            ) {
                NeonGradientActionPill(
                    label = "Continue to Online",
                    buttonGlyph = glyphs.confirm,
                    leadingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                    accent = InfinityColors.AuroraCyan,
                    onClick = {
                        viewModel.onTouchInput()
                        scope.onSelectIndex(iNext)
                        viewModel.advanceWizardStep()
                    }
                )
            }
        }
    }
}

private fun resolveWizardPlatformEmulatorLabel(
    pwc: PlatformWithCount,
    uiState: InfinityUiState
): String {
    val options = buildGroupedEmulatorOptions(
        platformId = pwc.platform.id,
        customEmulators = uiState.customEmulators,
        installedPackages = uiState.installedPackages,
        platformDefaultId = null,
        autoTitle = "Auto-Detect",
        scanResult = uiState.emulatorScanResult
    )
    val selected = pwc.platform.defaultEmulatorId?.let { options.findItem(it) } ?: options.resolvedAutoItem
    return if (selected != null) {
        if (selected.isRetroArch) {
            "RetroArch: ${selected.coreDisplayName ?: selected.profile.name}"
        } else {
            selected.profile.name
        }
    } else {
        "Not Assigned"
    }
}

@Composable
private fun WizardInlinePlatformEmulatorModal(
    scope: WizardFocusScope,
    uiState: InfinityUiState,
    pwcPlatformId: String,
    pwcDisplayName: String,
    currentDefaultId: String?,
    compact: Boolean,
    onTouchInput: () -> Unit,
    onSelectEmulator: (String?) -> Unit,
    onOpenFullPicker: () -> Unit,
    onClose: () -> Unit
) {
    val options = remember(pwcPlatformId, uiState.customEmulators, uiState.installedPackages, uiState.emulatorScanResult) {
        buildGroupedEmulatorOptions(
            platformId = pwcPlatformId,
            customEmulators = uiState.customEmulators,
            installedPackages = uiState.installedPackages,
            platformDefaultId = null,
            autoTitle = "Auto-Detect (Core → App)",
            scanResult = uiState.emulatorScanResult
        )
    }
    val topCandidates = remember(options) {
        options.flatItems
            .sortedWith(compareByDescending<com.infinityfe.app.emulator.EmulatorPickerItem> { it.isInstalled || it.isCoreDetectedOnDisk })
            .take(if (compact) 3 else 4)
    }

    InfinityCard(
        isHighlighted = true,
        accent = InfinityColors.AuroraCyan,
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(if (compact) 12.dp else 16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "$pwcDisplayName — Assign Emulator",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary
                    )
                    Text(
                        text = "Pick Auto-Detect, an installed option, or browse all RetroArch cores",
                        style = MaterialTheme.typography.labelSmall,
                        color = InfinityColors.TextSecondary
                    )
                }
                InfinityPillBadge(
                    text = "INLINE EDITOR",
                    accent = InfinityColors.AuroraCyan,
                    compact = true
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 6.dp)) {
                val (iAuto, fAuto) = scope.register("inline_emu_auto", row = 0, col = 0) {
                    onSelectEmulator(null)
                }
                InlineEmulatorChoiceRow(
                    focusKey = "wiz_inline_emu_auto",
                    title = "Auto-Detect (${options.resolvedAutoItem?.profile?.name ?: "Best Available"})",
                    subtitle = "Automatically selects detected RetroArch core or standalone app",
                    selected = currentDefaultId == null,
                    isFocused = fAuto,
                    isControllerMode = scope.isControllerMode,
                    compact = compact,
                    onFocused = { scope.onSelectIndex(iAuto) },
                    onClick = {
                        onTouchInput()
                        scope.onSelectIndex(iAuto)
                        onSelectEmulator(null)
                    }
                )

                topCandidates.forEachIndexed { idx, item ->
                    val r = idx + 1
                    val (iItem, fItem) = scope.register("inline_emu_${item.profile.id}", row = r, col = 0) {
                        onSelectEmulator(item.profile.id)
                    }
                    InlineEmulatorChoiceRow(
                        focusKey = "wiz_inline_emu_${item.profile.id}",
                        title = item.coreDisplayName?.let { "${item.profile.name} ($it)" } ?: item.profile.name,
                        subtitle = if (item.isInstalled || item.isCoreDetectedOnDisk) "Installed / Detected" else "Not currently installed",
                        selected = currentDefaultId == item.profile.id,
                        isFocused = fItem,
                        isControllerMode = scope.isControllerMode,
                        compact = compact,
                        onFocused = { scope.onSelectIndex(iItem) },
                        onClick = {
                            onTouchInput()
                            scope.onSelectIndex(iItem)
                            onSelectEmulator(item.profile.id)
                        }
                    )
                }
            }

            val footerRow = topCandidates.size + 1
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val (iBack, fBack) = scope.register("inline_emu_back", row = footerRow, col = 0, action = onClose)
                WizardCompactActionChip(
                    focusKey = "wiz_inline_emu_back",
                    label = "Back",
                    compactLabel = "Back",
                    icon = Icons.Rounded.Close,
                    accent = InfinityColors.TextSecondary,
                    isFocused = fBack,
                    isControllerMode = scope.isControllerMode,
                    compact = compact,
                    onFocused = { scope.onSelectIndex(iBack) },
                    onClick = {
                        onTouchInput()
                        scope.onSelectIndex(iBack)
                        onClose()
                    }
                )
                val (iAll, fAll) = scope.register("inline_emu_all", row = footerRow, col = 1, action = onOpenFullPicker)
                WizardCompactActionChip(
                    focusKey = "wiz_inline_emu_all",
                    label = "Browse All Cores & Apps...",
                    compactLabel = "All Cores & Apps...",
                    icon = Icons.Rounded.Tune,
                    accent = InfinityColors.AuroraCyan,
                    isFocused = fAll,
                    isControllerMode = scope.isControllerMode,
                    compact = compact,
                    onFocused = { scope.onSelectIndex(iAll) },
                    onClick = {
                        onTouchInput()
                        scope.onSelectIndex(iAll)
                        onOpenFullPicker()
                    }
                )
            }
        }
    }
}

@Composable
private fun InlineEmulatorChoiceRow(
    focusKey: String,
    title: String,
    subtitle: String,
    selected: Boolean,
    isFocused: Boolean,
    isControllerMode: Boolean,
    compact: Boolean,
    onFocused: () -> Unit,
    onClick: () -> Unit
) {
    ConsoleFocusItem(
        focusKey = focusKey,
        isSelected = isFocused,
        isControllerMode = isControllerMode,
        accent = if (selected) InfinityColors.Success else InfinityColors.AuroraCyan,
        focusedScale = 1.015f,
        onFocused = onFocused,
        modifier = Modifier
            .fillMaxWidth()
            .height(if (compact) 40.dp else 44.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .focusProperties { canFocus = false }
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = InfinityColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                InfinityPillBadge(
                    text = "SELECTED",
                    accent = InfinityColors.Success,
                    filled = true,
                    compact = true
                )
            }
        }
    }
}

@Composable
internal fun WizardOnlineServicesStep(
    scope: WizardFocusScope,
    uiState: InfinityUiState,
    viewModel: InfinityViewModel,
    compact: Boolean
) {
    val glyphs = buttonGlyphsFor(LocalButtonGlyphGeneration.current)
    val wiz = uiState.coordinator.setupWizard
    val editingService = wiz.editingOnlineService

    if (editingService == "romm") {
        WizardInlineRommModal(
            scope = scope,
            uiState = uiState,
            viewModel = viewModel,
            compact = compact
        )
        return
    }
    if (editingService == "ra") {
        WizardInlineRaModal(
            scope = scope,
            uiState = uiState,
            viewModel = viewModel,
            compact = compact
        )
        return
    }

    val rommConnected = uiState.rommState.isConnected
    val raConnected = uiState.raState.isLoggedIn

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(bottom = if (compact) 6.dp else 10.dp),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp)
        ) {
            val (iRomm, fRomm) = scope.register("online_romm", row = 0, col = 0) {
                viewModel.openWizardOnlineEditor("romm")
            }
            OnlineServiceWizardCard(
                focusKey = "wiz_online_romm",
                title = "RomM Server",
                description = if (rommConnected) {
                    "Connected to ${uiState.rommState.serverUrl}"
                } else {
                    "Browse, sync collections, and download ROMs directly from your self-hosted RomM server."
                },
                icon = Icons.Rounded.CloudQueue,
                accent = InfinityColors.RommAccent,
                connected = rommConnected,
                actionLabel = if (rommConnected) "Manage" else "Configure",
                glyphConfirm = glyphs.confirm,
                isFocused = fRomm,
                isControllerMode = scope.isControllerMode,
                compact = compact,
                onFocused = { scope.onSelectIndex(iRomm) },
                onClick = {
                    viewModel.onTouchInput()
                    scope.onSelectIndex(iRomm)
                    viewModel.openWizardOnlineEditor("romm")
                },
                modifier = Modifier.weight(1f)
            )

            val (iRa, fRa) = scope.register("online_ra", row = 0, col = 1) {
                viewModel.openWizardOnlineEditor("ra")
            }
            OnlineServiceWizardCard(
                focusKey = "wiz_online_ra",
                title = "RetroAchievements",
                description = if (raConnected) {
                    "Signed in as ${uiState.raState.username}"
                } else {
                    "Track classic console achievements, completion mastery badges, and Next Up plans."
                },
                icon = Icons.Rounded.EmojiEvents,
                accent = InfinityColors.RaAccent,
                connected = raConnected,
                actionLabel = if (raConnected) "Manage" else "Configure",
                glyphConfirm = glyphs.confirm,
                isFocused = fRa,
                isControllerMode = scope.isControllerMode,
                compact = compact,
                onFocused = { scope.onSelectIndex(iRa) },
                onClick = {
                    viewModel.onTouchInput()
                    scope.onSelectIndex(iRa)
                    viewModel.openWizardOnlineEditor("ra")
                },
                modifier = Modifier.weight(1f)
            )
        }

        val (iNext, fNext) = scope.register("online_continue", row = 1, col = 0) {
            viewModel.advanceWizardStep()
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Optional — press [${glyphs.start}] anytime to skip to Summary",
                style = MaterialTheme.typography.labelSmall,
                color = InfinityColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            ConsoleFocusItem(
                focusKey = "wiz_online_next_btn",
                isSelected = fNext,
                isControllerMode = scope.isControllerMode,
                accent = InfinityColors.AuroraMagenta,
                shape = RoundedCornerShape(999.dp),
                focusedScale = 1.05f,
                onFocused = { scope.onSelectIndex(iNext) }
            ) {
                NeonGradientActionPill(
                    label = "Continue to Summary",
                    buttonGlyph = glyphs.confirm,
                    leadingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                    accent = InfinityColors.AuroraMagenta,
                    onClick = {
                        viewModel.onTouchInput()
                        scope.onSelectIndex(iNext)
                        viewModel.advanceWizardStep()
                    }
                )
            }
        }
    }
}

@Composable
private fun OnlineServiceWizardCard(
    focusKey: String,
    title: String,
    description: String,
    icon: ImageVector,
    accent: Color,
    connected: Boolean,
    actionLabel: String,
    glyphConfirm: String,
    isFocused: Boolean,
    isControllerMode: Boolean,
    compact: Boolean,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ConsoleFocusItem(
        focusKey = focusKey,
        isSelected = isFocused,
        isControllerMode = isControllerMode,
        accent = if (connected) InfinityColors.Success else accent,
        focusedScale = 1.02f,
        onFocused = onFocused,
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .focusProperties { canFocus = false }
                .clickable(onClick = onClick)
                .padding(if (compact) 12.dp else 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                InfinityIconBadge(
                    icon = icon,
                    accent = accent,
                    isFocused = isFocused,
                    size = if (compact) 36.dp else 42.dp,
                    iconSize = 20.dp
                )
                InfinityPillBadge(
                    text = if (connected) "CONNECTED" else "NOT CONNECTED",
                    accent = if (connected) InfinityColors.Success else InfinityColors.TextMuted,
                    filled = connected,
                    compact = true
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = InfinityColors.TextSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            InfinityPillBadge(
                text = "$glyphConfirm $actionLabel",
                accent = accent,
                filled = isFocused,
                compact = compact
            )
        }
    }
}

@Composable
private fun WizardInlineRommModal(
    scope: WizardFocusScope,
    uiState: InfinityUiState,
    viewModel: InfinityViewModel,
    compact: Boolean
) {
    val activeTextEditId = uiState.coordinator.activeTextEditId
    val glyphStyle = uiState.settings.buttonGlyphStyle
    var url by remember { mutableStateOf(uiState.settings.rommServerUrl) }
    var username by remember { mutableStateOf(uiState.settings.rommUsername) }
    var password by remember { mutableStateOf(uiState.settings.rommPassword) }

    InfinityCard(
        isHighlighted = true,
        accent = InfinityColors.RommAccent,
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(if (compact) 10.dp else 14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Configure RomM Server",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary
                )
                InfinityPillBadge(
                    text = if (uiState.rommState.isConnected) "CONNECTED" else "OPTIONAL",
                    accent = if (uiState.rommState.isConnected) InfinityColors.Success else InfinityColors.RommAccent,
                    filled = uiState.rommState.isConnected,
                    compact = true
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val (iUrl, fUrl) = scope.register("wiz_romm_url", row = 0, col = 0) {
                    viewModel.beginTextEdit("wiz_romm_url")
                }
                ControllerTextFieldRow(
                    fieldId = "wiz_romm_url",
                    label = "Server URL",
                    value = url,
                    onValueChange = { url = it },
                    activeTextEditId = activeTextEditId,
                    onBeginEdit = { viewModel.beginTextEdit("wiz_romm_url") },
                    onEndEdit = { viewModel.endTextEdit(it) },
                    isFocused = fUrl,
                    buttonGlyphStyle = glyphStyle,
                    placeholder = "http://192.168.1.100:8080",
                    bringIntoViewOnFocus = false,
                    onTouchInput = {
                        viewModel.onTouchInput()
                        scope.onSelectIndex(iUrl)
                    }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val (iUser, fUser) = scope.register("wiz_romm_user", row = 1, col = 0) {
                        viewModel.beginTextEdit("wiz_romm_user")
                    }
                    ControllerTextFieldRow(
                        fieldId = "wiz_romm_user",
                        label = "Username",
                        value = username,
                        onValueChange = { username = it },
                        activeTextEditId = activeTextEditId,
                        onBeginEdit = { viewModel.beginTextEdit("wiz_romm_user") },
                        onEndEdit = { viewModel.endTextEdit(it) },
                        isFocused = fUser,
                        buttonGlyphStyle = glyphStyle,
                        placeholder = "Username",
                        bringIntoViewOnFocus = false,
                        onTouchInput = {
                            viewModel.onTouchInput()
                            scope.onSelectIndex(iUser)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    val (iPass, fPass) = scope.register("wiz_romm_pass", row = 1, col = 1) {
                        viewModel.beginTextEdit("wiz_romm_pass")
                    }
                    ControllerTextFieldRow(
                        fieldId = "wiz_romm_pass",
                        label = "Password",
                        value = password,
                        onValueChange = { password = it },
                        activeTextEditId = activeTextEditId,
                        onBeginEdit = { viewModel.beginTextEdit("wiz_romm_pass") },
                        onEndEdit = { viewModel.endTextEdit(it) },
                        isFocused = fPass,
                        buttonGlyphStyle = glyphStyle,
                        placeholder = "Password",
                        isPassword = true,
                        bringIntoViewOnFocus = false,
                        onTouchInput = {
                            viewModel.onTouchInput()
                            scope.onSelectIndex(iPass)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val (iClose, fClose) = scope.register("wiz_romm_close", row = 2, col = 0) {
                    viewModel.openWizardOnlineEditor(null)
                }
                WizardCompactActionChip(
                    focusKey = "wiz_romm_close_btn",
                    label = "Done",
                    compactLabel = "Done",
                    icon = Icons.Rounded.Close,
                    accent = InfinityColors.TextSecondary,
                    isFocused = fClose,
                    isControllerMode = scope.isControllerMode,
                    compact = compact,
                    onFocused = { scope.onSelectIndex(iClose) },
                    onClick = {
                        viewModel.onTouchInput()
                        scope.onSelectIndex(iClose)
                        viewModel.openWizardOnlineEditor(null)
                    }
                )
                val (iConn, fConn) = scope.register("wiz_romm_connect", row = 2, col = 1) {
                    viewModel.connectRomm(url, RommAuthMode.CREDENTIALS, username, password, "")
                }
                WizardCompactActionChip(
                    focusKey = "wiz_romm_conn_btn",
                    label = if (uiState.rommState.isConnecting) "Connecting..." else "Connect RomM",
                    compactLabel = if (uiState.rommState.isConnecting) "Connecting..." else "Connect",
                    icon = Icons.Rounded.CloudQueue,
                    accent = InfinityColors.RommAccent,
                    isFocused = fConn,
                    isControllerMode = scope.isControllerMode,
                    compact = compact,
                    onFocused = { scope.onSelectIndex(iConn) },
                    onClick = {
                        viewModel.onTouchInput()
                        scope.onSelectIndex(iConn)
                        viewModel.connectRomm(url, RommAuthMode.CREDENTIALS, username, password, "")
                    }
                )
            }
        }
    }
}

@Composable
private fun WizardInlineRaModal(
    scope: WizardFocusScope,
    uiState: InfinityUiState,
    viewModel: InfinityViewModel,
    compact: Boolean
) {
    val activeTextEditId = uiState.coordinator.activeTextEditId
    val glyphStyle = uiState.settings.buttonGlyphStyle
    var username by remember { mutableStateOf(uiState.settings.raUsername) }
    var apiKey by remember { mutableStateOf(uiState.settings.raWebApiKey) }

    InfinityCard(
        isHighlighted = true,
        accent = InfinityColors.RaAccent,
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(if (compact) 10.dp else 14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Configure RetroAchievements",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary
                )
                InfinityPillBadge(
                    text = if (uiState.raState.isLoggedIn) "CONNECTED" else "OPTIONAL",
                    accent = if (uiState.raState.isLoggedIn) InfinityColors.Success else InfinityColors.RaAccent,
                    filled = uiState.raState.isLoggedIn,
                    compact = true
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                val (iUser, fUser) = scope.register("wiz_ra_user", row = 0, col = 0) {
                    viewModel.beginTextEdit("wiz_ra_user")
                }
                ControllerTextFieldRow(
                    fieldId = "wiz_ra_user",
                    label = "RA Username",
                    value = username,
                    onValueChange = { username = it },
                    activeTextEditId = activeTextEditId,
                    onBeginEdit = { viewModel.beginTextEdit("wiz_ra_user") },
                    onEndEdit = { viewModel.endTextEdit(it) },
                    isFocused = fUser,
                    buttonGlyphStyle = glyphStyle,
                    placeholder = "Username",
                    bringIntoViewOnFocus = false,
                    onTouchInput = {
                        viewModel.onTouchInput()
                        scope.onSelectIndex(iUser)
                    }
                )
                val (iKey, fKey) = scope.register("wiz_ra_key", row = 1, col = 0) {
                    viewModel.beginTextEdit("wiz_ra_key")
                }
                ControllerTextFieldRow(
                    fieldId = "wiz_ra_key",
                    label = "Web API Key",
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    activeTextEditId = activeTextEditId,
                    onBeginEdit = { viewModel.beginTextEdit("wiz_ra_key") },
                    onEndEdit = { viewModel.endTextEdit(it) },
                    isFocused = fKey,
                    buttonGlyphStyle = glyphStyle,
                    placeholder = "From retroachievements.org/controlpanel.php",
                    isPassword = true,
                    bringIntoViewOnFocus = false,
                    onTouchInput = {
                        viewModel.onTouchInput()
                        scope.onSelectIndex(iKey)
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val (iClose, fClose) = scope.register("wiz_ra_close", row = 2, col = 0) {
                    viewModel.openWizardOnlineEditor(null)
                }
                WizardCompactActionChip(
                    focusKey = "wiz_ra_close_btn",
                    label = "Done",
                    compactLabel = "Done",
                    icon = Icons.Rounded.Close,
                    accent = InfinityColors.TextSecondary,
                    isFocused = fClose,
                    isControllerMode = scope.isControllerMode,
                    compact = compact,
                    onFocused = { scope.onSelectIndex(iClose) },
                    onClick = {
                        viewModel.onTouchInput()
                        scope.onSelectIndex(iClose)
                        viewModel.openWizardOnlineEditor(null)
                    }
                )
                val (iSignIn, fSignIn) = scope.register("wiz_ra_login", row = 2, col = 1) {
                    viewModel.loginRetroAchievements(username, apiKey)
                }
                WizardCompactActionChip(
                    focusKey = "wiz_ra_login_btn",
                    label = if (uiState.raState.isLoadingAuth) "Signing In..." else "Sign In",
                    compactLabel = if (uiState.raState.isLoadingAuth) "Signing..." else "Sign In",
                    icon = Icons.Rounded.EmojiEvents,
                    accent = InfinityColors.RaAccent,
                    isFocused = fSignIn,
                    isControllerMode = scope.isControllerMode,
                    compact = compact,
                    onFocused = { scope.onSelectIndex(iSignIn) },
                    onClick = {
                        viewModel.onTouchInput()
                        scope.onSelectIndex(iSignIn)
                        viewModel.loginRetroAchievements(username, apiKey)
                    }
                )
            }
        }
    }
}

@Composable
internal fun WizardSummaryStep(
    scope: WizardFocusScope,
    uiState: InfinityUiState,
    viewModel: InfinityViewModel,
    compact: Boolean,
    glyphConfirm: String
) {
    val wiz = uiState.coordinator.setupWizard
    val perms = uiState.systemPermissions
    val settings = uiState.settings
    val detectedCount = remember(uiState.platforms) { uiState.platforms.count { it.gameCount > 0 } }
    val romDisplay = remember(settings.romRootPath, settings.romRootTreeUri) {
        formatReadableStoragePath(settings.romRootPath ?: InfinityViewModel.DEFAULT_ROM_ROOT_PATH, settings.romRootTreeUri)
    }
    val mediaDisplay = remember(settings.mediaRootPath, settings.mediaRootTreeUri) {
        formatReadableStoragePath(settings.mediaRootPath ?: InfinityViewModel.DEFAULT_MEDIA_ROOT_PATH, settings.mediaRootTreeUri)
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // 2x2 Summary Checklist Cards (clickable to jump back and tweak)
        Column(verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 7.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
            ) {
                val (i0, f0) = scope.register("sum_display", row = 0, col = 0) { viewModel.setWizardStep(2) }
                SummaryCheckTile(
                    focusKey = "wiz_sum_disp",
                    title = "Display & Launcher",
                    detail = buildString {
                        append(if (settings.screenMode == ScreenMode.AUTO_DUAL) "Dual-Screen" else "Single-Screen")
                        append(if (settings.autoHideBottomDock) " • Dock Auto-Hide" else " • Dock Pinned")
                        append(if (uiState.isDefaultHomeLauncher) " • Home" else "")
                    },
                    accent = InfinityColors.AuroraViolet,
                    isFocused = f0,
                    isControllerMode = scope.isControllerMode,
                    compact = compact,
                    onFocused = { scope.onSelectIndex(i0) },
                    onClick = {
                        viewModel.onTouchInput()
                        viewModel.setWizardStep(2)
                    },
                    modifier = Modifier.weight(1f)
                )

                val (i1, f1) = scope.register("sum_perms", row = 0, col = 1) { viewModel.setWizardStep(3) }
                SummaryCheckTile(
                    focusKey = "wiz_sum_perms",
                    title = "Permissions",
                    detail = "All Files: ${if (perms.allFilesAccess) "Granted" else "Missing"} • ${perms.grantedCount}/${perms.totalCount} total",
                    accent = InfinityColors.AuroraEmerald,
                    isFocused = f1,
                    isControllerMode = scope.isControllerMode,
                    compact = compact,
                    onFocused = { scope.onSelectIndex(i1) },
                    onClick = {
                        viewModel.onTouchInput()
                        viewModel.setWizardStep(3)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
            ) {
                val (i2, f2) = scope.register("sum_storage", row = 1, col = 0) { viewModel.setWizardStep(4) }
                SummaryCheckTile(
                    focusKey = "wiz_sum_storage",
                    title = "Storage Folders",
                    detail = "ROMs: $romDisplay • Media: $mediaDisplay",
                    accent = InfinityColors.AuroraGold,
                    isFocused = f2,
                    isControllerMode = scope.isControllerMode,
                    compact = compact,
                    onFocused = { scope.onSelectIndex(i2) },
                    onClick = {
                        viewModel.onTouchInput()
                        viewModel.setWizardStep(4)
                    },
                    modifier = Modifier.weight(1f)
                )

                val (i3, f3) = scope.register("sum_online", row = 1, col = 1) { viewModel.setWizardStep(5) }
                SummaryCheckTile(
                    focusKey = "wiz_sum_emu_online",
                    title = "Systems & Services",
                    detail = "$detectedCount active console(s) • RomM: ${if (uiState.rommState.isConnected) "On" else "Off"} • RA: ${if (uiState.raState.isLoggedIn) "On" else "Off"}",
                    accent = InfinityColors.AuroraCyan,
                    isFocused = f3,
                    isControllerMode = scope.isControllerMode,
                    compact = compact,
                    onFocused = { scope.onSelectIndex(i3) },
                    onClick = {
                        viewModel.onTouchInput()
                        viewModel.setWizardStep(5)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Action toggles row: Trigger Full Scan & Artwork Scrape + Save Config Backup to Infinity FE/Config
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
        ) {
            val (iScan, fScan) = scope.register("sum_scan_toggle", row = 2, col = 0) {
                viewModel.setWizardScanAndScrapeOnLaunch(!wiz.scanAndScrapeOnLaunch)
            }
            WizardCompactToggleCard(
                focusKey = "wiz_sum_scan",
                title = "Scan Library & Scrape Artwork on Launch",
                subtitle = "Runs incremental ROM scan & fetches missing covers",
                icon = Icons.Rounded.Refresh,
                checked = wiz.scanAndScrapeOnLaunch,
                isFocused = fScan,
                isControllerMode = scope.isControllerMode,
                accent = InfinityColors.AuroraCyan,
                compact = compact,
                onFocused = { scope.onSelectIndex(iScan) },
                onToggle = {
                    viewModel.onTouchInput()
                    scope.onSelectIndex(iScan)
                    viewModel.setWizardScanAndScrapeOnLaunch(!wiz.scanAndScrapeOnLaunch)
                },
                modifier = Modifier.weight(1f)
            )

            val (iBackup, fBackup) = scope.register("sum_backup_toggle", row = 2, col = 1) {
                viewModel.setWizardSaveConfigBackupOnLaunch(!wiz.saveConfigBackupOnLaunch)
                viewModel.saveConfigBackupToDefaultFolderNow()
            }
            WizardCompactToggleCard(
                focusKey = "wiz_sum_backup",
                title = "Save Config Backup to Infinity FE/Config",
                subtitle = wiz.lastBackupSavedMessage ?: "Writes infinity-fe-backup.json safely",
                icon = Icons.Rounded.Backup,
                checked = wiz.saveConfigBackupOnLaunch,
                isFocused = fBackup,
                isControllerMode = scope.isControllerMode,
                accent = InfinityColors.AuroraLime,
                compact = compact,
                onFocused = { scope.onSelectIndex(iBackup) },
                onToggle = {
                    viewModel.onTouchInput()
                    scope.onSelectIndex(iBackup)
                    viewModel.setWizardSaveConfigBackupOnLaunch(!wiz.saveConfigBackupOnLaunch)
                    viewModel.saveConfigBackupToDefaultFolderNow()
                },
                modifier = Modifier.weight(1f)
            )
        }

        // Launch Infinity FE CTA
        val (iLaunch, fLaunch) = scope.register("sum_launch", row = 3, col = 0) {
            viewModel.finishSetupWizard()
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Tap any card above or press Back to review earlier steps",
                style = MaterialTheme.typography.labelSmall,
                color = InfinityColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            ConsoleFocusItem(
                focusKey = "wiz_launch_fe_btn",
                isSelected = fLaunch,
                isControllerMode = scope.isControllerMode,
                accent = InfinityColors.AuroraLime,
                shape = RoundedCornerShape(999.dp),
                focusedScale = 1.06f,
                onFocused = { scope.onSelectIndex(iLaunch) }
            ) {
                NeonGradientActionPill(
                    label = "Launch Infinity FE",
                    buttonGlyph = glyphConfirm,
                    leadingIcon = Icons.Rounded.RocketLaunch,
                    accent = InfinityColors.AuroraLime,
                    onClick = {
                        viewModel.onTouchInput()
                        scope.onSelectIndex(iLaunch)
                        viewModel.finishSetupWizard()
                    }
                )
            }
        }
    }
}

@Composable
private fun SummaryCheckTile(
    focusKey: String,
    title: String,
    detail: String,
    accent: Color,
    isFocused: Boolean,
    isControllerMode: Boolean,
    compact: Boolean,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ConsoleFocusItem(
        focusKey = focusKey,
        isSelected = isFocused,
        isControllerMode = isControllerMode,
        accent = accent,
        focusedScale = 1.02f,
        onFocused = onFocused,
        modifier = modifier.height(if (compact) 54.dp else 62.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .focusProperties { canFocus = false }
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            InfinityIconBadge(
                icon = Icons.Rounded.CheckCircle,
                accent = accent,
                isFocused = isFocused,
                size = if (compact) 26.dp else 30.dp,
                iconSize = 14.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = InfinityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
