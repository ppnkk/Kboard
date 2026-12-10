package com.example.data

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.KeyboardPalette
import com.example.ui.theme.KeyboardPalettes

enum class KeyboardThemeOption(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val palette: KeyboardPalette
) {
    AUTO_SYSTEM(
        id = "auto_system",
        displayName = "Auto (System)",
        subtitle = "Follows device light & dark mode",
        palette = KeyboardPalettes.JadeLight
    ),
    JADE_LIGHT(
        id = "jade_light",
        displayName = "Jade Light",
        subtitle = "Warm ivory & Burmese jade",
        palette = KeyboardPalettes.JadeLight
    ),
    LACQUER_DARK(
        id = "lacquer_dark",
        displayName = "Lacquer Dark",
        subtitle = "Matte obsidian & luminous jade",
        palette = KeyboardPalettes.LacquerDark
    ),
    BAGAN_GOLD(
        id = "bagan_gold",
        displayName = "Golden Amber",
        subtitle = "Sandstone & burnished amber",
        palette = KeyboardPalettes.BaganGold
    ),
    PURE_MINIMAL(
        id = "pure_minimal",
        displayName = "Pure Minimal",
        subtitle = "High-contrast crisp monochrome",
        palette = KeyboardPalettes.PureMinimal
    );

    fun resolvePalette(isSystemDark: Boolean): KeyboardPalette = when (this) {
        AUTO_SYSTEM -> if (isSystemDark) KeyboardPalettes.LacquerDark else KeyboardPalettes.JadeLight
        else -> palette
    }

    fun isDarkTheme(isSystemDark: Boolean): Boolean = when (this) {
        AUTO_SYSTEM -> isSystemDark
        LACQUER_DARK -> true
        JADE_LIGHT, BAGAN_GOLD, PURE_MINIMAL -> false
    }

    companion object {
        fun fromId(id: String?): KeyboardThemeOption =
            entries.firstOrNull { it.id == id } ?: AUTO_SYSTEM
    }
}

enum class KeyHeightOption(
    val id: String,
    val label: String,
    val rowHeight: Dp
) {
    COMPACT("compact", "Compact", 34.dp),
    STANDARD("standard", "Standard", 38.dp),
    TALL("tall", "Tall", 44.dp);

    companion object {
        fun fromId(id: String?): KeyHeightOption =
            entries.firstOrNull { it.id == id } ?: STANDARD
    }
}

enum class KeyFontSizeOption(
    val id: String,
    val label: String,
    val charScale: Float,
    val labelScale: Float
) {
    SMALL(id = "small", label = "Small", charScale = 0.72f, labelScale = 0.88f),
    MEDIUM(id = "medium", label = "Medium", charScale = 0.86f, labelScale = 0.96f),
    BIG(id = "big", label = "Big", charScale = 1.00f, labelScale = 1.05f);

    companion object {
        fun fromId(id: String?): KeyFontSizeOption =
            entries.firstOrNull { it.id == id } ?: MEDIUM
    }
}

enum class KeyboardLanguage(val id: String, val label: String) {
    MYANMAR("my", "မြန်မာ"),
    ENGLISH("en", "English");

    companion object {
        fun fromId(id: String?): KeyboardLanguage =
            entries.firstOrNull { it.id == id } ?: MYANMAR
    }
}

enum class HapticStrength(
    val id: String,
    val label: String,
    val tapDurationMs: Long,
    val tapAmplitude: Int
) {
    SUBTLE(id = "subtle", label = "Subtle", tapDurationMs = 8L, tapAmplitude = 45),
    BALANCED(id = "balanced", label = "Balanced", tapDurationMs = 12L, tapAmplitude = 90),
    CRISP(id = "crisp", label = "Crisp", tapDurationMs = 15L, tapAmplitude = 140);

    companion object {
        fun fromId(id: String?): HapticStrength =
            entries.firstOrNull { it.id == id } ?: SUBTLE
    }
}

enum class TypingStyle(
    val id: String,
    val label: String,
    val example: String
) {
    VISUAL(id = "visual", label = "Visual (ေ+က)", example = "ေ + က → ကေ"),
    LOGICAL(id = "logical", label = "Phonetic (က+ေ)", example = "က + ေ → ကေ");

    companion object {
        fun fromId(id: String?): TypingStyle =
            entries.firstOrNull { it.id == id } ?: VISUAL
    }
}

enum class SecondaryKeyGesture(
    val id: String,
    val label: String
) {
    LONG_PRESS("long_press", "Long-Press"),
    DOUBLE_TAP("double_tap", "Double-Tap"),
    BOTH("both", "Both");

    val allowsLongPress: Boolean
        get() = this == LONG_PRESS || this == BOTH

    val allowsDoubleTap: Boolean
        get() = this == DOUBLE_TAP || this == BOTH

    companion object {
        fun fromId(id: String?): SecondaryKeyGesture =
            entries.firstOrNull { it.id == id } ?: BOTH
    }
}

enum class AppLanguage(
    val id: String,
    val languageTag: String,
    val label: String
) {
    ENGLISH(id = "en", languageTag = "en", label = "English"),
    BURMESE(id = "my", languageTag = "my", label = "မြန်မာ");

    companion object {
        fun fromId(id: String?): AppLanguage =
            entries.firstOrNull { it.id == id } ?: ENGLISH
    }
}

@Immutable
data class KeyboardSettings(
    val appLanguage: AppLanguage = AppLanguage.ENGLISH,
    val theme: KeyboardThemeOption = KeyboardThemeOption.AUTO_SYSTEM,
    val autoOrderCorrection: Boolean = true,
    val typingStyle: TypingStyle = TypingStyle.VISUAL,
    val secondaryKeyGesture: SecondaryKeyGesture = SecondaryKeyGesture.BOTH,
    val showSuggestions: Boolean = true,
    val showNumberRow: Boolean = false,
    val showHintLabels: Boolean = true,
    val hapticFeedback: Boolean = true,
    val hapticStrength: HapticStrength = HapticStrength.SUBTLE,
    val keyHeight: KeyHeightOption = KeyHeightOption.STANDARD,
    val keyFontSize: KeyFontSizeOption = KeyFontSizeOption.MEDIUM,
    val defaultLanguage: KeyboardLanguage = KeyboardLanguage.MYANMAR,
    val splitOnWideScreens: Boolean = true,
    val customMyanmarOrder: List<Int> = emptyList(),
    val clipboardHistoryEnabled: Boolean = true,
    val localWordMemoryEnabled: Boolean = true
) {
    val hasCustomMyanmarLayout: Boolean
        get() = customMyanmarOrder.isNotEmpty()
}
