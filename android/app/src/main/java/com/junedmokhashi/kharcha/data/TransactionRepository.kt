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

    private companion object {
        const val MAX_TITLE_LENGTH = 120
        const val MAX_CATEGORY_LENGTH = 60
    }
}
