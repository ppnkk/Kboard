package com.example.keyboard

/**
 * Compact Bagan-inspired Myanmar Keyboard mobile layout (11 / 10 / 9+2 rows) paired with English
 * QWERTY and Myanmar/Latin Symbols layers.
 *
 * Row 1 (11): ဆ တ န မ အ ပ က င သ စ ရ
 * Row 2 (10): ေ ျ ိ ် ့ ြ ု ူ း ္
 * Row 3 (9):  [⇧] ဖ ထ ခ လ ဘ ည ာ ယ ဟ [⌫]  (unified smart ာ/ါ key auto-selects တာ vs ပါ)
 * Bottom:     [၁၂၃] [☺] [⚙] [မြန်မာ] [၊(။)] [EN] [↵]
 *
 * Every shifted key is also directly reachable via Long-Press / Double-Tap on its Base keycap.
 */
object MyanmarLayouts {

    private fun charKey(
        label: String,
        output: String = label,
        alt: String? = null,
        altOutput: String? = alt,
        weight: Float = 1f
    ) = KeySpec(
        label = label,
        output = output,
        longPressLabel = alt,
        longPressOutput = altOutput,
        weight = weight,
        actionType = KeyActionType.CHARACTER
    )

    val myanmarNumberRow: List<KeySpec> = listOf(
        charKey("၁", "\u1041", alt = "1"),
        charKey("၂", "\u1042", alt = "2"),
        charKey("၃", "\u1043", alt = "3"),
        charKey("၄", "\u1044", alt = "4"),
        charKey("၅", "\u1045", alt = "5"),
        charKey("၆", "\u1046", alt = "6"),
        charKey("၇", "\u1047", alt = "7"),
        charKey("၈", "\u1048", alt = "8"),
        charKey("၉", "\u1049", alt = "9"),
        charKey("၀", "\u1040", alt = "0")
    )

    val latinNumberRow: List<KeySpec> = listOf(
        charKey("1", "1", alt = "၁"),
        charKey("2", "2", alt = "၂"),
        charKey("3", "3", alt = "၃"),
        charKey("4", "4", alt = "၄"),
        charKey("5", "5", alt = "၅"),
        charKey("6", "6", alt = "၆"),
        charKey("7", "7", alt = "၇"),
        charKey("8", "8", alt = "၈"),
        charKey("9", "9", alt = "၉"),
        charKey("0", "0", alt = "၀")
    )

    // Compact Bagan Myanmar Base layout (11 + 10 + 9 character keys; unified smart ာ/ါ on Row 3, ္ at end of Row 2)
    private val baganBaseRows: List<List<KeySpec>> = listOf(
        listOf(
            charKey("ဆ", "\u1006", alt = "ဈ", altOutput = "\u1008"),
            charKey("တ", "\u1010", alt = "ဝ", altOutput = "\u101D"),
            charKey("န", "\u1014", alt = "ဣ", altOutput = "\u1023"),
            charKey("မ", "\u1019", alt = "၎", altOutput = "\u104E"),
            charKey("အ", "\u1021", alt = "ဤ", altOutput = "\u1024"),
            charKey("ပ", "\u1015", alt = "ဦ", altOutput = "\u1026"),
            charKey("က", "\u1000", alt = "ဥ", altOutput = "\u1025"),
            charKey("င", "\u1004", alt = "၍", altOutput = "\u104D"),
            charKey("သ", "\u101E", alt = "ဿ", altOutput = "\u103F"),
            charKey("စ", "\u1005", alt = "ဏ", altOutput = "\u100F"),
            charKey("ရ", "\u101B", alt = "ဧ", altOutput = "\u1027")
        ),
        listOf(
            charKey("ေ", "\u1031", alt = "ဗ", altOutput = "\u1017"),
            charKey("ျ", "\u103B", alt = "ှ", altOutput = "\u103E"),
            charKey("ိ", "\u102D", alt = "ီ", altOutput = "\u102E"),
            charKey("်", "\u103A", alt = "၌", altOutput = "\u104C"),
            charKey("့", "\u1037", alt = "ံ", altOutput = "\u1036"),
            charKey("ြ", "\u103C", alt = "ဲ", altOutput = "\u1032"),
            charKey("ု", "\u102F", alt = "ဒ", altOutput = "\u1012"),
            charKey("ူ", "\u1030", alt = "ဓ", altOutput = "\u1013"),
            charKey("း", "\u1038", alt = "ဂ", altOutput = "\u1002"),
            charKey("္", "\u1039", alt = "သြော်", altOutput = "\u101E\u103C\u1031\u102C\u103A")
        ),
        listOf(
            KeySpec(label = "⇧", weight = 1.25f, actionType = KeyActionType.SHIFT),
            charKey("ဖ", "\u1016", alt = "ဇ", altOutput = "\u1007"),
            charKey("ထ", "\u1011", alt = "ဌ", altOutput = "\u100C"),
            charKey("ခ", "\u1001", alt = "ဃ", altOutput = "\u1003"),
            charKey("လ", "\u101C", alt = "ဠ", altOutput = "\u1020"),
            charKey("ဘ", "\u1018", alt = "ဋ", altOutput = "\u100B"),
            charKey("ည", "\u100A", alt = "ဉ", altOutput = "\u1009"),
            charKey("ာ", "\u102C", alt = "ွ", altOutput = "\u103D"),
            charKey("ယ", "\u101A", alt = "ဍ", altOutput = "\u100D"),
            charKey("ဟ", "\u101F", alt = "ဎ", altOutput = "\u100E"),
            KeySpec(label = "⌫", weight = 1.25f, actionType = KeyActionType.BACKSPACE)
        )
    )

