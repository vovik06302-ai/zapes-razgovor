package com.example.service

import com.example.data.model.CallDirection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class LiveRecordingState(
    val isRecording: Boolean = false,
    val isPaused: Boolean = false,
    val contactName: String = "",
    val phoneNumber: String = "",
    val direction: CallDirection = CallDirection.MANUAL,
    val elapsedMillis: Long = 0L,
    val amplitudes: List<Float> = emptyList(),
    val lastErrorMessage: String? = null,
    val lastSavedRecordingId: Long? = null,
    val autoStarted: Boolean = false
)

class RecordingStateHolder {
    private val _state = MutableStateFlow(LiveRecordingState())
    val state: StateFlow<LiveRecordingState> = _state.asStateFlow()

    fun setStarted(
        contactName: String,
        phoneNumber: String,
        direction: CallDirection,
        autoStarted: Boolean = false
    ) {
        _state.value = LiveRecordingState(
            isRecording = true,
            isPaused = false,
            contactName = contactName,
            phoneNumber = phoneNumber,
            direction = direction,
            elapsedMillis = 0L,
            amplitudes = List(36) { 0.1f },
            lastErrorMessage = null,
            autoStarted = autoStarted
        )
    }

    fun updateActiveMetadata(contactName: String, phoneNumber: String, direction: CallDirection) {
        _state.update {
            it.copy(
                contactName = contactName,
                phoneNumber = phoneNumber,
                direction = direction
            )
        }
    }

    fun updateTick(elapsedMillis: Long, amplitudeNormalized: Float) {
        _state.update { current ->
            val updatedBars = (current.amplitudes + amplitudeNormalized.coerceIn(0.08f, 1f)).takeLast(36)
            current.copy(
                elapsedMillis = elapsedMillis,
                amplitudes = updatedBars
            )
        }
    }

    fun setPaused(paused: Boolean) {
        _state.update { it.copy(isPaused = paused) }
    }

    fun setStopped(savedRecordingId: Long? = null, errorMessage: String? = null) {
        _state.value = LiveRecordingState(
            isRecording = false,
            isPaused = false,
            lastSavedRecordingId = savedRecordingId,
            lastErrorMessage = errorMessage
        )
    }

    fun clearError() {
        _state.update { it.copy(lastErrorMessage = null) }
    }

    fun clearLastSaved() {
        _state.update { it.copy(lastSavedRecordingId = null) }
    }
}
