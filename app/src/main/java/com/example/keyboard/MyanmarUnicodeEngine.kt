package com.example.keyboard

import com.example.data.TypingStyle

/**
 * Result of applying a keystroke relative to the current cursor.
 */
data class TextEdit(
    val deleteBeforeCursor: Int,
    val commitText: String
)

/**
 * Snapshot of the most recent character commit so a fast double-tap can roll back the first
 * keystroke cleanly (even when Visual or Auto Order reordered marks) before applying the
 * secondary character.
 */
data class LastCommitSnapshot(
    val deletedText: String,
    val committedText: String
)

/**
 * Pure-Kotlin Myanmar Unicode (UTN #11) typing engine supporting true Visual Typing Style
 * as well as Standard Logical Unicode order.
 *
 * In Visual Typing Style (default):
 * - Pre-base visual glyphs — vowel sign E (ေ, U+1031) and medial Ra (ြ, U+103C) — are ALWAYS
 *   typed BEFORE their consonant (e.g., ေ + က → ကေ, ေ + ခ → ခေ, ြ + မ → မြ, ေ + ြ + ပ + ာ → ပြော).
 * - Works seamlessly across multi-syllable words without spaces (e.g., နေကောင်းလား, မကောင်း,
 *   အဆင်ပြေလား): when ေ or ြ is typed after an existing Myanmar syllable, a temporary invisible
 *   Zero-Width Space (U+200B) isolates the pending visual prefix so it never attaches backward
 *   to the previous consonant. Once the target consonant is typed, both the temporary U+200B and
 *   pending prefix are cleanly replaced with canonical Myanmar Unicode.
 * - Post-base medials (ျ ွ ှ) and combining marks (ိ ီ ု ူ ါ ာ ဲ ံ ် ့ း) are automatically sorted
 *   into canonical Unicode order (e.g., ေ + က + ျ + း → ကျေး, က + ု + ိ → ကို).
 */
object MyanmarUnicodeEngine {

    const val PENDING_MARKER = '\u200B'        // Temporary ZWSP isolating mid-word visual prefix
    private const val VOWEL_E = '\u1031'       // ေ
    private const val MEDIAL_YA = '\u103B'     // ျ
    private const val MEDIAL_RA = '\u103C'     // ြ
    private const val MEDIAL_WA = '\u103D'     // ွ
    private const val MEDIAL_HA = '\u103E'     // ှ
    private const val VIRAMA = '\u1039'        // ္ (subjoined consonant stacker)
    private const val ASAT = '\u103A'          // ်

    private const val LETTER_A = '\u1021'      // အ
    private const val LETTER_KA = '\u1000'     // က
    private const val LETTER_NGA = '\u1004'    // င
    private const val LETTER_NYA = '\u100A'    // ည
    private const val LETTER_U = '\u1025'      // ဥ
    private const val LETTER_UU = '\u1026'     // ဦ
    private const val VOWEL_II = '\u102E'      // ီ
    private const val TALL_AA = '\u102B'       // ါ
    private const val ROUND_AA = '\u102C'      // ာ
    private const val DOT_BELOW = '\u1037'     // ့
    private const val VISARGA = '\u1038'       // း

    /**
     * Burmese consonants that legitimately take Medial Ra (ြ) phonetically.
     * After any other consonant (e.g. အ + ြ + မ + ဲ → အမြဲ, တ + ြ + ခ + ာ + း → တခြား),
     * incoming ြ is unambiguously a visual prefix for the following consonant.
     */
    private val CONSONANTS_TAKING_MEDIAL_RA = setOf(
        '\u1000', // က
        '\u1001', // ခ
        '\u1002', // ဂ
        '\u1004', // င
        '\u1015', // ပ
        '\u1016', // ဖ
        '\u1017', // ဗ
        '\u1019', // မ
        '\u101E'  // သ (သြ)
    )

    /**
     * Myanmar consonants that take Tall AA (ါ, U+102B) when no medial (ျ, ြ, ွ, ှ) is present.
     * All other consonants — and any consonant carrying a medial — take Round AA (ာ, U+102C).
     */
    private val CONSONANTS_TAKING_TALL_AA = setOf(
        '\u1001', // ခ -> ခါ, ခေါ
        '\u1002', // ဂ -> ဂါ, ဂေါ
        '\u1004', // င -> ငါ, ငေါ
        '\u1012', // ဒ -> ဒါ, ဒေါ
        '\u1015', // ပ -> ပါ, ပေါ
        '\u101D'  // ဝ -> ဝါ, ဝေါ
    )

