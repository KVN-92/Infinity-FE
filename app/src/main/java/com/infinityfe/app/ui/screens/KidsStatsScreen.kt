package com.infinityfe.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.prefs.ChildProfileConfig
import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.session.ChildActivityStatsStore
import com.infinityfe.app.session.ChildProfileStatsSummary
import com.infinityfe.app.ui.components.ConsoleActionRow
import com.infinityfe.app.ui.components.ConsoleFocusRowShell
import com.infinityfe.app.ui.components.ConsoleScrollIndicatorsBox
import com.infinityfe.app.ui.components.ConsoleSettingsSectionHeader
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.InfinityIconBadge
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.components.ShoulderBumperStepCap
import com.infinityfe.app.ui.input.ControllerFeedback
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.theme.neonAmbientBackdrop
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import java.util.Locale

private data class FamilyRankedGame(
    val title: String,
    val platformName: String,
    val totalSeconds: Long,
    val launches: Int
)

@Composable
internal fun KidsStatsHeaderTabStrip(
    uiState: InfinityUiState,
    actions: SettingsActions,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val profiles = uiState.settings.childProfiles
    val maxTabIndex = profiles.size
    val selectedTab = uiState.coordinator.selectedKidsStatsTab.coerceIn(0, maxTabIndex)
    val activeProfile = if (selectedTab == 0) null else profiles.getOrNull(selectedTab - 1)
    val pageAccent = activeProfile?.let {
        DynamicPaletteExtractor.parseColorSafe(it.accentHex, Color(0xFF38BDF8))
    } ?: Color(0xFF38BDF8)

    val stepTabClamped: (Int) -> Unit = { delta ->
        val moved = actions.onStepKidsStatsTabClamped(delta)
        if (!moved) {
            ControllerFeedback.dispatchBoundaryBump(
                view = view,
                hapticsEnabled = uiState.settings.hapticFeedbackEnabled,
                audioTickEnabled = uiState.settings.uiSoundVolume > 0.005f
            )
        }
    }

    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .testTag("kids_stats_tabs_strip"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        ShoulderBumperStepCap(
            isLeft = true,
            canStep = selectedTab > 0,
            accent = pageAccent,
            onStep = {
                actions.onTouchInput()
                stepTabClamped(-1)
            },
            testTag = "kids_stats_tab_lb"
        )

        val allSelected = selectedTab == 0
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (allSelected) Color(0xFF38BDF8).copy(alpha = 0.24f)
                    else InfinityColors.SurfaceElevated.copy(alpha = 0.65f)
                )
                .border(
                    width = if (allSelected) 1.6.dp else 1.dp,
                    color = if (allSelected) Color(0xFF38BDF8) else InfinityColors.BorderSubtle,
                    shape = RoundedCornerShape(10.dp)
                )
                .clickable {
                    actions.onTouchInput()
                    actions.onSelectKidsStatsTab(0)
                }
                .padding(horizontal = 9.dp, vertical = 5.dp)
                .testTag("kids_stats_tab_0"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.FamilyRestroom,
                contentDescription = null,
                tint = if (allSelected) Color(0xFF38BDF8) else InfinityColors.TextSecondary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "All Kids",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (allSelected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (allSelected) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
                maxLines = 1
            )
        }

        profiles.forEachIndexed { idx, child ->
            val tabIdx = idx + 1
            val isSelected = selectedTab == tabIdx
            val tabAccent = DynamicPaletteExtractor.parseColorSafe(
                child.accentHex,
                Color(0xFF38BDF8)
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (isSelected) tabAccent.copy(alpha = 0.24f)
                        else InfinityColors.SurfaceElevated.copy(alpha = 0.65f)
                    )
                    .border(
                        width = if (isSelected) 1.6.dp else 1.dp,
                        color = if (isSelected) tabAccent else InfinityColors.BorderSubtle,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable {
                        actions.onTouchInput()
                        actions.onSelectKidsStatsTab(tabIdx)
                    }
                    .padding(horizontal = 9.dp, vertical = 5.dp)
                    .testTag("kids_stats_tab_$tabIdx"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = childProfileIconVector(child.resolvedIcon),
                    contentDescription = null,
                    tint = if (isSelected) tabAccent else InfinityColors.TextSecondary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = child.name,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (isSelected) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 82.dp)
                )
            }
        }

        ShoulderBumperStepCap(
            isLeft = false,
            canStep = selectedTab < maxTabIndex,
            accent = pageAccent,
            onStep = {
                actions.onTouchInput()
                stepTabClamped(1)
            },
            testTag = "kids_stats_tab_rb"
        )
    }
}

