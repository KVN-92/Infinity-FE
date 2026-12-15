package com.infinityfe.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.infinityfe.app.R
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.data.db.deduplicateGameList
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.prefs.GameCompletionStatus
import com.infinityfe.app.display.ConsoleCategory
import com.infinityfe.app.display.ConsoleTierGroup
import com.infinityfe.app.display.EMPTY_GAMES_MESSAGE
import com.infinityfe.app.display.GameBrowseLayoutMode
import com.infinityfe.app.display.groupConsolesIntoBrandTiers
import com.infinityfe.app.ui.components.CartridgeFallbackCover
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.ControllerSearchBar
import com.infinityfe.app.ui.components.FloatingCornerCircleIconButton
import com.infinityfe.app.ui.components.FramelessHairlineDivider
import com.infinityfe.app.ui.components.FramelessHairlineFocusRow
import com.infinityfe.app.ui.components.FramelessIllustratedEmptyState
import com.infinityfe.app.ui.components.FramelessTabItem
import com.infinityfe.app.ui.components.FramelessUnderlineTabBar
import com.infinityfe.app.ui.components.HudPageNameCornerLabel
import com.infinityfe.app.ui.components.LOCKED_LIST_ROWS
import com.infinityfe.app.ui.components.LockedPagedListStage
import com.infinityfe.app.ui.components.TieredConsolesCarouselView
import com.infinityfe.app.ui.components.artworkImageRequest
import com.infinityfe.app.ui.components.browseLayoutModeIcon
import com.infinityfe.app.ui.components.downloadsStudioIllustrationRes
import com.infinityfe.app.ui.components.formatPlaytime
import com.infinityfe.app.ui.components.resolveBoxArtAspectRatio
import com.infinityfe.app.ui.components.resolvePlatformSignatureColor
import com.infinityfe.app.ui.components.shortBrandFilterLabel
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalIsDualScreenActive
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.viewmodel.ConsoleTileInfo
import com.infinityfe.app.ui.viewmodel.ConsoleTileKind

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
            .padding(horizontal = 14.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!isControllerMode) {
            ConsoleOsActionButton(
                label = if (openedCategory != null) "Consoles" else "Library",
                onClick = onNavigateBack,
                accent = accent,
                primary = false,
                leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                compact = true,
                modifier = Modifier.testTag("hierarchy_back_button")
            )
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
                color = if (openedCategory == null) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
                fontWeight = if (openedCategory == null) FontWeight.Bold else FontWeight.Medium
            )
            if (openedCategory != null) {
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = InfinityColors.TextMuted, modifier = Modifier.size(16.dp))
                Text(
                    text = openedCategory.displayName,
                    style = MaterialTheme.typography.labelLarge,
                    color = InfinityColors.TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

fun formatConsoleHeaderCount(console: ConsoleTileInfo): String = when (console.kind) {
    ConsoleTileKind.ALL_GAMES_FOLDER,
    ConsoleTileKind.FAVORITES_FOLDER,
    ConsoleTileKind.RECENT_FOLDER,
    ConsoleTileKind.COLLECTIONS_FOLDER,
    ConsoleTileKind.CONSOLES_FOLDER,
    ConsoleTileKind.CONSOLE_CATEGORY,
    ConsoleTileKind.CUSTOM_FOLDER -> console.subtitle ?: "${console.gameCount}"
    ConsoleTileKind.ANDROID_GAMES -> "${console.gameCount} ${if (console.gameCount == 1) "app" else "apps"}"
    ConsoleTileKind.ROM_PLATFORM -> "${console.gameCount} ${if (console.gameCount == 1) "game" else "games"}"
}

/**
 * Minimalist borderless Local Library & RomM shelf header with a `1dp` bottom hairline,
 * borderless `Outfit` shelf title + unboxed monospace count, clean borderless underline search,
 * and glowing underline brand filter tabs.
 */
@Composable
fun LocalLibraryHeaderBar(
    modifier: Modifier = Modifier,
    title: String = "",
    subtitle: String? = null,
    showInlineTitle: Boolean = false,
    isAtRoot: Boolean = false,
    isControllerMode: Boolean = false,
    onBack: () -> Unit = {},
    backLabel: String = "Library",
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
    isSearchOpen: Boolean = false,
    onOpenSearch: () -> Unit = {},
    onCloseSearch: () -> Unit = {},
    activeTextEditId: String? = null,
    onBeginTextEdit: (String) -> Unit = {},
    onEndTextEdit: (String?) -> Unit = {},
    buttonGlyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.GENERIC,
    onTouchInput: () -> Unit = {},
    searchFieldId: String = "library_search",
    searchPlaceholder: String = "Search games...",
    accentColor: Color = LocalAccentColor.current,
    browseLayoutMode: GameBrowseLayoutMode? = null,
    onCycleBrowseLayoutMode: (() -> Unit)? = null,
    onOpenPageActions: (() -> Unit)? = null,
    brandFilterTiers: List<ConsoleTierGroup> = emptyList(),
    activeBrandFilterId: String? = null,
    onSelectBrandFilter: ((String?) -> Unit)? = null,
    pageCornerName: String = "Library",
    filterContent: (@Composable () -> Unit)? = null
) {
    val metrics = LocalThorDisplayMetrics.current
    val compact = metrics.compactHud
    val startPad = if (compact) 12.dp else 14.dp
    val topPad = if (compact) 6.dp else 8.dp
    val secondaryAccent = LocalSecondaryAccentColor.current
    val availableBrandTiers = remember(brandFilterTiers) { brandFilterTiers.filter { it.tiles.isNotEmpty() } }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("local_library_header_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = startPad,
                    end = if (compact) 128.dp else 148.dp,
                    top = topPad,
                    bottom = 5.dp
                ),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                HudPageNameCornerLabel(
                    pageName = pageCornerName,
                    accent = accentColor,
                    onClick = onOpenPageActions
                )

                if (!isAtRoot && !isControllerMode) {
                    FloatingCornerCircleIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to $backLabel",
                        onClick = {
                            onTouchInput()
                            onBack()
                        },
                        accent = accentColor,
                        testTag = "library_header_back_button"
                    )
                }

                if (showInlineTitle && title.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .then(
                                if (!isAtRoot && !isControllerMode) {
                                    Modifier.clickable {
                                        onTouchInput()
                                        onBack()
                                    }
                                } else Modifier
                            )
                            .testTag("library_header_title")
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = InfinityDisplayFont,
                                fontSize = if (compact) 16.5.sp else 18.5.sp,
                                letterSpacing = (-0.15).sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = InfinityMonoFont,
                                    fontSize = if (compact) 11.sp else 12.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.SemiBold,
                                color = accentColor,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                } else if (!subtitle.isNullOrBlank() && !isAtRoot) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = InfinityMonoFont,
                            fontSize = if (compact) 11.sp else 12.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.testTag("library_header_count")
                    )
                }

                FloatingCornerCircleIconButton(
                    icon = if (isSearchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = if (isSearchOpen) "Close search" else "Search",
                    onClick = {
                        onTouchInput()
                        if (isSearchOpen) onCloseSearch() else onOpenSearch()
                    },
                    active = isSearchOpen || searchQuery.isNotBlank(),
                    accent = accentColor,
                    testTag = "library_search_trigger"
                )

                if (browseLayoutMode != null && onCycleBrowseLayoutMode != null) {
                    FloatingCornerCircleIconButton(
                        icon = browseLayoutModeIcon(browseLayoutMode),
                        contentDescription = "Change view (${browseLayoutMode.label})",
                        onClick = {
                            onTouchInput()
                            onCycleBrowseLayoutMode()
                        },
                        accent = accentColor,
                        testTag = "header_view_mode_trigger"
                    )
                }

                if (!isSearchOpen && filterContent != null) {
                    filterContent()
                }
            }

            AnimatedVisibility(
                visible = isSearchOpen,
                enter = fadeIn(tween(150)) + expandVertically(tween(170)),
                exit = fadeOut(tween(120)) + shrinkVertically(tween(140))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .padding(top = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ControllerSearchBar(
                            fieldId = searchFieldId,
                            query = searchQuery,
                            onQueryChange = onSearchQueryChange,
                            placeholder = searchPlaceholder,
                            activeTextEditId = activeTextEditId,
                            onBeginEdit = onBeginTextEdit,
                            onEndEdit = onEndTextEdit,
                            isFocused = isControllerMode,
                            buttonGlyphStyle = buttonGlyphStyle,
                            onTouchInput = onTouchInput,
                            modifier = Modifier.weight(1f)
                        )
                        if (searchQuery.isNotBlank()) {
                            FloatingCornerCircleIconButton(
                                icon = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                onClick = {
                                    onTouchInput()
                                    onSearchQueryChange("")
                                },
                                accent = accentColor,
                                testTag = "library_search_close_button"
                            )
                        }
                    }

                    if (availableBrandTiers.size > 1 && onSelectBrandFilter != null) {
                        val brandTabs = remember(availableBrandTiers) {
                            listOf(
                                FramelessTabItem(
                                    id = "__all__",
                                    label = "All",
                                    testTag = "search_brand_filter_all"
                                )
                            ) + availableBrandTiers.map { g ->
                                FramelessTabItem(
                                    id = g.tier.id,
                                    label = shortBrandFilterLabel(g.tier),
                                    countText = "${g.tiles.size}",
                                    testTag = "search_brand_filter_${g.tier.id.lowercase()}"
                                )
                            }
                        }
                        val selectedTabId = activeBrandFilterId ?: "__all__"
                        FramelessUnderlineTabBar(
                            tabs = brandTabs,
                            selectedId = selectedTabId,
                            onSelect = { tabId ->
                                onTouchInput()
                                onSelectBrandFilter(if (tabId == "__all__") null else tabId)
                            },
                            accent = accentColor,
                            secondaryAccent = secondaryAccent,
                            compact = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        if (showInlineTitle || isSearchOpen) {
            FramelessHairlineDivider(accent = accentColor, alpha = 0.08f)
        }
    }
}

@Composable
fun ConsoleDetailHeaderBar(
    console: ConsoleTileInfo,
    isControllerMode: Boolean,
    onBackToConsoles: () -> Unit,
    modifier: Modifier = Modifier,
    backLabel: String = "Back",
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
    isSearchOpen: Boolean = false,
    onOpenSearch: () -> Unit = {},
    onCloseSearch: () -> Unit = {},
    activeTextEditId: String? = null,
    onBeginTextEdit: (String) -> Unit = {},
    onEndTextEdit: (String?) -> Unit = {},
    buttonGlyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.GENERIC,
    onTouchInput: () -> Unit = {},
    searchFieldId: String = "library_search",
    searchPlaceholder: String = "Search games...",
    showInlineTitle: Boolean = true,
    browseLayoutMode: GameBrowseLayoutMode? = null,
    onCycleBrowseLayoutMode: (() -> Unit)? = null,
    onOpenPageActions: (() -> Unit)? = null,
    filterContent: (@Composable () -> Unit)? = null
) {
    val countLabel = formatConsoleHeaderCount(console)
    val dynamicCornerTitle = resolveOpenedLibraryCornerTitle(console)

    LocalLibraryHeaderBar(
        modifier = modifier,
        title = "",
        subtitle = countLabel,
        showInlineTitle = false,
        isAtRoot = false,
        isControllerMode = isControllerMode,
        onBack = onBackToConsoles,
        backLabel = backLabel,
        searchQuery = searchQuery,
        onSearchQueryChange = onSearchQueryChange,
        isSearchOpen = isSearchOpen,
        onOpenSearch = onOpenSearch,
        onCloseSearch = onCloseSearch,
        activeTextEditId = activeTextEditId,
        onBeginTextEdit = onBeginTextEdit,
        onEndTextEdit = onEndTextEdit,
        buttonGlyphStyle = buttonGlyphStyle,
        onTouchInput = onTouchInput,
        searchFieldId = searchFieldId,
        searchPlaceholder = searchPlaceholder,
        accentColor = LocalAccentColor.current,
        browseLayoutMode = browseLayoutMode,
        onCycleBrowseLayoutMode = onCycleBrowseLayoutMode,
        onOpenPageActions = onOpenPageActions,
        pageCornerName = dynamicCornerTitle,
        filterContent = filterContent
    )
}

fun resolveOpenedLibraryCornerTitle(console: ConsoleTileInfo): String = when (console.kind) {
    ConsoleTileKind.ALL_GAMES_FOLDER -> "All Games"
    ConsoleTileKind.FAVORITES_FOLDER -> "Favorites"
    ConsoleTileKind.COLLECTIONS_FOLDER -> "Collections"
    ConsoleTileKind.ANDROID_GAMES -> "Android Games"
    else -> console.displayName.ifBlank { "Library" }
}

@Composable
fun ConsolesCarouselView(
    consoles: List<ConsoleTileInfo>,
    highlightedConsoleId: String?,
    isControllerMode: Boolean,
    onHighlightConsole: (String) -> Unit,
    onOpenConsole: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenRommServer: () -> Unit,
    modifier: Modifier = Modifier,
    consoleTiers: List<ConsoleTierGroup> = remember(consoles) { groupConsolesIntoBrandTiers(consoles) },
    activeBrandFilterId: String? = null,
    onSelectBrandFilter: ((String?) -> Unit)? = null,
    layoutMode: GameBrowseLayoutMode = GameBrowseLayoutMode.COVERFLOW_3D,
    buttonGlyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.GENERIC,
    inConsolesFolder: Boolean = false,
    openedCategory: ConsoleCategory? = null,
    topInsetOverride: Dp? = null,
    onNavigateBack: () -> Unit = {}
) {
    val accent = LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current

    Column(modifier = modifier.fillMaxSize()) {
        if (inConsolesFolder) {
            ConsoleHierarchyBar(
                inConsolesFolder = true,
                openedCategory = openedCategory,
                isControllerMode = isControllerMode,
                onNavigateBack = onNavigateBack
            )
        }

        if (consoleTiers.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("empty_games_message"),
                contentAlignment = Alignment.Center
            ) {
                FramelessIllustratedEmptyState(
                    drawableRes = downloadsStudioIllustrationRes(LocalIsDualScreenActive.current),
                    title = EMPTY_GAMES_MESSAGE,
                    subtitle = "Select your ROM folder in Settings or connect your RomM server to populate your library.",
                    accent = accent,
                    secondaryAccent = secondaryAccent,
                    actionContent = if (!isControllerMode) {
                        {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                ConsoleOsActionButton(
                                    label = "Open Settings",
                                    onClick = onOpenSettings,
                                    accent = accent,
                                    primary = true,
                                    leadingIcon = Icons.Rounded.FolderOpen,
                                    modifier = Modifier.testTag("empty_open_settings_button")
                                )
                                ConsoleOsActionButton(
                                    label = "RomM Server",
                                    onClick = onOpenRommServer,
                                    accent = accent,
                                    primary = false,
                                    leadingIcon = Icons.Rounded.CloudDownload
                                )
                            }
                        }
                    } else null
                )
            }
            return@Column
        }

        TieredConsolesCarouselView(
            tiers = consoleTiers,
            highlightedTileId = highlightedConsoleId,
            layoutMode = layoutMode,
            isControllerMode = isControllerMode,
            buttonGlyphStyle = buttonGlyphStyle,
            onHighlightTile = onHighlightConsole,
            onOpenTile = onOpenConsole,
            activeBrandFilterId = activeBrandFilterId,
            onSelectBrandFilter = onSelectBrandFilter,
            topInsetOverride = topInsetOverride,
            testTagPrefix = "local",
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("consoles_carousel")
        )
    }
}

