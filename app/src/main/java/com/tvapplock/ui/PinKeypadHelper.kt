package com.tvapplock.ui

import android.animation.ObjectAnimator
import android.view.KeyEvent
import android.view.View
import com.tvapplock.R
import com.tvapplock.databinding.ViewPinKeypadBinding

class PinKeypadHelper(
    private val binding: ViewPinKeypadBinding,
    private val onPinComplete: (String) -> Unit
) {
    private val pinBuilder = StringBuilder()
    private val dots = listOf(
        binding.pinDot1,
        binding.pinDot2,
        binding.pinDot3,
        binding.pinDot4
    )

    init {
        val digitButtons = mapOf(
            binding.btnKey0 to '0',
            binding.btnKey1 to '1',
            binding.btnKey2 to '2',
            binding.btnKey3 to '3',
            binding.btnKey4 to '4',
            binding.btnKey5 to '5',
            binding.btnKey6 to '6',
            binding.btnKey7 to '7',
            binding.btnKey8 to '8',
            binding.btnKey9 to '9'
        )
        digitButtons.forEach { (button, digit) ->
            button.setOnClickListener { appendDigit(digit) }
        }
        binding.btnKeyBackspace.setOnClickListener { backspace() }
        binding.btnKeyClear.setOnClickListener { clear() }

        binding.btnKey1.requestFocus()
        updateDots()
    }

    fun handleKeyEvent(keyCode: Int, event: KeyEvent): Boolean {
        if (event.action != KeyEvent.ACTION_DOWN) return false

        val digit = when (keyCode) {
            KeyEvent.KEYCODE_0, KeyEvent.KEYCODE_NUMPAD_0 -> '0'
            KeyEvent.KEYCODE_1, KeyEvent.KEYCODE_NUMPAD_1 -> '1'
            KeyEvent.KEYCODE_2, KeyEvent.KEYCODE_NUMPAD_2 -> '2'
            KeyEvent.KEYCODE_3, KeyEvent.KEYCODE_NUMPAD_3 -> '3'
            KeyEvent.KEYCODE_4, KeyEvent.KEYCODE_NUMPAD_4 -> '4'
            KeyEvent.KEYCODE_5, KeyEvent.KEYCODE_NUMPAD_5 -> '5'
            KeyEvent.KEYCODE_6, KeyEvent.KEYCODE_NUMPAD_6 -> '6'
            KeyEvent.KEYCODE_7, KeyEvent.KEYCODE_NUMPAD_7 -> '7'
            KeyEvent.KEYCODE_8, KeyEvent.KEYCODE_NUMPAD_8 -> '8'
            KeyEvent.KEYCODE_9, KeyEvent.KEYCODE_NUMPAD_9 -> '9'
            else -> null
        }

        if (digit != null) {
            appendDigit(digit)
            return true
        }

        return when (keyCode) {
            KeyEvent.KEYCODE_DEL, KeyEvent.KEYCODE_FORWARD_DEL -> {
                backspace()
                true
            }
            KeyEvent.KEYCODE_CLEAR -> {
                clear()
                true
            }
            else -> false
        }
    }

    fun appendDigit(digit: Char) {
        if (pinBuilder.length >= PIN_LENGTH) return
        hideError()
        pinBuilder.append(digit)
        updateDots()
        if (pinBuilder.length == PIN_LENGTH) {
            val entered = pinBuilder.toString()
            onPinComplete(entered)
        }
    }

    fun backspace() {
        if (pinBuilder.isEmpty()) return
        hideError()
        pinBuilder.deleteCharAt(pinBuilder.length - 1)
        updateDots()
    }

    fun clear() {
        pinBuilder.clear()
        updateDots()
    }

    fun showError(message: String) {
        binding.tvPinError.text = message
        binding.tvPinError.visibility = View.VISIBLE
        shakeDots()
        clear()
    }

    fun hideError() {
        binding.tvPinError.visibility = View.INVISIBLE
    }

    private fun updateDots() {
        val length = pinBuilder.length
        dots.forEachIndexed { index, view ->
            view.setBackgroundResource(
                if (index < length) R.drawable.bg_pin_dot_filled else R.drawable.bg_pin_dot_empty
            )
        }
    }

    private fun shakeDots() {
        ObjectAnimator.ofFloat(
            binding.pinDotsContainer,
            View.TRANSLATION_X,
            0f, -18f, 18f, -14f, 14f, -8f, 8f, 0f
        ).apply {
            duration = 320L
            start()
        }
    }

    companion object {
        const val PIN_LENGTH = 4
    }
}
