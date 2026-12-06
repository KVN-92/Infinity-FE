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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.infinityfe.app.data.db.CollectionWithCount
import com.infinityfe.app.data.db.CustomEmulatorEntity
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.emulator.EmulatorCatalog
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
    onToggleCollection: (Long, Boolean) -> Unit,
    onCreateCollection: (String) -> Unit,
    onScrapeGame: (String?) -> Unit,
    onPickCustomArtwork: (String) -> Unit
) {
    val accent = LocalAccentColor.current
    val isControllerMode = inputMode == InputMode.CONTROLLER
    var notesDraft by remember(game.id, game.notes) { mutableStateOf(game.notes) }
    var scrapeQuery by remember(game.id) { mutableStateOf(game.title) }
    var showNewCollection by remember { mutableStateOf(false) }

    val compatibleEmulators = remember(game.platformId, customEmulators) {
        EmulatorCatalog.profilesForPlatform(game.platformId, customEmulators)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = InfinityColors.SurfaceObsidian,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.92f)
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
                                    compatibleEmulators = compatibleEmulators,
                                    installedPackages = installedPackages,
                                    isControllerMode = isControllerMode,
                                    focusIndex = focusIndex,
                                    accent = accent,
                                    notesDraft = notesDraft,
                                    onNotesDraftChange = { notesDraft = it },
                                    scrapeQuery = scrapeQuery,
                                    onScrapeQueryChange = { scrapeQuery = it },
                                    onSelectEmulatorOverride = onSelectEmulatorOverride,
                                    onToggleCollection = onToggleCollection,
                                    onOpenNewCollection = { showNewCollection = true },
                                    onUpdateNotes = onUpdateNotes,
                                    onScrapeGame = onScrapeGame,
                                    onPickCustomArtwork = onPickCustomArtwork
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
                                    compatibleEmulators = compatibleEmulators,
                                    installedPackages = installedPackages,
                                    isControllerMode = isControllerMode,
                                    focusIndex = focusIndex,
                                    accent = accent,
                                    notesDraft = notesDraft,
                                    onNotesDraftChange = { notesDraft = it },
                                    scrapeQuery = scrapeQuery,
                                    onScrapeQueryChange = { scrapeQuery = it },
                                    onSelectEmulatorOverride = onSelectEmulatorOverride,
                                    onToggleCollection = onToggleCollection,
                                    onOpenNewCollection = { showNewCollection = true },
                                    onUpdateNotes = onUpdateNotes,
                                    onScrapeGame = onScrapeGame,
                                    onPickCustomArtwork = onPickCustomArtwork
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
                    overflow = TextOverflow.Ellipsis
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
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (launchFocused) accent.copy(alpha = 0.16f) else InfinityColors.SurfaceElevated,
            border = BorderStroke(
                if (launchFocused) 2.dp else 1.dp,
                if (launchFocused) accent else InfinityColors.BorderSubtle
            ),
            modifier = Modifier
                .fillMaxWidth()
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
            Button(
                onClick = onLaunch,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = InfinityColors.OledBlack
                ),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Launch", fontWeight = FontWeight.Bold, maxLines = 1)
            }
            OutlinedButton(
                onClick = onToggleFavorite,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = if (game.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (game.isFavorite) Color(0xFFF43F5E) else InfinityColors.TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            OutlinedButton(
                onClick = onToggleHidden,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = if (game.isHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                    contentDescription = if (game.isHidden) "Unhide" else "Hide",
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailConfigBody(
    game: GameEntity,
    collections: List<CollectionWithCount>,
    gameCollectionIds: Set<Long>,
    compatibleEmulators: List<com.infinityfe.app.emulator.EmulatorProfile>,
    installedPackages: Set<String>,
    isControllerMode: Boolean,
    focusIndex: Int,
    accent: Color,
    notesDraft: String,
    onNotesDraftChange: (String) -> Unit,
    scrapeQuery: String,
    onScrapeQueryChange: (String) -> Unit,
    onSelectEmulatorOverride: (String?) -> Unit,
    onToggleCollection: (Long, Boolean) -> Unit,
    onOpenNewCollection: () -> Unit,
    onUpdateNotes: (String) -> Unit,
    onScrapeGame: (String?) -> Unit,
    onPickCustomArtwork: (String) -> Unit
) {
    if (!game.synopsis.isNullOrBlank()) {
        Text(
            text = game.synopsis,
            style = MaterialTheme.typography.bodyMedium,
            color = InfinityColors.TextSecondary
        )
    }

    // Emulator Override
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Emulator Override",
            style = MaterialTheme.typography.titleMedium,
            color = InfinityColors.TextPrimary
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val defaultFocused = isControllerMode && focusIndex == 1
            FilterChip(
                selected = game.emulatorOverrideId == null,
                onClick = { onSelectEmulatorOverride(null) },
                label = { Text("Platform Default") },
                modifier = if (defaultFocused) {
                    Modifier.border(2.dp, accent, RoundedCornerShape(10.dp))
                } else {
                    Modifier
                }
            )
            compatibleEmulators.forEachIndexed { idx, profile ->
                val installed = profile.allCandidatePackages().any { it in installedPackages }
                val emuFocused = isControllerMode && focusIndex == (2 + idx)
                FilterChip(
                    selected = game.emulatorOverrideId == profile.id,
                    onClick = { onSelectEmulatorOverride(profile.id) },
                    label = {
                        Text(
                            if (installed) "${profile.name} ✓" else profile.name
                        )
                    },
                    modifier = if (emuFocused) {
                        Modifier.border(2.dp, accent, RoundedCornerShape(10.dp))
                    } else {
                        Modifier
                    }
                )
            }
        }
    }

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
                    FilterChip(
                        selected = member,
                        onClick = { onToggleCollection(col.collection.id, !member) },
                        label = { Text(col.collection.name) }
                    )
                }
            }
        }
    }

    // Editable Companion Notes
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Companion Notes / Guide",
            style = MaterialTheme.typography.titleMedium,
            color = InfinityColors.TextPrimary
        )
        OutlinedTextField(
            value = notesDraft,
            onValueChange = onNotesDraftChange,
            placeholder = { Text("Add boss notes, button combos, or quest reminders...") },
            minLines = 2,
            maxLines = 5,
            modifier = Modifier.fillMaxWidth()
        )
        if (!isControllerMode) {
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { onUpdateNotes(notesDraft) },
                    enabled = notesDraft != game.notes
                ) {
                    Text("Save Notes")
                }
            }
        }
    }

    // Artwork & Scraping
    if (!isControllerMode) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Artwork & Scraper",
                style = MaterialTheme.typography.titleMedium,
                color = InfinityColors.TextPrimary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = scrapeQuery,
                    onValueChange = onScrapeQueryChange,
                    singleLine = true,
                    label = { Text("Search Title") },
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { onScrapeGame(scrapeQuery) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = InfinityColors.OledBlack
                    )
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Scrape")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onPickCustomArtwork("cover") },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Pick Cover")
                }
                OutlinedButton(
                    onClick = { onPickCustomArtwork("hero") },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Pick Hero")
                }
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
