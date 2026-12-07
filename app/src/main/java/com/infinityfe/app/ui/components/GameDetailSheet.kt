package com.infinityfe.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.infinityfe.app.data.db.CollectionWithCount
import com.infinityfe.app.data.db.CustomEmulatorEntity
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.ModalGamepadCommand
import com.infinityfe.app.emulator.GroupedEmulatorOptions
import com.infinityfe.app.emulator.RomAccessStatus
import com.infinityfe.app.emulator.RomVerificationReport
import com.infinityfe.app.emulator.RomVerifier
import com.infinityfe.app.emulator.SystemEmulatorScanResult
import com.infinityfe.app.emulator.buildGroupedEmulatorOptions
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GameDetailDialog(
    game: GameEntity,
    platform: PlatformEntity?,
    collections: List<CollectionWithCount>,
    gameCollectionIds: Set<Long>,
    customEmulators: List<CustomEmulatorEntity>,
    installedPackages: Set<String>,
    inputMode: InputMode = InputMode.CONTROLLER,
    focusIndex: Int = 0,
    prompts: List<ButtonPrompt> = emptyList(),
    onTouchInput: () -> Unit = {},
    onDismiss: () -> Unit,
    onLaunch: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleHidden: () -> Unit,
    onUpdateNotes: (String) -> Unit,
    onSelectEmulatorOverride: (String?) -> Unit,
    onSelectManualAppOverride: ((AndroidAppInfo) -> Unit)? = null,
    onSelectManualCoreOverride: ((String, String?) -> Unit)? = null,
    onPickCoreFile: (((String) -> Unit) -> Unit)? = null,
    emulatorScanResult: SystemEmulatorScanResult = SystemEmulatorScanResult(),
    installedAndroidApps: List<AndroidAppInfo> = emptyList(),
    onToggleCollection: (Long, Boolean) -> Unit,
    onCreateCollection: (String) -> Unit,
    onScrapeGame: (String?) -> Unit,
    onPickCustomArtwork: (String) -> Unit,
    romVerification: RomVerificationReport? = null,
    isVerifyingRom: Boolean = false,
    onVerifyRom: () -> Unit = {},
    buttonGlyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.XBOX,
    activeTextEditId: String? = null,
    activeOverlayModalKey: String? = null,
    modalActionNonce: Int = 0,
    modalLastAction: ModalGamepadCommand? = null,
    onSetActiveOverlayModal: (String?) -> Unit = {},
    onBeginTextEdit: (String) -> Unit = {},
    onEndTextEdit: (String?) -> Unit = {}
) {
    val accent = LocalAccentColor.current
    val isControllerMode = inputMode == InputMode.CONTROLLER
    var notesDraft by remember(game.id, game.notes) { mutableStateOf(game.notes) }
    var scrapeQuery by remember(game.id) { mutableStateOf(game.title) }
    var showNewCollection by remember { mutableStateOf(false) }

    val groupedEmulators = remember(
        game.platformId,
        platform?.defaultEmulatorId,
        customEmulators,
        installedPackages,
        emulatorScanResult
    ) {
        buildGroupedEmulatorOptions(
            platformId = game.platformId,
            platformDefaultId = platform?.defaultEmulatorId,
            customEmulators = customEmulators,
            installedPackages = installedPackages,
            autoTitle = "Platform Default",
            scanResult = emulatorScanResult
        )
    }

    ConsoleModalBackdrop(
        onDismiss = onDismiss,
        onTouchInput = onTouchInput,
        maxWidthDp = 960,
        maxHeightFraction = 0.92f
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.changes.any { it.pressed }) {
                                onTouchInput()
                            }
                        }
                    }
                }
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useTwoColumn = maxWidth >= 560.dp

                Column(modifier = Modifier.fillMaxSize()) {
                    if (useTwoColumn) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            // Left Column: Hero cover, title, stats, primary actions
                            Column(
                                modifier = Modifier
                                    .weight(0.38f)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                DetailHeroHeader(
                                    game = game,
                                    platform = platform,
                                    accent = accent,
                                    heroHeightDp = 128,
                                    showCloseButton = false,
                                    onDismiss = onDismiss
                                )

                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    DetailActionSection(
                                        game = game,
                                        accent = accent,
                                        isControllerMode = isControllerMode,
                                        focusIndex = focusIndex,
                                        onLaunch = onLaunch,
                                        onToggleFavorite = onToggleFavorite,
                                        onToggleHidden = onToggleHidden
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        StatBadge("Playtime", formatPlaytime(game.playtimeSeconds), Modifier.weight(1f))
                                        StatBadge("Runs", "${game.launchCount}", Modifier.weight(1f))
                                    }
                                    StatBadge("Genre", game.genre ?: "—", Modifier.fillMaxWidth())
                                }
                            }

                            VerticalDivider(
                                thickness = 1.dp,
                                color = InfinityColors.BorderSubtle,
                                modifier = Modifier.fillMaxHeight().width(1.dp)
                            )

                            // Right Column: Synopsis, Emulators, Collections, Notes, Artwork
                            Column(
                                modifier = Modifier
                                    .weight(0.62f)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState())
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (!isControllerMode) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Game Details & Configuration",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = InfinityColors.TextSecondary
                                        )
                                        IconButton(
                                            onClick = onDismiss,
                                            modifier = Modifier
                                                .size(32.dp)
                                                .testTag("detail_close_button")
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(InfinityColors.SurfaceElevated)
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = InfinityColors.TextPrimary, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }

                                DetailConfigBody(
                                    game = game,
                                    collections = collections,
                                    gameCollectionIds = gameCollectionIds,
                                    groupedEmulators = groupedEmulators,
                                    isControllerMode = isControllerMode,
                                    focusIndex = focusIndex,
                                    accent = accent,
                                    notesDraft = notesDraft,
                                    onNotesDraftChange = { notesDraft = it },
                                    scrapeQuery = scrapeQuery,
                                    onScrapeQueryChange = { scrapeQuery = it },
                                    onOpenEmulatorPicker = { onSetActiveOverlayModal("detail_emulator_picker") },
                                    onToggleCollection = onToggleCollection,
                                    onOpenNewCollection = { showNewCollection = true },
                                    onUpdateNotes = onUpdateNotes,
                                    onScrapeGame = onScrapeGame,
                                    onPickCustomArtwork = onPickCustomArtwork,
                                    romVerification = romVerification,
                                    isVerifyingRom = isVerifyingRom,
                                    onVerifyRom = onVerifyRom,
                                    buttonGlyphStyle = buttonGlyphStyle,
                                    activeTextEditId = activeTextEditId,
                                    onBeginTextEdit = onBeginTextEdit,
                                    onEndTextEdit = onEndTextEdit,
                                    onTouchInput = onTouchInput
                                )
                            }
                        }
                    } else {
                        // Compact single-column layout (e.g., AYN Thor 3.92" bottom screen)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                        ) {
                            DetailHeroHeader(
                                game = game,
                                platform = platform,
                                accent = accent,
                                heroHeightDp = 112,
                                showCloseButton = !isControllerMode,
                                onDismiss = onDismiss
                            )

                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                DetailActionSection(
                                    game = game,
                                    accent = accent,
                                    isControllerMode = isControllerMode,
                                    focusIndex = focusIndex,
                                    onLaunch = onLaunch,
                                    onToggleFavorite = onToggleFavorite,
                                    onToggleHidden = onToggleHidden
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StatBadge("Playtime", formatPlaytime(game.playtimeSeconds), Modifier.weight(1f))
                                    StatBadge("Launches", "${game.launchCount}", Modifier.weight(1f))
                                    StatBadge("Genre", game.genre ?: "—", Modifier.weight(1f))
                                }

                                DetailConfigBody(
                                    game = game,
                                    collections = collections,
                                    gameCollectionIds = gameCollectionIds,
                                    groupedEmulators = groupedEmulators,
                                    isControllerMode = isControllerMode,
                                    focusIndex = focusIndex,
                                    accent = accent,
                                    notesDraft = notesDraft,
                                    onNotesDraftChange = { notesDraft = it },
                                    scrapeQuery = scrapeQuery,
                                    onScrapeQueryChange = { scrapeQuery = it },
                                    onOpenEmulatorPicker = { onSetActiveOverlayModal("detail_emulator_picker") },
                                    onToggleCollection = onToggleCollection,
                                    onOpenNewCollection = { showNewCollection = true },
                                    onUpdateNotes = onUpdateNotes,
                                    onScrapeGame = onScrapeGame,
                                    onPickCustomArtwork = onPickCustomArtwork,
                                    romVerification = romVerification,
                                    isVerifyingRom = isVerifyingRom,
                                    onVerifyRom = onVerifyRom,
                                    buttonGlyphStyle = buttonGlyphStyle,
                                    activeTextEditId = activeTextEditId,
                                    onBeginTextEdit = onBeginTextEdit,
                                    onEndTextEdit = onEndTextEdit,
                                    onTouchInput = onTouchInput
                                )
                            }
                        }
                    }

                    if (isControllerMode && prompts.isNotEmpty()) {
                        ButtonPromptBar(prompts = prompts)
                    }
                }
            }
        }
    }

    if (activeOverlayModalKey == "detail_emulator_picker") {
        EmulatorPickerOverlay(
            title = "Emulator for ${game.title}",
            subtitle = platform?.displayName ?: game.platformId.uppercase(),
            options = groupedEmulators,
            selectedEmulatorId = game.emulatorOverrideId,
            isControllerMode = isControllerMode,
            buttonGlyphStyle = buttonGlyphStyle,
            scanResult = emulatorScanResult,
            installedAndroidApps = installedAndroidApps,
            modalKey = "detail_emulator_picker",
            modalActionNonce = modalActionNonce,
            modalLastAction = modalLastAction,
            onSetActiveOverlayModal = onSetActiveOverlayModal,
            onTouchInput = onTouchInput,
            onSelect = { chosenId ->
                onSelectEmulatorOverride(chosenId)
                onSetActiveOverlayModal(null)
            },
            onSelectManualCore = onSelectManualCoreOverride?.let { handler ->
                { corePath, coreLabel ->
                    handler(corePath, coreLabel)
                    onSetActiveOverlayModal(null)
                }
            },
            onSelectManualApp = onSelectManualAppOverride?.let { handler ->
                { app ->
                    handler(app)
                    onSetActiveOverlayModal(null)
                }
            },
            onBrowseCoreFile = onPickCoreFile,
            onDismiss = { onSetActiveOverlayModal(null) }
        )
    }

    if (showNewCollection) {
        CollectionEditorDialog(
            title = "New Collection",
            initialName = "",
            initialDescription = "",
            isControllerMode = isControllerMode,
            buttonGlyphStyle = buttonGlyphStyle,
            activeTextEditId = activeTextEditId,
            modalActionNonce = modalActionNonce,
            modalLastAction = modalLastAction,
            onSetActiveOverlayModal = onSetActiveOverlayModal,
            onBeginTextEdit = onBeginTextEdit,
            onEndTextEdit = onEndTextEdit,
            onTouchInput = onTouchInput,
            onDismiss = { showNewCollection = false },
            onConfirm = { name, _ ->
                onCreateCollection(name)
                showNewCollection = false
            }
        )
    }
}

