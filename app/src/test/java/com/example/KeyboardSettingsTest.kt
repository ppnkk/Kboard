package com.example

import com.example.data.ClipboardItem
import com.example.data.KeyFontSizeOption
import com.example.data.KeyboardSettings
import com.example.data.LearnedWord
import com.example.data.LocalMemoryCodec
import com.example.keyboard.KeyActionType
import com.example.keyboard.KeyboardMode
import com.example.keyboard.MyanmarLayouts
import com.example.keyboard.OfflineWordSuggester
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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

    @Test
    fun customMyanmarOrderSwapsAcrossRowsAndSyncsBaseAndShift() {
        val defaultBase = MyanmarLayouts.rowsFor(KeyboardMode.MYANMAR_BASE, showNumberRow = false)
        val defaultShift = MyanmarLayouts.rowsFor(KeyboardMode.MYANMAR_SHIFT, showNumberRow = false)

        // Default slot 0 is "ဆ" (alt "ဈ"), slot 29 (last movable key in row 3) is "ဟ" (alt "ဎ")
        assertEquals("ဆ", defaultBase[0][0].label)
        assertEquals("ဈ", defaultShift[0][0].label)
        assertEquals("ဟ", defaultBase[2][9].label)
        assertEquals("ဎ", defaultShift[2][9].label)

        val swapped = MyanmarLayouts.swapMyanmarKeys(emptyList(), fromSlot = 0, toSlot = 29)
        assertTrue(MyanmarLayouts.isValidCustomOrder(swapped))
        assertTrue(KeyboardSettings(customMyanmarOrder = swapped).hasCustomMyanmarLayout)

        val customBase = MyanmarLayouts.rowsFor(
            mode = KeyboardMode.MYANMAR_BASE,
            showNumberRow = false,
            customMyanmarOrder = swapped
        )
        val customShift = MyanmarLayouts.rowsFor(
            mode = KeyboardMode.MYANMAR_SHIFT,
            showNumberRow = false,
            customMyanmarOrder = swapped
        )

        // Verify swapped positions match across Base and Shift layers
        assertEquals("ဟ", customBase[0][0].label)
        assertEquals("ဎ", customShift[0][0].label)
        assertEquals("ဆ", customBase[2][9].label)
        assertEquals("ဈ", customShift[2][9].label)

        // Verify Shift and Backspace remain anchored on Row 3
        assertEquals(11, customBase[0].size)
        assertEquals(10, customBase[1].size)
        assertEquals(11, customBase[2].size)
        assertEquals(KeyActionType.SHIFT, customBase[2].first().actionType)
        assertEquals(KeyActionType.BACKSPACE, customBase[2].last().actionType)

        // Swapping back returns emptyList() (normalized default)
        val reverted = MyanmarLayouts.swapMyanmarKeys(swapped, fromSlot = 0, toSlot = 29)
        assertTrue(reverted.isEmpty())
        assertFalse(KeyboardSettings(customMyanmarOrder = reverted).hasCustomMyanmarLayout)
    }

    @Test
    fun customMyanmarOrderSerializationAndValidationHandleEdgeCases() {
        val swapped = MyanmarLayouts.swapMyanmarKeys(emptyList(), fromSlot = 1, toSlot = 15)
        val encoded = MyanmarLayouts.serializeCustomOrder(swapped)
        assertEquals(swapped, MyanmarLayouts.parseCustomOrder(encoded))

        // Invalid strings, duplicates, and wrong lengths fall back cleanly to default (emptyList)
        assertTrue(MyanmarLayouts.parseCustomOrder(null).isEmpty())
        assertTrue(MyanmarLayouts.parseCustomOrder("").isEmpty())
        assertTrue(MyanmarLayouts.parseCustomOrder("0,1,2").isEmpty())
        assertTrue(MyanmarLayouts.parseCustomOrder("0,0,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16,17,18,19,20,21,22,23,24,25,26,27,28,29").isEmpty())
        assertTrue(MyanmarLayouts.serializeCustomOrder(MyanmarLayouts.defaultMyanmarOrder).isEmpty())
    }

    @Test
    fun localMemoryCodecRoundTripsClipboardItemsAndSortsPinnedFirst() {
        val items = listOf(
            ClipboardItem(id = "c1", text = "မင်္ဂလာပါ\nလိုင်းနှစ်\tTab\\Slash 😊", pinned = false, timestampMs = 3000L),
            ClipboardItem(id = "c2", text = "Pinned Myanmar phrase", pinned = true, timestampMs = 1000L),
            ClipboardItem(id = "c3", text = "Newer pinned", pinned = true, timestampMs = 2000L)
        )
        val encoded = LocalMemoryCodec.encodeClipboardItems(items)
        val decoded = LocalMemoryCodec.decodeClipboardItems(encoded)

        assertEquals(3, decoded.size)
        assertEquals("c3", decoded[0].id)
        assertTrue(decoded[0].pinned)
        assertEquals("c2", decoded[1].id)
        assertTrue(decoded[1].pinned)
        assertEquals("c1", decoded[2].id)
        assertEquals("မင်္ဂလာပါ\nလိုင်းနှစ်\tTab\\Slash 😊", decoded[2].text)
    }

    @Test
    fun localMemoryCodecRoundTripsLearnedWordsAndFiltersUnsafeTokens() {
        val words = listOf(
            LearnedWord(word = "မန္တလေး", count = 2, lastUsedMs = 1000L),
            LearnedWord(word = "ရန်ကုန်", count = 5, lastUsedMs = 500L),
            LearnedWord(word = "Kboard", count = 5, lastUsedMs = 900L)
        )
        val encoded = LocalMemoryCodec.encodeLearnedWords(words)
        val decoded = LocalMemoryCodec.decodeLearnedWords(encoded)

        assertEquals(listOf("Kboard", "ရန်ကုန်", "မန္တလေး"), decoded.map { it.word })

        // Valid words
        assertEquals("မင်္ဂလာပါ", LocalMemoryCodec.normalizeLearnableWord("  မင်္ဂလာပါ "))
        assertEquals("Yangon", LocalMemoryCodec.normalizeLearnableWord("Yangon"))

        // Filtered tokens (single char, whitespace, numbers/OTPs, emails, URLs)
        assertNull(LocalMemoryCodec.normalizeLearnableWord("a"))
        assertNull(LocalMemoryCodec.normalizeLearnableWord("က"))
        assertNull(LocalMemoryCodec.normalizeLearnableWord("two words"))
        assertNull(LocalMemoryCodec.normalizeLearnableWord("123456"))
        assertNull(LocalMemoryCodec.normalizeLearnableWord("၀၉၁၂၃၄၅"))
        assertNull(LocalMemoryCodec.normalizeLearnableWord("otp9988"))
        assertNull(LocalMemoryCodec.normalizeLearnableWord("user@example.com"))
        assertNull(LocalMemoryCodec.normalizeLearnableWord("https://example.com"))
    }

    @Test
    fun offlineWordSuggesterPrioritizesLocalLearnedWords() {
        val learned = listOf(
            LearnedWord(word = "မြိတ်မြို့", count = 6, lastUsedMs = 5000L),
            LearnedWord(word = "KboardApp", count = 4, lastUsedMs = 4000L)
        )

        val myanmarSuggestions = OfflineWordSuggester.suggest(
            textBeforeCursor = "မြိတ်",
            isMyanmarMode = true,
            learnedWords = learned
        )
        assertEquals("မြိတ်မြို့", myanmarSuggestions.first())

        val englishSuggestions = OfflineWordSuggester.suggest(
            textBeforeCursor = "kbo",
            isMyanmarMode = false,
            learnedWords = learned
        )
        assertEquals("KboardApp", englishSuggestions.first())

        // Word boundary helper
        assertTrue(OfflineWordSuggester.isWordBoundaryDelimiter(" "))
        assertTrue(OfflineWordSuggester.isWordBoundaryDelimiter("။"))
        assertFalse(OfflineWordSuggester.isWordBoundaryDelimiter("က"))
        assertEquals("မင်္ဂလာပါ", OfflineWordSuggester.extractCompletedWord("နေကောင်းလား မင်္ဂလာပါ"))
    }

    @Test
    fun languageSwitchKeyExistsAndHasExpectedLabelAcrossAllModes() {
        for (mode in KeyboardMode.entries) {
            val bottomRow = MyanmarLayouts.rowsFor(mode, showNumberRow = false).last()
            val switchKey = bottomRow.firstOrNull { it.actionType == KeyActionType.SWITCH_LANGUAGE }
            assertTrue("Missing SWITCH_LANGUAGE key in $mode", switchKey != null)
            val expectedLabel = if (mode.isMyanmar) "EN" else "မြန်"
            assertEquals(expectedLabel, switchKey?.label)
        }
    }
}

