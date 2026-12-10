package com.example.ui

import android.app.Application
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.AndroidViewModel
import com.example.data.AppLanguage
import com.example.data.ClipboardItem
import com.example.data.HapticStrength
import com.example.data.KeyFontSizeOption
import com.example.data.KeyHeightOption
import com.example.data.KeyboardLanguage
import com.example.data.KeyboardSettings
import com.example.data.KeyboardSettingsRepository
import com.example.data.KeyboardThemeOption
import com.example.data.LearnedWord
import com.example.data.SecondaryKeyGesture
import com.example.data.TypingStyle
import com.example.ime.ImeStatus
import com.example.ime.ImeStatusHelper
import com.example.keyboard.KeyboardMode
import com.example.keyboard.LastCommitSnapshot
import com.example.keyboard.MyanmarUnicodeEngine
import com.example.keyboard.OfflineWordSuggester
import com.example.keyboard.SystemClipboardBridge
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class AppTab {
    STUDIO,
    SETUP,
    SETTINGS
}

data class StudioUiState(
    val textValue: TextFieldValue = TextFieldValue(""),
    val keyboardMode: KeyboardMode = KeyboardMode.MYANMAR_BASE,
    val shiftLocked: Boolean = false,
    val useBuiltInKeyboard: Boolean = true,
    val suggestions: List<String> = OfflineWordSuggester.suggest("", isMyanmarMode = true),
    val syllableCount: Int = 0
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = KeyboardSettingsRepository.getInstance(application)

    val settings: StateFlow<KeyboardSettings> = repository.settings
    val recentEmojis: StateFlow<List<String>> = repository.recentEmojis
    val clipboardItems: StateFlow<List<ClipboardItem>> = repository.clipboardItems
    val learnedWords: StateFlow<List<LearnedWord>> = repository.learnedWords

    private val _imeStatus = MutableStateFlow(ImeStatusHelper.checkStatus(application))
    val imeStatus: StateFlow<ImeStatus> = _imeStatus.asStateFlow()

    private val _studioState = MutableStateFlow(
        StudioUiState(
            keyboardMode = when (repository.settings.value.defaultLanguage) {
                KeyboardLanguage.MYANMAR -> KeyboardMode.MYANMAR_BASE
                KeyboardLanguage.ENGLISH -> KeyboardMode.ENGLISH_LOWER
            },
            suggestions = OfflineWordSuggester.suggest(
                textBeforeCursor = "",
                isMyanmarMode = repository.settings.value.defaultLanguage == KeyboardLanguage.MYANMAR,
                learnedWords = activeLearnedWords()
            )
        )
    )
    val studioState: StateFlow<StudioUiState> = _studioState.asStateFlow()

    private var lastCommitSnapshot: LastCommitSnapshot? = null

    fun refreshImeStatus() {
        _imeStatus.value = ImeStatusHelper.checkStatus(getApplication())
    }

    fun setUseBuiltInKeyboard(useBuiltIn: Boolean) {
        _studioState.update { it.copy(useBuiltInKeyboard = useBuiltIn) }
    }

    fun onSystemTextChanged(newValue: TextFieldValue) {
        lastCommitSnapshot = null
        _studioState.update { state ->
            val beforeCursor = newValue.text.substring(0, newValue.selection.start.coerceIn(0, newValue.text.length))
            state.copy(
                textValue = newValue,
                syllableCount = MyanmarUnicodeEngine.countSyllables(newValue.text),
                suggestions = OfflineWordSuggester.suggest(beforeCursor, state.keyboardMode.isMyanmar, activeLearnedWords())
            )
        }
    }

    fun onModeChange(nextMode: KeyboardMode, locked: Boolean) {
        lastCommitSnapshot = null
        _studioState.update { state ->
            val before = textBeforeCursor(state.textValue)
            state.copy(
                keyboardMode = nextMode,
                shiftLocked = locked,
                suggestions = OfflineWordSuggester.suggest(before, nextMode.isMyanmar, activeLearnedWords())
            )
        }
    }

    fun onBuiltInPasteRaw(text: String) {
        if (text.isEmpty()) return
        lastCommitSnapshot = null
        _studioState.update { state ->
            val current = state.textValue
            val start = current.selection.min.coerceIn(0, current.text.length)
            val end = current.selection.max.coerceIn(0, current.text.length)
            val before = current.text.substring(0, start)
            val after = current.text.substring(end)
            val updatedBefore = before + text
            val updatedText = updatedBefore + after
            state.copy(
                textValue = TextFieldValue(
                    text = updatedText,
                    selection = TextRange(updatedBefore.length)
                ),
                syllableCount = MyanmarUnicodeEngine.countSyllables(updatedText),
                suggestions = OfflineWordSuggester.suggest(updatedBefore, state.keyboardMode.isMyanmar, activeLearnedWords())
            )
        }
    }

    fun onBuiltInCommit(incoming: String) {
        val currentSettings = settings.value
        val typingStyle = currentSettings.typingStyle
        val autoOrderCorrection = currentSettings.autoOrderCorrection
        _studioState.update { state ->
            val current = state.textValue
            val start = current.selection.min.coerceIn(0, current.text.length)
            val end = current.selection.max.coerceIn(0, current.text.length)
            val before = current.text.substring(0, start)
            val after = current.text.substring(end)

            if (currentSettings.localWordMemoryEnabled &&
                OfflineWordSuggester.isWordBoundaryDelimiter(incoming)
            ) {
                val completed = OfflineWordSuggester.extractCompletedWord(before)
                if (completed.isNotEmpty()) {
                    repository.recordLearnedWord(completed)
                }
            }

            val edit = MyanmarUnicodeEngine.computeEdit(
                textBeforeCursor = before,
                incoming = incoming,
                typingStyle = typingStyle,
                autoOrderCorrection = autoOrderCorrection
            )

            val deleteCount = edit.deleteBeforeCursor.coerceAtMost(before.length)
            val deletedText = if (deleteCount > 0) before.takeLast(deleteCount) else ""
            val trimmedBefore = if (deleteCount > 0) {
                before.dropLast(deleteCount)
            } else {
                before
            }

            lastCommitSnapshot = if (edit.commitText.isNotEmpty() && start == end) {
                LastCommitSnapshot(deletedText = deletedText, committedText = edit.commitText)
            } else {
                null
            }

            val updatedBefore = trimmedBefore + edit.commitText
            val updatedText = updatedBefore + after
            val updatedCursor = updatedBefore.length

            state.copy(
                textValue = TextFieldValue(
                    text = updatedText,
                    selection = TextRange(updatedCursor)
                ),
                syllableCount = MyanmarUnicodeEngine.countSyllables(updatedText),
                suggestions = OfflineWordSuggester.suggest(updatedBefore, state.keyboardMode.isMyanmar, activeLearnedWords())
            )
        }
    }

    fun onBuiltInReplaceLastCommit(replacement: String) {
        val currentSettings = settings.value
        val typingStyle = currentSettings.typingStyle
        val autoOrderCorrection = currentSettings.autoOrderCorrection
        val snapshot = lastCommitSnapshot
        lastCommitSnapshot = null
        _studioState.update { state ->
            val current = state.textValue
            val start = current.selection.min.coerceIn(0, current.text.length)
            val end = current.selection.max.coerceIn(0, current.text.length)
            val before = current.text.substring(0, start)
            val after = current.text.substring(end)

            val edit = MyanmarUnicodeEngine.computeDoubleTapReplaceEdit(
                textBeforeCursor = before,
                snapshot = if (start == end) snapshot else null,
                replacement = replacement,
                typingStyle = typingStyle,
                autoOrderCorrection = autoOrderCorrection
            )

            val deleteCount = edit.deleteBeforeCursor.coerceAtMost(before.length)
            val trimmedBefore = if (deleteCount > 0) before.dropLast(deleteCount) else before
            val updatedBefore = trimmedBefore + edit.commitText
            val updatedText = updatedBefore + after
            val updatedCursor = updatedBefore.length

            state.copy(
                textValue = TextFieldValue(
                    text = updatedText,
                    selection = TextRange(updatedCursor)
                ),
                syllableCount = MyanmarUnicodeEngine.countSyllables(updatedText),
                suggestions = OfflineWordSuggester.suggest(updatedBefore, state.keyboardMode.isMyanmar, activeLearnedWords())
            )
        }
    }

    fun onBuiltInBackspace() {
        lastCommitSnapshot = null
        _studioState.update { state ->
            val current = state.textValue
            val start = current.selection.min.coerceIn(0, current.text.length)
            val end = current.selection.max.coerceIn(0, current.text.length)

            val (newBefore, after) = if (start != end) {
                current.text.substring(0, start) to current.text.substring(end)
            } else if (start > 0) {
                val before = current.text.substring(0, start)
                val deleteCount = MyanmarUnicodeEngine.computeBackspaceDeleteCount(before)
                before.dropLast(deleteCount.coerceAtMost(before.length)) to current.text.substring(end)
            } else {
                return@update state
            }

            val updatedText = newBefore + after
            state.copy(
                textValue = TextFieldValue(
                    text = updatedText,
                    selection = TextRange(newBefore.length)
                ),
                syllableCount = MyanmarUnicodeEngine.countSyllables(updatedText),
                suggestions = OfflineWordSuggester.suggest(newBefore, state.keyboardMode.isMyanmar, activeLearnedWords())
            )
        }
    }

    fun onBuiltInEnter() {
        lastCommitSnapshot = null
        onBuiltInCommit("\n")
        lastCommitSnapshot = null
    }

    fun onBuiltInMoveCursor(delta: Int) {
        if (delta == 0) return
        lastCommitSnapshot = null
        _studioState.update { state ->
            val current = state.textValue
            val text = current.text
            if (text.isEmpty()) return@update state
            val newPos = if (delta < 0) {
                MyanmarUnicodeEngine.stepCursorBackward(text, current.selection.start)
            } else {
                MyanmarUnicodeEngine.stepCursorForward(text, current.selection.end)
            }
            val before = text.substring(0, newPos.coerceIn(0, text.length))
            state.copy(
                textValue = current.copy(selection = TextRange(newPos)),
                suggestions = OfflineWordSuggester.suggest(before, state.keyboardMode.isMyanmar, activeLearnedWords())
            )
        }
    }

    fun recordRecentEmoji(emoji: String) {
        lastCommitSnapshot = null
        repository.recordRecentEmoji(emoji)
    }

    fun onSuggestionClick(word: String) {
        lastCommitSnapshot = null
        if (settings.value.localWordMemoryEnabled) {
            repository.recordLearnedWord(word)
        }
        _studioState.update { state ->
            val current = state.textValue
            val start = current.selection.min.coerceIn(0, current.text.length)
            val end = current.selection.max.coerceIn(0, current.text.length)
            val before = current.text.substring(0, start)
            val after = current.text.substring(end)

            val rawTokenLen = OfflineWordSuggester.extractRawTokenLength(before)
            val baseBefore = if (rawTokenLen > 0) before.dropLast(rawTokenLen) else before
            val suffix = if (state.keyboardMode.isMyanmar) "" else " "
            val newBefore = baseBefore + word + suffix
            val updatedText = newBefore + after

            state.copy(
                textValue = TextFieldValue(
                    text = updatedText,
                    selection = TextRange(newBefore.length)
                ),
                syllableCount = MyanmarUnicodeEngine.countSyllables(updatedText),
                suggestions = OfflineWordSuggester.suggest(newBefore, state.keyboardMode.isMyanmar, activeLearnedWords())
            )
        }
    }

    fun clearStudioText() {
        lastCommitSnapshot = null
        _studioState.update { state ->
            state.copy(
                textValue = TextFieldValue(""),
                syllableCount = 0,
                suggestions = OfflineWordSuggester.suggest("", state.keyboardMode.isMyanmar, activeLearnedWords())
            )
        }
    }

    fun setAppLanguage(language: AppLanguage) = repository.setAppLanguage(language)
    fun setTheme(option: KeyboardThemeOption) = repository.setTheme(option)
    fun setAutoOrderCorrection(enabled: Boolean) = repository.setAutoOrderCorrection(enabled)
    fun setTypingStyle(style: TypingStyle) = repository.setTypingStyle(style)
    fun setSecondaryKeyGesture(gesture: SecondaryKeyGesture) = repository.setSecondaryKeyGesture(gesture)
    fun setShowSuggestions(enabled: Boolean) = repository.setShowSuggestions(enabled)
    fun setShowNumberRow(enabled: Boolean) = repository.setShowNumberRow(enabled)
    fun setShowHintLabels(enabled: Boolean) = repository.setShowHintLabels(enabled)
    fun setHapticFeedback(enabled: Boolean) = repository.setHapticFeedback(enabled)
    fun setHapticStrength(strength: HapticStrength) = repository.setHapticStrength(strength)
    fun setKeyHeight(option: KeyHeightOption) = repository.setKeyHeight(option)
    fun setKeyFontSize(option: KeyFontSizeOption) = repository.setKeyFontSize(option)
    fun setDefaultLanguage(language: KeyboardLanguage) {
        repository.setDefaultLanguage(language)
        val nextMode = if (language == KeyboardLanguage.MYANMAR) {
            KeyboardMode.MYANMAR_BASE
        } else {
            KeyboardMode.ENGLISH_LOWER
        }
        onModeChange(nextMode, false)
    }
    fun setSplitOnWideScreens(enabled: Boolean) = repository.setSplitOnWideScreens(enabled)
    fun setCustomMyanmarOrder(order: List<Int>) = repository.setCustomMyanmarOrder(order)
    fun resetCustomMyanmarOrder() = repository.resetCustomMyanmarOrder()
    fun setClipboardHistoryEnabled(enabled: Boolean) = repository.setClipboardHistoryEnabled(enabled)
    fun setLocalWordMemoryEnabled(enabled: Boolean) {
        repository.setLocalWordMemoryEnabled(enabled)
        refreshStudioSuggestions()
    }

    fun syncSystemClipboard() {
        if (!settings.value.clipboardHistoryEnabled) return
        val currentClip = SystemClipboardBridge.readCurrentPlainText(getApplication())
        if (!currentClip.isNullOrBlank()) {
            repository.captureClipboardText(currentClip)
        }
    }

    fun captureClipboardText(text: String, pinned: Boolean = false) {
        repository.captureClipboardText(text, pinned = pinned, respectToggle = !pinned)
    }

    fun togglePinClipboardItem(id: String) = repository.togglePinClipboardItem(id)
    fun deleteClipboardItem(id: String) = repository.deleteClipboardItem(id)
    fun clearUnpinnedClipboard() = repository.clearUnpinnedClipboard()
    fun clearAllClipboard() = repository.clearAllClipboard()

    fun addCustomLearnedWord(word: String): Boolean {
        val beforeCount = repository.learnedWords.value.size
        val existed = repository.learnedWords.value.any { it.word == word.trim() }
        repository.recordLearnedWord(word, respectToggle = false)
        refreshStudioSuggestions()
        return existed || repository.learnedWords.value.size > beforeCount
    }

    fun deleteLearnedWord(word: String) {
        repository.deleteLearnedWord(word)
        refreshStudioSuggestions()
    }

    fun clearLearnedWords() {
        repository.clearLearnedWords()
        refreshStudioSuggestions()
    }

    private fun activeLearnedWords(): List<LearnedWord> =
        if (repository.settings.value.localWordMemoryEnabled) repository.learnedWords.value else emptyList()

    private fun refreshStudioSuggestions() {
        _studioState.update { state ->
            val before = textBeforeCursor(state.textValue)
            state.copy(
                suggestions = OfflineWordSuggester.suggest(before, state.keyboardMode.isMyanmar, activeLearnedWords())
            )
        }
    }

    private fun textBeforeCursor(value: TextFieldValue): String {
        val pos = value.selection.start.coerceIn(0, value.text.length)
        return value.text.substring(0, pos)
    }
}
