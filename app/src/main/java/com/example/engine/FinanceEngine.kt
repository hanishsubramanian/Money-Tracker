package com.example.engine

import com.example.engine.Formatters.round2
import com.example.engine.Formatters.safeDiv
import com.example.model.Account
import com.example.model.AccountSummary
import com.example.model.AllTimeTotals
import com.example.model.BudgetItemSummary
import com.example.model.Category
import com.example.model.CategoryBreakdownItem
import com.example.model.FinanceType
import com.example.model.FlowType
import com.example.model.MonthlyDashboardRow
import com.example.model.PeriodRange
import com.example.model.PeriodSummary
import com.example.model.RecurringDueItem
import com.example.model.RecurringRule
import com.example.model.SavingsBreakdownItem
import com.example.model.Transaction
import com.example.model.TransactionFilter
import com.example.model.TransactionGroup
import com.example.model.TypeBreakdownItem
import com.example.model.YearlyDashboardData

/**
 * Isolated, pure, side-effect-free accounting engine.
 * Implements every exact accounting, carry over, savings (+), transfer, and N-month recurring rule formula.
 */
object FinanceEngine {

    /**
     * Exact Account Current Balance formula:
     * openingBalance
     *   + Income(fromAccount == id)
     *   - Expense(fromAccount == id)
     *   + SavingsIn(toAccount == id)
     *   + TransferIn(toAccount == id)
     *   - SavingsOut(fromAccount == id)
     *   - TransferOut(fromAccount == id)
     */
    fun computeAccountSummaries(
        accounts: List<Account>,
        transactions: List<Transaction>
    ): List<AccountSummary> {
        val defaultSavingsAccountId = accounts.firstOrNull { it.isSavingsAccount }?.id

        return accounts.map { account ->
            val id = account.id
            var income = 0.0
            var expense = 0.0
            var savingsIn = 0.0
            var savingsOut = 0.0
            var transferIn = 0.0
            var transferOut = 0.0
            var txCount = 0

            for (tx in transactions) {
                val amt = round2(tx.amount)
                when (tx.flow) {
                    FlowType.INCOME -> {
                        if (tx.fromAccountId == id) {
                            income += amt
                            txCount++
                        }
                    }
                    FlowType.EXPENSE -> {
                        if (tx.fromAccountId == id) {
                            expense += amt
                            txCount++
                        }
                    }
                    FlowType.SAVINGS -> {
                        val effectiveTo = tx.toAccountId?.takeIf { it.isNotBlank() } ?: defaultSavingsAccountId
                        var involved = false
                        if (tx.fromAccountId == id) {
                            savingsOut += amt
                            involved = true
                        }
                        if (effectiveTo == id) {
                            savingsIn += amt
                            involved = true
                        }
                        if (involved) txCount++
                    }
                    FlowType.TRANSFER -> {
                        var involved = false
                        if (tx.fromAccountId == id) {
                            transferOut += amt
                            involved = true
                        }
                        if (tx.toAccountId == id) {
                            transferIn += amt
                            involved = true
                        }
                        if (involved) txCount++
                    }
                }
            }

            val currentBalance = round2(
                account.openingBalance + income - expense + savingsIn + transferIn - savingsOut - transferOut
            )
            AccountSummary(
                account = account,
                currentBalance = currentBalance,
                transactionCount = txCount
            )
        }
    }

    /**
     * All-time totals for Accounts screen:
     * - All Accounts (Net Worth) = Sum of Current Balances across all accounts
     * - Income So Far, Expense So Far, Savings So Far (+)
     */
    fun computeAllTimeTotals(
        accounts: List<Account>,
        transactions: List<Transaction>
    ): AllTimeTotals {
        val summaries = computeAccountSummaries(accounts, transactions)
        val netWorth = round2(summaries.sumOf { it.currentBalance })
        var inc = 0.0
        var exp = 0.0
        var sav = 0.0
        for (tx in transactions) {
            val amt = round2(tx.amount)
            when (tx.flow) {
                FlowType.INCOME -> inc += amt
                FlowType.EXPENSE -> exp += amt
                FlowType.SAVINGS -> sav += amt
                FlowType.TRANSFER -> Unit
            }
        }
        return AllTimeTotals(
            netWorth = netWorth,
            incomeSoFar = round2(inc),
            expenseSoFar = round2(exp),
            savingsSoFar = round2(sav)
        )
    }

