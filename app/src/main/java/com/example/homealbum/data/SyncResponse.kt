package com.example.homealbum.data

data class SyncResponse(
    val missingHashes: List<String>,
    val storedFolders: Map<String, String>? = null
)