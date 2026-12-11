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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
import com.infinityfe.app.ui.components.InlineServiceConnectBar
import com.infinityfe.app.ui.components.NeonGradientActionPill
import com.infinityfe.app.ui.components.StorageVolumeInfo
import com.infinityfe.app.ui.components.readAllStorageVolumes
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalButtonGlyphGeneration
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import com.infinityfe.app.ui.viewmodel.InfinityViewModel
import com.infinityfe.app.ui.viewmodel.toConnectionStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun WizardStorageStep(
    scope: WizardFocusScope,
    uiState: InfinityUiState,
    viewModel: InfinityViewModel,
    callbacks: ActivityCallbacks,
    compactWidth: Boolean,
    compact: Boolean
) {
    val accent = LocalAccentColor.current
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
            "Internal Storage / Infinity FE / Games"
        )
    }
    val mediaDisplay = remember(settings.mediaRootPath, settings.mediaRootTreeUri) {
        formatReadableStoragePath(
            settings.mediaRootPath ?: InfinityViewModel.DEFAULT_MEDIA_ROOT_PATH,
            settings.mediaRootTreeUri,
            "Internal Storage / Infinity FE / Art"
        )
    }

    val isStepEdited = 4 in wiz.editedSteps
    val sectionSpacing = UiTokens.wizardSectionSpacing(compact)

    WizardStepScaffold(
        compact = compact,
        footer = {
            val (idxNext, focusNext) = scope.register("wiz_storage_next", row = 3, col = 0) {
                viewModel.advanceWizardStep()
            }
            val ctaAccent = wizardSmartContinueAccent(isEdited = isStepEdited, stepAccent = accent)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ConsoleFocusItem(
                    focusKey = "wiz_storage_next_btn",
                    isSelected = focusNext,
                    isControllerMode = scope.isControllerMode,
                    accent = ctaAccent,
                    shape = RoundedCornerShape(999.dp),
                    focusedScale = 1.05f,
                    onFocused = { scope.onSelectIndex(idxNext) }
                ) {
                    WizardSmartContinuePill(
                        isEdited = isStepEdited,
                        buttonGlyph = glyphs.confirm,
                        accent = accent,
                        onClick = {
                            viewModel.onTouchInput()
                            scope.onSelectIndex(idxNext)
                            viewModel.advanceWizardStep()
                        },
                        modifier = Modifier.testTag("wizard_step4_continue_button")
                    )
                }
            }
        }
    ) { stageHeight ->
        val usableHeight = (stageHeight - sectionSpacing * 2).coerceAtLeast(220.dp)
        val dirCardMinHeight = if (compactWidth) {
            102.dp
        } else {
            (usableHeight * 0.39f).coerceAtLeast(118.dp)
        }
        val toggleCardMinHeight = if (compactWidth) {
            UiTokens.wizardToggleMinHeight(compact)
        } else {
            (usableHeight * 0.22f).coerceAtLeast(74.dp)
        }

        // Card 1: Games Folder (Teal tint)
        StorageDirectoryChoiceCard(
            title = "Games Folder",
            pathLabel = romDisplay,
            icon = Icons.Rounded.FolderOpen,
            accent = InfinityColors.WizardTeal,
            sdLabel = sdVolume?.label ?: "SD Card",
            hasSd = sdVolume != null,
            row = 0,
            keyPrefix = "wiz_rom",
            scope = scope,
            compactWidth = compactWidth,
            compact = compact,
            minHeight = dirCardMinHeight,
            onTouchInput = viewModel::onTouchInput,
            onInternal = { callbacks.onPickRomRootForVolume(internalUri) },
            onSdCard = { callbacks.onPickRomRootForVolume(sdUri) },
            onResetDefault = { viewModel.resetWizardStoragePath(isRom = true) }
        )

        // Card 2: Downloaded Artwork Folder (Rose tint)
        StorageDirectoryChoiceCard(
            title = "Downloaded Artwork Folder",
            pathLabel = mediaDisplay,
            icon = Icons.Rounded.PhotoLibrary,
            accent = InfinityColors.WizardRose,
            sdLabel = sdVolume?.label ?: "SD Card",
            hasSd = sdVolume != null,
            row = 1,
            keyPrefix = "wiz_media",
            scope = scope,
            compactWidth = compactWidth,
            compact = compact,
            minHeight = dirCardMinHeight,
            onTouchInput = viewModel::onTouchInput,
            onInternal = { callbacks.onPickMediaRootForVolume(internalUri) },
            onSdCard = { callbacks.onPickMediaRootForVolume(sdUri) },
            onResetDefault = { viewModel.resetWizardStoragePath(isRom = false) }
        )

        val (idxSubfolders, focusSubfolders) = scope.register("wiz_subfolders", row = 2, col = 0) {
            viewModel.setWizardCreateConsoleSubfolders(!wiz.createConsoleSubfolders)
        }
        WizardCompactToggleCard(
            focusKey = "wiz_subfolders_toggle",
            title = "Make a Folder for Each Console",
            subtitle = "Sets up folders like snes, gba, psx, nds, n3ds, psp automatically",
            icon = Icons.Rounded.CreateNewFolder,
            checked = wiz.createConsoleSubfolders,
            isFocused = focusSubfolders,
            isControllerMode = scope.isControllerMode,
            accent = accent,
            compact = compact,
            minHeight = toggleCardMinHeight,
            onFocused = { scope.onSelectIndex(idxSubfolders) },
            onToggle = {
                viewModel.onTouchInput()
                scope.onSelectIndex(idxSubfolders)
                viewModel.setWizardCreateConsoleSubfolders(!wiz.createConsoleSubfolders)
            }
        )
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
    compactWidth: Boolean,
    compact: Boolean,
    minHeight: Dp,
    onTouchInput: () -> Unit,
    onInternal: () -> Unit,
    onSdCard: () -> Unit,
    onResetDefault: () -> Unit
) {
    InfinityCard(
        isHighlighted = true,
        accent = accent,
        cornerRadius = 14.dp,
        containerColor = InfinityColors.semanticGlassTop(accent, 0.22f),
        containerBottomColor = InfinityColors.semanticGlassBottom(accent, strength = 0.14f),
        restingBorderColor = accent.copy(alpha = 0.58f),
        contentPadding = PaddingValues(
            horizontal = UiTokens.wizardCardHorizontalPadding(compactWidth) + 2.dp,
            vertical = UiTokens.wizardCardVerticalPadding(compact) + 3.dp
        ),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = minHeight)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = (minHeight - 20.dp).coerceAtLeast(72.dp)),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                InfinityIconBadge(
                    icon = icon,
                    accent = accent,
                    isFocused = true,
                    size = if (compact) 30.dp else 36.dp,
                    iconSize = if (compact) 16.dp else 18.dp
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 2.dp, end = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge.copy(
                            lineHeight = if (compact) 15.sp else 17.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary
                    )
                    Text(
                        text = pathLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            lineHeight = if (compact) 13.5.sp else 15.sp
                        ),
                        fontFamily = InfinityMonoFont,
                        color = accent
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (compact) 6.dp else 8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (compactWidth) 6.dp else 8.dp)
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
                    compact = compactWidth,
                    fillWidth = true,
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
                    accent = if (hasSd) accent else InfinityColors.TextSecondary,
                    isFocused = f1,
                    isControllerMode = scope.isControllerMode,
                    compact = compactWidth,
                    fillWidth = true,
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
                    accent = InfinityColors.BrushedSilverMid,
                    isFocused = f2,
                    isControllerMode = scope.isControllerMode,
                    compact = compactWidth,
                    fillWidth = true,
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
    fillWidth: Boolean = false,
    modifier: Modifier = Modifier
) {
    ConsoleFocusItem(
        focusKey = focusKey,
        isSelected = isFocused,
        isControllerMode = isControllerMode,
        accent = accent,
        shape = RoundedCornerShape(10.dp),
        focusedScale = 1.03f,
        bringIntoViewOnFocus = true,
        onFocused = onFocused,
        modifier = modifier
            .wrapContentHeight()
            .defaultMinSize(minHeight = if (compact) 34.dp else 38.dp)
    ) {
        Row(
            modifier = Modifier
                .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
                .wrapContentHeight()
                .focusProperties { canFocus = false }
                .clickable(onClick = onClick)
                .padding(horizontal = if (fillWidth) 8.dp else 10.dp, vertical = 6.dp),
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
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compact) 10.sp else 11.sp,
                    lineHeight = if (compact) 12.5.sp else 13.5.sp
                ),
                fontWeight = FontWeight.SemiBold,
                color = if (isFocused) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}

