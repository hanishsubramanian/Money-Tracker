package com.example.engine

import com.example.model.Account
import com.example.model.Category
import com.example.model.DisplaySettings
import com.example.model.FinanceType
import com.example.model.FlowType
import com.example.model.RecurringRule
import com.example.model.Transaction
import com.example.model.ViewMode

object SeedData {

    const val ACC_CARD = "acc_card"
    const val ACC_CASH = "acc_cash"
    const val ACC_GPAY = "acc_gpay_reward"
    const val ACC_SAVINGS = "acc_savings"

    const val TYPE_RENT = "type_exp_rent"
    const val TYPE_ELECTRICITY = "type_exp_electricity"
    const val TYPE_GROCERIES = "type_exp_groceries"
    const val TYPE_HOTEL_FOOD = "type_exp_hotel_food"
    const val TYPE_BAKERY = "type_exp_bakery"
    const val TYPE_HOSPITAL = "type_exp_hospital"
    const val TYPE_TRANSPORTATION = "type_exp_transportation"
    const val TYPE_AMAZON = "type_exp_amazon"
    const val TYPE_SHOPPING = "type_exp_shopping"
    const val TYPE_BILLS = "type_exp_bills"
    const val TYPE_BABY = "type_exp_baby"
    const val TYPE_BEAUTY = "type_exp_beauty"
    const val TYPE_CAR = "type_exp_car"
    const val TYPE_CINEMA = "type_exp_cinema"
    const val TYPE_CLOTHING = "type_exp_clothing"
    const val TYPE_EDUCATION = "type_exp_education"
    const val TYPE_ELECTRONICS = "type_exp_electronics"
    const val TYPE_ENTERTAINMENT = "type_exp_entertainment"

    const val TYPE_LIC = "type_sav_lic"
    const val TYPE_POST_OFFICE = "type_sav_post_office"
    const val TYPE_GENERAL_SAVINGS = "type_sav_general"

    const val TYPE_SALARY = "type_inc_salary"
    const val TYPE_AWARDS = "type_inc_awards"
    const val TYPE_COUPONS = "type_inc_coupons"
    const val TYPE_GRANTS = "type_inc_grants"
    const val TYPE_LOTTERY = "type_inc_lottery"
    const val TYPE_REFUNDS = "type_inc_refunds"
    const val TYPE_RENTAL = "type_inc_rental"
    const val TYPE_REWARD = "type_inc_reward"
    const val TYPE_SALE = "type_inc_sale"

    const val TYPE_TRANSFER = "type_trf_account"

    const val CAT_RAVI = "cat_ravi"
    const val CAT_SUJATHA = "cat_sujatha"
    const val CAT_HANISH = "cat_hanish"

    fun defaultAccounts(): List<Account> = listOf(
        Account(id = ACC_CARD, name = "Card", openingBalance = 0.0, isSavingsAccount = false, sortOrder = 0),
        Account(id = ACC_CASH, name = "Cash", openingBalance = 0.0, isSavingsAccount = false, sortOrder = 1),
        Account(id = ACC_GPAY, name = "Gpay Reward", openingBalance = 0.0, isSavingsAccount = false, sortOrder = 2),
        Account(id = ACC_SAVINGS, name = "Savings", openingBalance = 0.0, isSavingsAccount = true, sortOrder = 3)
    )