    /**
     * Exact Carry Over In formula for active periodStartDate:
     * - If carryOverEnabled == false -> 0.0
     * - If carryOverEnabled == true ->
     *   Sum(openingBalance of non-Savings accounts)
     *     + priorIncome - priorExpense - priorSavings
     *     + priorTransfers(Savings -> non-Savings)
     *     - priorTransfers(non-Savings -> Savings)
     *   for all transactions strictly BEFORE periodStartDate (tx.date < periodStartDate).
     */
    fun computeCarryOverIn(
        accounts: List<Account>,
        transactions: List<Transaction>,
        periodStartDate: String,
        carryOverEnabled: Boolean
    ): Double {
        if (!carryOverEnabled) return 0.0
        val savingsAccountIds = accounts.filter { it.isSavingsAccount }.map { it.id }.toSet()
        val nonSavingsOpening = accounts.filter { !it.isSavingsAccount }.sumOf { it.openingBalance }

        var priorIncome = 0.0
        var priorExpense = 0.0
        var priorSavings = 0.0
        var priorTransfersSavingsToSpendable = 0.0
        var priorTransfersSpendableToSavings = 0.0

        for (tx in transactions) {
            if (tx.date < periodStartDate) {
                val amt = round2(tx.amount)
                when (tx.flow) {
                    FlowType.INCOME -> priorIncome += amt
                    FlowType.EXPENSE -> priorExpense += amt
                    FlowType.SAVINGS -> priorSavings += amt
                    FlowType.TRANSFER -> {
                        val fromIsSavings = tx.fromAccountId in savingsAccountIds
                        val toIsSavings = tx.toAccountId != null && tx.toAccountId in savingsAccountIds
                        if (fromIsSavings && !toIsSavings) {
                            priorTransfersSavingsToSpendable += amt
                        } else if (!fromIsSavings && toIsSavings) {
                            priorTransfersSpendableToSavings += amt
                        }
                    }
                }
            }
        }

        return round2(
            nonSavingsOpening +
                priorIncome -
                priorExpense -
                priorSavings +
                priorTransfersSavingsToSpendable -
                priorTransfersSpendableToSavings
        )
    }

    /**
     * Recurring N-Month Engine for selected (year, month):
     * monthsElapsed = (year - rule.startYear) * 12 + (month - rule.startMonth)
     * Due if rule.isActive && monthsElapsed >= 0 && monthsElapsed % rule.intervalMonths == 0
     */
    fun isRuleDueInMonth(rule: RecurringRule, year: Int, month: Int): Boolean {
        if (!rule.isActive || rule.intervalMonths <= 0) return false
        val monthsElapsed = (year - rule.startYear) * 12 + (month - rule.startMonth)
        return monthsElapsed >= 0 && (monthsElapsed % rule.intervalMonths == 0)
    }

