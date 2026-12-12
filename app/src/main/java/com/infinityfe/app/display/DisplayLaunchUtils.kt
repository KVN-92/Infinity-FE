package com.infinityfe.app.display

import android.app.Activity
import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.Display
import androidx.core.app.ActivityOptionsCompat

internal fun resolveActivityDisplayId(context: Context): Int? {
    if (context !is Activity) return null
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        runCatching { context.display?.displayId }.getOrNull()
    } else {
        @Suppress("DEPRECATION")
        runCatching { context.windowManager.defaultDisplay?.displayId }.getOrNull()
    }
}

internal fun shouldAddNewTaskFlag(
    isActivityContext: Boolean,
    hostDisplayId: Int?,
    targetDisplayId: Int?
): Boolean {
    if (!isActivityContext) return true
    return targetDisplayId != null &&
        targetDisplayId != Display.INVALID_DISPLAY &&
        hostDisplayId != null &&
        targetDisplayId != hostDisplayId
}

internal fun buildLaunchDisplayBundle(targetDisplayId: Int?): Bundle? {
    if (targetDisplayId == null || targetDisplayId == Display.INVALID_DISPLAY) return null
    return runCatching {
        ActivityOptions.makeBasic().setLaunchDisplayId(targetDisplayId).toBundle()
    }.getOrNull()
}

internal fun launchDisplayActivityOptionsCompat(targetDisplayId: Int?): ActivityOptionsCompat? {
    if (targetDisplayId == null || targetDisplayId == Display.INVALID_DISPLAY) return null
    return object : ActivityOptionsCompat() {
        override fun toBundle(): Bundle? = buildLaunchDisplayBundle(targetDisplayId)
    }
}

internal fun startExternalActivityOnDisplay(
    launchContext: Context,
    intent: Intent,
    targetDisplayId: Int? = null,
    forceNewTask: Boolean = false
): Boolean {
    val hostDisplayId = resolveActivityDisplayId(launchContext)
    val effectiveTargetDisplayId = targetDisplayId?.takeIf { it != Display.INVALID_DISPLAY } ?: hostDisplayId
    if (forceNewTask || shouldAddNewTaskFlag(launchContext is Activity, hostDisplayId, effectiveTargetDisplayId)) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val options = buildLaunchDisplayBundle(effectiveTargetDisplayId)
    return try {
        if (options != null) {
            try {
                launchContext.startActivity(intent, options)
            } catch (_: SecurityException) {
                launchContext.startActivity(intent)
            }
        } else {
            launchContext.startActivity(intent)
        }
        true
    } catch (_: Throwable) {
        false
    }
}

internal data class DisplayModeCandidate(
    val modeId: Int,
    val physicalWidth: Int,
    val physicalHeight: Int,
    val refreshRateHz: Float
)

/**
 * Picks the supported display mode matching the active physical resolution closest to [targetHz]
 * (preferring <= [targetHz] + 1f when available) so 120Hz panels drop cleanly to 60Hz.
 */
internal fun selectPreferred60HzDisplayModeId(
    modes: List<DisplayModeCandidate>,
    currentWidth: Int,
    currentHeight: Int,
    targetHz: Float = 60f
): Int? {
    if (modes.isEmpty()) return null
    val matchingResolution = modes.filter {
        it.physicalWidth == currentWidth && it.physicalHeight == currentHeight
    }.ifEmpty { modes }
    val nearOrBelowCap = matchingResolution.filter { it.refreshRateHz in 45f..(targetHz + 1.5f) }
    val pool = nearOrBelowCap.ifEmpty { matchingResolution }
    return pool.minByOrNull { kotlin.math.abs(it.refreshRateHz - targetHz) }?.modeId
}

/**
 * Caps an Activity window to 60Hz at its native resolution to slash OLED display driver & GPU wattage.
 */
internal fun apply60HzDisplayMode(activity: Activity, targetHz: Float = 60f) {
    runCatching {
        val window = activity.window ?: return
        val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity.display
        } else {
            @Suppress("DEPRECATION")
            activity.windowManager.defaultDisplay
        } ?: return
        val currentMode = display.mode
        val candidates = display.supportedModes.map { mode ->
            DisplayModeCandidate(
                modeId = mode.modeId,
                physicalWidth = mode.physicalWidth,
                physicalHeight = mode.physicalHeight,
                refreshRateHz = mode.refreshRate
            )
        }
        val preferredModeId = selectPreferred60HzDisplayModeId(
            modes = candidates,
            currentWidth = currentMode.physicalWidth,
            currentHeight = currentMode.physicalHeight,
            targetHz = targetHz
        )
        val params = window.attributes
        var changed = false
        if (preferredModeId != null && params.preferredDisplayModeId != preferredModeId) {
            params.preferredDisplayModeId = preferredModeId
            changed = true
        }
        if (kotlin.math.abs(params.preferredRefreshRate - targetHz) > 0.1f) {
            params.preferredRefreshRate = targetHz
            changed = true
        }
        if (changed) {
            window.attributes = params
        }
    }
}