    fun defaultTypes(): List<FinanceType> = listOf(
        // EXPENSE (18)
        FinanceType(TYPE_RENT, "Rent", FlowType.EXPENSE, 0.0, 0),
        FinanceType(TYPE_ELECTRICITY, "Electricity", FlowType.EXPENSE, 0.0, 1),
        FinanceType(TYPE_GROCERIES, "Groceries", FlowType.EXPENSE, 0.0, 2),
        FinanceType(TYPE_HOTEL_FOOD, "Hotel Food", FlowType.EXPENSE, 0.0, 3),
        FinanceType(TYPE_BAKERY, "Bakery", FlowType.EXPENSE, 0.0, 4),
        FinanceType(TYPE_HOSPITAL, "Hospital", FlowType.EXPENSE, 0.0, 5),
        FinanceType(TYPE_TRANSPORTATION, "Transportation", FlowType.EXPENSE, 0.0, 6),
        FinanceType(TYPE_AMAZON, "Amazon", FlowType.EXPENSE, 0.0, 7),
        FinanceType(TYPE_SHOPPING, "Shopping", FlowType.EXPENSE, 0.0, 8),
        FinanceType(TYPE_BILLS, "Bills", FlowType.EXPENSE, 0.0, 9),
        FinanceType(TYPE_BABY, "Baby", FlowType.EXPENSE, 0.0, 10),
        FinanceType(TYPE_BEAUTY, "Beauty", FlowType.EXPENSE, 0.0, 11),
        FinanceType(TYPE_CAR, "Car", FlowType.EXPENSE, 0.0, 12),
        FinanceType(TYPE_CINEMA, "Cinema", FlowType.EXPENSE, 0.0, 13),
        FinanceType(TYPE_CLOTHING, "Clothing", FlowType.EXPENSE, 0.0, 14),
        FinanceType(TYPE_EDUCATION, "Education", FlowType.EXPENSE, 0.0, 15),
        FinanceType(TYPE_ELECTRONICS, "Electronics", FlowType.EXPENSE, 0.0, 16),
        FinanceType(TYPE_ENTERTAINMENT, "Entertainment", FlowType.EXPENSE, 0.0, 17),

        // SAVINGS (3)
        FinanceType(TYPE_LIC, "LIC", FlowType.SAVINGS, 0.0, 18),
        FinanceType(TYPE_POST_OFFICE, "Post Office", FlowType.SAVINGS, 0.0, 19),
        FinanceType(TYPE_GENERAL_SAVINGS, "General Savings", FlowType.SAVINGS, 0.0, 20),

        // INCOME (9)
        FinanceType(TYPE_SALARY, "Salary", FlowType.INCOME, 0.0, 21),
        FinanceType(TYPE_AWARDS, "Awards", FlowType.INCOME, 0.0, 22),
        FinanceType(TYPE_COUPONS, "Coupons", FlowType.INCOME, 0.0, 23),
        FinanceType(TYPE_GRANTS, "Grants", FlowType.INCOME, 0.0, 24),
        FinanceType(TYPE_LOTTERY, "Lottery", FlowType.INCOME, 0.0, 25),
        FinanceType(TYPE_REFUNDS, "Refunds", FlowType.INCOME, 0.0, 26),
        FinanceType(TYPE_RENTAL, "Rental", FlowType.INCOME, 0.0, 27),
        FinanceType(TYPE_REWARD, "Reward", FlowType.INCOME, 0.0, 28),
        FinanceType(TYPE_SALE, "Sale", FlowType.INCOME, 0.0, 29),

        // TRANSFER (1)
        FinanceType(TYPE_TRANSFER, "Account Transfer", FlowType.TRANSFER, 0.0, 30)
    )

    fun defaultCategories(): List<Category> = listOf(
        Category(CAT_RAVI, "Ravi", 0),
        Category(CAT_SUJATHA, "Sujatha", 1),
        Category(CAT_HANISH, "Hanish", 2)
    )

    fun defaultRecurringRules(): List<RecurringRule> = listOf(
        RecurringRule(
            id = "rec_house_rent",
            name = "House Rent",
            typeId = TYPE_RENT,
            categoryId = null,
            estimatedAmount = 9000.0,
            intervalMonths = 1,
            startYear = 2026,
            startMonth = 12,
            isActive = true
        ),
        RecurringRule(
            id = "rec_post_office",
            name = "Post Office Scheme",
            typeId = TYPE_POST_OFFICE,
            categoryId = null,
            estimatedAmount = 3000.0,
            intervalMonths = 1,
            startYear = 2026,
            startMonth = 12,
            isActive = true
        ),
        RecurringRule(
            id = "rec_lic_premium",
            name = "LIC Premium",
            typeId = TYPE_LIC,
            categoryId = null,
            estimatedAmount = 0.0,
            intervalMonths = 3,
            startYear = 2027,
            startMonth = 1,
            isActive = true
        ),
        RecurringRule(
            id = "rec_elec_ravi",
            name = "Electricity - Ravi",
            typeId = TYPE_ELECTRICITY,
            categoryId = CAT_RAVI,
            estimatedAmount = 0.0,
            intervalMonths = 2,
            startYear = 2026,
            startMonth = 12,
            isActive = true
        ),
        RecurringRule(
            id = "rec_elec_sujatha",
            name = "Electricity - Sujatha",
            typeId = TYPE_ELECTRICITY,
            categoryId = CAT_SUJATHA,
            estimatedAmount = 0.0,
            intervalMonths = 2,
            startYear = 2026,
            startMonth = 12,
            isActive = true
        ),
        RecurringRule(
            id = "rec_elec_hanish",
            name = "Electricity - Hanish",
            typeId = TYPE_ELECTRICITY,
            categoryId = CAT_HANISH,
            estimatedAmount = 0.0,
            intervalMonths = 2,
            startYear = 2027,
            startMonth = 1,
            isActive = true
        )
    )

