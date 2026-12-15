package com.example.homealbum.workers

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import androidx.annotation.OptIn
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import androidx.media3.common.util.Log
import androidx.media3.common.util.UnstableApi
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkInfo
import androidx.work.WorkerParameters
import com.example.homealbum.HomeAlbumApplication
import com.example.homealbum.MainActivity
import com.example.homealbum.R
import com.example.homealbum.model.UploadStatus
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import kotlin.time.Duration.Companion.milliseconds

class UploadWorker(context: Context, workerParams: WorkerParameters) : CoroutineWorker(context, workerParams){
    companion object {
        const val WORKER_ID = "worker_id"
        const val NOTIFICATION_ID = 1
        const val NOTIFICATION_ID_FOREGROUND = 2
        const val JOB_TYPE = "job_type"
    }
    private val networkPhotoRepository = (context as HomeAlbumApplication).container.networkPhotoRepository
    private val uploadQueueRepository = (context as HomeAlbumApplication).container.uploadQueueRepository
    private val offlinePhotoRepository = (context as HomeAlbumApplication).container.offlinePhotoRepository
    private val settingsRepository = (context as HomeAlbumApplication).container.offlineSettingsRepository
    private val isCancelledByApp: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            stopReason == WorkInfo.STOP_REASON_CANCELLED_BY_APP

    @RequiresApi(Build.VERSION_CODES.Q)
    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    override suspend fun doWork(): Result {
        val workerId = inputData.getString(WORKER_ID) ?: return Result.failure()
        val jobType = inputData.getString(JOB_TYPE) ?: return Result.failure()

        if (jobType == MANUAL_UPLOAD_TAG){
            val cleanupItems = uploadQueueRepository.getPendingUploads(UploadStatus.UPLOADING, workerId)
            val cleanupUris = mutableListOf<Uri>()
            for ((uri) in cleanupItems){
                cleanupUris.add(uri.toUri())
            }
            uploadQueueRepository.cleanUpStuckFilesByWorker(cleanupUris, UploadStatus.PENDING, workerId)
            setForeground(getForegroundInfo())
        }
        if (jobType == AUTOMATIC_UPLOAD_TAG){
            val userSettings = settingsRepository.userSettingsFlow.first()
            if (!userSettings.isBackupEnabled || !userSettings.isAutomaticBackupEnabled){
                return Result.success()
            } else {
                val updatedItemsList = offlinePhotoRepository.getLocalPhotos()
                uploadQueueRepository.addMediaItemsToDb(updatedItemsList)
                uploadQueueRepository.prepareFilesForAutoUpload(UploadStatus.PENDING, workerId)
            }
        }
        val uriList = uploadQueueRepository.getPendingUploads(UploadStatus.PENDING, workerId)
        val tempTotalFiles = uriList.size
        var tempSuccessFiles = 0
        var statusChanged = false
        if (uriList.isEmpty()){
            UploadNotificationHelper.showUploadNotification(applicationContext,
                applicationContext.getString(R.string.all_up_to_date_autoupload_worker_notification),
                NOTIFICATION_ID)
            return Result.success()
        }
        val notificationId = if (jobType == MANUAL_UPLOAD_TAG){
            NOTIFICATION_ID_FOREGROUND
        } else {
            NOTIFICATION_ID
        }
        //setForeground(getForegroundInfo())
        if (jobType == AUTOMATIC_UPLOAD_TAG){
            UploadNotificationHelper.showUploadNotification(
                applicationContext,
                applicationContext.getString(R.string.starting_upload),
                NOTIFICATION_ID,
                showProgress = true
            )
        }
        for ((uri1, fileHash) in uriList){
            if (isStopped){
                return if (isCancelledByApp) {
                    Result.failure()
                } else {
                    Result.retry()
                }
            }
            uploadQueueRepository.updateMediaItemStatus(uri = uri1.toUri(), status = UploadStatus.UPLOADING, workerId = workerId)
            statusChanged = false
            try {
                val serverResponse = if (fileHash == null){
                    networkPhotoRepository.uploadPhoto(uri1)
                } else {
                    networkPhotoRepository.uploadPhoto(uri1, fileHash)
                }
                if (serverResponse.serverResponse != null && serverResponse.serverResponse!!.isSuccessful){
                    uploadQueueRepository.updateMediaItemStatus(
                        uri = uri1.toUri(),
                        status = UploadStatus.UPLOADED,
                        fileHash = serverResponse.fileHash,
                        workerId = workerId,
                        serverFolder = serverResponse.serverFolder)
                    statusChanged = true
                    tempSuccessFiles++
                    if (!isStopped){
                        UploadNotificationHelper.showUploadNotification(
                            applicationContext,
                            "$tempSuccessFiles of $tempTotalFiles uploaded",
                            notificationId,
                            true
                        )
                    }
                } else {
                    if (!isStopped){
                        UploadNotificationHelper.showUploadNotification(
                            applicationContext,
                            applicationContext.getString(R.string.file_could_not_be_uploaded) + "${
                                serverResponse.serverResponse!!.errorBody()?.string()
                            }",
                            notificationId,
                            true
                        )
                    }
                    uploadQueueRepository.updateMediaItemStatus(uri = uri1.toUri(), status = UploadStatus.FAILED,workerId = workerId)
                    statusChanged = true
                }
            } catch (e: IOException){
                if (isStopped && isCancelledByApp) {
                    return Result.failure()
                }
                uploadQueueRepository.updateMediaItemStatus(uri1.toUri(), UploadStatus.PENDING, workerId = workerId)
                statusChanged = true
                return Result.retry()
            } finally {
                if (!statusChanged) {
                    withContext(NonCancellable) {
                        withTimeoutOrNull(1000.milliseconds) {
                            val targetStatus = when {
                                isStopped && isCancelledByApp ->
                                    UploadStatus.NOT_UPLOADED
                                isStopped -> UploadStatus.PENDING
                                else -> UploadStatus.FAILED
                            }
                            uploadQueueRepository.updateMediaItemStatus(uri1.toUri(), targetStatus, workerId = workerId)
                        }
                    }
                }
                if (isStopped) {
                    if (!isCancelledByApp ||
                        notificationId == UploadNotificationHelper.NOTIFICATION_ID_FOREGROUND
                    ) {
                        NotificationManagerCompat.from(applicationContext).cancel(notificationId)
                    }
                }
            }
        }
        if (isStopped) {
            return Result.failure()
        }
        val totalFiles = uploadQueueRepository.getMediaItemsByWorker(workerId)
        val successFiles = uploadQueueRepository.getPendingUploads(UploadStatus.UPLOADED, workerId)
        return if(totalFiles.isNotEmpty() && successFiles.size.toDouble()/totalFiles.size.toDouble() >= 0.5){
            UploadNotificationHelper.showUploadNotification(
                context = applicationContext,
                message = "Upload completed: ${successFiles.size} of ${totalFiles.size} uploaded",
                notificationId = NOTIFICATION_ID)
            Result.success()
        } else {
            UploadNotificationHelper.showUploadNotification(
                context = applicationContext,
                message = "Warning. Only ${successFiles.size} of ${totalFiles.size} uploaded",
                notificationId = NOTIFICATION_ID)
            Result.failure()
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    override suspend fun getForegroundInfo(): ForegroundInfo {
        return ForegroundInfo(
            NOTIFICATION_ID_FOREGROUND,
            UploadNotificationHelper.showUploadNotification(applicationContext, "Upload in progress", NOTIFICATION_ID_FOREGROUND, true),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        )
    }
}