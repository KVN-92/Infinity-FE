package com.infinityfe.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.data.db.deduplicateGameList
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.prefs.GameCompletionStatus
import com.infinityfe.app.display.ConsoleCategory
import com.infinityfe.app.display.ConsoleTierGroup
import com.infinityfe.app.display.EMPTY_GAMES_MESSAGE
import com.infinityfe.app.display.GameBrowseLayoutMode
import com.infinityfe.app.display.GameSortOrder
import com.infinityfe.app.display.groupConsolesIntoBrandTiers
import com.infinityfe.app.emulator.EmulatorCatalog
import com.infinityfe.app.ui.components.ConsoleFocusItem
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.ControllerSearchBar
import com.infinityfe.app.ui.components.FloatingConsoleTitlePill
import com.infinityfe.app.ui.components.FloatingCornerCircleIconButton
import com.infinityfe.app.ui.components.HudGlowingInfinityMark
import com.infinityfe.app.ui.components.LOCKED_LIST_ROWS
import com.infinityfe.app.ui.components.LockedPagedListStage
import com.infinityfe.app.ui.components.TieredConsolesCarouselView
import com.infinityfe.app.ui.components.artworkImageRequest
import com.infinityfe.app.ui.components.browseLayoutModeIcon
import com.infinityfe.app.ui.components.formatPlaytime
import com.infinityfe.app.ui.components.shortBrandFilterLabel
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.viewmodel.ConsoleTileInfo
import com.infinityfe.app.ui.viewmodel.ConsoleTileKind
import com.infinityfe.app.ui.viewmodel.InfinityUiState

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
 * Clean SteamOS top-left header bar:
 * - Zero FrostedShortcutPillBar strip clutter.
 * - Shows ONLY subtle corner icons for Search (`[Y]`) and View (`[X]`), plus optional console title pill
 *   when inside a console/folder (and touch Back arrow when not using controller).
 */
