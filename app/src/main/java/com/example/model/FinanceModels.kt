package com.example.model

enum class FlowType(val label: String) {
    EXPENSE("Expense"),
    INCOME("Income"),
    SAVINGS("Savings"),
    TRANSFER("Transfer");

    companion object {
        fun fromStringOrNull(raw: String?): FlowType? =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
    }
}

enum class ViewMode(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    THREE_MONTHS("3 Months"),
    SIX_MONTHS("6 Months"),
    YEARLY("Yearly");

    companion object {
        fun fromStringOrDefault(raw: String?): ViewMode =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: MONTHLY
    }
}

enum class AppTab(val label: String) {
    RECORDS("Records"),
    ANALYSIS("Analysis"),
    BUDGETS("Budgets"),
    ACCOUNTS("Accounts"),
    MANAGE("Manage")
}

data class Account(
    val id: String,
    val name: String,
    val openingBalance: Double = 0.0,
    val isSavingsAccount: Boolean = false,
    val sortOrder: Int = 0
)

data class FinanceType(
    val id: String,
    val name: String,
    val flow: FlowType,
    val monthlyBudget: Double = 0.0,
    val sortOrder: Int = 0
)

data class Category(
    val id: String,
    val name: String,
    val sortOrder: Int = 0
)

data class RecurringRule(
    val id: String,
    val name: String,
    val typeId: String,
    val categoryId: String? = null,
    val estimatedAmount: Double = 0.0,
    val intervalMonths: Int = 1,
    val startYear: Int = 2026,
    val startMonth: Int = 12,
    val isActive: Boolean = true
)

data class Transaction(
    val id: String,
    val date: String, // Strict local YYYY-MM-DD
    val amount: Double,
    val flow: FlowType,
    val typeId: String,
    val categoryId: String? = null,
    val fromAccountId: String,
    val toAccountId: String? = null,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class DisplaySettings(
    val schemaVersion: Int = 1,
    val viewMode: ViewMode = ViewMode.MONTHLY,
    val carryOverEnabled: Boolean = true,
    val showTotals: Boolean = true
)

data class PeriodRange(
    val startDate: String, // YYYY-MM-DD inclusive
    val endDate: String,   // YYYY-MM-DD inclusive
    val label: String,
    val anchorYear: Int,
    val anchorMonth: Int,
    val anchorDay: Int
)

data class PeriodSummary(
    val carryOverIn: Double = 0.0,
    val periodIncome: Double = 0.0,
    val periodExpense: Double = 0.0,
    val periodSavings: Double = 0.0, // Always positive (+)
    val periodTransferSavingsToSpendable: Double = 0.0,
    val periodTransferSpendableToSavings: Double = 0.0,
    val spendableBalance: Double = 0.0,
    val totalPendingRecurringDue: Double = 0.0,
    val balanceAfterPendingDue: Double = 0.0
)

data class RecurringDueItem(
    val rule: RecurringRule,
    val typeName: String,
    val flow: FlowType,
    val categoryName: String?,
    val isPaid: Boolean,
    val actualPaidAmount: Double,
    val pendingAmount: Double
)

data class TypeBreakdownItem(
    val typeId: String,
    val typeName: String,
    val amount: Double,
    val percentage: Double,
    val count: Int
)

data class SavingsBreakdownItem(
    val typeId: String,
    val typeName: String,
    val periodAmount: Double,      // Always positive (+)
    val cumulativeAmount: Double,  // Always positive (+)
    val periodShare: Double
)

data class CategoryBreakdownItem(
    val categoryId: String?,
    val categoryName: String,
    val amount: Double,
    val percentage: Double,
    val count: Int
)

data class MonthlyDashboardRow(
    val month: Int, // 1..12
    val monthLabel: String,
    val carryOverIn: Double,
    val income: Double,
    val expense: Double,
    val savings: Double, // Always positive (+)
    val closingSpendable: Double,
    val cumulativeSavings: Double, // Always positive (+)
    val scheduledRecurringForecast: Double
)

data class YearlyDashboardData(
    val year: Int,
    val rows: List<MonthlyDashboardRow>,
    val totalIncome: Double,
    val totalExpense: Double,
    val totalSavings: Double,
    val totalRecurringForecast: Double,
    val endClosingSpendable: Double,
    val endCumulativeSavings: Double,
    val avgIncome: Double,
    val avgExpense: Double,
    val avgSavings: Double,
    val avgRecurringForecast: Double
)

data class BudgetItemSummary(
    val type: FinanceType,
    val spent: Double,
    val limit: Double,
    val remaining: Double,
    val percentUsed: Double
)

data class AccountSummary(
    val account: Account,
    val currentBalance: Double,
    val transactionCount: Int
)

data class AllTimeTotals(
    val netWorth: Double = 0.0,
    val incomeSoFar: Double = 0.0,
    val expenseSoFar: Double = 0.0,
    val savingsSoFar: Double = 0.0 // Always positive (+)
)

data class TransactionGroup(
    val date: String,
    val formattedDate: String,
    val transactions: List<Transaction>,
    val dayNetExpense: Double,
    val dayNetIncome: Double,
    val dayNetSavings: Double
)

data class TransactionFilter(
    val query: String = "",
    val flow: FlowType? = null,
    val typeId: String? = null,
    val categoryId: String? = null,
    val accountId: String? = null
) {
    val isActive: Boolean
        get() = query.isNotBlank() || flow != null || typeId != null || categoryId != null || accountId != null
}

data class TransactionDraft(
    val editingTransactionId: String? = null,
    val amountText: String = "",
    val flow: FlowType = FlowType.EXPENSE,
    val typeId: String = "",
    val categoryId: String? = null,
    val fromAccountId: String = "",
    val toAccountId: String? = null,
    val notes: String = "",
    val date: String = ""
)

data class BackupSnapshot(
    val schemaVersion: Int = 1,
    val storageKey: String = "pf_tracker_v1",
    val accounts: List<Account>,
    val types: List<FinanceType>,
    val categories: List<Category>,
    val recurringRules: List<RecurringRule>,
    val transactions: List<Transaction>,
    val settings: DisplaySettings
)
