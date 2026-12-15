package com.infinityfe.app

import android.app.Activity
import android.app.Application
import android.content.ComponentCallbacks2
import android.os.Bundle
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.infinityfe.app.diagnostics.CrashRecoveryCoordinator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

class InfinityApplication : Application(), ImageLoaderFactory {

    @Volatile
    private var _container: AppContainer? = null

    val container: AppContainer
        get() = _container ?: throw IllegalStateException(
            "AppContainer unavailable",
            startupFailure
        )

    @Volatile
    var startupFailure: Throwable? = null
        private set

    override fun onCreate() {
        super.onCreate()
        if (CrashRecoveryCoordinator.isCrashRecoveryProcess(this)) {
            return
        }

        CrashRecoveryCoordinator.installEarlyHandler(this)

        try {
            val created = AppContainer(this)
            CrashRecoveryCoordinator.attachDiagnosticsStore(created.diagnosticsLogStore)
            if (CrashRecoveryCoordinator.consumePendingUiReset(this)) {
                runBlocking(Dispatchers.IO) {
                    runCatching { created.settingsRepository.resetUiAndDisplayPreferences() }
                }
            }
            _container = created
            registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
                override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
                    _container?.registerActivityCreated(activity)
                }

                override fun onActivityStarted(activity: Activity) = Unit
                override fun onActivityResumed(activity: Activity) {
                    _container?.updateResumedActivity(activity)
                }

                override fun onActivityPaused(activity: Activity) {
                    _container?.clearResumedActivity(activity)
                }

                override fun onActivityStopped(activity: Activity) = Unit
                override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
                override fun onActivityDestroyed(activity: Activity) {
                    _container?.registerActivityDestroyed(activity)
                }
            })
        } catch (t: Throwable) {
            startupFailure = t
            CrashRecoveryCoordinator.captureSnapshot(
                context = this,
                threadName = Thread.currentThread().name,
                throwable = t
            )
        }
    }

    fun redirectToCrashRecoveryIfNeeded(activity: Activity): Boolean {
        if (_container != null) return false
        val err = startupFailure ?: IllegalStateException("Application container failed to initialize")
        return CrashRecoveryCoordinator.recordStartupFailureAndRedirect(activity, err)
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            _container?.trimMemoryCaches(
                aggressive = level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN
            )
        }
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .okHttpClient { _container?.sharedHttpClient ?: okhttp3.OkHttpClient() }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.14)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("coil_artwork_cache"))
                    .maxSizeBytes(150L * 1024L * 1024L)
                    .build()
            }
            .crossfade(160)
            .respectCacheHeaders(false)
            .allowRgb565(true)
            .build()
    }
}
