package com.infinityfe.app.ui.screens

import android.provider.DocumentsContract
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infinityfe.app.R
import com.infinityfe.app.audio.InfinityAudioBridge
import com.infinityfe.app.audio.UiSoundKind
import com.infinityfe.app.data.db.PlatformWithCount
import com.infinityfe.app.data.prefs.RommAuthMode
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.display.EsdeFolderTarget
import com.infinityfe.app.emulator.buildGroupedEmulatorOptions
import com.infinityfe.app.emulator.formatReadableStoragePath
import com.infinityfe.app.ui.ActivityCallbacks
import com.infinityfe.app.ui.components.ControllerTextFieldRow
import com.infinityfe.app.ui.components.FramelessHairlineDivider
import com.infinityfe.app.ui.components.FramelessVerticalHairline
import com.infinityfe.app.ui.components.InfinityBrandMark
import com.infinityfe.app.ui.components.InlineServiceConnectBar
import com.infinityfe.app.ui.components.StorageHealthLevel
import com.infinityfe.app.ui.components.StorageVolumeInfo
import com.infinityfe.app.ui.components.StudioVignetteIllustration
import com.infinityfe.app.ui.components.readAllStorageVolumes
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalButtonGlyphGeneration
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.theme.LocalSwapConfirmBackButtons
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import com.infinityfe.app.ui.viewmodel.InfinityViewModel
import com.infinityfe.app.ui.viewmodel.toConnectionStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

private val WizardStepCyan = Color(0xFF00E5FF)
private val WizardStepMint = Color(0xFF34D399)
private val WizardStepViolet = Color(0xFFA855F7)
private val WizardStepGold = Color(0xFFF5B82E)
private val WizardStepTeal = Color(0xFF14B8A6)

// =================================================================================================
// STEP 4 — GAME FOLDERS (Cyan-to-Mint Storage Meters + Flush Hairline Pickers + ES-DE Toggle)
// =================================================================================================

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
    val glyphs = buttonGlyphsFor(
        generation = LocalButtonGlyphGeneration.current,
        swapConfirmBack = LocalSwapConfirmBackButtons.current
    )
    val settings = uiState.settings
    val wiz = uiState.coordinator.setupWizard

    var storageVolumes by remember { mutableStateOf<List<StorageVolumeInfo>>(emptyList()) }
    LaunchedEffect(
        settings.romRootPath,
        settings.secondaryRomRootPath,
        settings.romRootTreeUri,
        settings.secondaryRomRootTreeUri
    ) {
        storageVolumes = withContext(Dispatchers.IO) {
            readAllStorageVolumes(
                context = context,
                romRootPath = settings.romRootPath,
                romRootTreeUri = settings.romRootTreeUri,
                secondaryRomRootPath = settings.secondaryRomRootPath,
                secondaryRomRootTreeUri = settings.secondaryRomRootTreeUri
            )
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
            "Internal Storage / Infinity Launcher / ROMs"
        )
    }
    val secondaryRomDisplay = remember(settings.secondaryRomRootPath, settings.secondaryRomRootTreeUri) {
        if (settings.hasSecondaryRomRoot) {
            formatReadableStoragePath(
                settings.secondaryRomRootPath,
                settings.secondaryRomRootTreeUri,
                "Secondary Games Folder"
            )
        } else {
            "Not set — optional (great for SD card libraries)"
        }
    }
    val mediaDisplay = remember(settings.mediaRootPath, settings.mediaRootTreeUri) {
        formatReadableStoragePath(
            settings.mediaRootPath ?: InfinityViewModel.DEFAULT_MEDIA_ROOT_PATH,
            settings.mediaRootTreeUri,
            "Internal Storage / Infinity Launcher / Media"
        )
    }

    val isDefaultRom = settings.romRootTreeUri.isNullOrBlank() &&
        (settings.romRootPath.isNullOrBlank() || settings.romRootPath == InfinityViewModel.DEFAULT_ROM_ROOT_PATH)
    val isDefaultMedia = settings.mediaRootTreeUri.isNullOrBlank() &&
        (settings.mediaRootPath.isNullOrBlank() || settings.mediaRootPath == InfinityViewModel.DEFAULT_MEDIA_ROOT_PATH)

    val isStepEdited = 4 in wiz.editedSteps
    val showTargetPicker = wiz.createConsoleSubfolders && settings.hasSecondaryRomRoot
    val continueRowIndex = if (showTargetPicker) 5 else 4

    WizardStepScaffold(
        compact = compact,
        scrollable = showTargetPicker,
        footer = {
            val (idxNext, focusNext) = scope.register("wiz_storage_next", row = continueRowIndex, col = 0) {
                viewModel.advanceWizardStep()
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (wiz.createConsoleSubfolders) {
                        "ES-DE standard console folders will be created safely on Launch"
                    } else {
                        "Turn on console folders above if you want standard ES-DE folders auto-created"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (wiz.createConsoleSubfolders) WizardStepMint else InfinityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                )
                WizardSmartContinuePill(
                    isEdited = isStepEdited,
                    buttonGlyph = glyphs.confirm,
                    startGlyph = glyphs.start,
                    isFocused = focusNext,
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
    ) {
        // Live Storage Meters: full-width cyan-to-mint slim bars over monospace stats
        if (storageVolumes.isNotEmpty()) {
            WizardStorageCapacityStrip(
                volumes = storageVolumes.take(2),
                compact = compact,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wizard_storage_capacity_dashboard")
            )
            FramelessHairlineDivider(accent = accent, alpha = 0.10f)
        }

        // Row 0: Primary ROMs Folder (Default + Pick Folder inline actions)
        WizardStoragePickerRow(
            title = "Primary Games Folder",
            pathLabel = romDisplay,
            statusLabel = if (isDefaultRom) "DEFAULT" else "CUSTOM",
            icon = Icons.Rounded.FolderOpen,
            rowAccent = WizardStepTeal,
            isDefaultSelected = isDefaultRom,
            row = 0,
            keyPrefix = "wiz_rom",
            scope = scope,
            compact = compact,
            onTouchInput = viewModel::onTouchInput,
            onSelectDefault = { viewModel.resetWizardStoragePath(isRom = true) },
            onPickFolder = { callbacks.onPickRomRootTree() }
        )

        // Row 1: Optional 2nd Games Folder (Pick Folder + optional Clear)
        WizardSecondaryStorageRow(
            pathLabel = secondaryRomDisplay,
            hasSecondary = settings.hasSecondaryRomRoot,
            row = 1,
            scope = scope,
            compact = compact,
            onTouchInput = viewModel::onTouchInput,
            onPick = { callbacks.onPickSecondaryRomRootForVolume(sdUri ?: internalUri) },
            onClear = { viewModel.clearSecondaryRomRoot() }
        )

        // Row 2: Scraped Media Folder (Default + Pick Folder inline actions)
        WizardStoragePickerRow(
            title = "Scraped Media Folder",
            pathLabel = mediaDisplay,
            statusLabel = if (isDefaultMedia) "DEFAULT" else "CUSTOM",
            icon = Icons.Rounded.PhotoLibrary,
            rowAccent = InfinityColors.WizardRose,
            isDefaultSelected = isDefaultMedia,
            row = 2,
            keyPrefix = "wiz_media",
            scope = scope,
            compact = compact,
            onTouchInput = viewModel::onTouchInput,
            onSelectDefault = { viewModel.resetWizardStoragePath(isRom = false) },
            onPickFolder = { callbacks.onPickMediaRootTree() }
        )

        // Row 3: Borderless ES-DE Console Subfolders Toggle
        val (idxSubfolders, focusSubfolders) = scope.register("wiz_subfolders", row = 3, col = 0) {
            viewModel.setWizardCreateConsoleSubfolders(!wiz.createConsoleSubfolders)
        }
        WizardFramelessRow(
            focusKey = "wiz_subfolders_toggle",
            isFocused = focusSubfolders,
            isControllerMode = scope.isControllerMode,
            accent = WizardStepMint,
            statusBarColor = if (wiz.createConsoleSubfolders) WizardStepMint else null,
            isHighlighted = wiz.createConsoleSubfolders,
            minHeight = if (compact) 42.dp else 46.dp,
            drawBottomHairline = !showTargetPicker,
            onFocused = { scope.onSelectIndex(idxSubfolders) },
            onClick = {
                viewModel.onTouchInput()
                scope.onSelectIndex(idxSubfolders)
                viewModel.setWizardCreateConsoleSubfolders(!wiz.createConsoleSubfolders)
            },
            modifier = Modifier.testTag("wizard_create_esde_folders_toggle")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CreateNewFolder,
                    contentDescription = null,
                    tint = if (wiz.createConsoleSubfolders) WizardStepMint else InfinityColors.TextMuted,
                    modifier = Modifier.size(19.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = "Make Folders for Each Console",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = InfinityDisplayFont,
                            fontSize = if (compact) 11.5.sp else 12.5.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (wiz.createConsoleSubfolders) {
                            "Creates standard ES-DE folders (snes, gba, gc, ps2, psp & more) safely on Launch"
                        } else {
                            "Off by default — turn on to auto-create standard ES-DE console folders"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = if (compact) 10.5.sp else 11.5.sp),
                        color = InfinityColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Switch(
                    checked = wiz.createConsoleSubfolders,
                    onCheckedChange = null,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = WizardStepMint,
                        uncheckedThumbColor = InfinityColors.TextSecondary,
                        uncheckedTrackColor = InfinityColors.ObsidianElevated
                    )
                )
            }
        }

        // Row 4 (conditional): Inline destination selector (Folder 1 / Folder 2 / Both)
        if (showTargetPicker) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 34.dp, end = 12.dp, top = 2.dp, bottom = 6.dp)
                    .testTag("wizard_esde_target_selector"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compactWidth) 8.dp else 12.dp)
            ) {
                Text(
                    text = "DESTINATION",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityMonoFont,
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp
                    ),
                    color = InfinityColors.TextMuted
                )
                EsdeFolderTarget.entries.forEachIndexed { colIdx, target ->
                    val isSelected = wiz.esdeFolderTarget == target
                    val (iTarget, fTarget) = scope.register("wiz_esde_target_${target.name}", row = 4, col = colIdx) {
                        viewModel.setWizardEsdeFolderTarget(target)
                    }
                    WizardInlineActionText(
                        focusKey = "wiz_esde_target_btn_${target.name}",
                        label = target.label,
                        accent = WizardStepMint,
                        isSelected = isSelected,
                        isFocused = fTarget,
                        isControllerMode = scope.isControllerMode,
                        onFocused = { scope.onSelectIndex(iTarget) },
                        onClick = {
                            viewModel.onTouchInput()
                            scope.onSelectIndex(iTarget)
                            viewModel.setWizardEsdeFolderTarget(target)
                        },
                        modifier = Modifier.testTag("wizard_esde_target_${target.name.lowercase(Locale.US)}")
                    )
                }
            }
            FramelessHairlineDivider(alpha = 0.08f)
        }
    }
}

