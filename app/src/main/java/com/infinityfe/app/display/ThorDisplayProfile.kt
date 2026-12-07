package com.infinityfe.app.display

import android.view.Window
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

object AynThorDisplays {
    const val TOP_WIDTH_PX = 1920
    const val TOP_HEIGHT_PX = 1080
    const val TOP_DIAGONAL_INCHES = 6.0f
    const val TOP_REFRESH_HZ = 120f
    const val TOP_ASPECT_RATIO = TOP_WIDTH_PX.toFloat() / TOP_HEIGHT_PX.toFloat()
    const val TOP_NOMINAL_DPI = 420 // ~731x411 dp; at 480dpi = 640x360 dp

    const val BOTTOM_WIDTH_PX = 1240
    const val BOTTOM_HEIGHT_PX = 1080
    const val BOTTOM_DIAGONAL_INCHES = 3.92f
    const val BOTTOM_REFRESH_HZ = 60f
    const val BOTTOM_ASPECT_RATIO = BOTTOM_WIDTH_PX.toFloat() / BOTTOM_HEIGHT_PX.toFloat()
    const val BOTTOM_NOMINAL_DPI = 420 // ~472x411 dp; at 480dpi = 413x360 dp

    const val SPLIT_PREVIEW_TOP_WEIGHT =
        TOP_WIDTH_PX.toFloat() / (TOP_WIDTH_PX + BOTTOM_WIDTH_PX).toFloat()
    const val SPLIT_PREVIEW_BOTTOM_WEIGHT =
        BOTTOM_WIDTH_PX.toFloat() / (TOP_WIDTH_PX + BOTTOM_WIDTH_PX).toFloat()
}

enum class ThorScreenClass(val label: String) {
    TOP_WIDE("16:9 Widescreen Landscape"),
    BOTTOM_COMPACT("31:27 Compact Landscape")
}

enum class ThorHardwareRole(val label: String) {
    THOR_TOP_16_9("AYN Thor Top (6.0\" 16:9)"),
    THOR_BOTTOM_31_27("AYN Thor Bottom (3.92\" 31:27)"),
    EXTERNAL_LANDSCAPE("External Landscape Display")
}

data class ThorDisplayMetrics(
    val widthDp: Int,
    val heightDp: Int,
    val screenClass: ThorScreenClass,
    val aspectRatio: Float,
    val isCompactHeight: Boolean,
    val useTwoPaneLandscape: Boolean,
    val compactHud: Boolean,
    val carouselCardWidthDp: Int,
    val carouselPreviewCoverMaxHeightDp: Int
)

fun computeThorDisplayMetrics(widthDp: Int, heightDp: Int): ThorDisplayMetrics {
    val safeW = widthDp.coerceAtLeast(1)
    val safeH = heightDp.coerceAtLeast(1)
    val aspect = safeW.toFloat() / safeH.toFloat()
    val screenClass = if (aspect >= 1.45f) {
        ThorScreenClass.TOP_WIDE
    } else {
        ThorScreenClass.BOTTOM_COMPACT
    }
    val isCompactHeight = safeH < 440
    val useTwoPaneLandscape = safeW >= 560 && aspect >= 1.38f
    val compactHud = safeW < 540 || safeH < 390
    val carouselCardWidthDp = if (screenClass == ThorScreenClass.TOP_WIDE) {
        (safeW * 0.42f).toInt().coerceIn(220, 320)
    } else {
        (safeW * 0.62f).toInt().coerceIn(200, 272)
    }
    val carouselPreviewCoverMaxHeightDp = when {
        safeH < 370 -> 64
        safeH < 430 -> 82
        else -> 104
    }
    return ThorDisplayMetrics(
        widthDp = safeW,
        heightDp = safeH,
        screenClass = screenClass,
        aspectRatio = aspect,
        isCompactHeight = isCompactHeight,
        useTwoPaneLandscape = useTwoPaneLandscape,
        compactHud = compactHud,
        carouselCardWidthDp = carouselCardWidthDp,
        carouselPreviewCoverMaxHeightDp = carouselPreviewCoverMaxHeightDp
    )
}

fun classifyThorDisplay(descriptor: DisplayDescriptor): ThorHardwareRole {
    val ratio = descriptor.landscapeAspectRatio
    return when {
        ratio in 1.10f..1.22f -> ThorHardwareRole.THOR_BOTTOM_31_27
        descriptor.isDefault && ratio >= 1.65f -> ThorHardwareRole.THOR_TOP_16_9
        else -> ThorHardwareRole.EXTERNAL_LANDSCAPE
    }
}

fun applyImmersiveLandscapeSystemBars(window: Window) {
    applySystemBars(window = window, immersiveHide = true)
}

fun applySystemBars(window: Window, immersiveHide: Boolean) {
    runCatching {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (immersiveHide) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}

data class VerticalTestViewportSizes(
    val sharedWidthDp: Float,
    val topHeightDp: Float,
    val bottomHeightDp: Float
)

fun computeVerticalTestViewports(
    availableWidthDp: Float,
    availableHeightDp: Float,
    dividerDp: Float = 1f
): VerticalTestViewportSizes {
    val safeW = availableWidthDp.coerceAtLeast(1f)
    val safeH = (availableHeightDp - dividerDp).coerceAtLeast(1f)
    val topRatio = AynThorDisplays.TOP_HEIGHT_PX.toFloat() / AynThorDisplays.TOP_WIDTH_PX.toFloat()
    val bottomRatio = AynThorDisplays.BOTTOM_HEIGHT_PX.toFloat() / AynThorDisplays.BOTTOM_WIDTH_PX.toFloat()
    val totalHeightOverWidth = topRatio + bottomRatio
    val sharedWidth = minOf(safeW, safeH / totalHeightOverWidth).coerceAtLeast(1f)
    return VerticalTestViewportSizes(
        sharedWidthDp = sharedWidth,
        topHeightDp = sharedWidth * topRatio,
        bottomHeightDp = sharedWidth * bottomRatio
    )
}
