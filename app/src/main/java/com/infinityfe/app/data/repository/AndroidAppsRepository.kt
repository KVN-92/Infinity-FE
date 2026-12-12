package com.infinityfe.app.data.repository

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
import com.infinityfe.app.data.db.AppFolderCrossRef
import com.infinityfe.app.data.db.AppFolderDao
import com.infinityfe.app.data.db.AppFolderEntity
import com.infinityfe.app.data.db.AppPreferenceDao
import com.infinityfe.app.data.db.AppPreferenceEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

data class AndroidAppInfo(
    val packageName: String,
    val label: String,
    val isAutoDetectedGame: Boolean,
    val isGame: Boolean,
    val icon: Drawable? = null,
    val isFavorite: Boolean,
    val isHidden: Boolean,
    val isPinnedGame: Boolean,
    val preferredDisplayMode: String,
    val launchCount: Int,
    val lastLaunchedAt: Long,
    val folderIds: Set<Long> = emptySet(),
    val childAllowedMask: Int = 0,
    val childFavoriteMask: Int = 0
)

class AndroidAppsRepository(
    private val context: Context,
    private val appPreferenceDao: AppPreferenceDao,
    private val appFolderDao: AppFolderDao
) {
    private val installedAppsFlow = MutableStateFlow<List<RawApp>>(emptyList())

    private data class RawApp(
        val packageName: String,
        val label: String,
        val isGame: Boolean,
        val icon: Drawable?
    )

    val foldersFlow: Flow<List<AppFolderEntity>> = appFolderDao.observeAllFolders()

    val appsFlow: Flow<List<AndroidAppInfo>> = combine(
        installedAppsFlow,
        appPreferenceDao.observeAll(),
        appFolderDao.observeAllCrossRefs()
    ) { installed, prefs, crossRefs ->
        val prefMap = prefs.associateBy { it.packageName }
        val folderIdsByPackage = crossRefs.groupBy(
            keySelector = { it.packageName },
            valueTransform = { it.folderId }
        ).mapValues { (_, list) -> list.toSet() }

        installed.map { raw ->
            val pref = prefMap[raw.packageName]
            val pinned = pref?.isPinnedGame ?: false
            AndroidAppInfo(
                packageName = raw.packageName,
                label = raw.label,
                isAutoDetectedGame = raw.isGame,
                isGame = raw.isGame || pinned,
                icon = raw.icon,
                isFavorite = pref?.isFavorite ?: false,
                isHidden = pref?.isHidden ?: false,
                isPinnedGame = pinned,
                preferredDisplayMode = pref?.preferredDisplayMode ?: "AUTO",
                launchCount = pref?.launchCount ?: 0,
                lastLaunchedAt = pref?.lastLaunchedAt ?: 0L,
                folderIds = folderIdsByPackage[raw.packageName].orEmpty(),
                childAllowedMask = pref?.childAllowedMask ?: 0,
                childFavoriteMask = pref?.childFavoriteMask ?: 0
            )
        }
    }.flowOn(Dispatchers.Default)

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
            val isGame = appInfo.category == ApplicationInfo.CATEGORY_GAME ||
                @Suppress("DEPRECATION")
                ((appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0)

            result += RawApp(
                packageName = pkg,
                label = label,
                isGame = isGame,
                icon = null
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

    suspend fun setPinnedGame(packageName: String, pinned: Boolean) {
        val current = appPreferenceDao.getByPackage(packageName) ?: AppPreferenceEntity(packageName)
        if (current.isPinnedGame != pinned) {
            appPreferenceDao.upsert(current.copy(isPinnedGame = pinned))
        }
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

    suspend fun createFolder(name: String, accentHex: String): Long {
        return appFolderDao.insertFolder(
            AppFolderEntity(
                name = name.trim(),
                accentHex = accentHex
            )
        )
    }

    suspend fun renameFolder(folderId: Long, name: String, accentHex: String) {
        appFolderDao.updateFolder(folderId, name.trim(), accentHex)
    }

    suspend fun deleteFolder(folderId: Long) {
        appFolderDao.deleteFolder(folderId)
    }

    suspend fun setAppInFolder(folderId: Long, packageName: String, member: Boolean) {
        if (member) {
            appFolderDao.addAppToFolder(AppFolderCrossRef(folderId = folderId, packageName = packageName))
        } else {
            appFolderDao.removeAppFromFolder(folderId = folderId, packageName = packageName)
        }
    }

    suspend fun setChildAllowedMask(packageName: String, mask: Int) {
        val current = appPreferenceDao.getByPackage(packageName) ?: AppPreferenceEntity(packageName)
        appPreferenceDao.upsert(current.copy(childAllowedMask = mask))
    }

    suspend fun setChildFavoriteMask(packageName: String, mask: Int) {
        val current = appPreferenceDao.getByPackage(packageName) ?: AppPreferenceEntity(packageName)
        appPreferenceDao.upsert(current.copy(childFavoriteMask = mask))
    }
}

fun resolveAppLaunchOnBottomScreen(
    app: AndroidAppInfo,
    explicitOverride: Boolean? = null
): Boolean {
    if (explicitOverride != null) return explicitOverride
    return when (app.preferredDisplayMode.uppercase()) {
        "TOP" -> false
        "BOTTOM" -> true
        else -> !app.isGame
    }
}

fun visibleAppDrawerApps(
    apps: List<AndroidAppInfo>,
    query: String
): List<AndroidAppInfo> {
    val q = query.trim()
    return apps
        .asSequence()
        .filter { !it.isHidden }
        .filter { app ->
            q.isEmpty() ||
                app.label.contains(q, ignoreCase = true) ||
                app.packageName.contains(q, ignoreCase = true)
        }
        .sortedBy { it.label.lowercase() }
        .toList()
}
