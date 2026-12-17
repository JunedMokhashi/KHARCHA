package com.junedmokhashi.kharcha.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY occurredAt DESC, id DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfNew(transaction: TransactionEntity): Long

    @Insert
    suspend fun insert(transaction: TransactionEntity): Long

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COALESCE(SUM(amountPaise), 0) FROM transactions WHERE direction = 'EXPENSE' AND occurredAt >= :startInclusive AND occurredAt < :endExclusive")
    fun observeExpenseTotal(startInclusive: Long, endExclusive: Long): Flow<Long>

    @Query("SELECT COALESCE(SUM(amountPaise), 0) FROM transactions WHERE direction = 'INCOME' AND occurredAt >= :startInclusive AND occurredAt < :endExclusive")
    fun observeIncomeTotal(startInclusive: Long, endExclusive: Long): Flow<Long>
}
