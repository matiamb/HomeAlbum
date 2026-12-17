package com.example.homealbum.workers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.homealbum.HomeAlbumApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CancelWorkReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_CANCEL_WORK = "com.example.homealbum.action.CANCEL_SYNC_AND_UPLOAD"
    }

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_CANCEL_WORK) return

        val pendingResult = goAsync()
        val cancellationManager =
            (context.applicationContext as HomeAlbumApplication).container.workCancellationManager

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                cancellationManager.cancelSyncAndUpload(showUploadCancelledNotification = true)
            } finally {
                pendingResult.finish()
            }
        }
    }
}