@Composable
private fun WizardStorageCapacityStrip(
    volumes: List<StorageVolumeInfo>,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(IntrinsicSize.Min)
            .padding(horizontal = 4.dp, vertical = if (compact) 2.dp else 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        volumes.forEachIndexed { idx, vol ->
            if (idx > 0) {
                FramelessVerticalHairline(
                    alpha = 0.10f,
                    modifier = Modifier
                        .padding(horizontal = 14.dp, vertical = 1.dp)
                        .fillMaxHeight()
                )
            }
            val startColor = when (vol.healthLevel) {
                StorageHealthLevel.CRITICAL -> InfinityColors.Danger
                StorageHealthLevel.WARNING -> InfinityColors.Warning
                StorageHealthLevel.NORMAL -> WizardStepCyan
            }
            val endColor = when (vol.healthLevel) {
                StorageHealthLevel.CRITICAL -> Color(0xFFFB7185)
                StorageHealthLevel.WARNING -> WizardStepGold
                StorageHealthLevel.NORMAL -> WizardStepMint
            }
            val freeGb = formatWizardGigabytes(vol.freeBytes)
            val totalGb = formatWizardGigabytes(vol.totalBytes)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                ThinGlowingProgressBar(
                    fraction = vol.usedFraction.coerceIn(0.03f, 1f),
                    startColor = startColor,
                    endColor = endColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (vol.isRemovable) Icons.Rounded.SdStorage else Icons.Rounded.Storage,
                            contentDescription = null,
                            tint = startColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = vol.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = InfinityMonoFont,
                                fontSize = 10.sp,
                                letterSpacing = 0.7.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "$freeGb FREE / $totalGb",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InfinityMonoFont,
                            fontSize = 10.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = InfinityColors.TextSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun formatWizardGigabytes(bytes: Long): String {
    if (bytes <= 0L) return "0 GB"
    val gb = bytes / (1024.0 * 1024.0 * 1024.0)
    return if (gb >= 100.0) {
        String.format(Locale.US, "%.0f GB", gb)
    } else {
        String.format(Locale.US, "%.1f GB", gb)
    }
}

@Composable
private fun WizardStoragePickerRow(
    title: String,
    pathLabel: String,
    statusLabel: String,
    icon: ImageVector,
    rowAccent: Color,
    isDefaultSelected: Boolean,
    row: Int,
    keyPrefix: String,
    scope: WizardFocusScope,
    compact: Boolean,
    onTouchInput: () -> Unit,
    onSelectDefault: () -> Unit,
    onPickFolder: () -> Unit
) {
    val (iDefault, fDefault) = scope.register("${keyPrefix}_default", row = row, col = 0, action = onSelectDefault)
    val (iPick, fPick) = scope.register("${keyPrefix}_pick", row = row, col = 1, action = onPickFolder)
    val rowHighlighted = (scope.isControllerMode && (fDefault || fPick))

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (compact) 42.dp else 46.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(
                    if (rowHighlighted) {
                        lerp(InfinityColors.GlassSurfaceFocusedTop, rowAccent, 0.12f).copy(alpha = 0.56f)
                    } else Color.Transparent
                )
                .padding(start = 2.dp, end = 8.dp, top = 3.dp, bottom = 3.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(if (rowHighlighted) 28.dp else 18.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(rowAccent.copy(alpha = if (rowHighlighted) 1f else 0.65f))
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = rowAccent,
                modifier = Modifier.size(19.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = InfinityDisplayFont,
                            fontSize = if (compact) 11.5.sp else 12.5.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InfinityMonoFont,
                            fontSize = 9.5.sp,
                            letterSpacing = 0.7.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = rowAccent
                    )
                }
                Text(
                    text = pathLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityMonoFont,
                        fontSize = if (compact) 10.sp else 10.5.sp
                    ),
                    color = InfinityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("${keyPrefix}_resolved_path")
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                WizardInlineActionText(
                    focusKey = "${keyPrefix}_default_btn",
                    label = "Default",
                    icon = if (isDefaultSelected) Icons.Rounded.CheckCircle else Icons.Rounded.Restore,
                    accent = rowAccent,
                    isSelected = isDefaultSelected,
                    isFocused = fDefault,
                    isControllerMode = scope.isControllerMode,
                    onFocused = { scope.onSelectIndex(iDefault) },
                    onClick = {
                        onTouchInput()
                        scope.onSelectIndex(iDefault)
                        onSelectDefault()
                    },
                    modifier = Modifier.testTag("${keyPrefix}_default_button")
                )
                WizardInlineActionText(
                    focusKey = "${keyPrefix}_pick_btn",
                    label = "Pick Folder",
                    icon = if (!isDefaultSelected) Icons.Rounded.CheckCircle else Icons.Rounded.FolderOpen,
                    accent = rowAccent,
                    isSelected = !isDefaultSelected,
                    isFocused = fPick,
                    isControllerMode = scope.isControllerMode,
                    onFocused = { scope.onSelectIndex(iPick) },
                    onClick = {
                        onTouchInput()
                        scope.onSelectIndex(iPick)
                        onPickFolder()
                    },
                    modifier = Modifier.testTag("${keyPrefix}_pick_folder_button")
                )
            }
        }
        FramelessHairlineDivider(alpha = 0.08f)
    }
}

@Composable
private fun WizardSecondaryStorageRow(
    pathLabel: String,
    hasSecondary: Boolean,
    row: Int,
    scope: WizardFocusScope,
    compact: Boolean,
    onTouchInput: () -> Unit,
    onPick: () -> Unit,
    onClear: () -> Unit
) {
    val rowAccent = if (hasSecondary) WizardStepMint else WizardStepCyan
    val (iPick, fPick) = scope.register("wiz_rom2_pick", row = row, col = 0, action = onPick)
    val clearPair = if (hasSecondary) {
        scope.register("wiz_rom2_clear", row = row, col = 1, action = onClear)
    } else null
    val rowHighlighted = scope.isControllerMode && (fPick || (clearPair?.second == true))

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wizard_secondary_rom_card")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (compact) 42.dp else 46.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(
                    if (rowHighlighted) {
                        lerp(InfinityColors.GlassSurfaceFocusedTop, rowAccent, 0.12f).copy(alpha = 0.56f)
                    } else Color.Transparent
                )
                .padding(start = 2.dp, end = 8.dp, top = 3.dp, bottom = 3.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(if (rowHighlighted) 28.dp else if (hasSecondary) 18.dp else 12.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(rowAccent.copy(alpha = if (rowHighlighted || hasSecondary) 0.92f else 0.36f))
            )
            Icon(
                imageVector = Icons.Rounded.SdStorage,
                contentDescription = null,
                tint = rowAccent,
                modifier = Modifier.size(19.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Optional 2nd Games Folder",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = InfinityDisplayFont,
                            fontSize = if (compact) 11.5.sp else 12.5.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (hasSecondary) "ACTIVE" else "OPTIONAL",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InfinityMonoFont,
                            fontSize = 9.5.sp,
                            letterSpacing = 0.7.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = if (hasSecondary) WizardStepMint else InfinityColors.TextMuted
                    )
                }
                Text(
                    text = pathLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = if (hasSecondary) InfinityMonoFont else MaterialTheme.typography.bodySmall.fontFamily,
                        fontSize = if (compact) 10.sp else 10.5.sp
                    ),
                    color = if (hasSecondary) rowAccent else InfinityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                WizardInlineActionText(
                    focusKey = "wiz_rom2_pick_btn",
                    label = "Pick Folder",
                    icon = if (hasSecondary) Icons.Rounded.CheckCircle else Icons.Rounded.SdStorage,
                    accent = rowAccent,
                    isSelected = hasSecondary,
                    isFocused = fPick,
                    isControllerMode = scope.isControllerMode,
                    onFocused = { scope.onSelectIndex(iPick) },
                    onClick = {
                        onTouchInput()
                        scope.onSelectIndex(iPick)
                        onPick()
                    },
                    modifier = Modifier.testTag("wizard_secondary_rom_pick_button")
                )
                if (clearPair != null) {
                    WizardInlineActionText(
                        focusKey = "wiz_rom2_clear_btn",
                        label = "Clear",
                        icon = Icons.Rounded.Close,
                        accent = InfinityColors.Warning,
                        isSelected = false,
                        isFocused = clearPair.second,
                        isControllerMode = scope.isControllerMode,
                        onFocused = { scope.onSelectIndex(clearPair.first) },
                        onClick = {
                            onTouchInput()
                            scope.onSelectIndex(clearPair.first)
                            onClear()
                        },
                        modifier = Modifier.testTag("wizard_secondary_rom_clear_button")
                    )
                }
            }
        }
        FramelessHairlineDivider(alpha = 0.08f)
    }
}

