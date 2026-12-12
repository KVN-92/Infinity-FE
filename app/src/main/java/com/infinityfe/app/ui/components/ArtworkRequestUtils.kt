package com.infinityfe.app.ui.components

import android.content.Context
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import java.io.File
import java.util.Locale

const val DEFAULT_MAX_ARTWORK_DECODE_PX = 480

fun artworkModel(pathOrUri: String?): Any? {
    if (pathOrUri.isNullOrBlank()) return null
    return if (pathOrUri.startsWith("/")) File(pathOrUri) else pathOrUri
}

fun artworkImageRequest(
    context: Context,
    pathOrUri: String?,
    targetWidthPx: Int? = null,
    targetHeightPx: Int? = null,
    crossfadeMs: Int = 160
): ImageRequest? {
    if (pathOrUri.isNullOrBlank()) return null
    val model: Any = if (pathOrUri.startsWith("/")) File(pathOrUri) else pathOrUri
    val resolvedWidthPx = targetWidthPx?.takeIf { it > 0 } ?: DEFAULT_MAX_ARTWORK_DECODE_PX
    val resolvedHeightPx = targetHeightPx?.takeIf { it > 0 } ?: DEFAULT_MAX_ARTWORK_DECODE_PX
    return ImageRequest.Builder(context)
        .data(model)
        .size(resolvedWidthPx, resolvedHeightPx)
        .precision(Precision.INEXACT)
        .allowHardware(true)
        .crossfade(crossfadeMs)
        .memoryCachePolicy(CachePolicy.ENABLED)
        .diskCachePolicy(CachePolicy.ENABLED)
        .build()
}

fun formatPlaytime(seconds: Long): String {
    if (seconds <= 0L) return "Unplayed"
    val mins = seconds / 60L
    val hours = mins / 60L
    val remMins = mins % 60L
    return when {
        hours > 0L -> "${hours}h ${remMins}m"
        mins > 0L -> "${mins}m"
        else -> "${seconds}s"
    }
}

fun formatDurationTimer(seconds: Long): String {
    val h = seconds / 3600L
    val m = (seconds % 3600L) / 60L
    val s = seconds % 60L
    return if (h > 0L) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    else String.format(Locale.US, "%02d:%02d", m, s)
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = 1024.0
    val mb = kb * 1024.0
    val gb = mb * 1024.0
    return when {
        bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
        bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
        bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
        else -> "$bytes B"
    }
}