    fun computeRecurringDueForMonth(
        rules: List<RecurringRule>,
        transactions: List<Transaction>,
        types: List<FinanceType>,
        categories: List<Category>,
        year: Int,
        month: Int
    ): List<RecurringDueItem> {
        val monthStart = DateUtils.monthStartDate(year, month)
        val monthEnd = DateUtils.monthEndDate(year, month)
        val monthTransactions = transactions.filter { it.date >= monthStart && it.date <= monthEnd }
        val typeMap = types.associateBy { it.id }
        val catMap = categories.associateBy { it.id }

        return rules
            .filter { isRuleDueInMonth(it, year, month) }
            .map { rule ->
                val matchedSum = round2(
                    monthTransactions
                        .filter { tx ->
                            tx.typeId == rule.typeId &&
                                (rule.categoryId == null || tx.categoryId == rule.categoryId)
                        }
                        .sumOf { round2(it.amount) }
                )
                val isPaid = matchedSum > 0.0
                val type = typeMap[rule.typeId]
                val category = rule.categoryId?.let { catMap[it] }
                RecurringDueItem(
                    rule = rule,
                    typeName = type?.name ?: "Unknown",
                    flow = type?.flow ?: FlowType.EXPENSE,
                    categoryName = category?.name,
                    isPaid = isPaid,
                    actualPaidAmount = if (isPaid) matchedSum else 0.0,
                    pendingAmount = if (isPaid) 0.0 else round2(rule.estimatedAmount)
                )
            }
            .sortedWith(compareBy<RecurringDueItem> { it.isPaid }.thenBy { it.rule.name })
    }

    /**
     * Exact Period Summary & Spendable Balance formula:
     * Spendable Balance = carryOverIn + periodIncome - periodExpense - periodSavings
     *   + periodTransfers(Savings -> non-Savings) - periodTransfers(non-Savings -> Savings)
     * Balance After Pending Due = spendableBalance - totalPendingRecurringDueForSelectedMonth
     */
    fun computePeriodSummary(
        accounts: List<Account>,
        transactions: List<Transaction>,
        periodRange: PeriodRange,
        carryOverEnabled: Boolean,
        recurringDueItems: List<RecurringDueItem>
    ): PeriodSummary {
        val savingsAccountIds = accounts.filter { it.isSavingsAccount }.map { it.id }.toSet()
        val carryOverIn = computeCarryOverIn(
            accounts = accounts,
            transactions = transactions,
            periodStartDate = periodRange.startDate,
            carryOverEnabled = carryOverEnabled
        )

        var periodIncome = 0.0
        var periodExpense = 0.0
        var periodSavings = 0.0
        var transfersSavingsToSpendable = 0.0
        var transfersSpendableToSavings = 0.0

        for (tx in transactions) {
            if (tx.date >= periodRange.startDate && tx.date <= periodRange.endDate) {
                val amt = round2(tx.amount)
                when (tx.flow) {
                    FlowType.INCOME -> periodIncome += amt
                    FlowType.EXPENSE -> periodExpense += amt
                    FlowType.SAVINGS -> periodSavings += amt
                    FlowType.TRANSFER -> {
                        val fromIsSavings = tx.fromAccountId in savingsAccountIds
                        val toIsSavings = tx.toAccountId != null && tx.toAccountId in savingsAccountIds
                        if (fromIsSavings && !toIsSavings) {
                            transfersSavingsToSpendable += amt
                        } else if (!fromIsSavings && toIsSavings) {
                            transfersSpendableToSavings += amt
                        }
                    }
                }
            }
        }

        val rIncome = round2(periodIncome)
        val rExpense = round2(periodExpense)
        val rSavings = round2(periodSavings)
        val rTrfIn = round2(transfersSavingsToSpendable)
        val rTrfOut = round2(transfersSpendableToSavings)

        val spendableBalance = round2(carryOverIn + rIncome - rExpense - rSavings + rTrfIn - rTrfOut)
        val pendingDue = round2(recurringDueItems.filter { !it.isPaid }.sumOf { it.pendingAmount })
        val balanceAfterPending = round2(spendableBalance - pendingDue)

        return PeriodSummary(
            carryOverIn = carryOverIn,
            periodIncome = rIncome,
            periodExpense = rExpense,
            periodSavings = rSavings,
            periodTransferSavingsToSpendable = rTrfIn,
            periodTransferSpendableToSavings = rTrfOut,
            spendableBalance = spendableBalance,
            totalPendingRecurringDue = pendingDue,
            balanceAfterPendingDue = balanceAfterPending
        )
    }