@Composable
internal fun WizardInlineActionText(
    focusKey: String,
    label: String,
    accent: Color,
    isSelected: Boolean,
    isFocused: Boolean,
    isControllerMode: Boolean,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember(focusKey) { FocusRequester() }
    LaunchedEffect(isFocused, isControllerMode) {
        if (isControllerMode && isFocused) {
            withFrameNanos { }
            runCatching { focusRequester.requestFocus() }
        }
    }
    val activeFocus = isControllerMode && isFocused
    val bgColor by animateColorAsState(
        targetValue = when {
            activeFocus -> lerp(InfinityColors.GlassSurfaceFocusedTop, accent, 0.28f).copy(alpha = 0.88f)
            isSelected -> accent.copy(alpha = 0.14f)
            else -> Color.White.copy(alpha = 0.04f)
        },
        animationSpec = ConsoleMotion.MicroColorSpec,
        label = "wizardInlineActionBg"
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .heightIn(min = 34.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .drawBehind {
                if (activeFocus || isSelected) {
                    val h = if (activeFocus) 2.dp.toPx() else 1.2.dp.toPx()
                    drawRect(
                        color = accent.copy(alpha = if (activeFocus) 0.95f else 0.55f),
                        topLeft = Offset(0f, size.height - h),
                        size = Size(size.width, h)
                    )
                }
            }
            .focusRequester(focusRequester)
            .onFocusChanged { if (it.isFocused && !isFocused && isControllerMode) onFocused() }
            .focusable()
            .clickable {
                InfinityAudioBridge.playUiSound(UiSoundKind.CONFIRM)
                onClick()
            }
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (activeFocus || isSelected) accent else InfinityColors.TextSecondary,
                modifier = Modifier.size(13.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = InfinityMonoFont,
                fontSize = 10.5.sp
            ),
            fontWeight = if (activeFocus || isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (activeFocus || isSelected) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
            maxLines = 1,
            softWrap = false
        )
    }
}

// =================================================================================================
// STEP 5 — GAME PLAYERS (Top Hairline Auto-Assign Strip + Flush Single-Column Console Rows)
// =================================================================================================

@Composable
internal fun WizardEmulatorsStep(
    scope: WizardFocusScope,
    uiState: InfinityUiState,
    viewModel: InfinityViewModel,
    compactWidth: Boolean,
    compact: Boolean
) {
    val accent = LocalAccentColor.current
    val glyphs = buttonGlyphsFor(
        generation = LocalButtonGlyphGeneration.current,
        swapConfirmBack = LocalSwapConfirmBackButtons.current
    )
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

    val isStepEdited = 5 in wiz.editedSteps
    val continueRowIndex = detectedPlatforms.size + 1

    WizardStepScaffold(
        compact = compact,
        scrollable = detectedPlatforms.size > 4 || compact,
        footer = {
            val (iNext, fNext) = scope.register("wiz_emu_continue", row = continueRowIndex, col = 0) {
                viewModel.advanceWizardStep()
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (detectedPlatforms.isEmpty()) {
                        "No consoles scanned yet — emulators will auto-assign as soon as you add ROMs"
                    } else {
                        "${detectedPlatforms.size} consoles detected · Press [${glyphs.confirm}] on any console to pick its emulator"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = InfinityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                )
                WizardSmartContinuePill(
                    isEdited = isStepEdited,
                    buttonGlyph = glyphs.confirm,
                    startGlyph = glyphs.start,
                    isFocused = fNext,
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
    ) {
        // Top hairline Auto-Assign Emulators action strip (row = 0)
        val (iAutoAssign, fAutoAssign) = scope.register("wiz_emu_auto_assign", row = 0, col = 0) {
            viewModel.markWizardStepEdited(5)
            viewModel.autoDetectAndAssignEmulators()
        }
        WizardFramelessRow(
            focusKey = "wiz_emu_auto_assign_btn",
            isFocused = fAutoAssign,
            isControllerMode = scope.isControllerMode,
            accent = accent,
            statusBarColor = accent,
            isHighlighted = true,
            minHeight = if (compact) 48.dp else 54.dp,
            onFocused = { scope.onSelectIndex(iAutoAssign) },
            onClick = {
                viewModel.onTouchInput()
                scope.onSelectIndex(iAutoAssign)
                viewModel.markWizardStepEdited(5)
                viewModel.autoDetectAndAssignEmulators()
            },
            modifier = Modifier.testTag("wizard_step5_auto_assign_button")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(19.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Auto-Assign Emulators",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = InfinityDisplayFont,
                            fontSize = if (compact) 11.5.sp else 12.8.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1
                    )
                    Text(
                        text = "Match installed standalone apps & RetroArch cores to your consoles",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = InfinityColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "${glyphs.confirm} RUN SCAN",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityMonoFont,
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
        }

        if (detectedPlatforms.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 24.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SportsEsports,
                        contentDescription = null,
                        tint = accent.copy(alpha = 0.72f),
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = "READY FOR YOUR GAMES",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = InfinityDisplayFont,
                            letterSpacing = 0.9.sp
                        ),
                        color = InfinityColors.TextPrimary
                    )
                    Text(
                        text = "Once games are added to your folder, each console appears here and can be customized anytime in Settings → Emulators.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InfinityColors.TextSecondary,
                        modifier = Modifier.padding(horizontal = if (compactWidth) 16.dp else 48.dp)
                    )
                }
            }
        } else {
            detectedPlatforms.forEachIndexed { idx, pwc ->
                val assignedLabel = remember(pwc, uiState.customEmulators, uiState.installedPackages, uiState.emulatorScanResult) {
                    resolveWizardPlatformEmulatorLabel(pwc, uiState)
                }
                val platformAccent = remember(pwc.platform.accentHex, accent) {
                    DynamicPaletteExtractor.parseColorSafe(pwc.platform.accentHex, accent)
                }
                val (iPlat, fPlat) = scope.register("wiz_plat_${pwc.platform.id}", row = idx + 1, col = 0) {
                    viewModel.openWizardPlatformEditor(pwc.platform.id)
                }
                WizardFramelessRow(
                    focusKey = "wiz_plat_row_${pwc.platform.id}",
                    isFocused = fPlat,
                    isControllerMode = scope.isControllerMode,
                    accent = platformAccent,
                    statusBarColor = platformAccent,
                    minHeight = if (compact) 48.dp else 54.dp,
                    onFocused = { scope.onSelectIndex(iPlat) },
                    onClick = {
                        viewModel.onTouchInput()
                        scope.onSelectIndex(iPlat)
                        viewModel.openWizardPlatformEditor(pwc.platform.id)
                    }
                ) { focused ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = pwc.platform.shortName.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = InfinityMonoFont,
                                fontSize = 10.5.sp,
                                letterSpacing = 0.6.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = platformAccent,
                            modifier = Modifier.width(54.dp),
                            maxLines = 1
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = pwc.platform.displayName,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = InfinityDisplayFont,
                                    fontSize = if (compact) 11.5.sp else 12.5.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${pwc.gameCount} ${if (pwc.gameCount == 1) "game" else "games"}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = InfinityMonoFont,
                                    fontSize = 10.sp
                                ),
                                color = InfinityColors.TextMuted
                            )
                        }
                        Text(
                            text = assignedLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = if (assignedLabel == "Not Picked Yet") InfinityColors.Warning else WizardStepMint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (focused) "${glyphs.confirm} CHANGE" else "CHANGE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = InfinityMonoFont,
                                fontSize = 10.sp
                            ),
                            color = if (focused) accent else InfinityColors.TextMuted
                        )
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
            .take(if (compact) 4 else 5)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$pwcDisplayName — Pick Game Player",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = InfinityDisplayFont),
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary
                )
                Text(
                    text = "Select Auto-Pick, an installed player, or open all available options",
                    style = MaterialTheme.typography.bodySmall,
                    color = InfinityColors.TextSecondary
                )
            }
            Text(
                text = "QUICK PICK",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = InfinityMonoFont,
                    letterSpacing = 0.8.sp
                ),
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
        FramelessHairlineDivider(accent = accent, alpha = 0.12f)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            val (iAuto, fAuto) = scope.register("inline_emu_auto", row = 0, col = 0) {
                onSelectEmulator(null)
            }
            WizardInlineEmulatorRow(
                focusKey = "wiz_inline_emu_auto",
                title = "Auto-Pick (${options.resolvedAutoItem?.profile?.name ?: "Best Match"})",
                subtitle = "Uses the best detected emulator or RetroArch core automatically",
                selected = currentDefaultId == null,
                isFocused = fAuto,
                isControllerMode = scope.isControllerMode,
                accent = accent,
                onFocused = { scope.onSelectIndex(iAuto) },
                onClick = {
                    onTouchInput()
                    scope.onSelectIndex(iAuto)
                    onSelectEmulator(null)
                }
            )

            topCandidates.forEachIndexed { idx, item ->
                val (iItem, fItem) = scope.register("inline_emu_${item.profile.id}", row = idx + 1, col = 0) {
                    onSelectEmulator(item.profile.id)
                }
                WizardInlineEmulatorRow(
                    focusKey = "wiz_inline_emu_${item.profile.id}",
                    title = item.coreDisplayName?.let { "${item.profile.name} ($it)" } ?: item.profile.name,
                    subtitle = if (item.isInstalled || item.isCoreDetectedOnDisk) "Installed & ready" else "Not installed yet",
                    selected = currentDefaultId == item.profile.id,
                    isFocused = fItem,
                    isControllerMode = scope.isControllerMode,
                    accent = accent,
                    onFocused = { scope.onSelectIndex(iItem) },
                    onClick = {
                        onTouchInput()
                        scope.onSelectIndex(iItem)
                        onSelectEmulator(item.profile.id)
                    }
                )
            }
        }

        FramelessHairlineDivider(alpha = 0.09f)
        val footerRow = topCandidates.size + 1
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val (iBack, fBack) = scope.register("inline_emu_back", row = footerRow, col = 0, action = onClose)
            WizardInlineActionText(
                focusKey = "wiz_inline_emu_back",
                label = "Back",
                icon = Icons.Rounded.Close,
                accent = InfinityColors.TextSecondary,
                isSelected = false,
                isFocused = fBack,
                isControllerMode = scope.isControllerMode,
                onFocused = { scope.onSelectIndex(iBack) },
                onClick = {
                    onTouchInput()
                    scope.onSelectIndex(iBack)
                    onClose()
                }
            )
            val (iAll, fAll) = scope.register("inline_emu_all", row = footerRow, col = 1, action = onOpenFullPicker)
            WizardInlineActionText(
                focusKey = "wiz_inline_emu_all",
                label = "See All Players & Apps...",
                icon = Icons.Rounded.Tune,
                accent = accent,
                isSelected = true,
                isFocused = fAll,
                isControllerMode = scope.isControllerMode,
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

@Composable
private fun WizardInlineEmulatorRow(
    focusKey: String,
    title: String,
    subtitle: String,
    selected: Boolean,
    isFocused: Boolean,
    isControllerMode: Boolean,
    accent: Color,
    onFocused: () -> Unit,
    onClick: () -> Unit
) {
    WizardFramelessRow(
        focusKey = focusKey,
        isFocused = isFocused,
        isControllerMode = isControllerMode,
        accent = if (selected) WizardStepMint else accent,
        statusBarColor = if (selected) WizardStepMint else null,
        isHighlighted = selected,
        minHeight = 48.dp,
        onFocused = onFocused,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = InfinityDisplayFont,
                        fontSize = 12.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = InfinityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Text(
                    text = "● SELECTED",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityMonoFont,
                        fontSize = 10.sp,
                        letterSpacing = 0.7.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = WizardStepMint
                )
            }
        }
    }
}

