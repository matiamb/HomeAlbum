package com.example.homealbum.model

data class TrashedMediaItem(
    val mediaItem: MediaItem,
    val daysRemaining: Int? = null,
    val dateExpiresSeconds: Long? = null
)