package com.junedmokhashi.kharcha.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AmountParserTest {
    @Test fun parsesWholeRupees() {
        assertEquals(12500L, parseRupeesToPaise("125"))
    }

    @Test fun parsesPaiseExactly() {
        assertEquals(4205L, parseRupeesToPaise("42.05"))
    }

    @Test fun parsesIndianGroupedAmount() {
        assertEquals(12345600L, parseRupeesToPaise("1,23,456"))
    }

    @Test fun parsesInternationalGroupedAmount() {
        assertEquals(123456700L, parseRupeesToPaise("1,234,567"))
    }

    @Test fun rejectsZeroNegativeAndInvalidAmounts() {
        assertNull(parseRupeesToPaise("0"))
        assertNull(parseRupeesToPaise("-10"))
        assertNull(parseRupeesToPaise("12.345"))
        assertNull(parseRupeesToPaise("abc"))
    }

    @Test fun rejectsMalformedGroupingAndScientificNotation() {
        assertNull(parseRupeesToPaise("1,,234"))
        assertNull(parseRupeesToPaise("12,34"))
        assertNull(parseRupeesToPaise("1,23,45,6"))
        assertNull(parseRupeesToPaise("1e3"))
        assertNull(parseRupeesToPaise("+100"))
    }

    @Test fun rejectsAmountsOutsideLongPaiseRange() {
        assertNull(parseRupeesToPaise("999999999999999999999999"))
    }
}
