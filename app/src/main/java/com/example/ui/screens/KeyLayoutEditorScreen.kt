package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.KeyboardSettings
import com.example.keyboard.HapticFeedbackService
import com.example.keyboard.KeyHapticStyle
import com.example.keyboard.KeySpec
import com.example.keyboard.MyanmarLayouts
import com.example.ui.theme.KeyboardPalette
import com.example.ui.theme.MyanmarFontFamily
import kotlin.math.hypot
import kotlin.math.roundToInt

private class DragBoardBounds {
    var boardOriginInRoot: Offset = Offset.Zero
    var boardWidthPx: Int = 0
    var boardHeightPx: Int = 0
    val slotBoundsInRoot: MutableMap<Int, Rect> = HashMap(MyanmarLayouts.MYANMAR_MOVABLE_KEY_COUNT)

    fun findSlotAt(rootPoint: Offset, allowNearest: Boolean, maxSnapDistancePx: Float): Int? {
        for ((slot, rect) in slotBoundsInRoot) {
            if (rect.contains(rootPoint)) return slot
        }
        if (!allowNearest || slotBoundsInRoot.isEmpty()) return null
        var bestSlot: Int? = null
        var bestDist = maxSnapDistancePx
        for ((slot, rect) in slotBoundsInRoot) {
            val clampedX = rootPoint.x.coerceIn(rect.left, rect.right)
            val clampedY = rootPoint.y.coerceIn(rect.top, rect.bottom)
            val dist = hypot(rootPoint.x - clampedX, rootPoint.y - clampedY)
            if (dist < bestDist) {
                bestDist = dist
                bestSlot = slot
            }
        }
        return bestSlot
    }
}

