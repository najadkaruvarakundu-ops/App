package com.example.data

import com.example.core.AccountingEngine
import com.example.core.DateUtils

/**
 * Provides clearly labelled sample INR financial data strictly on explicit user request.
 * Never loaded automatically on first launch.
 */
object DemoDataSeeder {

    suspend fun loadSampleDemoData(repository: MoneyMateRepository) {
        repository.resetToCleanZeroState()

        val accounts = repository.getAllAccountsDirect()
        val cash = accounts.first { it.type == AccountType.CASH }
        val bank = accounts.first { it.type == AccountType.BANK }
        val savingsAcc = accounts.first { it.type == AccountType.SAVINGS }

        val categories = repository.getAllCategoriesDirect()
        fun catId(name: String) = categories.firstOrNull { it.name.equals(name, ignoreCase = true) }?.id

        val now = System.currentTimeMillis()
        val d20 = DateUtils.shiftDays(now, -20)
        val d15 = DateUtils.shiftDays(now, -15)
        val d10 = DateUtils.shiftDays(now, -10)
        val d5 = DateUtils.shiftDays(now, -5)
        val d2 = DateUtils.shiftDays(now, -2)

        // 1. Income (Salary + Bonus)
        repository.addTransaction(
            type = TransactionType.INCOME,
            amountPaise = 65_000_00L, // ₹65,000
            accountId = bank.id,
            toAccountId = null,
            categoryId = catId("Salary"),
            dateMillis = d20,
            note = "[Demo] Monthly Salary",
            allowDuplicate = true
        )
        repository.addTransaction(
            type = TransactionType.INCOME,
            amountPaise = 8_500_00L, // ₹8,500
            accountId = bank.id,
            toAccountId = null,
            categoryId = catId("Bonus"),
            dateMillis = d15,
            note = "[Demo] Performance Bonus",
            allowDuplicate = true
        )

        // 2. Own Account Transfer (Bank -> Cash: NOT income/expense)
        repository.addTransaction(
            type = TransactionType.TRANSFER,
            amountPaise = 8_000_00L, // ₹8,000
            accountId = bank.id,
            toAccountId = cash.id,
            categoryId = null,
            dateMillis = d15,
            note = "[Demo] ATM Cash Withdrawal",
            allowDuplicate = true
        )

        // 3. Expenses (Rent, Food, Bills, Family Expenses)
        repository.addTransaction(
            type = TransactionType.EXPENSE,
            amountPaise = 14_000_00L, // ₹14,000
            accountId = bank.id,
            toAccountId = null,
            categoryId = catId("Rent"),
            dateMillis = d15,
            note = "[Demo] Apartment Rent",
            allowDuplicate = true
        )
        repository.addTransaction(
            type = TransactionType.EXPENSE,
            amountPaise = 2_450_00L, // ₹2,450
            accountId = cash.id,
            toAccountId = null,
            categoryId = catId("Food"),
            dateMillis = d10,
            note = "[Demo] Groceries & Dining",
            allowDuplicate = true
        )
        repository.addTransaction(
            type = TransactionType.EXPENSE,
            amountPaise = 1_850_00L, // ₹1,850
            accountId = bank.id,
            toAccountId = null,
            categoryId = catId("Bills"),
            dateMillis = d5,
            note = "[Demo] Electricity & Broadband",
            allowDuplicate = true
        )
        repository.addTransaction(
            type = TransactionType.EXPENSE,
            amountPaise = 5_200_00L, // ₹5,200
            accountId = bank.id,
            toAccountId = null,
            categoryId = catId("Family Expenses"),
            dateMillis = d5,
            note = "[Demo] Parents Medical & Groceries",
            isFamilyExpense = true,
            familyMember = "Parents",
            allowDuplicate = true
        )
        repository.addTransaction(
            type = TransactionType.EXPENSE,
            amountPaise = 1_600_00L, // ₹1,600
            accountId = cash.id,
            toAccountId = null,
            categoryId = catId("Family Expenses"),
            dateMillis = d2,
            note = "[Demo] Household Supplies",
            isFamilyExpense = true,
            familyMember = "Household",
            allowDuplicate = true
        )

        // 4. Personal Debt Payable + Partial Repayment (Not counted as expense!)
        val payableId = repository.addPersonalDebt(
            personName = "Rahul Verma (Demo)",
            direction = DebtDirection.PAYABLE,
            originalAmountPaise = 10_000_00L,
            dueDateMillis = DateUtils.shiftDays(now, 15),
            note = "[Demo] Borrowed for laptop repair"
        )
        repository.recordDebtSettlement(
            debtId = payableId,
            amountPaise = 3_000_00L,
            accountId = bank.id,
            dateMillis = d5,
            note = "[Demo] First repayment"
        )

        // 5. Receivable + Partial Receipt (Not counted as income!)
        val receivableId = repository.addPersonalDebt(
            personName = "Arjun Nair (Demo)",
            direction = DebtDirection.RECEIVABLE,
            originalAmountPaise = 6_000_00L,
            dueDateMillis = DateUtils.shiftDays(now, 10),
            note = "[Demo] Shared trip advance"
        )
        repository.recordDebtSettlement(
            debtId = receivableId,
            amountPaise = 2_000_00L,
            accountId = bank.id,
            dateMillis = d2,
            note = "[Demo] Partial UPI return"
        )

        // 6. Bank Loan + Auto EMI Schedule + Pay 1st EMI (Splits Principal & Interest!)
        val principal = 1_20_000_00L // ₹1,20,000
        val rate = 11.5
        val tenure = 12
        val emi = AccountingEngine.calculateMonthlyEmiPaise(principal, rate, tenure)
        val loanId = repository.addLoan(
            name = "Two-Wheeler Loan (Demo)",
            lenderName = "SBI Bank",
            loanType = LoanType.BANK_LOAN,
            principalPaise = principal,
            annualInterestRate = rate,
            tenureMonths = tenure,
            emiAmountPaise = emi,
            dueDayOfMonth = 5,
            startDateMillis = DateUtils.shiftMonths(now, -1),
            note = "[Demo] 12-month reducing balance loan"
        )
        val loanEmis = repository.getEmisForLoanDirect(loanId)
        loanEmis.firstOrNull()?.let { firstEmi ->
            repository.payEmiInstallment(
                emiId = firstEmi.id,
                accountId = bank.id,
                paidDateMillis = d10,
                note = "[Demo] EMI #1 Paid"
            )
        }

        // 7. Savings Goal + Deposit (Own-account transfer to Savings Account: NOT expense!)
        val goalId = repository.addSavingsGoal(
            name = "Emergency Fund (Demo)",
            targetAmountPaise = 1_00_000_00L,
            targetDateMillis = DateUtils.shiftMonths(now, 10),
            linkedAccountId = savingsAcc.id,
            note = "[Demo] 6 months backup fund"
        )
        repository.recordSavingsMovement(
            goalId = goalId,
            amountPaise = 10_000_00L,
            fromAccountId = bank.id,
            toAccountId = savingsAcc.id,
            isDeposit = true,
            dateMillis = d10,
            note = "[Demo] Monthly emergency transfer"
        )

        // 8. Assets & Liabilities
        repository.addAssetLiability(
            name = "Honda Activa Scooter (Demo)",
            kind = AssetLiabilityKind.ASSET,
            category = "Vehicle",
            valuePaise = 75_000_00L,
            note = "[Demo] Estimated resale value"
        )
        repository.addAssetLiability(
            name = "Credit Card Statement (Demo)",
            kind = AssetLiabilityKind.LIABILITY,
            category = "Credit Card",
            valuePaise = 4_500_00L,
            note = "[Demo] Due next month"
        )

        // 9. Investments
        repository.addInvestment(
            name = "Digital Gold 24K (Demo)",
            investmentType = InvestmentType.GOLD,
            investedPaise = 25_000_00L,
            currentValuePaise = 28_400_00L,
            purchaseDateMillis = DateUtils.shiftMonths(now, -6),
            note = "[Demo] 3.5g 24K gold"
        )
        repository.addInvestment(
            name = "Nifty 50 Index SIP (Demo)",
            investmentType = InvestmentType.MUTUAL_FUND,
            investedPaise = 40_000_00L,
            currentValuePaise = 44_800_00L,
            purchaseDateMillis = DateUtils.shiftMonths(now, -8),
            note = "[Demo] Monthly ₹5,000 SIP"
        )
    }
}
