package com.example.data

import com.example.core.DateUtils
import com.example.core.InrFormatter
import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
    val accounts: List<AccountEntity>,
    val categories: List<CategoryEntity>,
    val transactions: List<TransactionEntity>,
    val personalDebts: List<PersonalDebtEntity>,
    val loans: List<LoanEntity>,
    val emiInstallments: List<EmiInstallmentEntity>,
    val savingsGoals: List<SavingsGoalEntity>,
    val assetsLiabilities: List<AssetLiabilityEntity>,
    val investments: List<InvestmentEntity>
)

object BackupManager {

    private const val SCHEMA_VERSION = 1
    private const val APP_TAG = "MoneyMateOffline"

    fun exportToJson(payload: BackupPayload): String {
        val root = JSONObject()
        root.put("app", APP_TAG)
        root.put("schemaVersion", SCHEMA_VERSION)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("currency", "INR")

        root.put("accounts", JSONArray().apply {
            payload.accounts.forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id)
                    put("name", a.name)
                    put("type", a.type)
                    put("openingBalancePaise", a.openingBalancePaise)
                    put("isDefault", a.isDefault)
                    put("createdAt", a.createdAt)
                })
            }
        })

        root.put("categories", JSONArray().apply {
            payload.categories.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("type", c.type)
                    put("iconKey", c.iconKey)
                    put("isDefault", c.isDefault)
                    put("isFamilyDefault", c.isFamilyDefault)
                })
            }
        })

        root.put("transactions", JSONArray().apply {
            payload.transactions.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("type", t.type)
                    put("amountPaise", t.amountPaise)
                    put("accountId", t.accountId)
                    put("toAccountId", t.toAccountId ?: JSONObject.NULL)
                    put("categoryId", t.categoryId ?: JSONObject.NULL)
                    put("dateMillis", t.dateMillis)
                    put("note", t.note)
                    put("isFamilyExpense", t.isFamilyExpense)
                    put("familyMember", t.familyMember)
                    put("linkedDebtId", t.linkedDebtId ?: JSONObject.NULL)
                    put("linkedLoanId", t.linkedLoanId ?: JSONObject.NULL)
                    put("linkedEmiId", t.linkedEmiId ?: JSONObject.NULL)
                    put("linkedSavingsGoalId", t.linkedSavingsGoalId ?: JSONObject.NULL)
                    put("principalPaise", t.principalPaise)
                    put("interestPaise", t.interestPaise)
                    put("fingerprint", t.fingerprint)
                    put("createdAt", t.createdAt)
                })
            }
        })

        root.put("personalDebts", JSONArray().apply {
            payload.personalDebts.forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id)
                    put("personName", d.personName)
                    put("direction", d.direction)
                    put("originalAmountPaise", d.originalAmountPaise)
                    put("paidAmountPaise", d.paidAmountPaise)
                    put("dueDateMillis", d.dueDateMillis ?: JSONObject.NULL)
                    put("note", d.note)
                    put("createdAt", d.createdAt)
                })
            }
        })

        root.put("loans", JSONArray().apply {
            payload.loans.forEach { l ->
                put(JSONObject().apply {
                    put("id", l.id)
                    put("name", l.name)
                    put("lenderName", l.lenderName)
                    put("loanType", l.loanType)
                    put("principalOriginalPaise", l.principalOriginalPaise)
                    put("annualInterestRate", l.annualInterestRate)
                    put("tenureMonths", l.tenureMonths)
                    put("emiAmountPaise", l.emiAmountPaise)
                    put("dueDayOfMonth", l.dueDayOfMonth)
                    put("startDateMillis", l.startDateMillis)
                    put("principalOutstandingPaise", l.principalOutstandingPaise)
                    put("totalPrincipalPaidPaise", l.totalPrincipalPaidPaise)
                    put("totalInterestPaidPaise", l.totalInterestPaidPaise)
                    put("note", l.note)
                    put("createdAt", l.createdAt)
                })
            }
        })

        root.put("emiInstallments", JSONArray().apply {
            payload.emiInstallments.forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id)
                    put("loanId", e.loanId)
                    put("installmentNumber", e.installmentNumber)
                    put("dueDateMillis", e.dueDateMillis)
                    put("emiAmountPaise", e.emiAmountPaise)
                    put("principalPaise", e.principalPaise)
                    put("interestPaise", e.interestPaise)
                    put("status", e.status)
                    put("paidDateMillis", e.paidDateMillis ?: JSONObject.NULL)
                    put("paidAccountId", e.paidAccountId ?: JSONObject.NULL)
                    put("transactionId", e.transactionId ?: JSONObject.NULL)
                })
            }
        })

        root.put("savingsGoals", JSONArray().apply {
            payload.savingsGoals.forEach { g ->
                put(JSONObject().apply {
                    put("id", g.id)
                    put("name", g.name)
                    put("targetAmountPaise", g.targetAmountPaise)
                    put("savedAmountPaise", g.savedAmountPaise)
                    put("targetDateMillis", g.targetDateMillis ?: JSONObject.NULL)
                    put("linkedAccountId", g.linkedAccountId ?: JSONObject.NULL)
                    put("note", g.note)
                    put("createdAt", g.createdAt)
                })
            }
        })

        root.put("assetsLiabilities", JSONArray().apply {
            payload.assetsLiabilities.forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id)
                    put("name", a.name)
                    put("kind", a.kind)
                    put("category", a.category)
                    put("valuePaise", a.valuePaise)
                    put("dateMillis", a.dateMillis)
                    put("note", a.note)
                    put("createdAt", a.createdAt)
                })
            }
        })

        root.put("investments", JSONArray().apply {
            payload.investments.forEach { inv ->
                put(JSONObject().apply {
                    put("id", inv.id)
                    put("name", inv.name)
                    put("investmentType", inv.investmentType)
                    put("investedPaise", inv.investedPaise)
                    put("currentValuePaise", inv.currentValuePaise)
                    put("purchaseDateMillis", inv.purchaseDateMillis)
                    put("note", inv.note)
                    put("createdAt", inv.createdAt)
                })
            }
        })

        return root.toString(2)
    }

    fun parseFromJson(jsonText: String): BackupPayload {
        val root = JSONObject(jsonText)
        val app = root.optString("app")
        require(app == APP_TAG) { "This file is not a valid MoneyMate backup file." }

        val accounts = parseArray(root.optJSONArray("accounts")) { o ->
            AccountEntity(
                id = o.getLong("id"),
                name = o.getString("name"),
                type = o.getString("type"),
                openingBalancePaise = o.optLong("openingBalancePaise", 0L),
                isDefault = o.optBoolean("isDefault", false),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }

        val categories = parseArray(root.optJSONArray("categories")) { o ->
            CategoryEntity(
                id = o.getLong("id"),
                name = o.getString("name"),
                type = o.getString("type"),
                iconKey = o.optString("iconKey", "category"),
                isDefault = o.optBoolean("isDefault", false),
                isFamilyDefault = o.optBoolean("isFamilyDefault", false)
            )
        }

        val transactions = parseArray(root.optJSONArray("transactions")) { o ->
            TransactionEntity(
                id = o.getLong("id"),
                type = o.getString("type"),
                amountPaise = o.getLong("amountPaise"),
                accountId = o.getLong("accountId"),
                toAccountId = o.optNullableLong("toAccountId"),
                categoryId = o.optNullableLong("categoryId"),
                dateMillis = o.getLong("dateMillis"),
                note = o.optString("note", ""),
                isFamilyExpense = o.optBoolean("isFamilyExpense", false),
                familyMember = o.optString("familyMember", ""),
                linkedDebtId = o.optNullableLong("linkedDebtId"),
                linkedLoanId = o.optNullableLong("linkedLoanId"),
                linkedEmiId = o.optNullableLong("linkedEmiId"),
                linkedSavingsGoalId = o.optNullableLong("linkedSavingsGoalId"),
                principalPaise = o.optLong("principalPaise", 0L),
                interestPaise = o.optLong("interestPaise", 0L),
                fingerprint = o.optString("fingerprint", ""),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }

        val debts = parseArray(root.optJSONArray("personalDebts")) { o ->
            PersonalDebtEntity(
                id = o.getLong("id"),
                personName = o.getString("personName"),
                direction = o.getString("direction"),
                originalAmountPaise = o.getLong("originalAmountPaise"),
                paidAmountPaise = o.optLong("paidAmountPaise", 0L),
                dueDateMillis = o.optNullableLong("dueDateMillis"),
                note = o.optString("note", ""),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }

        val loans = parseArray(root.optJSONArray("loans")) { o ->
            LoanEntity(
                id = o.getLong("id"),
                name = o.getString("name"),
                lenderName = o.optString("lenderName", ""),
                loanType = o.getString("loanType"),
                principalOriginalPaise = o.getLong("principalOriginalPaise"),
                annualInterestRate = o.optDouble("annualInterestRate", 0.0),
                tenureMonths = o.getInt("tenureMonths"),
                emiAmountPaise = o.getLong("emiAmountPaise"),
                dueDayOfMonth = o.optInt("dueDayOfMonth", 5),
                startDateMillis = o.getLong("startDateMillis"),
                principalOutstandingPaise = o.getLong("principalOutstandingPaise"),
                totalPrincipalPaidPaise = o.optLong("totalPrincipalPaidPaise", 0L),
                totalInterestPaidPaise = o.optLong("totalInterestPaidPaise", 0L),
                note = o.optString("note", ""),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }

        val emis = parseArray(root.optJSONArray("emiInstallments")) { o ->
            EmiInstallmentEntity(
                id = o.getLong("id"),
                loanId = o.getLong("loanId"),
                installmentNumber = o.getInt("installmentNumber"),
                dueDateMillis = o.getLong("dueDateMillis"),
                emiAmountPaise = o.getLong("emiAmountPaise"),
                principalPaise = o.getLong("principalPaise"),
                interestPaise = o.getLong("interestPaise"),
                status = o.getString("status"),
                paidDateMillis = o.optNullableLong("paidDateMillis"),
                paidAccountId = o.optNullableLong("paidAccountId"),
                transactionId = o.optNullableLong("transactionId")
            )
        }

        val savingsGoals = parseArray(root.optJSONArray("savingsGoals")) { o ->
            SavingsGoalEntity(
                id = o.getLong("id"),
                name = o.getString("name"),
                targetAmountPaise = o.getLong("targetAmountPaise"),
                savedAmountPaise = o.optLong("savedAmountPaise", 0L),
                targetDateMillis = o.optNullableLong("targetDateMillis"),
                linkedAccountId = o.optNullableLong("linkedAccountId"),
                note = o.optString("note", ""),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }

        val assetsLiabilities = parseArray(root.optJSONArray("assetsLiabilities")) { o ->
            AssetLiabilityEntity(
                id = o.getLong("id"),
                name = o.getString("name"),
                kind = o.getString("kind"),
                category = o.optString("category", "General"),
                valuePaise = o.getLong("valuePaise"),
                dateMillis = o.optLong("dateMillis", System.currentTimeMillis()),
                note = o.optString("note", ""),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }

        val investments = parseArray(root.optJSONArray("investments")) { o ->
            InvestmentEntity(
                id = o.getLong("id"),
                name = o.getString("name"),
                investmentType = o.getString("investmentType"),
                investedPaise = o.getLong("investedPaise"),
                currentValuePaise = o.getLong("currentValuePaise"),
                purchaseDateMillis = o.optLong("purchaseDateMillis", System.currentTimeMillis()),
                note = o.optString("note", ""),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }

        require(accounts.isNotEmpty()) { "Backup contains no accounts." }
        return BackupPayload(
            accounts = accounts,
            categories = categories,
            transactions = transactions,
            personalDebts = debts,
            loans = loans,
            emiInstallments = emis,
            savingsGoals = savingsGoals,
            assetsLiabilities = assetsLiabilities,
            investments = investments
        )
    }

    fun exportTransactionsToCsv(
        transactions: List<TransactionEntity>,
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>
    ): String {
        val accMap = accounts.associateBy { it.id }
        val catMap = categories.associateBy { it.id }
        val sb = StringBuilder()
        sb.appendLine("Date,Type,Category,Account,ToAccount,Amount_INR,Principal_INR,Interest_INR,FamilyExpense,FamilyMember,Note")
        transactions.sortedByDescending { it.dateMillis }.forEach { tx ->
            val date = DateUtils.formatIsoDate(tx.dateMillis)
            val catName = catMap[tx.categoryId]?.name ?: tx.type.replace("_", " ")
            val accName = accMap[tx.accountId]?.name ?: ""
            val toAccName = tx.toAccountId?.let { accMap[it]?.name } ?: ""
            val amount = InrFormatter.paiseToDecimalString(tx.amountPaise)
            val principal = InrFormatter.paiseToDecimalString(tx.principalPaise)
            val interest = InrFormatter.paiseToDecimalString(tx.interestPaise)
            val familyFlag = if (tx.isFamilyExpense) "Yes" else "No"
            val row = listOf(
                date,
                tx.type,
                catName,
                accName,
                toAccName,
                amount,
                principal,
                interest,
                familyFlag,
                tx.familyMember,
                tx.note
            ).joinToString(",") { escapeCsv(it) }
            sb.appendLine(row)
        }
        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val needsQuote = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        val escaped = value.replace("\"", "\"\"")
        return if (needsQuote) "\"$escaped\"" else escaped
    }

    private fun JSONObject.optNullableLong(key: String): Long? {
        if (!has(key) || isNull(key)) return null
        return optLong(key)
    }

    private inline fun <T> parseArray(array: JSONArray?, transform: (JSONObject) -> T): List<T> {
        if (array == null) return emptyList()
        val list = ArrayList<T>(array.length())
        for (i in 0 until array.length()) {
            list.add(transform(array.getJSONObject(i)))
        }
        return list
    }
}
