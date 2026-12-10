package com.example.ui.keyboard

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.keyboard.EmojiCatalog
import com.example.keyboard.KeyHapticStyle
import com.example.ui.theme.KeyboardPalette
import com.example.ui.theme.MyanmarFontFamily
import com.example.ui.theme.PlusJakartaFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
internal fun EmojiPickerPanel(
    recentEmojis: List<String>,
    isMyanmarMode: Boolean,
    totalHeight: Dp,
    isWideDevice: Boolean,
    isCompactHeight: Boolean,
    palette: KeyboardPalette,
    triggerHaptic: (KeyHapticStyle) -> Unit,
    onSelectEmoji: (String) -> Unit,
    onSpaceTap: () -> Unit,
    onMoveCursor: (Int) -> Unit,
    onBackspace: () -> Unit,
    onCloseEmoji: () -> Unit,
    onOpenClipboard: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    // Tab 0 = Recent, Tabs 1..N = EmojiCatalog.categories
    var selectedTabIndex by remember { mutableIntStateOf(1) }
    val activeEmojis = remember(selectedTabIndex, recentEmojis) {
        if (selectedTabIndex == 0) {
            recentEmojis.ifEmpty { EmojiCatalog.defaultRecents }
        } else {
            EmojiCatalog.categories.getOrElse(selectedTabIndex - 1) { EmojiCatalog.categories.first() }.emojis
        }
    }

    val scope = rememberCoroutineScope()
    val latestBackspace by rememberUpdatedState(onBackspace)
    val latestSpaceTap by rememberUpdatedState(onSpaceTap)
    val latestMoveCursor by rememberUpdatedState(onMoveCursor)
    val latestTriggerHaptic by rememberUpdatedState(triggerHaptic)

    val cursorActivatePx = with(LocalDensity.current) { 18.dp.toPx() }
    val cursorStepPx = with(LocalDensity.current) { 14.dp.toPx() }
    var isSwipingCursor by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(totalHeight)
            .background(palette.boardBackground)
            .testTag("emoji_picker_panel")
    ) {
        // Category Tab Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isCompactHeight) 36.dp else 42.dp)
                .background(palette.suggestionBarBackground)
                .padding(horizontal = 4.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val tabCount = EmojiCatalog.categories.size + 1
            for (index in 0 until tabCount) {
                val isSelected = selectedTabIndex == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isSelected) palette.actionKeyBackground.copy(alpha = 0.16f)
                            else Color.Transparent
                        )
                        .clickable {
                            triggerHaptic(KeyHapticStyle.MODIFIER_TAP)
                            selectedTabIndex = index
                        }
                        .testTag("emoji_tab_$index"),
                    contentAlignment = Alignment.Center
                ) {
                    if (index == 0) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = "Recent emojis",
                            tint = if (isSelected) palette.actionKeyBackground else palette.keyHintText,
                            modifier = Modifier.size(if (isCompactHeight) 18.dp else 20.dp)
                        )
                    } else {
                        val cat = EmojiCatalog.categories[index - 1]
                        Text(
                            text = cat.iconGlyph,
                            fontSize = if (isCompactHeight) 17.sp else 19.sp,
                            maxLines = 1
                        )
                    }
                }
            }
            if (onOpenClipboard != null) {
                val clipCd = stringResource(R.string.cd_key_clipboard)
                Box(
                    modifier = Modifier
                        .size(if (isCompactHeight) 32.dp else 36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            triggerHaptic(KeyHapticStyle.MODIFIER_TAP)
                            onOpenClipboard()
                        }
                        .semantics {
                            contentDescription = clipCd
                            role = Role.Button
                        }
                        .testTag("emoji_switch_to_clipboard"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentPaste,
                        contentDescription = null,
                        tint = palette.actionKeyBackground,
                        modifier = Modifier.size(if (isCompactHeight) 18.dp else 20.dp)
                    )
                }
            }
        }

        // Scrollable Responsive Emoji Grid
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = if (isWideDevice) 48.dp else 42.dp),
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            items(items = activeEmojis, key = { "$selectedTabIndex-$it" }) { emoji ->
                Box(
                    modifier = Modifier
                        .height(if (isCompactHeight) 38.dp else 44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            triggerHaptic(KeyHapticStyle.KEY_TAP)
                            onSelectEmoji(emoji)
                        }
                        .testTag("emoji_item_$emoji"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = emoji,
                        fontSize = if (isWideDevice) 26.sp else 24.sp,
                        maxLines = 1
                    )
                }
            }
        }

        // Bottom Utility Row: Back to Keyboard | Spacebar (with cursor swipe) | Backspace
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isCompactHeight) 36.dp else 44.dp)
                .padding(horizontal = 6.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Return to Myanmar / English Letters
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
                        onCloseEmoji()
                    }
                    .testTag("emoji_back_to_keyboard"),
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

            // Spacebar with smooth cursor trackpad swipe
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
                    .testTag("emoji_space_button"),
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

            // Hold-to-repeat Backspace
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
                    .testTag("emoji_backspace_button"),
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
