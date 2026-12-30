package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "phone_rules",
    indices = [Index(value = ["normalizedNumber", "ruleType"], unique = true)]
)
data class PhoneRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val contactName: String,
    val phoneNumber: String,
    val normalizedNumber: String,
    val ruleType: String,
    val isEnabled: Boolean = true,
    val note: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)
