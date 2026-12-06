package com.infinityfe.app

import android.app.Application

class InfinityApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.diagnosticsLogStore.installCrashHandler()
    }
}
