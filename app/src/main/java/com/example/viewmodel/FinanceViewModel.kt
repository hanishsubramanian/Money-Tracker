package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.FinanceRepository
import com.example.data.RupeeLedgerDatabase
import com.example.engine.BackupSerializer
import com.example.engine.DateUtils
import com.example.engine.FinanceEngine
import com.example.engine.Formatters.round2
import com.example.engine.SeedData
import com.example.model.Account
import com.example.model.AccountSummary
import com.example.model.AllTimeTotals
import com.example.model.AppTab
import com.example.model.BackupSnapshot
import com.example.model.BudgetItemSummary
import com.example.model.Category
import com.example.model.CategoryBreakdownItem
import com.example.model.DisplaySettings
import com.example.model.FinanceType
import com.example.model.FlowType
import com.example.model.PeriodRange
import com.example.model.PeriodSummary
import com.example.model.RecurringDueItem
import com.example.model.RecurringRule
import com.example.model.SavingsBreakdownItem
import com.example.model.Transaction
import com.example.model.TransactionDraft
import com.example.model.TransactionFilter
import com.example.model.TransactionGroup
import com.example.model.TypeBreakdownItem
import com.example.model.ViewMode
import com.example.model.YearlyDashboardData
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class FinanceUiState(
    val isReady: Boolean = false,
    val selectedTab: AppTab = AppTab.RECORDS,
    val accounts: List<Account> = emptyList(),
    val types: List<FinanceType> = emptyList(),
    val categories: List<Category> = emptyList(),
    val recurringRules: List<RecurringRule> = emptyList(),
    val transactions: List<Transaction> = emptyList(),
    val settings: DisplaySettings = SeedData.defaultSettings(),
    val periodRange: PeriodRange = DateUtils.getPeriodRange(2026, 12, 1, ViewMode.MONTHLY),
    val periodSummary: PeriodSummary = PeriodSummary(),
    val recurringDueItems: List<RecurringDueItem> = emptyList(),
    val filter: TransactionFilter = TransactionFilter(),
    val filteredTransactionGroups: List<TransactionGroup> = emptyList(),
    val totalFilteredCount: Int = 0,
    val expenseBreakdown: List<TypeBreakdownItem> = emptyList(),
    val savingsBreakdown: List<SavingsBreakdownItem> = emptyList(),
    val drillDownTypeId: String? = SeedData.TYPE_ELECTRICITY, // null = All Types
    val categoryDrillDown: List<CategoryBreakdownItem> = emptyList(),
    val analysisSubTab: Int = 0, // 0 = Period Analysis, 1 = Yearly Dashboard
    val yearlyDashboardYear: Int = 2026,
    val yearlyDashboard: YearlyDashboardData? = null,
    val budgets: List<BudgetItemSummary> = emptyList(),
    val accountSummaries: List<AccountSummary> = emptyList(),
    val allTimeTotals: AllTimeTotals = AllTimeTotals(),
    val activeTransactionDraft: TransactionDraft? = null,
    val showDisplayOptions: Boolean = false
)

private data class NavUiInputs(
    val selectedTab: AppTab,
    val anchor: Triple<Int, Int, Int>,
    val filter: TransactionFilter,
    val analysisSubTab: Int,
    val yearlyYear: Int,
    val drillDownTypeId: String?,
    val draft: TransactionDraft?,
    val showDisplayOptions: Boolean
)

private data class RepoSnapshot(
    val accounts: List<Account>,
    val types: List<FinanceType>,
    val categories: List<Category>,
    val rules: List<RecurringRule>,
    val transactions: List<Transaction>,
    val settings: DisplaySettings
)

