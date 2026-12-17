package com.junedmokhashi.kharcha.domain.parser

import org.junit.Assert.*
import org.junit.Test

class UpiSmsParserTest {
    @Test fun parsesSuccessfulDebit() {
        val result = UpiSmsParser.parse("HDFCBK", "Rs.250.00 debited from your account for UPI payment to Rahul. Successful.", 1000L)
        assertTrue(result is SmsParseResult.Candidate)
        val item = (result as SmsParseResult.Candidate).transaction
        assertEquals(25000L, item.amountPaise)
        assertEquals("EXPENSE", item.direction)
        assertEquals(1000L, item.occurredAt)
    }

    @Test fun parsesSuccessfulCredit() {
        val result = UpiSmsParser.parse("SBIINB", "INR 1,250.50 credited to your account. Payment received.", 2000L)
        assertTrue(result is SmsParseResult.Candidate)
        val item = (result as SmsParseResult.Candidate).transaction
        assertEquals(125050L, item.amountPaise)
        assertEquals("INCOME", item.direction)
    }

    @Test fun ignoresFailedPendingAndOtpMessages() {
        assertEquals(SmsParseResult.Ignored, UpiSmsParser.parse("BANK", "Rs 500 payment failed.", 1L))
        assertEquals(SmsParseResult.Ignored, UpiSmsParser.parse("BANK", "Rs 500 payment pending.", 1L))
        assertEquals(SmsParseResult.Ignored, UpiSmsParser.parse("BANK", "Your OTP is 123456.", 1L))
    }

    @Test fun requestsReviewWhenAmountOrDirectionIsAmbiguous() {
        assertTrue(UpiSmsParser.parse("BANK", "Payment successful.", 1L) is SmsParseResult.NeedsReview)
        assertTrue(UpiSmsParser.parse("BANK", "Rs 500 transaction successful.", 1L) is SmsParseResult.NeedsReview)
    }

    @Test fun parsesBankDebitWordingWithoutPastTense() {
        val result = UpiSmsParser.parse(
            "JK-IPBMSG-S",
            "Debit Rs.20.00 for UPI transaction to merchant. Avl Bal Rs.500.00",
            3000L
        )
        assertTrue(result is SmsParseResult.Candidate)
        val item = (result as SmsParseResult.Candidate).transaction
        assertEquals(2000L, item.amountPaise)
        assertEquals("EXPENSE", item.direction)
    }

    @Test fun parsesRefundAsIncomingCredit() {
        val result = UpiSmsParser.parse(
            "BANK",
            "Refund of Rs.20.00 credited to your account successfully.",
            4000L
        )
        assertTrue(result is SmsParseResult.Candidate)
        val item = (result as SmsParseResult.Candidate).transaction
        assertEquals(2000L, item.amountPaise)
        assertEquals("INCOME", item.direction)
    }

    @Test fun ignoresReversalAndFailedPaymentMessages() {
        assertEquals(
            SmsParseResult.Ignored,
            UpiSmsParser.parse("BANK", "Rs.20.00 debit reversed successfully.", 5000L)
        )
        assertEquals(
            SmsParseResult.Ignored,
            UpiSmsParser.parse("BANK", "Rs.20.00 debit failed.", 5001L)
        )
    }

    @Test fun requestsReviewForMultipleAmounts() {
        assertTrue(
            UpiSmsParser.parse(
                "BANK",
                "Rs.20.00 debited successfully with fee Rs.2.00. Available balance Rs.500.00",
                6000L
            ) is SmsParseResult.NeedsReview
        )
    }

    @Test fun createsStableDeduplicationKeyWithoutExposingSmsBody() {
        val body = "Rs 25 debited from account. UPI payment successful."
        val first = (UpiSmsParser.parse("BANK", body, 123L) as SmsParseResult.Candidate).transaction
        val second = (UpiSmsParser.parse("BANK", body, 123L) as SmsParseResult.Candidate).transaction
        assertEquals(first.deduplicationKey, second.deduplicationKey)
        assertFalse(first.toString().contains(body))
    }
}