    /**
     * Curated high-frequency Burmese word corrections for visually-typed bare-consonant prefixes
     * whose intermediate codepoints happen to look syntactically valid in phonetic order.
     */
    private val AUTO_WORD_CORRECTIONS: List<Pair<String, String>> = listOf(
        // Visual C1 + ေ + C2 + ... where C1ေC2... is not a valid everyday Burmese word
        "သေဘာ" to "သဘော",
        "မေပြာ" to "မပြော",
        "မြေပာ" to "မပြော",
        "မြေပါ" to "မပြော",
        "စေန" to "စနေ",
        "ကေန" to "ကနေ",
        "တေန" to "တနေ",
        "အဆင်ပေပြာ" to "အဆင်ပြေပါ",
        // Visual မ + ြ + C2 + ... (negation prefix မ followed by medial-Ra verb/adjective)
        "မြဖစ်" to "မဖြစ်",
        "မြပီး" to "မပြီး",
        "မြကာ" to "မကြာ",
        "မြကီး" to "မကြီး",
        "မြကိုက်" to "မကြိုက်",
        "မြကား" to "မကြား",
        "မြကည့်" to "မကြည့်",
        "မြကံ" to "မကြံ",
        "မြပန်" to "မပြန်",
        "မြပည့်" to "မပြည့်",
        "မြပတ်" to "မပြတ်",
        "မြပု" to "မပြု",
        "မြပင်" to "မပြင်",
        "မြပောင်း" to "မပြောင်း",
        "မြပုံး" to "မပြုံး",
        "မြမင်" to "မမြင်",
        "မြမန်" to "မမြန်",
        "မြမဲ" to "မမြဲ",
        "မြဖူ" to "မဖြူ",
        "မြဖေ" to "မဖြေ",
        "မြဖတ်" to "မဖြတ်",
        "မြဖည့်" to "မဖြည့်",
        "မြခား" to "မခြား",
        "မြခောက်" to "မခြောက်"
    )

    fun isConsonant(ch: Char): Boolean =
        ch in '\u1000'..'\u1021' || ch == '\u103F'

    fun isMedial(ch: Char): Boolean =
        ch == MEDIAL_YA || ch == MEDIAL_RA || ch == MEDIAL_WA || ch == MEDIAL_HA

    fun isVisualPrefix(ch: Char): Boolean =
        ch == VOWEL_E || ch == MEDIAL_RA

    fun isCombiningMark(ch: Char): Boolean = markPriority(ch) != null

    /**
     * Canonical Myanmar Unicode (UTN #11) mark ordering priority after a base consonant.
     */
    private fun markPriority(ch: Char): Int? = when (ch) {
        MEDIAL_YA -> 10
        MEDIAL_RA -> 11
        MEDIAL_WA -> 12
        MEDIAL_HA -> 13
        VOWEL_E -> 20
        '\u102D', '\u102E' -> 30 // ိ ီ
        '\u102F', '\u1030' -> 35 // ု ူ
        '\u102B', '\u102C' -> 40 // ါ ာ
        '\u1032' -> 45           // ဲ
        '\u1036' -> 50           // ံ
        ASAT -> 60               // ်
        '\u1037' -> 65           // ့
        '\u1038' -> 70           // း
        else -> null
    }

    fun computeEdit(
        textBeforeCursor: String,
        incoming: String,
        typingStyle: TypingStyle = TypingStyle.VISUAL,
        autoOrderCorrection: Boolean = false
    ): TextEdit {
        if (incoming.length != 1) {
            return TextEdit(deleteBeforeCursor = 0, commitText = incoming)
        }

        val ch = incoming[0]

        if (autoOrderCorrection) {
            return computeAutoOrderEdit(textBeforeCursor, ch)
        }

        if (typingStyle == TypingStyle.VISUAL) {
            // 1. Visual prefix (ေ or ြ) is ALWAYS treated as pre-base for the NEXT consonant.
            if (isVisualPrefix(ch)) {
                return handleVisualPrefixInput(textBeforeCursor, ch)
            }

            // 1b. Out-of-order ေ + C1 + ြ followed by non-consonant or a consonant that cannot take ြ
            //     (e.g. အဆင် + ေ + ပ + ြ + လ + ာ + း -> အဆင်ပြေလား, ေ + ပ + ြ + ာ -> ပြော)
            val foldedEdit = tryFoldPendingMedialRaOntoPrecedingSyllable(textBeforeCursor, ch)
            if (foldedEdit != null) {
                return foldedEdit
            }

            // 2. Consonant typed while a visual prefix (ေ, ြ, ေြ, or ြေ) is pending, OR stacked
            //    after a consonant that already received visual ေ (e.g. ေ + က + ္ + က -> က္ကေ):
            if (isConsonant(ch)) {
                if (textBeforeCursor.length >= 3 &&
                    textBeforeCursor.last() == VIRAMA &&
                    textBeforeCursor[textBeforeCursor.length - 2] == VOWEL_E &&
                    isConsonant(textBeforeCursor[textBeforeCursor.length - 3])
                ) {
                    return TextEdit(
                        deleteBeforeCursor = 2,
                        commitText = "$VIRAMA$ch$VOWEL_E"
                    )
                }
                val pending = findTrailingPendingVisualPrefix(textBeforeCursor)
                if (pending != null) {
                    val reorderedMarks = buildString {
                        if (MEDIAL_RA in pending.prefixMarks) append(MEDIAL_RA)
                        if (VOWEL_E in pending.prefixMarks) append(VOWEL_E)
                    }
                    return TextEdit(
                        deleteBeforeCursor = pending.totalLength,
                        commitText = "$ch$reorderedMarks"
                    )
                }
            }
        }

        // 3. Combining mark typed after an attached consonant cluster:
        //    Auto-select ာ vs ါ and normalize marks into canonical Myanmar Unicode order
        //    (e.g. တ+ာ -> တာ, ပ+ာ -> ပါ, ေ+က+ျ -> ကျေ, က+ု+ိ -> ကို, က+့+ာ -> ကာ့).
        val effectiveCh = if (ch == ROUND_AA || ch == TALL_AA) {
            resolveSmartAaChar(textBeforeCursor)
        } else {
            ch
        }
        if (isCombiningMark(effectiveCh) && textBeforeCursor.isNotEmpty()) {
            return normalizeIncomingCombiningMark(textBeforeCursor, effectiveCh)
        }

        return TextEdit(deleteBeforeCursor = 0, commitText = effectiveCh.toString())
    }