@Composable
internal fun WizardEmulatorsStep(
    scope: WizardFocusScope,
    uiState: InfinityUiState,
    viewModel: InfinityViewModel,
    compactWidth: Boolean,
    compact: Boolean
) {
    val accent = LocalAccentColor.current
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

    val cols = if (compactWidth) 1 else 2
    val pageSize = if (compactWidth) 4 else 6
    var page by remember(detectedPlatforms.size) { mutableIntStateOf(0) }
    val pageCount = ((detectedPlatforms.size + pageSize - 1) / pageSize).coerceAtLeast(1)
    val safePage = page.coerceIn(0, pageCount - 1)
    val visibleConsoles = detectedPlatforms.drop(safePage * pageSize).take(pageSize)
    val bottomRowIndex = if (detectedPlatforms.isEmpty()) 0 else ((visibleConsoles.size + cols - 1) / cols)
    val isStepEdited = 5 in wiz.editedSteps
    val sectionSpacing = UiTokens.wizardSectionSpacing(compact)

    WizardStepScaffold(
        compact = compact,
        footer = {
            val compactFooterChips = compactWidth || pageCount > 1
            val ctaAccent = wizardSmartContinueAccent(isEdited = isStepEdited, stepAccent = accent)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (compactWidth) 6.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(if (compactFooterChips) 6.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val (iScan, fScan) = scope.register("wiz_emu_rescan", row = bottomRowIndex, col = 0) {
                        viewModel.triggerLibraryScan()
                        viewModel.autoDetectAndAssignEmulators()
                    }
                    WizardCompactActionChip(
                        focusKey = "wiz_emu_rescan_btn",
                        label = "Re-scan Players",
                        compactLabel = "Re-scan",
                        icon = Icons.Rounded.Refresh,
                        accent = accent,
                        isFocused = fScan,
                        isControllerMode = scope.isControllerMode,
                        compact = compactFooterChips,
                        onFocused = { scope.onSelectIndex(iScan) },
                        onClick = {
                            viewModel.onTouchInput()
                            scope.onSelectIndex(iScan)
                            viewModel.triggerLibraryScan()
                            viewModel.autoDetectAndAssignEmulators()
                        }
                    )
                    if (pageCount > 1) {
                        val (iPage, fPage) = scope.register("wiz_emu_next_page", row = bottomRowIndex, col = 1) {
                            page = (safePage + 1) % pageCount
                        }
                        WizardCompactActionChip(
                            focusKey = "wiz_emu_page_btn",
                            label = "More (${safePage + 1}/$pageCount)",
                            compactLabel = "More (${safePage + 1}/$pageCount)",
                            icon = Icons.Rounded.Tune,
                            accent = accent,
                            isFocused = fPage,
                            isControllerMode = scope.isControllerMode,
                            compact = compactFooterChips,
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
                    accent = ctaAccent,
                    shape = RoundedCornerShape(999.dp),
                    focusedScale = 1.05f,
                    onFocused = { scope.onSelectIndex(iNext) }
                ) {
                    WizardSmartContinuePill(
                        isEdited = isStepEdited,
                        buttonGlyph = glyphs.confirm,
                        accent = accent,
                        onClick = {
                            viewModel.onTouchInput()
                            scope.onSelectIndex(iNext)
                            viewModel.advanceWizardStep()
                        },
                        modifier = Modifier.testTag("wizard_step5_continue_button")
                    )
                }
            }
        }
    ) { stageHeight ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                InfinityPillBadge(
                    text = if (uiState.scanProgress.isScanning || uiState.isScanningEmulators) {
                        "FINDING GAMES & PLAYERS..."
                    } else {
                        "${detectedPlatforms.size} CONSOLES FOUND"
                    },
                    accent = accent,
                    filled = uiState.scanProgress.isScanning,
                    compact = true
                )
                Text(
                    text = "Press [${glyphs.confirm}] on any console to pick its game player",
                    style = MaterialTheme.typography.labelSmall.copy(lineHeight = 13.5.sp),
                    color = InfinityColors.TextSecondary,
                    modifier = Modifier.weight(1f)
                )
            }
            if (pageCount > 1) {
                InfinityPillBadge(
                    text = "Page ${safePage + 1}/$pageCount",
                    accent = accent,
                    compact = true,
                    monospace = true
                )
            }
        }

        if (detectedPlatforms.isEmpty()) {
            val emptyCardMinHeight = (stageHeight - 36.dp).coerceAtLeast(180.dp)
            InfinityCard(
                isHighlighted = false,
                accent = accent,
                cornerRadius = 14.dp,
                contentPadding = PaddingValues(if (compact) 18.dp else 28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = emptyCardMinHeight)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = (emptyCardMinHeight - 40.dp).coerceAtLeast(120.dp))
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SportsEsports,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(42.dp)
                        )
                        Text(
                            text = "No Games Found Yet",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary
                        )
                        Text(
                            text = "Add game files to your console folders anytime and Infinity FE will automatically match them with your installed game players.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InfinityColors.TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            val rows = visibleConsoles.chunked(cols)
            val rowCountForSizing = rows.size.coerceAtLeast(2)
            val emuCardMinHeight = ((stageHeight - 38.dp - sectionSpacing * rows.size) / rowCountForSizing)
                .coerceIn(if (compact) 64.dp else 82.dp, 142.dp)

            Column(verticalArrangement = Arrangement.spacedBy(sectionSpacing)) {
                rows.forEachIndexed { rIdx, pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(UiTokens.wizardRowSpacing(compactWidth)),
                        verticalAlignment = Alignment.Top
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
                            val platformColor = remember(pwc.platform.accentHex) {
                                Color(DynamicPaletteExtractor.parseColorArgb(pwc.platform.accentHex))
                            }
                            val isReady = assignedLabel != "Not Picked Yet"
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
                                accent = platformColor,
                                focusedScale = 1.02f,
                                containerColor = InfinityColors.semanticGlassTop(platformColor, 0.18f),
                                containerBottomColor = InfinityColors.semanticGlassBottom(platformColor, strength = 0.11f),
                                restingBorderColor = platformColor.copy(alpha = if (isReady) 0.50f else 0.30f),
                                bringIntoViewOnFocus = true,
                                onFocused = { scope.onSelectIndex(idx) },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = emuCardMinHeight)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = emuCardMinHeight)
                                        .focusProperties { canFocus = false }
                                        .clickable {
                                            viewModel.onTouchInput()
                                            scope.onSelectIndex(idx)
                                            viewModel.openWizardPlatformEditor(pwc.platform.id)
                                        }
                                        .padding(
                                            horizontal = UiTokens.wizardCardHorizontalPadding(compactWidth),
                                            vertical = UiTokens.wizardCardVerticalPadding(compact)
                                        ),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    InfinityPillBadge(
                                        text = pwc.platform.shortName,
                                        accent = platformColor,
                                        filled = true,
                                        compact = true,
                                        monospace = true
                                    )
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(start = 2.dp, end = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "${pwc.platform.displayName} (${pwc.gameCount})",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                lineHeight = if (compact) 15.sp else 16.5.sp
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = InfinityColors.TextPrimary
                                        )
                                        Text(
                                            text = assignedLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                lineHeight = if (compact) 13.5.sp else 14.5.sp
                                            ),
                                            color = if (assignedLabel == "Not Picked Yet") InfinityColors.Warning else InfinityColors.Success
                                        )
                                    }
                                    InfinityPillBadge(
                                        text = "${glyphs.confirm} Change",
                                        accent = if (focused) accent else InfinityColors.TextMuted,
                                        compact = true
                                    )
                                }
                            }
                        }
                        if (cols == 2 && pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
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
        autoTitle = "Auto-Pick",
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
        "Not Picked Yet"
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
    val accent = LocalAccentColor.current
    val options = remember(pwcPlatformId, uiState.customEmulators, uiState.installedPackages, uiState.emulatorScanResult) {
        buildGroupedEmulatorOptions(
            platformId = pwcPlatformId,
            customEmulators = uiState.customEmulators,
            installedPackages = uiState.installedPackages,
            platformDefaultId = null,
            autoTitle = "Auto-Pick (Best Match)",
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
        accent = accent,
        cornerRadius = 14.dp,
        contentPadding = PaddingValues(if (compact) 12.dp else 16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(UiTokens.wizardSectionSpacing(compact))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "$pwcDisplayName — Pick Game Player",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary
                    )
                    Text(
                        text = "Pick Auto-Pick, an installed player, or see all available options",
                        style = MaterialTheme.typography.labelSmall.copy(lineHeight = 13.5.sp),
                        color = InfinityColors.TextSecondary
                    )
                }
                InfinityPillBadge(
                    text = "QUICK PICK",
                    accent = accent,
                    compact = true
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 3.dp, vertical = 3.dp),
                verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 6.dp)
            ) {
                val (iAuto, fAuto) = scope.register("inline_emu_auto", row = 0, col = 0) {
                    onSelectEmulator(null)
                }
                InlineEmulatorChoiceRow(
                    focusKey = "wiz_inline_emu_auto",
                    title = "Auto-Pick (${options.resolvedAutoItem?.profile?.name ?: "Best Match"})",
                    subtitle = "Automatically uses the best built-in game player or app found on your device",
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
                        subtitle = if (item.isInstalled || item.isCoreDetectedOnDisk) "Ready to use on this device" else "Not installed yet",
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
                    label = "See All Players & Apps...",
                    compactLabel = "All Players...",
                    icon = Icons.Rounded.Tune,
                    accent = accent,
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
    val accent = LocalAccentColor.current
    val rowAccent = if (selected) InfinityColors.Success else accent
    ConsoleFocusItem(
        focusKey = focusKey,
        isSelected = isFocused,
        isControllerMode = isControllerMode,
        accent = rowAccent,
        focusedScale = 1.015f,
        containerColor = if (selected) InfinityColors.semanticGlassTop(InfinityColors.Success, 0.24f) else InfinityColors.GlassSurfaceTop,
        containerBottomColor = if (selected) InfinityColors.semanticGlassBottom(InfinityColors.Success, strength = 0.15f) else InfinityColors.GlassSurfaceBottom,
        restingBorderColor = if (selected) InfinityColors.Success.copy(alpha = 0.65f) else null,
        bringIntoViewOnFocus = true,
        onFocused = onFocused,
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .defaultMinSize(minHeight = if (compact) 42.dp else 46.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .focusProperties { canFocus = false }
                .clickable(onClick = onClick)
                .padding(
                    horizontal = UiTokens.wizardCardHorizontalPadding(compact),
                    vertical = UiTokens.wizardCardVerticalPadding(compact)
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        lineHeight = if (compact) 15.sp else 16.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        lineHeight = if (compact) 13.5.sp else 14.5.sp
                    ),
                    color = InfinityColors.TextMuted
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
    compactWidth: Boolean,
    compact: Boolean
) {
    val accent = LocalAccentColor.current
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
    val isStepEdited = (6 in wiz.editedSteps) || rommConnected || raConnected
    val sectionSpacing = UiTokens.wizardSectionSpacing(compact)
    val continueRowIndex = if (compactWidth) 2 else 1

    WizardStepScaffold(
        compact = compact,
        footer = {
            val (iNext, fNext) = scope.register("online_continue", row = continueRowIndex, col = 0) {
                viewModel.advanceWizardStep()
            }
            val ctaAccent = wizardSmartContinueAccent(isEdited = isStepEdited, stepAccent = accent)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ConsoleFocusItem(
                    focusKey = "wiz_online_next_btn",
                    isSelected = fNext,
                    isControllerMode = scope.isControllerMode,
                    accent = ctaAccent,
                    shape = RoundedCornerShape(999.dp),
                    focusedScale = 1.05f,
                    onFocused = { scope.onSelectIndex(iNext) }
                ) {
                    WizardSmartContinuePill(
                        isEdited = isStepEdited,
                        buttonGlyph = glyphs.confirm,
                        accent = accent,
                        onClick = {
                            viewModel.onTouchInput()
                            scope.onSelectIndex(iNext)
                            viewModel.advanceWizardStep()
                        },
                        modifier = Modifier.testTag("wizard_step6_continue_button")
                    )
                }
            }
        }
    ) { stageHeight ->
        val onlineCardMinHeight = if (compactWidth) {
            ((stageHeight - sectionSpacing) / 2f).coerceAtLeast(128.dp)
        } else {
            (stageHeight - 4.dp).coerceAtLeast(220.dp)
        }

        if (compactWidth) {
            val (iRomm, fRomm) = scope.register("online_romm", row = 0, col = 0) {
                viewModel.openWizardOnlineEditor("romm")
            }
            OnlineServiceWizardCard(
                focusKey = "wiz_online_romm",
                title = "RomM Server",
                description = if (rommConnected) {
                    "Connected to ${uiState.rommState.serverUrl}"
                } else {
                    "Browse your collections and download games directly from your home RomM server."
                },
                icon = Icons.Rounded.CloudQueue,
                accent = InfinityColors.CyberPurple,
                secondaryTint = InfinityColors.CyberIndigo,
                connected = rommConnected,
                actionLabel = if (rommConnected) "Manage" else "Set Up",
                glyphConfirm = glyphs.confirm,
                isFocused = fRomm,
                isControllerMode = scope.isControllerMode,
                compactWidth = true,
                compact = compact,
                minHeight = onlineCardMinHeight,
                onFocused = { scope.onSelectIndex(iRomm) },
                onClick = {
                    viewModel.onTouchInput()
                    scope.onSelectIndex(iRomm)
                    viewModel.openWizardOnlineEditor("romm")
                }
            )

            val (iRa, fRa) = scope.register("online_ra", row = 1, col = 0) {
                viewModel.openWizardOnlineEditor("ra")
            }
            OnlineServiceWizardCard(
                focusKey = "wiz_online_ra",
                title = "RetroAchievements",
                description = if (raConnected) {
                    "Signed in as ${uiState.raState.username}"
                } else {
                    "Track classic console achievements, completion badges, and games you want to play next."
                },
                icon = Icons.Rounded.EmojiEvents,
                accent = InfinityColors.TrophyGold,
                secondaryTint = InfinityColors.TrophyAmber,
                connected = raConnected,
                actionLabel = if (raConnected) "Manage" else "Set Up",
                glyphConfirm = glyphs.confirm,
                isFocused = fRa,
                isControllerMode = scope.isControllerMode,
                compactWidth = true,
                compact = compact,
                minHeight = onlineCardMinHeight,
                onFocused = { scope.onSelectIndex(iRa) },
                onClick = {
                    viewModel.onTouchInput()
                    scope.onSelectIndex(iRa)
                    viewModel.openWizardOnlineEditor("ra")
                }
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(UiTokens.wizardRowSpacing(false)),
                verticalAlignment = Alignment.Top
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
                        "Browse your collections and download games directly from your home RomM server."
                    },
                    icon = Icons.Rounded.CloudQueue,
                    accent = InfinityColors.CyberPurple,
                    secondaryTint = InfinityColors.CyberIndigo,
                    connected = rommConnected,
                    actionLabel = if (rommConnected) "Manage" else "Set Up",
                    glyphConfirm = glyphs.confirm,
                    isFocused = fRomm,
                    isControllerMode = scope.isControllerMode,
                    compactWidth = false,
                    compact = compact,
                    minHeight = onlineCardMinHeight,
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
                        "Track classic console achievements, completion badges, and games you want to play next."
                    },
                    icon = Icons.Rounded.EmojiEvents,
                    accent = InfinityColors.TrophyGold,
                    secondaryTint = InfinityColors.TrophyAmber,
                    connected = raConnected,
                    actionLabel = if (raConnected) "Manage" else "Set Up",
                    glyphConfirm = glyphs.confirm,
                    isFocused = fRa,
                    isControllerMode = scope.isControllerMode,
                    compactWidth = false,
                    compact = compact,
                    minHeight = onlineCardMinHeight,
                    onFocused = { scope.onSelectIndex(iRa) },
                    onClick = {
                        viewModel.onTouchInput()
                        scope.onSelectIndex(iRa)
                        viewModel.openWizardOnlineEditor("ra")
                    },
                    modifier = Modifier.weight(1f)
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
    secondaryTint: Color,
    connected: Boolean,
    actionLabel: String,
    glyphConfirm: String,
    isFocused: Boolean,
    isControllerMode: Boolean,
    compactWidth: Boolean,
    compact: Boolean,
    minHeight: Dp,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Keep Cyber Purple (RomM) and Trophy Gold (RetroAchievements) box colors even when signed in,
    // pairing them with the emerald-green CONNECTED badge.
    ConsoleFocusItem(
        focusKey = focusKey,
        isSelected = isFocused,
        isControllerMode = isControllerMode,
        accent = accent,
        focusedScale = 1.02f,
        containerColor = InfinityColors.semanticGlassTop(accent, 0.30f),
        containerBottomColor = InfinityColors.semanticGlassBottom(secondaryTint, strength = 0.22f),
        focusedContainerColor = InfinityColors.semanticGlassTop(accent, 0.40f),
        focusedContainerBottomColor = InfinityColors.semanticGlassBottom(secondaryTint, strength = 0.30f),
        restingBorderColor = accent.copy(alpha = 0.72f),
        restingSecondaryBorderColor = secondaryTint.copy(alpha = 0.54f),
        restingHaloAlpha = 0.14f,
        bringIntoViewOnFocus = true,
        onFocused = onFocused,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = minHeight)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = minHeight)
                .focusProperties { canFocus = false }
                .clickable(onClick = onClick)
                .padding(if (compact) 13.dp else 18.dp),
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
                    isFocused = true,
                    size = if (compact) 36.dp else 46.dp,
                    iconSize = if (compact) 18.dp else 23.dp
                )
                InfinityPillBadge(
                    text = if (connected) "CONNECTED" else "OPTIONAL",
                    accent = if (connected) InfinityColors.Success else accent,
                    filled = connected,
                    compact = true
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary
                )
                Text(
                    text = description,
                    style = (if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium).copy(
                        lineHeight = if (compact) 16.sp else 19.sp
                    ),
                    color = if (connected) Color(0xFFD1FAE5) else InfinityColors.TextSecondary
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
    val accent = InfinityColors.CyberPurple
    val secondaryTint = InfinityColors.CyberIndigo
    val activeTextEditId = uiState.coordinator.activeTextEditId
    val glyphStyle = uiState.settings.buttonGlyphStyle
    var url by remember { mutableStateOf(uiState.settings.rommServerUrl) }
    var username by remember { mutableStateOf(uiState.settings.rommUsername) }
    var password by remember { mutableStateOf(uiState.settings.rommPassword) }

    val runConnect: () -> Unit = {
        viewModel.connectRomm(url, RommAuthMode.CREDENTIALS, username, password, "")
    }

    InfinityCard(
        isHighlighted = true,
        accent = accent,
        cornerRadius = 14.dp,
        containerColor = InfinityColors.semanticGlassTop(accent, 0.28f),
        containerBottomColor = InfinityColors.semanticGlassBottom(secondaryTint, strength = 0.20f),
        restingBorderColor = accent.copy(alpha = 0.72f),
        restingSecondaryBorderColor = secondaryTint.copy(alpha = 0.52f),
        contentPadding = PaddingValues(if (compact) 10.dp else 14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(UiTokens.wizardSectionSpacing(compact))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InfinityIconBadge(
                        icon = Icons.Rounded.CloudQueue,
                        accent = accent,
                        isFocused = true,
                        size = 30.dp,
                        iconSize = 16.dp
                    )
                    Text(
                        text = "Connect RomM Server",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary
                    )
                }
                InfinityPillBadge(
                    text = if (uiState.rommState.isConnected) "CONNECTED" else "ROMM SERVER",
                    accent = if (uiState.rommState.isConnected) InfinityColors.Success else accent,
                    filled = uiState.rommState.isConnected,
                    compact = true
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val (iUrl, fUrl) = scope.register("wiz_romm_url", row = 0, col = 0) {
                    viewModel.beginTextEdit("wiz_romm_url")
                }
                ControllerTextFieldRow(
                    fieldId = "wiz_romm_url",
                    label = "Server Web Address",
                    value = url,
                    onValueChange = { url = it },
                    activeTextEditId = activeTextEditId,
                    onBeginEdit = { viewModel.beginTextEdit("wiz_romm_url") },
                    onEndEdit = { next -> viewModel.endTextEdit(next) },
                    isFocused = fUrl,
                    buttonGlyphStyle = glyphStyle,
                    placeholder = "http://192.168.1.100:8080",
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Uri,
                    nextFieldId = "wiz_romm_user",
                    accentOverride = accent,
                    bringIntoViewOnFocus = true,
                    onTouchInput = {
                        viewModel.onTouchInput()
                        scope.onSelectIndex(iUrl)
                    }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        onEndEdit = { next -> viewModel.endTextEdit(next) },
                        isFocused = fUser,
                        buttonGlyphStyle = glyphStyle,
                        placeholder = "Username",
                        nextFieldId = "wiz_romm_pass",
                        accentOverride = accent,
                        bringIntoViewOnFocus = true,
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
                        onEndEdit = { next -> viewModel.endTextEdit(next) },
                        isFocused = fPass,
                        buttonGlyphStyle = glyphStyle,
                        placeholder = "Password",
                        isPassword = true,
                        onDone = runConnect,
                        accentOverride = accent,
                        bringIntoViewOnFocus = true,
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
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val (iClose, fClose) = scope.register("wiz_romm_close", row = 2, col = 0) {
                    viewModel.openWizardOnlineEditor(null)
                }
                WizardCompactActionChip(
                    focusKey = "wiz_romm_close_btn",
                    label = "Back",
                    compactLabel = "Back",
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
                    runConnect()
                }
                InlineServiceConnectBar(
                    buttonLabel = "Connect",
                    status = uiState.rommState.toConnectionStatus(),
                    isFocused = fConn,
                    accent = accent,
                    onTouchInput = {
                        viewModel.onTouchInput()
                        scope.onSelectIndex(iConn)
                    },
                    onConnect = runConnect,
                    modifier = Modifier.weight(1f)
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
    val accent = InfinityColors.TrophyGold
    val secondaryTint = InfinityColors.TrophyAmber
    val activeTextEditId = uiState.coordinator.activeTextEditId
    val glyphStyle = uiState.settings.buttonGlyphStyle
    var username by remember { mutableStateOf(uiState.settings.raUsername) }
    var apiKey by remember { mutableStateOf(uiState.settings.raWebApiKey) }

    val runLogin: () -> Unit = {
        viewModel.loginRetroAchievements(username, apiKey)
    }

    InfinityCard(
        isHighlighted = true,
        accent = accent,
        cornerRadius = 14.dp,
        containerColor = InfinityColors.semanticGlassTop(accent, 0.28f),
        containerBottomColor = InfinityColors.semanticGlassBottom(secondaryTint, strength = 0.20f),
        restingBorderColor = accent.copy(alpha = 0.72f),
        restingSecondaryBorderColor = secondaryTint.copy(alpha = 0.52f),
        contentPadding = PaddingValues(if (compact) 10.dp else 14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(UiTokens.wizardSectionSpacing(compact))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InfinityIconBadge(
                        icon = Icons.Rounded.EmojiEvents,
                        accent = accent,
                        isFocused = true,
                        size = 30.dp,
                        iconSize = 16.dp
                    )
                    Text(
                        text = "Connect RetroAchievements",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary
                    )
                }
                InfinityPillBadge(
                    text = if (uiState.raState.isLoggedIn) "CONNECTED" else "TROPHIES",
                    accent = if (uiState.raState.isLoggedIn) InfinityColors.Success else accent,
                    filled = uiState.raState.isLoggedIn,
                    compact = true
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Find your personal web key on RetroAchievements.org → Settings → Keys.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InfinityColors.TextSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val (iUser, fUser) = scope.register("wiz_ra_user", row = 0, col = 0) {
                        viewModel.beginTextEdit("wiz_ra_user")
                    }
                    ControllerTextFieldRow(
                        fieldId = "wiz_ra_user",
                        label = "Username",
                        value = username,
                        onValueChange = { username = it },
                        activeTextEditId = activeTextEditId,
                        onBeginEdit = { viewModel.beginTextEdit("wiz_ra_user") },
                        onEndEdit = { next -> viewModel.endTextEdit(next) },
                        isFocused = fUser,
                        buttonGlyphStyle = glyphStyle,
                        placeholder = "RA username",
                        nextFieldId = "wiz_ra_key",
                        accentOverride = accent,
                        bringIntoViewOnFocus = true,
                        onTouchInput = {
                            viewModel.onTouchInput()
                            scope.onSelectIndex(iUser)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    val (iKey, fKey) = scope.register("wiz_ra_key", row = 0, col = 1) {
                        viewModel.beginTextEdit("wiz_ra_key")
                    }
                    ControllerTextFieldRow(
                        fieldId = "wiz_ra_key",
                        label = "Personal Web Key",
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        activeTextEditId = activeTextEditId,
                        onBeginEdit = { viewModel.beginTextEdit("wiz_ra_key") },
                        onEndEdit = { next -> viewModel.endTextEdit(next) },
                        isFocused = fKey,
                        buttonGlyphStyle = glyphStyle,
                        placeholder = "Paste web key",
                        isPassword = true,
                        onDone = runLogin,
                        accentOverride = accent,
                        bringIntoViewOnFocus = true,
                        onTouchInput = {
                            viewModel.onTouchInput()
                            scope.onSelectIndex(iKey)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val (iClose, fClose) = scope.register("wiz_ra_close", row = 1, col = 0) {
                    viewModel.openWizardOnlineEditor(null)
                }
                WizardCompactActionChip(
                    focusKey = "wiz_ra_close_btn",
                    label = "Back",
                    compactLabel = "Back",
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
                val (iSignIn, fSignIn) = scope.register("wiz_ra_login", row = 1, col = 1) {
                    runLogin()
                }
                InlineServiceConnectBar(
                    buttonLabel = "Connect",
                    status = uiState.raState.toConnectionStatus(),
                    isFocused = fSignIn,
                    accent = accent,
                    onTouchInput = {
                        viewModel.onTouchInput()
                        scope.onSelectIndex(iSignIn)
                    },
                    onConnect = runLogin,
                    modifier = Modifier.weight(1f)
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
    compactWidth: Boolean,
    compact: Boolean,
    glyphConfirm: String
) {
    val accent = LocalAccentColor.current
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
    val rowSpacing = UiTokens.wizardRowSpacing(compactWidth)
    val launchRowIndex = if (compactWidth) 6 else 3

    val displayDetail = buildString {
        append(if (settings.screenMode == ScreenMode.AUTO_DUAL) "Dual-Screen" else "Single-Screen")
        append(if (settings.autoHideBottomDock) " • Bottom Bar Auto-Hide" else " • Bottom Bar Always On")
        append(if (uiState.isDefaultHomeLauncher) " • Home" else "")
    }
    val permsDetail = "Folder Access: ${if (perms.allFilesAccess) "Allowed" else "Needed"} • ${perms.grantedCount}/${perms.totalCount} total"
    val storageDetail = "Games: $romDisplay • Art: $mediaDisplay"
    val onlineDetail = "$detectedCount console(s) ready • RomM: ${if (uiState.rommState.isConnected) "On" else "Off"} • RA: ${if (uiState.raState.isLoggedIn) "On" else "Off"}"

    WizardStepScaffold(
        compact = compact,
        footer = {
            val (iLaunch, fLaunch) = scope.register("sum_launch", row = launchRowIndex, col = 0) {
                viewModel.finishSetupWizard()
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tap any card above or press Back to review earlier steps",
                    style = MaterialTheme.typography.labelSmall.copy(lineHeight = 13.5.sp),
                    color = InfinityColors.TextMuted,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                ConsoleFocusItem(
                    focusKey = "wiz_launch_fe_btn",
                    isSelected = fLaunch,
                    isControllerMode = scope.isControllerMode,
                    accent = accent,
                    shape = RoundedCornerShape(999.dp),
                    focusedScale = 1.06f,
                    onFocused = { scope.onSelectIndex(iLaunch) }
                ) {
                    NeonGradientActionPill(
                        label = "Launch Infinity FE",
                        buttonGlyph = glyphConfirm,
                        leadingIcon = Icons.Rounded.RocketLaunch,
                        accent = accent,
                        onClick = {
                            viewModel.onTouchInput()
                            scope.onSelectIndex(iLaunch)
                            viewModel.finishSetupWizard()
                        }
                    )
                }
            }
        }
    ) { stageHeight ->
        val sectionSpacing = UiTokens.wizardSectionSpacing(compact)
        val usableHeight = (stageHeight - sectionSpacing * 2).coerceAtLeast(210.dp)
        val summaryTileMinHeight = if (compactWidth) {
            UiTokens.wizardOptionMinHeight(compact)
        } else {
            (usableHeight * 0.34f).coerceAtLeast(78.dp)
        }
        val toggleMinHeight = if (compactWidth) {
            UiTokens.wizardToggleMinHeight(compact)
        } else {
            (usableHeight * 0.32f).coerceAtLeast(74.dp)
        }

        val onlineAccent = if (uiState.raState.isLoggedIn && !uiState.rommState.isConnected) {
            InfinityColors.TrophyGold
        } else {
            InfinityColors.CyberPurple
        }
        if (compactWidth) {
            val (i0, f0) = scope.register("sum_display", row = 0, col = 0) { viewModel.setWizardStep(2) }
            SummaryCheckTile(
                focusKey = "wiz_sum_disp",
                title = "Display & Launcher",
                detail = displayDetail,
                accent = InfinityColors.WizardSky,
                isFocused = f0,
                isControllerMode = scope.isControllerMode,
                compactWidth = true,
                compact = compact,
                minHeight = summaryTileMinHeight,
                onFocused = { scope.onSelectIndex(i0) },
                onClick = {
                    viewModel.onTouchInput()
                    viewModel.setWizardStep(2)
                }
            )

            val (i1, f1) = scope.register("sum_perms", row = 1, col = 0) { viewModel.setWizardStep(3) }
            SummaryCheckTile(
                focusKey = "wiz_sum_perms",
                title = "Permissions",
                detail = permsDetail,
                accent = if (perms.allFilesAccess) InfinityColors.Success else InfinityColors.Warning,
                isFocused = f1,
                isControllerMode = scope.isControllerMode,
                compactWidth = true,
                compact = compact,
                minHeight = summaryTileMinHeight,
                onFocused = { scope.onSelectIndex(i1) },
                onClick = {
                    viewModel.onTouchInput()
                    viewModel.setWizardStep(3)
                }
            )

            val (i2, f2) = scope.register("sum_storage", row = 2, col = 0) { viewModel.setWizardStep(4) }
            SummaryCheckTile(
                focusKey = "wiz_sum_storage",
                title = "Storage Folders",
                detail = storageDetail,
                accent = InfinityColors.WizardTeal,
                isFocused = f2,
                isControllerMode = scope.isControllerMode,
                compactWidth = true,
                compact = compact,
                minHeight = summaryTileMinHeight,
                onFocused = { scope.onSelectIndex(i2) },
                onClick = {
                    viewModel.onTouchInput()
                    viewModel.setWizardStep(4)
                }
            )

            val (i3, f3) = scope.register("sum_online", row = 3, col = 0) { viewModel.setWizardStep(5) }
            SummaryCheckTile(
                focusKey = "wiz_sum_emu_online",
                title = "Systems & Services",
                detail = onlineDetail,
                accent = onlineAccent,
                isFocused = f3,
                isControllerMode = scope.isControllerMode,
                compactWidth = true,
                compact = compact,
                minHeight = summaryTileMinHeight,
                onFocused = { scope.onSelectIndex(i3) },
                onClick = {
                    viewModel.onTouchInput()
                    viewModel.setWizardStep(5)
                }
            )

            val (iScan, fScan) = scope.register("sum_scan_toggle", row = 4, col = 0) {
                viewModel.setWizardScanAndScrapeOnLaunch(!wiz.scanAndScrapeOnLaunch)
            }
            WizardCompactToggleCard(
                focusKey = "wiz_sum_scan",
                title = "Find Games & Cover Art on Start",
                subtitle = "Scans your folders and downloads missing box art automatically",
                icon = Icons.Rounded.Refresh,
                checked = wiz.scanAndScrapeOnLaunch,
                isFocused = fScan,
                isControllerMode = scope.isControllerMode,
                accent = InfinityColors.NeonCyan,
                compact = compact,
                minHeight = toggleMinHeight,
                onFocused = { scope.onSelectIndex(iScan) },
                onToggle = {
                    viewModel.onTouchInput()
                    scope.onSelectIndex(iScan)
                    viewModel.setWizardScanAndScrapeOnLaunch(!wiz.scanAndScrapeOnLaunch)
                }
            )

            val (iBackup, fBackup) = scope.register("sum_backup_toggle", row = 5, col = 0) {
                viewModel.setWizardSaveConfigBackupOnLaunch(!wiz.saveConfigBackupOnLaunch)
                viewModel.saveConfigBackupToDefaultFolderNow()
            }
            WizardCompactToggleCard(
                focusKey = "wiz_sum_backup",
                title = "Save Settings Backup to Config Folder",
                subtitle = wiz.lastBackupSavedMessage ?: "Saves a portable settings backup safely",
                icon = Icons.Rounded.Backup,
                checked = wiz.saveConfigBackupOnLaunch,
                isFocused = fBackup,
                isControllerMode = scope.isControllerMode,
                accent = InfinityColors.Success,
                compact = compact,
                minHeight = toggleMinHeight,
                onFocused = { scope.onSelectIndex(iBackup) },
                onToggle = {
                    viewModel.onTouchInput()
                    scope.onSelectIndex(iBackup)
                    viewModel.setWizardSaveConfigBackupOnLaunch(!wiz.saveConfigBackupOnLaunch)
                    viewModel.saveConfigBackupToDefaultFolderNow()
                }
            )
        } else {
            // 2x2 Summary Checklist Cards (clickable to jump back and tweak)
            Column(verticalArrangement = Arrangement.spacedBy(sectionSpacing)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(rowSpacing),
                    verticalAlignment = Alignment.Top
                ) {
                    val (i0, f0) = scope.register("sum_display", row = 0, col = 0) { viewModel.setWizardStep(2) }
                    SummaryCheckTile(
                        focusKey = "wiz_sum_disp",
                        title = "Display & Launcher",
                        detail = displayDetail,
                        accent = InfinityColors.WizardSky,
                        isFocused = f0,
                        isControllerMode = scope.isControllerMode,
                        compactWidth = false,
                        compact = compact,
                        minHeight = summaryTileMinHeight,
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
                        detail = permsDetail,
                        accent = if (perms.allFilesAccess) InfinityColors.Success else InfinityColors.Warning,
                        isFocused = f1,
                        isControllerMode = scope.isControllerMode,
                        compactWidth = false,
                        compact = compact,
                        minHeight = summaryTileMinHeight,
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
                    horizontalArrangement = Arrangement.spacedBy(rowSpacing),
                    verticalAlignment = Alignment.Top
                ) {
                    val (i2, f2) = scope.register("sum_storage", row = 1, col = 0) { viewModel.setWizardStep(4) }
                    SummaryCheckTile(
                        focusKey = "wiz_sum_storage",
                        title = "Storage Folders",
                        detail = storageDetail,
                        accent = InfinityColors.WizardTeal,
                        isFocused = f2,
                        isControllerMode = scope.isControllerMode,
                        compactWidth = false,
                        compact = compact,
                        minHeight = summaryTileMinHeight,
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
                        detail = onlineDetail,
                        accent = onlineAccent,
                        isFocused = f3,
                        isControllerMode = scope.isControllerMode,
                        compactWidth = false,
                        compact = compact,
                        minHeight = summaryTileMinHeight,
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
                horizontalArrangement = Arrangement.spacedBy(rowSpacing),
                verticalAlignment = Alignment.Top
            ) {
                val (iScan, fScan) = scope.register("sum_scan_toggle", row = 2, col = 0) {
                    viewModel.setWizardScanAndScrapeOnLaunch(!wiz.scanAndScrapeOnLaunch)
                }
                WizardCompactToggleCard(
                    focusKey = "wiz_sum_scan",
                    title = "Find Games & Cover Art on Start",
                    subtitle = "Scans your folders and downloads missing box art automatically",
                    icon = Icons.Rounded.Refresh,
                    checked = wiz.scanAndScrapeOnLaunch,
                    isFocused = fScan,
                    isControllerMode = scope.isControllerMode,
                    accent = InfinityColors.NeonCyan,
                    compact = compact,
                    minHeight = toggleMinHeight,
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
                    title = "Save Settings Backup to Config Folder",
                    subtitle = wiz.lastBackupSavedMessage ?: "Saves a portable settings backup safely",
                    icon = Icons.Rounded.Backup,
                    checked = wiz.saveConfigBackupOnLaunch,
                    isFocused = fBackup,
                    isControllerMode = scope.isControllerMode,
                    accent = InfinityColors.Success,
                    compact = compact,
                    minHeight = toggleMinHeight,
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
    compactWidth: Boolean,
    compact: Boolean,
    minHeight: Dp = UiTokens.wizardOptionMinHeight(compact),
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
        containerColor = InfinityColors.semanticGlassTop(accent, 0.20f),
        containerBottomColor = InfinityColors.semanticGlassBottom(accent, strength = 0.12f),
        restingBorderColor = accent.copy(alpha = 0.52f),
        bringIntoViewOnFocus = true,
        onFocused = onFocused,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = minHeight)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = minHeight)
                .focusProperties { canFocus = false }
                .clickable(onClick = onClick)
                .padding(
                    horizontal = UiTokens.wizardCardHorizontalPadding(compactWidth),
                    vertical = UiTokens.wizardCardVerticalPadding(compact)
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            InfinityIconBadge(
                icon = Icons.Rounded.CheckCircle,
                accent = accent,
                isFocused = true,
                size = if (compact) 28.dp else 34.dp,
                iconSize = if (compact) 14.dp else 17.dp
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 2.dp, end = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        lineHeight = if (compact) 15.sp else 16.5.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelSmall.copy(
                        lineHeight = if (compact) 13.5.sp else 14.5.sp
                    ),
                    color = InfinityColors.TextSecondary
                )
            }
        }
    }
}
