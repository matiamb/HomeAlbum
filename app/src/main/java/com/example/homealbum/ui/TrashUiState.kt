package com.example.homealbum.ui

import android.net.Uri
import com.example.homealbum.model.TrashedMediaItem

data class TrashUiState(
    val trashedFilesList: List<TrashedMediaItem> = emptyList(),
    val isRefreshing: Boolean = false,
    val multipleSelectionSet: Set<Uri> = emptySet()
)