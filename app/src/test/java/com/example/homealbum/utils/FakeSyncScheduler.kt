package com.example.homealbum.utils

import androidx.work.OneTimeWorkRequest
import com.example.homealbum.model.WorkState
import com.example.homealbum.workers.SyncScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeSyncScheduler : SyncScheduler {
    var syncSchedulerCalled = false
    var cancelSyncCalled = false
    val syncStatusFlow = MutableStateFlow(WorkState.IDLE)
    override val syncStatus: Flow<WorkState> = syncStatusFlow

    override fun scheduleSync() {
        syncSchedulerCalled = true
    }

    override fun cancelSync() {
        cancelSyncCalled = true
    }

    override fun buildRequest(): OneTimeWorkRequest {
        TODO("Not yet implemented")
    }
}