    /**
     * Smart Dual-Order (Visual + Phonetic) Auto Order Correction engine.
     * Allows users to freely type Myanmar in Visual order (ေ+က, ြ+မ), Phonetic/Logical order
     * (က+ေ, မ+ြ), or even mix both styles in the same sentence, automatically applying
     * canonical Unicode order and correcting words when needed.
     */
    private fun computeAutoOrderEdit(textBeforeCursor: String, ch: Char): TextEdit {
        // Operate on a bounded trailing window for guaranteed O(1) latency
        val windowStart = (textBeforeCursor.length - 24).coerceAtLeast(0)
        val before = textBeforeCursor.substring(windowStart)

        val baseEdit = computeAutoOrderBaseEdit(before, ch)
        val updated = applyEdit(before, baseEdit)
        val corrected = applyPostCommitAutoCorrections(updated)

        return if (corrected == updated) {
            baseEdit
        } else {
            diffToTextEdit(before, corrected)
        }
    }

    private fun computeAutoOrderBaseEdit(before: String, ch: Char): TextEdit {
        // 1. Canonical independent vowel ligature: ဥ + ီ → ဦ
        if (ch == VOWEL_II && before.endsWith(LETTER_U)) {
            return TextEdit(deleteBeforeCursor = 1, commitText = LETTER_UU.toString())
        }

        // 2. Incoming Vowel E (ေ): attach phonetically if trailing syllable can take ေ,
        //    otherwise isolate as a visual prefix for the next consonant.
        if (ch == VOWEL_E) {
            val existingPending = findTrailingPendingVisualPrefix(before)
            if (existingPending != null) {
                return if (VOWEL_E in existingPending.prefixMarks) {
                    TextEdit(deleteBeforeCursor = 0, commitText = "")
                } else {
                    TextEdit(deleteBeforeCursor = 0, commitText = VOWEL_E.toString())
                }
            }
            if (before.endsWith("$LETTER_NYA$VOWEL_E")) {
                return TextEdit(deleteBeforeCursor = 0, commitText = "")
            }
            if (canTrailingSyllableTakeVowelE(before)) {
                return TextEdit(deleteBeforeCursor = 0, commitText = VOWEL_E.toString())
            }
            return handleVisualPrefixInput(before, VOWEL_E)
        }

        // 3. Incoming Medial Ra (ြ): attach phonetically only if trailing syllable is a bare
        //    consonant that legitimately takes ြ; otherwise treat as a visual prefix for next C.
        if (ch == MEDIAL_RA) {
            val existingPending = findTrailingPendingVisualPrefix(before)
            if (existingPending != null) {
                return if (MEDIAL_RA in existingPending.prefixMarks) {
                    TextEdit(deleteBeforeCursor = 0, commitText = "")
                } else {
                    TextEdit(deleteBeforeCursor = 0, commitText = MEDIAL_RA.toString())
                }
            }
            if (canTrailingSyllableTakeMedialRa(before)) {
                return TextEdit(deleteBeforeCursor = 0, commitText = MEDIAL_RA.toString())
            }
            return handleVisualPrefixInput(before, MEDIAL_RA)
        }

        // 4. Out-of-order C1 + ေ + \u200B + ြ followed by non-consonant OR consonant that cannot take ြ
        //    (e.g. ပ+ေ+ြ+ာ -> ပြော, ပ+ေ+ြ+း -> ပြေး, အဆင်+ေ+ပ+ြ+လ+ာ+း -> အဆင်ပြေလား): fold ြ onto C1!
        val foldedEdit = tryFoldPendingMedialRaOntoPrecedingSyllable(before, ch)
        if (foldedEdit != null) {
            return foldedEdit
        }

        // 5. Strip dangling PENDING_MARKER if user presses space/newline/punctuation after a pending mark
        if ((ch.isWhitespace() || ch == '\u104A' || ch == '\u104B') && before.isNotEmpty()) {
            val pending = findTrailingPendingVisualPrefix(before)
            if (pending != null && pending.totalLength > pending.prefixMarks.length) {
                return TextEdit(
                    deleteBeforeCursor = pending.totalLength,
                    commitText = pending.prefixMarks + ch
                )
            }
        }

        // 6. Incoming Myanmar consonant
        if (isConsonant(ch)) {
            // 6a. Stacked consonant after visual ေ (e.g. ေ + က + ္ + က -> က္ကေ)
            if (before.length >= 3 &&
                before.last() == VIRAMA &&
                before[before.length - 2] == VOWEL_E &&
                isConsonant(before[before.length - 3])
            ) {
                return TextEdit(deleteBeforeCursor = 2, commitText = "$VIRAMA$ch$VOWEL_E")
            }

            // 6b. Special case: (အ|ည) + ေ + \u200B + ြ + C -> (အ|ည) + C + ြ + ေ (e.g. အပြေး, အခြေ, ညပြေး)
            if (before.length >= 4 &&
                before.endsWith("$VOWEL_E$PENDING_MARKER$MEDIAL_RA") &&
                (
                    before[before.length - 4] == LETTER_NYA ||
                        (before[before.length - 4] == LETTER_A && isWordBoundaryBefore(before, before.length - 4))
                    )
            ) {
                return TextEdit(deleteBeforeCursor = 3, commitText = "$ch$MEDIAL_RA$VOWEL_E")
            }

            // 6c. Pending visual prefix (ေ, ြ, ေြ, ြေ) -> attach canonically to incoming consonant
            val pending = findTrailingPendingVisualPrefix(before)
            if (pending != null) {
                val reorderedMarks = buildString {
                    if (MEDIAL_RA in pending.prefixMarks) append(MEDIAL_RA)
                    if (VOWEL_E in pending.prefixMarks) append(VOWEL_E)
                }
                return TextEdit(
                    deleteBeforeCursor = pending.totalLength,
                    commitText = "$ch$reorderedMarks"
                )
            }

            // 6d. Unambiguous visual prefix:
            //     - အ + ေ + C (at word boundary) -> အ + C + ေ (အမေ, အဖေ, အနေ, အပေါ်, အကောင်း; အေး/အောင် intact)
            //     - ည + ေ + C (anywhere) -> ည + C + ေ (ညနေ, ဒီညနေ, ညဈေး, ညတွေ; ညောင်/ညောင်း intact)
            if (before.length >= 2 &&
                before[before.length - 1] == VOWEL_E &&
                (
                    before[before.length - 2] == LETTER_NYA ||
                        (before[before.length - 2] == LETTER_A && isWordBoundaryBefore(before, before.length - 2))
                    )
            ) {
                return TextEdit(deleteBeforeCursor = 1, commitText = "$ch$VOWEL_E")
            }

            return TextEdit(deleteBeforeCursor = 0, commitText = ch.toString())
        }

        // 7. Combining mark typed after an attached consonant cluster: smart ာ/ါ + canonical UTN #11 sort
        if (isCombiningMark(ch)) {
            val resolvedCh = if (ch == ROUND_AA || ch == TALL_AA) {
                resolveSmartAaChar(before)
            } else {
                ch
            }
            return if (before.isNotEmpty()) {
                normalizeIncomingCombiningMark(before, resolvedCh)
            } else {
                TextEdit(deleteBeforeCursor = 0, commitText = resolvedCh.toString())
            }
        }

        return TextEdit(deleteBeforeCursor = 0, commitText = ch.toString())
    }

