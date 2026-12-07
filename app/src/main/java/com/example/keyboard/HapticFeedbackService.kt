package com.example.keyboard

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.View
import com.example.data.HapticStrength

enum class KeyHapticStyle {
    KEY_TAP,
    MODIFIER_TAP,
    LONG_PRESS,
    DELETE_REPEAT
}

data class HapticPulse(
    val durationMs: Long,
    val amplitude: Int
)

/**
 * Zero-permission tactile haptic feedback service for Kboard.
 *
 * Uses Android's View-level [View.performHapticFeedback] API which requires no VIBRATE
 * permission and respects the user's system touch feedback settings.
 */
class HapticFeedbackService private constructor() {

    @Volatile
    private var lastTriggerElapsedMs: Long = 0L

    fun cancel() {
        // View-level one-shot haptics are system-managed and never stay stuck.
    }

    fun trigger(
        style: KeyHapticStyle,
        enabled: Boolean,
        strength: HapticStrength,
        fallbackView: View? = null
    ) {
        if (!enabled) return
        val targetView = fallbackView ?: return

        val now = SystemClock.elapsedRealtime()
        if (now - lastTriggerElapsedMs < MIN_PULSE_INTERVAL_MS) {
            return
        }
        lastTriggerElapsedMs = now

        val feedbackConstant = resolveViewFeedbackConstant(style, strength)
        @Suppress("DEPRECATION")
        targetView.performHapticFeedback(
            feedbackConstant,
            HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING
        )
    }

    companion object {
        private const val MIN_PULSE_INTERVAL_MS = 25L

        @Volatile
        private var instance: HapticFeedbackService? = null

        @Suppress("UNUSED_PARAMETER")
        fun getInstance(context: Context): HapticFeedbackService =
            instance ?: synchronized(this) {
                instance ?: HapticFeedbackService().also { instance = it }
            }

        fun resolveViewFeedbackConstant(
            style: KeyHapticStyle,
            strength: HapticStrength
        ): Int = when (style) {
            KeyHapticStyle.LONG_PRESS -> HapticFeedbackConstants.LONG_PRESS
            KeyHapticStyle.DELETE_REPEAT -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    HapticFeedbackConstants.TEXT_HANDLE_MOVE
                } else {
                    HapticFeedbackConstants.CLOCK_TICK
                }
            }

            KeyHapticStyle.KEY_TAP,
            KeyHapticStyle.MODIFIER_TAP -> when (strength) {
                HapticStrength.SUBTLE -> HapticFeedbackConstants.CLOCK_TICK
                HapticStrength.BALANCED -> HapticFeedbackConstants.KEYBOARD_TAP
                HapticStrength.CRISP -> HapticFeedbackConstants.VIRTUAL_KEY
            }
        }

        /**
         * Pure calculation of subtle, strictly bounded vibration duration and amplitude.
         */
        fun resolvePulse(style: KeyHapticStyle, strength: HapticStrength): HapticPulse {
            val baseDuration = strength.tapDurationMs.coerceIn(6L, 18L)
            val baseAmplitude = strength.tapAmplitude.coerceIn(25, 180)
            return when (style) {
                KeyHapticStyle.KEY_TAP -> HapticPulse(
                    durationMs = baseDuration,
                    amplitude = baseAmplitude
                )

                KeyHapticStyle.MODIFIER_TAP -> HapticPulse(
                    durationMs = (baseDuration + 2L).coerceAtMost(20L),
                    amplitude = (baseAmplitude + 15).coerceAtMost(200)
                )

                KeyHapticStyle.LONG_PRESS -> HapticPulse(
                    durationMs = (baseDuration + 5L).coerceAtMost(22L),
                    amplitude = (baseAmplitude + 30).coerceAtMost(220)
                )

                KeyHapticStyle.DELETE_REPEAT -> HapticPulse(
                    durationMs = (baseDuration - 2L).coerceAtLeast(5L),
                    amplitude = (baseAmplitude - 15).coerceAtLeast(25)
                )
            }
        }
    }
}
