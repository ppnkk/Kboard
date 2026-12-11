package com.example.ui.keyboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material.icons.filled.ViewStream
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.ClipboardItem
import com.example.data.KeyFontSizeOption
import com.example.data.KeyboardSettings
import com.example.data.SecondaryKeyGesture
import com.example.keyboard.EmojiCatalog
import com.example.keyboard.HapticFeedbackService
import com.example.keyboard.KeyActionType
import com.example.keyboard.KeyHapticStyle
import com.example.keyboard.KeySpec
import com.example.keyboard.KeyboardMode
import com.example.keyboard.MyanmarLayouts
import com.example.ui.theme.KeyboardPalette
import com.example.ui.theme.MyanmarFontFamily
import com.example.ui.theme.PlusJakartaFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

enum class KeyboardEnterAction {
    RETURN,
    DONE,
    SEARCH,
    SEND,
    GO
}

private enum class ActiveUtilityPanel {
    NONE,
    EMOJI,
    CLIPBOARD
}

@Immutable
private data class KeyboardMetrics(
    val isNarrowPhone: Boolean,
    val isWideDevice: Boolean,
    val useSplitLayout: Boolean,
    val effectiveBoardWidth: Dp,
    val horizontalOuterPadding: Dp,
    val keyHorizontalGap: Dp,
    val rowVerticalGap: Dp,
    val splitCenterGap: Dp,
    val maxBoardWidth: Dp,
    val keyCornerRadius: Dp,
    val showHints: Boolean
)

@Immutable
private data class ActiveKeyPreview(
    val seq: Long,
    val token: String,
    val label: String,
    val centerX: Float,
    val keyTopY: Float,
    val isMyanmar: Boolean
)

/**
 * Lightweight mutable bounds cache updated during layout without causing recompositions.
 */
private class LayoutBoundsHolder {
    var positionInRoot: Offset = Offset.Zero
    var widthPx: Int = 0
    var heightPx: Int = 0
}

