package com.infinityfe.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.infinityfe.app.R
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.retroachievements.RaAchievement
import com.infinityfe.app.retroachievements.RaAchievementFilter
import com.infinityfe.app.retroachievements.RaAchievementSort
import com.infinityfe.app.retroachievements.RaGameDetail
import com.infinityfe.app.retroachievements.RaGameFilter
import com.infinityfe.app.retroachievements.RaSubTab
import com.infinityfe.app.retroachievements.raBadgeUrl
import com.infinityfe.app.ui.components.ButtonGlyphCap
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.ControllerSearchBar
import com.infinityfe.app.ui.components.FramelessHairlineDivider
import com.infinityfe.app.ui.components.FramelessHairlineFocusRow
import com.infinityfe.app.ui.components.FramelessHairlineStatStrip
import com.infinityfe.app.ui.components.FramelessIllustratedEmptyState
import com.infinityfe.app.ui.components.FramelessPageHeader
import com.infinityfe.app.ui.components.FramelessTabItem
import com.infinityfe.app.ui.components.FramelessUnderlineTabBar
import com.infinityfe.app.ui.components.HudGlowingInfinityMark
import com.infinityfe.app.ui.components.LazyLayoutKeys
import com.infinityfe.app.ui.components.artworkImageRequest
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import java.util.Locale

