package com.tvapplock.data

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import com.tvapplock.service.AppLockAccessibilityService

object AppLockSession {

    @Volatile
    var unlockedPackage: String? = null
        private set

    @Volatile
    var isLockScreenVisible: Boolean = false

    @Volatile
    var lastLockLaunchTimeMs: Long = 0L

    fun markUnlocked(packageName: String) {
        unlockedPackage = packageName
    }

    fun clearUnlocked() {
        unlockedPackage = null
    }

    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val expected = ComponentName(context, AppLockAccessibilityService::class.java)
        val expectedShort = expected.flattenToShortString()
        val expectedFull = expected.flattenToString()

        return enabledServices
            .split(':')
            .any { entry ->
                entry.equals(expectedShort, ignoreCase = true) ||
                    entry.equals(expectedFull, ignoreCase = true)
            }
    }
}