@Composable
private fun DetailHeroHeader(
    game: GameEntity,
    platform: PlatformEntity?,
    accent: Color,
    heroHeightDp: Int,
    showCloseButton: Boolean,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(heroHeightDp.dp)
            .background(InfinityColors.SurfaceElevated)
    ) {
        val heroModel = artworkModel(game.heroArtPath ?: game.screenshotPath ?: game.coverArtPath)
        if (heroModel != null) {
            AsyncImage(
                model = heroModel,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.35f),
                            InfinityColors.SurfaceObsidian
                        )
                    )
                )
        )
        if (showCloseButton) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .testTag("detail_close_button")
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.65f))
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = InfinityColors.TextPrimary)
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            val coverModel = artworkModel(game.coverArtPath ?: game.screenshotPath)
            if (coverModel != null) {
                AsyncImage(
                    model = coverModel,
                    contentDescription = game.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(62.dp)
                        .aspectRatio(0.70f)
                        .clip(RoundedCornerShape(8.dp))
                )
                Spacer(Modifier.width(10.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = platform?.displayName ?: game.platformId.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = game.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = InfinityColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() }
                )
                val metaLine = listOfNotNull(
                    game.region,
                    game.revision,
                    game.releaseDate,
                    game.developer
                ).joinToString(" • ")
                if (metaLine.isNotBlank()) {
                    Text(
                        text = metaLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = InfinityColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DetailActionSection(
    game: GameEntity,
    accent: Color,
    isControllerMode: Boolean,
    focusIndex: Int,
    onLaunch: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleHidden: () -> Unit
) {
    if (isControllerMode) {
        val launchFocused = focusIndex == 0
        val launchBringIntoView = remember(game.id) { BringIntoViewRequester() }
        LaunchedEffect(isControllerMode, focusIndex) {
            if (launchFocused) {
                launchBringIntoView.bringIntoView()
            }
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (launchFocused) accent.copy(alpha = 0.16f) else InfinityColors.SurfaceElevated,
            border = BorderStroke(
                if (launchFocused) 2.dp else 1.dp,
                if (launchFocused) accent else InfinityColors.BorderSubtle
            ),
            modifier = Modifier
                .fillMaxWidth()
                .bringIntoViewRequester(launchBringIntoView)
                .focusProperties { canFocus = false }
                .semantics {
                    role = Role.Button
                    selected = launchFocused
                }
                .testTag("detail_controller_launch_tile")
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onLaunch)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Launch Game",
                        tint = if (launchFocused) accent else InfinityColors.TextPrimary
                    )
                    Text(
                        text = "Launch Game",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (launchFocused) accent else InfinityColors.TextPrimary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (game.isFavorite) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = "Favorite",
                            tint = Color(0xFFF43F5E),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (game.isHidden) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = "Hidden",
                            tint = InfinityColors.TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("detail_touch_actions"),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ConsoleOsActionButton(
                label = "Launch",
                leadingIcon = Icons.Rounded.PlayArrow,
                accent = accent,
                primary = true,
                onClick = onLaunch,
                modifier = Modifier.weight(1f)
            )
            ConsoleOsActionButton(
                label = "",
                leadingIcon = if (game.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                accent = Color(0xFFF43F5E),
                primary = false,
                onClick = onToggleFavorite
            )
            ConsoleOsActionButton(
                label = "",
                leadingIcon = if (game.isHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                accent = accent,
                primary = false,
                onClick = onToggleHidden
            )
        }
    }
}

@Composable
private fun RomVerificationSection(
    game: GameEntity,
    report: RomVerificationReport?,
    isVerifying: Boolean,
    isFocused: Boolean,
    accent: Color,
    onVerify: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusColor = when (report?.status) {
        RomAccessStatus.ACCESSIBLE -> Color(0xFF22C55E)
        RomAccessStatus.UNREADABLE -> InfinityColors.Warning
        RomAccessStatus.MISSING, RomAccessStatus.EMPTY -> Color(0xFFEF4444)
        null -> InfinityColors.TextMuted
    }
    val statusText = when {
        isVerifying -> "Hashing..."
        report != null -> report.status.label
        else -> "Not Checked"
    }
    val displaySize = (report?.sizeBytes?.takeIf { it > 0L } ?: game.fileSizeBytes)
        .takeIf { it > 0L }
        ?.let { RomVerifier.formatSize(it) }
        ?: "Size unknown"

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ROM File & Verification",
                style = MaterialTheme.typography.titleMedium,
                color = InfinityColors.TextPrimary
            )
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = statusColor.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f))
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = statusColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = InfinityColors.SurfaceElevated,
            border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "${game.fileName} • $displaySize",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val infoMessage = report?.message
                    ?: "Verify read permissions and compute CRC32 / MD5 / SHA-1 checksums."
                Text(
                    text = infoMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = InfinityColors.TextSecondary
                )

                val checksums = report?.checksums
                if (checksums != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = InfinityColors.OledBlack.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "CRC32  ${checksums.crc32}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = accent
                            )
                            Text(
                                text = "MD5    ${checksums.md5}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = InfinityColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "SHA-1  ${checksums.sha1}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = InfinityColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                ConsoleOsActionButton(
                    label = if (isVerifying) {
                        "Computing CRC32 / MD5 / SHA-1..."
                    } else if (checksums != null) {
                        "Re-Verify ROM Checksums"
                    } else {
                        "Verify ROM Checksums"
                    },
                    accent = accent,
                    primary = false,
                    enabled = !isVerifying,
                    isFocused = isFocused,
                    onClick = onVerify,
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics {
                            role = Role.Button
                            selected = isFocused
                        }
                        .testTag("detail_verify_rom_button")
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun DetailConfigBody(
    game: GameEntity,
    collections: List<CollectionWithCount>,
    gameCollectionIds: Set<Long>,
    groupedEmulators: GroupedEmulatorOptions,
    isControllerMode: Boolean,
    focusIndex: Int,
    accent: Color,
    notesDraft: String,
    onNotesDraftChange: (String) -> Unit,
    scrapeQuery: String,
    onScrapeQueryChange: (String) -> Unit,
    onOpenEmulatorPicker: () -> Unit,
    onToggleCollection: (Long, Boolean) -> Unit,
    onOpenNewCollection: () -> Unit,
    onUpdateNotes: (String) -> Unit,
    onScrapeGame: (String?) -> Unit,
    onPickCustomArtwork: (String) -> Unit,
    romVerification: RomVerificationReport? = null,
    isVerifyingRom: Boolean = false,
    onVerifyRom: () -> Unit = {},
    buttonGlyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.XBOX,
    activeTextEditId: String? = null,
    onBeginTextEdit: (String) -> Unit = {},
    onEndTextEdit: (String?) -> Unit = {},
    onTouchInput: () -> Unit = {}
) {
    val glyphs = buttonGlyphsFor(buttonGlyphStyle)

    if (!game.synopsis.isNullOrBlank()) {
        Text(
            text = game.synopsis,
            style = MaterialTheme.typography.bodyMedium,
            color = InfinityColors.TextSecondary
        )
    }

    // Emulator Override (Slot 1 → opens grouped EmulatorPickerOverlay)
    val emuFocused = isControllerMode && focusIndex == 1
    val emuBringIntoView = remember(game.id) { BringIntoViewRequester() }
    LaunchedEffect(isControllerMode, focusIndex) {
        if (emuFocused) {
            emuBringIntoView.bringIntoView()
        }
    }
    val overrideItem = remember(groupedEmulators, game.emulatorOverrideId) {
        groupedEmulators.findItem(game.emulatorOverrideId)
    }
    val autoItem = groupedEmulators.resolvedAutoItem
    val activeEmuLabel = if (overrideItem != null) {
        if (overrideItem.isInstalled) "${overrideItem.profile.name} ✓" else overrideItem.profile.name
    } else if (autoItem != null) {
        val suffix = if (autoItem.isInstalled) " ✓" else ""
        "Platform Default → ${autoItem.profile.name}$suffix"
    } else {
        "Platform Default"
    }
    val activeEmuSubtitle = if (overrideItem != null) {
        val statusText = if (overrideItem.isInstalled) "Installed" else "Not installed"
        "Per-game override • $statusText • Press ${glyphs.confirm} to change"
    } else {
        "Inherits console setting • ${groupedEmulators.installedCount} installed • Press ${glyphs.confirm} to pick"
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Emulator Override",
            style = MaterialTheme.typography.titleMedium,
            color = InfinityColors.TextPrimary
        )
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (emuFocused) accent.copy(alpha = 0.16f) else InfinityColors.SurfaceElevated,
            border = BorderStroke(
                width = if (emuFocused) 2.dp else 1.dp,
                color = if (emuFocused) accent else InfinityColors.BorderSubtle
            ),
            modifier = Modifier
                .fillMaxWidth()
                .bringIntoViewRequester(emuBringIntoView)
                .focusProperties { canFocus = false }
                .semantics {
                    role = Role.Button
                    selected = emuFocused
                }
                .testTag("detail_emulator_override_row")
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onOpenEmulatorPicker)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SportsEsports,
                    contentDescription = "Choose Emulator",
                    tint = if (emuFocused || overrideItem != null) accent else InfinityColors.TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = activeEmuLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (emuFocused) accent else InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = activeEmuSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = InfinityColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (overrideItem != null) accent.copy(alpha = 0.18f) else InfinityColors.OledBlack.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, if (overrideItem != null) accent.copy(alpha = 0.6f) else InfinityColors.BorderSubtle)
                ) {
                    Text(
                        text = if (overrideItem != null) "OVERRIDE" else "AUTO",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (overrideItem != null) accent else InfinityColors.TextMuted,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = if (emuFocused) accent else InfinityColors.TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }

    // ROM File & Verification (Slot 2)
    val verifySlotIndex = 2
    val verifyFocused = isControllerMode && focusIndex == verifySlotIndex
    val verifyBringIntoView = remember(game.id) { BringIntoViewRequester() }
    LaunchedEffect(isControllerMode, focusIndex) {
        if (verifyFocused) {
            verifyBringIntoView.bringIntoView()
        }
    }
    RomVerificationSection(
        game = game,
        report = romVerification,
        isVerifying = isVerifyingRom,
        isFocused = verifyFocused,
        accent = accent,
        onVerify = onVerifyRom,
        modifier = Modifier.bringIntoViewRequester(verifyBringIntoView)
    )

    // Collections
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Collections",
                style = MaterialTheme.typography.titleMedium,
                color = InfinityColors.TextPrimary
            )
            if (!isControllerMode) {
                Text(
                    text = "+ New Collection",
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                    modifier = Modifier.clickable(onClick = onOpenNewCollection)
                )
            }
        }
        if (collections.isEmpty()) {
            Text(
                text = "No collections yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = InfinityColors.TextMuted
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                collections.forEach { col ->
                    val member = col.collection.id in gameCollectionIds
                    ConsoleOsPill(
                        label = col.collection.name,
                        selected = member,
                        accent = accent,
                        onClick = { onToggleCollection(col.collection.id, !member) }
                    )
                }
            }
        }
    }

    // Editable Companion Notes (Hover-then-A)
    val notesSlotIndex = verifySlotIndex + 1
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Companion Notes / Guide",
            style = MaterialTheme.typography.titleMedium,
            color = InfinityColors.TextPrimary
        )
        ControllerTextFieldRow(
            fieldId = "detail_notes_${game.id}",
            label = "Notes",
            value = notesDraft,
            onValueChange = onNotesDraftChange,
            activeTextEditId = activeTextEditId,
            onBeginEdit = onBeginTextEdit,
            onEndEdit = { fid ->
                onEndTextEdit(fid)
                if (notesDraft != game.notes) {
                    onUpdateNotes(notesDraft)
                }
            },
            isFocused = isControllerMode && focusIndex == notesSlotIndex,
            buttonGlyphStyle = buttonGlyphStyle,
            placeholder = "Add boss notes, button combos, or quest reminders...",
            singleLine = false,
            minLines = 2,
            maxLines = 5,
            imeAction = ImeAction.Done,
            onDone = { onUpdateNotes(notesDraft) },
            onTouchInput = onTouchInput
        )
        if (!isControllerMode && notesDraft != game.notes) {
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                ConsoleOsActionButton(
                    label = "Save Notes",
                    accent = accent,
                    primary = false,
                    compact = true,
                    onClick = { onUpdateNotes(notesDraft) }
                )
            }
        }
    }

    // Artwork & Scraping (Hover-then-A Search Title + Scrape)
    val scrapeSlotIndex = verifySlotIndex + 2
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Artwork & Scraper",
            style = MaterialTheme.typography.titleMedium,
            color = InfinityColors.TextPrimary
        )
        ControllerTextFieldRow(
            fieldId = "detail_scrape_query_${game.id}",
            label = "Scraper Search Title",
            value = scrapeQuery,
            onValueChange = onScrapeQueryChange,
            activeTextEditId = activeTextEditId,
            onBeginEdit = onBeginTextEdit,
            onEndEdit = onEndTextEdit,
            isFocused = isControllerMode && focusIndex == scrapeSlotIndex,
            buttonGlyphStyle = buttonGlyphStyle,
            placeholder = game.title,
            onDone = { onScrapeGame(scrapeQuery) },
            onTouchInput = onTouchInput
        )
        if (!isControllerMode) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ConsoleOsActionButton(
                    label = "Scrape",
                    leadingIcon = Icons.Rounded.AutoAwesome,
                    accent = accent,
                    primary = true,
                    compact = true,
                    onClick = { onScrapeGame(scrapeQuery) }
                )
                ConsoleOsActionButton(
                    label = "Pick Cover",
                    leadingIcon = Icons.Rounded.Image,
                    accent = accent,
                    primary = false,
                    compact = true,
                    onClick = { onPickCustomArtwork("cover") },
                    modifier = Modifier.weight(1f)
                )
                ConsoleOsActionButton(
                    label = "Pick Hero",
                    leadingIcon = Icons.Rounded.Image,
                    accent = accent,
                    primary = false,
                    compact = true,
                    onClick = { onPickCustomArtwork("hero") },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StatBadge(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = InfinityColors.SurfaceElevated,
        border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = InfinityColors.TextMuted)
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = InfinityColors.TextPrimary,
                maxLines = 1
            )
        }
    }
}
