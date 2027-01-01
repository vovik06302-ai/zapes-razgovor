package com.example.util

import com.example.data.local.PhoneRuleEntity
import com.example.data.model.RecordingMode
import com.example.data.model.RuleType

object CallRuleEvaluator {
    fun shouldAutoRecord(
        consentAccepted: Boolean,
        autoTriggerEnabled: Boolean,
        mode: RecordingMode,
        phoneNumber: String,
        rules: List<PhoneRuleEntity>
    ): Boolean {
        if (!consentAccepted || !autoTriggerEnabled || mode == RecordingMode.MANUAL_ONLY) {
            return false
        }
        val enabledRules = rules.filter { it.isEnabled }
        return when (mode) {
            RecordingMode.ALL_CALLS -> true
            RecordingMode.SELECTED_ONLY -> {
                phoneNumber.isNotBlank() && enabledRules.any { rule ->
                    rule.ruleType == RuleType.WHITELIST.name &&
                        FormatUtils.numbersMatch(rule.normalizedNumber.ifBlank { rule.phoneNumber }, phoneNumber)
                }
            }
            RecordingMode.EXCLUDE_LIST -> {
                if (phoneNumber.isBlank()) {
                    false
                } else {
                    enabledRules.none { rule ->
                        rule.ruleType == RuleType.BLACKLIST.name &&
                            FormatUtils.numbersMatch(rule.normalizedNumber.ifBlank { rule.phoneNumber }, phoneNumber)
                    }
                }
            }
            RecordingMode.MANUAL_ONLY -> false
        }
    }
}
