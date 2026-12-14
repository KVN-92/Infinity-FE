package com.infinityfe.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.display.ALL_GAMES_FOLDER_ID
import com.infinityfe.app.display.FAVORITES_FOLDER_ID
import com.infinityfe.app.display.RECENT_FOLDER_ID
import com.infinityfe.app.display.consoleEncyclopediaFor
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.InfinityIconBadge
import com.infinityfe.app.ui.components.LazyLayoutKeys
import com.infinityfe.app.ui.components.artworkImageRequest
import com.infinityfe.app.ui.components.rememberAppIconBitmap
import com.infinityfe.app.ui.components.retailCoverAspectRatioForPlatform
import com.infinityfe.app.ui.components.resolveConsoleStudioArt
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.viewmodel.ConsoleTileKind
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import com.infinityfe.app.ui.viewmodel.appDisplayModeLabel
import java.util.Locale

private data class CompanionConsoleCardSnapshot(
    val targetId: String,
    val shortName: String,
    val kind: ConsoleTileKind,
    val gameCount: Int,
    val entry: com.infinityfe.app.display.ConsoleEncyclopediaEntry
)

@Composable
internal fun CompanionConsoleOverview(
    uiState: InfinityUiState,
    onOpenConsole: (String) -> Unit,
    modifier: Modifier = Modifier,
    onSelectGame: (Long) -> Unit = {},
    onLaunchGame: (GameEntity) -> Unit = {}
) {
    val accent = LocalAccentColor.current
    val context = LocalContext.current
    val console = uiState.highlightedConsole
    val targetId = console?.id ?: ALL_GAMES_FOLDER_ID
    val fallbackName = when {
        console == null || console.kind == ConsoleTileKind.ALL_GAMES_FOLDER -> "All Games"
        else -> console.displayName
    }
    val gameCount = when {
        console == null || console.kind == ConsoleTileKind.ALL_GAMES_FOLDER -> uiState.allGamesCount
        else -> console.gameCount
    }
    val entry = remember(targetId, fallbackName) {
        consoleEncyclopediaFor(platformId = targetId, fallbackName = fallbackName)
    }
    val shortName = console?.shortName?.takeIf { it.isNotBlank() }
        ?: targetId.removePrefix("__").removeSuffix("__").take(8).uppercase()
    val cardSnapshot = remember(targetId, shortName, console?.kind, gameCount, entry) {
        CompanionConsoleCardSnapshot(
            targetId = targetId,
            shortName = shortName,
            kind = console?.kind ?: ConsoleTileKind.ALL_GAMES_FOLDER,
            gameCount = gameCount,
            entry = entry
        )
    }

    val previewGames = remember(targetId, uiState.allGames) {
        val candidates = when (targetId) {
            ALL_GAMES_FOLDER_ID -> uiState.allGames
            FAVORITES_FOLDER_ID -> uiState.allGames.filter { it.isFavorite }
            RECENT_FOLDER_ID -> uiState.allGames.filter { it.lastPlayedAt > 0L }.sortedByDescending { it.lastPlayedAt }
            else -> uiState.allGames.filter { it.platformId == targetId }
        }
        candidates
            .sortedWith(
                compareByDescending<GameEntity> { it.isFavorite }
                    .thenByDescending { it.lastPlayedAt }
                    .thenBy { it.sortTitle.lowercase() }
            )
            .take(12)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(InfinityColors.ObsidianBase)
            .focusProperties { canFocus = false }
            .testTag("companion_console_encyclopedia")
    ) {
        val studioArtRes = remember(targetId, entry.isSystemHardware) {
            if (entry.isSystemHardware) resolveConsoleStudioArt(targetId) else null
        }
        if (studioArtRes != null) {
            Image(
                painter = painterResource(id = studioArtRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.22f,
                modifier = Modifier.fillMaxSize()
            )
        }

        AnimatedContent(
            targetState = cardSnapshot,
            transitionSpec = { ConsoleMotion.crossfadeTransition() },
            modifier = Modifier.fillMaxSize(),
            label = "companionConsoleEncyclopediaCrossfade"
        ) { state ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1. Clean Console Header Card: Minimal Text Monogram / Folder Icon + Full Name + Game Count + Open Action
                InfinityCard(
                    accent = accent,
                    isHighlighted = true,
                    cornerRadius = 14.dp,
                    containerColor = InfinityColors.SmokedGlassTop,
                    containerBottomColor = InfinityColors.SmokedGlassBottom,
                    restingBorderColor = InfinityColors.TopLitGlassEdge,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenConsole(state.targetId) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (state.entry.isSystemHardware) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = InfinityColors.ObsidianElevated,
                                border = BorderStroke(1.dp, InfinityColors.HairlineBorder),
                                modifier = Modifier
                                    .width(64.dp)
                                    .height(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = state.shortName,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = InfinityDisplayFont,
                                            letterSpacing = 0.8.sp
                                        ),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = InfinityColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Clip
                                    )
                                }
                            }
                        } else {
                            InfinityIconBadge(
                                icon = companionFolderIconForKind(state.kind),
                                accent = InfinityColors.TextPrimary,
                                isFocused = false,
                                size = 44.dp,
                                iconSize = 22.dp,
                                cornerRadius = 10.dp
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = state.entry.name,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = InfinityDisplayFont
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            CompanionBadge(
                                text = "${String.format(Locale.US, "%,d", state.gameCount)} ${if (state.gameCount == 1) "Game" else "Games"}",
                                color = InfinityColors.SteamSteel,
                                filled = false
                            )
                        }

                        ConsoleOsActionButton(
                            label = "Open",
                            leadingIcon = Icons.Rounded.PlayArrow,
                            accent = accent,
                            primary = true,
                            compact = true,
                            onClick = { onOpenConsole(state.targetId) }
                        )
                    }
                }

                // 2. Interactive Touch Mini Cover Strip (tap any cover to open console & select game)
                if (previewGames.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(82.dp)
                            .testTag("companion_console_mini_cover_strip")
                    ) {
                        items(
                            items = previewGames,
                            key = { game -> "companion_strip_${game.id}" }
                        ) { game ->
                            val ratio = retailCoverAspectRatioForPlatform(game.platformId)
                            val artReq = remember(context, game.coverArtPath, game.screenshotPath) {
                                artworkImageRequest(context, game.coverArtPath ?: game.screenshotPath, 200, 260)
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = InfinityColors.ObsidianElevated,
                                border = BorderStroke(1.dp, InfinityColors.HairlineBorder),
                                modifier = Modifier
                                    .height(82.dp)
                                    .aspectRatio(ratio)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        onOpenConsole(state.targetId)
                                        onSelectGame(game.id)
                                    }
                                    .testTag("companion_mini_cover_${game.id}")
                            ) {
                                if (artReq != null) {
                                    AsyncImage(
                                        model = artReq,
                                        contentDescription = game.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(5.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = game.title,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            fontWeight = FontWeight.SemiBold,
                                            color = InfinityColors.TextPrimary,
                                            textAlign = TextAlign.Center,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Manufacturer & Release Date Spec Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ConsoleFactPillCard(
                        icon = Icons.Rounded.Business,
                        label = "Maker",
                        value = state.entry.manufacturer,
                        modifier = Modifier.weight(1f)
                    )
                    ConsoleFactPillCard(
                        icon = Icons.Rounded.CalendarMonth,
                        label = "Released",
                        value = state.entry.releaseDate,
                        modifier = Modifier.weight(1f)
                    )
                }

                // 4. Historical Console Description Card
                InfinityCard(
                    accent = accent,
                    cornerRadius = 14.dp,
                    containerColor = InfinityColors.SmokedGlassTop,
                    containerBottomColor = InfinityColors.SmokedGlassBottom,
                    restingBorderColor = InfinityColors.TopLitGlassEdge,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = state.entry.description,
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                            color = InfinityColors.TextSecondary
                        )
                    }
                }
            }
        }
    }
}

