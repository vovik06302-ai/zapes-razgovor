package com.example.data.repository

import com.example.data.local.BlockedCallerDao
import com.example.data.local.BlockedCallerEntity
import com.example.util.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class BlockedCallerRepository(private val blockedCallerDao: BlockedCallerDao) {

    val allBlocked: Flow<List<BlockedCallerEntity>> = blockedCallerDao.observeAll()

    suspend fun addOrUpdate(
        displayName: String,
        phoneNumber: String,
        matchByName: Boolean,
        note: String = ""
    ): Long = withContext(Dispatchers.IO) {
        val cleanName = displayName.trim()
        val cleanPhone = phoneNumber.trim()
        val normalized = FormatUtils.normalizePhoneNumber(cleanPhone)
        val rule = BlockedCallerEntity(
            displayName = cleanName,
            phoneNumber = cleanPhone,
            normalizedNumber = normalized.ifEmpty { cleanPhone },
            matchByName = matchByName && cleanName.isNotBlank(),
            isEnabled = true,
            note = note.trim(),
            createdAtMillis = System.currentTimeMillis()
        )
        blockedCallerDao.upsert(rule)
    }

    suspend fun update(rule: BlockedCallerEntity) = withContext(Dispatchers.IO) {
        val cleanName = rule.displayName.trim()
        val cleanPhone = rule.phoneNumber.trim()
        val normalized = FormatUtils.normalizePhoneNumber(cleanPhone)
        blockedCallerDao.update(
            rule.copy(
                displayName = cleanName,
                phoneNumber = cleanPhone,
                normalizedNumber = normalized.ifEmpty { cleanPhone },
                matchByName = rule.matchByName && cleanName.isNotBlank(),
                note = rule.note.trim()
            )
        )
    }

    suspend fun toggleEnabled(id: Long, enabled: Boolean) = withContext(Dispatchers.IO) {
        blockedCallerDao.setEnabled(id, enabled)
    }

    suspend fun delete(id: Long) = withContext(Dispatchers.IO) {
        blockedCallerDao.deleteById(id)
    }

    suspend fun getAllOnce(): List<BlockedCallerEntity> = withContext(Dispatchers.IO) {
        blockedCallerDao.getAllOnce()
    }

    suspend fun getEnabledOnce(): List<BlockedCallerEntity> = withContext(Dispatchers.IO) {
        blockedCallerDao.getEnabledOnce()
    }
}
