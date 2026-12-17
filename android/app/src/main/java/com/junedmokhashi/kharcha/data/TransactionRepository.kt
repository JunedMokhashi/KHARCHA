package com.junedmokhashi.kharcha.data

import com.junedmokhashi.kharcha.data.local.TransactionDao
import com.junedmokhashi.kharcha.data.local.TransactionEntity
import kotlinx.coroutines.flow.Flow

class TransactionRepository(private val dao: TransactionDao) {
    fun observeTransactions(): Flow<List<TransactionEntity>> = dao.observeAll()

    suspend fun addManualTransaction(
        amountPaise: Long,
        direction: String,
        title: String,
        category: String
    ) {
        require(amountPaise > 0) { "Amount must be greater than zero" }
        require(direction == "EXPENSE" || direction == "INCOME") { "Invalid transaction direction" }

        val cleanTitle = title.trim()
        val cleanCategory = category.trim()
        require(cleanTitle.isNotEmpty()) { "Description is required" }
        require(cleanCategory.isNotEmpty()) { "Category is required" }
        require(cleanTitle.length <= MAX_TITLE_LENGTH) { "Description is too long" }
        require(cleanCategory.length <= MAX_CATEGORY_LENGTH) { "Category is too long" }

        dao.insert(
            TransactionEntity(
                amountPaise = amountPaise,
                direction = direction,
                title = cleanTitle,
                category = cleanCategory,
                occurredAt = System.currentTimeMillis(),
                source = "MANUAL"
            )
        )
    }

    suspend fun importSmsTransactions(candidates: List<com.junedmokhashi.kharcha.domain.parser.SmsTransactionCandidate>): Int {\n        var imported = 0\n        candidates.forEach { candidate ->\n            require(candidate.amountPaise > 0) { "Imported amount must be positive" }\n            require(candidate.direction == "EXPENSE" || candidate.direction == "INCOME") { "Invalid imported direction" }\n            val rowId = dao.insertIfNew(\n                TransactionEntity(\n                    amountPaise = candidate.amountPaise,\n                    direction = candidate.direction,\n                    title = candidate.title.trim().ifBlank { "UPI transaction" },\n                    category = "Other",\n                    occurredAt = candidate.occurredAt,\n                    source = "SMS",\n                    deduplicationKey = candidate.deduplicationKey\n                )\n            )\n            if (rowId != -1L) imported++\n        }\n        return imported\n    }\n\n    private companion object {
        const val MAX_TITLE_LENGTH = 120
        const val MAX_CATEGORY_LENGTH = 60
    }
}
