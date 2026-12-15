package com.example.homealbum.model

import android.net.Uri

data class StoredMediaInfo(
    val uri: Uri,
    val uploadStatus: UploadStatus,
    val locationLabel: String? = null,
    val serverFolder: String? = null
)