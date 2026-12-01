package com.example.data

import com.example.engine.BackupSerializer
import com.example.engine.SeedData
import com.example.model.Account
import com.example.model.BackupSnapshot
import com.example.model.Category
import com.example.model.DisplaySettings
import com.example.model.FinanceType
import com.example.model.RecurringRule
import com.example.model.Transaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class FinanceRepository(private val dao: FinanceDao) {

    val accounts: Flow<List<Account>> = dao.observeAccounts().map { list -> list.map { it.toDomain() } }
    val types: Flow<List<FinanceType>> = dao.observeTypes().map { list -> list.map { it.toDomain() } }
    val categories: Flow<List<Category>> = dao.observeCategories().map { list -> list.map { it.toDomain() } }
    val recurringRules: Flow<List<RecurringRule>> = dao.observeRecurringRules().map { list -> list.map { it.toDomain() } }
    val transactions: Flow<List<Transaction>> = dao.observeTransactions().map { list -> list.map { it.toDomain() } }
    val settings: Flow<DisplaySettings> = dao.observeSettings().map { it?.toDomain() ?: SeedData.defaultSettings() }

    /**
     * Defensive initialization: if DB is empty or missing required core arrays, seed defaults with 0 transactions.
     */
    suspend fun ensureSeeded() {
        try {
            val accCount = dao.countAccounts()
            val typeCount = dao.countTypes()
            if (accCount == 0 || typeCount == 0) {
                resetToCleanDefaults()
            }
        } catch (_: Exception) {
            runCatching { resetToCleanDefaults() }
        }
    }

    suspend fun resetToCleanDefaults() {
        dao.replaceAllData(
            accounts = SeedData.defaultAccounts().map { it.toEntity() },
            types = SeedData.defaultTypes().map { it.toEntity() },
            categories = SeedData.defaultCategories().map { it.toEntity() },
            rules = SeedData.defaultRecurringRules().map { it.toEntity() },
            transactions = emptyList(),
            settings = SeedData.defaultSettings().toEntity()
        )
    }

    suspend fun loadSampleData(anchorYear: Int, anchorMonth: Int) {
        val sampleAccounts = SeedData.generateSampleAccounts()
        val sampleTypes = SeedData.generateSampleBudgets(SeedData.defaultTypes())
        val sampleCategories = SeedData.defaultCategories()
        val sampleRules = SeedData.defaultRecurringRules()
        val sampleTransactions = SeedData.generateSampleTransactions(anchorYear, anchorMonth)
        dao.replaceAllData(
            accounts = sampleAccounts.map { it.toEntity() },
            types = sampleTypes.map { it.toEntity() },
            categories = sampleCategories.map { it.toEntity() },
            rules = sampleRules.map { it.toEntity() },
            transactions = sampleTransactions.map { it.toEntity() },
            settings = SeedData.defaultSettings().toEntity()
        )
    }

    suspend fun upsertTransaction(tx: Transaction) = dao.upsertTransaction(tx.toEntity())
    suspend fun deleteTransaction(id: String) = dao.deleteTransactionById(id)

    suspend fun upsertAccount(account: Account) = dao.upsertAccount(account.toEntity())
    suspend fun deleteAccount(id: String) = dao.deleteAccountById(id)

    suspend fun upsertType(type: FinanceType) = dao.upsertType(type.toEntity())
    suspend fun deleteType(id: String) = dao.deleteTypeById(id)

    suspend fun upsertCategory(category: Category) = dao.upsertCategory(category.toEntity())
    suspend fun deleteCategory(id: String) = dao.deleteCategoryById(id)

    suspend fun upsertRecurringRule(rule: RecurringRule) = dao.upsertRecurringRule(rule.toEntity())
    suspend fun deleteRecurringRule(id: String) = dao.deleteRecurringRuleById(id)

    suspend fun updateSettings(settings: DisplaySettings) = dao.upsertSettings(settings.toEntity())

    suspend fun importJsonBackup(rawJson: String): Result<BackupSnapshot> {
        val parsed = BackupSerializer.fromJson(rawJson)
        return parsed.onSuccess { snapshot ->
            dao.replaceAllData(
                accounts = snapshot.accounts.map { it.toEntity() },
                types = snapshot.types.map { it.toEntity() },
                categories = snapshot.categories.map { it.toEntity() },
                rules = snapshot.recurringRules.map { it.toEntity() },
                transactions = snapshot.transactions.map { it.toEntity() },
                settings = snapshot.settings.toEntity()
            )
        }
    }
}
