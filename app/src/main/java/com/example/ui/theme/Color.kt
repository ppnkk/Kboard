package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Brand & App Palette — Burmese Jade, Bagan Gold, Warm Ivory, Lacquer Obsidian
val JadePrimary = Color(0xFF0F5C4C)
val JadeOnPrimary = Color(0xFFFFFFFF)
val JadePrimaryContainer = Color(0xFFCDEEE5)
val JadeOnPrimaryContainer = Color(0xFF042920)

val BaganGold = Color(0xFFC68B2C)
val BaganOnSecondary = Color(0xFFFFFFFF)
val BaganSecondaryContainer = Color(0xFFF7E4C1)
val BaganOnSecondaryContainer = Color(0xFF332000)

val TerracottaTertiary = Color(0xFFA2523E)
val TerracottaContainer = Color(0xFFFADBD3)
val OnTerracottaContainer = Color(0xFF3A1208)

val IvoryBackground = Color(0xFFFAF7F2)
val IvorySurface = Color(0xFFFAF7F2)
val LimestoneSurfaceVariant = Color(0xFFEFE9DF)
val SurfaceContainerLowLight = Color(0xFFF4EFE6)
val SurfaceContainerLight = Color(0xFFEEE8DD)
val SurfaceContainerHighLight = Color(0xFFE7E0D3)
val LacquerInk = Color(0xFF1C1B18)
val MutedStone = Color(0xFF5D5A52)
val WarmOutline = Color(0xFFD4CCC0)

// Dark Mode Palette — Smoked Teak & Luminous Jade
val LuminousJade = Color(0xFF66D9BC)
val DeepJadeOnPrimary = Color(0xFF00382C)
val DeepJadeContainer = Color(0xFF0A4A3C)
val PaleJadeOnContainer = Color(0xFFCDEEE5)

val WarmAmberDark = Color(0xFFE8BA6A)
val DarkAmberOnSecondary = Color(0xFF3D2700)
val DarkAmberContainer = Color(0xFF5A3D08)
val LightAmberOnContainer = Color(0xFFFCE5BA)

val ObsidianBackground = Color(0xFF121311)
val ObsidianSurface = Color(0xFF121311)
val SmokedTeakSurfaceVariant = Color(0xFF232520)
val SurfaceContainerLowDark = Color(0xFF191B17)
val SurfaceContainerDark = Color(0xFF1E201C)
val SurfaceContainerHighDark = Color(0xFF282B25)
val CrispIvoryInk = Color(0xFFEFECE6)
val MutedAshInk = Color(0xFFB5B2A8)
val DarkTeakOutline = Color(0xFF3E4139)

@Immutable
data class KeyboardPalette(
    val boardBackground: Color,
    val suggestionBarBackground: Color,
    val suggestionChipBackground: Color,
    val suggestionText: Color,
    val keyBackground: Color,
    val keyPressedBackground: Color,
    val keyText: Color,
    val keyHintText: Color,
    val keyBorder: Color,
    val modifierKeyBackground: Color,
    val modifierKeyActiveBackground: Color,
    val modifierKeyText: Color,
    val actionKeyBackground: Color,
    val actionKeyText: Color,
    val popupBackground: Color,
    val popupText: Color
)

object KeyboardPalettes {
    val JadeLight = KeyboardPalette(
        boardBackground = Color(0xFFEAE4DA),
        suggestionBarBackground = Color(0xFFF3EFE8),
        suggestionChipBackground = Color(0xFFFFFFFF),
        suggestionText = Color(0xFF1C1B18),
        keyBackground = Color(0xFFFCFBF8),
        keyPressedBackground = Color(0xFFD5EDE6),
        keyText = Color(0xFF141311),
        keyHintText = Color(0xFF6E6A60),
        keyBorder = Color(0xFFD6CFC3),
        modifierKeyBackground = Color(0xFFDCD5C9),
        modifierKeyActiveBackground = Color(0xFF0F5C4C),
        modifierKeyText = Color(0xFF292722),
        actionKeyBackground = Color(0xFF0F5C4C),
        actionKeyText = Color(0xFFFFFFFF),
        popupBackground = Color(0xFF0F5C4C),
        popupText = Color(0xFFFFFFFF)
    )

    val LacquerDark = KeyboardPalette(
        boardBackground = Color(0xFF121412),
        suggestionBarBackground = Color(0xFF1A1C19),
        suggestionChipBackground = Color(0xFF252823),
        suggestionText = Color(0xFFEFECE6),
        keyBackground = Color(0xFF262924),
        keyPressedBackground = Color(0xFF16473C),
        keyText = Color(0xFFF8F6F2),
        keyHintText = Color(0xFF9EA097),
        keyBorder = Color(0xFF343832),
        modifierKeyBackground = Color(0xFF1C1F1B),
        modifierKeyActiveBackground = Color(0xFF66D9BC),
        modifierKeyText = Color(0xFFD6D4CC),
        actionKeyBackground = Color(0xFF0F5C4C),
        actionKeyText = Color(0xFFEAFBF6),
        popupBackground = Color(0xFF66D9BC),
        popupText = Color(0xFF042920)
    )

    val BaganGold = KeyboardPalette(
        boardBackground = Color(0xFFF1E6D4),
        suggestionBarBackground = Color(0xFFF8F1E5),
        suggestionChipBackground = Color(0xFFFFFCF7),
        suggestionText = Color(0xFF2E2212),
        keyBackground = Color(0xFFFFFBF4),
        keyPressedBackground = Color(0xFFF2D9AA),
        keyText = Color(0xFF2A1E0E),
        keyHintText = Color(0xFF8A7254),
        keyBorder = Color(0xFFDFCEB3),
        modifierKeyBackground = Color(0xFFE3D2B6),
        modifierKeyActiveBackground = Color(0xFFC68B2C),
        modifierKeyText = Color(0xFF3D2A10),
        actionKeyBackground = Color(0xFFC68B2C),
        actionKeyText = Color(0xFFFFFFFF),
        popupBackground = Color(0xFFC68B2C),
        popupText = Color(0xFFFFFFFF)
    )

    val PureMinimal = KeyboardPalette(
        boardBackground = Color(0xFFECEEF0),
        suggestionBarBackground = Color(0xFFF6F7F8),
        suggestionChipBackground = Color(0xFFFFFFFF),
        suggestionText = Color(0xFF121417),
        keyBackground = Color(0xFFFFFFFF),
        keyPressedBackground = Color(0xFFD8DEE6),
        keyText = Color(0xFF111316),
        keyHintText = Color(0xFF6E7580),
        keyBorder = Color(0xFFD5D9DF),
        modifierKeyBackground = Color(0xFFDDE1E6),
        modifierKeyActiveBackground = Color(0xFF1C2026),
        modifierKeyText = Color(0xFF1C2026),
        actionKeyBackground = Color(0xFF1C2026),
        actionKeyText = Color(0xFFFFFFFF),
        popupBackground = Color(0xFF1C2026),
        popupText = Color(0xFFFFFFFF)
    )
}