@Composable
fun KeyLayoutEditorScreen(
    settings: KeyboardSettings,
    onUpdateCustomOrder: (List<Int>) -> Unit,
    onResetCustomOrder: () -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val systemDark = isSystemInDarkTheme()
    val palette = settings.theme.resolvePalette(systemDark)
    val hapticService = remember(context) { HapticFeedbackService.getInstance(context) }

    var previewShiftLayer by remember { mutableStateOf(false) }
    var selectedSlot by remember { mutableStateOf<Int?>(null) }
    var draggingSlot by remember { mutableStateOf<Int?>(null) }
    var hoverSlot by remember { mutableStateOf<Int?>(null) }
    var dragPointerLocal by remember { mutableStateOf(Offset.Zero) }
    val undoStack = remember { mutableStateListOf<List<Int>>() }

    val movableKeys = remember(previewShiftLayer, settings.customMyanmarOrder) {
        MyanmarLayouts.movableKeysFor(
            isShift = previewShiftLayer,
            customMyanmarOrder = settings.customMyanmarOrder
        )
    }

    val currentOrderState by rememberUpdatedState(settings.customMyanmarOrder)
    val currentHapticEnabled by rememberUpdatedState(settings.hapticFeedback)
    val currentHapticStrength by rememberUpdatedState(settings.hapticStrength)
    val currentView by rememberUpdatedState(view)

    val triggerHaptic: (KeyHapticStyle) -> Unit = remember(hapticService) {
        { style ->
            hapticService.trigger(
                style = style,
                enabled = currentHapticEnabled,
                strength = currentHapticStrength,
                fallbackView = currentView
            )
        }
    }

    val performSwap: (Int, Int) -> Unit = { fromSlot, toSlot ->
        if (fromSlot != toSlot) {
            val previousOrder = currentOrderState
            val nextOrder = MyanmarLayouts.swapMyanmarKeys(previousOrder, fromSlot, toSlot)
            if (nextOrder != previousOrder) {
                undoStack.add(previousOrder)
                if (undoStack.size > 40) {
                    undoStack.removeAt(0)
                }
                onUpdateCustomOrder(nextOrder)
                triggerHaptic(KeyHapticStyle.LONG_PRESS)
            }
        }
    }

    val handleSlotTap: (Int) -> Unit = { tappedSlot ->
        val currentlySelected = selectedSlot
        when {
            currentlySelected == null -> {
                selectedSlot = tappedSlot
                triggerHaptic(KeyHapticStyle.KEY_TAP)
            }

            currentlySelected == tappedSlot -> {
                selectedSlot = null
                triggerHaptic(KeyHapticStyle.MODIFIER_TAP)
            }

            else -> {
                selectedSlot = null
                performSwap(currentlySelected, tappedSlot)
            }
        }
    }

    val latestPerformSwap by rememberUpdatedState(performSwap)
    val latestHandleSlotTap by rememberUpdatedState(handleSlotTap)
    val resetSnackbarText = stringResource(R.string.layout_editor_reset_snackbar)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top App Header Bar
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
                    modifier = Modifier.testTag("layout_editor_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_layout_editor_back),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.layout_editor_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.layout_editor_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(
                    onClick = {
                        if (settings.hasCustomMyanmarLayout) {
                            undoStack.add(settings.customMyanmarOrder)
                            selectedSlot = null
                            draggingSlot = null
                            hoverSlot = null
                            onResetCustomOrder()
                            triggerHaptic(KeyHapticStyle.MODIFIER_TAP)
                            onShowMessage(resetSnackbarText)
                        }
                    },
                    enabled = settings.hasCustomMyanmarLayout,
                    modifier = Modifier.testTag("layout_editor_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(
                        text = stringResource(R.string.layout_editor_reset),
                        maxLines = 1
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Controls Row: Layer Preview + Undo
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("layout_editor_layer_toggle")
                    ) {
                        SegmentedButton(
                            selected = !previewShiftLayer,
                            onClick = { previewShiftLayer = false },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            modifier = Modifier.testTag("layout_editor_layer_base")
                        ) {
                            Text(
                                text = stringResource(R.string.layout_editor_layer_base),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        SegmentedButton(
                            selected = previewShiftLayer,
                            onClick = { previewShiftLayer = true },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            modifier = Modifier.testTag("layout_editor_layer_shift")
                        ) {
                            Text(
                                text = stringResource(R.string.layout_editor_layer_shift),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    FilledTonalButton(
                        onClick = {
                            if (undoStack.isNotEmpty()) {
                                val previous = undoStack.removeAt(undoStack.lastIndex)
                                selectedSlot = null
                                draggingSlot = null
                                hoverSlot = null
                                onUpdateCustomOrder(previous)
                                triggerHaptic(KeyHapticStyle.MODIFIER_TAP)
                            }
                        },
                        enabled = undoStack.isNotEmpty(),
                        modifier = Modifier.testTag("layout_editor_undo_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(
                            text = stringResource(R.string.layout_editor_undo),
                            maxLines = 1
                        )
                    }
                }

                // Dynamic Live Interaction Status Banner
                val activeDrag = draggingSlot
                val activeHover = hoverSlot
                val activeSelect = selectedSlot
                val isSwapReady = activeDrag != null && activeHover != null && activeHover != activeDrag

                val statusText = when {
                    isSwapReady -> stringResource(
                        R.string.layout_editor_hint_swap_preview,
                        movableKeys[activeDrag!!].label,
                        movableKeys[activeHover!!].label
                    )

                    activeDrag != null -> stringResource(
                        R.string.layout_editor_hint_dragging,
                        movableKeys[activeDrag].label
                    )

                    activeSelect != null -> stringResource(
                        R.string.layout_editor_hint_selected,
                        movableKeys[activeSelect].label
                    )

                    else -> stringResource(R.string.layout_editor_hint_idle)
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = when {
                        isSwapReady -> MaterialTheme.colorScheme.primaryContainer
                        activeDrag != null || activeSelect != null -> MaterialTheme.colorScheme.secondaryContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isSwapReady || activeSelect != null) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("layout_editor_status_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (isSwapReady || activeSelect != null) {
                                Icons.Rounded.SwapHoriz
                            } else {
                                Icons.Rounded.DragIndicator
                            },
                            contentDescription = null,
                            tint = if (isSwapReady) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (isSwapReady || activeSelect != null) {
                                FontWeight.SemiBold
                            } else {
                                FontWeight.Normal
                            },
                            fontFamily = MyanmarFontFamily,
                            color = if (isSwapReady) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }

                // Interactive Drag-and-Drop Myanmar Keyboard Board
                val boardBounds = remember { DragBoardBounds() }
                val snapDistancePx = with(density) { 28.dp.toPx() }
                val accentColor = MaterialTheme.colorScheme.primary

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.boardBackground,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("layout_editor_board")
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { coords ->
                                boardBounds.boardOriginInRoot = coords.positionInRoot()
                                boardBounds.boardWidthPx = coords.size.width
                                boardBounds.boardHeightPx = coords.size.height
                            }
                            .pointerInput(Unit) {
                                val touchSlop = viewConfiguration.touchSlop
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val startSlot = boardBounds.findSlotAt(
                                        rootPoint = boardBounds.boardOriginInRoot + down.position,
                                        allowNearest = false,
                                        maxSnapDistancePx = snapDistancePx
                                    ) ?: return@awaitEachGesture

                                    down.consume()
                                    var isDragging = false
                                    var pointerId = down.id

                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == pointerId }
                                            ?: event.changes.firstOrNull()
                                        if (change == null) {
                                            draggingSlot = null
                                            hoverSlot = null
                                            break
                                        }
                                        pointerId = change.id
                                        if (!change.pressed) {
                                            if (isDragging) {
                                                val dropSlot = hoverSlot
                                                draggingSlot = null
                                                hoverSlot = null
                                                if (dropSlot != null && dropSlot != startSlot) {
                                                    latestPerformSwap(startSlot, dropSlot)
                                                }
                                            } else {
                                                latestHandleSlotTap(startSlot)
                                            }
                                            break
                                        }

                                        val currentPos = change.position
                                        if (!isDragging) {
                                            val distance = (currentPos - down.position).getDistance()
                                            if (distance >= touchSlop * 0.6f) {
                                                isDragging = true
                                                selectedSlot = null
                                                draggingSlot = startSlot
                                                dragPointerLocal = currentPos
                                                hoverSlot = boardBounds.findSlotAt(
                                                    rootPoint = boardBounds.boardOriginInRoot + currentPos,
                                                    allowNearest = true,
                                                    maxSnapDistancePx = snapDistancePx
                                                )
                                                triggerHaptic(KeyHapticStyle.KEY_TAP)
                                            }
                                        }

                                        if (isDragging) {
                                            change.consume()
                                            dragPointerLocal = currentPos
                                            val nextHover = boardBounds.findSlotAt(
                                                rootPoint = boardBounds.boardOriginInRoot + currentPos,
                                                allowNearest = true,
                                                maxSnapDistancePx = snapDistancePx
                                            )
                                            if (nextHover != hoverSlot) {
                                                hoverSlot = nextHover
                                                if (nextHover != null && nextHover != startSlot) {
                                                    triggerHaptic(KeyHapticStyle.DELETE_REPEAT)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                    ) {
                        val isNarrow = maxWidth < 340.dp
                        val isWide = maxWidth >= 560.dp
                        val horizontalPad = if (isNarrow) 4.dp else 6.dp
                        val keyGap = when {
                            isWide -> 6.dp
                            isNarrow -> 3.dp
                            else -> 4.dp
                        }
                        val rowHeight = when {
                            isWide -> 54.dp
                            else -> 48.dp
                        }
                        val row2Inset = (maxWidth * 0.032f).coerceIn(6.dp, 22.dp)
                        val fontScale = settings.keyFontSize.charScale
                        val showHints = settings.showHintLabels && !previewShiftLayer && maxWidth >= 300.dp

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = horizontalPad, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            // Row 1: 11 movable Myanmar keys (slots 0..10)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(rowHeight),
                                horizontalArrangement = Arrangement.spacedBy(keyGap)
                            ) {
                                for (slot in 0 until 11) {
                                    DraggableKeySlot(
                                        slotIndex = slot,
                                        keySpec = movableKeys[slot],
                                        palette = palette,
                                        accentColor = accentColor,
                                        fontScale = fontScale,
                                        showHint = showHints,
                                        isDense = true,
                                        isDraggingSource = draggingSlot == slot,
                                        isHoverTarget = draggingSlot != null && hoverSlot == slot && draggingSlot != slot,
                                        isSelected = selectedSlot == slot,
                                        onBoundsChanged = { rect -> boardBounds.slotBoundsInRoot[slot] = rect },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                    )
                                }
                            }

                            // Row 2: 10 movable Myanmar keys (slots 11..20)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(rowHeight)
                                    .padding(horizontal = row2Inset),
                                horizontalArrangement = Arrangement.spacedBy(keyGap)
                            ) {
                                for (slot in 11 until 21) {
                                    DraggableKeySlot(
                                        slotIndex = slot,
                                        keySpec = movableKeys[slot],
                                        palette = palette,
                                        accentColor = accentColor,
                                        fontScale = fontScale,
                                        showHint = showHints,
                                        isDense = false,
                                        isDraggingSource = draggingSlot == slot,
                                        isHoverTarget = draggingSlot != null && hoverSlot == slot && draggingSlot != slot,
                                        isSelected = selectedSlot == slot,
                                        onBoundsChanged = { rect -> boardBounds.slotBoundsInRoot[slot] = rect },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                    )
                                }
                            }

                            // Row 3: [⇧ fixed] + 9 movable Myanmar keys (slots 21..29) + [⌫ fixed]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(rowHeight),
                                horizontalArrangement = Arrangement.spacedBy(keyGap)
                            ) {
                                FixedPreviewKey(
                                    palette = palette,
                                    modifier = Modifier
                                        .weight(1.25f)
                                        .fillMaxSize()
                                ) {
                                    Icon(
                                        painter = painterResource(
                                            id = if (previewShiftLayer) R.drawable.ic_key_shift_filled
                                            else R.drawable.ic_key_shift_outline
                                        ),
                                        contentDescription = null,
                                        tint = palette.modifierKeyText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                for (slot in 21 until 30) {
                                    DraggableKeySlot(
                                        slotIndex = slot,
                                        keySpec = movableKeys[slot],
                                        palette = palette,
                                        accentColor = accentColor,
                                        fontScale = fontScale,
                                        showHint = showHints,
                                        isDense = true,
                                        isDraggingSource = draggingSlot == slot,
                                        isHoverTarget = draggingSlot != null && hoverSlot == slot && draggingSlot != slot,
                                        isSelected = selectedSlot == slot,
                                        onBoundsChanged = { rect -> boardBounds.slotBoundsInRoot[slot] = rect },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                    )
                                }

                                FixedPreviewKey(
                                    palette = palette,
                                    modifier = Modifier
                                        .weight(1.25f)
                                        .fillMaxSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                                        contentDescription = null,
                                        tint = palette.modifierKeyText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            // Bottom control row reference preview (fixed / non-draggable)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(38.dp)
                                    .alpha(0.65f),
                                horizontalArrangement = Arrangement.spacedBy(keyGap)
                            ) {
                                FixedPreviewKey(palette = palette, modifier = Modifier.weight(1.25f).fillMaxSize()) {
                                    Text(
                                        text = "၁၂၃",
                                        fontFamily = MyanmarFontFamily,
                                        fontSize = 11.sp,
                                        color = palette.modifierKeyText
                                    )
                                }
                                FixedPreviewKey(palette = palette, modifier = Modifier.weight(1.05f).fillMaxSize()) {
                                    Icon(
                                        imageVector = Icons.Outlined.EmojiEmotions,
                                        contentDescription = null,
                                        tint = palette.modifierKeyText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                FixedPreviewKey(palette = palette, modifier = Modifier.weight(0.75f).fillMaxSize()) {
                                    Icon(
                                        imageVector = Icons.Outlined.Settings,
                                        contentDescription = null,
                                        tint = palette.modifierKeyText,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                FixedPreviewKey(
                                    palette = palette,
                                    background = palette.keyBackground,
                                    modifier = Modifier.weight(3.50f).fillMaxSize()
                                ) {
                                    Text(
                                        text = "မြန်မာ",
                                        fontFamily = MyanmarFontFamily,
                                        fontSize = 11.sp,
                                        color = palette.keyHintText
                                    )
                                }
                                FixedPreviewKey(
                                    palette = palette,
                                    background = palette.keyBackground,
                                    modifier = Modifier.weight(0.75f).fillMaxSize()
                                ) {
                                    Text(
                                        text = "၊",
                                        fontFamily = MyanmarFontFamily,
                                        fontSize = 13.sp,
                                        color = palette.keyText
                                    )
                                }
                                FixedPreviewKey(palette = palette, modifier = Modifier.weight(1.05f).fillMaxSize()) {
                                    Icon(
                                        imageVector = Icons.Filled.Language,
                                        contentDescription = null,
                                        tint = palette.modifierKeyText,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                FixedPreviewKey(
                                    palette = palette,
                                    background = palette.actionKeyBackground,
                                    modifier = Modifier.weight(1.25f).fillMaxSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardReturn,
                                        contentDescription = null,
                                        tint = palette.actionKeyText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        // Floating elevated keycap overlay tracking the user's finger during drag
                        val activeDraggedIdx = draggingSlot
                        if (activeDraggedIdx != null) {
                            FloatingDraggedKeycap(
                                keySpec = movableKeys[activeDraggedIdx],
                                pointerLocal = dragPointerLocal,
                                boardWidthPx = boardBounds.boardWidthPx,
                                boardHeightPx = boardBounds.boardHeightPx,
                                palette = palette,
                                accentColor = accentColor,
                                showHint = showHints
                            )
                        }
                    }
                }

                // Helpful notes
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(top = 1.dp)
                                    .size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.layout_editor_saved_note),
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = MyanmarFontFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .padding(top = 1.dp)
                                    .size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.layout_editor_locked_keys_note),
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = MyanmarFontFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun DraggableKeySlot(
    slotIndex: Int,
    keySpec: KeySpec,
    palette: KeyboardPalette,
    accentColor: Color,
    fontScale: Float,
    showHint: Boolean,
    isDense: Boolean,
    isDraggingSource: Boolean,
    isHoverTarget: Boolean,
    isSelected: Boolean,
    onBoundsChanged: (Rect) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(6.dp)
    val baseSp = if (isDense) 16.5f else 18f
    val labelSp = (if (keySpec.label.length > 2) 10.5f else baseSp * fontScale).coerceIn(10f, 20f).sp

    val backgroundColor = when {
        isDraggingSource -> palette.modifierKeyBackground.copy(alpha = 0.45f)
        isHoverTarget -> accentColor.copy(alpha = 0.24f)
        isSelected -> accentColor.copy(alpha = 0.20f)
        else -> palette.keyBackground
    }

    val borderWidth: Dp = when {
        isHoverTarget || isSelected -> 2.dp
        isDraggingSource -> 1.25.dp
        else -> 0.5.dp
    }

    val borderColor = when {
        isHoverTarget || isSelected -> accentColor
        isDraggingSource -> accentColor.copy(alpha = 0.55f)
        else -> palette.keyBorder
    }

    Box(
        modifier = modifier
            .onGloballyPositioned { coords -> onBoundsChanged(coords.boundsInRoot()) }
            .graphicsLayer {
                val scale = if (isHoverTarget) 1.06f else 1f
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(backgroundColor)
            .border(width = borderWidth, color = borderColor, shape = shape)
            .testTag("editor_key_slot_$slotIndex"),
        contentAlignment = Alignment.Center
    ) {
        if (showHint && !keySpec.longPressLabel.isNullOrEmpty() && !isDraggingSource) {
            Text(
                text = keySpec.longPressLabel,
                color = palette.keyHintText,
                style = TextStyle(
                    fontFamily = MyanmarFontFamily,
                    fontSize = 8.5.sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 3.dp)
            )
        }

        Text(
            text = keySpec.label,
            color = if (isDraggingSource) palette.keyText.copy(alpha = 0.30f) else palette.keyText,
            style = TextStyle(
                fontFamily = MyanmarFontFamily,
                fontSize = labelSp,
                fontWeight = if (isHoverTarget || isSelected) FontWeight.SemiBold else FontWeight.Medium,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun FixedPreviewKey(
    palette: KeyboardPalette,
    modifier: Modifier = Modifier,
    background: Color = palette.modifierKeyBackground,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(background)
            .border(0.5.dp, palette.keyBorder.copy(alpha = 0.7f), shape),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun FloatingDraggedKeycap(
    keySpec: KeySpec,
    pointerLocal: Offset,
    boardWidthPx: Int,
    boardHeightPx: Int,
    palette: KeyboardPalette,
    accentColor: Color,
    showHint: Boolean
) {
    val density = LocalDensity.current
    val widthDp = if (keySpec.label.length > 2) 66.dp else 52.dp
    val heightDp = 56.dp
    val widthPx = with(density) { widthDp.roundToPx() }
    val heightPx = with(density) { heightDp.roundToPx() }
    val liftUpPx = with(density) { 26.dp.roundToPx() }

    val maxX = (boardWidthPx - widthPx).coerceAtLeast(0)
    val maxY = (boardHeightPx - heightPx).coerceAtLeast(0)
    val offsetX = (pointerLocal.x - widthPx / 2f).roundToInt().coerceIn(0, maxX)
    val offsetY = (pointerLocal.y - heightPx / 2f - liftUpPx).roundToInt().coerceIn(-liftUpPx, maxY)

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = palette.popupBackground,
        border = BorderStroke(2.dp, accentColor),
        shadowElevation = 10.dp,
        modifier = Modifier
            .zIndex(20f)
            .offset { IntOffset(offsetX, offsetY) }
            .size(width = widthDp, height = heightDp)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (showHint && !keySpec.longPressLabel.isNullOrEmpty()) {
                Text(
                    text = keySpec.longPressLabel,
                    color = palette.popupText.copy(alpha = 0.72f),
                    style = TextStyle(
                        fontFamily = MyanmarFontFamily,
                        fontSize = 10.sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 3.dp, end = 5.dp)
                )
            }
            Text(
                text = keySpec.label,
                color = palette.popupText,
                style = TextStyle(
                    fontFamily = MyanmarFontFamily,
                    fontSize = if (keySpec.label.length > 2) 15.sp else 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
