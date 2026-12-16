package com.example.homealbum.ui

import android.net.Uri
import androidx.activity.result.IntentSenderRequest
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.homealbum.HomeAlbumApplication
import com.example.homealbum.data.PhotoRepository
import com.example.homealbum.model.TrashedMediaItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import kotlin.math.ceil

class TrashViewModel(
    private val photoRepository: PhotoRepository,
    private val currentTimeMillis: () -> Long = System::currentTimeMillis
) : ViewModel() {
    private val _trashUiState = MutableStateFlow(TrashUiState())
    val trashUiState: StateFlow<TrashUiState> = _trashUiState.asStateFlow()

    fun loadTrashedFiles(){
        viewModelScope.launch {
            try {
                _trashUiState.update {
                    it.copy(isRefreshing = true)
                }
                val trashedFilesList = photoRepository.getTrashedFiles()
                val now = currentTimeMillis()
                val trashedItems =trashedFilesList.map { item ->
                    TrashedMediaItem(
                        mediaItem = item,
                        daysRemaining = calculateDaysRemaining(
                            dateExpiresSeconds = null,
                            nowMillis = now
                        )
                    )
                }
                _trashUiState.update {
                    it.copy(
                        isRefreshing = false,
                        trashedFilesList = trashedItems )
                }
            } catch (e: SecurityException){
                _trashUiState.update {
                    it.copy(isRefreshing = false)
                }
            }
        }
    }
    fun enableMultipleSelection(uri: Uri){
        if (trashUiState.value.multipleSelectionSet.contains(uri)){
            _trashUiState.update {
                it.copy( multipleSelectionSet = it.multipleSelectionSet - uri)
            }
        } else {
            _trashUiState.update {
                it.copy(multipleSelectionSet = it.multipleSelectionSet + uri)
            }
        }
    }
    fun clearMultipleSelection(){
        _trashUiState.update {
            it.copy(multipleSelectionSet = emptySet())
        }
    }
    fun restoreFiles(onIntentReady: (IntentSenderRequest) -> Unit){
        viewModelScope.launch {
            try {
                val intentSenderRequest = photoRepository.restoreFiles(trashUiState.value.multipleSelectionSet)
                if (intentSenderRequest != null){
                    onIntentReady(intentSenderRequest)
                }
            } catch (e: SecurityException){

            }
        }
    }
    private fun calculateDaysRemaining(
        dateExpiresSeconds: Long?,
        nowMillis: Long
    ): Int? {
        if (dateExpiresSeconds == null || dateExpiresSeconds <= 0L) return null

        val expiresMillis = dateExpiresSeconds * 1000L
        val remainingMillis = expiresMillis - nowMillis
        if (remainingMillis <= 0L) return 0

        val millisPerDay = TimeUnit.DAYS.toMillis(1).toDouble()
        return ceil(remainingMillis / millisPerDay).toInt()
    }
    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = (this[APPLICATION_KEY] as HomeAlbumApplication)
                val photoRepository = application.container.offlinePhotoRepository
                TrashViewModel(
                    photoRepository = photoRepository
                )
            }
        }
    }
    init {
        loadTrashedFiles()
    }
}