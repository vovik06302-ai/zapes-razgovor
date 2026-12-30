package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [RecordingEntity::class, PhoneRuleEntity::class],
    version = 1,
    exportSchema = false
)
abstract class CallRecorderDatabase : RoomDatabase() {
    abstract fun recordingDao(): RecordingDao
    abstract fun phoneRuleDao(): PhoneRuleDao

    companion object {
        @Volatile
        private var instance: CallRecorderDatabase? = null

        fun getInstance(context: Context): CallRecorderDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CallRecorderDatabase::class.java,
                    "call_recorder.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
