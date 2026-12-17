package com.junedmokhashi.kharcha.domain.model

import java.math.BigInteger
import java.text.NumberFormat
import java.util.Locale

/** Formats a non-negative amount stored in paise without floating-point conversion. */
fun formatRupees(amountPaise: Long): String =
    formatRupees(BigInteger.valueOf(amountPaise))

/** Formats large aggregate totals without overflowing a Long. */
fun formatRupees(amountPaise: BigInteger): String {
    require(amountPaise.signum() >= 0) { "Amount cannot be negative" }
    val parts = amountPaise.divideAndRemainder(BigInteger.valueOf(100))
    val rupees = NumberFormat.getIntegerInstance(Locale("en", "IN")).format(parts[0])
    return "₹$" + rupees + "." + parts[1].toString().padStart(2, '0')
}
