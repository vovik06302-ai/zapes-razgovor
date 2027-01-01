package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppSettings
import com.example.data.model.AppThemeMode
import com.example.data.model.AudioFormatOption
import com.example.data.model.AudioQualityOption
import com.example.data.model.AudioSourceOption
import com.example.data.model.AutoDeleteOption
import com.example.data.model.RecordingMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "call_recorder_settings"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val AUTO_TRIGGER = booleanPreferencesKey("auto_trigger_enabled")
        val RECORDING_MODE = stringPreferencesKey("recording_mode")
        val AUDIO_FORMAT = stringPreferencesKey("audio_format")
        val AUDIO_QUALITY = stringPreferencesKey("audio_quality")
        val AUDIO_SOURCE = stringPreferencesKey("audio_source")
        val VIBRATE_ON_START = booleanPreferencesKey("vibrate_on_start")
        val CONFIRM_DELETE = booleanPreferencesKey("confirm_before_delete")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val AUTO_DELETE_DAYS = intPreferencesKey("auto_delete_days")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LAST_CALL_STATE = stringPreferencesKey("last_call_state")
        val LAST_CALL_EVENT_TIME = longPreferencesKey("last_call_event_time")
        val CONSENT_ACCEPTED = booleanPreferencesKey("consent_accepted")
        val LAST_SCREENED_NUMBER = stringPreferencesKey("last_screened_number")
        val LAST_SCREENED_NAME = stringPreferencesKey("last_screened_name")
        val LAST_SCREENED_TIME = longPreferencesKey("last_screened_time")
        val CALL_BLOCKING_ENABLED = booleanPreferencesKey("call_blocking_enabled")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            AppSettings(
                autoTriggerEnabled = prefs[Keys.AUTO_TRIGGER] ?: true,
                recordingMode = RecordingMode.fromName(prefs[Keys.RECORDING_MODE] ?: RecordingMode.ALL_CALLS.name),
                audioFormat = AudioFormatOption.fromName(prefs[Keys.AUDIO_FORMAT] ?: AudioFormatOption.M4A.name),
                audioQuality = AudioQualityOption.fromName(prefs[Keys.AUDIO_QUALITY] ?: AudioQualityOption.HIGH.name),
                audioSource = AudioSourceOption.fromName(prefs[Keys.AUDIO_SOURCE] ?: AudioSourceOption.VOICE_RECOGNITION.name),
                vibrateOnStart = prefs[Keys.VIBRATE_ON_START] ?: true,
                confirmBeforeDelete = prefs[Keys.CONFIRM_DELETE] ?: true,
                keepScreenOnWhileRecording = prefs[Keys.KEEP_SCREEN_ON] ?: false,
                autoDelete = AutoDeleteOption.fromDays(prefs[Keys.AUTO_DELETE_DAYS] ?: 0),
                themeMode = AppThemeMode.fromName(prefs[Keys.THEME_MODE] ?: AppThemeMode.SYSTEM.name),
                lastCallState = prefs[Keys.LAST_CALL_STATE] ?: "IDLE",
                lastCallEventTimeMillis = prefs[Keys.LAST_CALL_EVENT_TIME] ?: 0L,
                consentAccepted = prefs[Keys.CONSENT_ACCEPTED] ?: false,
                lastScreenedNumber = prefs[Keys.LAST_SCREENED_NUMBER].orEmpty(),
                lastScreenedName = prefs[Keys.LAST_SCREENED_NAME].orEmpty(),
                lastScreenedCallTimeMillis = prefs[Keys.LAST_SCREENED_TIME] ?: 0L,
                callBlockingEnabled = prefs[Keys.CALL_BLOCKING_ENABLED] ?: true
            )
        }

    suspend fun getSnapshot(): AppSettings = settingsFlow.first()

    suspend fun setAutoTriggerEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_TRIGGER] = enabled }
    }

    suspend fun setRecordingMode(mode: RecordingMode) {
        context.settingsDataStore.edit { it[Keys.RECORDING_MODE] = mode.name }
    }

    suspend fun setAudioFormat(format: AudioFormatOption) {
        context.settingsDataStore.edit { it[Keys.AUDIO_FORMAT] = format.name }
    }

    suspend fun setAudioQuality(quality: AudioQualityOption) {
        context.settingsDataStore.edit { it[Keys.AUDIO_QUALITY] = quality.name }
    }

    suspend fun setAudioSource(source: AudioSourceOption) {
        context.settingsDataStore.edit { it[Keys.AUDIO_SOURCE] = source.name }
    }

    suspend fun setVibrateOnStart(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.VIBRATE_ON_START] = enabled }
    }

    suspend fun setConfirmBeforeDelete(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.CONFIRM_DELETE] = enabled }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setAutoDelete(option: AutoDeleteOption) {
        context.settingsDataStore.edit { it[Keys.AUTO_DELETE_DAYS] = option.days }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun recordCallStateEvent(state: String, timestampMillis: Long = System.currentTimeMillis()) {
        context.settingsDataStore.edit {
            it[Keys.LAST_CALL_STATE] = state
            it[Keys.LAST_CALL_EVENT_TIME] = timestampMillis
        }
    }

    suspend fun setConsentAccepted(accepted: Boolean) {
        context.settingsDataStore.edit { it[Keys.CONSENT_ACCEPTED] = accepted }
    }

    suspend fun setCallBlockingEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.CALL_BLOCKING_ENABLED] = enabled }
    }

    suspend fun recordScreenedCall(
        phoneNumber: String,
        contactName: String,
        callDirection: Int,
        timestampMillis: Long = System.currentTimeMillis()
    ) {
        context.settingsDataStore.edit {
            it[Keys.LAST_SCREENED_NUMBER] = phoneNumber
            it[Keys.LAST_SCREENED_NAME] = contactName
            it[Keys.LAST_SCREENED_TIME] = timestampMillis
        }
    }
}
