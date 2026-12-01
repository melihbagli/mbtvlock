package com.tvapplock.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import com.tvapplock.R
import com.tvapplock.TVAppLockApplication
import com.tvapplock.data.AppLockPrefs
import com.tvapplock.data.AppLockSession
import com.tvapplock.databinding.ActivityLockScreenBinding

class LockScreenActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLockScreenBinding
    private lateinit var prefs: AppLockPrefs
    private lateinit var keypadHelper: PinKeypadHelper

    private var mode: String = MODE_LOCKED_APP
    private var targetPackage: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLockScreenBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = (application as? TVAppLockApplication)?.prefs ?: AppLockPrefs(this)
        readIntent(intent)

        keypadHelper = PinKeypadHelper(binding.pinKeypad) { enteredPin ->
            if (prefs.verifyPin(enteredPin)) {
                onPinVerified()
            } else {
                keypadHelper.showError(getString(R.string.lock_wrong_pin))
            }
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (mode == MODE_LOCKED_APP) {
                    navigateHome()
                } else {
                    setResult(Activity.RESULT_CANCELED)
                    finish()
                }
            }
        })
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readIntent(intent)
        keypadHelper.clear()
        keypadHelper.hideError()
    }

    override fun onResume() {
        super.onResume()
        AppLockSession.isLockScreenVisible = true
    }

    override fun onPause() {
        AppLockSession.isLockScreenVisible = false
        super.onPause()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (keypadHelper.handleKeyEvent(event.keyCode, event)) {
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    private fun readIntent(intent: Intent?) {
        mode = intent?.getStringExtra(EXTRA_MODE) ?: MODE_LOCKED_APP
        targetPackage = intent?.getStringExtra(EXTRA_TARGET_PACKAGE)

        if (mode == MODE_APP_ACCESS || targetPackage.isNullOrBlank()) {
            binding.ivTargetAppIcon.setImageResource(R.drawable.ic_launcher)
            binding.tvLockTitle.text = getString(R.string.lock_title_app_access)
            binding.tvLockSubtitle.text = getString(R.string.lock_subtitle_app_access)
        } else {
            val pkg = targetPackage!!
            val pm = packageManager
            val appInfo = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull()
            val appName = appInfo?.let { pm.getApplicationLabel(it).toString() } ?: pkg
            val appIcon = appInfo?.let { runCatching { pm.getApplicationIcon(it) }.getOrNull() }

            if (appIcon != null) {
                binding.ivTargetAppIcon.setImageDrawable(appIcon)
            } else {
                binding.ivTargetAppIcon.setImageResource(R.drawable.ic_launcher)
            }
            binding.tvLockTitle.text = appName
            binding.tvLockSubtitle.text = getString(R.string.lock_subtitle_app_locked, appName)
        }
    }

    private fun onPinVerified() {
        if (mode == MODE_LOCKED_APP) {
            targetPackage?.let { AppLockSession.markUnlocked(it) }
            finish()
            overridePendingTransition(0, 0)
        } else {
            setResult(Activity.RESULT_OK)
            finish()
        }
    }

    private fun navigateHome() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)
        finish()
        overridePendingTransition(0, 0)
    }

    companion object {
        const val EXTRA_MODE = "extra_mode"
        const val EXTRA_TARGET_PACKAGE = "extra_target_package"
        const val MODE_LOCKED_APP = "mode_locked_app"
        const val MODE_APP_ACCESS = "mode_app_access"
    }
}
