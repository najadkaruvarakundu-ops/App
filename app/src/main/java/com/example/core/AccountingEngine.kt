package com.example.core

import com.example.data.AccountEntity
import com.example.data.AccountType
import com.example.data.AssetLiabilityEntity
import com.example.data.AssetLiabilityKind
import com.example.data.CategoryEntity
import com.example.data.DebtDirection
import com.example.data.EmiInstallmentEntity
import com.example.data.EmiStatus
import com.example.data.InvestmentEntity
import com.example.data.LoanEntity
import com.example.data.PersonalDebtEntity
import com.example.data.SavingsGoalEntity
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import kotlin.math.pow
import kotlin.math.roundToLong

data class AccountWithBalance(
    val account: AccountEntity,
    val balancePaise: Long
)

data class DashboardSummary(
    val totalIncomePaise: Long = 0L,
    val totalExpensePaise: Long = 0L,
    val availableCashBankPaise: Long = 0L,
    val totalSavingsPaise: Long = 0L,
    val totalDebtsPayablePaise: Long = 0L,
    val totalReceivablesPaise: Long = 0L,
    val totalLoansOutstandingPaise: Long = 0L,
    val totalLoanInterestPaidPaise: Long = 0L,
    val manualAssetsPaise: Long = 0L,
    val manualLiabilitiesPaise: Long = 0L,
    val totalInvestmentsInvestedPaise: Long = 0L,
    val totalInvestmentsValuePaise: Long = 0L,
    val totalAssetsPaise: Long = 0L,
    val totalLiabilitiesPaise: Long = 0L,
    val netWorthPaise: Long = 0L,
    val familyExpenseTotalPaise: Long = 0L
)

data class EmiSplit(
    val totalEmiPaise: Long,
    val principalPaise: Long,
    val interestPaise: Long
)

data class CategoryBreakdown(
    val categoryName: String,
    val totalPaise: Long,
    val percentage: Float
)

data class PeriodReportSummary(
    val incomePaise: Long,
    val expensePaise: Long,
    val netCashflowPaise: Long,
    val familyExpensePaise: Long,
    val emiPrincipalPaise: Long,
    val emiInterestPaise: Long,
    val debtRepaidPaise: Long,
    val receivableCollectedPaise: Long,
    val savingsDepositedPaise: Long,
    val expenseByCategory: List<CategoryBreakdown>,
    val familyByMember: List<CategoryBreakdown>,
    val filteredTransactions: List<TransactionEntity>
)

/**
 * Pure deterministic accounting engine enforcing all MoneyMate double-entry rules:
 * - Each transaction is counted once.
 * - Own-account transfers never count as income or expense.
 * - Debt repayments reduce cash/bank & debt payable, never counted as an expense.
 * - Receivable collections increase cash/bank & reduce receivables, never counted as income.
 * - EMI payments separate principal & interest, reducing account balance by full EMI
 *   while reducing loan principal outstanding only by the principal component.
 * - Savings transfers between own accounts never count as expenses.
 */
object AccountingEngine {

    fun buildTransactionFingerprint(
        type: String,
        amountPaise: Long,
        accountId: Long,
        toAccountId: Long?,
        categoryId: Long?,
        dateMillis: Long,
        note: String
    ): String {
        val dayKey = DateUtils.startOfDay(dateMillis)
        val cleanNote = note.trim().lowercase()
        return "$type|$amountPaise|$accountId|${toAccountId ?: 0L}|${categoryId ?: 0L}|$dayKey|$cleanNote"
    }

    fun computeAccountBalances(
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>
    ): List<AccountWithBalance> {
        val balances = mutableMapOf<Long, Long>()
        accounts.forEach { acc ->
            balances[acc.id] = acc.openingBalancePaise
        }

        transactions.forEach { tx ->
            when (tx.type) {
                TransactionType.INCOME,
                TransactionType.RECEIVABLE_RECEIPT,
                TransactionType.BORROW_MONEY -> {
                    balances[tx.accountId] = (balances[tx.accountId] ?: 0L) + tx.amountPaise
                }

                TransactionType.EXPENSE,
                TransactionType.DEBT_REPAYMENT,
                TransactionType.LEND_MONEY,
                TransactionType.EMI_PAYMENT -> {
                    balances[tx.accountId] = (balances[tx.accountId] ?: 0L) - tx.amountPaise
                }

                TransactionType.TRANSFER,
                TransactionType.SAVINGS_DEPOSIT -> {
                    balances[tx.accountId] = (balances[tx.accountId] ?: 0L) - tx.amountPaise
                    tx.toAccountId?.let { destId ->
                        balances[destId] = (balances[destId] ?: 0L) + tx.amountPaise
                    }
                }

                TransactionType.SAVINGS_WITHDRAWAL -> {
                    if (tx.toAccountId != null) {
                        // Moving out of savings account (accountId) back to cash/bank (toAccountId)
                        balances[tx.accountId] = (balances[tx.accountId] ?: 0L) - tx.amountPaise
                        balances[tx.toAccountId] = (balances[tx.toAccountId] ?: 0L) + tx.amountPaise
                    } else {
                        balances[tx.accountId] = (balances[tx.accountId] ?: 0L) + tx.amountPaise
                    }
                }
            }
        }

        return accounts.map { acc ->
            AccountWithBalance(
                account = acc,
                balancePaise = balances[acc.id] ?: acc.openingBalancePaise
            )
        }
    }