    /**
     * Folds a pending visual Medial Ra (`\u200Bြ`) back onto the preceding `C1 + ေ` syllable
     * when `C1` validly takes Medial Ra (`{က, ခ, ဂ, င, ပ, ဖ, ဗ, မ, သ}`) and the incoming
     * character cannot take Medial Ra (e.g. `အဆင် + ေ + ပ + ြ + လ + ာ + း` → `အဆင်ပြေလား`,
     * `ေ + ပ + ြ + တ + ယ + ်` → `ပြေတယ်`, `ေ + ပ + ြ + ေ + လ + း` → `ပြေလေး`, `ပ + ေ + ြ + ာ` → `ပြော`).
     */
    private fun tryFoldPendingMedialRaOntoPrecedingSyllable(
        before: String,
        ch: Char
    ): TextEdit? {
        if (ch in CONSONANTS_TAKING_MEDIAL_RA) return null

        if (before.length >= 4 &&
            before.endsWith("$VOWEL_E$PENDING_MARKER$MEDIAL_RA") &&
            before[before.length - 4] in CONSONANTS_TAKING_MEDIAL_RA
        ) {
            val slice = before.substring((before.length - 12).coerceAtLeast(0))
            val nextText = slice.dropLast(3) + "$MEDIAL_RA$VOWEL_E"
            val resolvedCh = if (ch == ROUND_AA || ch == TALL_AA) {
                resolveSmartAaChar(nextText)
            } else {
                ch
            }
            val markEdit = if (isCombiningMark(resolvedCh)) {
                normalizeIncomingCombiningMark(nextText, resolvedCh)
            } else {
                TextEdit(0, resolvedCh.toString())
            }
            val finalWindow = applyEdit(nextText, markEdit)
            return diffToTextEdit(slice, finalWindow)
        }

        if (isConsonant(ch) &&
            before.length >= 5 &&
            before.endsWith("$VOWEL_E$PENDING_MARKER$MEDIAL_RA$VOWEL_E") &&
            before[before.length - 5] in CONSONANTS_TAKING_MEDIAL_RA
        ) {
            return TextEdit(
                deleteBeforeCursor = 4,
                commitText = "$MEDIAL_RA$VOWEL_E$ch$VOWEL_E"
            )
        }

        return null
    }

