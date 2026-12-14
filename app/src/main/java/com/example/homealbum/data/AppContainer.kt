package com.example.homealbum.data

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.work.WorkManager
import com.example.homealbum.network.ServerApiService
import com.example.homealbum.workers.AutoUploadCoordinatorScheduler
import com.example.homealbum.workers.DefaultWorkCancellationManager
import com.example.homealbum.workers.DeleteScheduler
import com.example.homealbum.workers.SyncScheduler
import com.example.homealbum.workers.UploadScheduler
import com.example.homealbum.workers.WorkCancellationManager
import com.example.homealbum.workers.WorkManagerAutoUploadCoordinatorScheduler
import com.example.homealbum.workers.WorkManagerDeleteScheduler
import com.example.homealbum.workers.WorkManagerSyncScheduler
import com.example.homealbum.workers.WorkManagerUploadScheduler
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

interface AppContainer {
    val offlinePhotoRepository: PhotoRepository
    val offlineSettingsRepository: SettingsRepository
    val networkPhotoRepository: ImageScreenRepository
    val uploadQueueRepository: UploadQueueRepository
    val workManager: WorkManager
    val uploadScheduler: UploadScheduler
    val deleteScheduler: DeleteScheduler
    val mediaItemDatabase: MediaItemDatabase
    val syncScheduler: SyncScheduler
    val syncUploadCoordinator: AutoUploadCoordinatorScheduler
    val workCancellationManager: WorkCancellationManager
    val mediaLocationRepository: MediaLocationRepository
}
private val Context.dataStore by preferencesDataStore(name = "user_settings")
class DefaultAppContainer(context: Context) : AppContainer{
    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl("http://localhost")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
    private val retrofitService: ServerApiService by lazy {
        retrofit.create(ServerApiService::class.java)
    }

    override val offlinePhotoRepository: PhotoRepository by lazy {
        OfflinePhotoRepository(context = context)
    }
    override val offlineSettingsRepository: SettingsRepository by lazy {
        OfflineSettingsRepository(
            dataStore = context.dataStore,
            serverApiService = retrofitService
        )
    }
    override val networkPhotoRepository: ImageScreenRepository by lazy {
        NetworkPhotoRepository(
            serverApiService = retrofitService,
            offlineSettingsRepository = offlineSettingsRepository,
            context = context
        )
    }
    override val uploadQueueRepository: UploadQueueRepository by lazy {
        LocalUploadQueueRepository(
            mediaItemDao = mediaItemDatabase.mediaItemDao()
        )
    }
    override val workManager: WorkManager by lazy{
        WorkManager.getInstance(context)
    }
    override val uploadScheduler: UploadScheduler by lazy {
        WorkManagerUploadScheduler(workManager = workManager)
    }
    override val deleteScheduler: DeleteScheduler by lazy {
        WorkManagerDeleteScheduler(workManager = workManager)
    }
    override val mediaItemDatabase: MediaItemDatabase by lazy{
        Room.databaseBuilder<MediaItemDatabase>(context, "media_item_database")
            .setDriver(AndroidSQLiteDriver())
            .fallbackToDestructiveMigration(true)
            .build()
    }
    override val syncScheduler: SyncScheduler by lazy{
        WorkManagerSyncScheduler(workManager = workManager)
    }
    override val syncUploadCoordinator: AutoUploadCoordinatorScheduler by lazy{
        WorkManagerAutoUploadCoordinatorScheduler(workManager = workManager)
    }
    override val workCancellationManager: WorkCancellationManager by lazy {
        DefaultWorkCancellationManager(
            context = context,
            syncScheduler = syncScheduler,
            uploadScheduler = uploadScheduler,
            uploadQueueRepository = uploadQueueRepository
        )
    }
    override val mediaLocationRepository: MediaLocationRepository by lazy {
        DefaultMediaLocationRepository(
            context = context
        )
    }
}