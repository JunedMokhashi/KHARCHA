package com.junedmokhashi.kharcha.domain.model

import java.math.BigInteger

/** Formats a non-negative amount stored in paise without floating-point conversion. */
fun formatRupees(amountPaise: Long): String =
    formatRupees(BigInteger.valueOf(amountPaise))

/** Formats large aggregate totals with deterministic Indian digit grouping. */
fun formatRupees(amountPaise: BigInteger): String {
    require(amountPaise.signum() >= 0) { "Amount cannot be negative" }
    val parts = amountPaise.divideAndRemainder(BigInteger.valueOf(100))
    val digits = parts[0].toString()
    val groupedRupees = if (digits.length <= 3) {
        digits
    } else {
        val lastThree = digits.takeLast(3)
        val prefix = digits.dropLast(3)
        val groups = prefix.reversed().chunked(2).map { it.reversed() }.asReversed()
        groups.joinToString(",") + "," + lastThree
    }
    return "₹" + groupedRupees + "." + parts[1].toString().padStart(2, '0')
}
