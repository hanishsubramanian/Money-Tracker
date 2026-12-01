package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.DateUtils
import com.example.engine.Formatters.formatINR
import com.example.model.FlowType
import com.example.model.RecurringDueItem
import com.example.model.Transaction
import com.example.model.TransactionFilter
import com.example.ui.components.TypeIconHelper
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGoldContainer
import com.example.ui.theme.BgDark
import com.example.ui.theme.BgElevated
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceHigh
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.IncomeGreenBg
import com.example.ui.theme.MonoAmountMedium
import com.example.ui.theme.MonoAmountSmall
import com.example.ui.theme.SavingsBlue
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberBg
import com.example.viewmodel.FinanceUiState

@Composable
fun RecordsScreen(
    state: FinanceUiState,
    onUpdateFilter: ((TransactionFilter) -> TransactionFilter) -> Unit,
    onClearFilters: () -> Unit,
    onLogRecurringNow: (RecurringDueItem) -> Unit,
    onEditTransaction: (Transaction) -> Unit,
    onAddTransaction: () -> Unit,
    onLoadSampleData: () -> Unit,
    modifier: Modifier = Modifier
) {
    var dueExpanded by rememberSaveable { mutableStateOf(true) }
    val typeMap = remember(state.types) { state.types.associateBy { it.id } }
    val catMap = remember(state.categories) { state.categories.associateBy { it.id } }
    val accMap = remember(state.accounts) { state.accounts.associateBy { it.id } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Summary Strip (Expense, Income, Savings (+), Spendable Balance)
        if (state.settings.showTotals) {
            item(key = "summary_strip") {
                PeriodSummaryStrip(state = state)
            }
        }

        // 2. Collapsible "Due This Month" Card
        if (state.recurringDueItems.isNotEmpty()) {
            item(key = "due_this_month") {
                DueThisMonthCard(
                    monthLabel = DateUtils.formatShortMonthYear(
                        state.periodRange.anchorYear,
                        state.periodRange.anchorMonth
                    ),
                    items = state.recurringDueItems,
                    totalPending = state.periodSummary.totalPendingRecurringDue,
                    balanceAfterPending = state.periodSummary.balanceAfterPendingDue,
                    expanded = dueExpanded,
                    onToggleExpand = { dueExpanded = !dueExpanded },
                    onLogNow = onLogRecurringNow
                )
            }
        }

        // 3. Search + Quick Filter Chips
        item(key = "search_filters") {
            SearchAndFiltersBar(
                state = state,
                onUpdateFilter = onUpdateFilter,
                onClearFilters = onClearFilters
            )
        }

        // 4. Empty State OR Grouped Transaction Rows
        if (state.filteredTransactionGroups.isEmpty()) {
            item(key = "empty_state") {
                RecordsEmptyState(
                    hasAnyTransactions = state.transactions.isNotEmpty(),
                    hasActiveFilter = state.filter.isActive,
                    onClearFilters = onClearFilters,
                    onAddTransaction = onAddTransaction,
                    onLoadSampleData = onLoadSampleData
                )
            }
        } else {
            state.filteredTransactionGroups.forEach { group ->
                item(key = "header_${group.date}") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 2.dp, start = 2.dp, end = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = group.formattedDate,
                            style = MaterialTheme.typography.labelLarge,
                            color = AccentGold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (group.dayNetIncome > 0.0) {
                                Text(
                                    text = "+${formatINR(group.dayNetIncome, showDecimals = false)}",
                                    style = MonoAmountSmall,
                                    color = IncomeGreen
                                )
                            }
                            if (group.dayNetSavings > 0.0) {
                                Text(
                                    text = "+${formatINR(group.dayNetSavings, showDecimals = false)}",
                                    style = MonoAmountSmall,
                                    color = SavingsBlue
                                )
                            }
                            if (group.dayNetExpense > 0.0) {
                                Text(
                                    text = "-${formatINR(group.dayNetExpense, showDecimals = false)}",
                                    style = MonoAmountSmall,
                                    color = ExpenseRed
                                )
                            }
                        }
                    }
                }

                items(group.transactions, key = { it.id }) { tx ->
                    val typeName = typeMap[tx.typeId]?.name ?: "Unknown"
                    val catName = tx.categoryId?.let { catMap[it]?.name }
                    val fromAcc = accMap[tx.fromAccountId]?.name ?: "Account"
                    val toAcc = tx.toAccountId?.let { accMap[it]?.name }
                    TransactionRowCard(
                        tx = tx,
                        typeName = typeName,
                        categoryName = catName,
                        fromAccountName = fromAcc,
                        toAccountName = toAcc,
                        onClick = { onEditTransaction(tx) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PeriodSummaryStrip(state: FinanceUiState) {
    val s = state.periodSummary
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(CardSurfaceHigh, CardSurface)
                )
            )
            .border(1.dp, SubtleBorder, RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        if (state.settings.carryOverEnabled) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CARRY OVER IN",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Text(
                    text = formatINR(s.carryOverIn),
                    style = MonoAmountSmall,
                    color = AccentGold
                )
            }
            HorizontalDivider(color = SubtleBorder.copy(alpha = 0.6f))
            Spacer(Modifier.height(10.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SummaryMetricCell(
                label = "Expense",
                value = formatINR(s.periodExpense, showDecimals = false),
                color = ExpenseRed,
                modifier = Modifier.weight(1f)
            )
            SummaryMetricCell(
                label = "Income",
                value = formatINR(s.periodIncome, showDecimals = false),
                color = IncomeGreen,
                modifier = Modifier.weight(1f)
            )
            SummaryMetricCell(
                label = "Savings (+)",
                value = formatINR(s.periodSavings, showPlus = true, showDecimals = false),
                color = SavingsBlue,
                modifier = Modifier.weight(1f)
            )
            SummaryMetricCell(
                label = "Spendable",
                value = formatINR(s.spendableBalance, showDecimals = false),
                color = if (s.spendableBalance < 0.0) ExpenseRed else AccentGold,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SummaryMetricCell(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(BgElevated.copy(alpha = 0.65f))
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            style = MonoAmountSmall.copy(fontSize = 11.5.sp),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DueThisMonthCard(
    monthLabel: String,
    items: List<RecurringDueItem>,
    totalPending: Double,
    balanceAfterPending: Double,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onLogNow: (RecurringDueItem) -> Unit
) {
    val pendingCount = items.count { !it.isPaid }
    val paidCount = items.count { it.isPaid }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardSurface)
            .border(1.dp, SubtleBorder, RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand)
                .testTag("due_this_month_header")
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(AccentGoldContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.EventRepeat,
                        contentDescription = null,
                        tint = AccentGold,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Due This Month ($monthLabel)",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = "$pendingCount Pending • $paidCount Paid",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (pendingCount > 0) WarningAmber else IncomeGreen
                    )
                }
            }
            Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = TextSecondary
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Pending totals banner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(BgElevated)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Pending Fixed Due", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text(
                            text = formatINR(totalPending),
                            style = MonoAmountMedium,
                            color = if (totalPending > 0.0) WarningAmber else IncomeGreen
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Balance After Pending", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text(
                            text = formatINR(balanceAfterPending),
                            style = MonoAmountMedium,
                            color = if (balanceAfterPending < 0.0) ExpenseRed else AccentGold
                        )
                    }
                }

                items.forEach { due ->
                    val flowColor = TypeIconHelper.flowColor(due.flow)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(BgElevated.copy(alpha = 0.7f))
                            .border(1.dp, SubtleBorder.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = due.rule.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = buildString {
                                    append(due.typeName)
                                    if (!due.categoryName.isNullOrBlank()) append(" • ${due.categoryName}")
                                    append(" • Every ${due.rule.intervalMonths}m")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (due.isPaid) {
                            Column(horizontalAlignment = Alignment.End) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(IncomeGreenBg)
                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = IncomeGreen,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Paid", style = MaterialTheme.typography.labelSmall, color = IncomeGreen)
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = formatINR(
                                        due.actualPaidAmount,
                                        showPlus = due.flow == FlowType.SAVINGS,
                                        showDecimals = false
                                    ),
                                    style = MonoAmountSmall,
                                    color = flowColor
                                )
                            }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    modifier = Modifier.padding(end = 8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(WarningAmberBg)
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Schedule,
                                            contentDescription = null,
                                            tint = WarningAmber,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Spacer(Modifier.width(3.dp))
                                        Text("Pending", style = MaterialTheme.typography.labelSmall, color = WarningAmber)
                                    }
                                    Text(
                                        text = if (due.rule.estimatedAmount > 0.0) {
                                            "Est. ${formatINR(due.rule.estimatedAmount, showDecimals = false)}"
                                        } else {
                                            "Variable"
                                        },
                                        style = MonoAmountSmall,
                                        color = TextSecondary
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(AccentGold)
                                        .clickable { onLogNow(due) }
                                        .testTag("log_now_${due.rule.id}")
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = "Log Now",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = BgDark
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchAndFiltersBar(
    state: FinanceUiState,
    onUpdateFilter: ((TransactionFilter) -> TransactionFilter) -> Unit,
    onClearFilters: () -> Unit
) {
    val filter = state.filter
    var showFlowMenu by remember { mutableStateOf(false) }
    var showTypeMenu by remember { mutableStateOf(false) }
    var showCatMenu by remember { mutableStateOf(false) }
    var showAccMenu by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = filter.query,
            onValueChange = { q -> onUpdateFilter { it.copy(query = q) } },
            placeholder = { Text("Search notes, type, category, account...", color = TextMuted) },
            leadingIcon = {
                Icon(Icons.Filled.Search, contentDescription = "Search", tint = TextSecondary)
            },
            trailingIcon = {
                if (filter.query.isNotEmpty()) {
                    IconButton(onClick = { onUpdateFilter { it.copy(query = "") } }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = TextSecondary)
                    }
                }
            },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AccentGold,
                unfocusedBorderColor = SubtleBorder,
                focusedContainerColor = CardSurface,
                unfocusedContainerColor = CardSurface
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("records_search_input")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Flow filter chip
            Box {
                FilterDropdownChip(
                    label = filter.flow?.let { if (it == FlowType.SAVINGS) "Savings (+)" else it.label } ?: "Flow",
                    active = filter.flow != null,
                    onClick = { showFlowMenu = true },
                    tag = "filter_chip_flow"
                )
                DropdownMenu(
                    expanded = showFlowMenu,
                    onDismissRequest = { showFlowMenu = false },
                    containerColor = BgElevated
                ) {
                    DropdownMenuItem(
                        text = { Text("All Flows", color = TextPrimary) },
                        onClick = {
                            onUpdateFilter { it.copy(flow = null) }
                            showFlowMenu = false
                        }
                    )
                    FlowType.entries.forEach { flow ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (flow == FlowType.SAVINGS) "Savings (+)" else flow.label,
                                    color = TypeIconHelper.flowColor(flow)
                                )
                            },
                            onClick = {
                                onUpdateFilter { it.copy(flow = flow) }
                                showFlowMenu = false
                            }
                        )
                    }
                }
            }

            // Type filter chip
            Box {
                val activeTypeName = state.types.firstOrNull { it.id == filter.typeId }?.name
                FilterDropdownChip(
                    label = activeTypeName ?: "Type",
                    active = filter.typeId != null,
                    onClick = { showTypeMenu = true },
                    tag = "filter_chip_type"
                )
                DropdownMenu(
                    expanded = showTypeMenu,
                    onDismissRequest = { showTypeMenu = false },
                    containerColor = BgElevated
                ) {
                    DropdownMenuItem(
                        text = { Text("All Types", color = TextPrimary) },
                        onClick = {
                            onUpdateFilter { it.copy(typeId = null) }
                            showTypeMenu = false
                        }
                    )
                    state.types.forEach { type ->
                        DropdownMenuItem(
                            text = { Text("${type.name} (${type.flow.label})", color = TextPrimary) },
                            onClick = {
                                onUpdateFilter { it.copy(typeId = type.id) }
                                showTypeMenu = false
                            }
                        )
                    }
                }
            }

            // Category filter chip
            Box {
                val activeCatName = state.categories.firstOrNull { it.id == filter.categoryId }?.name
                FilterDropdownChip(
                    label = activeCatName ?: "Category",
                    active = filter.categoryId != null,
                    onClick = { showCatMenu = true },
                    tag = "filter_chip_category"
                )
                DropdownMenu(
                    expanded = showCatMenu,
                    onDismissRequest = { showCatMenu = false },
                    containerColor = BgElevated
                ) {
                    DropdownMenuItem(
                        text = { Text("All Categories", color = TextPrimary) },
                        onClick = {
                            onUpdateFilter { it.copy(categoryId = null) }
                            showCatMenu = false
                        }
                    )
                    state.categories.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat.name, color = TextPrimary) },
                            onClick = {
                                onUpdateFilter { it.copy(categoryId = cat.id) }
                                showCatMenu = false
                            }
                        )
                    }
                }
            }

            // Account filter chip
            Box {
                val activeAccName = state.accounts.firstOrNull { it.id == filter.accountId }?.name
                FilterDropdownChip(
                    label = activeAccName ?: "Account",
                    active = filter.accountId != null,
                    onClick = { showAccMenu = true },
                    tag = "filter_chip_account"
                )
                DropdownMenu(
                    expanded = showAccMenu,
                    onDismissRequest = { showAccMenu = false },
                    containerColor = BgElevated
                ) {
                    DropdownMenuItem(
                        text = { Text("All Accounts", color = TextPrimary) },
                        onClick = {
                            onUpdateFilter { it.copy(accountId = null) }
                            showAccMenu = false
                        }
                    )
                    state.accounts.forEach { acc ->
                        DropdownMenuItem(
                            text = { Text(acc.name, color = TextPrimary) },
                            onClick = {
                                onUpdateFilter { it.copy(accountId = acc.id) }
                                showAccMenu = false
                            }
                        )
                    }
                }
            }

            if (filter.isActive) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(ExpenseRed.copy(alpha = 0.18f))
                        .border(1.dp, ExpenseRed.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .clickable(onClick = onClearFilters)
                        .testTag("filter_clear_all")
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Close, contentDescription = null, tint = ExpenseRed, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Clear", style = MaterialTheme.typography.labelMedium, color = ExpenseRed)
                }
            }
        }
    }
}

