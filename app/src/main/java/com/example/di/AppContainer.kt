package com.example.di

import android.content.Context
import com.example.data.local.CallRecorderDatabase
import com.example.data.preferences.SettingsRepository
import com.example.data.repository.BlockedCallerRepository
import com.example.data.repository.PhoneRuleRepository
import com.example.data.repository.RecordingRepository
import com.example.service.AudioPlayerManager
import com.example.service.RecordingStateHolder

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: CallRecorderDatabase = CallRecorderDatabase.getInstance(appContext)
    val settingsRepository: SettingsRepository = SettingsRepository(appContext)
    val recordingRepository: RecordingRepository = RecordingRepository(
        context = appContext,
        recordingDao = database.recordingDao()
    )
    val phoneRuleRepository: PhoneRuleRepository = PhoneRuleRepository(
        phoneRuleDao = database.phoneRuleDao()
    )
    val blockedCallerRepository: BlockedCallerRepository = BlockedCallerRepository(
        blockedCallerDao = database.blockedCallerDao()
    )
    val recordingStateHolder: RecordingStateHolder = RecordingStateHolder()
    val audioPlayerManager: AudioPlayerManager = AudioPlayerManager()
}
