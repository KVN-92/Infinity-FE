package com.infinityfe.app.data.repository

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
import com.infinityfe.app.data.db.AppPreferenceDao
import com.infinityfe.app.data.db.AppPreferenceEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext

data class AndroidAppInfo(
    val packageName: String,
    val label: String,
    val isGame: Boolean,
    val icon: Drawable?,
    val isFavorite: Boolean,
    val isHidden: Boolean,
    val isPinnedGame: Boolean,
    val preferredDisplayMode: String,
    val launchCount: Int,
    val lastLaunchedAt: Long
)

class AndroidAppsRepository(
    private val context: Context,
    private val appPreferenceDao: AppPreferenceDao
) {
    private val installedAppsFlow = MutableStateFlow<List<RawApp>>(emptyList())

    private data class RawApp(
        val packageName: String,
        val label: String,
        val isGame: Boolean,
        val icon: Drawable?
    )

    val appsFlow: Flow<List<AndroidAppInfo>> = combine(
        installedAppsFlow,
        appPreferenceDao.observeAll()
    ) { installed, prefs ->
        val prefMap = prefs.associateBy { it.packageName }
        installed.map { raw ->
            val pref = prefMap[raw.packageName]
            AndroidAppInfo(
                packageName = raw.packageName,
                label = raw.label,
                isGame = raw.isGame || (pref?.isPinnedGame == true),
                icon = raw.icon,
                isFavorite = pref?.isFavorite ?: false,
                isHidden = pref?.isHidden ?: false,
                isPinnedGame = pref?.isPinnedGame ?: false,
                preferredDisplayMode = pref?.preferredDisplayMode ?: "AUTO",
                launchCount = pref?.launchCount ?: 0,
                lastLaunchedAt = pref?.lastLaunchedAt ?: 0L
            )
        }
    }

    suspend fun refreshInstalledApps() = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val selfPkg = context.packageName
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(launcherIntent, 0)
        }

        val seen = HashSet<String>()
        val result = ArrayList<RawApp>(resolveInfos.size)
        for (ri in resolveInfos) {
            val appInfo = ri.activityInfo?.applicationInfo ?: continue
            val pkg = appInfo.packageName ?: continue
            if (pkg == selfPkg || !seen.add(pkg)) continue

            val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault(pkg)
            val icon = runCatching { ri.loadIcon(pm) }.getOrNull()
            val isGame = appInfo.category == ApplicationInfo.CATEGORY_GAME ||
                @Suppress("DEPRECATION")
                ((appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0)

            result += RawApp(
                packageName = pkg,
                label = label,
                isGame = isGame,
                icon = icon
            )
        }

        installedAppsFlow.value = result.sortedBy { it.label.lowercase() }
    }

    suspend fun toggleFavorite(packageName: String) {
        val current = appPreferenceDao.getByPackage(packageName) ?: AppPreferenceEntity(packageName)
        appPreferenceDao.upsert(current.copy(isFavorite = !current.isFavorite))
    }

    suspend fun toggleHidden(packageName: String) {
        val current = appPreferenceDao.getByPackage(packageName) ?: AppPreferenceEntity(packageName)
        appPreferenceDao.upsert(current.copy(isHidden = !current.isHidden))
    }

    suspend fun togglePinnedGame(packageName: String) {
        val current = appPreferenceDao.getByPackage(packageName) ?: AppPreferenceEntity(packageName)
        appPreferenceDao.upsert(current.copy(isPinnedGame = !current.isPinnedGame))
    }

    suspend fun setPreferredDisplayMode(packageName: String, mode: String) {
        val current = appPreferenceDao.getByPackage(packageName) ?: AppPreferenceEntity(packageName)
        appPreferenceDao.upsert(current.copy(preferredDisplayMode = mode))
    }

    suspend fun recordLaunch(packageName: String) {
        val current = appPreferenceDao.getByPackage(packageName) ?: AppPreferenceEntity(packageName)
        appPreferenceDao.upsert(
            current.copy(
                launchCount = current.launchCount + 1,
                lastLaunchedAt = System.currentTimeMillis()
            )
        )
    }
}
