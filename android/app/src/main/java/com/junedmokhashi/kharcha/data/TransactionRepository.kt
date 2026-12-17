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

    suspend fun importedSmsKeys(): Set<String> = dao.getImportedSmsKeys().toSet()

    suspend fun latestImportedSmsTimestamp(): Long? = dao.getLatestImportedSmsTimestamp()

    suspend fun importSmsTransactions(candidates: List<com.junedmokhashi.kharcha.domain.parser.SmsTransactionCandidate>): Int {
        var imported = 0
        candidates.forEach { candidate ->
            require(candidate.amountPaise > 0) { "Imported amount must be positive" }
            require(candidate.direction == "EXPENSE" || candidate.direction == "INCOME") { "Invalid imported direction" }
            val rowId = dao.insertIfNew(
                TransactionEntity(
                    amountPaise = candidate.amountPaise,
                    direction = candidate.direction,
                    title = candidate.title.trim().ifBlank { "UPI transaction" },
                    category = "Other",
                    occurredAt = candidate.occurredAt,
                    source = "SMS",
                    deduplicationKey = candidate.deduplicationKey
                )
            )
            if (rowId != -1L) imported++
        }
        return imported
    }

    private companion object {
        const val MAX_TITLE_LENGTH = 120
        const val MAX_CATEGORY_LENGTH = 60
    }
}
