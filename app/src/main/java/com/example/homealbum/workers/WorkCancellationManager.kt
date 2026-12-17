package com.example.homealbum.workers

import android.content.Context
import com.example.homealbum.data.UploadQueueRepository
import com.example.homealbum.model.UploadStatus

interface WorkCancellationManager {
    suspend fun cancelSyncAndUpload(showUploadCancelledNotification: Boolean)
}

class DefaultWorkCancellationManager(
    private val context: Context,
    private val syncScheduler: SyncScheduler,
    private val uploadScheduler: UploadScheduler,
    private val uploadQueueRepository: UploadQueueRepository
) : WorkCancellationManager {

    override suspend fun cancelSyncAndUpload(showUploadCancelledNotification: Boolean) {
        syncScheduler.cancelSync()
        uploadScheduler.cancelAllUploads()
        uploadQueueRepository.resetInProgressUploads(UploadStatus.NOT_UPLOADED)
        if (showUploadCancelledNotification) {
            UploadNotificationHelper.showUploadCancelledNotification(context)
        }
    }
}