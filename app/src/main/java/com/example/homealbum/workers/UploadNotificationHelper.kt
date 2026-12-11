package com.example.homealbum.workers

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.homealbum.MainActivity
import com.example.homealbum.R

object UploadNotificationHelper {
    const val CHANNEL_ID = "Upload_notifications"


    const val NOTIFICATION_ID = 1


    const val NOTIFICATION_ID_FOREGROUND = 2


    private const val CONTENT_REQUEST_CODE = 0


    private const val CANCEL_REQUEST_CODE = 1001
    fun buildUploadNotification(context: Context, message: String?, showProgress: Boolean): Notification {

        val name = context.getString(R.string.upload_notification_channel_name)
        val description = context.getString(R.string.upload_notification_channel_description)
        val importance = NotificationManager.IMPORTANCE_HIGH
        val channel = NotificationChannel(CHANNEL_ID, name, importance)
        channel.description = description

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager?
        notificationManager?.createNotificationChannel(channel)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            CONTENT_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(context.getString(R.string.upload_status_notification_title))
            .setOnlyAlertOnce(true)
            .setContentText(message)
            .setContentIntent(pendingIntent)
            .setAutoCancel(!showProgress)

        if (showProgress) {
            val cancelIntent = Intent(context, CancelWorkReceiver::class.java).apply {
                action = CancelWorkReceiver.ACTION_CANCEL_WORK
            }
            val cancelPendingIntent = PendingIntent.getBroadcast(
                context,
                CANCEL_REQUEST_CODE,
                cancelIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            builder
                .setProgress(0, 0, true)
                .addAction(0, context.getString(R.string.cancel_btn), cancelPendingIntent)
        }

        return builder.build()
    }

    fun showUploadNotification(
        context: Context,
        message: String?,
        notificationId: Int,
        showProgress: Boolean = false
    ): Notification {
        val notification = buildUploadNotification(context, message, showProgress)
        val hasNotificationPermission =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED

        if (hasNotificationPermission) {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
        return notification
    }

    fun showUploadCancelledNotification(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID_FOREGROUND)
        showUploadNotification(
            context = context,
            message = context.getString(R.string.upload_cancelled_notification),
            notificationId = NOTIFICATION_ID,
            showProgress = false
        )
    }
}