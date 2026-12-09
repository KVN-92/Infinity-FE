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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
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
import coil.compose.AsyncImage
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.data.db.deduplicateGameList
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.display.ConsoleCategory
import com.infinityfe.app.display.EMPTY_GAMES_MESSAGE
import com.infinityfe.app.emulator.EmulatorCatalog
import com.infinityfe.app.ui.components.ConsoleCard
import com.infinityfe.app.ui.components.ConsoleFocusItem
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.ConsoleScrollIndicatorsBox
import com.infinityfe.app.ui.components.artworkModel
import com.infinityfe.app.ui.components.formatPlaytime
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.theme.smartCenterScrollToItem
import com.infinityfe.app.ui.viewmodel.ConsoleTileInfo
import com.infinityfe.app.ui.viewmodel.ConsoleTileKind
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import com.infinityfe.app.ui.components.ControllerSearchBar
import com.infinityfe.app.ui.components.highContrastOnAccent
import com.infinityfe.app.ui.input.buttonGlyphsFor
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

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

fun formatConsoleHeaderCount(console: ConsoleTileInfo): String = when (console.kind) {
    ConsoleTileKind.FAVORITES_FOLDER,
    ConsoleTileKind.RECENT_FOLDER,
    ConsoleTileKind.COLLECTIONS_FOLDER,
    ConsoleTileKind.CONSOLES_FOLDER,
    ConsoleTileKind.CONSOLE_CATEGORY,
    ConsoleTileKind.CUSTOM_FOLDER -> console.subtitle ?: "${console.gameCount}"
    ConsoleTileKind.ANDROID_GAMES,
    ConsoleTileKind.ROM_PLATFORM -> "${console.gameCount} ${if (console.gameCount == 1) "game" else "games"}"
}

