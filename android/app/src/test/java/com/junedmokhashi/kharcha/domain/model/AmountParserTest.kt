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

    @Test fun parsesGroupedAmount() {
        assertEquals(12345600L, parseRupeesToPaise("1,23,456"))
    }

    @Test fun rejectsZeroNegativeAndInvalidAmounts() {
        assertNull(parseRupeesToPaise("0"))
        assertNull(parseRupeesToPaise("-10"))
        assertNull(parseRupeesToPaise("12.345"))
        assertNull(parseRupeesToPaise("abc"))
    }
}
