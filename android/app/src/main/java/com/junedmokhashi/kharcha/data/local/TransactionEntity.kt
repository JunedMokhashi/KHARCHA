package com.junedmokhashi.kharcha.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "transactions",
    indices = [Index(value = ["deduplicationKey"], unique = true)]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Amount in paise. Must be positive; direction determines income or expense. */
    val amountPaise: Long,
    /** EXPENSE or INCOME. */
    val direction: String,
    val title: String,
    val category: String,
    val note: String? = null,
    /** Epoch milliseconds. */
    val occurredAt: Long,
    /** MANUAL or SMS. */
    val source: String = "MANUAL",
    /** Stable local key for imported records, when available. */
    val deduplicationKey: String? = null
)
