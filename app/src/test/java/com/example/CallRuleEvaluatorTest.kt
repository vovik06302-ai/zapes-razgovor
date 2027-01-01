package com.example

import com.example.data.local.PhoneRuleEntity
import com.example.data.model.RecordingMode
import com.example.data.model.RuleType
import com.example.util.CallRuleEvaluator
import com.example.util.FormatUtils
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CallRuleEvaluatorTest {

    private val whitelist = PhoneRuleEntity(
        contactName = "Иван",
        phoneNumber = "+7 900 111-22-33",
        normalizedNumber = "+79001112233",
        ruleType = RuleType.WHITELIST.name
    )

    private val blacklist = PhoneRuleEntity(
        contactName = "Спам",
        phoneNumber = "89004445566",
        normalizedNumber = "89004445566",
        ruleType = RuleType.BLACKLIST.name
    )

    @Test
    fun numbersMatchIgnoresFormattingAndCountryPrefix() {
        assertTrue(FormatUtils.numbersMatch("+7 900 111-22-33", "89001112233"))
        assertFalse(FormatUtils.numbersMatch("123", "456"))
    }

    @Test
    fun selectedModeRequiresKnownWhitelistNumber() {
        assertTrue(
            CallRuleEvaluator.shouldAutoRecord(
                consentAccepted = true,
                autoTriggerEnabled = true,
                mode = RecordingMode.SELECTED_ONLY,
                phoneNumber = "89001112233",
                rules = listOf(whitelist)
            )
        )
        assertFalse(
            CallRuleEvaluator.shouldAutoRecord(
                consentAccepted = true,
                autoTriggerEnabled = true,
                mode = RecordingMode.SELECTED_ONLY,
                phoneNumber = "",
                rules = listOf(whitelist)
            )
        )
    }

    @Test
    fun excludeModeSkipsBlacklistedNumbers() {
        assertFalse(
            CallRuleEvaluator.shouldAutoRecord(
                consentAccepted = true,
                autoTriggerEnabled = true,
                mode = RecordingMode.EXCLUDE_LIST,
                phoneNumber = "+7 900 444-55-66",
                rules = listOf(blacklist)
            )
        )
        assertTrue(
            CallRuleEvaluator.shouldAutoRecord(
                consentAccepted = true,
                autoTriggerEnabled = true,
                mode = RecordingMode.ALL_CALLS,
                phoneNumber = "",
                rules = emptyList()
            )
        )
    }

    @Test
    fun recordingRequiresConsent() {
        assertFalse(
            CallRuleEvaluator.shouldAutoRecord(
                consentAccepted = false,
                autoTriggerEnabled = true,
                mode = RecordingMode.ALL_CALLS,
                phoneNumber = "89001112233",
                rules = emptyList()
            )
        )
    }
}
