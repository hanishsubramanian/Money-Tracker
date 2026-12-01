package com.example.engine

import com.example.engine.Formatters.round2
import com.example.model.Account
import com.example.model.BackupSnapshot
import com.example.model.Category
import com.example.model.DisplaySettings
import com.example.model.FinanceType
import com.example.model.FlowType
import com.example.model.RecurringRule
import com.example.model.Transaction
import com.example.model.ViewMode
import org.json.JSONArray
import org.json.JSONObject

/**
 * Defensive JSON Backup Export/Import (schemaVersion: 1, key: pf_tracker_v1)
 * and Google Sheets compatible RFC-4180 CSV Export.
 */
object BackupSerializer {

    fun toJson(snapshot: BackupSnapshot): String {
        val root = JSONObject()
        root.put("schemaVersion", 1)
        root.put("storageKey", "pf_tracker_v1")
        root.put("exportedAt", DateUtils.todayDateString())

        val settingsObj = JSONObject().apply {
            put("viewMode", snapshot.settings.viewMode.name)
            put("carryOverEnabled", snapshot.settings.carryOverEnabled)
            put("showTotals", snapshot.settings.showTotals)
        }
        root.put("settings", settingsObj)

        val accountsArr = JSONArray()
        snapshot.accounts.forEach { acc ->
            accountsArr.put(JSONObject().apply {
                put("id", acc.id)
                put("name", acc.name)
                put("openingBalance", round2(acc.openingBalance))
                put("isSavingsAccount", acc.isSavingsAccount)
                put("sortOrder", acc.sortOrder)
            })
        }
        root.put("accounts", accountsArr)

        val typesArr = JSONArray()
        snapshot.types.forEach { t ->
            typesArr.put(JSONObject().apply {
                put("id", t.id)
                put("name", t.name)
                put("flow", t.flow.name)
                put("monthlyBudget", round2(t.monthlyBudget))
                put("sortOrder", t.sortOrder)
            })
        }
        root.put("types", typesArr)

        val catsArr = JSONArray()
        snapshot.categories.forEach { c ->
            catsArr.put(JSONObject().apply {
                put("id", c.id)
                put("name", c.name)
                put("sortOrder", c.sortOrder)
            })
        }
        root.put("categories", catsArr)

        val rulesArr = JSONArray()
        snapshot.recurringRules.forEach { r ->
            rulesArr.put(JSONObject().apply {
                put("id", r.id)
                put("name", r.name)
                put("typeId", r.typeId)
                put("categoryId", r.categoryId ?: JSONObject.NULL)
                put("estimatedAmount", round2(r.estimatedAmount))
                put("intervalMonths", r.intervalMonths)
                put("startYear", r.startYear)
                put("startMonth", r.startMonth)
                put("isActive", r.isActive)
            })
        }
        root.put("recurringRules", rulesArr)

        val txArr = JSONArray()
        snapshot.transactions.forEach { tx ->
            txArr.put(JSONObject().apply {
                put("id", tx.id)
                put("date", tx.date)
                put("amount", round2(tx.amount))
                put("flow", tx.flow.name)
                put("typeId", tx.typeId)
                put("categoryId", tx.categoryId ?: JSONObject.NULL)
                put("fromAccountId", tx.fromAccountId)
                put("toAccountId", tx.toAccountId ?: JSONObject.NULL)
                put("notes", tx.notes)
                put("createdAt", tx.createdAt)
            })
        }
        root.put("transactions", txArr)

        return root.toString(2)
    }

