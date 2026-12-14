package com.example.homealbum.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.homealbum.model.GalleryItem
import com.example.homealbum.model.ScrollRowAnchor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private val THUMB_HEIGHT = 48.dp

@Composable
fun GalleryFastScrollbar(
    gridState: LazyGridState,
    rowAnchors: List<ScrollRowAnchor>,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
    topPadding: Dp = 8.dp
) {
    val isScrollable by remember(gridState) {
        derivedStateOf {
            gridState.canScrollForward || gridState.canScrollBackward
        }
    }
    if (!isScrollable || rowAnchors.isEmpty()) return

    val visibleRowCount by remember(gridState) {
        derivedStateOf {
            val visibleItems = gridState.layoutInfo.visibleItemsInfo
            if (visibleItems.isEmpty()) {
                1
            } else {
                (visibleItems.last().row - visibleItems.first().row + 1).coerceAtLeast(1)
            }
        }
    }

    val gridProgress by remember(gridState, rowAnchors) {
        derivedStateOf {
            calculateScrollProgress(
                firstVisibleItemIndex = gridState.firstVisibleItemIndex,
                visibleRowCount = visibleRowCount,
                canScrollBackward = gridState.canScrollBackward,
                canScrollForward = gridState.canScrollForward,
                rowAnchors = rowAnchors
            )
        }
    }
    var trackHeightPx by remember { mutableIntStateOf(0) }
    val thumbHeightPx = with(LocalDensity.current) { THUMB_HEIGHT.toPx() }
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var activeDate by remember { mutableStateOf<LocalDate?>(null) }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("MMM yyyy") }
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val latestRowAnchors by rememberUpdatedState(rowAnchors)
    var lastTargetIndex by remember { mutableIntStateOf(-1) }
    var scrollJob by remember { mutableStateOf<Job?>(null) }

    fun scrollToPointerY(pointerY: Float) {
        val scrollableTrackPx = (trackHeightPx - thumbHeightPx).coerceAtLeast(1f)
        val clampedThumbY = (pointerY - thumbHeightPx / 2f).coerceIn(0f, scrollableTrackPx)
        val fraction = clampedThumbY / scrollableTrackPx
        dragFraction = fraction

        val targetRow = calculateTargetRow(
            fraction = fraction,
            visibleRowCount = visibleRowCount,
            rowAnchors = latestRowAnchors
        )
        activeDate = latestRowAnchors.getOrNull(targetRow)?.date

        val targetIndex = calculateTargetItemIndex(
            fraction = fraction,
            visibleRowCount = visibleRowCount,
            totalItemsCount = gridState.layoutInfo.totalItemsCount,
            rowAnchors = latestRowAnchors
        )
        if (targetIndex != lastTargetIndex) {
            lastTargetIndex = targetIndex
            scrollJob?.cancel()
            scrollJob = coroutineScope.launch {
                gridState.scrollToItem(targetIndex)
            }
        }
    }

    val formattedDate = activeDate?.format(dateFormatter)
    LaunchedEffect(formattedDate) {
        if (isDragging && formattedDate != null) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }
    var isVisible by remember { mutableStateOf(false) }

    LaunchedEffect(gridState.isScrollInProgress, isDragging) {
        if (gridState.isScrollInProgress || isDragging) {
            isVisible = true
        } else {
            delay(1500L)
            isVisible = false
        }
    }

    val scrollbarAlpha by animateFloatAsState(
        targetValue = if (isVisible) 1f else 0f,
        label = "scrollbarAlpha"
    )
    val thumbWidth by animateDpAsState(
        targetValue = if (isDragging) 14.dp else 10.dp,
        label = "thumbWidth"
    )
    val thumbColor = if (isDragging) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .padding(top = topPadding, bottom = bottomPadding, end = 4.dp)
    ) {
        AnimatedVisibility(
            visible = isDragging && formattedDate != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 28.dp)
                .offset {
                    val scrollableTrackPx = (trackHeightPx - thumbHeightPx).coerceAtLeast(0f)
                    val activeFraction = if (isDragging) dragFraction else gridProgress
                    IntOffset(
                        x = 0,
                        y = (activeFraction * scrollableTrackPx).roundToInt()
                    )
                }
        ) {
            Surface(
                shape = RoundedCornerShape(percent = 50),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shadowElevation = 4.dp,
                modifier = Modifier.height(THUMB_HEIGHT)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Text(
                        text = formattedDate.orEmpty(),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .fillMaxHeight()
                .width(32.dp)
                .onSizeChanged { size ->
                    trackHeightPx = size.height
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            scrollToPointerY(offset.y)
                        },
                        onVerticalDrag = { change, _ ->
                            change.consume() // prevents touch from passing through to grid
                            scrollToPointerY(change.position.y)
                        },
                        onDragEnd = {
                            isDragging = false
                            lastTargetIndex = -1
                        },
                        onDragCancel = {
                            isDragging = false
                            lastTargetIndex = -1
                        }
                    )
                }
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset {
                        val scrollableTrackPx = (trackHeightPx - thumbHeightPx).coerceAtLeast(0f)
                        val activeFraction = if (isDragging) dragFraction else gridProgress
                        IntOffset(
                            x = 0,
                            y = (activeFraction * scrollableTrackPx).roundToInt()
                        )
                    }
                    .graphicsLayer { alpha = scrollbarAlpha }
                    .width(thumbWidth)
                    .height(THUMB_HEIGHT)
                    .shadow(elevation = 4.dp, shape = RoundedCornerShape(percent = 50))
                    .background(
                        color = thumbColor,
                        shape = RoundedCornerShape(percent = 50)
                    )
            )
        }
    }
}
internal fun buildScrollRowAnchors(
    items: List<GalleryItem>,
    columns: Int
): List<ScrollRowAnchor> {
    val anchors = mutableListOf<ScrollRowAnchor>()
    var currentDate: LocalDate? = null
    var photosInRow = 0
    require(columns > 0) { "columns must be positive" }
    items.forEachIndexed { index, item ->
        when (item) {
            is GalleryItem.DateHeader -> {
                currentDate = item.date
                anchors.add(ScrollRowAnchor(firstItemIndex = index, date = item.date))
                photosInRow = 0
            }

            is GalleryItem.Photo -> {
                if (photosInRow == 0 && currentDate != null) {
                    anchors.add(ScrollRowAnchor(firstItemIndex = index, date = currentDate))
                }
                photosInRow++
                if (photosInRow == columns) {
                    photosInRow = 0
                }
            }
        }
    }
    return anchors
}

