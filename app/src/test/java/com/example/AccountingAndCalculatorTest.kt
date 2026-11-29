package com.example

import com.example.core.AccountingEngine
import com.example.core.CalculatorEngine
import com.example.core.DateUtils
import com.example.core.InrFormatter
import com.example.data.AccountEntity
import com.example.data.AccountType
import com.example.data.AssetLiabilityEntity
import com.example.data.AssetLiabilityKind
import com.example.data.CategoryEntity
import com.example.data.CategoryType
import com.example.data.DebtDirection
import com.example.data.InvestmentEntity
import com.example.data.InvestmentType
import com.example.data.LoanEntity
import com.example.data.LoanType
import com.example.data.PersonalDebtEntity
import com.example.data.SavingsGoalEntity
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountingAndCalculatorTest {

    @Test
    fun inrFormatter_formatsIndianNumberingSystemAccurately() {
        assertEquals("₹0", InrFormatter.format(0L))
        assertEquals("₹500", InrFormatter.format(500_00L))
        assertEquals("₹1,25,000", InrFormatter.format(1_25_000_00L))
        assertEquals("₹12,34,567.50", InrFormatter.format(12_34_567_50L))
        assertEquals("-₹5,000", InrFormatter.format(-5_000_00L))
        assertEquals("₹1.5L", InrFormatter.formatCompact(1_50_000_00L))
        assertEquals("₹2Cr", InrFormatter.formatCompact(2_00_00_000_00L))
        assertEquals(12_550L, InrFormatter.parseRupeesToPaise("125.50"))
    }

    @Test
    fun calculatorEngine_handlesPrecedencePercentAndDivideByZero() {
        val addMul = CalculatorEngine.evaluate("100+50×2")
        assertNull(addMul.error)
        assertEquals(200_00L, addMul.paise)

        val div = CalculatorEngine.evaluate("1500÷4")
        assertNull(div.error)
        assertEquals(375_00L, div.paise)

        val pct = CalculatorEngine.evaluate("2000×18%")
        assertNull(pct.error)
        assertEquals(360_00L, pct.paise)

        val zeroDiv = CalculatorEngine.evaluate("500÷0")
        assertNotNull(zeroDiv.error)
    }

    @Test
    fun accountingRules_transfersDebtsReceivablesAndSavingsDoNotDistortIncomeOrExpense() {
        val cash = AccountEntity(id = 1, name = "Cash", type = AccountType.CASH, openingBalancePaise = 0L)
        val bank = AccountEntity(id = 2, name = "Bank", type = AccountType.BANK, openingBalancePaise = 0L)
        val savings = AccountEntity(id = 3, name = "Savings", type = AccountType.SAVINGS, openingBalancePaise = 0L)
        val accounts = listOf(cash, bank, savings)

        val now = System.currentTimeMillis()
        val transactions = listOf(
            // Income ₹50,000 into Bank
            TransactionEntity(id = 1, type = TransactionType.INCOME, amountPaise = 50_000_00L, accountId = 2, dateMillis = now),
            // Expense ₹5,000 from Bank
            TransactionEntity(id = 2, type = TransactionType.EXPENSE, amountPaise = 5_000_00L, accountId = 2, dateMillis = now),
            // Transfer ₹10,000 Bank -> Cash (MUST NOT count as income or expense)
            TransactionEntity(id = 3, type = TransactionType.TRANSFER, amountPaise = 10_000_00L, accountId = 2, toAccountId = 1, dateMillis = now),
            // Repay personal debt ₹3,000 from Cash (MUST NOT count as expense)
            TransactionEntity(id = 4, type = TransactionType.DEBT_REPAYMENT, amountPaise = 3_000_00L, accountId = 1, dateMillis = now),
            // Receive money owed to me ₹2,000 into Bank (MUST NOT count as income)
            TransactionEntity(id = 5, type = TransactionType.RECEIVABLE_RECEIPT, amountPaise = 2_000_00L, accountId = 2, dateMillis = now),
            // Savings transfer ₹8,000 Bank -> Savings Account (MUST NOT count as expense)
            TransactionEntity(id = 6, type = TransactionType.SAVINGS_DEPOSIT, amountPaise = 8_000_00L, accountId = 2, toAccountId = 3, dateMillis = now)
        )

        val debts = listOf(
            PersonalDebtEntity(id = 1, personName = "A", direction = DebtDirection.PAYABLE, originalAmountPaise = 10_000_00L, paidAmountPaise = 3_000_00L),
            PersonalDebtEntity(id = 2, personName = "B", direction = DebtDirection.RECEIVABLE, originalAmountPaise = 5_000_00L, paidAmountPaise = 2_000_00L)
        )

        val balances = AccountingEngine.computeAccountBalances(accounts, transactions)
        val balMap = balances.associate { it.account.id to it.balancePaise }

        // Cash = 0 + 10,000 (transfer) - 3,000 (debt repayment) = ₹7,000
        assertEquals(7_000_00L, balMap[1])
        // Bank = 0 + 50,000 (inc) - 5,000 (exp) - 10,000 (transfer) + 2,000 (rec) - 8,000 (savings) = ₹29,000
        assertEquals(29_000_00L, balMap[2])
        // Savings = 0 + 8,000 = ₹8,000
        assertEquals(8_000_00L, balMap[3])

        val summary = AccountingEngine.computeDashboardSummary(
            accountsWithBalances = balances,
            transactions = transactions,
            debts = debts,
            loans = emptyList(),
            savingsGoals = listOf(SavingsGoalEntity(id = 1, name = "Emergency", targetAmountPaise = 50_000_00L, savedAmountPaise = 8_000_00L)),
            assetsLiabilities = listOf(
                AssetLiabilityEntity(id = 1, name = "Scooter", kind = AssetLiabilityKind.ASSET, category = "Vehicle", valuePaise = 60_000_00L),
                AssetLiabilityEntity(id = 2, name = "Credit Card", kind = AssetLiabilityKind.LIABILITY, category = "Card", valuePaise = 4_000_00L)
            ),
            investments = listOf(
                InvestmentEntity(id = 1, name = "Gold", investmentType = InvestmentType.GOLD, investedPaise = 20_000_00L, currentValuePaise = 25_000_00L)
            )
        )

        assertEquals(50_000_00L, summary.totalIncomePaise)
        assertEquals(5_000_00L, summary.totalExpensePaise)
        assertEquals(36_000_00L, summary.availableCashBankPaise)
        assertEquals(8_000_00L, summary.totalSavingsPaise)
        assertEquals(7_000_00L, summary.totalDebtsPayablePaise)
        assertEquals(3_000_00L, summary.totalReceivablesPaise)
        // Total Assets = Cash(7k) + Bank(29k) + Savings(8k) + ManualAsset(60k) + Inv(25k) + Receivable(3k) = ₹1,32,000
        assertEquals(1_32_000_00L, summary.totalAssetsPaise)
        // Total Liabilities = Payable(7k) + Loans(0) + ManualLiab(4k) = ₹11,000
        assertEquals(11_000_00L, summary.totalLiabilitiesPaise)
        // Net Worth = ₹1,32,000 - ₹11,000 = ₹1,21,000
        assertEquals(1_21_000_00L, summary.netWorthPaise)
    }

    @Test
    fun emiCalculator_separatesPrincipalAndInterestAccurately() {
        val principal = 1_20_000_00L // ₹1,20,000
        val rate = 12.0              // 12% p.a. = 1% per month
        val tenure = 12

        val emi = AccountingEngine.calculateMonthlyEmiPaise(principal, rate, tenure)
        assertTrue(emi in 10_660_00L..10_665_00L)

        val firstSplit = AccountingEngine.splitEmiPayment(principal, rate, emi)
        assertEquals(1_200_00L, firstSplit.interestPaise)
        assertEquals(emi - 1_200_00L, firstSplit.principalPaise)
        assertEquals(emi, firstSplit.totalEmiPaise)

        val schedule = AccountingEngine.generateEmiSchedule(
            loanId = 1L,
            principalPaise = principal,
            annualInterestRate = rate,
            tenureMonths = tenure,
            emiAmountPaise = emi,
            startDateMillis = System.currentTimeMillis(),
            dueDayOfMonth = 5
        )
        assertEquals(12, schedule.size)
        assertEquals(principal, schedule.sumOf { it.principalPaise })
    }

    @Test
    fun periodReportAndFamilyBreakdown_andDuplicateFingerprintsWorkAccurately() {
        val now = System.currentTimeMillis()
        val categories = listOf(
            CategoryEntity(id = 1, name = "Food", type = CategoryType.EXPENSE),
            CategoryEntity(id = 2, name = "Family Expenses", type = CategoryType.EXPENSE, isFamilyDefault = true),
            CategoryEntity(id = 3, name = "Salary", type = CategoryType.INCOME)
        )
        val txs = listOf(
            TransactionEntity(id = 1, type = TransactionType.INCOME, amountPaise = 40_000_00L, accountId = 1, categoryId = 3, dateMillis = now),
            TransactionEntity(id = 2, type = TransactionType.EXPENSE, amountPaise = 2_000_00L, accountId = 1, categoryId = 1, dateMillis = now),
            TransactionEntity(
                id = 3, type = TransactionType.EXPENSE, amountPaise = 6_000_00L, accountId = 1, categoryId = 2,
                dateMillis = now, isFamilyExpense = true, familyMember = "Parents"
            ),
            TransactionEntity(
                id = 4, type = TransactionType.EMI_PAYMENT, amountPaise = 10_662_00L, accountId = 1,
                dateMillis = now, principalPaise = 9_462_00L, interestPaise = 1_200_00L
            )
        )

        val report = AccountingEngine.computePeriodReport(
            transactions = txs,
            categories = categories,
            startMillis = DateUtils.startOfDay(now),
            endMillis = DateUtils.endOfDay(now)
        )
        assertEquals(40_000_00L, report.incomePaise)
        assertEquals(8_000_00L, report.expensePaise) // Food + Family only, NOT EMI principal!
        assertEquals(6_000_00L, report.familyExpensePaise)
        assertEquals("Parents", report.familyByMember.first().categoryName)
        assertEquals(9_462_00L, report.emiPrincipalPaise)
        assertEquals(1_200_00L, report.emiInterestPaise)

        // Duplicate fingerprint test
        val fp1 = AccountingEngine.buildTransactionFingerprint(TransactionType.EXPENSE, 500_00L, 1L, null, 1L, now, "Tea ")
        val fp2 = AccountingEngine.buildTransactionFingerprint(TransactionType.EXPENSE, 500_00L, 1L, null, 1L, now, " tea")
        val fp3 = AccountingEngine.buildTransactionFingerprint(TransactionType.EXPENSE, 500_00L, 1L, null, 1L, DateUtils.shiftDays(now, -1), "tea")
        assertEquals(fp1, fp2)
        assertNotEquals(fp1, fp3)
    }
}
