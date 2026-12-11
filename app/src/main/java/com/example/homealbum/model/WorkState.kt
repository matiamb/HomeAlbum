package com.example.homealbum.model

import androidx.work.WorkInfo

enum class WorkState {
    IDLE,
    RUNNING,
    QUEUED
}

fun List<WorkInfo>.toWorkState(): WorkState = when {
        any { it.state == WorkInfo.State.RUNNING } -> WorkState.RUNNING
        any { it.state == WorkInfo.State.ENQUEUED } -> WorkState.QUEUED
        else -> WorkState.IDLE
    }
