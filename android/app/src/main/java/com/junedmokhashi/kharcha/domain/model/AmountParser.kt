package com.junedmokhashi.kharcha.domain.model

import java.math.BigDecimal
import java.math.RoundingMode

private val RUPEE_AMOUNT_PATTERN = Regex(
    """(?:\d+(?:\.\d{1,2})?|\d{1,2}(?:,\d{2})*,\d{3}(?:\.\d{1,2})?|\d{1,3}(?:,\d{3})+(?:\.\d{1,2})?)"""
)

/** Converts a user-entered rupee amount to paise without floating-point rounding. */
fun parseRupeesToPaise(input: String): Long? {
    val normalized = input.trim()
    if (!RUPEE_AMOUNT_PATTERN.matches(normalized)) return null

    return try {
        BigDecimal(normalized.replace(",", ""))
            .movePointRight(2)
            .setScale(0, RoundingMode.UNNECESSARY)
            .longValueExact()
            .takeIf { it > 0 }
    } catch (_: NumberFormatException) {
        null
    } catch (_: ArithmeticException) {
        null
    }
}
