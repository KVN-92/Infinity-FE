package com.infinityfe.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Apps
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.display.ALL_GAMES_FOLDER_ID
import com.infinityfe.app.display.FAVORITES_FOLDER_ID
import com.infinityfe.app.display.RECENT_FOLDER_ID
import com.infinityfe.app.display.consoleEncyclopediaFor
import com.infinityfe.app.ui.components.CartridgeFallbackCover
import com.infinityfe.app.ui.components.FramelessHairlineDivider
import com.infinityfe.app.ui.components.FramelessHairlineStatStrip
import com.infinityfe.app.ui.components.FramelessPageHeader
import com.infinityfe.app.ui.components.SmartFolderVectorEmblem
import com.infinityfe.app.ui.components.StudioVignetteIllustration
import com.infinityfe.app.ui.components.artworkImageRequest
import com.infinityfe.app.ui.components.companionHingeBridgedBackdrop
import com.infinityfe.app.ui.components.formatPlaytime
import com.infinityfe.app.ui.components.rememberAppIconBitmap
import com.infinityfe.app.ui.components.resolveConsoleStudioArt
import com.infinityfe.app.ui.components.resolvePlatformSignatureColor
import com.infinityfe.app.ui.components.retailCoverAspectRatioForPlatform
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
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

internal fun selectQuickResumeGames(
    games: List<GameEntity>,
    limit: Int = 3
): List<GameEntity> {
    if (limit <= 0) return emptyList()
    return games
        .asSequence()
        .filter { it.lastPlayedAt > 0L }
        .sortedWith(
            compareByDescending<GameEntity> { it.lastPlayedAt }
                .thenByDescending { it.playtimeSeconds }
                .thenBy { it.id }
        )
        .take(limit)
        .toList()
}

/**
 * Frameless full-bleed Console Overview for Display 1 (3.92" Companion) when browsing the
 * Local Library console stage on Display 0:
 * - Seamless downward hinge glow continuation
 * - Bold editorial console header above an interactive touch mini cover strip with soft OLED floor reflections
 * - Unboxed monospace `MAKER | RELEASED` stat columns separated by hairlines
 * - Clean frameless historical console overview
 * - Thumb-reachable one-tap Quick Resume strip of the last 3 played games (touch-only)
 */
