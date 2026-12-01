package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction as RoomTransaction
import kotlinx.coroutines.flow.Flow

@Dao
interface FinanceDao {
    // Accounts
    @Query("SELECT * FROM accounts ORDER BY sortOrder ASC, name ASC")
    fun observeAccounts(): Flow<List<AccountEntity>>

    @Query("SELECT COUNT(*) FROM accounts")
    suspend fun countAccounts(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccount(account: AccountEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccounts(accounts: List<AccountEntity>)

    @Query("DELETE FROM accounts WHERE id = :id")
    suspend fun deleteAccountById(id: String)

    @Query("DELETE FROM accounts")
    suspend fun clearAccounts()

    // Types
    @Query("SELECT * FROM finance_types ORDER BY sortOrder ASC, name ASC")
    fun observeTypes(): Flow<List<FinanceTypeEntity>>

    @Query("SELECT COUNT(*) FROM finance_types")
    suspend fun countTypes(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertType(type: FinanceTypeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTypes(types: List<FinanceTypeEntity>)

    @Query("DELETE FROM finance_types WHERE id = :id")
    suspend fun deleteTypeById(id: String)

    @Query("DELETE FROM finance_types")
    suspend fun clearTypes()

    // Categories
    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, name ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategory(category: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategories(categories: List<CategoryEntity>)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategoryById(id: String)

    @Query("DELETE FROM categories")
    suspend fun clearCategories()

    // Recurring Rules
    @Query("SELECT * FROM recurring_rules ORDER BY name ASC")
    fun observeRecurringRules(): Flow<List<RecurringRuleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecurringRule(rule: RecurringRuleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecurringRules(rules: List<RecurringRuleEntity>)

    @Query("DELETE FROM recurring_rules WHERE id = :id")
    suspend fun deleteRecurringRuleById(id: String)

    @Query("DELETE FROM recurring_rules")
    suspend fun clearRecurringRules()

    // Transactions
    @Query("SELECT * FROM transactions ORDER BY date DESC, createdAt DESC")
    fun observeTransactions(): Flow<List<TransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransaction(transaction: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransactions(transactions: List<TransactionEntity>)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransactionById(id: String)

    @Query("DELETE FROM transactions")
    suspend fun clearTransactions()

    // Display Settings
    @Query("SELECT * FROM display_settings WHERE id = 1")
    fun observeSettings(): Flow<DisplaySettingsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: DisplaySettingsEntity)

    // Atomic replacement for restore / sample load / reset
    @RoomTransaction
    suspend fun replaceAllData(
        accounts: List<AccountEntity>,
        types: List<FinanceTypeEntity>,
        categories: List<CategoryEntity>,
        rules: List<RecurringRuleEntity>,
        transactions: List<TransactionEntity>,
        settings: DisplaySettingsEntity
    ) {
        clearTransactions()
        clearRecurringRules()
        clearCategories()
        clearTypes()
        clearAccounts()
        upsertAccounts(accounts)
        upsertTypes(types)
        upsertCategories(categories)
        upsertRecurringRules(rules)
        upsertTransactions(transactions)
        upsertSettings(settings)
    }
}