    fun defaultSettings(): DisplaySettings = DisplaySettings(
        schemaVersion = 1,
        viewMode = ViewMode.MONTHLY,
        carryOverEnabled = true,
        showTotals = true
    )

    /**
     * Generates realistic INR sample dataset across 2026 so charts, yearly dashboard,
     * carry over, budgets, savings (+), transfers, and recurring due checks can be tested in 1 tap.
     */
    fun generateSampleAccounts(): List<Account> = listOf(
        Account(ACC_CARD, "Card", 28500.0, false, 0),
        Account(ACC_CASH, "Cash", 6200.0, false, 1),
        Account(ACC_GPAY, "Gpay Reward", 450.0, false, 2),
        Account(ACC_SAVINGS, "Savings", 145000.0, true, 3)
    )

    fun generateSampleBudgets(baseTypes: List<FinanceType>): List<FinanceType> {
        val sampleBudgets = mapOf(
            TYPE_RENT to 9500.0,
            TYPE_ELECTRICITY to 4500.0,
            TYPE_GROCERIES to 8000.0,
            TYPE_HOTEL_FOOD to 3500.0,
            TYPE_BAKERY to 1200.0,
            TYPE_TRANSPORTATION to 3000.0,
            TYPE_AMAZON to 4000.0,
            TYPE_SHOPPING to 3000.0,
            TYPE_BILLS to 2500.0
        )
        return baseTypes.map { type ->
            val budget = sampleBudgets[type.id] ?: type.monthlyBudget
            type.copy(monthlyBudget = budget)
        }
    }

