package com.example.util

import com.example.data.local.BlockedCallerEntity

object CallBlockEvaluator {
    fun shouldBlock(
        blockingEnabled: Boolean,
        phoneNumber: String,
        callerNames: List<String>,
        blocked: List<BlockedCallerEntity>
    ): Boolean {
        if (!blockingEnabled) return false
        val names = callerNames.map { it.trim() }.filter { it.isNotEmpty() }
        return blocked.any { rule ->
            rule.isEnabled && matches(rule, phoneNumber, names)
        }
    }

    fun matches(
        rule: BlockedCallerEntity,
        phoneNumber: String,
        callerNames: List<String>
    ): Boolean {
        val ruleNumber = rule.normalizedNumber.ifBlank { rule.phoneNumber }
        if (ruleNumber.isNotBlank() && phoneNumber.isNotBlank() &&
            FormatUtils.numbersMatch(ruleNumber, phoneNumber)
        ) {
            return true
        }
        if (!rule.matchByName || rule.displayName.isBlank()) return false
        return callerNames.any { incoming -> FormatUtils.namesMatch(rule.displayName, incoming) }
    }
}