    // Compact Bagan Myanmar Shift layout (matches every top-right hint on Base keys)
    private val baganShiftRows: List<List<KeySpec>> = listOf(
        listOf(
            charKey("ဈ", "\u1008", alt = "၁", altOutput = "\u1041"),
            charKey("ဝ", "\u101D", alt = "၂", altOutput = "\u1042"),
            charKey("ဣ", "\u1023", alt = "၃", altOutput = "\u1043"),
            charKey("၎", "\u104E", alt = "၄", altOutput = "\u1044"),
            charKey("ဤ", "\u1024", alt = "၅", altOutput = "\u1045"),
            charKey("ဦ", "\u1026", alt = "၆", altOutput = "\u1046"),
            charKey("ဥ", "\u1025", alt = "၇", altOutput = "\u1047"),
            charKey("၍", "\u104D", alt = "၈", altOutput = "\u1048"),
            charKey("ဿ", "\u103F", alt = "၉", altOutput = "\u1049"),
            charKey("ဏ", "\u100F", alt = "၀", altOutput = "\u1040"),
            charKey("ဧ", "\u1027", alt = "ဪ", altOutput = "\u102A")
        ),
        listOf(
            charKey("ဗ", "\u1017"),
            charKey("ှ", "\u103E"),
            charKey("ီ", "\u102E"),
            charKey("၌", "\u104C", alt = "၏", altOutput = "\u104F"),
            charKey("ံ", "\u1036"),
            charKey("ဲ", "\u1032"),
            charKey("ဒ", "\u1012"),
            charKey("ဓ", "\u1013"),
            charKey("ဂ", "\u1002"),
            charKey("သြော်", "\u101E\u103C\u1031\u102C\u103A", alt = "ဩ", altOutput = "\u1029")
        ),
        listOf(
            KeySpec(label = "⇧", weight = 1.25f, actionType = KeyActionType.SHIFT),
            charKey("ဇ", "\u1007"),
            charKey("ဌ", "\u100C"),
            charKey("ဃ", "\u1003"),
            charKey("ဠ", "\u1020"),
            charKey("ဋ", "\u100B"),
            charKey("ဉ", "\u1009"),
            charKey("ွ", "\u103D"),
            charKey("ဍ", "\u100D"),
            charKey("ဎ", "\u100E"),
            KeySpec(label = "⌫", weight = 1.25f, actionType = KeyActionType.BACKSPACE)
        )
    )

