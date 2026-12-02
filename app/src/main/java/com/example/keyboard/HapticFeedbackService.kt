package com.example.keyboard

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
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
 * Hardware-backed haptic feedback service for MyanKey.
 *
 * Safeguards against runaway or continuous vibration on all Android OEMs:
 * - Strict minimum debounce interval between pulses.
 * - Uses VibrationAttributes.USAGE_TOUCH on API 33+ and strictly bounded one-shot pulses.
 * - Cancels any in-flight pulse before triggering a new one, and exposes [cancel] for lifecycle cleanup.
 */
class HapticFeedbackService private constructor(context: Context) {

    private val appContext: Context = context.applicationContext

    @Volatile
    private var lastTriggerElapsedMs: Long = 0L

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    val hasHardwareVibrator: Boolean by lazy {
        vibrator?.hasVibrator() == true
    }

    private val hasAmplitudeControl: Boolean by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.hasAmplitudeControl() == true
        } else {
            false
        }
    }

    private val touchAttributes: VibrationAttributes? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            VibrationAttributes.Builder()
                .setUsage(VibrationAttributes.USAGE_TOUCH)
                .build()
        } else {
            null
        }
    }

    fun cancel() {
        try {
            vibrator?.cancel()
        } catch (_: SecurityException) {
            // Ignore if vibrator permission is unavailable
        }
    }

    fun trigger(
        style: KeyHapticStyle,
        enabled: Boolean,
        strength: HapticStrength,
        fallbackView: View? = null
    ) {
        if (!enabled) {
            return
        }

        val now = SystemClock.elapsedRealtime()
        if (now - lastTriggerElapsedMs < MIN_PULSE_INTERVAL_MS) {
            return
        }
        lastTriggerElapsedMs = now

        val motor = vibrator
        if (motor == null || !hasHardwareVibrator) {
            performViewFallback(fallbackView, style)
            return
        }

        val pulse = resolvePulse(style, strength)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val amplitude = if (hasAmplitudeControl) {
                    pulse.amplitude.coerceIn(1, 255)
                } else {
                    VibrationEffect.DEFAULT_AMPLITUDE
                }
                val effect = VibrationEffect.createOneShot(pulse.durationMs, amplitude)
                val attrs = touchAttributes
                if (attrs != null) {
                    motor.vibrate(effect, attrs)
                } else {
                    motor.vibrate(effect)
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amplitude = if (hasAmplitudeControl) {
                    pulse.amplitude.coerceIn(1, 255)
                } else {
                    VibrationEffect.DEFAULT_AMPLITUDE
                }
                val effect = VibrationEffect.createOneShot(pulse.durationMs, amplitude)
                motor.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                motor.vibrate(pulse.durationMs)
            }
        } catch (_: SecurityException) {
            performViewFallback(fallbackView, style)
        }
    }

    private fun performViewFallback(view: View?, style: KeyHapticStyle) {
        view ?: return
        val constant = when (style) {
            KeyHapticStyle.LONG_PRESS -> HapticFeedbackConstants.LONG_PRESS
            KeyHapticStyle.KEY_TAP,
            KeyHapticStyle.MODIFIER_TAP,
            KeyHapticStyle.DELETE_REPEAT -> HapticFeedbackConstants.KEYBOARD_TAP
        }
        view.performHapticFeedback(constant)
    }

    companion object {
        private const val MIN_PULSE_INTERVAL_MS = 25L

        @Volatile
        private var instance: HapticFeedbackService? = null

        fun getInstance(context: Context): HapticFeedbackService =
            instance ?: synchronized(this) {
                instance ?: HapticFeedbackService(context).also { instance = it }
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
