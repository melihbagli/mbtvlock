package com.tvapplock

import android.app.Application
import com.tvapplock.data.AppLockPrefs

class TVAppLockApplication : Application() {
    lateinit var prefs: AppLockPrefs
        private set

    override fun onCreate() {
        super.onCreate()
        prefs = AppLockPrefs(this)
    }
}
