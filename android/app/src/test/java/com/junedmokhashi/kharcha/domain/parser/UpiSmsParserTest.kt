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

    @Test fun createsStableDeduplicationKeyWithoutExposingSmsBody() {
        val body = "Rs 25 debited from account. UPI payment successful."
        val first = (UpiSmsParser.parse("BANK", body, 123L) as SmsParseResult.Candidate).transaction
        val second = (UpiSmsParser.parse("BANK", body, 123L) as SmsParseResult.Candidate).transaction
        assertEquals(first.deduplicationKey, second.deduplicationKey)
        assertFalse(first.toString().contains(body))
    }
}
