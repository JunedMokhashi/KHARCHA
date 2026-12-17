package com.junedmokhashi.kharcha.domain.model

import java.math.BigInteger
import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyTest {
    @Test fun formatsWholeRupees() {
        assertEquals("₹1,250.00", formatRupees(125000))
    }

    @Test fun formatsPaise() {
        assertEquals("₹42.05", formatRupees(4205))
    }

    @Test fun formatsZero() {
        assertEquals("₹0.00", formatRupees(0))
    }

    @Test fun formatsTotalsLargerThanLongWithoutOverflow() {
        assertEquals("₹92,233,720,368,547,758.07", formatRupees(BigInteger("9223372036854775807")))
    }
}
