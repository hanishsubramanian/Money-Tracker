package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        AccountEntity::class,
        FinanceTypeEntity::class,
        CategoryEntity::class,
        RecurringRuleEntity::class,
        TransactionEntity::class,
        DisplaySettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class RupeeLedgerDatabase : RoomDatabase() {
    abstract fun financeDao(): FinanceDao

    companion object {
        @Volatile
        private var INSTANCE: RupeeLedgerDatabase? = null

        fun getInstance(context: Context): RupeeLedgerDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RupeeLedgerDatabase::class.java,
                    "pf_tracker_v1.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