    private val englishLowerRows: List<List<KeySpec>> = listOf(
        listOf(
            charKey("q", alt = "1"), charKey("w", alt = "2"), charKey("e", alt = "3"),
            charKey("r", alt = "4"), charKey("t", alt = "5"), charKey("y", alt = "6"),
            charKey("u", alt = "7"), charKey("i", alt = "8"), charKey("o", alt = "9"),
            charKey("p", alt = "0")
        ),
        listOf(
            charKey("a", alt = "@"), charKey("s", alt = "#"), charKey("d", alt = "$"),
            charKey("f", alt = "_"), charKey("g", alt = "&"), charKey("h", alt = "-"),
            charKey("j", alt = "+"), charKey("k", alt = "("), charKey("l", alt = ")")
        ),
        listOf(
            KeySpec(label = "⇧", weight = 1.45f, actionType = KeyActionType.SHIFT),
            charKey("z", alt = "*"), charKey("x", alt = "\""), charKey("c", alt = "'"),
            charKey("v", alt = ":"), charKey("b", alt = ";"), charKey("n", alt = "!"),
            charKey("m", alt = "?"),
            KeySpec(label = "⌫", weight = 1.45f, actionType = KeyActionType.BACKSPACE)
        )
    )

    private val englishUpperRows: List<List<KeySpec>> = listOf(
        listOf(
            charKey("Q", alt = "1"), charKey("W", alt = "2"), charKey("E", alt = "3"),
            charKey("R", alt = "4"), charKey("T", alt = "5"), charKey("Y", alt = "6"),
            charKey("U", alt = "7"), charKey("I", alt = "8"), charKey("O", alt = "9"),
            charKey("P", alt = "0")
        ),
        listOf(
            charKey("A", alt = "@"), charKey("S", alt = "#"), charKey("D", alt = "$"),
            charKey("F", alt = "_"), charKey("G", alt = "&"), charKey("H", alt = "-"),
            charKey("J", alt = "+"), charKey("K", alt = "("), charKey("L", alt = ")")
        ),
        listOf(
            KeySpec(label = "⇧", weight = 1.45f, actionType = KeyActionType.SHIFT),
            charKey("Z", alt = "*"), charKey("X", alt = "\""), charKey("C", alt = "'"),
            charKey("V", alt = ":"), charKey("B", alt = ";"), charKey("N", alt = "!"),
            charKey("M", alt = "?"),
            KeySpec(label = "⌫", weight = 1.45f, actionType = KeyActionType.BACKSPACE)
        )
    )

    private val myanmarSymbolRows: List<List<KeySpec>> = listOf(
        myanmarNumberRow,
        listOf(
            charKey("၌", "\u104C"),
            charKey("၍", "\u104D"),
            charKey("၎", "\u104E"),
            charKey("၏", "\u104F"),
            charKey("ဩ", "\u1029"),
            charKey("သြော်", "\u101E\u103C\u1031\u102C\u103A", alt = "ဪ", altOutput = "\u102A"),
            charKey("(", "("),
            charKey(")", ")"),
            charKey("-", "-"),
            charKey("?", "?")
        ),
        listOf(
            KeySpec(label = "123", weight = 1.4f, actionType = KeyActionType.SHIFT),
            charKey("“", "“"),
            charKey("”", "”"),
            charKey("/", "/"),
            charKey(":", ":"),
            charKey(";", ";"),
            charKey("!", "!"),
            charKey("@", "@"),
            charKey("Ks", "Ks"),
            KeySpec(label = "⌫", weight = 1.4f, actionType = KeyActionType.BACKSPACE)
        )
    )

    private val latinSymbolRows: List<List<KeySpec>> = listOf(
        latinNumberRow,
        listOf(
            charKey("@"), charKey("#"), charKey("$"), charKey("%"), charKey("&"),
            charKey("-"), charKey("+"), charKey("("), charKey(")"), charKey("/")
        ),
        listOf(
            KeySpec(label = "၁၂၃", weight = 1.4f, actionType = KeyActionType.SHIFT),
            charKey("*"), charKey("\""), charKey("'"), charKey(":"),
            charKey(";"), charKey("!"), charKey("?"), charKey("_"),
            KeySpec(label = "⌫", weight = 1.4f, actionType = KeyActionType.BACKSPACE)
        )
    )

