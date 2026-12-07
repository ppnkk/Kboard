package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.os.UserManager
import com.example.keyboard.EmojiCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lightweight, synchronous-read preference store backed by Device-Protected SharedPreferences.
 * Keeps zero-latency startup in directBootAware InputMethodService across normal and private profiles.
 */
class KeyboardSettingsRepository private constructor(context: Context) {

    private val prefs: SharedPreferences = resolveDeviceProtectedPrefs(context)

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<KeyboardSettings> = _settings.asStateFlow()

    private val _recentEmojis = MutableStateFlow(readRecentEmojis())
    val recentEmojis: StateFlow<List<String>> = _recentEmojis.asStateFlow()

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == KEY_RECENT_EMOJIS) {
            _recentEmojis.value = readRecentEmojis()
        } else {
            _settings.value = readSettings()
        }
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    private fun readRecentEmojis(): List<String> {
        val raw = prefs.getString(KEY_RECENT_EMOJIS, null).orEmpty()
        if (raw.isBlank()) return EmojiCatalog.defaultRecents
        val parsed = raw.split(EMOJI_SEP).filter { it.isNotBlank() }
        return if (parsed.isEmpty()) EmojiCatalog.defaultRecents else parsed
    }

    fun recordRecentEmoji(emoji: String) {
        if (emoji.isBlank()) return
        val updated = buildList {
            add(emoji)
            for (item in _recentEmojis.value) {
                if (item != emoji && size < MAX_RECENT_EMOJIS) {
                    add(item)
                }
            }
        }
        _recentEmojis.value = updated
        prefs.edit().putString(KEY_RECENT_EMOJIS, updated.joinToString(EMOJI_SEP)).apply()
    }

    private fun readSettings(): KeyboardSettings = KeyboardSettings(
        appLanguage = AppLanguage.fromId(prefs.getString(KEY_APP_LANG, AppLanguage.ENGLISH.id)),
        theme = KeyboardThemeOption.fromId(prefs.getString(KEY_THEME, KeyboardThemeOption.AUTO_SYSTEM.id)),
        autoOrderCorrection = prefs.getBoolean(KEY_AUTO_ORDER_CORRECTION, true),
        typingStyle = TypingStyle.fromId(prefs.getString(KEY_TYPING_STYLE, TypingStyle.VISUAL.id)),
        secondaryKeyGesture = SecondaryKeyGesture.fromId(
            prefs.getString(KEY_SECONDARY_GESTURE, SecondaryKeyGesture.BOTH.id)
        ),
        showSuggestions = prefs.getBoolean(KEY_SHOW_SUGGESTIONS, true),
        showNumberRow = prefs.getBoolean(KEY_SHOW_NUMBER_ROW, false),
        showHintLabels = prefs.getBoolean(KEY_SHOW_HINTS, true),
        hapticFeedback = prefs.getBoolean(KEY_HAPTIC, true),
        hapticStrength = HapticStrength.fromId(prefs.getString(KEY_HAPTIC_STRENGTH, HapticStrength.SUBTLE.id)),
        keyHeight = KeyHeightOption.fromId(prefs.getString(KEY_HEIGHT, KeyHeightOption.STANDARD.id)),
        keyFontSize = KeyFontSizeOption.fromId(prefs.getString(KEY_FONT_SIZE, KeyFontSizeOption.MEDIUM.id)),
        defaultLanguage = KeyboardLanguage.fromId(prefs.getString(KEY_DEFAULT_LANG, KeyboardLanguage.MYANMAR.id)),
        splitOnWideScreens = prefs.getBoolean(KEY_SPLIT_WIDE, true)
    )

    fun setAppLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_APP_LANG, language.id).apply()
    }

    fun setTheme(option: KeyboardThemeOption) {
        prefs.edit().putString(KEY_THEME, option.id).apply()
    }

    fun setAutoOrderCorrection(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_ORDER_CORRECTION, enabled).apply()
    }

    fun setTypingStyle(style: TypingStyle) {
        prefs.edit().putString(KEY_TYPING_STYLE, style.id).apply()
    }

    fun setSecondaryKeyGesture(gesture: SecondaryKeyGesture) {
        prefs.edit().putString(KEY_SECONDARY_GESTURE, gesture.id).apply()
    }

    fun setShowSuggestions(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_SUGGESTIONS, enabled).apply()
    }

    fun setShowNumberRow(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_NUMBER_ROW, enabled).apply()
    }

    fun setShowHintLabels(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_HINTS, enabled).apply()
    }

    fun setHapticFeedback(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTIC, enabled).apply()
    }

    fun setHapticStrength(strength: HapticStrength) {
        prefs.edit().putString(KEY_HAPTIC_STRENGTH, strength.id).apply()
    }

    fun setKeyHeight(option: KeyHeightOption) {
        prefs.edit().putString(KEY_HEIGHT, option.id).apply()
    }

    fun setKeyFontSize(option: KeyFontSizeOption) {
        prefs.edit().putString(KEY_FONT_SIZE, option.id).apply()
    }

    fun setDefaultLanguage(language: KeyboardLanguage) {
        prefs.edit().putString(KEY_DEFAULT_LANG, language.id).apply()
    }

    fun setSplitOnWideScreens(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SPLIT_WIDE, enabled).apply()
    }

    companion object {
        private const val PREFS_NAME = "myankey_keyboard_prefs"
        private const val KEY_APP_LANG = "app_lang"
        private const val KEY_THEME = "theme"
        private const val KEY_AUTO_ORDER_CORRECTION = "auto_order_correction"
        private const val KEY_TYPING_STYLE = "typing_style"
        private const val KEY_SECONDARY_GESTURE = "secondary_key_gesture"
        private const val KEY_SHOW_SUGGESTIONS = "show_suggestions"
        private const val KEY_SHOW_NUMBER_ROW = "show_number_row"
        private const val KEY_SHOW_HINTS = "show_hints"
        private const val KEY_HAPTIC = "haptic"
        private const val KEY_HAPTIC_STRENGTH = "haptic_strength"
        private const val KEY_HEIGHT = "key_height"
        private const val KEY_FONT_SIZE = "key_font_size"
        private const val KEY_DEFAULT_LANG = "default_lang"
        private const val KEY_SPLIT_WIDE = "split_wide"
        private const val KEY_RECENT_EMOJIS = "recent_emojis"
        private const val EMOJI_SEP = "\u001F"
        private const val MAX_RECENT_EMOJIS = 32

        @Volatile
        private var instance: KeyboardSettingsRepository? = null

        fun getInstance(context: Context): KeyboardSettingsRepository =
            instance ?: synchronized(this) {
                instance ?: KeyboardSettingsRepository(context).also { instance = it }
            }

        private fun resolveDeviceProtectedPrefs(context: Context): SharedPreferences {
            val appContext = context.applicationContext ?: context
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                val deviceContext = appContext.createDeviceProtectedStorageContext()
                val existingDevicePrefs = deviceContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val userManager = appContext.getSystemService(UserManager::class.java)
                if (userManager?.isUserUnlocked == true && existingDevicePrefs.all.isEmpty()) {
                    runCatching {
                        deviceContext.moveSharedPreferencesFrom(appContext, PREFS_NAME)
                    }
                }
                return deviceContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            }
            return appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
    }
}
