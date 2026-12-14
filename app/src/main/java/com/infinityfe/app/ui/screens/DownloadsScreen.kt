package com.infinityfe.app.ui.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.infinityfe.app.display.DownloadsFilterTab
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.downloads.DownloadStatus
import com.infinityfe.app.downloads.DownloadUiEntry
import com.infinityfe.app.scraper.ScrapeItemStatus
import com.infinityfe.app.scraper.ScrapeJobItem
import androidx.compose.ui.graphics.vector.ImageVector
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.ConsoleOsPill
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.InfinityIconBadge
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.components.LazyLayoutKeys
import com.infinityfe.app.ui.components.ShoulderBumperStepCap
import com.infinityfe.app.ui.components.formatBytes
import com.infinityfe.app.ui.components.formatDurationTimer
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.theme.neonAmbientBackdrop
import com.infinityfe.app.ui.theme.smartCenterScrollToItem
import com.infinityfe.app.ui.viewmodel.InfinityUiState

@Composable
fun DownloadsNavigatorPane(
    uiState: InfinityUiState,
    onSelectTab: (DownloadsFilterTab) -> Unit,
    onSelectDownload: (Long) -> Unit,
    onCancelDownload: (Long) -> Unit,
    onRetryDownload: (Long) -> Unit,
    onDeleteDownload: (Long) -> Unit,
    onClearFinishedDownloads: () -> Unit,
    onLaunchLocalGame: (Long) -> Unit,
    onTriggerBatchScrape: (onlyMissing: Boolean) -> Unit,
    onCancelBatchScrape: () -> Unit,
    onClearScrapeHistory: () -> Unit,
    modifier: Modifier = Modifier,
    onPauseDownload: (Long) -> Unit = {},
    onResumeDownload: (Long) -> Unit = onRetryDownload,
    onSelectScrapeItem: (Long) -> Unit = {},
    onRemoveScrapeItem: (Long) -> Unit = {},
    onOpenPageActions: () -> Unit = {}
) {
    val accent = LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current
    val activeTab = uiState.coordinator.selectedDownloadTab
    val downloads = uiState.downloads
    val scrape = uiState.scrapeProgress
    val isControllerMode = uiState.coordinator.inputMode == InputMode.CONTROLLER
    val actionFocusIdx = uiState.coordinator.downloadsActionFocusIndex

    val showDownloads = activeTab == DownloadsFilterTab.ALL || activeTab == DownloadsFilterTab.ROM_DOWNLOADS
    val showScraping = activeTab == DownloadsFilterTab.ALL || activeTab == DownloadsFilterTab.MEDIA_SCRAPING

    val hasFinished = remember(downloads, scrape.items) {
        downloads.any {
            it.statusEnum == DownloadStatus.COMPLETED ||
                it.statusEnum == DownloadStatus.FAILED ||
                it.statusEnum == DownloadStatus.CANCELLED
        } || scrape.items.isNotEmpty()
    }
    val quickActions = remember(scrape.isScraping, hasFinished) {
        visibleDownloadsQuickActions(isScraping = scrape.isScraping, hasFinished = hasFinished)
    }
    val activeDownload = remember(downloads) {
        downloads.firstOrNull { it.statusEnum == DownloadStatus.DOWNLOADING }
            ?: downloads.firstOrNull { it.statusEnum == DownloadStatus.QUEUED }
    }
    val queuedCount = remember(downloads) {
        downloads.count { it.statusEnum == DownloadStatus.DOWNLOADING || it.statusEnum == DownloadStatus.QUEUED }
    }
    val destinationLabel = remember(uiState.settings.effectiveRommDownloadSlot, uiState.settings.hasSecondaryRomRoot) {
        if (uiState.settings.effectiveRommDownloadSlot == 2 && uiState.settings.hasSecondaryRomRoot) {
            "Saving to Folder 2"
        } else {
            "Saving to Folder 1"
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        // Slim Filter Tabs + [Select] Actions Shortcut Pill (preserving top-right HUD clearance)
        val downloadTabs = DownloadsFilterTab.entries
        val activeTabIdx = downloadTabs.indexOf(activeTab).coerceAtLeast(0)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 144.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                com.infinityfe.app.ui.components.HudGlowingInfinityMark(
                    accent = accent
                )
                ShoulderBumperStepCap(
                    isLeft = true,
                    canStep = activeTabIdx > 0,
                    accent = accent,
                    glyphStyle = uiState.settings.buttonGlyphStyle,
                    onStep = {
                        if (activeTabIdx > 0) {
                            onSelectTab(downloadTabs[activeTabIdx - 1])
                        }
                    },
                    testTag = "downloads_tab_lb"
                )
                downloadTabs.forEach { tab ->
                    ConsoleOsPill(
                        label = tab.label,
                        selected = activeTab == tab,
                        accent = accent,
                        onClick = { onSelectTab(tab) }
                    )
                }
                ShoulderBumperStepCap(
                    isLeft = false,
                    canStep = activeTabIdx < downloadTabs.lastIndex,
                    accent = accent,
                    glyphStyle = uiState.settings.buttonGlyphStyle,
                    onStep = {
                        if (activeTabIdx < downloadTabs.lastIndex) {
                            onSelectTab(downloadTabs[activeTabIdx + 1])
                        }
                    },
                    testTag = "downloads_tab_rb"
                )
            }
        }

        // Always-Visible Quick Action Bar (both controller and touch)
        DownloadsQuickActionBar(
            actions = quickActions,
            focusedActionIndex = if (isControllerMode) actionFocusIdx else null,
            isScraping = scrape.isScraping,
            canScrape = uiState.allGamesCount > 0,
            destinationLabel = destinationLabel,
            accent = accent,
            onInvokeAction = { action ->
                when (action) {
                    DownloadsQuickAction.FIND_MISSING_ART -> onTriggerBatchScrape(true)
                    DownloadsQuickAction.REFRESH_ALL_ART -> onTriggerBatchScrape(false)
                    DownloadsQuickAction.STOP_ART_SEARCH -> onCancelBatchScrape()
                    DownloadsQuickAction.CLEAR_FINISHED -> {
                        onClearFinishedDownloads()
                        onClearScrapeHistory()
                    }
                }
            }
        )

        // Split Active Transfer Hero Card on top (ROM Download + Artwork Scrape)
        val showHeroDownload = showDownloads && activeDownload != null
        val showHeroScrape = showScraping && scrape.isScraping
        if (showHeroDownload || showHeroScrape) {
            DownloadsActiveHeroSection(
                activeDownload = if (showHeroDownload) activeDownload else null,
                queuedCount = queuedCount,
                scrape = if (showHeroScrape) scrape else scrape.copy(isScraping = false),
                authHeader = uiState.rommState.authHeader,
                accent = accent
            )
        }

        val hasAnyContent = (showDownloads && downloads.isNotEmpty()) ||
            (showScraping && (scrape.isScraping || scrape.items.isNotEmpty() || !scrape.lastMessage.isNullOrBlank()))

        AnimatedContent(
            targetState = activeTab to hasAnyContent,
            transitionSpec = {
                if (initialState.first != targetState.first) {
                    ConsoleMotion.directionalPageTransition(
                        forward = targetState.first.ordinal >= initialState.first.ordinal
                    )
                } else {
                    ConsoleMotion.crossfadeTransition()
                }
            },
            modifier = Modifier.weight(1f).fillMaxWidth(),
            label = "downloadsTabContent"
        ) { (tabState, anyContent) ->
            val tabShowDownloads = tabState == DownloadsFilterTab.ALL || tabState == DownloadsFilterTab.ROM_DOWNLOADS
            val tabShowScraping = tabState == DownloadsFilterTab.ALL || tabState == DownloadsFilterTab.MEDIA_SCRAPING

            val deduplicatedDownloads = remember(downloads) { downloads.distinctBy { it.entity.id } }
            val deduplicatedScrape = remember(scrape.items) { scrape.items.distinctBy { it.gameId } }
            val selectedScrapeId = uiState.coordinator.selectedScrapeGameId
            val selectedDlId = if (selectedScrapeId == null) {
                uiState.coordinator.selectedDownloadId ?: deduplicatedDownloads.firstOrNull()?.entity?.id
            } else {
                null
            }
            val effectiveSelectedScrapeId = selectedScrapeId ?: if (!tabShowDownloads || deduplicatedDownloads.isEmpty()) {
                deduplicatedScrape.firstOrNull()?.gameId
            } else null

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useDualColumnHub = tabState == DownloadsFilterTab.ALL && maxWidth >= 560.dp

                if (useDualColumnHub) {
                    val dlListState = rememberLazyListState()
                    val scrapeListState = rememberLazyListState()
                    LaunchedEffect(selectedDlId, deduplicatedDownloads.size) {
                        if (selectedDlId != null) {
                            val idx = deduplicatedDownloads.indexOfFirst { it.entity.id == selectedDlId }
                            if (idx >= 0) dlListState.smartCenterScrollToItem(idx)
                        }
                    }
                    LaunchedEffect(effectiveSelectedScrapeId, deduplicatedScrape.size) {
                        if (effectiveSelectedScrapeId != null) {
                            val idx = deduplicatedScrape.indexOfFirst { it.gameId == effectiveSelectedScrapeId }
                            if (idx >= 0) scrapeListState.smartCenterScrollToItem(idx)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Left Column: ROM Transfers Queue & History
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Downloading,
                                        contentDescription = null,
                                        tint = InfinityColors.TextPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "ROM Transfers",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = InfinityColors.TextPrimary
                                    )
                                }
                                InfinityPillBadge(
                                    text = if (deduplicatedDownloads.isEmpty()) "Idle" else "${deduplicatedDownloads.size} items",
                                    accent = if (queuedCount > 0) accent else InfinityColors.TextSecondary,
                                    filled = queuedCount > 0,
                                    compact = true
                                )
                            }

                            if (deduplicatedDownloads.isEmpty()) {
                                DownloadsIllustratedIdleCard(
                                    icon = Icons.Rounded.Downloading,
                                    title = "No active ROM downloads",
                                    subtitle = "Queue games from your RomM server — background downloads continue while you play.",
                                    accent = accent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                )
                            } else {
                                LazyColumn(
                                    state = dlListState,
                                    contentPadding = PaddingValues(top = 2.dp, bottom = 20.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                ) {
                                    items(
                                        items = deduplicatedDownloads,
                                        key = { LazyLayoutKeys.downloadItem(it.entity.id) },
                                        contentType = { "download_item" }
                                    ) { entry ->
                                        DownloadRowCard(
                                            entry = entry,
                                            authHeader = uiState.rommState.authHeader,
                                            isSelected = entry.entity.id == selectedDlId && actionFocusIdx == null,
                                            isControllerMode = isControllerMode,
                                            buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                                            onSelect = { onSelectDownload(entry.entity.id) },
                                            onPause = { onPauseDownload(entry.entity.id) },
                                            onResume = { onResumeDownload(entry.entity.id) },
                                            onCancel = { onCancelDownload(entry.entity.id) },
                                            onRetry = { onRetryDownload(entry.entity.id) },
                                            onDelete = { onDeleteDownload(entry.entity.id) },
                                            onPlayLocal = { entry.entity.localGameId?.let(onLaunchLocalGame) }
                                        )
                                    }
                                }
                            }
                        }

                        // Right Column: Artwork & Metadata Scraper Hub
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = InfinityColors.TextPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Cover Art Scraper",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = InfinityColors.TextPrimary
                                    )
                                }
                                InfinityPillBadge(
                                    text = when {
                                        scrape.isScraping -> "${scrape.completed}/${scrape.total}"
                                        deduplicatedScrape.isNotEmpty() -> "${deduplicatedScrape.size} items"
                                        else -> "Idle"
                                    },
                                    accent = if (scrape.isScraping) accent else InfinityColors.TextSecondary,
                                    filled = scrape.isScraping,
                                    compact = true
                                )
                            }

                            if (scrape.isScraping || !scrape.lastMessage.isNullOrBlank()) {
                                InfinityCard(
                                    isHighlighted = scrape.isScraping,
                                    accent = secondaryAccent,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (scrape.isScraping) {
                                            val total = scrape.total.coerceAtLeast(1)
                                            ThinGlowingProgressBar(
                                                fraction = scrape.completed.toFloat() / total.toFloat(),
                                                startColor = InfinityColors.DownloadsPrimary,
                                                endColor = InfinityColors.DownloadsSecondary,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            Text(
                                                text = "Finding art ${scrape.completed}/${scrape.total} (${scrape.succeeded} updated): ${scrape.currentTitle}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = accent,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        } else if (!scrape.lastMessage.isNullOrBlank()) {
                                            Text(
                                                text = scrape.lastMessage,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = InfinityColors.Success,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            if (deduplicatedScrape.isEmpty() && !scrape.isScraping) {
                                DownloadsIllustratedIdleCard(
                                    icon = Icons.Rounded.AutoAwesome,
                                    title = "Cover art scraper is ready",
                                    subtitle = "Select Find Missing Art above to pull box art from Local files, RomM, ScreenScraper, SteamGridDB, or Libretro.",
                                    accent = secondaryAccent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                )
                            } else {
                                LazyColumn(
                                    state = scrapeListState,
                                    contentPadding = PaddingValues(top = 2.dp, bottom = 20.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                ) {
                                    items(
                                        items = deduplicatedScrape,
                                        key = { LazyLayoutKeys.scrapeItem(it.gameId) },
                                        contentType = { "scrape_item" }
                                    ) { item ->
                                        ScrapeItemCard(
                                            item = item,
                                            isSelected = item.gameId == effectiveSelectedScrapeId && actionFocusIdx == null,
                                            isScrapingActive = scrape.isScraping,
                                            buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                                            onSelect = { onSelectScrapeItem(item.gameId) },
                                            onStop = onCancelBatchScrape,
                                            onRemove = { onRemoveScrapeItem(item.gameId) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else if (!anyContent) {
                    val isScrapingTab = tabState == DownloadsFilterTab.MEDIA_SCRAPING
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        DownloadsIllustratedIdleCard(
                            icon = if (isScrapingTab) Icons.Rounded.AutoAwesome else Icons.Rounded.Downloading,
                            title = if (isScrapingTab) "Cover art scraper is ready" else "Nothing downloading right now",
                            subtitle = if (isScrapingTab) {
                                "Use Find Missing Art above to fetch retail box art and game descriptions automatically."
                            } else {
                                "Download games from the RomM tab or search for missing box art above."
                            },
                            accent = if (isScrapingTab) secondaryAccent else accent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 520.dp)
                        )
                    }
                } else {
                    val listState = rememberLazyListState()
                    LaunchedEffect(selectedDlId, effectiveSelectedScrapeId, deduplicatedDownloads.size, deduplicatedScrape.size) {
                        if (tabShowDownloads && selectedDlId != null) {
                            val idx = deduplicatedDownloads.indexOfFirst { it.entity.id == selectedDlId }
                            if (idx >= 0) listState.smartCenterScrollToItem(idx + 1)
                        } else if (tabShowScraping && effectiveSelectedScrapeId != null) {
                            val dlOffset = if (tabShowDownloads && deduplicatedDownloads.isNotEmpty()) deduplicatedDownloads.size + 1 else 0
                            val sIdx = deduplicatedScrape.indexOfFirst { it.gameId == effectiveSelectedScrapeId }
                            if (sIdx >= 0) listState.smartCenterScrollToItem(dlOffset + sIdx + 1)
                        }
                    }
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(top = 4.dp, bottom = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (tabShowDownloads && deduplicatedDownloads.isNotEmpty()) {
                            item(key = LazyLayoutKeys.DOWNLOADS_HEADER_KEY) {
                                Text(
                                    text = "Queue & History (${deduplicatedDownloads.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InfinityColors.TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            items(
                                items = deduplicatedDownloads,
                                key = { LazyLayoutKeys.downloadItem(it.entity.id) },
                                contentType = { "download_item" }
                            ) { entry ->
                                DownloadRowCard(
                                    entry = entry,
                                    authHeader = uiState.rommState.authHeader,
                                    isSelected = entry.entity.id == selectedDlId && actionFocusIdx == null,
                                    isControllerMode = isControllerMode,
                                    buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                                    onSelect = { onSelectDownload(entry.entity.id) },
                                    onPause = { onPauseDownload(entry.entity.id) },
                                    onResume = { onResumeDownload(entry.entity.id) },
                                    onCancel = { onCancelDownload(entry.entity.id) },
                                    onRetry = { onRetryDownload(entry.entity.id) },
                                    onDelete = { onDeleteDownload(entry.entity.id) },
                                    onPlayLocal = { entry.entity.localGameId?.let(onLaunchLocalGame) }
                                )
                            }
                        }

                        if (tabShowScraping && (scrape.isScraping || deduplicatedScrape.isNotEmpty() || !scrape.lastMessage.isNullOrBlank())) {
                            item(key = LazyLayoutKeys.SCRAPE_HEADER_KEY) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                                    Text(
                                        text = "Artwork Search",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = InfinityColors.TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    InfinityCard(
                                        isHighlighted = scrape.isScraping,
                                        accent = accent,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (scrape.isScraping) {
                                                val total = scrape.total.coerceAtLeast(1)
                                                ThinGlowingProgressBar(
                                                    fraction = scrape.completed.toFloat() / total.toFloat(),
                                                    startColor = InfinityColors.DownloadsPrimary,
                                                    endColor = InfinityColors.DownloadsSecondary,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                                Text(
                                                    text = "Finding art ${scrape.completed}/${scrape.total} (${scrape.succeeded} updated): ${scrape.currentTitle}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = accent
                                                )
                                            } else if (!scrape.lastMessage.isNullOrBlank()) {
                                                Text(
                                                    text = scrape.lastMessage,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = InfinityColors.Success
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            items(
                                items = deduplicatedScrape,
                                key = { LazyLayoutKeys.scrapeItem(it.gameId) },
                                contentType = { "scrape_item" }
                            ) { item ->
                                ScrapeItemCard(
                                    item = item,
                                    isSelected = item.gameId == effectiveSelectedScrapeId && actionFocusIdx == null,
                                    isScrapingActive = scrape.isScraping,
                                    buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                                    onSelect = { onSelectScrapeItem(item.gameId) },
                                    onStop = onCancelBatchScrape,
                                    onRemove = { onRemoveScrapeItem(item.gameId) }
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
private fun DownloadsIllustratedIdleCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    InfinityCard(
        isHighlighted = false,
        accent = accent,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                InfinityIconBadge(
                    icon = icon,
                    accent = InfinityColors.TextPrimary,
                    size = 44.dp,
                    iconSize = 22.dp,
                    cornerRadius = 10.dp
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = InfinityColors.TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun DownloadsTopShowcasePane(
    uiState: InfinityUiState,
    onCancelDownload: (Long) -> Unit,
    onRetryDownload: (Long) -> Unit,
    onLaunchLocalGame: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val downloads = uiState.downloads
    val scrape = uiState.scrapeProgress
    val isControllerMode = uiState.coordinator.inputMode == InputMode.CONTROLLER

    val activeCount = remember(downloads) {
        downloads.count { it.statusEnum == DownloadStatus.QUEUED || it.statusEnum == DownloadStatus.DOWNLOADING }
    }
    val completedCount = remember(downloads) {
        downloads.count { it.statusEnum == DownloadStatus.COMPLETED }
    }
    val combinedSpeed = remember(downloads) {
        downloads
            .filter { it.statusEnum == DownloadStatus.DOWNLOADING }
            .sumOf { it.liveProgress?.bytesPerSecond ?: 0L }
    }

    val selectedDownload = remember(downloads, uiState.coordinator.selectedDownloadId) {
        downloads.firstOrNull { it.entity.id == uiState.coordinator.selectedDownloadId }
            ?: downloads.firstOrNull()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 18.dp, end = 18.dp, top = 28.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (activeCount > 0 || uiState.isBackgroundDownloadActive || scrape.isScraping) {
            InfinityCard(
                isHighlighted = true,
                accent = accent,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Downloading, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Downloading in background — keeps going even while playing or asleep",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Live Telemetry Tiles
        val secondary = LocalSecondaryAccentColor.current
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DownloadStatCard("Downloading", "$activeCount", accent, Modifier.weight(1f))
            DownloadStatCard("Speed", if (combinedSpeed > 0L) "${formatBytes(combinedSpeed)}/s" else "Idle", secondary, Modifier.weight(1f))
            DownloadStatCard("Completed", "$completedCount", InfinityColors.Success, Modifier.weight(1f))
            DownloadStatCard(
                label = "Artwork",
                value = if (scrape.isScraping) "${scrape.completed}/${scrape.total}" else "Ready",
                color = if (scrape.isScraping) InfinityColors.TrophyGold else secondary,
                modifier = Modifier.weight(1f)
            )
        }

        // Destination Info Card
        val resolvedDest = remember(
            uiState.settings.romRootPath,
            uiState.settings.romRootTreeUri,
            uiState.settings.secondaryRomRootPath,
            uiState.settings.secondaryRomRootTreeUri,
            uiState.settings.rommDownloadTargetSlot
        ) {
            com.infinityfe.app.downloads.resolveRommDownloadRoot(uiState.settings)
        }
        InfinityCard(
            accent = accent,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (uiState.settings.effectiveRommDownloadSlot == 2) {
                        "Where Downloaded Games Are Saved (Folder 2)"
                    } else {
                        "Where Downloaded Games Are Saved (Folder 1)"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = InfinityColors.TextMuted
                )
                Text(
                    text = resolvedDest.first
                        ?: resolvedDest.second
                        ?: "App Storage (sorted into console folders)",
                    style = MaterialTheme.typography.bodyLarge,
                    color = InfinityColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Selected Download Inspector
        AnimatedContent(
            targetState = selectedDownload?.entity?.id,
            transitionSpec = { ConsoleMotion.crossfadeTransition() },
            label = "dlInspector"
        ) { targetId ->
            val currentDl = downloads.firstOrNull { it.entity.id == targetId }
            if (currentDl != null) {
                val e = currentDl.entity
                val st = currentDl.statusEnum
                val context = LocalContext.current

                InfinityCard(
                    isHighlighted = true,
                    accent = accent,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val coverReq = remember(e.coverUrl, uiState.rommState.authHeader) {
                                rommImageRequest(context, e.coverUrl, uiState.rommState.authHeader, 160, 160)
                            }
                            if (coverReq != null) {
                                AsyncImage(
                                    model = coverReq,
                                    contentDescription = e.title,
                                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(10.dp))
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(e.platformName, style = MaterialTheme.typography.labelMedium, color = accent, fontWeight = FontWeight.Bold)
                                Text(e.title, style = MaterialTheme.typography.headlineSmall, color = InfinityColors.TextPrimary)
                                Text(e.fileName, style = MaterialTheme.typography.labelSmall, color = InfinityColors.TextSecondary)
                            }
                            DownloadStatusBadge(st)
                        }

                        if (st == DownloadStatus.DOWNLOADING || st == DownloadStatus.QUEUED) {
                            LinearProgressIndicator(
                                progress = { currentDl.fraction },
                                color = accent,
                                trackColor = InfinityColors.TrackGraphite,
                                modifier = Modifier.fillMaxWidth()
                            )
                            val speed = currentDl.liveProgress?.bytesPerSecond?.let { "${formatBytes(it)}/s" }.orEmpty()
                            val eta = currentDl.liveProgress?.etaSeconds?.let { "ETA ${formatDurationTimer(it)}" }.orEmpty()
                            Text(
                                text = "${formatBytes(currentDl.effectiveDownloaded)} / ${formatBytes(currentDl.effectiveTotal)} • $speed $eta",
                                style = MaterialTheme.typography.bodyMedium,
                                color = accent
                            )
                        }

                        if (e.destinationPath.isNotBlank()) {
                            Text("Saved to: ${e.destinationPath}", style = MaterialTheme.typography.labelSmall, color = InfinityColors.TextMuted)
                        }
                        if (!e.errorMessage.isNullOrBlank()) {
                            Text(e.errorMessage, style = MaterialTheme.typography.bodyMedium, color = InfinityColors.Danger)
                        }

                        if (!isControllerMode) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (st == DownloadStatus.QUEUED || st == DownloadStatus.DOWNLOADING) {
                                    ConsoleOsActionButton(
                                        label = "Cancel",
                                        leadingIcon = Icons.Rounded.Cancel,
                                        accent = InfinityColors.Danger,
                                        primary = false,
                                        compact = true,
                                        onClick = { onCancelDownload(e.id) }
                                    )
                                }
                                if (st == DownloadStatus.FAILED || st == DownloadStatus.CANCELLED) {
                                    ConsoleOsActionButton(
                                        label = "Retry",
                                        leadingIcon = Icons.Rounded.Refresh,
                                        accent = accent,
                                        primary = true,
                                        compact = true,
                                        onClick = { onRetryDownload(e.id) }
                                    )
                                }
                                if (st == DownloadStatus.COMPLETED && e.localGameId != null) {
                                    ConsoleOsActionButton(
                                        label = "Launch Game",
                                        leadingIcon = Icons.Rounded.PlayArrow,
                                        accent = accent,
                                        primary = true,
                                        compact = true,
                                        onClick = { onLaunchLocalGame(e.localGameId) }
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
private fun DownloadRowCard(
    entry: DownloadUiEntry,
    authHeader: String?,
    isSelected: Boolean,
    isControllerMode: Boolean,
    buttonGlyphStyle: com.infinityfe.app.data.prefs.ButtonGlyphStyle,
    onSelect: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onDelete: () -> Unit,
    onPlayLocal: () -> Unit
) {
    val accent = LocalAccentColor.current
    val e = entry.entity
    val st = entry.statusEnum
    val context = LocalContext.current
    val glyphs = com.infinityfe.app.ui.input.buttonGlyphsFor(buttonGlyphStyle)
    InfinityCard(
        isFocused = isSelected,
        accent = if (st == DownloadStatus.PAUSED) InfinityColors.Warning else accent,
        shape = RoundedCornerShape(12.dp),
        focusedScale = 1.015f,
        onClick = onSelect,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val coverReq = remember(e.coverUrl, authHeader) {
                    rommImageRequest(context, e.coverUrl, authHeader, 120, 120)
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(InfinityColors.SurfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    if (coverReq != null) {
                        AsyncImage(model = coverReq, contentDescription = e.title, modifier = Modifier.fillMaxSize())
                    } else {
                        Icon(Icons.Rounded.Downloading, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = e.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = InfinityColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        DownloadStatusBadge(st)
                    }
                    val savedHint = if (e.downloadedBytes > 0L) " • Resume (${formatBytes(e.downloadedBytes)} saved)" else ""
                    val info = when (st) {
                        DownloadStatus.DOWNLOADING -> {
                            val speed = entry.liveProgress?.bytesPerSecond?.let { "${formatBytes(it)}/s" }.orEmpty()
                            "${e.platformName} • ${formatBytes(entry.effectiveDownloaded)} / ${formatBytes(entry.effectiveTotal)} $speed"
                        }
                        DownloadStatus.PAUSED -> "${e.platformName} • Paused (${formatBytes(entry.effectiveDownloaded)} / ${formatBytes(entry.effectiveTotal)})"
                        DownloadStatus.FAILED -> "${e.errorMessage ?: "Download failed"}$savedHint"
                        DownloadStatus.CANCELLED -> "${e.platformName} • Stopped$savedHint"
                        else -> "${e.platformName} • ${formatBytes(entry.effectiveTotal)}"
                    }
                    Text(info, style = MaterialTheme.typography.labelSmall, color = InfinityColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                // Inline focused / hover action controls (always shown when focused or in touch mode)
                if (isSelected || !isControllerMode) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        when (st) {
                            DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING -> {
                                DownloadInlineActionChip(
                                    label = "Pause",
                                    glyphHint = if (isSelected) glyphs.confirm else null,
                                    icon = Icons.Rounded.Pause,
                                    accent = InfinityColors.Warning,
                                    onClick = onPause
                                )
                                DownloadInlineActionChip(
                                    label = "Stop",
                                    glyphHint = if (isSelected) glyphs.favorite else null,
                                    icon = Icons.Rounded.Stop,
                                    accent = InfinityColors.Danger,
                                    onClick = onCancel
                                )
                                DownloadInlineActionChip(
                                    label = "Delete",
                                    glyphHint = if (isSelected) "Sel" else null,
                                    icon = Icons.Rounded.Delete,
                                    accent = InfinityColors.TextSecondary,
                                    onClick = onDelete
                                )
                            }
                            DownloadStatus.PAUSED -> {
                                DownloadInlineActionChip(
                                    label = "Resume",
                                    glyphHint = if (isSelected) glyphs.confirm else null,
                                    icon = Icons.Rounded.PlayArrow,
                                    accent = accent,
                                    onClick = onResume
                                )
                                DownloadInlineActionChip(
                                    label = "Stop",
                                    glyphHint = if (isSelected) glyphs.favorite else null,
                                    icon = Icons.Rounded.Stop,
                                    accent = InfinityColors.Danger,
                                    onClick = onCancel
                                )
                                DownloadInlineActionChip(
                                    label = "Delete",
                                    glyphHint = if (isSelected) "Sel" else null,
                                    icon = Icons.Rounded.Delete,
                                    accent = InfinityColors.TextSecondary,
                                    onClick = onDelete
                                )
                            }
                            DownloadStatus.FAILED, DownloadStatus.CANCELLED -> {
                                DownloadInlineActionChip(
                                    label = "Retry",
                                    glyphHint = if (isSelected) glyphs.confirm else null,
                                    icon = Icons.Rounded.Refresh,
                                    accent = accent,
                                    onClick = onRetry
                                )
                                DownloadInlineActionChip(
                                    label = "Delete",
                                    glyphHint = if (isSelected) "Sel" else null,
                                    icon = Icons.Rounded.Delete,
                                    accent = InfinityColors.Danger,
                                    onClick = onDelete
                                )
                            }
                            DownloadStatus.COMPLETED -> {
                                if (e.localGameId != null) {
                                    DownloadInlineActionChip(
                                        label = "Play",
                                        glyphHint = if (isSelected) glyphs.confirm else null,
                                        icon = Icons.Rounded.PlayArrow,
                                        accent = InfinityColors.Success,
                                        onClick = onPlayLocal
                                    )
                                }
                                DownloadInlineActionChip(
                                    label = "Delete",
                                    glyphHint = if (isSelected) "Sel" else null,
                                    icon = Icons.Rounded.Delete,
                                    accent = InfinityColors.Danger,
                                    onClick = onDelete
                                )
                            }
                        }
                    }
                }
            }

            if (st == DownloadStatus.DOWNLOADING || st == DownloadStatus.QUEUED || st == DownloadStatus.PAUSED) {
                val barStart = if (st == DownloadStatus.PAUSED) InfinityColors.Warning else InfinityColors.DownloadsPrimary
                val barEnd = if (st == DownloadStatus.PAUSED) Color(0xFFFBBF24) else InfinityColors.DownloadsSecondary
                ThinGlowingProgressBar(
                    fraction = entry.fraction,
                    startColor = barStart,
                    endColor = barEnd,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun DownloadInlineActionChip(
    label: String,
    glyphHint: String?,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = accent.copy(alpha = 0.16f),
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (!glyphHint.isNullOrBlank()) {
                Text(
                    text = "[$glyphHint]",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent
                )
            }
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = InfinityColors.TextPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ScrapeItemCard(
    item: ScrapeJobItem,
    isSelected: Boolean = false,
    isScrapingActive: Boolean = false,
    buttonGlyphStyle: com.infinityfe.app.data.prefs.ButtonGlyphStyle = com.infinityfe.app.data.prefs.ButtonGlyphStyle.XBOX,
    onSelect: () -> Unit = {},
    onStop: () -> Unit = {},
    onRemove: () -> Unit = {}
) {
    val accent = LocalAccentColor.current
    val glyphs = com.infinityfe.app.ui.input.buttonGlyphsFor(buttonGlyphStyle)
    val (label, color) = when (item.status) {
        ScrapeItemStatus.QUEUED -> "WAITING" to InfinityColors.TextMuted
        ScrapeItemStatus.SCRAPING -> "FINDING" to accent
        ScrapeItemStatus.SUCCEEDED -> "UPDATED" to InfinityColors.Success
        ScrapeItemStatus.NO_MATCH -> "NO MATCH" to InfinityColors.Warning
        ScrapeItemStatus.FAILED -> "FAILED" to InfinityColors.Danger
        ScrapeItemStatus.CANCELLED -> "CANCELLED" to InfinityColors.TextMuted
    }
    val isItemActive = (item.status == ScrapeItemStatus.SCRAPING || item.status == ScrapeItemStatus.QUEUED) && isScrapingActive
    InfinityCard(
        isFocused = isSelected,
        accent = if (isSelected) accent else color,
        shape = RoundedCornerShape(12.dp),
        focusedScale = 1.015f,
        onClick = onSelect,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            InfinityIconBadge(
                icon = when (item.status) {
                    ScrapeItemStatus.SUCCEEDED -> Icons.Rounded.CheckCircle
                    ScrapeItemStatus.FAILED -> Icons.Rounded.ErrorOutline
                    else -> Icons.Rounded.AutoAwesome
                },
                accent = color,
                size = 28.dp,
                iconSize = 15.dp,
                shape = RoundedCornerShape(8.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(item.title, style = MaterialTheme.typography.titleMedium, color = InfinityColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = listOfNotNull(item.platformName, item.sourceLabel.takeIf { it.isNotBlank() }, item.detail.takeIf { it.isNotBlank() }).joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = InfinityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isSelected) {
                if (isItemActive) {
                    DownloadInlineActionChip(
                        label = "Stop",
                        glyphHint = glyphs.favorite,
                        icon = Icons.Rounded.Stop,
                        accent = InfinityColors.Danger,
                        onClick = onStop
                    )
                } else {
                    DownloadInlineActionChip(
                        label = "Remove",
                        glyphHint = "Sel",
                        icon = Icons.Rounded.Delete,
                        accent = InfinityColors.Danger,
                        onClick = onRemove
                    )
                }
            }
            InfinityPillBadge(
                text = label,
                accent = color,
                filled = false
            )
        }
    }
}

@Composable
private fun DownloadStatusBadge(status: DownloadStatus) {
    val (label, color) = when (status) {
        DownloadStatus.QUEUED -> "QUEUED" to InfinityColors.TextSecondary
        DownloadStatus.DOWNLOADING -> "ACTIVE" to LocalAccentColor.current
        DownloadStatus.PAUSED -> "PAUSED" to InfinityColors.Warning
        DownloadStatus.COMPLETED -> "DONE" to InfinityColors.Success
        DownloadStatus.FAILED -> "FAILED" to InfinityColors.Danger
        DownloadStatus.CANCELLED -> "STOPPED" to InfinityColors.Warning
    }
    InfinityPillBadge(
        text = label,
        accent = color,
        filled = status == DownloadStatus.DOWNLOADING
    )
}

@Composable
private fun DownloadStatCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    InfinityCard(
        accent = color,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = InfinityColors.TextMuted)
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}
