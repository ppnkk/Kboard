package com.example

import com.example.data.TypingStyle
import com.example.keyboard.MyanmarUnicodeEngine
import com.example.keyboard.OfflineWordSuggester
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MyanmarUnicodeEngineTest {

    private fun typeSequence(
        sequence: String,
        style: TypingStyle = TypingStyle.VISUAL
    ): String {
        var buffer = ""
        for (ch in sequence) {
            val edit = MyanmarUnicodeEngine.computeEdit(buffer, ch.toString(), style)
            if (edit.deleteBeforeCursor > 0) {
                buffer = buffer.dropLast(edit.deleteBeforeCursor)
            }
            buffer += edit.commitText
        }
        return buffer
    }

    @Test
    fun visualStyleTypesVowelEBeforeKaAndKha() {
        // ေ + က -> ကေ, ေ + ခ -> ခေ
        assertEquals("\u1000\u1031", typeSequence("\u1031\u1000"))
        assertEquals("\u1001\u1031", typeSequence("\u1031\u1001"))
        // Consecutive syllables without spaces: ေ + က + ေ + ခ -> ကေခေ
        val kaKha = typeSequence("\u1031\u1000\u1031\u1001")
        assertEquals("\u1000\u1031\u1001\u1031", kaKha)
        assertFalse(kaKha.contains(MyanmarUnicodeEngine.PENDING_MARKER))
    }

    @Test
    fun visualStyleHandlesMultiSyllableWordsWithoutSpaces() {
        // နေကောင်းလား typed in visual order: ေ + န + ေ + က + ာ + င + ် + း + လ + ာ + း
        val nayKaungLar = typeSequence(
            "\u1031\u1014\u1031\u1000\u102C\u1004\u103A\u1038\u101C\u102C\u1038"
        )
        assertEquals("နေကောင်းလား", nayKaungLar)
        assertFalse(nayKaungLar.contains(MyanmarUnicodeEngine.PENDING_MARKER))

        // မကောင်း typed in visual order: မ + ေ + က + ာ + င + ် + း
        val maKaung = typeSequence("\u1019\u1031\u1000\u102C\u1004\u103A\u1038")
        assertEquals("မကောင်း", maKaung)
        assertFalse(maKaung.contains(MyanmarUnicodeEngine.PENDING_MARKER))

        // အဆင်ပြေလား typed in visual order: အ + ဆ + င + ် + ေ + ြ + ပ + လ + ာ + း
        val aSinPyayLar = typeSequence(
            "\u1021\u1006\u1004\u103A\u1031\u103C\u1015\u101C\u102C\u1038"
        )
        assertEquals("အဆင်ပြေလား", aSinPyayLar)
        assertFalse(aSinPyayLar.contains(MyanmarUnicodeEngine.PENDING_MARKER))
    }

    @Test
    fun visualStyleHandlesMedialsBeforeAndAfterConsonant() {
        // ြ + မ + န + ် + မ + ာ -> မြန်မာ
        assertEquals("မြန်မာ", typeSequence("\u103C\u1019\u1014\u103A\u1019\u102C"))
        // အ + ြ + မ + ဲ -> အမြဲ (mid-word ြ before မ)
        assertEquals("အမြဲ", typeSequence("\u1021\u103C\u1019\u1032"))
        // ေ + က + ျ + း + ဇ + ူ + း -> ကျေးဇူး (post-base medial ျ reordered before ေ)
        assertEquals("ကျေးဇူး", typeSequence("\u1031\u1000\u103B\u1038\u1007\u1030\u1038"))
        // ေ + လ + ျ + ှ + ာ + က + ် -> လျှောက်
        assertEquals("လျှောက်", typeSequence("\u1031\u101C\u103B\u103E\u102C\u1000\u103A"))
        // ြ + ေ + ပ + ာ -> ပြော (either ေြ or ြေ before consonant)
        assertEquals("ပြော", typeSequence("\u103C\u1031\u1015\u102C"))
    }

    @Test
    fun visualStyleBackspaceCleansTemporaryPendingMarker() {
        // User types မ then ေ (pending \u200B\u1031) then presses Backspace -> clean မ
        var buffer = typeSequence("\u1019\u1031")
        assertTrue(buffer.contains(MyanmarUnicodeEngine.PENDING_MARKER))
        val deleteCount = MyanmarUnicodeEngine.computeBackspaceDeleteCount(buffer)
        buffer = buffer.dropLast(deleteCount)
        assertEquals("\u1019", buffer)
        assertFalse(buffer.contains(MyanmarUnicodeEngine.PENDING_MARKER))
    }

    @Test
    fun logicalStyleAllowsConsonantBeforeVowelE() {
        val result = typeSequence("\u1000\u1031", style = TypingStyle.LOGICAL)
        assertEquals("\u1000\u1031", result)
    }

    @Test
    fun normalizesOutOfOrderVowelsOnSameConsonant() {
        // Typing က + ု + ိ -> ကို (\u1000\u102D\u102F)
        assertEquals("\u1000\u102D\u102F", typeSequence("\u1000\u102F\u102D"))
    }

    @Test
    fun preservesKinziAndStackedConsonants() {
        // မင်္ဂလာပါ (smart AA selects tall ါ U+102B for ပါ even if ာ U+102C is typed)
        val mingalaba = "\u1019\u1004\u103A\u1039\u1002\u101C\u102C\u1015\u102B"
        assertEquals(mingalaba, typeSequence("\u1019\u1004\u103A\u1039\u1002\u101C\u102C\u1015\u102C"))
        assertEquals(mingalaba, typeSequence(mingalaba))
    }

    @Test
    fun offlineSuggesterMatchesMyanmarPrefix() {
        val suggestions = OfflineWordSuggester.suggest("မင်္ဂ", isMyanmarMode = true)
        assertTrue(suggestions.contains("မင်္ဂလာပါ"))
    }

    @Test
    fun baganLayoutContainsCompleteMyanmarScriptAndRowPositions() {
        val baseRows = com.example.keyboard.MyanmarLayouts.rowsFor(
            com.example.keyboard.KeyboardMode.MYANMAR_BASE,
            showNumberRow = false
        )
        val shiftRows = com.example.keyboard.MyanmarLayouts.rowsFor(
            com.example.keyboard.KeyboardMode.MYANMAR_SHIFT,
            showNumberRow = false
        )

        // Verify compact Bagan Row 1 (11 keys: ဆ..ရ), Row 2 (10 keys: ေ..္), Row 3 (Shift + ဖ..ည + ာ + ယ ဟ + Backspace)
        assertEquals(listOf("ဆ", "တ", "န", "မ", "အ", "ပ", "က", "င", "သ", "စ", "ရ"), baseRows[0].map { it.label })
        assertEquals(listOf("ေ", "ျ", "ိ", "်", "့", "ြ", "ု", "ူ", "း", "္"), baseRows[1].map { it.label })
        assertEquals(listOf("ဖ", "ထ", "ခ", "လ", "ဘ", "ည", "ာ", "ယ", "ဟ"), baseRows[2].drop(1).dropLast(1).map { it.label })

        // Verify all 33 Myanmar consonants (\u1000..\u1021) + essential vowels/medials/tones exist across Base + Shift
        // (unified smart ာ key handles both \u102C and \u102B automatically)
        val allOutputs = (baseRows + shiftRows).flatten().flatMap { listOfNotNull(it.output, it.longPressOutput) }.toSet()
        for (cp in '\u1000'..'\u1021') {
            assertTrue("Missing Myanmar consonant $cp", cp.toString() in allOutputs)
        }
        val essentialMarks = listOf("\u1031", "\u103B", "\u103C", "\u103D", "\u103E", "\u102D", "\u102E", "\u102F", "\u1030", "\u102C", "\u1032", "\u1036", "\u1037", "\u1038", "\u1039", "\u103A", "\u104F")
        essentialMarks.forEach { mark ->
            assertTrue("Missing Myanmar mark $mark", mark in allOutputs)
        }
    }

    @Test
    fun visualStyleSupportsStackedConsonantsWithAndWithoutVowelE() {
        // မ + ္ + မ -> မ္မ
        assertEquals("\u1019\u1039\u1019", typeSequence("\u1019\u1039\u1019"))
        // ေ + က + ္ + က -> က္ကေ
        assertEquals("\u1000\u1039\u1000\u1031", typeSequence("\u1031\u1000\u1039\u1000"))
    }

    @Test
    fun backspaceDeletesWholeEmojiSequences() {
        // Surrogate pair emoji 😂
        val laughing = "hi😂"
        assertEquals("hi", laughing.dropLast(MyanmarUnicodeEngine.computeBackspaceDeleteCount(laughing)))

        // Regional indicator flag 🇲🇲 (4 UTF-16 code units)
        val flag = "MM🇲🇲"
        assertEquals("MM", flag.dropLast(MyanmarUnicodeEngine.computeBackspaceDeleteCount(flag)))

        // ZWJ emoji ❤️‍🔥
        val heartOnFire = "a❤️‍🔥"
        assertEquals("a", heartOnFire.dropLast(MyanmarUnicodeEngine.computeBackspaceDeleteCount(heartOnFire)))

        // Skin tone modifier 👍🏽
        val thumbsUp = "ok👍🏽"
        assertEquals("ok", thumbsUp.dropLast(MyanmarUnicodeEngine.computeBackspaceDeleteCount(thumbsUp)))
    }

    @Test
    fun cursorSteppingSkipsWholeEmojiClustersSafely() {
        val text = "a😂🇲🇲b"
        val end = text.length
        val beforeB = MyanmarUnicodeEngine.stepCursorBackward(text, end)
        assertEquals("a😂🇲🇲".length, beforeB)
        val beforeFlag = MyanmarUnicodeEngine.stepCursorBackward(text, beforeB)
        assertEquals("a😂".length, beforeFlag)
        val beforeEmoji = MyanmarUnicodeEngine.stepCursorBackward(text, beforeFlag)
        assertEquals(1, beforeEmoji)
        val atStart = MyanmarUnicodeEngine.stepCursorBackward(text, beforeEmoji)
        assertEquals(0, atStart)

        assertEquals(1, MyanmarUnicodeEngine.stepCursorForward(text, 0))
        assertEquals("a😂".length, MyanmarUnicodeEngine.stepCursorForward(text, 1))
        assertEquals("a😂🇲🇲".length, MyanmarUnicodeEngine.stepCursorForward(text, "a😂".length))
        assertEquals(end, MyanmarUnicodeEngine.stepCursorForward(text, "a😂🇲🇲".length))
    }

    @Test
    fun bottomRowIncludesEmojiKeyAndCleanSpaceLabel() {
        val myanmarBottom = com.example.keyboard.MyanmarLayouts.rowsFor(
            com.example.keyboard.KeyboardMode.MYANMAR_BASE,
            showNumberRow = false
        ).last()
        assertTrue(myanmarBottom.any { it.actionType == com.example.keyboard.KeyActionType.EMOJI })
        assertEquals(
            "မြန်မာ",
            myanmarBottom.first { it.actionType == com.example.keyboard.KeyActionType.SPACE }.label
        )

        val englishBottom = com.example.keyboard.MyanmarLayouts.rowsFor(
            com.example.keyboard.KeyboardMode.ENGLISH_LOWER,
            showNumberRow = false
        ).last()
        assertTrue(englishBottom.any { it.actionType == com.example.keyboard.KeyActionType.EMOJI })
        assertEquals(
            "English",
            englishBottom.first { it.actionType == com.example.keyboard.KeyActionType.SPACE }.label
        )

        // Verify Spacebar is strictly centered with Emoji + Settings on the left and combined punctuation + Language on the right
        com.example.keyboard.KeyboardMode.entries.forEach { mode ->
            val bottom = com.example.keyboard.MyanmarLayouts.rowsFor(mode, showNumberRow = false).last()
            val spaceIdx = bottom.indexOfFirst { it.actionType == com.example.keyboard.KeyActionType.SPACE }
            val leftKeys = bottom.subList(0, spaceIdx)
            val rightKeys = bottom.subList(spaceIdx + 1, bottom.size)
            assertEquals("Key count symmetry failed for $mode", leftKeys.size, rightKeys.size)
            assertTrue("Emoji key should be on the left for $mode", leftKeys.any { it.actionType == com.example.keyboard.KeyActionType.EMOJI })
            assertTrue("Settings key should be on the bottom row left for $mode", leftKeys.any { it.actionType == com.example.keyboard.KeyActionType.SETTINGS })
            assertTrue("Language key should be on the right for $mode", rightKeys.any { it.actionType == com.example.keyboard.KeyActionType.SWITCH_LANGUAGE })
            val punctKey = rightKeys.first { it.actionType == com.example.keyboard.KeyActionType.CHARACTER }
            if (mode.isMyanmar) {
                assertEquals("၊", punctKey.label)
                assertEquals("\u104A", punctKey.output)
                assertEquals("။", punctKey.longPressLabel)
                assertEquals("\u104B", punctKey.longPressOutput)
            } else {
                assertEquals(".", punctKey.label)
                assertEquals(",", punctKey.longPressLabel)
            }
            val leftWeight = leftKeys.sumOf { it.weight.toDouble() }
            val rightWeight = rightKeys.sumOf { it.weight.toDouble() }
            assertEquals("Weight symmetry failed for $mode", leftWeight, rightWeight, 0.001)
        }
    }

    private fun typeAutoSequence(sequence: String): String {
        var buffer = ""
        for (ch in sequence) {
            val edit = MyanmarUnicodeEngine.computeEdit(
                textBeforeCursor = buffer,
                incoming = ch.toString(),
                typingStyle = TypingStyle.VISUAL,
                autoOrderCorrection = true
            )
            if (edit.deleteBeforeCursor > 0) {
                buffer = buffer.dropLast(edit.deleteBeforeCursor)
            }
            buffer += edit.commitText
        }
        return buffer
    }

    @Test
    fun autoOrderSupportsBothVisualAndPhoneticBasicSyllables() {
        // Visual order
        assertEquals("ကေ", typeAutoSequence("\u1031\u1000"))
        assertEquals("မြန်မာ", typeAutoSequence("\u103C\u1019\u1014\u103A\u1019\u102C"))
        assertEquals("ပြော", typeAutoSequence("\u1031\u103C\u1015\u102C"))
        assertEquals("ပြော", typeAutoSequence("\u103C\u1031\u1015\u102C"))
        assertEquals("ကျေးဇူး", typeAutoSequence("\u1031\u1000\u103B\u1038\u1007\u1030\u1038"))

        // Phonetic order
        assertEquals("ကေ", typeAutoSequence("\u1000\u1031"))
        assertEquals("မြန်မာ", typeAutoSequence("\u1019\u103C\u1014\u103A\u1019\u102C"))
        assertEquals("ပြော", typeAutoSequence("\u1015\u103C\u1031\u102C"))
        assertEquals("ပြော", typeAutoSequence("\u1015\u1031\u103C\u102C"))
        assertEquals("ကျေးဇူး", typeAutoSequence("\u1000\u103B\u1031\u1038\u1007\u1030\u1038"))
    }

    @Test
    fun autoOrderHandlesMultiSyllableWordsInBothVisualAndPhoneticOrder() {
        // နေကောင်းလား: Visual vs Phonetic
        assertEquals(
            "နေကောင်းလား",
            typeAutoSequence("\u1031\u1014\u1031\u1000\u102C\u1004\u103A\u1038\u101C\u102C\u1038")
        )
        assertEquals(
            "နေကောင်းလား",
            typeAutoSequence("\u1014\u1031\u1000\u1031\u102C\u1004\u103A\u1038\u101C\u102C\u1038")
        )

        // နေတယ် & မေမေ & နေပြီ & နေပြည်တော်: Phonetic + Visual + Mixed
        assertEquals("နေတယ်", typeAutoSequence("\u1014\u1031\u1010\u101A\u103A"))
        assertEquals("နေတယ်", typeAutoSequence("\u1031\u1014\u1010\u101A\u103A"))
        assertEquals("မေမေ", typeAutoSequence("\u1019\u1031\u1019\u1031"))
        assertEquals("မေမေ", typeAutoSequence("\u1031\u1019\u1031\u1019"))
        assertEquals("နေပြီ", typeAutoSequence("\u1014\u1031\u103C\u1015\u102E"))
        assertEquals("နေပြီ", typeAutoSequence("\u1031\u1014\u103C\u1015\u102E"))
        assertEquals("နေပြီ", typeAutoSequence("\u1014\u1031\u1015\u103C\u102E"))
        assertEquals(
            "အဆင်ပြေလား",
            typeAutoSequence("\u1021\u1006\u1004\u103A\u1031\u103C\u1015\u101C\u102C\u1038")
        )
        assertEquals(
            "အဆင်ပြေလား",
            typeAutoSequence("\u1021\u1006\u1004\u103A\u1015\u103C\u1031\u101C\u102C\u1038")
        )
        // Mixed order: အ + ဆ + င + ် + ေ + ပ + ြ + လ + ာ + း -> အဆင်ပြေလား (Auto Order & Visual)
        assertEquals(
            "အဆင်ပြေလား",
            typeAutoSequence("\u1021\u1006\u1004\u103A\u1031\u1015\u103C\u101C\u102C\u1038")
        )
        assertEquals(
            "အဆင်ပြေလား",
            typeSequence("\u1021\u1006\u1004\u103A\u1031\u1015\u103C\u101C\u102C\u1038", TypingStyle.VISUAL)
        )
        assertEquals(
            "အဆင်ပြေတယ်",
            typeAutoSequence("\u1021\u1006\u1004\u103A\u1031\u1015\u103C\u1010\u101A\u103A")
        )
        assertEquals(
            "အဆင်ပြေပါတယ်",
            typeAutoSequence("\u1021\u1006\u1004\u103A\u1031\u1015\u103C\u1015\u102C\u1010\u101A\u103A")
        )
        assertEquals(
            "ပြေလေး",
            typeAutoSequence("\u1031\u1015\u103C\u1031\u101C\u1038")
        )
    }

    @Test
    fun autoOrderRetroCorrectsMidWordVisualPrefixesAndCommonWords() {
        // Phonological retro-correction: illegal ာင် / ာက် / ာ် / bare C+း / bare C+့
        assertEquals("မကောင်း", typeAutoSequence("\u1019\u1031\u1000\u102C\u1004\u103A\u1038"))
        assertEquals("မကောင်း", typeAutoSequence("\u1019\u1000\u1031\u102C\u1004\u103A\u1038"))
        assertEquals("တယောက်", typeAutoSequence("\u1010\u1031\u101A\u102C\u1000\u103A"))
        assertEquals("မခေါ်", typeAutoSequence("\u1019\u1031\u1001\u102B\u103A"))
        assertEquals("မပျော်", typeAutoSequence("\u1019\u1031\u1015\u103B\u102C\u103A"))
        assertEquals("ကလေး", typeAutoSequence("\u1000\u1031\u101C\u1038"))
        assertEquals("ကလေး", typeAutoSequence("\u1000\u101C\u1031\u1038"))
        assertEquals("မပေး", typeAutoSequence("\u1019\u1031\u1015\u1038"))
        assertEquals("မနေ့", typeAutoSequence("\u1019\u1031\u1014\u1037"))
        assertEquals("မတွေ့", typeAutoSequence("\u1019\u1031\u1010\u103D\u1037"))
        assertEquals("မပြေး", typeAutoSequence("\u1019\u1031\u103C\u1015\u1038"))

        // အ + ေ + C (Visual) vs အ + C + ေ (Phonetic) vs အေး/အောင် (Phonetic)
        assertEquals("အမေ", typeAutoSequence("\u1021\u1031\u1019"))
        assertEquals("အမေ", typeAutoSequence("\u1021\u1019\u1031"))
        assertEquals("အပေါ်", typeAutoSequence("\u1021\u1031\u1015\u102B\u103A"))
        assertEquals("အေး", typeAutoSequence("\u1021\u1031\u1038"))
        assertEquals("အေး", typeAutoSequence("\u1031\u1021\u1038"))
        assertEquals("အောင်", typeAutoSequence("\u1021\u1031\u102C\u1004\u103A"))
        assertEquals("အမြဲ", typeAutoSequence("\u1021\u103C\u1019\u1032"))
        assertEquals("အမြဲ", typeAutoSequence("\u1021\u1019\u103C\u1032"))
        assertEquals("အခြေ", typeAutoSequence("\u1021\u1031\u103C\u1001"))

        // Curated high-frequency ambiguous word corrections
        assertEquals("သဘော", typeAutoSequence("\u101E\u1031\u1018\u102C"))
        assertEquals("မပြော", typeAutoSequence("\u1019\u1031\u103C\u1015\u102C"))
        assertEquals("မပြော", typeAutoSequence("\u1019\u103C\u1031\u1015\u102C"))
        assertEquals("မပြော", typeAutoSequence("\u1019\u1015\u103C\u1031\u102C"))
        assertEquals("မဖြစ်", typeAutoSequence("\u1019\u103C\u1016\u1005\u103A"))
        assertEquals("မဖြစ်", typeAutoSequence("\u1019\u1016\u103C\u1005\u103A"))
        assertEquals("မပြီး", typeAutoSequence("\u1019\u103C\u1015\u102E\u1038"))
        assertEquals("မကြိုက်", typeAutoSequence("\u1019\u103C\u1000\u102D\u102F\u1000\u103A"))

        // ည + ေ + C (visual & double ေ) -> ညနေ, ဒီညနေ, ညဈေး, ညပြေး; while phonetic ညနေ and ညောင် stay intact
        assertEquals("ညနေ", typeAutoSequence("\u100A\u1031\u1014"))
        assertEquals("ညနေ", typeAutoSequence("\u100A\u1031\u1031\u1014"))
        assertEquals("ညနေ", typeAutoSequence("\u100A\u1014\u1031"))
        assertEquals("ညနေ", typeSequence("\u100A\u1031\u1014", TypingStyle.VISUAL))
        assertEquals("ဒီညနေ", typeAutoSequence("\u1012\u102E\u100A\u1031\u1014"))
        assertEquals("ညဈေး", typeAutoSequence("\u100A\u1031\u1008\u1038"))
        assertEquals("ညပြေး", typeAutoSequence("\u100A\u1031\u103C\u1015\u1038"))
        assertEquals("ညောင်", typeAutoSequence("\u100A\u1031\u102C\u1004\u103A"))
        assertEquals("ညောင်း", typeAutoSequence("\u100A\u1031\u102C\u1004\u103A\u1038"))
        assertEquals("တနေကုန်", typeAutoSequence("\u1010\u1031\u1014\u1000\u102F\u1014\u103A"))

        // Canonical ligature ဥ + ီ -> ဦ and ံ + ု -> ုံ
        assertEquals("ဦး", typeAutoSequence("\u1025\u102E\u1038"))
        assertEquals("ကုံ", typeAutoSequence("\u1000\u1036\u102F"))
    }

    @Test
    fun disablingAutoOrderCorrectionUsesStrictManualMode() {
        // Strict Phonetic (LOGICAL) does NOT reorder visual ေ + က
        assertEquals("\u1031\u1000", typeSequence("\u1031\u1000", style = TypingStyle.LOGICAL))
        // Strict Visual treats ေ after န as a pending prefix for the next consonant
        val strictVisual = typeSequence("\u1014\u1031\u1010", style = TypingStyle.VISUAL)
        assertEquals("\u1014\u1010\u1031", strictVisual)
    }

    @Test
    fun layoutIncludesSingleTapThawWordKey() {
        val expectedWord = "\u101E\u103C\u1031\u102C\u103A" // သြော်
        val shiftKeys = com.example.keyboard.MyanmarLayouts.rowsFor(
            com.example.keyboard.KeyboardMode.MYANMAR_SHIFT,
            showNumberRow = false
        ).flatten()
        val symbolKeys = com.example.keyboard.MyanmarLayouts.rowsFor(
            com.example.keyboard.KeyboardMode.SYMBOLS_MYANMAR,
            showNumberRow = false
        ).flatten()
        val baseKeys = com.example.keyboard.MyanmarLayouts.rowsFor(
            com.example.keyboard.KeyboardMode.MYANMAR_BASE,
            showNumberRow = false
        ).flatten()

        assertTrue(shiftKeys.any { it.label == expectedWord && it.output == expectedWord })
        assertTrue(symbolKeys.any { it.label == expectedWord && it.output == expectedWord })
        assertTrue(baseKeys.any { it.longPressLabel == expectedWord && it.longPressOutput == expectedWord })

        val edit = MyanmarUnicodeEngine.computeEdit("", expectedWord, TypingStyle.VISUAL, autoOrderCorrection = true)
        assertEquals(0, edit.deleteBeforeCursor)
        assertEquals(expectedWord, edit.commitText)
    }

    @Test
    fun doubleTapReplacePreservesVisualAndAutoOrderContext() {
        fun applyEdit(buffer: String, edit: com.example.keyboard.TextEdit): String {
            val trimmed = if (edit.deleteBeforeCursor > 0) {
                buffer.dropLast(edit.deleteBeforeCursor.coerceAtMost(buffer.length))
            } else {
                buffer
            }
            return trimmed + edit.commitText
        }

        fun doubleTapAfter(
            initialBuffer: String,
            firstTap: String,
            secondaryOutput: String,
            style: TypingStyle = TypingStyle.VISUAL,
            autoOrder: Boolean = true
        ): String {
            val edit1 = MyanmarUnicodeEngine.computeEdit(initialBuffer, firstTap, style, autoOrder)
            val delCount = edit1.deleteBeforeCursor.coerceAtMost(initialBuffer.length)
            val snapshot = com.example.keyboard.LastCommitSnapshot(
                deletedText = if (delCount > 0) initialBuffer.takeLast(delCount) else "",
                committedText = edit1.commitText
            )
            val afterFirstTap = applyEdit(initialBuffer, edit1)
            val edit2 = MyanmarUnicodeEngine.computeDoubleTapReplaceEdit(
                textBeforeCursor = afterFirstTap,
                snapshot = snapshot,
                replacement = secondaryOutput,
                typingStyle = style,
                autoOrderCorrection = autoOrder
            )
            return applyEdit(afterFirstTap, edit2)
        }

        // Simple consonant: double-tap တ → ဝ
        assertEquals("ဝ", doubleTapAfter("", "တ", "ဝ"))

        // Visual prefix preserved: ေ + double-tap တ → ဝေ
        val pendingE = applyEdit("", MyanmarUnicodeEngine.computeEdit("", "\u1031", TypingStyle.VISUAL, true))
        assertEquals("ဝေ", doubleTapAfter(pendingE, "တ", "ဝ"))

        // Post-base medial reordered on vowel E: ကေ + double-tap ျ (alt ှ) → ကှေ
        assertEquals("\u1000\u103E\u1031", doubleTapAfter("\u1000\u1031", "\u103B", "\u103E"))

        // Mid-word double-tap ေ (alt ဗ) in both Auto Order and strict Visual mode: မ + double-tap ေ → မဗ
        assertEquals("မဗ", doubleTapAfter("မ", "\u1031", "ဗ", TypingStyle.VISUAL, autoOrder = true))
        assertEquals("မဗ", doubleTapAfter("မ", "\u1031", "ဗ", TypingStyle.VISUAL, autoOrder = false))

        // Vowel/medial replacements: က + double-tap ိ → ကီ, က + double-tap ာ → ကွ, ပ + double-tap ာ → ပွ, ၊ double-tap → ။
        assertEquals("ကီ", doubleTapAfter("က", "\u102D", "\u102E"))
        assertEquals("ကွ", doubleTapAfter("က", "\u102C", "\u103D"))
        assertEquals("ပွ", doubleTapAfter("ပ", "\u102C", "\u103D"))
        assertEquals("။", doubleTapAfter("က", "\u104A", "\u104B").takeLast(1))

        // Virama double-tap → သြော်
        assertEquals("\u101E\u103C\u1031\u102C\u103A", doubleTapAfter("", "\u1039", "\u101E\u103C\u1031\u102C\u103A"))
    }

    @Test
    fun smartAaKeyAutoSelectsRoundAndTallFormsAcrossAllModes() {
        // Explicit user examples: တ + ါ/ာ = တာ (\u1010\u102C), ပ + ါ/ာ = ပါ (\u1015\u102B)
        assertEquals("\u1010\u102C", typeAutoSequence("\u1010\u102B"))
        assertEquals("\u1010\u102C", typeAutoSequence("\u1010\u102C"))
        assertEquals("\u1015\u102B", typeAutoSequence("\u1015\u102B"))
        assertEquals("\u1015\u102B", typeAutoSequence("\u1015\u102C"))

        // Works in Visual and Logical manual modes as well
        assertEquals("\u1010\u102C", typeSequence("\u1010\u102B", TypingStyle.VISUAL))
        assertEquals("\u1015\u102B", typeSequence("\u1015\u102C", TypingStyle.VISUAL))
        assertEquals("\u1010\u102C", typeSequence("\u1010\u102B", TypingStyle.LOGICAL))
        assertEquals("\u1015\u102B", typeSequence("\u1015\u102C", TypingStyle.LOGICAL))

        // All 6 tall-AA consonants: ခါ, ဂါ, ငါ, ဒါ, ပါ, ဝါ
        assertEquals("\u1001\u102B", typeAutoSequence("\u1001\u102C"))
        assertEquals("\u1002\u102B", typeAutoSequence("\u1002\u102C"))
        assertEquals("\u1004\u102B", typeAutoSequence("\u1004\u102C"))
        assertEquals("\u1012\u102B", typeAutoSequence("\u1012\u102C"))
        assertEquals("\u1015\u102B", typeAutoSequence("\u1015\u102C"))
        assertEquals("\u101D\u102B", typeAutoSequence("\u101D\u102C"))

        // Tall-AA consonants combined with Vowel E (both Visual and Phonetic): ပေါ, ခေါ, ငေါ, ဒေါ်, ဝေါ
        assertEquals("\u1015\u1031\u102B", typeAutoSequence("\u1031\u1015\u102C"))
        assertEquals("\u1015\u1031\u102B", typeAutoSequence("\u1015\u1031\u102C"))
        assertEquals("\u1001\u1031\u102B\u103A", typeAutoSequence("\u1031\u1001\u102C\u103A"))
        assertEquals("\u1012\u1031\u102B\u103A", typeAutoSequence("\u1031\u1012\u102C\u103A"))
        assertEquals("\u1019\u1001\u1031\u102B\u103A", typeAutoSequence("\u1019\u1031\u1001\u102C\u103A"))
        assertEquals("\u1021\u1015\u1031\u102B\u103A", typeAutoSequence("\u1021\u1031\u1015\u102C\u103A"))

        // Medials attached to tall-AA consonants switch cleanly to Round AA (ာ, U+102C)
        assertEquals("\u1015\u103C\u102C", typeAutoSequence("\u103C\u1015\u102B"))          // ပြာ
        assertEquals("\u1015\u103C\u1031\u102C", typeAutoSequence("\u1015\u1031\u103C\u102B")) // ပြော (out-of-order phonetic)
        assertEquals("\u1015\u103B\u102C\u1038", typeAutoSequence("\u1015\u103B\u102B\u1038")) // ပျား
        assertEquals("\u1015\u103D\u102C\u1038", typeAutoSequence("\u1015\u103D\u102B\u1038")) // ပွား
        assertEquals("\u1001\u103D\u102C", typeAutoSequence("\u1001\u103D\u102B"))          // ခွာ
        assertEquals("\u1004\u103E\u102C\u1038", typeAutoSequence("\u1004\u103E\u102B\u1038")) // ငှား

        // Out-of-order medial typed after AA still converts Tall AA -> Round AA: ပ+ာ+ျ -> ပျာ
        assertEquals("\u1015\u103B\u102C", typeAutoSequence("\u1015\u102C\u103B"))

        // Stacked consonants: သဒ္ဒါ (tall ါ) vs ကမ္ဘာ (round ာ)
        assertEquals("\u101E\u1012\u1039\u1012\u102B", typeAutoSequence("\u101E\u1012\u1039\u1012\u102C"))
        assertEquals("\u1000\u1019\u1039\u1018\u102C", typeAutoSequence("\u1000\u1019\u1039\u1018\u102B"))
    }

    @Test
    fun secondaryKeyGestureModesResolveCorrectly() {
        assertTrue(com.example.data.SecondaryKeyGesture.LONG_PRESS.allowsLongPress)
        assertFalse(com.example.data.SecondaryKeyGesture.LONG_PRESS.allowsDoubleTap)

        assertFalse(com.example.data.SecondaryKeyGesture.DOUBLE_TAP.allowsLongPress)
        assertTrue(com.example.data.SecondaryKeyGesture.DOUBLE_TAP.allowsDoubleTap)

        assertTrue(com.example.data.SecondaryKeyGesture.BOTH.allowsLongPress)
        assertTrue(com.example.data.SecondaryKeyGesture.BOTH.allowsDoubleTap)
    }
}
