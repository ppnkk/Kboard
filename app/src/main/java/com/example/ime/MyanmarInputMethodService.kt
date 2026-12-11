package com.example.ime

import android.content.Intent
import android.content.res.Configuration
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.view.inputmethod.InputMethodSubtype
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.setViewTreeOnBackPressedDispatcherOwner
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.data.KeyboardLanguage
import com.example.data.KeyboardSettingsRepository
import com.example.data.TypingStyle
import com.example.keyboard.HapticFeedbackService
import com.example.keyboard.KeyboardMode
import com.example.keyboard.LastCommitSnapshot
import com.example.keyboard.MyanmarUnicodeEngine
import com.example.keyboard.OfflineWordSuggester
import com.example.keyboard.SystemClipboardBridge
import com.example.ui.AppTab
import com.example.ui.keyboard.KeyboardEnterAction
import com.example.ui.keyboard.MyanmarKeyboardView
import com.example.ui.theme.MyanKeyTheme

/**
 * Real Android system InputMethodService (IME) for Kboard.
 * 100% offline, Direct-Boot aware, lightweight Compose keyboard UI.
 */
class MyanmarInputMethodService :
    InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner,
    OnBackPressedDispatcherOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val backPressedDispatcher = OnBackPressedDispatcher {
        requestHideSelf(0)
    }

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val viewModelStore: ViewModelStore
        get() = store

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    override val onBackPressedDispatcher: OnBackPressedDispatcher
        get() = backPressedDispatcher

    private lateinit var settingsRepository: KeyboardSettingsRepository
    private var activeInputView: ComposeView? = null
    private var unregisterClipboardListener: (() -> Unit)? = null

    private var keyboardMode by mutableStateOf(KeyboardMode.MYANMAR_BASE)
    private var shiftLocked by mutableStateOf(false)
    private var enterAction by mutableStateOf(KeyboardEnterAction.RETURN)
    private var suggestions by mutableStateOf<List<String>>(emptyList())
    private var isSystemDark by mutableStateOf(false)
    private var isLandscape by mutableStateOf(false)
    private var isSensitiveField by mutableStateOf(false)
    private var sessionLanguage: KeyboardLanguage? = null
    private var lastObservedDefaultLanguage: KeyboardLanguage? = null
    private var lastCommitSnapshot: LastCommitSnapshot? = null

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        moveLifecycleTo(Lifecycle.State.CREATED)
        settingsRepository = KeyboardSettingsRepository.getInstance(this)
        unregisterClipboardListener = SystemClipboardBridge.registerListener(this) { copiedText ->
            if (!isSensitiveField) {
                settingsRepository.captureClipboardText(copiedText)
            }
        }
        isSystemDark = isNightModeActive(resources.configuration)
        isLandscape = isLandscapeOrientation(resources.configuration)
        lastObservedDefaultLanguage = settingsRepository.settings.value.defaultLanguage
        val initialLang = resolveCurrentSubtypeLanguage() ?: settingsRepository.settings.value.defaultLanguage
        sessionLanguage = initialLang
        keyboardMode = modeForLanguage(initialLang)
        refreshSuggestions()
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        isSystemDark = isNightModeActive(newConfig)
        isLandscape = isLandscapeOrientation(newConfig)
    }

    override fun onCreateInputView(): View {
        activeInputView?.disposeComposition()
        attachWindowOwners()

        return ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@MyanmarInputMethodService)
            setViewTreeViewModelStoreOwner(this@MyanmarInputMethodService)
            setViewTreeSavedStateRegistryOwner(this@MyanmarInputMethodService)
            setViewTreeOnBackPressedDispatcherOwner(this@MyanmarInputMethodService)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val settings by settingsRepository.settings.collectAsState()
                val recentEmojis by settingsRepository.recentEmojis.collectAsState()
                val clipboardItems by settingsRepository.clipboardItems.collectAsState()
                MyanKeyTheme(darkTheme = settings.theme.isDarkTheme(isSystemDark)) {
                    MyanmarKeyboardView(
                        mode = keyboardMode,
                        shiftLocked = shiftLocked,
                        settings = settings,
                        suggestions = suggestions,
                        recentEmojis = recentEmojis,
                        clipboardItems = clipboardItems,
                        enterAction = enterAction,
                        applyNavigationBarPadding = true,
                        isSystemDark = isSystemDark,
                        isCompactHeight = isLandscape,
                        onModeChange = { nextMode, locked ->
                            keyboardMode = nextMode
                            shiftLocked = locked
                            if (!nextMode.isSymbols) {
                                sessionLanguage = if (nextMode.isMyanmar) {
                                    KeyboardLanguage.MYANMAR
                                } else {
                                    KeyboardLanguage.ENGLISH
                                }
                            }
                            lastCommitSnapshot = null
                            refreshSuggestions()
                        },
                        onCommitText = { text ->
                            commitWithEngine(text, settings.typingStyle, settings.autoOrderCorrection)
                        },
                        onPasteClipboardItem = { text ->
                            pasteRawText(text)
                        },
                        onTogglePinClipboardItem = { id ->
                            settingsRepository.togglePinClipboardItem(id)
                        },
                        onDeleteClipboardItem = { id ->
                            settingsRepository.deleteClipboardItem(id)
                        },
                        onClearUnpinnedClipboard = {
                            settingsRepository.clearUnpinnedClipboard()
                        },
                        onSyncClipboard = {
                            syncClipboardIfAllowed()
                        },
                        onEnableClipboardHistory = {
                            settingsRepository.setClipboardHistoryEnabled(true)
                            syncClipboardIfAllowed()
                        },
                        onReplaceLastCommit = { replacement ->
                            replaceLastCommitWithEngine(
                                replacement = replacement,
                                typingStyle = settings.typingStyle,
                                autoOrderCorrection = settings.autoOrderCorrection
                            )
                        },
                        onEmojiPicked = { emoji ->
                            lastCommitSnapshot = null
                            settingsRepository.recordRecentEmoji(emoji)
                        },
                        onMoveCursor = { delta ->
                            moveCursor(delta)
                        },
                        onBackspace = {
                            performBackspace()
                        },
                        onEnter = {
                            performEnterAction()
                        },
                        onSuggestionClick = { word ->
                            applySuggestion(word)
                        },
                        onOpenSettings = {
                            openAppSettings()
                        },
                        onToggleSplitWide = { split ->
                            settingsRepository.setSplitOnWideScreens(split)
                        },
                        onLanguageSwitchLongPress = {
                            val switched = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                                runCatching { switchToNextInputMethod(false) }.getOrDefault(false)
                            } else {
                                false
                            }
                            if (!switched) {
                                ImeStatusHelper.showInputMethodPicker(this@MyanmarInputMethodService)
                            }
                        }
                    )
                }
            }
        }.also { createdView ->
            activeInputView = createdView
        }
    }

    override fun onCurrentInputMethodSubtypeChanged(newSubtype: InputMethodSubtype?) {
        super.onCurrentInputMethodSubtypeChanged(newSubtype)
        val subtypeLang = resolveLanguageFromSubtype(newSubtype) ?: return
        applyLanguageSelection(subtypeLang)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (isHardwareLanguageToggleEvent(keyCode, event)) {
            val nextLang = if (keyboardMode.isMyanmar) {
                KeyboardLanguage.ENGLISH
            } else {
                KeyboardLanguage.MYANMAR
            }
            applyLanguageSelection(nextLang)
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        attachWindowOwners()
        moveLifecycleTo(Lifecycle.State.RESUMED)
        isSystemDark = isNightModeActive(resources.configuration)
        isLandscape = isLandscapeOrientation(resources.configuration)

        enterAction = mapEnterAction(info)
        val passwordField = isPasswordInput(info)
        val asciiPreferredField = isAsciiPreferredInput(info)
        val noLearning = ((info?.imeOptions ?: 0) and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0
        isSensitiveField = passwordField || noLearning

        // If user explicitly changed Default Language in Settings, honor the new choice
        val currentDefault = settingsRepository.settings.value.defaultLanguage
        if (lastObservedDefaultLanguage != currentDefault) {
            lastObservedDefaultLanguage = currentDefault
            sessionLanguage = currentDefault
        }

        val inputClass = info?.inputType?.and(InputType.TYPE_MASK_CLASS)
        keyboardMode = when {
            inputClass == InputType.TYPE_CLASS_NUMBER || inputClass == InputType.TYPE_CLASS_PHONE -> {
                KeyboardMode.SYMBOLS_LATIN
            }
            passwordField || asciiPreferredField -> {
                KeyboardMode.ENGLISH_LOWER
            }
            restarting -> {
                // Keep the user's currently active Myanmar/English mode across Samsung/PC input restarts
                keyboardMode
            }
            else -> {
                val activeLang = sessionLanguage ?: resolveCurrentSubtypeLanguage() ?: currentDefault
                modeForLanguage(activeLang)
            }
        }
        shiftLocked = false
        lastCommitSnapshot = null
        syncClipboardIfAllowed()
        refreshSuggestions()
    }

    override fun onWindowShown() {
        super.onWindowShown()
        attachWindowOwners()
        moveLifecycleTo(Lifecycle.State.RESUMED)
    }

    override fun onWindowHidden() {
        super.onWindowHidden()
        HapticFeedbackService.getInstance(this).cancel()
        moveLifecycleTo(Lifecycle.State.CREATED)
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        super.onUpdateSelection(
            oldSelStart,
            oldSelEnd,
            newSelStart,
            newSelEnd,
            candidatesStart,
            candidatesEnd
        )
        refreshSuggestions()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        HapticFeedbackService.getInstance(this).cancel()
        moveLifecycleTo(Lifecycle.State.CREATED)
    }

    override fun onDestroy() {
        unregisterClipboardListener?.invoke()
        unregisterClipboardListener = null
        activeInputView?.disposeComposition()
        activeInputView = null
        HapticFeedbackService.getInstance(this).cancel()
        moveLifecycleTo(Lifecycle.State.DESTROYED)
        store.clear()
        super.onDestroy()
    }

    private fun attachWindowOwners() {
        window?.window?.decorView?.let { decorView ->
            decorView.setViewTreeLifecycleOwner(this)
            decorView.setViewTreeViewModelStoreOwner(this)
            decorView.setViewTreeSavedStateRegistryOwner(this)
            decorView.setViewTreeOnBackPressedDispatcherOwner(this)
        }
    }

    private fun moveLifecycleTo(target: Lifecycle.State) {
        if (lifecycleRegistry.currentState != Lifecycle.State.DESTROYED) {
            lifecycleRegistry.currentState = target
        }
    }

    private fun isPasswordInput(info: EditorInfo?): Boolean {
        if (info == null) return false
        val inputType = info.inputType
        val clazz = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        return when (clazz) {
            InputType.TYPE_CLASS_TEXT -> variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            InputType.TYPE_CLASS_NUMBER -> variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
            else -> false
        }
    }

    private fun isAsciiPreferredInput(info: EditorInfo?): Boolean {
        if (info == null) return false
        val inputType = info.inputType
        val clazz = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        return clazz == InputType.TYPE_CLASS_TEXT && (
            variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS ||
                variation == InputType.TYPE_TEXT_VARIATION_URI
            )
    }

    private fun modeForLanguage(language: KeyboardLanguage): KeyboardMode = when (language) {
        KeyboardLanguage.MYANMAR -> KeyboardMode.MYANMAR_BASE
        KeyboardLanguage.ENGLISH -> KeyboardMode.ENGLISH_LOWER
    }

    private fun applyLanguageSelection(language: KeyboardLanguage) {
        sessionLanguage = language
        keyboardMode = modeForLanguage(language)
        shiftLocked = false
        lastCommitSnapshot = null
        refreshSuggestions()
    }

    private fun resolveCurrentSubtypeLanguage(): KeyboardLanguage? {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager ?: return null
        return resolveLanguageFromSubtype(imm.currentInputMethodSubtype)
    }

    private fun resolveLanguageFromSubtype(subtype: InputMethodSubtype?): KeyboardLanguage? {
        if (subtype == null) return null
        val tag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            subtype.languageTag.orEmpty()
        } else {
            ""
        }
        @Suppress("DEPRECATION")
        val localeStr = tag.ifBlank { subtype.locale.orEmpty() }.lowercase()
        return when {
            localeStr.startsWith("en") -> KeyboardLanguage.ENGLISH
            localeStr.startsWith("my") -> KeyboardLanguage.MYANMAR
            else -> null
        }
    }

    private fun isHardwareLanguageToggleEvent(keyCode: Int, event: KeyEvent?): Boolean {
        if (event == null || event.repeatCount > 0) return false
        if (keyCode == KeyEvent.KEYCODE_LANGUAGE_SWITCH) return true
        if (keyCode == KeyEvent.KEYCODE_SPACE &&
            (event.isCtrlPressed || event.isShiftPressed || event.isMetaPressed)
        ) {
            return true
        }
        return false
    }

    private fun syncClipboardIfAllowed() {
        if (isSensitiveField || !settingsRepository.settings.value.clipboardHistoryEnabled) return
        val currentClip = SystemClipboardBridge.readCurrentPlainText(this)
        if (!currentClip.isNullOrBlank()) {
            settingsRepository.captureClipboardText(currentClip)
        }
    }

    private fun pasteRawText(text: String) {
        if (text.isEmpty()) return
        lastCommitSnapshot = null
        val ic = currentInputConnection ?: return
        ic.commitText(text, 1)
        refreshSuggestions()
    }

    private fun learnWordIfAllowed(textBeforeBoundary: String) {
        if (isSensitiveField || !settingsRepository.settings.value.localWordMemoryEnabled) return
        val completed = OfflineWordSuggester.extractCompletedWord(textBeforeBoundary)
        if (completed.isNotEmpty()) {
            settingsRepository.recordLearnedWord(completed)
        }
    }

    private fun commitWithEngine(
        text: String,
        typingStyle: TypingStyle,
        autoOrderCorrection: Boolean
    ) {
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(24, 0)?.toString().orEmpty()
        if (OfflineWordSuggester.isWordBoundaryDelimiter(text)) {
            learnWordIfAllowed(before)
        }
        val edit = MyanmarUnicodeEngine.computeEdit(
            textBeforeCursor = before,
            incoming = text,
            typingStyle = typingStyle,
            autoOrderCorrection = autoOrderCorrection
        )
        val deleteCount = edit.deleteBeforeCursor.coerceAtMost(before.length)
        val deletedText = if (deleteCount > 0) before.takeLast(deleteCount) else ""
        ic.beginBatchEdit()
        try {
            if (deleteCount > 0) {
                ic.deleteSurroundingText(deleteCount, 0)
            }
            if (edit.commitText.isNotEmpty()) {
                ic.commitText(edit.commitText, 1)
            }
        } finally {
            ic.endBatchEdit()
        }
        lastCommitSnapshot = if (edit.commitText.isNotEmpty()) {
            LastCommitSnapshot(deletedText = deletedText, committedText = edit.commitText)
        } else {
            null
        }
        refreshSuggestions()
    }

    private fun replaceLastCommitWithEngine(
        replacement: String,
        typingStyle: TypingStyle,
        autoOrderCorrection: Boolean
    ) {
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(24, 0)?.toString().orEmpty()
        val edit = MyanmarUnicodeEngine.computeDoubleTapReplaceEdit(
            textBeforeCursor = before,
            snapshot = lastCommitSnapshot,
            replacement = replacement,
            typingStyle = typingStyle,
            autoOrderCorrection = autoOrderCorrection
        )
        val deleteCount = edit.deleteBeforeCursor.coerceAtMost(before.length)
        ic.beginBatchEdit()
        try {
            if (deleteCount > 0) {
                ic.deleteSurroundingText(deleteCount, 0)
            }
            if (edit.commitText.isNotEmpty()) {
                ic.commitText(edit.commitText, 1)
            }
        } finally {
            ic.endBatchEdit()
        }
        lastCommitSnapshot = null
        refreshSuggestions()
    }

    private fun performBackspace() {
        lastCommitSnapshot = null
        val ic = currentInputConnection ?: return
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
        } else {
            val before = ic.getTextBeforeCursor(16, 0)?.toString().orEmpty()
            val deleteCount = MyanmarUnicodeEngine.computeBackspaceDeleteCount(before)
            if (deleteCount > 0) {
                ic.deleteSurroundingText(deleteCount, 0)
            }
        }
        refreshSuggestions()
    }

    private fun moveCursor(delta: Int) {
        if (delta == 0) return
        lastCommitSnapshot = null
        val keyCode = if (delta < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
        sendDownUpKeyEvents(keyCode)
        refreshSuggestions()
    }

    private fun applySuggestion(word: String) {
        lastCommitSnapshot = null
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(32, 0)?.toString().orEmpty()
        val rawTokenLength = OfflineWordSuggester.extractRawTokenLength(before)
        if (rawTokenLength > 0) {
            ic.deleteSurroundingText(rawTokenLength, 0)
        }
        val suffix = if (keyboardMode.isMyanmar) "" else " "
        ic.commitText(word + suffix, 1)
        if (!isSensitiveField && settingsRepository.settings.value.localWordMemoryEnabled) {
            settingsRepository.recordLearnedWord(word)
        }
        refreshSuggestions()
    }

    private fun performEnterAction() {
        lastCommitSnapshot = null
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(32, 0)?.toString().orEmpty()
        learnWordIfAllowed(before)
        val info = currentInputEditorInfo
        val actionId = info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
        val isMultiline = info?.inputType?.and(InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0

        if (!isMultiline && actionId != EditorInfo.IME_ACTION_NONE &&
            actionId != EditorInfo.IME_ACTION_UNSPECIFIED
        ) {
            ic.performEditorAction(actionId)
        } else {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        }
        refreshSuggestions()
    }

    private fun refreshSuggestions() {
        if (isSensitiveField) {
            suggestions = emptyList()
            return
        }
        val before = currentInputConnection?.getTextBeforeCursor(32, 0)?.toString().orEmpty()
        val learned = if (settingsRepository.settings.value.localWordMemoryEnabled) {
            settingsRepository.learnedWords.value
        } else {
            emptyList()
        }
        suggestions = OfflineWordSuggester.suggest(
            textBeforeCursor = before,
            isMyanmarMode = keyboardMode.isMyanmar,
            learnedWords = learned
        )
    }

    private fun mapEnterAction(info: EditorInfo?): KeyboardEnterAction {
        val actionId = info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: return KeyboardEnterAction.RETURN
        return when (actionId) {
            EditorInfo.IME_ACTION_SEARCH -> KeyboardEnterAction.SEARCH
            EditorInfo.IME_ACTION_SEND -> KeyboardEnterAction.SEND
            EditorInfo.IME_ACTION_DONE -> KeyboardEnterAction.DONE
            EditorInfo.IME_ACTION_GO, EditorInfo.IME_ACTION_NEXT -> KeyboardEnterAction.GO
            else -> KeyboardEnterAction.RETURN
        }
    }

    private fun openAppSettings() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            )
            putExtra(MainActivity.EXTRA_OPEN_TAB, AppTab.SETTINGS.name)
        }
        runCatching { startActivity(intent) }
    }

    private fun isNightModeActive(config: Configuration): Boolean =
        (config.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    private fun isLandscapeOrientation(config: Configuration): Boolean =
        config.orientation == Configuration.ORIENTATION_LANDSCAPE
}
