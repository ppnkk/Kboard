package com.example

import com.example.data.KeyFontSizeOption
import com.example.data.KeyboardSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardSettingsTest {

    @Test
    fun keyFontSizeOptionsScaleMonotonically() {
        assertTrue(KeyFontSizeOption.SMALL.charScale < KeyFontSizeOption.MEDIUM.charScale)
        assertTrue(KeyFontSizeOption.MEDIUM.charScale < KeyFontSizeOption.BIG.charScale)
        assertTrue(KeyFontSizeOption.SMALL.labelScale < KeyFontSizeOption.MEDIUM.labelScale)
        assertTrue(KeyFontSizeOption.MEDIUM.labelScale < KeyFontSizeOption.BIG.labelScale)
        assertTrue(KeyFontSizeOption.BIG.charScale <= 1.0f)
    }

    @Test
    fun keyFontSizeFromIdParsesAndDefaultsToMedium() {
        assertEquals(KeyFontSizeOption.SMALL, KeyFontSizeOption.fromId("small"))
        assertEquals(KeyFontSizeOption.MEDIUM, KeyFontSizeOption.fromId("medium"))
        assertEquals(KeyFontSizeOption.BIG, KeyFontSizeOption.fromId("big"))
        assertEquals(KeyFontSizeOption.MEDIUM, KeyFontSizeOption.fromId("unknown"))
        assertEquals(KeyFontSizeOption.MEDIUM, KeyFontSizeOption.fromId(null))
        assertEquals(KeyFontSizeOption.MEDIUM, KeyboardSettings().keyFontSize)
    }
}
