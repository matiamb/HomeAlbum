package com.example.homealbum.model

enum class AutoUploadFrequency(val intervalHours: Long) {
    TWICE_A_DAY(12L),
    DAILY(24L),
    THREE_DAYS(72L),
    WEEKLY(168L)
}