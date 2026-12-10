package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppLanguage
import com.example.data.ClipboardItem
import com.example.data.HapticStrength
import com.example.data.KeyFontSizeOption
import com.example.data.KeyHeightOption
import com.example.data.KeyboardLanguage
import com.example.data.KeyboardSettings
import com.example.data.KeyboardThemeOption
import com.example.data.LearnedWord
import com.example.data.SecondaryKeyGesture
import com.example.data.TypingStyle
import com.example.keyboard.HapticFeedbackService
import com.example.keyboard.KeyHapticStyle
import com.example.ui.theme.MyanmarFontFamily

@Composable
fun SettingsScreen(
    settings: KeyboardSettings,
    clipboardItems: List<ClipboardItem>,
    learnedWords: List<LearnedWord>,
    onSelectAppLanguage: (AppLanguage) -> Unit,
    onSelectTheme: (KeyboardThemeOption) -> Unit,
    onToggleAutoOrderCorrection: (Boolean) -> Unit,
    onSelectTypingStyle: (TypingStyle) -> Unit,
    onSelectSecondaryKeyGesture: (SecondaryKeyGesture) -> Unit,
    onToggleSuggestions: (Boolean) -> Unit,
    onToggleNumberRow: (Boolean) -> Unit,
    onToggleHints: (Boolean) -> Unit,
    onToggleHaptic: (Boolean) -> Unit,
    onSelectHapticStrength: (HapticStrength) -> Unit,
    onSelectKeyHeight: (KeyHeightOption) -> Unit,
    onSelectKeyFontSize: (KeyFontSizeOption) -> Unit,
    onSelectDefaultLanguage: (KeyboardLanguage) -> Unit,
    onToggleSplitWide: (Boolean) -> Unit,
    onUpdateCustomMyanmarOrder: (List<Int>) -> Unit,
    onResetCustomMyanmarOrder: () -> Unit,
    onToggleClipboardHistory: (Boolean) -> Unit,
    onToggleLocalWordMemory: (Boolean) -> Unit,
    onAddPinnedClip: (String) -> Unit,
    onSyncClipboard: () -> Unit,
    onTogglePinClipboard: (String) -> Unit,
    onDeleteClipboard: (String) -> Unit,
    onClearUnpinnedClipboard: () -> Unit,
    onClearAllClipboard: () -> Unit,
    onAddLearnedWord: (String) -> Boolean,
    onDeleteLearnedWord: (String) -> Unit,
    onClearLearnedWords: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val hapticService = remember(context) { HapticFeedbackService.getInstance(context) }
    var showUserGuide by rememberSaveable { mutableStateOf(false) }
    var showLayoutEditor by rememberSaveable { mutableStateOf(false) }
    var showLocalMemory by rememberSaveable { mutableStateOf(false) }

    if (showUserGuide) {
        UserGuideScreen(
            onBack = { showUserGuide = false },
            modifier = modifier
        )
        return
    }

    if (showLayoutEditor) {
        KeyLayoutEditorScreen(
            settings = settings,
            onUpdateCustomOrder = onUpdateCustomMyanmarOrder,
            onResetCustomOrder = onResetCustomMyanmarOrder,
            onShowMessage = onShowMessage,
            onBack = { showLayoutEditor = false },
            modifier = modifier
        )
        return
    }

    if (showLocalMemory) {
        LocalMemoryScreen(
            clipboardItems = clipboardItems,
            learnedWords = learnedWords,
            onAddPinnedClip = onAddPinnedClip,
            onSyncClipboard = onSyncClipboard,
            onTogglePinClipboard = onTogglePinClipboard,
            onDeleteClipboard = onDeleteClipboard,
            onClearUnpinnedClipboard = onClearUnpinnedClipboard,
            onClearAllClipboard = onClearAllClipboard,
            onAddLearnedWord = onAddLearnedWord,
            onDeleteLearnedWord = onDeleteLearnedWord,
            onClearLearnedWords = onClearLearnedWords,
            onShowMessage = onShowMessage,
            onBack = { showLocalMemory = false },
            modifier = modifier
        )
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )

            // Complete User Guide Entry Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { showUserGuide = true }
                    .testTag("open_user_guide_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.setting_user_guide_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = stringResource(R.string.setting_user_guide_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            // App / Settings Language Switcher (English / Burmese)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_language_section),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.setting_app_language_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.setting_app_language_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        SingleChoiceSegmentedButtonRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("app_language_selector")
                        ) {
                            AppLanguage.entries.forEachIndexed { idx, lang ->
                                SegmentedButton(
                                    selected = settings.appLanguage == lang,
                                    onClick = { onSelectAppLanguage(lang) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = idx,
                                        count = AppLanguage.entries.size
                                    ),
                                    modifier = Modifier.testTag("app_lang_${lang.id}")
                                ) {
                                    Text(
                                        text = lang.label,
                                        fontFamily = if (lang == AppLanguage.BURMESE) {
                                            MyanmarFontFamily
                                        } else {
                                            MaterialTheme.typography.labelLarge.fontFamily
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Theme Gallery: Auto (System) featured card + 2x2 fixed keyboard swatches
            val systemDark = isSystemInDarkTheme()
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.settings_theme_section),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )

                AutoSystemThemeCard(
                    selected = settings.theme == KeyboardThemeOption.AUTO_SYSTEM,
                    isSystemDark = systemDark,
                    onClick = { onSelectTheme(KeyboardThemeOption.AUTO_SYSTEM) }
                )

                val fixedThemes = KeyboardThemeOption.entries.filter { it != KeyboardThemeOption.AUTO_SYSTEM }
                fixedThemes.chunked(2).forEach { rowOptions ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowOptions.forEach { option ->
                            ThemeSwatchCard(
                                option = option,
                                selected = settings.theme == option,
                                onClick = { onSelectTheme(option) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Typing Efficiency Toggles
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_typing_section),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        SettingSwitchRow(
                            title = stringResource(R.string.setting_auto_order_title),
                            subtitle = stringResource(R.string.setting_auto_order_desc),
                            checked = settings.autoOrderCorrection,
                            onCheckedChange = onToggleAutoOrderCorrection,
                            tag = "switch_auto_order_correction"
                        )
                        AnimatedVisibility(visible = !settings.autoOrderCorrection) {
                            Column {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.setting_typing_style_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(R.string.setting_typing_style_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = MyanmarFontFamily,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    SingleChoiceSegmentedButtonRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("typing_style_selector")
                                    ) {
                                        TypingStyle.entries.forEachIndexed { idx, style ->
                                            SegmentedButton(
                                                selected = settings.typingStyle == style,
                                                onClick = { onSelectTypingStyle(style) },
                                                shape = SegmentedButtonDefaults.itemShape(
                                                    index = idx,
                                                    count = TypingStyle.entries.size
                                                ),
                                                modifier = Modifier.testTag("typing_style_${style.id}")
                                            ) {
                                                Text(
                                                    text = localizedTypingStyleLabel(style),
                                                    fontFamily = MyanmarFontFamily
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.setting_secondary_gesture_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.setting_secondary_gesture_desc),
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = MyanmarFontFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            SingleChoiceSegmentedButtonRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("secondary_gesture_selector")
                            ) {
                                SecondaryKeyGesture.entries.forEachIndexed { idx, gesture ->
                                    SegmentedButton(
                                        selected = settings.secondaryKeyGesture == gesture,
                                        onClick = { onSelectSecondaryKeyGesture(gesture) },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = idx,
                                            count = SecondaryKeyGesture.entries.size
                                        ),
                                        modifier = Modifier.testTag("secondary_gesture_${gesture.id}")
                                    ) {
                                        Text(
                                            text = localizedSecondaryGestureLabel(gesture),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        SettingSwitchRow(
                            title = stringResource(R.string.setting_suggestions_title),
                            subtitle = stringResource(R.string.setting_suggestions_desc),
                            checked = settings.showSuggestions,
                            onCheckedChange = onToggleSuggestions,
                            tag = "switch_suggestions"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        SettingSwitchRow(
                            title = stringResource(R.string.setting_number_row_title),
                            subtitle = stringResource(R.string.setting_number_row_desc),
                            checked = settings.showNumberRow,
                            onCheckedChange = onToggleNumberRow,
                            tag = "switch_number_row"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        SettingSwitchRow(
                            title = stringResource(R.string.setting_hints_title),
                            subtitle = stringResource(R.string.setting_hints_desc),
                            checked = settings.showHintLabels,
                            onCheckedChange = onToggleHints,
                            tag = "switch_hints"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        SettingSwitchRow(
                            title = stringResource(R.string.setting_haptic_title),
                            subtitle = stringResource(R.string.setting_haptic_desc),
                            checked = settings.hapticFeedback,
                            onCheckedChange = { enabled ->
                                onToggleHaptic(enabled)
                                if (enabled) {
                                    hapticService.trigger(
                                        style = KeyHapticStyle.KEY_TAP,
                                        enabled = true,
                                        strength = settings.hapticStrength,
                                        fallbackView = view
                                    )
                                } else {
                                    hapticService.cancel()
                                }
                            },
                            tag = "switch_haptic"
                        )
                        AnimatedVisibility(visible = settings.hapticFeedback) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.setting_haptic_strength),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                SingleChoiceSegmentedButtonRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("haptic_strength_selector")
                                ) {
                                    HapticStrength.entries.forEachIndexed { idx, strength ->
                                        SegmentedButton(
                                            selected = settings.hapticStrength == strength,
                                            onClick = {
                                                onSelectHapticStrength(strength)
                                                hapticService.trigger(
                                                    style = KeyHapticStyle.KEY_TAP,
                                                    enabled = true,
                                                    strength = strength,
                                                    fallbackView = view
                                                )
                                            },
                                            shape = SegmentedButtonDefaults.itemShape(
                                                index = idx,
                                                count = HapticStrength.entries.size
                                            ),
                                            modifier = Modifier.testTag("haptic_${strength.id}")
                                        ) {
                                            Text(localizedHapticStrengthLabel(strength))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Offline Clipboard & Local Memory Section
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_local_memory_section),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        SettingSwitchRow(
                            title = stringResource(R.string.setting_clipboard_history_title),
                            subtitle = stringResource(R.string.setting_clipboard_history_desc),
                            checked = settings.clipboardHistoryEnabled,
                            onCheckedChange = onToggleClipboardHistory,
                            tag = "switch_clipboard_history"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        SettingSwitchRow(
                            title = stringResource(R.string.setting_local_word_memory_title),
                            subtitle = stringResource(R.string.setting_local_word_memory_desc),
                            checked = settings.localWordMemoryEnabled,
                            onCheckedChange = onToggleLocalWordMemory,
                            tag = "switch_local_word_memory"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showLocalMemory = true }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("open_local_memory_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentPaste,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.setting_manage_local_memory_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.setting_manage_local_memory_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = "${clipboardItems.size} · ${learnedWords.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Layout & Feel Selectors
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.settings_layout_section),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = stringResource(R.string.setting_key_height),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                SingleChoiceSegmentedButtonRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("key_height_selector")
                                ) {
                                    KeyHeightOption.entries.forEachIndexed { idx, option ->
                                        SegmentedButton(
                                            selected = settings.keyHeight == option,
                                            onClick = { onSelectKeyHeight(option) },
                                            shape = SegmentedButtonDefaults.itemShape(
                                                index = idx,
                                                count = KeyHeightOption.entries.size
                                            ),
                                            modifier = Modifier.testTag("height_${option.id}")
                                        ) {
                                            Text(localizedKeyHeightLabel(option))
                                        }
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = stringResource(R.string.setting_key_font_size),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    val previewSp = (22f * settings.keyFontSize.charScale).sp
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(
                                            width = 0.75.dp,
                                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                        )
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(width = 56.dp, height = 34.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "က A",
                                                fontFamily = MyanmarFontFamily,
                                                fontSize = previewSp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                SingleChoiceSegmentedButtonRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("key_font_size_selector")
                                ) {
                                    KeyFontSizeOption.entries.forEachIndexed { idx, option ->
                                        SegmentedButton(
                                            selected = settings.keyFontSize == option,
                                            onClick = { onSelectKeyFontSize(option) },
                                            shape = SegmentedButtonDefaults.itemShape(
                                                index = idx,
                                                count = KeyFontSizeOption.entries.size
                                            ),
                                            modifier = Modifier.testTag("font_size_${option.id}")
                                        ) {
                                            Text(localizedKeyFontSizeLabel(option))
                                        }
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = stringResource(R.string.setting_default_lang),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                SingleChoiceSegmentedButtonRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("default_language_selector")
                                ) {
                                    KeyboardLanguage.entries.forEachIndexed { idx, lang ->
                                        SegmentedButton(
                                            selected = settings.defaultLanguage == lang,
                                            onClick = { onSelectDefaultLanguage(lang) },
                                            shape = SegmentedButtonDefaults.itemShape(
                                                index = idx,
                                                count = KeyboardLanguage.entries.size
                                            ),
                                            modifier = Modifier.testTag("lang_${lang.id}")
                                        ) {
                                            Text(
                                                text = lang.label,
                                                fontFamily = if (lang == KeyboardLanguage.MYANMAR) {
                                                    MyanmarFontFamily
                                                } else {
                                                    MaterialTheme.typography.labelLarge.fontFamily
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        SettingSwitchRow(
                            title = stringResource(R.string.setting_split_wide_title),
                            subtitle = stringResource(R.string.setting_split_wide_desc),
                            checked = settings.splitOnWideScreens,
                            onCheckedChange = onToggleSplitWide,
                            tag = "switch_split_wide"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showLayoutEditor = true }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("open_key_layout_editor_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DragIndicator,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.setting_custom_layout_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.setting_custom_layout_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (settings.hasCustomMyanmarLayout) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                }
                            ) {
                                Text(
                                    text = stringResource(
                                        if (settings.hasCustomMyanmarLayout) R.string.custom_layout_badge_custom
                                        else R.string.custom_layout_badge_default
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = if (settings.hasCustomMyanmarLayout) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun AutoSystemThemeCard(
    selected: Boolean,
    isSystemDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lightPalette = KeyboardThemeOption.JADE_LIGHT.palette
    val darkPalette = KeyboardThemeOption.LACQUER_DARK.palette

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("theme_card_auto_system")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Split Light / Dark miniature keyboard swatch
            Row(
                modifier = Modifier
                    .size(width = 112.dp, height = 52.dp)
                    .clip(RoundedCornerShape(10.dp))
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .background(lightPalette.boardBackground)
                        .padding(5.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            listOf("က", "ခ").forEach { glyph ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(18.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(lightPalette.keyBackground),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = glyph,
                                        color = lightPalette.keyText,
                                        fontFamily = MyanmarFontFamily,
                                        fontSize = 9.sp
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(15.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(lightPalette.actionKeyBackground)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .background(darkPalette.boardBackground)
                        .padding(5.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            listOf("ဂ", "င").forEach { glyph ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(18.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(darkPalette.keyBackground),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = glyph,
                                        color = darkPalette.keyText,
                                        fontFamily = MyanmarFontFamily,
                                        fontSize = 9.sp
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(15.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(darkPalette.actionKeyBackground)
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.theme_auto_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.theme_auto_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(
                        if (isSystemDark) R.string.theme_device_dark else R.string.theme_device_light
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (selected) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeSwatchCard(
    option: KeyboardThemeOption,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = option.palette
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        ),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("theme_card_${option.id}")
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Miniature visual keyboard preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.boardBackground)
                    .padding(6.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("က", "ခ", "ဂ", "င").forEach { glyph ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(19.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(palette.keyBackground),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = glyph,
                                    color = palette.keyText,
                                    fontFamily = MyanmarFontFamily,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(0.9f)
                                .height(16.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(palette.modifierKeyBackground)
                        )
                        Box(
                            modifier = Modifier
                                .weight(2.2f)
                                .height(16.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(palette.keyBackground)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(16.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(palette.actionKeyBackground)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = localizedThemeTitle(option),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = localizedThemeSubtitle(option),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = MyanmarFontFamily,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun localizedThemeTitle(option: KeyboardThemeOption): String = when (option) {
    KeyboardThemeOption.AUTO_SYSTEM -> stringResource(R.string.theme_auto_title)
    KeyboardThemeOption.JADE_LIGHT -> stringResource(R.string.theme_jade_title)
    KeyboardThemeOption.LACQUER_DARK -> stringResource(R.string.theme_lacquer_title)
    KeyboardThemeOption.BAGAN_GOLD -> stringResource(R.string.theme_amber_title)
    KeyboardThemeOption.PURE_MINIMAL -> stringResource(R.string.theme_minimal_title)
}

@Composable
private fun localizedThemeSubtitle(option: KeyboardThemeOption): String = when (option) {
    KeyboardThemeOption.AUTO_SYSTEM -> stringResource(R.string.theme_auto_subtitle)
    KeyboardThemeOption.JADE_LIGHT -> stringResource(R.string.theme_jade_subtitle)
    KeyboardThemeOption.LACQUER_DARK -> stringResource(R.string.theme_lacquer_subtitle)
    KeyboardThemeOption.BAGAN_GOLD -> stringResource(R.string.theme_amber_subtitle)
    KeyboardThemeOption.PURE_MINIMAL -> stringResource(R.string.theme_minimal_subtitle)
}

@Composable
private fun localizedTypingStyleLabel(style: TypingStyle): String = when (style) {
    TypingStyle.VISUAL -> stringResource(R.string.typing_style_visual)
    TypingStyle.LOGICAL -> stringResource(R.string.typing_style_logical)
}

@Composable
private fun localizedHapticStrengthLabel(strength: HapticStrength): String = when (strength) {
    HapticStrength.SUBTLE -> stringResource(R.string.haptic_subtle)
    HapticStrength.BALANCED -> stringResource(R.string.haptic_balanced)
    HapticStrength.CRISP -> stringResource(R.string.haptic_crisp)
}

@Composable
private fun localizedKeyHeightLabel(option: KeyHeightOption): String = when (option) {
    KeyHeightOption.COMPACT -> stringResource(R.string.key_height_compact)
    KeyHeightOption.STANDARD -> stringResource(R.string.key_height_standard)
    KeyHeightOption.TALL -> stringResource(R.string.key_height_tall)
}

@Composable
private fun localizedKeyFontSizeLabel(option: KeyFontSizeOption): String = when (option) {
    KeyFontSizeOption.SMALL -> stringResource(R.string.key_font_size_small)
    KeyFontSizeOption.MEDIUM -> stringResource(R.string.key_font_size_medium)
    KeyFontSizeOption.BIG -> stringResource(R.string.key_font_size_big)
}

@Composable
private fun localizedSecondaryGestureLabel(gesture: SecondaryKeyGesture): String = when (gesture) {
    SecondaryKeyGesture.LONG_PRESS -> stringResource(R.string.secondary_gesture_long_press)
    SecondaryKeyGesture.DOUBLE_TAP -> stringResource(R.string.secondary_gesture_double_tap)
    SecondaryKeyGesture.BOTH -> stringResource(R.string.secondary_gesture_both)
}
