package com.infinityfe.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.infinityfe.app.R
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.display.DownloadsFilterTab
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.downloads.DownloadStatus
import com.infinityfe.app.downloads.DownloadUiEntry
import com.infinityfe.app.scraper.ScrapeItemStatus
import com.infinityfe.app.scraper.ScrapeJobItem
import com.infinityfe.app.ui.components.FramelessHairlineDivider
import com.infinityfe.app.ui.components.FramelessHairlineFocusRow
import com.infinityfe.app.ui.components.FramelessIllustratedEmptyState
import com.infinityfe.app.ui.components.FramelessTabItem
import com.infinityfe.app.ui.components.FramelessUnderlineTabBar
import com.infinityfe.app.ui.components.HudGlowingInfinityMark
import com.infinityfe.app.ui.components.LazyLayoutKeys
import com.infinityfe.app.ui.components.formatBytes
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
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
    onRemoveScrapeItem: (Long) -> Unit = {}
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
            "Folder 2"
        } else {
            "Folder 1"
        }
    }

    val downloadTabs = DownloadsFilterTab.entries
    val activeTabIdx = downloadTabs.indexOf(activeTab).coerceAtLeast(0)
    val tabItems = remember(downloads.size, scrape.items.size, scrape.isScraping) {
        downloadTabs.map { tab ->
            val count = when (tab) {
                DownloadsFilterTab.ALL -> downloads.size + scrape.items.size
                DownloadsFilterTab.ROM_DOWNLOADS -> downloads.size
                DownloadsFilterTab.MEDIA_SCRAPING -> scrape.items.size
            }
            FramelessTabItem(
                id = tab,
                label = tab.label,
                countText = if (count > 0) "$count" else null
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Minimalist borderless header row with glowing LB/RB underline filter tabs
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 144.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                HudGlowingInfinityMark(accent = accent)
                Text(
                    text = "Downloads",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = InfinityDisplayFont,
                        fontSize = 18.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1
                )
                FramelessUnderlineTabBar(
                    tabs = tabItems,
                    selectedId = activeTab,
                    onSelect = onSelectTab,
                    accent = accent,
                    secondaryAccent = secondaryAccent,
                    showShoulderBumpers = true,
                    onStepPrevious = {
                        if (activeTabIdx > 0) {
                            onSelectTab(downloadTabs[activeTabIdx - 1])
                        }
                    },
                    onStepNext = {
                        if (activeTabIdx < downloadTabs.lastIndex) {
                            onSelectTab(downloadTabs[activeTabIdx + 1])
                        }
                    },
                    lbTestTag = "downloads_tab_lb",
                    rbTestTag = "downloads_tab_rb",
                    compact = true,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
            FramelessHairlineDivider(accent = accent, alpha = 0.09f)
        }

        // Frameless hairline quick-action bar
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

        // Slim hairline active transfer banner (live speed waveform stays strictly on Display 1 Companion)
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
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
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

            if (!anyContent) {
                val isScrapingTab = tabState == DownloadsFilterTab.MEDIA_SCRAPING
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    FramelessIllustratedEmptyState(
                        drawableRes = R.drawable.img_studio_downloads_data_bay,
                        title = if (isScrapingTab) "Cover art scraper is ready" else "Transfer queue is clear",
                        subtitle = if (isScrapingTab) {
                            "Select Find Missing Art above to pull retail box art from Local media, RomM, ScreenScraper, SteamGridDB, or Libretro."
                        } else {
                            "Queue ROM downloads from RomM Server or run Find Missing Art above — background transfers continue while you play."
                        },
                        accent = if (isScrapingTab) secondaryAccent else accent,
                        secondaryAccent = secondaryAccent,
                        illustrationHeight = 160.dp
                    )
                }
            } else {
                val listState = rememberLazyListState()
                val hasDownloadSection = tabShowDownloads && deduplicatedDownloads.isNotEmpty()
                val hasScrapeSection = tabShowScraping &&
                    (scrape.isScraping || deduplicatedScrape.isNotEmpty() || !scrape.lastMessage.isNullOrBlank())

                LaunchedEffect(
                    selectedDlId,
                    effectiveSelectedScrapeId,
                    deduplicatedDownloads.size,
                    deduplicatedScrape.size,
                    hasDownloadSection
                ) {
                    if (hasDownloadSection && selectedDlId != null) {
                        val idx = deduplicatedDownloads.indexOfFirst { it.entity.id == selectedDlId }
                        if (idx >= 0) listState.smartCenterScrollToItem(idx + 1)
                    } else if (hasScrapeSection && effectiveSelectedScrapeId != null) {
                        val dlOffset = if (hasDownloadSection) deduplicatedDownloads.size + 1 else 0
                        val sIdx = deduplicatedScrape.indexOfFirst { it.gameId == effectiveSelectedScrapeId }
                        if (sIdx >= 0) listState.smartCenterScrollToItem(dlOffset + sIdx + 1)
                    }
                }

                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(top = 4.dp, bottom = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (hasDownloadSection) {
                        item(key = LazyLayoutKeys.DOWNLOADS_HEADER_KEY) {
                            FramelessQueueSectionOverline(
                                title = "ROM TRANSFERS",
                                countText = "${deduplicatedDownloads.size}",
                                accent = accent
                            )
                        }
                        items(
                            items = deduplicatedDownloads,
                            key = { LazyLayoutKeys.downloadItem(it.entity.id) },
                            contentType = { "download_item" }
                        ) { entry ->
                            DownloadHairlineRow(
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

                    if (hasScrapeSection) {
                        item(key = LazyLayoutKeys.SCRAPE_HEADER_KEY) {
                            Column(modifier = Modifier.padding(top = if (hasDownloadSection) 12.dp else 0.dp)) {
                                FramelessQueueSectionOverline(
                                    title = "COVER ART SCRAPER",
                                    countText = when {
                                        scrape.isScraping -> "${scrape.completed}/${scrape.total}"
                                        deduplicatedScrape.isNotEmpty() -> "${deduplicatedScrape.size}"
                                        else -> "DONE"
                                    },
                                    accent = secondaryAccent
                                )
                                if (!scrape.isScraping && !scrape.lastMessage.isNullOrBlank()) {
                                    Text(
                                        text = scrape.lastMessage,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = InfinityColors.Success,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                    FramelessHairlineDivider(alpha = 0.07f)
                                }
                            }
                        }

                        items(
                            items = deduplicatedScrape,
                            key = { LazyLayoutKeys.scrapeItem(it.gameId) },
                            contentType = { "scrape_item" }
                        ) { item ->
                            ScrapeHairlineRow(
                                item = item,
                                isSelected = item.gameId == effectiveSelectedScrapeId && actionFocusIdx == null,
                                isControllerMode = isControllerMode,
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

@Composable
private fun FramelessQueueSectionOverline(
    title: String,
    countText: String,
    accent: Color
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = InfinityMonoFont,
                    fontSize = 10.sp,
                    letterSpacing = 0.85.sp
                ),
                fontWeight = FontWeight.Bold,
                color = InfinityColors.TextMuted
            )
            Text(
                text = countText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = InfinityMonoFont,
                    fontSize = 10.sp,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
        FramelessHairlineDivider(accent = accent, alpha = 0.08f)
    }
}

@Composable
private fun DownloadHairlineRow(
    entry: DownloadUiEntry,
    authHeader: String?,
    isSelected: Boolean,
    isControllerMode: Boolean,
    buttonGlyphStyle: ButtonGlyphStyle,
    onSelect: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onDelete: () -> Unit,
    onPlayLocal: () -> Unit
) {
    val accent = LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current
    val e = entry.entity
    val st = entry.statusEnum
    val context = LocalContext.current
    val glyphs = buttonGlyphsFor(buttonGlyphStyle)
    val rowAccent = when (st) {
        DownloadStatus.PAUSED -> InfinityColors.Warning
        DownloadStatus.FAILED -> InfinityColors.Danger
        DownloadStatus.COMPLETED -> InfinityColors.Success
        else -> accent
    }

    FramelessHairlineFocusRow(
        focusKey = "dl_row_${e.id}",
        isSelected = isSelected,
        isControllerMode = isControllerMode,
        accent = rowAccent,
        secondaryAccent = secondaryAccent,
        isActiveItem = st == DownloadStatus.DOWNLOADING,
        canAutoRequestFocus = false,
        minHeight = 58.dp,
        onClick = onSelect
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val coverReq = remember(e.coverUrl, authHeader) {
                    rommImageRequest(context, e.coverUrl, authHeader, 120, 120)
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(InfinityColors.ObsidianElevated),
                    contentAlignment = Alignment.Center
                ) {
                    if (coverReq != null) {
                        AsyncImage(
                            model = coverReq,
                            contentDescription = e.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            Icons.Rounded.Downloading,
                            contentDescription = null,
                            tint = rowAccent,
                            modifier = Modifier.size(19.dp)
                        )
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
                            text = e.title,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = InfinityDisplayFont,
                                fontSize = 14.5.sp
                            ),
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = InfinityColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        DownloadStatusTag(st)
                    }
                    val savedHint = if (e.downloadedBytes > 0L) {
                        " · ${formatBytes(e.downloadedBytes)} saved"
                    } else ""
                    val info = when (st) {
                        DownloadStatus.DOWNLOADING -> {
                            val speed = entry.liveProgress?.bytesPerSecond?.let { " · ${formatBytes(it)}/s" }.orEmpty()
                            "${e.platformName} · ${formatBytes(entry.effectiveDownloaded)} / ${formatBytes(entry.effectiveTotal)}$speed"
                        }
                        DownloadStatus.PAUSED -> "${e.platformName} · Paused (${formatBytes(entry.effectiveDownloaded)} / ${formatBytes(entry.effectiveTotal)})"
                        DownloadStatus.FAILED -> "${e.errorMessage ?: "Download failed"}$savedHint"
                        DownloadStatus.CANCELLED -> "${e.platformName} · Stopped$savedHint"
                        else -> "${e.platformName} · ${formatBytes(entry.effectiveTotal)}"
                    }
                    Text(
                        text = info,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InfinityMonoFont,
                            fontSize = 10.5.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (st == DownloadStatus.FAILED) InfinityColors.Danger else InfinityColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isSelected || !isControllerMode) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        when (st) {
                            DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING -> {
                                DownloadInlineActionLink(
                                    label = "Pause",
                                    glyphHint = if (isSelected) glyphs.confirm else null,
                                    icon = Icons.Rounded.Pause,
                                    accent = InfinityColors.Warning,
                                    onClick = onPause
                                )
                                DownloadInlineActionLink(
                                    label = "Stop",
                                    glyphHint = if (isSelected) glyphs.favorite else null,
                                    icon = Icons.Rounded.Stop,
                                    accent = InfinityColors.Danger,
                                    onClick = onCancel
                                )
                                DownloadInlineActionLink(
                                    label = "Delete",
                                    glyphHint = if (isSelected) "Sel" else null,
                                    icon = Icons.Rounded.Delete,
                                    accent = InfinityColors.TextSecondary,
                                    onClick = onDelete
                                )
                            }
                            DownloadStatus.PAUSED -> {
                                DownloadInlineActionLink(
                                    label = "Resume",
                                    glyphHint = if (isSelected) glyphs.confirm else null,
                                    icon = Icons.Rounded.PlayArrow,
                                    accent = accent,
                                    onClick = onResume
                                )
                                DownloadInlineActionLink(
                                    label = "Stop",
                                    glyphHint = if (isSelected) glyphs.favorite else null,
                                    icon = Icons.Rounded.Stop,
                                    accent = InfinityColors.Danger,
                                    onClick = onCancel
                                )
                                DownloadInlineActionLink(
                                    label = "Delete",
                                    glyphHint = if (isSelected) "Sel" else null,
                                    icon = Icons.Rounded.Delete,
                                    accent = InfinityColors.TextSecondary,
                                    onClick = onDelete
                                )
                            }
                            DownloadStatus.FAILED, DownloadStatus.CANCELLED -> {
                                DownloadInlineActionLink(
                                    label = "Retry",
                                    glyphHint = if (isSelected) glyphs.confirm else null,
                                    icon = Icons.Rounded.Refresh,
                                    accent = accent,
                                    onClick = onRetry
                                )
                                DownloadInlineActionLink(
                                    label = "Delete",
                                    glyphHint = if (isSelected) "Sel" else null,
                                    icon = Icons.Rounded.Delete,
                                    accent = InfinityColors.Danger,
                                    onClick = onDelete
                                )
                            }
                            DownloadStatus.COMPLETED -> {
                                if (e.localGameId != null) {
                                    DownloadInlineActionLink(
                                        label = "Play",
                                        glyphHint = if (isSelected) glyphs.confirm else null,
                                        icon = Icons.Rounded.PlayArrow,
                                        accent = InfinityColors.Success,
                                        onClick = onPlayLocal
                                    )
                                }
                                DownloadInlineActionLink(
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
private fun DownloadInlineActionLink(
    label: String,
    glyphHint: String?,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(accent.copy(alpha = 0.12f))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (!glyphHint.isNullOrBlank()) {
            Text(
                text = "[$glyphHint]",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = InfinityMonoFont,
                    fontSize = 9.5.sp
                ),
                fontWeight = FontWeight.Bold,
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
            fontWeight = FontWeight.SemiBold,
            color = InfinityColors.TextPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun ScrapeHairlineRow(
    item: ScrapeJobItem,
    isSelected: Boolean,
    isControllerMode: Boolean,
    isScrapingActive: Boolean,
    buttonGlyphStyle: ButtonGlyphStyle,
    onSelect: () -> Unit,
    onStop: () -> Unit,
    onRemove: () -> Unit
) {
    val accent = LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current
    val glyphs = buttonGlyphsFor(buttonGlyphStyle)
    val (label, color) = when (item.status) {
        ScrapeItemStatus.QUEUED -> "WAITING" to InfinityColors.TextMuted
        ScrapeItemStatus.SCRAPING -> "FINDING" to accent
        ScrapeItemStatus.SUCCEEDED -> "UPDATED" to InfinityColors.Success
        ScrapeItemStatus.NO_MATCH -> "NO MATCH" to InfinityColors.Warning
        ScrapeItemStatus.FAILED -> "FAILED" to InfinityColors.Danger
        ScrapeItemStatus.CANCELLED -> "CANCELLED" to InfinityColors.TextMuted
    }
    val isItemActive = (item.status == ScrapeItemStatus.SCRAPING || item.status == ScrapeItemStatus.QUEUED) && isScrapingActive

    FramelessHairlineFocusRow(
        focusKey = "scrape_row_${item.gameId}",
        isSelected = isSelected,
        isControllerMode = isControllerMode,
        accent = if (isSelected) accent else color,
        secondaryAccent = secondaryAccent,
        isActiveItem = item.status == ScrapeItemStatus.SCRAPING,
        canAutoRequestFocus = false,
        minHeight = 52.dp,
        onClick = onSelect
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = when (item.status) {
                    ScrapeItemStatus.SUCCEEDED -> Icons.Rounded.CheckCircle
                    ScrapeItemStatus.FAILED -> Icons.Rounded.ErrorOutline
                    else -> Icons.Rounded.AutoAwesome
                },
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(18.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = InfinityDisplayFont,
                        fontSize = 14.sp
                    ),
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOfNotNull(
                        item.platformName,
                        item.sourceLabel.takeIf { it.isNotBlank() },
                        item.detail.takeIf { it.isNotBlank() }
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityMonoFont,
                        fontSize = 10.sp
                    ),
                    color = InfinityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isSelected) {
                if (isItemActive) {
                    DownloadInlineActionLink(
                        label = "Stop",
                        glyphHint = glyphs.favorite,
                        icon = Icons.Rounded.Stop,
                        accent = InfinityColors.Danger,
                        onClick = onStop
                    )
                } else {
                    DownloadInlineActionLink(
                        label = "Remove",
                        glyphHint = "Sel",
                        icon = Icons.Rounded.Delete,
                        accent = InfinityColors.Danger,
                        onClick = onRemove
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = InfinityMonoFont,
                    fontSize = 9.5.sp,
                    letterSpacing = 0.6.sp
                ),
                fontWeight = FontWeight.Bold,
                color = color,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DownloadStatusTag(status: DownloadStatus) {
    val (label, color) = when (status) {
        DownloadStatus.QUEUED -> "QUEUED" to InfinityColors.TextSecondary
        DownloadStatus.DOWNLOADING -> "ACTIVE" to LocalAccentColor.current
        DownloadStatus.PAUSED -> "PAUSED" to InfinityColors.Warning
        DownloadStatus.COMPLETED -> "DONE" to InfinityColors.Success
        DownloadStatus.FAILED -> "FAILED" to InfinityColors.Danger
        DownloadStatus.CANCELLED -> "STOPPED" to InfinityColors.Warning
    }
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = InfinityMonoFont,
            fontSize = 9.5.sp,
            letterSpacing = 0.6.sp
        ),
        fontWeight = FontWeight.Bold,
        color = color,
        maxLines = 1
    )
}