    fun computeDashboardSummary(
        accountsWithBalances: List<AccountWithBalance>,
        transactions: List<TransactionEntity>,
        debts: List<PersonalDebtEntity>,
        loans: List<LoanEntity>,
        savingsGoals: List<SavingsGoalEntity>,
        assetsLiabilities: List<AssetLiabilityEntity>,
        investments: List<InvestmentEntity>
    ): DashboardSummary {
        val totalIncome = transactions
            .filter { it.type == TransactionType.INCOME }
            .sumOf { it.amountPaise }

        val totalExpense = transactions
            .filter { it.type == TransactionType.EXPENSE }
            .sumOf { it.amountPaise }

        val familyExpense = transactions
            .filter { it.type == TransactionType.EXPENSE && it.isFamilyExpense }
            .sumOf { it.amountPaise }

        val availableCashBank = accountsWithBalances
            .filter { it.account.type != AccountType.SAVINGS }
            .sumOf { it.balancePaise }

        val savingsAccountBal = accountsWithBalances
            .filter { it.account.type == AccountType.SAVINGS }
            .sumOf { it.balancePaise }

        val goalsSaved = savingsGoals.sumOf { it.savedAmountPaise }
        val totalSavingsDisplay = maxOf(savingsAccountBal, goalsSaved)

        val totalPayable = debts
            .filter { it.direction == DebtDirection.PAYABLE }
            .sumOf { it.outstandingPaise }

        val totalReceivable = debts
            .filter { it.direction == DebtDirection.RECEIVABLE }
            .sumOf { it.outstandingPaise }

        val totalLoansOutstanding = loans.sumOf { it.principalOutstandingPaise.coerceAtLeast(0L) }
        val totalLoanInterestPaid = loans.sumOf { it.totalInterestPaidPaise.coerceAtLeast(0L) }

        val manualAssets = assetsLiabilities
            .filter { it.kind == AssetLiabilityKind.ASSET }
            .sumOf { it.valuePaise }

        val manualLiabilities = assetsLiabilities
            .filter { it.kind == AssetLiabilityKind.LIABILITY }
            .sumOf { it.valuePaise }

        val investmentsInvested = investments.sumOf { it.investedPaise }
        val investmentsValue = investments.sumOf { it.currentValuePaise }

        // Avoid double-counting savings accounts vs savings goals:
        // All own funds in accounts = availableCashBank + savingsAccountBal.
        val allOwnAccounts = availableCashBank + savingsAccountBal
        val totalAssets = allOwnAccounts + manualAssets + investmentsValue + totalReceivable
        val totalLiabilities = totalPayable + totalLoansOutstanding + manualLiabilities
        val netWorth = totalAssets - totalLiabilities

        return DashboardSummary(
            totalIncomePaise = totalIncome,
            totalExpensePaise = totalExpense,
            availableCashBankPaise = availableCashBank,
            totalSavingsPaise = totalSavingsDisplay,
            totalDebtsPayablePaise = totalPayable,
            totalReceivablesPaise = totalReceivable,
            totalLoansOutstandingPaise = totalLoansOutstanding,
            totalLoanInterestPaidPaise = totalLoanInterestPaid,
            manualAssetsPaise = manualAssets,
            manualLiabilitiesPaise = manualLiabilities,
            totalInvestmentsInvestedPaise = investmentsInvested,
            totalInvestmentsValuePaise = investmentsValue,
            totalAssetsPaise = totalAssets,
            totalLiabilitiesPaise = totalLiabilities,
            netWorthPaise = netWorth,
            familyExpenseTotalPaise = familyExpense
        )
    }

    /**
     * Standard reducing-balance EMI formula:
     * EMI = P * r * (1+r)^n / ((1+r)^n - 1)
     */
    fun calculateMonthlyEmiPaise(
        principalPaise: Long,
        annualInterestRate: Double,
        tenureMonths: Int
    ): Long {
        if (principalPaise <= 0L || tenureMonths <= 0) return 0L
        val monthlyRate = annualInterestRate / 12.0 / 100.0
        if (monthlyRate <= 0.0) {
            return (principalPaise.toDouble() / tenureMonths).roundToLong()
        }
        val factor = (1.0 + monthlyRate).pow(tenureMonths)
        val emi = principalPaise.toDouble() * monthlyRate * factor / (factor - 1.0)
        return emi.roundToLong()
    }