@Composable
fun MyanmarKeyboardView(
    mode: KeyboardMode,
    shiftLocked: Boolean,
    settings: KeyboardSettings,
    suggestions: List<String>,
    recentEmojis: List<String> = EmojiCatalog.defaultRecents,
    clipboardItems: List<ClipboardItem> = emptyList(),
    enterAction: KeyboardEnterAction = KeyboardEnterAction.RETURN,
    applyNavigationBarPadding: Boolean = false,
    isSystemDark: Boolean = isSystemInDarkTheme(),
    isCompactHeight: Boolean = false,
    onModeChange: (KeyboardMode, Boolean) -> Unit,
    onCommitText: (String) -> Unit,
    onPasteClipboardItem: (String) -> Unit = onCommitText,
    onTogglePinClipboardItem: (String) -> Unit = {},
    onDeleteClipboardItem: (String) -> Unit = {},
    onClearUnpinnedClipboard: () -> Unit = {},
    onSyncClipboard: () -> Unit = {},
    onEnableClipboardHistory: () -> Unit = {},
    onReplaceLastCommit: (String) -> Unit = onCommitText,
    onEmojiPicked: (String) -> Unit = {},
    onMoveCursor: (Int) -> Unit = {},
    onBackspace: () -> Unit,
    onEnter: () -> Unit,
    onSuggestionClick: (String) -> Unit,
    onOpenSettings: (() -> Unit)? = null,
    onToggleSplitWide: ((Boolean) -> Unit)? = null,
    onLanguageSwitchLongPress: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = settings.theme.resolvePalette(isSystemDark)
    val context = LocalContext.current
    val view = LocalView.current
    val hapticService = remember(context) { HapticFeedbackService.getInstance(context) }

    // Single lightweight in-window key preview (zero WindowManager Popup windows!)
    var activePreview by remember { mutableStateOf<ActiveKeyPreview?>(null) }
    var previewSeq by remember { mutableLongStateOf(0L) }
    var doubleTapResetSeq by remember { mutableLongStateOf(0L) }
    var activePanel by remember { mutableStateOf(ActiveUtilityPanel.NONE) }
    val rootBounds = remember { LayoutBoundsHolder() }

    // Always cancel any active motor pulse and preview when the keyboard leaves composition or changes mode
    DisposableEffect(hapticService) {
        onDispose {
            activePreview = null
            hapticService.cancel()
        }
    }

    LaunchedEffect(mode) {
        activePreview = null
        activePanel = ActiveUtilityPanel.NONE
    }

    // Safety net: never allow a floating key preview to remain stuck indefinitely
    LaunchedEffect(activePreview?.seq) {
        val current = activePreview ?: return@LaunchedEffect
        delay(1200L)
        if (activePreview?.seq == current.seq) {
            activePreview = null
        }
    }

    val currentSettings by rememberUpdatedState(settings)
    val currentView by rememberUpdatedState(view)

    val triggerHaptic = remember(hapticService) {
        { style: KeyHapticStyle ->
            hapticService.trigger(
                style = style,
                enabled = currentSettings.hapticFeedback,
                strength = currentSettings.hapticStrength,
                fallbackView = currentView
            )
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.boardBackground)
            .then(if (applyNavigationBarPadding) Modifier.navigationBarsPadding() else Modifier)
            .padding(bottom = if (isCompactHeight) 3.dp else 6.dp)
            .onGloballyPositioned { coords ->
                rootBounds.positionInRoot = coords.positionInRoot()
                rootBounds.widthPx = coords.size.width
                rootBounds.heightPx = coords.size.height
            }
            .testTag("myanmar_keyboard_root")
    ) {
        val metrics = remember(maxWidth, isCompactHeight, settings.splitOnWideScreens, settings.showHintLabels) {
            val isNarrow = maxWidth < 350.dp
            val isWide = maxWidth >= 600.dp
            val useSplit = isWide && settings.splitOnWideScreens
            val maxBoard = if (useSplit) 1040.dp else 780.dp
            val effectiveBoard = if (maxWidth < maxBoard) maxWidth else maxBoard
            KeyboardMetrics(
                isNarrowPhone = isNarrow,
                isWideDevice = isWide,
                useSplitLayout = useSplit,
                effectiveBoardWidth = effectiveBoard,
                horizontalOuterPadding = when {
                    useSplit -> 14.dp
                    isWide -> 16.dp
                    isNarrow -> 4.dp
                    else -> 5.dp
                },
                keyHorizontalGap = when {
                    isWide -> 7.dp
                    isNarrow -> 3.5.dp
                    else -> 4.5.dp
                },
                rowVerticalGap = if (isCompactHeight) 5.dp else 7.dp,
                splitCenterGap = (maxWidth * 0.14f).coerceIn(56.dp, 136.dp),
                maxBoardWidth = maxBoard,
                keyCornerRadius = if (isWide) 6.dp else 5.dp,
                showHints = settings.showHintLabels && maxWidth >= 300.dp
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = metrics.maxBoardWidth)
                .align(Alignment.Center)
        ) {
            val showTopStrip = settings.showSuggestions

            if (activePanel != ActiveUtilityPanel.NONE) {
                val baseRow = resolveRowHeight(
                    isNumberStripRow = false,
                    isCompactHeight = isCompactHeight,
                    isWideDevice = metrics.isWideDevice,
                    baseRowHeight = settings.keyHeight.rowHeight
                )
                val numRowExtra = if (settings.showNumberRow && !mode.isSymbols) {
                    resolveRowHeight(
                        isNumberStripRow = true,
                        isCompactHeight = isCompactHeight,
                        isWideDevice = metrics.isWideDevice,
                        baseRowHeight = settings.keyHeight.rowHeight
                    ) + metrics.rowVerticalGap
                } else {
                    0.dp
                }
                val topStripHeight = if (showTopStrip) {
                    if (isCompactHeight) 36.dp else 44.dp
                } else {
                    if (isCompactHeight) 3.dp else 6.dp
                }
                val utilityPanelHeight = (topStripHeight + (baseRow * 4) + (metrics.rowVerticalGap * 3) + numRowExtra + 8.dp)
                    .coerceIn(190.dp, 360.dp)

                when (activePanel) {
                    ActiveUtilityPanel.EMOJI -> EmojiPickerPanel(
                        recentEmojis = recentEmojis,
                        isMyanmarMode = mode.isMyanmar,
                        totalHeight = utilityPanelHeight,
                        isWideDevice = metrics.isWideDevice,
                        isCompactHeight = isCompactHeight,
                        palette = palette,
                        triggerHaptic = triggerHaptic,
                        onSelectEmoji = { emoji ->
                            onCommitText(emoji)
                            onEmojiPicked(emoji)
                        },
                        onSpaceTap = { onCommitText(" ") },
                        onMoveCursor = onMoveCursor,
                        onBackspace = onBackspace,
                        onCloseEmoji = { activePanel = ActiveUtilityPanel.NONE },
                        onOpenClipboard = { activePanel = ActiveUtilityPanel.CLIPBOARD }
                    )

                    ActiveUtilityPanel.CLIPBOARD -> ClipboardPanel(
                        clipboardItems = clipboardItems,
                        clipboardEnabled = settings.clipboardHistoryEnabled,
                        isMyanmarMode = mode.isMyanmar,
                        totalHeight = utilityPanelHeight,
                        isWideDevice = metrics.isWideDevice,
                        isCompactHeight = isCompactHeight,
                        palette = palette,
                        triggerHaptic = triggerHaptic,
                        onPasteItem = { text ->
                            doubleTapResetSeq += 1L
                            onPasteClipboardItem(text)
                        },
                        onTogglePin = onTogglePinClipboardItem,
                        onDeleteItem = onDeleteClipboardItem,
                        onClearUnpinned = onClearUnpinnedClipboard,
                        onSyncClipboard = onSyncClipboard,
                        onEnableClipboard = onEnableClipboardHistory,
                        onSwitchToEmoji = { activePanel = ActiveUtilityPanel.EMOJI },
                        onSpaceTap = { onCommitText(" ") },
                        onMoveCursor = onMoveCursor,
                        onBackspace = onBackspace,
                        onCloseClipboard = { activePanel = ActiveUtilityPanel.NONE }
                    )

                    ActiveUtilityPanel.NONE -> Unit
                }
            } else {
                if (showTopStrip) {
                    TopKeyboardStrip(
                        suggestions = suggestions,
                        isMyanmar = mode.isMyanmar,
                        isWideDevice = metrics.isWideDevice,
                        isSplitEnabled = settings.splitOnWideScreens,
                        isCompactHeight = isCompactHeight,
                        palette = palette,
                        onSuggestionClick = { word ->
                            doubleTapResetSeq += 1L
                            triggerHaptic(KeyHapticStyle.KEY_TAP)
                            onSuggestionClick(word)
                        },
                        onToggleLanguage = {
                            doubleTapResetSeq += 1L
                            activePreview = null
                            triggerHaptic(KeyHapticStyle.MODIFIER_TAP)
                            val next = if (mode.isMyanmar) {
                                KeyboardMode.ENGLISH_LOWER
                            } else {
                                KeyboardMode.MYANMAR_BASE
                            }
                            onModeChange(next, false)
                        },
                        onOpenClipboard = {
                            doubleTapResetSeq += 1L
                            activePreview = null
                            triggerHaptic(KeyHapticStyle.MODIFIER_TAP)
                            activePanel = ActiveUtilityPanel.CLIPBOARD
                        },
                        onToggleSplit = onToggleSplitWide?.let { toggle ->
                            {
                                triggerHaptic(KeyHapticStyle.MODIFIER_TAP)
                                toggle(!settings.splitOnWideScreens)
                            }
                        }
                    )
                } else {
                    Spacer(modifier = Modifier.height(if (isCompactHeight) 3.dp else 6.dp))
                }

                // Isolated from suggestions so typing does NOT recompose the 44 keycaps!
                KeyRowsGrid(
                    mode = mode,
                    shiftLocked = shiftLocked,
                    showNumberRow = settings.showNumberRow,
                    customMyanmarOrder = settings.customMyanmarOrder,
                    secondaryKeyGesture = settings.secondaryKeyGesture,
                    doubleTapResetSeq = doubleTapResetSeq,
                    baseRowHeight = settings.keyHeight.rowHeight,
                    keyFontSize = settings.keyFontSize,
                    enterAction = enterAction,
                    palette = palette,
                    metrics = metrics,
                    isCompactHeight = isCompactHeight,
                    rootBounds = rootBounds,
                    triggerHaptic = triggerHaptic,
                    onModeChange = onModeChange,
                    onOpenEmoji = {
                        doubleTapResetSeq += 1L
                        activePreview = null
                        activePanel = ActiveUtilityPanel.EMOJI
                    },
                    onOpenClipboard = {
                        doubleTapResetSeq += 1L
                        activePreview = null
                        activePanel = ActiveUtilityPanel.CLIPBOARD
                    },
                    onOpenSettings = onOpenSettings?.let { open ->
                        {
                            doubleTapResetSeq += 1L
                            activePreview = null
                            open()
                        }
                    },
                    onMoveCursor = { delta ->
                        doubleTapResetSeq += 1L
                        onMoveCursor(delta)
                    },
                    onCommitText = onCommitText,
                    onReplaceLastCommit = onReplaceLastCommit,
                    onBackspace = onBackspace,
                    onEnter = onEnter,
                    onLanguageSwitchLongPress = onLanguageSwitchLongPress,
                    onShowPreview = { token, label, centerX, keyTopY ->
                        previewSeq += 1L
                        activePreview = ActiveKeyPreview(
                            seq = previewSeq,
                            token = token,
                            label = label,
                            centerX = centerX,
                            keyTopY = keyTopY,
                            isMyanmar = mode.isMyanmar
                        )
                    },
                    onClearPreview = { token ->
                        if (activePreview?.token == token) {
                            activePreview = null
                        }
                    }
                )
            }
        }

        // Single in-window floating key preview overlay (zero WindowManager IPC, instant 120Hz)
        if (activePanel == ActiveUtilityPanel.NONE) {
            activePreview?.let { preview ->
                ActiveKeyPreviewOverlay(
                    preview = preview,
                    boardWidthPx = rootBounds.widthPx,
                    palette = palette
                )
            }
        }
    }
}