private fun companionFolderIconForKind(kind: ConsoleTileKind): ImageVector = when (kind) {
    ConsoleTileKind.ALL_GAMES_FOLDER -> Icons.Rounded.GridView
    ConsoleTileKind.FAVORITES_FOLDER -> Icons.Rounded.Favorite
    ConsoleTileKind.RECENT_FOLDER -> Icons.Rounded.History
    ConsoleTileKind.COLLECTIONS_FOLDER -> Icons.Rounded.CollectionsBookmark
    ConsoleTileKind.ANDROID_GAMES -> Icons.Rounded.Apps
    ConsoleTileKind.CUSTOM_FOLDER -> Icons.Rounded.Folder
    ConsoleTileKind.CONSOLES_FOLDER,
    ConsoleTileKind.CONSOLE_CATEGORY,
    ConsoleTileKind.ROM_PLATFORM -> Icons.Rounded.SportsEsports
}

@Composable
private fun ConsoleFactPillCard(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    InfinityCard(
        accent = InfinityColors.SteamSteel,
        cornerRadius = 12.dp,
        containerColor = InfinityColors.SmokedGlassTop,
        containerBottomColor = InfinityColors.SmokedGlassBottom,
        restingBorderColor = InfinityColors.TopLitGlassEdge,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = InfinityColors.TextSecondary,
                modifier = Modifier.size(14.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    fontWeight = FontWeight.Medium,
                    color = InfinityColors.TextMuted
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun CompanionAndroidFolderOverview(
    uiState: InfinityUiState,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val apps = uiState.currentAndroidFolderApps
    val selected = apps.firstOrNull { it.packageName == uiState.coordinator.selectedAndroidAppPackage }
        ?: apps.firstOrNull()
    val folderTitle = uiState.openedFolderTile?.displayName ?: "Android Games"

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .focusProperties { canFocus = false },
        contentAlignment = Alignment.Center
    ) {
        InfinityCard(
            accent = accent,
            cornerRadius = 16.dp,
            containerColor = InfinityColors.SmokedGlassTop,
            containerBottomColor = InfinityColors.SmokedGlassBottom,
            restingBorderColor = InfinityColors.TopLitGlassEdge,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = folderTitle,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary
                    )
                    CompanionBadge(
                        text = "${apps.size} ${if (apps.size == 1) "App" else "Apps"}",
                        color = InfinityColors.SteamSteel,
                        filled = false
                    )
                }

                if (selected != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        val bitmap = rememberAppIconBitmap(selected.packageName, selected.icon)
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap,
                                contentDescription = selected.label,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.SportsEsports,
                                contentDescription = null,
                                tint = InfinityColors.TextSecondary,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = selected.label,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CompanionBadge(text = appDisplayModeLabel(selected), color = accent)
                                if (selected.launchCount > 0) {
                                    CompanionBadge(
                                        text = "Opened ${selected.launchCount}x",
                                        color = InfinityColors.TextSecondary
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = null,
                            tint = InfinityColors.TextSecondary,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "No Android apps in this collection yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InfinityColors.TextSecondary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
