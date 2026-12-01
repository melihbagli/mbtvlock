package com.tvapplock.ui

import android.app.Activity
import android.os.Bundle
import android.view.KeyEvent
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.tvapplock.R
import com.tvapplock.TVAppLockApplication
import com.tvapplock.data.AppLockPrefs
import com.tvapplock.databinding.ActivityPinSetupBinding

class PinSetupActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPinSetupBinding
    private lateinit var prefs: AppLockPrefs
    private lateinit var keypadHelper: PinKeypadHelper

    private var firstPin: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPinSetupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = (application as? TVAppLockApplication)?.prefs ?: AppLockPrefs(this)

        keypadHelper = PinKeypadHelper(binding.pinKeypad) { enteredPin ->
            handlePinEntry(enteredPin)
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (keypadHelper.handleKeyEvent(event.keyCode, event)) {
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    private fun handlePinEntry(pin: String) {
        val pendingFirst = firstPin
        if (pendingFirst == null) {
            firstPin = pin
            binding.tvSetupTitle.text = getString(R.string.pin_setup_title_confirm)
            binding.tvSetupSubtitle.text = getString(R.string.pin_setup_subtitle_confirm)
            keypadHelper.clear()
        } else if (pendingFirst == pin) {
            prefs.savePin(pin)
            Toast.makeText(this, R.string.pin_setup_saved, Toast.LENGTH_SHORT).show()
            setResult(Activity.RESULT_OK)
            finish()
        } else {
            firstPin = null
            binding.tvSetupTitle.text = getString(R.string.pin_setup_title_first)
            binding.tvSetupSubtitle.text = getString(R.string.pin_setup_subtitle_first)
            keypadHelper.showError(getString(R.string.pin_setup_mismatch))
        }
    }
}
