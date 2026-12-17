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
        require(direction == "EXPENSE" || direction == "INCOME")
        require(title.isNotBlank())
        require(category.isNotBlank())

        dao.insert(
            TransactionEntity(
                amountPaise = amountPaise,
                direction = direction,
                title = title.trim(),
                category = category.trim(),
                occurredAt = System.currentTimeMillis(),
                source = "MANUAL"
            )
        )
    }
}
