package com.infinityfe.app.display

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings

fun isHomeOrSecondaryHomeIntent(
    action: String?,
    categories: Set<String>?
): Boolean {
    if (action != Intent.ACTION_MAIN || categories == null) return false
    return categories.contains(Intent.CATEGORY_HOME) ||
        categories.contains(Intent.CATEGORY_SECONDARY_HOME)
}

fun shouldUpdateSecondaryHomeAliasState(
    enableSecondaryHome: Boolean,
    currentComponentState: Int
): Int? {
    return if (enableSecondaryHome) {
        if (currentComponentState == PackageManager.COMPONENT_ENABLED_STATE_DISABLED ||
            currentComponentState == PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER
        ) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } else {
            null
        }
    } else {
        if (currentComponentState != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        } else {
            null
        }
    }
}

class HomeLauncherManager(private val context: Context) {

    /**
     * Returns true when Infinity-FE is currently selected as Android's active default Home app.
     */
    fun isDefaultHomeLauncher(): Boolean = runCatching {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        val resolveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.resolveActivity(
                homeIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        resolveInfo?.activityInfo?.packageName == context.packageName
    }.getOrDefault(false)

    fun syncSecondaryHomeComponentEnabled(enableSecondaryHome: Boolean) {
        runCatching {
            val component = ComponentName(context.packageName, SECONDARY_HOME_ALIAS_CLASS_NAME)
            val pm = context.packageManager
            val currentState = pm.getComponentEnabledSetting(component)
            val nextState = shouldUpdateSecondaryHomeAliasState(enableSecondaryHome, currentState)
            if (nextState != null) {
                pm.setComponentEnabledSetting(component, nextState, PackageManager.DONT_KILL_APP)
            }
        }
    }

    fun openSystemHomeSettings(
        launchContext: Context = context,
        targetDisplayId: Int? = null
    ): Boolean {
        val primary = Intent(Settings.ACTION_HOME_SETTINGS)
        if (startExternalActivityOnDisplay(launchContext, primary, targetDisplayId = targetDisplayId)) {
            return true
        }
        val fallback = Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
        return startExternalActivityOnDisplay(launchContext, fallback, targetDisplayId = targetDisplayId)
    }

    companion object {
        const val SECONDARY_HOME_ALIAS_CLASS_NAME = "com.infinityfe.app.SecondaryHomeLauncherAlias"
    }
}
