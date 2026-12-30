package com.example.di

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.example.R

object NotificationChannels {
    const val RECORDING_CHANNEL_ID = "recording_active_channel"
    const val CALL_ALERT_CHANNEL_ID = "incoming_call_alert_channel"
    const val RECORDING_NOTIFICATION_ID = 1001
    const val CALL_ALERT_NOTIFICATION_ID = 1002
}

fun createAppNotificationChannels(app: Application) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val manager = app.getSystemService(NotificationManager::class.java) ?: return

        val recordingChannel = NotificationChannel(
            NotificationChannels.RECORDING_CHANNEL_ID,
            app.getString(R.string.channel_recording_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = app.getString(R.string.channel_recording_desc)
            setShowBadge(false)
        }

        val callAlertChannel = NotificationChannel(
            NotificationChannels.CALL_ALERT_CHANNEL_ID,
            app.getString(R.string.channel_call_alert_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = app.getString(R.string.channel_call_alert_desc)
            enableVibration(true)
            setShowBadge(true)
        }

        manager.createNotificationChannel(recordingChannel)
        manager.createNotificationChannel(callAlertChannel)
    }
}
