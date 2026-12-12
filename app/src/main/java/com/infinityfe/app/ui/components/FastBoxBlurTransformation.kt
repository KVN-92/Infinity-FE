package com.infinityfe.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import coil.size.Size
import coil.transform.Transformation

/**
 * Zero-GPU-cost ambient backdrop blur transformation for Coil.
 * Runs a fast 2-pass separable integer box blur once on a tiny pre-downsampled bitmap (e.g. 48×48)
 * on Coil's IO decoder thread and caches the resulting ~9 KB soft-diffused bitmap in memory.
 */
class FastBoxBlurTransformation(
    private val radius: Int = 4,
    private val passes: Int = 2
) : Transformation {

    override val cacheKey: String = "infinity_fast_box_blur_r${radius}_p$passes"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap {
        val safeRadius = radius.coerceIn(1, 16)
        val safePasses = passes.coerceIn(1, 3)
        val w = input.width
        val h = input.height
        if (w <= 2 || h <= 2) return input

        val work = if (input.config == Bitmap.Config.ARGB_8888 && input.isMutable) {
            input
        } else {
            input.copy(Bitmap.Config.ARGB_8888, true) ?: return input
        }

        val pixels = IntArray(w * h)
        val scratch = IntArray(w * h)
        work.getPixels(pixels, 0, w, 0, 0, w, h)

        repeat(safePasses) {
            boxBlurHorizontal(pixels, scratch, w, h, safeRadius)
            boxBlurVertical(scratch, pixels, w, h, safeRadius)
        }

        work.setPixels(pixels, 0, w, 0, 0, w, h)
        return work
    }

    private fun boxBlurHorizontal(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int) {
        val window = r * 2 + 1
        for (y in 0 until h) {
            val rowOffset = y * w
            var aSum = 0
            var rSum = 0
            var gSum = 0
            var bSum = 0

            for (dx in -r..r) {
                val px = src[rowOffset + dx.coerceIn(0, w - 1)]
                aSum += (px ushr 24) and 0xFF
                rSum += (px ushr 16) and 0xFF
                gSum += (px ushr 8) and 0xFF
                bSum += px and 0xFF
            }

            for (x in 0 until w) {
                dst[rowOffset + x] = ((aSum / window) shl 24) or
                    ((rSum / window) shl 16) or
                    ((gSum / window) shl 8) or
                    (bSum / window)

                val outIdx = (x - r).coerceIn(0, w - 1)
                val inIdx = (x + r + 1).coerceIn(0, w - 1)
                val pOut = src[rowOffset + outIdx]
                val pIn = src[rowOffset + inIdx]

                aSum += ((pIn ushr 24) and 0xFF) - ((pOut ushr 24) and 0xFF)
                rSum += ((pIn ushr 16) and 0xFF) - ((pOut ushr 16) and 0xFF)
                gSum += ((pIn ushr 8) and 0xFF) - ((pOut ushr 8) and 0xFF)
                bSum += (pIn and 0xFF) - (pOut and 0xFF)
            }
        }
    }

    private fun boxBlurVertical(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int) {
        val window = r * 2 + 1
        for (x in 0 until w) {
            var aSum = 0
            var rSum = 0
            var gSum = 0
            var bSum = 0

            for (dy in -r..r) {
                val px = src[dy.coerceIn(0, h - 1) * w + x]
                aSum += (px ushr 24) and 0xFF
                rSum += (px ushr 16) and 0xFF
                gSum += (px ushr 8) and 0xFF
                bSum += px and 0xFF
            }

            for (y in 0 until h) {
                dst[y * w + x] = ((aSum / window) shl 24) or
                    ((rSum / window) shl 16) or
                    ((gSum / window) shl 8) or
                    (bSum / window)

                val outY = (y - r).coerceIn(0, h - 1)
                val inY = (y + r + 1).coerceIn(0, h - 1)
                val pOut = src[outY * w + x]
                val pIn = src[inY * w + x]

                aSum += ((pIn ushr 24) and 0xFF) - ((pOut ushr 24) and 0xFF)
                rSum += ((pIn ushr 16) and 0xFF) - ((pOut ushr 16) and 0xFF)
                gSum += ((pIn ushr 8) and 0xFF) - ((pOut ushr 8) and 0xFF)
                bSum += (pIn and 0xFF) - (pOut and 0xFF)
            }
        }
    }
}

private val SharedAmbientBlurTransformation = FastBoxBlurTransformation(radius = 4, passes = 2)

/**
 * Builds a Coil [ImageRequest] pre-blurred once on a tiny 48×48 bitmap (~9 KB) so Display 1
 * ambient backdrops render with zero real-time GPU blur shader passes.
 */
fun blurredAmbientBackdropRequest(
    context: Context,
    pathOrUri: String?,
    crossfadeMs: Int = 160
): ImageRequest? {
    val model = artworkModel(pathOrUri) ?: return null
    return ImageRequest.Builder(context)
        .data(model)
        .size(48, 48)
        .precision(Precision.INEXACT)
        .allowHardware(false) // Software decode required once for CPU box blur on 48×48
        .transformations(SharedAmbientBlurTransformation)
        .crossfade(crossfadeMs)
        .memoryCachePolicy(CachePolicy.ENABLED)
        .diskCachePolicy(CachePolicy.ENABLED)
        .build()
}