@Composable
fun LocalLibraryHeaderBar(
    title: String = "",
    subtitle: String? = null,
    showInlineTitle: Boolean = false,
    @Suppress("UNUSED_PARAMETER") stylizedConsoleId: String? = null,
    @Suppress("UNUSED_PARAMETER") stylizedConsoleKind: ConsoleTileKind = ConsoleTileKind.ROM_PLATFORM,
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
    @Suppress("UNUSED_PARAMETER") overlayFloatingSearch: Boolean = false,
    browseLayoutMode: GameBrowseLayoutMode? = null,
    onCycleBrowseLayoutMode: (() -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") sortOrder: GameSortOrder? = null,
    @Suppress("UNUSED_PARAMETER") isSortActive: Boolean = false,
    @Suppress("UNUSED_PARAMETER") onCycleSortOrder: (() -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") onOpenAzQuickJump: (() -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") onOpenSurpriseMe: (() -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") activeCompletionFilterLabel: String? = null,
    @Suppress("UNUSED_PARAMETER") onCycleCompletionFilter: (() -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") onOpenPageActions: (() -> Unit)? = null,
    brandFilterTiers: List<ConsoleTierGroup> = emptyList(),
    activeBrandFilterId: String? = null,
    onSelectBrandFilter: ((String?) -> Unit)? = null,
    modifier: Modifier = Modifier,
    filterContent: (@Composable () -> Unit)? = null
) {
    val metrics = LocalThorDisplayMetrics.current
    val compact = metrics.compactHud
    val startPad = if (compact) 10.dp else 12.dp
    val topPad = if (compact) 6.dp else 8.dp
    val availableBrandTiers = remember(brandFilterTiers) { brandFilterTiers.filter { it.tiles.isNotEmpty() } }
    val focusRingColor = accentColor

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = startPad,
                end = if (compact) 128.dp else 148.dp,
                top = topPad,
                bottom = 3.dp
            )
            .testTag("local_library_header_bar"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            HudGlowingInfinityMark(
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
                    accent = focusRingColor,
                    testTag = "library_header_back_button"
                )
            }

            if (showInlineTitle && title.isNotBlank()) {
                FloatingConsoleTitlePill(
                    title = title,
                    subtitle = subtitle,
                    accent = focusRingColor,
                    onClick = if (!isAtRoot && !isControllerMode) {
                        {
                            onTouchInput()
                            onBack()
                        }
                    } else null,
                    testTag = "library_header_title"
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
                accent = focusRingColor,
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
                    accent = focusRingColor,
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
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF10141C).copy(alpha = 0.96f),
                border = BorderStroke(1.dp, InfinityColors.HairlineBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                                accent = focusRingColor,
                                testTag = "library_search_close_button"
                            )
                        }
                    }

                    if (availableBrandTiers.size > 1 && onSelectBrandFilter != null) {
                        val brandOptions = remember(availableBrandTiers) {
                            listOf<Pair<String?, String>>(null to "All") +
                                availableBrandTiers.map { g -> g.tier.id to shortBrandFilterLabel(g.tier) }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            brandOptions.forEach { (filterId, label) ->
                                val selected = activeBrandFilterId == filterId
                                val chipShape = RoundedCornerShape(999.dp)
                                Surface(
                                    shape = chipShape,
                                    color = if (selected) focusRingColor.copy(alpha = 0.20f) else InfinityColors.GlassInnerChamberTop,
                                    border = BorderStroke(
                                        width = if (selected) 1.25.dp else 0.75.dp,
                                        color = if (selected) focusRingColor else InfinityColors.HairlineBorder
                                    ),
                                    modifier = Modifier
                                        .clip(chipShape)
                                        .clickable {
                                            onTouchInput()
                                            onSelectBrandFilter(filterId)
                                        }
                                        .testTag("search_brand_filter_${filterId?.lowercase() ?: "all"}")
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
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
    sortOrder: GameSortOrder? = null,
    isSortActive: Boolean = false,
    onCycleSortOrder: (() -> Unit)? = null,
    onOpenAzQuickJump: (() -> Unit)? = null,
    onOpenSurpriseMe: (() -> Unit)? = null,
    activeCompletionFilterLabel: String? = null,
    onCycleCompletionFilter: (() -> Unit)? = null,
    onOpenPageActions: (() -> Unit)? = null,
    filterContent: (@Composable () -> Unit)? = null
) {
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
        accentColor = LocalAccentColor.current,
        browseLayoutMode = browseLayoutMode,
        onCycleBrowseLayoutMode = onCycleBrowseLayoutMode,
        sortOrder = sortOrder,
        isSortActive = isSortActive,
        onCycleSortOrder = onCycleSortOrder,
        onOpenAzQuickJump = onOpenAzQuickJump,
        onOpenSurpriseMe = onOpenSurpriseMe,
        activeCompletionFilterLabel = activeCompletionFilterLabel,
        onCycleCompletionFilter = onCycleCompletionFilter,
        onOpenPageActions = onOpenPageActions,
        filterContent = filterContent,
        modifier = modifier
    )
}

@Composable
fun ConsolesCarouselView(
    consoles: List<ConsoleTileInfo>,
    highlightedConsoleId: String?,
    @Suppress("UNUSED_PARAMETER") allGamesCount: Int,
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
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF11151C),
                    border = BorderStroke(1.dp, InfinityColors.HairlineBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 26.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SportsEsports,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = EMPTY_GAMES_MESSAGE,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = InfinityColors.TextPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("empty_games_message")
                        )
                        Text(
                            text = "Select your ROM folder in Settings or connect your RomM server to populate your library.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InfinityColors.TextSecondary,
                            textAlign = TextAlign.Center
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
                                    label = "RomM Server",
                                    onClick = onOpenRommServer,
                                    accent = accent,
                                    primary = false,
                                    leadingIcon = Icons.Rounded.CloudDownload
                                )
                            }
                        }
                    }
                }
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
                        .clip(RoundedCornerShape(16.dp))
                        .alpha(0.18f)
                )
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF11151C).copy(alpha = 0.92f),
                border = BorderStroke(1.dp, InfinityColors.HairlineBorder),
                modifier = Modifier.fillMaxSize()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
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
                                color = Color.White.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, InfinityColors.HairlineBorder)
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
                                        Icon(badgeIcon, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(16.dp))
                                    }
                                    Text(
                                        text = targetConsole.shortName,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = InfinityColors.TextPrimary
                                    )
                                }
                            }
                            if (targetConsole.kind == ConsoleTileKind.ROM_PLATFORM && targetConsole.releaseYear > 0) {
                                Text(
                                    text = "${targetConsole.manufacturer} • ${targetConsole.releaseYear}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = InfinityColors.TextSecondary
                                )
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
                                "${targetConsole.subtitle ?: "${targetConsole.gameCount} games"} • All games on device"
                            ConsoleTileKind.FAVORITES_FOLDER ->
                                "${targetConsole.subtitle ?: "${targetConsole.gameCount} games"} • Favorited games"
                            ConsoleTileKind.RECENT_FOLDER ->
                                "${targetConsole.subtitle ?: ""} • Recently played"
                            ConsoleTileKind.COLLECTIONS_FOLDER ->
                                "${targetConsole.subtitle ?: ""} • Custom collections"
                            ConsoleTileKind.ANDROID_GAMES ->
                                "${targetConsole.gameCount} Android games"
                            ConsoleTileKind.ROM_PLATFORM -> listOfNotNull(
                                "${targetConsole.gameCount} games",
                                if (targetConsole.totalPlaytimeSeconds > 0L) "Played ${formatPlaytime(targetConsole.totalPlaytimeSeconds)}" else null,
                                defaultEmu?.let { it.name }
                            ).joinToString(" • ")
                            else -> targetConsole.subtitle.orEmpty()
                        }
                        Text(
                            text = detailsLine,
                            style = MaterialTheme.typography.bodyLarge,
                            color = InfinityColors.TextSecondary
                        )

                        if (!isControllerMode) {
                            Spacer(Modifier.height(4.dp))
                            ConsoleOsActionButton(
                                label = "Open ${targetConsole.shortName}",
                                onClick = { onOpenConsole(targetConsole.id) },
                                accent = accent,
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
                                            .clip(RoundedCornerShape(10.dp))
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
            start = 10.dp,
            end = 6.dp,
            top = 3.dp,
            bottom = 7.dp
        ),
        rowSpacing = 5.dp,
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
            platformAccentHex = plat?.accentHex ?: InfinityColors.DefaultAccentHex,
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
    @Suppress("UNUSED_PARAMETER") platformAccentHex: String,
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
        shape = RoundedCornerShape(12.dp),
        focusedScale = if (fillLockedSlot) 1.012f else UiTokens.GameListFocusedScale,
        containerColor = Color(0xFF10131B),
        focusedContainerColor = Color(0xFF171D27),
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
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = if (fillLockedSlot) {
                    Modifier
                        .fillMaxHeight()
                        .aspectRatio(0.76f)
                        .widthIn(min = 32.dp, max = 50.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0xFF151922))
                } else {
                    Modifier
                        .width(thumbWidth)
                        .height(thumbHeight)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0xFF151922))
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
                    Text(
                        text = platformShortName,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = InfinityMonoFont,
                        fontWeight = FontWeight.SemiBold,
                        color = InfinityColors.TextMuted,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 3.dp)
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
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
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
                        color = Color.White.copy(alpha = 0.06f),
                        border = BorderStroke(0.8.dp, InfinityColors.HairlineBorder)
                    ) {
                        Text(
                            text = platformShortName,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = InfinityMonoFont,
                            fontWeight = FontWeight.SemiBold,
                            color = InfinityColors.TextSecondary,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                    val compStatus = remember(game.completionStatus) {
                        GameCompletionStatus.fromRaw(game.completionStatus)
                    }
                    if (compStatus != GameCompletionStatus.UNPLAYED) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = Color.White.copy(alpha = 0.05f),
                            border = BorderStroke(0.8.dp, InfinityColors.HairlineBorder)
                        ) {
                            Text(
                                text = compStatus.shortBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = InfinityMonoFont,
                                fontWeight = FontWeight.Medium,
                                color = InfinityColors.TextSecondary,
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
                    color = Color(0xFF0C0F15),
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