@Composable
private fun FilterDropdownChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) AccentGoldContainer else CardSurface)
            .border(1.dp, if (active) AccentGold else SubtleBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
            .padding(start = 11.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) AccentGold else TextSecondary,
            maxLines = 1
        )
        Icon(
            imageVector = Icons.Filled.ArrowDropDown,
            contentDescription = null,
            tint = if (active) AccentGold else TextMuted,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun TransactionRowCard(
    tx: Transaction,
    typeName: String,
    categoryName: String?,
    fromAccountName: String,
    toAccountName: String?,
    onClick: () -> Unit
) {
    val accent = TypeIconHelper.flowColor(tx.flow)
    val bg = TypeIconHelper.flowBgColor(tx.flow)
    val amountText = when (tx.flow) {
        FlowType.INCOME -> formatINR(tx.amount, showPlus = true)
        FlowType.EXPENSE -> "-${formatINR(tx.amount)}"
        FlowType.SAVINGS -> formatINR(tx.amount, showPlus = true)
        FlowType.TRANSFER -> formatINR(tx.amount)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CardSurface)
            .border(1.dp, SubtleBorder.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("tx_row_${tx.id}")
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = TypeIconHelper.iconForType(typeName, tx.flow),
                contentDescription = typeName,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = typeName,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!categoryName.isNullOrBlank()) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(BgElevated)
                            .border(1.dp, SubtleBorder, RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = categoryName,
                            style = MaterialTheme.typography.labelSmall,
                            color = AccentGold,
                            maxLines = 1
                        )
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            val accountLine = if (!toAccountName.isNullOrBlank()) {
                "$fromAccountName → $toAccountName"
            } else {
                fromAccountName
            }
            Text(
                text = if (tx.notes.isNotBlank()) "$accountLine • ${tx.notes}" else accountLine,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = amountText,
                style = MonoAmountMedium,
                color = accent,
                maxLines = 1
            )
            Text(
                text = if (tx.flow == FlowType.SAVINGS) "SAVINGS (+)" else tx.flow.name,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = TextMuted
            )
        }
    }
}