    fun filterTransactions(
        transactions: List<Transaction>,
        periodRange: PeriodRange,
        filter: TransactionFilter,
        types: List<FinanceType>,
        categories: List<Category>,
        accounts: List<Account>
    ): List<Transaction> {
        val typeMap = types.associateBy { it.id }
        val catMap = categories.associateBy { it.id }
        val accMap = accounts.associateBy { it.id }
        val q = filter.query.trim().lowercase()

        return transactions
            .filter { tx -> tx.date >= periodRange.startDate && tx.date <= periodRange.endDate }
            .filter { tx ->
                if (filter.flow != null && tx.flow != filter.flow) return@filter false
                if (filter.typeId != null && tx.typeId != filter.typeId) return@filter false
                if (filter.categoryId != null && tx.categoryId != filter.categoryId) return@filter false
                if (filter.accountId != null &&
                    tx.fromAccountId != filter.accountId &&
                    tx.toAccountId != filter.accountId
                ) return@filter false

                if (q.isNotEmpty()) {
                    val typeName = typeMap[tx.typeId]?.name.orEmpty().lowercase()
                    val catName = tx.categoryId?.let { catMap[it]?.name }.orEmpty().lowercase()
                    val fromName = accMap[tx.fromAccountId]?.name.orEmpty().lowercase()
                    val toName = tx.toAccountId?.let { accMap[it]?.name }.orEmpty().lowercase()
                    val notes = tx.notes.lowercase()
                    val amtStr = tx.amount.toString()
                    if (!typeName.contains(q) &&
                        !catName.contains(q) &&
                        !fromName.contains(q) &&
                        !toName.contains(q) &&
                        !notes.contains(q) &&
                        !amtStr.contains(q)
                    ) {
                        return@filter false
                    }
                }
                true
            }
            .sortedWith(compareByDescending<Transaction> { it.date }.thenByDescending { it.createdAt })
    }

    fun groupTransactionsByDate(transactions: List<Transaction>): List<TransactionGroup> {
        return transactions
            .groupBy { it.date }
            .toSortedMap(compareByDescending { it })
            .map { (date, list) ->
                val sortedList = list.sortedByDescending { it.createdAt }
                val exp = round2(sortedList.filter { it.flow == FlowType.EXPENSE }.sumOf { it.amount })
                val inc = round2(sortedList.filter { it.flow == FlowType.INCOME }.sumOf { it.amount })
                val sav = round2(sortedList.filter { it.flow == FlowType.SAVINGS }.sumOf { it.amount })
                TransactionGroup(
                    date = date,
                    formattedDate = DateUtils.formatDateHeader(date),
                    transactions = sortedList,
                    dayNetExpense = exp,
                    dayNetIncome = inc,
                    dayNetSavings = sav
                )
            }
    }

    /**
     * Period Analysis: Expenses by Type (STRICTLY EXPENSE flow only; never includes SAVINGS or TRANSFER).
     */
    fun computeExpenseBreakdownByType(
        transactions: List<Transaction>,
        types: List<FinanceType>,
        periodRange: PeriodRange
    ): List<TypeBreakdownItem> {
        val typeMap = types.associateBy { it.id }
        val periodExpenses = transactions.filter {
            it.flow == FlowType.EXPENSE &&
                it.date >= periodRange.startDate &&
                it.date <= periodRange.endDate
        }
        val total = round2(periodExpenses.sumOf { round2(it.amount) })
        if (total <= 0.0) return emptyList()

        return periodExpenses
            .groupBy { it.typeId }
            .map { (typeId, txs) ->
                val sum = round2(txs.sumOf { round2(it.amount) })
                TypeBreakdownItem(
                    typeId = typeId,
                    typeName = typeMap[typeId]?.name ?: "Other",
                    amount = sum,
                    percentage = safeDiv(sum, total),
                    count = txs.size
                )
            }
            .sortedByDescending { it.amount }
    }

