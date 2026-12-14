package com.example.homealbum.model

import android.graphics.Bitmap
import android.net.Uri

const val NO_LOCATION_LABEL = ""

data class MediaItem(
    val uri: Uri,
    val isVideo: Boolean,
    val dateTaken: Long,
    val thumbnail: Bitmap?,
    val uploadStatus: UploadStatus = UploadStatus.NOT_UPLOADED,
    val locationLabel: String? = null
)