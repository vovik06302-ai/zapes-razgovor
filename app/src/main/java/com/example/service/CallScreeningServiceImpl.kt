package com.example.service

import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import com.example.CallRecorderApp
import com.example.util.CallBlockEvaluator
import com.example.util.CallIdentityResolver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class CallScreeningServiceImpl : CallScreeningService() {
    override fun onScreenCall(callDetails: Call.Details) {
        val handle = callDetails.handle?.schemeSpecificPart.orEmpty()
        val direction = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            callDetails.callDirection
        } else {
            Call.Details.DIRECTION_UNKNOWN
        }
        val isIncoming = direction != Call.Details.DIRECTION_OUTGOING
        val callerDisplayName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            callDetails.callerDisplayName.orEmpty()
        } else {
            ""
        }

        val app = application as? CallRecorderApp
        val decision = if (app != null && isIncoming) {
            runBlocking {
                withTimeoutOrNull(1800) {
                    withContext(Dispatchers.IO) {
                        screenIncomingCall(app, handle, callerDisplayName, direction)
                    }
                }
            }
        } else {
            null
        }

        val response = if (decision?.shouldBlock == true) {
            CallResponse.Builder()
                .setDisallowCall(true)
                .setRejectCall(true)
                .setSkipNotification(true)
                .setSkipCallLog(false)
                .build()
        } else {
            CallResponse.Builder().build()
        }
        respondToCall(callDetails, response)
    }

    private suspend fun screenIncomingCall(
        app: CallRecorderApp,
        handle: String,
        callerDisplayName: String,
        direction: Int
    ): ScreeningDecision {
        val identity = CallIdentityResolver.lookupCallerLabels(app, handle, callerDisplayName)
        val displayName = identity.contactName.ifBlank { identity.companyName }
        if (handle.isNotBlank() || displayName.isNotBlank()) {
            app.container.settingsRepository.recordScreenedCall(
                phoneNumber = handle,
                contactName = displayName,
                callDirection = direction
            )
        }
        val settings = app.container.settingsRepository.getSnapshot()
        val blocked = app.container.blockedCallerRepository.getEnabledOnce()
        val shouldBlock = CallBlockEvaluator.shouldBlock(
            blockingEnabled = settings.callBlockingEnabled,
            phoneNumber = handle,
            callerNames = identity.callerNames() + listOf(callerDisplayName),
            blocked = blocked
        )
        return ScreeningDecision(shouldBlock = shouldBlock)
    }

    private data class ScreeningDecision(val shouldBlock: Boolean)
}