    const val MYANMAR_MOVABLE_KEY_COUNT = 30
    val defaultMyanmarOrder: List<Int> = (0 until MYANMAR_MOVABLE_KEY_COUNT).toList()

    private val defaultMovableBaseKeys: List<KeySpec> =
        baganBaseRows[0] +
            baganBaseRows[1] +
            baganBaseRows[2].subList(1, baganBaseRows[2].size - 1)

    private val defaultMovableShiftKeys: List<KeySpec> =
        baganShiftRows[0] +
            baganShiftRows[1] +
            baganShiftRows[2].subList(1, baganShiftRows[2].size - 1)

    fun isValidCustomOrder(order: List<Int>): Boolean {
        if (order.size != MYANMAR_MOVABLE_KEY_COUNT) return false
        val seen = BooleanArray(MYANMAR_MOVABLE_KEY_COUNT)
        for (value in order) {
            if (value !in 0 until MYANMAR_MOVABLE_KEY_COUNT || seen[value]) return false
            seen[value] = true
        }
        return true
    }

    fun normalizeCustomOrder(order: List<Int>): List<Int> {
        if (!isValidCustomOrder(order) || order == defaultMyanmarOrder) return emptyList()
        return order.toList()
    }

    fun parseCustomOrder(raw: String?): List<Int> {
        if (raw.isNullOrBlank()) return emptyList()
        val tokens = raw.split(',')
        if (tokens.size != MYANMAR_MOVABLE_KEY_COUNT) return emptyList()
        val parsed = ArrayList<Int>(MYANMAR_MOVABLE_KEY_COUNT)
        for (token in tokens) {
            val idx = token.trim().toIntOrNull() ?: return emptyList()
            parsed.add(idx)
        }
        return normalizeCustomOrder(parsed)
    }

    fun serializeCustomOrder(order: List<Int>): String {
        val normalized = normalizeCustomOrder(order)
        return if (normalized.isEmpty()) "" else normalized.joinToString(",")
    }

    fun swapMyanmarKeys(currentOrder: List<Int>, fromSlot: Int, toSlot: Int): List<Int> {
        if (fromSlot !in 0 until MYANMAR_MOVABLE_KEY_COUNT ||
            toSlot !in 0 until MYANMAR_MOVABLE_KEY_COUNT ||
            fromSlot == toSlot
        ) {
            return normalizeCustomOrder(currentOrder)
        }
        val mutable = if (isValidCustomOrder(currentOrder)) {
            currentOrder.toMutableList()
        } else {
            defaultMyanmarOrder.toMutableList()
        }
        val tmp = mutable[fromSlot]
        mutable[fromSlot] = mutable[toSlot]
        mutable[toSlot] = tmp
        return normalizeCustomOrder(mutable)
    }

    fun movableKeysFor(
        isShift: Boolean,
        customMyanmarOrder: List<Int> = emptyList()
    ): List<KeySpec> {
        val defaults = if (isShift) defaultMovableShiftKeys else defaultMovableBaseKeys
        if (!isValidCustomOrder(customMyanmarOrder)) return defaults
        return customMyanmarOrder.map { defaults[it] }
    }

    private fun applyCustomOrder(
        defaultRows: List<List<KeySpec>>,
        defaultFlat: List<KeySpec>,
        customMyanmarOrder: List<Int>
    ): List<List<KeySpec>> {
        if (!isValidCustomOrder(customMyanmarOrder)) return defaultRows
        val reordered = customMyanmarOrder.map { defaultFlat[it] }
        return listOf(
            reordered.subList(0, 11),
            reordered.subList(11, 21),
            buildList(11) {
                add(defaultRows[2].first())
                addAll(reordered.subList(21, 30))
                add(defaultRows[2].last())
            }
        )
    }

