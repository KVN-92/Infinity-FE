package com.infinityfe.app.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.MultiDiscEntry
import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.prefs.GameCompletionStatus
import com.infinityfe.app.data.prefs.GameDisplayTarget
import com.infinityfe.app.data.prefs.hasChildProfile
import com.infinityfe.app.data.prefs.parseCsvPaths
import com.infinityfe.app.emulator.RaRomHashStatus
import com.infinityfe.app.retroachievements.RaGameProgressSummary
import com.infinityfe.app.storage.RomStorageAndArchiveManager
import com.infinityfe.app.storage.RomStorageTier
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GameDetailPowerSections(
    game: GameEntity,
    settings: AppSettings,
    matchedRaSummary: RaGameProgressSummary?,
    raHashStatus: RaRomHashStatus?,
    multiDiscSiblings: List<MultiDiscEntry>,
    gameplayScreenshots: List<String>,
    isBusyStorageOperation: Boolean,
    buttonGlyphStyle: ButtonGlyphStyle,
    activeTextEditId: String?,
    onBeginTextEdit: (String) -> Unit,
    onEndTextEdit: (String?) -> Unit,
    onTouchInput: () -> Unit,
    onSetCompletionStatus: (GameCompletionStatus) -> Unit,
    onSetDisplayTarget: (GameDisplayTarget) -> Unit,
    onToggleChildAllowed: (Int) -> Unit,
    onOpenMatchedRaSet: () -> Unit,
    onAttachReferenceImage: (Uri) -> Unit,
    onRemoveReferenceImage: (String) -> Unit,
    onMoveBetweenRoots: () -> Unit,
    onGenerateM3u: () -> Unit,
    onDeleteRomAndRecord: () -> Unit,
    onSaveCustomMetadata: (
        title: String,
        sortTitle: String,
        genre: String?,
        releaseDate: String?,
        developer: String?,
        region: String?
    ) -> Unit,
    onSaveRetroArchConfigPath: (String?) -> Unit,
    onOpenLaunchInspector: () -> Unit
) {
    val accent = LocalAccentColor.current
    val context = LocalContext.current
    val currentStatus = remember(game.completionStatus) {
        GameCompletionStatus.fromRaw(game.completionStatus)
    }
    val currentDisplayTarget = remember(game.preferredDisplayTarget) {
        GameDisplayTarget.fromRaw(game.preferredDisplayTarget)
    }
    val storageTier = remember(game.romPath, game.romUri, settings.romRootPath, settings.secondaryRomRootPath) {
        RomStorageAndArchiveManager.detectStorageTier(game, settings)
    }
    val canMoveRoots = remember(game.romPath, settings.romRootPath, settings.secondaryRomRootPath) {
        RomStorageAndArchiveManager.canMoveBetweenConfiguredRoots(game, settings)
    }
    val referenceImages = remember(game.referenceImagePathsCsv) {
        parseCsvPaths(game.referenceImagePathsCsv)
    }
    val destructiveLocked = settings.isDestructiveActionsLocked

    val pickRefImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onAttachReferenceImage(uri)
        }
    }

    // 1. Backlog Completion Status
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        InfinitySectionHeader(
            title = "Backlog Status",
            badgeText = currentStatus.displayLabel.uppercase(),
            accent = accent
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            GameCompletionStatus.entries.forEach { st ->
                val selected = st == currentStatus
                val statusAccent = completionStatusColor(st, accent)
                ConsoleOsPill(
                    label = st.displayLabel,
                    selected = selected,
                    accent = statusAccent,
                    onClick = { onSetCompletionStatus(st) }
                )
            }
        }
    }

    // 2. Matched RetroAchievements Progress & MD5 Verification Badge
    if (matchedRaSummary != null || raHashStatus != null) {
        InfinityCard(
            accent = InfinityColors.TrophyGold,
            contentPadding = PaddingValues(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("detail_ra_mastery_card")
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = InfinityColors.TrophyGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = matchedRaSummary?.title ?: "RetroAchievements Verification",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (matchedRaSummary != null) {
                        InfinityCard(
                            onClick = onOpenMatchedRaSet,
                            accent = InfinityColors.TrophyGold,
                            cornerRadius = 999.dp,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("detail_open_ra_set_button")
                        ) {
                            Text(
                                text = "View Trophies",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TrophyGold
                            )
                        }
                    }
                }

                if (matchedRaSummary != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${matchedRaSummary.bestEarnedCount} / ${matchedRaSummary.maxPossible} unlocked",
                            style = MaterialTheme.typography.bodySmall,
                            color = InfinityColors.TextSecondary
                        )
                        InfinityPillBadge(
                            text = "${matchedRaSummary.completionPercentInt}%",
                            accent = InfinityColors.TrophyGold,
                            compact = true,
                            monospace = true
                        )
                    }
                    LinearProgressIndicator(
                        progress = { matchedRaSummary.completionFraction },
                        color = InfinityColors.TrophyGold,
                        trackColor = InfinityColors.TrackGraphite,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                }

                if (raHashStatus != null) {
                    val (hashLabel, hashColor) = when (raHashStatus) {
                        is RaRomHashStatus.VerifiedMatch ->
                            "RA MD5 Verified (Set #${raHashStatus.raGameId})" to InfinityColors.EnabledGreen
                        RaRomHashStatus.UnrecognizedDump ->
                            "MD5 Not Linked on RetroAchievements (Possible Bad Dump / Romhack)" to InfinityColors.Warning
                        is RaRomHashStatus.CheckUnavailable ->
                            "RA Hash Check: ${raHashStatus.reason}" to InfinityColors.TextMuted
                    }
                    InfinityPillBadge(
                        text = hashLabel,
                        leadingIcon = Icons.Rounded.Verified,
                        accent = hashColor,
                        compact = true
                    )
                }
            }
        }
    }

    // 3. Per-Game Target Display Override (Dual-Screen Thor)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        InfinitySectionHeader(title = "Launch Screen Target", accent = accent)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            GameDisplayTarget.entries.forEach { target ->
                ConsoleOsPill(
                    label = target.displayLabel,
                    selected = target == currentDisplayTarget,
                    accent = accent,
                    onClick = { onSetDisplayTarget(target) }
                )
            }
        }
    }

    // 4. Child Mode Allowlist Pills (Parent Mode only)
    if (!destructiveLocked) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            InfinitySectionHeader(
                title = "Child Mode Allowlist",
                subtitle = "Allow this game per child profile",
                accent = InfinityColors.WizardCoral
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                settings.childProfiles.forEachIndexed { idx, profile ->
                    val allowed = game.childAllowedMask.hasChildProfile(idx)
                    val pColor = InfinityColors.parseHexColorOrNull(profile.accentHex)
                        ?: InfinityColors.WizardCoral
                    InfinityCard(
                        isSelected = allowed,
                        accent = pColor,
                        cornerRadius = 999.dp,
                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                        onClick = { onToggleChildAllowed(idx) },
                        modifier = Modifier.testTag("detail_child_allow_pill_$idx")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChildCare,
                                contentDescription = null,
                                tint = if (allowed) InfinityColors.EnabledGreen else InfinityColors.TextMuted,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (allowed) "${profile.name} ✓" else profile.name,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (allowed) InfinityColors.TextPrimary else InfinityColors.TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }

    // 5. Reference Maps, Manuals & Move-Lists + Matched Gameplay Screenshots
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            InfinitySectionHeader(
                title = "Maps, Guides & Gameplay Shots",
                badgeText = "${referenceImages.size + gameplayScreenshots.size}",
                accent = accent,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            InfinityCard(
                onClick = {
                    pickRefImageLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                accent = accent,
                cornerRadius = 999.dp,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                modifier = Modifier.testTag("detail_add_reference_map_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "+ Map / Guide",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary
                    )
                }
            }
        }

        if (referenceImages.isEmpty() && gameplayScreenshots.isEmpty()) {
            Text(
                text = "Attach world maps, move lists, or manuals to view zoomable on Bottom Screen while playing.",
                style = MaterialTheme.typography.bodySmall,
                color = InfinityColors.TextMuted
            )
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(referenceImages, key = { "ref_img_$it" }) { imgPath ->
                    Box(
                        modifier = Modifier
                            .size(width = 132.dp, height = 84.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(InfinityColors.ObsidianContainer)
                            .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    ) {
                        val req = remember(imgPath) { artworkImageRequest(context, imgPath, 320, 220) }
                        if (req != null) {
                            AsyncImage(
                                model = req,
                                contentDescription = "Reference Guide",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        InfinityPillBadge(
                            text = "MAP",
                            accent = accent,
                            compact = true,
                            filled = true,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(4.dp)
                        )
                        if (!destructiveLocked) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(22.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color.Black.copy(alpha = 0.72f))
                                    .clickable { onRemoveReferenceImage(imgPath) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove Map",
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
                items(gameplayScreenshots, key = { "shot_img_$it" }) { shotPath ->
                    Box(
                        modifier = Modifier
                            .size(width = 132.dp, height = 84.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(InfinityColors.ObsidianContainer)
                            .border(1.dp, InfinityColors.HairlineBorder, RoundedCornerShape(10.dp))
                    ) {
                        val req = remember(shotPath) { artworkImageRequest(context, shotPath, 320, 220) }
                        if (req != null) {
                            AsyncImage(
                                model = req,
                                contentDescription = "Gameplay Screenshot",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        InfinityPillBadge(
                            text = "SHOT",
                            accent = InfinityColors.EnabledGreen,
                            compact = true,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(4.dp)
                        )
                    }
                }
            }
        }
    }

    // 6. Dual-Storage Management, Multi-Disc M3U & Delete ROM
    var confirmDeleteArmed by remember(game.id) { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        InfinitySectionHeader(
            title = "Storage & Multi-Disc",
            badgeText = storageTier.badgeLabel,
            accent = if (storageTier == RomStorageTier.SD_CARD) InfinityColors.TrophyGold else accent
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            InfinityPillBadge(
                text = "${storageTier.badgeLabel} • ${formatBytes(game.fileSizeBytes)}",
                leadingIcon = Icons.Rounded.SdStorage,
                accent = accent,
                monospace = true
            )

            if (multiDiscSiblings.size > 1 && !destructiveLocked) {
                ConsoleOsActionButton(
                    label = "Generate .M3U (${multiDiscSiblings.size} Discs)",
                    leadingIcon = Icons.Rounded.Album,
                    accent = InfinityColors.EnabledGreen,
                    primary = false,
                    compact = true,
                    enabled = !isBusyStorageOperation,
                    onClick = onGenerateM3u
                )
            }

            if (canMoveRoots && !destructiveLocked) {
                val destLabel = if (storageTier == RomStorageTier.SD_CARD) "Move to Internal" else "Move to 2nd Folder / SD"
                ConsoleOsActionButton(
                    label = if (isBusyStorageOperation) "Moving..." else destLabel,
                    leadingIcon = Icons.AutoMirrored.Rounded.DriveFileMove,
                    accent = accent,
                    primary = false,
                    compact = true,
                    enabled = !isBusyStorageOperation,
                    onClick = onMoveBetweenRoots,
                    modifier = Modifier.testTag("detail_move_storage_button")
                )
            }

            if (!destructiveLocked) {
                ConsoleOsActionButton(
                    label = if (confirmDeleteArmed) "Tap Again to Delete ROM" else "Delete ROM",
                    leadingIcon = Icons.Rounded.DeleteForever,
                    accent = InfinityColors.Danger,
                    primary = confirmDeleteArmed,
                    compact = true,
                    enabled = !isBusyStorageOperation,
                    onClick = {
                        if (!confirmDeleteArmed) {
                            confirmDeleteArmed = true
                        } else {
                            confirmDeleteArmed = false
                            onDeleteRomAndRecord()
                        }
                    },
                    modifier = Modifier.testTag("detail_delete_rom_button")
                )
            }
        }
    }

    // 7. Inline Custom Metadata Editor + RetroArch Config & Launch Command Inspector
    var showMetadataEditor by remember(game.id) { mutableStateOf(false) }
    var showAdvancedConfig by remember(game.id) { mutableStateOf(false) }

    var titleDraft by remember(game.id, game.title) { mutableStateOf(game.title) }
    var sortTitleDraft by remember(game.id, game.sortTitle) { mutableStateOf(game.sortTitle) }
    var genreDraft by remember(game.id, game.genre) { mutableStateOf(game.genre.orEmpty()) }
    var yearDraft by remember(game.id, game.releaseDate) { mutableStateOf(game.releaseDate.orEmpty()) }
    var devDraft by remember(game.id, game.developer) { mutableStateOf(game.developer.orEmpty()) }
    var regionDraft by remember(game.id, game.region) { mutableStateOf(game.region.orEmpty()) }
    var raCfgDraft by remember(game.id, game.retroArchConfigPath) {
        mutableStateOf(game.retroArchConfigPath.orEmpty())
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    ) {
        if (!destructiveLocked) {
            ConsoleOsActionButton(
                label = if (showMetadataEditor) "Hide Metadata Editor" else "Edit Metadata",
                leadingIcon = Icons.Rounded.Edit,
                accent = accent,
                primary = showMetadataEditor,
                compact = true,
                onClick = { showMetadataEditor = !showMetadataEditor },
                modifier = Modifier.testTag("detail_toggle_metadata_editor")
            )
            ConsoleOsActionButton(
                label = "RetroArch .cfg",
                leadingIcon = Icons.Rounded.Tune,
                accent = InfinityColors.HolographicViolet,
                primary = showAdvancedConfig,
                compact = true,
                onClick = { showAdvancedConfig = !showAdvancedConfig },
                modifier = Modifier.testTag("detail_toggle_ra_cfg")
            )
        }
        ConsoleOsActionButton(
            label = "Inspect Launch Command",
            leadingIcon = Icons.Rounded.Code,
            accent = accent,
            primary = false,
            compact = true,
            onClick = onOpenLaunchInspector,
            modifier = Modifier.testTag("detail_inspect_launch_button")
        )
    }

    AnimatedVisibility(visible = showMetadataEditor && !destructiveLocked) {
        InfinityCard(
            accent = accent,
            contentPadding = PaddingValues(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("detail_inline_metadata_editor")
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Custom Metadata (Protected from Rescans)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary
                )
                ControllerTextFieldRow(
                    fieldId = "meta_title_${game.id}",
                    label = "Display Title",
                    value = titleDraft,
                    onValueChange = { titleDraft = it },
                    activeTextEditId = activeTextEditId,
                    onBeginEdit = onBeginTextEdit,
                    onEndEdit = onEndTextEdit,
                    isFocused = activeTextEditId == "meta_title_${game.id}",
                    buttonGlyphStyle = buttonGlyphStyle,
                    onTouchInput = onTouchInput
                )
                ControllerTextFieldRow(
                    fieldId = "meta_sort_${game.id}",
                    label = "Sort Title",
                    value = sortTitleDraft,
                    onValueChange = { sortTitleDraft = it },
                    activeTextEditId = activeTextEditId,
                    onBeginEdit = onBeginTextEdit,
                    onEndEdit = onEndTextEdit,
                    isFocused = activeTextEditId == "meta_sort_${game.id}",
                    buttonGlyphStyle = buttonGlyphStyle,
                    onTouchInput = onTouchInput
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.weight(1f)) {
                        ControllerTextFieldRow(
                            fieldId = "meta_genre_${game.id}",
                            label = "Genre",
                            value = genreDraft,
                            onValueChange = { genreDraft = it },
                            activeTextEditId = activeTextEditId,
                            onBeginEdit = onBeginTextEdit,
                            onEndEdit = onEndTextEdit,
                            isFocused = activeTextEditId == "meta_genre_${game.id}",
                            buttonGlyphStyle = buttonGlyphStyle,
                            placeholder = "RPG, Action...",
                            onTouchInput = onTouchInput
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        ControllerTextFieldRow(
                            fieldId = "meta_year_${game.id}",
                            label = "Release Year",
                            value = yearDraft,
                            onValueChange = { yearDraft = it },
                            activeTextEditId = activeTextEditId,
                            onBeginEdit = onBeginTextEdit,
                            onEndEdit = onEndTextEdit,
                            isFocused = activeTextEditId == "meta_year_${game.id}",
                            buttonGlyphStyle = buttonGlyphStyle,
                            placeholder = "1998",
                            onTouchInput = onTouchInput
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.weight(1f)) {
                        ControllerTextFieldRow(
                            fieldId = "meta_dev_${game.id}",
                            label = "Developer",
                            value = devDraft,
                            onValueChange = { devDraft = it },
                            activeTextEditId = activeTextEditId,
                            onBeginEdit = onBeginTextEdit,
                            onEndEdit = onEndTextEdit,
                            isFocused = activeTextEditId == "meta_dev_${game.id}",
                            buttonGlyphStyle = buttonGlyphStyle,
                            onTouchInput = onTouchInput
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        ControllerTextFieldRow(
                            fieldId = "meta_region_${game.id}",
                            label = "Region",
                            value = regionDraft,
                            onValueChange = { regionDraft = it },
                            activeTextEditId = activeTextEditId,
                            onBeginEdit = onBeginTextEdit,
                            onEndEdit = onEndTextEdit,
                            isFocused = activeTextEditId == "meta_region_${game.id}",
                            buttonGlyphStyle = buttonGlyphStyle,
                            placeholder = "USA, JPN, Hack...",
                            onTouchInput = onTouchInput
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    ConsoleOsActionButton(
                        label = "Save Metadata",
                        accent = InfinityColors.EnabledGreen,
                        primary = true,
                        compact = true,
                        onClick = {
                            onSaveCustomMetadata(
                                titleDraft,
                                sortTitleDraft,
                                genreDraft.ifBlank { null },
                                yearDraft.ifBlank { null },
                                devDraft.ifBlank { null },
                                regionDraft.ifBlank { null }
                            )
                            showMetadataEditor = false
                        },
                        modifier = Modifier.testTag("detail_save_metadata_button")
                    )
                }
            }
        }
    }

    AnimatedVisibility(visible = showAdvancedConfig && !destructiveLocked) {
        InfinityCard(
            accent = InfinityColors.HolographicViolet,
            contentPadding = PaddingValues(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Per-Game RetroArch Config Override (CONFIGFILE)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary
                )
                ControllerTextFieldRow(
                    fieldId = "ra_cfg_path_${game.id}",
                    label = "Custom .cfg Path",
                    value = raCfgDraft,
                    onValueChange = { raCfgDraft = it },
                    activeTextEditId = activeTextEditId,
                    onBeginEdit = onBeginTextEdit,
                    onEndEdit = onEndTextEdit,
                    isFocused = activeTextEditId == "ra_cfg_path_${game.id}",
                    buttonGlyphStyle = buttonGlyphStyle,
                    placeholder = "/storage/emulated/0/RetroArch/config/custom.cfg",
                    onTouchInput = onTouchInput
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.align(Alignment.End)
                ) {
                    if (raCfgDraft.isNotBlank()) {
                        ConsoleOsActionButton(
                            label = "Clear",
                            accent = InfinityColors.Warning,
                            primary = false,
                            compact = true,
                            onClick = {
                                raCfgDraft = ""
                                onSaveRetroArchConfigPath(null)
                            }
                        )
                    }
                    ConsoleOsActionButton(
                        label = "Save .cfg Override",
                        accent = InfinityColors.HolographicViolet,
                        primary = true,
                        compact = true,
                        onClick = {
                            onSaveRetroArchConfigPath(raCfgDraft.trim().ifBlank { null })
                            showAdvancedConfig = false
                        }
                    )
                }
            }
        }
    }
}

fun completionStatusColor(status: GameCompletionStatus, defaultAccent: Color): Color = when (status) {
    GameCompletionStatus.UNPLAYED -> InfinityColors.TextSecondary
    GameCompletionStatus.PLAYING -> defaultAccent
    GameCompletionStatus.BEATEN -> InfinityColors.EnabledGreen
    GameCompletionStatus.COMPLETED_100 -> InfinityColors.TrophyGold
    GameCompletionStatus.DROPPED -> InfinityColors.Danger
}
