package com.infinityfe.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.emulator.EmulatorCatalog
import com.infinityfe.app.emulator.ResolvedEmulator
import com.infinityfe.app.ui.components.artworkModel
import com.infinityfe.app.ui.components.formatPlaytime
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.viewmodel.InfinityUiState

@Composable
fun CompanionDetailsBottomScreen(
    uiState: InfinityUiState,
    resolvedEmulator: ResolvedEmulator?,
    onSearchQueryChange: (String) -> Unit,
    onCycleSortOrder: () -> Unit,
    onToggleFilterFavorites: () -> Unit,
    onSwapScreens: () -> Unit,
    onCyclePreset: () -> Unit,
    onLaunchGame: (GameEntity) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onOpenDetails: (Long) -> Unit,
    onUpdateNotes: (Long, String) -> Unit,
    onSelectEmulatorOverride: (Long, String?) -> Unit,
    onScrapeGame: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val game = uiState.selectedGame
    val platform = uiState.platforms.firstOrNull { it.platform.id == game?.platformId }?.platform

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(InfinityColors.OledBlack)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Search + layout controls header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = uiState.coordinator.searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Filter library...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(onClick = onCycleSortOrder) {
                Text(uiState.coordinator.sortOrder.label, maxLines = 1)
            }
            IconButton(onClick = onSwapScreens) {
                Icon(Icons.Rounded.SwapVert, contentDescription = "Swap Screens", tint = accent)
            }
            OutlinedButton(onClick = onCyclePreset) {
                Text("Deck")
            }
        }

        if (game == null) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Select a game on the top screen to inspect details",
                    style = MaterialTheme.typography.bodyLarge,
                    color = InfinityColors.TextMuted
                )
            }
        } else {
            var notesDraft by remember(game.id, game.notes) { mutableStateOf(game.notes) }
            val compatibleEmus = remember(game.platformId, uiState.customEmulators) {
                EmulatorCatalog.profilesForPlatform(game.platformId, uiState.customEmulators)
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = InfinityColors.SurfaceObsidian,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val art = artworkModel(game.screenshotPath ?: game.coverArtPath ?: game.heroArtPath)
                        if (art != null) {
                            AsyncImage(
                                model = art,
                                contentDescription = game.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(96.dp)
                                    .aspectRatio(1.1f)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = platform?.displayName ?: game.platformId.uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                color = accent,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = game.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = InfinityColors.TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Playtime: ${formatPlaytime(game.playtimeSeconds)} • Launches: ${game.launchCount}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InfinityColors.TextSecondary
                            )
                            val devLine = listOfNotNull(game.developer, game.releaseDate).joinToString(" • ")
                            if (devLine.isNotBlank()) {
                                Text(
                                    text = devLine,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InfinityColors.TextMuted
                                )
                            }
                        }
                    }
                }

                if (!game.synopsis.isNullOrBlank()) {
                    Text(
                        text = game.synopsis,
                        style = MaterialTheme.typography.bodyMedium,
                        color = InfinityColors.TextSecondary
                    )
                }

                // Quick Emulator selector
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Emulator (${resolvedEmulator?.profile?.name ?: "None"})",
                        style = MaterialTheme.typography.labelLarge,
                        color = InfinityColors.TextPrimary
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = game.emulatorOverrideId == null,
                            onClick = { onSelectEmulatorOverride(game.id, null) },
                            label = { Text("Default") }
                        )
                        compatibleEmus.forEach { profile ->
                            val installed = profile.allCandidatePackages().any { it in uiState.installedPackages }
                            FilterChip(
                                selected = game.emulatorOverrideId == profile.id,
                                onClick = { onSelectEmulatorOverride(game.id, profile.id) },
                                label = { Text(if (installed) "${profile.name} ✓" else profile.name) }
                            )
                        }
                    }
                }

                // Inline Quick Notes
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Quick Notes",
                        style = MaterialTheme.typography.labelLarge,
                        color = InfinityColors.TextPrimary
                    )
                    OutlinedTextField(
                        value = notesDraft,
                        onValueChange = { notesDraft = it },
                        placeholder = { Text("Companion notes & reminders...") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (notesDraft != game.notes) {
                        OutlinedButton(onClick = { onUpdateNotes(game.id, notesDraft) }) {
                            Text("Save Notes")
                        }
                    }
                }
            }

            // Bottom Launch & Action bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onLaunchGame(game) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = InfinityColors.OledBlack
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Launch", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = { onToggleFavorite(game.id) }) {
                    Icon(
                        imageVector = if (game.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (game.isFavorite) Color(0xFFF43F5E) else InfinityColors.TextPrimary
                    )
                }
                OutlinedButton(onClick = { onScrapeGame(game.id) }) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = "Scrape", modifier = Modifier.size(18.dp))
                }
                OutlinedButton(onClick = { onOpenDetails(game.id) }) {
                    Icon(Icons.Rounded.Info, contentDescription = "Full Details", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