internal fun calculateScrollProgress(
    firstVisibleItemIndex: Int,
    visibleRowCount: Int,
    canScrollBackward: Boolean,
    canScrollForward: Boolean,
    rowAnchors: List<ScrollRowAnchor>
): Float {
    if (rowAnchors.size <= 1 || !canScrollBackward) return 0f
    if (!canScrollForward) return 1f
    val currentRow = findRowForItemIndex(rowAnchors, firstVisibleItemIndex)
    val maxScrollableRow = (rowAnchors.size - visibleRowCount).coerceAtLeast(1)
    return (currentRow.toFloat() / maxScrollableRow).coerceIn(0f, 1f)
}

internal fun calculateTargetRow(
    fraction: Float,
    visibleRowCount: Int,
    rowAnchors: List<ScrollRowAnchor>
): Int {
    if (rowAnchors.isEmpty()) return 0
    val clampedFraction = fraction.coerceIn(0f, 1f)
    if (clampedFraction >= 0.999f) return rowAnchors.lastIndex
    val maxScrollableRow = (rowAnchors.size - visibleRowCount).coerceAtLeast(1)
    return (clampedFraction * maxScrollableRow)
        .roundToInt()
        .coerceIn(0, rowAnchors.lastIndex)
}

internal fun calculateTargetItemIndex(
    fraction: Float,
    visibleRowCount: Int,
    totalItemsCount: Int,
    rowAnchors: List<ScrollRowAnchor>
): Int {
    if (rowAnchors.isEmpty() || totalItemsCount == 0) return 0
    val clampedFraction = fraction.coerceIn(0f, 1f)
    if (clampedFraction >= 0.999f) return totalItemsCount - 1
    val targetRow = calculateTargetRow(clampedFraction, visibleRowCount, rowAnchors)
    return rowAnchors[targetRow].firstItemIndex
}

private fun findRowForItemIndex(
    rowAnchors: List<ScrollRowAnchor>,
    itemIndex: Int
): Int {
    var low = 0
    var high = rowAnchors.lastIndex
    var result = 0
    while (low <= high) {
        val mid = (low + high) ushr 1
        if (rowAnchors[mid].firstItemIndex <= itemIndex) {
            result = mid
            low = mid + 1
        } else {
            high = mid - 1
        }
    }
    return result
}

