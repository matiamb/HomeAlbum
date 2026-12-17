package com.example.homealbum.ui

import android.net.Uri
import com.example.homealbum.model.GalleryItem
import com.example.homealbum.model.MediaItem
import com.example.homealbum.model.ScrollRowAnchor
import com.example.homealbum.model.ServerConnectionStatus
import com.example.homealbum.model.WorkState

data class GalleryUiState(
    val photoList: List<MediaItem> = listOf(),
    val galleryItems: List<GalleryItem> = listOf(),
    val isRefreshing: Boolean = false,
    val syncState: WorkState = WorkState.IDLE,
    val uploadState: WorkState = WorkState.IDLE,
    val serverConnectionStatus: ServerConnectionStatus = ServerConnectionStatus.FAILED,
    val multipleSelectionSet: Set<Uri> = emptySet(),
    val rowAnchors: List<ScrollRowAnchor> = emptyList(),
) {
    val syncInProgress: Boolean
        get() = syncState != WorkState.IDLE
    val uploadInProgress: Boolean
        get() = uploadState != WorkState.IDLE
    val hasActiveWork: Boolean
        get() = syncInProgress || uploadInProgress
}