    fun generateSampleTransactions(anchorYear: Int = 2026, anchorMonth: Int = 12): List<Transaction> {
        val list = mutableListOf<Transaction>()
        var idx = 1
        fun addTx(
            year: Int,
            month: Int,
            day: Int,
            amount: Double,
            flow: FlowType,
            typeId: String,
            categoryId: String? = null,
            fromAccountId: String = ACC_CARD,
            toAccountId: String? = null,
            notes: String = ""
        ) {
            list += Transaction(
                id = "sample_tx_${idx++}",
                date = DateUtils.formatDateString(year, month, day),
                amount = amount,
                flow = flow,
                typeId = typeId,
                categoryId = categoryId,
                fromAccountId = fromAccountId,
                toAccountId = toAccountId,
                notes = notes,
                createdAt = System.currentTimeMillis() - (idx * 60_000L)
            )
        }

        // Populate months from Jan up to anchorMonth of anchorYear
        val maxMonth = anchorMonth.coerceIn(1, 12)
        for (m in 1..maxMonth) {
            val isCurrentMonth = (m == maxMonth)
            // Salary on 1st
            addTx(anchorYear, m, 1, 68500.0, FlowType.INCOME, TYPE_SALARY, null, ACC_CARD, null, "Monthly salary credit")

            // Small GPay reward some months
            if (m % 2 == 0) {
                addTx(anchorYear, m, 6, 180.0 + (m * 15), FlowType.INCOME, TYPE_REWARD, null, ACC_GPAY, null, "Cashback scratch card")
            }

            // House Rent: paid in prior months, leave pending in current month so "Due This Month" shows Pending + Paid mix!
            if (!isCurrentMonth) {
                addTx(anchorYear, m, 3, 9000.0, FlowType.EXPENSE, TYPE_RENT, null, ACC_CARD, null, "Monthly house rent")
            }

            // Post Office Savings: paid every month including current month to showcase Paid badge + Savings (+)
            addTx(anchorYear, m, 5, 3000.0, FlowType.SAVINGS, TYPE_POST_OFFICE, null, ACC_CARD, ACC_SAVINGS, "Post Office RD installment")

            // Quarterly LIC premium
            if (m in listOf(1, 4, 7, 10)) {
                addTx(anchorYear, m, 10, 7500.0, FlowType.SAVINGS, TYPE_LIC, null, ACC_CARD, ACC_SAVINGS, "Quarterly LIC Jeevan policy")
            }

            // General Savings top-up
            addTx(anchorYear, m, 15, 5000.0 + if (m % 3 == 0) 2000.0 else 0.0, FlowType.SAVINGS, TYPE_GENERAL_SAVINGS, null, ACC_CARD, ACC_SAVINGS, "Emergency fund transfer")

            // Electricity bills (bi-monthly)
            if (m % 2 == 0) {
                addTx(anchorYear, m, 8, 1650.0 + (m * 35), FlowType.EXPENSE, TYPE_ELECTRICITY, CAT_RAVI, ACC_CARD, null, "EB bill - Ravi meter")
                if (!isCurrentMonth) {
                    // Leave Sujatha pending in current month so user can test 1-tap "Log Now"!
                    addTx(anchorYear, m, 9, 1420.0 + (m * 20), FlowType.EXPENSE, TYPE_ELECTRICITY, CAT_SUJATHA, ACC_CARD, null, "EB bill - Sujatha meter")
                }
            } else {
                addTx(anchorYear, m, 9, 1280.0 + (m * 25), FlowType.EXPENSE, TYPE_ELECTRICITY, CAT_HANISH, ACC_CARD, null, "EB bill - Hanish meter")
            }

            // Groceries & daily spends
            addTx(anchorYear, m, 4, 4250.0 + ((m * 310) % 1400), FlowType.EXPENSE, TYPE_GROCERIES, null, ACC_CARD, null, "Supermarket monthly stock")
            addTx(anchorYear, m, 14, 2480.0 + ((m * 170) % 900), FlowType.EXPENSE, TYPE_GROCERIES, null, ACC_CASH, null, "Fresh vegetables & fruits")
            addTx(anchorYear, m, 11, 1850.0 + ((m * 220) % 1600), FlowType.EXPENSE, TYPE_HOTEL_FOOD, CAT_HANISH, ACC_CARD, null, "Family dinner outing")
            addTx(anchorYear, m, 16, 460.0 + ((m * 90) % 500), FlowType.EXPENSE, TYPE_BAKERY, null, ACC_CASH, null, "Evening snacks & cake")
            addTx(anchorYear, m, 12, 2100.0 + ((m * 150) % 900), FlowType.EXPENSE, TYPE_TRANSPORTATION, null, ACC_CARD, null, "Fuel & metro recharge")
            addTx(anchorYear, m, 18, 1950.0, FlowType.EXPENSE, TYPE_BILLS, null, ACC_CARD, null, "Broadband & mobile postpaid")

            if (m % 2 == 1 || isCurrentMonth) {
                addTx(anchorYear, m, 19, 3299.0 + if (isCurrentMonth) 1200.0 else 0.0, FlowType.EXPENSE, TYPE_AMAZON, CAT_RAVI, ACC_CARD, null, "Home essentials order")
            }
            if (m % 3 == 0) {
                addTx(anchorYear, m, 20, 2650.0, FlowType.EXPENSE, TYPE_SHOPPING, CAT_SUJATHA, ACC_CARD, null, "Festive & household shopping")
            }

            // ATM cash withdrawal transfer
            addTx(anchorYear, m, 7, 3000.0, FlowType.TRANSFER, TYPE_TRANSFER, null, ACC_CARD, ACC_CASH, "ATM cash withdrawal")
        }

        // Adjust dates of current month items so they don't exceed today's day if anchorMonth == today's month
        val (ty, tm, td) = DateUtils.todayTriple()
        return list.map { tx ->
            val parsed = DateUtils.parseDateString(tx.date)
            if (parsed != null && parsed.first == ty && parsed.second == tm && parsed.third > td) {
                val clamped = ((parsed.third - 1) % td.coerceAtLeast(1)) + 1
                tx.copy(date = DateUtils.formatDateString(ty, tm, clamped))
            } else {
                tx
            }
        }
    }
}
