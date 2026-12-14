package com.infinityfe.app.ui.components

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import java.io.File

data class DownloadSpeedSummary(
    val currentBytesPerSec: Long,
    val peakBytesPerSec: Long,
    val averageActiveBytesPerSec: Long
)

fun summarizeDownloadSpeeds(samples: List<Long>): DownloadSpeedSummary {
    if (samples.isEmpty()) {
        return DownloadSpeedSummary(0L, 0L, 0L)
    }
    val safeSamples = samples.map { it.coerceAtLeast(0L) }
    val current = safeSamples.last()
    val peak = safeSamples.maxOrNull() ?: 0L
    val nonZero = safeSamples.filter { it > 0L }
    val avg = if (nonZero.isNotEmpty()) nonZero.sum() / nonZero.size else 0L
    return DownloadSpeedSummary(
        currentBytesPerSec = current,
        peakBytesPerSec = peak,
        averageActiveBytesPerSec = avg
    )
}

data class ScrapeRateSummary(
    val currentItemsPerMin: Int,
    val peakItemsPerMin: Int,
    val averageItemsPerMin: Int
)

fun summarizeScrapeRates(samples: List<Int>): ScrapeRateSummary {
    if (samples.isEmpty()) return ScrapeRateSummary(0, 0, 0)
    val safe = samples.map { it.coerceAtLeast(0) }
    val current = safe.last()
    val peak = safe.maxOrNull() ?: 0
    val nonZero = safe.filter { it > 0 }
    val avg = if (nonZero.isNotEmpty()) nonZero.sum() / nonZero.size else 0
    return ScrapeRateSummary(current, peak, avg)
}

enum class StorageHealthLevel {
    NORMAL,
    WARNING,
    CRITICAL
}

fun classifyStorageHealth(usedFraction: Float): StorageHealthLevel = when {
    usedFraction >= 0.92f -> StorageHealthLevel.CRITICAL
    usedFraction >= 0.80f -> StorageHealthLevel.WARNING
    else -> StorageHealthLevel.NORMAL
}

