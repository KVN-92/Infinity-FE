package com.infinityfe.app.display

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings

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
}
