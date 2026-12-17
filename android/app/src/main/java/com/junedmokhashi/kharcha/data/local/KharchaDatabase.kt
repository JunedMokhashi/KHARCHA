package com.junedmokhashi.kharcha.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [TransactionEntity::class], version = 1, exportSchema = false)
abstract class KharchaDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao

    companion object {
        @Volatile
        private var instance: KharchaDatabase? = null

        fun getInstance(context: Context): KharchaDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    KharchaDatabase::class.java,
                    DATABASE_NAME
                )
                    // Deliberately do not enable destructive migrations: user transaction
                    // history must never be silently dropped during an app upgrade.
                    .build()
                    .also { instance = it }
            }

        private const val DATABASE_NAME = "kharcha.db"
    }
}
