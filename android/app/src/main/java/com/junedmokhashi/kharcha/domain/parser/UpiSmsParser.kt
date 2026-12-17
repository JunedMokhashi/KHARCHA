package com.junedmokhashi.kharcha.domain.parser

import com.junedmokhashi.kharcha.domain.model.parseRupeesToPaise
import java.security.MessageDigest
import java.util.Locale

/** A parsed candidate contains no raw SMS body and is safe to pass to the review UI. */
data class SmsTransactionCandidate(
    val deduplicationKey: String,
    val amountPaise: Long,
    val direction: String,
    val title: String,
    val occurredAt: Long,
    val sender: String,
    val needsReview: Boolean
)

sealed interface SmsParseResult {
    data class Candidate(val transaction: SmsTransactionCandidate) : SmsParseResult
    data class NeedsReview(val reason: String) : SmsParseResult
    data object Ignored : SmsParseResult
}

/**
 * Conservative parser for common Indian bank/UPI alerts.
 * It deliberately ignores failed, pending, OTP, and reversal messages.
 * Every candidate is reviewed before it can be persisted.
 */
object UpiSmsParser {
    private val amountPattern = Regex(
        """(?i)(?:₹|\bINR\s*|\bRs\.?\s*)([0-9][0-9,]*(?:\.\d{1,2})?)"""
    )
    private val debitPattern = Regex(
        """(?i)\b(debit(?:ed)?|deducted|sent|paid|spent|withdrawn|transferred\s+from)\b"""
    )
    private val creditPattern = Regex(
        """(?i)\b(credit(?:ed)?|received|deposited|refund(?:ed)?)\b"""
    )
    private val successPattern = Regex(
        """(?i)\b(success(?:ful(?:ly)?)?|completed|debit(?:ed)?|credit(?:ed)?|sent|paid|received|transferred|refund(?:ed?)?)\b"""
    )
    private val rejectedPattern = Regex(
        """(?i)\b(failed|failure|declined|pending|processing|cancelled|canceled|reversed|reversal|will\s+be\s+(?:debited|credited)|unsuccessful|not\s+processed|otp|one.?time.?password)\b"""
    )

    fun parse(sender: String, body: String, timestamp: Long): SmsParseResult {
        if (body.isBlank() || rejectedPattern.containsMatchIn(body)) return SmsParseResult.Ignored
        if (!successPattern.containsMatchIn(body)) return SmsParseResult.Ignored

        // Ignore trailing available-balance figures; they are not the transaction amount.
        val balanceMarker = Regex("""(?i)\b(avl\.?\s*bal|available\s+balance|bal(?:ance)?\s+is)\b""")
            .find(body)?.range?.first
        val transactionText = balanceMarker?.let { body.substring(0, it) } ?: body
        val amounts = amountPattern.findAll(transactionText)
            .mapNotNull { parseRupeesToPaise(it.groupValues[1]) }
            .distinct()
            .toList()
        if (amounts.size != 1) {
            return SmsParseResult.NeedsReview("The message does not contain one unambiguous transaction amount.")
        }

        val isDebit = debitPattern.containsMatchIn(body)
        val isCredit = creditPattern.containsMatchIn(body)
        if (isDebit == isCredit) {
            return SmsParseResult.NeedsReview("The payment direction is unclear.")
        }

        val merchant = Regex("""(?i)\bto\s+([A-Za-z0-9][A-Za-z0-9 ._@-]{1,35})""")
            .find(body)?.groupValues?.get(1)?.trim()?.trimEnd('.', ',')
        val title = merchant?.takeIf { it.isNotBlank() } ?: "UPI transaction"
        val keySource = sender.trim().lowercase(Locale.ROOT) + "|" + timestamp + "|" +
            body.trim().replace(Regex("\\s+"), " ").lowercase(Locale.ROOT)
        val key = MessageDigest.getInstance("SHA-256")
            .digest(keySource.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

        return SmsParseResult.Candidate(
            SmsTransactionCandidate(
                deduplicationKey = key,
                amountPaise = amounts.single(),
                direction = if (isDebit) "EXPENSE" else "INCOME",
                title = title.take(120),
                occurredAt = timestamp,
                sender = sender.take(80),
                needsReview = merchant == null
            )
        )
    }
}