@Composable
fun RaNavigatorPane(
    uiState: InfinityUiState,
    showInlineDetail: Boolean,
    onLogin: (username: String, webApiKey: String) -> Unit,
    onLogout: () -> Unit,
    onRefresh: () -> Unit,
    onSelectSubTab: (RaSubTab) -> Unit,
    onSetGameFilter: (RaGameFilter) -> Unit,
    onSetSearchQuery: (String) -> Unit,
    onSelectGame: (Int) -> Unit,
    onCloseGame: () -> Unit,
    onSetAchievementFilter: (RaAchievementFilter) -> Unit,
    onSetAchievementSort: (RaAchievementSort) -> Unit,
    onTogglePlan: (RaGameDetail, RaAchievement) -> Unit,
    modifier: Modifier = Modifier,
    onUpdateGridColumns: (Int) -> Unit = {},
    onBeginTextEdit: (String) -> Unit = {},
    onEndTextEdit: (String?) -> Unit = {},
    onTouchInput: () -> Unit = {}
) {
    val accent = LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current
    val ra = uiState.raState
    val coord = uiState.coordinator
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER

    val raNavMode = when {
        !ra.isLoggedIn -> 0
        showInlineDetail && ra.selectedGameId != null -> 1
        else -> 2
    }

    AnimatedContent(
        targetState = raNavMode,
        transitionSpec = {
            when {
                initialState == 0 || targetState == 0 -> ConsoleMotion.crossfadeTransition()
                targetState == 1 -> ConsoleMotion.drillTransition(forward = true)
                else -> ConsoleMotion.drillTransition(forward = false)
            }
        },
        modifier = modifier.fillMaxSize(),
        label = "raNavMode"
    ) { mode ->
        when (mode) {
            0 -> {
                RaLoginCard(
                    initialUsername = uiState.settings.raUsername,
                    initialApiKey = uiState.settings.raWebApiKey,
                    isLoading = ra.isLoadingAuth,
                    errorMessage = ra.errorMessage,
                    isControllerMode = isControllerMode,
                    buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                    focusIndex = coord.raLoginFocusIndex,
                    activateNonce = coord.raLoginActivateNonce,
                    activeTextEditId = coord.activeTextEditId,
                    onBeginTextEdit = onBeginTextEdit,
                    onEndTextEdit = onEndTextEdit,
                    onTouchInput = onTouchInput,
                    onLogin = onLogin,
                    modifier = Modifier.fillMaxSize()
                )
            }
            1 -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    val detail = ra.selectedGameDetail
                    FramelessPageHeader(
                        title = detail?.title ?: "Achievements",
                        countText = detail?.let { "${it.earnedCount}/${it.numAchievements}" },
                        accent = InfinityColors.TrophyGold,
                        leadingContent = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                HudGlowingInfinityMark(accent = accent)
                                if (!isControllerMode) {
                                    ConsoleOsActionButton(
                                        label = "Back",
                                        leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                                        accent = accent,
                                        primary = false,
                                        compact = true,
                                        onClick = onCloseGame
                                    )
                                }
                            }
                        },
                        modifier = Modifier.padding(end = 136.dp)
                    )
                    RaTopDetailPane(
                        uiState = uiState,
                        onSelectGame = onSelectGame,
                        onSetAchievementFilter = onSetAchievementFilter,
                        onSetAchievementSort = onSetAchievementSort,
                        onTogglePlan = onTogglePlan,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }
            }
            else -> {
                val subTabs = RaSubTab.entries
                val activeSubTabIndex = subTabs.indexOf(ra.activeSubTab).coerceAtLeast(0)
                val subTabItems = remember(ra.completionGames.size, ra.wantToPlayGames.size) {
                    subTabs.map { tab ->
                        val count = when (tab) {
                            RaSubTab.MY_GAMES -> ra.completionGames.size
                            RaSubTab.WANT_TO_PLAY -> ra.wantToPlayGames.size
                        }
                        FramelessTabItem(
                            id = tab,
                            label = tab.label,
                            countText = "$count"
                        )
                    }
                }
                val gameFilterTabs = remember {
                    RaGameFilter.entries.map { filter ->
                        FramelessTabItem(id = filter, label = filter.label)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Minimalist borderless header row with glowing LB/RB underline sub-tabs
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 144.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            HudGlowingInfinityMark(accent = InfinityColors.TrophyGold)
                            Text(
                                text = "Trophies",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = InfinityDisplayFont,
                                    fontSize = 18.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1
                            )
                            FramelessUnderlineTabBar(
                                tabs = subTabItems,
                                selectedId = ra.activeSubTab,
                                onSelect = onSelectSubTab,
                                accent = InfinityColors.TrophyGold,
                                secondaryAccent = Color(0xFFF59E0B),
                                showShoulderBumpers = true,
                                onStepPrevious = {
                                    if (activeSubTabIndex > 0) {
                                        onSelectSubTab(subTabs[activeSubTabIndex - 1])
                                    }
                                },
                                onStepNext = {
                                    if (activeSubTabIndex < subTabs.lastIndex) {
                                        onSelectSubTab(subTabs[activeSubTabIndex + 1])
                                    }
                                },
                                lbTestTag = "ra_subtab_lb",
                                rbTestTag = "ra_subtab_rb",
                                compact = true,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                        FramelessHairlineDivider(accent = InfinityColors.TrophyGold, alpha = 0.08f)
                    }

                    RaTrophyGoldHeroBanner(
                        ra = ra,
                        isControllerMode = isControllerMode,
                        onRefresh = onRefresh,
                        onLogout = onLogout
                    )

                    if (!ra.errorMessage.isNullOrBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = ra.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = InfinityColors.Danger
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = ra.activeSubTab,
                        transitionSpec = {
                            ConsoleMotion.directionalPageTransition(
                                forward = targetState.ordinal >= initialState.ordinal
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        label = "raSubTabContent"
                    ) { activeTab ->
                        when (activeTab) {
                            RaSubTab.MY_GAMES -> {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        ControllerSearchBar(
                                            fieldId = "ra_search",
                                            query = ra.searchQuery,
                                            onQueryChange = onSetSearchQuery,
                                            placeholder = "Search games or consoles...",
                                            activeTextEditId = coord.activeTextEditId,
                                            onBeginEdit = onBeginTextEdit,
                                            onEndEdit = onEndTextEdit,
                                            isFocused = isControllerMode && coord.pageSearchBarFocused,
                                            buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                                            onTouchInput = onTouchInput,
                                            modifier = Modifier.weight(1f)
                                        )

                                        val glyphs = buttonGlyphsFor(uiState.settings.resolvedGlyphGeneration)
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            ButtonGlyphCap(
                                                key = glyphs.favorite,
                                                style = uiState.settings.buttonGlyphStyle,
                                                generation = uiState.settings.resolvedGlyphGeneration,
                                                accent = InfinityColors.TrophyGold,
                                                highlighted = true,
                                                capSize = 15.dp,
                                                compact = true
                                            )
                                            FramelessUnderlineTabBar(
                                                tabs = gameFilterTabs,
                                                selectedId = ra.gameFilter,
                                                onSelect = onSetGameFilter,
                                                accent = InfinityColors.TrophyGold,
                                                secondaryAccent = Color(0xFFF59E0B),
                                                compact = true
                                            )
                                        }
                                    }

                                    if (ra.isRefreshing && ra.completionGames.isEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(color = InfinityColors.TrophyGold)
                                        }
                                    } else if (ra.filteredGames.isEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            FramelessIllustratedEmptyState(
                                                drawableRes = R.drawable.img_studio_ra_trophy_monolith,
                                                title = "No matching RetroAchievements games",
                                                subtitle = if (ra.searchQuery.isNotBlank()) {
                                                    "Clear your search or switch completion filters to view your tracked games."
                                                } else {
                                                    "Play RetroAchievements-enabled ROMs to track Hardcore completions and masteries here."
                                                },
                                                accent = InfinityColors.TrophyGold,
                                                secondaryAccent = secondaryAccent,
                                                illustrationHeight = 148.dp
                                            )
                                        }
                                    } else {
                                        val highlightedGameId = uiState.coordinator.highlightedRaGameId
                                            ?: ra.selectedGameId
                                            ?: ra.filteredGames.firstOrNull()?.gameId
                                        val deduplicatedGames = remember(ra.filteredGames) {
                                            ra.filteredGames.distinctBy { it.gameId }
                                        }
                                        BoxWithConstraints(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth()
                                        ) {
                                            val gridColumns = when {
                                                maxWidth >= 820.dp -> 4
                                                maxWidth >= 520.dp -> 3
                                                else -> 2
                                            }
                                            LaunchedEffect(gridColumns) {
                                                onUpdateGridColumns(gridColumns)
                                            }
                                            val gridState = rememberLazyGridState()
                                            LaunchedEffect(highlightedGameId, deduplicatedGames.size) {
                                                val idx = deduplicatedGames.indexOfFirst { it.gameId == highlightedGameId }
                                                if (idx >= 0) {
                                                    gridState.animateScrollToItem(idx)
                                                }
                                            }
                                            LazyVerticalGrid(
                                                columns = GridCells.Fixed(gridColumns),
                                                state = gridState,
                                                contentPadding = PaddingValues(
                                                    start = 2.dp,
                                                    end = 2.dp,
                                                    top = 4.dp,
                                                    bottom = 20.dp
                                                ),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .focusProperties { canFocus = false }
                                            ) {
                                                items(
                                                    items = deduplicatedGames,
                                                    key = { LazyLayoutKeys.raLibraryGame(it.gameId) },
                                                    contentType = { "ra_game_poster" }
                                                ) { game ->
                                                    RaPosterGameCard(
                                                        game = game,
                                                        isSelected = game.gameId == highlightedGameId,
                                                        onClick = { onSelectGame(game.gameId) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            RaSubTab.WANT_TO_PLAY -> {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ControllerSearchBar(
                                        fieldId = "ra_search",
                                        query = ra.searchQuery,
                                        onQueryChange = onSetSearchQuery,
                                        placeholder = "Search Want to Play list...",
                                        activeTextEditId = coord.activeTextEditId,
                                        onBeginEdit = onBeginTextEdit,
                                        onEndEdit = onEndTextEdit,
                                        isFocused = isControllerMode && coord.pageSearchBarFocused,
                                        buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                                        onTouchInput = onTouchInput,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (ra.filteredWantToPlay.isEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            FramelessIllustratedEmptyState(
                                                drawableRes = R.drawable.img_studio_ra_trophy_monolith,
                                                title = "Your Want to Play list is empty",
                                                subtitle = "Add games to Want to Play on RetroAchievements.org and they sync here automatically.",
                                                accent = InfinityColors.TrophyGold,
                                                secondaryAccent = secondaryAccent,
                                                illustrationHeight = 148.dp
                                            )
                                        }
                                    } else {
                                        val highlightedWtpId = uiState.coordinator.highlightedRaGameId
                                            ?: ra.selectedGameId
                                            ?: ra.filteredWantToPlay.firstOrNull()?.gameId
                                        val deduplicatedWtp = remember(ra.filteredWantToPlay) {
                                            ra.filteredWantToPlay.distinctBy { it.gameId }
                                        }
                                        BoxWithConstraints(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth()
                                        ) {
                                            val gridColumns = when {
                                                maxWidth >= 820.dp -> 4
                                                maxWidth >= 520.dp -> 3
                                                else -> 2
                                            }
                                            LaunchedEffect(gridColumns) {
                                                onUpdateGridColumns(gridColumns)
                                            }
                                            val wtpGridState = rememberLazyGridState()
                                            LaunchedEffect(highlightedWtpId, deduplicatedWtp.size) {
                                                val idx = deduplicatedWtp.indexOfFirst { it.gameId == highlightedWtpId }
                                                if (idx >= 0) {
                                                    wtpGridState.animateScrollToItem(idx)
                                                }
                                            }
                                            LazyVerticalGrid(
                                                columns = GridCells.Fixed(gridColumns),
                                                state = wtpGridState,
                                                contentPadding = PaddingValues(
                                                    start = 2.dp,
                                                    end = 2.dp,
                                                    top = 4.dp,
                                                    bottom = 20.dp
                                                ),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .focusProperties { canFocus = false }
                                            ) {
                                                items(
                                                    items = deduplicatedWtp,
                                                    key = { LazyLayoutKeys.raWantToPlayGame(it.gameId) },
                                                    contentType = { "ra_wtp_poster" }
                                                ) { game ->
                                                    RaWantToPlayPosterCard(
                                                        game = game,
                                                        isSelected = game.gameId == highlightedWtpId,
                                                        onClick = { onSelectGame(game.gameId) }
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
            }
        }
    }
}

@Composable
fun RaTopDetailPane(
    uiState: InfinityUiState,
    onSelectGame: (Int) -> Unit,
    onSetAchievementFilter: (RaAchievementFilter) -> Unit,
    onSetAchievementSort: (RaAchievementSort) -> Unit,
    onTogglePlan: (RaGameDetail, RaAchievement) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val secondary = LocalSecondaryAccentColor.current
    val ra = uiState.raState
    val isControllerMode = uiState.coordinator.inputMode == InputMode.CONTROLLER

    val detailSnapshot = ra.selectedGameDetail
    val detailStateKey = when {
        !ra.isLoggedIn -> "auth"
        ra.selectedGameId == null -> "dashboard"
        ra.isLoadingGameDetail && detailSnapshot == null -> "loading_${ra.selectedGameId}"
        detailSnapshot == null -> "error_${ra.selectedGameId}"
        else -> "game_${detailSnapshot.gameId}"
    }

    AnimatedContent(
        targetState = detailStateKey,
        transitionSpec = { ConsoleMotion.crossfadeTransition() },
        modifier = modifier.fillMaxSize(),
        label = "raTopDetail"
    ) { targetKey ->
        when {
            targetKey == "auth" -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    FramelessIllustratedEmptyState(
                        drawableRes = R.drawable.img_studio_ra_trophy_monolith,
                        title = "RetroAchievements Progress",
                        subtitle = "Sign in with your RetroAchievements username and Web API Key to track Hardcore masteries, spot missables, and browse your Want to Play games.",
                        accent = InfinityColors.TrophyGold,
                        secondaryAccent = secondary
                    )
                }
            }
            targetKey == "dashboard" -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        val context = LocalContext.current
                        val picReq = remember(ra.profile?.userPicUrl) {
                            artworkImageRequest(context, ra.profile?.userPicUrl, 160, 160)
                        }
                        if (picReq != null) {
                            AsyncImage(
                                model = picReq,
                                contentDescription = ra.username,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = ra.profile?.username ?: ra.username,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = InfinityDisplayFont
                                ),
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary
                            )
                            if (!ra.profile?.motto.isNullOrBlank()) {
                                Text(
                                    text = ra.profile?.motto.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InfinityColors.TextSecondary
                                )
                            }
                        }
                    }

                    FramelessHairlineDivider(accent = InfinityColors.TrophyGold, alpha = 0.09f)

                    FramelessHairlineStatStrip(
                        stats = listOf(
                            Triple("HARDCORE PTS", "${ra.profile?.totalPoints ?: 0}", InfinityColors.TrophyGold),
                            Triple("BONUS PTS", "${ra.profile?.totalTruePoints ?: 0}", secondary),
                            Triple("MASTERED", "${ra.masteredCount}", InfinityColors.TrophyGold),
                            Triple("BEATEN", "${ra.beatenCount}", InfinityColors.Success)
                        )
                    )

                    FramelessHairlineDivider(alpha = 0.08f)

                    val activePlans = ra.plannedAchievements.filter { !it.isCompleted }
                    if (activePlans.isNotEmpty()) {
                        Text(
                            text = "PINNED ACHIEVEMENTS · ${activePlans.size}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = InfinityMonoFont,
                                letterSpacing = 0.8.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TrophyGold
                        )
                        Column {
                            activePlans.take(6).forEach { plan ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectGame(plan.gameId) }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        val planContext = LocalContext.current
                                        val planBadgeReq = remember(plan.badgeName) {
                                            artworkImageRequest(planContext, raBadgeUrl(plan.badgeName, earned = true), 128, 128)
                                        }
                                        if (planBadgeReq != null) {
                                            AsyncImage(
                                                model = planBadgeReq,
                                                contentDescription = plan.title,
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = plan.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = InfinityColors.TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${plan.gameTitle} · ${plan.points} pts",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = InfinityMonoFont,
                                                color = InfinityColors.TextSecondary
                                            )
                                        }
                                        Icon(
                                            Icons.AutoMirrored.Rounded.OpenInNew,
                                            contentDescription = "Open Game",
                                            tint = accent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    FramelessHairlineDivider(alpha = 0.07f)
                                }
                            }
                        }
                    }
                }
            }
            targetKey.startsWith("loading_") -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = InfinityColors.TrophyGold)
                }
            }
            targetKey.startsWith("error_") -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Unable to load achievement details", color = InfinityColors.TextMuted)
                }
            }
            else -> {
                val detail = ra.selectedGameDetail ?: return@AnimatedContent
                RaSplitGameDetailView(
                    detail = detail,
                    ra = ra,
                    selectedAchId = uiState.coordinator.selectedRaAchievementId,
                    onSetAchievementFilter = onSetAchievementFilter,
                    onSetAchievementSort = onSetAchievementSort,
                    onTogglePlan = onTogglePlan,
                    renderAchievementRow = { ach, isPlanned, isSelected, onToggle ->
                        RaAchievementRow(
                            achievement = ach,
                            distinctPlayers = detail.numDistinctPlayers,
                            isPlanned = isPlanned,
                            isSelected = isSelected,
                            isControllerMode = isControllerMode,
                            onTogglePlan = onToggle
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun RaAchievementRow(
    achievement: RaAchievement,
    distinctPlayers: Int,
    isPlanned: Boolean,
    isSelected: Boolean,
    isControllerMode: Boolean,
    onTogglePlan: () -> Unit
) {
    val accent = LocalAccentColor.current
    val badgeGlowColor = when {
        achievement.isEarnedHardcore -> InfinityColors.TrophyGold
        achievement.isEarned -> InfinityColors.Success
        isPlanned -> accent
        else -> Color.White.copy(alpha = 0.14f)
    }
    val rowAccent = when {
        achievement.isEarnedHardcore -> InfinityColors.TrophyGold
        achievement.isEarned -> InfinityColors.Success
        else -> accent
    }

    FramelessHairlineFocusRow(
        focusKey = "ra_ach_${achievement.id}",
        isSelected = isSelected,
        isControllerMode = isControllerMode,
        accent = rowAccent,
        secondaryAccent = Color(0xFFF59E0B),
        isActiveItem = isPlanned,
        canAutoRequestFocus = false,
        minHeight = 60.dp,
        onClick = if (!achievement.isEarned) onTogglePlan else null
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Glowing trophy badge thumbnail
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = InfinityColors.ObsidianElevated,
                border = BorderStroke(
                    width = if (achievement.isEarned || isSelected) 1.3.dp else 0.8.dp,
                    color = badgeGlowColor.copy(alpha = if (achievement.isEarned || isSelected) 0.85f else 0.32f)
                ),
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    val context = LocalContext.current
                    val badgeReq = remember(achievement.badgeUrl) {
                        artworkImageRequest(context, achievement.badgeUrl, 144, 144)
                    }
                    if (badgeReq != null) {
                        AsyncImage(
                            model = badgeReq,
                            contentDescription = achievement.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = if (achievement.isEarned) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (achievement.isEarned) InfinityColors.Success else InfinityColors.TextMuted,
                            modifier = Modifier.size(20.dp)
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = achievement.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = InfinityDisplayFont,
                            fontSize = 14.sp
                        ),
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    achievement.type?.takeIf { it.isNotBlank() }?.let { rawType ->
                        val typeColor = when (rawType.uppercase()) {
                            "MISSABLE" -> InfinityColors.Danger
                            "PROGRESSION", "WIN_CONDITION" -> InfinityColors.TrophyGold
                            else -> InfinityColors.TextSecondary
                        }
                        Text(
                            text = rawType.replace('_', ' ').uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = InfinityMonoFont,
                                fontSize = 9.sp,
                                letterSpacing = 0.6.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = typeColor,
                            maxLines = 1
                        )
                    }
                }
                Text(
                    text = achievement.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = InfinityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "${achievement.points} PTS",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = InfinityMonoFont,
                        fontSize = 11.5.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.Bold,
                    color = if (achievement.isEarnedHardcore) InfinityColors.TrophyGold else InfinityColors.TextPrimary
                )
                val pct = achievement.unlockRatePercent(distinctPlayers)
                val statusText = if (achievement.isEarned) {
                    val mode = if (achievement.isEarnedHardcore) "HC" else "STD"
                    val datePart = (achievement.dateEarnedHardcore ?: achievement.dateEarned).orEmpty().take(10)
                    if (datePart.isNotBlank()) "$mode · $datePart" else mode
                } else if (distinctPlayers > 0) {
                    String.format(Locale.US, "%.1f%%", pct)
                } else {
                    "${achievement.numAwarded} unlocks"
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityMonoFont,
                        fontSize = 9.5.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (achievement.isEarned) InfinityColors.Success else InfinityColors.TextMuted,
                    maxLines = 1
                )
            }

            if (!achievement.isEarned) {
                if (isControllerMode) {
                    if (isPlanned) {
                        Icon(
                            imageVector = Icons.Rounded.Bookmark,
                            contentDescription = "Pinned",
                            tint = InfinityColors.TrophyGold,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                } else {
                    Icon(
                        imageVector = if (isPlanned) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkAdd,
                        contentDescription = if (isPlanned) "Pinned" else "Pin",
                        tint = if (isPlanned) InfinityColors.TrophyGold else InfinityColors.TextMuted,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onTogglePlan)
                            .padding(4.dp)
                            .size(18.dp)
                    )
                }
            }
        }
    }
}