/**
 * Dedicated full-screen Kids Stats dashboard with `[LB]/[RB]` tabs (`All Kids`, `Child 1`,
 * `Child 2`, `Child 3`), family summary, ranked top games, per-child 7-day charts,
 * and one-click native `.xlsx` Excel spreadsheet export.
 */
@Composable
internal fun KidsStatsScreen(
    uiState: InfinityUiState,
    actions: SettingsActions,
    isActivePane: Boolean,
    modalOverlayActive: Boolean,
    onRequestConfirm: (SettingsConfirmRequest) -> Unit,
    modifier: Modifier = Modifier,
    showInlineTabBar: Boolean = false
) {
    val coord = uiState.coordinator
    val view = LocalView.current
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER
    val glyphs = buttonGlyphsFor(uiState.settings.resolvedGlyphGeneration)
    val profiles = uiState.settings.childProfiles
    val maxTabIndex = profiles.size
    val selectedTab = coord.selectedKidsStatsTab.coerceIn(0, maxTabIndex)

    val activeProfile: ChildProfileConfig? = if (selectedTab == 0) {
        null
    } else {
        profiles.getOrNull(selectedTab - 1)
    }
    val pageAccent = activeProfile?.let {
        DynamicPaletteExtractor.parseColorSafe(it.accentHex, Color(0xFF38BDF8))
    } ?: Color(0xFF38BDF8)

    val allSummaries: List<ChildProfileStatsSummary> = remember(profiles, uiState.childActivityLedger) {
        profiles.mapIndexed { idx, profile ->
            ChildActivityStatsStore.buildProfileStatsSummary(
                ledger = uiState.childActivityLedger,
                profileIndex = idx,
                dailyLimitMinutes = profile.playtimeLimitMinutes
            )
        }
    }

    val registry = remember { SettingsDetailFocusRegistry() }
    val focusScope = remember(
        registry,
        isControllerMode,
        coord.settingsDetailFocused,
        coord.focusedSettingsItemIndex,
        isActivePane,
        modalOverlayActive
    ) {
        DetailFocusScope(
            registry = registry,
            isControllerMode = isControllerMode,
            settingsDetailFocused = isActivePane && coord.settingsDetailFocused && !modalOverlayActive,
            focusedItemIndex = coord.focusedSettingsItemIndex
        )
    }

    val stepTabClamped: (Int) -> Unit = { delta ->
        val moved = actions.onStepKidsStatsTabClamped(delta)
        if (!moved) {
            ControllerFeedback.dispatchBoundaryBump(
                view = view,
                hapticsEnabled = uiState.settings.hapticFeedbackEnabled,
                audioTickEnabled = uiState.settings.uiSoundVolume > 0.005f
            )
        }
    }

    var handledJumpNonce by remember { mutableIntStateOf(coord.settingsJumpNonce) }
    LaunchedEffect(coord.settingsJumpNonce) {
        if (coord.settingsJumpNonce > handledJumpNonce) {
            handledJumpNonce = coord.settingsJumpNonce
            if (isActivePane && !modalOverlayActive) {
                stepTabClamped(coord.settingsJumpDelta)
            }
        }
    }

    DisposableEffect(isActivePane) {
        if (isActivePane) {
            actions.onUpdateSettingsGridPositions(null)
        }
        onDispose {
            if (isActivePane) {
                actions.onUpdateSettingsGridPositions(null)
            }
        }
    }

    val scrollState = rememberScrollState()
    LaunchedEffect(selectedTab) {
        scrollState.scrollTo(0)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .neonAmbientBackdrop(pageAccent)
            .testTag("kids_stats_fullscreen_page")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = UiTokens.SettingsListHorizontalPadding, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Optional inline fallback tab strip when hosted outside the unified Settings header
            if (showInlineTabBar) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    KidsStatsHeaderTabStrip(
                        uiState = uiState,
                        actions = actions,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }

            // ── Scrollable Stats Dashboard Body ──
            ConsoleScrollIndicatorsBox(
                scrollState = scrollState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Action 0: Export to Excel (.xlsx)
                    val fExportExcel = focusScope.item(
                        key = "kids_stats_export_excel",
                        order = 10,
                        meta = FocusedSettingsItemMeta(
                            key = "kids_stats_export_excel",
                            title = "Export Kids Stats to Excel (.xlsx)",
                            description = "Saves a native multi-sheet Excel workbook with Family Summary plus dedicated tabs for Child 1, Child 2, and Child 3.",
                            currentValue = "${profiles.size + 1} Excel Tabs",
                            kind = SettingsControlKind.ACTION,
                            confirmLabel = "Export .xlsx"
                        )
                    ) { actions.onExportKidsStatsExcel() }

                    ConsoleActionRow(
                        title = "Export to Excel Sheet (.xlsx)",
                        subtitle = "Creates a multi-tab spreadsheet (Family Summary + ${profiles.joinToString(", ") { it.name }})",
                        valueBadge = "Native .xlsx",
                        icon = Icons.Rounded.FileDownload,
                        isFocused = fExportExcel,
                        accent = InfinityColors.EnabledGreen,
                        actionBadgeLabel = "${glyphs.confirm} Export",
                        onClick = {
                            actions.onTouchInput()
                            actions.onExportKidsStatsExcel()
                        },
                        modifier = Modifier.testTag("kids_stats_export_excel_btn")
                    )

                    if (selectedTab == 0) {
                        FamilySummaryTabContent(
                            profiles = profiles,
                            summaries = allSummaries,
                            uiState = uiState,
                            focusScope = focusScope,
                            onSelectChildTab = { tabIdx ->
                                actions.onSelectKidsStatsTab(tabIdx)
                            },
                            onTouchInput = actions.onTouchInput
                        )
                    } else {
                        val profileIndex = (selectedTab - 1).coerceIn(0, profiles.lastIndex.coerceAtLeast(0))
                        val childProfile = profiles.getOrElse(profileIndex) {
                            ChildProfileConfig(index = profileIndex, name = "Child ${profileIndex + 1}")
                        }
                        val childSummary = allSummaries.getOrElse(profileIndex) {
                            ChildActivityStatsStore.buildProfileStatsSummary(
                                ledger = uiState.childActivityLedger,
                                profileIndex = profileIndex,
                                dailyLimitMinutes = childProfile.playtimeLimitMinutes
                            )
                        }
                        ChildProfileStatsDashboard(
                            profileIndex = profileIndex,
                            profile = childProfile,
                            summary = childSummary,
                            accent = pageAccent,
                            glyphs = glyphs,
                            focusScope = focusScope,
                            baseOrder = 100,
                            onTouchInput = actions.onTouchInput,
                            onRequestResetStats = {
                                onRequestConfirm(
                                    SettingsConfirmRequest(
                                        title = "Reset ${childProfile.name}'s Kids Stats",
                                        message = "Clear all recorded Kids Stats, 7-day playtime bars, and recent session history for ${childProfile.name}? Your Parent backlog and game stats will not be touched.",
                                        confirmLabel = "Reset Kids Stats",
                                        isDestructive = true,
                                        onConfirm = { actions.onResetChildProfileStats(profileIndex) }
                                    )
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    BindSettingsFocusEffects(
        paneKey = Pair("kids_stats_page", selectedTab),
        registry = registry,
        uiState = uiState,
        actions = actions,
        isActivePane = isActivePane,
        modalOverlayActive = modalOverlayActive
    )
}

@Composable
private fun FamilySummaryTabContent(
    profiles: List<ChildProfileConfig>,
    summaries: List<ChildProfileStatsSummary>,
    uiState: InfinityUiState,
    focusScope: DetailFocusScope,
    onSelectChildTab: (Int) -> Unit,
    onTouchInput: () -> Unit
) {
    FamilyKidsOverviewCard(
        profiles = profiles,
        ledger = uiState.childActivityLedger
    )

    ConsoleSettingsSectionHeader(
        title = "Child Profiles Breakdown",
        subtitle = "Select any child to inspect their 7-day chart, top consoles, and session log",
        accent = Color(0xFF38BDF8)
    )

    profiles.forEachIndexed { idx, child ->
        val sum = summaries.getOrNull(idx)
        val childAccent = DynamicPaletteExtractor.parseColorSafe(child.accentHex, Color(0xFF38BDF8))
        val todayText = ChildActivityStatsStore.formatChildDuration(sum?.todayPlayedSeconds ?: 0L)
        val weekText = ChildActivityStatsStore.formatChildDuration(sum?.weekTotalSeconds ?: 0L)
        val allTimeText = ChildActivityStatsStore.formatChildDuration(sum?.allTimeSeconds ?: 0L)
        val topGameText = sum?.topGames?.firstOrNull()?.title ?: "No games played yet"
        val fChildCard = focusScope.item(
            key = "kids_stats_family_child_$idx",
            order = 30 + idx * 10,
            meta = FocusedSettingsItemMeta(
                key = "kids_stats_family_child_$idx",
                title = "${child.name} Stats",
                description = "Today: $todayText • This week: $weekText • All-time: $allTimeText • Favorite: $topGameText",
                currentValue = "$weekText / 7d",
                kind = SettingsControlKind.ACTION,
                confirmLabel = "View Child"
            )
        ) { onSelectChildTab(idx + 1) }

        ConsoleFocusRowShell(
            isFocused = fChildCard,
            accent = childAccent,
            onClick = {
                onTouchInput()
                onSelectChildTab(idx + 1)
            },
            modifier = Modifier.testTag("kids_stats_family_child_card_$idx")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                InfinityIconBadge(
                    icon = childProfileIconVector(child.resolvedIcon),
                    accent = childAccent,
                    size = 38.dp,
                    iconSize = 20.dp,
                    cornerRadius = 11.dp
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = child.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary
                    )
                    Text(
                        text = "Favorite: $topGameText • ${sum?.allTimeSessions ?: 0} sessions",
                        style = MaterialTheme.typography.bodySmall,
                        color = InfinityColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InfinityPillBadge(text = "Today $todayText", accent = childAccent, compact = true)
                    InfinityPillBadge(text = "7d $weekText", accent = Color(0xFFA855F7), compact = true)
                    InfinityPillBadge(text = "All $allTimeText", accent = Color(0xFF10B981), compact = true)
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = if (fChildCard) childAccent else InfinityColors.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }

    // Combined Family Top Played Games
    val familyTopGames = remember(summaries) {
        val map = LinkedHashMap<String, FamilyRankedGame>()
        summaries.forEach { sum ->
            sum.topGames.forEach { g ->
                val key = "${g.platformId}::${g.title.lowercase(Locale.US)}"
                val prev = map[key]
                map[key] = if (prev == null) {
                    FamilyRankedGame(g.title, g.platformName, g.totalSeconds, g.launchCount)
                } else {
                    prev.copy(
                        totalSeconds = prev.totalSeconds + g.totalSeconds,
                        launches = prev.launches + g.launchCount
                    )
                }
            }
        }
        map.values
            .sortedWith(compareByDescending<FamilyRankedGame> { it.totalSeconds }.thenByDescending { it.launches })
            .take(10)
    }

    InfinityCard(
        accent = Color(0xFF38BDF8),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .focusProperties { canFocus = false }
            .testTag("kids_stats_family_top_games_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SportsEsports,
                    contentDescription = null,
                    tint = Color(0xFF38BDF8),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Family Top Played Games",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary
                )
            }

            if (familyTopGames.isEmpty()) {
                Text(
                    text = "No Child Mode play sessions recorded yet. Once Child 1, 2, or 3 launches approved games, their combined family favorites appear here and export cleanly to Excel.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InfinityColors.TextSecondary
                )
            } else {
                familyTopGames.forEachIndexed { idx, g ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            InfinityPillBadge(
                                text = "#${idx + 1}",
                                accent = Color(0xFF38BDF8),
                                compact = true
                            )
                            Text(
                                text = g.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            InfinityPillBadge(
                                text = g.platformName,
                                accent = InfinityColors.TextSecondary,
                                compact = true
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${ChildActivityStatsStore.formatChildDuration(g.totalSeconds)} • ${g.launches}x",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = InfinityMonoFont,
                            color = Color(0xFF38BDF8)
                        )
                    }
                }
            }
        }
    }
}
