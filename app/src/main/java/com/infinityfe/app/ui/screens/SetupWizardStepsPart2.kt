package com.infinityfe.app.ui.screens

import android.net.Uri
import android.provider.DocumentsContract
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.CircleShape
import com.infinityfe.app.data.db.PlatformWithCount
import com.infinityfe.app.data.prefs.RommAuthMode
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.display.EsdeFolderTarget
import com.infinityfe.app.emulator.buildGroupedEmulatorOptions
import com.infinityfe.app.emulator.formatReadableStoragePath
import com.infinityfe.app.ui.ActivityCallbacks
import com.infinityfe.app.ui.components.ConsoleFocusItem
import com.infinityfe.app.ui.components.ControllerTextFieldRow
import com.infinityfe.app.ui.components.InfinityBrandMark
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.InfinityIconBadge
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.components.InlineServiceConnectBar
import com.infinityfe.app.ui.components.NeonGradientActionPill
import com.infinityfe.app.ui.components.StorageHealthLevel
import com.infinityfe.app.ui.components.StorageVolumeInfo
import com.infinityfe.app.ui.components.readAllStorageVolumes
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalButtonGlyphGeneration
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import com.infinityfe.app.ui.viewmodel.InfinityViewModel
import com.infinityfe.app.ui.viewmodel.toConnectionStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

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
            "Internal Storage / Infinity FE / Games"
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
            "Not set — optional (great for SD card games)"
        }
    }
    val mediaDisplay = remember(settings.mediaRootPath, settings.mediaRootTreeUri) {
        formatReadableStoragePath(
            settings.mediaRootPath ?: InfinityViewModel.DEFAULT_MEDIA_ROOT_PATH,
            settings.mediaRootTreeUri,
            "Internal Storage / Infinity FE / Art"
        )
    }

    val isDefaultRom = settings.romRootTreeUri.isNullOrBlank() &&
        (settings.romRootPath.isNullOrBlank() || settings.romRootPath == InfinityViewModel.DEFAULT_ROM_ROOT_PATH)
    val isDefaultMedia = settings.mediaRootTreeUri.isNullOrBlank() &&
        (settings.mediaRootPath.isNullOrBlank() || settings.mediaRootPath == InfinityViewModel.DEFAULT_MEDIA_ROOT_PATH)

    val isStepEdited = 4 in wiz.editedSteps
    val rowSpacing = UiTokens.wizardRowSpacing(compactWidth)
    val showTargetPicker = wiz.createConsoleSubfolders && settings.hasSecondaryRomRoot
    val continueRowIndex = if (showTargetPicker) 4 else 3

    WizardStepScaffold(
        compact = compact,
        scrollable = compact,
        footer = {
            val (idxNext, focusNext) = scope.register("wiz_storage_next", row = continueRowIndex, col = 0) {
                viewModel.advanceWizardStep()
            }
            val ctaAccent = wizardSmartContinueAccent(
                isEdited = isStepEdited,
                stepAccent = accent,
                isFocused = focusNext
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (wiz.createConsoleSubfolders) {
                        "ES-DE standard console folders will be created safely when you tap Launch"
                    } else {
                        "Tip: Turn on console folders below to generate ES-DE standard folders on Launch"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(lineHeight = 13.5.sp),
                    color = if (wiz.createConsoleSubfolders) InfinityColors.WizardTeal else InfinityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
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
        }
    ) {
        // Live Storage Capacity Dashboard (Internal + SD Card bars via StatFs)
        if (storageVolumes.isNotEmpty()) {
            WizardStorageCapacityDashboard(
                volumes = storageVolumes.take(2),
                compact = compact,
                rowSpacing = rowSpacing,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wizard_storage_capacity_dashboard")
            )
        }

        // Row 0: Games Folder 1 (Primary) + Optional 2nd Games Folder (SD / Extra) side-by-side
        Row(
            modifier = if (compact) {
                Modifier.fillMaxWidth().defaultMinSize(minHeight = 86.dp)
            } else {
                Modifier.weight(1.16f).fillMaxWidth()
            },
            horizontalArrangement = Arrangement.spacedBy(rowSpacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StorageDirectoryChoiceCard(
                title = "Games Folder 1 (Primary)",
                pathLabel = romDisplay,
                icon = Icons.Rounded.FolderOpen,
                accent = InfinityColors.WizardTeal,
                isDefaultSelected = isDefaultRom,
                row = 0,
                colOffset = 0,
                keyPrefix = "wiz_rom",
                scope = scope,
                compactWidth = true,
                compact = compact,
                onTouchInput = viewModel::onTouchInput,
                onSelectDefault = { viewModel.resetWizardStoragePath(isRom = true) },
                onPickFolder = { callbacks.onPickRomRootTree() },
                modifier = Modifier
                    .weight(1.12f)
                    .fillMaxHeight()
            )

            SecondaryStorageChoiceCard(
                pathLabel = secondaryRomDisplay,
                hasSecondary = settings.hasSecondaryRomRoot,
                hasSd = sdVolume != null,
                row = 0,
                colOffset = 2,
                scope = scope,
                compactWidth = compactWidth,
                compact = compact,
                onTouchInput = viewModel::onTouchInput,
                onPick = { callbacks.onPickSecondaryRomRootForVolume(sdUri ?: internalUri) },
                onClear = { viewModel.clearSecondaryRomRoot() },
                modifier = Modifier
                    .weight(0.88f)
                    .fillMaxHeight()
            )
        }

        // Row 1: Downloaded Artwork Folder (Rose tint)
        StorageDirectoryChoiceCard(
            title = "Downloaded Artwork Folder",
            pathLabel = mediaDisplay,
            icon = Icons.Rounded.PhotoLibrary,
            accent = InfinityColors.WizardRose,
            isDefaultSelected = isDefaultMedia,
            row = 1,
            colOffset = 0,
            keyPrefix = "wiz_media",
            scope = scope,
            compactWidth = compactWidth,
            compact = compact,
            onTouchInput = viewModel::onTouchInput,
            onSelectDefault = { viewModel.resetWizardStoragePath(isRom = false) },
            onPickFolder = { callbacks.onPickMediaRootTree() },
            modifier = if (compact) {
                Modifier.fillMaxWidth().defaultMinSize(minHeight = 82.dp)
            } else {
                Modifier.weight(1.0f).fillMaxWidth()
            }
        )

        // Row 2: ES-DE Standard Console Subfolders toggle (OFF by default)
        val (idxSubfolders, focusSubfolders) = scope.register("wiz_subfolders", row = 2, col = 0) {
            viewModel.setWizardCreateConsoleSubfolders(!wiz.createConsoleSubfolders)
        }
        WizardCompactToggleCard(
            focusKey = "wiz_subfolders_toggle",
            title = "Make Folders for Each Console (ES-DE Standard)",
            subtitle = if (wiz.createConsoleSubfolders) {
                "Will safely create all ES-DE console folders (snes, gba, gc, ps2, switch, psp & more) at Launch"
            } else {
                "Off by default — turn on to auto-create standard ES-DE folders without overwriting existing files"
            },
            icon = Icons.Rounded.CreateNewFolder,
            checked = wiz.createConsoleSubfolders,
            isFocused = focusSubfolders,
            isControllerMode = scope.isControllerMode,
            accent = InfinityColors.WizardTeal,
            compact = compact,
            onFocused = { scope.onSelectIndex(idxSubfolders) },
            onToggle = {
                viewModel.onTouchInput()
                scope.onSelectIndex(idxSubfolders)
                viewModel.setWizardCreateConsoleSubfolders(!wiz.createConsoleSubfolders)
            },
            modifier = if (compact) {
                Modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp).testTag("wizard_create_esde_folders_toggle")
            } else {
                Modifier.weight(0.72f).fillMaxWidth().testTag("wizard_create_esde_folders_toggle")
            }
        )

        // Row 3 (conditional): 3-way target selector when ES-DE folder creation is ON and 2nd Games Folder is set
        if (showTargetPicker) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wizard_esde_target_selector"),
                horizontalArrangement = Arrangement.spacedBy(rowSpacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                InfinityPillBadge(
                    text = "CREATE ES-DE FOLDERS IN",
                    accent = InfinityColors.WizardTeal,
                    compact = true
                )
                EsdeFolderTarget.entries.forEachIndexed { colIdx, target ->
                    val isSelected = wiz.esdeFolderTarget == target
                    val (iTarget, fTarget) = scope.register("wiz_esde_target_${target.name}", row = 3, col = colIdx) {
                        viewModel.setWizardEsdeFolderTarget(target)
                    }
                    ConsoleFocusItem(
                        focusKey = "wiz_esde_target_btn_${target.name}",
                        isSelected = fTarget,
                        isControllerMode = scope.isControllerMode,
                        accent = if (isSelected) InfinityColors.WizardTeal else InfinityColors.TextMuted,
                        shape = RoundedCornerShape(10.dp),
                        focusedScale = 1.03f,
                        containerColor = if (isSelected) {
                            InfinityColors.semanticGlassTop(InfinityColors.WizardTeal, 0.28f)
                        } else {
                            InfinityColors.GlassSurfaceTop
                        },
                        containerBottomColor = if (isSelected) {
                            InfinityColors.semanticGlassBottom(InfinityColors.WizardTeal, strength = 0.16f)
                        } else {
                            InfinityColors.GlassSurfaceBottom
                        },
                        restingBorderColor = if (isSelected) InfinityColors.WizardTeal.copy(alpha = 0.78f) else InfinityColors.HairlineBorder,
                        bringIntoViewOnFocus = compact,
                        onFocused = { scope.onSelectIndex(iTarget) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("wizard_esde_target_${target.name.lowercase(Locale.US)}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusProperties { canFocus = false }
                                .clickable {
                                    viewModel.onTouchInput()
                                    scope.onSelectIndex(iTarget)
                                    viewModel.setWizardEsdeFolderTarget(target)
                                }
                                .padding(horizontal = 8.dp, vertical = if (compact) 6.dp else 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = InfinityColors.WizardTeal,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = target.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = if (compact) 10.sp else 11.sp
                                ),
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (isSelected) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WizardStorageCapacityDashboard(
    volumes: List<StorageVolumeInfo>,
    compact: Boolean,
    rowSpacing: Dp,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(rowSpacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        volumes.forEach { vol ->
            val barAccent = when (vol.healthLevel) {
                StorageHealthLevel.CRITICAL -> InfinityColors.Danger
                StorageHealthLevel.WARNING -> InfinityColors.Warning
                StorageHealthLevel.NORMAL -> if (vol.isRemovable) InfinityColors.NeonCyan else InfinityColors.WizardTeal
            }
            val freeGb = formatWizardGigabytes(vol.freeBytes)
            val totalGb = formatWizardGigabytes(vol.totalBytes)
            InfinityCard(
                isHighlighted = vol.isRomRoot,
                accent = barAccent,
                cornerRadius = 12.dp,
                containerColor = InfinityColors.semanticGlassTop(barAccent, 0.14f),
                containerBottomColor = InfinityColors.semanticGlassBottom(barAccent, strength = 0.08f),
                restingBorderColor = barAccent.copy(alpha = if (vol.isRomRoot) 0.56f else 0.30f),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = if (compact) 5.dp else 7.dp),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (vol.isRemovable) Icons.Rounded.SdStorage else Icons.Rounded.Storage,
                                contentDescription = null,
                                tint = barAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = vol.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = if (compact) 10.5.sp else 11.5.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (vol.isRomRoot) {
                                InfinityPillBadge(
                                    text = "GAMES",
                                    accent = barAccent,
                                    filled = false,
                                    compact = true
                                )
                            }
                        }
                        Text(
                            text = "$freeGb free / $totalGb",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = InfinityMonoFont,
                                fontSize = if (compact) 9.5.sp else 10.5.sp
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = InfinityColors.TextSecondary,
                            maxLines = 1
                        )
                    }
                    // Sleek segmented capacity bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(InfinityColors.ObsidianElevated)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(vol.usedFraction.coerceIn(0.02f, 1f))
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(barAccent.copy(alpha = 0.72f), barAccent)
                                    )
                                )
                        )
                    }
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
private fun StorageDirectoryChoiceCard(
    title: String,
    pathLabel: String,
    icon: ImageVector,
    accent: Color,
    isDefaultSelected: Boolean,
    row: Int,
    colOffset: Int = 0,
    keyPrefix: String,
    scope: WizardFocusScope,
    compactWidth: Boolean,
    compact: Boolean,
    onTouchInput: () -> Unit,
    onSelectDefault: () -> Unit,
    onPickFolder: () -> Unit,
    modifier: Modifier = Modifier
) {
    InfinityCard(
        isHighlighted = true,
        accent = accent,
        cornerRadius = 14.dp,
        containerColor = InfinityColors.semanticGlassTop(accent, 0.22f),
        containerBottomColor = InfinityColors.semanticGlassBottom(accent, strength = 0.14f),
        restingBorderColor = accent.copy(alpha = 0.58f),
        contentPadding = PaddingValues(
            horizontal = UiTokens.wizardCardHorizontalPadding(compactWidth),
            vertical = if (compact) 5.dp else 7.dp
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InfinityIconBadge(
                    icon = icon,
                    accent = accent,
                    isFocused = true,
                    size = if (compact) 24.dp else 28.dp,
                    iconSize = if (compact) 13.dp else 15.dp
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = if (compact) 11.5.sp else 12.5.sp,
                        lineHeight = if (compact) 13.5.sp else 15.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                InfinityPillBadge(
                    text = if (isDefaultSelected) "DEFAULT" else "CUSTOM",
                    accent = accent,
                    filled = !isDefaultSelected,
                    compact = true
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = if (compact) 2.dp else 3.dp),
                horizontalArrangement = Arrangement.spacedBy(if (compactWidth) 5.dp else 7.dp)
            ) {
                val (iDefault, fDefault) = scope.register(
                    key = "${keyPrefix}_default",
                    row = row,
                    col = colOffset,
                    action = onSelectDefault
                )
                WizardCompactActionChip(
                    focusKey = "${keyPrefix}_default_btn",
                    label = "Default",
                    compactLabel = "Default",
                    icon = if (isDefaultSelected) Icons.Rounded.CheckCircle else Icons.Rounded.Restore,
                    accent = accent,
                    isFocused = fDefault,
                    isActiveChoice = isDefaultSelected,
                    isControllerMode = scope.isControllerMode,
                    compact = compactWidth,
                    fillWidth = true,
                    onFocused = { scope.onSelectIndex(iDefault) },
                    onClick = {
                        onTouchInput()
                        scope.onSelectIndex(iDefault)
                        onSelectDefault()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${keyPrefix}_default_button")
                )

                val (iPick, fPick) = scope.register(
                    key = "${keyPrefix}_pick",
                    row = row,
                    col = colOffset + 1,
                    action = onPickFolder
                )
                WizardCompactActionChip(
                    focusKey = "${keyPrefix}_pick_btn",
                    label = "Pick Folder",
                    compactLabel = "Pick Folder",
                    icon = if (!isDefaultSelected) Icons.Rounded.CheckCircle else Icons.Rounded.FolderOpen,
                    accent = accent,
                    isFocused = fPick,
                    isActiveChoice = !isDefaultSelected,
                    isControllerMode = scope.isControllerMode,
                    compact = compactWidth,
                    fillWidth = true,
                    onFocused = { scope.onSelectIndex(iPick) },
                    onClick = {
                        onTouchInput()
                        scope.onSelectIndex(iPick)
                        onPickFolder()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${keyPrefix}_pick_folder_button")
                )
            }

            Text(
                text = pathLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compact) 9.5.sp else 10.sp,
                    lineHeight = if (compact) 11.5.sp else 12.5.sp
                ),
                fontFamily = InfinityMonoFont,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${keyPrefix}_resolved_path")
            )
        }
    }
}

@Composable
private fun SecondaryStorageChoiceCard(
    pathLabel: String,
    hasSecondary: Boolean,
    hasSd: Boolean,
    row: Int,
    colOffset: Int,
    scope: WizardFocusScope,
    compactWidth: Boolean,
    compact: Boolean,
    onTouchInput: () -> Unit,
    onPick: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardAccent = if (hasSecondary) InfinityColors.Success else InfinityColors.NeonCyan
    InfinityCard(
        isHighlighted = hasSecondary,
        accent = cardAccent,
        cornerRadius = 14.dp,
        containerColor = InfinityColors.semanticGlassTop(cardAccent, if (hasSecondary) 0.22f else 0.14f),
        containerBottomColor = InfinityColors.semanticGlassBottom(cardAccent, strength = 0.10f),
        restingBorderColor = cardAccent.copy(alpha = if (hasSecondary) 0.62f else 0.42f),
        contentPadding = PaddingValues(
            horizontal = UiTokens.wizardCardHorizontalPadding(compactWidth),
            vertical = if (compact) 5.dp else 7.dp
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("wizard_secondary_rom_card")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InfinityIconBadge(
                    icon = Icons.Rounded.SdStorage,
                    accent = cardAccent,
                    isFocused = hasSecondary,
                    size = if (compact) 26.dp else 30.dp,
                    iconSize = if (compact) 14.dp else 16.dp
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 1.dp, end = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "2nd Games Folder",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = if (compact) 11.5.sp else 12.5.sp,
                                lineHeight = if (compact) 13.5.sp else 15.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        InfinityPillBadge(
                            text = if (hasSecondary) "ACTIVE" else "OPTIONAL",
                            accent = cardAccent,
                            filled = hasSecondary,
                            compact = true
                        )
                    }
                    Text(
                        text = pathLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (compact) 9.5.sp else 10.sp,
                            lineHeight = if (compact) 12.sp else 13.sp
                        ),
                        fontFamily = if (hasSecondary) InfinityMonoFont else MaterialTheme.typography.labelSmall.fontFamily,
                        color = if (hasSecondary) cardAccent else InfinityColors.TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (compact) 4.dp else 6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (compactWidth) 5.dp else 7.dp)
            ) {
                val (iPick, fPick) = scope.register("wiz_rom2_pick", row = row, col = colOffset, action = onPick)
                WizardCompactActionChip(
                    focusKey = "wiz_rom2_pick_btn",
                    label = if (hasSecondary) "Pick Folder" else if (hasSd) "Pick Folder" else "Pick Folder",
                    compactLabel = "Pick Folder",
                    icon = if (hasSecondary) Icons.Rounded.CheckCircle else Icons.Rounded.SdStorage,
                    accent = cardAccent,
                    isFocused = fPick,
                    isActiveChoice = hasSecondary,
                    isControllerMode = scope.isControllerMode,
                    compact = compactWidth,
                    fillWidth = true,
                    onFocused = { scope.onSelectIndex(iPick) },
                    onClick = {
                        onTouchInput()
                        scope.onSelectIndex(iPick)
                        onPick()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wizard_secondary_rom_pick_button")
                )

                if (hasSecondary) {
                    val (iClear, fClear) = scope.register("wiz_rom2_clear", row = row, col = colOffset + 1, action = onClear)
                    WizardCompactActionChip(
                        focusKey = "wiz_rom2_clear_btn",
                        label = "Clear",
                        compactLabel = "Clear",
                        icon = Icons.Rounded.Close,
                        accent = InfinityColors.Warning,
                        isFocused = fClear,
                        isControllerMode = scope.isControllerMode,
                        compact = compactWidth,
                        fillWidth = true,
                        onFocused = { scope.onSelectIndex(iClear) },
                        onClick = {
                            onTouchInput()
                            scope.onSelectIndex(iClear)
                            onClear()
                        },
                        modifier = Modifier
                            .weight(0.68f)
                            .testTag("wizard_secondary_rom_clear_button")
                    )
                }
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
    isActiveChoice: Boolean = false,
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
        containerColor = if (isActiveChoice) {
            InfinityColors.semanticGlassTop(accent, 0.30f)
        } else {
            InfinityColors.GlassSurfaceTop
        },
        containerBottomColor = if (isActiveChoice) {
            InfinityColors.semanticGlassBottom(accent, strength = 0.18f)
        } else {
            InfinityColors.GlassSurfaceBottom
        },
        restingBorderColor = if (isActiveChoice) accent.copy(alpha = 0.82f) else InfinityColors.HairlineBorder,
        restingHaloAlpha = if (isActiveChoice) 0.12f else 0f,
        bringIntoViewOnFocus = true,
        onFocused = onFocused,
        modifier = modifier
            .wrapContentHeight()
            .defaultMinSize(minHeight = if (compact) 32.dp else 36.dp)
    ) {
        Row(
            modifier = Modifier
                .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
                .wrapContentHeight()
                .focusProperties { canFocus = false }
                .clickable(onClick = onClick)
                .padding(horizontal = if (fillWidth) 8.dp else 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isFocused || isActiveChoice) InfinityColors.TextPrimary else accent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (compact) compactLabel else label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compact) 10.sp else 11.sp,
                    lineHeight = if (compact) 12.5.sp else 13.5.sp
                ),
                fontWeight = if (isActiveChoice || isFocused) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isFocused || isActiveChoice) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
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

    val cols = 2
    val rows = remember(detectedPlatforms) { detectedPlatforms.chunked(cols) }
    val bottomRowIndex = if (detectedPlatforms.isEmpty()) 0 else rows.size
    val isStepEdited = 5 in wiz.editedSteps
    val sectionSpacing = UiTokens.wizardSectionSpacing(compact)
    val needsScrolling = detectedPlatforms.size > 4

    WizardStepScaffold(
        compact = compact,
        scrollable = needsScrolling,
        footer = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (compactWidth) 6.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(if (compactWidth) 6.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val (iAutoAssign, fAutoAssign) = scope.register("wiz_emu_auto_assign", row = bottomRowIndex, col = 0) {
                        viewModel.markWizardStepEdited(5)
                        viewModel.autoDetectAndAssignEmulators()
                    }
                    WizardCompactActionChip(
                        focusKey = "wiz_emu_auto_assign_btn",
                        label = "Auto-Assign",
                        compactLabel = "Auto-Assign",
                        icon = Icons.Rounded.AutoAwesome,
                        accent = accent,
                        isFocused = fAutoAssign,
                        isControllerMode = scope.isControllerMode,
                        compact = compactWidth,
                        onFocused = { scope.onSelectIndex(iAutoAssign) },
                        onClick = {
                            viewModel.onTouchInput()
                            scope.onSelectIndex(iAutoAssign)
                            viewModel.markWizardStepEdited(5)
                            viewModel.autoDetectAndAssignEmulators()
                        },
                        modifier = Modifier.testTag("wizard_step5_auto_assign_button")
                    )
                }

                val (iNext, fNext) = scope.register("wiz_emu_continue", row = bottomRowIndex, col = 1) {
                    viewModel.advanceWizardStep()
                }
                val ctaAccent = wizardSmartContinueAccent(
                    isEdited = isStepEdited,
                    stepAccent = accent,
                    isFocused = fNext
                )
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
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        if (detectedPlatforms.isEmpty()) {
            InfinityCard(
                isHighlighted = false,
                accent = accent,
                cornerRadius = 14.dp,
                contentPadding = PaddingValues(if (compact) 16.dp else 24.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SportsEsports,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(38.dp)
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
            val emuCardMinHeight = if (compact) 60.dp else 72.dp

            Column(
                modifier = if (!needsScrolling) Modifier.weight(1f).fillMaxWidth() else Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(sectionSpacing)
            ) {
                rows.forEachIndexed { rIdx, pair ->
                    Row(
                        modifier = if (!needsScrolling) {
                            Modifier.weight(1f).fillMaxWidth()
                        } else {
                            Modifier.fillMaxWidth()
                        },
                        horizontalArrangement = Arrangement.spacedBy(UiTokens.wizardRowSpacing(compactWidth)),
                        verticalAlignment = Alignment.CenterVertically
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
                                bringIntoViewOnFocus = needsScrolling,
                                onFocused = { scope.onSelectIndex(idx) },
                                modifier = Modifier
                                    .weight(1f)
                                    .then(
                                        if (!needsScrolling) Modifier.fillMaxHeight()
                                        else Modifier.defaultMinSize(minHeight = emuCardMinHeight)
                                    )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (!needsScrolling) Modifier.fillMaxHeight()
                                            else Modifier.defaultMinSize(minHeight = emuCardMinHeight)
                                        )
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
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                            .padding(start = 2.dp, end = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "${pwc.platform.displayName} (${pwc.gameCount})",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                lineHeight = if (compact) 14.5.sp else 16.sp
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = InfinityColors.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = assignedLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                lineHeight = if (compact) 13.sp else 14.sp
                                            ),
                                            color = if (assignedLabel == "Not Picked Yet") InfinityColors.Warning else InfinityColors.Success,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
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
                    .padding(start = 3.dp, end = 3.dp, top = 3.dp, bottom = 18.dp),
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
    ConsoleFocusItem(
        focusKey = focusKey,
        isSelected = isFocused,
        isControllerMode = isControllerMode,
        accent = accent,
        focusedScale = 1.015f,
        containerColor = InfinityColors.GlassSurfaceTop,
        containerBottomColor = InfinityColors.GlassSurfaceBottom,
        restingBorderColor = if (selected) InfinityColors.ActiveSelectionPaleYellow.copy(alpha = 0.45f) else null,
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
                    color = if (selected) InfinityColors.ActiveSelectionLabelTint else InfinityColors.TextPrimary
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
                    accent = InfinityColors.ActiveSelectionPaleYellow,
                    filled = false,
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
    val continueRowIndex = 1

    WizardStepScaffold(
        compact = compact,
        scrollable = false,
        footer = {
            val (iNext, fNext) = scope.register("online_continue", row = continueRowIndex, col = 0) {
                viewModel.advanceWizardStep()
            }
            val ctaAccent = wizardSmartContinueAccent(
                isEdited = isStepEdited,
                stepAccent = accent,
                isFocused = fNext
            )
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
        }
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(UiTokens.wizardRowSpacing(compactWidth)),
            verticalAlignment = Alignment.CenterVertically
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
                accent = InfinityColors.CyberPurple,
                secondaryTint = InfinityColors.CyberIndigo,
                connected = rommConnected,
                actionLabel = if (rommConnected) "Manage" else "Set Up",
                glyphConfirm = glyphs.confirm,
                isFocused = fRomm,
                isControllerMode = scope.isControllerMode,
                compactWidth = compactWidth,
                compact = compact,
                onFocused = { scope.onSelectIndex(iRomm) },
                onClick = {
                    viewModel.onTouchInput()
                    scope.onSelectIndex(iRomm)
                    viewModel.openWizardOnlineEditor("romm")
                },
                illustration = { artModifier ->
                    RommServerWizardIllustration(
                        accent = InfinityColors.CyberPurple,
                        secondaryAccent = InfinityColors.NeonCyan,
                        connected = rommConnected,
                        isLit = fRomm || rommConnected,
                        modifier = artModifier
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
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
                accent = InfinityColors.TrophyGold,
                secondaryTint = InfinityColors.TrophyAmber,
                connected = raConnected,
                actionLabel = if (raConnected) "Manage" else "Set Up",
                glyphConfirm = glyphs.confirm,
                isFocused = fRa,
                isControllerMode = scope.isControllerMode,
                compactWidth = compactWidth,
                compact = compact,
                onFocused = { scope.onSelectIndex(iRa) },
                onClick = {
                    viewModel.onTouchInput()
                    scope.onSelectIndex(iRa)
                    viewModel.openWizardOnlineEditor("ra")
                },
                illustration = { artModifier ->
                    RetroAchievementsWizardIllustration(
                        accent = InfinityColors.TrophyGold,
                        secondaryAccent = InfinityColors.TrophyAmber,
                        connected = raConnected,
                        isLit = fRa || raConnected,
                        modifier = artModifier
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun OnlineServiceWizardCard(
    focusKey: String,
    title: String,
    description: String,
    accent: Color,
    secondaryTint: Color,
    connected: Boolean,
    actionLabel: String,
    glyphConfirm: String,
    isFocused: Boolean,
    isControllerMode: Boolean,
    compactWidth: Boolean,
    compact: Boolean,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    illustration: @Composable (Modifier) -> Unit,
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
        bringIntoViewOnFocus = false,
        onFocused = onFocused,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .focusProperties { canFocus = false }
                .clickable(onClick = onClick)
                .padding(
                    horizontal = UiTokens.wizardCardHorizontalPadding(compactWidth) + 2.dp,
                    vertical = if (compact) 9.dp else 13.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                InfinityPillBadge(
                    text = if (connected) "CONNECTED" else "OPTIONAL",
                    accent = if (connected) InfinityColors.Success else accent,
                    filled = connected,
                    compact = true
                )
            }

            // Large centered custom vector illustration above title & button
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = if (compact) 2.dp else 4.dp)
            ) {
                illustration(
                    Modifier
                        .fillMaxSize()
                        .testTag("${focusKey}_illustration")
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 5.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = if (compact) 4.dp else 6.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = if (compact) 14.5.sp else 17.sp,
                        lineHeight = if (compact) 17.sp else 20.sp
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = InfinityColors.TextPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = if (compact) 10.5.sp else 11.5.sp,
                        lineHeight = if (compact) 14.sp else 15.5.sp
                    ),
                    color = if (connected) Color(0xFFD1FAE5) else InfinityColors.TextSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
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

/**
 * Custom neon server-rack vector illustration for the RomM Setup Wizard card.
 */
@Composable
private fun RommServerWizardIllustration(
    accent: Color,
    secondaryAccent: Color,
    connected: Boolean,
    isLit: Boolean,
    modifier: Modifier = Modifier
) {
    val glowAlpha = if (isLit) 1f else 0.78f
    val ledPrimary = if (connected) InfinityColors.Success else secondaryAccent
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val unit = minOf(w, h)
        if (unit <= 1f) return@Canvas
        val cx = w * 0.5f
        val cy = h * 0.54f

        // Ambient cyber aura behind the server rack
        val auraR = unit * 0.58f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accent.copy(alpha = 0.34f * glowAlpha),
                    secondaryAccent.copy(alpha = 0.16f * glowAlpha),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = auraR
            ),
            radius = auraR,
            center = Offset(cx, cy)
        )

        // Glowing cloud node floating above the rack
        val cloudY = cy - unit * 0.33f
        val cloudW = unit * 0.34f
        val cloudH = unit * 0.14f
        val cloudPath = Path().apply {
            moveTo(cx - cloudW * 0.36f, cloudY + cloudH * 0.45f)
            lineTo(cx + cloudW * 0.38f, cloudY + cloudH * 0.45f)
            cubicTo(
                cx + cloudW * 0.54f, cloudY + cloudH * 0.45f,
                cx + cloudW * 0.54f, cloudY - cloudH * 0.10f,
                cx + cloudW * 0.30f, cloudY - cloudH * 0.16f
            )
            cubicTo(
                cx + cloudW * 0.24f, cloudY - cloudH * 0.68f,
                cx - cloudW * 0.18f, cloudY - cloudH * 0.72f,
                cx - cloudW * 0.24f, cloudY - cloudH * 0.20f
            )
            cubicTo(
                cx - cloudW * 0.50f, cloudY - cloudH * 0.20f,
                cx - cloudW * 0.54f, cloudY + cloudH * 0.45f,
                cx - cloudW * 0.36f, cloudY + cloudH * 0.45f
            )
            close()
        }
        drawPath(
            path = cloudPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    secondaryAccent.copy(alpha = 0.30f * glowAlpha),
                    accent.copy(alpha = 0.18f * glowAlpha)
                ),
                startY = cloudY - cloudH,
                endY = cloudY + cloudH
            )
        )
        drawPath(
            path = cloudPath,
            color = secondaryAccent.copy(alpha = 0.90f * glowAlpha),
            style = Stroke(width = (unit * 0.022f).coerceAtLeast(1.4f), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Vertical neon data beams linking cloud to rack chassis
        val rackW = unit * 0.62f
        val rackH = unit * 0.56f
        val rackLeft = cx - rackW * 0.5f
        val rackTop = cy - rackH * 0.32f
        val beamStroke = (unit * 0.018f).coerceAtLeast(1.2f)
        for (offsetFrac in listOf(-0.12f, 0f, 0.12f)) {
            val bx = cx + rackW * offsetFrac
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(secondaryAccent.copy(alpha = 0.85f * glowAlpha), accent.copy(alpha = 0.35f * glowAlpha)),
                    startY = cloudY + cloudH * 0.45f,
                    endY = rackTop
                ),
                start = Offset(bx, cloudY + cloudH * 0.45f),
                end = Offset(bx, rackTop),
                strokeWidth = beamStroke,
                cap = StrokeCap.Round
            )
        }

        // Main OLED server rack chassis
        val rackCorner = CornerRadius(unit * 0.06f, unit * 0.06f)
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF1A1730), Color(0xFF0C0E1A)),
                startY = rackTop,
                endY = rackTop + rackH
            ),
            topLeft = Offset(rackLeft, rackTop),
            size = Size(rackW, rackH),
            cornerRadius = rackCorner
        )
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    secondaryAccent.copy(alpha = 0.88f * glowAlpha),
                    accent.copy(alpha = 0.92f * glowAlpha)
                ),
                start = Offset(rackLeft, rackTop),
                end = Offset(rackLeft + rackW, rackTop + rackH)
            ),
            topLeft = Offset(rackLeft, rackTop),
            size = Size(rackW, rackH),
            cornerRadius = rackCorner,
            style = Stroke(width = (unit * 0.022f).coerceAtLeast(1.5f))
        )

        // 3 stacked server blades with ventilation grilles + neon LEDs
        val padX = rackW * 0.09f
        val padY = rackH * 0.10f
        val bladeGap = rackH * 0.06f
        val bladeH = (rackH - padY * 2f - bladeGap * 2f) / 3f
        val bladeW = rackW - padX * 2f
        val bladeCorner = CornerRadius(unit * 0.03f, unit * 0.03f)

        for (i in 0 until 3) {
            val by = rackTop + padY + i * (bladeH + bladeGap)
            drawRoundRect(
                color = Color(0xFF13182B),
                topLeft = Offset(rackLeft + padX, by),
                size = Size(bladeW, bladeH),
                cornerRadius = bladeCorner
            )
            drawRoundRect(
                color = accent.copy(alpha = 0.45f * glowAlpha),
                topLeft = Offset(rackLeft + padX, by),
                size = Size(bladeW, bladeH),
                cornerRadius = bladeCorner,
                style = Stroke(width = (unit * 0.012f).coerceAtLeast(1f))
            )

            // Drive bay vents on left side of each blade
            val ventStartX = rackLeft + padX + bladeW * 0.08f
            val ventY = by + bladeH * 0.5f
            for (v in 0 until 4) {
                val vx = ventStartX + v * (bladeW * 0.085f)
                drawLine(
                    color = InfinityColors.TextSecondary.copy(alpha = 0.45f * glowAlpha),
                    start = Offset(vx, ventY - bladeH * 0.20f),
                    end = Offset(vx, ventY + bladeH * 0.20f),
                    strokeWidth = (unit * 0.015f).coerceAtLeast(1.1f),
                    cap = StrokeCap.Round
                )
            }

            // Glowing activity bar + twin status LEDs on right side
            val barStartX = rackLeft + padX + bladeW * 0.48f
            val barEndX = rackLeft + padX + bladeW * (0.68f + (i % 2) * 0.06f)
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(accent.copy(alpha = 0.85f * glowAlpha), secondaryAccent.copy(alpha = 0.92f * glowAlpha)),
                    startX = barStartX,
                    endX = barEndX
                ),
                start = Offset(barStartX, ventY),
                end = Offset(barEndX, ventY),
                strokeWidth = (unit * 0.024f).coerceAtLeast(1.6f),
                cap = StrokeCap.Round
            )

            val ledR = (unit * 0.022f).coerceAtLeast(1.8f)
            val led1X = rackLeft + padX + bladeW * 0.84f
            val led2X = rackLeft + padX + bladeW * 0.92f
            drawCircle(
                color = (if (i == 0) ledPrimary else accent).copy(alpha = 0.95f * glowAlpha),
                radius = ledR,
                center = Offset(led1X, ventY)
            )
            drawCircle(
                color = ledPrimary.copy(alpha = 0.95f * glowAlpha),
                radius = ledR,
                center = Offset(led2X, ventY)
            )
        }
    }
}

/**
 * Custom glowing golden winged trophy vector illustration for the RetroAchievements Setup Wizard card.
 */
@Composable
private fun RetroAchievementsWizardIllustration(
    accent: Color,
    secondaryAccent: Color,
    connected: Boolean,
    isLit: Boolean,
    modifier: Modifier = Modifier
) {
    val glowAlpha = if (isLit) 1f else 0.78f
    val goldBright = Color(0xFFFFF3B0)
    val goldMid = accent
    val goldDeep = secondaryAccent
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val unit = minOf(w, h)
        if (unit <= 1f) return@Canvas
        val cx = w * 0.5f
        val cy = h * 0.50f

        // Warm golden radial glory halo
        val auraR = unit * 0.58f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    goldBright.copy(alpha = 0.28f * glowAlpha),
                    goldMid.copy(alpha = 0.22f * glowAlpha),
                    goldDeep.copy(alpha = 0.08f * glowAlpha),
                    Color.Transparent
                ),
                center = Offset(cx, cy - unit * 0.04f),
                radius = auraR
            ),
            radius = auraR,
            center = Offset(cx, cy - unit * 0.04f)
        )

        // Subtle laurel aura ring behind the trophy
        drawCircle(
            brush = Brush.sweepGradient(
                colors = listOf(
                    goldMid.copy(alpha = 0.45f * glowAlpha),
                    goldBright.copy(alpha = 0.70f * glowAlpha),
                    goldDeep.copy(alpha = 0.35f * glowAlpha),
                    goldMid.copy(alpha = 0.45f * glowAlpha)
                ),
                center = Offset(cx, cy - unit * 0.04f)
            ),
            radius = unit * 0.40f,
            center = Offset(cx, cy - unit * 0.04f),
            style = Stroke(width = (unit * 0.014f).coerceAtLeast(1.1f))
        )

        // Symmetric glowing feathered wings behind the chalice
        val wingBrush = Brush.verticalGradient(
            colors = listOf(
                goldBright.copy(alpha = 0.85f * glowAlpha),
                goldMid.copy(alpha = 0.52f * glowAlpha),
                goldDeep.copy(alpha = 0.22f * glowAlpha)
            ),
            startY = cy - unit * 0.32f,
            endY = cy + unit * 0.16f
        )
        for (sign in listOf(-1f, 1f)) {
            val wingPath = Path().apply {
                moveTo(cx + sign * unit * 0.16f, cy - unit * 0.16f)
                cubicTo(
                    cx + sign * unit * 0.34f, cy - unit * 0.34f,
                    cx + sign * unit * 0.50f, cy - unit * 0.26f,
                    cx + sign * unit * 0.48f, cy - unit * 0.08f
                )
                cubicTo(
                    cx + sign * unit * 0.44f, cy + unit * 0.02f,
                    cx + sign * unit * 0.36f, cy + unit * 0.04f,
                    cx + sign * unit * 0.28f, cy + unit * 0.04f
                )
                cubicTo(
                    cx + sign * unit * 0.36f, cy + unit * 0.10f,
                    cx + sign * unit * 0.28f, cy + unit * 0.18f,
                    cx + sign * unit * 0.15f, cy + unit * 0.08f
                )
                close()
            }
            drawPath(path = wingPath, brush = wingBrush)
            drawPath(
                path = wingPath,
                color = goldBright.copy(alpha = 0.82f * glowAlpha),
                style = Stroke(width = (unit * 0.015f).coerceAtLeast(1.1f), join = StrokeJoin.Round)
            )
        }

        // Curved trophy handles
        val handleStroke = (unit * 0.032f).coerceAtLeast(2.2f)
        for (sign in listOf(-1f, 1f)) {
            val handlePath = Path().apply {
                moveTo(cx + sign * unit * 0.19f, cy - unit * 0.23f)
                cubicTo(
                    cx + sign * unit * 0.34f, cy - unit * 0.23f,
                    cx + sign * unit * 0.34f, cy + unit * 0.02f,
                    cx + sign * unit * 0.15f, cy + unit * 0.04f
                )
            }
            drawPath(
                path = handlePath,
                color = goldMid.copy(alpha = 0.94f * glowAlpha),
                style = Stroke(width = handleStroke, cap = StrokeCap.Round)
            )
        }

        // Golden chalice bowl with metallic gradient
        val cupTop = cy - unit * 0.30f
        val cupBottom = cy + unit * 0.11f
        val cupPath = Path().apply {
            moveTo(cx - unit * 0.22f, cupTop)
            lineTo(cx + unit * 0.22f, cupTop)
            cubicTo(
                cx + unit * 0.22f, cy - unit * 0.02f,
                cx + unit * 0.13f, cupBottom,
                cx, cupBottom
            )
            cubicTo(
                cx - unit * 0.13f, cupBottom,
                cx - unit * 0.22f, cy - unit * 0.02f,
                cx - unit * 0.22f, cupTop
            )
            close()
        }
        drawPath(
            path = cupPath,
            brush = Brush.linearGradient(
                colors = listOf(goldBright, goldMid, goldDeep),
                start = Offset(cx - unit * 0.20f, cupTop),
                end = Offset(cx + unit * 0.22f, cupBottom)
            )
        )
        drawPath(
            path = cupPath,
            color = goldBright.copy(alpha = 0.92f * glowAlpha),
            style = Stroke(width = (unit * 0.018f).coerceAtLeast(1.3f), join = StrokeJoin.Round)
        )

        // Trophy rim highlight
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(goldMid, goldBright, goldMid)),
            topLeft = Offset(cx - unit * 0.24f, cupTop - unit * 0.035f),
            size = Size(unit * 0.48f, unit * 0.055f),
            cornerRadius = CornerRadius(unit * 0.028f, unit * 0.028f)
        )

        // Specular highlight arc inside the cup
        drawLine(
            color = Color.White.copy(alpha = 0.55f * glowAlpha),
            start = Offset(cx - unit * 0.13f, cupTop + unit * 0.06f),
            end = Offset(cx - unit * 0.09f, cy - unit * 0.02f),
            strokeWidth = (unit * 0.024f).coerceAtLeast(1.5f),
            cap = StrokeCap.Round
        )

        // Trophy stem & tiered pedestal base
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(goldDeep, goldMid, goldDeep)),
            topLeft = Offset(cx - unit * 0.048f, cupBottom - unit * 0.01f),
            size = Size(unit * 0.096f, unit * 0.16f),
            cornerRadius = CornerRadius(unit * 0.02f, unit * 0.02f)
        )
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(goldDeep, goldBright, goldDeep)),
            topLeft = Offset(cx - unit * 0.15f, cupBottom + unit * 0.13f),
            size = Size(unit * 0.30f, unit * 0.06f),
            cornerRadius = CornerRadius(unit * 0.025f, unit * 0.025f)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF2B2214), Color(0xFF15121A))),
            topLeft = Offset(cx - unit * 0.21f, cupBottom + unit * 0.185f),
            size = Size(unit * 0.42f, unit * 0.095f),
            cornerRadius = CornerRadius(unit * 0.03f, unit * 0.03f)
        )
        drawRoundRect(
            color = goldMid.copy(alpha = 0.80f * glowAlpha),
            topLeft = Offset(cx - unit * 0.21f, cupBottom + unit * 0.185f),
            size = Size(unit * 0.42f, unit * 0.095f),
            cornerRadius = CornerRadius(unit * 0.03f, unit * 0.03f),
            style = Stroke(width = (unit * 0.016f).coerceAtLeast(1.2f))
        )

        // Center star emblem on the chalice
        val starY = cy - unit * 0.11f
        val starR = unit * 0.075f
        val starPath = Path().apply {
            for (p in 0 until 10) {
                val r = if (p % 2 == 0) starR else starR * 0.44f
                val angle = Math.toRadians((-90.0 + p * 36.0))
                val sx = cx + (kotlin.math.cos(angle) * r).toFloat()
                val sy = starY + (kotlin.math.sin(angle) * r).toFloat()
                if (p == 0) moveTo(sx, sy) else lineTo(sx, sy)
            }
            close()
        }
        drawPath(
            path = starPath,
            color = if (connected) InfinityColors.Success else Color.White.copy(alpha = 0.92f * glowAlpha)
        )

        // Crisp 4-point sparkle glints around the trophy
        val glints = listOf(
            Triple(cx - unit * 0.34f, cy - unit * 0.32f, unit * 0.042f),
            Triple(cx + unit * 0.36f, cy - unit * 0.28f, unit * 0.036f),
            Triple(cx + unit * 0.30f, cy + unit * 0.20f, unit * 0.028f)
        )
        glints.forEach { (gx, gy, gr) ->
            drawLine(
                color = goldBright.copy(alpha = 0.90f * glowAlpha),
                start = Offset(gx - gr, gy),
                end = Offset(gx + gr, gy),
                strokeWidth = (unit * 0.014f).coerceAtLeast(1.1f),
                cap = StrokeCap.Round
            )
            drawLine(
                color = goldBright.copy(alpha = 0.90f * glowAlpha),
                start = Offset(gx, gy - gr),
                end = Offset(gx, gy + gr),
                strokeWidth = (unit * 0.014f).coerceAtLeast(1.1f),
                cap = StrokeCap.Round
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
    val secondaryRomDisplay = remember(settings.secondaryRomRootPath, settings.secondaryRomRootTreeUri) {
        if (settings.hasSecondaryRomRoot) {
            formatReadableStoragePath(settings.secondaryRomRootPath, settings.secondaryRomRootTreeUri)
        } else null
    }
    val rowSpacing = UiTokens.wizardRowSpacing(compactWidth)
    val launchRowIndex = 2

    val displayDetail = if (settings.screenMode == ScreenMode.AUTO_DUAL) {
        "Dual-Screen"
    } else {
        "Single-Screen"
    }
    val permsDetail = buildString {
        append(if (perms.allFilesAccess) "Folders OK" else "Folders Needed")
        append(if (uiState.isDefaultHomeLauncher) " • Default Home" else " • Home Optional")
    }
    val storageDetail = buildString {
        if (secondaryRomDisplay != null) {
            append("2 Folders Ready")
        } else {
            append(romDisplay)
        }
        if (wiz.createConsoleSubfolders) {
            append(" • ES-DE (${wiz.esdeFolderTarget.label})")
        }
    }
    val playersDetail = if (detectedCount > 0) {
        "$detectedCount ${if (detectedCount == 1) "console" else "consoles"} matched"
    } else {
        "Auto-assign ready on scan"
    }
    val onlineDetail = when {
        uiState.rommState.isConnected && uiState.raState.isLoggedIn -> "RomM & RetroAchievements Active"
        uiState.rommState.isConnected -> "RomM Server Connected"
        uiState.raState.isLoggedIn -> "RetroAchievements (${uiState.raState.username})"
        else -> "Optional — connect anytime"
    }
    val soundControlsDetail = buildString {
        append(if (settings.homeMusicEnabled) "Music ${(settings.musicVolume * 100f).toInt()}%" else "Music Off")
        append(" • ${glyphStyleDisplayName(settings.buttonGlyphStyle)} Glyphs")
    }

    WizardStepScaffold(
        compact = compact,
        scrollable = false,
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
                    text = "Select any checklist pill above to jump back & edit before launching",
                    style = MaterialTheme.typography.labelSmall.copy(lineHeight = 13.5.sp),
                    color = InfinityColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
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
                        },
                        modifier = Modifier.testTag("wizard_launch_fe_button")
                    )
                }
            }
        }
    ) {
        // Cinematic Launch Hero Banner (zero toggles — sleek console readiness showcase)
        InfinityCard(
            isHighlighted = true,
            accent = InfinityColors.NeonCyan,
            cornerRadius = 18.dp,
            containerColor = InfinityColors.semanticGlassTop(InfinityColors.NeonCyan, 0.24f),
            containerBottomColor = InfinityColors.semanticGlassBottom(InfinityColors.CyberPurple, strength = 0.20f),
            restingBorderColor = InfinityColors.NeonCyan.copy(alpha = 0.65f),
            restingSecondaryBorderColor = InfinityColors.Success.copy(alpha = 0.44f),
            contentPadding = PaddingValues(
                horizontal = if (compact) 14.dp else 20.dp,
                vertical = if (compact) 10.dp else 14.dp
            ),
            modifier = Modifier
                .weight(1.20f)
                .fillMaxWidth()
                .testTag("wizard_ready_hero_banner")
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 14.dp else 20.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(start = 4.dp)
                ) {
                    InfinityBrandMark(
                        width = if (compact) 72.dp else 94.dp,
                        height = if (compact) 40.dp else 52.dp,
                        accent = InfinityColors.NeonCyan,
                        showAmbientHalo = true,
                        contentDescriptionText = "Infinity Launch Emblem"
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "All Systems Ready",
                            style = if (compact) {
                                MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = InfinityDisplayFont,
                                    fontSize = 19.sp
                                )
                            } else {
                                MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = InfinityDisplayFont,
                                    fontSize = 23.sp
                                )
                            },
                            fontWeight = FontWeight.ExtraBold,
                            color = InfinityColors.TextPrimary,
                            maxLines = 1
                        )
                        InfinityPillBadge(
                            text = "AUTO-SCAN ON LAUNCH",
                            accent = InfinityColors.Success,
                            filled = true,
                            compact = true
                        )
                        if (wiz.createConsoleSubfolders) {
                            InfinityPillBadge(
                                text = "ES-DE FOLDERS",
                                accent = InfinityColors.WizardTeal,
                                filled = false,
                                compact = true
                            )
                        }
                    }
                    Text(
                        text = if (wiz.createConsoleSubfolders) {
                            "Launching creates your ES-DE console folders safely and scans your games right away. Artwork scraping stays manual so your library opens fast."
                        } else {
                            "Launching scans your game folders automatically and opens straight into your library. Artwork scraping stays manual whenever you are ready."
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = if (compact) 11.sp else 12.5.sp,
                            lineHeight = if (compact) 15.sp else 17.5.sp
                        ),
                        color = InfinityColors.TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Row 0 of Clickable Summary Checklist Pills: Steps 2, 3, 4
        Row(
            modifier = Modifier
                .weight(0.90f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(rowSpacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val (i0, f0) = scope.register("sum_display", row = 0, col = 0) { viewModel.setWizardStep(2) }
            SummaryCheckTile(
                focusKey = "wiz_sum_disp",
                icon = Icons.Rounded.DisplaySettings,
                title = "Screen Mode",
                detail = displayDetail,
                accent = InfinityColors.WizardSky,
                isFocused = f0,
                isControllerMode = scope.isControllerMode,
                compactWidth = compactWidth,
                compact = compact,
                onFocused = { scope.onSelectIndex(i0) },
                onClick = {
                    viewModel.onTouchInput()
                    viewModel.setWizardStep(2)
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("wizard_summary_step2_tile")
            )

            val (i1, f1) = scope.register("sum_perms", row = 0, col = 1) { viewModel.setWizardStep(3) }
            SummaryCheckTile(
                focusKey = "wiz_sum_perms",
                icon = Icons.Rounded.Security,
                title = "Permissions & Home",
                detail = permsDetail,
                accent = if (perms.allFilesAccess) InfinityColors.Success else InfinityColors.Danger,
                isFocused = f1,
                isControllerMode = scope.isControllerMode,
                compactWidth = compactWidth,
                compact = compact,
                onFocused = { scope.onSelectIndex(i1) },
                onClick = {
                    viewModel.onTouchInput()
                    viewModel.setWizardStep(3)
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("wizard_summary_step3_tile")
            )

            val (i2, f2) = scope.register("sum_storage", row = 0, col = 2) { viewModel.setWizardStep(4) }
            SummaryCheckTile(
                focusKey = "wiz_sum_storage",
                icon = Icons.Rounded.FolderCopy,
                title = "Game Folders",
                detail = storageDetail,
                accent = InfinityColors.WizardTeal,
                isFocused = f2,
                isControllerMode = scope.isControllerMode,
                compactWidth = compactWidth,
                compact = compact,
                onFocused = { scope.onSelectIndex(i2) },
                onClick = {
                    viewModel.onTouchInput()
                    viewModel.setWizardStep(4)
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("wizard_summary_step4_tile")
            )
        }

        // Row 1 of Clickable Summary Checklist Pills: Steps 5, 6, 7
        val onlineAccent = if (uiState.raState.isLoggedIn && !uiState.rommState.isConnected) {
            InfinityColors.TrophyGold
        } else {
            InfinityColors.CyberPurple
        }
        Row(
            modifier = Modifier
                .weight(0.90f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(rowSpacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val (i3, f3) = scope.register("sum_players", row = 1, col = 0) { viewModel.setWizardStep(5) }
            SummaryCheckTile(
                focusKey = "wiz_sum_players",
                icon = Icons.Rounded.SportsEsports,
                title = "Game Players",
                detail = playersDetail,
                accent = InfinityColors.WizardCoral,
                isFocused = f3,
                isControllerMode = scope.isControllerMode,
                compactWidth = compactWidth,
                compact = compact,
                onFocused = { scope.onSelectIndex(i3) },
                onClick = {
                    viewModel.onTouchInput()
                    viewModel.setWizardStep(5)
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("wizard_summary_step5_tile")
            )

            val (i4, f4) = scope.register("sum_online", row = 1, col = 1) { viewModel.setWizardStep(6) }
            SummaryCheckTile(
                focusKey = "wiz_sum_online",
                icon = Icons.Rounded.CloudDone,
                title = "Online Accounts",
                detail = onlineDetail,
                accent = onlineAccent,
                isFocused = f4,
                isControllerMode = scope.isControllerMode,
                compactWidth = compactWidth,
                compact = compact,
                onFocused = { scope.onSelectIndex(i4) },
                onClick = {
                    viewModel.onTouchInput()
                    viewModel.setWizardStep(6)
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("wizard_summary_step6_tile")
            )

            val (i5, f5) = scope.register("sum_sound_controls", row = 1, col = 2) { viewModel.setWizardStep(7) }
            SummaryCheckTile(
                focusKey = "wiz_sum_sound_controls",
                icon = Icons.Rounded.Tune,
                title = "Sound & Controls",
                detail = soundControlsDetail,
                accent = InfinityColors.WizardRose,
                isFocused = f5,
                isControllerMode = scope.isControllerMode,
                compactWidth = compactWidth,
                compact = compact,
                onFocused = { scope.onSelectIndex(i5) },
                onClick = {
                    viewModel.onTouchInput()
                    viewModel.setWizardStep(7)
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("wizard_summary_step7_tile")
            )
        }
    }
}

@Composable
private fun SummaryCheckTile(
    focusKey: String,
    icon: ImageVector,
    title: String,
    detail: String,
    accent: Color,
    isFocused: Boolean,
    isControllerMode: Boolean,
    compactWidth: Boolean,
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
        focusedScale = 1.025f,
        containerColor = InfinityColors.semanticGlassTop(accent, 0.20f),
        containerBottomColor = InfinityColors.semanticGlassBottom(accent, strength = 0.12f),
        restingBorderColor = accent.copy(alpha = 0.52f),
        bringIntoViewOnFocus = false,
        onFocused = onFocused,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .focusProperties { canFocus = false }
                .clickable(onClick = onClick)
                .padding(
                    horizontal = UiTokens.wizardCardHorizontalPadding(compactWidth),
                    vertical = if (compact) 5.dp else 7.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            InfinityIconBadge(
                icon = icon,
                accent = accent,
                isFocused = true,
                size = if (compact) 26.dp else 30.dp,
                iconSize = if (compact) 14.dp else 16.dp
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 1.dp, end = 2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = if (compact) 11.sp else 12.sp,
                            lineHeight = if (compact) 13.sp else 14.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    InfinityPillBadge(
                        text = "EDIT",
                        accent = if (isFocused) accent else InfinityColors.TextMuted,
                        filled = isFocused,
                        compact = true
                    )
                }
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (compact) 9.5.sp else 10.sp,
                        lineHeight = if (compact) 12.sp else 13.sp
                    ),
                    color = InfinityColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
