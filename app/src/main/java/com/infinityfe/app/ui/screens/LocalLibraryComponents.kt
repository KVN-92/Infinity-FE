package com.infinityfe.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue
import coil.compose.AsyncImage
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.display.ConsoleCategory
import com.infinityfe.app.display.EMPTY_GAMES_MESSAGE
import com.infinityfe.app.display.LocalLibraryViewMode
import com.infinityfe.app.emulator.EmulatorCatalog
import com.infinityfe.app.ui.components.ConsoleCard
import com.infinityfe.app.ui.components.artworkModel
import com.infinityfe.app.ui.components.formatPlaytime
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.viewmodel.ConsoleTileInfo
import com.infinityfe.app.ui.viewmodel.ConsoleTileKind
import com.infinityfe.app.ui.viewmodel.InfinityUiState

@Composable
fun LocalLibraryModeStrip(
    viewMode: LocalLibraryViewMode,
    onSelectViewMode: (LocalLibraryViewMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 3.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LocalLibraryViewMode.entries.forEach { mode ->
            val selected = viewMode == mode
            val icon = when (mode) {
                LocalLibraryViewMode.CONSOLES -> Icons.Rounded.SportsEsports
                LocalLibraryViewMode.FAVORITES -> Icons.Rounded.Favorite
                LocalLibraryViewMode.RECENT -> Icons.Rounded.History
                LocalLibraryViewMode.COLLECTIONS -> Icons.Rounded.CollectionsBookmark
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (selected) accent.copy(alpha = 0.22f) else InfinityColors.SurfaceObsidian,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selected) accent else InfinityColors.BorderSubtle
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSelectViewMode(mode) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) accent else InfinityColors.TextSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) InfinityColors.TextPrimary else InfinityColors.TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun ConsoleHierarchyBar(
    inConsolesFolder: Boolean,
    openedCategory: ConsoleCategory?,
    isControllerMode: Boolean,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!inConsolesFolder) return
    val accent = LocalAccentColor.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!isControllerMode) {
            OutlinedButton(
                onClick = onNavigateBack,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.testTag("hierarchy_back_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (openedCategory != null) "Consoles" else "Library")
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("Library", style = MaterialTheme.typography.labelLarge, color = InfinityColors.TextMuted)
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = InfinityColors.TextMuted, modifier = Modifier.size(16.dp))
            Text(
                text = "Consoles",
                style = MaterialTheme.typography.labelLarge,
                color = if (openedCategory == null) accent else InfinityColors.TextSecondary,
                fontWeight = if (openedCategory == null) FontWeight.Bold else FontWeight.Medium
            )
            if (openedCategory != null) {
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = InfinityColors.TextMuted, modifier = Modifier.size(16.dp))
                Text(
                    text = openedCategory.displayName,
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun ConsoleDetailHeaderBar(
    console: ConsoleTileInfo,
    isControllerMode: Boolean,
    onBackToConsoles: () -> Unit,
    backLabel: String = "Back",
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val platColor = DynamicPaletteExtractor.parseColorSafe(console.accentHex, accent)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!isControllerMode) {
            OutlinedButton(
                onClick = onBackToConsoles,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.testTag("console_detail_back_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = backLabel, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(backLabel)
            }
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

        val countLabel = when (console.kind) {
            ConsoleTileKind.CONSOLES_FOLDER,
            ConsoleTileKind.CONSOLE_CATEGORY,
            ConsoleTileKind.CUSTOM_FOLDER -> console.subtitle ?: "${console.gameCount}"
            ConsoleTileKind.ANDROID_GAMES,
            ConsoleTileKind.ROM_PLATFORM -> "${console.gameCount} ${if (console.gameCount == 1) "game" else "games"}"
        }
        Text(
            text = countLabel,
            style = MaterialTheme.typography.labelMedium,
            color = InfinityColors.TextSecondary
        )
    }
}

@Composable
fun ConsolesCarouselView(
    consoles: List<ConsoleTileInfo>,
    highlightedConsoleId: String?,
    allGamesCount: Int,
    isControllerMode: Boolean,
    inConsolesFolder: Boolean = false,
    openedCategory: ConsoleCategory? = null,
    onHighlightConsole: (String) -> Unit,
    onOpenConsole: (String) -> Unit,
    onNavigateBack: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onOpenRommServer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current

    Column(modifier = modifier.fillMaxSize()) {
        if (inConsolesFolder) {
            ConsoleHierarchyBar(
                inConsolesFolder = true,
                openedCategory = openedCategory,
                isControllerMode = isControllerMode,
                onNavigateBack = onNavigateBack
            )
        }

        if (consoles.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = EMPTY_GAMES_MESSAGE,
                        style = MaterialTheme.typography.titleMedium,
                        color = InfinityColors.TextPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("empty_games_message")
                    )
                    if (!isControllerMode) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onOpenSettings,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent,
                                    contentColor = InfinityColors.OledBlack
                                ),
                                modifier = Modifier.testTag("empty_open_settings_button")
                            ) {
                                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open Settings", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(onClick = onOpenRommServer) {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("RomM")
                            }
                        }
                    }
                }
            }
            return@Column
        }

        if (allGamesCount == 0 && !inConsolesFolder) {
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
                    Text(
                        text = EMPTY_GAMES_MESSAGE,
                        style = MaterialTheme.typography.bodyMedium,
                        color = InfinityColors.TextSecondary,
                        modifier = Modifier.weight(1f).testTag("empty_games_banner_message")
                    )
                    if (!isControllerMode) {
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
                            Text("Settings", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        val tierKey = "${inConsolesFolder}_${openedCategory?.id.orEmpty()}_${consoles.joinToString(",") { it.id }}"
        key(tierKey) {
            val initialIdx = consoles.indexOfFirst { it.id == highlightedConsoleId }.coerceAtLeast(0)
            val pagerState = rememberPagerState(
                initialPage = initialIdx,
                pageCount = { consoles.size }
            )
            val coroutineScope = rememberCoroutineScope()
            val latestConsoles by rememberUpdatedState(consoles)
            val latestHighlightedId by rememberUpdatedState(highlightedConsoleId)

            LaunchedEffect(highlightedConsoleId, consoles) {
                val targetIdx = consoles.indexOfFirst { it.id == highlightedConsoleId }
                if (targetIdx >= 0 && targetIdx != pagerState.currentPage) {
                    pagerState.animateScrollToPage(targetIdx)
                }
            }

            LaunchedEffect(pagerState) {
                snapshotFlow { pagerState.settledPage to pagerState.isScrollInProgress }
                    .collect { (settledPage, scrolling) ->
                        if (!scrolling) {
                            val settledTile = latestConsoles.getOrNull(settledPage)
                            if (settledTile != null && settledTile.id != latestHighlightedId) {
                                onHighlightConsole(settledTile.id)
                            }
                        }
                    }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("consoles_carousel")
            ) {
                val compactHeight = maxHeight < 290.dp
                val isWideCanvas = maxWidth >= 540.dp &&
                    (maxWidth.value / maxHeight.value.coerceAtLeast(1f)) >= 1.45f
                val cardWidth = if (isWideCanvas) {
                    (maxWidth * 0.42f).coerceIn(220.dp, 320.dp)
                } else {
                    (maxWidth * 0.62f).coerceIn(200.dp, 272.dp)
                }
                val sidePadding = ((maxWidth - cardWidth) / 2f).coerceAtLeast(16.dp)
                val maxCoverHeight = when {
                    maxHeight < 210.dp -> 48.dp
                    maxHeight < 260.dp -> 64.dp
                    maxHeight < 310.dp -> 80.dp
                    else -> 100.dp
                }

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    HorizontalPager(
                        state = pagerState,
                        pageSize = PageSize.Fixed(cardWidth),
                        pageSpacing = 12.dp,
                        contentPadding = PaddingValues(
                            horizontal = sidePadding,
                            vertical = if (compactHeight) 6.dp else 14.dp
                        ),
                        beyondViewportPageCount = 2,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) { page ->
                        val console = consoles[page]
                        val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue
                        val focusFraction = (1f - pageOffset.coerceIn(0f, 1f))
                        val scale = lerp(0.84f, if (compactHeight) 1.05f else 1.08f, focusFraction)
                        val liftPx = lerp(6f, if (compactHeight) -6f else -10f, focusFraction)
                        val cardAlpha = lerp(0.55f, 1f, focusFraction)
                        val isCentered = page == pagerState.currentPage &&
                            pagerState.currentPageOffsetFraction.absoluteValue < 0.25f

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(focusFraction * 10f)
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    translationY = liftPx
                                    alpha = cardAlpha
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            ConsoleCard(
                                console = console,
                                isSelected = isCentered,
                                onClick = {
                                    if (isCentered) {
                                        onOpenConsole(console.id)
                                    } else {
                                        onHighlightConsole(console.id)
                                        coroutineScope.launch {
                                            pagerState.animateScrollToPage(page)
                                        }
                                    }
                                },
                                onDoubleClickOrOpen = { onOpenConsole(console.id) },
                                compact = compactHeight,
                                maxPreviewCoverHeight = maxCoverHeight,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("carousel_card_${console.id}")
                            )
                        }
                    }

                    // Carousel position dots & active counter
                    if (consoles.size > 1) {
                        Row(
                            modifier = Modifier
                                .padding(bottom = if (compactHeight) 4.dp else 8.dp)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val activeTile = consoles.getOrNull(pagerState.currentPage)
                            val dotAccent = activeTile?.let { DynamicPaletteExtractor.parseColorSafe(it.accentHex, accent) } ?: accent
                            if (consoles.size <= 14) {
                                consoles.forEachIndexed { idx, tile ->
                                    val active = idx == pagerState.currentPage
                                    Box(
                                        modifier = Modifier
                                            .height(6.dp)
                                            .width(if (active) 18.dp else 6.dp)
                                            .clip(CircleShape)
                                            .background(if (active) dotAccent else InfinityColors.BorderSubtle)
                                    )
                                }
                            } else {
                                Text(
                                    text = "${pagerState.currentPage + 1} / ${consoles.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = dotAccent
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ConsoleShowcaseTopContent(
    uiState: InfinityUiState,
    console: ConsoleTileInfo,
    isControllerMode: Boolean,
    onOpenConsole: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val platColor = DynamicPaletteExtractor.parseColorSafe(console.accentHex, accent)
    val platformEntity = if (console.kind == ConsoleTileKind.ROM_PLATFORM) {
        uiState.platforms.firstOrNull { it.platform.id == console.id }?.platform
    } else null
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
                                val badgeIcon = when (console.kind) {
                                    ConsoleTileKind.ANDROID_GAMES -> Icons.Rounded.Android
                                    ConsoleTileKind.CONSOLES_FOLDER -> Icons.Rounded.SportsEsports
                                    ConsoleTileKind.CONSOLE_CATEGORY -> Icons.Rounded.Folder
                                    ConsoleTileKind.CUSTOM_FOLDER -> Icons.Rounded.FolderSpecial
                                    ConsoleTileKind.ROM_PLATFORM -> null
                                }
                                if (badgeIcon != null) {
                                    Icon(badgeIcon, contentDescription = null, tint = platColor, modifier = Modifier.size(16.dp))
                                }
                                Text(
                                    text = console.shortName,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = platColor
                                )
                            }
                        }
                        if (console.kind == ConsoleTileKind.ROM_PLATFORM) {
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

                    val detailsLine = when (console.kind) {
                        ConsoleTileKind.CONSOLES_FOLDER ->
                            "${console.subtitle ?: ""} • ${console.gameCount} total local games"
                        ConsoleTileKind.CONSOLE_CATEGORY ->
                            "${console.subtitle ?: ""} • ${console.gameCount} games • ${console.manufacturer}"
                        ConsoleTileKind.ANDROID_GAMES ->
                            "${console.gameCount} Android games • Launch on Top or Bottom screen"
                        ConsoleTileKind.CUSTOM_FOLDER ->
                            "${console.subtitle ?: "${console.gameCount} apps"} • Custom Console Menu Folder"
                        ConsoleTileKind.ROM_PLATFORM -> listOfNotNull(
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

                    if (!isControllerMode) {
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = { onOpenConsole(console.id) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = platColor,
                                contentColor = InfinityColors.OledBlack
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            val openLabel = when (console.kind) {
                                ConsoleTileKind.CONSOLES_FOLDER -> "Open Consoles"
                                ConsoleTileKind.CONSOLE_CATEGORY -> "Open ${console.displayName}"
                                ConsoleTileKind.ANDROID_GAMES -> "Browse Android Games"
                                ConsoleTileKind.CUSTOM_FOLDER -> "Browse ${console.displayName}"
                                ConsoleTileKind.ROM_PLATFORM -> "Open ${console.shortName} Library"
                            }
                            Text(text = openLabel, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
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

@Composable
fun GameListView(
    games: List<GameEntity>,
    platformsById: Map<String, PlatformEntity>,
    selectedGameId: Long?,
    isControllerMode: Boolean,
    compact: Boolean = false,
    onSelectGame: (Long) -> Unit,
    onLaunchGame: (GameEntity) -> Unit,
    onOpenDetails: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    LaunchedEffect(selectedGameId, games.size) {
        val idx = games.indexOfFirst { it.id == selectedGameId }
        if (idx >= 0) {
            listState.animateScrollToItem(idx)
        }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("games_vertical_list")
    ) {
        items(games, key = { it.id }) { game ->
            val plat = platformsById[game.platformId]
            val selected = game.id == selectedGameId
            GameListRow(
                game = game,
                platformShortName = plat?.shortName ?: game.platformId.uppercase(),
                platformAccentHex = plat?.accentHex ?: "#38BDF8",
                isSelected = selected,
                isControllerMode = isControllerMode,
                compact = compact,
                onClick = {
                    if (selected) onLaunchGame(game) else onSelectGame(game.id)
                },
                onLongClick = { onOpenDetails(game.id) },
                onOpenDetails = { onOpenDetails(game.id) }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GameListRow(
    game: GameEntity,
    platformShortName: String,
    platformAccentHex: String,
    isSelected: Boolean,
    isControllerMode: Boolean,
    compact: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val platColor = DynamicPaletteExtractor.parseColorSafe(platformAccentHex, accent)
    val coverModel = artworkModel(game.coverArtPath ?: game.screenshotPath ?: game.heroArtPath)
    val thumbWidth = if (compact) 42.dp else 52.dp
    val thumbHeight = if (compact) 58.dp else 72.dp

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) accent.copy(alpha = 0.16f) else InfinityColors.SurfaceObsidian,
        border = BorderStroke(
            if (isSelected) 1.5.dp else 1.dp,
            if (isSelected) accent else InfinityColors.BorderSubtle
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("game_list_row_${game.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = if (compact) 7.dp else 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(thumbWidth)
                    .height(thumbHeight)
                    .clip(RoundedCornerShape(8.dp))
                    .background(InfinityColors.SurfaceElevated),
                contentAlignment = Alignment.Center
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
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = platformShortName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = platColor,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = game.title,
                        style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (game.isFavorite) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = "Favorite",
                            tint = Color(0xFFF43F5E),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = platColor.copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, platColor.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = platformShortName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = platColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    val meta = listOfNotNull(
                        game.region?.takeIf { it.isNotBlank() },
                        game.releaseDate?.take(4)?.takeIf { it.isNotBlank() },
                        game.genre?.takeIf { it.isNotBlank() },
                        formatPlaytime(game.playtimeSeconds),
                        if (game.launchCount > 0) "${game.launchCount} plays" else null
                    ).joinToString(" • ")

                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelSmall,
                            color = InfinityColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (!compact && !game.developer.isNullOrBlank()) {
                    Text(
                        text = game.developer,
                        style = MaterialTheme.typography.labelSmall,
                        color = InfinityColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!isControllerMode) {
                IconButton(
                    onClick = onOpenDetails,
                    modifier = Modifier.testTag("game_row_details_${game.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = "Details",
                        tint = InfinityColors.TextSecondary
                    )
                }
            }
        }
    }
}
