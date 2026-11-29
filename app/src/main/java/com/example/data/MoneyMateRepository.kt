package com.example.data

import androidx.room.withTransaction
import com.example.core.AccountingEngine
import kotlinx.coroutines.flow.Flow

sealed class TransactionSaveResult {
    data class Success(val id: Long) : TransactionSaveResult()
    data object DuplicateDetected : TransactionSaveResult()
    data class Error(val message: String) : TransactionSaveResult()
}

class MoneyMateRepository(
    private val db: MoneyMateDatabase
) {
    private val dao: MoneyMateDao = db.moneyMateDao()

    val accountsFlow: Flow<List<AccountEntity>> = dao.observeAccounts()
    val categoriesFlow: Flow<List<CategoryEntity>> = dao.observeCategories()
    val transactionsFlow: Flow<List<TransactionEntity>> = dao.observeTransactions()
    val personalDebtsFlow: Flow<List<PersonalDebtEntity>> = dao.observePersonalDebts()
    val loansFlow: Flow<List<LoanEntity>> = dao.observeLoans()
    val emiInstallmentsFlow: Flow<List<EmiInstallmentEntity>> = dao.observeEmiInstallments()
    val savingsGoalsFlow: Flow<List<SavingsGoalEntity>> = dao.observeSavingsGoals()
    val assetsLiabilitiesFlow: Flow<List<AssetLiabilityEntity>> = dao.observeAssetsLiabilities()
    val investmentsFlow: Flow<List<InvestmentEntity>> = dao.observeInvestments()

    /**
     * Ensures zero-balance default accounts (Cash, Bank Account, Savings Account) and
     * standard Income/Expense categories exist on first run without fabricating any numbers.
     */
    suspend fun ensureInitialized() {
        db.withTransaction {
            if (dao.getAllAccounts().isEmpty()) {
                dao.insertAccounts(MoneyMateDatabase.defaultAccounts())
            }
            if (dao.getAllCategories().isEmpty()) {
                dao.insertCategories(MoneyMateDatabase.defaultCategories())
            }
        }
    }

    suspend fun getAllAccountsDirect(): List<AccountEntity> = dao.getAllAccounts()
    suspend fun getAllCategoriesDirect(): List<CategoryEntity> = dao.getAllCategories()
    suspend fun getEmisForLoanDirect(loanId: Long): List<EmiInstallmentEntity> = dao.getEmiInstallmentsForLoan(loanId)

    // --- Accounts CRUD ---
    suspend fun addAccount(name: String, type: String, openingBalancePaise: Long): Long {
        return dao.insertAccount(
            AccountEntity(
                name = name.trim(),
                type = type,
                openingBalancePaise = openingBalancePaise
            )
        )
    }

    suspend fun updateAccount(account: AccountEntity) {
        dao.updateAccount(account)
    }

    suspend fun deleteAccount(account: AccountEntity): Result<Unit> {
        val txCount = dao.countTransactionsForAccount(account.id)
        if (txCount > 0) {
            return Result.failure(
                IllegalStateException("Cannot delete '${account.name}' because $txCount transaction(s) use it. Delete or move those transactions first.")
            )
        }
        val all = dao.getAllAccounts()
        if (all.size <= 1) {
            return Result.failure(IllegalStateException("You must keep at least one account."))
        }
        dao.deleteAccount(account)
        return Result.success(Unit)
    }

    // --- Categories CRUD ---
    suspend fun addCategory(name: String, type: String, iconKey: String = "category", isFamilyDefault: Boolean = false): Long {
        return dao.insertCategory(
            CategoryEntity(
                name = name.trim(),
                type = type,
                iconKey = iconKey,
                isDefault = false,
                isFamilyDefault = isFamilyDefault
            )
        )
    }

    suspend fun updateCategory(category: CategoryEntity) {
        dao.updateCategory(category)
    }

    suspend fun deleteCategory(category: CategoryEntity) {
        dao.deleteCategory(category)
    }

    // --- Transactions CRUD with Duplicate Prevention & Atomic Reconciliation ---
    suspend fun addTransaction(
        type: String,
        amountPaise: Long,
        accountId: Long,
        toAccountId: Long? = null,
        categoryId: Long? = null,
        dateMillis: Long = System.currentTimeMillis(),
        note: String = "",
        isFamilyExpense: Boolean = false,
        familyMember: String = "",
        allowDuplicate: Boolean = false
    ): TransactionSaveResult {
        if (amountPaise <= 0L) return TransactionSaveResult.Error("Amount must be greater than ₹0.")
        if (type == TransactionType.TRANSFER && (toAccountId == null || toAccountId == accountId)) {
            return TransactionSaveResult.Error("Select two different accounts for a transfer.")
        }

        val fingerprint = AccountingEngine.buildTransactionFingerprint(
            type = type,
            amountPaise = amountPaise,
            accountId = accountId,
            toAccountId = toAccountId,
            categoryId = categoryId,
            dateMillis = dateMillis,
            note = note
        )

        if (!allowDuplicate && dao.countTransactionsByFingerprint(fingerprint) > 0) {
            return TransactionSaveResult.DuplicateDetected
        }

        val tx = TransactionEntity(
            type = type,
            amountPaise = amountPaise,
            accountId = accountId,
            toAccountId = toAccountId,
            categoryId = categoryId,
            dateMillis = dateMillis,
            note = note.trim(),
            isFamilyExpense = isFamilyExpense,
            familyMember = if (isFamilyExpense) familyMember.trim() else "",
            fingerprint = fingerprint
        )
        val id = dao.insertTransaction(tx)
        return TransactionSaveResult.Success(id)
    }

    suspend fun updateTransaction(updated: TransactionEntity): Result<Unit> {
        if (updated.amountPaise <= 0L) {
            return Result.failure(IllegalArgumentException("Amount must be greater than ₹0."))
        }
        return runCatching {
            db.withTransaction {
                val existing = dao.getTransactionById(updated.id)
                    ?: throw IllegalStateException("Transaction not found.")

                // Reconcile linked personal debt if amount changed
                val delta = updated.amountPaise - existing.amountPaise
                if (delta != 0L && existing.linkedDebtId != null) {
                    val debt = dao.getPersonalDebtById(existing.linkedDebtId)
                    if (debt != null && (existing.type == TransactionType.DEBT_REPAYMENT || existing.type == TransactionType.RECEIVABLE_RECEIPT)) {
                        val newPaid = (debt.paidAmountPaise + delta).coerceIn(0L, debt.originalAmountPaise)
                        dao.updatePersonalDebt(debt.copy(paidAmountPaise = newPaid))
                    }
                }

                // Reconcile linked savings goal if amount changed
                if (delta != 0L && existing.linkedSavingsGoalId != null) {
                    val goal = dao.getSavingsGoalById(existing.linkedSavingsGoalId)
                    if (goal != null) {
                        val newSaved = when (existing.type) {
                            TransactionType.SAVINGS_DEPOSIT -> (goal.savedAmountPaise + delta).coerceAtLeast(0L)
                            TransactionType.SAVINGS_WITHDRAWAL -> (goal.savedAmountPaise - delta).coerceAtLeast(0L)
                            else -> goal.savedAmountPaise
                        }
                        dao.updateSavingsGoal(goal.copy(savedAmountPaise = newSaved))
                    }
                }

                val newFingerprint = AccountingEngine.buildTransactionFingerprint(
                    type = updated.type,
                    amountPaise = updated.amountPaise,
                    accountId = updated.accountId,
                    toAccountId = updated.toAccountId,
                    categoryId = updated.categoryId,
                    dateMillis = updated.dateMillis,
                    note = updated.note
                )
                dao.updateTransaction(updated.copy(fingerprint = newFingerprint))
            }
        }
    }

    /**
     * Deletes a transaction and atomically reverses any linked debt repayment,
     * receivable receipt, EMI payment (loan principal/interest & EMI status),
     * or savings goal deposit/withdrawal.
     */
    suspend fun deleteTransaction(tx: TransactionEntity) {
        db.withTransaction {
            when (tx.type) {
                TransactionType.DEBT_REPAYMENT,
                TransactionType.RECEIVABLE_RECEIPT -> {
                    tx.linkedDebtId?.let { debtId ->
                        dao.getPersonalDebtById(debtId)?.let { debt ->
                            val newPaid = (debt.paidAmountPaise - tx.amountPaise).coerceAtLeast(0L)
                            dao.updatePersonalDebt(debt.copy(paidAmountPaise = newPaid))
                        }
                    }
                }

                TransactionType.EMI_PAYMENT -> {
                    tx.linkedLoanId?.let { loanId ->
                        dao.getLoanById(loanId)?.let { loan ->
                            dao.updateLoan(
                                loan.copy(
                                    principalOutstandingPaise = (loan.principalOutstandingPaise + tx.principalPaise)
                                        .coerceAtMost(loan.principalOriginalPaise),
                                    totalPrincipalPaidPaise = (loan.totalPrincipalPaidPaise - tx.principalPaise).coerceAtLeast(0L),
                                    totalInterestPaidPaise = (loan.totalInterestPaidPaise - tx.interestPaise).coerceAtLeast(0L)
                                )
                            )
                        }
                    }
                    tx.linkedEmiId?.let { emiId ->
                        dao.getEmiById(emiId)?.let { emi ->
                            dao.updateEmiInstallment(
                                emi.copy(
                                    status = EmiStatus.PENDING,
                                    paidDateMillis = null,
                                    paidAccountId = null,
                                    transactionId = null
                                )
                            )
                        }
                    }
                }

                TransactionType.SAVINGS_DEPOSIT -> {
                    tx.linkedSavingsGoalId?.let { goalId ->
                        dao.getSavingsGoalById(goalId)?.let { goal ->
                            dao.updateSavingsGoal(
                                goal.copy(savedAmountPaise = (goal.savedAmountPaise - tx.amountPaise).coerceAtLeast(0L))
                            )
                        }
                    }
                }

                TransactionType.SAVINGS_WITHDRAWAL -> {
                    tx.linkedSavingsGoalId?.let { goalId ->
                        dao.getSavingsGoalById(goalId)?.let { goal ->
                            dao.updateSavingsGoal(
                                goal.copy(savedAmountPaise = goal.savedAmountPaise + tx.amountPaise)
                            )
                        }
                    }
                }
            }
            dao.deleteTransaction(tx)
        }
    }

    // --- Personal Debts Payable & Receivables ---
    suspend fun addPersonalDebt(
        personName: String,
        direction: String,
        originalAmountPaise: Long,
        dueDateMillis: Long? = null,
        note: String = "",
        affectAccountId: Long? = null
    ): Long {
        return db.withTransaction {
            val debtId = dao.insertPersonalDebt(
                PersonalDebtEntity(
                    personName = personName.trim(),
                    direction = direction,
                    originalAmountPaise = originalAmountPaise,
                    paidAmountPaise = 0L,
                    dueDateMillis = dueDateMillis,
                    note = note.trim()
                )
            )
            // Optional: if user borrowed/lent right now from/to an account, record cash movement
            // without counting as income or expense!
            if (affectAccountId != null && originalAmountPaise > 0L) {
                val txType = if (direction == DebtDirection.PAYABLE) {
                    TransactionType.BORROW_MONEY
                } else {
                    TransactionType.LEND_MONEY
                }
                val defaultNote = if (direction == DebtDirection.PAYABLE) {
                    "Borrowed from ${personName.trim()}"
                } else {
                    "Lent to ${personName.trim()}"
                }
                dao.insertTransaction(
                    TransactionEntity(
                        type = txType,
                        amountPaise = originalAmountPaise,
                        accountId = affectAccountId,
                        dateMillis = System.currentTimeMillis(),
                        note = note.trim().ifBlank { defaultNote },
                        linkedDebtId = debtId
                    )
                )
            }
            debtId
        }
    }

    suspend fun updatePersonalDebt(debt: PersonalDebtEntity) {
        dao.updatePersonalDebt(debt)
    }

    suspend fun deletePersonalDebt(debt: PersonalDebtEntity) {
        db.withTransaction {
            dao.deleteTransactionsByDebtId(debt.id)
            dao.deletePersonalDebt(debt)
        }
    }

    /**
     * Records a repayment (for PAYABLE) or receipt (for RECEIVABLE).
     * - PAYABLE repayment reduces cash/bank balance & outstanding debt WITHOUT counting as an expense.
     * - RECEIVABLE receipt increases cash/bank balance & reduces receivables WITHOUT counting as income.
     */
    suspend fun recordDebtSettlement(
        debtId: Long,
        amountPaise: Long,
        accountId: Long,
        dateMillis: Long = System.currentTimeMillis(),
        note: String = ""
    ): Result<Long> {
        if (amountPaise <= 0L) return Result.failure(IllegalArgumentException("Amount must be greater than ₹0."))
        return runCatching {
            db.withTransaction {
                val debt = dao.getPersonalDebtById(debtId)
                    ?: throw IllegalStateException("Debt record not found.")
                if (amountPaise > debt.outstandingPaise) {
                    throw IllegalArgumentException("Amount exceeds outstanding balance.")
                }
                val updatedDebt = debt.copy(paidAmountPaise = debt.paidAmountPaise + amountPaise)
                dao.updatePersonalDebt(updatedDebt)

                val txType = if (debt.direction == DebtDirection.PAYABLE) {
                    TransactionType.DEBT_REPAYMENT
                } else {
                    TransactionType.RECEIVABLE_RECEIPT
                }
                val defaultNote = if (debt.direction == DebtDirection.PAYABLE) {
                    "Repaid to ${debt.personName}"
                } else {
                    "Received from ${debt.personName}"
                }
                dao.insertTransaction(
                    TransactionEntity(
                        type = txType,
                        amountPaise = amountPaise,
                        accountId = accountId,
                        dateMillis = dateMillis,
                        note = note.trim().ifBlank { defaultNote },
                        linkedDebtId = debtId
                    )
                )
            }
        }
    }

    // --- Loans & EMI Manager ---
    suspend fun addLoan(
        name: String,
        lenderName: String,
        loanType: String,
        principalPaise: Long,
        annualInterestRate: Double,
        tenureMonths: Int,
        emiAmountPaise: Long,
        dueDayOfMonth: Int,
        startDateMillis: Long,
        note: String = ""
    ): Long {
        return db.withTransaction {
            val effectiveEmi = if (emiAmountPaise > 0L) {
                emiAmountPaise
            } else {
                AccountingEngine.calculateMonthlyEmiPaise(principalPaise, annualInterestRate, tenureMonths)
            }
            val loanId = dao.insertLoan(
                LoanEntity(
                    name = name.trim(),
                    lenderName = lenderName.trim(),
                    loanType = loanType,
                    principalOriginalPaise = principalPaise,
                    annualInterestRate = annualInterestRate,
                    tenureMonths = tenureMonths,
                    emiAmountPaise = effectiveEmi,
                    dueDayOfMonth = dueDayOfMonth.coerceIn(1, 28),
                    startDateMillis = startDateMillis,
                    principalOutstandingPaise = principalPaise,
                    totalPrincipalPaidPaise = 0L,
                    totalInterestPaidPaise = 0L,
                    note = note.trim()
                )
            )
            val schedule = AccountingEngine.generateEmiSchedule(
                loanId = loanId,
                principalPaise = principalPaise,
                annualInterestRate = annualInterestRate,
                tenureMonths = tenureMonths,
                emiAmountPaise = effectiveEmi,
                startDateMillis = startDateMillis,
                dueDayOfMonth = dueDayOfMonth.coerceIn(1, 28)
            )
            if (schedule.isNotEmpty()) {
                dao.insertEmiInstallments(schedule)
            }
            loanId
        }
    }

    suspend fun updateLoan(loan: LoanEntity) {
        dao.updateLoan(loan)
    }

    suspend fun deleteLoan(loan: LoanEntity) {
        db.withTransaction {
            dao.deleteTransactionsByLoanId(loan.id)
            dao.deleteEmiInstallmentsByLoanId(loan.id)
            dao.deleteLoan(loan)
        }
    }

    /**
     * Pays a pending EMI installment atomically:
     * - Separates Principal and Interest components accurately.
     * - Reduces source account balance by total EMI (principal + interest).
     * - Reduces loan principalOutstanding ONLY by the principal component.
     * - Increments loan totalPrincipalPaid and totalInterestPaid.
     * - Marks EMI status as PAID and links the single EMI_PAYMENT transaction.
     */
    suspend fun payEmiInstallment(
        emiId: Long,
        accountId: Long,
        paidDateMillis: Long = System.currentTimeMillis(),
        overridePrincipalPaise: Long? = null,
        overrideInterestPaise: Long? = null,
        note: String = ""
    ): Result<Long> {
        return runCatching {
            db.withTransaction {
                val emi = dao.getEmiById(emiId)
                    ?: throw IllegalStateException("EMI installment not found.")
                if (emi.status == EmiStatus.PAID) {
                    throw IllegalStateException("This EMI is already marked as paid.")
                }
                val loan = dao.getLoanById(emi.loanId)
                    ?: throw IllegalStateException("Linked loan not found.")

                val split = if (overridePrincipalPaise != null && overrideInterestPaise != null) {
                    val p = overridePrincipalPaise.coerceIn(0L, loan.principalOutstandingPaise)
                    val i = overrideInterestPaise.coerceAtLeast(0L)
                    com.example.core.EmiSplit(p + i, p, i)
                } else {
                    AccountingEngine.splitEmiPayment(
                        principalOutstandingPaise = loan.principalOutstandingPaise,
                        annualInterestRate = loan.annualInterestRate,
                        scheduledEmiPaise = emi.emiAmountPaise
                    )
                }

                if (split.totalEmiPaise <= 0L) {
                    throw IllegalArgumentException("EMI amount must be greater than ₹0.")
                }

                val txNote = note.trim().ifBlank {
                    "${loan.name} — EMI #${emi.installmentNumber}"
                }

                val txId = dao.insertTransaction(
                    TransactionEntity(
                        type = TransactionType.EMI_PAYMENT,
                        amountPaise = split.totalEmiPaise,
                        accountId = accountId,
                        dateMillis = paidDateMillis,
                        note = txNote,
                        linkedLoanId = loan.id,
                        linkedEmiId = emi.id,
                        principalPaise = split.principalPaise,
                        interestPaise = split.interestPaise
                    )
                )

                dao.updateLoan(
                    loan.copy(
                        principalOutstandingPaise = (loan.principalOutstandingPaise - split.principalPaise).coerceAtLeast(0L),
                        totalPrincipalPaidPaise = loan.totalPrincipalPaidPaise + split.principalPaise,
                        totalInterestPaidPaise = loan.totalInterestPaidPaise + split.interestPaise
                    )
                )

                dao.updateEmiInstallment(
                    emi.copy(
                        emiAmountPaise = split.totalEmiPaise,
                        principalPaise = split.principalPaise,
                        interestPaise = split.interestPaise,
                        status = EmiStatus.PAID,
                        paidDateMillis = paidDateMillis,
                        paidAccountId = accountId,
                        transactionId = txId
                    )
                )

                txId
            }
        }
    }

    suspend fun undoEmiPayment(emi: EmiInstallmentEntity) {
        val txId = emi.transactionId ?: return
        val tx = dao.getTransactionById(txId) ?: return
        deleteTransaction(tx)
    }

    // --- Savings Goals ---
    suspend fun addSavingsGoal(
        name: String,
        targetAmountPaise: Long,
        targetDateMillis: Long? = null,
        linkedAccountId: Long? = null,
        note: String = ""
    ): Long {
        return dao.insertSavingsGoal(
            SavingsGoalEntity(
                name = name.trim(),
                targetAmountPaise = targetAmountPaise,
                savedAmountPaise = 0L,
                targetDateMillis = targetDateMillis,
                linkedAccountId = linkedAccountId,
                note = note.trim()
            )
        )
    }

    suspend fun updateSavingsGoal(goal: SavingsGoalEntity) {
        dao.updateSavingsGoal(goal)
    }

    suspend fun deleteSavingsGoal(goal: SavingsGoalEntity) {
        db.withTransaction {
            dao.deleteTransactionsBySavingsGoalId(goal.id)
            dao.deleteSavingsGoal(goal)
        }
    }

    /**
     * Savings Deposit / Withdrawal between user's own accounts.
     * NEVER counted as income or expense!
     */
    suspend fun recordSavingsMovement(
        goalId: Long,
        amountPaise: Long,
        fromAccountId: Long,
        toAccountId: Long?,
        isDeposit: Boolean,
        dateMillis: Long = System.currentTimeMillis(),
        note: String = ""
    ): Result<Long> {
        if (amountPaise <= 0L) return Result.failure(IllegalArgumentException("Amount must be greater than ₹0."))
        return runCatching {
            db.withTransaction {
                val goal = dao.getSavingsGoalById(goalId)
                    ?: throw IllegalStateException("Savings goal not found.")
                if (!isDeposit && amountPaise > goal.savedAmountPaise) {
                    throw IllegalArgumentException("Withdrawal exceeds saved goal amount.")
                }
                val newSaved = if (isDeposit) {
                    goal.savedAmountPaise + amountPaise
                } else {
                    (goal.savedAmountPaise - amountPaise).coerceAtLeast(0L)
                }
                dao.updateSavingsGoal(goal.copy(savedAmountPaise = newSaved))

                val txType = if (isDeposit) {
                    TransactionType.SAVINGS_DEPOSIT
                } else {
                    TransactionType.SAVINGS_WITHDRAWAL
                }
                val defaultNote = if (isDeposit) {
                    "Deposit to ${goal.name}"
                } else {
                    "Withdrawal from ${goal.name}"
                }

                // For deposit: fromAccount -> toAccount (e.g. Bank -> Savings Account).
                // For withdrawal: fromAccount (Savings Account) -> toAccount (Bank/Cash).
                val effectiveTo = if (toAccountId != null && toAccountId != fromAccountId) toAccountId else null

                dao.insertTransaction(
                    TransactionEntity(
                        type = txType,
                        amountPaise = amountPaise,
                        accountId = fromAccountId,
                        toAccountId = effectiveTo,
                        dateMillis = dateMillis,
                        note = note.trim().ifBlank { defaultNote },
                        linkedSavingsGoalId = goalId
                    )
                )
            }
        }
    }

    // --- Assets & Liabilities ---
    suspend fun addAssetLiability(
        name: String,
        kind: String,
        category: String,
        valuePaise: Long,
        dateMillis: Long = System.currentTimeMillis(),
        note: String = ""
    ): Long {
        return dao.insertAssetLiability(
            AssetLiabilityEntity(
                name = name.trim(),
                kind = kind,
                category = category.trim(),
                valuePaise = valuePaise,
                dateMillis = dateMillis,
                note = note.trim()
            )
        )
    }

    suspend fun updateAssetLiability(item: AssetLiabilityEntity) {
        dao.updateAssetLiability(item)
    }

    suspend fun deleteAssetLiability(item: AssetLiabilityEntity) {
        dao.deleteAssetLiability(item)
    }

    // --- Investments ---
    suspend fun addInvestment(
        name: String,
        investmentType: String,
        investedPaise: Long,
        currentValuePaise: Long,
        purchaseDateMillis: Long = System.currentTimeMillis(),
        note: String = ""
    ): Long {
        return dao.insertInvestment(
            InvestmentEntity(
                name = name.trim(),
                investmentType = investmentType,
                investedPaise = investedPaise,
                currentValuePaise = currentValuePaise,
                purchaseDateMillis = purchaseDateMillis,
                note = note.trim()
            )
        )
    }

    suspend fun updateInvestment(investment: InvestmentEntity) {
        dao.updateInvestment(investment)
    }

    suspend fun deleteInvestment(investment: InvestmentEntity) {
        dao.deleteInvestment(investment)
    }

    // --- Backup, Restore & Reset ---
    suspend fun exportBackupJson(): String {
        val payload = BackupPayload(
            accounts = dao.getAllAccounts(),
            categories = dao.getAllCategories(),
            transactions = dao.getAllTransactions(),
            personalDebts = dao.getAllPersonalDebts(),
            loans = dao.getAllLoans(),
            emiInstallments = dao.getAllEmiInstallments(),
            savingsGoals = dao.getAllSavingsGoals(),
            assetsLiabilities = dao.getAllAssetsLiabilities(),
            investments = dao.getAllInvestments()
        )
        return BackupManager.exportToJson(payload)
    }

    suspend fun importBackupJson(jsonText: String): Result<Int> {
        return runCatching {
            val payload = BackupManager.parseFromJson(jsonText)
            dao.replaceAllData(
                accounts = payload.accounts,
                categories = payload.categories,
                transactions = payload.transactions,
                debts = payload.personalDebts,
                loans = payload.loans,
                emis = payload.emiInstallments,
                savingsGoals = payload.savingsGoals,
                assetsLiabilities = payload.assetsLiabilities,
                investments = payload.investments
            )
            payload.transactions.size
        }
    }

    suspend fun exportTransactionsCsv(): String {
        return BackupManager.exportTransactionsToCsv(
            transactions = dao.getAllTransactions(),
            accounts = dao.getAllAccounts(),
            categories = dao.getAllCategories()
        )
    }

    suspend fun resetToCleanZeroState() {
        db.withTransaction {
            dao.clearAllData()
            dao.insertAccounts(MoneyMateDatabase.defaultAccounts())
            dao.insertCategories(MoneyMateDatabase.defaultCategories())
        }
    }
}
