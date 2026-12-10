package com.example.ui.keyboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ClipboardItem
import com.example.keyboard.KeyHapticStyle
import com.example.ui.theme.KeyboardPalette
import com.example.ui.theme.MyanmarFontFamily
import com.example.ui.theme.PlusJakartaFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
internal fun ClipboardPanel(
    clipboardItems: List<ClipboardItem>,
    clipboardEnabled: Boolean,
    isMyanmarMode: Boolean,
    totalHeight: Dp,
    isWideDevice: Boolean,
    isCompactHeight: Boolean,
    palette: KeyboardPalette,
    triggerHaptic: (KeyHapticStyle) -> Unit,
    onPasteItem: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onDeleteItem: (String) -> Unit,
    onClearUnpinned: () -> Unit,
    onSyncClipboard: () -> Unit,
    onEnableClipboard: () -> Unit,
    onSwitchToEmoji: () -> Unit,
    onSpaceTap: () -> Unit,
    onMoveCursor: (Int) -> Unit,
    onBackspace: () -> Unit,
    onCloseClipboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val latestBackspace by rememberUpdatedState(onBackspace)
    val latestSpaceTap by rememberUpdatedState(onSpaceTap)
    val latestMoveCursor by rememberUpdatedState(onMoveCursor)
    val latestTriggerHaptic by rememberUpdatedState(triggerHaptic)

    val cursorActivatePx = with(LocalDensity.current) { 18.dp.toPx() }
    val cursorStepPx = with(LocalDensity.current) { 14.dp.toPx() }
    var isSwipingCursor by remember { mutableStateOf(false) }

    LaunchedEffect(clipboardEnabled) {
        if (clipboardEnabled) {
            onSyncClipboard()
        }
    }

    val hasUnpinned = remember(clipboardItems) { clipboardItems.any { !it.pinned } }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(totalHeight)
            .background(palette.boardBackground)
            .testTag("clipboard_panel")
    ) {
        // Top Header Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isCompactHeight) 36.dp else 42.dp)
                .background(palette.suggestionBarBackground)
                .padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.ContentPaste,
                    contentDescription = null,
                    tint = palette.actionKeyBackground,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (clipboardItems.isEmpty()) {
                        stringResource(R.string.clipboard_panel_title)
                    } else {
                        "${stringResource(R.string.clipboard_panel_title)} · ${clipboardItems.size}"
                    },
                    color = palette.suggestionText,
                    style = TextStyle(
                        fontFamily = MyanmarFontFamily,
                        fontSize = if (isCompactHeight) 13.sp else 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (clipboardEnabled) {
                    val syncCd = stringResource(R.string.cd_clipboard_sync)
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                triggerHaptic(KeyHapticStyle.MODIFIER_TAP)
                                onSyncClipboard()
                            }
                            .semantics {
                                contentDescription = syncCd
                                role = Role.Button
                            }
                            .testTag("clipboard_sync_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = palette.suggestionText.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (hasUnpinned) {
                    val clearCd = stringResource(R.string.cd_clipboard_clear_unpinned)
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                triggerHaptic(KeyHapticStyle.MODIFIER_TAP)
                                onClearUnpinned()
                            }
                            .semantics {
                                contentDescription = clearCd
                                role = Role.Button
                            }
                            .testTag("clipboard_clear_unpinned_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteSweep,
                            contentDescription = null,
                            tint = palette.suggestionText.copy(alpha = 0.85f),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                val emojiCd = stringResource(R.string.cd_key_emoji)
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            triggerHaptic(KeyHapticStyle.MODIFIER_TAP)
                            onSwitchToEmoji()
                        }
                        .semantics {
                            contentDescription = emojiCd
                            role = Role.Button
                        }
                        .testTag("clipboard_switch_to_emoji"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EmojiEmotions,
                        contentDescription = null,
                        tint = palette.suggestionText.copy(alpha = 0.85f),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        // Body Content
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                !clipboardEnabled -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = stringResource(R.string.clipboard_disabled_hint),
                            color = palette.keyHintText,
                            style = TextStyle(
                                fontFamily = MyanmarFontFamily,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.actionKeyBackground,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    triggerHaptic(KeyHapticStyle.MODIFIER_TAP)
                                    onEnableClipboard()
                                }
                                .testTag("clipboard_enable_inline_button")
                        ) {
                            Text(
                                text = stringResource(R.string.clipboard_turn_on_action),
                                color = palette.actionKeyText,
                                style = TextStyle(
                                    fontFamily = MyanmarFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            )
                        }
                    }
                }

                clipboardItems.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentPaste,
                            contentDescription = null,
                            tint = palette.keyHintText.copy(alpha = 0.7f),
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.clipboard_empty_hint),
                            color = palette.keyHintText,
                            style = TextStyle(
                                fontFamily = MyanmarFontFamily,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                        )
                    }
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(if (isWideDevice) 3 else 2),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(items = clipboardItems, key = { it.id }) { item ->
                            ClipboardClipCard(
                                item = item,
                                palette = palette,
                                isCompactHeight = isCompactHeight,
                                onPaste = {
                                    triggerHaptic(KeyHapticStyle.KEY_TAP)
                                    onPasteItem(item.text)
                                },
                                onTogglePin = {
                                    triggerHaptic(KeyHapticStyle.MODIFIER_TAP)
                                    onTogglePin(item.id)
                                },
                                onDelete = {
                                    triggerHaptic(KeyHapticStyle.MODIFIER_TAP)
                                    onDeleteItem(item.id)
                                }
                            )
                        }
                    }
                }
            }
        }

        // Bottom Utility Row: Back to Keyboard | Spacebar (cursor swipe) | Backspace
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isCompactHeight) 36.dp else 44.dp)
                .padding(horizontal = 6.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val backCd = stringResource(R.string.cd_emoji_back)
            Box(
                modifier = Modifier
                    .weight(1.3f)
                    .fillMaxHeight()
                    .semantics {
                        contentDescription = backCd
                        role = Role.Button
                    }
                    .clip(RoundedCornerShape(5.dp))
                    .background(palette.modifierKeyBackground)
                    .border(0.75.dp, palette.keyBorder.copy(alpha = 0.75f), RoundedCornerShape(5.dp))
                    .clickable {
                        triggerHaptic(KeyHapticStyle.MODIFIER_TAP)
                        onCloseClipboard()
                    }
                    .testTag("clipboard_back_to_keyboard"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isMyanmarMode) "ကခ" else "ABC",
                    color = palette.modifierKeyText,
                    style = TextStyle(
                        fontFamily = if (isMyanmarMode) MyanmarFontFamily else PlusJakartaFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1
                )
            }

            val spaceCd = stringResource(R.string.cd_key_space)
            val cursorHint = stringResource(R.string.space_cursor_hint)
            Box(
                modifier = Modifier
                    .weight(3.2f)
                    .fillMaxHeight()
                    .semantics {
                        contentDescription = spaceCd
                        role = Role.Button
                    }
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (isSwipingCursor) palette.keyPressedBackground else palette.keyBackground)
                    .border(0.75.dp, palette.keyBorder.copy(alpha = 0.75f), RoundedCornerShape(5.dp))
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            latestTriggerHaptic(KeyHapticStyle.KEY_TAP)
                            var cursorMode = false
                            var anchorX = down.position.x
                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    val dx = change.position.x - anchorX
                                    if (!cursorMode && abs(dx) >= cursorActivatePx) {
                                        cursorMode = true
                                        isSwipingCursor = true
                                        anchorX = change.position.x
                                    } else if (cursorMode && abs(dx) >= cursorStepPx) {
                                        val steps = (dx / cursorStepPx).toInt()
                                        if (steps != 0) {
                                            val dir = if (steps > 0) 1 else -1
                                            repeat(abs(steps)) {
                                                latestMoveCursor(dir)
                                            }
                                            latestTriggerHaptic(KeyHapticStyle.DELETE_REPEAT)
                                            anchorX += steps * cursorStepPx
                                        }
                                    }
                                    if (!change.pressed) {
                                        if (!cursorMode) {
                                            latestSpaceTap()
                                        }
                                        break
                                    }
                                }
                            } finally {
                                isSwipingCursor = false
                            }
                        }
                    }
                    .testTag("clipboard_space_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isSwipingCursor) cursorHint else if (isMyanmarMode) "မြန်မာ" else "English",
                    color = palette.keyText.copy(alpha = 0.80f),
                    style = TextStyle(
                        fontFamily = if (isMyanmarMode && !isSwipingCursor) MyanmarFontFamily else PlusJakartaFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1
                )
            }

            val backspaceCd = stringResource(R.string.cd_key_backspace)
            Box(
                modifier = Modifier
                    .weight(1.3f)
                    .fillMaxHeight()
                    .semantics {
                        contentDescription = backspaceCd
                        role = Role.Button
                    }
                    .clip(RoundedCornerShape(5.dp))
                    .background(palette.modifierKeyBackground)
                    .border(0.75.dp, palette.keyBorder.copy(alpha = 0.75f), RoundedCornerShape(5.dp))
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            latestTriggerHaptic(KeyHapticStyle.MODIFIER_TAP)
                            var repeated = false
                            val repeatJob = scope.launch {
                                delay(420L)
                                repeated = true
                                var ticks = 0
                                while (isActive && ticks < 120) {
                                    latestTriggerHaptic(KeyHapticStyle.DELETE_REPEAT)
                                    latestBackspace()
                                    ticks++
                                    delay(75L)
                                }
                            }
                            var released = false
                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) {
                                        released = !change.isConsumed
                                        break
                                    }
                                }
                            } finally {
                                repeatJob.cancel()
                            }
                            if (released && !repeated) {
                                latestBackspace()
                            }
                        }
                    }
                    .testTag("clipboard_backspace_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = null,
                    tint = palette.modifierKeyText,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}

