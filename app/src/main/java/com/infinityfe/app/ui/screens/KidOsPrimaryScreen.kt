package com.infinityfe.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.prefs.ChildProfileConfig
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.KidBrowseMode
import com.infinityfe.app.display.KidShelfTab
import com.infinityfe.app.ui.components.ConsoleFocusItem
import com.infinityfe.app.ui.components.KidOsBigPromptFooter
import com.infinityfe.app.ui.components.KidOsTopGreetingHeader
import com.infinityfe.app.ui.components.KidWorldCanvasBackdrop
import com.infinityfe.app.ui.components.KidWorldPalette
import com.infinityfe.app.ui.components.ShoulderBumperStepCap
import com.infinityfe.app.ui.components.artworkImageRequest
import com.infinityfe.app.ui.components.rememberAppIconBitmap
import com.infinityfe.app.ui.components.rememberKidWorldPalette
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.viewmodel.InfinityUiState

/**
 * Super-easy, zero-folder Kid-Friendly Console OS Primary Screen (Display 0 & Single-Screen).
 * Features a flat top picture shelf (`All Games`, `★ Favorites`, `Apps`), a kid-safe
 * `Mystery Game!` spinner, and oversized 3x2 picture cards or a giant bouncy cover carousel.
 */
@Composable
fun KidOsPrimaryScreen(
    uiState: InfinityUiState,
    profile: ChildProfileConfig,
    onSelectGame: (Long) -> Unit,
    onLaunchGame: (GameEntity) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onSelectKidShelfTab: (KidShelfTab) -> Unit,
    onStepKidShelfTab: (Int) -> Unit,
    onToggleKidBrowseMode: () -> Unit,
    onSpinKidMysteryGame: () -> Unit,
    onSelectKidAppIndex: (Int, Int) -> Unit,
    onLaunchKidAndroidApp: (AndroidAppInfo) -> Unit,
    onRequestParentUnlockPin: () -> Unit,
    onTouchInput: () -> Unit,
    modifier: Modifier = Modifier
) {
    val world = profile.resolvedKidWorld
    val palette = rememberKidWorldPalette(world = world, profileAccentHex = profile.accentHex)
    val coord = uiState.coordinator
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER

    val approvedApps = remember(uiState.androidApps) {
        uiState.androidApps.filter { !it.isHidden }
    }
    val shelfTabs = remember(approvedApps.isNotEmpty()) {
        if (approvedApps.isNotEmpty()) {
            listOf(KidShelfTab.ALL_GAMES, KidShelfTab.FAVORITES, KidShelfTab.APPS)
        } else {
            listOf(KidShelfTab.ALL_GAMES, KidShelfTab.FAVORITES)
        }
    }
    val activeTab = if (coord.kidShelfTab in shelfTabs) coord.kidShelfTab else KidShelfTab.ALL_GAMES
    val tabIndex = shelfTabs.indexOf(activeTab).coerceAtLeast(0)

    LaunchedEffect(activeTab, coord.kidShelfTab) {
        if (activeTab != coord.kidShelfTab) {
            onSelectKidShelfTab(activeTab)
        }
    }

    val favGamesCount = remember(uiState.allGames) {
        uiState.allGames.count { it.isFavorite }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("kid_os_primary_screen")
    ) {
        KidWorldCanvasBackdrop(world = world, palette = palette)

        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Kid Greeting Header + Visual Time Bar + Battery + Subtle Parent Lock
            KidOsTopGreetingHeader(
                profile = profile,
                palette = palette,
                playtimeStatus = uiState.childPlaytimeStatus,
                telemetry = uiState.telemetry,
                onRequestParentUnlockPin = {
                    onTouchInput()
                    onRequestParentUnlockPin()
                }
            )

            // 2. Flat Top Picture Shelf Tabs ([LB] All Games | ★ Favorites | Apps [RB]) + Mystery Game + View Toggle
            KidOsTopShelfBar(
                tabs = shelfTabs,
                activeTab = activeTab,
                tabIndex = tabIndex,
                allGamesCount = uiState.allGames.size,
                favoritesCount = favGamesCount,
                appsCount = approvedApps.size,
                browseMode = coord.kidBrowseMode,
                mysterySpinNonce = coord.kidMysterySpinNonce,
                palette = palette,
                onSelectTab = { tab ->
                    onTouchInput()
                    onSelectKidShelfTab(tab)
                },
                onStepTab = { delta ->
                    onTouchInput()
                    onStepKidShelfTab(delta)
                },
                onSpinMystery = {
                    onTouchInput()
                    onSpinKidMysteryGame()
                },
                onToggleBrowseMode = {
                    onTouchInput()
                    onToggleKidBrowseMode()
                }
            )

            // 3. Main Kid Big-Picture Stage
            AnimatedContent(
                targetState = Pair(activeTab, coord.kidBrowseMode),
                transitionSpec = { ConsoleMotion.crossfadeTransition() },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                label = "kidOsStageTransition"
            ) { (tab, browseMode) ->
                when (tab) {
                    KidShelfTab.APPS -> {
                        KidApprovedAppsBubbleGrid(
                            apps = approvedApps,
                            selectedIndex = coord.kidSelectedAppIndex,
                            isControllerMode = isControllerMode,
                            palette = palette,
                            onSelectIndex = { idx -> onSelectKidAppIndex(idx, approvedApps.size) },
                            onLaunchApp = { app ->
                                onTouchInput()
                                onLaunchKidAndroidApp(app)
                            }
                        )
                    }

                    KidShelfTab.ALL_GAMES,
                    KidShelfTab.FAVORITES -> {
                        val games = uiState.displayedGames
                        if (games.isEmpty()) {
                            KidFriendlyEmptyShelfCard(
                                isFavoritesTab = tab == KidShelfTab.FAVORITES,
                                hasAnyApprovedGames = uiState.allGames.isNotEmpty(),
                                palette = palette,
                                onShowAllGames = {
                                    onTouchInput()
                                    onSelectKidShelfTab(KidShelfTab.ALL_GAMES)
                                }
                            )
                        } else if (browseMode == KidBrowseMode.GIANT_CAROUSEL) {
                            KidGiantBouncyCarousel(
                                games = games,
                                selectedGameId = uiState.selectedGame?.id,
                                isControllerMode = isControllerMode,
                                palette = palette,
                                onSelectGame = onSelectGame,
                                onLaunchGame = { g ->
                                    onTouchInput()
                                    onLaunchGame(g)
                                },
                                onToggleFavorite = { id ->
                                    onTouchInput()
                                    onToggleFavorite(id)
                                }
                            )
                        } else {
                            KidOversized3x2GameGrid(
                                games = games,
                                selectedGameId = uiState.selectedGame?.id,
                                isControllerMode = isControllerMode,
                                palette = palette,
                                onSelectGame = onSelectGame,
                                onLaunchGame = { g ->
                                    onTouchInput()
                                    onLaunchGame(g)
                                },
                                onToggleFavorite = { id ->
                                    onTouchInput()
                                    onToggleFavorite(id)
                                }
                            )
                        }
                    }
                }
            }

            // 4. Big 3-Button Kid Controller Footer
            KidOsBigPromptFooter(
                palette = palette,
                glyphGeneration = uiState.settings.resolvedGlyphGeneration,
                showFavoriteHint = activeTab != KidShelfTab.APPS && uiState.displayedGames.isNotEmpty(),
                showBackHint = activeTab != KidShelfTab.ALL_GAMES,
                showViewToggleHint = activeTab != KidShelfTab.APPS && uiState.displayedGames.isNotEmpty()
            )
        }
    }
}

