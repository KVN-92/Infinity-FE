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
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.data.db.PlannedAchievementEntity
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.retroachievements.AchievementPlanner
import com.infinityfe.app.retroachievements.RaAchievement
import com.infinityfe.app.retroachievements.RaAchievementFilter
import com.infinityfe.app.retroachievements.RaAchievementSort
import com.infinityfe.app.retroachievements.RaGameDetail
import com.infinityfe.app.retroachievements.RaGameFilter
import com.infinityfe.app.retroachievements.RaGameProgressSummary
import com.infinityfe.app.retroachievements.RaSubTab
import com.infinityfe.app.retroachievements.RaWantToPlayGame
import com.infinityfe.app.retroachievements.raBadgeUrl
import com.infinityfe.app.ui.components.ConsoleActionRow
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.ConsoleOsPill
import com.infinityfe.app.ui.components.ControllerSearchBar
import com.infinityfe.app.ui.components.ControllerTextFieldRow
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.InfinityIconBadge
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.theme.neonAmbientBackdrop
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
    onBeginTextEdit: (String) -> Unit = {},
    onEndTextEdit: (String?) -> Unit = {},
    onTouchInput: () -> Unit = {},
    modifier: Modifier = Modifier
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
                            .padding(horizontal = 12.dp, vertical = 6.dp),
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
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
        // Profile strip
        InfinityCard(
            isHighlighted = true,
            accent = accent,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val pic = ra.profile?.userPicUrl
                if (pic != null) {
                    AsyncImage(
                        model = pic,
                        contentDescription = ra.username,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(InfinityColors.SurfaceElevated)
                    )
                } else {
                    InfinityIconBadge(
                        icon = Icons.Rounded.EmojiEvents,
                        accent = accent,
                        isFocused = true,
                        size = 40.dp,
                        iconSize = 22.dp,
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ra.profile?.username ?: ra.username,
                        style = MaterialTheme.typography.titleMedium,
                        color = InfinityColors.TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    val ptsText = buildString {
                        append("${ra.profile?.totalPoints ?: 0} pts")
                        ra.profile?.rank?.let { append(" • Rank #$it") }
                        if (ra.masteredCount > 0) append(" • ${ra.masteredCount} Mastered")
                    }
                    Text(
                        text = ptsText,
                        style = MaterialTheme.typography.labelSmall,
                        color = InfinityColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!isControllerMode) {
                    IconButton(onClick = onRefresh, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = accent, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onLogout, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Sign Out", tint = InfinityColors.TextSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Sub-tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RaSubTab.entries.forEach { tab ->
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

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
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
                            val listState = rememberLazyListState()
                            LaunchedEffect(highlightedGameId, ra.filteredGames.size) {
                                val idx = ra.filteredGames.indexOfFirst { it.gameId == highlightedGameId }
                                if (idx >= 0) listState.smartCenterScrollToItem(idx)
                            }
                            val deduplicatedGames = remember(ra.filteredGames) { ra.filteredGames.distinctBy { it.gameId } }
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(
                                    start = UiTokens.GameListFocusInset,
                                    end = UiTokens.GameListFocusInset,
                                    top = UiTokens.GameListVerticalPadding,
                                    bottom = 26.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(UiTokens.GameListItemSpacing),
                                modifier = Modifier.weight(1f).fillMaxWidth().focusProperties { canFocus = false }
                            ) {
                                items(
                                    items = deduplicatedGames,
                                    key = { it.gameId },
                                    contentType = { "ra_game_row" }
                                ) { game ->
                                    RaGameRow(
                                        game = game,
                                        isSelected = game.gameId == highlightedGameId,
                                        onClick = { onSelectGame(game.gameId) }
                                    )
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
                        val selectedPlanId = uiState.coordinator.selectedPlannedAchievementId
                            ?: ra.plannedAchievements.firstOrNull()?.achievementId
                        val planListState = rememberLazyListState()
                        LaunchedEffect(selectedPlanId, ra.plannedAchievements.size) {
                            val idx = ra.plannedAchievements.indexOfFirst { it.achievementId == selectedPlanId }
                            if (idx >= 0) planListState.smartCenterScrollToItem(idx)
                        }
                        val deduplicatedPlanned = remember(ra.plannedAchievements) { ra.plannedAchievements.distinctBy { it.achievementId } }
                        LazyColumn(
                            state = planListState,
                            contentPadding = PaddingValues(top = 4.dp, bottom = 26.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(
                                items = deduplicatedPlanned,
                                key = { it.achievementId },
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
                            val wtpListState = rememberLazyListState()
                            LaunchedEffect(highlightedWtpId, ra.filteredWantToPlay.size) {
                                val idx = ra.filteredWantToPlay.indexOfFirst { it.gameId == highlightedWtpId }
                                if (idx >= 0) wtpListState.smartCenterScrollToItem(idx)
                            }
                            val deduplicatedWtp = remember(ra.filteredWantToPlay) { ra.filteredWantToPlay.distinctBy { it.gameId } }
                            LazyColumn(
                                state = wtpListState,
                                contentPadding = PaddingValues(
                                    start = UiTokens.GameListFocusInset,
                                    end = UiTokens.GameListFocusInset,
                                    top = UiTokens.GameListVerticalPadding,
                                    bottom = 26.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(UiTokens.GameListItemSpacing),
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            ) {
                                items(
                                    items = deduplicatedWtp,
                                    key = { it.gameId },
                                    contentType = { "ra_wtp_row" }
                                ) { game ->
                                    RaWantToPlayRow(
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
                            ra.profile?.userPicUrl?.let { pic ->
                                AsyncImage(
                                    model = pic,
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
                                            raBadgeUrl(plan.badgeName, earned = true)?.let { badge ->
                                                AsyncImage(
                                                    model = badge,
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
                val suggestions = remember(detail) { AchievementPlanner.suggestNextUnlocks(detail, limitPerBucket = 4) }
                val filteredAchievements = remember(
                    detail,
                    ra.achievementFilter,
                    ra.achievementSort,
                    ra.plannedIds
                ) {
                    AchievementPlanner.filterAndSortAchievements(
                        achievements = detail.achievements,
                        distinctPlayers = detail.numDistinctPlayers,
                        filter = ra.achievementFilter,
                        sort = ra.achievementSort,
                        plannedIds = ra.plannedIds
                    )
                }

                val selectedAchId = uiState.coordinator.selectedRaAchievementId
                    ?: filteredAchievements.firstOrNull()?.id
                val detailListState = rememberLazyListState()
                LaunchedEffect(selectedAchId, filteredAchievements.size) {
                    val achIdx = filteredAchievements.indexOfFirst { it.id == selectedAchId }
                    if (achIdx >= 0) {
                        val headerItemsCount = 2 + if (!suggestions.isEmpty) 1 else 0
                        detailListState.smartCenterScrollToItem(headerItemsCount + achIdx)
                    }
                }

                val deduplicatedAchievements = remember(filteredAchievements) { filteredAchievements.distinctBy { it.id } }
                LazyColumn(
                    state = detailListState,
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
        // Game Header Card
        item(key = "header") {
            InfinityCard(
                isHighlighted = true,
                accent = accent,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val iconUrl = detail.imageBoxArtUrl ?: detail.imageIconUrl
                        if (iconUrl != null) {
                            AsyncImage(
                                model = iconUrl,
                                contentDescription = detail.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(InfinityColors.SurfaceElevated)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(detail.consoleName, style = MaterialTheme.typography.labelMedium, color = accent, fontWeight = FontWeight.Bold)
                            Text(detail.title, style = MaterialTheme.typography.titleLarge, color = InfinityColors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            val meta = listOfNotNull(detail.developer, detail.genre, detail.released).joinToString(" • ")
                            if (meta.isNotBlank()) {
                                Text(meta, style = MaterialTheme.typography.labelSmall, color = InfinityColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        detail.highestAwardKind?.let { award ->
                            RaAwardBadge(award)
                        }
                    }

                    val total = detail.numAchievements.coerceAtLeast(detail.achievements.size).coerceAtLeast(1)
                    val hcFrac = (detail.numAwardedToUserHardcore.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                    val scFrac = (detail.earnedCount.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = "${detail.earnedCount} / ${detail.numAchievements} unlocked (${detail.earnedPoints} / ${detail.totalPoints} pts)",
                                style = MaterialTheme.typography.labelMedium,
                                color = InfinityColors.TextPrimary
                            )
                            Text(
                                text = "Hardcore ${detail.userCompletionHardcoreText} • Standard ${detail.userCompletionText}",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                        }
                        LinearProgressIndicator(
                            progress = { if (detail.numAwardedToUserHardcore > 0) hcFrac else scFrac },
                            color = accent,
                            trackColor = InfinityColors.TrackGraphite,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Suggested Next Unlocks Planner Strip
        if (!suggestions.isEmpty) {
            item(key = "suggestions") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Suggested Next Unlocks",
                        style = MaterialTheme.typography.titleMedium,
                        color = InfinityColors.TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    val combined = remember(suggestions) {
                        buildList {
                            suggestions.missables.forEach { add("MISSABLE" to it) }
                            suggestions.progression.forEach { add("PROGRESSION" to it) }
                            suggestions.easiest.forEach { add("EASIEST" to it) }
                        }.distinctBy { it.second.id }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(
                            items = combined,
                            key = { it.second.id },
                            contentType = { "ra_suggestion_card" }
                        ) { (tag, ach) ->
                            val isPlanned = ach.id in ra.plannedIds
                            InfinityCard(
                                isHighlighted = isPlanned,
                                accent = accent,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.width(236.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RaTypeBadge(tag)
                                        Text("${ach.points} pts", style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
                                    }
                                    Text(ach.title, style = MaterialTheme.typography.titleMedium, color = InfinityColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(ach.description, style = MaterialTheme.typography.bodyMedium, color = InfinityColors.TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val pct = ach.unlockRatePercent(detail.numDistinctPlayers)
                                        Text(
                                            text = if (detail.numDistinctPlayers > 0) String.format(Locale.US, "%.1f%% players", pct) else "${ach.numAwarded} unlocks",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InfinityColors.TextMuted
                                        )
                                        if (isControllerMode) {
                                            if (isPlanned) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Bookmark,
                                                    contentDescription = "Planned",
                                                    tint = accent,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        } else {
                                            ConsoleOsActionButton(
                                                label = if (isPlanned) "Planned" else "Plan",
                                                leadingIcon = if (isPlanned) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkAdd,
                                                accent = accent,
                                                primary = isPlanned,
                                                compact = true,
                                                onClick = { onTogglePlan(detail, ach) }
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

        // Filter & Sort Controls
        item(key = "controls") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RaAchievementFilter.entries.forEach { f ->
                        ConsoleOsPill(
                            label = f.label,
                            selected = ra.achievementFilter == f,
                            accent = accent,
                            onClick = { onSetAchievementFilter(f) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RaAchievementSort.entries.forEach { s ->
                        ConsoleOsPill(
                            label = "Sort: ${s.label}",
                            selected = ra.achievementSort == s,
                            accent = accent,
                            onClick = { onSetAchievementSort(s) }
                        )
                    }
                }
            }
        }

        // Achievements List
        items(
            items = deduplicatedAchievements,
            key = { it.id },
            contentType = { "ra_ach_row" }
        ) { ach ->
            val isPlanned = ach.id in ra.plannedIds
            RaAchievementRow(
                achievement = ach,
                distinctPlayers = detail.numDistinctPlayers,
                isPlanned = isPlanned,
                isSelected = ach.id == selectedAchId,
                isControllerMode = isControllerMode,
                onTogglePlan = { onTogglePlan(detail, ach) }
            )
        }
    }
            }
        }
    }
}

@Composable
private fun RaLoginCard(
    initialUsername: String,
    initialApiKey: String,
    isLoading: Boolean,
    errorMessage: String?,
    isControllerMode: Boolean,
    buttonGlyphStyle: ButtonGlyphStyle,
    focusIndex: Int,
    activateNonce: Int,
    activeTextEditId: String?,
    onBeginTextEdit: (String) -> Unit,
    onEndTextEdit: (String?) -> Unit,
    onTouchInput: () -> Unit,
    onLogin: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    var username by remember(initialUsername) { mutableStateOf(initialUsername) }
    var apiKey by remember(initialApiKey) { mutableStateOf(initialApiKey) }
    val safeFocus = focusIndex.coerceIn(0, 2)

    val currentSafeFocus by rememberUpdatedState(safeFocus)
    val currentUsername by rememberUpdatedState(username)
    val currentApiKey by rememberUpdatedState(apiKey)
    val currentIsLoading by rememberUpdatedState(isLoading)
    val currentOnBeginTextEdit by rememberUpdatedState(onBeginTextEdit)
    val currentOnLogin by rememberUpdatedState(onLogin)

    var handledActivateNonce by remember { mutableIntStateOf(activateNonce) }
    LaunchedEffect(activateNonce) {
        if (activateNonce > handledActivateNonce) {
            handledActivateNonce = activateNonce
            when (currentSafeFocus) {
                0 -> currentOnBeginTextEdit("ra_login_user")
                1 -> currentOnBeginTextEdit("ra_login_key")
                else -> if (!currentIsLoading) {
                    currentOnLogin(currentUsername, currentApiKey)
                }
            }
        }
    }

    val secondaryAccent = com.infinityfe.app.ui.theme.LocalSecondaryAccentColor.current
    val liveStatus = when {
        isLoading -> com.infinityfe.app.ui.components.ServiceConnectionStatus(
            phase = com.infinityfe.app.ui.components.ConnectionTestPhase.CONNECTING,
            message = "Saving and signing in as ${username.ifBlank { "player" }}..."
        )
        !errorMessage.isNullOrBlank() -> com.infinityfe.app.ui.components.ServiceConnectionStatus(
            phase = com.infinityfe.app.ui.components.ConnectionTestPhase.ERROR,
            message = errorMessage
        )
        else -> com.infinityfe.app.ui.components.ServiceConnectionStatus(
            phase = com.infinityfe.app.ui.components.ConnectionTestPhase.IDLE,
            message = "Saves right away and syncs your RetroAchievements profile"
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .neonAmbientBackdrop(accent, secondaryAccent)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        val isSplitLayout = maxWidth >= 560.dp

        @Composable
        fun RaTrophyShowcasePanel(panelModifier: Modifier) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = InfinityColors.GlassSurfaceBottom,
                border = BorderStroke(
                    1.dp,
                    Brush.linearGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.60f),
                            secondaryAccent.copy(alpha = 0.30f),
                            InfinityColors.HairlineBorder
                        )
                    )
                ),
                modifier = panelModifier
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    InfinityColors.semanticGlassTop(accent, 0.18f),
                                    InfinityColors.GlassSurfaceBottom
                                )
                            )
                        )
                        .padding(if (isSplitLayout) 18.dp else 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (isSplitLayout) 54.dp else 44.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            accent.copy(alpha = 0.36f),
                                            secondaryAccent.copy(alpha = 0.14f),
                                            InfinityColors.ObsidianBase
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Transparent,
                                border = BorderStroke(1.4.dp, accent.copy(alpha = 0.72f)),
                                modifier = Modifier.fillMaxSize()
                            ) {}
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(if (isSplitLayout) 28.dp else 22.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            com.infinityfe.app.ui.components.InfinityPillBadge(
                                text = "TROPHY TRACKER",
                                accent = accent,
                                filled = false,
                                compact = true,
                                monospace = true
                            )
                            Text(
                                text = "RetroAchievements",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = InfinityColors.TextPrimary
                            )
                        }
                    }

                    // Feature highlights row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Hardcore Mastery", "Missables", "Trophy Planner").forEach { tag ->
                            com.infinityfe.app.ui.components.InfinityPillBadge(
                                text = tag,
                                accent = secondaryAccent,
                                filled = false,
                                compact = true
                            )
                        }
                    }

                    // 2-Step Web API Key Guide
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = InfinityColors.ObsidianBase.copy(alpha = 0.68f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.24f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "HOW TO GET YOUR WEB API KEY",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = InfinityMonoFont,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                            Text(
                                text = "1. Sign in at RetroAchievements.org → Settings",
                                style = MaterialTheme.typography.labelSmall,
                                color = InfinityColors.TextPrimary
                            )
                            Text(
                                text = "2. Copy your Web API Key under the Keys section",
                                style = MaterialTheme.typography.labelSmall,
                                color = InfinityColors.TextSecondary
                            )
                        }
                    }

                    // Live status strip
                    val statusTint = when (liveStatus.phase) {
                        com.infinityfe.app.ui.components.ConnectionTestPhase.CONNECTING -> accent
                        com.infinityfe.app.ui.components.ConnectionTestPhase.ERROR -> InfinityColors.Danger
                        else -> InfinityColors.TextMuted
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(statusTint.copy(alpha = 0.10f))
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = accent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(13.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(statusTint)
                            )
                        }
                        Text(
                            text = when {
                                isLoading -> "Verifying key and loading trophies..."
                                !errorMessage.isNullOrBlank() -> "Sign-in failed — check username & Web API Key"
                                else -> "Encrypted locally on device via Android Keystore"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (!errorMessage.isNullOrBlank()) InfinityColors.Danger else InfinityColors.TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        @Composable
        fun RaGoldGlassForm(formModifier: Modifier) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = InfinityColors.GlassSurfaceBottom,
                border = BorderStroke(
                    1.dp,
                    Brush.verticalGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.42f),
                            InfinityColors.HairlineBorder
                        )
                    )
                ),
                modifier = formModifier
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    InfinityColors.GlassSurfaceTop,
                                    InfinityColors.GlassSurfaceBottom
                                )
                            )
                        )
                        .padding(if (isSplitLayout) 18.dp else 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PLAYER SIGN-IN",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = InfinityMonoFont,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                        com.infinityfe.app.ui.components.InfinityPillBadge(
                            text = "WEB API KEY",
                            accent = accent,
                            filled = false,
                            compact = true,
                            monospace = true
                        )
                    }

                    ControllerTextFieldRow(
                        fieldId = "ra_login_user",
                        label = "RetroAchievements Username",
                        value = username,
                        onValueChange = { username = it },
                        activeTextEditId = activeTextEditId,
                        onBeginEdit = onBeginTextEdit,
                        onEndEdit = onEndTextEdit,
                        isFocused = isControllerMode && safeFocus == 0,
                        buttonGlyphStyle = buttonGlyphStyle,
                        leadingIcon = Icons.Rounded.Person,
                        placeholder = "Enter RA username",
                        nextFieldId = "ra_login_key",
                        onTouchInput = onTouchInput
                    )

                    ControllerTextFieldRow(
                        fieldId = "ra_login_key",
                        label = "Personal Web API Key",
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        activeTextEditId = activeTextEditId,
                        onBeginEdit = onBeginTextEdit,
                        onEndEdit = onEndTextEdit,
                        isFocused = isControllerMode && safeFocus == 1,
                        buttonGlyphStyle = buttonGlyphStyle,
                        leadingIcon = Icons.Rounded.VpnKey,
                        isPassword = true,
                        placeholder = "Paste 32-character web key",
                        onDone = { onLogin(username, apiKey) },
                        onTouchInput = onTouchInput
                    )

                    com.infinityfe.app.ui.components.InlineServiceConnectBar(
                        buttonLabel = "Sign In",
                        status = liveStatus,
                        isFocused = isControllerMode && safeFocus == 2,
                        accent = accent,
                        onTouchInput = onTouchInput,
                        onConnect = { onLogin(username, apiKey) }
                    )
                }
            }
        }

        if (isSplitLayout) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 940.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RaTrophyShowcasePanel(Modifier.weight(0.42f))
                RaGoldGlassForm(Modifier.weight(0.58f))
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RaTrophyShowcasePanel(Modifier.fillMaxWidth())
                RaGoldGlassForm(Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun RaGameRow(
    game: RaGameProgressSummary,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val accent = LocalAccentColor.current
    InfinityCard(
        isFocused = isSelected,
        accent = accent,
        shape = RoundedCornerShape(10.dp),
        focusedScale = UiTokens.GameListFocusedScale,
        onClick = onClick,
        modifier = Modifier
            .padding(horizontal = UiTokens.GameListFocusInset)
            .fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = UiTokens.GameListRowHorizontalPadding,
                vertical = UiTokens.GameListRowVerticalPadding
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(InfinityColors.SurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                val context = LocalContext.current
                val iconReq = remember(game.imageIconUrl) {
                    artworkImageRequest(context, game.imageIconUrl, 128, 128)
                }
                if (iconReq != null) {
                    AsyncImage(model = iconReq, contentDescription = game.title, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = accent)
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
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
                    game.highestAwardKind?.let { RaAwardBadge(it) }
                }
                Text(
                    text = "${game.consoleName} • ${game.bestEarnedCount}/${game.maxPossible} (${game.completionPercentInt}%)",
                    style = MaterialTheme.typography.labelSmall,
                    color = InfinityColors.TextSecondary
                )
                LinearProgressIndicator(
                    progress = { game.completionFraction },
                    color = accent,
                    trackColor = InfinityColors.TrackGraphite,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun RaWantToPlayRow(
    game: RaWantToPlayGame,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val accent = LocalAccentColor.current
    InfinityCard(
        isFocused = isSelected,
        accent = accent,
        shape = RoundedCornerShape(10.dp),
        focusedScale = UiTokens.GameListFocusedScale,
        onClick = onClick,
        modifier = Modifier
            .padding(horizontal = UiTokens.GameListFocusInset)
            .fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = UiTokens.GameListRowHorizontalPadding,
                vertical = UiTokens.GameListRowVerticalPadding
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(InfinityColors.SurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                val context = LocalContext.current
                val iconReq = remember(game.imageIconUrl) {
                    artworkImageRequest(context, game.imageIconUrl, 128, 128)
                }
                if (iconReq != null) {
                    AsyncImage(model = iconReq, contentDescription = game.title, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = accent)
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    game.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text("${game.consoleName} • ${game.achievementsPublished} achievements (${game.pointsTotal} pts)", style = MaterialTheme.typography.labelSmall, color = InfinityColors.TextSecondary)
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
private fun RaAwardBadge(kind: String) {
    val accent = LocalAccentColor.current
    val secondary = com.infinityfe.app.ui.theme.LocalSecondaryAccentColor.current
    val (label, color) = when (kind.lowercase()) {
        "mastered" -> "MASTERED" to InfinityColors.TrophyGold
        "completed" -> "COMPLETED" to InfinityColors.Success
        "beaten-hardcore" -> "BEATEN HC" to accent
        "beaten-softcore" -> "BEATEN" to secondary
        else -> kind.uppercase() to InfinityColors.TextSecondary
    }
    RaTypeBadge(label, color)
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
