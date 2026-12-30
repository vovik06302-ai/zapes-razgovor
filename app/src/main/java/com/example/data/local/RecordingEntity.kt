package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recordings")
data class RecordingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val contactName: String,
    val phoneNumber: String,
    val direction: String,
    val timestampMillis: Long,
    val durationMillis: Long,
    val filePath: String,
    val fileSizeBytes: Long,
    val audioFormat: String,
    val isFavorite: Boolean = false,
    val note: String = "",
    val waveformSamples: String = ""
)