class FinanceViewModel(
    private val repository: FinanceRepository
) : ViewModel() {

    private val initialToday = DateUtils.todayTriple()

    private val selectedTabFlow = MutableStateFlow(AppTab.RECORDS)
    private val anchorFlow = MutableStateFlow(initialToday)
    private val filterFlow = MutableStateFlow(TransactionFilter())
    private val analysisSubTabFlow = MutableStateFlow(0)
    private val yearlyYearFlow = MutableStateFlow(initialToday.first)
    private val drillDownTypeIdFlow = MutableStateFlow<String?>(SeedData.TYPE_ELECTRICITY)
    private val draftFlow = MutableStateFlow<TransactionDraft?>(null)
    private val showDisplayOptionsFlow = MutableStateFlow(false)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    private val repoSnapshotFlow = combine(
        repository.accounts,
        repository.types,
        repository.categories,
        repository.recurringRules,
        repository.transactions
    ) { accounts, types, categories, rules, transactions ->
        RepoSnapshot(accounts, types, categories, rules, transactions, SeedData.defaultSettings())
    }.combine(repository.settings) { snap, settings ->
        snap.copy(settings = settings)
    }

    private val navInputsFlow = combine(
        selectedTabFlow,
        anchorFlow,
        filterFlow,
        analysisSubTabFlow,
        yearlyYearFlow
    ) { tab, anchor, filter, subTab, year ->
        NavUiInputs(tab, anchor, filter, subTab, year, SeedData.TYPE_ELECTRICITY, null, false)
    }.combine(
        combine(drillDownTypeIdFlow, draftFlow, showDisplayOptionsFlow) { drill, draft, opts ->
            Triple(drill, draft, opts)
        }
    ) { nav, extra ->
        nav.copy(
            drillDownTypeId = extra.first,
            draft = extra.second,
            showDisplayOptions = extra.third
        )
    }

    val uiState: StateFlow<FinanceUiState> = combine(
        repoSnapshotFlow,
        navInputsFlow
    ) { repo, nav ->
        val (ay, am, ad) = nav.anchor
        val periodRange = DateUtils.getPeriodRange(ay, am, ad, repo.settings.viewMode)

        val dueItems = FinanceEngine.computeRecurringDueForMonth(
            rules = repo.rules,
            transactions = repo.transactions,
            types = repo.types,
            categories = repo.categories,
            year = ay,
            month = am
        )

        val periodSummary = FinanceEngine.computePeriodSummary(
            accounts = repo.accounts,
            transactions = repo.transactions,
            periodRange = periodRange,
            carryOverEnabled = repo.settings.carryOverEnabled,
            recurringDueItems = dueItems
        )

        val filteredTxs = FinanceEngine.filterTransactions(
            transactions = repo.transactions,
            periodRange = periodRange,
            filter = nav.filter,
            types = repo.types,
            categories = repo.categories,
            accounts = repo.accounts
        )
        val groupedTxs = FinanceEngine.groupTransactionsByDate(filteredTxs)

        val expenseBreakdown = FinanceEngine.computeExpenseBreakdownByType(
            transactions = repo.transactions,
            types = repo.types,
            periodRange = periodRange
        )
        val savingsBreakdown = FinanceEngine.computeSavingsBreakdown(
            transactions = repo.transactions,
            types = repo.types,
            periodRange = periodRange
        )

        // Ensure drillDownTypeId stays valid if user deleted that type
        val validDrillTypeId = if (nav.drillDownTypeId != null && repo.types.none { it.id == nav.drillDownTypeId }) {
            repo.types.firstOrNull { it.name.equals("Electricity", ignoreCase = true) }?.id
                ?: repo.types.firstOrNull { it.flow == FlowType.EXPENSE }?.id
        } else {
            nav.drillDownTypeId
        }

        val categoryDrillDown = FinanceEngine.computeCategoryDrillDown(
            transactions = repo.transactions,
            categories = repo.categories,
            periodRange = periodRange,
            selectedTypeId = validDrillTypeId
        )

        val yearlyDashboard = FinanceEngine.computeYearlyDashboard(
            year = nav.yearlyYear,
            accounts = repo.accounts,
            transactions = repo.transactions,
            rules = repo.rules,
            carryOverEnabled = repo.settings.carryOverEnabled
        )

        val budgets = FinanceEngine.computeBudgets(
            types = repo.types,
            transactions = repo.transactions,
            periodRange = periodRange
        )

        val accountSummaries = FinanceEngine.computeAccountSummaries(
            accounts = repo.accounts,
            transactions = repo.transactions
        )

        val allTimeTotals = FinanceEngine.computeAllTimeTotals(
            accounts = repo.accounts,
            transactions = repo.transactions
        )

        FinanceUiState(
            isReady = repo.accounts.isNotEmpty() || repo.types.isNotEmpty(),
            selectedTab = nav.selectedTab,
            accounts = repo.accounts,
            types = repo.types,
            categories = repo.categories,
            recurringRules = repo.rules,
            transactions = repo.transactions,
            settings = repo.settings,
            periodRange = periodRange,
            periodSummary = periodSummary,
            recurringDueItems = dueItems,
            filter = nav.filter,
            filteredTransactionGroups = groupedTxs,
            totalFilteredCount = filteredTxs.size,
            expenseBreakdown = expenseBreakdown,
            savingsBreakdown = savingsBreakdown,
            drillDownTypeId = validDrillTypeId,
            categoryDrillDown = categoryDrillDown,
            analysisSubTab = nav.analysisSubTab,
            yearlyDashboardYear = nav.yearlyYear,
            yearlyDashboard = yearlyDashboard,
            budgets = budgets,
            accountSummaries = accountSummaries,
            allTimeTotals = allTimeTotals,
            activeTransactionDraft = nav.draft,
            showDisplayOptions = nav.showDisplayOptions
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FinanceUiState()
    )

    // Navigation & Period Actions
    fun selectTab(tab: AppTab) {
        selectedTabFlow.value = tab
    }

    fun shiftPeriod(delta: Int) {
        val current = anchorFlow.value
        val viewMode = uiState.value.settings.viewMode
        anchorFlow.value = DateUtils.shiftAnchor(current.first, current.second, current.third, viewMode, delta)
    }

    fun jumpToToday() {
        anchorFlow.value = DateUtils.todayTriple()
    }

    fun setAnalysisSubTab(index: Int) {
        analysisSubTabFlow.value = index.coerceIn(0, 1)
    }

    fun shiftYearlyDashboardYear(delta: Int) {
        yearlyYearFlow.value = (yearlyYearFlow.value + delta).coerceIn(2000, 2100)
    }

    fun setDrillDownType(typeId: String?) {
        drillDownTypeIdFlow.value = typeId
    }

    // Filter Actions
    fun updateFilter(transform: (TransactionFilter) -> TransactionFilter) {
        filterFlow.value = transform(filterFlow.value)
    }

    fun clearFilters() {
        filterFlow.value = TransactionFilter()
    }

    // Display Options Modal
    fun openDisplayOptions() {
        showDisplayOptionsFlow.value = true
    }

    fun dismissDisplayOptions() {
        showDisplayOptionsFlow.value = false
    }

    fun updateViewMode(mode: ViewMode) {
        viewModelScope.launch {
            repository.updateSettings(uiState.value.settings.copy(viewMode = mode))
        }
    }

    fun updateCarryOver(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings(uiState.value.settings.copy(carryOverEnabled = enabled))
        }
    }

    fun updateShowTotals(show: Boolean) {
        viewModelScope.launch {
            repository.updateSettings(uiState.value.settings.copy(showTotals = show))
        }
    }

    // Transaction Modal Open / Close
    fun openNewTransactionModal(
        initialFlow: FlowType = FlowType.EXPENSE,
        prefillTypeId: String? = null,
        prefillCategoryId: String? = null,
        prefillAmount: Double? = null,
        prefillNotes: String = ""
    ) {
        val state = uiState.value
        val resolvedType = prefillTypeId?.let { id -> state.types.firstOrNull { it.id == id } }
            ?: state.types.firstOrNull { it.flow == initialFlow }
        val flow = resolvedType?.flow ?: initialFlow
        val defaultFrom = state.accounts.firstOrNull { !it.isSavingsAccount }?.id
            ?: state.accounts.firstOrNull()?.id.orEmpty()
        val savingsAcc = state.accounts.firstOrNull { it.isSavingsAccount }?.id
        val defaultTo = when (flow) {
            FlowType.SAVINGS -> savingsAcc ?: state.accounts.firstOrNull { it.id != defaultFrom }?.id
            FlowType.TRANSFER -> state.accounts.firstOrNull { it.id != defaultFrom }?.id
            else -> null
        }

        // Default date: today if inside active period, else today's local YYYY-MM-DD (or 1st of selected month if logging recurring for another month)
        val defaultDate = DateUtils.todayDateString()
        val amountStr = if (prefillAmount != null && prefillAmount > 0.0) {
            if (prefillAmount % 1.0 == 0.0) prefillAmount.toLong().toString() else round2(prefillAmount).toString()
        } else {
            ""
        }

        draftFlow.value = TransactionDraft(
            editingTransactionId = null,
            amountText = amountStr,
            flow = flow,
            typeId = resolvedType?.id.orEmpty(),
            categoryId = prefillCategoryId,
            fromAccountId = defaultFrom,
            toAccountId = defaultTo,
            notes = prefillNotes,
            date = defaultDate
        )
    }

    fun openLogRecurringNow(dueItem: RecurringDueItem) {
        val state = uiState.value
        val (ay, am, _) = anchorFlow.value
        val today = DateUtils.todayTriple()
        val targetDate = if (today.first == ay && today.second == am) {
            DateUtils.todayDateString()
        } else {
            DateUtils.formatDateString(ay, am, 1)
        }
        val resolvedType = state.types.firstOrNull { it.id == dueItem.rule.typeId }
        val flow = resolvedType?.flow ?: dueItem.flow
        val defaultFrom = state.accounts.firstOrNull { !it.isSavingsAccount }?.id
            ?: state.accounts.firstOrNull()?.id.orEmpty()
        val savingsAcc = state.accounts.firstOrNull { it.isSavingsAccount }?.id
        val defaultTo = if (flow == FlowType.SAVINGS) {
            savingsAcc ?: state.accounts.firstOrNull { it.id != defaultFrom }?.id
        } else null

        val amt = dueItem.rule.estimatedAmount
        val amtText = if (amt > 0.0) {
            if (amt % 1.0 == 0.0) amt.toLong().toString() else round2(amt).toString()
        } else ""

        draftFlow.value = TransactionDraft(
            editingTransactionId = null,
            amountText = amtText,
            flow = flow,
            typeId = dueItem.rule.typeId,
            categoryId = dueItem.rule.categoryId,
            fromAccountId = defaultFrom,
            toAccountId = defaultTo,
            notes = dueItem.rule.name,
            date = targetDate
        )
    }

    fun openEditTransactionModal(tx: Transaction) {
        val amtText = if (tx.amount % 1.0 == 0.0) tx.amount.toLong().toString() else round2(tx.amount).toString()
        draftFlow.value = TransactionDraft(
            editingTransactionId = tx.id,
            amountText = amtText,
            flow = tx.flow,
            typeId = tx.typeId,
            categoryId = tx.categoryId,
            fromAccountId = tx.fromAccountId,
            toAccountId = tx.toAccountId,
            notes = tx.notes,
            date = tx.date
        )
    }

    fun dismissTransactionModal() {
        draftFlow.value = null
    }

    fun saveTransaction(
        editingId: String?,
        amount: Double,
        typeId: String,
        categoryId: String?,
        fromAccountId: String,
        toAccountId: String?,
        notes: String,
        date: String
    ): String? {
        val state = uiState.value
        val type = state.types.firstOrNull { it.id == typeId } ?: return "Please select a Type."
        val safeAmount = round2(amount)
        if (safeAmount <= 0.0) return "Enter an amount greater than ₹0."
        if (!DateUtils.isValidDateString(date)) return "Invalid date format (YYYY-MM-DD)."
        if (fromAccountId.isBlank()) return "Select a From Account."

        val savingsAccountId = state.accounts.firstOrNull { it.isSavingsAccount }?.id
        val resolvedToAccountId = when (type.flow) {
            FlowType.SAVINGS -> toAccountId?.takeIf { it.isNotBlank() } ?: savingsAccountId
            FlowType.TRANSFER -> toAccountId?.takeIf { it.isNotBlank() }
            else -> null
        }

        if (type.flow == FlowType.TRANSFER) {
            if (resolvedToAccountId.isNullOrBlank()) return "Select a destination account for transfer."
            if (resolvedToAccountId == fromAccountId) return "From and To accounts must be different."
        }
        if (type.flow == FlowType.SAVINGS && resolvedToAccountId == fromAccountId) {
            return "Choose a non-savings source account when saving."
        }

        val existing = editingId?.let { id -> state.transactions.firstOrNull { it.id == id } }
        val tx = Transaction(
            id = editingId ?: "tx_${UUID.randomUUID().toString().take(12)}",
            date = date,
            amount = safeAmount,
            flow = type.flow, // Strictly derived from selected Type
            typeId = type.id,
            categoryId = categoryId,
            fromAccountId = fromAccountId,
            toAccountId = resolvedToAccountId,
            notes = notes.trim(),
            createdAt = existing?.createdAt ?: System.currentTimeMillis()
        )

        viewModelScope.launch {
            repository.upsertTransaction(tx)
            draftFlow.value = null
            _messages.tryEmit(if (editingId == null) "Transaction added" else "Transaction updated")
        }
        return null
    }

    fun deleteTransaction(id: String) {
        viewModelScope.launch {
            repository.deleteTransaction(id)
            draftFlow.value = null
            _messages.tryEmit("Transaction deleted")
        }
    }

    // Inline Category add (from Transaction Modal or Manage screen)
    fun addCategory(name: String, onCreated: ((Category) -> Unit)? = null) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val existing = uiState.value.categories.firstOrNull { it.name.equals(trimmed, ignoreCase = true) }
        if (existing != null) {
            onCreated?.invoke(existing)
            return
        }
        val nextOrder = (uiState.value.categories.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val newCat = Category(
            id = "cat_${UUID.randomUUID().toString().take(10)}",
            name = trimmed,
            sortOrder = nextOrder
        )
        viewModelScope.launch {
            repository.upsertCategory(newCat)
            onCreated?.invoke(newCat)
            _messages.tryEmit("Category \"$trimmed\" added")
        }
    }

    fun updateCategory(category: Category, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.upsertCategory(category.copy(name = trimmed))
            _messages.tryEmit("Category updated")
        }
    }

    fun deleteCategory(id: String) {
        viewModelScope.launch {
            repository.deleteCategory(id)
            _messages.tryEmit("Category removed")
        }
    }

    // Budgets
    fun updateTypeBudget(type: FinanceType, newLimit: Double) {
        val safe = round2(newLimit.coerceAtLeast(0.0))
        viewModelScope.launch {
            repository.upsertType(type.copy(monthlyBudget = safe))
            _messages.tryEmit("Budget updated for ${type.name}")
        }
    }

    // Accounts CRUD
    fun saveAccount(editingId: String?, name: String, openingBalance: Double, isSavings: Boolean) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val state = uiState.value
        val existing = editingId?.let { id -> state.accounts.firstOrNull { it.id == id } }
        val sortOrder = existing?.sortOrder ?: ((state.accounts.maxOfOrNull { it.sortOrder } ?: -1) + 1)
        val account = Account(
            id = editingId ?: "acc_${UUID.randomUUID().toString().take(10)}",
            name = trimmed,
            openingBalance = round2(openingBalance),
            isSavingsAccount = isSavings,
            sortOrder = sortOrder
        )
        viewModelScope.launch {
            repository.upsertAccount(account)
            _messages.tryEmit(if (editingId == null) "Account \"$trimmed\" added" else "Account updated")
        }
    }

    fun updateAccountOpeningBalance(account: Account, newOpeningBalance: Double) {
        viewModelScope.launch {
            repository.upsertAccount(account.copy(openingBalance = round2(newOpeningBalance)))
            _messages.tryEmit("Opening balance updated for ${account.name}")
        }
    }

    fun deleteAccount(account: Account) {
        val state = uiState.value
        if (state.accounts.size <= 1) {
            _messages.tryEmit("At least one account is required")
            return
        }
        val inUse = state.transactions.any { it.fromAccountId == account.id || it.toAccountId == account.id }
        if (inUse) {
            _messages.tryEmit("Cannot delete account with existing transactions")
            return
        }
        viewModelScope.launch {
            repository.deleteAccount(account.id)
            _messages.tryEmit("Account \"${account.name}\" deleted")
        }
    }

    // Types CRUD
    fun saveType(editingId: String?, name: String, flow: FlowType, monthlyBudget: Double = 0.0) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val state = uiState.value
        val existing = editingId?.let { id -> state.types.firstOrNull { it.id == id } }
        val sortOrder = existing?.sortOrder ?: ((state.types.maxOfOrNull { it.sortOrder } ?: -1) + 1)
        val type = FinanceType(
            id = editingId ?: "type_${UUID.randomUUID().toString().take(10)}",
            name = trimmed,
            flow = flow,
            monthlyBudget = round2(monthlyBudget.coerceAtLeast(0.0)),
            sortOrder = sortOrder
        )
        viewModelScope.launch {
            repository.upsertType(type)
            _messages.tryEmit(if (editingId == null) "Type \"$trimmed\" added" else "Type updated")
        }
    }

    fun deleteType(type: FinanceType) {
        val state = uiState.value
        val inUse = state.transactions.any { it.typeId == type.id } ||
            state.recurringRules.any { it.typeId == type.id }
        if (inUse) {
            _messages.tryEmit("Type is used by transactions or recurring rules")
            return
        }
        viewModelScope.launch {
            repository.deleteType(type.id)
            _messages.tryEmit("Type \"${type.name}\" deleted")
        }
    }

    // Recurring Rules CRUD
    fun saveRecurringRule(
        editingId: String?,
        name: String,
        typeId: String,
        categoryId: String?,
        estimatedAmount: Double,
        intervalMonths: Int,
        startYear: Int,
        startMonth: Int,
        isActive: Boolean
    ) {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || typeId.isBlank()) return
        val rule = RecurringRule(
            id = editingId ?: "rec_${UUID.randomUUID().toString().take(10)}",
            name = trimmed,
            typeId = typeId,
            categoryId = categoryId,
            estimatedAmount = round2(estimatedAmount.coerceAtLeast(0.0)),
            intervalMonths = intervalMonths.coerceIn(1, 60),
            startYear = startYear.coerceIn(1990, 2150),
            startMonth = startMonth.coerceIn(1, 12),
            isActive = isActive
        )
        viewModelScope.launch {
            repository.upsertRecurringRule(rule)
            _messages.tryEmit(if (editingId == null) "Recurring rule added" else "Recurring rule updated")
        }
    }

    fun toggleRecurringRuleActive(rule: RecurringRule) {
        viewModelScope.launch {
            repository.upsertRecurringRule(rule.copy(isActive = !rule.isActive))
        }
    }

    fun deleteRecurringRule(id: String) {
        viewModelScope.launch {
            repository.deleteRecurringRule(id)
            _messages.tryEmit("Recurring rule deleted")
        }
    }

    // Data Tools: Sample Data, Clear All, Export/Import JSON, Export CSV
    fun loadSampleData() {
        val (ay, am, _) = anchorFlow.value
        viewModelScope.launch {
            repository.loadSampleData(ay, am)
            yearlyYearFlow.value = ay
            _messages.tryEmit("Sample dataset loaded across $ay")
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.resetToCleanDefaults()
            filterFlow.value = TransactionFilter()
            _messages.tryEmit("Reset to clean defaults (0 transactions)")
        }
    }

    fun buildExportJson(): String {
        val state = uiState.value
        return BackupSerializer.toJson(
            BackupSnapshot(
                schemaVersion = 1,
                storageKey = "pf_tracker_v1",
                accounts = state.accounts,
                types = state.types,
                categories = state.categories,
                recurringRules = state.recurringRules,
                transactions = state.transactions,
                settings = state.settings
            )
        )
    }

    fun buildExportCsv(): String {
        val state = uiState.value
        return BackupSerializer.toCsv(
            transactions = state.transactions,
            types = state.types,
            categories = state.categories,
            accounts = state.accounts
        )
    }

    fun importJsonBackup(rawJson: String) {
        viewModelScope.launch {
            val result = repository.importJsonBackup(rawJson)
            result.fold(
                onSuccess = { snap ->
                    _messages.tryEmit("Restored ${snap.transactions.size} transactions & ${snap.accounts.size} accounts")
                },
                onFailure = { err ->
                    _messages.tryEmit("Import failed: ${err.message ?: "Invalid backup JSON"}")
                }
            )
        }
    }

    fun notifyMessage(msg: String) {
        _messages.tryEmit(msg)
    }
}

class FinanceViewModelFactory(
    private val application: Application
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val db = RupeeLedgerDatabase.getInstance(application)
        val repo = FinanceRepository(db.financeDao())
        return FinanceViewModel(repo) as T
    }
}
