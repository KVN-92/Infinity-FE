package com.infinityfe.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.infinityfe.app.ui.theme.ConsoleMotion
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
        listOfNotNull(missingEmulatorWarning, missingBiosWarning).joinToString(" · ").takeIf { it.isNotBlank() }
    }

    val wideHeroSource = heroScreenshotPath ?: game.screenshotPath ?: game.heroArtPath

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
            LivingFullBleedArtworkBackdrop(
                artworkPath = wideHeroSource ?: game.coverArtPath,
                accent = accent,
                secondaryAccent = secondaryAccent,
                darkenAlpha = 0.84f,
                modifier = Modifier.fillMaxSize()
            )
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useTwoColumn = maxWidth >= 560.dp
                val detailStats = remember(
                    game.playtimeSeconds,
                    game.launchCount,
                    game.genre,
                    game.releaseDate,
                    game.fileName,
                    accent,
                    secondaryAccent
                ) {
                    listOf(
                        Triple("PLAYTIME", formatPlaytime(game.playtimeSeconds), accent),
                        Triple("LAUNCHES", "${game.launchCount}", secondaryAccent),
                        Triple("GENRE", game.genre?.takeIf { it.isNotBlank() } ?: "—", null),
                        Triple("RELEASE", game.releaseDate?.takeIf { it.isNotBlank() } ?: "—", null),
                        Triple("ROM FILE", game.fileName, null)
                    )
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    if (useTwoColumn) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            WideDetailHeroStage(
                                game = game,
                                platform = platform,
                                accent = accent,
                                wideScreenshotPath = wideHeroSource,
                                setupWarning = combinedSetupWarning,
                                isControllerMode = isControllerMode,
                                isDestructiveLocked = isDestructiveLocked,
                                onToggleFavorite = onToggleFavorite,
                                onToggleHidden = onToggleHidden,
                                onDismiss = onDismiss
                            )

                            FramelessHairlineStatStrip(
                                stats = detailStats,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                            )
                            FramelessHairlineDivider(alpha = 0.08f)

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                // Left Column: Synopsis + Companion Notes
                                Column(
                                    modifier = Modifier
                                        .weight(0.40f)
                                        .fillMaxHeight()
                                        .verticalScroll(rememberScrollState())
                                        .padding(horizontal = 20.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "OVERVIEW",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = InfinityMonoFont,
                                            letterSpacing = 0.8.sp
                                        ),
                                        fontWeight = FontWeight.SemiBold,
                                        color = accent
                                    )
                                    Text(
                                        text = game.synopsis?.takeIf { it.isNotBlank() }
                                            ?: "No synopsis scraped yet. Use Search Title on the right to fetch metadata and cover artwork.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (game.synopsis.isNullOrBlank()) InfinityColors.TextMuted else InfinityColors.TextSecondary
                                    )

                                    FramelessHairlineDivider(alpha = 0.07f)

                                    DetailNotesSection(
                                        game = game,
                                        accent = accent,
                                        isControllerMode = isControllerMode,
                                        focusIndex = focusIndex,
                                        notesDraft = notesDraft,
                                        onNotesDraftChange = { notesDraft = it },
                                        onUpdateNotes = onUpdateNotes,
                                        buttonGlyphStyle = buttonGlyphStyle,
                                        activeTextEditId = activeTextEditId,
                                        onBeginTextEdit = onBeginTextEdit,
                                        onEndTextEdit = onEndTextEdit,
                                        onTouchInput = onTouchInput
                                    )
                                }

                                FramelessVerticalHairline(alpha = 0.09f)

                                // Right Column: Flush Hairline Configuration, Collections, Power Sections & Scraper
                                Column(
                                    modifier = Modifier
                                        .weight(0.60f)
                                        .fillMaxHeight()
                                        .verticalScroll(rememberScrollState())
                                        .padding(horizontal = 20.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    DetailConfigBody(
                                        game = game,
                                        collections = collections,
                                        gameCollectionIds = gameCollectionIds,
                                        groupedEmulators = groupedEmulators,
                                        isControllerMode = isControllerMode,
                                        focusIndex = focusIndex,
                                        accent = accent,
                                        secondaryAccent = secondaryAccent,
                                        includeSynopsisAndNotes = false,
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
                    } else {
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
                                isControllerMode = isControllerMode,
                                isDestructiveLocked = isDestructiveLocked,
                                compact = true,
                                onToggleFavorite = onToggleFavorite,
                                onToggleHidden = onToggleHidden,
                                onDismiss = onDismiss
                            )

                            FramelessHairlineStatStrip(
                                stats = detailStats.take(4),
                                compact = true,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                            FramelessHairlineDivider(alpha = 0.08f)

                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                DetailConfigBody(
                                    game = game,
                                    collections = collections,
                                    gameCollectionIds = gameCollectionIds,
                                    groupedEmulators = groupedEmulators,
                                    isControllerMode = isControllerMode,
                                    focusIndex = focusIndex,
                                    accent = accent,
                                    secondaryAccent = secondaryAccent,
                                    includeSynopsisAndNotes = true,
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
    isControllerMode: Boolean,
    isDestructiveLocked: Boolean,
    compact: Boolean = false,
    onToggleFavorite: () -> Unit,
    onToggleHidden: () -> Unit,
    onDismiss: () -> Unit
) {
    val stageHeight = if (compact) 148.dp else 184.dp

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(stageHeight)
        ) {
            val wideModel = artworkModel(wideScreenshotPath ?: game.coverArtPath)
            if (wideModel != null) {
                AsyncImage(
                    model = wideModel,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            val scrimTopAlpha = if (wideScreenshotPath != null) 0.34f else 0.70f
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Black.copy(alpha = scrimTopAlpha),
                                0.58f to InfinityColors.ObsidianBase.copy(alpha = 0.80f),
                                1.0f to InfinityColors.ObsidianBase
                            )
                        )
                    )
            )

            // Minimal borderless smoked-glass action pills in header top-right
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("detail_touch_actions")
            ) {
                DetailGlassActionPill(
                    label = if (game.isFavorite) "Favorited" else "Favorite",
                    icon = if (game.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    tint = if (game.isFavorite) InfinityColors.Danger else InfinityColors.TextPrimary,
                    active = game.isFavorite,
                    compact = isControllerMode || compact,
                    onClick = onToggleFavorite
                )
                if (!isDestructiveLocked) {
                    DetailGlassActionPill(
                        label = if (game.isHidden) "Unhide" else "Hide Game",
                        icon = if (game.isHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        tint = InfinityColors.TextSecondary,
                        active = game.isHidden,
                        compact = isControllerMode || compact,
                        onClick = onToggleHidden,
                        modifier = Modifier.testTag("detail_hide_game_button")
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("detail_close_button")
                        .clip(CircleShape)
                        .background(Color(0xFF080A0E).copy(alpha = 0.68f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = InfinityColors.TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = if (compact) 14.dp else 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val coverModel = artworkModel(game.coverArtPath)
                val coverAspect = remember(game.platformId) {
                    resolveBoxArtAspectRatio(game.platformId).coerceIn(0.62f, 1.35f)
                }
                val coverHeight = if (compact) 104.dp else 142.dp
                val coverShape = RoundedCornerShape(10.dp)
                Box(
                    modifier = Modifier
                        .height(coverHeight)
                        .aspectRatio(coverAspect)
                        .clip(coverShape)
                        .background(InfinityColors.SurfaceElevated)
                        .border(1.dp, accent.copy(alpha = 0.42f), coverShape)
                ) {
                    if (coverModel != null) {
                        AsyncImage(
                            model = coverModel,
                            contentDescription = game.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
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
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val eyebrowParts = listOfNotNull(
                        (platform?.displayName ?: game.platformId).uppercase(),
                        game.region?.takeIf { it.isNotBlank() }?.uppercase(),
                        game.developer?.takeIf { it.isNotBlank() }
                    ).joinToString(" · ")
                    Text(
                        text = eyebrowParts,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InfinityMonoFont,
                            letterSpacing = 0.7.sp
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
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
        FramelessHairlineDivider(accent = accent, alpha = 0.09f)
    }
}

@Composable
private fun DetailGlassActionPill(
    label: String,
    icon: ImageVector,
    tint: Color,
    active: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .heightIn(min = 34.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(
                if (active) tint.copy(alpha = 0.20f) else Color(0xFF080A0E).copy(alpha = 0.66f)
            )
            .focusProperties { canFocus = false }
            .clickable(onClick = onClick)
            .padding(horizontal = if (compact) 10.dp else 12.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = if (active) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun DetailNotesSection(
    game: GameEntity,
    accent: Color,
    isControllerMode: Boolean,
    focusIndex: Int,
    notesDraft: String,
    onNotesDraftChange: (String) -> Unit,
    onUpdateNotes: (String) -> Unit,
    buttonGlyphStyle: ButtonGlyphStyle,
    activeTextEditId: String?,
    onBeginTextEdit: (String) -> Unit,
    onEndTextEdit: (String?) -> Unit,
    onTouchInput: () -> Unit
) {
    val notesSlotIndex = 2
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DetailHairlineActionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    isFocused: Boolean,
    accent: Color,
    secondaryAccent: Color,
    bringIntoViewRequester: BringIntoViewRequester,
    testTag: String,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (isFocused) {
            lerp(InfinityColors.GlassSurfaceFocusedTop, accent, 0.16f).copy(alpha = 0.72f)
        } else {
            Color.Transparent
        },
        animationSpec = ConsoleMotion.MicroColorSpec,
        label = "detailRowBg"
    )
    val barHeight by animateDpAsState(
        targetValue = if (isFocused) 26.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 520f),
        label = "detailRowBar"
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .bringIntoViewRequester(bringIntoViewRequester)
                .focusProperties { canFocus = false }
                .semantics {
                    role = Role.Button
                    selected = isFocused
                }
                .testTag(testTag)
                .clip(RoundedCornerShape(8.dp))
                .background(bgColor)
                .clickable(onClick = onClick)
        ) {
            Box(
                modifier = Modifier
                    .padding(start = 2.dp)
                    .width(3.dp)
                    .height(barHeight)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        if (isFocused) {
                            Brush.verticalGradient(listOf(accent, secondaryAccent))
                        } else {
                            Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                        }
                    )
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 10.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = InfinityColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = if (isFocused) accent else InfinityColors.TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        FramelessHairlineDivider(alpha = 0.07f)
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
    includeSynopsisAndNotes: Boolean,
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
    val glyphs = buttonGlyphsFor(
        generation = glyphGeneration,
        swapConfirmBack = com.infinityfe.app.ui.theme.LocalSwapConfirmBackButtons.current
    )

    if (includeSynopsisAndNotes && !game.synopsis.isNullOrBlank()) {
        Text(
            text = game.synopsis,
            style = MaterialTheme.typography.bodyMedium,
            color = InfinityColors.TextSecondary
        )
        FramelessHairlineDivider(alpha = 0.07f)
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

    DetailHairlineActionRow(
        title = activeEmuLabel,
        subtitle = activeEmuSubtitle,
        icon = Icons.Rounded.SportsEsports,
        iconTint = if (emuFocused) accent else accent.copy(alpha = 0.85f),
        isFocused = emuFocused,
        accent = accent,
        secondaryAccent = secondaryAccent,
        bringIntoViewRequester = emuBringIntoView,
        testTag = "detail_emulator_override_row",
        onClick = onOpenEmulatorPicker
    )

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
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DetailHairlineActionRow(
            title = "Add to Collections",
            subtitle = if (memberCount == 0) {
                "Not in any custom collection yet"
            } else {
                "In $memberCount custom ${if (memberCount == 1) "collection" else "collections"}"
            },
            icon = Icons.Rounded.CollectionsBookmark,
            iconTint = if (collectionsFocused) secondaryAccent else secondaryAccent.copy(alpha = 0.85f),
            isFocused = collectionsFocused,
            accent = accent,
            secondaryAccent = secondaryAccent,
            bringIntoViewRequester = collectionsBringIntoView,
            testTag = "detail_add_to_collections_row",
            onClick = onOpenQuickCollectionPicker
        )

        if (!isControllerMode && !isDestructiveLocked) {
            Text(
                text = "+ New Collection",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = accent,
                modifier = Modifier.clickable(onClick = onOpenNewCollection)
            )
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

    if (includeSynopsisAndNotes) {
        DetailNotesSection(
            game = game,
            accent = accent,
            isControllerMode = isControllerMode,
            focusIndex = focusIndex,
            notesDraft = notesDraft,
            onNotesDraftChange = onNotesDraftChange,
            onUpdateNotes = onUpdateNotes,
            buttonGlyphStyle = buttonGlyphStyle,
            activeTextEditId = activeTextEditId,
            onBeginTextEdit = onBeginTextEdit,
            onEndTextEdit = onEndTextEdit,
            onTouchInput = onTouchInput
        )
    }

    // Slot 3: Cover Art & Info (Hover-then-A Search Title + Find Art)
    val scrapeSlotIndex = 3
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ControllerTextFieldRow(
            fieldId = "detail_scrape_query_${game.id}",
            label = "Cover Art & Metadata Search Title",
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
