package com.infinityfe.app.display

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.view.Display
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class DisplayDescriptor(
    val id: Int,
    val name: String,
    val widthPx: Int,
    val heightPx: Int,
    val refreshRateHz: Float,
    val densityDpi: Int,
    val isDefault: Boolean,
    val isPresentation: Boolean,
    val isOn: Boolean = true
) {
    val landscapeWidthPx: Int
        get() = maxOf(widthPx, heightPx)

    val landscapeHeightPx: Int
        get() = minOf(widthPx, heightPx)

    val landscapeAspectRatio: Float
        get() = if (landscapeHeightPx > 0) landscapeWidthPx.toFloat() / landscapeHeightPx.toFloat() else 0f

    val aspectLabel: String
        get() {
            if (landscapeHeightPx <= 0) return ""
            val ratio = landscapeAspectRatio
            return when {
                ratio >= 1.70f -> "16:9"
                ratio in 1.10f..1.20f -> "31:27 (1.15:1)"
                ratio in 1.30f..1.40f -> "4:3"
                else -> String.format(Locale.US, "%.2f:1", ratio)
            }
        }
}

data class DisplayTopology(
    val allDisplays: List<DisplayDescriptor> = emptyList(),
    val primaryDisplay: DisplayDescriptor? = null,
    val secondaryDisplay: DisplayDescriptor? = null
) {
    val hasDualDisplays: Boolean
        get() = secondaryDisplay != null
}

fun resolveSecondaryDisplay(
    displays: List<DisplayDescriptor>,
    preferredDisplayId: Int?
): DisplayDescriptor? {
    val nonDefault = displays.filter { !it.isDefault }
    if (nonDefault.isEmpty()) return null
    if (preferredDisplayId != null) {
        val preferred = nonDefault.firstOrNull { it.id == preferredDisplayId }
        if (preferred != null) return preferred
    }
    return nonDefault.firstOrNull { it.isOn } ?: nonDefault.firstOrNull()
}

fun resolveTargetSecondaryDisplay(
    topology: DisplayTopology,
    hostDisplayId: Int
): DisplayDescriptor? {
    if (topology.allDisplays.size < 2) return null
    val preferred = topology.secondaryDisplay
    if (preferred != null && preferred.id != hostDisplayId) return preferred
    val others = topology.allDisplays.filter { it.id != hostDisplayId }
    return others.firstOrNull { it.isOn } ?: others.firstOrNull()
}

class DisplayTopologyManager(private val context: Context) {

    private val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private var preferredSecondaryId: Int? = null

    private val _topology = MutableStateFlow(buildTopology())
    val topology: StateFlow<DisplayTopology> = _topology.asStateFlow()

    private val listener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = refresh()
        override fun onDisplayRemoved(displayId: Int) = refresh()
        override fun onDisplayChanged(displayId: Int) = refresh()
    }

    init {
        runCatching { displayManager?.registerDisplayListener(listener, mainHandler) }
        refresh()
    }

    fun setPreferredSecondaryDisplayId(displayId: Int?) {
        preferredSecondaryId = displayId
        refresh()
    }

    fun refresh() {
        _topology.value = buildTopology()
    }

    fun isDisplayActive(displayId: Int): Boolean {
        val display = runCatching { displayManager?.getDisplay(displayId) }.getOrNull() ?: return false
        return display.state != Display.STATE_OFF
    }

    private fun buildTopology(): DisplayTopology {
        val rawDisplays = runCatching { displayManager?.displays }.getOrNull().orEmpty()
        val descriptors = rawDisplays.mapNotNull { display ->
            runCatching {
                val mode = display.mode
                val displayMetrics = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    runCatching { context.createDisplayContext(display).resources.displayMetrics }.getOrNull()
                } else {
                    DisplayMetrics().also { m ->
                        @Suppress("DEPRECATION")
                        display.getRealMetrics(m)
                    }
                }
                val rawW = mode?.physicalWidth?.takeIf { it > 0 } ?: displayMetrics?.widthPixels ?: 0
                val rawH = mode?.physicalHeight?.takeIf { it > 0 } ?: displayMetrics?.heightPixels ?: 0
                val width = maxOf(rawW, rawH)
                val height = minOf(rawW, rawH)
                val refresh = mode?.refreshRate ?: display.refreshRate
                val dpi = displayMetrics?.densityDpi?.takeIf { it > 0 } ?: DisplayMetrics.DENSITY_DEFAULT

                DisplayDescriptor(
                    id = display.displayId,
                    name = display.name ?: "Display ${display.displayId}",
                    widthPx = width,
                    heightPx = height,
                    refreshRateHz = refresh,
                    densityDpi = dpi,
                    isDefault = display.displayId == Display.DEFAULT_DISPLAY,
                    isPresentation = (display.flags and Display.FLAG_PRESENTATION) != 0,
                    isOn = display.state != Display.STATE_OFF
                )
            }.getOrNull()
        }

        val primary = descriptors.firstOrNull { it.isDefault } ?: descriptors.firstOrNull()
        val secondary = resolveSecondaryDisplay(descriptors, preferredSecondaryId)
        return DisplayTopology(
            allDisplays = descriptors,
            primaryDisplay = primary,
            secondaryDisplay = secondary
        )
    }

    fun release() {
        runCatching { displayManager?.unregisterDisplayListener(listener) }
    }
}
