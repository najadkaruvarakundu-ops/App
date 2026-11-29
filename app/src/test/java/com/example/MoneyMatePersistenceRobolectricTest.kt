package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.AccountingEngine
import com.example.data.AccountType
import com.example.data.DebtDirection
import com.example.data.EmiStatus
import com.example.data.LoanType
import com.example.data.MoneyMateDatabase
import com.example.data.MoneyMateRepository
import com.example.data.TransactionSaveResult
import com.example.data.TransactionType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MoneyMatePersistenceRobolectricTest {

    private lateinit var db: MoneyMateDatabase
    private lateinit var repository: MoneyMateRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, MoneyMateDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = MoneyMateRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun initialSetup_startsAtZeroWithNoFabricatedFigures() = runTest {
        repository.ensureInitialized()

        val accounts = repository.accountsFlow.first()
        val transactions = repository.transactionsFlow.first()
        assertEquals(3, accounts.size)
        assertTrue(transactions.isEmpty())

        val balances = AccountingEngine.computeAccountBalances(accounts, transactions)
        val summary = AccountingEngine.computeDashboardSummary(
            balances, transactions, emptyList(), emptyList(), emptyList(), emptyList(), emptyList()
        )
        assertEquals(0L, summary.availableCashBankPaise)
        assertEquals(0L, summary.totalIncomePaise)
        assertEquals(0L, summary.totalExpensePaise)
        assertEquals(0L, summary.totalDebtsPayablePaise)
        assertEquals(0L, summary.totalReceivablesPaise)
        assertEquals(0L, summary.netWorthPaise)
    }

    @Test
    fun duplicateTransactionPrevention_blocksAccidentalDoubleEntry() = runTest {
        repository.ensureInitialized()
        val bank = repository.getAllAccountsDirect().first { it.type == AccountType.BANK }
        val now = System.currentTimeMillis()

        val first = repository.addTransaction(
            type = TransactionType.EXPENSE,
            amountPaise = 450_00L,
            accountId = bank.id,
            dateMillis = now,
            note = "Lunch"
        )
        assertTrue(first is TransactionSaveResult.Success)

        val duplicate = repository.addTransaction(
            type = TransactionType.EXPENSE,
            amountPaise = 450_00L,
            accountId = bank.id,
            dateMillis = now,
            note = "Lunch"
        )
        assertTrue(duplicate is TransactionSaveResult.DuplicateDetected)
        assertEquals(1, repository.transactionsFlow.first().size)
    }

    @Test
    fun debtLoanEmiAndSavings_persistAndReconcileOnDelete() = runTest {
        repository.ensureInitialized()
        val accounts = repository.getAllAccountsDirect()
        val bank = accounts.first { it.type == AccountType.BANK }
        val savingsAcc = accounts.first { it.type == AccountType.SAVINGS }

        // Income ₹1,00,000 into Bank
        repository.addTransaction(TransactionType.INCOME, 1_00_000_00L, bank.id, allowDuplicate = true)

        // 1. Personal Debt Payable ₹10,000 -> repay ₹4,000
        val debtId = repository.addPersonalDebt("Kiran", DebtDirection.PAYABLE, 10_000_00L)
        repository.recordDebtSettlement(debtId, 4_000_00L, bank.id).getOrThrow()

        val debtAfter = repository.personalDebtsFlow.first().first { it.id == debtId }
        assertEquals(6_000_00L, debtAfter.outstandingPaise)

        // 2. Loan ₹1,20,000 @ 12% for 12m -> pay EMI #1
        val emiAmt = AccountingEngine.calculateMonthlyEmiPaise(1_20_000_00L, 12.0, 12)
        val loanId = repository.addLoan(
            name = "Car Loan",
            lenderName = "HDFC",
            loanType = LoanType.BANK_LOAN,
            principalPaise = 1_20_000_00L,
            annualInterestRate = 12.0,
            tenureMonths = 12,
            emiAmountPaise = emiAmt,
            dueDayOfMonth = 5,
            startDateMillis = System.currentTimeMillis()
        )
        val firstEmi = repository.getEmisForLoanDirect(loanId).first()
        repository.payEmiInstallment(firstEmi.id, bank.id).getOrThrow()

        val updatedLoan = repository.loansFlow.first().first { it.id == loanId }
        val paidEmi = repository.getEmisForLoanDirect(loanId).first()
        assertEquals(EmiStatus.PAID, paidEmi.status)
        assertEquals(1_200_00L, updatedLoan.totalInterestPaidPaise)
        assertEquals(1_20_000_00L - paidEmi.principalPaise, updatedLoan.principalOutstandingPaise)

        // 3. Savings Goal deposit ₹15,000 (Bank -> Savings Account)
        val goalId = repository.addSavingsGoal("Emergency", 50_000_00L, linkedAccountId = savingsAcc.id)
        repository.recordSavingsMovement(goalId, 15_000_00L, bank.id, savingsAcc.id, isDeposit = true).getOrThrow()

        val allTxs = repository.transactionsFlow.first()
        val balances = AccountingEngine.computeAccountBalances(repository.getAllAccountsDirect(), allTxs)
        val summary = AccountingEngine.computeDashboardSummary(
            balances,
            allTxs,
            repository.personalDebtsFlow.first(),
            repository.loansFlow.first(),
            repository.savingsGoalsFlow.first(),
            emptyList(),
            emptyList()
        )

        // Verify ZERO expenses were falsely added by debt repayment, EMI principal, or savings transfer!
        assertEquals(0L, summary.totalExpensePaise)
        assertEquals(1_00_000_00L, summary.totalIncomePaise)
        assertEquals(15_000_00L, summary.totalSavingsPaise)

        // Undo EMI payment and verify loan principal & EMI status revert cleanly
        repository.undoEmiPayment(paidEmi)
        val revertedLoan = repository.loansFlow.first().first { it.id == loanId }
        val revertedEmi = repository.getEmisForLoanDirect(loanId).first()
        assertEquals(EmiStatus.PENDING, revertedEmi.status)
        assertEquals(1_20_000_00L, revertedLoan.principalOutstandingPaise)
        assertEquals(0L, revertedLoan.totalInterestPaidPaise)
    }

    @Test
    fun backupExportAndRestoreJson_andCsvExport_roundTripLosslessly() = runTest {
        repository.ensureInitialized()
        val bank = repository.getAllAccountsDirect().first { it.type == AccountType.BANK }
        repository.addTransaction(
            type = TransactionType.INCOME,
            amountPaise = 42_000_00L,
            accountId = bank.id,
            note = "Salary, Nov",
            allowDuplicate = true
        )
        repository.addPersonalDebt("Meera", DebtDirection.RECEIVABLE, 5_500_00L)

        val backupJson = repository.exportBackupJson()
        val csv = repository.exportTransactionsCsv()
        assertTrue(csv.contains("\"Salary, Nov\""))
        assertTrue(csv.contains("42000.00"))

        // Wipe database completely and restore from JSON
        repository.resetToCleanZeroState()
        assertTrue(repository.transactionsFlow.first().isEmpty())

        val restoredCount = repository.importBackupJson(backupJson).getOrThrow()
        assertEquals(1, restoredCount)
        assertEquals(42_000_00L, repository.transactionsFlow.first().first().amountPaise)
        assertEquals("Meera", repository.personalDebtsFlow.first().first().personName)
    }
}
