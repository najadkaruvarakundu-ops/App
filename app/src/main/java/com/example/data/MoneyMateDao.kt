package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MoneyMateDao {

    // --- Accounts ---
    @Query("SELECT * FROM accounts ORDER BY id ASC")
    fun observeAccounts(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts ORDER BY id ASC")
    suspend fun getAllAccounts(): List<AccountEntity>

    @Query("SELECT * FROM accounts WHERE id = :id")
    suspend fun getAccountById(id: Long): AccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: AccountEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccounts(accounts: List<AccountEntity>)

    @Update
    suspend fun updateAccount(account: AccountEntity)

    @Delete
    suspend fun deleteAccount(account: AccountEntity)

    @Query("DELETE FROM accounts")
    suspend fun clearAccounts()

    // --- Categories ---
    @Query("SELECT * FROM categories ORDER BY type ASC, id ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY type ASC, id ASC")
    suspend fun getAllCategories(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<CategoryEntity>)

    @Update
    suspend fun updateCategory(category: CategoryEntity)

    @Delete
    suspend fun deleteCategory(category: CategoryEntity)

    @Query("DELETE FROM categories")
    suspend fun clearCategories()

    // --- Transactions ---
    @Query("SELECT * FROM transactions ORDER BY dateMillis DESC, id DESC")
    fun observeTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY dateMillis DESC, id DESC")
    suspend fun getAllTransactions(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getTransactionById(id: Long): TransactionEntity?

    @Query("SELECT COUNT(*) FROM transactions WHERE fingerprint = :fingerprint AND fingerprint != ''")
    suspend fun countTransactionsByFingerprint(fingerprint: String): Int

    @Query("SELECT COUNT(*) FROM transactions WHERE accountId = :accountId OR toAccountId = :accountId")
    suspend fun countTransactionsForAccount(accountId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(transactions: List<TransactionEntity>)

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    @Delete
    suspend fun deleteTransaction(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE linkedDebtId = :debtId")
    suspend fun deleteTransactionsByDebtId(debtId: Long)

    @Query("DELETE FROM transactions WHERE linkedLoanId = :loanId")
    suspend fun deleteTransactionsByLoanId(loanId: Long)

    @Query("DELETE FROM transactions WHERE linkedSavingsGoalId = :goalId")
    suspend fun deleteTransactionsBySavingsGoalId(goalId: Long)

    @Query("DELETE FROM transactions")
    suspend fun clearTransactions()

    // --- Personal Debts & Receivables ---
    @Query("SELECT * FROM personal_debts ORDER BY createdAt DESC")
    fun observePersonalDebts(): Flow<List<PersonalDebtEntity>>

    @Query("SELECT * FROM personal_debts ORDER BY createdAt DESC")
    suspend fun getAllPersonalDebts(): List<PersonalDebtEntity>

    @Query("SELECT * FROM personal_debts WHERE id = :id")
    suspend fun getPersonalDebtById(id: Long): PersonalDebtEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPersonalDebt(debt: PersonalDebtEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPersonalDebts(debts: List<PersonalDebtEntity>)

    @Update
    suspend fun updatePersonalDebt(debt: PersonalDebtEntity)

    @Delete
    suspend fun deletePersonalDebt(debt: PersonalDebtEntity)

    @Query("DELETE FROM personal_debts")
    suspend fun clearPersonalDebts()

    // --- Loans ---
    @Query("SELECT * FROM loans ORDER BY createdAt DESC")
    fun observeLoans(): Flow<List<LoanEntity>>

    @Query("SELECT * FROM loans ORDER BY createdAt DESC")
    suspend fun getAllLoans(): List<LoanEntity>

    @Query("SELECT * FROM loans WHERE id = :id")
    suspend fun getLoanById(id: Long): LoanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLoan(loan: LoanEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLoans(loans: List<LoanEntity>)

    @Update
    suspend fun updateLoan(loan: LoanEntity)

    @Delete
    suspend fun deleteLoan(loan: LoanEntity)

    @Query("DELETE FROM loans")
    suspend fun clearLoans()

    // --- EMI Installments ---
    @Query("SELECT * FROM emi_installments ORDER BY dueDateMillis ASC, installmentNumber ASC")
    fun observeEmiInstallments(): Flow<List<EmiInstallmentEntity>>

    @Query("SELECT * FROM emi_installments ORDER BY dueDateMillis ASC, installmentNumber ASC")
    suspend fun getAllEmiInstallments(): List<EmiInstallmentEntity>

    @Query("SELECT * FROM emi_installments WHERE loanId = :loanId ORDER BY installmentNumber ASC")
    suspend fun getEmiInstallmentsForLoan(loanId: Long): List<EmiInstallmentEntity>

    @Query("SELECT * FROM emi_installments WHERE id = :id")
    suspend fun getEmiById(id: Long): EmiInstallmentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEmiInstallment(emi: EmiInstallmentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEmiInstallments(emis: List<EmiInstallmentEntity>)

    @Update
    suspend fun updateEmiInstallment(emi: EmiInstallmentEntity)

    @Query("DELETE FROM emi_installments WHERE loanId = :loanId")
    suspend fun deleteEmiInstallmentsByLoanId(loanId: Long)

    @Query("DELETE FROM emi_installments")
    suspend fun clearEmiInstallments()

    // --- Savings Goals ---
    @Query("SELECT * FROM savings_goals ORDER BY createdAt DESC")
    fun observeSavingsGoals(): Flow<List<SavingsGoalEntity>>

    @Query("SELECT * FROM savings_goals ORDER BY createdAt DESC")
    suspend fun getAllSavingsGoals(): List<SavingsGoalEntity>

    @Query("SELECT * FROM savings_goals WHERE id = :id")
    suspend fun getSavingsGoalById(id: Long): SavingsGoalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavingsGoal(goal: SavingsGoalEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavingsGoals(goals: List<SavingsGoalEntity>)

    @Update
    suspend fun updateSavingsGoal(goal: SavingsGoalEntity)

    @Delete
    suspend fun deleteSavingsGoal(goal: SavingsGoalEntity)

    @Query("DELETE FROM savings_goals")
    suspend fun clearSavingsGoals()

    // --- Assets & Liabilities ---
    @Query("SELECT * FROM assets_liabilities ORDER BY createdAt DESC")
    fun observeAssetsLiabilities(): Flow<List<AssetLiabilityEntity>>

    @Query("SELECT * FROM assets_liabilities ORDER BY createdAt DESC")
    suspend fun getAllAssetsLiabilities(): List<AssetLiabilityEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAssetLiability(item: AssetLiabilityEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAssetsLiabilities(items: List<AssetLiabilityEntity>)

    @Update
    suspend fun updateAssetLiability(item: AssetLiabilityEntity)

    @Delete
    suspend fun deleteAssetLiability(item: AssetLiabilityEntity)

    @Query("DELETE FROM assets_liabilities")
    suspend fun clearAssetsLiabilities()

    // --- Investments ---
    @Query("SELECT * FROM investments ORDER BY createdAt DESC")
    fun observeInvestments(): Flow<List<InvestmentEntity>>

    @Query("SELECT * FROM investments ORDER BY createdAt DESC")
    suspend fun getAllInvestments(): List<InvestmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvestment(investment: InvestmentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvestments(investments: List<InvestmentEntity>)

    @Update
    suspend fun updateInvestment(investment: InvestmentEntity)

    @Delete
    suspend fun deleteInvestment(investment: InvestmentEntity)

    @Query("DELETE FROM investments")
    suspend fun clearInvestments()

    // --- Atomic Clear & Restore ---
    @Transaction
    suspend fun clearAllData() {
        clearEmiInstallments()
        clearTransactions()
        clearLoans()
        clearPersonalDebts()
        clearSavingsGoals()
        clearAssetsLiabilities()
        clearInvestments()
        clearCategories()
        clearAccounts()
    }

    @Transaction
    suspend fun replaceAllData(
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>,
        debts: List<PersonalDebtEntity>,
        loans: List<LoanEntity>,
        emis: List<EmiInstallmentEntity>,
        savingsGoals: List<SavingsGoalEntity>,
        assetsLiabilities: List<AssetLiabilityEntity>,
        investments: List<InvestmentEntity>
    ) {
        clearAllData()
        if (accounts.isNotEmpty()) insertAccounts(accounts)
        if (categories.isNotEmpty()) insertCategories(categories)
        if (debts.isNotEmpty()) insertPersonalDebts(debts)
        if (loans.isNotEmpty()) insertLoans(loans)
        if (savingsGoals.isNotEmpty()) insertSavingsGoals(savingsGoals)
        if (assetsLiabilities.isNotEmpty()) insertAssetsLiabilities(assetsLiabilities)
        if (investments.isNotEmpty()) insertInvestments(investments)
        if (transactions.isNotEmpty()) insertTransactions(transactions)
        if (emis.isNotEmpty()) insertEmiInstallments(emis)
    }
}
