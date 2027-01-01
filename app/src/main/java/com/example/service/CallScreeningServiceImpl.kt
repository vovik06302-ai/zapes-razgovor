package com.example.service

import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import com.example.CallRecorderApp
import com.example.util.CallIdentityResolver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class CallScreeningServiceImpl : CallScreeningService() {
    override fun onScreenCall(callDetails: Call.Details) {
        respondToCall(callDetails, CallResponse.Builder().build())

        val handle = callDetails.handle?.schemeSpecificPart.orEmpty()
        if (handle.isBlank()) return

        val app = application as? CallRecorderApp ?: return
        val direction = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            callDetails.callDirection
        } else {
            Call.Details.DIRECTION_UNKNOWN
        }
        CoroutineScope(Dispatchers.IO).launch {
            val name = CallIdentityResolver.lookupContactName(app, handle)
            app.container.settingsRepository.recordScreenedCall(
                phoneNumber = handle,
                contactName = name,
                callDirection = direction
            )
        }
    }
}
