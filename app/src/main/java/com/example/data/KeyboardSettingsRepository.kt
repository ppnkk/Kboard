package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.os.UserManager
import com.example.keyboard.EmojiCatalog
import com.example.keyboard.MyanmarLayouts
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

    private val _clipboardItems = MutableStateFlow(readClipboardItems())
    val clipboardItems: StateFlow<List<ClipboardItem>> = _clipboardItems.asStateFlow()

    private val _learnedWords = MutableStateFlow(readLearnedWords())
    val learnedWords: StateFlow<List<LearnedWord>> = _learnedWords.asStateFlow()

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        when (key) {
            KEY_RECENT_EMOJIS -> _recentEmojis.value = readRecentEmojis()
            KEY_CLIPBOARD_ITEMS -> _clipboardItems.value = readClipboardItems()
            KEY_LEARNED_WORDS -> _learnedWords.value = readLearnedWords()
            else -> _settings.value = readSettings()
        }
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    private fun readClipboardItems(): List<ClipboardItem> =
        LocalMemoryCodec.decodeClipboardItems(prefs.getString(KEY_CLIPBOARD_ITEMS, null))

    private fun saveClipboardItems(items: List<ClipboardItem>) {
        val sorted = LocalMemoryCodec.sortClipboardItems(items)
        _clipboardItems.value = sorted
        val encoded = LocalMemoryCodec.encodeClipboardItems(sorted)
        if (encoded.isEmpty()) {
            prefs.edit().remove(KEY_CLIPBOARD_ITEMS).apply()
        } else {
            prefs.edit().putString(KEY_CLIPBOARD_ITEMS, encoded).apply()
        }
    }

    fun captureClipboardText(
        rawText: String,
        pinned: Boolean = false,
        respectToggle: Boolean = true
    ) {
        if (respectToggle && !_settings.value.clipboardHistoryEnabled) return
        val cleaned = rawText.trim()
        if (cleaned.isEmpty()) return
        val bounded = if (cleaned.length > MAX_CLIP_CHARS) cleaned.take(MAX_CLIP_CHARS) else cleaned
        val now = System.currentTimeMillis()
        val current = _clipboardItems.value
        val existing = current.firstOrNull { it.text == bounded }
        val nextItem = ClipboardItem(
            id = existing?.id ?: "${now}_${bounded.hashCode()}",
            text = bounded,
            pinned = existing?.pinned == true || pinned,
            timestampMs = now
        )
        val remaining = current.filterNot { it.text == bounded }
        val pinnedList = buildList {
            if (nextItem.pinned) add(nextItem)
            addAll(remaining.filter { it.pinned })
        }.take(MAX_PINNED_CLIPS)
        val unpinnedList = buildList {
            if (!nextItem.pinned) add(nextItem)
            addAll(remaining.filterNot { it.pinned })
        }.take(MAX_UNPINNED_CLIPS)
        saveClipboardItems(pinnedList + unpinnedList)
    }

    fun togglePinClipboardItem(id: String) {
        val current = _clipboardItems.value
        val updated = current.map { item ->
            if (item.id == id) item.copy(pinned = !item.pinned) else item
        }
        saveClipboardItems(updated)
    }

    fun deleteClipboardItem(id: String) {
        val updated = _clipboardItems.value.filterNot { it.id == id }
        saveClipboardItems(updated)
    }

    fun clearUnpinnedClipboard() {
        val pinnedOnly = _clipboardItems.value.filter { it.pinned }
        saveClipboardItems(pinnedOnly)
    }

    fun clearAllClipboard() {
        saveClipboardItems(emptyList())
    }

    private fun readLearnedWords(): List<LearnedWord> =
        LocalMemoryCodec.decodeLearnedWords(prefs.getString(KEY_LEARNED_WORDS, null))

    private fun saveLearnedWords(words: List<LearnedWord>) {
        val sorted = LocalMemoryCodec.sortLearnedWords(words).take(MAX_LEARNED_WORDS)
        _learnedWords.value = sorted
        val encoded = LocalMemoryCodec.encodeLearnedWords(sorted)
        if (encoded.isEmpty()) {
            prefs.edit().remove(KEY_LEARNED_WORDS).apply()
        } else {
            prefs.edit().putString(KEY_LEARNED_WORDS, encoded).apply()
        }
    }

    fun recordLearnedWord(rawWord: String, respectToggle: Boolean = true) {
        if (respectToggle && !_settings.value.localWordMemoryEnabled) return
        val normalized = LocalMemoryCodec.normalizeLearnableWord(rawWord) ?: return
        val now = System.currentTimeMillis()
        val current = _learnedWords.value
        val existing = current.firstOrNull { it.word == normalized }
        val nextWord = if (existing != null) {
            existing.copy(count = (existing.count + 1).coerceAtMost(9999), lastUsedMs = now)
        } else {
            LearnedWord(word = normalized, count = 1, lastUsedMs = now)
        }
        val updated = listOf(nextWord) + current.filterNot { it.word == normalized }
        saveLearnedWords(updated)
    }

    fun deleteLearnedWord(word: String) {
        val updated = _learnedWords.value.filterNot { it.word == word }
        saveLearnedWords(updated)
    }

    fun clearLearnedWords() {
        saveLearnedWords(emptyList())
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
        splitOnWideScreens = prefs.getBoolean(KEY_SPLIT_WIDE, true),
        customMyanmarOrder = MyanmarLayouts.parseCustomOrder(prefs.getString(KEY_CUSTOM_MYANMAR_ORDER, null)),
        clipboardHistoryEnabled = prefs.getBoolean(KEY_CLIPBOARD_ENABLED, true),
        localWordMemoryEnabled = prefs.getBoolean(KEY_WORD_MEMORY_ENABLED, true)
    )

    private fun editSettings(block: SharedPreferences.Editor.() -> Unit) {
        prefs.edit().apply(block).apply()
        _settings.value = readSettings()
    }

    fun setAppLanguage(language: AppLanguage) = editSettings {
        putString(KEY_APP_LANG, language.id)
    }

    fun setTheme(option: KeyboardThemeOption) = editSettings {
        putString(KEY_THEME, option.id)
    }

    fun setAutoOrderCorrection(enabled: Boolean) = editSettings {
        putBoolean(KEY_AUTO_ORDER_CORRECTION, enabled)
    }

    fun setTypingStyle(style: TypingStyle) = editSettings {
        putString(KEY_TYPING_STYLE, style.id)
    }

    fun setSecondaryKeyGesture(gesture: SecondaryKeyGesture) = editSettings {
        putString(KEY_SECONDARY_GESTURE, gesture.id)
    }

    fun setShowSuggestions(enabled: Boolean) = editSettings {
        putBoolean(KEY_SHOW_SUGGESTIONS, enabled)
    }

    fun setShowNumberRow(enabled: Boolean) = editSettings {
        putBoolean(KEY_SHOW_NUMBER_ROW, enabled)
    }

    fun setShowHintLabels(enabled: Boolean) = editSettings {
        putBoolean(KEY_SHOW_HINTS, enabled)
    }

    fun setHapticFeedback(enabled: Boolean) = editSettings {
        putBoolean(KEY_HAPTIC, enabled)
    }

    fun setHapticStrength(strength: HapticStrength) = editSettings {
        putString(KEY_HAPTIC_STRENGTH, strength.id)
    }

    fun setKeyHeight(option: KeyHeightOption) = editSettings {
        putString(KEY_HEIGHT, option.id)
    }

    fun setKeyFontSize(option: KeyFontSizeOption) = editSettings {
        putString(KEY_FONT_SIZE, option.id)
    }

    fun setDefaultLanguage(language: KeyboardLanguage) = editSettings {
        putString(KEY_DEFAULT_LANG, language.id)
    }

    fun setSplitOnWideScreens(enabled: Boolean) = editSettings {
        putBoolean(KEY_SPLIT_WIDE, enabled)
    }

    fun setCustomMyanmarOrder(order: List<Int>) = editSettings {
        val serialized = MyanmarLayouts.serializeCustomOrder(order)
        if (serialized.isEmpty()) {
            remove(KEY_CUSTOM_MYANMAR_ORDER)
        } else {
            putString(KEY_CUSTOM_MYANMAR_ORDER, serialized)
        }
    }

    fun resetCustomMyanmarOrder() = editSettings {
        remove(KEY_CUSTOM_MYANMAR_ORDER)
    }

    fun setClipboardHistoryEnabled(enabled: Boolean) = editSettings {
        putBoolean(KEY_CLIPBOARD_ENABLED, enabled)
    }

    fun setLocalWordMemoryEnabled(enabled: Boolean) = editSettings {
        putBoolean(KEY_WORD_MEMORY_ENABLED, enabled)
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
        private const val KEY_CUSTOM_MYANMAR_ORDER = "custom_myanmar_order"
        private const val KEY_CLIPBOARD_ENABLED = "clipboard_history_enabled"
        private const val KEY_WORD_MEMORY_ENABLED = "local_word_memory_enabled"
        private const val KEY_CLIPBOARD_ITEMS = "clipboard_items_v1"
        private const val KEY_LEARNED_WORDS = "learned_words_v1"
        private const val KEY_RECENT_EMOJIS = "recent_emojis"
        private const val EMOJI_SEP = "\u001F"
        private const val MAX_RECENT_EMOJIS = 32
        private const val MAX_PINNED_CLIPS = 15
        private const val MAX_UNPINNED_CLIPS = 20
        private const val MAX_CLIP_CHARS = 1500
        private const val MAX_LEARNED_WORDS = 250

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
