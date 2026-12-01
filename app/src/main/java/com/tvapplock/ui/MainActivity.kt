package com.tvapplock.ui

import android.app.Activity
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.GridLayoutManager
import com.tvapplock.R
import com.tvapplock.TVAppLockApplication
import com.tvapplock.data.AppLockPrefs
import com.tvapplock.data.AppLockSession
import com.tvapplock.databinding.ActivityMainBinding
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: AppLockPrefs
    private lateinit var adapter: AppListAdapter

    private val bgExecutor = Executors.newSingleThreadExecutor()

    private var allApps: List<AppEntry> = emptyList()
    private var showOnlyLocked: Boolean = false
    private var showSystemApps: Boolean = false
    private var isAuthenticated: Boolean = false

    private val pinSetupLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && prefs.hasPin()) {
            isAuthenticated = true
            refreshAll()
        } else if (!prefs.hasPin()) {
            finish()
        }
    }

    private val pinVerifyLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            isAuthenticated = true
            refreshAll()
        } else {
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = (application as? TVAppLockApplication)?.prefs ?: AppLockPrefs(this)

        adapter = AppListAdapter { entry ->
            toggleAppLock(entry)
        }

        binding.rvApps.layoutManager = GridLayoutManager(this, 2)
        binding.rvApps.adapter = adapter
        binding.rvApps.itemAnimator = null

        setupButtons()
        checkPinGate()
    }

    override fun onResume() {
        super.onResume()
        if (isAuthenticated) {
            updateServiceStatusBanner()
            loadInstalledApps()
        }
    }

    override fun onDestroy() {
        bgExecutor.shutdownNow()
        super.onDestroy()
    }

    private fun checkPinGate() {
        if (!prefs.hasPin()) {
            pinSetupLauncher.launch(Intent(this, PinSetupActivity::class.java))
        } else if (!isAuthenticated) {
            val intent = Intent(this, LockScreenActivity::class.java).apply {
                putExtra(LockScreenActivity.EXTRA_MODE, LockScreenActivity.MODE_APP_ACCESS)
            }
            pinVerifyLauncher.launch(intent)
        } else {
            refreshAll()
        }
    }

    private fun setupButtons() {
        binding.btnAccessibility.setOnClickListener {
            showAccessibilityHelpDialog()
        }

        binding.btnToggleProtection.setOnClickListener {
            val newState = !prefs.isProtectionEnabled()
            prefs.setProtectionEnabled(newState)
            if (!newState) {
                AppLockSession.clearUnlocked()
            }
            updateServiceStatusBanner()
        }

        binding.btnChangePin.setOnClickListener {
            pinSetupLauncher.launch(Intent(this, PinSetupActivity::class.java))
        }

        binding.btnFilterMode.setOnClickListener {
            showOnlyLocked = !showOnlyLocked
            binding.btnFilterMode.text = getString(
                if (showOnlyLocked) R.string.btn_filter_locked else R.string.btn_filter_all
            )
            applyFiltersAndSubmit()
        }

        binding.btnSystemApps.setOnClickListener {
            showSystemApps = !showSystemApps
            binding.btnSystemApps.text = getString(
                if (showSystemApps) R.string.btn_show_system_on else R.string.btn_show_system
            )
            applyFiltersAndSubmit()
        }
    }

    private fun refreshAll() {
        updateServiceStatusBanner()
        loadInstalledApps()
    }

    private fun updateServiceStatusBanner() {
        val serviceEnabled = AppLockSession.isAccessibilityServiceEnabled(this)
        val protectionEnabled = prefs.isProtectionEnabled()

        val (textRes, colorRes) = when {
            !serviceEnabled -> R.string.status_service_needs_permission to R.color.tv_danger
            !protectionEnabled -> R.string.status_service_paused to R.color.tv_warning
            else -> R.string.status_service_active to R.color.tv_success
        }

        binding.tvServiceStatus.text = getString(textRes)
        val bg = GradientDrawable().apply {
            cornerRadius = 10f * resources.displayMetrics.density
            setColor(ContextCompat.getColor(this@MainActivity, colorRes))
        }
        binding.tvServiceStatus.background = bg

        binding.btnToggleProtection.text = getString(
            if (protectionEnabled) R.string.btn_toggle_protection_on else R.string.btn_toggle_protection_off
        )

        val lockedCount = prefs.getLockedPackages().size
        binding.tvLockedCount.text = getString(R.string.locked_count_format, lockedCount)
    }

    private fun loadInstalledApps() {
        bgExecutor.execute {
            val pm = packageManager
            val lockedSet = prefs.getLockedPackages()
            val discoveredPackages = linkedMapOf<String, ApplicationInfo>()

            val leanbackIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
            val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

            val resolved = pm.queryIntentActivities(leanbackIntent, PackageManager.MATCH_ALL) +
                pm.queryIntentActivities(launcherIntent, PackageManager.MATCH_ALL)

            for (ri in resolved) {
                val appInfo = ri.activityInfo?.applicationInfo ?: continue
                val pkg = appInfo.packageName
                if (pkg == packageName) continue
                discoveredPackages.putIfAbsent(pkg, appInfo)
            }

            val entries = discoveredPackages.values.map { appInfo ->
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                    (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
                val label = runCatching { pm.getApplicationLabel(appInfo).toString() }
                    .getOrDefault(appInfo.packageName)
                val icon = runCatching { pm.getApplicationIcon(appInfo) }.getOrNull()

                AppEntry(
                    packageName = appInfo.packageName,
                    label = label,
                    icon = icon,
                    isSystemApp = isSystem,
                    isLocked = lockedSet.contains(appInfo.packageName)
                )
            }.sortedWith(
                compareByDescending<AppEntry> { it.isLocked }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.label }
            )

            runOnUiThread {
                if (!isFinishing && !isDestroyed) {
                    allApps = entries
                    applyFiltersAndSubmit()
                    updateServiceStatusBanner()
                }
            }
        }
    }

    private fun toggleAppLock(entry: AppEntry) {
        val newLocked = !entry.isLocked
        prefs.setPackageLocked(entry.packageName, newLocked)
        if (newLocked && AppLockSession.unlockedPackage == entry.packageName) {
            AppLockSession.clearUnlocked()
        }

        allApps = allApps.map {
            if (it.packageName == entry.packageName) it.copy(isLocked = newLocked) else it
        }
        applyFiltersAndSubmit()
        updateServiceStatusBanner()
    }

    private fun applyFiltersAndSubmit() {
        val filtered = allApps.filter { entry ->
            val passSystem = showSystemApps || !entry.isSystemApp || entry.isLocked
            val passLocked = !showOnlyLocked || entry.isLocked
            passSystem && passLocked
        }

        adapter.submitList(filtered)
        binding.tvEmptyState.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun showAccessibilityHelpDialog() {
        AlertDialog.Builder(this)
            .setTitle(R.string.accessibility_help_title)
            .setMessage(R.string.accessibility_help_message)
            .setPositiveButton(R.string.btn_open_settings) { _, _ ->
                runCatching {
                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }.onFailure {
                    runCatching { startActivity(Intent(Settings.ACTION_SETTINGS)) }
                }
            }
            .setNegativeButton(R.string.btn_close, null)
            .show()
    }
}