@Composable
private fun KidOsTopShelfBar(
    tabs: List<KidShelfTab>,
    activeTab: KidShelfTab,
    tabIndex: Int,
    allGamesCount: Int,
    favoritesCount: Int,
    appsCount: Int,
    browseMode: KidBrowseMode,
    mysterySpinNonce: Int,
    palette: KidWorldPalette,
    onSelectTab: (KidShelfTab) -> Unit,
    onStepTab: (Int) -> Unit,
    onSpinMystery: () -> Unit,
    onToggleBrowseMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mysterySpinAngle by animateFloatAsState(
        targetValue = mysterySpinNonce * 360f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "kidMysterySpinRotation"
    )

    val tabsContent: @Composable (Modifier) -> Unit = { rowModifier ->
        Row(
            modifier = rowModifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            ShoulderBumperStepCap(
                isLeft = true,
                canStep = tabIndex > 0,
                onStep = { onStepTab(-1) },
                accent = palette.primaryAccent,
                testTag = "kid_shelf_lb_cap"
            )

            tabs.forEach { tab ->
                val selected = tab == activeTab
                val (icon, count, accent) = when (tab) {
                    KidShelfTab.ALL_GAMES -> Triple(Icons.Rounded.SportsEsports, allGamesCount, palette.primaryAccent)
                    KidShelfTab.FAVORITES -> Triple(Icons.Rounded.Star, favoritesCount, palette.starGold)
                    KidShelfTab.APPS -> Triple(Icons.Rounded.Apps, appsCount, palette.secondaryAccent)
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) accent.copy(alpha = 0.28f) else palette.surfaceTop.copy(alpha = 0.56f),
                    border = BorderStroke(
                        width = if (selected) 1.6.dp else 0.9.dp,
                        color = if (selected) accent.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.22f)
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onSelectTab(tab) }
                        .testTag("kid_shelf_tab_${tab.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) accent else Color.White.copy(alpha = 0.78f),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) accent else Color.White.copy(alpha = 0.14f))
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = count.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Black,
                                color = if (selected) Color(0xFF06101B) else Color.White
                            )
                        }
                    }
                }
            }

            ShoulderBumperStepCap(
                isLeft = false,
                canStep = tabIndex < tabs.lastIndex,
                onStep = { onStepTab(1) },
                accent = palette.primaryAccent,
                testTag = "kid_shelf_rb_cap"
            )
        }
    }

    val actionsContent: @Composable (Modifier) -> Unit = { rowModifier ->
        Row(
            modifier = rowModifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (allGamesCount > 1) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.starGold.copy(alpha = 0.22f),
                    border = BorderStroke(1.5.dp, palette.starGold.copy(alpha = 0.80f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSpinMystery() }
                        .testTag("kid_os_mystery_game_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Casino,
                            contentDescription = "Mystery Game Spinner",
                            tint = palette.starGold,
                            modifier = Modifier
                                .size(16.dp)
                                .rotate(mysterySpinAngle)
                        )
                        Text(
                            text = "Mystery",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                }
            }

            if (activeTab != KidShelfTab.APPS && allGamesCount > 0) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surfaceTop.copy(alpha = 0.85f),
                    border = BorderStroke(1.25.dp, palette.secondaryAccent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onToggleBrowseMode() }
                        .testTag("kid_os_browse_mode_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (browseMode == KidBrowseMode.BIG_GRID_3X2) {
                                Icons.Rounded.ViewCarousel
                            } else {
                                Icons.Rounded.GridView
                            },
                            contentDescription = "Switch shelf view",
                            tint = palette.secondaryAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (browseMode == KidBrowseMode.BIG_GRID_3X2) "Carousel" else "Grid",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .testTag("kid_os_top_shelf_bar")
    ) {
        if (maxWidth >= 680.dp) {
            // Wide viewport: true screen-centered [LB] All Games | Favorites | Apps [RB]
            Box(modifier = Modifier.fillMaxWidth()) {
                tabsContent(Modifier.align(Alignment.Center))
                actionsContent(Modifier.align(Alignment.CenterEnd))
            }
        } else {
            // Compact/narrow viewport: balanced non-overlapping row with scrollable tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tabsContent(
                    Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                )
                actionsContent(Modifier)
            }
        }
    }
}