    /**
     * Period Analysis: Savings Breakdown (+) showing both period and all-time cumulative positive totals.
     */
    fun computeSavingsBreakdown(
        transactions: List<Transaction>,
        types: List<FinanceType>,
        periodRange: PeriodRange
    ): List<SavingsBreakdownItem> {
        val savingsTypes = types.filter { it.flow == FlowType.SAVINGS }.sortedBy { it.sortOrder }
        val allSavingsTx = transactions.filter { it.flow == FlowType.SAVINGS }
        val periodSavingsTx = allSavingsTx.filter {
            it.date >= periodRange.startDate && it.date <= periodRange.endDate
        }
        val totalPeriodSavings = round2(periodSavingsTx.sumOf { round2(it.amount) })

        return savingsTypes.map { type ->
            val pAmt = round2(periodSavingsTx.filter { it.typeId == type.id }.sumOf { round2(it.amount) })
            val cAmt = round2(allSavingsTx.filter { it.typeId == type.id }.sumOf { round2(it.amount) })
            SavingsBreakdownItem(
                typeId = type.id,
                typeName = type.name,
                periodAmount = pAmt,
                cumulativeAmount = cAmt,
                periodShare = safeDiv(pAmt, totalPeriodSavings)
            )
        }
    }

    /**
     * Type -> Category Drill-Down (if selectedTypeId == null, computes Category across ALL non-transfer Types).
     */
    fun computeCategoryDrillDown(
        transactions: List<Transaction>,
        categories: List<Category>,
        periodRange: PeriodRange,
        selectedTypeId: String? // null means "All Types"
    ): List<CategoryBreakdownItem> {
        val catMap = categories.associateBy { it.id }
        val filtered = transactions.filter { tx ->
            tx.date >= periodRange.startDate &&
                tx.date <= periodRange.endDate &&
                tx.flow != FlowType.TRANSFER &&
                (selectedTypeId == null || tx.typeId == selectedTypeId)
        }
        val total = round2(filtered.sumOf { round2(it.amount) })
        if (total <= 0.0) return emptyList()

        return filtered
            .groupBy { it.categoryId }
            .map { (catId, txs) ->
                val sum = round2(txs.sumOf { round2(it.amount) })
                val label = if (catId == null) "Uncategorized" else (catMap[catId]?.name ?: "Unknown")
                CategoryBreakdownItem(
                    categoryId = catId,
                    categoryName = label,
                    amount = sum,
                    percentage = safeDiv(sum, total),
                    count = txs.size
                )
            }
            .sortedByDescending { it.amount }
    }

