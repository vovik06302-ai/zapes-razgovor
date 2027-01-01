package com.example.data.repository

import com.example.data.local.PhoneRuleDao
import com.example.data.local.PhoneRuleEntity
import com.example.data.model.RuleType
import com.example.util.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class PhoneRuleRepository(private val phoneRuleDao: PhoneRuleDao) {

    val allRules: Flow<List<PhoneRuleEntity>> = phoneRuleDao.observeAll()

    suspend fun addOrUpdateRule(
        contactName: String,
        phoneNumber: String,
        ruleType: RuleType,
        note: String = ""
    ): Long = withContext(Dispatchers.IO) {
        val cleanPhone = phoneNumber.trim()
        val normalized = FormatUtils.normalizePhoneNumber(cleanPhone)
        val rule = PhoneRuleEntity(
            contactName = contactName.trim(),
            phoneNumber = cleanPhone,
            normalizedNumber = normalized.ifEmpty { cleanPhone },
            ruleType = ruleType.name,
            isEnabled = true,
            note = note.trim(),
            createdAtMillis = System.currentTimeMillis()
        )
        phoneRuleDao.upsert(rule)
    }

    suspend fun updateRule(rule: PhoneRuleEntity) = withContext(Dispatchers.IO) {
        val cleanPhone = rule.phoneNumber.trim()
        val normalized = FormatUtils.normalizePhoneNumber(cleanPhone)
        phoneRuleDao.update(
            rule.copy(
                contactName = rule.contactName.trim(),
                phoneNumber = cleanPhone,
                normalizedNumber = normalized.ifEmpty { cleanPhone },
                note = rule.note.trim()
            )
        )
    }

    suspend fun toggleEnabled(id: Long, enabled: Boolean) = withContext(Dispatchers.IO) {
        phoneRuleDao.setEnabled(id, enabled)
    }

    suspend fun deleteRule(id: Long) = withContext(Dispatchers.IO) {
        phoneRuleDao.deleteById(id)
    }

    suspend fun getAllOnce(): List<PhoneRuleEntity> = withContext(Dispatchers.IO) {
        phoneRuleDao.getAllOnce()
    }
}
