package com.example

import com.example.data.HapticStrength
import com.example.keyboard.HapticFeedbackService
import com.example.keyboard.KeyHapticStyle
import org.junit.Assert.assertTrue
import org.junit.Test

class HapticFeedbackServiceTest {

    @Test
    fun subtleTapPulseStaysLightAndBounded() {
        val pulse = HapticFeedbackService.resolvePulse(KeyHapticStyle.KEY_TAP, HapticStrength.SUBTLE)
        assertTrue(pulse.durationMs in 6L..15L)
        assertTrue(pulse.amplitude in 1..100)
    }

    @Test
    fun intensityScalesMonotonicallyFromSubtleToCrisp() {
        val subtle = HapticFeedbackService.resolvePulse(KeyHapticStyle.KEY_TAP, HapticStrength.SUBTLE)
        val balanced = HapticFeedbackService.resolvePulse(KeyHapticStyle.KEY_TAP, HapticStrength.BALANCED)
        val crisp = HapticFeedbackService.resolvePulse(KeyHapticStyle.KEY_TAP, HapticStrength.CRISP)

        assertTrue(subtle.durationMs < balanced.durationMs)
        assertTrue(balanced.durationMs < crisp.durationMs)
        assertTrue(subtle.amplitude < balanced.amplitude)
        assertTrue(balanced.amplitude < crisp.amplitude)
    }

    @Test
    fun keyStylesAreDistinctAndWithinAndroidAmplitudeBounds() {
        HapticStrength.entries.forEach { strength ->
            val repeat = HapticFeedbackService.resolvePulse(KeyHapticStyle.DELETE_REPEAT, strength)
            val tap = HapticFeedbackService.resolvePulse(KeyHapticStyle.KEY_TAP, strength)
            val modifier = HapticFeedbackService.resolvePulse(KeyHapticStyle.MODIFIER_TAP, strength)
            val longPress = HapticFeedbackService.resolvePulse(KeyHapticStyle.LONG_PRESS, strength)

            assertTrue(repeat.durationMs < tap.durationMs)
            assertTrue(tap.durationMs < modifier.durationMs)
            assertTrue(modifier.durationMs < longPress.durationMs)
            assertTrue(longPress.durationMs <= 22L)
            assertTrue(repeat.amplitude in 1..220)
            assertTrue(longPress.amplitude in 1..220)
        }
    }
}
