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

data class CallerPickItem(
    val phoneNumber: String,
    val contactName: String = "",
    val companyName: String = "",
    val subtitle: String = "",
    val timestampMillis: Long = 0L
) {
    val title: String
        get() = companyName.ifBlank { contactName }.ifBlank { phoneNumber }

    val blockName: String
        get() = companyName.ifBlank { contactName }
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

    fun loadContactChoices(context: Context): List<CallerPickItem> {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return emptyList()
        }
        val companies = loadCompanyMap(context)
        return runCatching {
            val items = mutableListOf<CallerPickItem>()
            val seen = mutableSetOf<String>()
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID
                ),
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} COLLATE LOCALIZED ASC"
            )?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val phoneIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                while (cursor.moveToNext()) {
                    val phone = if (phoneIdx >= 0) cursor.getString(phoneIdx).orEmpty().trim() else ""
                    val digits = FormatUtils.phoneDigits(phone)
                    if (digits.length < 3) continue
                    val key = digits.takeLast(minOf(10, digits.length))
                    if (!seen.add(key)) continue
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                    val contactId = if (idIdx >= 0) cursor.getString(idIdx).orEmpty() else ""
                    val company = companies[contactId].orEmpty()
                    items += CallerPickItem(
                        phoneNumber = phone,
                        contactName = name,
                        companyName = company,
                        subtitle = listOf(name, phone).filter { it.isNotBlank() && it != company }
                            .distinct()
                            .joinToString(" · ")
                    )
                }
            }
            items
        }.getOrDefault(emptyList())
    }

    fun loadCallLogChoices(context: Context, limit: Int = 80): List<CallerPickItem> {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return emptyList()
        }
        return runCatching {
            val items = mutableListOf<CallerPickItem>()
            val seen = mutableSetOf<String>()
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                arrayOf(
                    CallLog.Calls.NUMBER,
                    CallLog.Calls.CACHED_NAME,
                    CallLog.Calls.DATE,
                    CallLog.Calls.TYPE
                ),
                null,
                null,
                "${CallLog.Calls.DATE} DESC"
            )?.use { cursor ->
                val numberIdx = cursor.getColumnIndex(CallLog.Calls.NUMBER)
                val nameIdx = cursor.getColumnIndex(CallLog.Calls.CACHED_NAME)
                val dateIdx = cursor.getColumnIndex(CallLog.Calls.DATE)
                val typeIdx = cursor.getColumnIndex(CallLog.Calls.TYPE)
                while (cursor.moveToNext() && items.size < limit) {
                    val phone = if (numberIdx >= 0) cursor.getString(numberIdx).orEmpty().trim() else ""
                    val digits = FormatUtils.phoneDigits(phone)
                    if (digits.length < 3) continue
                    val key = digits.takeLast(minOf(10, digits.length))
                    if (!seen.add(key)) continue
                    val cachedName = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                    val date = if (dateIdx >= 0) cursor.getLong(dateIdx) else 0L
                    val type = if (typeIdx >= 0) cursor.getInt(typeIdx) else 0
                    val lookedUp = lookupCallerLabels(context, phone, cachedName)
                    val typeLabel = callTypeLabel(type)
                    val timeLabel = if (date > 0L) FormatUtils.formatDisplayDateTime(date) else ""
                    items += CallerPickItem(
                        phoneNumber = phone,
                        contactName = lookedUp.contactName.ifBlank { cachedName },
                        companyName = lookedUp.companyName,
                        subtitle = listOf(phone, typeLabel, timeLabel)
                            .filter { it.isNotBlank() }
                            .joinToString(" · "),
                        timestampMillis = date
                    )
                }
            }
            items
        }.getOrDefault(emptyList())
    }

    private fun loadCompanyMap(context: Context): Map<String, String> {
        return runCatching {
            val map = mutableMapOf<String, String>()
            context.contentResolver.query(
                ContactsContract.Data.CONTENT_URI,
                arrayOf(
                    ContactsContract.Data.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Organization.COMPANY
                ),
                "${ContactsContract.Data.MIMETYPE} = ?",
                arrayOf(ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE),
                null
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(ContactsContract.Data.CONTACT_ID)
                val companyIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Organization.COMPANY)
                while (cursor.moveToNext()) {
                    val id = if (idIdx >= 0) cursor.getString(idIdx).orEmpty() else ""
                    val company = if (companyIdx >= 0) cursor.getString(companyIdx).orEmpty().trim() else ""
                    if (id.isNotBlank() && company.isNotBlank()) {
                        map[id] = company
                    }
                }
            }
            map
        }.getOrDefault(emptyMap())
    }

    private fun callTypeLabel(type: Int): String = when (type) {
        CallLog.Calls.INCOMING_TYPE -> "Входящий"
        CallLog.Calls.OUTGOING_TYPE -> "Исходящий"
        CallLog.Calls.MISSED_TYPE -> "Пропущенный"
        CallLog.Calls.REJECTED_TYPE -> "Отклонённый"
        CallLog.Calls.BLOCKED_TYPE -> "Заблокированный"
        else -> "Звонок"
    }
}
