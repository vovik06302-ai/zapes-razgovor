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
    val contactName: String = "",
    val companyName: String = ""
) {
    fun callerNames(): List<String> = listOf(contactName, companyName)
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
}

object CallIdentityResolver {
    private const val RECENT_WINDOW_MS = 2 * 60 * 1000L

    fun resolve(context: Context, settings: AppSettings): CallIdentity {
        val screened = recentScreenedIdentity(settings)
        val fromLog = if (screened.phoneNumber.isBlank()) latestCallLogIdentity(context) else CallIdentity()
        val number = screened.phoneNumber.ifBlank { fromLog.phoneNumber }
        val lookedUp = lookupCallerLabels(context, number)
        val name = screened.contactName
            .ifBlank { fromLog.contactName }
            .ifBlank { lookedUp.contactName }
        val company = lookedUp.companyName.ifBlank { fromLog.companyName }
        return CallIdentity(phoneNumber = number, contactName = name, companyName = company)
    }

    fun lookupCallerLabels(
        context: Context,
        phoneNumber: String,
        callerDisplayName: String = ""
    ): CallIdentity {
        val contact = lookupContactDetails(context, phoneNumber)
        val display = callerDisplayName.trim()
        val name = contact.contactName.ifBlank { display }
        val company = contact.companyName.ifBlank {
            if (display.isNotBlank() && !display.equals(name, ignoreCase = true)) display else ""
        }
        return CallIdentity(
            phoneNumber = phoneNumber,
            contactName = name,
            companyName = company
        )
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
        return lookupContactDetails(context, phoneNumber).contactName
    }

    fun lookupContactDetails(context: Context, phoneNumber: String): CallIdentity {
        if (phoneNumber.isBlank()) return CallIdentity()
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return CallIdentity(phoneNumber = phoneNumber)
        }
        return runCatching {
            val uri = ContactsContract.PhoneLookup.CONTENT_FILTER_URI.buildUpon()
                .appendPath(phoneNumber)
                .build()
            var contactId = ""
            var displayName = ""
            context.contentResolver.query(
                uri,
                arrayOf(
                    ContactsContract.PhoneLookup.DISPLAY_NAME,
                    ContactsContract.PhoneLookup.CONTACT_ID
                ),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    displayName = cursor.getString(0).orEmpty()
                    contactId = cursor.getString(1).orEmpty()
                }
            }
            val company = if (contactId.isNotBlank()) lookupCompanyName(context, contactId) else ""
            CallIdentity(
                phoneNumber = phoneNumber,
                contactName = displayName,
                companyName = company
            )
        }.getOrDefault(CallIdentity(phoneNumber = phoneNumber))
    }

    fun lookupCompanyName(context: Context, contactId: String): String {
        if (contactId.isBlank()) return ""
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return ""
        }
        return runCatching {
            context.contentResolver.query(
                ContactsContract.Data.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Organization.COMPANY),
                "${ContactsContract.Data.CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
                arrayOf(contactId, ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE),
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
