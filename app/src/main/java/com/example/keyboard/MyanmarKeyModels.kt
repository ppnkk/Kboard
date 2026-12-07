package com.example.keyboard

import androidx.compose.runtime.Immutable

enum class KeyboardMode {
    MYANMAR_BASE,
    MYANMAR_SHIFT,
    ENGLISH_LOWER,
    ENGLISH_UPPER,
    SYMBOLS_MYANMAR,
    SYMBOLS_LATIN;

    val isMyanmar: Boolean
        get() = this == MYANMAR_BASE || this == MYANMAR_SHIFT || this == SYMBOLS_MYANMAR

    val isShifted: Boolean
        get() = this == MYANMAR_SHIFT || this == ENGLISH_UPPER

    val isSymbols: Boolean
        get() = this == SYMBOLS_MYANMAR || this == SYMBOLS_LATIN
}

enum class KeyActionType {
    CHARACTER,
    SHIFT,
    BACKSPACE,
    SPACE,
    ENTER,
    MODE_SYMBOLS,
    SWITCH_LANGUAGE,
    EMOJI,
    SETTINGS
}

@Immutable
data class KeySpec(
    val label: String,
    val output: String = label,
    val longPressLabel: String? = null,
    val longPressOutput: String? = longPressLabel,
    val weight: Float = 1f,
    val actionType: KeyActionType = KeyActionType.CHARACTER
)
