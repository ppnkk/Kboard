package com.example

import com.example.data.KeyboardThemeOption
import com.example.ui.theme.KeyboardPalettes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardThemeAutoTest {

    @Test
    fun autoSystemFollowsDeviceLightAndDarkSettings() {
        assertEquals(
            KeyboardPalettes.JadeLight,
            KeyboardThemeOption.AUTO_SYSTEM.resolvePalette(isSystemDark = false)
        )
        assertEquals(
            KeyboardPalettes.LacquerDark,
            KeyboardThemeOption.AUTO_SYSTEM.resolvePalette(isSystemDark = true)
        )
        assertFalse(KeyboardThemeOption.AUTO_SYSTEM.isDarkTheme(isSystemDark = false))
        assertTrue(KeyboardThemeOption.AUTO_SYSTEM.isDarkTheme(isSystemDark = true))
    }

    @Test
    fun fixedThemesRemainConsistentRegardlessOfSystemMode() {
        assertEquals(
            KeyboardPalettes.JadeLight,
            KeyboardThemeOption.JADE_LIGHT.resolvePalette(isSystemDark = true)
        )
        assertEquals(
            KeyboardPalettes.LacquerDark,
            KeyboardThemeOption.LACQUER_DARK.resolvePalette(isSystemDark = false)
        )
        assertEquals(
            KeyboardPalettes.BaganGold,
            KeyboardThemeOption.BAGAN_GOLD.resolvePalette(isSystemDark = true)
        )
        assertFalse(KeyboardThemeOption.JADE_LIGHT.isDarkTheme(isSystemDark = true))
        assertTrue(KeyboardThemeOption.LACQUER_DARK.isDarkTheme(isSystemDark = false))
    }
}