    /**
     * Separates a single EMI payment into Interest and Principal components
     * based on current outstanding principal and annual interest rate.
     */
    fun splitEmiPayment(
        principalOutstandingPaise: Long,
        annualInterestRate: Double,
        scheduledEmiPaise: Long
    ): EmiSplit {
        if (principalOutstandingPaise <= 0L) {
            return EmiSplit(0L, 0L, 0L)
        }
        val monthlyRate = annualInterestRate / 12.0 / 100.0
        val interest = (principalOutstandingPaise * monthlyRate).roundToLong().coerceAtLeast(0L)
        val effectiveEmi = scheduledEmiPaise.coerceAtLeast(interest)
        val rawPrincipal = (effectiveEmi - interest).coerceAtLeast(0L)
        val principal = rawPrincipal.coerceAtMost(principalOutstandingPaise)
        val total = principal + interest
        return EmiSplit(
            totalEmiPaise = total,
            principalPaise = principal,
            interestPaise = interest
        )
    }

    /**
     * Generates a complete reducing-balance EMI amortization schedule for a loan.
     */
    fun generateEmiSchedule(
        loanId: Long,
        principalPaise: Long,
        annualInterestRate: Double,
        tenureMonths: Int,
        emiAmountPaise: Long,
        startDateMillis: Long,
        dueDayOfMonth: Int
    ): List<EmiInstallmentEntity> {
        if (principalPaise <= 0L || tenureMonths <= 0) return emptyList()
        val schedule = mutableListOf<EmiInstallmentEntity>()
        var remaining = principalPaise
        val monthlyRate = annualInterestRate / 12.0 / 100.0

        for (i in 1..tenureMonths) {
            if (remaining <= 0L) break
            val interest = (remaining * monthlyRate).roundToLong().coerceAtLeast(0L)
            val principal = if (i == tenureMonths) {
                remaining
            } else {
                (emiAmountPaise - interest).coerceIn(0L, remaining)
            }
            val total = principal + interest
            remaining -= principal

            val dueDate = DateUtils.addMonthsWithDueDay(startDateMillis, i, dueDayOfMonth)
            schedule.add(
                EmiInstallmentEntity(
                    loanId = loanId,
                    installmentNumber = i,
                    dueDateMillis = dueDate,
                    emiAmountPaise = total,
                    principalPaise = principal,
                    interestPaise = interest,
                    status = EmiStatus.PENDING
                )
            )
        }
        return schedule
    }

    fun computePeriodReport(
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        startMillis: Long,
        endMillis: Long
    ): PeriodReportSummary {
        val catMap = categories.associateBy { it.id }
        val filtered = transactions.filter { it.dateMillis in startMillis..endMillis }

        val income = filtered.filter { it.type == TransactionType.INCOME }.sumOf { it.amountPaise }
        val expense = filtered.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountPaise }
        val familyExpense = filtered.filter { it.type == TransactionType.EXPENSE && it.isFamilyExpense }.sumOf { it.amountPaise }
        val emiPrincipal = filtered.filter { it.type == TransactionType.EMI_PAYMENT }.sumOf { it.principalPaise }
        val emiInterest = filtered.filter { it.type == TransactionType.EMI_PAYMENT }.sumOf { it.interestPaise }
        val debtRepaid = filtered.filter { it.type == TransactionType.DEBT_REPAYMENT }.sumOf { it.amountPaise }
        val recCollected = filtered.filter { it.type == TransactionType.RECEIVABLE_RECEIPT }.sumOf { it.amountPaise }
        val savingsDep = filtered.filter { it.type == TransactionType.SAVINGS_DEPOSIT }.sumOf { it.amountPaise }

        val expenseByCategory = filtered
            .filter { it.type == TransactionType.EXPENSE }
            .groupBy { catMap[it.categoryId]?.name ?: "Other Expense" }
            .map { (name, txs) ->
                val sum = txs.sumOf { it.amountPaise }
                val pct = if (expense > 0L) (sum.toFloat() / expense.toFloat()) else 0f
                CategoryBreakdown(name, sum, pct)
            }
            .sortedByDescending { it.totalPaise }

        val familyByMember = filtered
            .filter { it.type == TransactionType.EXPENSE && it.isFamilyExpense }
            .groupBy { it.familyMember.ifBlank { "Household" } }
            .map { (member, txs) ->
                val sum = txs.sumOf { it.amountPaise }
                val pct = if (familyExpense > 0L) (sum.toFloat() / familyExpense.toFloat()) else 0f
                CategoryBreakdown(member, sum, pct)
            }
            .sortedByDescending { it.totalPaise }

        return PeriodReportSummary(
            incomePaise = income,
            expensePaise = expense,
            netCashflowPaise = income - expense,
            familyExpensePaise = familyExpense,
            emiPrincipalPaise = emiPrincipal,
            emiInterestPaise = emiInterest,
            debtRepaidPaise = debtRepaid,
            receivableCollectedPaise = recCollected,
            savingsDepositedPaise = savingsDep,
            expenseByCategory = expenseByCategory,
            familyByMember = familyByMember,
            filteredTransactions = filtered
        )
    }
}
