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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Dataset
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.DateUtils
import com.example.engine.Formatters.formatINR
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
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.ExpenseRedBg
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.MonoAmountSmall
import com.example.ui.theme.SavingsBlue
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.FinanceUiState

@Composable
fun ManageScreen(
    state: FinanceUiState,
    onSaveType: (id: String?, name: String, flow: FlowType) -> Unit,
    onDeleteType: (FinanceType) -> Unit,
    onAddCategory: (String) -> Unit,
    onUpdateCategory: (Category, String) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onSaveRecurringRule: (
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
    onToggleRecurringActive: (RecurringRule) -> Unit,
    onDeleteRecurringRule: (String) -> Unit,
    onLoadSampleData: () -> Unit,
    onClearAllData: () -> Unit,
    onRequestExportJson: () -> Unit,
    onRequestImportJson: () -> Unit,
    onRequestExportCsv: () -> Unit,
    modifier: Modifier = Modifier
) {
    var sectionIndex by rememberSaveable { mutableIntStateOf(0) } // 0=Recurring, 1=Types, 2=Categories, 3=Data
    var editingType by remember { mutableStateOf<FinanceType?>(null) }
    var showTypeDialog by remember { mutableStateOf(false) }

    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var showCategoryDialog by remember { mutableStateOf(false) }

    var editingRule by remember { mutableStateOf<RecurringRule?>(null) }
    var showRuleDialog by remember { mutableStateOf(false) }

    var showClearConfirm by remember { mutableStateOf(false) }

    val typeMap = remember(state.types) { state.types.associateBy { it.id } }
    val catMap = remember(state.categories) { state.categories.associateBy { it.id } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Section Selector Pills
        item(key = "manage_tabs") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CardSurface)
                    .border(1.dp, SubtleBorder, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Recurring", "Types", "Categories", "Data").forEachIndexed { idx, label ->
                    val selected = sectionIndex == idx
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
                            .clickable { sectionIndex = idx }
                            .testTag("manage_subtab_${label.lowercase()}")
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) AccentGold else TextSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        when (sectionIndex) {
            // 0: RECURRING RULES
            0 -> {
                item(key = "rec_header") {
                    SectionActionHeader(
                        title = "Recurring Rules (${state.recurringRules.size})",
                        subtitle = "N-month schedules auto-checked in Due This Month",
                        buttonLabel = "Add Rule",
                        tag = "manage_add_rule_btn",
                        onClick = {
                            editingRule = null
                            showRuleDialog = true
                        }
                    )
                }

                items(state.recurringRules, key = { it.id }) { rule ->
                    val type = typeMap[rule.typeId]
                    val cat = rule.categoryId?.let { catMap[it] }
                    val flowColor = TypeIconHelper.flowColor(type?.flow ?: FlowType.EXPENSE)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(CardSurface)
                            .border(1.dp, SubtleBorder, RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = rule.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (rule.isActive) TextPrimary else TextMuted
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = buildString {
                                    append(type?.name ?: "Unknown")
                                    if (cat != null) append(" • ${cat.name}")
                                    append(" • Every ${rule.intervalMonths}m")
                                    append(" from ${DateUtils.formatShortMonthYear(rule.startYear, rule.startMonth)}")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = if (rule.estimatedAmount > 0.0) {
                                    "Est. ${formatINR(rule.estimatedAmount, showDecimals = false)}"
                                } else {
                                    "Variable amount (₹0 est.)"
                                },
                                style = MonoAmountSmall,
                                color = flowColor
                            )
                        }

                        Switch(
                            checked = rule.isActive,
                            onCheckedChange = { onToggleRecurringActive(rule) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = BgDark,
                                checkedTrackColor = AccentGold
                            )
                        )
                        IconButton(onClick = {
                            editingRule = rule
                            showRuleDialog = true
                        }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit rule", tint = AccentGold, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onDeleteRecurringRule(rule.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete rule", tint = ExpenseRed, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // 1: TYPES
            1 -> {
                item(key = "types_header") {
                    SectionActionHeader(
                        title = "Classification Types (${state.types.size})",
                        subtitle = "Each Type maps automatically to its Flow",
                        buttonLabel = "Add Type",
                        tag = "manage_add_type_btn",
                        onClick = {
                            editingType = null
                            showTypeDialog = true
                        }
                    )
                }

                FlowType.entries.forEach { flow ->
                    val flowTypes = state.types.filter { it.flow == flow }
                    if (flowTypes.isNotEmpty()) {
                        item(key = "flow_hdr_${flow.name}") {
                            Text(
                                text = "${if (flow == FlowType.SAVINGS) "SAVINGS (+)" else flow.name} (${flowTypes.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = TypeIconHelper.flowColor(flow),
                                modifier = Modifier.padding(top = 6.dp, start = 2.dp)
                            )
                        }
                        items(flowTypes, key = { it.id }) { type ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(CardSurface)
                                    .border(1.dp, SubtleBorder, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(TypeIconHelper.flowBgColor(type.flow)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = TypeIconHelper.iconForType(type.name, type.flow),
                                        contentDescription = null,
                                        tint = TypeIconHelper.flowColor(type.flow),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = type.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = {
                                    editingType = type
                                    showTypeDialog = true
                                }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit type", tint = AccentGold, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteType(type) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete type", tint = ExpenseRed, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // 2: CATEGORIES (OPTIONAL SUB-ITEMS)
            2 -> {
                item(key = "cats_header") {
                    SectionActionHeader(
                        title = "Categories (${state.categories.size})",
                        subtitle = "Optional sub-items for drill-down (e.g., Ravi, Sujatha, Hanish)",
                        buttonLabel = "Add Category",
                        tag = "manage_add_category_btn",
                        onClick = {
                            editingCategory = null
                            showCategoryDialog = true
                        }
                    )
                }

                items(state.categories, key = { it.id }) { cat ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CardSurface)
                            .border(1.dp, SubtleBorder, RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = cat.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            editingCategory = cat
                            showCategoryDialog = true
                        }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit category", tint = AccentGold, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onDeleteCategory(cat.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete category", tint = ExpenseRed, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // 3: DATA TOOLS (Sample Data, Clear, Export/Import JSON, Export CSV)
            else -> {
                item(key = "data_tools") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Offline Storage & Backup Tools",
                            style = MaterialTheme.typography.titleMedium,
                            color = AccentGold
                        )
                        Text(
                            text = "100% offline local storage (schema v1 • ${state.transactions.size} transactions stored).",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )

                        Spacer(Modifier.height(4.dp))

                        DataToolCard(
                            icon = Icons.Filled.Dataset,
                            title = "Load Sample Data",
                            subtitle = "Populate multi-month INR transactions, savings (+), budgets, and EB bills to preview charts.",
                            accent = SavingsBlue,
                            tag = "manage_load_sample_btn",
                            onClick = onLoadSampleData
                        )

                        DataToolCard(
                            icon = Icons.Filled.Download,
                            title = "Export JSON Backup",
                            subtitle = "Save a complete validated backup (accounts, types, categories, rules, transactions).",
                            accent = AccentGold,
                            tag = "manage_export_json_btn",
                            onClick = onRequestExportJson
                        )

                        DataToolCard(
                            icon = Icons.Filled.Upload,
                            title = "Import JSON Backup",
                            subtitle = "Restore from a previous pf_tracker_v1 JSON backup with schema validation.",
                            accent = IncomeGreen,
                            tag = "manage_import_json_btn",
                            onClick = onRequestImportJson
                        )

                        DataToolCard(
                            icon = Icons.Filled.TableChart,
                            title = "Export CSV (Google Sheets)",
                            subtitle = "Download all transactions as a clean CSV spreadsheet.",
                            accent = AccentGold,
                            tag = "manage_export_csv_btn",
                            onClick = onRequestExportCsv
                        )

                        DataToolCard(
                            icon = Icons.Filled.DeleteForever,
                            title = "Clear All Data",
                            subtitle = "Wipe all transactions and reset to clean starter defaults (0 transactions).",
                            accent = ExpenseRed,
                            tag = "manage_clear_all_btn",
                            onClick = { showClearConfirm = true }
                        )
                    }
                }
            }
        }
    }

    if (showTypeDialog) {
        TypeEditDialog(
            editing = editingType,
            onConfirm = { id, name, flow ->
                onSaveType(id, name, flow)
                showTypeDialog = false
            },
            onDismiss = { showTypeDialog = false }
        )
    }

    if (showCategoryDialog) {
        CategoryEditDialog(
            editing = editingCategory,
            onConfirm = { editing, name ->
                if (editing == null) onAddCategory(name) else onUpdateCategory(editing, name)
                showCategoryDialog = false
            },
            onDismiss = { showCategoryDialog = false }
        )
    }

    if (showRuleDialog) {
        RecurringRuleEditDialog(
            editing = editingRule,
            types = state.types,
            categories = state.categories,
            onConfirm = { id, name, typeId, catId, est, interval, yr, mo, active ->
                onSaveRecurringRule(id, name, typeId, catId, est, interval, yr, mo, active)
                showRuleDialog = false
            },
            onDismiss = { showRuleDialog = false }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = BgElevated,
            title = { Text("Clear All Data?", color = ExpenseRed) },
            text = {
                Text(
                    "This deletes all transactions and resets accounts, types, categories, and recurring rules to clean starter defaults.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAllData()
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed, contentColor = TextPrimary)
                ) {
                    Text("Reset All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun SectionActionHeader(
    title: String,
    subtitle: String,
    buttonLabel: String,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted)
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(AccentGoldContainer)
                .border(1.dp, AccentGold, RoundedCornerShape(10.dp))
                .clickable(onClick = onClick)
                .testTag(tag)
                .padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, tint = AccentGold, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text(buttonLabel, style = MaterialTheme.typography.labelMedium, color = AccentGold)
        }
    }
}

@Composable
private fun DataToolCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (accent == ExpenseRed) ExpenseRedBg.copy(alpha = 0.45f) else CardSurface)
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(BgElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = accent)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}
