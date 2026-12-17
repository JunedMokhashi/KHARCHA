package com.junedmokhashi.kharcha.data

import com.junedmokhashi.kharcha.data.local.TransactionDao
import com.junedmokhashi.kharcha.data.local.TransactionEntity
import com.junedmokhashi.kharcha.domain.parser.SmsTransactionCandidate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class TransactionRepositorySmsImportTest {
    @Test
    fun importingSameSmsTwiceOnlyInsertsItOnce() = kotlinx.coroutines.runBlocking {
        val dao = InMemoryTransactionDao()
        val repository = TransactionRepository(dao)
        val candidate = candidate("stable-key")

        assertEquals(1, repository.importSmsTransactions(listOf(candidate)))
        assertEquals(0, repository.importSmsTransactions(listOf(candidate)))
        assertEquals(1, dao.rows.size)
    }

    @Test
    fun alreadyImportedKeysAreAvailableForIncrementalScanning() = kotlinx.coroutines.runBlocking {
        val dao = InMemoryTransactionDao()
        val repository = TransactionRepository(dao)
        repository.importSmsTransactions(listOf(candidate("already-imported")))

        assertEquals(setOf("already-imported"), repository.importedSmsKeys())
    }

    @Test
    fun latestImportedSmsTimestampIsUsedAsScanWatermark() = kotlinx.coroutines.runBlocking {
        val dao = InMemoryTransactionDao()
        val repository = TransactionRepository(dao)
        repository.importSmsTransactions(listOf(candidate("older", occurredAt = 1000L)))
        repository.importSmsTransactions(listOf(candidate("newer", occurredAt = 2000L)))

        assertEquals(2000L, repository.latestImportedSmsTimestamp())
    }

    @Test
    fun refundIsStoredAsIncome() = kotlinx.coroutines.runBlocking {
        val dao = InMemoryTransactionDao()
        val repository = TransactionRepository(dao)

        assertEquals(1, repository.importSmsTransactions(listOf(candidate("refund-key", "INCOME"))))
        assertEquals("INCOME", dao.rows.single().direction)
        assertEquals("SMS", dao.rows.single().source)
    }

    @Test
    fun invalidImportedAmountIsRejected(): Unit = kotlinx.coroutines.runBlocking {
        val repository = TransactionRepository(InMemoryTransactionDao())
        assertThrows(IllegalArgumentException::class.java) {
            kotlinx.coroutines.runBlocking {
                repository.importSmsTransactions(listOf(candidate("bad-key", amountPaise = 0L)))
            }
        }
    }

    private fun candidate(
        key: String,
        direction: String = "EXPENSE",
        amountPaise: Long = 2000L,
        occurredAt: Long = 1234L
    ) = SmsTransactionCandidate(
        deduplicationKey = key,
        amountPaise = amountPaise,
        direction = direction,
        title = "UPI payment",
        occurredAt = occurredAt,
        sender = "BANK",
        needsReview = false
    )

    private class InMemoryTransactionDao : TransactionDao {
        val rows = mutableListOf<TransactionEntity>()

        override fun observeAll(): Flow<List<TransactionEntity>> = flowOf(rows.toList())
        override suspend fun findById(id: Long): TransactionEntity? = rows.find { it.id == id }
        override suspend fun getImportedSmsKeys(): List<String> = rows.mapNotNull { it.deduplicationKey }
        override suspend fun getLatestImportedSmsTimestamp(): Long? =
            rows.filter { it.source == "SMS" }.maxOfOrNull { it.occurredAt }

        override suspend fun insertIfNew(transaction: TransactionEntity): Long {
            if (transaction.deduplicationKey != null &&
                rows.any { it.deduplicationKey == transaction.deduplicationKey }
            ) return -1L
            val id = (rows.maxOfOrNull { it.id } ?: 0L) + 1L
            rows.add(transaction.copy(id = id))
            return id
        }

        override suspend fun insert(transaction: TransactionEntity): Long {
            val id = (rows.maxOfOrNull { it.id } ?: 0L) + 1L
            rows.add(transaction.copy(id = id))
            return id
        }

        override suspend fun deleteById(id: Long) {
            rows.removeAll { it.id == id }
        }
    }
}
