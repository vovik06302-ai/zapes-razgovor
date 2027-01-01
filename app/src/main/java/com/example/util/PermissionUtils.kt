package com.example.util

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

data class PermissionStatus(
    val hasRecordAudio: Boolean,
    val hasPhoneState: Boolean,
    val hasNotifications: Boolean,
    val hasCallLog: Boolean = false,
    val hasContacts: Boolean = false,
    val hasCallScreeningRole: Boolean = false
) {
    val allGranted: Boolean
        get() = hasRecordAudio && hasPhoneState && hasNotifications && hasCallLog && hasContacts
}

object PermissionUtils {
    fun checkStatus(context: Context): PermissionStatus {
        val mic = granted(context, Manifest.permission.RECORD_AUDIO)
        val phone = granted(context, Manifest.permission.READ_PHONE_STATE)
        val notif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            granted(context, Manifest.permission.POST_NOTIFICATIONS)
        } else {
            true
        }
        return PermissionStatus(
            hasRecordAudio = mic,
            hasPhoneState = phone,
            hasNotifications = notif,
            hasCallLog = granted(context, Manifest.permission.READ_CALL_LOG),
            hasContacts = granted(context, Manifest.permission.READ_CONTACTS),
            hasCallScreeningRole = hasCallScreeningRole(context)
        )
    }

    fun allRuntimePermissions(): Array<String> {
        return buildList {
            add(Manifest.permission.RECORD_AUDIO)
            add(Manifest.permission.READ_PHONE_STATE)
            add(Manifest.permission.READ_CALL_LOG)
            add(Manifest.permission.READ_CONTACTS)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
    }

    fun hasCallScreeningRole(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        val roleManager = context.getSystemService(RoleManager::class.java) ?: return false
        return roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) &&
            roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
    }

    private fun granted(context: Context, permission: String): Boolean {
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }
}
