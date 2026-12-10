package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.OfflineBolt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ClipboardItem
import com.example.data.KeyboardSettings
import com.example.data.TypingStyle
import com.example.ime.ImeStatus
import com.example.keyboard.KeyboardMode
import com.example.keyboard.MyanmarUnicodeEngine
import com.example.ui.StudioUiState
import com.example.ui.keyboard.MyanmarKeyboardView
import com.example.ui.theme.MyanmarFontFamily

@Composable
fun TypingStudioScreen(
    studioState: StudioUiState,
    settings: KeyboardSettings,
    recentEmojis: List<String>,
    clipboardItems: List<ClipboardItem>,
    imeStatus: ImeStatus,
    onModeChange: (KeyboardMode, Boolean) -> Unit,
    onBuiltInCommit: (String) -> Unit,
    onBuiltInPasteClipboard: (String) -> Unit,
    onCaptureClipboard: (String) -> Unit,
    onTogglePinClipboard: (String) -> Unit,
    onDeleteClipboard: (String) -> Unit,
    onClearUnpinnedClipboard: () -> Unit,
    onSyncClipboard: () -> Unit,
    onEnableClipboardHistory: () -> Unit,
    onBuiltInReplaceLastCommit: (String) -> Unit,
    onEmojiPicked: (String) -> Unit,
    onBuiltInMoveCursor: (Int) -> Unit,
    onBuiltInBackspace: () -> Unit,
    onBuiltInEnter: () -> Unit,
    onSuggestionClick: (String) -> Unit,
    onSystemTextChanged: (TextFieldValue) -> Unit,
    onToggleBuiltInMode: (Boolean) -> Unit,
    onToggleSplitWide: (Boolean) -> Unit,
    onClearText: () -> Unit,
    onCopiedMessage: (String) -> Unit,
    onOpenSetup: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenImePicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    val copiedToast = stringResource(R.string.copied_snackbar)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isCompactHeight = maxHeight < 520.dp
        val isWideLayout = maxWidth >= 600.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // Upper typing studio workspace
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = if (isWideLayout) 820.dp else 680.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(
                        horizontal = if (isWideLayout) 24.dp else 14.dp,
                        vertical = if (isCompactHeight) 4.dp else 10.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 6.dp else 10.dp)
            ) {
            // Compact Brand Header + Live Status Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "က",
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontFamily = MyanmarFontFamily,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = MyanmarFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.OfflineBolt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = stringResource(R.string.studio_subtitle_offline),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                ImeStatusChip(
                    imeStatus = imeStatus,
                    onClick = {
                        if (imeStatus.isEnabled && !imeStatus.isSelected) {
                            onOpenImePicker()
                        } else {
                            onOpenSetup()
                        }
                    }
                )
            }

            // Editorial Myanmar Paper Editor Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                tonalElevation = 1.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Editor Canvas
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 16.dp)
                    ) {
                        if (studioState.textValue.text.isEmpty()) {
                            Text(
                                text = stringResource(R.string.studio_placeholder),
                                style = TextStyle(
                                    fontFamily = MyanmarFontFamily,
                                    fontSize = 18.sp,
                                    lineHeight = 30.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                )
                            )
                        }

                        BasicTextField(
                            value = studioState.textValue,
                            onValueChange = { updated ->
                                if (!studioState.useBuiltInKeyboard) {
                                    onSystemTextChanged(updated)
                                }
                            },
                            readOnly = studioState.useBuiltInKeyboard,
                            textStyle = TextStyle(
                                fontFamily = MyanmarFontFamily,
                                fontSize = 20.sp,
                                lineHeight = 34.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("typing_studio_input")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

                    // Bottom Editor Utility Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.studio_syllables, studioState.syllableCount),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "·",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val typingStyleLabel = if (settings.autoOrderCorrection) {
                                stringResource(R.string.typing_style_auto)
                            } else {
                                when (settings.typingStyle) {
                                    TypingStyle.VISUAL -> stringResource(R.string.typing_style_visual)
                                    TypingStyle.LOGICAL -> stringResource(R.string.typing_style_logical)
                                }
                            }
                            Text(
                                text = typingStyleLabel,
                                fontFamily = MyanmarFontFamily,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    val cleanText = studioState.textValue.text.replace(
                                        MyanmarUnicodeEngine.PENDING_MARKER.toString(),
                                        ""
                                    )
                                    if (cleanText.isNotEmpty()) {
                                        clipboard.setText(AnnotatedString(cleanText))
                                        onCaptureClipboard(cleanText)
                                        onCopiedMessage(copiedToast)
                                    }
                                },
                                enabled = studioState.textValue.text.isNotEmpty(),
                                modifier = Modifier.testTag("studio_copy_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = stringResource(R.string.cd_copy_text),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            IconButton(
                                onClick = onClearText,
                                enabled = studioState.textValue.text.isNotEmpty(),
                                modifier = Modifier.testTag("studio_clear_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = stringResource(R.string.cd_clear_text),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Compact Mode Switcher: Built-in Instant Keyboard vs System IME Verification
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("studio_mode_selector")
            ) {
                SegmentedButton(
                    selected = studioState.useBuiltInKeyboard,
                    onClick = { onToggleBuiltInMode(true) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = {
                        Icon(
                            imageVector = Icons.Filled.Keyboard,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("mode_builtin_button")
                ) {
                    Text(
                        text = stringResource(R.string.studio_mode_builtin),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                SegmentedButton(
                    selected = !studioState.useBuiltInKeyboard,
                    onClick = { onToggleBuiltInMode(false) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("mode_system_button")
                ) {
                    Text(
                        text = stringResource(R.string.studio_mode_system),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            AnimatedVisibility(visible = !studioState.useBuiltInKeyboard) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.studio_system_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // Docked Live Interactive Myanmar Keyboard
        AnimatedVisibility(visible = studioState.useBuiltInKeyboard) {
            MyanmarKeyboardView(
                mode = studioState.keyboardMode,
                shiftLocked = studioState.shiftLocked,
                settings = settings,
                suggestions = studioState.suggestions,
                recentEmojis = recentEmojis,
                clipboardItems = clipboardItems,
                applyNavigationBarPadding = false,
                isCompactHeight = isCompactHeight,
                onModeChange = onModeChange,
                onCommitText = onBuiltInCommit,
                onPasteClipboardItem = onBuiltInPasteClipboard,
                onTogglePinClipboardItem = onTogglePinClipboard,
                onDeleteClipboardItem = onDeleteClipboard,
                onClearUnpinnedClipboard = onClearUnpinnedClipboard,
                onSyncClipboard = onSyncClipboard,
                onEnableClipboardHistory = onEnableClipboardHistory,
                onReplaceLastCommit = onBuiltInReplaceLastCommit,
                onEmojiPicked = onEmojiPicked,
                onMoveCursor = onBuiltInMoveCursor,
                onBackspace = onBuiltInBackspace,
                onEnter = onBuiltInEnter,
                onSuggestionClick = onSuggestionClick,
                onOpenSettings = onOpenSettings,
                onToggleSplitWide = onToggleSplitWide
            )
        }
        }
    }
}

@Composable
private fun ImeStatusChip(
    imeStatus: ImeStatus,
    onClick: () -> Unit
) {
    val isActive = imeStatus.isEnabled && imeStatus.isSelected
    val containerColor = when {
        isActive -> MaterialTheme.colorScheme.primaryContainer
        imeStatus.isEnabled -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = when {
        isActive -> MaterialTheme.colorScheme.onPrimaryContainer
        imeStatus.isEnabled -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val label = when {
        isActive -> stringResource(R.string.ime_chip_active)
        imeStatus.isEnabled -> stringResource(R.string.ime_chip_switch)
        else -> stringResource(R.string.ime_chip_enable)
    }

    Surface(
        shape = CircleShape,
        color = containerColor,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("ime_status_chip")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isActive) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(16.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            if (imeStatus.isEnabled) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.primary
                        )
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}