@Composable
private fun KidOversized3x2GameGrid(
    games: List<GameEntity>,
    selectedGameId: Long?,
    isControllerMode: Boolean,
    palette: KidWorldPalette,
    onSelectGame: (Long) -> Unit,
    onLaunchGame: (GameEntity) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val gridState = rememberLazyGridState()
    val selectedIndex = remember(games, selectedGameId) {
        games.indexOfFirst { it.id == selectedGameId }.coerceAtLeast(0)
    }

    LaunchedEffect(selectedIndex, games.size) {
        if (games.isNotEmpty() && selectedIndex in games.indices) {
            val targetRowStart = ((selectedIndex / 4) * 4).coerceAtLeast(0)
            runCatching { gridState.animateScrollToItem(targetRowStart) }
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        state = gridState,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("kid_os_3x2_game_grid")
    ) {
        itemsIndexed(games, key = { _, g -> "kid_card_${g.id}" }) { index, game ->
            val isSelected = index == selectedIndex
            KidChunkyPictureGameCard(
                game = game,
                isSelected = isSelected,
                isControllerMode = isControllerMode,
                palette = palette,
                onSelect = { onSelectGame(game.id) },
                onLaunch = { onLaunchGame(game) },
                onToggleFavorite = { onToggleFavorite(game.id) }
            )
        }
    }
}

@Composable
private fun KidChunkyPictureGameCard(
    game: GameEntity,
    isSelected: Boolean,
    isControllerMode: Boolean,
    palette: KidWorldPalette,
    onSelect: () -> Unit,
    onLaunch: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cardShape = RoundedCornerShape(22.dp)
    val artPath = game.coverArtPath ?: game.heroArtPath ?: game.screenshotPath
    val artReq = remember(context, artPath) {
        artworkImageRequest(context, artPath, 420, 320)
    }

    ConsoleFocusItem(
        focusKey = "kid_game_${game.id}",
        isSelected = isSelected,
        isControllerMode = isControllerMode,
        accent = palette.primaryAccent,
        secondaryAccent = palette.secondaryAccent,
        shape = cardShape,
        focusedScale = 1.055f,
        containerColor = palette.surfaceTop.copy(alpha = 0.62f),
        containerBottomColor = palette.surfaceBottom.copy(alpha = 0.72f),
        restingBorderColor = Color.White.copy(alpha = 0.24f),
        onFocused = onSelect,
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.36f)
            .clickable {
                if (isSelected || !isControllerMode) {
                    onSelect()
                    onLaunch()
                } else {
                    onSelect()
                }
            }
            .testTag("kid_game_card_${game.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (artReq != null) {
                AsyncImage(
                    model = artReq,
                    contentDescription = game.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(cardShape)
                )
            } else {
                // Cheerful illustrated fallback cover with giant initial & gamepad
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    palette.primaryAccent.copy(alpha = 0.34f),
                                    palette.secondaryAccent.copy(alpha = 0.28f),
                                    palette.surfaceBottom
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SportsEsports,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.30f),
                        modifier = Modifier.size(44.dp)
                    )
                }
            }

            // Bottom candy title scrim — bold title only, zero technical clutter
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                palette.baseBackground.copy(alpha = 0.84f),
                                palette.baseBackground.copy(alpha = 0.96f)
                            )
                        )
                    )
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Text(
                    text = game.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Top-right Gold Favorite Star badge (tappable by touch!)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(
                        if (game.isFavorite) palette.starGold else palette.baseBackground.copy(alpha = 0.65f)
                    )
                    .border(
                        width = 1.25.dp,
                        color = if (game.isFavorite) Color.White else Color.White.copy(alpha = 0.28f),
                        shape = CircleShape
                    )
                    .clickable { onToggleFavorite() }
                    .testTag("kid_card_star_${game.id}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (game.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = if (game.isFavorite) "Starred Favorite" else "Add Star",
                    tint = if (game.isFavorite) Color(0xFF1A1100) else Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun KidGiantBouncyCarousel(
    games: List<GameEntity>,
    selectedGameId: Long?,
    isControllerMode: Boolean,
    palette: KidWorldPalette,
    onSelectGame: (Long) -> Unit,
    onLaunchGame: (GameEntity) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedIdx = remember(games, selectedGameId) {
        games.indexOfFirst { it.id == selectedGameId }.coerceAtLeast(0)
    }
    val centerGame = games.getOrNull(selectedIdx) ?: return
    val prevGame = games.getOrNull(selectedIdx - 1)
    val nextGame = games.getOrNull(selectedIdx + 1)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 8.dp)
            .testTag("kid_os_giant_carousel"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally)
        ) {
            // Left neighbor preview (cozy 56% height)
            Box(
                modifier = Modifier
                    .weight(0.60f)
                    .fillMaxHeight(0.56f),
                contentAlignment = Alignment.CenterEnd
            ) {
                if (prevGame != null) {
                    KidChunkyPictureGameCard(
                        game = prevGame,
                        isSelected = false,
                        isControllerMode = isControllerMode,
                        palette = palette,
                        onSelect = { onSelectGame(prevGame.id) },
                        onLaunch = { onSelectGame(prevGame.id) },
                        onToggleFavorite = { onToggleFavorite(prevGame.id) }
                    )
                }
            }

            // Center hero card (cozy 72% height instead of oversized 96%)
            Box(
                modifier = Modifier
                    .weight(1.05f)
                    .fillMaxHeight(0.72f),
                contentAlignment = Alignment.Center
            ) {
                KidChunkyPictureGameCard(
                    game = centerGame,
                    isSelected = true,
                    isControllerMode = isControllerMode,
                    palette = palette,
                    onSelect = { onSelectGame(centerGame.id) },
                    onLaunch = { onLaunchGame(centerGame) },
                    onToggleFavorite = { onToggleFavorite(centerGame.id) }
                )
            }

            // Right neighbor preview (cozy 56% height)
            Box(
                modifier = Modifier
                    .weight(0.60f)
                    .fillMaxHeight(0.56f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (nextGame != null) {
                    KidChunkyPictureGameCard(
                        game = nextGame,
                        isSelected = false,
                        isControllerMode = isControllerMode,
                        palette = palette,
                        onSelect = { onSelectGame(nextGame.id) },
                        onLaunch = { onSelectGame(nextGame.id) },
                        onToggleFavorite = { onToggleFavorite(nextGame.id) }
                    )
                }
            }
        }

        // Giant Bouncy Play + Star Action Strip
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = palette.playGreen,
                border = BorderStroke(2.dp, Color.White.copy(alpha = 0.72f)),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onLaunchGame(centerGame) }
                    .testTag("kid_carousel_play_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color(0xFF031910),
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "PLAY!",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF031910)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (centerGame.isFavorite) palette.starGold else palette.surfaceTop,
                border = BorderStroke(2.dp, palette.starGold),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onToggleFavorite(centerGame.id) }
                    .testTag("kid_carousel_star_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (centerGame.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = null,
                        tint = if (centerGame.isFavorite) Color(0xFF1A1100) else palette.starGold,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = if (centerGame.isFavorite) "STARRED" else "STAR",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (centerGame.isFavorite) Color(0xFF1A1100) else Color.White
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = palette.surfaceTop.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
            ) {
                Text(
                    text = "${selectedIdx + 1} / ${games.size}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun KidApprovedAppsBubbleGrid(
    apps: List<AndroidAppInfo>,
    selectedIndex: Int,
    isControllerMode: Boolean,
    palette: KidWorldPalette,
    onSelectIndex: (Int) -> Unit,
    onLaunchApp: (AndroidAppInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    val safeSelected = if (apps.isEmpty()) 0 else selectedIndex.coerceIn(0, apps.lastIndex)
    val gridState = rememberLazyGridState()

    LaunchedEffect(safeSelected, apps.size) {
        if (apps.isNotEmpty()) {
            val rowStart = ((safeSelected / 4) * 4).coerceAtLeast(0)
            runCatching { gridState.animateScrollToItem(rowStart) }
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        state = gridState,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("kid_os_apps_grid")
    ) {
        itemsIndexed(apps, key = { _, app -> "kid_app_${app.packageName}" }) { idx, app ->
            val isSelected = idx == safeSelected
            val iconBitmap = rememberAppIconBitmap(app.packageName, app.icon)
            val bubbleShape = RoundedCornerShape(24.dp)

            ConsoleFocusItem(
                focusKey = "kid_app_bubble_${app.packageName}",
                isSelected = isSelected,
                isControllerMode = isControllerMode,
                accent = palette.secondaryAccent,
                secondaryAccent = palette.primaryAccent,
                shape = bubbleShape,
                focusedScale = 1.06f,
                containerColor = palette.surfaceTop.copy(alpha = 0.58f),
                containerBottomColor = palette.surfaceBottom.copy(alpha = 0.72f),
                restingBorderColor = Color.White.copy(alpha = 0.22f),
                onFocused = { onSelectIndex(idx) },
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.18f)
                    .clickable {
                        onSelectIndex(idx)
                        onLaunchApp(app)
                    }
                    .testTag("kid_app_bubble_${app.packageName}")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (iconBitmap != null) {
                        Image(
                            bitmap = iconBitmap,
                            contentDescription = app.label,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.secondaryAccent.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Apps,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun KidFriendlyEmptyShelfCard(
    isFavoritesTab: Boolean,
    hasAnyApprovedGames: Boolean,
    palette: KidWorldPalette,
    onShowAllGames: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = palette.surfaceTop.copy(alpha = 0.90f),
            border = BorderStroke(2.dp, palette.primaryAccent.copy(alpha = 0.55f)),
            modifier = Modifier.widthIn(max = 480.dp)
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = if (isFavoritesTab) Icons.Rounded.Star else Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = if (isFavoritesTab) palette.starGold else palette.primaryAccent,
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = when {
                        isFavoritesTab -> "No Starred Favorites Yet!"
                        else -> "Your Toybox Is Waiting for Games!"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = when {
                        isFavoritesTab -> "Press the Star button on any game you love to save it right here."
                        else -> "Ask a parent to check off approved consoles or games in Child Mode Settings."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.82f),
                    textAlign = TextAlign.Center
                )
                if (isFavoritesTab && hasAnyApprovedGames) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.primaryAccent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onShowAllGames() }
                    ) {
                        Text(
                            text = "Back to All Games",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF04101B),
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }
}