@Composable
private fun ActiveKeyPreviewOverlay(
    preview: ActiveKeyPreview,
    boardWidthPx: Int,
    palette: KeyboardPalette
) {
    val density = LocalDensity.current
    val isMultiChar = preview.label.length > 2
    val previewWidth = if (isMultiChar) 78.dp else 56.dp
    val previewHeight = 62.dp
    val previewWidthPx = with(density) { previewWidth.roundToPx() }
    val previewHeightPx = with(density) { previewHeight.roundToPx() }
    val verticalGapPx = with(density) { 8.dp.roundToPx() }
    val edgeMarginPx = with(density) { 4.dp.roundToPx() }

    val maxLeftPx = (boardWidthPx - previewWidthPx - edgeMarginPx).coerceAtLeast(edgeMarginPx)
    val offsetX = (preview.centerX - previewWidthPx / 2f)
        .roundToInt()
        .coerceIn(edgeMarginPx, maxLeftPx)
    val offsetY = (preview.keyTopY - previewHeightPx - verticalGapPx)
        .roundToInt()
        .coerceAtLeast(2)

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = palette.popupBackground,
        shadowElevation = 6.dp,
        modifier = Modifier
            .zIndex(10f)
            .offset { IntOffset(offsetX, offsetY) }
            .size(width = previewWidth, height = previewHeight)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = preview.label,
                color = palette.popupText,
                style = TextStyle(
                    fontFamily = if (preview.isMyanmar) MyanmarFontFamily else PlusJakartaFontFamily,
                    fontSize = if (isMultiChar) 22.sp else 32.sp,
                    fontWeight = FontWeight.SemiBold,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                softWrap = false,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun KeyRowsGrid(
    mode: KeyboardMode,
    shiftLocked: Boolean,
    showNumberRow: Boolean,
    customMyanmarOrder: List<Int>,
    secondaryKeyGesture: SecondaryKeyGesture,
    doubleTapResetSeq: Long,
    baseRowHeight: Dp,
    keyFontSize: KeyFontSizeOption,
    enterAction: KeyboardEnterAction,
    palette: KeyboardPalette,
    metrics: KeyboardMetrics,
    isCompactHeight: Boolean,
    rootBounds: LayoutBoundsHolder,
    triggerHaptic: (KeyHapticStyle) -> Unit,
    onModeChange: (KeyboardMode, Boolean) -> Unit,
    onOpenEmoji: () -> Unit,
    onOpenClipboard: () -> Unit,
    onOpenSettings: (() -> Unit)?,
    onMoveCursor: (Int) -> Unit,
    onCommitText: (String) -> Unit,
    onReplaceLastCommit: (String) -> Unit,
    onBackspace: () -> Unit,
    onEnter: () -> Unit,
    onLanguageSwitchLongPress: (() -> Unit)?,
    onShowPreview: (token: String, label: String, centerX: Float, keyTopY: Float) -> Unit,
    onClearPreview: (token: String) -> Unit
) {
    val rows = remember(mode, showNumberRow, customMyanmarOrder) {
        MyanmarLayouts.rowsFor(mode, showNumberRow, customMyanmarOrder)
    }
    var lastShiftTapMs by remember { mutableLongStateOf(0L) }
    var lastCharTapToken by remember(mode, doubleTapResetSeq) { mutableStateOf<String?>(null) }
    var lastCharTapMs by remember(mode, doubleTapResetSeq) { mutableLongStateOf(0L) }

    // ONE shared TextMeasurer for the entire keyboard (instead of 44 nested SubcomposeLayouts!)
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current

    val fittedStyles = remember(
        rows,
        mode,
        showNumberRow,
        customMyanmarOrder,
        baseRowHeight,
        keyFontSize,
        metrics,
        isCompactHeight,
        density.density,
        density.fontScale
    ) {
        computeRowFittedStyles(
            rows = rows,
            mode = mode,
            showNumberRow = showNumberRow,
            baseRowHeight = baseRowHeight,
            keyFontSize = keyFontSize,
            metrics = metrics,
            isCompactHeight = isCompactHeight,
            textMeasurer = textMeasurer,
            density = density
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = metrics.horizontalOuterPadding, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(metrics.rowVerticalGap)
    ) {
        rows.forEachIndexed { rowIndex, rowKeys ->
            val isNumberStripRow = showNumberRow && !mode.isSymbols && rowIndex == 0
            val isDenseRow = rowKeys.size >= 11
            val rowHeight = resolveRowHeight(
                isNumberStripRow = isNumberStripRow,
                isCompactHeight = isCompactHeight,
                isWideDevice = metrics.isWideDevice,
                baseRowHeight = baseRowHeight
            )
            val horizontalInset = resolveRowHorizontalInset(
                metrics = metrics,
                mode = mode,
                showNumberRow = showNumberRow,
                rowIndex = rowIndex
            )

            val rowEntries = remember(rowKeys, metrics.useSplitLayout) {
                if (metrics.useSplitLayout) buildSplitRowEntries(rowKeys)
                else rowKeys.map { RowItem.Key(it) }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(rowHeight)
                    .padding(horizontal = horizontalInset),
                horizontalArrangement = Arrangement.spacedBy(metrics.keyHorizontalGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                rowEntries.forEachIndexed { itemIndex, item ->
                    when (item) {
                        RowItem.CenterGap -> {
                            Spacer(modifier = Modifier.width(metrics.splitCenterGap))
                        }

                        is RowItem.Key -> {
                            val keySpec = item.spec
                            val keyToken = "${mode.name}_${rowIndex}_${itemIndex}_${keySpec.label}"
                            val tapStyle = if (keySpec.actionType == KeyActionType.CHARACTER) {
                                KeyHapticStyle.KEY_TAP
                            } else {
                                KeyHapticStyle.MODIFIER_TAP
                            }
                            val fittedTextStyle = fittedStyles[rowIndex]?.get(keySpec.label)

                            KeyCap(
                                keyToken = keyToken,
                                keySpec = keySpec,
                                mode = mode,
                                shiftLocked = shiftLocked,
                                showHint = metrics.showHints,
                                allowCharLongPress = secondaryKeyGesture.allowsLongPress,
                                enterAction = enterAction,
                                palette = palette,
                                isCompactRow = isNumberStripRow,
                                isDenseRow = isDenseRow,
                                isNarrowPhone = metrics.isNarrowPhone,
                                isWideDevice = metrics.isWideDevice,
                                cornerRadius = if (isNumberStripRow) 4.dp else metrics.keyCornerRadius,
                                keyFontSize = keyFontSize,
                                fittedCharStyle = fittedTextStyle,
                                rootBounds = rootBounds,
                                onShowPreview = onShowPreview,
                                onClearPreview = onClearPreview,
                                onPressHaptic = { triggerHaptic(tapStyle) },
                                onLongPressHaptic = { triggerHaptic(KeyHapticStyle.LONG_PRESS) },
                                onDeleteRepeatHaptic = { triggerHaptic(KeyHapticStyle.DELETE_REPEAT) },
                                onSpaceMoveCursor = { delta ->
                                    lastCharTapToken = null
                                    lastCharTapMs = 0L
                                    triggerHaptic(KeyHapticStyle.DELETE_REPEAT)
                                    onMoveCursor(delta)
                                },
                                onKeyTap = {
                                    val altOutput = keySpec.longPressOutput
                                    val canDoubleTap = keySpec.actionType == KeyActionType.CHARACTER &&
                                        secondaryKeyGesture.allowsDoubleTap &&
                                        altOutput != null &&
                                        (mode.isMyanmar || keySpec.output == "." || keySpec.output == ",")
                                    val now = System.currentTimeMillis()
                                    if (canDoubleTap &&
                                        lastCharTapToken == keyToken &&
                                        (now - lastCharTapMs) <= DOUBLE_TAP_WINDOW_MS
                                    ) {
                                        lastCharTapToken = null
                                        lastCharTapMs = 0L
                                        triggerHaptic(KeyHapticStyle.LONG_PRESS)
                                        onReplaceLastCommit(altOutput)
                                        if (mode.isShifted && !shiftLocked) {
                                            val unshifted = if (mode == KeyboardMode.MYANMAR_SHIFT) {
                                                KeyboardMode.MYANMAR_BASE
                                            } else {
                                                KeyboardMode.ENGLISH_LOWER
                                            }
                                            onModeChange(unshifted, false)
                                        }
                                    } else {
                                        if (canDoubleTap) {
                                            lastCharTapToken = keyToken
                                            lastCharTapMs = now
                                        } else {
                                            lastCharTapToken = null
                                            lastCharTapMs = 0L
                                        }
                                        handleKeyTap(
                                            keySpec = keySpec,
                                            mode = mode,
                                            shiftLocked = shiftLocked,
                                            lastShiftTapMs = lastShiftTapMs,
                                            onUpdateShiftTapMs = { lastShiftTapMs = it },
                                            onModeChange = onModeChange,
                                            onOpenEmoji = onOpenEmoji,
                                            onOpenSettings = onOpenSettings,
                                            onCommitText = onCommitText,
                                            onBackspace = onBackspace,
                                            onEnter = onEnter
                                        )
                                    }
                                },
                                onKeyLongPress = {
                                    lastCharTapToken = null
                                    lastCharTapMs = 0L
                                    when (keySpec.actionType) {
                                        KeyActionType.CHARACTER -> {
                                            val alt = keySpec.longPressOutput ?: keySpec.output
                                            onCommitText(alt)
                                            if (mode.isShifted && !shiftLocked) {
                                                val unshifted = if (mode == KeyboardMode.MYANMAR_SHIFT) {
                                                    KeyboardMode.MYANMAR_BASE
                                                } else {
                                                    KeyboardMode.ENGLISH_LOWER
                                                }
                                                onModeChange(unshifted, false)
                                            }
                                        }

                                        KeyActionType.SWITCH_LANGUAGE -> {
                                            onLanguageSwitchLongPress?.invoke()
                                        }

                                        KeyActionType.EMOJI -> {
                                            onOpenClipboard()
                                        }

                                        else -> Unit
                                    }
                                },
                                onBackspaceRepeat = {
                                    lastCharTapToken = null
                                    lastCharTapMs = 0L
                                    onBackspace()
                                },
                                modifier = Modifier
                                    .weight(keySpec.weight)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun resolveRowHeight(
    isNumberStripRow: Boolean,
    isCompactHeight: Boolean,
    isWideDevice: Boolean,
    baseRowHeight: Dp
): Dp = when {
    isNumberStripRow -> if (isCompactHeight) 28.dp else 32.dp
    isCompactHeight -> (baseRowHeight - 6.dp).coerceAtLeast(30.dp)
    isWideDevice -> (baseRowHeight + 8.dp).coerceAtMost(54.dp)
    else -> baseRowHeight
}

private fun resolveRowHorizontalInset(
    metrics: KeyboardMetrics,
    mode: KeyboardMode,
    showNumberRow: Boolean,
    rowIndex: Int
): Dp = if (!metrics.useSplitLayout &&
    !mode.isMyanmar &&
    !mode.isSymbols &&
    ((showNumberRow && rowIndex == 2) || (!showNumberRow && rowIndex == 1))
) {
    if (metrics.isWideDevice) 24.dp else 14.dp
} else {
    0.dp
}

/**
 * Pre-computes boundary-safe TextStyles for every character key once per layout/screen change
 * using a single shared TextMeasurer — zero SubcomposeLayouts, zero per-tap measurement overhead,
 * and guaranteed margin inside every keycap boundary across all screen sizes and font scales.
 */
private fun computeRowFittedStyles(
    rows: List<List<KeySpec>>,
    mode: KeyboardMode,
    showNumberRow: Boolean,
    baseRowHeight: Dp,
    keyFontSize: KeyFontSizeOption,
    metrics: KeyboardMetrics,
    isCompactHeight: Boolean,
    textMeasurer: TextMeasurer,
    density: androidx.compose.ui.unit.Density
): Map<Int, Map<String, TextStyle>> {
    val fontFamily: FontFamily = if (mode.isMyanmar) MyanmarFontFamily else PlusJakartaFontFamily
    val platformStyle = PlatformTextStyle(includeFontPadding = false)
    // Actual visible glyph ink height ratio relative to fontSize (Noto Sans Myanmar's raw
    // font-box ascent+descent is ~2.1x fontSize for 3-story stacks, which would otherwise
    // crush single keycap glyphs down to ~11sp inside square 38dp keys).
    val visibleInkHeightRatio = if (mode.isMyanmar) 1.28f else 1.12f

    // Strict horizontal clearance inside the 0.75.dp keycap border so glyphs never touch borders
    val horizontalKeyPad = when {
        metrics.isWideDevice -> 4.dp
        metrics.isNarrowPhone -> 2.dp
        else -> 2.5.dp
    }

    val result = HashMap<Int, Map<String, TextStyle>>(rows.size)

    rows.forEachIndexed { rowIndex, rowKeys ->
        val isNumberStripRow = showNumberRow && !mode.isSymbols && rowIndex == 0
        val isDenseRow = rowKeys.size >= 11
        val rowHeight = resolveRowHeight(
            isNumberStripRow = isNumberStripRow,
            isCompactHeight = isCompactHeight,
            isWideDevice = metrics.isWideDevice,
            baseRowHeight = baseRowHeight
        )
        val rowHorizontalInset = resolveRowHorizontalInset(
            metrics = metrics,
            mode = mode,
            showNumberRow = showNumberRow,
            rowIndex = rowIndex
        )

        val entries = if (metrics.useSplitLayout) buildSplitRowEntries(rowKeys) else rowKeys.map { RowItem.Key(it) }
        val totalWeight = entries.sumOf { item ->
            if (item is RowItem.Key) item.spec.weight.toDouble() else 0.0
        }.toFloat().coerceAtLeast(1f)
        val gapCount = (entries.size - 1).coerceAtLeast(0)
        val splitGapUsed = if (metrics.useSplitLayout) metrics.splitCenterGap else 0.dp

        val usableRowWidthDp = (
            metrics.effectiveBoardWidth -
                (metrics.horizontalOuterPadding * 2) -
                (rowHorizontalInset * 2) -
                (metrics.keyHorizontalGap * gapCount) -
                splitGapUsed
            ).coerceAtLeast(120.dp)

        val targetSp = when {
            isNumberStripRow && mode.isMyanmar -> when {
                metrics.isWideDevice -> 22f
                metrics.isNarrowPhone -> 18.5f
                else -> 20.5f
            }
            isNumberStripRow -> when {
                metrics.isWideDevice -> 23f
                metrics.isNarrowPhone -> 19.5f
                else -> 21.5f
            }
            mode.isMyanmar && metrics.isWideDevice -> if (isDenseRow) 26f else 27f
            mode.isMyanmar && metrics.isNarrowPhone -> if (isDenseRow) 21.5f else 22.5f
            mode.isMyanmar && isDenseRow -> 23.5f
            mode.isMyanmar -> 24.5f
            metrics.isWideDevice -> 28f
            metrics.isNarrowPhone -> 23f
            else -> 25f
        }

        val rowMap = HashMap<String, TextStyle>(rowKeys.size)
        for (spec in rowKeys) {
            if (spec.actionType != KeyActionType.CHARACTER) continue
            if (rowMap.containsKey(spec.label)) continue

            val keyWidthDp = usableRowWidthDp * (spec.weight / totalWeight)
            val safeWidthPx = with(density) {
                (keyWidthDp - horizontalKeyPad * 2).coerceAtLeast(10.dp).roundToPx()
            }
            // Reserve 3.dp top and 3.dp bottom so glyphs stay clearly inside the 0.75.dp border
            val safeInkHeightPx = with(density) {
                (rowHeight - 6.dp).coerceAtLeast(14.dp).toPx()
            }

            fun styleFor(spValue: Float): TextStyle = TextStyle(
                fontFamily = fontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = spValue.sp,
                platformStyle = platformStyle
            )

            val minSp = 10f
            val maxSpForHeight = with(density) {
                val oneSpPx = 1f.sp.toPx().coerceAtLeast(0.5f)
                (safeInkHeightPx / (oneSpPx * visibleInkHeightRatio)).coerceAtLeast(minSp)
            }
            val maxAllowedSp = minOf(targetSp * 1.06f, maxSpForHeight)
            var candidateSp = (maxAllowedSp * keyFontSize.charScale).coerceAtLeast(minSp)
            var style = styleFor(candidateSp)
            var layout = textMeasurer.measure(
                text = spec.label,
                style = style,
                softWrap = false,
                maxLines = 1
            )

            if (layout.size.width > safeWidthPx) {
                val widthRatio = safeWidthPx.toFloat() / layout.size.width.coerceAtLeast(1).toFloat()
                candidateSp = (candidateSp * widthRatio * 0.95f).coerceIn(minSp, candidateSp)
                style = styleFor(candidateSp)
                layout = textMeasurer.measure(
                    text = spec.label,
                    style = style,
                    softWrap = false,
                    maxLines = 1
                )

                var guard = 0
                while (layout.size.width > safeWidthPx && candidateSp > minSp && guard < 10) {
                    candidateSp = (candidateSp - 0.5f).coerceAtLeast(minSp)
                    style = styleFor(candidateSp)
                    layout = textMeasurer.measure(
                        text = spec.label,
                        style = style,
                        softWrap = false,
                        maxLines = 1
                    )
                    guard++
                }
            }
            rowMap[spec.label] = style
        }
        result[rowIndex] = rowMap
    }

    return result
}

private sealed interface RowItem {
    data class Key(val spec: KeySpec) : RowItem
    data object CenterGap : RowItem
}

/**
 * Splits a keyboard row cleanly into ergonomic left and right halves for tablets & unfolded foldables.
 * If the row contains a wide Spacebar, it splits into balanced Left and Right thumb spacebars.
 */
private fun buildSplitRowEntries(rowKeys: List<KeySpec>): List<RowItem> {
    val spaceIndex = rowKeys.indexOfFirst { it.actionType == KeyActionType.SPACE }
    if (spaceIndex >= 0) {
        val spaceKey = rowKeys[spaceIndex]
        val halfWeight = (spaceKey.weight / 2f).coerceAtLeast(1.8f)
        val leftSpace = spaceKey.copy(weight = halfWeight)
        val rightSpace = spaceKey.copy(weight = halfWeight)
        return buildList {
            for (i in 0 until spaceIndex) add(RowItem.Key(rowKeys[i]))
            add(RowItem.Key(leftSpace))
            add(RowItem.CenterGap)
            add(RowItem.Key(rightSpace))
            for (i in (spaceIndex + 1) until rowKeys.size) add(RowItem.Key(rowKeys[i]))
        }
    }

    val splitIndex = (rowKeys.size + 1) / 2
    return buildList {
        for (i in 0 until splitIndex) add(RowItem.Key(rowKeys[i]))
        add(RowItem.CenterGap)
        for (i in splitIndex until rowKeys.size) add(RowItem.Key(rowKeys[i]))
    }
}

private fun handleKeyTap(
    keySpec: KeySpec,
    mode: KeyboardMode,
    shiftLocked: Boolean,
    lastShiftTapMs: Long,
    onUpdateShiftTapMs: (Long) -> Unit,
    onModeChange: (KeyboardMode, Boolean) -> Unit,
    onOpenEmoji: () -> Unit,
    onOpenSettings: (() -> Unit)?,
    onCommitText: (String) -> Unit,
    onBackspace: () -> Unit,
    onEnter: () -> Unit
) {
    when (keySpec.actionType) {
        KeyActionType.CHARACTER -> {
            onCommitText(keySpec.output)
            if (mode.isShifted && !shiftLocked) {
                val baseMode = if (mode == KeyboardMode.MYANMAR_SHIFT) {
                    KeyboardMode.MYANMAR_BASE
                } else {
                    KeyboardMode.ENGLISH_LOWER
                }
                onModeChange(baseMode, false)
            }
        }

        KeyActionType.SPACE -> onCommitText(" ")
        KeyActionType.BACKSPACE -> onBackspace()
        KeyActionType.ENTER -> onEnter()
        KeyActionType.EMOJI -> onOpenEmoji()
        KeyActionType.SETTINGS -> onOpenSettings?.invoke()

        KeyActionType.SHIFT -> {
            val now = System.currentTimeMillis()
            when (mode) {
                KeyboardMode.MYANMAR_BASE -> {
                    onUpdateShiftTapMs(now)
                    onModeChange(KeyboardMode.MYANMAR_SHIFT, false)
                }

                KeyboardMode.MYANMAR_SHIFT -> {
                    if (!shiftLocked && (now - lastShiftTapMs) < 380L) {
                        onModeChange(KeyboardMode.MYANMAR_SHIFT, true)
                    } else {
                        onModeChange(KeyboardMode.MYANMAR_BASE, false)
                    }
                }

                KeyboardMode.ENGLISH_LOWER -> {
                    onUpdateShiftTapMs(now)
                    onModeChange(KeyboardMode.ENGLISH_UPPER, false)
                }

                KeyboardMode.ENGLISH_UPPER -> {
                    if (!shiftLocked && (now - lastShiftTapMs) < 380L) {
                        onModeChange(KeyboardMode.ENGLISH_UPPER, true)
                    } else {
                        onModeChange(KeyboardMode.ENGLISH_LOWER, false)
                    }
                }

                KeyboardMode.SYMBOLS_MYANMAR -> onModeChange(KeyboardMode.SYMBOLS_LATIN, false)
                KeyboardMode.SYMBOLS_LATIN -> onModeChange(KeyboardMode.SYMBOLS_MYANMAR, false)
            }
        }

        KeyActionType.MODE_SYMBOLS -> {
            val next = when (mode) {
                KeyboardMode.MYANMAR_BASE, KeyboardMode.MYANMAR_SHIFT -> KeyboardMode.SYMBOLS_MYANMAR
                KeyboardMode.ENGLISH_LOWER, KeyboardMode.ENGLISH_UPPER -> KeyboardMode.SYMBOLS_LATIN
                KeyboardMode.SYMBOLS_MYANMAR -> KeyboardMode.MYANMAR_BASE
                KeyboardMode.SYMBOLS_LATIN -> KeyboardMode.ENGLISH_LOWER
            }
            onModeChange(next, false)
        }

        KeyActionType.SWITCH_LANGUAGE -> {
            val next = if (mode.isMyanmar) {
                KeyboardMode.ENGLISH_LOWER
            } else {
                KeyboardMode.MYANMAR_BASE
            }
            onModeChange(next, false)
        }
    }
}

@Composable
private fun TopKeyboardStrip(
    suggestions: List<String>,
    isMyanmar: Boolean,
    isWideDevice: Boolean,
    isSplitEnabled: Boolean,
    isCompactHeight: Boolean,
    palette: KeyboardPalette,
    onSuggestionClick: (String) -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenClipboard: () -> Unit,
    onToggleSplit: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (isCompactHeight) 36.dp else 44.dp)
            .background(palette.suggestionBarBackground)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag("suggestion_strip"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            suggestions.forEachIndexed { idx, word ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.suggestionChipBackground,
                    border = BorderStroke(0.5.dp, palette.keyBorder.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSuggestionClick(word) }
                        .testTag("suggestion_chip_$idx")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = word,
                            color = palette.suggestionText,
                            style = TextStyle(
                                fontFamily = if (isMyanmar) MyanmarFontFamily else PlusJakartaFontFamily,
                                fontSize = if (isCompactHeight) 15.sp else 17.sp,
                                fontWeight = FontWeight.Medium,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(4.dp))

        val switchLangLabel = if (isMyanmar) "EN" else "မြန်"
        val switchLangCd = stringResource(R.string.cd_key_language)
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = palette.modifierKeyBackground,
            border = BorderStroke(0.5.dp, palette.keyBorder.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxHeight()
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onToggleLanguage)
                .semantics {
                    contentDescription = switchLangCd
                    role = Role.Button
                }
                .testTag("top_language_toggle_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Language,
                    contentDescription = null,
                    tint = palette.modifierKeyText,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = switchLangLabel,
                    color = palette.modifierKeyText,
                    style = TextStyle(
                        fontFamily = if (switchLangLabel == "မြန်") MyanmarFontFamily else PlusJakartaFontFamily,
                        fontSize = if (isCompactHeight) 11.5.sp else 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1
                )
            }
        }

        IconButton(
            onClick = onOpenClipboard,
            modifier = Modifier
                .size(36.dp)
                .testTag("open_clipboard_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.ContentPaste,
                contentDescription = stringResource(R.string.cd_key_clipboard),
                tint = palette.suggestionText.copy(alpha = 0.85f),
                modifier = Modifier.size(19.dp)
            )
        }

        if (isWideDevice && onToggleSplit != null) {
            IconButton(
                onClick = onToggleSplit,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("toggle_split_keyboard_button")
            ) {
                Icon(
                    imageVector = if (isSplitEnabled) Icons.Filled.ViewStream else Icons.Filled.ViewColumn,
                    contentDescription = stringResource(R.string.cd_toggle_split),
                    tint = palette.suggestionText,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun KeyCap(
    keyToken: String,
    keySpec: KeySpec,
    mode: KeyboardMode,
    shiftLocked: Boolean,
    showHint: Boolean,
    allowCharLongPress: Boolean,
    enterAction: KeyboardEnterAction,
    palette: KeyboardPalette,
    isCompactRow: Boolean,
    isDenseRow: Boolean,
    isNarrowPhone: Boolean,
    isWideDevice: Boolean,
    cornerRadius: Dp,
    keyFontSize: KeyFontSizeOption,
    fittedCharStyle: TextStyle?,
    rootBounds: LayoutBoundsHolder,
    onShowPreview: (token: String, label: String, centerX: Float, keyTopY: Float) -> Unit,
    onClearPreview: (token: String) -> Unit,
    onPressHaptic: () -> Unit,
    onLongPressHaptic: () -> Unit,
    onDeleteRepeatHaptic: () -> Unit,
    onSpaceMoveCursor: (Int) -> Unit,
    onKeyTap: () -> Unit,
    onKeyLongPress: () -> Unit,
    onBackspaceRepeat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var isPressed by remember { mutableStateOf(false) }
    var isSpaceCursorSwiping by remember { mutableStateOf(false) }
    val keyBounds = remember { LayoutBoundsHolder() }

    // Keep latest callbacks without restarting pointerInput or holding stale closures
    val latestShowPreview by rememberUpdatedState(onShowPreview)
    val latestClearPreview by rememberUpdatedState(onClearPreview)
    val latestPressHaptic by rememberUpdatedState(onPressHaptic)
    val latestLongPressHaptic by rememberUpdatedState(onLongPressHaptic)
    val latestDeleteRepeatHaptic by rememberUpdatedState(onDeleteRepeatHaptic)
    val latestSpaceMoveCursor by rememberUpdatedState(onSpaceMoveCursor)
    val latestKeyTap by rememberUpdatedState(onKeyTap)
    val latestKeyLongPress by rememberUpdatedState(onKeyLongPress)
    val latestBackspaceRepeat by rememberUpdatedState(onBackspaceRepeat)

    // Guarantee cleanup if this keycap leaves composition while pressed
    DisposableEffect(keyToken) {
        onDispose {
            isPressed = false
            isSpaceCursorSwiping = false
            latestClearPreview(keyToken)
        }
    }

    val isAction = keySpec.actionType == KeyActionType.ENTER
    val isModifier = keySpec.actionType != KeyActionType.CHARACTER &&
        keySpec.actionType != KeyActionType.SPACE &&
        keySpec.actionType != KeyActionType.ENTER
    val isShiftActive = keySpec.actionType == KeyActionType.SHIFT && mode.isShifted

    val bgColor = when {
        isAction -> if (isPressed) palette.actionKeyBackground.copy(alpha = 0.85f) else palette.actionKeyBackground
        isShiftActive -> palette.modifierKeyActiveBackground
        isPressed -> palette.keyPressedBackground
        isModifier -> palette.modifierKeyBackground
        else -> palette.keyBackground
    }

    val fgColor = when {
        isAction -> palette.actionKeyText
        isShiftActive -> palette.actionKeyText
        isModifier -> palette.modifierKeyText
        else -> palette.keyText
    }

    val a11yDescription = when (keySpec.actionType) {
        KeyActionType.SHIFT -> stringResource(R.string.cd_key_shift)
        KeyActionType.BACKSPACE -> stringResource(R.string.cd_key_backspace)
        KeyActionType.ENTER -> stringResource(R.string.cd_key_enter)
        KeyActionType.SPACE -> stringResource(R.string.cd_key_space)
        KeyActionType.SWITCH_LANGUAGE -> stringResource(R.string.cd_key_language)
        KeyActionType.MODE_SYMBOLS -> stringResource(R.string.cd_key_symbols)
        KeyActionType.EMOJI -> stringResource(R.string.cd_key_emoji)
        KeyActionType.SETTINGS -> stringResource(R.string.cd_key_settings)
        KeyActionType.CHARACTER -> keySpec.label
    }

    val tagName = when (keySpec.actionType) {
        KeyActionType.SHIFT -> "key_shift"
        KeyActionType.BACKSPACE -> "key_backspace"
        KeyActionType.ENTER -> "key_enter"
        KeyActionType.SPACE -> "key_space"
        KeyActionType.SWITCH_LANGUAGE -> "key_language"
        KeyActionType.MODE_SYMBOLS -> "key_symbols"
        KeyActionType.EMOJI -> "key_emoji"
        KeyActionType.SETTINGS -> "key_settings"
        KeyActionType.CHARACTER -> "key_char_${keySpec.label}"
    }

    val cursorActivatePx = with(LocalDensity.current) { 18.dp.toPx() }
    val cursorStepPx = with(LocalDensity.current) { 14.dp.toPx() }
    val cancelSlopPx = with(LocalDensity.current) { 28.dp.toPx() }

    fun showKeyPreview(glyph: String) {
        if (keySpec.actionType != KeyActionType.CHARACTER) return
        val localCenterX = (keyBounds.positionInRoot.x - rootBounds.positionInRoot.x) + keyBounds.widthPx / 2f
        val localTopY = keyBounds.positionInRoot.y - rootBounds.positionInRoot.y
        latestShowPreview(keyToken, glyph, localCenterX, localTopY)
    }

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                keyBounds.positionInRoot = coords.positionInRoot()
                keyBounds.widthPx = coords.size.width
                keyBounds.heightPx = coords.size.height
            }
            .semantics {
                contentDescription = a11yDescription
                role = Role.Button
                onClick {
                    latestKeyTap()
                    true
                }
            }
            .testTag(tagName)
            .shadow(
                elevation = if (isPressed) 0.dp else 1.5.dp,
                shape = RoundedCornerShape(cornerRadius),
                ambientColor = Color.Black.copy(alpha = 0.16f),
                spotColor = Color.Black.copy(alpha = 0.22f)
            )
            .clip(RoundedCornerShape(cornerRadius))
            .background(bgColor)
            .border(
                width = 0.75.dp,
                color = if (isAction || isShiftActive) Color.Transparent else palette.keyBorder.copy(alpha = 0.75f),
                shape = RoundedCornerShape(cornerRadius)
            )
            .pointerInput(
                keyToken,
                keySpec.actionType,
                keySpec.label,
                keySpec.longPressOutput,
                allowCharLongPress
            ) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    isPressed = true
                    showKeyPreview(keySpec.label)
                    latestPressHaptic()

                    if (keySpec.actionType == KeyActionType.SPACE) {
                        var cursorMode = false
                        var anchorX = down.position.x
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                val dx = change.position.x - anchorX
                                if (!cursorMode && abs(dx) >= cursorActivatePx) {
                                    cursorMode = true
                                    isSpaceCursorSwiping = true
                                    anchorX = change.position.x
                                    change.consume()
                                } else if (cursorMode && abs(dx) >= cursorStepPx) {
                                    val steps = (dx / cursorStepPx).toInt()
                                    if (steps != 0) {
                                        val dir = if (steps > 0) 1 else -1
                                        repeat(abs(steps)) {
                                            latestSpaceMoveCursor(dir)
                                        }
                                        anchorX += steps * cursorStepPx
                                        change.consume()
                                    }
                                }
                                if (!change.pressed) {
                                    if (!cursorMode) {
                                        latestKeyTap()
                                    }
                                    break
                                }
                            }
                        } finally {
                            isPressed = false
                            isSpaceCursorSwiping = false
                        }
                        return@awaitEachGesture
                    }

                    var longPressTriggered = false
                    val longPressJob = scope.launch {
                        if (keySpec.actionType == KeyActionType.BACKSPACE) {
                            delay(420L)
                            longPressTriggered = true
                            var repeatTicks = 0
                            while (isActive && repeatTicks < MAX_BACKSPACE_REPEAT_TICKS) {
                                latestDeleteRepeatHaptic()
                                latestBackspaceRepeat()
                                repeatTicks++
                                delay(75L)
                            }
                        } else if (
                            (keySpec.actionType == KeyActionType.CHARACTER &&
                                allowCharLongPress &&
                                keySpec.longPressOutput != null) ||
                            keySpec.actionType == KeyActionType.SWITCH_LANGUAGE ||
                            keySpec.actionType == KeyActionType.EMOJI
                        ) {
                            val holdMs = if (keySpec.actionType == KeyActionType.SWITCH_LANGUAGE) 650L else 380L
                            delay(holdMs)
                            if (isActive) {
                                longPressTriggered = true
                                val altGlyph = keySpec.longPressLabel ?: keySpec.label
                                showKeyPreview(altGlyph)
                                latestLongPressHaptic()
                            }
                        }
                    }

                    // Track THIS specific pointer ID cleanly so fast multi-touch typing never hangs
                    var releasedCleanly = false
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null) {
                                break
                            }
                            if (!change.pressed) {
                                val withinSlop =
                                    change.position.x >= -cancelSlopPx &&
                                        change.position.x <= size.width + cancelSlopPx &&
                                        change.position.y >= -cancelSlopPx &&
                                        change.position.y <= size.height + cancelSlopPx
                                releasedCleanly = withinSlop &&
                                    (keySpec.actionType == KeyActionType.SWITCH_LANGUAGE || !change.isConsumed)
                                break
                            }
                            if (change.isConsumed && keySpec.actionType != KeyActionType.SWITCH_LANGUAGE) {
                                break
                            }
                        }
                    } finally {
                        longPressJob.cancel()
                        isPressed = false
                        latestClearPreview(keyToken)
                    }

                    if (releasedCleanly) {
                        if (longPressTriggered) {
                            if (keySpec.actionType != KeyActionType.BACKSPACE) {
                                latestKeyLongPress()
                            }
                        } else {
                            latestKeyTap()
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val hasTopHint = showHint && !isCompactRow && keySpec.longPressLabel != null &&
            keySpec.actionType == KeyActionType.CHARACTER

        // Subtle top-right secondary glyph hint
        if (hasTopHint) {
            val hintLabel = keySpec.longPressLabel.orEmpty()
            val isLongHint = hintLabel.length > 2
            val baseHintSp = when {
                isLongHint -> if (isWideDevice) 7.5f else 6f
                isWideDevice -> 10f
                isNarrowPhone -> 7.5f
                isDenseRow -> 8.5f
                else -> 9f
            }
            val hintSize: TextUnit = (baseHintSp * keyFontSize.labelScale).coerceIn(5.5f, 11f).sp
            Text(
                text = hintLabel,
                color = palette.keyHintText.copy(alpha = 0.76f),
                style = TextStyle(
                    fontFamily = if (mode.isMyanmar) MyanmarFontFamily else PlusJakartaFontFamily,
                    fontSize = hintSize,
                    lineHeight = (hintSize.value * 1.2f).sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 1.dp, end = if (isWideDevice) 3.dp else 1.5.dp)
            )
        }

        when (keySpec.actionType) {
            KeyActionType.BACKSPACE -> {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(if (isWideDevice) 24.dp else 21.dp)
                )
            }

            KeyActionType.SHIFT -> {
                if (mode.isSymbols) {
                    Text(
                        text = keySpec.label,
                        color = fgColor,
                        style = TextStyle(
                            fontFamily = if (mode == KeyboardMode.SYMBOLS_LATIN) MyanmarFontFamily else PlusJakartaFontFamily,
                            fontSize = if (isWideDevice) 15.sp else 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        maxLines = 1
                    )
                } else {
                    val shiftIconRes = when {
                        shiftLocked -> R.drawable.ic_key_shift_locked
                        mode.isShifted -> R.drawable.ic_key_shift_filled
                        else -> R.drawable.ic_key_shift_outline
                    }
                    Icon(
                        painter = painterResource(id = shiftIconRes),
                        contentDescription = null,
                        tint = fgColor,
                        modifier = Modifier.size(if (isWideDevice) 24.dp else 22.dp)
                    )
                }
            }

            KeyActionType.ENTER -> {
                val icon: ImageVector = when (enterAction) {
                    KeyboardEnterAction.SEARCH -> Icons.Filled.Search
                    KeyboardEnterAction.SEND -> Icons.AutoMirrored.Filled.Send
                    KeyboardEnterAction.DONE -> Icons.Filled.Check
                    KeyboardEnterAction.GO, KeyboardEnterAction.RETURN -> Icons.AutoMirrored.Filled.KeyboardReturn
                }
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(if (isWideDevice) 24.dp else 22.dp)
                )
            }

            KeyActionType.SWITCH_LANGUAGE -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Language,
                        contentDescription = null,
                        tint = fgColor,
                        modifier = Modifier.size(
                            when {
                                isWideDevice -> 16.dp
                                isNarrowPhone -> 12.dp
                                else -> 14.dp
                            }
                        )
                    )
                    Spacer(modifier = Modifier.width(if (isNarrowPhone) 1.5.dp else 2.dp))
                    val langSp = ((if (isWideDevice) 13.5f else if (isNarrowPhone) 11f else 12.5f) * keyFontSize.labelScale)
                        .coerceIn(10f, 14.5f)
                    Text(
                        text = keySpec.label,
                        color = fgColor,
                        style = TextStyle(
                            fontFamily = if (keySpec.label == "မြန်") MyanmarFontFamily else PlusJakartaFontFamily,
                            fontSize = langSp.sp,
                            fontWeight = FontWeight.SemiBold,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            KeyActionType.EMOJI -> {
                Icon(
                    imageVector = Icons.Outlined.EmojiEmotions,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(if (isWideDevice) 24.dp else 22.dp)
                )
            }

            KeyActionType.SETTINGS -> {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(if (isWideDevice) 22.dp else 19.dp)
                )
            }

            KeyActionType.SPACE -> {
                val spaceLabel = if (isSpaceCursorSwiping) {
                    stringResource(R.string.space_cursor_hint)
                } else {
                    keySpec.label
                }
                val spaceSp = ((if (isWideDevice) 16.5f else 15.5f) * keyFontSize.labelScale)
                    .coerceIn(13f, 18f)
                Text(
                    text = spaceLabel,
                    color = palette.keyText.copy(alpha = 0.85f),
                    style = TextStyle(
                        fontFamily = if (mode.isMyanmar && !isSpaceCursorSwiping) MyanmarFontFamily else PlusJakartaFontFamily,
                        fontSize = spaceSp.sp,
                        fontWeight = FontWeight.Medium,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1
                )
            }

            KeyActionType.MODE_SYMBOLS -> {
                val baseSymSp = when {
                    isWideDevice -> 17f
                    isNarrowPhone -> 13.5f
                    else -> 16f
                }
                val symSp = (baseSymSp * keyFontSize.labelScale).coerceIn(11.5f, 18f)
                Text(
                    text = keySpec.label,
                    color = fgColor,
                    style = TextStyle(
                        fontFamily = if (mode.isMyanmar) MyanmarFontFamily else PlusJakartaFontFamily,
                        fontSize = symSp.sp,
                        fontWeight = FontWeight.SemiBold,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1
                )
            }

            KeyActionType.CHARACTER -> {
                val horizontalInset = when {
                    isWideDevice -> 4.dp
                    isNarrowPhone -> 2.dp
                    else -> 2.5.dp
                }
                val verticalShift = if (hasTopHint && !isCompactRow) 1.5.dp else 0.dp

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = horizontalInset),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = keySpec.label,
                        color = fgColor,
                        style = fittedCharStyle ?: TextStyle(
                            fontFamily = if (mode.isMyanmar) MyanmarFontFamily else PlusJakartaFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 23.5.sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        softWrap = false,
                        maxLines = 1,
                        modifier = Modifier
                            .wrapContentHeight(unbounded = true)
                            .offset(y = verticalShift)
                    )
                }
            }
        }
    }
}

private const val MAX_BACKSPACE_REPEAT_TICKS = 120
private const val DOUBLE_TAP_WINDOW_MS = 340L
