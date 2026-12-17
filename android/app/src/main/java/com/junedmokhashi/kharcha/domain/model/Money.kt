package com.junedmokhashi.kharcha.domain.model

import java.math.BigInteger
import java.util.Locale

/** Formats a non-negative amount stored in paise without floating-point conversion. */
fun formatRupees(amountPaise: Long): String =
    formatRupees(BigInteger.valueOf(amountPaise))

/** Formats large aggregate totals without overflowing a Long. */
fun formatRupees(amountPaise: BigInteger): String {
    require(amountPaise.signum() >= 0) { "Amount cannot be negative" }
    val parts = amountPaise.divideAndRemainder(BigInteger.valueOf(100))
    return "₹" + String.format(
        Locale("en", "IN"),
        "%s.%02d",
        parts[0].toString().reversed().chunked(3).mapIndexed { index, chunk ->
            if (index == 0) chunk.reversed() else chunk.reversed()
        }.asReversed().joinToString(","),
        parts[1].toInt()
    )
}
