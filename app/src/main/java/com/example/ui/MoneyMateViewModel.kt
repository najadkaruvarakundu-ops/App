package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AccountWithBalance
import com.example.core.AccountingEngine
import com.example.core.DashboardSummary
import com.example.core.PinSecurityManager
import com.example.data.AccountEntity
import com.example.data.AssetLiabilityEntity
import com.example.data.CategoryEntity
import com.example.data.DemoDataSeeder
import com.example.data.EmiInstallmentEntity
import com.example.data.InvestmentEntity
import com.example.data.LoanEntity
import com.example.data.MoneyMateDatabase
import com.example.data.MoneyMateRepository
import com.example.data.PersonalDebtEntity
import com.example.data.SavingsGoalEntity
import com.example.data.TransactionEntity
import com.example.data.TransactionSaveResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PendingTransactionDraft(
    val type: String,
    val amountPaise: Long,
    val accountId: Long,
    val toAccountId: Long?,
    val categoryId: Long?,
    val dateMillis: Long,
    val note: String,
    val isFamilyExpense: Boolean,
    val familyMember: String
)

data class MoneyMateUiState(
    val isLoaded: Boolean = false,
    val accounts: List<AccountWithBalance> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val personalDebts: List<PersonalDebtEntity> = emptyList(),
    val loans: List<LoanEntity> = emptyList(),
    val emiInstallments: List<EmiInstallmentEntity> = emptyList(),
    val savingsGoals: List<SavingsGoalEntity> = emptyList(),
    val assetsLiabilities: List<AssetLiabilityEntity> = emptyList(),
    val investments: List<InvestmentEntity> = emptyList(),
    val dashboard: DashboardSummary = DashboardSummary(),
    val isPinEnabled: Boolean = false,
    val isDemoModeActive: Boolean = false
)

class MoneyMateViewModel(application: Application) : AndroidViewModel(application) {

    private val database = MoneyMateDatabase.getInstance(application)
    val repository = MoneyMateRepository(database)
    private val pinManager = PinSecurityManager(application)

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _pinError = MutableStateFlow<String?>(null)
    val pinError: StateFlow<String?> = _pinError.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _pendingDuplicateDraft = MutableStateFlow<PendingTransactionDraft?>(null)
    val pendingDuplicateDraft: StateFlow<PendingTransactionDraft?> = _pendingDuplicateDraft.asStateFlow()

    private val coreLedgerFlow = combine(
        repository.accountsFlow,
        repository.categoriesFlow,
        repository.transactionsFlow,
        repository.personalDebtsFlow,
        repository.loansFlow
    ) { accounts, categories, transactions, debts, loans ->
        CoreLedgerBundle(accounts, categories, transactions, debts, loans)
    }

    private val wealthFlow = combine(
        repository.emiInstallmentsFlow,
        repository.savingsGoalsFlow,
        repository.assetsLiabilitiesFlow,
        repository.investmentsFlow,
        pinManager.isPinEnabledFlow,
        pinManager.isDemoModeActiveFlow
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        WealthBundle(
            emis = arr[0] as List<EmiInstallmentEntity>,
            goals = arr[1] as List<SavingsGoalEntity>,
            assetsLiabilities = arr[2] as List<AssetLiabilityEntity>,
            investments = arr[3] as List<InvestmentEntity>,
            pinEnabled = arr[4] as Boolean,
            demoActive = arr[5] as Boolean
        )
    }

