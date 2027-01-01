package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BlockedCallerDao {
    @Query("SELECT * FROM blocked_callers ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<BlockedCallerEntity>>

    @Query("SELECT * FROM blocked_callers")
    suspend fun getAllOnce(): List<BlockedCallerEntity>

    @Query("SELECT * FROM blocked_callers WHERE isEnabled = 1")
    suspend fun getEnabledOnce(): List<BlockedCallerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: BlockedCallerEntity): Long

    @Update
    suspend fun update(rule: BlockedCallerEntity)

    @Query("UPDATE blocked_callers SET isEnabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)

    @Query("DELETE FROM blocked_callers WHERE id = :id")
    suspend fun deleteById(id: Long)
}
