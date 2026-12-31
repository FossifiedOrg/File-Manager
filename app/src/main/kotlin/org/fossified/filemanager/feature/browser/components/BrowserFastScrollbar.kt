package org.fossified.filemanager.feature.browser.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Floating draggable vertical fast-scroll thumb for list view.
 * Appears while scrolling or dragging so trailing child counts and chevrons remain unobstructed at rest.
 */
@Composable
fun BrowserFastScrollbar(
    listState: LazyListState,
    itemCount: Int,
    modifier: Modifier = Modifier,
) {
    val canScroll by remember {
        derivedStateOf { listState.canScrollForward || listState.canScrollBackward }
    }
    if (!canScroll || itemCount <= 1) return

    val scrollFraction by remember(itemCount) {
        derivedStateOf {
            val visibleCount = listState.layoutInfo.visibleItemsInfo.size.coerceAtLeast(1)
            val maxFirstIndex = (itemCount - visibleCount).coerceAtLeast(1)
            (listState.firstVisibleItemIndex.toFloat() / maxFirstIndex.toFloat()).coerceIn(0f, 1f)
        }
    }

    FastScrollbarTrack(
        isScrollInProgress = listState.isScrollInProgress,
        scrollFraction = scrollFraction,
        itemCount = itemCount,
        onScrollToItem = { targetIndex -> listState.scrollToItem(targetIndex) },
        modifier = modifier,
    )
}

/**
 * Floating draggable vertical fast-scroll thumb for grid view.
 */
@Composable
fun BrowserGridFastScrollbar(
    gridState: LazyGridState,
    itemCount: Int,
    modifier: Modifier = Modifier,
) {
    val canScroll by remember {
        derivedStateOf { gridState.canScrollForward || gridState.canScrollBackward }
    }
    if (!canScroll || itemCount <= 1) return

    val scrollFraction by remember(itemCount) {
        derivedStateOf {
            val visibleCount = gridState.layoutInfo.visibleItemsInfo.size.coerceAtLeast(1)
            val maxFirstIndex = (itemCount - visibleCount).coerceAtLeast(1)
            (gridState.firstVisibleItemIndex.toFloat() / maxFirstIndex.toFloat()).coerceIn(0f, 1f)
        }
    }

    FastScrollbarTrack(
        isScrollInProgress = gridState.isScrollInProgress,
        scrollFraction = scrollFraction,
        itemCount = itemCount,
        onScrollToItem = { targetIndex -> gridState.scrollToItem(targetIndex) },
        modifier = modifier,
    )
}

@Composable
private fun FastScrollbarTrack(
    isScrollInProgress: Boolean,
    scrollFraction: Float,
    itemCount: Int,
    onScrollToItem: suspend (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val thumbHeightDp = 42.dp
    val thumbHeightPx = with(density) { thumbHeightDp.toPx() }

    var isDragging by remember { mutableStateOf(false) }
    var isVisible by remember { mutableStateOf(false) }

    LaunchedEffect(isScrollInProgress, isDragging) {
        if (isScrollInProgress || isDragging) {
            isVisible = true
        } else {
            delay(1_200L)
            isVisible = false
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxHeight()
            .width(36.dp)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.TopEnd,
    ) {
        val maxOffsetPx = (constraints.maxHeight - thumbHeightPx).coerceAtLeast(1f)
        val offsetY = (scrollFraction * maxOffsetPx).roundToInt()

        AnimatedVisibility(
            visible = isVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.offset { IntOffset(x = 0, y = offsetY) },
        ) {
            Box(
                modifier = Modifier
                    .size(width = 24.dp, height = thumbHeightDp)
                    .shadow(elevation = 3.dp, shape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp))
                    .background(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp),
                    )
                    .pointerInput(itemCount, maxOffsetPx) {
                        var dragY = offsetY.toFloat()
                        detectVerticalDragGestures(
                            onDragStart = {
                                isDragging = true
                                dragY = offsetY.toFloat()
                            },
                            onDragEnd = { isDragging = false },
                            onDragCancel = { isDragging = false },
                            onVerticalDrag = { _, delta ->
                                dragY = (dragY + delta).coerceIn(0f, maxOffsetPx)
                                val targetIndex = ((dragY / maxOffsetPx) * (itemCount - 1))
                                    .roundToInt()
                                    .coerceIn(0, itemCount - 1)
                                coroutineScope.launch {
                                    onScrollToItem(targetIndex)
                                }
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                SortChevronPairGlyph(
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    size = 13.dp,
                )
            }
        }
    }
}