    /**
     * Resolves the unified AA vowel key to Tall AA (ါ, U+102B) after bare {ခ, ဂ, င, ဒ, ပ, ဝ}
     * (including with ေ or tone marks, e.g. ပါ, ပေါ, ခါ, ငါ, ဒါ, ဝါ, သဒ္ဒါ) and Round AA (ာ, U+102C)
     * after all other consonants or whenever a medial (ျ, ြ, ွ, ှ) is present (e.g. တာ, ကာ, ပြာ, ပြော, ပျား, ခွာ).
     */
    fun resolveSmartAaChar(textBeforeCursor: String): Char {
        if (textBeforeCursor.isEmpty()) return ROUND_AA
        var idx = textBeforeCursor.length - 1
        var hasMedial = false
        while (idx >= 0 && isCombiningMark(textBeforeCursor[idx])) {
            if (isMedial(textBeforeCursor[idx])) {
                hasMedial = true
            }
            idx--
        }
        if (idx >= 0 && isConsonant(textBeforeCursor[idx])) {
            return if (!hasMedial && textBeforeCursor[idx] in CONSONANTS_TAKING_TALL_AA) {
                TALL_AA
            } else {
                ROUND_AA
            }
        }
        return ROUND_AA
    }

    private fun normalizeIncomingCombiningMark(before: String, ch: Char): TextEdit {
        val clusterStart = findTrailingMarkClusterStart(before)
        if (clusterStart >= 0) {
            val existingMarks = before.substring(clusterStart)
            if ((ch == ROUND_AA || ch == TALL_AA) &&
                (ROUND_AA in existingMarks || TALL_AA in existingMarks)
            ) {
                return TextEdit(deleteBeforeCursor = 0, commitText = "")
            }
            if (ch in existingMarks && ch != ASAT) {
                return TextEdit(deleteBeforeCursor = 0, commitText = "")
            }
            // If an out-of-order medial is added to a syllable with Tall AA (e.g. ပါ + ျ -> ပျာ),
            // convert Tall AA to Round AA automatically.
            val adjustedExisting = if (isMedial(ch) && TALL_AA in existingMarks) {
                existingMarks.replace(TALL_AA, ROUND_AA)
            } else {
                existingMarks
            }
            val combined = (adjustedExisting + ch).toCharArray()
            val sorted = combined.sortedBy { markPriority(it) ?: Int.MAX_VALUE }
            val normalized = String(sorted.toCharArray())
            if (normalized != existingMarks + ch) {
                return TextEdit(
                    deleteBeforeCursor = existingMarks.length,
                    commitText = normalized
                )
            }
        }
        return TextEdit(deleteBeforeCursor = 0, commitText = ch.toString())
    }

    /**
     * Checks whether the trailing Myanmar syllable ends with a consonant (plus optional medials)
     * and has NO vowel, virama, asat, or tone yet — meaning phonetic ေ can validly attach.
     */
    private fun canTrailingSyllableTakeVowelE(text: String): Boolean {
        if (text.isEmpty()) return false
        var idx = text.length - 1
        while (idx >= 0 && isMedial(text[idx])) {
            idx--
        }
        return idx >= 0 && isConsonant(text[idx])
    }

    /**
     * Checks whether the trailing character is a bare consonant that legitimately takes Medial Ra (ြ).
     */
    private fun canTrailingSyllableTakeMedialRa(text: String): Boolean {
        if (text.isEmpty()) return false
        return text.last() in CONSONANTS_TAKING_MEDIAL_RA
    }

    private fun isWordBoundaryBefore(text: String, index: Int): Boolean {
        if (index <= 0) return true
        val prev = text[index - 1]
        return !isConsonant(prev) && !isCombiningMark(prev) && prev != VIRAMA
    }

