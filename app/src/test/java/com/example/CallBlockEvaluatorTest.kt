package com.example

import com.example.data.local.BlockedCallerEntity
import com.example.util.CallBlockEvaluator
import com.example.util.FormatUtils
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CallBlockEvaluatorTest {

    private val byNumber = BlockedCallerEntity(
        displayName = "Спам",
        phoneNumber = "+7 900 111-22-33",
        normalizedNumber = "+79001112233",
        matchByName = false
    )

    private val byCompany = BlockedCallerEntity(
        displayName = "Ромашка",
        phoneNumber = "",
        normalizedNumber = "",
        matchByName = true
    )

    @Test
    fun namesMatchIgnoresCaseAndCompanyPrefix() {
        assertTrue(FormatUtils.namesMatch("Ромашка", "ООО Ромашка"))
        assertTrue(FormatUtils.namesMatch("мтс", "МТС"))
        assertFalse(FormatUtils.namesMatch("Банк", "Сбер"))
    }

    @Test
    fun blocksByNumberEvenWhenNameMatchingIsOff() {
        assertTrue(
            CallBlockEvaluator.shouldBlock(
                blockingEnabled = true,
                phoneNumber = "89001112233",
                callerNames = emptyList(),
                blocked = listOf(byNumber)
            )
        )
    }

    @Test
    fun blocksByCompanyNameWhenNumberIsUnknown() {
        assertTrue(
            CallBlockEvaluator.shouldBlock(
                blockingEnabled = true,
                phoneNumber = "",
                callerNames = listOf("ООО Ромашка"),
                blocked = listOf(byCompany)
            )
        )
        assertFalse(
            CallBlockEvaluator.shouldBlock(
                blockingEnabled = true,
                phoneNumber = "89005556677",
                callerNames = listOf("Другая компания"),
                blocked = listOf(byCompany)
            )
        )
    }

    @Test
    fun disabledBlockingLetsCallsThrough() {
        assertFalse(
            CallBlockEvaluator.shouldBlock(
                blockingEnabled = false,
                phoneNumber = "89001112233",
                callerNames = listOf("Ромашка"),
                blocked = listOf(byNumber, byCompany)
            )
        )
    }
}