@Composable
private fun RecordsEmptyState(
    hasAnyTransactions: Boolean,
    hasActiveFilter: Boolean,
    onClearFilters: () -> Unit,
    onAddTransaction: () -> Unit,
    onLoadSampleData: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CardSurface)
            .border(1.dp, SubtleBorder, RoundedCornerShape(18.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_empty_ledger_1796149989341),
            contentDescription = "Empty ledger illustration",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(RoundedCornerShape(12.dp))
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = if (hasActiveFilter) {
                "No Matching Records"
            } else if (!hasAnyTransactions) {
                "Clean Slate Ready"
            } else {
                "No Records in This Period"
            },
            style = MaterialTheme.typography.titleMedium,
            color = AccentGold
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (hasActiveFilter) {
                "Try clearing active search or filter chips to view all records."
            } else {
                "Tap + to log your first expense, income, or savings (+) entry, or load sample data to preview charts."
            },
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(14.dp))

        if (hasActiveFilter) {
            Button(
                onClick = onClearFilters,
                colors = ButtonDefaults.buttonColors(containerColor = AccentGold, contentColor = BgDark),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Clear Filters")
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onAddTransaction,
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGold, contentColor = BgDark),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("empty_add_record_btn")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Record")
                }
                if (!hasAnyTransactions) {
                    OutlinedButton(
                        onClick = onLoadSampleData,
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, AccentGold.copy(alpha = 0.6f)),
                        modifier = Modifier.testTag("empty_load_sample_btn")
                    ) {
                        Text("Load Sample Data", color = AccentGold)
                    }
                }
            }
        }
    }
}
