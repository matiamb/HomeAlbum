package com.example.homealbum.model

import java.time.LocalDate

const val GALLERY_GRID_COLUMNS = 3
data class ScrollRowAnchor(
    val firstItemIndex: Int,
    val date: LocalDate
)