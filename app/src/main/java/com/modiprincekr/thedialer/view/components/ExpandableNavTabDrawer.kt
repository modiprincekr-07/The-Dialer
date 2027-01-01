package com.modiprincekr.thedialer.view.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot

data class ExpandableNavTabEntry(
    val key: String,
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val selected: Boolean
)

private const val REORDER_HOLD_TIMEOUT_MS = 300L

/**
 * Responsive 4-column grid of tab elements inside the inline Swipeable Expandable
 * Bottom Navbar Drawer.
 * - Solid theme-colored borderless tiles (`primaryContainer`/`primary` when active,
 *   `surfaceContainerHighest` when inactive).
 * - Touching directly on any tile and dragging vertically smoothly scrolls the drawer
 *   or collapses/expands the drawer at bounds.
 * - Holding still (< touchSlop) for 300ms enters drag-to-reorder mode with haptic feedback.
 */
@Composable
fun ExpandableNavTabDrawerGrid(
    tabs: List<ExpandableNavTabEntry>,
    progress: Float,
    isGlassActive: Boolean = false,
    onSelectTab: (ExpandableNavTabEntry) -> Unit,
    onReorderTabs: (List<String>) -> Unit = {},
    onDrawerVerticalDragDelta: (Float) -> Unit = {},
    onDrawerVerticalDragEnd: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val contentAlpha = ((progress - 0.14f) / 0.86f).coerceIn(0f, 1f)
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val drawerScrollState = rememberScrollState()

    val orderedKeys = remember { mutableStateListOf<String>() }
    var draggedKey by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var fingerInGrid by remember { mutableStateOf(Offset.Zero) }

    var gridCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val tileCoordinates = remember { mutableMapOf<String, LayoutCoordinates>() }
    val tileBounds = remember { mutableStateMapOf<String, Rect>() }

    fun refreshAllTileBounds() {
        val gc = gridCoordinates ?: return
        if (!gc.isAttached) return
        tileCoordinates.forEach { (key, coords) ->
            if (coords.isAttached) {
                val pos = gc.localPositionOf(coords, Offset.Zero)
                tileBounds[key] = Rect(
                    pos.x,
                    pos.y,
                    pos.x + coords.size.width,
                    pos.y + coords.size.height
                )
            }
        }
    }

    LaunchedEffect(tabs, draggedKey) {
        if (draggedKey != null) return@LaunchedEffect
        val incomingKeys = tabs.map { it.key }
        if (orderedKeys.toList() != incomingKeys) {
            orderedKeys.clear()
            orderedKeys.addAll(incomingKeys)
        }
    }

    val tabMap = remember(tabs) { tabs.associateBy { it.key } }
    val displayTabs = orderedKeys.mapNotNull { tabMap[it] }.ifEmpty { tabs }
    val rows = displayTabs.chunked(4)

    val currentOnSelectTab by rememberUpdatedState(onSelectTab)
    val currentOnReorderTabs by rememberUpdatedState(onReorderTabs)
    val currentOnDrawerDragDelta by rememberUpdatedState(onDrawerVerticalDragDelta)
    val currentOnDrawerDragEnd by rememberUpdatedState(onDrawerVerticalDragEnd)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                gridCoordinates = coords
                refreshAllTileBounds()
            }
            .graphicsLayer {
                alpha = contentAlpha
                translationY = (1f - contentAlpha) * 28f
            }
            .verticalScroll(drawerScrollState, enabled = draggedKey == null)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { item ->
                    val isDragging = draggedKey == item.key
                    DrawerTabTile(
                        item = item,
                        isDragging = isDragging,
                        isGlassActive = isGlassActive,
                        dragOffset = if (isDragging) dragOffset else Offset.Zero,
                        modifier = Modifier
                            .weight(1f)
                            .zIndex(if (isDragging) 20f else 0f)
                            .onGloballyPositioned { coords ->
                                tileCoordinates[item.key] = coords
                                gridCoordinates?.let { gc ->
                                    if (gc.isAttached && coords.isAttached) {
                                        val pos = gc.localPositionOf(coords, Offset.Zero)
                                        tileBounds[item.key] = Rect(
                                            pos.x,
                                            pos.y,
                                            pos.x + coords.size.width,
                                            pos.y + coords.size.height
                                        )
                                    }
                                }
                            }
                            .pointerInput(item.key, drawerScrollState) {
                                val touchSlop = viewConfiguration.touchSlop

                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    var isReorderDragging = false
                                    var isDrawerVerticalDragging = false
                                    var movedBeyondSlopBeforeHold = false

                                    val longPressJob = coroutineScope.launch {
                                        delay(REORDER_HOLD_TIMEOUT_MS)
                                        if (!movedBeyondSlopBeforeHold && !isDrawerVerticalDragging) {
                                            isReorderDragging = true
                                            draggedKey = item.key
                                            dragOffset = Offset.Zero
                                            fingerInGrid = tileBounds[item.key]?.center ?: Offset.Zero
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                    }

                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == down.id } ?: break

                                            if (change.changedToUp()) {
                                                longPressJob.cancel()
                                                when {
                                                    isReorderDragging -> {
                                                        change.consume()
                                                        val committed = orderedKeys.toList()
                                                        draggedKey = null
                                                        dragOffset = Offset.Zero
                                                        currentOnReorderTabs(committed)
                                                    }
                                                    isDrawerVerticalDragging -> {
                                                        change.consume()
                                                        currentOnDrawerDragEnd()
                                                    }
                                                    !movedBeyondSlopBeforeHold -> {
                                                        change.consume()
                                                        currentOnSelectTab(item)
                                                    }
                                                }
                                                break
                                            }

                                            if (!change.pressed) {
                                                longPressJob.cancel()
                                                if (isReorderDragging) {
                                                    val committed = orderedKeys.toList()
                                                    draggedKey = null
                                                    dragOffset = Offset.Zero
                                                    currentOnReorderTabs(committed)
                                                } else if (isDrawerVerticalDragging) {
                                                    currentOnDrawerDragEnd()
                                                }
                                                break
                                            }

                                            val totalDeltaX = change.position.x - down.position.x
                                            val totalDeltaY = change.position.y - down.position.y
                                            val totalDistance = hypot(totalDeltaX.toDouble(), totalDeltaY.toDouble()).toFloat()

                                            if (!isReorderDragging && !isDrawerVerticalDragging && totalDistance > touchSlop) {
                                                movedBeyondSlopBeforeHold = true
                                                longPressJob.cancel()
                                            }

                                            if (isReorderDragging) {
                                                val delta = change.positionChange()
                                                change.consume()
                                                dragOffset += delta
                                                fingerInGrid += delta

                                                val targetKey = tileBounds.entries
                                                    .firstOrNull { (k, rect) -> k != item.key && rect.contains(fingerInGrid) }
                                                    ?.key
                                                if (targetKey != null) {
                                                    val fromIdx = orderedKeys.indexOf(item.key)
                                                    val toIdx = orderedKeys.indexOf(targetKey)
                                                    val fromCenter = tileBounds[item.key]?.center
                                                    val toCenter = tileBounds[targetKey]?.center
                                                    if (fromIdx != -1 && toIdx != -1 && fromCenter != null && toCenter != null) {
                                                        orderedKeys.add(toIdx, orderedKeys.removeAt(fromIdx))
                                                        dragOffset += (fromCenter - toCenter)
                                                        refreshAllTileBounds()
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    }
                                                }
                                            } else if (isDrawerVerticalDragging) {
                                                val deltaY = change.positionChange().y
                                                change.consume()
                                                val canScrollDir = (deltaY < 0f && drawerScrollState.canScrollForward) ||
                                                    (deltaY > 0f && drawerScrollState.canScrollBackward)
                                                if (canScrollDir) {
                                                    drawerScrollState.dispatchRawDelta(-deltaY)
                                                } else {
                                                    currentOnDrawerDragDelta(deltaY)
                                                }
                                            } else if (abs(totalDeltaY) > touchSlop && abs(totalDeltaY) >= abs(totalDeltaX)) {
                                                isDrawerVerticalDragging = true
                                                movedBeyondSlopBeforeHold = true
                                                longPressJob.cancel()
                                                val deltaY = change.positionChange().y
                                                change.consume()
                                                val canScrollDir = (deltaY < 0f && drawerScrollState.canScrollForward) ||
                                                    (deltaY > 0f && drawerScrollState.canScrollBackward)
                                                if (canScrollDir) {
                                                    drawerScrollState.dispatchRawDelta(-deltaY)
                                                } else {
                                                    currentOnDrawerDragDelta(deltaY)
                                                }
                                            }
                                        }
                                    } finally {
                                        longPressJob.cancel()
                                        if (draggedKey == item.key) {
                                            val committed = orderedKeys.toList()
                                            draggedKey = null
                                            dragOffset = Offset.Zero
                                            currentOnReorderTabs(committed)
                                        }
                                    }
                                }
                            }
                    )
                }
                repeat(4 - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun DrawerTabTile(
    item: ExpandableNavTabEntry,
    isDragging: Boolean,
    isGlassActive: Boolean = false,
    dragOffset: Offset,
    modifier: Modifier = Modifier
) {
    val tileShape = RoundedCornerShape(18.dp)
    val scale by animateFloatAsState(
        targetValue = if (isDragging) 1.08f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "drawerTileScale"
    )

    val tileContainerColor = when {
        isGlassActive && isDragging -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.56f)
        isGlassActive && item.selected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.44f)
        isGlassActive -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.24f)
        isDragging -> MaterialTheme.colorScheme.primaryContainer
        item.selected -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val tileBorder = if (isGlassActive) {
        BorderStroke(
            width = 0.75.dp,
            color = Color.hsl(205f, 0.20f, 0.90f, if (item.selected || isDragging) 0.48f else 0.26f)
        )
    } else null
    val iconContainerColor = when {
        item.selected -> MaterialTheme.colorScheme.primary
        isGlassActive -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val iconTint = when {
        item.selected -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val labelColor = when {
        item.selected -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = tileShape,
        color = tileContainerColor,
        border = tileBorder,
        tonalElevation = 0.dp,
        shadowElevation = if (isDragging) 10.dp else 0.dp,
        modifier = modifier.graphicsLayer {
            translationX = dragOffset.x
            translationY = dragOffset.y
            scaleX = scale
            scaleY = scale
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconContainerColor),
                contentAlignment = Alignment.Center
            ) {
                val icon = if (item.selected) item.selectedIcon else item.unselectedIcon
                Icon(
                    imageVector = icon,
                    contentDescription = item.label,
                    tint = iconTint,
                    modifier = Modifier.size(19.dp)
                )
            }
            Text(
                text = item.label,
                color = labelColor,
                fontSize = 11.sp,
                fontWeight = if (item.selected || isDragging) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Box(
                modifier = Modifier
                    .size(width = if (item.selected) 16.dp else 4.dp, height = 3.dp)
                    .clip(CircleShape)
                    .background(
                        if (item.selected) MaterialTheme.colorScheme.primary
                        else Color.Transparent
                    )
            )
        }
    }
}
