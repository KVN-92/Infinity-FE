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
import androidx.compose.foundation.layout.widthIn
import com.infinityfe.app.ui.components.InfinityBrandMark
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
import androidx.compose.ui.platform.LocalContext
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
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.display.ConsoleCategory
import com.infinityfe.app.display.ConsoleTierGroup
import com.infinityfe.app.display.EMPTY_GAMES_MESSAGE
import com.infinityfe.app.display.GameBrowseLayoutMode
import com.infinityfe.app.display.GameSortOrder
import com.infinityfe.app.display.groupConsolesIntoBrandTiers
import com.infinityfe.app.emulator.EmulatorCatalog
import com.infinityfe.app.ui.components.AuthenticConsoleHeaderWordmark
import com.infinityfe.app.ui.components.ButtonGlyphCap
import com.infinityfe.app.ui.components.ConsoleCard
import com.infinityfe.app.ui.components.ConsoleFocusItem
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.ConsoleScrollIndicatorsBox
import com.infinityfe.app.ui.components.HeaderShortcutIconButton
import com.infinityfe.app.ui.components.HeaderSortShortcutButton
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.components.LOCKED_LIST_ROWS
import com.infinityfe.app.ui.components.LockedPagedListStage
import com.infinityfe.app.ui.components.TieredConsolesCarouselView
import com.infinityfe.app.ui.components.artworkImageRequest
import com.infinityfe.app.ui.components.artworkModel
import com.infinityfe.app.ui.components.browseLayoutModeIcon
import com.infinityfe.app.ui.components.formatPlaytime
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalButtonGlyphGeneration
import com.infinityfe.app.ui.theme.LocalButtonGlyphStyle
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.theme.smartCenterScrollToItem
import com.infinityfe.app.ui.viewmodel.ConsoleTileInfo
import com.infinityfe.app.ui.viewmodel.ConsoleTileKind
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.ui.platform.LocalDensity
import com.infinityfe.app.ui.components.ControllerSearchBar
import com.infinityfe.app.ui.components.highContrastOnAccent
import com.infinityfe.app.ui.input.buttonGlyphsFor
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue
import kotlin.math.sign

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
    ConsoleTileKind.ALL_GAMES_FOLDER,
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
    stylizedConsoleId: String? = null,
    stylizedConsoleKind: ConsoleTileKind = ConsoleTileKind.ROM_PLATFORM,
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
    searchPlaceholder: String = "Search games...",
    accentColor: Color = LocalAccentColor.current,
    overlayFloatingSearch: Boolean = false,
    browseLayoutMode: GameBrowseLayoutMode? = null,
    onCycleBrowseLayoutMode: (() -> Unit)? = null,
    sortOrder: GameSortOrder? = null,
    isSortActive: Boolean = false,
    onCycleSortOrder: (() -> Unit)? = null,
    onOpenAzQuickJump: (() -> Unit)? = null,
    onOpenSurpriseMe: (() -> Unit)? = null,
    activeCompletionFilterLabel: String? = null,
    onCycleCompletionFilter: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    filterContent: (@Composable () -> Unit)? = null
) {
    val glyphGeneration = if (buttonGlyphStyle == LocalButtonGlyphStyle.current) {
        LocalButtonGlyphGeneration.current
    } else {
        ButtonGlyphGeneration.defaultFor(buttonGlyphStyle)
    }
    val glyphs = buttonGlyphsFor(glyphGeneration)
    val metrics = LocalThorDisplayMetrics.current
    val compact = metrics.compactHud
    val ultraCompact = metrics.isCompactDisplay || metrics.widthDp < 500
    val horizontalPadding = when {
        ultraCompact -> UiTokens.TopHeaderHorizontalPaddingUltraCompact
        compact -> UiTokens.TopHeaderHorizontalPaddingCompact
        else -> UiTokens.TopHeaderHorizontalPadding
    }
    val isQueryActive = searchQuery.isNotBlank()
    val useFloatingPillOnly = overlayFloatingSearch &&
        !isSearchOpen &&
        isAtRoot &&
        !showInlineTitle &&
        filterContent == null

    if (useFloatingPillOnly) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(end = horizontalPadding, top = if (compact) 4.dp else 6.dp)
                .testTag("local_library_header_bar"),
            contentAlignment = Alignment.TopEnd
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onOpenSurpriseMe != null) {
                    HeaderShortcutIconButton(
                        icon = Icons.Rounded.AutoAwesome,
                        contentDescription = "Surprise Me Random Game",
                        shortcutGlyph = "",
                        glyphGeneration = glyphGeneration,
                        accentColor = accentColor,
                        buttonTestTag = "header_surprise_me_trigger",
                        onClick = {
                            onTouchInput()
                            onOpenSurpriseMe()
                        }
                    )
                }
                if (browseLayoutMode != null && onCycleBrowseLayoutMode != null) {
                    HeaderShortcutIconButton(
                        icon = browseLayoutModeIcon(browseLayoutMode),
                        contentDescription = "Switch View (${browseLayoutMode.label})",
                        shortcutGlyph = glyphs.favorite,
                        glyphGeneration = glyphGeneration,
                        accentColor = accentColor,
                        buttonTestTag = "header_view_mode_trigger",
                        onClick = {
                            onTouchInput()
                            onCycleBrowseLayoutMode()
                        }
                    )
                }
                if (sortOrder != null && onCycleSortOrder != null) {
                    HeaderSortShortcutButton(
                        sortOrder = sortOrder,
                        glyphGeneration = glyphGeneration,
                        accentColor = accentColor,
                        isActive = isSortActive,
                        onClick = {
                            onTouchInput()
                            onCycleSortOrder()
                        }
                    )
                }
                HeaderShortcutIconButton(
                    icon = Icons.Rounded.Search,
                    contentDescription = "Search",
                    shortcutGlyph = glyphs.search,
                    glyphGeneration = glyphGeneration,
                    accentColor = accentColor,
                    isActive = isQueryActive,
                    buttonTestTag = "library_search_trigger",
                    onClick = {
                        onTouchInput()
                        onOpenSearch()
                    }
                )
            }
        }
        return
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (overlayFloatingSearch && isSearchOpen) {
                    Modifier.background(InfinityColors.ObsidianBase.copy(alpha = 0.92f))
                } else {
                    Modifier
                }
            )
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
                    if (!stylizedConsoleId.isNullOrBlank()) {
                        AuthenticConsoleHeaderWordmark(
                            consoleId = stylizedConsoleId,
                            displayName = title,
                            kind = stylizedConsoleKind,
                            accentHint = accentColor,
                            compact = compact,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .testTag("library_header_title")
                        )
                    } else {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .testTag("library_header_title")
                        )
                    }

                    if (!subtitle.isNullOrBlank()) {
                        InfinityPillBadge(
                            text = subtitle,
                            accent = accentColor,
                            modifier = Modifier.testTag("library_header_count_pill")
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

            // Far-Right: Status Filter -> A-Z [R3] -> Surprise Me -> View-Switch [X] -> Sort [L3] -> Search [Y]
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onCycleCompletionFilter != null) {
                    val filterActive = !activeCompletionFilterLabel.isNullOrBlank()
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (filterActive) accentColor.copy(alpha = 0.22f) else InfinityColors.ObsidianContainer.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, if (filterActive) accentColor else InfinityColors.HairlineBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                onTouchInput()
                                onCycleCompletionFilter()
                            }
                            .testTag("header_completion_filter_trigger")
                    ) {
                        Text(
                            text = activeCompletionFilterLabel ?: "Status",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (filterActive) accentColor else InfinityColors.TextSecondary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
                if (onOpenAzQuickJump != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = InfinityColors.ObsidianContainer.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                onTouchInput()
                                onOpenAzQuickJump()
                            }
                            .testTag("header_az_jump_trigger")
                    ) {
                        Text(
                            text = "A–Z",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = InfinityMonoFont,
                            fontWeight = FontWeight.ExtraBold,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
                if (onOpenSurpriseMe != null) {
                    HeaderShortcutIconButton(
                        icon = Icons.Rounded.AutoAwesome,
                        contentDescription = "Surprise Me Random Game",
                        shortcutGlyph = "",
                        glyphGeneration = glyphGeneration,
                        accentColor = accentColor,
                        buttonTestTag = "header_surprise_me_trigger",
                        onClick = {
                            onTouchInput()
                            onOpenSurpriseMe()
                        }
                    )
                }
                if (browseLayoutMode != null && onCycleBrowseLayoutMode != null) {
                    HeaderShortcutIconButton(
                        icon = browseLayoutModeIcon(browseLayoutMode),
                        contentDescription = "Switch View (${browseLayoutMode.label})",
                        shortcutGlyph = glyphs.favorite,
                        glyphGeneration = glyphGeneration,
                        accentColor = accentColor,
                        buttonTestTag = "header_view_mode_trigger",
                        onClick = {
                            onTouchInput()
                            onCycleBrowseLayoutMode()
                        }
                    )
                }
                if (sortOrder != null && onCycleSortOrder != null) {
                    HeaderSortShortcutButton(
                        sortOrder = sortOrder,
                        glyphGeneration = glyphGeneration,
                        accentColor = accentColor,
                        isActive = isSortActive,
                        onClick = {
                            onTouchInput()
                            onCycleSortOrder()
                        }
                    )
                }
                HeaderShortcutIconButton(
                    icon = if (isSearchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = if (isSearchOpen) "Close Search" else "Search",
                    shortcutGlyph = glyphs.search,
                    glyphGeneration = glyphGeneration,
                    accentColor = accentColor,
                    isActive = isSearchOpen || isQueryActive,
                    buttonTestTag = "library_search_trigger",
                    onClick = {
                        onTouchInput()
                        if (isSearchOpen) onCloseSearch() else onOpenSearch()
                    }
                )
            }
        }

        // Expandable centered mockup Search pill when clicked or [Y] pressed
        AnimatedVisibility(
            visible = isSearchOpen,
            enter = expandVertically(animationSpec = ConsoleMotion.IntSizeSpring) + fadeIn(tween(110)),
            exit = shrinkVertically(animationSpec = tween(90)) + fadeOut(tween(90))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.widthIn(max = 540.dp).fillMaxWidth(),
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
    buttonGlyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.XBOX,
    onTouchInput: () -> Unit = {},
    searchFieldId: String = "library_search",
    searchPlaceholder: String = "Search games...",
    showInlineTitle: Boolean = true,
    browseLayoutMode: GameBrowseLayoutMode? = null,
    onCycleBrowseLayoutMode: (() -> Unit)? = null,
    sortOrder: GameSortOrder? = null,
    isSortActive: Boolean = false,
    onCycleSortOrder: (() -> Unit)? = null,
    onOpenAzQuickJump: (() -> Unit)? = null,
    onOpenSurpriseMe: (() -> Unit)? = null,
    activeCompletionFilterLabel: String? = null,
    onCycleCompletionFilter: (() -> Unit)? = null,
    filterContent: (@Composable () -> Unit)? = null
) {
    val accent = LocalAccentColor.current
    val platColor = DynamicPaletteExtractor.parseColorSafe(console.accentHex, accent)
    val countLabel = formatConsoleHeaderCount(console)

    LocalLibraryHeaderBar(
        title = console.displayName,
        subtitle = countLabel,
        showInlineTitle = showInlineTitle,
        stylizedConsoleId = console.silhouetteId,
        stylizedConsoleKind = console.kind,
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
        browseLayoutMode = browseLayoutMode,
        onCycleBrowseLayoutMode = onCycleBrowseLayoutMode,
        sortOrder = sortOrder,
        isSortActive = isSortActive,
        onCycleSortOrder = onCycleSortOrder,
        onOpenAzQuickJump = onOpenAzQuickJump,
        onOpenSurpriseMe = onOpenSurpriseMe,
        activeCompletionFilterLabel = activeCompletionFilterLabel,
        onCycleCompletionFilter = onCycleCompletionFilter,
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
    onHighlightConsole: (String) -> Unit,
    onOpenConsole: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenRommServer: () -> Unit,
    modifier: Modifier = Modifier,
    consoleTiers: List<ConsoleTierGroup> = remember(consoles) { groupConsolesIntoBrandTiers(consoles) },
    rememberedConsoleIdByTier: Map<String, String> = emptyMap(),
    activeBrandFilterId: String? = null,
    onSelectBrandFilter: ((String?) -> Unit)? = null,
    layoutMode: GameBrowseLayoutMode = GameBrowseLayoutMode.COVERFLOW_3D,
    buttonGlyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.XBOX,
    inConsolesFolder: Boolean = false,
    openedCategory: ConsoleCategory? = null,
    onNavigateBack: () -> Unit = {}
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

        if (consoleTiers.isEmpty()) {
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

        TieredConsolesCarouselView(
            tiers = consoleTiers,
            highlightedTileId = highlightedConsoleId,
            rememberedTileIdByTier = rememberedConsoleIdByTier,
            layoutMode = layoutMode,
            isControllerMode = isControllerMode,
            buttonGlyphStyle = buttonGlyphStyle,
            onHighlightTile = onHighlightConsole,
            onOpenTile = onOpenConsole,
            activeBrandFilterId = activeBrandFilterId,
            onSelectBrandFilter = onSelectBrandFilter,
            testTagPrefix = "local",
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("consoles_carousel")
        )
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
            val context = LocalContext.current
            val bgArt = remember(targetConsole.previewCovers, context) {
                targetConsole.previewCovers.firstOrNull()?.let { artworkImageRequest(context, it, 600, 360) }
            }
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
                                        ConsoleTileKind.ALL_GAMES_FOLDER -> Icons.Rounded.AllInclusive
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
                            ConsoleTileKind.ALL_GAMES_FOLDER ->
                                "${targetConsole.subtitle ?: "${targetConsole.gameCount} games"} • All games on your device"
                            ConsoleTileKind.FAVORITES_FOLDER ->
                                "${targetConsole.subtitle ?: "${targetConsole.gameCount} games"} • Your favorited games"
                            ConsoleTileKind.RECENT_FOLDER ->
                                "${targetConsole.subtitle ?: ""} • Games you played recently"
                            ConsoleTileKind.COLLECTIONS_FOLDER ->
                                "${targetConsole.subtitle ?: ""} • Your custom game lists"
                            ConsoleTileKind.CONSOLES_FOLDER ->
                                "${targetConsole.subtitle ?: ""} • ${targetConsole.gameCount} total games on your device"
                            ConsoleTileKind.CONSOLE_CATEGORY ->
                                "${targetConsole.subtitle ?: ""} • ${targetConsole.gameCount} games • ${targetConsole.manufacturer}"
                            ConsoleTileKind.ANDROID_GAMES ->
                                "${targetConsole.gameCount} Android games • Open on Top or Bottom screen"
                            ConsoleTileKind.CUSTOM_FOLDER ->
                                "${targetConsole.subtitle ?: "${targetConsole.gameCount} apps"} • Custom App Folder"
                            ConsoleTileKind.ROM_PLATFORM -> listOfNotNull(
                                "${targetConsole.gameCount} games on device",
                                if (targetConsole.totalPlaytimeSeconds > 0L) "Playtime: ${formatPlaytime(targetConsole.totalPlaytimeSeconds)}" else null,
                                defaultEmu?.let { "Player: ${it.name}" }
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
                                ConsoleTileKind.ALL_GAMES_FOLDER -> "Browse All Games"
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
                            val context = LocalContext.current
                            targetConsole.previewCovers.take(3).forEach { path ->
                                val model = remember(path, context) {
                                    artworkImageRequest(context, path, 200, 280)
                                }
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
            start = UiTokens.GameListHorizontalInset,
            end = 8.dp,
            top = UiTokens.GameListVerticalPadding,
            bottom = 10.dp
        ),
        rowSpacing = 6.dp,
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
            platformAccentHex = plat?.accentHex ?: "#38BDF8",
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
    platformAccentHex: String,
    isSelected: Boolean,
    isControllerMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    fillLockedSlot: Boolean = false,
    onSelectFocus: () -> Unit = {}
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val accent = LocalAccentColor.current
    val platColor = remember(platformAccentHex, accent) {
        DynamicPaletteExtractor.parseColorSafe(platformAccentHex, accent)
    }
    val artPath = game.coverArtPath ?: game.screenshotPath ?: game.heroArtPath
    val thumbWidth = if (compact || fillLockedSlot) UiTokens.GameListThumbCompactWidth else UiTokens.GameListThumbWidth
    val thumbHeight = if (compact || fillLockedSlot) UiTokens.GameListThumbCompactHeight else UiTokens.GameListThumbHeight
    val targetWPx = remember(thumbWidth, density) { with(density) { thumbWidth.roundToPx() } }
    val targetHPx = remember(thumbHeight, density) { with(density) { thumbHeight.roundToPx() } }
    val coverModel = remember(artPath, targetWPx, targetHPx, context) {
        artworkImageRequest(context, artPath, targetWPx, targetHPx)
    }

    ConsoleFocusItem(
        focusKey = game.id,
        isSelected = isSelected,
        isControllerMode = isControllerMode,
        accent = accent,
        shape = RoundedCornerShape(10.dp),
        focusedScale = if (fillLockedSlot) 1.008f else UiTokens.GameListFocusedScale,
        containerColor = InfinityColors.ObsidianContainer.copy(alpha = 0.90f),
        focusedContainerColor = InfinityColors.ObsidianElevated,
        canAutoRequestFocus = false,
        bringIntoViewOnFocus = !fillLockedSlot,
        onFocused = onSelectFocus,
        modifier = modifier
            .padding(horizontal = UiTokens.GameListFocusInset)
            .then(if (fillLockedSlot) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
            .testTag("game_list_row_${game.id}")
    ) {
        Row(
            modifier = Modifier
                .then(
                    if (fillLockedSlot) Modifier.fillMaxSize()
                    else Modifier.fillMaxWidth().heightIn(min = UiTokens.GameListRowMinHeight)
                )
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .padding(
                    horizontal = UiTokens.GameListRowHorizontalPadding,
                    vertical = when {
                        fillLockedSlot -> 4.dp
                        compact -> UiTokens.GameListRowCompactVerticalPadding
                        else -> UiTokens.GameListRowVerticalPadding
                    }
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = if (fillLockedSlot) {
                    Modifier
                        .fillMaxHeight()
                        .aspectRatio(0.76f)
                        .widthIn(min = 24.dp, max = 38.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(InfinityColors.ObsidianBase)
                } else {
                    Modifier
                        .width(thumbWidth)
                        .height(thumbHeight)
                        .clip(RoundedCornerShape(6.dp))
                        .background(InfinityColors.ObsidianBase)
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
                            tint = InfinityColors.Danger,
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
                    val compStatus = remember(game.completionStatus) {
                        com.infinityfe.app.data.prefs.GameCompletionStatus.fromRaw(game.completionStatus)
                    }
                    if (compStatus != com.infinityfe.app.data.prefs.GameCompletionStatus.UNPLAYED) {
                        val statusColor = when (compStatus) {
                            com.infinityfe.app.data.prefs.GameCompletionStatus.PLAYING -> accent
                            com.infinityfe.app.data.prefs.GameCompletionStatus.BEATEN -> InfinityColors.EnabledGreen
                            com.infinityfe.app.data.prefs.GameCompletionStatus.COMPLETED_100 -> InfinityColors.TrophyGold
                            com.infinityfe.app.data.prefs.GameCompletionStatus.DROPPED -> InfinityColors.TextMuted
                            com.infinityfe.app.data.prefs.GameCompletionStatus.UNPLAYED -> accent
                        }
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = statusColor.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.50f))
                        ) {
                            Text(
                                text = compStatus.shortBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = InfinityMonoFont,
                                fontWeight = FontWeight.Bold,
                                color = statusColor,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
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