    fun fromJson(rawJson: String): Result<BackupSnapshot> = runCatching {
        val root = JSONObject(rawJson)
        val version = root.optInt("schemaVersion", -1)
        require(version == 1) { "Unsupported or missing schemaVersion (expected 1)." }

        val accountsJson = root.optJSONArray("accounts")
            ?: throw IllegalArgumentException("Missing required 'accounts' array.")
        val typesJson = root.optJSONArray("types")
            ?: throw IllegalArgumentException("Missing required 'types' array.")
        val categoriesJson = root.optJSONArray("categories")
            ?: throw IllegalArgumentException("Missing required 'categories' array.")
        val rulesJson = root.optJSONArray("recurringRules")
            ?: throw IllegalArgumentException("Missing required 'recurringRules' array.")
        val txJson = root.optJSONArray("transactions")
            ?: throw IllegalArgumentException("Missing required 'transactions' array.")

        val accounts = (0 until accountsJson.length()).map { i ->
            val o = accountsJson.getJSONObject(i)
            val id = o.optString("id").trim()
            val name = o.optString("name").trim()
            require(id.isNotEmpty() && name.isNotEmpty()) { "Invalid account at index $i." }
            Account(
                id = id,
                name = name,
                openingBalance = round2(o.optDouble("openingBalance", 0.0)),
                isSavingsAccount = o.optBoolean("isSavingsAccount", false),
                sortOrder = o.optInt("sortOrder", i)
            )
        }
        require(accounts.isNotEmpty()) { "Backup must contain at least one account." }

        val types = (0 until typesJson.length()).map { i ->
            val o = typesJson.getJSONObject(i)
            val id = o.optString("id").trim()
            val name = o.optString("name").trim()
            val flow = FlowType.fromStringOrNull(o.optString("flow"))
                ?: throw IllegalArgumentException("Invalid flow in type at index $i.")
            require(id.isNotEmpty() && name.isNotEmpty()) { "Invalid type at index $i." }
            FinanceType(
                id = id,
                name = name,
                flow = flow,
                monthlyBudget = round2(o.optDouble("monthlyBudget", 0.0).coerceAtLeast(0.0)),
                sortOrder = o.optInt("sortOrder", i)
            )
        }
        require(types.isNotEmpty()) { "Backup must contain at least one type." }

        val categories = (0 until categoriesJson.length()).map { i ->
            val o = categoriesJson.getJSONObject(i)
            val id = o.optString("id").trim()
            val name = o.optString("name").trim()
            require(id.isNotEmpty() && name.isNotEmpty()) { "Invalid category at index $i." }
            Category(id = id, name = name, sortOrder = o.optInt("sortOrder", i))
        }

        val rules = (0 until rulesJson.length()).map { i ->
            val o = rulesJson.getJSONObject(i)
            val id = o.optString("id").trim()
            val name = o.optString("name").trim()
            val typeId = o.optString("typeId").trim()
            require(id.isNotEmpty() && name.isNotEmpty() && typeId.isNotEmpty()) {
                "Invalid recurring rule at index $i."
            }
            val catId = if (o.isNull("categoryId")) null else o.optString("categoryId").trim().ifEmpty { null }
            RecurringRule(
                id = id,
                name = name,
                typeId = typeId,
                categoryId = catId,
                estimatedAmount = round2(o.optDouble("estimatedAmount", 0.0).coerceAtLeast(0.0)),
                intervalMonths = o.optInt("intervalMonths", 1).coerceIn(1, 60),
                startYear = o.optInt("startYear", 2026).coerceIn(1990, 2150),
                startMonth = o.optInt("startMonth", 1).coerceIn(1, 12),
                isActive = o.optBoolean("isActive", true)
            )
        }

        val transactions = (0 until txJson.length()).map { i ->
            val o = txJson.getJSONObject(i)
            val id = o.optString("id").trim()
            val date = o.optString("date").trim()
            val flow = FlowType.fromStringOrNull(o.optString("flow"))
                ?: throw IllegalArgumentException("Invalid flow in transaction at index $i.")
            val typeId = o.optString("typeId").trim()
            val fromAccountId = o.optString("fromAccountId").trim()
            require(id.isNotEmpty() && DateUtils.isValidDateString(date) && typeId.isNotEmpty() && fromAccountId.isNotEmpty()) {
                "Invalid transaction at index $i."
            }
            val amount = round2(o.optDouble("amount", 0.0))
            require(amount >= 0.0) { "Negative transaction amount at index $i." }
            val catId = if (o.isNull("categoryId")) null else o.optString("categoryId").trim().ifEmpty { null }
            val toAccId = if (o.isNull("toAccountId")) null else o.optString("toAccountId").trim().ifEmpty { null }

            Transaction(
                id = id,
                date = date,
                amount = amount,
                flow = flow,
                typeId = typeId,
                categoryId = catId,
                fromAccountId = fromAccountId,
                toAccountId = toAccId,
                notes = o.optString("notes", ""),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }

        val settingsObj = root.optJSONObject("settings")
        val settings = DisplaySettings(
            schemaVersion = 1,
            viewMode = ViewMode.fromStringOrDefault(settingsObj?.optString("viewMode")),
            carryOverEnabled = settingsObj?.optBoolean("carryOverEnabled", true) ?: true,
            showTotals = settingsObj?.optBoolean("showTotals", true) ?: true
        )

        BackupSnapshot(
            schemaVersion = 1,
            storageKey = "pf_tracker_v1",
            accounts = accounts,
            types = types,
            categories = categories,
            recurringRules = rules,
            transactions = transactions,
            settings = settings
        )
    }

    fun toCsv(
        transactions: List<Transaction>,
        types: List<FinanceType>,
        categories: List<Category>,
        accounts: List<Account>
    ): String {
        val typeMap = types.associateBy { it.id }
        val catMap = categories.associateBy { it.id }
        val accMap = accounts.associateBy { it.id }

        val sb = StringBuilder()
        sb.appendLine("Date,Flow,Type,Category,From Account,To Account,Amount (INR),Notes")
        transactions
            .sortedWith(compareByDescending<Transaction> { it.date }.thenByDescending { it.createdAt })
            .forEach { tx ->
                val cols = listOf(
                    tx.date,
                    tx.flow.name,
                    typeMap[tx.typeId]?.name ?: tx.typeId,
                    tx.categoryId?.let { catMap[it]?.name } ?: "",
                    accMap[tx.fromAccountId]?.name ?: tx.fromAccountId,
                    tx.toAccountId?.let { accMap[it]?.name } ?: "",
                    round2(tx.amount).toString(),
                    tx.notes
                )
                sb.appendLine(cols.joinToString(",") { escapeCsv(it) })
            }
        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuotes) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }
}
