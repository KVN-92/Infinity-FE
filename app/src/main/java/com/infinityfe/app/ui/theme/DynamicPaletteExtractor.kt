package com.infinityfe.app.ui.theme

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import android.util.LruCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

object DynamicPaletteExtractor {

    private val parsedHexCache = ConcurrentHashMap<String, Color>()
    private val extractedAccentCache = LruCache<String, Long>(256)

    fun parseColorSafe(hex: String?, fallback: Color = InfinityColors.DefaultAccent): Color {
        if (hex.isNullOrBlank()) return fallback
        val normalized = hex.trim()
        parsedHexCache[normalized]?.let { return it }
        return runCatching {
            Color(android.graphics.Color.parseColor(normalized)).also { parsed ->
                if (parsedHexCache.size < 256) {
                    parsedHexCache[normalized] = parsed
                }
            }
        }.getOrDefault(fallback)
    }

    fun parseColorArgb(hex: String?, fallbackArgb: Long = InfinityColors.DefaultAccentArgb): Long {
        val parsed = parseColorSafe(hex, Color(fallbackArgb))
        return parsed.toArgb().toLong() and 0xFFFFFFFFL
    }

    fun peekCachedAccentArgb(imagePathOrUri: String?): Long? {
        if (imagePathOrUri.isNullOrBlank()) return null
        return synchronized(extractedAccentCache) {
            extractedAccentCache.get(imagePathOrUri)
        }
    }

    /**
     * Extracts a tasteful, desaturated ambient tint from cover artwork for the subtle
     * Local Library radial backdrop wash while leaving all UI chrome locked to the user's accent.
     */
    suspend fun extractAccentArgb(
        context: Context,
        imagePathOrUri: String?,
        fallbackHex: String,
        dynamicEnabled: Boolean
    ): Long {
        val fallbackArgb = parseColorArgb(fallbackHex)
        if (!dynamicEnabled || imagePathOrUri.isNullOrBlank()) {
            return fallbackArgb
        }

        peekCachedAccentArgb(imagePathOrUri)?.let { return it }
        val cacheKey = imagePathOrUri

        return withContext(Dispatchers.IO) {
            val dataModel: Any = if (imagePathOrUri.startsWith("/")) File(imagePathOrUri) else imagePathOrUri
            val loader = context.imageLoader
            val request = ImageRequest.Builder(context)
                .data(dataModel)
                .size(128, 128)
                .allowHardware(false)
                .build()

            val result = runCatching { loader.execute(request) }.getOrNull()
            val bitmap = (result as? SuccessResult)?.drawable?.let { drawable ->
                (drawable as? BitmapDrawable)?.bitmap
            }
            if (bitmap == null) {
                return@withContext fallbackArgb
            }

            val palette = Palette.from(bitmap).maximumColorCount(16).generate()
            val rawRgb = palette.vibrantSwatch?.rgb
                ?: palette.lightVibrantSwatch?.rgb
                ?: palette.mutedSwatch?.rgb
                ?: palette.lightMutedSwatch?.rgb
                ?: palette.dominantSwatch?.rgb
                ?: fallbackArgb.toInt()

            val resolved = softenBackdropTint(rawRgb).toLong() and 0xFFFFFFFFL
            synchronized(extractedAccentCache) {
                extractedAccentCache.put(cacheKey, resolved)
            }
            resolved
        }
    }

    private fun softenBackdropTint(argb: Int): Int {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(argb, hsl)
        // Keep saturation vivid enough for lush atmospheric color pools over matte obsidian glass
        hsl[1] = hsl[1].coerceIn(0.45f, 0.84f)
        hsl[2] = hsl[2].coerceIn(0.48f, 0.66f)
        return ColorUtils.HSLToColor(hsl)
    }
}
