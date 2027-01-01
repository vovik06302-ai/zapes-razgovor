package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "blocked_callers")
data class BlockedCallerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val displayName: String,
    val phoneNumber: String,
    val normalizedNumber: String,
    val matchByName: Boolean = true,
    val isEnabled: Boolean = true,
    val note: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)