// =================================================================================================
// STEP 6 — ONLINE ACCOUNTS (Split Dark-Studio 3D Panels + Split Studio/Underline Inline Forms)
// =================================================================================================

@Composable
internal fun WizardOnlineServicesStep(
    scope: WizardFocusScope,
    uiState: InfinityUiState,
    viewModel: InfinityViewModel,
    compactWidth: Boolean,
    compact: Boolean,
    onHoveredServiceChange: (String) -> Unit = {}
) {
    val accent = LocalAccentColor.current
    val glyphs = buttonGlyphsFor(
        generation = LocalButtonGlyphGeneration.current,
        swapConfirmBack = LocalSwapConfirmBackButtons.current
    )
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

    WizardStepScaffold(
        compact = compact,
        scrollable = false,
        footer = {
            val (iNext, fNext) = scope.register("online_continue", row = 1, col = 0) {
                viewModel.advanceWizardStep()
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Both accounts are optional — you can link or manage them anytime later",
                    style = MaterialTheme.typography.bodySmall,
                    color = InfinityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                )
                WizardSmartContinuePill(
                    isEdited = isStepEdited,
                    buttonGlyph = glyphs.confirm,
                    startGlyph = glyphs.start,
                    isFocused = fNext,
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
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val (iRomm, fRomm) = scope.register("online_romm", row = 0, col = 0) {
                viewModel.openWizardOnlineEditor("romm")
            }
            val (iRa, fRa) = scope.register("online_ra", row = 0, col = 1) {
                viewModel.openWizardOnlineEditor("ra")
            }
            LaunchedEffect(fRomm, fRa, editingService) {
                when {
                    editingService == "ra" || fRa -> onHoveredServiceChange("ra")
                    editingService == "romm" || fRomm -> onHoveredServiceChange("romm")
                }
            }
            OnlineServiceStudioPanel(
                focusKey = "wiz_online_romm",
                drawableRes = R.drawable.img_studio_romm_cloud_blade,
                title = "RomM Server",
                description = if (rommConnected) {
                    "Connected to ${uiState.rommState.serverUrl}"
                } else {
                    "Browse your personal cloud library and download games directly to your handheld."
                },
                panelAccent = WizardStepViolet,
                connected = rommConnected,
                actionLabel = if (rommConnected) "Manage" else "Set Up",
                glyphConfirm = glyphs.confirm,
                isFocused = fRomm,
                isControllerMode = scope.isControllerMode,
                compact = compact,
                onFocused = {
                    onHoveredServiceChange("romm")
                    scope.onSelectIndex(iRomm)
                },
                onClick = {
                    viewModel.onTouchInput()
                    onHoveredServiceChange("romm")
                    scope.onSelectIndex(iRomm)
                    viewModel.openWizardOnlineEditor("romm")
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )

            FramelessVerticalHairline(
                alpha = 0.10f,
                modifier = Modifier
                    .padding(horizontal = if (compactWidth) 8.dp else 14.dp, vertical = 12.dp)
                    .fillMaxHeight()
            )

            OnlineServiceStudioPanel(
                focusKey = "wiz_online_ra",
                drawableRes = R.drawable.img_studio_ra_trophy_monolith,
                title = "RetroAchievements",
                description = if (raConnected) {
                    "Signed in as ${uiState.raState.username}"
                } else {
                    "Track classic console achievements, mastery progress, and Want to Play sets."
                },
                panelAccent = WizardStepGold,
                connected = raConnected,
                actionLabel = if (raConnected) "Manage" else "Set Up",
                glyphConfirm = glyphs.confirm,
                isFocused = fRa,
                isControllerMode = scope.isControllerMode,
                compact = compact,
                onFocused = {
                    onHoveredServiceChange("ra")
                    scope.onSelectIndex(iRa)
                },
                onClick = {
                    viewModel.onTouchInput()
                    onHoveredServiceChange("ra")
                    scope.onSelectIndex(iRa)
                    viewModel.openWizardOnlineEditor("ra")
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun OnlineServiceStudioPanel(
    focusKey: String,
    drawableRes: Int,
    title: String,
    description: String,
    panelAccent: Color,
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
    val focusRequester = remember(focusKey) { FocusRequester() }
    LaunchedEffect(isFocused, isControllerMode) {
        if (isControllerMode && isFocused) {
            withFrameNanos { }
            runCatching { focusRequester.requestFocus() }
        }
    }
    val activeFocus = isControllerMode && isFocused
    val effectiveAccent = if (connected) WizardStepMint else panelAccent
    val bgColor by animateColorAsState(
        targetValue = when {
            activeFocus -> lerp(InfinityColors.GlassSurfaceFocusedTop, effectiveAccent, 0.16f).copy(alpha = 0.64f)
            connected -> WizardStepMint.copy(alpha = 0.06f)
            else -> Color.Transparent
        },
        animationSpec = ConsoleMotion.MicroColorSpec,
        label = "onlineStudioPanelBg"
    )

    Row(
        modifier = modifier
            .focusRequester(focusRequester)
            .onFocusChanged { if (it.isFocused && !isFocused && isControllerMode) onFocused() }
            .focusable()
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .clickable {
                InfinityAudioBridge.playUiSound(UiSoundKind.CONFIRM)
                onClick()
            }
            .padding(vertical = if (compact) 8.dp else 10.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(start = 2.dp, top = 8.dp, bottom = 8.dp)
                .width(3.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(999.dp))
                .background(
                    if (activeFocus || connected) {
                        effectiveAccent
                    } else {
                        Color.Transparent
                    }
                )
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(horizontal = if (compact) 10.dp else 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (connected) "● CONNECTED" else "OPTIONAL",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityMonoFont,
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = if (connected) WizardStepMint else InfinityColors.TextMuted
                )
                Text(
                    text = "$glyphConfirm ${actionLabel.uppercase()}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityMonoFont,
                        fontSize = 10.sp,
                        letterSpacing = 0.7.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = if (activeFocus) effectiveAccent else InfinityColors.TextSecondary
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .testTag("${focusKey}_illustration")
            ) {
                StudioVignetteIllustration(
                    drawableRes = drawableRes,
                    accent = effectiveAccent,
                    imageAlpha = if (activeFocus || connected) 0.94f else 0.78f,
                    tintStrength = if (activeFocus) 0.24f else 0.14f,
                    contentDescription = title,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = InfinityDisplayFont,
                        fontSize = if (compact) 13.sp else 15.sp,
                        letterSpacing = 0.4.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = if (compact) 11.sp else 12.sp),
                    color = if (connected) WizardStepMint.copy(alpha = 0.92f) else InfinityColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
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
    val accent = WizardStepViolet
    val activeTextEditId = uiState.coordinator.activeTextEditId
    val glyphStyle = uiState.settings.buttonGlyphStyle
    var authMode by remember { mutableStateOf(uiState.settings.rommAuthMode) }
    var url by remember { mutableStateOf(uiState.settings.rommServerUrl) }
    var username by remember { mutableStateOf(uiState.settings.rommUsername) }
    var password by remember { mutableStateOf(uiState.settings.rommPassword) }
    var apiToken by remember { mutableStateOf(uiState.settings.rommApiToken) }

    val runConnect: () -> Unit = {
        viewModel.connectRomm(url, authMode, username, password, apiToken)
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Dark-studio RomM Cloud Blade artwork
        Column(
            modifier = Modifier
                .weight(0.38f)
                .fillMaxHeight()
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (uiState.rommState.isConnected) "● CONNECTED" else "PERSONAL CLOUD",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityMonoFont,
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = if (uiState.rommState.isConnected) WizardStepMint else accent
                )
                Text(
                    text = "RomM Server",
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = InfinityDisplayFont),
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary
                )
            }
            StudioVignetteIllustration(
                drawableRes = R.drawable.img_studio_romm_cloud_blade,
                accent = accent,
                imageAlpha = 0.92f,
                tintStrength = 0.20f,
                contentDescription = "RomM Cloud Blade",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
            )
            Text(
                text = "Hover any field and press confirm to open the keyboard.",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = InfinityColors.TextMuted
            )
        }

        FramelessVerticalHairline(
            alpha = 0.10f,
            modifier = Modifier
                .padding(vertical = 8.dp)
                .fillMaxHeight()
        )

        // Right: Borderless underline login form + auth mode switcher
        Column(
            modifier = Modifier
                .weight(0.62f)
                .fillMaxHeight()
                .padding(start = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val (iCred, fCred) = scope.register("wiz_romm_mode_cred", row = 0, col = 0) {
                        authMode = RommAuthMode.CREDENTIALS
                    }
                    WizardInlineActionText(
                        focusKey = "wiz_romm_mode_cred_btn",
                        label = "Username & Password",
                        accent = accent,
                        isSelected = authMode == RommAuthMode.CREDENTIALS,
                        isFocused = fCred,
                        isControllerMode = scope.isControllerMode,
                        onFocused = { scope.onSelectIndex(iCred) },
                        onClick = {
                            viewModel.onTouchInput()
                            scope.onSelectIndex(iCred)
                            authMode = RommAuthMode.CREDENTIALS
                        }
                    )
                    val (iTok, fTok) = scope.register("wiz_romm_mode_tok", row = 0, col = 1) {
                        authMode = RommAuthMode.API_TOKEN
                    }
                    WizardInlineActionText(
                        focusKey = "wiz_romm_mode_tok_btn",
                        label = "API Token",
                        accent = accent,
                        isSelected = authMode == RommAuthMode.API_TOKEN,
                        isFocused = fTok,
                        isControllerMode = scope.isControllerMode,
                        onFocused = { scope.onSelectIndex(iTok) },
                        onClick = {
                            viewModel.onTouchInput()
                            scope.onSelectIndex(iTok)
                            authMode = RommAuthMode.API_TOKEN
                        }
                    )
                }

                val (iUrl, fUrl) = scope.register("wiz_romm_url", row = 1, col = 0) {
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
                    keyboardType = KeyboardType.Uri,
                    nextFieldId = if (authMode == RommAuthMode.CREDENTIALS) "wiz_romm_user" else "wiz_romm_token",
                    accentOverride = accent,
                    bringIntoViewOnFocus = true,
                    onTouchInput = {
                        viewModel.onTouchInput()
                        scope.onSelectIndex(iUrl)
                    }
                )

                if (authMode == RommAuthMode.CREDENTIALS) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        val (iUser, fUser) = scope.register("wiz_romm_user", row = 2, col = 0) {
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
                        val (iPass, fPass) = scope.register("wiz_romm_pass", row = 2, col = 1) {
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
                } else {
                    val (iApiToken, fApiToken) = scope.register("wiz_romm_token", row = 2, col = 0) {
                        viewModel.beginTextEdit("wiz_romm_token")
                    }
                    ControllerTextFieldRow(
                        fieldId = "wiz_romm_token",
                        label = "Personal API Token",
                        value = apiToken,
                        onValueChange = { apiToken = it },
                        activeTextEditId = activeTextEditId,
                        onBeginEdit = { viewModel.beginTextEdit("wiz_romm_token") },
                        onEndEdit = { next -> viewModel.endTextEdit(next) },
                        isFocused = fApiToken,
                        buttonGlyphStyle = glyphStyle,
                        placeholder = "Paste RomM API token",
                        isPassword = true,
                        onDone = runConnect,
                        accentOverride = accent,
                        bringIntoViewOnFocus = true,
                        onTouchInput = {
                            viewModel.onTouchInput()
                            scope.onSelectIndex(iApiToken)
                        }
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FramelessHairlineDivider(alpha = 0.09f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val (iClose, fClose) = scope.register("wiz_romm_close", row = 3, col = 0) {
                        viewModel.openWizardOnlineEditor(null)
                    }
                    WizardInlineActionText(
                        focusKey = "wiz_romm_close_btn",
                        label = "Back",
                        icon = Icons.Rounded.Close,
                        accent = InfinityColors.TextSecondary,
                        isSelected = false,
                        isFocused = fClose,
                        isControllerMode = scope.isControllerMode,
                        onFocused = { scope.onSelectIndex(iClose) },
                        onClick = {
                            viewModel.onTouchInput()
                            scope.onSelectIndex(iClose)
                            viewModel.openWizardOnlineEditor(null)
                        }
                    )
                    val (iConn, fConn) = scope.register("wiz_romm_connect", row = 3, col = 1) {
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
}

@Composable
private fun WizardInlineRaModal(
    scope: WizardFocusScope,
    uiState: InfinityUiState,
    viewModel: InfinityViewModel,
    compact: Boolean
) {
    val accent = WizardStepGold
    val activeTextEditId = uiState.coordinator.activeTextEditId
    val glyphStyle = uiState.settings.buttonGlyphStyle
    var username by remember { mutableStateOf(uiState.settings.raUsername) }
    var apiKey by remember { mutableStateOf(uiState.settings.raWebApiKey) }

    val runLogin: () -> Unit = {
        viewModel.loginRetroAchievements(username, apiKey)
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Dark-studio Trophy Monolith artwork
        Column(
            modifier = Modifier
                .weight(0.38f)
                .fillMaxHeight()
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (uiState.raState.isLoggedIn) "● CONNECTED" else "CLASSIC TROPHIES",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityMonoFont,
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = if (uiState.raState.isLoggedIn) WizardStepMint else accent
                )
                Text(
                    text = "RetroAchievements",
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = InfinityDisplayFont),
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary
                )
            }
            StudioVignetteIllustration(
                drawableRes = R.drawable.img_studio_ra_trophy_monolith,
                accent = accent,
                imageAlpha = 0.92f,
                tintStrength = 0.20f,
                contentDescription = "RetroAchievements Trophy Monolith",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
            )
            Text(
                text = "Find your web key on RetroAchievements.org → Settings → Keys.",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = InfinityColors.TextMuted
            )
        }

        FramelessVerticalHairline(
            alpha = 0.10f,
            modifier = Modifier
                .padding(vertical = 8.dp)
                .fillMaxHeight()
        )

        // Right: Borderless underline login form
        Column(
            modifier = Modifier
                .weight(0.62f)
                .fillMaxHeight()
                .padding(start = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val (iUser, fUser) = scope.register("wiz_ra_user", row = 0, col = 0) {
                    viewModel.beginTextEdit("wiz_ra_user")
                }
                ControllerTextFieldRow(
                    fieldId = "wiz_ra_user",
                    label = "RetroAchievements Username",
                    value = username,
                    onValueChange = { username = it },
                    activeTextEditId = activeTextEditId,
                    onBeginEdit = { viewModel.beginTextEdit("wiz_ra_user") },
                    onEndEdit = { next -> viewModel.endTextEdit(next) },
                    isFocused = fUser,
                    buttonGlyphStyle = glyphStyle,
                    placeholder = "Your RA username",
                    nextFieldId = "wiz_ra_key",
                    accentOverride = accent,
                    bringIntoViewOnFocus = true,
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
                    label = "Personal Web API Key",
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    activeTextEditId = activeTextEditId,
                    onBeginEdit = { viewModel.beginTextEdit("wiz_ra_key") },
                    onEndEdit = { next -> viewModel.endTextEdit(next) },
                    isFocused = fKey,
                    buttonGlyphStyle = glyphStyle,
                    placeholder = "Paste your web key",
                    isPassword = true,
                    onDone = runLogin,
                    accentOverride = accent,
                    bringIntoViewOnFocus = true,
                    onTouchInput = {
                        viewModel.onTouchInput()
                        scope.onSelectIndex(iKey)
                    }
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FramelessHairlineDivider(alpha = 0.09f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val (iClose, fClose) = scope.register("wiz_ra_close", row = 2, col = 0) {
                        viewModel.openWizardOnlineEditor(null)
                    }
                    WizardInlineActionText(
                        focusKey = "wiz_ra_close_btn",
                        label = "Back",
                        icon = Icons.Rounded.Close,
                        accent = InfinityColors.TextSecondary,
                        isSelected = false,
                        isFocused = fClose,
                        isControllerMode = scope.isControllerMode,
                        onFocused = { scope.onSelectIndex(iClose) },
                        onClick = {
                            viewModel.onTouchInput()
                            scope.onSelectIndex(iClose)
                            viewModel.openWizardOnlineEditor(null)
                        }
                    )
                    val (iSignIn, fSignIn) = scope.register("wiz_ra_login", row = 2, col = 1) {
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
}

// =================================================================================================
// STEP 8 — READY TO PLAY (Editorial Orbitron Hero + Clickable Hairline Summary Strip + Launch)
// =================================================================================================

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
    val secondary = LocalSecondaryAccentColor.current
    val wiz = uiState.coordinator.setupWizard
    val perms = uiState.systemPermissions
    val settings = uiState.settings
    val detectedCount = remember(uiState.platforms) { uiState.platforms.count { it.gameCount > 0 } }
    val romDisplay = remember(settings.romRootPath, settings.romRootTreeUri) {
        formatReadableStoragePath(settings.romRootPath ?: InfinityViewModel.DEFAULT_ROM_ROOT_PATH, settings.romRootTreeUri)
    }

    val summaryItems = remember(
        settings.screenMode,
        perms.allFilesAccess,
        uiState.isDefaultHomeLauncher,
        settings.hasSecondaryRomRoot,
        romDisplay,
        wiz.createConsoleSubfolders,
        detectedCount,
        uiState.rommState.isConnected,
        uiState.raState.isLoggedIn,
        settings.homeMusicEnabled,
        settings.musicVolume,
        settings.buttonGlyphStyle
    ) {
        listOf(
            WizardSummaryTileData(
                step = 2,
                title = "Screen Mode",
                value = if (settings.screenMode == ScreenMode.AUTO_DUAL) "Dual-Screen" else "Single-Screen",
                icon = Icons.Rounded.DisplaySettings,
                accent = wizardStepMetaFor(2).accent
            ),
            WizardSummaryTileData(
                step = 3,
                title = "Permissions",
                value = buildString {
                    append(if (perms.allFilesAccess) "Folders Ready" else "Needs Access")
                    if (uiState.isDefaultHomeLauncher) append(" · Home")
                },
                icon = Icons.Rounded.Security,
                accent = wizardStepMetaFor(3).accent
            ),
            WizardSummaryTileData(
                step = 4,
                title = "Game Folders",
                value = buildString {
                    append(if (settings.hasSecondaryRomRoot) "2 ROM Folders" else romDisplay)
                    if (wiz.createConsoleSubfolders) append(" · ES-DE")
                },
                icon = Icons.Rounded.FolderCopy,
                accent = wizardStepMetaFor(4).accent
            ),
            WizardSummaryTileData(
                step = 5,
                title = "Game Players",
                value = if (detectedCount > 0) "$detectedCount Consoles Matched" else "Auto-Match Ready",
                icon = Icons.Rounded.SportsEsports,
                accent = wizardStepMetaFor(5).accent
            ),
            WizardSummaryTileData(
                step = 6,
                title = "Online Accounts",
                value = when {
                    uiState.rommState.isConnected && uiState.raState.isLoggedIn -> "RomM + RA Linked"
                    uiState.rommState.isConnected -> "RomM Connected"
                    uiState.raState.isLoggedIn -> "RA (${uiState.raState.username})"
                    else -> "Optional"
                },
                icon = Icons.Rounded.CloudDone,
                accent = wizardStepMetaFor(6).accent
            ),
            WizardSummaryTileData(
                step = 7,
                title = "Sound & Controls",
                value = "${if (settings.homeMusicEnabled) "Music ${(settings.musicVolume * 100f).toInt()}%" else "Music Off"} · ${glyphStyleDisplayName(settings.buttonGlyphStyle)}",
                icon = Icons.Rounded.Tune,
                accent = wizardStepMetaFor(7).accent
            )
        )
    }

    WizardStepScaffold(
        compact = compact,
        scrollable = false,
        footer = {
            val (iLaunch, fLaunch) = scope.register("sum_launch", row = 2, col = 0) {
                viewModel.finishSetupWizard()
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Select any summary item above to jump back & tweak before launching",
                    style = MaterialTheme.typography.bodySmall,
                    color = InfinityColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                )
                WizardFramelessHeroAction(
                    focusKey = "wiz_launch_fe_btn",
                    label = "Launch Infinity Launcher",
                    buttonGlyph = glyphConfirm,
                    icon = Icons.Rounded.RocketLaunch,
                    isFocused = fLaunch,
                    isControllerMode = scope.isControllerMode,
                    accent = accent,
                    secondaryAccent = secondary,
                    onFocused = { scope.onSelectIndex(iLaunch) },
                    onClick = {
                        viewModel.onTouchInput()
                        scope.onSelectIndex(iLaunch)
                        viewModel.finishSetupWizard()
                    },
                    testTag = "wizard_launch_fe_button"
                )
            }
        }
    ) {
        // Editorial Orbitron Hero Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compactWidth) 4.dp else 10.dp,
                    vertical = if (compact) 6.dp else 14.dp
                )
                .testTag("wizard_ready_hero_banner"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 14.dp else 20.dp)
        ) {
            InfinityBrandMark(
                width = if (compact) 68.dp else 90.dp,
                height = if (compact) 36.dp else 48.dp,
                accent = accent,
                showAmbientHalo = true,
                contentDescriptionText = "Infinity Launcher Emblem"
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "ALL SET — READY TO PLAY",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = InfinityDisplayFont,
                        fontSize = if (compact) 18.sp else 23.sp,
                        letterSpacing = 0.8.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Infinity Launcher will scan your game folders automatically and transition directly into your library.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = if (compact) 11.5.sp else 13.sp
                    ),
                    color = InfinityColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        FramelessHairlineDivider(accent = accent, alpha = 0.14f)

        // Clickable & Focusable 2x3 Frameless Hairline Summary Grid
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            summaryItems.chunked(3).forEachIndexed { rowIdx, rowItems ->
                if (rowIdx > 0) {
                    FramelessHairlineDivider(alpha = 0.08f)
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    rowItems.forEachIndexed { colIdx, item ->
                        if (colIdx > 0) {
                            FramelessVerticalHairline(
                                alpha = 0.08f,
                                modifier = Modifier
                                    .padding(horizontal = 8.dp, vertical = 8.dp)
                                    .fillMaxHeight()
                            )
                        }
                        val (iTile, fTile) = scope.register("sum_jump_${item.step}", row = rowIdx, col = colIdx) {
                            viewModel.setWizardStep(item.step)
                        }
                        WizardSummaryHairlineTile(
                            focusKey = "wiz_sum_tile_${item.step}",
                            item = item,
                            isFocused = fTile,
                            isControllerMode = scope.isControllerMode,
                            compact = compact,
                            onFocused = { scope.onSelectIndex(iTile) },
                            onClick = {
                                viewModel.onTouchInput()
                                scope.onSelectIndex(iTile)
                                viewModel.setWizardStep(item.step)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("wizard_summary_jump_step_${item.step}")
                        )
                    }
                }
            }
        }
    }
}

private data class WizardSummaryTileData(
    val step: Int,
    val title: String,
    val value: String,
    val icon: ImageVector,
    val accent: Color
)

@Composable
private fun WizardSummaryHairlineTile(
    focusKey: String,
    item: WizardSummaryTileData,
    isFocused: Boolean,
    isControllerMode: Boolean,
    compact: Boolean,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    WizardFramelessRow(
        focusKey = focusKey,
        isFocused = isFocused,
        isControllerMode = isControllerMode,
        accent = item.accent,
        statusBarColor = item.accent,
        drawBottomHairline = false,
        minHeight = if (compact) 52.dp else 64.dp,
        onFocused = onFocused,
        onClick = onClick,
        modifier = modifier
    ) { focused ->
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = item.accent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = item.title.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InfinityDisplayFont,
                            fontSize = if (compact) 9.5.sp else 10.5.sp,
                            letterSpacing = 0.6.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = if (focused) "EDIT" else "0${item.step}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityMonoFont,
                        fontSize = 9.5.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = if (focused) item.accent else InfinityColors.TextMuted
                )
            }
            Text(
                text = item.value,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = InfinityMonoFont,
                    fontSize = if (compact) 10.5.sp else 11.5.sp
                ),
                fontWeight = FontWeight.SemiBold,
                color = InfinityColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
