package com.junedmokhashi.kharcha.domain.model

import java.util.Locale

/** Formats a non-negative amount stored in paise without floating-point conversion. */
fun formatRupees(amountPaise: Long): String {
    require(amountPaise >= 0) { "Amount cannot be negative" }
    val rupees = amountPaise / 100
    val paise = amountPaise % 100
    return "₹" + String.format(Locale("en", "IN"), "%,d.%02d", rupees, paise)
}
