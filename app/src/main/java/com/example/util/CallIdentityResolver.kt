package com.example.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CallLog
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.example.data.model.AppSettings

data class CallIdentity(
    val phoneNumber: String = "",
    val contactName: String = ""
)

object CallIdentityResolver {
    private const val RECENT_WINDOW_MS = 2 * 60 * 1000L

    fun resolve(context: Context, settings: AppSettings): CallIdentity {
        val screened = recentScreenedIdentity(settings)
        val fromLog = if (screened.phoneNumber.isBlank()) latestCallLogIdentity(context) else CallIdentity()
        val number = screened.phoneNumber.ifBlank { fromLog.phoneNumber }
        val name = screened.contactName
            .ifBlank { fromLog.contactName }
            .ifBlank { lookupContactName(context, number) }
        return CallIdentity(phoneNumber = number, contactName = name)
    }

    private fun recentScreenedIdentity(settings: AppSettings): CallIdentity {
        val age = System.currentTimeMillis() - settings.lastScreenedCallTimeMillis
        if (settings.lastScreenedNumber.isBlank() || age !in 0..RECENT_WINDOW_MS) {
            return CallIdentity()
        }
        return CallIdentity(
            phoneNumber = settings.lastScreenedNumber,
            contactName = settings.lastScreenedName
        )
    }

    private fun latestCallLogIdentity(context: Context): CallIdentity {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return CallIdentity()
        }
        return runCatching {
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                arrayOf(
                    CallLog.Calls.NUMBER,
                    CallLog.Calls.CACHED_NAME,
                    CallLog.Calls.DATE
                ),
                null,
                null,
                "${CallLog.Calls.DATE} DESC"
            )?.use { cursor ->
                if (!cursor.moveToFirst()) return@use CallIdentity()
                val date = cursor.getLong(cursor.getColumnIndexOrThrow(CallLog.Calls.DATE))
                if (System.currentTimeMillis() - date > RECENT_WINDOW_MS) {
                    return@use CallIdentity()
                }
                CallIdentity(
                    phoneNumber = cursor.getString(cursor.getColumnIndexOrThrow(CallLog.Calls.NUMBER)).orEmpty(),
                    contactName = cursor.getString(cursor.getColumnIndexOrThrow(CallLog.Calls.CACHED_NAME)).orEmpty()
                )
            } ?: CallIdentity()
        }.getOrDefault(CallIdentity())
    }

    fun lookupContactName(context: Context, phoneNumber: String): String {
        if (phoneNumber.isBlank()) return ""
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return ""
        }
        return runCatching {
            val uri = ContactsContract.PhoneLookup.CONTENT_FILTER_URI.buildUpon()
                .appendPath(phoneNumber)
                .build()
            context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getString(0).orEmpty()
                } else {
                    ""
                }
            }.orEmpty()
        }.getOrDefault("")
    }
}
