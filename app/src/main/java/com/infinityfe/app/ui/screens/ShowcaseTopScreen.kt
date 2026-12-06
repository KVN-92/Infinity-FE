package com.infinityfe.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.display.ANDROID_APPS_PLATFORM_ID
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.LocalLibraryViewMode
import com.infinityfe.app.emulator.ResolvedEmulator
import com.infinityfe.app.ui.components.ButtonPromptBar
import com.infinityfe.app.ui.components.StatusHudBar
import com.infinityfe.app.ui.components.artworkModel
import com.infinityfe.app.ui.components.formatPlaytime
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.viewmodel.InfinityUiState

@Composable
fun ShowcaseTopScreen(
    uiState: InfinityUiState,
    resolvedEmulator: ResolvedEmulator?,
    onSelectSection: (FrontendSection) -> Unit,
    onOpenConsole: (String) -> Unit,
    onLaunchGame: (GameEntity) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onOpenDetails: (Long) -> Unit,
    onSwapScreens: () -> Unit,
    onCyclePreset: () -> Unit,
    onLoadDemoLibrary: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismissStatus: () -> Unit,
    rommTopContent: @Composable () -> Unit,
    raTopContent: @Composable () -> Unit,
    downloadsTopContent: @Composable () -> Unit,
    settingsTopContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val game = uiState.selectedGame
    val platform: PlatformEntity? = uiState.selectedPlatform
    val coord = uiState.coordinator

    val isLocalGameShowcase = coord.activeSection == FrontendSection.LOCAL_LIBRARY &&
        (coord.localLibraryViewMode != LocalLibraryViewMode.CONSOLES ||
            (coord.openedConsoleId != null && coord.openedConsoleId != ANDROID_APPS_PLATFORM_ID))

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(InfinityColors.OledBlack)
    ) {
        if (isLocalGameShowcase) {
            val bgModel = artworkModel(game?.heroArtPath ?: game?.screenshotPath ?: game?.coverArtPath)
            if (bgModel != null) {
                AsyncImage(
                    model = bgModel,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(0.38f)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                InfinityColors.OledBlack.copy(alpha = 0.94f),
                                InfinityColors.OledBlack.copy(alpha = 0.65f),
                                InfinityColors.OledBlack.copy(alpha = 0.88f)
                            )
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                InfinityColors.OledBlack.copy(alpha = 0.85f),
                                Color.Transparent,
                                InfinityColors.OledBlack
                            )
                        )
                    )
            )
        }

        Column(modifier = Modifier.fillMaxSize()) {
            StatusHudBar(
                activeSection = coord.activeSection,
                onSelectSection = onSelectSection,
                telemetry = uiState.telemetry,
                isDualScreen = uiState.isDualScreenActive,
                isSplitPreview = uiState.isSplitPreviewActive,
                activeActivityCount = uiState.activeActivityCount,
                statusMessage = coord.statusMessage,
                onDismissStatus = onDismissStatus
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (coord.activeSection) {
                    FrontendSection.ROMM_SERVER -> rommTopContent()
                    FrontendSection.RETRO_ACHIEVEMENTS -> raTopContent()
                    FrontendSection.DOWNLOADS -> downloadsTopContent()
                    FrontendSection.SETTINGS -> settingsTopContent()
                    FrontendSection.LOCAL_LIBRARY -> {
                        val onConsoleOverview = coord.localLibraryViewMode == LocalLibraryViewMode.CONSOLES &&
                            (coord.openedConsoleId == null || coord.openedConsoleId == ANDROID_APPS_PLATFORM_ID)

                        if (onConsoleOverview) {
                            val targetConsole = if (coord.openedConsoleId == ANDROID_APPS_PLATFORM_ID) {
                                uiState.consoleTiles.firstOrNull { it.isAndroidApps }
                            } else {
                                uiState.highlightedConsole
                            }
                            if (targetConsole != null) {
                                ConsoleShowcaseTopContent(
                                    uiState = uiState,
                                    console = targetConsole,
                                    onOpenConsole = onOpenConsole
                                )
                            } else {
                                EmptyOnboardingShowcase(
                                    accent = accent,
                                    onOpenSettings = onOpenSettings,
                                    onLoadDemoLibrary = onLoadDemoLibrary,
                                    onSwapScreens = onSwapScreens
                                )
                            }
                        } else if (game != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 24.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(24.dp)
                            ) {
                                val coverModel = artworkModel(game.coverArtPath ?: game.screenshotPath ?: game.heroArtPath)
                                val platColor = DynamicPaletteExtractor.parseColorSafe(platform?.accentHex, accent)
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = InfinityColors.SurfaceObsidian,
                                    border = BorderStroke(2.dp, accent.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .fillMaxHeight(0.84f)
                                        .aspectRatio(0.70f)
                                ) {
                                    if (coverModel != null) {
                                        AsyncImage(
                                            model = coverModel,
                                            contentDescription = game.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(
                                                            platColor.copy(alpha = 0.30f),
                                                            InfinityColors.SurfaceObsidian
                                                        )
                                                    )
                                                )
                                                .padding(16.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = platform?.shortName ?: game.platformId.uppercase(),
                                                    style = MaterialTheme.typography.titleLarge,
                                                    color = platColor,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Spacer(Modifier.height(10.dp))
                                                Text(
                                                    text = game.title,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = InfinityColors.TextPrimary,
                                                    maxLines = 4,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ShowcaseBadge(
                                            text = platform?.displayName ?: game.platformId.uppercase(),
                                            color = accent,
                                            filled = true
                                        )
                                        game.region?.let { ShowcaseBadge(it, InfinityColors.TextSecondary) }
                                        game.releaseDate?.let { ShowcaseBadge(it.take(4), InfinityColors.TextSecondary) }
                                        if (platform?.usesDualScreenByDefault == true) {
                                            ShowcaseBadge("DUAL-SCREEN EMU", InfinityColors.Success)
                                        }
                                    }

                                    Spacer(Modifier.height(10.dp))

                                    val logoModel = artworkModel(game.logoPath)
                                    if (logoModel != null) {
                                        AsyncImage(
                                            model = logoModel,
                                            contentDescription = game.title,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .height(64.dp)
                                                .fillMaxWidth(0.75f)
                                        )
                                        Spacer(Modifier.height(6.dp))
                                    } else {
                                        Text(
                                            text = game.title,
                                            style = MaterialTheme.typography.displaySmall,
                                            color = InfinityColors.TextPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    val subLine = listOfNotNull(
                                        game.developer?.takeIf { it.isNotBlank() },
                                        game.genre?.takeIf { it.isNotBlank() },
                                        "Playtime: ${formatPlaytime(game.playtimeSeconds)}",
                                        if (game.launchCount > 0) "${game.launchCount} launches" else null
                                    ).joinToString("  •  ")
                                    if (subLine.isNotBlank()) {
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = subLine,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = InfinityColors.TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    if (!game.synopsis.isNullOrBlank()) {
                                        Spacer(Modifier.height(10.dp))
                                        Text(
                                            text = game.synopsis,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = InfinityColors.TextSecondary,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Spacer(Modifier.height(14.dp))

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Button(
                                            onClick = { onLaunchGame(game) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = accent,
                                                contentColor = InfinityColors.OledBlack
                                            ),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = if (resolvedEmulator != null) {
                                                    "Play via ${resolvedEmulator.profile.name}"
                                                } else {
                                                    "Play"
                                                },
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = { onToggleFavorite(game.id) },
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (game.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                                contentDescription = "Favorite",
                                                tint = if (game.isFavorite) Color(0xFFF43F5E) else InfinityColors.TextPrimary
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = { onOpenDetails(game.id) },
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Details")
                                        }

                                        OutlinedButton(
                                            onClick = onCyclePreset,
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(Icons.Rounded.SwapVert, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Layout")
                                        }
                                    }
                                }
                            }
                        } else {
                            EmptyOnboardingShowcase(
                                accent = accent,
                                onOpenSettings = onOpenSettings,
                                onLoadDemoLibrary = onLoadDemoLibrary,
                                onSwapScreens = onSwapScreens
                            )
                        }
                    }
                }
            }

            ButtonPromptBar(
                glyphStyle = uiState.settings.buttonGlyphStyle,
                isDualScreen = uiState.isDualScreenActive
            )
        }
    }
}

@Composable
private fun EmptyOnboardingShowcase(
    accent: Color,
    onOpenSettings: () -> Unit,
    onLoadDemoLibrary: () -> Unit,
    onSwapScreens: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Rounded.AllInclusive,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(56.dp)
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Welcome to Infinity-FE",
            style = MaterialTheme.typography.headlineMedium,
            color = InfinityColors.TextPrimary
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Dual-Screen AMOLED Gaming Frontend for AYN Thor Max",
            style = MaterialTheme.typography.bodyLarge,
            color = InfinityColors.TextSecondary
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = onOpenSettings,
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = InfinityColors.OledBlack
                )
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Configure ROM Folder", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(onClick = onLoadDemoLibrary) {
                Text("Load Sample Library")
            }
            OutlinedButton(onClick = onSwapScreens) {
                Text("Swap Screens")
            }
        }
    }
}

@Composable
private fun ShowcaseBadge(text: String, color: Color, filled: Boolean = false) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (filled) color.copy(alpha = 0.22f) else InfinityColors.SurfaceElevated,
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