    val uiState: StateFlow<MoneyMateUiState> = combine(coreLedgerFlow, wealthFlow) { core, wealth ->
        val accountsWithBalances = AccountingEngine.computeAccountBalances(core.accounts, core.transactions)
        val summary = AccountingEngine.computeDashboardSummary(
            accountsWithBalances = accountsWithBalances,
            transactions = core.transactions,
            debts = core.debts,
            loans = core.loans,
            savingsGoals = wealth.goals,
            assetsLiabilities = wealth.assetsLiabilities,
            investments = wealth.investments
        )
        MoneyMateUiState(
            isLoaded = true,
            accounts = accountsWithBalances,
            categories = core.categories,
            transactions = core.transactions,
            personalDebts = core.debts,
            loans = core.loans,
            emiInstallments = wealth.emis,
            savingsGoals = wealth.goals,
            assetsLiabilities = wealth.assetsLiabilities,
            investments = wealth.investments,
            dashboard = summary,
            isPinEnabled = wealth.pinEnabled,
            isDemoModeActive = wealth.demoActive
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MoneyMateUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    private fun postMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    // --- PIN Lock ---
    fun verifyPin(pin: String) {
        viewModelScope.launch {
            if (pinManager.verifyPin(pin)) {
                _pinError.value = null
                _isUnlocked.value = true
            } else {
                _pinError.value = "Incorrect PIN. Please try again."
            }
        }
    }

    fun clearPinError() {
        _pinError.value = null
    }

    fun setupPin(newPin: String) {
        viewModelScope.launch {
            runCatching {
                pinManager.enablePin(newPin)
                _isUnlocked.value = true
                postMessage("4-digit PIN lock enabled.")
            }.onFailure {
                postMessage(it.message ?: "Could not set PIN.")
            }
        }
    }

    fun disablePin() {
        viewModelScope.launch {
            pinManager.disablePin()
            _isUnlocked.value = true
            postMessage("PIN lock disabled.")
        }
    }

    // --- Accounts ---
    fun addAccount(name: String, type: String, openingBalancePaise: Long) {
        viewModelScope.launch {
            if (name.isBlank()) {
                postMessage("Enter an account name.")
                return@launch
            }
            repository.addAccount(name, type, openingBalancePaise)
            postMessage("Account '$name' added.")
        }
    }

    fun updateAccount(account: AccountEntity) {
        viewModelScope.launch {
            repository.updateAccount(account)
            postMessage("Account updated.")
        }
    }

    fun deleteAccount(account: AccountEntity) {
        viewModelScope.launch {
            repository.deleteAccount(account)
                .onSuccess { postMessage("Account deleted.") }
                .onFailure { postMessage(it.message ?: "Unable to delete account.") }
        }
    }

    // --- Categories ---
    fun addCategory(name: String, type: String, isFamilyDefault: Boolean = false) {
        viewModelScope.launch {
            if (name.isBlank()) {
                postMessage("Enter a category name.")
                return@launch
            }
            repository.addCategory(name, type, isFamilyDefault = isFamilyDefault)
            postMessage("Category '$name' created.")
        }
    }

    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch {
            repository.deleteCategory(category)
            postMessage("Category deleted.")
        }
    }

    // --- Transactions ---
    fun saveTransaction(
        type: String,
        amountPaise: Long,
        accountId: Long,
        toAccountId: Long?,
        categoryId: Long?,
        dateMillis: Long,
        note: String,
        isFamilyExpense: Boolean,
        familyMember: String,
        allowDuplicate: Boolean = false,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            when (
                val result = repository.addTransaction(
                    type = type,
                    amountPaise = amountPaise,
                    accountId = accountId,
                    toAccountId = toAccountId,
                    categoryId = categoryId,
                    dateMillis = dateMillis,
                    note = note,
                    isFamilyExpense = isFamilyExpense,
                    familyMember = familyMember,
                    allowDuplicate = allowDuplicate
                )
            ) {
                is TransactionSaveResult.Success -> {
                    _pendingDuplicateDraft.value = null
                    postMessage("Transaction saved.")
                    onSaved()
                }
                is TransactionSaveResult.DuplicateDetected -> {
                    _pendingDuplicateDraft.value = PendingTransactionDraft(
                        type = type,
                        amountPaise = amountPaise,
                        accountId = accountId,
                        toAccountId = toAccountId,
                        categoryId = categoryId,
                        dateMillis = dateMillis,
                        note = note,
                        isFamilyExpense = isFamilyExpense,
                        familyMember = familyMember
                    )
                }
                is TransactionSaveResult.Error -> {
                    postMessage(result.message)
                }
            }
        }
    }

    fun confirmSaveDuplicateTransaction() {
        val draft = _pendingDuplicateDraft.value ?: return
        saveTransaction(
            type = draft.type,
            amountPaise = draft.amountPaise,
            accountId = draft.accountId,
            toAccountId = draft.toAccountId,
            categoryId = draft.categoryId,
            dateMillis = draft.dateMillis,
            note = draft.note,
            isFamilyExpense = draft.isFamilyExpense,
            familyMember = draft.familyMember,
            allowDuplicate = true
        )
    }

    fun dismissDuplicateWarning() {
        _pendingDuplicateDraft.value = null
    }