@Composable
internal fun CompanionConsoleOverview(
    uiState: InfinityUiState,
    onOpenConsole: (String) -> Unit,
    modifier: Modifier = Modifier,
    onSelectGame: (Long) -> Unit = {},
    onLaunchGame: (GameEntity) -> Unit = {}
) {
    val accent = LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current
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
            .take(14)
    }

    val quickResumeGames = remember(uiState.allGames) {
        selectQuickResumeGames(uiState.allGames, limit = 3)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .companionHingeBridgedBackdrop(accent = accent, secondaryAccent = secondaryAccent)
            .focusProperties { canFocus = false }
            .testTag("companion_console_encyclopedia")
    ) {
        val studioArtRes = remember(targetId, entry.isSystemHardware) {
            if (entry.isSystemHardware) resolveConsoleStudioArt(targetId) else null
        }
        if (studioArtRes != null) {
            StudioVignetteIllustration(
                drawableRes = studioArtRes,
                accent = accent,
                secondaryAccent = secondaryAccent,
                imageAlpha = 0.22f,
                tintStrength = 0.14f,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .fillMaxWidth(0.62f)
                    .height(180.dp)
            )
        }

        AnimatedContent(
            targetState = cardSnapshot,
            transitionSpec = { ConsoleMotion.crossfadeTransition() },
            modifier = Modifier.fillMaxSize(),
            label = "companionConsoleEncyclopediaCrossfade"
        ) { state ->
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // 1. Bold Editorial Console Header + Open Action
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenConsole(state.targetId) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!state.entry.isSystemHardware) {
                        SmartFolderVectorEmblem(
                            folderId = state.targetId,
                            kind = state.kind,
                            accent = accent,
                            secondaryAccent = secondaryAccent,
                            focusProgress = 0.90f,
                            compact = true
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = state.shortName,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = InfinityMonoFont,
                                    fontSize = 10.sp,
                                    letterSpacing = 1.0.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                            Text(
                                text = "· ${String.format(Locale.US, "%,d", state.gameCount)} ${if (state.gameCount == 1) "GAME" else "GAMES"}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = InfinityMonoFont,
                                    fontSize = 10.sp,
                                    fontFeatureSettings = "tnum",
                                    letterSpacing = 0.7.sp
                                ),
                                fontWeight = FontWeight.SemiBold,
                                color = InfinityColors.TextMuted
                            )
                        }
                        Text(
                            text = state.entry.name,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = InfinityDisplayFont,
                                fontSize = 21.sp,
                                letterSpacing = (-0.2).sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Minimal borderless smoked-glass pill to open console on Display 0
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accent.copy(alpha = 0.14f),
                        border = BorderStroke(0.9.dp, accent.copy(alpha = 0.42f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onOpenConsole(state.targetId) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "Open",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Open ${state.entry.name}",
                                tint = accent,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                FramelessHairlineDivider(accent = accent, alpha = 0.10f)

                // 2. Touch Mini Cover Strip: Frameless authentic-ratio covers + soft glossy OLED reflection
                if (previewGames.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(108.dp)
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
                            val consoleHue = remember(game.platformId, accent) {
                                resolvePlatformSignatureColor(
                                    platformIdOrSlug = game.platformId,
                                    fallback = accent
                                )
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clickable {
                                        onOpenConsole(state.targetId)
                                        onSelectGame(game.id)
                                    }
                                    .testTag("companion_mini_cover_${game.id}")
                            ) {
                                // Crisp frameless authentic-ratio cover
                                Box(
                                    modifier = Modifier
                                        .height(74.dp)
                                        .aspectRatio(ratio)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(InfinityColors.ObsidianElevated)
                                ) {
                                    if (artReq != null) {
                                        AsyncImage(
                                            model = artReq,
                                            contentDescription = game.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        CartridgeFallbackCover(
                                            title = game.title,
                                            platformShortName = game.platformId.uppercase(),
                                            consoleColor = consoleHue,
                                            compact = true,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(2.dp))

                                // Soft glossy OLED floor reflection
                                val baseBg = InfinityColors.ObsidianBase
                                Box(
                                    modifier = Modifier
                                        .height(16.dp)
                                        .aspectRatio(ratio * 4.6f)
                                        .clip(RoundedCornerShape(4.dp))
                                        .graphicsLayer {
                                            scaleY = -1f
                                            alpha = 0.28f
                                        }
                                        .drawWithContent {
                                            drawContent()
                                            drawRect(
                                                brush = Brush.verticalGradient(
                                                    colorStops = arrayOf(
                                                        0.0f to baseBg,
                                                        0.65f to baseBg.copy(alpha = 0.72f),
                                                        1.0f to Color.Transparent
                                                    )
                                                )
                                            )
                                        }
                                ) {
                                    if (artReq != null) {
                                        AsyncImage(
                                            model = artReq,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(consoleHue.copy(alpha = 0.32f))
                                        )
                                    }
                                }
                            }
                        }
                    }
                    FramelessHairlineDivider(alpha = 0.07f)
                }

                // 3. Clean Unboxed Monospace Stat Columns (Maker | Released | Catalog)
                FramelessHairlineStatStrip(
                    stats = listOf(
                        Triple("MAKER", state.entry.manufacturer, null),
                        Triple("RELEASED", state.entry.releaseDate, null),
                        Triple("LIBRARY", "${state.gameCount} ${if (state.gameCount == 1) "Title" else "Titles"}", accent)
                    ),
                    compact = true,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                )
                FramelessHairlineDivider(alpha = 0.07f)

                // 4. Frameless Editorial Historical Console Description
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = state.entry.description,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp
                        ),
                        color = InfinityColors.TextSecondary
                    )
                }

                // 5. Modern 3DS-style Thumb-Zone Quick Resume Strip (Last 3 Played Games)
                if (quickResumeGames.isNotEmpty()) {
                    CompanionQuickResumeStrip(
                        games = quickResumeGames,
                        accent = accent,
                        onLaunchGame = onLaunchGame,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun CompanionQuickResumeStrip(
    games: List<GameEntity>,
    accent: Color,
    onLaunchGame: (GameEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Column(
        modifier = modifier
            .focusProperties { canFocus = false }
            .testTag("companion_quick_resume_strip")
    ) {
        FramelessHairlineDivider(accent = accent, alpha = 0.14f)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 7.dp, bottom = 5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = "QUICK RESUME",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = InfinityDisplayFont,
                    fontSize = 9.5.sp,
                    letterSpacing = 1.4.sp
                ),
                fontWeight = FontWeight.Bold,
                color = InfinityColors.TextSecondary
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "TAP TO PLAY",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = InfinityMonoFont,
                    fontSize = 8.5.sp,
                    letterSpacing = 0.9.sp
                ),
                color = InfinityColors.TextMuted
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, bottom = 10.dp)
        ) {
            games.forEach { game ->
                val artReq = remember(context, game.coverArtPath, game.screenshotPath) {
                    artworkImageRequest(context, game.coverArtPath ?: game.screenshotPath, 140, 180)
                }
                val consoleHue = remember(game.platformId, accent) {
                    resolvePlatformSignatureColor(platformIdOrSlug = game.platformId, fallback = accent)
                }
                val slotShape = RoundedCornerShape(8.dp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(slotShape)
                        .background(Color.White.copy(alpha = 0.045f))
                        .focusProperties { canFocus = false }
                        .clickable { onLaunchGame(game) }
                        .padding(horizontal = 7.dp, vertical = 6.dp)
                        .testTag("companion_quick_resume_game_${game.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 30.dp, height = 40.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(InfinityColors.ObsidianElevated)
                    ) {
                        if (artReq != null) {
                            AsyncImage(
                                model = artReq,
                                contentDescription = game.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            CartridgeFallbackCover(
                                title = game.title,
                                platformShortName = game.platformId.uppercase(),
                                consoleColor = consoleHue,
                                compact = true,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = game.title,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                lineHeight = 12.5.sp
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = InfinityColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = consoleHue,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = buildString {
                                    append(game.platformId.uppercase().take(6))
                                    if (game.playtimeSeconds > 0L) {
                                        append(" · ")
                                        append(formatPlaytime(game.playtimeSeconds))
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = InfinityMonoFont,
                                    fontSize = 8.5.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = InfinityColors.TextMuted,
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
internal fun CompanionAndroidFolderOverview(
    uiState: InfinityUiState,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current
    val apps = uiState.currentAndroidFolderApps
    val selected = apps.firstOrNull { it.packageName == uiState.coordinator.selectedAndroidAppPackage }
        ?: apps.firstOrNull()
    val folderTitle = uiState.openedFolderTile?.displayName ?: "Android Games"

    Column(
        modifier = modifier
            .fillMaxSize()
            .companionHingeBridgedBackdrop(accent = accent, secondaryAccent = secondaryAccent)
            .focusProperties { canFocus = false }
    ) {
        FramelessPageHeader(
            title = folderTitle,
            countText = "${apps.size}",
            accent = accent
        )

        if (selected != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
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
                        tint = accent,
                        modifier = Modifier.size(44.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = selected.label,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = InfinityDisplayFont,
                            fontSize = 20.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = selected.packageName,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InfinityMonoFont,
                            fontSize = 10.5.sp
                        ),
                        color = InfinityColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            FramelessHairlineDivider(alpha = 0.08f)
            FramelessHairlineStatStrip(
                stats = buildList {
                    add(Triple("LAUNCH DISPLAY", appDisplayModeLabel(selected), accent))
                    add(
                        Triple(
                            "SESSIONS",
                            if (selected.launchCount > 0) "Opened ${selected.launchCount}x" else "Ready",
                            null
                        )
                    )
                    add(Triple("FAVORITE", if (selected.isFavorite) "Starred" else "Standard", null))
                },
                compact = true,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )
            FramelessHairlineDivider(alpha = 0.08f)
        } else {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = null,
                        tint = InfinityColors.TextMuted,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = "No Android apps in this collection yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InfinityColors.TextSecondary
                    )
                }
            }
        }
    }
}