    /**
     * Applies zero-false-positive Burmese phonological retro-corrections and curated high-frequency
     * word corrections when a visually-typed ေ or ြ was initially attached to a bare prefix consonant.
     */
    private fun applyPostCommitAutoCorrections(text: String): String {
        if (text.length < 3) return text

        // 1. Phonological Rule A: Illegal (ာ|ါ) + ် without ေ preceded by C1 + ေ
        //    e.g. မေတာ် → မတော်, မေခါ် → မခေါ်, မေပျာ် → မပျော်
        if (text.last() == ASAT && text.length >= 5) {
            val aaIdx = text.length - 2
            if (text[aaIdx] == ROUND_AA || text[aaIdx] == TALL_AA) {
                val fixed = tryShiftVowelEFromPrefixConsonant(text, markStartAfterMedials = aaIdx)
                if (fixed != null) return fixed
            }
        }

        // 2. Phonological Rule B: Illegal (ာ|ါ) + (က|င) + ် without ေ preceded by C1 + ေ
        //    e.g. မေကာင် → မကောင် (→ မကောင်း), တေယာက် → တယောက်, မေသာက် → မသောက်, မေရာက် → မရောက်
        if (text.last() == ASAT && text.length >= 6) {
            val codaIdx = text.length - 2
            val aaIdx = text.length - 3
            if ((text[codaIdx] == LETTER_KA || text[codaIdx] == LETTER_NGA) &&
                (text[aaIdx] == ROUND_AA || text[aaIdx] == TALL_AA)
            ) {
                val fixed = tryShiftVowelEFromPrefixConsonant(text, markStartAfterMedials = aaIdx)
                if (fixed != null) return fixed
            }
        }

        // 3. Phonological Rule C: Illegal bare consonant (+ medials) + tone (း or ့) without any vowel/asat,
        //    preceded by C1 + ေ (e.g. ကေလး → ကလေး, မေပး → မပေး, မေန့ → မနေ့, မေတွ့ → မတွေ့, မေပြး → မပြေး)
        if ((text.last() == VISARGA || text.last() == DOT_BELOW) && text.length >= 4) {
            val fixed = tryShiftVowelEFromPrefixConsonant(text, markStartAfterMedials = text.length - 1)
            if (fixed != null) return fixed
        }

        // 4. Curated high-frequency ambiguous word corrections
        for ((wrong, right) in AUTO_WORD_CORRECTIONS) {
            if (text.endsWith(wrong)) {
                val startIdx = text.length - wrong.length
                if (isWordBoundaryBefore(text, startIdx)) {
                    return text.substring(0, startIdx) + right
                }
            }
        }

        return text
    }

    /**
     * Given a text ending in `... C1 + ေ + C2 + medials* + <tail starting at markStartAfterMedials>`,
     * shifts `ေ` from `C1` onto `C2` right after `C2`'s medials.
     */
    private fun tryShiftVowelEFromPrefixConsonant(
        text: String,
        markStartAfterMedials: Int
    ): String? {
        var idx = markStartAfterMedials - 1
        while (idx >= 0 && isMedial(text[idx])) {
            idx--
        }
        if (idx < 2 || !isConsonant(text[idx])) return null
        val c2Idx = idx
        // Preceding characters must be C1 + ေ (with C1 not already carrying other marks)
        if (text[c2Idx - 1] != VOWEL_E || !isConsonant(text[c2Idx - 2])) return null

        val prefixBeforeVowelE = text.substring(0, c2Idx - 1) // ends with C1
        val c2AndMedials = text.substring(c2Idx, markStartAfterMedials)
        val tail = text.substring(markStartAfterMedials)
        return "$prefixBeforeVowelE$c2AndMedials$VOWEL_E$tail"
    }

    private fun applyEdit(before: String, edit: TextEdit): String {
        val trimmed = if (edit.deleteBeforeCursor > 0) {
            before.dropLast(edit.deleteBeforeCursor.coerceAtMost(before.length))
        } else {
            before
        }
        return trimmed + edit.commitText
    }

    private fun diffToTextEdit(before: String, after: String): TextEdit {
        val minLen = minOf(before.length, after.length)
        var common = 0
        while (common < minLen && before[common] == after[common]) {
            common++
        }
        return TextEdit(
            deleteBeforeCursor = before.length - common,
            commitText = after.substring(common)
        )
    }

    /**
     * Computes how many UTF-16 code units Backspace should delete so temporary PENDING_MARKER
     * characters are never orphaned and multi-unit emojis (surrogate pairs, variation selectors,
     * flags, skin tones, and ZWJ sequences) are deleted cleanly in a single tap.
     */
    fun computeBackspaceDeleteCount(textBeforeCursor: String): Int {
        if (textBeforeCursor.isEmpty()) return 0
        val len = textBeforeCursor.length
        if (len >= 2 &&
            textBeforeCursor[len - 2] == PENDING_MARKER &&
            isVisualPrefix(textBeforeCursor.last())
        ) {
            return 2
        }
        if (textBeforeCursor.last() == PENDING_MARKER) {
            return if (len >= 2) 2 else 1
        }
        return computeLastEmojiOrCharLength(textBeforeCursor)
    }

    /**
     * Steps a cursor index backward by one character or full emoji cluster without splitting
     * UTF-16 surrogate pairs or landing on an internal PENDING_MARKER.
     */
    fun stepCursorBackward(text: String, cursor: Int): Int {
        val clamped = cursor.coerceIn(0, text.length)
        if (clamped == 0) return 0
        val prefix = text.substring(0, clamped)
        val step = computeLastEmojiOrCharLength(prefix)
        var target = (clamped - step).coerceAtLeast(0)
        if (target > 0 && text[target - 1] == PENDING_MARKER) {
            target--
        }
        return target
    }

