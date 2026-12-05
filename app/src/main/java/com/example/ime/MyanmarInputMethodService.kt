package com.example.ime

import android.content.Intent
import android.content.res.Configuration
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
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
import com.example.ui.AppTab
import com.example.ui.keyboard.KeyboardEnterAction
import com.example.ui.keyboard.MyanmarKeyboardView
import com.example.ui.theme.MyanKeyTheme

/**
 * Real Android system InputMethodService (IME) for MyanKey.
 * 100% offline, zero permissions, lightweight Compose keyboard UI.
 */
class MyanmarInputMethodService : InputMethodService(), LifecycleOwner, SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    private lateinit var settingsRepository: KeyboardSettingsRepository

    private var keyboardMode by mutableStateOf(KeyboardMode.MYANMAR_BASE)
    private var shiftLocked by mutableStateOf(false)
    private var enterAction by mutableStateOf(KeyboardEnterAction.RETURN)
    private var suggestions by mutableStateOf<List<String>>(emptyList())
    private var isSystemDark by mutableStateOf(false)
    private var isLandscape by mutableStateOf(false)
    private var lastCommitSnapshot: LastCommitSnapshot? = null

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        settingsRepository = KeyboardSettingsRepository.getInstance(this)
        isSystemDark = isNightModeActive(resources.configuration)
        isLandscape = isLandscapeOrientation(resources.configuration)
        keyboardMode = defaultModeFromSettings()
        refreshSuggestions()
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        isSystemDark = isNightModeActive(newConfig)
        isLandscape = isLandscapeOrientation(newConfig)
    }

    override fun onCreateInputView(): View {
        // Attach LifecycleOwner and SavedStateRegistryOwner to IME DecorView for ComposeView
        window?.window?.decorView?.let { decorView ->
            decorView.setViewTreeLifecycleOwner(this)
            decorView.setViewTreeSavedStateRegistryOwner(this)
        }

        return ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@MyanmarInputMethodService)
            setViewTreeSavedStateRegistryOwner(this@MyanmarInputMethodService)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnLifecycleDestroyed(lifecycle))
            setContent {
                val settings by settingsRepository.settings.collectAsState()
                val recentEmojis by settingsRepository.recentEmojis.collectAsState()
                MyanKeyTheme(darkTheme = settings.theme.isDarkTheme(isSystemDark)) {
                    MyanmarKeyboardView(
                        mode = keyboardMode,
                        shiftLocked = shiftLocked,
                        settings = settings,
                        suggestions = suggestions,
                        recentEmojis = recentEmojis,
                        enterAction = enterAction,
                        applyNavigationBarPadding = true,
                        isSystemDark = isSystemDark,
                        isCompactHeight = isLandscape,
                        onModeChange = { nextMode, locked ->
                            keyboardMode = nextMode
                            shiftLocked = locked
                            lastCommitSnapshot = null
                            refreshSuggestions()
                        },
                        onCommitText = { text ->
                            commitWithEngine(text, settings.typingStyle, settings.autoOrderCorrection)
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
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                                switchToNextInputMethod(false)
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        isSystemDark = isNightModeActive(resources.configuration)
        isLandscape = isLandscapeOrientation(resources.configuration)

        enterAction = mapEnterAction(info)
        keyboardMode = when (info?.inputType?.and(InputType.TYPE_MASK_CLASS)) {
            InputType.TYPE_CLASS_NUMBER,
            InputType.TYPE_CLASS_PHONE -> KeyboardMode.SYMBOLS_LATIN
            else -> defaultModeFromSettings()
        }
        shiftLocked = false
        lastCommitSnapshot = null
        refreshSuggestions()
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
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
    }

    override fun onDestroy() {
        HapticFeedbackService.getInstance(this).cancel()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        super.onDestroy()
    }

    private fun defaultModeFromSettings(): KeyboardMode {
        return when (settingsRepository.settings.value.defaultLanguage) {
            KeyboardLanguage.MYANMAR -> KeyboardMode.MYANMAR_BASE
            KeyboardLanguage.ENGLISH -> KeyboardMode.ENGLISH_LOWER
        }
    }

    private fun commitWithEngine(
        text: String,
        typingStyle: TypingStyle,
        autoOrderCorrection: Boolean
    ) {
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(24, 0)?.toString().orEmpty()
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
        refreshSuggestions()
    }

    private fun performEnterAction() {
        lastCommitSnapshot = null
        val ic = currentInputConnection ?: return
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
        val before = currentInputConnection?.getTextBeforeCursor(32, 0)?.toString().orEmpty()
        suggestions = OfflineWordSuggester.suggest(
            textBeforeCursor = before,
            isMyanmarMode = keyboardMode.isMyanmar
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
        startActivity(intent)
    }

    private fun isNightModeActive(config: Configuration): Boolean =
        (config.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    private fun isLandscapeOrientation(config: Configuration): Boolean =
        config.orientation == Configuration.ORIENTATION_LANDSCAPE
}