    fun updateTransaction(tx: TransactionEntity, onUpdated: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateTransaction(tx)
                .onSuccess {
                    postMessage("Transaction updated.")
                    onUpdated()
                }
                .onFailure { postMessage(it.message ?: "Update failed.") }
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            repository.deleteTransaction(tx)
            postMessage("Transaction deleted and balances reconciled.")
        }
    }

    // --- Personal Debts & Receivables ---
    fun addPersonalDebt(
        personName: String,
        direction: String,
        originalAmountPaise: Long,
        dueDateMillis: Long?,
        note: String,
        affectAccountId: Long? = null
    ) {
        viewModelScope.launch {
            repository.addPersonalDebt(personName, direction, originalAmountPaise, dueDateMillis, note, affectAccountId)
            postMessage("Record saved for $personName.")
        }
    }

    fun updatePersonalDebt(debt: PersonalDebtEntity) {
        viewModelScope.launch {
            repository.updatePersonalDebt(debt)
            postMessage("Record updated.")
        }
    }

    fun deletePersonalDebt(debt: PersonalDebtEntity) {
        viewModelScope.launch {
            repository.deletePersonalDebt(debt)
            postMessage("Debt record deleted.")
        }
    }

    fun recordDebtSettlement(
        debtId: Long,
        amountPaise: Long,
        accountId: Long,
        dateMillis: Long,
        note: String
    ) {
        viewModelScope.launch {
            repository.recordDebtSettlement(debtId, amountPaise, accountId, dateMillis, note)
                .onSuccess { postMessage("Payment recorded and balance updated.") }
                .onFailure { postMessage(it.message ?: "Failed to record payment.") }
        }
    }

    // --- Loans & EMI ---
    fun addLoan(
        name: String,
        lenderName: String,
        loanType: String,
        principalPaise: Long,
        annualInterestRate: Double,
        tenureMonths: Int,
        emiAmountPaise: Long,
        dueDayOfMonth: Int,
        startDateMillis: Long,
        note: String
    ) {
        viewModelScope.launch {
            repository.addLoan(
                name, lenderName, loanType, principalPaise, annualInterestRate,
                tenureMonths, emiAmountPaise, dueDayOfMonth, startDateMillis, note
            )
            postMessage("Loan '$name' & EMI schedule created.")
        }
    }

    fun updateLoan(loan: LoanEntity) {
        viewModelScope.launch {
            repository.updateLoan(loan)
            postMessage("Loan updated.")
        }
    }

    fun deleteLoan(loan: LoanEntity) {
        viewModelScope.launch {
            repository.deleteLoan(loan)
            postMessage("Loan and EMI schedule deleted.")
        }
    }

    fun payEmi(
        emiId: Long,
        accountId: Long,
        paidDateMillis: Long,
        overridePrincipalPaise: Long? = null,
        overrideInterestPaise: Long? = null,
        note: String = ""
    ) {
        viewModelScope.launch {
            repository.payEmiInstallment(
                emiId = emiId,
                accountId = accountId,
                paidDateMillis = paidDateMillis,
                overridePrincipalPaise = overridePrincipalPaise,
                overrideInterestPaise = overrideInterestPaise,
                note = note
            ).onSuccess {
                postMessage("EMI paid! Loan principal & account balance updated.")
            }.onFailure {
                postMessage(it.message ?: "Could not pay EMI.")
            }
        }
    }

    fun undoEmiPayment(emi: EmiInstallmentEntity) {
        viewModelScope.launch {
            repository.undoEmiPayment(emi)
            postMessage("EMI payment reverted to Pending.")
        }
    }

    // --- Savings Goals ---
    fun addSavingsGoal(
        name: String,
        targetAmountPaise: Long,
        targetDateMillis: Long?,
        linkedAccountId: Long?,
        note: String
    ) {
        viewModelScope.launch {
            repository.addSavingsGoal(name, targetAmountPaise, targetDateMillis, linkedAccountId, note)
            postMessage("Savings goal '$name' created.")
        }
    }

    fun updateSavingsGoal(goal: SavingsGoalEntity) {
        viewModelScope.launch {
            repository.updateSavingsGoal(goal)
            postMessage("Savings goal updated.")
        }
    }

    fun deleteSavingsGoal(goal: SavingsGoalEntity) {
        viewModelScope.launch {
            repository.deleteSavingsGoal(goal)
            postMessage("Savings goal deleted.")
        }
    }

    fun recordSavingsMovement(
        goalId: Long,
        amountPaise: Long,
        fromAccountId: Long,
        toAccountId: Long?,
        isDeposit: Boolean,
        dateMillis: Long,
        note: String
    ) {
        viewModelScope.launch {
            repository.recordSavingsMovement(goalId, amountPaise, fromAccountId, toAccountId, isDeposit, dateMillis, note)
                .onSuccess {
                    postMessage(if (isDeposit) "Saved! Transferred without counting as expense." else "Withdrawal recorded.")
                }
                .onFailure { postMessage(it.message ?: "Failed to update savings.") }
        }
    }

    // --- Assets & Liabilities ---
    fun addAssetLiability(name: String, kind: String, category: String, valuePaise: Long, note: String) {
        viewModelScope.launch {
            repository.addAssetLiability(name, kind, category, valuePaise, note = note)
            postMessage("Saved '$name'.")
        }
    }

    fun updateAssetLiability(item: AssetLiabilityEntity) {
        viewModelScope.launch {
            repository.updateAssetLiability(item)
            postMessage("Updated '${item.name}'.")
        }
    }

    fun deleteAssetLiability(item: AssetLiabilityEntity) {
        viewModelScope.launch {
            repository.deleteAssetLiability(item)
            postMessage("Deleted '${item.name}'.")
        }
    }

    // --- Investments ---
    fun addInvestment(
        name: String,
        investmentType: String,
        investedPaise: Long,
        currentValuePaise: Long,
        purchaseDateMillis: Long,
        note: String
    ) {
        viewModelScope.launch {
            repository.addInvestment(name, investmentType, investedPaise, currentValuePaise, purchaseDateMillis, note)
            postMessage("Investment '$name' saved.")
        }
    }

    fun updateInvestment(investment: InvestmentEntity) {
        viewModelScope.launch {
            repository.updateInvestment(investment)
            postMessage("Investment updated.")
        }
    }

    fun deleteInvestment(investment: InvestmentEntity) {
        viewModelScope.launch {
            repository.deleteInvestment(investment)
            postMessage("Investment deleted.")
        }
    }

    // --- Demo Data & Reset ---
    fun loadDemoData() {
        viewModelScope.launch {
            DemoDataSeeder.loadSampleDemoData(repository)
            pinManager.setDemoModeActive(true)
            postMessage("Sample Demo Data loaded. You can remove it anytime from Settings.")
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            repository.resetToCleanZeroState()
            pinManager.setDemoModeActive(false)
            postMessage("All data cleared. Balances reset to ₹0.")
        }
    }

    // --- SAF JSON Backup / Restore & CSV Export ---
    fun exportJsonBackupToUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val json = repository.exportBackupJson()
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: throw IllegalStateException("Could not open file for writing.")
                }
            }.onSuccess {
                postMessage("JSON backup exported successfully.")
            }.onFailure {
                postMessage("Export failed: ${it.message}")
            }
        }
    }

    fun importJsonBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val jsonText = withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: throw IllegalStateException("Could not read selected file.")
                }
                val count = repository.importBackupJson(jsonText).getOrThrow()
                pinManager.setDemoModeActive(false)
                count
            }.onSuccess { count ->
                postMessage("Backup restored! ($count transactions loaded)")
            }.onFailure {
                postMessage("Restore failed: ${it.message}")
            }
        }
    }

    fun exportCsvTransactionsToUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val csv = repository.exportTransactionsCsv()
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: throw IllegalStateException("Could not open CSV file for writing.")
                }
            }.onSuccess {
                postMessage("Transactions CSV exported successfully.")
            }.onFailure {
                postMessage("CSV export failed: ${it.message}")
            }
        }
    }

    private data class CoreLedgerBundle(
        val accounts: List<AccountEntity>,
        val categories: List<CategoryEntity>,
        val transactions: List<TransactionEntity>,
        val debts: List<PersonalDebtEntity>,
        val loans: List<LoanEntity>
    )

    private data class WealthBundle(
        val emis: List<EmiInstallmentEntity>,
        val goals: List<SavingsGoalEntity>,
        val assetsLiabilities: List<AssetLiabilityEntity>,
        val investments: List<InvestmentEntity>,
        val pinEnabled: Boolean,
        val demoActive: Boolean
    )
}
