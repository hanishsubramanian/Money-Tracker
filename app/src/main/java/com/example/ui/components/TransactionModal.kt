package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.DateUtils
import com.example.model.Account
import com.example.model.Category
import com.example.model.FinanceType
import com.example.model.FlowType
import com.example.model.TransactionDraft
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGoldContainer
import com.example.ui.theme.BgDark
import com.example.ui.theme.BgElevated
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.MonoAmountHero
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionModal(
    draft: TransactionDraft,
    accounts: List<Account>,
    types: List<FinanceType>,
    categories: List<Category>,
    onAddInlineCategory: (String, (Category) -> Unit) -> Unit,
    onSave: (
        editingId: String?,
        amount: Double,
        typeId: String,
        categoryId: String?,
        fromAccountId: String,
        toAccountId: String?,
        notes: String,
        date: String
    ) -> String?,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val amountFocusRequester = remember { FocusRequester() }

    var amountText by remember(draft) { mutableStateOf(draft.amountText) }
    var selectedFlow by remember(draft) { mutableStateOf(draft.flow) }
    var selectedTypeId by remember(draft) { mutableStateOf(draft.typeId) }
    var selectedCategoryId by remember(draft) { mutableStateOf(draft.categoryId) }
    var fromAccountId by remember(draft) { mutableStateOf(draft.fromAccountId) }
    var toAccountId by remember(draft) { mutableStateOf(draft.toAccountId) }
    var notes by remember(draft) { mutableStateOf(draft.notes) }
    var dateStr by remember(draft) { mutableStateOf(draft.date.ifBlank { DateUtils.todayDateString() }) }
    var errorMsg by remember(draft) { mutableStateOf<String?>(null) }

    var showInlineAddCategory by remember { mutableStateOf(false) }
    var inlineCatName by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }

    val savingsAccount = remember(accounts) { accounts.firstOrNull { it.isSavingsAccount } }
    val filteredTypes = remember(types, selectedFlow) {
        types.filter { it.flow == selectedFlow }
    }

    // Auto-focus Amount input on open for new entries
    LaunchedEffect(draft) {
        if (draft.editingTransactionId == null && draft.amountText.isBlank()) {
            runCatching { amountFocusRequester.requestFocus() }
        }
    }

    // Keep selectedTypeId valid when switching Flow tabs
    fun selectFlow(newFlow: FlowType) {
        selectedFlow = newFlow
        errorMsg = null
        val firstOfFlow = types.firstOrNull { it.flow == newFlow }
        if (firstOfFlow != null) {
            selectedTypeId = firstOfFlow.id
        }
        when (newFlow) {
            FlowType.SAVINGS -> {
                if (toAccountId.isNullOrBlank() || toAccountId == fromAccountId) {
                    toAccountId = savingsAccount?.id ?: accounts.firstOrNull { it.id != fromAccountId }?.id
                }
                if (fromAccountId == savingsAccount?.id) {
                    fromAccountId = accounts.firstOrNull { !it.isSavingsAccount }?.id ?: fromAccountId
                }
            }
            FlowType.TRANSFER -> {
                if (toAccountId.isNullOrBlank() || toAccountId == fromAccountId) {
                    toAccountId = accounts.firstOrNull { it.id != fromAccountId }?.id
                }
            }
            else -> {
                toAccountId = null
            }
        }
    }

    val flowAccent = TypeIconHelper.flowColor(selectedFlow)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BgElevated,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 20.dp)
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (draft.editingTransactionId == null) "New Record" else "Edit Record",
                    style = MaterialTheme.typography.headlineSmall,
                    color = AccentGold
                )
                if (draft.editingTransactionId != null) {
                    IconButton(
                        onClick = { onDelete(draft.editingTransactionId) },
                        modifier = Modifier.testTag("delete_transaction_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete transaction",
                            tint = ExpenseRed
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // 1. Large Amount (₹) numeric input
            OutlinedTextField(
                value = amountText,
                onValueChange = { raw ->
                    val cleaned = raw.filter { it.isDigit() || it == '.' }
                    if (cleaned.count { it == '.' } <= 1) {
                        amountText = cleaned
                        errorMsg = null
                    }
                },
                label = { Text("Amount (₹)") },
                prefix = {
                    Text(
                        text = if (selectedFlow == FlowType.SAVINGS) "+₹ " else "₹ ",
                        style = MonoAmountHero.copy(fontSize = 24.sp),
                        color = flowAccent
                    )
                },
                textStyle = MonoAmountHero.copy(color = flowAccent),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = flowAccent,
                    unfocusedBorderColor = SubtleBorder,
                    focusedLabelColor = flowAccent,
                    unfocusedLabelColor = TextSecondary,
                    cursorColor = flowAccent,
                    focusedContainerColor = CardSurface,
                    unfocusedContainerColor = CardSurface
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(amountFocusRequester)
                    .testTag("tx_amount_input")
            )

            Spacer(Modifier.height(14.dp))

            // 2. Flow Tabs: Expense | Income | Savings | Transfer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CardSurface)
                    .border(1.dp, SubtleBorder, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FlowType.entries.forEach { flow ->
                    val isSelected = selectedFlow == flow
                    val color = TypeIconHelper.flowColor(flow)
                    val bg = TypeIconHelper.flowBgColor(flow)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (isSelected) bg else BgElevated.copy(alpha = 0f))
                            .border(
                                width = if (isSelected) 1.dp else 0.dp,
                                color = if (isSelected) color else BgElevated.copy(alpha = 0f),
                                shape = RoundedCornerShape(9.dp)
                            )
                            .clickable { selectFlow(flow) }
                            .testTag("flow_tab_${flow.name.lowercase()}")
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (flow == FlowType.SAVINGS) "Sav (+)" else flow.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) color else TextSecondary,
                            maxLines = 1
                        )
                    }
                }
            }

            if (selectedFlow == FlowType.SAVINGS) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Savings (+) reduces Spendable Balance and credits the Savings account.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TypeIconHelper.flowColor(FlowType.SAVINGS)
                )
            }

            Spacer(Modifier.height(16.dp))

            // 3. Type selectable pill/icon grid filtered by Flow
            Text(
                text = "TYPE (${selectedFlow.label.uppercase()})",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filteredTypes.forEach { type ->
                    val isSelected = selectedTypeId == type.id
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) TypeIconHelper.flowBgColor(selectedFlow) else CardSurface)
                            .border(
                                width = 1.dp,
                                color = if (isSelected) flowAccent else SubtleBorder,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                selectedTypeId = type.id
                                errorMsg = null
                            }
                            .testTag("type_pill_${type.name.lowercase().replace(" ", "_")}")
                            .padding(horizontal = 11.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = TypeIconHelper.iconForType(type.name, type.flow),
                            contentDescription = null,
                            tint = if (isSelected) flowAccent else TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = type.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) TextPrimary else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // 4. Category (Optional) chips + inline + Add
            Text(
                text = "CATEGORY (OPTIONAL)",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // None chip
                SelectableChip(
                    label = "None",
                    selected = selectedCategoryId == null,
                    onClick = { selectedCategoryId = null },
                    tag = "category_chip_none"
                )
                categories.forEach { cat ->
                    SelectableChip(
                        label = cat.name,
                        selected = selectedCategoryId == cat.id,
                        onClick = { selectedCategoryId = cat.id },
                        tag = "category_chip_${cat.name.lowercase().replace(" ", "_")}"
                    )
                }
                // + Add chip
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(CardSurface)
                        .border(1.dp, AccentGold.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        .clickable { showInlineAddCategory = !showInlineAddCategory }
                        .testTag("category_chip_add")
                        .padding(horizontal = 11.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Add category",
                        tint = AccentGold,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "Add",
                        style = MaterialTheme.typography.labelMedium,
                        color = AccentGold
                    )
                }
            }

            if (showInlineAddCategory) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = inlineCatName,
                        onValueChange = { inlineCatName = it },
                        placeholder = { Text("New category name") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentGold,
                            unfocusedBorderColor = SubtleBorder,
                            focusedContainerColor = CardSurface,
                            unfocusedContainerColor = CardSurface
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (inlineCatName.isNotBlank()) {
                                onAddInlineCategory(inlineCatName) { created ->
                                    selectedCategoryId = created.id
                                }
                                inlineCatName = ""
                                showInlineAddCategory = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AccentGold,
                            contentColor = BgDark
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = "Save category")
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // 5. Account (From)
            Text(
                text = when (selectedFlow) {
                    FlowType.INCOME -> "ACCOUNT (CREDIT TO)"
                    else -> "ACCOUNT (FROM)"
                },
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                accounts.forEach { acc ->
                    SelectableChip(
                        label = acc.name,
                        selected = fromAccountId == acc.id,
                        onClick = {
                            fromAccountId = acc.id
                            errorMsg = null
                            if ((selectedFlow == FlowType.TRANSFER || selectedFlow == FlowType.SAVINGS) &&
                                toAccountId == acc.id
                            ) {
                                toAccountId = accounts.firstOrNull { it.id != acc.id }?.id
                            }
                        },
                        tag = "from_acc_${acc.name.lowercase().replace(" ", "_")}"
                    )
                }
            }

            // 6. To Account (visible for Savings & Transfer)
            if (selectedFlow == FlowType.SAVINGS || selectedFlow == FlowType.TRANSFER) {
                Spacer(Modifier.height(14.dp))
                Text(
                    text = if (selectedFlow == FlowType.SAVINGS) "TO ACCOUNT (DEFAULTS TO SAVINGS)" else "TO ACCOUNT",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    accounts.forEach { acc ->
                        val isSameAsFrom = acc.id == fromAccountId
                        SelectableChip(
                            label = acc.name,
                            selected = toAccountId == acc.id,
                            enabled = !isSameAsFrom,
                            onClick = {
                                if (!isSameAsFrom) {
                                    toAccountId = acc.id
                                    errorMsg = null
                                }
                            },
                            tag = "to_acc_${acc.name.lowercase().replace(" ", "_")}"
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // 7. Date & Notes row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Local YYYY-MM-DD Date Picker trigger
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(CardSurface)
                        .border(1.dp, SubtleBorder, RoundedCornerShape(12.dp))
                        .clickable { showDatePicker = true }
                        .testTag("tx_date_picker_button")
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.CalendarMonth,
                        contentDescription = "Select date",
                        tint = AccentGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = dateStr,
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    placeholder = { Text("Notes (optional)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentGold,
                        unfocusedBorderColor = SubtleBorder,
                        focusedContainerColor = CardSurface,
                        unfocusedContainerColor = CardSurface
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tx_notes_input")
                )
            }

            if (errorMsg != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = errorMsg.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = ExpenseRed
                )
            }

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("tx_cancel_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SubtleBorder)
                ) {
                    Text("Cancel", color = TextSecondary)
                }

                Button(
                    onClick = {
                        val parsedAmt = amountText.toDoubleOrNull() ?: 0.0
                        val err = onSave(
                            draft.editingTransactionId,
                            parsedAmt,
                            selectedTypeId,
                            selectedCategoryId,
                            fromAccountId,
                            toAccountId,
                            notes,
                            dateStr
                        )
                        if (err != null) {
                            errorMsg = err
                        }
                    },
                    modifier = Modifier
                        .weight(1.6f)
                        .height(48.dp)
                        .testTag("tx_save_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentGold,
                        contentColor = BgDark
                    )
                ) {
                    Text(
                        text = if (draft.editingTransactionId == null) "Save Record" else "Update Record",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.utcPickerMillisFromLocalDate(dateStr)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            dateStr = DateUtils.localDateFromUtcPickerMillis(millis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("OK", color = AccentGold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            colors = DatePickerDefaults.colors(containerColor = BgElevated)
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun SelectableChip(
    label: String,
    selected: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
    tag: String
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                when {
                    !enabled -> CardSurface.copy(alpha = 0.4f)
                    selected -> AccentGoldContainer
                    else -> CardSurface
                }
            )
            .border(
                width = 1.dp,
                color = when {
                    !enabled -> SubtleBorder.copy(alpha = 0.35f)
                    selected -> AccentGold
                    else -> SubtleBorder
                },
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(tag)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = when {
                !enabled -> TextMuted.copy(alpha = 0.5f)
                selected -> AccentGold
                else -> TextPrimary
            }
        )
    }
}
