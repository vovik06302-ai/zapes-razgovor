package com.example.data.repository

import android.content.Context
import com.example.data.local.RecordingDao
import com.example.data.local.RecordingEntity
import com.example.data.model.CallDirection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

class RecordingRepository(
    private val context: Context,
    private val recordingDao: RecordingDao
) {
    val recordingsDir: File
        get() = File(context.filesDir, "recordings").apply { if (!exists()) mkdirs() }

    val allRecordings: Flow<List<RecordingEntity>> = recordingDao.observeAll()

    suspend fun insert(recording: RecordingEntity): Long = withContext(Dispatchers.IO) {
        recordingDao.insert(recording)
    }

    suspend fun toggleFavorite(id: Long, currentFavorite: Boolean) = withContext(Dispatchers.IO) {
        recordingDao.setFavorite(id, !currentFavorite)
    }

    suspend fun updateMetadata(
        id: Long,
        contactName: String,
        phoneNumber: String,
        note: String,
        direction: CallDirection
    ) = withContext(Dispatchers.IO) {
        recordingDao.updateMetadata(
            id = id,
            name = contactName.trim(),
            phone = phoneNumber.trim(),
            note = note.trim(),
            direction = direction.name
        )
    }

    suspend fun deleteRecording(recording: RecordingEntity) = withContext(Dispatchers.IO) {
        val file = File(recording.filePath)
        if (file.exists()) {
            runCatching { file.delete() }
        }
        recordingDao.deleteById(recording.id)
    }

    suspend fun deleteAll() = withContext(Dispatchers.IO) {
        recordingDao.getAllOnce().forEach { rec ->
            val file = File(rec.filePath)
            if (file.exists()) {
                runCatching { file.delete() }
            }
        }
        recordingsDir.listFiles()?.forEach { f ->
            runCatching { f.delete() }
        }
        recordingDao.deleteAll()
    }

    suspend fun applyAutoDelete(days: Int): Int = withContext(Dispatchers.IO) {
        if (days <= 0) return@withContext 0
        val cutoff = System.currentTimeMillis() - days.toLong() * 24L * 60L * 60L * 1000L
        val expired = recordingDao.getOlderThan(cutoff)
        expired.forEach { rec ->
            val file = File(rec.filePath)
            if (file.exists()) {
                runCatching { file.delete() }
            }
            recordingDao.deleteById(rec.id)
        }
        expired.size
    }

    suspend fun computeStorageBytes(): Long = withContext(Dispatchers.IO) {
        recordingsDir.listFiles()?.sumOf { if (it.isFile) it.length() else 0L } ?: 0L
    }
}
