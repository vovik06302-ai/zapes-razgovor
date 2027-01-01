package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PhoneRuleDao {
    @Query("SELECT * FROM phone_rules ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<PhoneRuleEntity>>

    @Query("SELECT * FROM phone_rules")
    suspend fun getAllOnce(): List<PhoneRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: PhoneRuleEntity): Long

    @Update
    suspend fun update(rule: PhoneRuleEntity)

    @Query("UPDATE phone_rules SET isEnabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)

    @Query("DELETE FROM phone_rules WHERE id = :id")
    suspend fun deleteById(id: Long)
}
