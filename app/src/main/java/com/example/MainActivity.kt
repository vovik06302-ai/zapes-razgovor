package com.example

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppThemeMode
import com.example.data.model.CallDirection
import com.example.ui.CallRecorderRoot
import com.example.ui.MainViewModel
import com.example.ui.theme.CallRecorderTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        MainViewModel.factory(application as CallRecorderApp)
    }

    private var pendingCallDirection by mutableStateOf<CallDirection?>(null)
    private var pendingCallNumber by mutableStateOf("")
    private var pendingCallName by mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        consumeCallIntent(intent)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val darkTheme = when (state.settings.themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            // Optional keep-screen-on while recording
            LaunchedEffect(state.liveRecording.isRecording, state.settings.keepScreenOnWhileRecording) {
                if (state.liveRecording.isRecording && state.settings.keepScreenOnWhileRecording) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            CallRecorderTheme(darkTheme = darkTheme) {
                CallRecorderRoot(
                    viewModel = viewModel,
                    incomingCallDirection = pendingCallDirection,
                    incomingCallNumber = pendingCallNumber,
                    incomingCallName = pendingCallName,
                    onIncomingCallConsumed = {
                        pendingCallDirection = null
                        pendingCallNumber = ""
                        pendingCallName = ""
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeCallIntent(intent)
    }

    private fun consumeCallIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_FROM_CALL_EVENT, false) == true) {
            val dir = CallDirection.fromName(
                intent.getStringExtra(EXTRA_CALL_DIRECTION) ?: CallDirection.INCOMING.name
            )
            pendingCallDirection = dir
            pendingCallNumber = intent.getStringExtra(EXTRA_CALL_NUMBER).orEmpty()
            pendingCallName = intent.getStringExtra(EXTRA_CALL_NAME).orEmpty()
            intent.removeExtra(EXTRA_FROM_CALL_EVENT)
        }
    }

    companion object {
        const val EXTRA_FROM_CALL_EVENT = "extra_from_call_event"
        const val EXTRA_CALL_DIRECTION = "extra_call_direction"
        const val EXTRA_CALL_NUMBER = "extra_call_number"
        const val EXTRA_CALL_NAME = "extra_call_name"
    }
}
