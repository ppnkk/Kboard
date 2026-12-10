package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Backspace
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.Height
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SpaceBar
import androidx.compose.material.icons.outlined.Spellcheck
import androidx.compose.material.icons.outlined.Splitscreen
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.MyanmarFontFamily

private enum class GuideCategory(val id: String) {
    ALL("all"),
    TYPING("typing"),
    GESTURES("gestures"),
    SETTINGS("settings"),
    PRIVACY("privacy")
}

private data class GuideItem(
    val icon: ImageVector,
    val titleRes: Int,
    val descRes: Int,
    val exampleRes: Int? = null
)

private data class GuideSection(
    val category: GuideCategory,
    val titleRes: Int,
    val items: List<GuideItem>
)

@Composable
fun UserGuideScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var selectedCategory by rememberSaveable { mutableStateOf(GuideCategory.ALL) }

    val sections = listOf(
        GuideSection(
            category = GuideCategory.TYPING,
            titleRes = R.string.guide_section_typing,
            items = listOf(
                GuideItem(
                    icon = Icons.Outlined.AutoFixHigh,
                    titleRes = R.string.guide_auto_order_title,
                    descRes = R.string.guide_auto_order_desc,
                    exampleRes = R.string.guide_auto_order_example
                ),
                GuideItem(
                    icon = Icons.Outlined.Tune,
                    titleRes = R.string.guide_manual_order_title,
                    descRes = R.string.guide_manual_order_desc
                ),
                GuideItem(
                    icon = Icons.Outlined.Keyboard,
                    titleRes = R.string.guide_patsint_title,
                    descRes = R.string.guide_patsint_desc,
                    exampleRes = R.string.guide_patsint_example
                ),
                GuideItem(
                    icon = Icons.Outlined.Spellcheck,
                    titleRes = R.string.guide_suggestions_title,
                    descRes = R.string.guide_suggestions_desc
                ),
                GuideItem(
                    icon = Icons.Outlined.AutoStories,
                    titleRes = R.string.guide_local_memory_title,
                    descRes = R.string.guide_local_memory_desc
                )
            )
        ),
        GuideSection(
            category = GuideCategory.GESTURES,
            titleRes = R.string.guide_section_gestures,
            items = listOf(
                GuideItem(
                    icon = Icons.Outlined.SpaceBar,
                    titleRes = R.string.guide_spacebar_cursor_title,
                    descRes = R.string.guide_spacebar_cursor_desc,
                    exampleRes = R.string.guide_spacebar_cursor_example
                ),
                GuideItem(
                    icon = Icons.Outlined.TouchApp,
                    titleRes = R.string.guide_longpress_title,
                    descRes = R.string.guide_longpress_desc,
                    exampleRes = R.string.guide_longpress_example
                ),
                GuideItem(
                    icon = Icons.Outlined.EmojiEmotions,
                    titleRes = R.string.guide_emoji_title,
                    descRes = R.string.guide_emoji_desc
                ),
                GuideItem(
                    icon = Icons.Outlined.ContentPaste,
                    titleRes = R.string.guide_clipboard_title,
                    descRes = R.string.guide_clipboard_desc
                ),
                GuideItem(
                    icon = Icons.Outlined.Language,
                    titleRes = R.string.guide_lang_switch_title,
                    descRes = R.string.guide_lang_switch_desc
                ),
                GuideItem(
                    icon = Icons.Outlined.Backspace,
                    titleRes = R.string.guide_shift_backspace_title,
                    descRes = R.string.guide_shift_backspace_desc
                )
            )
        ),
        GuideSection(
            category = GuideCategory.SETTINGS,
            titleRes = R.string.guide_section_settings,
            items = listOf(
                GuideItem(
                    icon = Icons.Outlined.Translate,
                    titleRes = R.string.guide_app_lang_title,
                    descRes = R.string.guide_app_lang_desc
                ),
                GuideItem(
                    icon = Icons.Outlined.Palette,
                    titleRes = R.string.guide_themes_title,
                    descRes = R.string.guide_themes_desc
                ),
                GuideItem(
                    icon = Icons.Outlined.Pin,
                    titleRes = R.string.guide_number_hints_title,
                    descRes = R.string.guide_number_hints_desc
                ),
                GuideItem(
                    icon = Icons.Outlined.Vibration,
                    titleRes = R.string.guide_haptics_title,
                    descRes = R.string.guide_haptics_desc
                ),
                GuideItem(
                    icon = Icons.Outlined.Height,
                    titleRes = R.string.guide_height_default_title,
                    descRes = R.string.guide_height_default_desc
                ),
                GuideItem(
                    icon = Icons.Outlined.Splitscreen,
                    titleRes = R.string.guide_split_layout_title,
                    descRes = R.string.guide_split_layout_desc
                ),
                GuideItem(
                    icon = Icons.Rounded.DragIndicator,
                    titleRes = R.string.guide_custom_layout_title,
                    descRes = R.string.guide_custom_layout_desc
                )
            )
        ),
        GuideSection(
            category = GuideCategory.PRIVACY,
            titleRes = R.string.guide_section_setup_privacy,
            items = listOf(
                GuideItem(
                    icon = Icons.Outlined.Keyboard,
                    titleRes = R.string.guide_setup_studio_title,
                    descRes = R.string.guide_setup_studio_desc
                ),
                GuideItem(
                    icon = Icons.Outlined.Shield,
                    titleRes = R.string.guide_privacy_offline_title,
                    descRes = R.string.guide_privacy_offline_desc
                )
            )
        )
    )

    val visibleSections = if (selectedCategory == GuideCategory.ALL) {
        sections
    } else {
        sections.filter { it.category == selectedCategory }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Header Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("user_guide_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_guide_back),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.guide_screen_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.guide_screen_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Category Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GuideCategory.entries.forEach { category ->
                FilterChip(
                    selected = selectedCategory == category,
                    onClick = { selectedCategory = category },
                    label = {
                        Text(
                            text = localizedGuideCategoryLabel(category),
                            fontFamily = MyanmarFontFamily
                        )
                    },
                    modifier = Modifier.testTag("guide_filter_${category.id}")
                )
            }
        }

        // Scrollable Guide Content
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                visibleSections.forEach { section ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(section.titleRes),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                section.items.forEachIndexed { idx, item ->
                                    if (idx > 0) {
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
                                        )
                                    }
                                    GuideItemRow(item = item)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun GuideItemRow(item: GuideItem) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 2.dp)
                .size(36.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(19.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = stringResource(item.titleRes),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                fontFamily = MyanmarFontFamily,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(item.descRes),
                style = MaterialTheme.typography.bodySmall,
                fontFamily = MyanmarFontFamily,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (item.exampleRes != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                ) {
                    Text(
                        text = stringResource(item.exampleRes),
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = MyanmarFontFamily,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun localizedGuideCategoryLabel(category: GuideCategory): String = when (category) {
    GuideCategory.ALL -> stringResource(R.string.guide_cat_all)
    GuideCategory.TYPING -> stringResource(R.string.guide_cat_typing)
    GuideCategory.GESTURES -> stringResource(R.string.guide_cat_gestures)
    GuideCategory.SETTINGS -> stringResource(R.string.guide_cat_settings)
    GuideCategory.PRIVACY -> stringResource(R.string.guide_cat_privacy)
}
