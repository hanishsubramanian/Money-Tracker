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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.engine.Formatters.formatINR
import com.example.model.Account
import com.example.model.AccountSummary
import com.example.ui.components.TypeIconHelper
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGoldContainer
import com.example.ui.theme.BgDark
import com.example.ui.theme.BgElevated
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceHigh
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.MonoAmountHero
import com.example.ui.theme.MonoAmountLarge
import com.example.ui.theme.MonoAmountMedium
import com.example.ui.theme.MonoAmountSmall
import com.example.ui.theme.SavingsBlue
import com.example.ui.theme.SavingsBlueBg
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.FinanceUiState

@Composable
fun AccountsScreen(
    state: FinanceUiState,
    onUpdateOpeningBalance: (Account, Double) -> Unit,
    onAddAccount: (name: String, openingBalance: Double, isSavings: Boolean) -> Unit,
    onDeleteAccount: (Account) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Summary Card: [ All Accounts ₹... ] + Income So Far, Expense So Far, Savings So Far (+)
        item(key = "accounts_hero") {
            val totals = state.allTimeTotals
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(CardSurfaceHigh, CardSurface)
                        )
                    )
                    .border(1.dp, AccentGold.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                    .padding(18.dp)
            ) {
                Text(
                    text = "ALL ACCOUNTS (NET WORTH)",
                    style = MaterialTheme.typography.labelMedium,
                    color = AccentGold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = formatINR(totals.netWorth),
                    style = MonoAmountHero,
                    color = if (totals.netWorth < 0.0) ExpenseRed else TextPrimary
                )

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = SubtleBorder)
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Income So Far", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = formatINR(totals.incomeSoFar, showDecimals = false),
                            style = MonoAmountMedium,
                            color = IncomeGreen
                        )
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Expense So Far", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = formatINR(totals.expenseSoFar, showDecimals = false),
                            style = MonoAmountMedium,
                            color = ExpenseRed
                        )
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text("Savings So Far (+)", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = formatINR(totals.savingsSoFar, showPlus = true, showDecimals = false),
                            style = MonoAmountMedium,
                            color = SavingsBlue
                        )
                    }
                }
            }
        }

        // Section Header + "+ Add Account" Button
        item(key = "accounts_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Your Accounts (${state.accountSummaries.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(AccentGoldContainer)
                        .border(1.dp, AccentGold, RoundedCornerShape(10.dp))
                        .clickable { showAddDialog = true }
                        .testTag("add_account_button")
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = AccentGold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Account", style = MaterialTheme.typography.labelLarge, color = AccentGold)
                }
            }
        }

        // Account Cards
        items(state.accountSummaries, key = { it.account.id }) { summary ->
            AccountCard(
                summary = summary,
                onSaveOpeningBalance = { bal -> onUpdateOpeningBalance(summary.account, bal) },
                onDelete = { onDeleteAccount(summary.account) }
            )
        }
    }

    if (showAddDialog) {
        AddAccountDialog(
            onConfirm = { name, opening, isSavings ->
                onAddAccount(name, opening, isSavings)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }
}

@Composable
private fun AccountCard(
    summary: AccountSummary,
    onSaveOpeningBalance: (Double) -> Unit,
    onDelete: () -> Unit
) {
    val acc = summary.account
    var editingOpening by remember(acc.id) { mutableStateOf(false) }
    var draftOpening by remember(acc.id, acc.openingBalance) {
        mutableStateOf(
            if (acc.openingBalance % 1.0 == 0.0) acc.openingBalance.toLong().toString()
            else acc.openingBalance.toString()
        )
    }

    val accent = if (acc.isSavingsAccount) SavingsBlue else AccentGold
    val iconBg = if (acc.isSavingsAccount) SavingsBlueBg else AccentGoldContainer

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardSurface)
            .border(
                width = 1.dp,
                color = if (acc.isSavingsAccount) SavingsBlue.copy(alpha = 0.45f) else SubtleBorder,
                shape = RoundedCornerShape(16.dp)
            )
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = TypeIconHelper.iconForAccount(acc.name, acc.isSavingsAccount),
                        contentDescription = acc.name,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = acc.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        if (acc.isSavingsAccount) {
                            Spacer(Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(SavingsBlueBg)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text("SAVINGS", style = MaterialTheme.typography.labelSmall, color = SavingsBlue)
                            }
                        }
                    }
                    Text(
                        text = "${summary.transactionCount} linked transactions",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatINR(
                        summary.currentBalance,
                        showPlus = acc.isSavingsAccount && summary.currentBalance > 0.0
                    ),
                    style = MonoAmountLarge,
                    color = when {
                        summary.currentBalance < 0.0 -> ExpenseRed
                        acc.isSavingsAccount -> SavingsBlue
                        else -> TextPrimary
                    }
                )
                Text("Current Balance", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }
        }

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = SubtleBorder.copy(alpha = 0.5f))
        Spacer(Modifier.height(8.dp))

        if (!editingOpening) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Opening Balance: ${formatINR(acc.openingBalance)}",
                    style = MonoAmountSmall,
                    color = TextSecondary
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(BgElevated)
                            .border(1.dp, SubtleBorder, RoundedCornerShape(8.dp))
                            .clickable { editingOpening = true }
                            .testTag("edit_opening_${acc.id}")
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, tint = AccentGold, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Edit Opening", style = MaterialTheme.typography.labelSmall, color = AccentGold)
                    }
                    if (summary.transactionCount == 0 && !acc.isSavingsAccount) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Delete account",
                                tint = ExpenseRed,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draftOpening,
                    onValueChange = { raw ->
                        val cleaned = raw.filterIndexed { i, c -> c.isDigit() || c == '.' || (c == '-' && i == 0) }
                        if (cleaned.count { it == '.' } <= 1) draftOpening = cleaned
                    },
                    label = { Text("Opening Balance (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentGold,
                        unfocusedBorderColor = SubtleBorder,
                        focusedContainerColor = BgElevated,
                        unfocusedContainerColor = BgElevated
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        onSaveOpeningBalance(draftOpening.toDoubleOrNull() ?: 0.0)
                        editingOpening = false
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(AccentGold)
                ) {
                    Icon(Icons.Filled.Check, contentDescription = "Save opening balance", tint = BgDark)
                }
                IconButton(
                    onClick = { editingOpening = false },
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(BgElevated)
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Cancel", tint = TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun AddAccountDialog(
    onConfirm: (name: String, openingBalance: Double, isSavings: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var openingText by remember { mutableStateOf("0") }
    var isSavings by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BgElevated,
        title = { Text("Add Account", color = AccentGold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Account Name (e.g., HDFC Bank)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentGold,
                        unfocusedBorderColor = SubtleBorder
                    )
                )
                OutlinedTextField(
                    value = openingText,
                    onValueChange = { raw ->
                        val cleaned = raw.filterIndexed { i, c -> c.isDigit() || c == '.' || (c == '-' && i == 0) }
                        if (cleaned.count { it == '.' } <= 1) openingText = cleaned
                    },
                    label = { Text("Opening Balance (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentGold,
                        unfocusedBorderColor = SubtleBorder
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Savings Account", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text(
                            "Excluded from Spendable Carry Over",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                    Switch(
                        checked = isSavings,
                        onCheckedChange = { isSavings = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = BgDark,
                            checkedTrackColor = SavingsBlue
                        )
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onConfirm(name, openingText.toDoubleOrNull() ?: 0.0, isSavings)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AccentGold, contentColor = BgDark)
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
