package com.infinityfe.app.ui.theme

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object DynamicPaletteExtractor {

    fun parseColorSafe(hex: String?, fallback: Color = Color(0xFF38BDF8)): Color {
        if (hex.isNullOrBlank()) return fallback
        return runCatching {
            Color(android.graphics.Color.parseColor(hex.trim()))
        }.getOrDefault(fallback)
    }

    suspend fun extractAccentArgb(
        context: Context,
        imagePathOrUri: String?,
        fallbackHex: String,
        dynamicEnabled: Boolean
    ): Long {
        val fallbackColor = parseColorSafe(fallbackHex)
        if (!dynamicEnabled || imagePathOrUri.isNullOrBlank()) {
            return ensureOledLegible(fallbackColor.toArgb()).toLong() and 0xFFFFFFFFL
        }

        return withContext(Dispatchers.IO) {
            val dataModel: Any = if (imagePathOrUri.startsWith("/")) File(imagePathOrUri) else imagePathOrUri
            val loader = ImageLoader(context)
            val request = ImageRequest.Builder(context)
                .data(dataModel)
                .size(160, 160)
                .allowHardware(false)
                .build()

            val result = runCatching { loader.execute(request) }.getOrNull()
            val bitmap = (result as? SuccessResult)?.drawable?.let { drawable ->
                (drawable as? BitmapDrawable)?.bitmap
            }
            if (bitmap == null) {
                return@withContext ensureOledLegible(fallbackColor.toArgb()).toLong() and 0xFFFFFFFFL
            }

            val palette = Palette.from(bitmap).maximumColorCount(16).generate()
            val rawRgb = palette.vibrantSwatch?.rgb
                ?: palette.lightVibrantSwatch?.rgb
                ?: palette.mutedSwatch?.rgb
                ?: palette.dominantSwatch?.rgb
                ?: fallbackColor.toArgb()

            ensureOledLegible(rawRgb).toLong() and 0xFFFFFFFFL
        }
    }

    private fun ensureOledLegible(argb: Int): Int {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(argb, hsl)
        // Guarantee vividness and legibility against #000000 AMOLED canvas
        if (hsl[1] < 0.45f) hsl[1] = 0.55f
        if (hsl[2] < 0.56f) hsl[2] = 0.60f
        if (hsl[2] > 0.78f) hsl[2] = 0.74f
        return ColorUtils.HSLToColor(hsl)
    }
}
