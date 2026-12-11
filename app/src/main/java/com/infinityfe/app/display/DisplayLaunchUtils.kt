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
