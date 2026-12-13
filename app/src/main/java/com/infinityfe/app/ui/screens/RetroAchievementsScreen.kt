package com.infinityfe.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.util.lerp as lerpFloat
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.infinityfe.app.ui.components.artworkImageRequest
import com.infinityfe.app.data.db.PlannedAchievementEntity
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.retroachievements.RaAchievement
import com.infinityfe.app.retroachievements.RaAchievementFilter
import com.infinityfe.app.retroachievements.RaAchievementSort
import com.infinityfe.app.retroachievements.RaGameDetail
import com.infinityfe.app.retroachievements.RaGameFilter
import com.infinityfe.app.retroachievements.RaSubTab
import com.infinityfe.app.retroachievements.raBadgeUrl
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.ButtonGlyphCap
import com.infinityfe.app.ui.components.ConsoleOsPill
import com.infinityfe.app.ui.components.ControllerSearchBar
import com.infinityfe.app.ui.components.ControllerTextFieldRow
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.InfinityIconBadge
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.components.ShoulderBumperStepCap
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.smartCenterScrollToItem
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
    onUpdatePlanPriority: (Int, Int) -> Unit,
    onUpdatePlanNote: (Int, String) -> Unit,
    onRemovePlan: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onUpdateGridColumns: (Int) -> Unit = {},
    onBeginTextEdit: (String) -> Unit = {},
    onEndTextEdit: (String?) -> Unit = {},
    onTouchInput: () -> Unit = {}
) {
    val accent = LocalAccentColor.current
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 152.dp, top = 8.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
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
                        Text(
                            text = ra.selectedGameDetail?.title ?: "Achievements",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    RaTopDetailPane(
                        uiState = uiState,
                        onSelectGame = onSelectGame,
                        onSetAchievementFilter = onSetAchievementFilter,
                        onSetAchievementSort = onSetAchievementSort,
                        onTogglePlan = onTogglePlan,
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                }
            }
            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 12.dp, end = 12.dp, top = 28.dp, bottom = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
        // Slim Smoked-Glass Trophy Gold Hero Banner
        RaTrophyGoldHeroBanner(
            ra = ra,
            isControllerMode = isControllerMode,
            onRefresh = onRefresh,
            onLogout = onLogout
        )

        // Sub-tabs (LB / RB) — true screen centered
        val subTabs = RaSubTab.entries
        val activeSubTabIndex = subTabs.indexOf(ra.activeSubTab).coerceAtLeast(0)
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ShoulderBumperStepCap(
                    isLeft = true,
                    canStep = activeSubTabIndex > 0,
                    accent = accent,
                    glyphStyle = uiState.settings.buttonGlyphStyle,
                    onStep = {
                        if (activeSubTabIndex > 0) {
                            onSelectSubTab(subTabs[activeSubTabIndex - 1])
                        }
                    },
                    testTag = "ra_subtab_lb"
                )
                subTabs.forEach { tab ->
                    val countSuffix = if (tab == RaSubTab.PLANNER && ra.activePlannedCount > 0) {
                        " (${ra.activePlannedCount})"
                    } else ""
                    ConsoleOsPill(
                        label = "${tab.label}$countSuffix",
                        selected = ra.activeSubTab == tab,
                        accent = accent,
                        onClick = { onSelectSubTab(tab) }
                    )
                }
                ShoulderBumperStepCap(
                    isLeft = false,
                    canStep = activeSubTabIndex < subTabs.lastIndex,
                    accent = accent,
                    glyphStyle = uiState.settings.buttonGlyphStyle,
                    onStep = {
                        if (activeSubTabIndex < subTabs.lastIndex) {
                            onSelectSubTab(subTabs[activeSubTabIndex + 1])
                        }
                    },
                    testTag = "ra_subtab_rb"
                )
            }
        }

        if (!ra.errorMessage.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = InfinityColors.Danger.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, InfinityColors.Danger.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = ra.errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = InfinityColors.Danger,
                    modifier = Modifier.padding(10.dp)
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
            modifier = Modifier.weight(1f).fillMaxWidth(),
            label = "raSubTabContent"
        ) { activeTab ->
            when (activeTab) {
                RaSubTab.MY_GAMES -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            modifier = Modifier.fillMaxWidth()
                        )

                        val glyphs = buttonGlyphsFor(uiState.settings.resolvedGlyphGeneration)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ButtonGlyphCap(
                                key = glyphs.favorite,
                                style = uiState.settings.buttonGlyphStyle,
                                generation = uiState.settings.resolvedGlyphGeneration,
                                accent = accent,
                                highlighted = true,
                                capSize = 15.dp,
                                compact = true
                            )
                            RaGameFilter.entries.forEach { filter ->
                                ConsoleOsPill(
                                    label = filter.label,
                                    selected = ra.gameFilter == filter,
                                    accent = accent,
                                    onClick = { onSetGameFilter(filter) }
                                )
                            }
                        }

                        if (ra.isRefreshing && ra.completionGames.isEmpty()) {
                            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = accent)
                            }
                        } else if (ra.filteredGames.isEmpty()) {
                            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "No matching RetroAchievements games found",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = InfinityColors.TextMuted
                                )
                            }
                        } else {
                            val highlightedGameId = uiState.coordinator.highlightedRaGameId
                                ?: ra.selectedGameId
                                ?: ra.filteredGames.firstOrNull()?.gameId
                            val deduplicatedGames = remember(ra.filteredGames) { ra.filteredGames.distinctBy { it.gameId } }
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
                                        start = 4.dp,
                                        end = 4.dp,
                                        top = 4.dp,
                                        bottom = 26.dp
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .focusProperties { canFocus = false }
                                ) {
                                    items(
                                        items = deduplicatedGames,
                                        key = { com.infinityfe.app.ui.components.LazyLayoutKeys.raLibraryGame(it.gameId) },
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

                RaSubTab.PLANNER -> {
                    if (ra.plannedAchievements.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "No goals planned yet. Open any game and mark locked achievements to build your checklist.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = InfinityColors.TextMuted,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    } else {
                        val deduplicatedPlanned = remember(ra.plannedAchievements) { ra.plannedAchievements.distinctBy { it.achievementId } }
                        val selectedPlanId = uiState.coordinator.selectedPlannedAchievementId
                            ?: deduplicatedPlanned.firstOrNull()?.achievementId
                        val planListState = rememberLazyListState()
                        LaunchedEffect(selectedPlanId, deduplicatedPlanned.size) {
                            val idx = deduplicatedPlanned.indexOfFirst { it.achievementId == selectedPlanId }
                            if (idx >= 0) planListState.smartCenterScrollToItem(idx)
                        }
                        LazyColumn(
                            state = planListState,
                            contentPadding = PaddingValues(top = 4.dp, bottom = 26.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(
                                items = deduplicatedPlanned,
                                key = { com.infinityfe.app.ui.components.LazyLayoutKeys.raPlannedGoal(it.achievementId) },
                                contentType = { "ra_plan_card" }
                            ) { item ->
                                PlannedAchievementCard(
                                    item = item,
                                    isSelected = item.achievementId == selectedPlanId,
                                    isControllerMode = isControllerMode,
                                    buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                                    activeTextEditId = coord.activeTextEditId,
                                    onBeginTextEdit = onBeginTextEdit,
                                    onEndTextEdit = onEndTextEdit,
                                    onTouchInput = onTouchInput,
                                    onOpenGame = { onSelectGame(item.gameId) },
                                    onSetPriority = { prio -> onUpdatePlanPriority(item.achievementId, prio) },
                                    onSaveNote = { note -> onUpdatePlanNote(item.achievementId, note) },
                                    onRemove = { onRemovePlan(item.achievementId) }
                                )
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
                            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Your RetroAchievements Want to Play list is empty.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = InfinityColors.TextMuted
                                )
                            }
                        } else {
                            val highlightedWtpId = uiState.coordinator.highlightedRaGameId
                                ?: ra.selectedGameId
                                ?: ra.filteredWantToPlay.firstOrNull()?.gameId
                            val deduplicatedWtp = remember(ra.filteredWantToPlay) { ra.filteredWantToPlay.distinctBy { it.gameId } }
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
                                        start = 4.dp,
                                        end = 4.dp,
                                        top = 4.dp,
                                        bottom = 26.dp
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(
                                        items = deduplicatedWtp,
                                        key = { com.infinityfe.app.ui.components.LazyLayoutKeys.raWantToPlayGame(it.gameId) },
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
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    InfinityCard(
                        isHighlighted = true,
                        accent = accent,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(0.86f)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            InfinityIconBadge(
                                icon = Icons.Rounded.EmojiEvents,
                                accent = accent,
                                isFocused = true,
                                size = 56.dp,
                                iconSize = 30.dp,
                                shape = RoundedCornerShape(14.dp)
                            )
                            Text("RetroAchievements Progress & Checklist", style = MaterialTheme.typography.headlineMedium, color = InfinityColors.TextPrimary)
                            Text(
                                text = "Sign in with your RetroAchievements username and personal web key to check completion, view locked or earned badges, spot missable achievements, and plan what to unlock next.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = InfinityColors.TextSecondary
                            )
                        }
                    }
                }
            }
            targetKey == "dashboard" -> {
                // Profile & Next-Up Unlock Planner Dashboard
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    InfinityCard(
                        isHighlighted = true,
                        accent = accent,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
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
                                        .size(64.dp)
                                        .clip(CircleShape)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = ra.profile?.username ?: ra.username,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = InfinityColors.TextPrimary
                                )
                                if (!ra.profile?.motto.isNullOrBlank()) {
                                    Text(
                                        text = ra.profile?.motto.orEmpty(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = InfinityColors.TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val secondary = com.infinityfe.app.ui.theme.LocalSecondaryAccentColor.current
                        RaMetricCard("Hardcore Points", "${ra.profile?.totalPoints ?: 0}", accent, Modifier.weight(1f))
                        RaMetricCard("Bonus Points", "${ra.profile?.totalTruePoints ?: 0}", secondary, Modifier.weight(1f))
                        RaMetricCard("Mastered", "${ra.masteredCount}", InfinityColors.TrophyGold, Modifier.weight(1f))
                        RaMetricCard("Beaten", "${ra.beatenCount}", InfinityColors.Success, Modifier.weight(1f))
                    }

                    InfinityCard(
                        accent = accent,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Next Up Unlock Plan (${ra.activePlannedCount} active)",
                                style = MaterialTheme.typography.titleLarge,
                                color = InfinityColors.TextPrimary
                            )
                            val activePlans = ra.plannedAchievements.filter { !it.isCompleted }
                            if (activePlans.isEmpty()) {
                                Text(
                                    text = "Select any game from My Games or Want to Play to inspect its achievement list and pin targets to unlock next.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InfinityColors.TextSecondary
                                )
                            } else {
                                activePlans.take(6).forEach { plan ->
                                    InfinityCard(
                                        accent = accent,
                                        shape = RoundedCornerShape(10.dp),
                                        onClick = { onSelectGame(plan.gameId) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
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
                                                    modifier = Modifier.size(36.dp).clip(RoundedCornerShape(6.dp))
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(plan.title, style = MaterialTheme.typography.titleMedium, color = InfinityColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("${plan.gameTitle} • ${plan.points} pts", style = MaterialTheme.typography.labelSmall, color = InfinityColors.TextSecondary)
                                            }
                                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Open Game", tint = accent, modifier = Modifier.size(18.dp))
                                        }
                                    }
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
                    CircularProgressIndicator(color = accent)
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
                    isControllerMode = isControllerMode,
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
    val rowAccent = when {
        isPlanned -> accent
        achievement.isEarned -> InfinityColors.Success
        else -> accent
    }
    InfinityCard(
        isFocused = isSelected,
        isHighlighted = isPlanned || achievement.isEarned,
        accent = rowAccent,
        shape = RoundedCornerShape(12.dp),
        focusedScale = 1.015f,
        onClick = if (!achievement.isEarned) onTogglePlan else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(InfinityColors.SurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                val context = LocalContext.current
                val badgeReq = remember(achievement.badgeUrl) {
                    artworkImageRequest(context, achievement.badgeUrl, 144, 144)
                }
                if (badgeReq != null) {
                    AsyncImage(model = badgeReq, contentDescription = achievement.title, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(
                        imageVector = if (achievement.isEarned) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = if (achievement.isEarned) InfinityColors.Success else InfinityColors.TextMuted
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = achievement.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    achievement.type?.let { RaTypeBadge(it.uppercase()) }
                }
                Text(
                    text = achievement.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = InfinityColors.TextSecondary
                )
                val pct = achievement.unlockRatePercent(distinctPlayers)
                val statusText = if (achievement.isEarned) {
                    val mode = if (achievement.isEarnedHardcore) "Hardcore" else "Standard"
                    "$mode • ${achievement.dateEarnedHardcore ?: achievement.dateEarned}"
                } else {
                    if (distinctPlayers > 0) String.format(Locale.US, "Locked • %.1f%% players", pct)
                    else "Locked • ${achievement.numAwarded} unlocks"
                }
                Text(
                    text = "${achievement.points} pts (${achievement.trueRatio} Bonus) • $statusText",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (achievement.isEarned) InfinityColors.Success else InfinityColors.TextMuted
                )
            }

            if (!achievement.isEarned) {
                if (isControllerMode) {
                    if (isPlanned) {
                        Icon(
                            imageVector = Icons.Rounded.Bookmark,
                            contentDescription = "Planned",
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    ConsoleOsActionButton(
                        label = if (isPlanned) "Planned" else "Plan",
                        leadingIcon = if (isPlanned) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkAdd,
                        accent = accent,
                        primary = isPlanned,
                        compact = true,
                        onClick = onTogglePlan
                    )
                }
            }
        }
    }
}

@Composable
private fun PlannedAchievementCard(
    item: PlannedAchievementEntity,
    isSelected: Boolean,
    isControllerMode: Boolean,
    buttonGlyphStyle: ButtonGlyphStyle,
    activeTextEditId: String?,
    onBeginTextEdit: (String) -> Unit,
    onEndTextEdit: (String?) -> Unit,
    onTouchInput: () -> Unit,
    onOpenGame: () -> Unit,
    onSetPriority: (Int) -> Unit,
    onSaveNote: (String) -> Unit,
    onRemove: () -> Unit
) {
    val accent = LocalAccentColor.current
    var noteDraft by remember(item.achievementId, item.note) { mutableStateOf(item.note) }

    InfinityCard(
        isFocused = isSelected,
        isHighlighted = true,
        accent = if (item.isCompleted) InfinityColors.Success else accent,
        shape = RoundedCornerShape(12.dp),
        focusedScale = 1.015f,
        onClick = onOpenGame,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val context = LocalContext.current
                val badgeReq = remember(item.badgeName) {
                    artworkImageRequest(context, raBadgeUrl(item.badgeName, earned = true), 128, 128)
                }
                if (badgeReq != null) {
                    AsyncImage(model = badgeReq, contentDescription = item.title, modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.title, style = MaterialTheme.typography.titleMedium, color = InfinityColors.TextPrimary)
                    Text(
                        text = "${item.gameTitle} (${item.consoleName}) • ${item.points} pts",
                        style = MaterialTheme.typography.labelSmall,
                        color = InfinityColors.TextSecondary
                    )
                }
                if (!isControllerMode) {
                    IconButton(onClick = onOpenGame, modifier = Modifier.size(30.dp).focusProperties { canFocus = false }) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Open Game", tint = accent, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onRemove, modifier = Modifier.size(30.dp).focusProperties { canFocus = false }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Remove", tint = InfinityColors.Danger, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Text(item.description, style = MaterialTheme.typography.bodyMedium, color = InfinityColors.TextSecondary)

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(2 to "High", 1 to "Normal", 0 to "Low").forEach { (prio, label) ->
                    ConsoleOsPill(
                        label = label,
                        selected = item.priority == prio,
                        accent = accent,
                        onClick = { onSetPriority(prio) }
                    )
                }
                if (item.isCompleted) {
                    RaTypeBadge("EARNED")
                }
            }

            ControllerTextFieldRow(
                fieldId = "ra_plan_note_${item.achievementId}",
                label = "Strategy Note",
                value = noteDraft,
                onValueChange = { noteDraft = it },
                activeTextEditId = activeTextEditId,
                onBeginEdit = onBeginTextEdit,
                onEndEdit = { fid ->
                    onEndTextEdit(fid)
                    if (noteDraft != item.note) {
                        onSaveNote(noteDraft)
                    }
                },
                isFocused = false,
                buttonGlyphStyle = buttonGlyphStyle,
                placeholder = "Strategy or reminder note...",
                onDone = { onSaveNote(noteDraft) },
                onTouchInput = onTouchInput
            )
            if (noteDraft != item.note && !isControllerMode) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    ConsoleOsActionButton(
                        label = "Save Note",
                        accent = accent,
                        primary = false,
                        compact = true,
                        onClick = { onSaveNote(noteDraft) }
                    )
                }
            }
        }
    }
}

@Composable
private fun RaMetricCard(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    InfinityCard(
        accent = valueColor,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = InfinityColors.TextMuted)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = valueColor)
        }
    }
}

@Composable
private fun RaTypeBadge(rawType: String, overrideColor: Color? = null) {
    val accent = LocalAccentColor.current
    val color = overrideColor ?: when (rawType.uppercase()) {
        "MISSABLE" -> InfinityColors.Danger
        "PROGRESSION", "WIN_CONDITION" -> accent
        "EASIEST", "EARNED" -> InfinityColors.Success
        else -> InfinityColors.TextSecondary
    }
    InfinityPillBadge(
        text = rawType.replace('_', ' '),
        accent = color,
        filled = false
    )
}
