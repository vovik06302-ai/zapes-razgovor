package com.example.receiver

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.TelephonyManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.CallRecorderApp
import com.example.MainActivity
import com.example.R
import com.example.data.model.CallDirection
import com.example.data.model.RecordingMode
import com.example.di.NotificationChannels
import com.example.service.CallRecordingService
import com.example.util.CallBlockEvaluator
import com.example.util.CallIdentityResolver
import com.example.util.CallRuleEvaluator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class CallStateReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        val stateExtra = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
        val app = context.applicationContext as? CallRecorderApp ?: return
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val normalizedState = when (stateExtra) {
                    TelephonyManager.EXTRA_STATE_RINGING -> "RINGING"
                    TelephonyManager.EXTRA_STATE_OFFHOOK -> "OFFHOOK"
                    TelephonyManager.EXTRA_STATE_IDLE -> "IDLE"
                    else -> stateExtra
                }
                app.container.settingsRepository.recordCallStateEvent(normalizedState)

                val settings = app.container.settingsRepository.getSnapshot()
                val notificationManager = context.getSystemService(NotificationManager::class.java)
                val live = app.container.recordingStateHolder.state.value

                if (normalizedState == "IDLE") {
                    notificationManager?.cancel(NotificationChannels.CALL_ALERT_NOTIFICATION_ID)
                    if (live.isRecording && live.autoStarted) {
                        CallRecordingService.stop(context)
                    }
                    return@launch
                }

                if (!settings.consentAccepted) {
                    return@launch
                }

                if (!settings.autoTriggerEnabled || settings.recordingMode == RecordingMode.MANUAL_ONLY) {
                    return@launch
                }

                if (live.isRecording) {
                    return@launch
                }

                val identity = CallIdentityResolver.resolve(app, settings)
                val blocked = app.container.blockedCallerRepository.getEnabledOnce()
                val shouldBlock = CallBlockEvaluator.shouldBlock(
                    blockingEnabled = settings.callBlockingEnabled,
                    phoneNumber = identity.phoneNumber,
                    callerNames = identity.callerNames(),
                    blocked = blocked
                )
                if (shouldBlock && normalizedState == "RINGING") {
                    notificationManager?.cancel(NotificationChannels.CALL_ALERT_NOTIFICATION_ID)
                    return@launch
                }

                val rules = app.container.phoneRuleRepository.getAllOnce()
                val shouldRecord = CallRuleEvaluator.shouldAutoRecord(
                    consentAccepted = settings.consentAccepted,
                    autoTriggerEnabled = settings.autoTriggerEnabled,
                    mode = settings.recordingMode,
                    phoneNumber = identity.phoneNumber,
                    rules = rules
                )

                val hasMic = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED

                val direction = if (normalizedState == "RINGING") {
                    CallDirection.INCOMING
                } else {
                    CallDirection.OUTGOING
                }

                if (shouldRecord && hasMic && normalizedState == "OFFHOOK") {
                    notificationManager?.cancel(NotificationChannels.CALL_ALERT_NOTIFICATION_ID)
                    CallRecordingService.start(
                        context = context,
                        contactName = identity.contactName,
                        phoneNumber = identity.phoneNumber,
                        direction = direction,
                        autoStarted = true
                    )
                    return@launch
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val hasPostNotif = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!hasPostNotif) return@launch
                }

                val title = if (normalizedState == "RINGING") {
                    context.getString(R.string.notif_incoming_call_title)
                } else {
                    context.getString(R.string.notif_offhook_call_title)
                }
                val body = when {
                    shouldRecord -> context.getString(R.string.notif_call_text_wait_offhook)
                    settings.recordingMode == RecordingMode.SELECTED_ONLY ->
                        context.getString(R.string.notif_call_text_selected)
                    settings.recordingMode == RecordingMode.EXCLUDE_LIST ->
                        context.getString(R.string.notif_call_text_exclude)
                    else -> context.getString(R.string.notif_call_text_all)
                }

                val openIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(MainActivity.EXTRA_FROM_CALL_EVENT, true)
                    putExtra(MainActivity.EXTRA_CALL_DIRECTION, direction.name)
                    putExtra(MainActivity.EXTRA_CALL_NUMBER, identity.phoneNumber)
                    putExtra(MainActivity.EXTRA_CALL_NAME, identity.contactName)
                }
                val pendingOpen = PendingIntent.getActivity(
                    context,
                    2001,
                    openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val notification = NotificationCompat.Builder(context, NotificationChannels.CALL_ALERT_CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.sym_call_incoming)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setCategory(NotificationCompat.CATEGORY_CALL)
                    .setAutoCancel(true)
                    .setContentIntent(pendingOpen)
                    .addAction(
                        0,
                        context.getString(R.string.notif_call_action_open_record),
                        pendingOpen
                    )
                    .build()

                notificationManager?.notify(
                    NotificationChannels.CALL_ALERT_NOTIFICATION_ID,
                    notification
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