@Composable
fun GameListView(
    games: List<GameEntity>,
    platformsById: Map<String, PlatformEntity>,
    selectedGameId: Long?,
    isControllerMode: Boolean,
    onSelectGame: (Long) -> Unit,
    onLaunchGame: (GameEntity) -> Unit,
    onOpenDetails: (Long) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val deduplicatedGames = remember(games) {
        deduplicateGameList(games)
    }
    if (deduplicatedGames.isEmpty()) return

    val selectedIdx = remember(deduplicatedGames, selectedGameId) {
        deduplicatedGames.indexOfFirst { it.id == selectedGameId }.coerceAtLeast(0)
    }
    val currentOnSelectGame by rememberUpdatedState(onSelectGame)
    val currentOnLaunchGame by rememberUpdatedState(onLaunchGame)
    val currentOnOpenDetails by rememberUpdatedState(onOpenDetails)

    LockedPagedListStage(
        items = deduplicatedGames,
        selectedIndex = selectedIdx,
        stageTestTag = "games_vertical_list",
        rowsPerPage = LOCKED_LIST_ROWS,
        contentPadding = PaddingValues(
            start = 12.dp,
            end = 10.dp,
            top = 2.dp,
            bottom = 6.dp
        ),
        rowSpacing = 0.dp,
        isControllerMode = isControllerMode,
        itemLabel = { it.title },
        onSelectIndex = { idx ->
            deduplicatedGames.getOrNull(idx)?.let { currentOnSelectGame(it.id) }
        },
        modifier = modifier.fillMaxSize()
    ) { game, _ ->
        val plat = platformsById[game.platformId]
        val selected = game.id == selectedGameId
        val onFocus = remember(game.id) { { currentOnSelectGame(game.id) } }
        val onRowClick = remember(game.id, selected) {
            { if (selected) currentOnLaunchGame(game) else currentOnSelectGame(game.id) }
        }
        val onRowDetails = remember(game.id) { { currentOnOpenDetails(game.id) } }
        GameListRow(
            game = game,
            platformShortName = plat?.shortName ?: game.platformId.uppercase(),
            platformAccentHex = plat?.accentHex,
            isSelected = selected,
            isControllerMode = isControllerMode,
            compact = compact,
            fillLockedSlot = true,
            onSelectFocus = onFocus,
            onClick = onRowClick,
            onLongClick = onRowDetails,
            onOpenDetails = onRowDetails
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GameListRow(
    game: GameEntity,
    platformShortName: String,
    isSelected: Boolean,
    isControllerMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier,
    platformAccentHex: String? = null,
    compact: Boolean = false,
    fillLockedSlot: Boolean = false,
    onSelectFocus: () -> Unit = {}
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val accent = LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current
    val artPath = game.coverArtPath ?: game.screenshotPath ?: game.heroArtPath
    val thumbWidth = if (compact || fillLockedSlot) UiTokens.GameListThumbCompactWidth else UiTokens.GameListThumbWidth
    val thumbHeight = if (compact || fillLockedSlot) UiTokens.GameListThumbCompactHeight else UiTokens.GameListThumbHeight
    val targetWPx = remember(thumbWidth, density) { with(density) { thumbWidth.roundToPx() } }
    val targetHPx = remember(thumbHeight, density) { with(density) { thumbHeight.roundToPx() } }
    val coverModel = remember(artPath, targetWPx, targetHPx, context) {
        artworkImageRequest(context, artPath, targetWPx, targetHPx)
    }
    val boxAspect = remember(game.platformId) {
        resolveBoxArtAspectRatio(game.platformId).coerceIn(0.64f, 1.32f)
    }
    val cartridgeColor = remember(game.platformId, platformAccentHex, accent) {
        resolvePlatformSignatureColor(game.platformId, platformAccentHex, accent)
    }

    FramelessHairlineFocusRow(
        focusKey = game.id,
        isSelected = isSelected,
        isControllerMode = isControllerMode,
        accent = accent,
        secondaryAccent = secondaryAccent,
        canAutoRequestFocus = false,
        bringIntoViewOnFocus = !fillLockedSlot,
        drawBottomHairline = true,
        minHeight = if (compact) 48.dp else UiTokens.GameListRowMinHeight,
        onFocused = onSelectFocus,
        modifier = modifier
            .then(if (fillLockedSlot) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
            .testTag("game_list_row_${game.id}")
    ) { isFocused ->
        Row(
            modifier = Modifier
                .then(if (fillLockedSlot) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = if (fillLockedSlot) {
                    Modifier
                        .fillMaxHeight(0.88f)
                        .aspectRatio(boxAspect)
                        .widthIn(min = 28.dp, max = 56.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF121620))
                } else {
                    Modifier
                        .width(thumbWidth)
                        .height(thumbHeight)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF121620))
                },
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
                    CartridgeFallbackCover(
                        title = game.title,
                        platformShortName = platformShortName,
                        consoleColor = cartridgeColor,
                        compact = true
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = game.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = InfinityDisplayFont
                        ),
                        fontWeight = if (isFocused || isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (game.isFavorite) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = "Favorite",
                            tint = InfinityColors.Danger,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                val compStatus = remember(game.completionStatus) {
                    GameCompletionStatus.fromRaw(game.completionStatus)
                }
                val metaParts = remember(
                    platformShortName,
                    compStatus,
                    game.region,
                    game.releaseDate,
                    game.genre,
                    game.developer,
                    game.playtimeSeconds,
                    game.launchCount,
                    compact
                ) {
                    listOfNotNull(
                        platformShortName,
                        compStatus.takeIf { it != GameCompletionStatus.UNPLAYED }?.shortBadge,
                        game.region?.takeIf { it.isNotBlank() },
                        game.releaseDate?.take(4)?.takeIf { it.isNotBlank() },
                        game.genre?.takeIf { it.isNotBlank() },
                        if (!compact) game.developer?.takeIf { it.isNotBlank() } else null,
                        formatPlaytime(game.playtimeSeconds),
                        if (game.launchCount > 0) "${game.launchCount} plays" else null
                    ).joinToString(" · ")
                }

                Text(
                    text = metaParts,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityMonoFont,
                        fontSize = 10.5.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (isFocused || isSelected) InfinityColors.TextSecondary else InfinityColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!isControllerMode) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.05f))
                        .clickable { onOpenDetails() }
                        .testTag("game_row_details_${game.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = "Details",
                        tint = InfinityColors.TextSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}