@Composable
fun LocalLibraryHeaderBar(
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
    buttonGlyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.XBOX,
    onTouchInput: () -> Unit = {},
    searchFieldId: String = "library_search",
    searchPlaceholder: String = "Search ROMs...",
    accentColor: Color = LocalAccentColor.current,
    modifier: Modifier = Modifier,
    filterContent: (@Composable () -> Unit)? = null
) {
    val glyphs = buttonGlyphsFor(buttonGlyphStyle)
    val metrics = LocalThorDisplayMetrics.current
    val compact = metrics.compactHud
    val ultraCompact = metrics.widthDp < 460
    val horizontalPadding = when {
        ultraCompact -> UiTokens.TopHeaderHorizontalPaddingUltraCompact
        compact -> UiTokens.TopHeaderHorizontalPaddingCompact
        else -> UiTokens.TopHeaderHorizontalPadding
    }
    val isQueryActive = searchQuery.isNotBlank()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("local_library_header_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = horizontalPadding,
                    vertical = UiTokens.LibrarySubHeaderVerticalPadding
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(UiTokens.TopHeaderSlotSpacing)
        ) {
            // Left / Middle slot occupies all remaining width so the search trigger stays flush to the far right edge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(UiTokens.TopHeaderSlotSpacing),
                modifier = Modifier.weight(1f)
            ) {
                if (!isAtRoot && !isControllerMode) {
                    ConsoleOsActionButton(
                        label = backLabel,
                        onClick = {
                            onTouchInput()
                            onBack()
                        },
                        accent = accentColor,
                        primary = false,
                        leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                        compact = true,
                        modifier = Modifier.testTag("library_header_back_button")
                    )
                }

                if (showInlineTitle && title.isNotBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = InfinityColors.ObsidianContainer.copy(alpha = 0.86f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)),
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(
                                imageVector = Icons.Rounded.AllInclusive,
                                contentDescription = "Infinity FE",
                                tint = accentColor,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("library_header_title")
                    )

                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = InfinityColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (filterContent != null && !isSearchOpen) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 4.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        filterContent()
                    }
                }
            }

            // Far-Right: Search Trigger (magnifying glass + Y button glyph flush directly beneath top-right battery/clock pill)
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (isSearchOpen || isQueryActive) accentColor.copy(alpha = 0.22f) else InfinityColors.ObsidianContainer.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, if (isSearchOpen || isQueryActive) accentColor else InfinityColors.HairlineBorder),
                modifier = Modifier
                    .testTag("library_search_trigger")
                    .clip(RoundedCornerShape(999.dp))
                    .clickable {
                        onTouchInput()
                        if (isSearchOpen) onCloseSearch() else onOpenSearch()
                    }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = if (isSearchOpen || isQueryActive) accentColor else InfinityColors.TextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (isSearchOpen || isQueryActive) accentColor else InfinityColors.SurfaceCard,
                        border = BorderStroke(1.dp, (if (isSearchOpen || isQueryActive) accentColor else InfinityColors.TextSecondary).copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = glyphs.search,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isSearchOpen || isQueryActive) highContrastOnAccent(accentColor) else InfinityColors.TextSecondary,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                    if (isQueryActive && !isSearchOpen) {
                        Text(
                            text = searchQuery,
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Expandable Search Input / Overlay when search is opened
        AnimatedVisibility(
            visible = isSearchOpen,
            enter = expandVertically(animationSpec = ConsoleMotion.IntSizeSpring) + fadeIn(tween(110)),
            exit = shrinkVertically(animationSpec = tween(90)) + fadeOut(tween(90))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding, vertical = 4.dp),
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
                ConsoleOsActionButton(
                    label = if (searchQuery.isNotBlank()) "Clear" else "Close",
                    onClick = {
                        onTouchInput()
                        if (searchQuery.isNotBlank()) onSearchQueryChange("")
                        onCloseSearch()
                    },
                    accent = accentColor,
                    primary = false,
                    compact = true,
                    leadingIcon = Icons.Rounded.Close,
                    modifier = Modifier.testTag("library_search_close_button")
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
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
    isSearchOpen: Boolean = false,
    onOpenSearch: () -> Unit = {},
    onCloseSearch: () -> Unit = {},
    activeTextEditId: String? = null,
    onBeginTextEdit: (String) -> Unit = {},
    onEndTextEdit: (String?) -> Unit = {},
    buttonGlyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.XBOX,
    onTouchInput: () -> Unit = {},
    searchFieldId: String = "library_search",
    searchPlaceholder: String = "Search ROMs...",
    showInlineTitle: Boolean = false,
    modifier: Modifier = Modifier,
    filterContent: (@Composable () -> Unit)? = null
) {
    val accent = LocalAccentColor.current
    val platColor = DynamicPaletteExtractor.parseColorSafe(console.accentHex, accent)
    val countLabel = formatConsoleHeaderCount(console)

    LocalLibraryHeaderBar(
        title = console.displayName,
        subtitle = countLabel,
        showInlineTitle = showInlineTitle,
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
        accentColor = platColor,
        filterContent = filterContent,
        modifier = modifier
    )
}

@Composable
fun ConsolesCarouselView(
    consoles: List<ConsoleTileInfo>,
    highlightedConsoleId: String?,
    allGamesCount: Int,
    isControllerMode: Boolean,
    buttonGlyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.XBOX,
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
                            ConsoleOsActionButton(
                                label = "Open Settings",
                                onClick = onOpenSettings,
                                accent = accent,
                                primary = true,
                                leadingIcon = Icons.Rounded.FolderOpen,
                                modifier = Modifier.testTag("empty_open_settings_button")
                            )
                            ConsoleOsActionButton(
                                label = "RomM",
                                onClick = onOpenRommServer,
                                accent = accent,
                                primary = false,
                                leadingIcon = Icons.Rounded.CloudDownload
                            )
                        }
                    }
                }
            }
            return@Column
        }

        if (allGamesCount == 0 && !inConsolesFolder) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = InfinityColors.ObsidianContainer,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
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
                        ConsoleOsActionButton(
                            label = "Settings",
                            onClick = onOpenSettings,
                            accent = accent,
                            primary = true,
                            leadingIcon = Icons.Rounded.FolderOpen,
                            compact = true
                        )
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
                    pagerState.animateScrollToPage(
                        page = targetIdx,
                        animationSpec = ConsoleMotion.CarouselSnapSpring
                    )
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
                        val scale = lerp(0.84f, 1.06f, focusFraction)
                        val liftPx = lerp(6f, if (compactHeight) -6f else -10f, focusFraction)
                        val cardAlpha = lerp(0.55f, 1f, focusFraction)
                        val isCentered = page == pagerState.currentPage &&
                            pagerState.currentPageOffsetFraction.absoluteValue < 0.25f
                        val cardFocusRequester = remember(console.id) { FocusRequester() }

                        LaunchedEffect(isCentered, isControllerMode, pagerState.isScrollInProgress) {
                            if (isControllerMode && isCentered && !pagerState.isScrollInProgress) {
                                runCatching { cardFocusRequester.requestFocus() }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(focusFraction * 10f)
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    translationY = liftPx
                                    alpha = cardAlpha
                                }
                                .focusRequester(cardFocusRequester)
                                .onFocusChanged { state ->
                                    if (state.isFocused && console.id != latestHighlightedId) {
                                        onHighlightConsole(console.id)
                                    }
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
                                            pagerState.animateScrollToPage(
                                                page = page,
                                                animationSpec = ConsoleMotion.CarouselSnapSpring
                                            )
                                        }
                                    }
                                },
                                onDoubleClickOrOpen = { onOpenConsole(console.id) },
                                compact = compactHeight,
                                maxPreviewCoverHeight = maxCoverHeight,
                                isControllerMode = isControllerMode,
                                buttonGlyphStyle = buttonGlyphStyle,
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
                                    val dotWidth by animateDpAsState(
                                        targetValue = if (active) 18.dp else 6.dp,
                                        animationSpec = ConsoleMotion.DpContainerSpring,
                                        label = "carouselDotW"
                                    )
                                    val dotColor by animateColorAsState(
                                        targetValue = if (active) dotAccent else InfinityColors.BorderSubtle,
                                        animationSpec = ConsoleMotion.MicroColorSpec,
                                        label = "carouselDotC"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .height(6.dp)
                                            .width(dotWidth)
                                            .clip(CircleShape)
                                            .background(dotColor)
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
    AnimatedContent(
        targetState = console,
        transitionSpec = { ConsoleMotion.crossfadeTransition() },
        contentKey = { it.id },
        modifier = modifier.fillMaxSize(),
        label = "consoleShowcaseCrossfade"
    ) { targetConsole ->
        val platColor = DynamicPaletteExtractor.parseColorSafe(targetConsole.accentHex, accent)
        val platformEntity = if (targetConsole.kind == ConsoleTileKind.ROM_PLATFORM) {
            uiState.platforms.firstOrNull { it.platform.id == targetConsole.id }?.platform
        } else null
        val defaultEmu = platformEntity?.defaultEmulatorId?.let { id ->
            EmulatorCatalog.findById(id, uiState.customEmulators)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            val bgArt = artworkModel(targetConsole.previewCovers.firstOrNull())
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
                border = BorderStroke(1.5.dp, platColor.copy(alpha = 0.62f)),
                modifier = Modifier.fillMaxSize()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    platColor.copy(alpha = 0.16f),
                                    InfinityColors.SurfaceObsidian.copy(alpha = 0.92f)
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
                                    val badgeIcon = when (targetConsole.kind) {
                                        ConsoleTileKind.FAVORITES_FOLDER -> Icons.Rounded.Favorite
                                        ConsoleTileKind.RECENT_FOLDER -> Icons.Rounded.Schedule
                                        ConsoleTileKind.COLLECTIONS_FOLDER -> Icons.Rounded.FolderSpecial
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
                                        text = targetConsole.shortName,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = platColor
                                    )
                                }
                            }
                            if (targetConsole.kind == ConsoleTileKind.ROM_PLATFORM) {
                                Text(
                                    text = "${targetConsole.manufacturer} • ${targetConsole.releaseYear}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = InfinityColors.TextSecondary
                                )
                            }
                            if (targetConsole.usesDualScreen) {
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
                            text = targetConsole.displayName,
                            style = MaterialTheme.typography.displaySmall,
                            color = InfinityColors.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        val detailsLine = when (targetConsole.kind) {
                            ConsoleTileKind.FAVORITES_FOLDER ->
                                "${targetConsole.subtitle ?: "${targetConsole.gameCount} games"} • Pinned favorite games"
                            ConsoleTileKind.RECENT_FOLDER ->
                                "${targetConsole.subtitle ?: ""} • Recently launched titles"
                            ConsoleTileKind.COLLECTIONS_FOLDER ->
                                "${targetConsole.subtitle ?: ""} • Curated custom game sets"
                            ConsoleTileKind.CONSOLES_FOLDER ->
                                "${targetConsole.subtitle ?: ""} • ${targetConsole.gameCount} total local games"
                            ConsoleTileKind.CONSOLE_CATEGORY ->
                                "${targetConsole.subtitle ?: ""} • ${targetConsole.gameCount} games • ${targetConsole.manufacturer}"
                            ConsoleTileKind.ANDROID_GAMES ->
                                "${targetConsole.gameCount} Android games • Launch on Top or Bottom screen"
                            ConsoleTileKind.CUSTOM_FOLDER ->
                                "${targetConsole.subtitle ?: "${targetConsole.gameCount} apps"} • Custom Console Menu Folder"
                            ConsoleTileKind.ROM_PLATFORM -> listOfNotNull(
                                "${targetConsole.gameCount} local games",
                                if (targetConsole.totalPlaytimeSeconds > 0L) "Playtime: ${formatPlaytime(targetConsole.totalPlaytimeSeconds)}" else null,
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
                            val openLabel = when (targetConsole.kind) {
                                ConsoleTileKind.FAVORITES_FOLDER -> "Open Favorites"
                                ConsoleTileKind.RECENT_FOLDER -> "Open Recent"
                                ConsoleTileKind.COLLECTIONS_FOLDER -> "Browse Collections"
                                ConsoleTileKind.CONSOLES_FOLDER -> "Open Consoles"
                                ConsoleTileKind.CONSOLE_CATEGORY -> "Open ${targetConsole.displayName}"
                                ConsoleTileKind.ANDROID_GAMES -> "Browse Android Games"
                                ConsoleTileKind.CUSTOM_FOLDER -> "Browse ${targetConsole.displayName}"
                                ConsoleTileKind.ROM_PLATFORM -> "Open ${targetConsole.shortName} Library"
                            }
                            ConsoleOsActionButton(
                                label = openLabel,
                                onClick = { onOpenConsole(targetConsole.id) },
                                accent = platColor,
                                primary = true,
                                trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward
                            )
                        }
                    }

                    if (targetConsole.previewCovers.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxHeight(0.84f),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            targetConsole.previewCovers.take(3).forEach { path ->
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
    val deduplicatedGames = remember(games) {
        deduplicateGameList(games)
    }

    val listState = rememberLazyListState()
    LaunchedEffect(selectedGameId, deduplicatedGames.size) {
        val idx = deduplicatedGames.indexOfFirst { it.id == selectedGameId }
        if (idx >= 0) {
            listState.smartCenterScrollToItem(idx)
        }
    }

    ConsoleScrollIndicatorsBox(
        listState = listState,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                horizontal = UiTokens.GameListHorizontalInset,
                vertical = UiTokens.GameListVerticalPadding
            ),
            verticalArrangement = Arrangement.spacedBy(UiTokens.GameListItemSpacing),
            modifier = Modifier
                .fillMaxSize()
                .testTag("games_vertical_list")
        ) {
            items(
                items = deduplicatedGames,
                key = { game -> "game_${game.id}_${game.platformId}_${game.uniqueKey.ifBlank { game.romPath ?: game.fileName }}" }
            ) { game ->
                val plat = platformsById[game.platformId]
                val selected = game.id == selectedGameId
                GameListRow(
                    game = game,
                    platformShortName = plat?.shortName ?: game.platformId.uppercase(),
                    platformAccentHex = plat?.accentHex ?: "#38BDF8",
                    isSelected = selected,
                    isControllerMode = isControllerMode,
                    compact = compact,
                    onSelectFocus = { onSelectGame(game.id) },
                    onClick = {
                        if (selected) onLaunchGame(game) else onSelectGame(game.id)
                    },
                    onLongClick = { onOpenDetails(game.id) },
                    onOpenDetails = { onOpenDetails(game.id) }
                )
            }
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
    onSelectFocus: () -> Unit = {},
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val platColor = DynamicPaletteExtractor.parseColorSafe(platformAccentHex, accent)
    val coverModel = artworkModel(game.coverArtPath ?: game.screenshotPath ?: game.heroArtPath)
    val thumbWidth = if (compact) UiTokens.GameListThumbCompactWidth else UiTokens.GameListThumbWidth
    val thumbHeight = if (compact) UiTokens.GameListThumbCompactHeight else UiTokens.GameListThumbHeight

    ConsoleFocusItem(
        focusKey = game.id,
        isSelected = isSelected,
        isControllerMode = isControllerMode,
        accent = accent,
        shape = RoundedCornerShape(10.dp),
        focusedScale = UiTokens.GameListFocusedScale,
        containerColor = InfinityColors.ObsidianContainer.copy(alpha = 0.90f),
        focusedContainerColor = InfinityColors.ObsidianElevated,
        canAutoRequestFocus = false,
        bringIntoViewOnFocus = true,
        onFocused = onSelectFocus,
        modifier = modifier
            .padding(horizontal = UiTokens.GameListFocusInset)
            .fillMaxWidth()
            .testTag("game_list_row_${game.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = UiTokens.GameListRowMinHeight)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .padding(
                    horizontal = UiTokens.GameListRowHorizontalPadding,
                    vertical = if (compact) UiTokens.GameListRowCompactVerticalPadding else UiTokens.GameListRowVerticalPadding
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(thumbWidth)
                    .height(thumbHeight)
                    .clip(RoundedCornerShape(6.dp))
                    .background(InfinityColors.ObsidianBase),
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
                                        InfinityColors.ObsidianContainer
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = platformShortName,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = InfinityMonoFont,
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
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = game.title,
                        style = MaterialTheme.typography.titleSmall,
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
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = platColor.copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, platColor.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = platformShortName,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = InfinityMonoFont,
                            fontWeight = FontWeight.Bold,
                            color = platColor,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }

                    val meta = listOfNotNull(
                        game.region?.takeIf { it.isNotBlank() },
                        game.releaseDate?.take(4)?.takeIf { it.isNotBlank() },
                        game.genre?.takeIf { it.isNotBlank() },
                        if (!compact) game.developer?.takeIf { it.isNotBlank() } else null,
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
            }

            if (!isControllerMode) {
                Surface(
                    shape = CircleShape,
                    color = InfinityColors.ObsidianBase,
                    border = BorderStroke(1.dp, InfinityColors.HairlineBorder),
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable { onOpenDetails() }
                        .testTag("game_row_details_${game.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = "Details",
                            tint = InfinityColors.TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
