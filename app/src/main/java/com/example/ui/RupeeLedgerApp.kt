package com.example.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.DateUtils
import com.example.model.AppTab
import com.example.model.ViewMode
import com.example.ui.components.DisplayOptionsModal
import com.example.ui.components.TransactionModal
import com.example.ui.screens.AccountsScreen
import com.example.ui.screens.AnalysisScreen
import com.example.ui.screens.BudgetsScreen
import com.example.ui.screens.ManageScreen
import com.example.ui.screens.RecordsScreen
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGoldContainer
import com.example.ui.theme.BgDark
import com.example.ui.theme.BgElevated
import com.example.ui.theme.CardSurface
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.FinanceViewModel

@Composable
fun RupeeLedgerApp(
    viewModel: FinanceViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    // Snackbar messages collector
    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Back press on secondary tabs returns to Records tab
    BackHandler(enabled = state.selectedTab != AppTab.RECORDS) {
        viewModel.selectTab(AppTab.RECORDS)
    }

    // Zero-permission SAF Export JSON Launcher
    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(viewModel.buildExportJson().toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                viewModel.notifyMessage("JSON backup exported successfully")
            }.onFailure { err ->
                viewModel.notifyMessage("Export failed: ${err.message ?: "Unable to write file"}")
            }
        }
    }

    // Zero-permission SAF Import JSON Launcher
    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Could not read file")
            }.onSuccess { raw ->
                viewModel.importJsonBackup(raw)
            }.onFailure { err ->
                viewModel.notifyMessage("Read failed: ${err.message ?: "Unable to open file"}")
            }
        }
    }

    // Zero-permission SAF Export CSV Launcher
    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(viewModel.buildExportCsv().toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                viewModel.notifyMessage("CSV exported for Google Sheets")
            }.onFailure { err ->
                viewModel.notifyMessage("CSV export failed: ${err.message ?: "Unable to write file"}")
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
    ) {
        val useNavRail = maxWidth >= 780.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavRail) {
                NavigationRail(
                    containerColor = BgElevated,
                    contentColor = AccentGold,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Spacer(Modifier.size(16.dp))
                    AppTab.entries.forEach { tab ->
                        val selected = state.selectedTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { viewModel.selectTab(tab) },
                            icon = {
                                Icon(
                                    imageVector = tabIcon(tab, selected),
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = AccentGold,
                                selectedTextColor = AccentGold,
                                unselectedIconColor = TextMuted,
                                unselectedTextColor = TextMuted,
                                indicatorColor = AccentGoldContainer
                            ),
                            modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }

            Scaffold(
                containerColor = BgDark,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    PersistentPeriodTopBar(
                        periodLabel = state.periodRange.label,
                        viewMode = state.settings.viewMode,
                        hasCustomDisplayOptions = state.settings.viewMode != ViewMode.MONTHLY || !state.settings.carryOverEnabled,
                        onPrev = { viewModel.shiftPeriod(-1) },
                        onNext = { viewModel.shiftPeriod(1) },
                        onTapPeriod = { viewModel.jumpToToday() },
                        onOpenDisplayOptions = { viewModel.openDisplayOptions() }
                    )
                },
                bottomBar = {
                    if (!useNavRail) {
                        Column {
                            HorizontalDivider(color = SubtleBorder)
                            NavigationBar(
                                containerColor = BgElevated,
                                windowInsets = WindowInsets.navigationBars,
                                tonalElevation = 0.dp
                            ) {
                                AppTab.entries.forEach { tab ->
                                    val selected = state.selectedTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(tab) },
                                        icon = {
                                            Icon(
                                                imageVector = tabIcon(tab, selected),
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tab.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = AccentGold,
                                            selectedTextColor = AccentGold,
                                            unselectedIconColor = TextMuted,
                                            unselectedTextColor = TextMuted,
                                            indicatorColor = AccentGoldContainer
                                        ),
                                        modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                },
                floatingActionButton = {
                    FloatingActionButton(
                        onClick = { viewModel.openNewTransactionModal() },
                        containerColor = AccentGold,
                        contentColor = BgDark,
                        shape = CircleShape,
                        modifier = Modifier.testTag("fab_add_transaction")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Add transaction",
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp)

                    when (state.selectedTab) {
                        AppTab.RECORDS -> RecordsScreen(
                            state = state,
                            onUpdateFilter = viewModel::updateFilter,
                            onClearFilters = viewModel::clearFilters,
                            onLogRecurringNow = viewModel::openLogRecurringNow,
                            onEditTransaction = viewModel::openEditTransactionModal,
                            onAddTransaction = { viewModel.openNewTransactionModal() },
                            onLoadSampleData = viewModel::loadSampleData,
                            modifier = contentModifier
                        )

                        AppTab.ANALYSIS -> AnalysisScreen(
                            state = state,
                            onSelectSubTab = viewModel::setAnalysisSubTab,
                            onSelectDrillDownType = viewModel::setDrillDownType,
                            onShiftYearlyYear = viewModel::shiftYearlyDashboardYear,
                            modifier = contentModifier
                        )

                        AppTab.BUDGETS -> BudgetsScreen(
                            state = state,
                            onUpdateBudget = viewModel::updateTypeBudget,
                            modifier = contentModifier
                        )

                        AppTab.ACCOUNTS -> AccountsScreen(
                            state = state,
                            onUpdateOpeningBalance = viewModel::updateAccountOpeningBalance,
                            onAddAccount = { name, opening, isSavings ->
                                viewModel.saveAccount(null, name, opening, isSavings)
                            },
                            onDeleteAccount = viewModel::deleteAccount,
                            modifier = contentModifier
                        )

                        AppTab.MANAGE -> ManageScreen(
                            state = state,
                            onSaveType = { id, name, flow -> viewModel.saveType(id, name, flow) },
                            onDeleteType = viewModel::deleteType,
                            onAddCategory = { name -> viewModel.addCategory(name) },
                            onUpdateCategory = viewModel::updateCategory,
                            onDeleteCategory = viewModel::deleteCategory,
                            onSaveRecurringRule = viewModel::saveRecurringRule,
                            onToggleRecurringActive = viewModel::toggleRecurringRuleActive,
                            onDeleteRecurringRule = viewModel::deleteRecurringRule,
                            onLoadSampleData = viewModel::loadSampleData,
                            onClearAllData = viewModel::clearAllData,
                            onRequestExportJson = {
                                exportJsonLauncher.launch("rupeeledger_backup_${DateUtils.todayDateString()}.json")
                            },
                            onRequestImportJson = {
                                importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            onRequestExportCsv = {
                                exportCsvLauncher.launch("rupeeledger_transactions_${DateUtils.todayDateString()}.csv")
                            },
                            modifier = contentModifier
                        )
                    }
                }
            }
        }
    }

    // Fast Add / Edit Transaction Modal
    val activeDraft = state.activeTransactionDraft
    if (activeDraft != null) {
        TransactionModal(
            draft = activeDraft,
            accounts = state.accounts,
            types = state.types,
            categories = state.categories,
            onAddInlineCategory = { name, cb -> viewModel.addCategory(name, cb) },
            onSave = viewModel::saveTransaction,
            onDelete = viewModel::deleteTransaction,
            onDismiss = viewModel::dismissTransactionModal
        )
    }

    // Display Options Modal
    if (state.showDisplayOptions) {
        DisplayOptionsModal(
            settings = state.settings,
            periodRange = state.periodRange,
            onSelectViewMode = viewModel::updateViewMode,
            onToggleCarryOver = viewModel::updateCarryOver,
            onToggleShowTotals = viewModel::updateShowTotals,
            onDismiss = viewModel::dismissDisplayOptions
        )
    }
}

@Composable
private fun PersistentPeriodTopBar(
    periodLabel: String,
    viewMode: ViewMode,
    hasCustomDisplayOptions: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onTapPeriod: () -> Unit,
    onOpenDisplayOptions: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(BgElevated)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left Spacer / View Mode Badge
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(CardSurface)
                    .border(1.dp, SubtleBorder, RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenDisplayOptions)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = viewMode.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = AccentGold
                )
            }

            // Center < Month Year > Navigator
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                IconButton(
                    onClick = onPrev,
                    modifier = Modifier.testTag("top_bar_prev_period")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous period",
                        tint = AccentGold
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onTapPeriod)
                        .testTag("top_bar_period_label")
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = periodLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onNext,
                    modifier = Modifier.testTag("top_bar_next_period")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next period",
                        tint = AccentGold
                    )
                }
            }

            // Right Filter / Display Options Icon
            Box(contentAlignment = Alignment.TopEnd) {
                IconButton(
                    onClick = onOpenDisplayOptions,
                    modifier = Modifier.testTag("top_bar_display_options")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = "Display options",
                        tint = AccentGold
                    )
                }
                if (hasCustomDisplayOptions) {
                    Box(
                        modifier = Modifier
                            .padding(top = 10.dp, end = 10.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(AccentGold)
                    )
                }
            }
        }
        HorizontalDivider(color = SubtleBorder)
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean): ImageVector = when (tab) {
    AppTab.RECORDS -> if (selected) Icons.Filled.ReceiptLong else Icons.Outlined.ReceiptLong
    AppTab.ANALYSIS -> if (selected) Icons.Filled.PieChart else Icons.Outlined.PieChart
    AppTab.BUDGETS -> if (selected) Icons.Filled.TrackChanges else Icons.Outlined.TrackChanges
    AppTab.ACCOUNTS -> if (selected) Icons.Filled.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet
    AppTab.MANAGE -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
}
