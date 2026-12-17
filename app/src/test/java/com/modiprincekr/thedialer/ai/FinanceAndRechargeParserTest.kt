package com.modiprincekr.thedialer.ai

import com.modiprincekr.thedialer.ai.engines.FinanceParsingHelpers
import com.modiprincekr.thedialer.controller.util.FinanceSmsParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FinanceAndRechargeParserTest {

    @Test
    fun pendingOrOfferSmsIsNeverCountedAsCompletedRecharge() {
        val pendingSms = "Hi! Your recharge is pending due to no recharge, incoming calls are not working. Recharge now with Rs 299!"
        assertFalse(FinanceParsingHelpers.isValidCompletedRechargeSms("AK-AIRTEL-S", pendingSms))

        val offerSms = "Exclusive offer! Recharge with INR 349 and get extra data."
        assertFalse(FinanceParsingHelpers.isValidCompletedRechargeSms("AD-AIRTEL-P", offerSms))

        val completedSms = "Recharge of INR 349.00 is successful for your Airtel no. on 12-11-2026. Transaction ID 979382715."
        assertTrue(FinanceParsingHelpers.isValidCompletedRechargeSms("AK-AIRTEL-S", completedSms))
        assertEquals(349.0, FinanceParsingHelpers.extractAmount(completedSms)!!, 0.01)
    }

    @Test
    fun extractsExplicitValidityWithoutInventingWhenMissing() {
        val detailsSms = "Pack valid for 28 days. Enjoy 1.5GB/day, unlimited calls & 100 SMS/day."
        assertEquals(28, FinanceParsingHelpers.extractExplicitValidityDays(detailsSms))

        val noValiditySms = "Recharge of INR 199.00 is successful. Ref ID 12345678."
        assertNull(FinanceParsingHelpers.extractExplicitValidityDays(noValiditySms))
    }

    @Test
    fun financeParserIgnoresOtpAndExtractsStandardUpiDebit() {
        val otpSms = "Use OTP 482910 to verify Rs 500 transaction on ABC Bank."
        assertNull(FinanceSmsParser.parse(otpSms, "VK-HDFCBK-S"))

        val debitSms = "Rs. 450.00 debited from A/c XX4167 to VPA merchant@upi UTR 123456789012. Avl Bal Rs. 15,200.50"
        val tx = FinanceSmsParser.parse(debitSms, "VK-HDFCBK-S")
        assertNotNull(tx)
        assertTrue(tx!!.isDebit)
        assertEquals(450.0, tx.amount, 0.01)
    }
}
