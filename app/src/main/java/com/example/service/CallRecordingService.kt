package com.example.service

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.MediaRecorder
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.CallRecorderApp
import com.example.MainActivity
import com.example.R
import com.example.data.local.RecordingEntity
import com.example.data.model.AppSettings
import com.example.data.model.CallDirection
import com.example.di.NotificationChannels
import com.example.util.FormatUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sqrt

class CallRecordingService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var mediaRecorder: MediaRecorder? = null
    private var tickerJob: Job? = null

    private var currentFile: File? = null
    private var currentContactName: String = ""
    private var currentPhoneNumber: String = ""
    private var currentDirection: CallDirection = CallDirection.MANUAL
    private var currentFormatName: String = "M4A"
    private var startedTimestampMillis: Long = 0L
    private var activeElapsedMillis: Long = 0L
    private var lastTickMillis: Long = 0L
    private var isPaused: Boolean = false
    private val collectedAmplitudes = mutableListOf<Float>()

    private val container
        get() = (application as CallRecorderApp).container

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val name = intent.getStringExtra(EXTRA_CONTACT_NAME).orEmpty()
                val phone = intent.getStringExtra(EXTRA_PHONE_NUMBER).orEmpty()
                val dir = CallDirection.fromName(
                    intent.getStringExtra(EXTRA_DIRECTION) ?: CallDirection.MANUAL.name
                )
                startRecording(
                    contactName = name,
                    phoneNumber = phone,
                    direction = dir,
                    autoStarted = intent.getBooleanExtra(EXTRA_AUTO_STARTED, false)
                )
            }
            ACTION_PAUSE_RESUME -> togglePauseResume()
            ACTION_UPDATE_METADATA -> {
                currentContactName = intent.getStringExtra(EXTRA_CONTACT_NAME).orEmpty()
                currentPhoneNumber = intent.getStringExtra(EXTRA_PHONE_NUMBER).orEmpty()
                currentDirection = CallDirection.fromName(
                    intent.getStringExtra(EXTRA_DIRECTION) ?: currentDirection.name
                )
                container.recordingStateHolder.updateActiveMetadata(
                    currentContactName,
                    currentPhoneNumber,
                    currentDirection
                )
                updateNotification()
            }
            ACTION_STOP -> stopAndSaveRecording()
            else -> stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun startRecording(
        contactName: String,
        phoneNumber: String,
        direction: CallDirection,
        autoStarted: Boolean
    ) {
        if (mediaRecorder != null) return

        val hasMic = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMic) {
            container.recordingStateHolder.setStopped(
                errorMessage = "Предоставьте доступ к микрофону для записи разговоров."
            )
            stopSelf()
            return
        }

        // Cancel any incoming call alert notification
        getSystemService(NotificationManager::class.java)
            ?.cancel(NotificationChannels.CALL_ALERT_NOTIFICATION_ID)

        currentContactName = contactName.trim()
        currentPhoneNumber = phoneNumber.trim()
        currentDirection = direction

        val notification = buildNotification(isPaused = false, elapsedMs = 0L)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                NotificationChannels.RECORDING_NOTIFICATION_ID,
                notification,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                } else {
                    0
                }
            )
        } else {
            startForeground(NotificationChannels.RECORDING_NOTIFICATION_ID, notification)
        }

        serviceScope.launch {
            val settings = container.settingsRepository.getSnapshot()
            if (!settings.consentAccepted) {
                container.recordingStateHolder.setStopped(
                    errorMessage = "Сначала подтвердите согласие на запись разговоров."
                )
                stopForegroundCompat()
                stopSelf()
                return@launch
            }
            val dir = container.recordingRepository.recordingsDir
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val outputFile = File(dir, "rec_${stamp}.${settings.audioFormat.extension}")

            val recorder = createAndStartRecorder(settings, outputFile)
            if (recorder == null) {
                if (outputFile.exists()) outputFile.delete()
                container.recordingStateHolder.setStopped(
                    errorMessage = "Не удалось запустить аудиозапись на этом устройстве."
                )
                stopForegroundCompat()
                stopSelf()
                return@launch
            }

            mediaRecorder = recorder
            currentFile = outputFile
            currentFormatName = settings.audioFormat.name
            startedTimestampMillis = System.currentTimeMillis()
            activeElapsedMillis = 0L
            lastTickMillis = System.currentTimeMillis()
            isPaused = false
            collectedAmplitudes.clear()

            container.recordingStateHolder.setStarted(
                contactName = currentContactName,
                phoneNumber = currentPhoneNumber,
                direction = currentDirection,
                autoStarted = autoStarted
            )

            if (settings.vibrateOnStart) {
                vibrateBriefly()
            }

            startAmplitudeTicker()
        }
    }

    private fun createAndStartRecorder(settings: AppSettings, outputFile: File): MediaRecorder? {
        val candidateSources = listOf(
            settings.audioSource.mediaSource,
            MediaRecorder.AudioSource.MIC
        ).distinct()

        for (source in candidateSources) {
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(this)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            try {
                recorder.setAudioSource(source)
                recorder.setOutputFormat(settings.audioFormat.outputFormat)
                recorder.setAudioEncoder(settings.audioFormat.audioEncoder)
                if (settings.audioFormat.extension == "m4a") {
                    recorder.setAudioEncodingBitRate(settings.audioQuality.bitRate)
                    recorder.setAudioSamplingRate(settings.audioQuality.sampleRate)
                    recorder.setAudioChannels(1)
                }
                recorder.setOutputFile(outputFile.absolutePath)
                recorder.prepare()
                recorder.start()
                return recorder
            } catch (_: Exception) {
                runCatching { recorder.release() }
            }
        }
        return null
    }

    private fun startAmplitudeTicker() {
        tickerJob?.cancel()
        var notifTickCounter = 0
        tickerJob = serviceScope.launch {
            while (isActive && mediaRecorder != null) {
                delay(120L)
                if (isPaused) {
                    lastTickMillis = System.currentTimeMillis()
                    continue
                }
                val now = System.currentTimeMillis()
                activeElapsedMillis += (now - lastTickMillis).coerceAtLeast(0L)
                lastTickMillis = now

                val rawAmp = runCatching { mediaRecorder?.maxAmplitude ?: 0 }.getOrDefault(0)
                val normalized = sqrt((rawAmp / 32767f).coerceIn(0f, 1f)).coerceIn(0.1f, 1f)
                synchronized(collectedAmplitudes) {
                    if (collectedAmplitudes.size < 2000) {
                        collectedAmplitudes.add(normalized)
                    }
                }
                container.recordingStateHolder.updateTick(activeElapsedMillis, normalized)

                notifTickCounter++
                if (notifTickCounter % 8 == 0) {
                    updateNotification()
                }
            }
        }
    }

    private fun togglePauseResume() {
        val recorder = mediaRecorder ?: return
        try {
            if (!isPaused) {
                recorder.pause()
                isPaused = true
            } else {
                lastTickMillis = System.currentTimeMillis()
                recorder.resume()
                isPaused = false
            }
            container.recordingStateHolder.setPaused(isPaused)
            updateNotification()
        } catch (_: Exception) {
            // Device/source may not support pause/resume cleanly
        }
    }

    private fun stopAndSaveRecording() {
        tickerJob?.cancel()
        tickerJob = null

        val recorder = mediaRecorder
        mediaRecorder = null

        val file = currentFile
        currentFile = null

        val finalDuration = activeElapsedMillis
        val savedTimestamp = if (startedTimestampMillis > 0L) startedTimestampMillis else System.currentTimeMillis()
        val contactName = currentContactName
        val phoneNumber = currentPhoneNumber
        val direction = currentDirection
        val formatName = currentFormatName
        val waveformString = buildDownsampledWaveform()

        serviceScope.launch {
            var stopSucceeded = true
            if (recorder != null) {
                try {
                    recorder.stop()
                } catch (_: Exception) {
                    stopSucceeded = false
                } finally {
                    runCatching { recorder.release() }
                }
            }

            if (file != null && file.exists() && file.length() > 0L && (stopSucceeded || file.length() > 1024L)) {
                val entity = RecordingEntity(
                    contactName = contactName,
                    phoneNumber = phoneNumber,
                    direction = direction.name,
                    timestampMillis = savedTimestamp,
                    durationMillis = finalDuration.coerceAtLeast(1000L),
                    filePath = file.absolutePath,
                    fileSizeBytes = file.length(),
                    audioFormat = formatName,
                    isFavorite = false,
                    note = "",
                    waveformSamples = waveformString
                )
                val insertedId = container.recordingRepository.insert(entity)
                container.recordingStateHolder.setStopped(savedRecordingId = insertedId)
            } else {
                if (file != null && file.exists()) {
                    runCatching { file.delete() }
                }
                container.recordingStateHolder.setStopped(
                    errorMessage = if (recorder != null) "Запись получилась слишком короткой и не была сохранена." else null
                )
            }

            stopForegroundCompat()
            stopSelf()
        }
    }

    private fun buildDownsampledWaveform(targetBars: Int = 48): String {
        val snapshot = synchronized(collectedAmplitudes) { collectedAmplitudes.toList() }
        if (snapshot.isEmpty()) return ""
        val buckets = List(targetBars) { idx ->
            val start = (idx * snapshot.size) / targetBars
            val end = (((idx + 1) * snapshot.size) / targetBars).coerceAtLeast(start + 1).coerceAtMost(snapshot.size)
            val slice = snapshot.subList(start.coerceAtMost(snapshot.lastIndex), end)
            val avg = slice.average().toFloat().coerceIn(0.1f, 1f)
            String.format(Locale.US, "%.2f", avg)
        }
        return buckets.joinToString(",")
    }

    private fun buildNotification(isPaused: Boolean, elapsedMs: Long): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, CallRecordingService::class.java).apply { action = ACTION_STOP }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pauseResumeIntent = Intent(this, CallRecordingService::class.java).apply { action = ACTION_PAUSE_RESUME }
        val pauseResumePendingIntent = PendingIntent.getService(
            this,
            2,
            pauseResumeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isPaused) {
            getString(R.string.notif_recording_paused_title)
        } else {
            getString(R.string.notif_recording_title)
        }
        val targetLabel = currentContactName.ifBlank { currentPhoneNumber.ifBlank { currentDirection.labelRu } }
        val text = "$targetLabel · ${FormatUtils.formatDuration(elapsedMs)}"

        return NotificationCompat.Builder(this, NotificationChannels.RECORDING_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentPendingIntent)
            .addAction(
                0,
                getString(if (isPaused) R.string.notif_recording_resume else R.string.notif_recording_pause),
                pauseResumePendingIntent
            )
            .addAction(0, getString(R.string.notif_recording_stop), stopPendingIntent)
            .build()
    }

    private fun updateNotification() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.notify(
            NotificationChannels.RECORDING_NOTIFICATION_ID,
            buildNotification(isPaused = isPaused, elapsedMs = activeElapsedMillis)
        )
    }

    private fun vibrateBriefly() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(VibratorManager::class.java)
                vm?.defaultVibrator?.vibrate(
                    VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val v = getSystemService(VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v?.vibrate(VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    v?.vibrate(45L)
                }
            }
        }
    }

    private fun stopForegroundCompat() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
    }

    override fun onDestroy() {
        tickerJob?.cancel()
        mediaRecorder?.let {
            runCatching { it.stop() }
            runCatching { it.release() }
        }
        mediaRecorder = null
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.example.action.RECORD_START"
        const val ACTION_PAUSE_RESUME = "com.example.action.RECORD_PAUSE_RESUME"
        const val ACTION_UPDATE_METADATA = "com.example.action.RECORD_UPDATE_META"
        const val ACTION_STOP = "com.example.action.RECORD_STOP"

        const val EXTRA_CONTACT_NAME = "extra_contact_name"
        const val EXTRA_PHONE_NUMBER = "extra_phone_number"
        const val EXTRA_DIRECTION = "extra_direction"
        const val EXTRA_AUTO_STARTED = "extra_auto_started"

        fun start(
            context: Context,
            contactName: String = "",
            phoneNumber: String = "",
            direction: CallDirection = CallDirection.MANUAL,
            autoStarted: Boolean = false
        ) {
            val intent = Intent(context, CallRecordingService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_CONTACT_NAME, contactName)
                putExtra(EXTRA_PHONE_NUMBER, phoneNumber)
                putExtra(EXTRA_DIRECTION, direction.name)
                putExtra(EXTRA_AUTO_STARTED, autoStarted)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun togglePauseResume(context: Context) {
            val intent = Intent(context, CallRecordingService::class.java).apply {
                action = ACTION_PAUSE_RESUME
            }
            context.startService(intent)
        }

        fun updateMetadata(
            context: Context,
            contactName: String,
            phoneNumber: String,
            direction: CallDirection
        ) {
            val intent = Intent(context, CallRecordingService::class.java).apply {
                action = ACTION_UPDATE_METADATA
                putExtra(EXTRA_CONTACT_NAME, contactName)
                putExtra(EXTRA_PHONE_NUMBER, phoneNumber)
                putExtra(EXTRA_DIRECTION, direction.name)
            }
            context.startService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, CallRecordingService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
