package com.infinityfe.app.ui.screens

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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.infinityfe.app.display.DownloadsFilterTab
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.downloads.DownloadStatus
import com.infinityfe.app.downloads.DownloadUiEntry
import com.infinityfe.app.scraper.ScrapeItemStatus
import com.infinityfe.app.scraper.ScrapeJobItem
import com.infinityfe.app.ui.components.formatBytes
import com.infinityfe.app.ui.components.formatDurationTimer
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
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
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val activeTab = uiState.coordinator.selectedDownloadTab
    val downloads = uiState.downloads
    val scrape = uiState.scrapeProgress
    val isControllerMode = uiState.coordinator.inputMode == InputMode.CONTROLLER

    val showDownloads = activeTab == DownloadsFilterTab.ALL || activeTab == DownloadsFilterTab.ROM_DOWNLOADS
    val showScraping = activeTab == DownloadsFilterTab.ALL || activeTab == DownloadsFilterTab.MEDIA_SCRAPING

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(InfinityColors.OledBlack)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Filter Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DownloadsFilterTab.entries.forEach { tab ->
                FilterChip(
                    selected = activeTab == tab,
                    onClick = { onSelectTab(tab) },
                    label = { Text(tab.label) }
                )
            }
        }

        // Action Bar (Touch mode only)
        if (!isControllerMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { onTriggerBatchScrape(true) },
                    enabled = !scrape.isScraping && uiState.allGamesCount > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = InfinityColors.OledBlack),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Scrape Missing Media", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { onTriggerBatchScrape(false) },
                    enabled = !scrape.isScraping && uiState.allGamesCount > 0,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("Rescrape All")
                }
                if (scrape.isScraping) {
                    OutlinedButton(
                        onClick = onCancelBatchScrape,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("Cancel Scrape")
                    }
                } else if (downloads.any { it.statusEnum in listOf(DownloadStatus.COMPLETED, DownloadStatus.FAILED, DownloadStatus.CANCELLED) } || scrape.items.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            onClearFinishedDownloads()
                            onClearScrapeHistory()
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.ClearAll, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Clear Finished")
                    }
                }
            }
        }

        val hasAnyContent = (showDownloads && downloads.isNotEmpty()) ||
            (showScraping && (scrape.isScraping || scrape.items.isNotEmpty() || !scrape.lastMessage.isNullOrBlank()))

        if (!hasAnyContent) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Downloading, contentDescription = null, tint = InfinityColors.TextMuted, modifier = Modifier.size(44.dp))
                    Text("No active downloads or media scraping", style = MaterialTheme.typography.titleMedium, color = InfinityColors.TextSecondary)
                    Text(
                        text = "Download ROMs from the RomM Server tab or start a batch artwork scrape above.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InfinityColors.TextMuted
                    )
                }
            }
        } else {
            val selectedDlId = uiState.coordinator.selectedDownloadId ?: downloads.firstOrNull()?.entity?.id
            val listState = rememberLazyListState()
            LaunchedEffect(selectedDlId, downloads.size) {
                if (showDownloads) {
                    val idx = downloads.indexOfFirst { it.entity.id == selectedDlId }
                    if (idx >= 0) listState.animateScrollToItem(idx + 1)
                }
            }
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                if (showDownloads && downloads.isNotEmpty()) {
                    item(key = "header_dl") {
                        Text(
                            text = "ROM Downloads (${downloads.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = InfinityColors.TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(downloads, key = { "dl_${it.entity.id}" }) { entry ->
                        DownloadRowCard(
                            entry = entry,
                            authHeader = uiState.rommState.authHeader,
                            isSelected = entry.entity.id == selectedDlId,
                            isControllerMode = isControllerMode,
                            onSelect = { onSelectDownload(entry.entity.id) },
                            onCancel = { onCancelDownload(entry.entity.id) },
                            onRetry = { onRetryDownload(entry.entity.id) },
                            onDelete = { onDeleteDownload(entry.entity.id) },
                            onPlayLocal = { entry.entity.localGameId?.let(onLaunchLocalGame) }
                        )
                    }
                }

                if (showScraping && (scrape.isScraping || scrape.items.isNotEmpty() || !scrape.lastMessage.isNullOrBlank())) {
                    item(key = "header_scrape") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                            Text(
                                text = "Media Scraping",
                                style = MaterialTheme.typography.titleMedium,
                                color = InfinityColors.TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = InfinityColors.SurfaceObsidian,
                                border = BorderStroke(1.dp, if (scrape.isScraping) accent.copy(alpha = 0.55f) else InfinityColors.BorderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (scrape.isScraping) {
                                        val total = scrape.total.coerceAtLeast(1)
                                        LinearProgressIndicator(
                                            progress = { scrape.completed.toFloat() / total.toFloat() },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Text(
                                            text = "Scraping ${scrape.completed}/${scrape.total} (${scrape.succeeded} updated): ${scrape.currentTitle}",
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

                    items(scrape.items, key = { "scrape_${it.gameId}" }) { item ->
                        ScrapeItemCard(item)
                    }
                }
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

    val activeCount = downloads.count { it.statusEnum == DownloadStatus.QUEUED || it.statusEnum == DownloadStatus.DOWNLOADING }
    val completedCount = downloads.count { it.statusEnum == DownloadStatus.COMPLETED }
    val combinedSpeed = downloads
        .filter { it.statusEnum == DownloadStatus.DOWNLOADING }
        .sumOf { it.liveProgress?.bytesPerSecond ?: 0L }

    val selectedDownload = downloads.firstOrNull { it.entity.id == uiState.coordinator.selectedDownloadId }
        ?: downloads.firstOrNull()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(InfinityColors.OledBlack)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (activeCount > 0 || uiState.isBackgroundDownloadActive || scrape.isScraping) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accent.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Downloading, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Background WorkManager active — transfers survive sleep & game launches",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Live Telemetry Tiles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DownloadStatCard("Active ROMs", "$activeCount", accent, Modifier.weight(1f))
            DownloadStatCard("Speed", if (combinedSpeed > 0L) "${formatBytes(combinedSpeed)}/s" else "Idle", InfinityColors.TextPrimary, Modifier.weight(1f))
            DownloadStatCard("Completed", "$completedCount", InfinityColors.Success, Modifier.weight(1f))
            DownloadStatCard(
                label = "Scraper",
                value = if (scrape.isScraping) "${scrape.completed}/${scrape.total}" else "Ready",
                color = if (scrape.isScraping) accent else InfinityColors.TextSecondary,
                modifier = Modifier.weight(1f)
            )
        }

        // Destination Info Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = InfinityColors.SurfaceObsidian,
            border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("ROM Download Destination", style = MaterialTheme.typography.labelMedium, color = InfinityColors.TextMuted)
                Text(
                    text = uiState.settings.romRootPath
                        ?: uiState.settings.romRootTreeUri
                        ?: "App External Storage (/ROMs/<console>)",
                    style = MaterialTheme.typography.bodyLarge,
                    color = InfinityColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Selected Download Inspector
        if (selectedDownload != null) {
            val e = selectedDownload.entity
            val st = selectedDownload.statusEnum
            val context = LocalContext.current

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = InfinityColors.SurfaceObsidian,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val coverReq = rommImageRequest(context, e.coverUrl, uiState.rommState.authHeader)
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
                        LinearProgressIndicator(progress = { selectedDownload.fraction }, modifier = Modifier.fillMaxWidth())
                        val speed = selectedDownload.liveProgress?.bytesPerSecond?.let { "${formatBytes(it)}/s" }.orEmpty()
                        val eta = selectedDownload.liveProgress?.etaSeconds?.let { "ETA ${formatDurationTimer(it)}" }.orEmpty()
                        Text(
                            text = "${formatBytes(selectedDownload.effectiveDownloaded)} / ${formatBytes(selectedDownload.effectiveTotal)} • $speed $eta",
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
                                OutlinedButton(onClick = { onCancelDownload(e.id) }) {
                                    Icon(Icons.Rounded.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Cancel")
                                }
                            }
                            if (st == DownloadStatus.FAILED || st == DownloadStatus.CANCELLED) {
                                Button(
                                    onClick = { onRetryDownload(e.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = InfinityColors.OledBlack)
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Retry", fontWeight = FontWeight.Bold)
                                }
                            }
                            if (st == DownloadStatus.COMPLETED && e.localGameId != null) {
                                Button(
                                    onClick = { onLaunchLocalGame(e.localGameId) },
                                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = InfinityColors.OledBlack)
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Launch Game", fontWeight = FontWeight.Bold)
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
    onSelect: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onDelete: () -> Unit,
    onPlayLocal: () -> Unit
) {
    val accent = LocalAccentColor.current
    val e = entry.entity
    val st = entry.statusEnum
    val context = LocalContext.current

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) accent.copy(alpha = 0.14f) else InfinityColors.SurfaceObsidian,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) accent else InfinityColors.BorderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onSelect)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val coverReq = rommImageRequest(context, e.coverUrl, authHeader)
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
                        DownloadStatus.FAILED -> "${e.errorMessage ?: "Download failed"}$savedHint"
                        DownloadStatus.CANCELLED -> "${e.platformName} • Cancelled$savedHint"
                        else -> "${e.platformName} • ${formatBytes(entry.effectiveTotal)}"
                    }
                    Text(info, style = MaterialTheme.typography.labelSmall, color = InfinityColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                if (!isControllerMode) {
                    when (st) {
                        DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING -> {
                            IconButton(onClick = onCancel, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.Cancel, contentDescription = "Cancel", tint = InfinityColors.Warning)
                            }
                        }
                        DownloadStatus.FAILED, DownloadStatus.CANCELLED -> {
                            IconButton(onClick = onRetry, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Retry", tint = accent)
                            }
                            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Remove", tint = InfinityColors.TextMuted)
                            }
                        }
                        DownloadStatus.COMPLETED -> {
                            if (e.localGameId != null) {
                                IconButton(onClick = onPlayLocal, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = InfinityColors.Success)
                                }
                            }
                            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Clear", tint = InfinityColors.TextMuted)
                            }
                        }
                    }
                }
            }

            if (st == DownloadStatus.DOWNLOADING || st == DownloadStatus.QUEUED) {
                LinearProgressIndicator(progress = { entry.fraction }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun ScrapeItemCard(item: ScrapeJobItem) {
    val accent = LocalAccentColor.current
    val (label, color) = when (item.status) {
        ScrapeItemStatus.QUEUED -> "QUEUED" to InfinityColors.TextMuted
        ScrapeItemStatus.SCRAPING -> "SCRAPING" to accent
        ScrapeItemStatus.SUCCEEDED -> "UPDATED" to InfinityColors.Success
        ScrapeItemStatus.NO_MATCH -> "NO MATCH" to InfinityColors.Warning
        ScrapeItemStatus.FAILED -> "FAILED" to InfinityColors.Danger
        ScrapeItemStatus.CANCELLED -> "CANCELLED" to InfinityColors.TextMuted
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = InfinityColors.SurfaceObsidian,
        border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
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
            Surface(
                shape = RoundedCornerShape(5.dp),
                color = color.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
            ) {
                Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = color, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
            }
        }
    }
}

@Composable
private fun DownloadStatusBadge(status: DownloadStatus) {
    val (label, color) = when (status) {
        DownloadStatus.QUEUED -> "QUEUED" to InfinityColors.TextSecondary
        DownloadStatus.DOWNLOADING -> "ACTIVE" to LocalAccentColor.current
        DownloadStatus.COMPLETED -> "DONE" to InfinityColors.Success
        DownloadStatus.FAILED -> "FAILED" to InfinityColors.Danger
        DownloadStatus.CANCELLED -> "CANCELLED" to InfinityColors.Warning
    }
    Surface(
        shape = RoundedCornerShape(5.dp),
        color = color.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun DownloadStatCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = InfinityColors.SurfaceObsidian,
        border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = InfinityColors.TextMuted)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = color)
        }
    }
}
