package com.infinityfe.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.infinityfe.app.display.LocalLibraryViewMode
import com.infinityfe.app.emulator.EmulatorCatalog
import com.infinityfe.app.ui.components.ConsoleCard
import com.infinityfe.app.ui.components.artworkModel
import com.infinityfe.app.ui.components.formatPlaytime
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.viewmodel.ConsoleTileInfo
import com.infinityfe.app.ui.viewmodel.InfinityUiState

@Composable
fun LocalLibraryModeStrip(
    viewMode: LocalLibraryViewMode,
    showEmptyConsoles: Boolean,
    isAtConsoleLevel1: Boolean,
    onSelectViewMode: (LocalLibraryViewMode) -> Unit,
    onToggleShowEmpty: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LocalLibraryViewMode.entries.forEach { mode ->
            val icon = when (mode) {
                LocalLibraryViewMode.CONSOLES -> Icons.Rounded.SportsEsports
                LocalLibraryViewMode.FAVORITES -> Icons.Rounded.Favorite
                LocalLibraryViewMode.RECENT -> Icons.Rounded.History
                LocalLibraryViewMode.COLLECTIONS -> Icons.Rounded.CollectionsBookmark
            }
            FilterChip(
                selected = viewMode == mode,
                onClick = { onSelectViewMode(mode) },
                leadingIcon = {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
                },
                label = { Text(mode.label) }
            )
        }
        if (isAtConsoleLevel1) {
            FilterChip(
                selected = showEmptyConsoles,
                onClick = onToggleShowEmpty,
                label = { Text(if (showEmptyConsoles) "All Systems ✓" else "All Systems") }
            )
        }
    }
}

@Composable
fun ConsoleDetailHeaderBar(
    console: ConsoleTileInfo,
    onBackToConsoles: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val platColor = DynamicPaletteExtractor.parseColorSafe(console.accentHex, accent)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = onBackToConsoles,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Consoles", modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Consoles")
        }

        Surface(
            shape = RoundedCornerShape(8.dp),
            color = platColor.copy(alpha = 0.2f),
            border = BorderStroke(1.dp, platColor.copy(alpha = 0.5f))
        ) {
            Text(
                text = console.shortName,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = platColor,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = console.displayName,
                style = MaterialTheme.typography.titleMedium,
                color = InfinityColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Text(
            text = if (console.isAndroidApps) "${console.gameCount} apps" else "${console.gameCount} games",
            style = MaterialTheme.typography.labelMedium,
            color = InfinityColors.TextSecondary
        )
    }
}

@Composable
fun ConsolesGridView(
    consoles: List<ConsoleTileInfo>,
    highlightedConsoleId: String?,
    allGamesCount: Int,
    columns: Int = 0,
    singleClickOpens: Boolean = false,
    onHighlightConsole: (String) -> Unit,
    onOpenConsole: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onLoadDemoLibrary: () -> Unit,
    onOpenRommServer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val gridState = rememberLazyGridState()

    LaunchedEffect(highlightedConsoleId, consoles.size) {
        val idx = consoles.indexOfFirst { it.id == highlightedConsoleId }
        if (idx >= 0) gridState.animateScrollToItem(idx)
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (allGamesCount == 0) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = InfinityColors.SurfaceObsidian,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "No local ROMs indexed yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = InfinityColors.TextPrimary
                        )
                        Text(
                            text = "Add a ROM folder, download from RomM, or load the sample library.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InfinityColors.TextSecondary
                        )
                    }
                    Button(
                        onClick = onOpenSettings,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = InfinityColors.OledBlack
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ROM Folder", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onOpenRommServer,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("RomM")
                    }
                    OutlinedButton(
                        onClick = onLoadDemoLibrary,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("Sample")
                    }
                }
            }
        }

        LazyVerticalGrid(
            state = gridState,
            columns = if (columns > 0) GridCells.Fixed(columns) else GridCells.Adaptive(minSize = 186.dp),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            items(consoles, key = { it.id }) { console ->
                val isSelected = console.id == highlightedConsoleId
                ConsoleCard(
                    console = console,
                    isSelected = isSelected,
                    onClick = {
                        if (singleClickOpens || isSelected) {
                            onOpenConsole(console.id)
                        } else {
                            onHighlightConsole(console.id)
                        }
                    },
                    onDoubleClickOrOpen = { onOpenConsole(console.id) }
                )
            }
        }
    }
}

@Composable
fun ConsoleShowcaseTopContent(
    uiState: InfinityUiState,
    console: ConsoleTileInfo,
    onOpenConsole: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val platColor = DynamicPaletteExtractor.parseColorSafe(console.accentHex, accent)
    val platformEntity = uiState.platforms.firstOrNull { it.platform.id == console.id }?.platform
    val defaultEmu = platformEntity?.defaultEmulatorId?.let { id ->
        EmulatorCatalog.findById(id, uiState.customEmulators)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(InfinityColors.OledBlack)
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        val bgArt = artworkModel(console.previewCovers.firstOrNull())
        if (bgArt != null) {
            AsyncImage(
                model = bgArt,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(18.dp))
                    .alpha(0.22f)
            )
        }
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = InfinityColors.SurfaceObsidian.copy(alpha = 0.88f),
            border = BorderStroke(1.5.dp, platColor.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxSize()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                platColor.copy(alpha = 0.16f),
                                InfinityColors.SurfaceObsidian
                            )
                        )
                    )
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = platColor.copy(alpha = 0.24f),
                            border = BorderStroke(1.dp, platColor.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (console.isAndroidApps) {
                                    Icon(Icons.Rounded.Android, contentDescription = null, tint = platColor, modifier = Modifier.size(16.dp))
                                }
                                Text(
                                    text = console.shortName,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = platColor
                                )
                            }
                        }
                        if (!console.isAndroidApps) {
                            Text(
                                text = "${console.manufacturer} • ${console.releaseYear}",
                                style = MaterialTheme.typography.labelLarge,
                                color = InfinityColors.TextSecondary
                            )
                        }
                        if (console.usesDualScreen) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = InfinityColors.Success.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, InfinityColors.Success.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "DUAL-SCREEN",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = InfinityColors.Success,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = console.displayName,
                        style = MaterialTheme.typography.displaySmall,
                        color = InfinityColors.TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    val detailsLine = if (console.isAndroidApps) {
                        "${console.gameCount} installed apps & games • Launch on Top or Bottom screen"
                    } else {
                        listOfNotNull(
                            "${console.gameCount} local games",
                            if (console.totalPlaytimeSeconds > 0L) "Playtime: ${formatPlaytime(console.totalPlaytimeSeconds)}" else null,
                            defaultEmu?.let { "Default: ${it.name}" }
                        ).joinToString("  •  ")
                    }
                    Text(
                        text = detailsLine,
                        style = MaterialTheme.typography.bodyLarge,
                        color = InfinityColors.TextSecondary
                    )

                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = { onOpenConsole(console.id) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = platColor,
                            contentColor = InfinityColors.OledBlack
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = if (console.isAndroidApps) "Browse Android Apps" else "Open ${console.shortName} Library",
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }

                if (console.previewCovers.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxHeight(0.84f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        console.previewCovers.take(3).forEach { path ->
                            val model = artworkModel(path)
                            if (model != null) {
                                AsyncImage(
                                    model = model,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .aspectRatio(0.70f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(InfinityColors.SurfaceElevated)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
