package com.example.homealbum.utils

import com.example.homealbum.workers.WorkCancellationManager

class FakeWorkCancellationManager : WorkCancellationManager {
    var cancelCalled = false
    var lastShowUploadCancelledNotification: Boolean? = null

    override suspend fun cancelSyncAndUpload(showUploadCancelledNotification: Boolean) {
        cancelCalled = true
        lastShowUploadCancelledNotification = showUploadCancelledNotification
    }
}
