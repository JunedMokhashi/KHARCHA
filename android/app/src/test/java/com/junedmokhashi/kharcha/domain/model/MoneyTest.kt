package com.junedmokhashi.kharcha.domain.model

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
}