data class StorageVolumeInfo(
    val id: String,
    val label: String,
    val path: String,
    val isRemovable: Boolean,
    val isRomRoot: Boolean,
    val usedBytes: Long,
    val freeBytes: Long,
    val totalBytes: Long
) {
    val usedFraction: Float
        get() = if (totalBytes > 0L) (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f

    val usedPercentInt: Int
        get() = (usedFraction * 100f).toInt().coerceIn(0, 100)

    val healthLevel: StorageHealthLevel
        get() = classifyStorageHealth(usedFraction)
}

/**
 * Enumerates Internal Storage and any mounted removable SD cards / USB volumes using Android's
 * StorageManager and StatFs, flagging whichever volume contains the user's configured ROM root.
 */
fun readAllStorageVolumes(
    context: Context,
    romRootPath: String?,
    romRootTreeUri: String?,
    secondaryRomRootPath: String? = null,
    secondaryRomRootTreeUri: String? = null
): List<StorageVolumeInfo> {
    val results = mutableListOf<StorageVolumeInfo>()
    val seenRoots = mutableSetOf<String>()

    val decodedTreeHints = listOfNotNull(romRootTreeUri, secondaryRomRootTreeUri)
        .filter { it.isNotBlank() }
        .map { runCatching { Uri.decode(it) }.getOrDefault(it) }
    val configuredPaths = listOfNotNull(romRootPath, secondaryRomRootPath)
        .filter { it.isNotBlank() }

    fun isMatchingRomRoot(rootPath: String, volumeUuid: String?, isPrimary: Boolean): Boolean {
        val normRoot = rootPath.trimEnd('/')
        for (path in configuredPaths) {
            val normRom = path.trimEnd('/')
            if (normRom.equals(normRoot, ignoreCase = true) || normRom.startsWith("$normRoot/", ignoreCase = true)) {
                return true
            }
        }
        for (hint in decodedTreeHints) {
            if (isPrimary && hint.contains("primary:", ignoreCase = true)) return true
            if (!volumeUuid.isNullOrBlank() && hint.contains("$volumeUuid:", ignoreCase = true)) return true
        }
        return false
    }

    fun tryAddVolume(
        id: String,
        label: String,
        directory: File?,
        isRemovable: Boolean,
        volumeUuid: String?
    ) {
        val dir = directory?.takeIf { it.exists() } ?: return
        val canonical = runCatching { dir.canonicalPath }.getOrDefault(dir.absolutePath)
        if (!seenRoots.add(canonical)) return
        val stat = runCatching { StatFs(canonical) }.getOrNull() ?: return
        val total = stat.totalBytes
        if (total <= 0L) return
        val free = stat.availableBytes.coerceIn(0L, total)
        val used = (total - free).coerceAtLeast(0L)
        results += StorageVolumeInfo(
            id = id,
            label = label,
            path = canonical,
            isRemovable = isRemovable,
            isRomRoot = isMatchingRomRoot(canonical, volumeUuid, !isRemovable),
            usedBytes = used,
            freeBytes = free,
            totalBytes = total
        )
    }

    // 1. Query Android StorageManager volumes (API 30+ exposes volume.directory directly)
    val storageManager = runCatching {
        context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager
    }.getOrNull()
    if (storageManager != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val volumes = runCatching { storageManager.storageVolumes }.getOrDefault(emptyList())
        var sdIndex = 0
        for (vol in volumes) {
            if (vol.state != Environment.MEDIA_MOUNTED && vol.state != Environment.MEDIA_MOUNTED_READ_ONLY) continue
            val dir = vol.directory ?: continue
            val isRemovable = vol.isRemovable || !vol.isPrimary
            val desc = runCatching { vol.getDescription(context) }.getOrNull()?.trim().orEmpty()
            val label = when {
                !isRemovable -> "Internal Storage"
                desc.isNotBlank() && !desc.equals("Internal shared storage", ignoreCase = true) -> desc
                else -> {
                    sdIndex++
                    if (sdIndex == 1) "SD Card" else "SD Card $sdIndex"
                }
            }
            tryAddVolume(
                id = vol.uuid ?: if (isRemovable) "sd_$sdIndex" else "internal",
                label = label,
                directory = dir,
                isRemovable = isRemovable,
                volumeUuid = vol.uuid
            )
        }
    }

    // 2. Always ensure Internal Storage is present
    if (results.none { !it.isRemovable }) {
        tryAddVolume(
            id = "internal",
            label = "Internal Storage",
            directory = Environment.getExternalStorageDirectory(),
            isRemovable = false,
            volumeUuid = null
        )
    }

    // 3. API 29 / fallback removable SD card discovery via getExternalFilesDirs(null)
    val externalAppDirs = runCatching { context.getExternalFilesDirs(null) }.getOrNull().orEmpty()
    var fallbackSdCount = results.count { it.isRemovable }
    for ((idx, appDir) in externalAppDirs.withIndex()) {
        if (idx == 0 || appDir == null) continue
        val androidIdx = appDir.absolutePath.indexOf("/Android/")
        val mountRoot = if (androidIdx > 0) File(appDir.absolutePath.substring(0, androidIdx)) else appDir
        val uuidGuess = mountRoot.name.takeIf { it.isNotBlank() && it != "0" && it != "emulated" }
        fallbackSdCount++
        tryAddVolume(
            id = uuidGuess ?: "sd_fallback_$fallbackSdCount",
            label = if (fallbackSdCount == 1) "SD Card" else "SD Card $fallbackSdCount",
            directory = mountRoot,
            isRemovable = true,
            volumeUuid = uuidGuess
        )
    }

    return results.sortedWith(compareBy<StorageVolumeInfo> { it.isRemovable }.thenBy { it.label })
}

/**
 * Frameless full-width Cyan-to-Mint speed / scrape waveform canvas spanning edge-to-edge on the
 * Downloads Bottom Companion, paired with crisp tabular `JetBrains Mono` telemetry columns.
 */
@Composable
fun LiveDownloadSpeedGraphCard(
    samples: List<Long>,
    currentBytesPerSec: Long,
    isActive: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    etaSeconds: Long? = null,
    downloadedBytes: Long = 0L,
    totalBytes: Long = 0L,
    isScraping: Boolean = false,
    scrapeRateSamples: List<Int> = emptyList(),
    scrapeCompleted: Int = 0,
    scrapeTotal: Int = 0
) {
    val scrapeMode = isScraping && !isActive && currentBytesPerSec <= 0L

    val plotSamples: List<Long> = if (scrapeMode) {
        if (scrapeRateSamples.size >= 2) scrapeRateSamples.map { it.toLong() } else List(36) { 0L }
    } else {
        if (samples.size >= 2) samples else List(36) { 0L }
    }
    val summary = summarizeDownloadSpeeds(plotSamples)
    val scrapeSummary = summarizeScrapeRates(scrapeRateSamples)

    val effectiveCurrent = if (scrapeMode) {
        scrapeSummary.currentItemsPerMin.coerceAtLeast(1).toLong()
    } else if (currentBytesPerSec > 0L) {
        currentBytesPerSec
    } else {
        summary.currentBytesPerSec
    }
    val effectivePeak = maxOf(summary.peakBytesPerSec, effectiveCurrent)
    val effectiveAvg = summary.averageActiveBytesPerSec
    val scaleCeiling = if (scrapeMode) {
        maxOf(effectivePeak, 10L).toFloat()
    } else {
        maxOf(effectivePeak, 1024L * 1024L).toFloat()
    }
    val activeGlow = isActive || scrapeMode
    val waveCyan = InfinityColors.DownloadsPrimary
    val waveMint = InfinityColors.DownloadsSecondary
    val hasLiveSamples = scrapeMode || effectiveCurrent > 0L || effectivePeak > 0L

    val headlineRate = when {
        scrapeMode -> "${effectiveCurrent} / min"
        effectiveCurrent > 0L -> "${formatBytes(effectiveCurrent)}/s"
        isActive -> "STARTING…"
        else -> "0 B/s"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("companion_download_speed_graph"),
        verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        tint = if (activeGlow) waveMint else accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (scrapeMode) "ARTWORK SCRAPER STREAM" else "LIVE TRANSFER STREAM",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InfinityMonoFont,
                            fontSize = 9.5.sp,
                            letterSpacing = 0.8.sp
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = InfinityColors.TextMuted
                    )
                }
                Text(
                    text = if (scrapeMode) "Live Artwork Scraping" else "Live Download Speed",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = InfinityDisplayFont,
                        fontSize = if (compact) 16.sp else 18.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary
                )
            }

            Text(
                text = headlineRate,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = InfinityMonoFont,
                    fontSize = if (compact) 18.sp else 21.sp,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Bold,
                color = if (activeGlow || effectiveCurrent > 0L) waveMint else InfinityColors.TextSecondary,
                maxLines = 1
            )
        }

        // Full-width frameless edge-to-edge Cyan-to-Mint speed waveform canvas
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 54.dp else 76.dp)
        ) {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas

            val hairlineColor = Color.White.copy(alpha = 0.055f)
            listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                val y = h * frac
                drawLine(
                    color = hairlineColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val stepX = w / (plotSamples.size - 1).coerceAtLeast(1)
            val points = plotSamples.mapIndexed { idx, value ->
                val norm = if (hasLiveSamples) {
                    (value.toFloat() / scaleCeiling).coerceIn(0f, 1f)
                } else {
                    val t = idx.toFloat() / (plotSamples.size - 1).coerceAtLeast(1).toFloat()
                    val wave = kotlin.math.sin(t * Math.PI * 2.2).toFloat() * 0.07f +
                        kotlin.math.cos(t * Math.PI * 1.1).toFloat() * 0.04f
                    (0.18f + wave).coerceIn(0.08f, 0.36f)
                }
                val x = idx * stepX
                val y = h - (norm * (h - 8.dp.toPx())) - 4.dp.toPx()
                Offset(x, y)
            }

            val linePath = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 1 until points.size) {
                    val prev = points[i - 1]
                    val curr = points[i]
                    val midX = (prev.x + curr.x) / 2f
                    cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                }
            }

            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(points.last().x, h)
                lineTo(points.first().x, h)
                close()
            }

            val strokeAlpha = if (hasLiveSamples) 1f else 0.45f
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        waveMint.copy(alpha = if (hasLiveSamples) 0.28f else 0.10f),
                        waveCyan.copy(alpha = if (hasLiveSamples) 0.10f else 0.03f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = h
                )
            )
            drawPath(
                path = linePath,
                brush = Brush.horizontalGradient(
                    listOf(
                        waveCyan.copy(alpha = strokeAlpha),
                        waveMint.copy(alpha = strokeAlpha)
                    )
                ),
                style = Stroke(
                    width = 2.2.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            val head = points.last()
            if (activeGlow || effectiveCurrent > 0L) {
                drawCircle(
                    color = waveMint.copy(alpha = 0.30f),
                    radius = 6.dp.toPx(),
                    center = head
                )
                drawCircle(
                    color = Color.White,
                    radius = 2.6.dp.toPx(),
                    center = head
                )
            }
        }

        val stats = if (scrapeMode) {
            listOf(
                Triple("PEAK", "${effectivePeak}/min", null),
                Triple("AVG", "${scrapeSummary.averageItemsPerMin}/min", null),
                Triple("PROGRESS", "$scrapeCompleted / $scrapeTotal", waveMint)
            )
        } else {
            val peakLabel = if (effectivePeak > 0L) "${formatBytes(effectivePeak)}/s" else "--"
            val avgLabel = if (effectiveAvg > 0L) "${formatBytes(effectiveAvg)}/s" else "--"
            val etaLabel = if (etaSeconds != null && etaSeconds > 0L) formatDurationTimer(etaSeconds) else "--:--"
            buildList {
                add(Triple("PEAK", peakLabel, null))
                add(Triple("AVG", avgLabel, null))
                add(Triple("ETA", etaLabel, if (etaSeconds != null && etaSeconds > 0L) waveMint else null))
                if (totalBytes > 0L) {
                    add(Triple("TRANSFERRED", "${formatBytes(downloadedBytes)} / ${formatBytes(totalBytes)}", waveCyan))
                }
            }
        }
        FramelessHairlineStatStrip(
            stats = stats,
            compact = true,
            modifier = Modifier.padding(horizontal = 14.dp)
        )
        FramelessHairlineDivider(accent = waveCyan, alpha = 0.08f)
    }
}

