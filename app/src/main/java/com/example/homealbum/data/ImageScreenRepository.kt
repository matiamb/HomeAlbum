package com.example.homealbum.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.net.toUri
import com.example.homealbum.model.FileToUpload
import com.example.homealbum.model.UploadResult
import com.example.homealbum.network.ServerApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody
import okio.BufferedSink
import okio.source
import retrofit2.Response
import java.io.IOException
import java.security.MessageDigest
import java.security.NoSuchAlgorithmException

interface ImageScreenRepository {
    suspend fun checkIfPhotoExist(uri: Uri): Response<ResponseBody>
    suspend fun uploadPhoto(fileUriString: String, fileHash: String? = null): UploadResult
    suspend fun deleteMediaFile(uriList: List<Uri>): Response<ResponseBody>
    suspend fun uploadMultipleFiles(uriList: List<Uri>): Response<ResponseBody>
    suspend fun syncMediaFiles(fileHashList: List<String>): List<String>
    suspend fun getFileHash(uri: Uri): String?
}

class NetworkPhotoRepository(
    private val serverApiService: ServerApiService,
    private val offlineSettingsRepository: SettingsRepository,
    private val context: Context
) : ImageScreenRepository{

    override suspend fun checkIfPhotoExist(uri: Uri): Response<ResponseBody> = withContext(Dispatchers.IO){
        val fileHash = getFileHash(uri)
        val settings = offlineSettingsRepository.userSettingsFlow.first()
        val serverIp = settings.serverIp
        val dynamicUrl = serverIp.trimEnd('/')
        val endpoint = "http://$dynamicUrl/api/v1/media/exists"
        serverApiService.checkIfPhotoExist(endpoint, fileHash)
    }

    override suspend fun uploadPhoto(
        fileUriString: String,
        fileHash: String?
    ): UploadResult = withContext(Dispatchers.IO){
        val fileUri = fileUriString.toUri()
        val settings = offlineSettingsRepository.userSettingsFlow.first()
        val serverIp = settings.serverIp
        val folderName = settings.serverFolderName
        val fileHash = fileHash ?: getFileHash(fileUri)
        if (serverIp.isBlank()){
            throw IllegalArgumentException("Please enter a valid ip")
        }
        val dynamicUrl = serverIp.trimEnd('/')
        val endpoint = "http://$dynamicUrl/api/v1/media/upload"
        val contentResolver = context.contentResolver
        val mimeType = contentResolver.getType(fileUri) ?: "application/octet_stream"
        val fileName = getFileNameFromUri(context, fileUri) ?: "unnamed_file"
        val folderRequestBody = folderName.toRequestBody("text/plain".toMediaTypeOrNull())


        val mediaRequestBody = object : RequestBody() {
            override fun contentType(): MediaType? = mimeType.toMediaTypeOrNull()

            override fun writeTo(sink: BufferedSink) {
                contentResolver.openInputStream(fileUri)?.use { inputStream ->
                    sink.writeAll(inputStream.source())
                }
            }

        }
        val filePart = MultipartBody.Part.createFormData("file", fileName, mediaRequestBody)
        val uploadResult = UploadResult(fileHash, null, folderName)
        uploadResult.serverResponse = serverApiService.uploadPhoto(
            file = filePart,
            savedUrl = endpoint,
            fileHash = fileHash,
            folderName = folderRequestBody
        )
        uploadResult
    }

    override suspend fun deleteMediaFile(uriList: List<Uri>): Response<ResponseBody> = withContext(Dispatchers.IO) {
        val serverIp = offlineSettingsRepository.userSettingsFlow.first().serverIp
        val endpoint = "http://$serverIp/api/v1/media/delete"
        val hashList = mutableListOf<String?>()
        for (uri in uriList){
            hashList.add(getFileHash(uri))
        }
        serverApiService.deleteMediaFile(endpoint, hashList)
    }

    override suspend fun uploadMultipleFiles(uriList: List<Uri>) = withContext(Dispatchers.IO){
        val settings = offlineSettingsRepository.userSettingsFlow.first()
        val serverIp = settings.serverIp
        val folderName = settings.serverFolderName
        val fileToUploadList = mutableListOf<FileToUpload>()
        val folderRequestBody = folderName.toRequestBody("text/plain".toMediaTypeOrNull())

        val dynamicUrl = serverIp.trimEnd('/')
        val endpoint = "http://$dynamicUrl/api/v1/media/multipleUpload"
        if (serverIp.isBlank()){
            throw IllegalArgumentException("Please enter a valid ip")
        }
        for (uri in uriList){
            val fileHash = getFileHash(uri)
            val contentResolver = context.contentResolver
            val mimeType = contentResolver.getType(uri) ?: "application/octet_stream"
            val fileName = getFileNameFromUri(context, uri) ?: "unnamed_file"

            val mediaRequestBody = object : RequestBody() {
                override fun contentType(): MediaType? = mimeType.toMediaTypeOrNull()

                override fun writeTo(sink: BufferedSink) {
                    contentResolver.openInputStream(uri)?.use { inputStream ->
                        sink.writeAll(inputStream.source())
                    }
                }

            }
            val filePart = MultipartBody.Part.createFormData("file", fileName, mediaRequestBody)
            fileToUploadList.add(
                FileToUpload(
                    filePart = filePart,
                    fileHash = fileHash!!
                )
            )
        }
        val files = fileToUploadList.map { it.filePart }
        val hashes = fileToUploadList.map { it.fileHash }
        serverApiService.uploadMultipleFiles(
            fileList = files,
            savedUrl = endpoint,
            fileHashList = hashes,
            folderName = folderRequestBody
        )
    }

    override suspend fun syncMediaFiles(fileHashList: List<String>): List<String> = withContext(Dispatchers.IO){
        val settings = offlineSettingsRepository.userSettingsFlow.first()
        val serverIp = settings.serverIp
        val dynamicUrl = serverIp.trimEnd('/')
        val endpoint = "http://$dynamicUrl/api/v1/media/sync"
        val syncRequest = SyncRequest(fileHashList)
        val serverResponse = serverApiService.syncFiles(endpoint, syncRequest)
        serverResponse.missingHashes
    }
    private fun getFileNameFromUri(
        context: Context,
        uri: Uri
    ): String?{
        val cursor = context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )

        cursor?.use {
            if (it.moveToFirst()){
                val index = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index != -1){
                    return it.getString(index)
                }
            }
        }
        return null
    }
    override suspend fun getFileHash(uri: Uri): String?{
        return withContext(Dispatchers.IO){
            try {
                val digest = MessageDigest.getInstance("SHA-256")
                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    val buffer = ByteArray(8 * 1024)
                    var bytesRead: Int
                    while (inputStream.read(buffer).also { bytesRead = it } != -1){
                        ensureActive()
                        digest.update(buffer, 0, bytesRead)
                    }
                }
                val hashBytes = digest.digest()
                hashBytes.joinToString(""){"%02x".format(it)}
            } catch (e: IOException){
                null
            } catch (e: SecurityException){
                null
            } catch (e: NoSuchAlgorithmException){
                null
            }
        }
    }

}