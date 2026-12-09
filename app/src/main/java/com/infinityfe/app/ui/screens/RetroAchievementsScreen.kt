package com.infinityfe.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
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
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = InfinityColors.SurfaceObsidian,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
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
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(InfinityColors.SurfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    if (pic != null) {
                        AsyncImage(
                            model = pic,
                            contentDescription = ra.username,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = accent)
                    }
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
                                    horizontal = UiTokens.GameListFocusInset,
                                    vertical = UiTokens.GameListVerticalPadding
                                ),
                                verticalArrangement = Arrangement.spacedBy(UiTokens.GameListItemSpacing),
                                modifier = Modifier.weight(1f).fillMaxWidth().focusProperties { canFocus = false }
                            ) {
                                items(deduplicatedGames, key = { game -> "ra_game_${game.gameId}_${game.consoleId}" }) { game ->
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
                                text = "No achievements planned yet. Open any game and mark locked achievements to build your roadmap.",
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
                            contentPadding = PaddingValues(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(deduplicatedPlanned, key = { item -> "ra_plan_${item.achievementId}_${item.gameId}" }) { item ->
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
                            placeholder = "Search Want to Play backlog...",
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
                                    horizontal = UiTokens.GameListFocusInset,
                                    vertical = UiTokens.GameListVerticalPadding
                                ),
                                verticalArrangement = Arrangement.spacedBy(UiTokens.GameListItemSpacing),
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            ) {
                                items(deduplicatedWtp, key = { game -> "ra_wtp_${game.gameId}_${game.consoleId}" }) { game ->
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
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = InfinityColors.SurfaceObsidian,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(0.86f)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = accent, modifier = Modifier.size(52.dp))
                            Text("RetroAchievements Tracker & Planner", style = MaterialTheme.typography.headlineMedium, color = InfinityColors.TextPrimary)
                            Text(
                                text = "Sign in with your RetroAchievements username and Web API Key to inspect completion progress, view locked/earned badges, spot missable & progression achievements, and plan what to unlock next.",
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
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = InfinityColors.SurfaceObsidian,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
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
                        RaMetricCard("Hardcore Pts", "${ra.profile?.totalPoints ?: 0}", accent, Modifier.weight(1f))
                        RaMetricCard("RetroPoints", "${ra.profile?.totalTruePoints ?: 0}", InfinityColors.TextPrimary, Modifier.weight(1f))
                        RaMetricCard("Mastered", "${ra.masteredCount}", InfinityColors.Success, Modifier.weight(1f))
                        RaMetricCard("Beaten", "${ra.beatenCount}", InfinityColors.Warning, Modifier.weight(1f))
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = InfinityColors.SurfaceObsidian,
                        border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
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
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(InfinityColors.SurfaceElevated)
                                            .clickable { onSelectGame(plan.gameId) }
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
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = InfinityColors.SurfaceObsidian,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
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
                                text = "HC ${detail.userCompletionHardcoreText} • SC ${detail.userCompletionText}",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                        }
                        LinearProgressIndicator(
                            progress = { if (detail.numAwardedToUserHardcore > 0) hcFrac else scFrac },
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
                    val combined = buildList {
                        suggestions.missables.forEach { add("MISSABLE" to it) }
                        suggestions.progression.forEach { add("PROGRESSION" to it) }
                        suggestions.easiest.forEach { add("EASIEST" to it) }
                    }.distinctBy { it.second.id }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(combined, key = { "ra_badge_${it.first}_${it.second.id}" }) { (tag, ach) ->
                            val isPlanned = ach.id in ra.plannedIds
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = InfinityColors.SurfaceObsidian,
                                border = BorderStroke(1.dp, if (isPlanned) accent else InfinityColors.BorderSubtle),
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
        items(deduplicatedAchievements, key = { ach -> "ra_ach_${ach.id}" }) { ach ->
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
    val glyphGeneration = if (buttonGlyphStyle == com.infinityfe.app.ui.theme.LocalButtonGlyphStyle.current) {
        com.infinityfe.app.ui.theme.LocalButtonGlyphGeneration.current
    } else {
        ButtonGlyphGeneration.defaultFor(buttonGlyphStyle)
    }
    val glyphs = buttonGlyphsFor(glyphGeneration)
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
                else -> if (!currentIsLoading && currentUsername.isNotBlank() && currentApiKey.isNotBlank()) {
                    currentOnLogin(currentUsername, currentApiKey)
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .neonAmbientBackdrop(accent, secondaryAccent = InfinityColors.AuroraGold)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = InfinityColors.GlassSurfaceBottom,
            border = BorderStroke(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        InfinityColors.AuroraGold.copy(alpha = 0.72f),
                        InfinityColors.AuroraEmerald.copy(alpha = 0.50f)
                    )
                )
            ),
            modifier = Modifier.fillMaxWidth()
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
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = InfinityColors.AuroraGold,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "Sign In to RetroAchievements",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = InfinityColors.TextPrimary
                    )
                }
                Text(
                    text = "Find your Web API Key on RetroAchievements.org → Settings → Keys.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InfinityColors.TextSecondary
                )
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
                    placeholder = "Enter RetroAchievements username",
                    onTouchInput = onTouchInput
                )
                ControllerTextFieldRow(
                    fieldId = "ra_login_key",
                    label = "Web API Key",
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    activeTextEditId = activeTextEditId,
                    onBeginEdit = onBeginTextEdit,
                    onEndEdit = onEndTextEdit,
                    isFocused = isControllerMode && safeFocus == 1,
                    buttonGlyphStyle = buttonGlyphStyle,
                    leadingIcon = Icons.Rounded.VpnKey,
                    isPassword = true,
                    placeholder = "Paste Web API Key",
                    onDone = {
                        if (username.isNotBlank() && apiKey.isNotBlank()) {
                            onLogin(username, apiKey)
                        }
                    },
                    onTouchInput = onTouchInput
                )
                if (!errorMessage.isNullOrBlank()) {
                    Text(errorMessage, style = MaterialTheme.typography.bodyMedium, color = InfinityColors.Danger)
                }
                ConsoleActionRow(
                    title = if (isLoading) "Signing In..." else "Sign In & Sync Achievements",
                    subtitle = username.ifBlank { "Enter username and Web API Key above" },
                    icon = Icons.Rounded.EmojiEvents,
                    accent = InfinityColors.AuroraGold,
                    isFocused = isControllerMode && safeFocus == 2,
                    enabled = !isLoading && username.isNotBlank() && apiKey.isNotBlank(),
                    actionBadgeLabel = "${glyphs.confirm} Sign In",
                    onClick = {
                        onTouchInput()
                        onLogin(username, apiKey)
                    }
                )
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
    val scaleState = animateFloatAsState(
        targetValue = if (isSelected) UiTokens.GameListFocusedScale else 1f,
        animationSpec = ConsoleMotion.FocusSpring,
        label = "raGameScale"
    )
    val focusProgressState = animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = ConsoleMotion.MicroFloatSpec,
        label = "raGameFocus"
    )
    val rowShape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .zIndex(if (isSelected) 1f else 0f)
            .padding(horizontal = UiTokens.GameListFocusInset)
            .fillMaxWidth()
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
            .drawBehind {
                val p = focusProgressState.value.coerceIn(0f, 1f)
                if (p > 0.01f) {
                    val outline = rowShape.createOutline(size, layoutDirection, this)
                    drawOutline(
                        outline = outline,
                        color = accent.copy(alpha = 0.24f * p),
                        style = Stroke(width = 5.dp.toPx())
                    )
                }
            }
            .clip(rowShape)
            .drawBehind {
                val p = focusProgressState.value.coerceIn(0f, 1f)
                drawRect(color = lerp(InfinityColors.SurfaceObsidian, accent.copy(alpha = 0.16f), p))
            }
            .drawWithContent {
                drawContent()
                val p = focusProgressState.value.coerceIn(0f, 1f)
                val outline = rowShape.createOutline(size, layoutDirection, this)
                drawOutline(
                    outline = outline,
                    color = lerp(InfinityColors.BorderSubtle, accent, p),
                    style = Stroke(width = lerpFloat(1.dp.toPx(), 2.dp.toPx(), p))
                )
            }
            .clickable(onClick = onClick)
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
                if (game.imageIconUrl != null) {
                    AsyncImage(model = game.imageIconUrl, contentDescription = game.title, modifier = Modifier.fillMaxSize())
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
    val scaleState = animateFloatAsState(
        targetValue = if (isSelected) UiTokens.GameListFocusedScale else 1f,
        animationSpec = ConsoleMotion.FocusSpring,
        label = "raWtpScale"
    )
    val focusProgressState = animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = ConsoleMotion.MicroFloatSpec,
        label = "raWtpFocus"
    )
    val rowShape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .zIndex(if (isSelected) 1f else 0f)
            .padding(horizontal = UiTokens.GameListFocusInset)
            .fillMaxWidth()
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
            .drawBehind {
                val p = focusProgressState.value.coerceIn(0f, 1f)
                if (p > 0.01f) {
                    val outline = rowShape.createOutline(size, layoutDirection, this)
                    drawOutline(
                        outline = outline,
                        color = accent.copy(alpha = 0.24f * p),
                        style = Stroke(width = 5.dp.toPx())
                    )
                }
            }
            .clip(rowShape)
            .drawBehind {
                val p = focusProgressState.value.coerceIn(0f, 1f)
                drawRect(color = lerp(InfinityColors.SurfaceObsidian, accent.copy(alpha = 0.16f), p))
            }
            .drawWithContent {
                drawContent()
                val p = focusProgressState.value.coerceIn(0f, 1f)
                val outline = rowShape.createOutline(size, layoutDirection, this)
                drawOutline(
                    outline = outline,
                    color = lerp(InfinityColors.BorderSubtle, accent, p),
                    style = Stroke(width = lerpFloat(1.dp.toPx(), 2.dp.toPx(), p))
                )
            }
            .clickable(onClick = onClick)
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
                if (game.imageIconUrl != null) {
                    AsyncImage(model = game.imageIconUrl, contentDescription = game.title, modifier = Modifier.fillMaxSize())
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
    val scaleState = animateFloatAsState(
        targetValue = if (isSelected) 1.015f else 1f,
        animationSpec = ConsoleMotion.FocusSpring,
        label = "raAchScale"
    )
    val focusProgressState = animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = ConsoleMotion.MicroFloatSpec,
        label = "raAchFocus"
    )
    val baseBg = if (achievement.isEarned) InfinityColors.SurfaceObsidian else InfinityColors.SurfaceCard.copy(alpha = 0.7f)
    val baseBorder = when {
        isPlanned -> accent.copy(alpha = 0.75f)
        achievement.isEarned -> InfinityColors.Success.copy(alpha = 0.45f)
        else -> InfinityColors.BorderSubtle
    }
    val rowShape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
            .clip(rowShape)
            .drawBehind {
                val p = focusProgressState.value.coerceIn(0f, 1f)
                drawRect(color = lerp(baseBg, accent.copy(alpha = 0.16f), p))
            }
            .drawWithContent {
                drawContent()
                val p = focusProgressState.value.coerceIn(0f, 1f)
                val outline = rowShape.createOutline(size, layoutDirection, this)
                drawOutline(
                    outline = outline,
                    color = lerp(baseBorder, accent, p),
                    style = Stroke(width = lerpFloat(1.dp.toPx(), 1.5.dp.toPx(), p))
                )
            }
            .clickable(enabled = !achievement.isEarned, onClick = onTogglePlan)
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
                val badge = achievement.badgeUrl
                if (badge != null) {
                    AsyncImage(model = badge, contentDescription = achievement.title, modifier = Modifier.fillMaxSize())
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
                    val mode = if (achievement.isEarnedHardcore) "Hardcore" else "Softcore"
                    "$mode • ${achievement.dateEarnedHardcore ?: achievement.dateEarned}"
                } else {
                    if (distinctPlayers > 0) String.format(Locale.US, "Locked • %.1f%% players", pct)
                    else "Locked • ${achievement.numAwarded} unlocks"
                }
                Text(
                    text = "${achievement.points} pts (${achievement.trueRatio} True) • $statusText",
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
    val scaleState = animateFloatAsState(
        targetValue = if (isSelected) 1.015f else 1f,
        animationSpec = ConsoleMotion.FocusSpring,
        label = "raPlanScale"
    )
    val focusProgressState = animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = ConsoleMotion.MicroFloatSpec,
        label = "raPlanFocus"
    )
    val baseBorder = if (item.isCompleted) InfinityColors.Success.copy(alpha = 0.5f) else accent.copy(alpha = 0.45f)
    val rowShape = RoundedCornerShape(12.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
            .clip(rowShape)
            .drawBehind {
                val p = focusProgressState.value.coerceIn(0f, 1f)
                drawRect(color = lerp(InfinityColors.SurfaceObsidian, accent.copy(alpha = 0.16f), p))
            }
            .drawWithContent {
                drawContent()
                val p = focusProgressState.value.coerceIn(0f, 1f)
                val outline = rowShape.createOutline(size, layoutDirection, this)
                drawOutline(
                    outline = outline,
                    color = lerp(baseBorder, accent, p),
                    style = Stroke(width = lerpFloat(1.dp.toPx(), 1.5.dp.toPx(), p))
                )
            }
            .clickable(onClick = onOpenGame)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                raBadgeUrl(item.badgeName, earned = true)?.let { url ->
                    AsyncImage(model = url, contentDescription = item.title, modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)))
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
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = InfinityColors.SurfaceObsidian,
        border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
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
    val (label, color) = when (kind.lowercase()) {
        "mastered" -> "MASTERED" to InfinityColors.Warning
        "completed" -> "COMPLETED" to InfinityColors.Success
        "beaten-hardcore" -> "BEATEN HC" to Color(0xFF38BDF8)
        "beaten-softcore" -> "BEATEN" to InfinityColors.TextSecondary
        else -> kind.uppercase() to InfinityColors.TextSecondary
    }
    RaTypeBadge(label, color)
}

@Composable
private fun RaTypeBadge(rawType: String, overrideColor: Color? = null) {
    val color = overrideColor ?: when (rawType.uppercase()) {
        "MISSABLE" -> InfinityColors.Danger
        "PROGRESSION", "WIN_CONDITION" -> Color(0xFF38BDF8)
        "EASIEST", "EARNED" -> InfinityColors.Success
        else -> InfinityColors.TextSecondary
    }
    Surface(
        shape = RoundedCornerShape(5.dp),
        color = color.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Text(
            text = rawType.replace('_', ' '),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
