package com.infinityfe.app.display

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings

class HomeLauncherManager(private val context: Context) {

    private val aliasComponent: ComponentName
        get() = ComponentName(context.packageName, "com.infinityfe.app.HomeLauncherAlias")

    fun isHomeAliasEnabled(): Boolean {
        val state = context.packageManager.getComponentEnabledSetting(aliasComponent)
        return state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
    }

    fun setHomeAliasEnabled(enabled: Boolean) {
        val newState = if (enabled) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } else {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        context.packageManager.setComponentEnabledSetting(
            aliasComponent,
            newState,
            PackageManager.DONT_KILL_APP
        )
    }

    fun openSystemHomeSettings() {
        val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
