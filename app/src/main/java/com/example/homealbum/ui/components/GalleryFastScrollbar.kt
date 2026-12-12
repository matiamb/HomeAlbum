package com.example.homealbum.ui.components

import com.example.homealbum.model.GalleryItem
import com.example.homealbum.model.ScrollRowAnchor
import java.time.LocalDate
import kotlin.math.roundToInt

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

internal fun calculateTargetItemIndex(
    fraction: Float,
    visibleRowCount: Int,
    totalItemsCount: Int,
    rowAnchors: List<ScrollRowAnchor>
): Int {
    if (rowAnchors.isEmpty() || totalItemsCount == 0) return 0
    val clampedFraction = fraction.coerceIn(0f, 1f)
    if (clampedFraction >= 0.999f) return totalItemsCount - 1
    val maxScrollableRow = (rowAnchors.size - visibleRowCount).coerceAtLeast(1)
    val targetRow = (clampedFraction * maxScrollableRow)
        .roundToInt()
        .coerceIn(0, rowAnchors.lastIndex)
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

