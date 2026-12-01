package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.Account
import com.example.model.Category
import com.example.model.DisplaySettings
import com.example.model.FinanceType
import com.example.model.FlowType
import com.example.model.RecurringRule
import com.example.model.Transaction
import com.example.model.ViewMode

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey val id: String,
    val name: String,
    val openingBalance: Double,
    val isSavingsAccount: Boolean,
    val sortOrder: Int
)

@Entity(tableName = "finance_types")
data class FinanceTypeEntity(
    @PrimaryKey val id: String,
    val name: String,
    val flow: String,
    val monthlyBudget: Double,
    val sortOrder: Int
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val sortOrder: Int
)

@Entity(tableName = "recurring_rules")
data class RecurringRuleEntity(
    @PrimaryKey val id: String,
    val name: String,
    val typeId: String,
    val categoryId: String?,
    val estimatedAmount: Double,
    val intervalMonths: Int,
    val startYear: Int,
    val startMonth: Int,
    val isActive: Boolean
)

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String,
    val date: String,
    val amount: Double,
    val flow: String,
    val typeId: String,
    val categoryId: String?,
    val fromAccountId: String,
    val toAccountId: String?,
    val notes: String,
    val createdAt: Long
)

@Entity(tableName = "display_settings")
data class DisplaySettingsEntity(
    @PrimaryKey val id: Int = 1,
    val schemaVersion: Int = 1,
    val viewMode: String = ViewMode.MONTHLY.name,
    val carryOverEnabled: Boolean = true,
    val showTotals: Boolean = true
)

// Domain <-> Entity mappers
fun AccountEntity.toDomain() = Account(id, name, openingBalance, isSavingsAccount, sortOrder)
fun Account.toEntity() = AccountEntity(id, name, openingBalance, isSavingsAccount, sortOrder)

fun FinanceTypeEntity.toDomain() = FinanceType(
    id = id,
    name = name,
    flow = FlowType.fromStringOrNull(flow) ?: FlowType.EXPENSE,
    monthlyBudget = monthlyBudget,
    sortOrder = sortOrder
)
fun FinanceType.toEntity() = FinanceTypeEntity(id, name, flow.name, monthlyBudget, sortOrder)

fun CategoryEntity.toDomain() = Category(id, name, sortOrder)
fun Category.toEntity() = CategoryEntity(id, name, sortOrder)

fun RecurringRuleEntity.toDomain() = RecurringRule(
    id, name, typeId, categoryId, estimatedAmount, intervalMonths, startYear, startMonth, isActive
)
fun RecurringRule.toEntity() = RecurringRuleEntity(
    id, name, typeId, categoryId, estimatedAmount, intervalMonths, startYear, startMonth, isActive
)

fun TransactionEntity.toDomain() = Transaction(
    id = id,
    date = date,
    amount = amount,
    flow = FlowType.fromStringOrNull(flow) ?: FlowType.EXPENSE,
    typeId = typeId,
    categoryId = categoryId,
    fromAccountId = fromAccountId,
    toAccountId = toAccountId,
    notes = notes,
    createdAt = createdAt
)
fun Transaction.toEntity() = TransactionEntity(
    id, date, amount, flow.name, typeId, categoryId, fromAccountId, toAccountId, notes, createdAt
)

fun DisplaySettingsEntity.toDomain() = DisplaySettings(
    schemaVersion = schemaVersion,
    viewMode = ViewMode.fromStringOrDefault(viewMode),
    carryOverEnabled = carryOverEnabled,
    showTotals = showTotals
)
fun DisplaySettings.toEntity() = DisplaySettingsEntity(
    id = 1,
    schemaVersion = schemaVersion,
    viewMode = viewMode.name,
    carryOverEnabled = carryOverEnabled,
    showTotals = showTotals
)
