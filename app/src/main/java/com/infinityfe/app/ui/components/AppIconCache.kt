package com.infinityfe.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Bounded, lazy LRU cache for installed Android app icons.
 *
 * Keeps at most [MAX_CACHED_ICONS] small rasterized bitmaps (capped at [DEFAULT_ICON_SIZE_PX])
 * in RAM so the app drawer and home dock never eagerly allocate 200+ full-resolution
 * PackageManager drawables on startup.
 */
object AppIconCache {
    private const val MAX_CACHED_ICONS = 48
    const val DEFAULT_ICON_SIZE_PX = 96

    private val lock = Any()
    private val cache = LruCache<String, ImageBitmap>(MAX_CACHED_ICONS)

    fun getCached(packageName: String): ImageBitmap? = synchronized(lock) {
        cache.get(packageName)
    }

    fun evictAll() {
        synchronized(lock) {
            cache.evictAll()
        }
    }

    suspend fun loadIcon(
        context: Context,
        packageName: String,
        fallbackDrawable: Drawable? = null,
        maxSizePx: Int = DEFAULT_ICON_SIZE_PX
    ): ImageBitmap? {
        getCached(packageName)?.let { return it }
        return withContext(Dispatchers.IO) {
            getCached(packageName)?.let { return@withContext it }
            val drawable = fallbackDrawable ?: runCatching {
                context.packageManager.getApplicationIcon(packageName)
            }.getOrNull() ?: return@withContext null

            val bitmap = runCatching {
                rasterizeDrawableCapped(drawable, maxSizePx)
            }.getOrNull()?.asImageBitmap() ?: return@withContext null

            synchronized(lock) {
                cache.put(packageName, bitmap)
            }
            bitmap
        }
    }

    private fun rasterizeDrawableCapped(drawable: Drawable, maxSizePx: Int): Bitmap {
        val targetMax = maxSizePx.coerceIn(32, 160)
        if (drawable is BitmapDrawable) {
            val src = drawable.bitmap
            if (src != null && !src.isRecycled) {
                val maxDim = maxOf(src.width, src.height)
                if (maxDim in 1..targetMax) {
                    return src
                }
                if (maxDim > targetMax) {
                    val scale = targetMax.toFloat() / maxDim.toFloat()
                    val w = (src.width * scale).toInt().coerceAtLeast(1)
                    val h = (src.height * scale).toInt().coerceAtLeast(1)
                    return Bitmap.createScaledBitmap(src, w, h, true)
                }
            }
        }
        val rawW = drawable.intrinsicWidth.takeIf { it > 0 } ?: targetMax
        val rawH = drawable.intrinsicHeight.takeIf { it > 0 } ?: targetMax
        val scale = if (maxOf(rawW, rawH) > targetMax) {
            targetMax.toFloat() / maxOf(rawW, rawH).toFloat()
        } else {
            1f
        }
        val w = (rawW * scale).toInt().coerceIn(1, targetMax)
        val h = (rawH * scale).toInt().coerceIn(1, targetMax)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, w, h)
        drawable.draw(canvas)
        return bitmap
    }
}

@Composable
fun rememberAppIconBitmap(
    packageName: String,
    fallbackDrawable: Drawable? = null,
    maxSizePx: Int = AppIconCache.DEFAULT_ICON_SIZE_PX
): ImageBitmap? {
    val context = LocalContext.current
    val initial = AppIconCache.getCached(packageName)
    var icon by remember(packageName, fallbackDrawable) {
        mutableStateOf<ImageBitmap?>(initial)
    }
    LaunchedEffect(packageName, fallbackDrawable, maxSizePx) {
        if (icon == null) {
            icon = AppIconCache.loadIcon(
                context = context,
                packageName = packageName,
                fallbackDrawable = fallbackDrawable,
                maxSizePx = maxSizePx
            )
        }
    }
    return icon
}
