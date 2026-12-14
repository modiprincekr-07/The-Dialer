package com.modiprincekr.thedialer.view.components

import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.modiprincekr.thedialer.controller.util.UiSoundEvent
import com.modiprincekr.thedialer.controller.util.UiSoundManager
import kotlin.math.abs

/**
 * Plays [event] once when a modal bottom sheet or dialog enters composition.
 */
@Composable
fun SheetDialogSoundEffect(event: UiSoundEvent = UiSoundEvent.SHEET_DIALOG_POP) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        UiSoundManager.play(context, event)
    }
}

/**
 * Plays [event] as items advance horizontally inside a [LazyListState] carousel.
 */
@Composable
fun HorizontalScrollSound(
    state: LazyListState,
    event: UiSoundEvent = UiSoundEvent.CAROUSEL_SWIPE
) {
    val context = LocalContext.current
    LaunchedEffect(state) {
        var lastIdx = state.firstVisibleItemIndex
        snapshotFlow { state.firstVisibleItemIndex to state.isScrollInProgress }.collect { (idx, scrolling) ->
            if (idx != lastIdx) {
                lastIdx = idx
                if (scrolling) UiSoundManager.play(context, event)
            }
        }
    }
}

/**
 * Plays [event] as items advance horizontally inside a [LazyGridState] carousel.
 */
@Composable
fun HorizontalGridScrollSound(
    state: LazyGridState,
    event: UiSoundEvent = UiSoundEvent.CAROUSEL_SWIPE
) {
    val context = LocalContext.current
    LaunchedEffect(state) {
        var lastIdx = state.firstVisibleItemIndex
        snapshotFlow { state.firstVisibleItemIndex to state.isScrollInProgress }.collect { (idx, scrolling) ->
            if (idx != lastIdx) {
                lastIdx = idx
                if (scrolling) UiSoundManager.play(context, event)
            }
        }
    }
}

/**
 * Plays [event] when swiping pages in a [PagerState].
 */
@Composable
fun PagerScrollSound(
    state: PagerState,
    event: UiSoundEvent = UiSoundEvent.CAROUSEL_SWIPE,
    manualOnly: Boolean = false
) {
    val context = LocalContext.current
    var dragged by remember { mutableStateOf(false) }
    var manual by remember { mutableStateOf(false) }
    LaunchedEffect(state.interactionSource) {
        state.interactionSource.interactions.collect { inter ->
            when (inter) {
                is DragInteraction.Start -> {
                    dragged = true
                    manual = true
                }
                is DragInteraction.Stop,
                is DragInteraction.Cancel -> dragged = false
            }
        }
    }
    LaunchedEffect(state) {
        var lastPage = state.currentPage
        snapshotFlow { Triple(state.currentPage, state.isScrollInProgress, manual) }.collect { (page, scrolling, isManual) ->
            if (!scrolling && !dragged) manual = false
            if (page != lastPage) {
                lastPage = page
                if (scrolling && (!manualOnly || isManual)) {
                    UiSoundManager.play(context, event)
                }
            }
        }
    }
}

/**
 * Plays [event] on every [stepDp] of horizontal scroll distance.
 */
@Composable
fun Modifier.horizontalStepScrollSound(
    event: UiSoundEvent = UiSoundEvent.CAROUSEL_SWIPE,
    stepDp: Dp = 120.dp
): Modifier {
    val context = LocalContext.current
    val stepPx = with(LocalDensity.current) { stepDp.toPx() }.coerceAtLeast(1f)
    val latestCtx by rememberUpdatedState(context)
    val conn = remember(stepPx, event) {
        object : NestedScrollConnection {
            var acc = 0f
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                val dx = abs(consumed.x)
                if (dx > 0.5f) {
                    acc += dx
                    if (acc >= stepPx) {
                        acc %= stepPx
                        UiSoundManager.play(latestCtx, event)
                    }
                }
                return Offset.Zero
            }
        }
    }
    return this.nestedScroll(conn)
}
