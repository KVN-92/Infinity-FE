package com.infinityfe.app.ui.components

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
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
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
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
 * Live rolling download speed sparkline graph for the Downloads Bottom Companion.
 */
@Composable
fun LiveDownloadSpeedGraphCard(
    samples: List<Long>,
    currentBytesPerSec: Long,
    isActive: Boolean,
    accent: Color,
    compact: Boolean = false,
    etaSeconds: Long? = null,
    downloadedBytes: Long = 0L,
    totalBytes: Long = 0L,
    isScraping: Boolean = false,
    scrapeRateSamples: List<Int> = emptyList(),
    scrapeCompleted: Int = 0,
    scrapeTotal: Int = 0,
    modifier: Modifier = Modifier
) {
    val secondaryAccent = LocalSecondaryAccentColor.current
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
    val cardAccent = if (scrapeMode) InfinityColors.DownloadsSecondary else accent
    val hasLiveSamples = scrapeMode || effectiveCurrent > 0L || effectivePeak > 0L

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = if (activeGlow) 1.4.dp else 1.dp,
            brush = Brush.linearGradient(
                colors = if (activeGlow) {
                    listOf(cardAccent.copy(alpha = 0.85f), secondaryAccent.copy(alpha = 0.80f))
                } else {
                    listOf(cardAccent.copy(alpha = 0.44f), secondaryAccent.copy(alpha = 0.24f))
                }
            )
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        InfinityColors.tintedGlassTop(cardAccent, focused = activeGlow),
                        InfinityColors.tintedGlassBottom(cardAccent, secondaryAccent, focused = activeGlow)
                    )
                )
            )
            .testTag("companion_download_speed_graph")
    ) {
        Column(
            modifier = Modifier.padding(if (compact) 9.dp else 11.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        tint = if (activeGlow) cardAccent else InfinityColors.BrushedSilverMid,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (scrapeMode) "Live Artwork Scraping" else "Live Download Speed",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val statusBadgeText = when {
                        scrapeMode -> "SCRAPING • ${effectiveCurrent}/min"
                        effectiveCurrent > 0L -> "${formatBytes(effectiveCurrent)}/s"
                        isActive -> "STARTING…"
                        else -> "IDLE"
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (activeGlow || effectiveCurrent > 0L) {
                            cardAccent.copy(alpha = 0.18f)
                        } else {
                            InfinityColors.GlassSurfaceTop
                        },
                        border = BorderStroke(
                            1.dp,
                            if (activeGlow || effectiveCurrent > 0L) {
                                cardAccent.copy(alpha = 0.68f)
                            } else {
                                InfinityColors.HairlineBorder
                            }
                        )
                    ) {
                        Text(
                            text = statusBadgeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontFamily = InfinityMonoFont,
                            fontWeight = FontWeight.Bold,
                            color = if (activeGlow || effectiveCurrent > 0L) cardAccent else InfinityColors.TextSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 50.dp else 74.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(InfinityColors.ObsidianBase.copy(alpha = 0.85f))
                    .padding(horizontal = 6.dp, vertical = if (compact) 4.dp else 6.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxWidth().height(if (compact) 42.dp else 62.dp)) {
                    val w = size.width
                    val h = size.height
                    if (w <= 1f || h <= 1f) return@Canvas

                    val gridColor = InfinityColors.TrackGraphite.copy(alpha = 0.85f)
                    listOf(0.25f, 0.5f, 0.75f, 1.0f).forEach { frac ->
                        val y = h * frac
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                    val vCols = 8
                    for (c in 1 until vCols) {
                        val x = w * (c.toFloat() / vCols.toFloat())
                        drawLine(
                            color = gridColor,
                            start = Offset(x, 0f),
                            end = Offset(x, h),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    val stepX = w / (plotSamples.size - 1).coerceAtLeast(1)
                    val points = plotSamples.mapIndexed { idx, value ->
                        val norm = if (hasLiveSamples) {
                            (value.toFloat() / scaleCeiling).coerceIn(0f, 1f)
                        } else {
                            val t = idx.toFloat() / (plotSamples.size - 1).coerceAtLeast(1).toFloat()
                            val wave = kotlin.math.sin(t * Math.PI * 2.4).toFloat() * 0.10f +
                                kotlin.math.cos(t * Math.PI * 1.2).toFloat() * 0.06f
                            (0.26f + wave).coerceIn(0.10f, 0.48f)
                        }
                        val x = idx * stepX
                        val y = h - (norm * (h - 4.dp.toPx())) - 2.dp.toPx()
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

                    val waveColor = if (hasLiveSamples) cardAccent else cardAccent.copy(alpha = 0.62f)
                    val waveSecondary = if (hasLiveSamples) secondaryAccent else secondaryAccent.copy(alpha = 0.50f)
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                waveColor.copy(alpha = if (hasLiveSamples) 0.34f else 0.16f),
                                waveSecondary.copy(alpha = if (hasLiveSamples) 0.10f else 0.04f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = h
                        )
                    )
                    drawPath(
                        path = linePath,
                        brush = Brush.horizontalGradient(listOf(waveSecondary, waveColor)),
                        style = Stroke(
                            width = 2.2.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    val head = points.last()
                    if (activeGlow || effectiveCurrent > 0L) {
                        drawCircle(
                            color = cardAccent.copy(alpha = 0.25f),
                            radius = 5.5.dp.toPx(),
                            center = head
                        )
                        drawCircle(
                            color = cardAccent,
                            radius = 3.dp.toPx(),
                            center = head
                        )
                    }
                }
            }

            // Bottom telemetry metrics strip: Peak • Avg • ETA • Progress
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (scrapeMode) {
                    Text(
                        text = "Peak ${effectivePeak}/m  •  Avg ${scrapeSummary.averageItemsPerMin}/m",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontFamily = InfinityMonoFont,
                        color = InfinityColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$scrapeCompleted / $scrapeTotal games",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontFamily = InfinityMonoFont,
                        fontWeight = FontWeight.SemiBold,
                        color = cardAccent,
                        maxLines = 1
                    )
                } else {
                    val peakLabel = if (effectivePeak > 0L) "${formatBytes(effectivePeak)}/s" else "--"
                    val avgLabel = if (effectiveAvg > 0L) "${formatBytes(effectiveAvg)}/s" else "--"
                    val etaLabel = if (etaSeconds != null && etaSeconds > 0L) formatDurationTimer(etaSeconds) else "--:--"
                    Text(
                        text = "Peak $peakLabel • Avg $avgLabel • ETA $etaLabel",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontFamily = InfinityMonoFont,
                        color = InfinityColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (totalBytes > 0L) {
                        Text(
                            text = "${formatBytes(downloadedBytes)} / ${formatBytes(totalBytes)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontFamily = InfinityMonoFont,
                            fontWeight = FontWeight.SemiBold,
                            color = cardAccent,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Multi-volume storage headroom card showing Internal Storage and any inserted SD cards side-by-side.
 */
@Composable
fun MultiStorageVolumesCard(
    volumes: List<StorageVolumeInfo>,
    accent: Color,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (volumes.isEmpty()) return
    val secondaryAccent = LocalSecondaryAccentColor.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(accent.copy(alpha = 0.48f), secondaryAccent.copy(alpha = 0.26f))
            )
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        InfinityColors.tintedGlassTop(accent),
                        InfinityColors.tintedGlassBottom(accent, secondaryAccent)
                    )
                )
            )
            .testTag("companion_storage_volumes_card")
    ) {
        Column(
            modifier = Modifier.padding(if (compact) 9.dp else 11.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Storage,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Storage Usage (Internal & SD)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary
                )
            }

            volumes.forEach { vol ->
                val barColor = when (vol.healthLevel) {
                    StorageHealthLevel.CRITICAL -> InfinityColors.Danger
                    StorageHealthLevel.WARNING -> InfinityColors.Warning
                    StorageHealthLevel.NORMAL -> accent
                }
                val barEndColor = when (vol.healthLevel) {
                    StorageHealthLevel.NORMAL -> secondaryAccent
                    else -> lerp(barColor, InfinityColors.RaAccent, 0.30f)
                }
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (vol.isRemovable) Icons.Rounded.SdStorage else Icons.Rounded.PhoneAndroid,
                            contentDescription = null,
                            tint = barColor,
                            modifier = Modifier.size(15.dp)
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
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = accent.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = "GAMES FOLDER",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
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

                    // Graphite track + dual-tone neon storage bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape)
                            .background(InfinityColors.TrackGraphite)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(vol.usedFraction.coerceIn(0.03f, 1f))
                                .height(7.dp)
                                .clip(CircleShape)
                                .background(Brush.horizontalGradient(listOf(barColor, barEndColor)))
                        )
                    }

                    if (!compact) {
                        Text(
                            text = "${formatBytes(vol.usedBytes)} used (${vol.usedPercentInt}%)",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontFamily = InfinityMonoFont,
                            color = InfinityColors.TextMuted
                        )
                    }
                }
            }
        }
    }
}
