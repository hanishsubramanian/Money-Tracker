package com.example

import com.example.engine.BackupSerializer
import com.example.engine.DateUtils
import com.example.engine.FinanceEngine
import com.example.engine.Formatters
import com.example.engine.SeedData
import com.example.model.Account
import com.example.model.BackupSnapshot
import com.example.model.FlowType
import com.example.model.Transaction
import com.example.model.ViewMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FinanceEngineTest {

    @Test
    fun testFormatINRIndianGrouping() {
        assertEquals("₹0.00", Formatters.formatINR(0.0))
        assertEquals("₹78,591.00", Formatters.formatINR(78591.0))
        assertEquals("₹12,34,567.50", Formatters.formatINR(1234567.5))
        assertEquals("-₹4,500.00", Formatters.formatINR(-4500.0))
        assertEquals("+₹3,000.00", Formatters.formatINR(3000.0, showPlus = true))
        assertEquals(0.0, Formatters.safeDiv(100.0, 0.0), 0.001)
    }

    @Test
    fun testStrictAccountingSavingsCarryOverAndTransfers() {
        val accounts = listOf(
            Account(SeedData.ACC_CARD, "Card", 10000.0, false, 0),
            Account(SeedData.ACC_CASH, "Cash", 2000.0, false, 1),
            Account(SeedData.ACC_SAVINGS, "Savings", 50000.0, true, 2)
        )
        val types = SeedData.defaultTypes()
        val categories = SeedData.defaultCategories()
        val rules = SeedData.defaultRecurringRules()

        val transactions = listOf(
            // Prior month (Nov 2026)
            Transaction("t1", "2026-11-01", 60000.0, FlowType.INCOME, SeedData.TYPE_SALARY, null, SeedData.ACC_CARD, null),
            Transaction("t2", "2026-11-05", 10000.0, FlowType.EXPENSE, SeedData.TYPE_RENT, null, SeedData.ACC_CARD, null),
            Transaction("t3", "2026-11-10", 5000.0, FlowType.SAVINGS, SeedData.TYPE_POST_OFFICE, null, SeedData.ACC_CARD, SeedData.ACC_SAVINGS),
            // Transfer Savings -> Card in Nov (+2000 to spendable)
            Transaction("t4", "2026-11-15", 2000.0, FlowType.TRANSFER, SeedData.TYPE_TRANSFER, null, SeedData.ACC_SAVINGS, SeedData.ACC_CARD),

            // Current month (Dec 2026)
            Transaction("t5", "2026-12-01", 70000.0, FlowType.INCOME, SeedData.TYPE_SALARY, null, SeedData.ACC_CARD, null),
            Transaction("t6", "2026-12-02", 9000.0, FlowType.EXPENSE, SeedData.TYPE_RENT, null, SeedData.ACC_CARD, null),
            Transaction("t7", "2026-12-03", 3000.0, FlowType.SAVINGS, SeedData.TYPE_POST_OFFICE, null, SeedData.ACC_CARD, SeedData.ACC_SAVINGS),
            // Transfer Card -> Savings in Dec (-4000 from spendable)
            Transaction("t8", "2026-12-04", 4000.0, FlowType.TRANSFER, SeedData.TYPE_TRANSFER, null, SeedData.ACC_CARD, SeedData.ACC_SAVINGS)
        )

        val decRange = DateUtils.getPeriodRange(2026, 12, 1, ViewMode.MONTHLY)
        val dueDec = FinanceEngine.computeRecurringDueForMonth(rules, transactions, types, categories, 2026, 12)
        val summaryOn = FinanceEngine.computePeriodSummary(accounts, transactions, decRange, carryOverEnabled = true, dueDec)
        val summaryOff = FinanceEngine.computePeriodSummary(accounts, transactions, decRange, carryOverEnabled = false, dueDec)

        // Prior non-savings opening = 10000 + 2000 = 12000
        // CarryOverIn = 12000 + 60000 - 10000 - 5000 + 2000 = 59000
        assertEquals(59000.0, summaryOn.carryOverIn, 0.01)
        assertEquals(0.0, summaryOff.carryOverIn, 0.01)

        // Period Income = 70000, Expense = 9000 (Savings NEVER in Expense!), Savings = +3000
        assertEquals(70000.0, summaryOn.periodIncome, 0.01)
        assertEquals(9000.0, summaryOn.periodExpense, 0.01)
        assertEquals(3000.0, summaryOn.periodSavings, 0.01)

        // Spendable = 59000 + 70000 - 9000 - 3000 - 4000 = 113000
        assertEquals(113000.0, summaryOn.spendableBalance, 0.01)

        // Account balances:
        // Card = 10000 + 60000 - 10000 - 5000 + 2000 + 70000 - 9000 - 3000 - 4000 = 111000
        // Cash = 2000
        // Savings = 50000 + 5000 - 2000 + 3000 + 4000 = 60000
        val accMap = FinanceEngine.computeAccountSummaries(accounts, transactions).associateBy { it.account.id }
        assertEquals(111000.0, accMap[SeedData.ACC_CARD]!!.currentBalance, 0.01)
        assertEquals(2000.0, accMap[SeedData.ACC_CASH]!!.currentBalance, 0.01)
        assertEquals(60000.0, accMap[SeedData.ACC_SAVINGS]!!.currentBalance, 0.01)

        // Recurring due in Dec 2026:
        // House Rent (Paid 9000), Post Office (Paid 3000), Electricity Ravi (Pending 0), Electricity Sujatha (Pending 0)
        // LIC (starts 2027-01 -> not due), Electricity Hanish (starts 2027-01 -> not due)
        assertEquals(4, dueDec.size)
        assertTrue(dueDec.first { it.rule.id == "rec_house_rent" }.isPaid)
        assertTrue(dueDec.first { it.rule.id == "rec_post_office" }.isPaid)
        assertFalse(dueDec.first { it.rule.id == "rec_elec_ravi" }.isPaid)
        assertFalse(dueDec.first { it.rule.id == "rec_elec_sujatha" }.isPaid)

        // Recurring due in Jan 2027:
        // House Rent (every 1m), Post Office (every 1m), LIC (starts 2027-01 every 3m), Electricity Hanish (starts 2027-01 every 2m)
        val dueJan2027 = FinanceEngine.computeRecurringDueForMonth(rules, transactions, types, categories, 2027, 1)
        assertEquals(4, dueJan2027.size)
        assertTrue(dueJan2027.any { it.rule.id == "rec_lic_premium" })
        assertTrue(dueJan2027.any { it.rule.id == "rec_elec_hanish" })
        assertFalse(dueJan2027.any { it.rule.id == "rec_elec_ravi" })
    }

    @Test
    fun testJsonBackupRoundTripAndValidation() {
        val snapshot = BackupSnapshot(
            accounts = SeedData.defaultAccounts(),
            types = SeedData.defaultTypes(),
            categories = SeedData.defaultCategories(),
            recurringRules = SeedData.defaultRecurringRules(),
            transactions = SeedData.generateSampleTransactions(2026, 12),
            settings = SeedData.defaultSettings()
        )
        val json = BackupSerializer.toJson(snapshot)
        val restored = BackupSerializer.fromJson(json).getOrThrow()
        assertEquals(snapshot.accounts.size, restored.accounts.size)
        assertEquals(snapshot.types.size, restored.types.size)
        assertEquals(snapshot.transactions.size, restored.transactions.size)

        // Corrupted JSON should cleanly fail
        assertTrue(BackupSerializer.fromJson("{\"schemaVersion\": 99}").isFailure)
    }
}
