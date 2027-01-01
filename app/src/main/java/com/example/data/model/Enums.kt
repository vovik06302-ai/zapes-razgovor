package com.example.data.model

import android.media.MediaRecorder
import android.os.Build

enum class CallDirection(val labelRu: String) {
    INCOMING("Входящий"),
    OUTGOING("Исходящий"),
    MANUAL("Ручная запись");

    companion object {
        fun fromName(value: String): CallDirection =
            entries.firstOrNull { it.name == value } ?: MANUAL
    }
}

enum class RecordingMode(
    val titleRu: String,
    val shortLabelRu: String,
    val descriptionRu: String
) {
    ALL_CALLS(
        titleRu = "Все номера автоматически",
        shortLabelRu = "Все номера",
        descriptionRu = "После согласия сам начинает запись каждого входящего и исходящего звонка."
    ),
    SELECTED_ONLY(
        titleRu = "Только выбранные номера",
        shortLabelRu = "Выбранные",
        descriptionRu = "Автоматически записывает только номера из списка «Записывать»."
    ),
    EXCLUDE_LIST(
        titleRu = "Все, кроме исключений",
        shortLabelRu = "Кроме искл.",
        descriptionRu = "Автоматически записывает все вызовы, кроме списка исключений."
    ),
    MANUAL_ONLY(
        titleRu = "Только вручную",
        shortLabelRu = "Вручную",
        descriptionRu = "Автоуведомления при звонке отключены; запись запускается кнопкой."
    );

    companion object {
        fun fromName(value: String): RecordingMode =
            entries.firstOrNull { it.name == value } ?: ALL_CALLS
    }
}

enum class RuleType(val labelRu: String) {
    WHITELIST("Записывать"),
    BLACKLIST("Исключение");

    companion object {
        fun fromName(value: String): RuleType =
            entries.firstOrNull { it.name == value } ?: WHITELIST
    }
}

enum class AudioFormatOption(
    val titleRu: String,
    val extension: String,
    val mimeType: String,
    val outputFormat: Int,
    val audioEncoder: Int
) {
    M4A(
        titleRu = "M4A (AAC) — чёткий и компактный",
        extension = "m4a",
        mimeType = "audio/mp4",
        outputFormat = MediaRecorder.OutputFormat.MPEG_4,
        audioEncoder = MediaRecorder.AudioEncoder.AAC
    ),
    THREE_GP(
        titleRu = "3GP (AMR-NB) — минимальный размер",
        extension = "3gp",
        mimeType = "audio/3gpp",
        outputFormat = MediaRecorder.OutputFormat.THREE_GPP,
        audioEncoder = MediaRecorder.AudioEncoder.AMR_NB
    );

    companion object {
        fun fromName(value: String): AudioFormatOption =
            entries.firstOrNull { it.name == value } ?: M4A
    }
}

enum class AudioQualityOption(
    val titleRu: String,
    val subtitleRu: String,
    val bitRate: Int,
    val sampleRate: Int
) {
    HIGH(
        titleRu = "Высокое",
        subtitleRu = "128 кбит/с · 44,1 кГц",
        bitRate = 128_000,
        sampleRate = 44_100
    ),
    STANDARD(
        titleRu = "Стандартное",
        subtitleRu = "64 кбит/с · 22,05 кГц",
        bitRate = 64_000,
        sampleRate = 22_050
    ),
    ECO(
        titleRu = "Экономичное",
        subtitleRu = "32 кбит/с · 16 кГц",
        bitRate = 32_000,
        sampleRate = 16_000
    );

    companion object {
        fun fromName(value: String): AudioQualityOption =
            entries.firstOrNull { it.name == value } ?: HIGH
    }
}

enum class AudioSourceOption(
    val titleRu: String,
    val subtitleRu: String,
    val mediaSource: Int
) {
    MIC(
        titleRu = "Микрофон (MIC)",
        subtitleRu = "Универсальный стандартный источник",
        mediaSource = MediaRecorder.AudioSource.MIC
    ),
    VOICE_RECOGNITION(
        titleRu = "Голосовой фильтр (VOICE_RECOGNITION)",
        subtitleRu = "Чище улавливает речь и громкую связь",
        mediaSource = MediaRecorder.AudioSource.VOICE_RECOGNITION
    ),
    VOICE_COMMUNICATION(
        titleRu = "Связь (VOICE_COMMUNICATION)",
        subtitleRu = "Оптимизирован для шумоподавления речи",
        mediaSource = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            MediaRecorder.AudioSource.VOICE_COMMUNICATION
        } else {
            MediaRecorder.AudioSource.MIC
        }
    );

    companion object {
        fun fromName(value: String): AudioSourceOption =
            entries.firstOrNull { it.name == value } ?: VOICE_RECOGNITION
    }
}

enum class AutoDeleteOption(val days: Int, val labelRu: String) {
    NEVER(0, "Никогда"),
    DAYS_30(30, "Старше 30 дней"),
    DAYS_90(90, "Старше 90 дней"),
    DAYS_180(180, "Старше 180 дней");

    companion object {
        fun fromDays(days: Int): AutoDeleteOption =
            entries.firstOrNull { it.days == days } ?: NEVER
    }
}

enum class AppThemeMode(val labelRu: String) {
    SYSTEM("Системная"),
    LIGHT("Светлая"),
    DARK("Тёмная");

    companion object {
        fun fromName(value: String): AppThemeMode =
            entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}

enum class RecordingFilter(val labelRu: String) {
    ALL("Все"),
    INCOMING("Входящие"),
    OUTGOING("Исходящие"),
    FAVORITES("Избранное"),
    MANUAL("Вручную")
}

data class AppSettings(
    val autoTriggerEnabled: Boolean = true,
    val recordingMode: RecordingMode = RecordingMode.ALL_CALLS,
    val audioFormat: AudioFormatOption = AudioFormatOption.M4A,
    val audioQuality: AudioQualityOption = AudioQualityOption.HIGH,
    val audioSource: AudioSourceOption = AudioSourceOption.VOICE_RECOGNITION,
    val vibrateOnStart: Boolean = true,
    val confirmBeforeDelete: Boolean = true,
    val keepScreenOnWhileRecording: Boolean = false,
    val autoDelete: AutoDeleteOption = AutoDeleteOption.NEVER,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val lastCallState: String = "IDLE",
    val lastCallEventTimeMillis: Long = 0L,
    val consentAccepted: Boolean = false,
    val lastScreenedNumber: String = "",
    val lastScreenedName: String = "",
    val lastScreenedCallTimeMillis: Long = 0L,
    val callBlockingEnabled: Boolean = true
)
