package com.junedmokhashi.kharcha.domain.model

import java.math.BigDecimal
import java.math.RoundingMode

/** Converts a user-entered rupee amount to paise without floating-point rounding. */
fun parseRupeesToPaise(input: String): Long? {
    val normalized = input.trim().replace(",", "")
    if (normalized.isEmpty()) return null

    return try {
        val amount = BigDecimal(normalized)
        if (amount <= BigDecimal.ZERO || amount.scale() > 2) return null
        amount.movePointRight(2).setScale(0, RoundingMode.UNNECESSARY).longValueExact()
    } catch (_: NumberFormatException) {
        null
    } catch (_: ArithmeticException) {
        null
    }
}
