package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.engine.Formatters.formatINR
import com.example.engine.Formatters.formatPercent
import com.example.engine.Formatters.round2
import com.example.engine.Formatters.safeDiv
import com.example.model.BudgetItemSummary
import com.example.model.FinanceType
import com.example.ui.components.TypeIconHelper
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGoldContainer
import com.example.ui.theme.BgDark
import com.example.ui.theme.BgElevated
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceHigh
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.MonoAmountLarge
import com.example.ui.theme.MonoAmountMedium
import com.example.ui.theme.MonoAmountSmall
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.FinanceUiState

@Composable
fun BudgetsScreen(
    state: FinanceUiState,
    onUpdateBudget: (FinanceType, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val totalBudget = remember(state.budgets) { round2(state.budgets.sumOf { it.limit }) }
    val totalSpentOnBudgeted = remember(state.budgets) {
        round2(state.budgets.filter { it.limit > 0.0 }.sumOf { it.spent })
    }
    val overallPct = safeDiv(totalSpentOnBudgeted, totalBudget)
    val overallColor = budgetStatusColor(overallPct)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Overview Header Card
        item(key = "budget_overview") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CardSurfaceHigh)
                    .border(1.dp, SubtleBorder, RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Monthly Expense Budgets",
                            style = MaterialTheme.typography.titleMedium,
                            color = AccentGold
                        )
                        Text(
                            text = state.periodRange.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                    if (totalBudget > 0.0) {
                        Text(
                            text = "${formatPercent(overallPct)} used",
                            style = MonoAmountMedium,
                            color = overallColor
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Total Limit", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text(formatINR(totalBudget, showDecimals = false), style = MonoAmountLarge, color = TextPrimary)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Spent", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text(formatINR(totalSpentOnBudgeted, showDecimals = false), style = MonoAmountLarge, color = overallColor)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Remaining", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        val rem = round2(totalBudget - totalSpentOnBudgeted)
                        Text(
                            text = formatINR(rem, showDecimals = false),
                            style = MonoAmountLarge,
                            color = if (rem < 0.0) ExpenseRed else IncomeGreen
                        )
                    }
                }
                if (totalBudget > 0.0) {
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(BgElevated)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(overallPct.toFloat().coerceIn(0f, 1f))
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(overallColor)
                        )
                    }
                }
            }
        }

        items(state.budgets, key = { it.type.id }) { item ->
            BudgetTypeRow(
                item = item,
                onSaveLimit = { newLimit -> onUpdateBudget(item.type, newLimit) }
            )
        }
    }
}

@Composable
private fun BudgetTypeRow(
    item: BudgetItemSummary,
    onSaveLimit: (Double) -> Unit
) {
    var editing by remember(item.type.id) { mutableStateOf(false) }
    var draftLimit by remember(item.type.id, item.limit) {
        mutableStateOf(
            if (item.limit > 0.0) {
                if (item.limit % 1.0 == 0.0) item.limit.toLong().toString() else item.limit.toString()
            } else ""
        )
    }

    val barColor = if (item.limit > 0.0) budgetStatusColor(item.percentUsed) else TextMuted

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CardSurface)
            .border(
                width = 1.dp,
                color = if (item.limit > 0.0 && item.percentUsed > 1.0) ExpenseRed.copy(alpha = 0.6f) else SubtleBorder,
                shape = RoundedCornerShape(14.dp)
            )
            .padding(13.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(TypeIconHelper.flowBgColor(item.type.flow)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = TypeIconHelper.iconForType(item.type.name, item.type.flow),
                        contentDescription = null,
                        tint = TypeIconHelper.flowColor(item.type.flow),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = item.type.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = if (item.limit > 0.0) {
                            "Limit: ${formatINR(item.limit, showDecimals = false)}"
                        } else {
                            "No limit set"
                        },
                        style = MonoAmountSmall,
                        color = if (item.limit > 0.0) AccentGold else TextMuted
                    )
                }
            }

            if (!editing) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(AccentGoldContainer)
                        .clickable { editing = true }
                        .testTag("edit_budget_${item.type.id}")
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Edit budget limit",
                        tint = AccentGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (item.limit > 0.0) "Edit" else "Set Limit",
                        style = MaterialTheme.typography.labelMedium,
                        color = AccentGold
                    )
                }
            }
        }

        if (editing) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draftLimit,
                    onValueChange = { raw ->
                        val clean = raw.filter { it.isDigit() || it == '.' }
                        if (clean.count { it == '.' } <= 1) draftLimit = clean
                    },
                    label = { Text("Monthly Limit (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentGold,
                        unfocusedBorderColor = SubtleBorder,
                        focusedContainerColor = BgElevated,
                        unfocusedContainerColor = BgElevated
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("budget_limit_input_${item.type.id}")
                )
                IconButton(
                    onClick = {
                        val parsed = draftLimit.toDoubleOrNull() ?: 0.0
                        onSaveLimit(parsed)
                        editing = false
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(AccentGold)
                        .testTag("budget_save_${item.type.id}")
                ) {
                    Icon(Icons.Filled.Check, contentDescription = "Save budget", tint = BgDark)
                }
                IconButton(
                    onClick = { editing = false },
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(BgElevated)
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Cancel", tint = TextSecondary)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Spent: ${formatINR(item.spent, showDecimals = false)}",
                style = MonoAmountSmall,
                color = TextPrimary
            )
            if (item.limit > 0.0) {
                Text(
                    text = if (item.remaining >= 0.0) {
                        "Left: ${formatINR(item.remaining, showDecimals = false)}"
                    } else {
                        "Over: ${formatINR(-item.remaining, showDecimals = false)}"
                    },
                    style = MonoAmountSmall,
                    color = if (item.remaining < 0.0) ExpenseRed else IncomeGreen
                )
                Text(
                    text = formatPercent(item.percentUsed),
                    style = MonoAmountSmall,
                    color = barColor
                )
            } else {
                Text("—", style = MonoAmountSmall, color = TextMuted)
            }
        }

        if (item.limit > 0.0) {
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(BgElevated)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(item.percentUsed.toFloat().coerceIn(0f, 1f))
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(barColor)
                )
            }
        }
    }
}

private fun budgetStatusColor(percentUsed: Double) = when {
    percentUsed > 1.0 -> ExpenseRed
    percentUsed >= 0.8 -> WarningAmber
    else -> IncomeGreen
}