/**
 * Frameless full-width storage headroom meters showing Internal Storage and any inserted SD cards
 * over slim glowing Cyan-to-Mint bars.
 */
@Composable
fun MultiStorageVolumesCard(
    volumes: List<StorageVolumeInfo>,
    accent: Color,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    if (volumes.isEmpty()) return
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .testTag("companion_storage_volumes_card"),
        verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 10.dp)
    ) {
        Text(
            text = "STORAGE VOLUMES",
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = InfinityMonoFont,
                fontSize = 9.5.sp,
                letterSpacing = 0.8.sp
            ),
            fontWeight = FontWeight.SemiBold,
            color = InfinityColors.TextMuted
        )

        volumes.forEach { vol ->
            val barStart = when (vol.healthLevel) {
                StorageHealthLevel.CRITICAL -> InfinityColors.Danger
                StorageHealthLevel.WARNING -> InfinityColors.Warning
                StorageHealthLevel.NORMAL -> InfinityColors.DownloadsPrimary
            }
            val barEnd = when (vol.healthLevel) {
                StorageHealthLevel.NORMAL -> InfinityColors.DownloadsSecondary
                else -> lerp(barStart, Color.White, 0.22f)
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (vol.isRemovable) Icons.Rounded.SdStorage else Icons.Rounded.PhoneAndroid,
                        contentDescription = null,
                        tint = barStart,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = vol.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (vol.isRomRoot) {
                        Text(
                            text = "· GAMES",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = InfinityMonoFont,
                                fontSize = 9.5.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                    }
                    Box(modifier = Modifier.weight(1f))
                    Text(
                        text = "${formatBytes(vol.freeBytes)} free / ${formatBytes(vol.totalBytes)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontFamily = InfinityMonoFont,
                        color = InfinityColors.TextSecondary,
                        maxLines = 1
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(vol.usedFraction.coerceIn(0.03f, 1f))
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(barStart, barEnd)))
                    )
                }

                if (!compact) {
                    Text(
                        text = "${formatBytes(vol.usedBytes)} used (${vol.usedPercentInt}%)",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InfinityMonoFont,
                            fontSize = 10.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = InfinityColors.TextMuted
                    )
                }
            }
        }
    }
}
