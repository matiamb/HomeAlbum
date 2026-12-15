package com.example.homealbum.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.homealbum.HomeAlbumApplication
import com.example.homealbum.model.UploadStatus
import okio.IOException
import retrofit2.HttpException

class SyncWorker(context: Context, workerParams: WorkerParameters) : CoroutineWorker(context, workerParams) {
    private val photoRepository = (context as HomeAlbumApplication).container.networkPhotoRepository
    private val uploadQueueRepository = (context as HomeAlbumApplication).container.uploadQueueRepository
    override suspend fun doWork(): Result {
        try {
            val uriList = uploadQueueRepository.getAllUris()
            uriList.forEach { uri ->
                if (isStopped) return Result.failure()
                val hash = photoRepository.getFileHash(uri)
                if (hash != null){
                    uploadQueueRepository.updateFileHash(uri, hash)
                } else {
                    uploadQueueRepository.updateMediaItemStatusByUri(uri.toString(), UploadStatus.FAILED)
                }
            }
            val hashList = uploadQueueRepository.getAllFileHashes()
            if (hashList.isEmpty()){
                return Result.success()
            }
            if (isStopped) return Result.failure()
            val syncResponse = photoRepository.syncMediaFiles(hashList)

            if (syncResponse.missingHashes.isNotEmpty()) {
                uploadQueueRepository.updateMediaItemStatusAndFolderByHash(
                    fileHashList = syncResponse.missingHashes,
                    status = UploadStatus.NOT_UPLOADED,
                    serverFolder = null
                )
            }
            //group hashes by folder
            val hashesByFolder = syncResponse.storedFolders?.entries?.groupBy(
                keySelector = { (_, folder) -> folder },
                valueTransform = { (hash, _) -> hash }
            )

            hashesByFolder?.forEach { (folder, hashes) ->
                uploadQueueRepository.updateMediaItemStatusAndFolderByHash(
                    fileHashList = hashes,
                    status = UploadStatus.UPLOADED,
                    serverFolder = folder
                )
            }
            return Result.success()
        } catch (e: IOException){
            return Result.retry()
        } catch (e: HttpException){
            return Result.failure()
        }
    }
}