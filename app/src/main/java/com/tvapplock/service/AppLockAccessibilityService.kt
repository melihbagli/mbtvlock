package com.tvapplock.service

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import com.tvapplock.TVAppLockApplication
import com.tvapplock.data.AppLockPrefs
import com.tvapplock.data.AppLockSession
import com.tvapplock.ui.LockScreenActivity

class AppLockAccessibilityService : AccessibilityService() {

    private lateinit var prefs: AppLockPrefs
    private var imePackages: Set<String> = emptySet()
    private var lastImeRefreshMs: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        prefs = (application as? TVAppLockApplication)?.prefs ?: AppLockPrefs(this)
        AppLockSession.clearUnlocked()
        refreshImePackages()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            return
        }

        val pkg = event.packageName?.toString()?.takeIf { it.isNotBlank() } ?: return

        // Ignore our own app and transient system overlays (volume bar, system dialogs, keyboards)
        if (pkg == packageName || isTransientPackage(pkg)) {
            return
        }

        val currentlyUnlocked = AppLockSession.unlockedPackage
        if (currentlyUnlocked != null && pkg != currentlyUnlocked) {
            // User left the previously unlocked app -> immediately re-lock it
            AppLockSession.clearUnlocked()
        }

        if (!prefs.isProtectionEnabled() || !prefs.hasPin()) {
            return
        }

        if (!prefs.isPackageLocked(pkg)) {
            return
        }

        if (pkg == AppLockSession.unlockedPackage) {
            return
        }

        val now = SystemClock.elapsedRealtime()
        if (AppLockSession.isLockScreenVisible && now - AppLockSession.lastLockLaunchTimeMs < 400L) {
            return
        }

        AppLockSession.lastLockLaunchTimeMs = now
        launchLockScreen(pkg)
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onDestroy() {
        AppLockSession.clearUnlocked()
        super.onDestroy()
    }

    private fun launchLockScreen(targetPackage: String) {
        val intent = Intent(this, LockScreenActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION
            )
            putExtra(LockScreenActivity.EXTRA_MODE, LockScreenActivity.MODE_LOCKED_APP)
            putExtra(LockScreenActivity.EXTRA_TARGET_PACKAGE, targetPackage)
        }
        startActivity(intent)
    }

    private fun isTransientPackage(pkg: String): Boolean {
        if (pkg in TRANSIENT_PACKAGES) return true

        val now = SystemClock.elapsedRealtime()
        if (now - lastImeRefreshMs > IME_REFRESH_INTERVAL_MS) {
            refreshImePackages()
        }
        return pkg in imePackages
    }

    private fun refreshImePackages() {
        lastImeRefreshMs = SystemClock.elapsedRealtime()
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return
        imePackages = runCatching {
            imm.enabledInputMethodList.mapNotNull { it.packageName }.toSet()
        }.getOrDefault(emptySet())
    }

    companion object {
        private const val IME_REFRESH_INTERVAL_MS = 60_000L
        private val TRANSIENT_PACKAGES = setOf(
            "android",
            "com.android.systemui",
            "com.google.android.inputmethod.latin",
            "com.google.android.inputmethod.korean",
            "com.google.android.katniss"
        )
    }
}
