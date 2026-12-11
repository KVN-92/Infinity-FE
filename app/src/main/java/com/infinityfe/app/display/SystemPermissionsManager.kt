package com.infinityfe.app.display

import android.Manifest
import android.annotation.SuppressLint
import android.app.AppOpsManager
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

data class SystemPermissionsStatus(
    val defaultHomeLauncher: Boolean = false,
    val allFilesAccess: Boolean = false,
    val displayOverOtherApps: Boolean = false,
    val usageStatsAccess: Boolean = false,
    val notifications: Boolean = false,
    val unrestrictedBattery: Boolean = false
) {
    val grantedCount: Int
        get() = listOf(
            defaultHomeLauncher,
            allFilesAccess,
            displayOverOtherApps,
            usageStatsAccess,
            notifications,
            unrestrictedBattery
        ).count { it }

    val totalCount: Int
        get() = 6

    val requiredMissingCount: Int
        get() = if (allFilesAccess) 0 else 1

    fun wizardPermMask(): Int {
        var mask = 0
        if (allFilesAccess) mask = mask or 1
        if (displayOverOtherApps) mask = mask or 2
        if (usageStatsAccess) mask = mask or 4
        if (notifications) mask = mask or 8
        if (unrestrictedBattery) mask = mask or 16
        return mask
    }
}

class SystemPermissionsManager(
    private val context: Context,
    private val homeLauncherManager: HomeLauncherManager
) {

    fun snapshot(): SystemPermissionsStatus = SystemPermissionsStatus(
        defaultHomeLauncher = isDefaultHomeLauncher(),
        allFilesAccess = isAllFilesAccessGranted(),
        displayOverOtherApps = isDisplayOverOtherAppsGranted(),
        usageStatsAccess = isUsageStatsAccessGranted(),
        notifications = isNotificationsGranted(),
        unrestrictedBattery = isUnrestrictedBatteryGranted()
    )

    fun isDefaultHomeLauncher(): Boolean {
        val roleHeld = runCatching {
            val roleManager = context.getSystemService(RoleManager::class.java)
            roleManager != null &&
                roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                roleManager.isRoleHeld(RoleManager.ROLE_HOME)
        }.getOrDefault(false)
        return roleHeld || homeLauncherManager.isDefaultHomeLauncher()
    }

    fun createHomeRoleRequestIntent(): Intent? = runCatching {
        val roleManager = context.getSystemService(RoleManager::class.java)
        if (roleManager != null &&
            roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
            !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
        ) {
            roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
        } else {
            null
        }
    }.getOrNull()

    fun openSystemHomeSettings(
        launchContext: Context = context,
        targetDisplayId: Int? = null
    ): Boolean {
        return homeLauncherManager.openSystemHomeSettings(
            launchContext = launchContext,
            targetDisplayId = targetDisplayId
        )
    }

    fun isAllFilesAccessGranted(): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }.getOrDefault(false)

    fun openAllFilesAccessSettings(
        launchContext: Context = context,
        targetDisplayId: Int? = null
    ): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val primary = Intent(
                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.parse("package:${context.packageName}")
            )
            if (startExternalActivityOnDisplay(launchContext, primary, targetDisplayId = targetDisplayId)) {
                return true
            }
            val fallback = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
            return startExternalActivityOnDisplay(launchContext, fallback, targetDisplayId = targetDisplayId)
        }
        return openAppDetailsSettings(launchContext, targetDisplayId)
    }

    fun isDisplayOverOtherAppsGranted(): Boolean = runCatching {
        Settings.canDrawOverlays(context)
    }.getOrDefault(false)

    fun openOverlayPermissionSettings(
        launchContext: Context = context,
        targetDisplayId: Int? = null
    ): Boolean {
        val primary = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        )
        if (startExternalActivityOnDisplay(launchContext, primary, targetDisplayId = targetDisplayId)) {
            return true
        }
        val fallback = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
        return startExternalActivityOnDisplay(launchContext, fallback, targetDisplayId = targetDisplayId)
    }

    fun isUsageStatsAccessGranted(): Boolean = runCatching {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            ?: return@runCatching false
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        when (mode) {
            AppOpsManager.MODE_ALLOWED -> true
            AppOpsManager.MODE_DEFAULT -> ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.PACKAGE_USAGE_STATS
            ) == PackageManager.PERMISSION_GRANTED
            else -> false
        }
    }.getOrDefault(false)

    fun openUsageStatsSettings(
        launchContext: Context = context,
        targetDisplayId: Int? = null
    ): Boolean {
        val primary = Intent(
            Settings.ACTION_USAGE_ACCESS_SETTINGS,
            Uri.parse("package:${context.packageName}")
        )
        if (startExternalActivityOnDisplay(launchContext, primary, targetDisplayId = targetDisplayId)) {
            return true
        }
        val fallback = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
        return startExternalActivityOnDisplay(launchContext, fallback, targetDisplayId = targetDisplayId)
    }

    fun isNotificationsGranted(): Boolean = runCatching {
        val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }.getOrDefault(false)

    fun openNotificationSettings(
        launchContext: Context = context,
        targetDisplayId: Int? = null
    ): Boolean {
        val primary = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
        if (startExternalActivityOnDisplay(launchContext, primary, targetDisplayId = targetDisplayId)) {
            return true
        }
        return openAppDetailsSettings(launchContext, targetDisplayId)
    }

    fun isUnrestrictedBatteryGranted(): Boolean = runCatching {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        pm?.isIgnoringBatteryOptimizations(context.packageName) == true
    }.getOrDefault(false)

    @SuppressLint("BatteryLife")
    fun openUnrestrictedBatterySettings(
        launchContext: Context = context,
        targetDisplayId: Int? = null
    ): Boolean {
        if (!isUnrestrictedBatteryGranted()) {
            val primary = Intent(
                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Uri.parse("package:${context.packageName}")
            )
            if (startExternalActivityOnDisplay(launchContext, primary, targetDisplayId = targetDisplayId)) {
                return true
            }
            return openBatteryOptimizationListFallback(launchContext, targetDisplayId)
        }
        return openBatteryOptimizationListFallback(launchContext, targetDisplayId)
    }

    private fun openBatteryOptimizationListFallback(
        launchContext: Context,
        targetDisplayId: Int?
    ): Boolean {
        val fallback = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        if (startExternalActivityOnDisplay(launchContext, fallback, targetDisplayId = targetDisplayId)) {
            return true
        }
        return openAppDetailsSettings(launchContext, targetDisplayId)
    }

    private fun openAppDetailsSettings(
        launchContext: Context,
        targetDisplayId: Int?
    ): Boolean {
        val details = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}")
        )
        return startExternalActivityOnDisplay(launchContext, details, targetDisplayId = targetDisplayId)
    }
}
