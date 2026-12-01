package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.engine.DateUtils
import com.example.model.Category
import com.example.model.FinanceType
import com.example.model.FlowType
import com.example.model.RecurringRule
import com.example.ui.components.TypeIconHelper
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGoldContainer
import com.example.ui.theme.BgDark
import com.example.ui.theme.BgElevated
import com.example.ui.theme.CardSurface
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TypeEditDialog(
    editing: FinanceType?,
    onConfirm: (id: String?, name: String, flow: FlowType) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(editing) { mutableStateOf(editing?.name.orEmpty()) }
    var flow by remember(editing) { mutableStateOf(editing?.flow ?: FlowType.EXPENSE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BgElevated,
        title = {
            Text(
                text = if (editing == null) "Add Type" else "Edit Type",
                color = AccentGold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Type Name (e.g., Internet)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentGold,
                        unfocusedBorderColor = SubtleBorder
                    )
                )
                Text("FLOW", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FlowType.entries.forEach { f ->
                        val selected = flow == f
                        val color = TypeIconHelper.flowColor(f)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) TypeIconHelper.flowBgColor(f) else CardSurface)
                                .border(1.dp, if (selected) color else SubtleBorder, RoundedCornerShape(8.dp))
                                .clickable { flow = f }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = if (f == FlowType.SAVINGS) "Savings (+)" else f.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) color else TextSecondary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onConfirm(editing?.id, name, flow) },
                colors = ButtonDefaults.buttonColors(containerColor = AccentGold, contentColor = BgDark)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@Composable
fun CategoryEditDialog(
    editing: Category?,
    onConfirm: (editing: Category?, name: String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(editing) { mutableStateOf(editing?.name.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BgElevated,
        title = {
            Text(
                text = if (editing == null) "Add Category" else "Edit Category",
                color = AccentGold
            )
        },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Category Name (e.g., Ravi)") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentGold,
                    unfocusedBorderColor = SubtleBorder
                )
            )
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onConfirm(editing, name) },
                colors = ButtonDefaults.buttonColors(containerColor = AccentGold, contentColor = BgDark)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@Composable
fun RecurringRuleEditDialog(
    editing: RecurringRule?,
    types: List<FinanceType>,
    categories: List<Category>,
    onConfirm: (
        id: String?,
        name: String,
        typeId: String,
        categoryId: String?,
        estimatedAmount: Double,
        intervalMonths: Int,
        startYear: Int,
        startMonth: Int,
        isActive: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val eligibleTypes = remember(types) { types.filter { it.flow != FlowType.TRANSFER } }
    val today = remember { DateUtils.todayTriple() }

    var name by remember(editing) { mutableStateOf(editing?.name.orEmpty()) }
    var selectedTypeId by remember(editing) {
        mutableStateOf(editing?.typeId ?: eligibleTypes.firstOrNull()?.id.orEmpty())
    }
    var selectedCategoryId by remember(editing) { mutableStateOf(editing?.categoryId) }
    var amountText by remember(editing) {
        val a = editing?.estimatedAmount ?: 0.0
        mutableStateOf(if (a > 0.0) (if (a % 1.0 == 0.0) a.toLong().toString() else a.toString()) else "0")
    }
    var intervalText by remember(editing) { mutableStateOf((editing?.intervalMonths ?: 1).toString()) }
    var startYearText by remember(editing) { mutableStateOf((editing?.startYear ?: today.first).toString()) }
    var startMonth by remember(editing) { mutableIntStateOf(editing?.startMonth ?: today.second) }
    var isActive by remember(editing) { mutableStateOf(editing?.isActive ?: true) }

    var typeMenuOpen by remember { mutableStateOf(false) }
    var catMenuOpen by remember { mutableStateOf(false) }
    var monthMenuOpen by remember { mutableStateOf(false) }

    val selectedTypeName = eligibleTypes.firstOrNull { it.id == selectedTypeId }?.name ?: "Select Type"
    val selectedCatName = selectedCategoryId?.let { id -> categories.firstOrNull { it.id == id }?.name } ?: "None"

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BgElevated,
        title = {
            Text(
                text = if (editing == null) "Add Recurring Rule" else "Edit Recurring Rule",
                color = AccentGold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Rule Name (e.g., House Rent)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentGold,
                        unfocusedBorderColor = SubtleBorder
                    )
                )

                // Type dropdown
                Box {
                    DropdownFieldRow(
                        label = "Type",
                        value = selectedTypeName,
                        onClick = { typeMenuOpen = true }
                    )
                    DropdownMenu(
                        expanded = typeMenuOpen,
                        onDismissRequest = { typeMenuOpen = false },
                        containerColor = CardSurface
                    ) {
                        eligibleTypes.forEach { t ->
                            DropdownMenuItem(
                                text = { Text("${t.name} (${t.flow.label})", color = TextPrimary) },
                                onClick = {
                                    selectedTypeId = t.id
                                    typeMenuOpen = false
                                }
                            )
                        }
                    }
                }

                // Category dropdown
                Box {
                    DropdownFieldRow(
                        label = "Category (Optional)",
                        value = selectedCatName,
                        onClick = { catMenuOpen = true }
                    )
                    DropdownMenu(
                        expanded = catMenuOpen,
                        onDismissRequest = { catMenuOpen = false },
                        containerColor = CardSurface
                    ) {
                        DropdownMenuItem(
                            text = { Text("None", color = TextSecondary) },
                            onClick = {
                                selectedCategoryId = null
                                catMenuOpen = false
                            }
                        )
                        categories.forEach { c ->
                            DropdownMenuItem(
                                text = { Text(c.name, color = TextPrimary) },
                                onClick = {
                                    selectedCategoryId = c.id
                                    catMenuOpen = false
                                }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { raw ->
                            val clean = raw.filter { it.isDigit() || it == '.' }
                            if (clean.count { it == '.' } <= 1) amountText = clean
                        },
                        label = { Text("Est. Amt (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentGold,
                            unfocusedBorderColor = SubtleBorder
                        ),
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = intervalText,
                        onValueChange = { intervalText = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text("Every N mo") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentGold,
                            unfocusedBorderColor = SubtleBorder
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        DropdownFieldRow(
                            label = "Start Month",
                            value = DateUtils.shortMonthName(startMonth),
                            onClick = { monthMenuOpen = true }
                        )
                        DropdownMenu(
                            expanded = monthMenuOpen,
                            onDismissRequest = { monthMenuOpen = false },
                            containerColor = CardSurface
                        ) {
                            (1..12).forEach { m ->
                                DropdownMenuItem(
                                    text = { Text(DateUtils.monthName(m), color = TextPrimary) },
                                    onClick = {
                                        startMonth = m
                                        monthMenuOpen = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = startYearText,
                        onValueChange = { startYearText = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text("Start Year") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentGold,
                            unfocusedBorderColor = SubtleBorder
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Rule Active", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Switch(
                        checked = isActive,
                        onCheckedChange = { isActive = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = BgDark,
                            checkedTrackColor = AccentGold
                        )
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val est = amountText.toDoubleOrNull() ?: 0.0
                    val interval = (intervalText.toIntOrNull() ?: 1).coerceIn(1, 60)
                    val yr = (startYearText.toIntOrNull() ?: today.first).coerceIn(1990, 2150)
                    if (name.isNotBlank() && selectedTypeId.isNotBlank()) {
                        onConfirm(editing?.id, name, selectedTypeId, selectedCategoryId, est, interval, yr, startMonth, isActive)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AccentGold, contentColor = BgDark)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@Composable
private fun DropdownFieldRow(
    label: String,
    value: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(CardSurface)
            .border(1.dp, SubtleBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Spacer(Modifier.height(1.dp))
            Text(value, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        }
        Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = AccentGold)
    }
}