@Composable
private fun ClipboardClipCard(
    item: ClipboardItem,
    palette: KeyboardPalette,
    isCompactHeight: Boolean,
    onPaste: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit
) {
    val pinCd = stringResource(if (item.pinned) R.string.cd_clipboard_unpin else R.string.cd_clipboard_pin)
    val deleteCd = stringResource(R.string.cd_clipboard_delete)

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = palette.keyBackground,
        border = BorderStroke(
            width = if (item.pinned) 1.25.dp else 0.75.dp,
            color = if (item.pinned) palette.actionKeyBackground.copy(alpha = 0.75f)
            else palette.keyBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onPaste)
            .testTag("clipboard_card_${item.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = item.text,
                color = palette.keyText,
                style = TextStyle(
                    fontFamily = MyanmarFontFamily,
                    fontSize = if (isCompactHeight) 12.5.sp else 13.5.sp,
                    lineHeight = if (isCompactHeight) 17.sp else 19.sp
                ),
                maxLines = if (isCompactHeight) 2 else 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onTogglePin)
                        .semantics {
                            contentDescription = pinCd
                            role = Role.Button
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (item.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                        contentDescription = null,
                        tint = if (item.pinned) palette.actionKeyBackground else palette.keyHintText,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Spacer(modifier = Modifier.width(2.dp))
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onDelete)
                        .semantics {
                            contentDescription = deleteCd
                            role = Role.Button
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = null,
                        tint = palette.keyHintText,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}
