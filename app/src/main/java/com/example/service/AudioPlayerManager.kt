package com.example.service

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import com.example.data.local.RecordingEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class PlaybackUiState(
    val activeRecordingId: Long? = null,
    val isPlaying: Boolean = false,
    val positionMillis: Long = 0L,
    val durationMillis: Long = 0L,
    val speed: Float = 1.0f,
    val errorMessage: String? = null
)

class AudioPlayerManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    fun togglePlay(recording: RecordingEntity) {
        val current = _state.value
        if (current.activeRecordingId == recording.id && mediaPlayer != null) {
            if (current.isPlaying) {
                pause()
            } else {
                resume()
            }
            return
        }
        startPlayback(recording)
    }

    private fun startPlayback(recording: RecordingEntity) {
        releaseInternal()
        val file = File(recording.filePath)
        if (!file.exists() || file.length() <= 0L) {
            _state.value = PlaybackUiState(
                activeRecordingId = recording.id,
                errorMessage = "Аудиофайл не найден на устройстве."
            )
            return
        }

        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(file.absolutePath)
                prepare()
                setOnCompletionListener {
                    progressJob?.cancel()
                    _state.update {
                        it.copy(
                            isPlaying = false,
                            positionMillis = it.durationMillis
                        )
                    }
                    runCatching { seekTo(0) }
                }
                setOnErrorListener { _, _, _ ->
                    progressJob?.cancel()
                    _state.update {
                        it.copy(
                            isPlaying = false,
                            errorMessage = "Не удалось воспроизвести этот файл."
                        )
                    }
                    true
                }
            }
            mediaPlayer = player
            val speed = _state.value.speed
            applySpeedSafe(player, speed)
            player.start()
            _state.value = PlaybackUiState(
                activeRecordingId = recording.id,
                isPlaying = true,
                positionMillis = 0L,
                durationMillis = player.duration.toLong().coerceAtLeast(recording.durationMillis),
                speed = speed,
                errorMessage = null
            )
            startProgressTicker()
        } catch (e: Exception) {
            releaseInternal()
            _state.value = PlaybackUiState(
                activeRecordingId = recording.id,
                errorMessage = "Ошибка воспроизведения: ${e.localizedMessage ?: "неизвестно"}"
            )
        }
    }

    fun pause() {
        mediaPlayer?.let { player ->
            if (runCatching { player.isPlaying }.getOrDefault(false)) {
                runCatching { player.pause() }
            }
        }
        progressJob?.cancel()
        _state.update { it.copy(isPlaying = false) }
    }

    private fun resume() {
        mediaPlayer?.let { player ->
            if (_state.value.positionMillis >= _state.value.durationMillis - 120L) {
                runCatching { player.seekTo(0) }
            }
            applySpeedSafe(player, _state.value.speed)
            runCatching { player.start() }
            _state.update { it.copy(isPlaying = true, errorMessage = null) }
            startProgressTicker()
        }
    }

    fun seekTo(positionMillis: Long) {
        val player = mediaPlayer ?: return
        val maxDuration = _state.value.durationMillis.coerceAtLeast(1L)
        val clamped = positionMillis.coerceIn(0L, maxDuration)
        runCatching { player.seekTo(clamped.toInt()) }
        _state.update { it.copy(positionMillis = clamped) }
    }

    fun setSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.75f, 2.0f)
        _state.update { it.copy(speed = clamped) }
        val player = mediaPlayer ?: return
        if (_state.value.isPlaying) {
            applySpeedSafe(player, clamped)
        }
    }

    fun stopIfPlaying(recordingId: Long) {
        if (_state.value.activeRecordingId == recordingId) {
            stop()
        }
    }

    fun stop() {
        releaseInternal()
        _state.value = PlaybackUiState(speed = _state.value.speed)
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val player = mediaPlayer ?: break
                val playing = runCatching { player.isPlaying }.getOrDefault(false)
                if (!playing) break
                val pos = runCatching { player.currentPosition.toLong() }.getOrDefault(0L)
                _state.update { it.copy(positionMillis = pos.coerceAtLeast(0L)) }
                delay(80L)
            }
        }
    }

    private fun applySpeedSafe(player: MediaPlayer, speed: Float) {
        runCatching {
            val params: PlaybackParams = player.playbackParams
            params.speed = speed
            player.playbackParams = params
        }
    }

    private fun releaseInternal() {
        progressJob?.cancel()
        progressJob = null
        mediaPlayer?.let { player ->
            runCatching {
                if (player.isPlaying) player.stop()
            }
            runCatching { player.release() }
        }
        mediaPlayer = null
    }
}
