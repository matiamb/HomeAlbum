package com.example.homealbum.model

data class UserSettings(
    val serverIp: String,
    val serverFolderName: String,
    val isBackupEnabled: Boolean,
    val allowUploadMobileData: Boolean,
    val isAutomaticBackupEnabled: Boolean,
    val autoUploadFrequency: AutoUploadFrequency = AutoUploadFrequency.DAILY
)