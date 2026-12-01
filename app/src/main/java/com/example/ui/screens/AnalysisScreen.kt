package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.Formatters.formatINR
import com.example.engine.Formatters.formatPercent
import com.example.model.FlowType
import com.example.model.YearlyDashboardData
import com.example.ui.components.ExpenseDonutChart
import com.example.ui.components.YearlyGroupedBarChart
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGoldContainer
import com.example.ui.theme.BgElevated
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceHigh
import com.example.ui.theme.ChartPalette
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.MonoAmountLarge
import com.example.ui.theme.MonoAmountMedium
import com.example.ui.theme.MonoAmountSmall
import com.example.ui.theme.SavingsBlue
import com.example.ui.theme.SavingsBlueBg
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.FinanceUiState

@Composable
fun AnalysisScreen(
    state: FinanceUiState,
    onSelectSubTab: (Int) -> Unit,
    onSelectDrillDownType: (String?) -> Unit,
    onShiftYearlyYear: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Sub-Tab Segmented Control: Period Analysis | Yearly Dashboard
        item(key = "analysis_sub_tabs") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CardSurface)
                    .border(1.dp, SubtleBorder, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Period Analysis", "Yearly Dashboard").forEachIndexed { idx, label ->
                    val selected = state.analysisSubTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) AccentGoldContainer else Color.Transparent)
                            .border(
                                width = if (selected) 1.dp else 0.dp,
                                color = if (selected) AccentGold else Color.Transparent,
                                shape = RoundedCornerShape(9.dp)
                            )
                            .clickable { onSelectSubTab(idx) }
                            .testTag("analysis_subtab_$idx")
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) AccentGold else TextSecondary
                        )
                    }
                }
            }
        }

        if (state.analysisSubTab == 0) {
            // 1. Expense Donut Chart + Ranked Expense Breakdown
            item(key = "expense_donut_card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(CardSurface)
                        .border(1.dp, SubtleBorder, RoundedCornerShape(16.dp))
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Expenses by Type",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = state.periodRange.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                    Spacer(Modifier.height(12.dp))

                    ExpenseDonutChart(
                        items = state.expenseBreakdown,
                        totalExpense = state.periodSummary.periodExpense
                    )

                    if (state.expenseBreakdown.isEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "No expense transactions recorded in this period.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                    } else {
                        Spacer(Modifier.height(14.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            state.expenseBreakdown.forEachIndexed { idx, item ->
                                val barColor = ChartPalette[idx % ChartPalette.size]
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(9.dp)
                                                    .clip(CircleShape)
                                                    .background(barColor)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = item.typeName,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = TextPrimary
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "(${item.count})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextMuted
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = formatINR(item.amount),
                                                style = MonoAmountMedium,
                                                color = TextPrimary
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = formatPercent(item.percentage),
                                                style = MonoAmountSmall,
                                                color = barColor,
                                                modifier = Modifier.width(42.dp),
                                                textAlign = TextAlign.End
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(5.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(BgElevated)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(item.percentage.toFloat().coerceIn(0f, 1f))
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(barColor)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Savings Breakdown (+) (Period + All-Time Cumulative)
            item(key = "savings_breakdown_card") {
                val periodTotalSav = state.periodSummary.periodSavings
                val allTimeSav = state.allTimeTotals.savingsSoFar

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(CardSurface)
                        .border(1.dp, SavingsBlue.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Savings Breakdown (+)",
                                style = MaterialTheme.typography.titleMedium,
                                color = SavingsBlue
                            )
                            Text(
                                text = "Always tracked separately on the positive (+) side",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(SavingsBlueBg)
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = formatINR(periodTotalSav, showPlus = true, showDecimals = false),
                                style = MonoAmountMedium,
                                color = SavingsBlue
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(BgElevated)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("This Period (+)", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                text = formatINR(periodTotalSav, showPlus = true),
                                style = MonoAmountLarge,
                                color = SavingsBlue
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("All-Time Cumulative (+)", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                text = formatINR(allTimeSav, showPlus = true),
                                style = MonoAmountLarge,
                                color = AccentGold
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        state.savingsBreakdown.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(BgElevated.copy(alpha = 0.55f))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.typeName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "All-time: ${formatINR(item.cumulativeAmount, showPlus = true, showDecimals = false)}",
                                        style = MonoAmountSmall,
                                        color = TextSecondary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = formatINR(item.periodAmount, showPlus = true),
                                        style = MonoAmountMedium,
                                        color = SavingsBlue
                                    )
                                    Text(
                                        text = formatPercent(item.periodShare),
                                        style = MonoAmountSmall,
                                        color = TextMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Type -> Category Drill-Down (Default: Electricity, also supports All Types)
            item(key = "category_drilldown_card") {
                CategoryDrillDownCard(
                    state = state,
                    onSelectType = onSelectDrillDownType
                )
            }
        } else {
            // YEARLY DASHBOARD SUB-TAB
            item(key = "yearly_selector") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(CardSurface)
                        .border(1.dp, SubtleBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onShiftYearlyYear(-1) },
                        modifier = Modifier.testTag("yearly_prev_year")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Previous year",
                            tint = AccentGold
                        )
                    }
                    Text(
                        text = "${state.yearlyDashboardYear} Annual Dashboard",
                        style = MaterialTheme.typography.titleMedium,
                        color = AccentGold
                    )
                    IconButton(
                        onClick = { onShiftYearlyYear(1) },
                        modifier = Modifier.testTag("yearly_next_year")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Next year",
                            tint = AccentGold
                        )
                    }
                }
            }

            val dashboard = state.yearlyDashboard
            if (dashboard != null) {
                item(key = "yearly_bar_chart") {
                    YearlyGroupedBarChart(rows = dashboard.rows)
                }

                item(key = "yearly_table") {
                    YearlyDashboardTable(dashboard = dashboard)
                }
            }
        }
    }
}

@Composable
private fun CategoryDrillDownCard(
    state: FinanceUiState,
    onSelectType: (String?) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val selectableTypes = remember(state.types) {
        state.types.filter { it.flow != FlowType.TRANSFER }
    }
    val selectedTypeLabel = if (state.drillDownTypeId == null) {
        "All Types"
    } else {
        selectableTypes.firstOrNull { it.id == state.drillDownTypeId }?.name ?: "Electricity"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardSurface)
            .border(1.dp, SubtleBorder, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = "Type → Category Drill-Down",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = "Compare sub-items like Ravi, Sujatha, Hanish",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }

            Box {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(AccentGoldContainer)
                        .border(1.dp, AccentGold, RoundedCornerShape(10.dp))
                        .clickable { menuExpanded = true }
                        .testTag("drilldown_type_dropdown")
                        .padding(start = 12.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedTypeLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = AccentGold
                    )
                    Icon(
                        imageVector = Icons.Filled.ArrowDropDown,
                        contentDescription = "Select type",
                        tint = AccentGold
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = BgElevated
                ) {
                    DropdownMenuItem(
                        text = { Text("All Types (Cross-Type)", color = AccentGold) },
                        onClick = {
                            onSelectType(null)
                            menuExpanded = false
                        }
                    )
                    selectableTypes.forEach { t ->
                        DropdownMenuItem(
                            text = { Text("${t.name} (${t.flow.label})", color = TextPrimary) },
                            onClick = {
                                onSelectType(t.id)
                                menuExpanded = false
                            }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        if (state.categoryDrillDown.isEmpty()) {
            Text(
                text = "No transactions for \"$selectedTypeLabel\" in ${state.periodRange.label}.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                state.categoryDrillDown.forEachIndexed { idx, cat ->
                    val barColor = ChartPalette[(idx + 2) % ChartPalette.size]
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = cat.categoryName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "${cat.count} txn",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = formatINR(cat.amount),
                                    style = MonoAmountMedium,
                                    color = TextPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = formatPercent(cat.percentage),
                                    style = MonoAmountSmall,
                                    color = barColor,
                                    modifier = Modifier.width(42.dp),
                                    textAlign = TextAlign.End
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(BgElevated)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(cat.percentage.toFloat().coerceIn(0f, 1f))
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(barColor)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun YearlyDashboardTable(dashboard: YearlyDashboardData) {
    val hScroll = rememberScrollState()
    val colMonth = 56.dp
    val colNum = 104.dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardSurface)
            .border(1.dp, SubtleBorder, RoundedCornerShape(16.dp))
            .padding(vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "12-Month Ledger Breakdown",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            Text(
                text = "Swipe horizontally →",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
        Spacer(Modifier.height(8.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            // Fixed Month Column
            Column(
                modifier = Modifier
                    .width(colMonth)
                    .background(CardSurfaceHigh)
            ) {
                TableCellHeader("Month", colMonth, alignEnd = false)
                HorizontalDivider(color = SubtleBorder)
                dashboard.rows.forEach { row ->
                    TableCellText(row.monthLabel, colMonth, TextPrimary, alignEnd = false, bold = true)
                    HorizontalDivider(color = SubtleBorder.copy(alpha = 0.35f))
                }
                TableCellText("Total", colMonth, AccentGold, alignEnd = false, bold = true, bg = AccentGoldContainer)
                HorizontalDivider(color = SubtleBorder.copy(alpha = 0.5f))
                TableCellText("Avg/m", colMonth, TextSecondary, alignEnd = false, bold = true, bg = BgElevated)
            }

            // Scrollable Numeric Columns
            Row(modifier = Modifier.horizontalScroll(hScroll)) {
                Column {
                    Row(modifier = Modifier.background(CardSurfaceHigh)) {
                        TableCellHeader("Carry Over", colNum)
                        TableCellHeader("Income", colNum)
                        TableCellHeader("Expense", colNum)
                        TableCellHeader("Savings (+)", colNum)
                        TableCellHeader("Closing Bal", colNum)
                        TableCellHeader("Cum. Sav (+)", colNum)
                        TableCellHeader("Rec. Forecast", colNum)
                    }
                    HorizontalDivider(color = SubtleBorder)

                    dashboard.rows.forEach { row ->
                        Row {
                            TableCellText(formatINR(row.carryOverIn, showDecimals = false), colNum, TextSecondary)
                            TableCellText(formatINR(row.income, showDecimals = false), colNum, IncomeGreen)
                            TableCellText(formatINR(row.expense, showDecimals = false), colNum, ExpenseRed)
                            TableCellText(formatINR(row.savings, showPlus = true, showDecimals = false), colNum, SavingsBlue)
                            TableCellText(
                                formatINR(row.closingSpendable, showDecimals = false),
                                colNum,
                                if (row.closingSpendable < 0.0) ExpenseRed else AccentGold
                            )
                            TableCellText(formatINR(row.cumulativeSavings, showPlus = true, showDecimals = false), colNum, SavingsBlue)
                            TableCellText(formatINR(row.scheduledRecurringForecast, showDecimals = false), colNum, WarningAmber)
                        }
                        HorizontalDivider(color = SubtleBorder.copy(alpha = 0.35f))
                    }

                    // Annual Total Row
                    Row(modifier = Modifier.background(AccentGoldContainer)) {
                        TableCellText("—", colNum, TextMuted, bold = true)
                        TableCellText(formatINR(dashboard.totalIncome, showDecimals = false), colNum, IncomeGreen, bold = true)
                        TableCellText(formatINR(dashboard.totalExpense, showDecimals = false), colNum, ExpenseRed, bold = true)
                        TableCellText(formatINR(dashboard.totalSavings, showPlus = true, showDecimals = false), colNum, SavingsBlue, bold = true)
                        TableCellText(formatINR(dashboard.endClosingSpendable, showDecimals = false), colNum, AccentGold, bold = true)
                        TableCellText(formatINR(dashboard.endCumulativeSavings, showPlus = true, showDecimals = false), colNum, SavingsBlue, bold = true)
                        TableCellText(formatINR(dashboard.totalRecurringForecast, showDecimals = false), colNum, WarningAmber, bold = true)
                    }
                    HorizontalDivider(color = SubtleBorder.copy(alpha = 0.5f))

                    // Monthly Avg Row
                    Row(modifier = Modifier.background(BgElevated)) {
                        TableCellText("—", colNum, TextMuted, bold = true)
                        TableCellText(formatINR(dashboard.avgIncome, showDecimals = false), colNum, IncomeGreen, bold = true)
                        TableCellText(formatINR(dashboard.avgExpense, showDecimals = false), colNum, ExpenseRed, bold = true)
                        TableCellText(formatINR(dashboard.avgSavings, showPlus = true, showDecimals = false), colNum, SavingsBlue, bold = true)
                        TableCellText("—", colNum, TextMuted, bold = true)
                        TableCellText("—", colNum, TextMuted, bold = true)
                        TableCellText(formatINR(dashboard.avgRecurringForecast, showDecimals = false), colNum, WarningAmber, bold = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun TableCellHeader(text: String, width: Dp, alignEnd: Boolean = true) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        color = AccentGold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = if (alignEnd) TextAlign.End else TextAlign.Start,
        modifier = Modifier
            .width(width)
            .padding(horizontal = 8.dp, vertical = 9.dp)
    )
}

@Composable
private fun TableCellText(
    text: String,
    width: Dp,
    color: Color,
    alignEnd: Boolean = true,
    bold: Boolean = false,
    bg: Color = Color.Transparent
) {
    Text(
        text = text,
        style = MonoAmountSmall.copy(
            fontSize = 11.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium
        ),
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = if (alignEnd) TextAlign.End else TextAlign.Start,
        modifier = Modifier
            .width(width)
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 9.dp)
    )
}
