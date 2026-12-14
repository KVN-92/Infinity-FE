package com.infinityfe.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.infinityfe.app.data.db.CollectionWithCount
import com.infinityfe.app.data.db.CustomEmulatorEntity
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.ModalGamepadCommand
import com.infinityfe.app.emulator.GroupedEmulatorOptions
import com.infinityfe.app.emulator.SystemEmulatorScanResult
import com.infinityfe.app.emulator.buildGroupedEmulatorOptions
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalButtonGlyphGeneration
import com.infinityfe.app.ui.theme.LocalButtonGlyphStyle
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor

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
    @Suppress("UNUSED_PARAMETER") onLaunch: () -> Unit = {},
    onToggleFavorite: () -> Unit,
    onToggleHidden: () -> Unit,
    onUpdateNotes: (String) -> Unit,
    onOpenEmulatorPicker: () -> Unit,
    onOpenQuickCollectionPicker: () -> Unit = {},
    emulatorScanResult: SystemEmulatorScanResult = SystemEmulatorScanResult(),
    onToggleCollection: (Long, Boolean) -> Unit,
    onCreateCollection: (String) -> Unit,
    onScrapeGame: (String?) -> Unit,
    onPickCustomArtwork: (String) -> Unit,
    heroScreenshotPath: String? = null,
    missingBiosWarning: String? = null,
    buttonGlyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.GENERIC,
    activeTextEditId: String? = null,
    modalActionNonce: Int = 0,
    modalLastAction: ModalGamepadCommand? = null,
    onSetActiveOverlayModal: (String?) -> Unit = {},
    onBeginTextEdit: (String) -> Unit = {},
    onEndTextEdit: (String?) -> Unit = {},
    isDestructiveLocked: Boolean = false,
    powerContent: (@Composable () -> Unit)? = null
) {
    val accent = remember(game.platformId, platform?.accentHex, LocalAccentColor.current) {
        resolvePlatformSignatureColor(game.platformId, platform?.accentHex)
    }
    val secondaryAccent = remember(accent, LocalSecondaryAccentColor.current) {
        InfinityColors.complementarySecondaryForColor(accent)
    }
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
            autoTitle = "Console Default",
            scanResult = emulatorScanResult
        )
    }

    val missingEmulatorWarning = remember(groupedEmulators.installedCount, platform, game.platformId) {
        if (groupedEmulators.installedCount == 0) {
            "No compatible emulator installed for ${platform?.shortName ?: game.platformId.uppercase()}"
        } else {
            null
        }
    }
    val combinedSetupWarning = remember(missingEmulatorWarning, missingBiosWarning) {
        listOfNotNull(missingEmulatorWarning, missingBiosWarning).joinToString(" • ").takeIf { it.isNotBlank() }
    }

    val wideHeroSource = heroScreenshotPath ?: game.screenshotPath ?: game.heroArtPath
    val panelRimBrush = remember(accent) {
        Brush.verticalGradient(
            listOf(
                InfinityColors.TopLitRimWhite,
                accent.copy(alpha = 0.22f),
                InfinityColors.HairlineBorder
            )
        )
    }

    ConsoleModalBackdrop(
        onDismiss = onDismiss,
        onTouchInput = onTouchInput,
        fullScreen = true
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
            // Blurred cover art blended with dual radial color pools
            LivingFullBleedArtworkBackdrop(
                artworkPath = wideHeroSource ?: game.coverArtPath,
                accent = accent,
                secondaryAccent = secondaryAccent,
                darkenAlpha = 0.80f,
                modifier = Modifier.fillMaxSize()
            )
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useTwoColumn = maxWidth >= 540.dp

                Column(modifier = Modifier.fillMaxSize()) {
                    if (useTwoColumn) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Widescreen hero banner with authentic cover poster / cartridge fallback
                            WideDetailHeroStage(
                                game = game,
                                platform = platform,
                                accent = accent,
                                wideScreenshotPath = wideHeroSource,
                                setupWarning = combinedSetupWarning,
                                onDismiss = onDismiss
                            )

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                // Left Column: Floating Smoked-Glass Bento Spec Cards + Favorite/Hide pills
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.Transparent,
                                    border = BorderStroke(1.dp, panelRimBrush),
                                    modifier = Modifier
                                        .weight(0.36f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    InfinityColors.SmokedGlassTop.copy(alpha = 0.90f),
                                                    InfinityColors.SmokedGlassBottom.copy(alpha = 0.94f)
                                                )
                                            )
                                        )
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(rememberScrollState())
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        DetailActionSection(
                                            game = game,
                                            accent = accent,
                                            isControllerMode = isControllerMode,
                                            isDestructiveLocked = isDestructiveLocked,
                                            onToggleFavorite = onToggleFavorite,
                                            onToggleHidden = onToggleHidden
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            StatBadge(
                                                label = "PLAYTIME",
                                                value = formatPlaytime(game.playtimeSeconds),
                                                accent = accent,
                                                monospace = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                            StatBadge(
                                                label = "LAUNCHES",
                                                value = "${game.launchCount}",
                                                accent = secondaryAccent,
                                                monospace = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            StatBadge(
                                                label = "GENRE",
                                                value = game.genre?.takeIf { it.isNotBlank() } ?: "—",
                                                accent = accent,
                                                monospace = false,
                                                modifier = Modifier.weight(1f)
                                            )
                                            StatBadge(
                                                label = "RELEASE",
                                                value = game.releaseDate?.takeIf { it.isNotBlank() } ?: "—",
                                                accent = secondaryAccent,
                                                monospace = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        StatBadge(
                                            label = "ROM FILE",
                                            value = game.fileName,
                                            accent = accent,
                                            monospace = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }

                                // Right Column: Smoked-Glass Overview, Emulator, Collections, Notes & Metadata
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.Transparent,
                                    border = BorderStroke(1.dp, panelRimBrush),
                                    modifier = Modifier
                                        .weight(0.64f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    InfinityColors.SmokedGlassTop.copy(alpha = 0.90f),
                                                    InfinityColors.SmokedGlassBottom.copy(alpha = 0.95f)
                                                )
                                            )
                                        )
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(rememberScrollState())
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = "Game Overview & Setup",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = InfinityDisplayFont
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = InfinityColors.TextPrimary
                                        )

                                        DetailConfigBody(
                                            game = game,
                                            collections = collections,
                                            gameCollectionIds = gameCollectionIds,
                                            groupedEmulators = groupedEmulators,
                                            isControllerMode = isControllerMode,
                                            focusIndex = focusIndex,
                                            accent = accent,
                                            secondaryAccent = secondaryAccent,
                                            notesDraft = notesDraft,
                                            onNotesDraftChange = { notesDraft = it },
                                            scrapeQuery = scrapeQuery,
                                            onScrapeQueryChange = { scrapeQuery = it },
                                            onOpenEmulatorPicker = onOpenEmulatorPicker,
                                            onOpenQuickCollectionPicker = onOpenQuickCollectionPicker,
                                            onToggleCollection = onToggleCollection,
                                            onOpenNewCollection = { showNewCollection = true },
                                            onUpdateNotes = onUpdateNotes,
                                            onScrapeGame = onScrapeGame,
                                            onPickCustomArtwork = onPickCustomArtwork,
                                            buttonGlyphStyle = buttonGlyphStyle,
                                            activeTextEditId = activeTextEditId,
                                            onBeginTextEdit = onBeginTextEdit,
                                            onEndTextEdit = onEndTextEdit,
                                            onTouchInput = onTouchInput,
                                            isDestructiveLocked = isDestructiveLocked,
                                            powerContent = powerContent
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // Compact single-column layout (e.g., 3.92" bottom screen or narrow window)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                        ) {
                            WideDetailHeroStage(
                                game = game,
                                platform = platform,
                                accent = accent,
                                wideScreenshotPath = wideHeroSource,
                                setupWarning = combinedSetupWarning,
                                compact = true,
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
                                    isDestructiveLocked = isDestructiveLocked,
                                    onToggleFavorite = onToggleFavorite,
                                    onToggleHidden = onToggleHidden
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StatBadge(
                                        label = "PLAYTIME",
                                        value = formatPlaytime(game.playtimeSeconds),
                                        accent = accent,
                                        monospace = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatBadge(
                                        label = "LAUNCHES",
                                        value = "${game.launchCount}",
                                        accent = secondaryAccent,
                                        monospace = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatBadge(
                                        label = "GENRE",
                                        value = game.genre?.takeIf { it.isNotBlank() } ?: "—",
                                        accent = accent,
                                        monospace = false,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                DetailConfigBody(
                                    game = game,
                                    collections = collections,
                                    gameCollectionIds = gameCollectionIds,
                                    groupedEmulators = groupedEmulators,
                                    isControllerMode = isControllerMode,
                                    focusIndex = focusIndex,
                                    accent = accent,
                                    secondaryAccent = secondaryAccent,
                                    notesDraft = notesDraft,
                                    onNotesDraftChange = { notesDraft = it },
                                    scrapeQuery = scrapeQuery,
                                    onScrapeQueryChange = { scrapeQuery = it },
                                    onOpenEmulatorPicker = onOpenEmulatorPicker,
                                    onOpenQuickCollectionPicker = onOpenQuickCollectionPicker,
                                    onToggleCollection = onToggleCollection,
                                    onOpenNewCollection = { showNewCollection = true },
                                    onUpdateNotes = onUpdateNotes,
                                    onScrapeGame = onScrapeGame,
                                    onPickCustomArtwork = onPickCustomArtwork,
                                    buttonGlyphStyle = buttonGlyphStyle,
                                    activeTextEditId = activeTextEditId,
                                    onBeginTextEdit = onBeginTextEdit,
                                    onEndTextEdit = onEndTextEdit,
                                    onTouchInput = onTouchInput,
                                    isDestructiveLocked = isDestructiveLocked,
                                    powerContent = powerContent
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
private fun WideDetailHeroStage(
    game: GameEntity,
    platform: PlatformEntity?,
    accent: Color,
    wideScreenshotPath: String?,
    setupWarning: String?,
    compact: Boolean = false,
    onDismiss: () -> Unit
) {
    val stageHeight = if (compact) 144.dp else 192.dp
    val shape = if (compact) RoundedCornerShape(0.dp) else RoundedCornerShape(14.dp)

    Surface(
        shape = shape,
        color = InfinityColors.ObsidianElevated,
        border = if (compact) {
            null
        } else {
            BorderStroke(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        InfinityColors.TopLitRimWhite,
                        accent.copy(alpha = 0.34f),
                        InfinityColors.HairlineBorder
                    )
                )
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(stageHeight)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val wideModel = artworkModel(wideScreenshotPath ?: game.coverArtPath)
            if (wideModel != null) {
                AsyncImage(
                    model = wideModel,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            val scrimTopAlpha = if (wideScreenshotPath != null) 0.30f else 0.68f
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = scrimTopAlpha),
                                InfinityColors.ObsidianSurface.copy(alpha = 0.94f)
                            )
                        )
                    )
            )

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(34.dp)
                    .testTag("detail_close_button")
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color.Black.copy(alpha = 0.62f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = InfinityColors.TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val coverModel = artworkModel(game.coverArtPath)
                val coverAspect = remember(game.platformId) {
                    resolveBoxArtAspectRatio(game.platformId).coerceIn(0.62f, 1.35f)
                }
                val coverHeight = if (compact) 104.dp else 148.dp
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = InfinityColors.SurfaceElevated,
                    border = BorderStroke(1.2.dp, accent.copy(alpha = 0.45f))
                ) {
                    if (coverModel != null) {
                        AsyncImage(
                            model = coverModel,
                            contentDescription = game.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .height(coverHeight)
                                .aspectRatio(coverAspect)
                        )
                    } else {
                        CartridgeFallbackCover(
                            title = game.title,
                            platformShortName = platform?.shortName ?: game.platformId.uppercase(),
                            consoleColor = resolvePlatformSignatureColor(
                                platformIdOrSlug = game.platformId,
                                explicitHex = platform?.accentHex,
                                fallback = accent
                            ),
                            compact = compact,
                            modifier = Modifier
                                .height(coverHeight)
                                .aspectRatio(coverAspect)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        InfinityPillBadge(
                            text = platform?.displayName ?: game.platformId.uppercase(),
                            accent = accent,
                            filled = false,
                            compact = true
                        )
                        game.region?.takeIf { it.isNotBlank() }?.let { reg ->
                            InfinityPillBadge(
                                text = reg,
                                accent = InfinityColors.TextSecondary,
                                filled = false,
                                compact = true,
                                monospace = true
                            )
                        }
                    }
                    Text(
                        text = game.title,
                        style = (if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall)
                            .copy(fontFamily = InfinityDisplayFont),
                        fontWeight = FontWeight.ExtraBold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() }
                    )
                    val metaLine = listOfNotNull(
                        game.releaseDate?.takeIf { it.isNotBlank() },
                        game.developer?.takeIf { it.isNotBlank() }
                    ).joinToString(" · ")
                    if (metaLine.isNotBlank()) {
                        Text(
                            text = metaLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = InfinityColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!setupWarning.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.testTag("detail_missing_setup_warning")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = InfinityColors.Warning,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = setupWarning,
                                style = MaterialTheme.typography.labelSmall,
                                color = InfinityColors.Warning,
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
private fun DetailActionSection(
    game: GameEntity,
    accent: Color,
    isControllerMode: Boolean,
    isDestructiveLocked: Boolean,
    onToggleFavorite: () -> Unit,
    onToggleHidden: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("detail_touch_actions"),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ConsoleOsActionButton(
            label = if (game.isFavorite) "Favorited" else "Favorite",
            leadingIcon = if (game.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            accent = if (game.isFavorite) InfinityColors.Danger else accent,
            primary = game.isFavorite,
            compact = isControllerMode,
            onClick = onToggleFavorite,
            modifier = Modifier.weight(1f)
        )
        if (!isDestructiveLocked) {
            ConsoleOsActionButton(
                label = if (game.isHidden) "Unhide" else "Hide Game",
                leadingIcon = if (game.isHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                accent = accent,
                primary = false,
                compact = isControllerMode,
                onClick = onToggleHidden,
                modifier = Modifier
                    .weight(1f)
                    .testTag("detail_hide_game_button")
            )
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
    secondaryAccent: Color,
    notesDraft: String,
    onNotesDraftChange: (String) -> Unit,
    scrapeQuery: String,
    onScrapeQueryChange: (String) -> Unit,
    onOpenEmulatorPicker: () -> Unit,
    onOpenQuickCollectionPicker: () -> Unit,
    onToggleCollection: (Long, Boolean) -> Unit,
    onOpenNewCollection: () -> Unit,
    onUpdateNotes: (String) -> Unit,
    onScrapeGame: (String?) -> Unit,
    onPickCustomArtwork: (String) -> Unit,
    buttonGlyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.GENERIC,
    activeTextEditId: String? = null,
    onBeginTextEdit: (String) -> Unit = {},
    onEndTextEdit: (String?) -> Unit = {},
    onTouchInput: () -> Unit = {},
    isDestructiveLocked: Boolean = false,
    powerContent: (@Composable () -> Unit)? = null
) {
    val glyphGeneration = if (buttonGlyphStyle == LocalButtonGlyphStyle.current) {
        LocalButtonGlyphGeneration.current
    } else {
        ButtonGlyphGeneration.defaultFor(buttonGlyphStyle)
    }
    val glyphs = buttonGlyphsFor(glyphGeneration)
    val dualToneFocusBrush = remember(accent, secondaryAccent) {
        Brush.horizontalGradient(listOf(accent, secondaryAccent))
    }

    if (!game.synopsis.isNullOrBlank()) {
        Text(
            text = game.synopsis,
            style = MaterialTheme.typography.bodyMedium,
            color = InfinityColors.TextSecondary
        )
    }

    // Slot 0: Emulator Override
    val emuFocused = isControllerMode && focusIndex == 0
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
        "Console Default · ${autoItem.profile.name}$suffix"
    } else {
        "Console Default"
    }
    val activeEmuSubtitle = if (overrideItem != null) {
        val statusText = if (overrideItem.isInstalled) "Ready" else "Not installed"
        "Custom player for this game · $statusText · Press ${glyphs.confirm} to change"
    } else {
        "Uses console default · ${groupedEmulators.installedCount} ready · Press ${glyphs.confirm} to pick"
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Emulator",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = InfinityColors.TextPrimary
        )
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (emuFocused) accent.copy(alpha = 0.16f) else InfinityColors.SmokedGlassTop,
            border = if (emuFocused) {
                BorderStroke(2.dp, dualToneFocusBrush)
            } else {
                BorderStroke(1.dp, InfinityColors.TopLitGlassEdge)
            },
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
                    tint = if (emuFocused) accent else accent.copy(alpha = 0.85f),
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = activeEmuLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = InfinityColors.TextPrimary,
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
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = if (emuFocused) accent else InfinityColors.TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }

    // Slot 1: Quick Multi-Check "Add to Collections" Sheet + Inline Collection Chips
    val collectionsSlotIndex = 1
    val collectionsFocused = isControllerMode && focusIndex == collectionsSlotIndex
    val collectionsBringIntoView = remember(game.id) { BringIntoViewRequester() }
    LaunchedEffect(isControllerMode, focusIndex) {
        if (collectionsFocused) {
            collectionsBringIntoView.bringIntoView()
        }
    }
    val memberCount = remember(collections, gameCollectionIds) {
        collections.count { it.collection.id in gameCollectionIds }
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.bringIntoViewRequester(collectionsBringIntoView)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Collections",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = InfinityColors.TextPrimary
            )
            if (!isControllerMode && !isDestructiveLocked) {
                Text(
                    text = "+ New Collection",
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                    modifier = Modifier.clickable(onClick = onOpenNewCollection)
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (collectionsFocused) accent.copy(alpha = 0.16f) else InfinityColors.SmokedGlassTop,
            border = if (collectionsFocused) {
                BorderStroke(2.dp, dualToneFocusBrush)
            } else {
                BorderStroke(1.dp, InfinityColors.TopLitGlassEdge)
            },
            modifier = Modifier
                .fillMaxWidth()
                .focusProperties { canFocus = false }
                .semantics {
                    role = Role.Button
                    selected = collectionsFocused
                }
                .testTag("detail_add_to_collections_row")
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onOpenQuickCollectionPicker)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CollectionsBookmark,
                    contentDescription = "Add to Collections",
                    tint = if (collectionsFocused) secondaryAccent else secondaryAccent.copy(alpha = 0.85f),
                    modifier = Modifier.size(19.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Add to Collections",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = InfinityColors.TextPrimary
                    )
                    Text(
                        text = if (memberCount == 0) {
                            "Not in any custom collection yet"
                        } else {
                            "In $memberCount custom ${if (memberCount == 1) "collection" else "collections"}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = InfinityColors.TextSecondary
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = if (collectionsFocused) accent else InfinityColors.TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (collections.isNotEmpty()) {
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

    powerContent?.invoke()

    // Slot 2: Editable Companion Notes (Hover-then-A)
    val notesSlotIndex = 2
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Notes",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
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

    // Slot 3: Cover Art & Info (Hover-then-A Search Title + Find Art)
    val scrapeSlotIndex = 3
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Cover Art & Metadata",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = InfinityColors.TextPrimary
        )
        ControllerTextFieldRow(
            fieldId = "detail_scrape_query_${game.id}",
            label = "Search Title",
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
                    label = "Find Art",
                    leadingIcon = Icons.Rounded.AutoAwesome,
                    accent = accent,
                    primary = true,
                    compact = true,
                    onClick = { onScrapeGame(scrapeQuery) }
                )
                ConsoleOsActionButton(
                    label = "Choose Cover",
                    leadingIcon = Icons.Rounded.Image,
                    accent = accent,
                    primary = false,
                    compact = true,
                    onClick = { onPickCustomArtwork("cover") },
                    modifier = Modifier.weight(1f)
                )
                ConsoleOsActionButton(
                    label = "Choose Banner",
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
private fun StatBadge(
    label: String,
    value: String,
    accent: Color,
    monospace: Boolean = false,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    Surface(
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                listOf(
                    InfinityColors.TopLitRimWhite,
                    accent.copy(alpha = 0.24f),
                    InfinityColors.HairlineBorder
                )
            )
        ),
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        InfinityColors.SmokedGlassTop,
                        InfinityColors.SmokedGlassBottom
                    )
                )
            )
    ) {
        Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    letterSpacing = 0.6.sp
                ),
                fontWeight = FontWeight.Bold,
                color = accent.copy(alpha = 0.90f),
                maxLines = 1
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = value,
                style = if (monospace) {
                    MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = InfinityMonoFont,
                        fontFeatureSettings = "tnum"
                    )
                } else {
                    MaterialTheme.typography.bodyMedium
                },
                fontWeight = FontWeight.Bold,
                color = InfinityColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