    /**
     * Yearly Dashboard (Jan-Dec) with Carry Over In, Income, Expense, Savings (+),
     * Closing Spendable, Cumulative Savings (+), Scheduled Recurring Forecast, Annual Total, and Monthly Avg.
     */
    fun computeYearlyDashboard(
        year: Int,
        accounts: List<Account>,
        transactions: List<Transaction>,
        rules: List<RecurringRule>,
        carryOverEnabled: Boolean
    ): YearlyDashboardData {
        val savingsAccountIds = accounts.filter { it.isSavingsAccount }.map { it.id }.toSet()
        val savingsOpening = accounts.filter { it.isSavingsAccount }.sumOf { it.openingBalance }

        val rows = (1..12).map { month ->
            val startStr = DateUtils.monthStartDate(year, month)
            val endStr = DateUtils.monthEndDate(year, month)

            val carryOverIn = computeCarryOverIn(
                accounts = accounts,
                transactions = transactions,
                periodStartDate = startStr,
                carryOverEnabled = carryOverEnabled
            )

            var income = 0.0
            var expense = 0.0
            var savings = 0.0
            var trfSavToSpend = 0.0
            var trfSpendToSav = 0.0

            for (tx in transactions) {
                if (tx.date >= startStr && tx.date <= endStr) {
                    val amt = round2(tx.amount)
                    when (tx.flow) {
                        FlowType.INCOME -> income += amt
                        FlowType.EXPENSE -> expense += amt
                        FlowType.SAVINGS -> savings += amt
                        FlowType.TRANSFER -> {
                            val fromIsSav = tx.fromAccountId in savingsAccountIds
                            val toIsSav = tx.toAccountId != null && tx.toAccountId in savingsAccountIds
                            if (fromIsSav && !toIsSav) trfSavToSpend += amt
                            else if (!fromIsSav && toIsSav) trfSpendToSav += amt
                        }
                    }
                }
            }

            val rInc = round2(income)
            val rExp = round2(expense)
            val rSav = round2(savings)
            val closingSpendable = round2(
                carryOverIn + rInc - rExp - rSav + round2(trfSavToSpend) - round2(trfSpendToSav)
            )

            // Cumulative Savings (+) up to end of this month (always positive)
            val cumulativeSav = round2(
                savingsOpening + transactions
                    .filter { it.flow == FlowType.SAVINGS && it.date <= endStr }
                    .sumOf { round2(it.amount) }
            )

            val recurringForecast = round2(
                rules
                    .filter { isRuleDueInMonth(it, year, month) }
                    .sumOf { round2(it.estimatedAmount) }
            )

            MonthlyDashboardRow(
                month = month,
                monthLabel = DateUtils.shortMonthName(month),
                carryOverIn = carryOverIn,
                income = rInc,
                expense = rExp,
                savings = rSav,
                closingSpendable = closingSpendable,
                cumulativeSavings = cumulativeSav,
                scheduledRecurringForecast = recurringForecast
            )
        }

        val totalInc = round2(rows.sumOf { it.income })
        val totalExp = round2(rows.sumOf { it.expense })
        val totalSav = round2(rows.sumOf { it.savings })
        val totalRec = round2(rows.sumOf { it.scheduledRecurringForecast })

        return YearlyDashboardData(
            year = year,
            rows = rows,
            totalIncome = totalInc,
            totalExpense = totalExp,
            totalSavings = totalSav,
            totalRecurringForecast = totalRec,
            endClosingSpendable = rows.lastOrNull()?.closingSpendable ?: 0.0,
            endCumulativeSavings = rows.lastOrNull()?.cumulativeSavings ?: 0.0,
            avgIncome = round2(safeDiv(totalInc, 12.0)),
            avgExpense = round2(safeDiv(totalExp, 12.0)),
            avgSavings = round2(safeDiv(totalSav, 12.0)),
            avgRecurringForecast = round2(safeDiv(totalRec, 12.0))
        )
    }

    /**
     * Budgets screen calculation for all EXPENSE types in active period.
     */
    fun computeBudgets(
        types: List<FinanceType>,
        transactions: List<Transaction>,
        periodRange: PeriodRange
    ): List<BudgetItemSummary> {
        val periodExpenses = transactions.filter {
            it.flow == FlowType.EXPENSE &&
                it.date >= periodRange.startDate &&
                it.date <= periodRange.endDate
        }
        val spentByType = periodExpenses.groupBy { it.typeId }
            .mapValues { (_, list) -> round2(list.sumOf { round2(it.amount) }) }

        return types
            .filter { it.flow == FlowType.EXPENSE }
            .sortedWith(compareByDescending<FinanceType> { it.monthlyBudget > 0.0 }.thenBy { it.sortOrder })
            .map { type ->
                val spent = spentByType[type.id] ?: 0.0
                val limit = round2(type.monthlyBudget)
                val remaining = if (limit > 0.0) round2(limit - spent) else 0.0
                val pct = if (limit > 0.0) safeDiv(spent, limit) else 0.0
                BudgetItemSummary(
                    type = type,
                    spent = spent,
                    limit = limit,
                    remaining = remaining,
                    percentUsed = pct
                )
            }
    }
}