    /**
     * Steps a cursor index forward by one character or full emoji cluster without splitting
     * UTF-16 surrogate pairs.
     */
    fun stepCursorForward(text: String, cursor: Int): Int {
        val clamped = cursor.coerceIn(0, text.length)
        if (clamped >= text.length) return text.length
        var idx = clamped
        if (text[idx] == PENDING_MARKER && idx + 1 < text.length) {
            idx++
        }
        idx += codePointLengthAt(text, idx)
        // Consume trailing variation selectors, skin-tone modifiers, and ZWJ-joined emoji parts
        while (idx < text.length) {
            val ch = text[idx]
            if (ch == '\uFE0F' || ch == '\uFE0E' || ch == '\u20E3') {
                idx++
            } else if (ch == '\u200D' && idx + 1 < text.length) {
                idx++
                idx += codePointLengthAt(text, idx)
            } else if (isEmojiModifierAt(text, idx)) {
                idx += 2
            } else {
                break
            }
        }
        // Regional indicator flag pair (e.g. 🇲🇲)
        if (idx - clamped == 2 && isRegionalIndicatorAt(text, clamped) && isRegionalIndicatorAt(text, idx)) {
            idx += 2
        }
        return idx.coerceAtMost(text.length)
    }

    private fun computeLastEmojiOrCharLength(text: String): Int {
        val len = text.length
        if (len == 0) return 0
        var idx = len

        // Step over trailing variation selector / keycap combining mark
        if (idx > 0 && (text[idx - 1] == '\uFE0F' || text[idx - 1] == '\uFE0E' || text[idx - 1] == '\u20E3')) {
            idx--
        }

        // Step over base code point (surrogate pair or BMP char)
        idx = stepBackOneCodePoint(text, idx)

        // If we stepped over a skin-tone modifier, also step over its base emoji
        if (idx < len && isEmojiModifierAt(text, idx)) {
            idx = stepBackOneCodePoint(text, idx)
        }

        // If we stepped over a regional indicator, pair with preceding regional indicator for flags (🇲🇲)
        if (idx >= 2 && isRegionalIndicatorAt(text, idx) && isRegionalIndicatorAt(text, idx - 2)) {
            idx -= 2
        }

        // Consume any ZWJ-joined preceding emoji segments (e.g. ❤️‍🔥, 😮‍💨)
        while (idx >= 2 && text[idx - 1] == '\u200D') {
            idx-- // skip ZWJ
            if (idx > 0 && (text[idx - 1] == '\uFE0F' || text[idx - 1] == '\uFE0E')) {
                idx--
            }
            idx = stepBackOneCodePoint(text, idx)
            if (idx < len && isEmojiModifierAt(text, idx)) {
                idx = stepBackOneCodePoint(text, idx)
            }
        }

        return (len - idx).coerceAtLeast(1)
    }

    private fun stepBackOneCodePoint(text: String, endIndex: Int): Int {
        if (endIndex <= 0) return 0
        val prev = endIndex - 1
        return if (prev > 0 && Character.isLowSurrogate(text[prev]) && Character.isHighSurrogate(text[prev - 1])) {
            prev - 1
        } else {
            prev
        }
    }

    private fun codePointLengthAt(text: String, index: Int): Int {
        if (index >= text.length) return 0
        return if (index + 1 < text.length &&
            Character.isHighSurrogate(text[index]) &&
            Character.isLowSurrogate(text[index + 1])
        ) {
            2
        } else {
            1
        }
    }

    private fun isRegionalIndicatorAt(text: String, index: Int): Boolean {
        if (index < 0 || index + 1 >= text.length) return false
        val cp = Character.codePointAt(text, index)
        return cp in 0x1F1E6..0x1F1FF
    }

    private fun isEmojiModifierAt(text: String, index: Int): Boolean {
        if (index < 0 || index + 1 >= text.length) return false
        val cp = Character.codePointAt(text, index)
        return cp in 0x1F3FB..0x1F3FF
    }

    private fun handleVisualPrefixInput(textBeforeCursor: String, prefixChar: Char): TextEdit {
        val existingPending = findTrailingPendingVisualPrefix(textBeforeCursor)
        if (existingPending != null) {
            // Avoid duplicating an identical visual prefix already waiting (e.g. double-tapping ေ)
            if (prefixChar in existingPending.prefixMarks) {
                return TextEdit(deleteBeforeCursor = 0, commitText = "")
            }
            return TextEdit(deleteBeforeCursor = 0, commitText = prefixChar.toString())
        }

        // If the preceding character is part of a Myanmar syllable, insert a temporary
        // PENDING_MARKER (U+200B) so the new visual prefix does NOT attach backward to the
        // previous consonant. It is stripped automatically as soon as the next consonant is typed.
        val needsIsolation = textBeforeCursor.lastOrNull()?.let { prev ->
            isConsonant(prev) || isCombiningMark(prev) || prev == VIRAMA
        } == true

        return TextEdit(
            deleteBeforeCursor = 0,
            commitText = if (needsIsolation) "$PENDING_MARKER$prefixChar" else prefixChar.toString()
        )
    }