    fun rowsFor(
        mode: KeyboardMode,
        showNumberRow: Boolean,
        customMyanmarOrder: List<Int> = emptyList()
    ): List<List<KeySpec>> {
        val coreRows = when (mode) {
            KeyboardMode.MYANMAR_BASE -> applyCustomOrder(baganBaseRows, defaultMovableBaseKeys, customMyanmarOrder)
            KeyboardMode.MYANMAR_SHIFT -> applyCustomOrder(baganShiftRows, defaultMovableShiftKeys, customMyanmarOrder)
            KeyboardMode.ENGLISH_LOWER -> englishLowerRows
            KeyboardMode.ENGLISH_UPPER -> englishUpperRows
            KeyboardMode.SYMBOLS_MYANMAR -> myanmarSymbolRows
            KeyboardMode.SYMBOLS_LATIN -> latinSymbolRows
        }

        val bottomRow = when {
            mode.isSymbols -> listOf(
                KeySpec(
                    label = if (mode == KeyboardMode.SYMBOLS_MYANMAR) "ကခ" else "ABC",
                    weight = 1.25f,
                    actionType = KeyActionType.MODE_SYMBOLS
                ),
                KeySpec(
                    label = "☺",
                    weight = 1.05f,
                    actionType = KeyActionType.EMOJI
                ),
                KeySpec(
                    label = "⚙",
                    weight = 0.75f,
                    actionType = KeyActionType.SETTINGS
                ),
                KeySpec(
                    label = if (mode == KeyboardMode.SYMBOLS_MYANMAR) "မြန်မာ" else "English",
                    output = " ",
                    weight = 3.50f,
                    actionType = KeyActionType.SPACE
                ),
                if (mode == KeyboardMode.SYMBOLS_MYANMAR) {
                    charKey("၊", "\u104A", alt = "။", altOutput = "\u104B", weight = 0.75f)
                } else {
                    charKey(".", ".", alt = ",", altOutput = ",", weight = 0.75f)
                },
                KeySpec(
                    label = if (mode == KeyboardMode.SYMBOLS_MYANMAR) "EN" else "မြန်",
                    weight = 1.05f,
                    actionType = KeyActionType.SWITCH_LANGUAGE
                ),
                KeySpec(label = "↵", weight = 1.25f, actionType = KeyActionType.ENTER)
            )

            mode.isMyanmar -> listOf(
                KeySpec(label = "၁၂၃", weight = 1.25f, actionType = KeyActionType.MODE_SYMBOLS),
                KeySpec(label = "☺", weight = 1.05f, actionType = KeyActionType.EMOJI),
                KeySpec(label = "⚙", weight = 0.75f, actionType = KeyActionType.SETTINGS),
                KeySpec(
                    label = "မြန်မာ",
                    output = " ",
                    weight = 3.50f,
                    actionType = KeyActionType.SPACE
                ),
                charKey("၊", "\u104A", alt = "။", altOutput = "\u104B", weight = 0.75f),
                KeySpec(label = "EN", weight = 1.05f, actionType = KeyActionType.SWITCH_LANGUAGE),
                KeySpec(label = "↵", weight = 1.25f, actionType = KeyActionType.ENTER)
            )

            else -> listOf(
                KeySpec(label = "123", weight = 1.25f, actionType = KeyActionType.MODE_SYMBOLS),
                KeySpec(label = "☺", weight = 1.05f, actionType = KeyActionType.EMOJI),
                KeySpec(label = "⚙", weight = 0.75f, actionType = KeyActionType.SETTINGS),
                KeySpec(
                    label = "English",
                    output = " ",
                    weight = 3.50f,
                    actionType = KeyActionType.SPACE
                ),
                charKey(".", ".", alt = ",", altOutput = ",", weight = 0.75f),
                KeySpec(label = "မြန်", weight = 1.05f, actionType = KeyActionType.SWITCH_LANGUAGE),
                KeySpec(label = "↵", weight = 1.25f, actionType = KeyActionType.ENTER)
            )
        }

        return buildList {
            if (showNumberRow && !mode.isSymbols) {
                add(if (mode.isMyanmar) myanmarNumberRow else latinNumberRow)
            }
            addAll(coreRows)
            add(bottomRow)
        }
    }
}