    private data class PendingVisualPrefix(
        val totalLength: Int,
        val prefixMarks: String
    )

    /**
     * Detects a trailing pending visual prefix (`ေ`, `ြ`, `ေြ`, or `ြေ`) waiting for its
     * consonant — either isolated by [PENDING_MARKER] after a prior Myanmar syllable, or at the
     * start of a word/line after non-Myanmar text.
     */
    private fun findTrailingPendingVisualPrefix(text: String): PendingVisualPrefix? {
        if (text.isEmpty()) return null
        var idx = text.length - 1
        var markCount = 0
        while (idx >= 0 && markCount < 2 && isVisualPrefix(text[idx])) {
            markCount++
            idx--
        }
        if (markCount == 0) return null

        val marks = text.substring(text.length - markCount)

        // Isolated mid-word pending prefix: preceded directly by PENDING_MARKER
        if (idx >= 0 && text[idx] == PENDING_MARKER) {
            return PendingVisualPrefix(
                totalLength = markCount + 1,
                prefixMarks = marks
            )
        }

        // Start-of-input or after space/punctuation/non-Myanmar character
        if (idx < 0) {
            return PendingVisualPrefix(totalLength = markCount, prefixMarks = marks)
        }

        val charBefore = text[idx]
        val isAttachedToPreviousSyllable =
            isConsonant(charBefore) || isCombiningMark(charBefore) || charBefore == VIRAMA

        return if (!isAttachedToPreviousSyllable) {
            PendingVisualPrefix(totalLength = markCount, prefixMarks = marks)
        } else {
            null
        }
    }

    /**
     * Finds the start index of the trailing combining marks directly attached to a Myanmar
     * consonant. Returns -1 when trailing marks are an isolated pending visual prefix.
     */
    private fun findTrailingMarkClusterStart(text: String): Int {
        var idx = text.length - 1
        while (idx >= 0 && isCombiningMark(text[idx])) {
            idx--
        }
        if (idx < 0) return -1
        return if (isConsonant(text[idx])) idx + 1 else -1
    }

    /**
     * Atomically replaces the previous keystroke (recorded in [snapshot]) with [replacement]
     * for Double-Tap secondary key entry. Preserves any Visual/Auto-Order prefix that was
     * consumed by the first tap (e.g. ေ + double-tap တ → ဝေ, ကေ + double-tap ျ → ကှေ).
     */
    fun computeDoubleTapReplaceEdit(
        textBeforeCursor: String,
        snapshot: LastCommitSnapshot?,
        replacement: String,
        typingStyle: TypingStyle,
        autoOrderCorrection: Boolean = false
    ): TextEdit {
        if (snapshot == null ||
            snapshot.committedText.isEmpty() ||
            !textBeforeCursor.endsWith(snapshot.committedText)
        ) {
            return computeEdit(
                textBeforeCursor = textBeforeCursor,
                incoming = replacement,
                typingStyle = typingStyle,
                autoOrderCorrection = autoOrderCorrection
            )
        }

        val prefixBeforeRollback = textBeforeCursor.dropLast(snapshot.committedText.length)
        val restoredBefore = prefixBeforeRollback + snapshot.deletedText
        val replacementEdit = computeEdit(
            textBeforeCursor = restoredBefore,
            incoming = replacement,
            typingStyle = typingStyle,
            autoOrderCorrection = autoOrderCorrection
        )
        val finalBefore = restoredBefore.dropLast(
            replacementEdit.deleteBeforeCursor.coerceAtMost(restoredBefore.length)
        ) + replacementEdit.commitText

        var commonLen = 0
        val maxCommon = minOf(textBeforeCursor.length, finalBefore.length)
        while (commonLen < maxCommon && textBeforeCursor[commonLen] == finalBefore[commonLen]) {
            commonLen++
        }

        return TextEdit(
            deleteBeforeCursor = textBeforeCursor.length - commonLen,
            commitText = finalBefore.substring(commonLen)
        )
    }

    /**
     * Counts approximate Myanmar syllables and Latin words for the Typing Studio status bar.
     */
    fun countSyllables(text: String): Int {
        if (text.isBlank()) return 0
        var count = 0
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (isConsonant(c) || c in '\u1023'..'\u102A' || c in '\u104C'..'\u104F') {
                val prevIsVirama = i > 0 && text[i - 1] == VIRAMA
                val nextIsAsat = i + 1 < text.length && text[i + 1] == ASAT
                if (!prevIsVirama && !nextIsAsat) {
                    count++
                }
                i++
            } else if (c.isLetterOrDigit()) {
                count++
                while (i < text.length && text[i].isLetterOrDigit() && text[i] !in '\u1000'..'\u109F') {
                    i++
                }
            } else {
                i++
            }
        }
        return count
    }
}
