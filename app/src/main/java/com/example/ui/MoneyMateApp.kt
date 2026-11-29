package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.InrFormatter
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.ui.components.CalculatorModalSheet
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.GlassBackdrop
import com.example.ui.components.GlassBottomNavContainer
import com.example.ui.screens.AddEditTransactionSheet
import com.example.ui.screens.AssetsLiabilitiesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DebtsLoansEmiScreen
import com.example.ui.screens.InvestmentsScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SavingsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.theme.AmberGold
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

private enum class MainTab(
    val route: String,
    val label: String,
    val filledIcon: ImageVector,
    val outlinedIcon: ImageVector
) {
    HOME("home", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    TRANSACTIONS("transactions", "Transactions", Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong),
    DEBTS("debts", "Debts", Icons.Filled.AccountBalance, Icons.Outlined.AccountBalance),
    REPORTS("reports", "Reports", Icons.Filled.BarChart, Icons.Outlined.BarChart),
    SETTINGS("settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
}

private enum class WealthSubScreen {
    SAVINGS,
    ASSETS_LIABILITIES,
    INVESTMENTS
}

@Composable
fun MoneyMateApp(
    viewModel: MoneyMateViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isUnlocked by viewModel.isUnlocked.collectAsStateWithLifecycle()
    val pinError by viewModel.pinError.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val pendingDuplicate by viewModel.pendingDuplicateDraft.collectAsStateWithLifecycle()

    if (state.isLoaded && state.isPinEnabled && !isUnlocked) {
        PinLockScreen(
            errorMessage = pinError,
            onSubmitPin = viewModel::verifyPin,
            onClearError = viewModel::clearPinError
        )
        return
    }

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var activeSubScreen by remember { mutableStateOf<WealthSubScreen?>(null) }

    var showTransactionSheet by remember { mutableStateOf(false) }
    var txInitialType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var showStandaloneCalculator by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    GlassBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = ObsidianElevated,
                        contentColor = TextPrimary,
                        actionColor = EmeraldMint,
                        shape = RoundedCornerShape(16.dp)
                    )
                }
            },
            floatingActionButton = {
                if (activeSubScreen == null && (currentTab == MainTab.HOME || currentTab == MainTab.TRANSACTIONS)) {
                    FloatingActionButton(
                        onClick = {
                            editingTransaction = null
                            txInitialType = TransactionType.EXPENSE
                            showTransactionSheet = true
                        },
                        containerColor = EmeraldMint,
                        contentColor = ObsidianDeep,
                        shape = CircleShape,
                        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 8.dp),
                        modifier = Modifier.testTag("fab_add_transaction")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Add transaction",
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            },
            bottomBar = {
                if (activeSubScreen == null) {
                    GlassBottomNavContainer {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MainTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                val interactionSource = remember { MutableInteractionSource() }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable(
                                            interactionSource = interactionSource,
                                            indication = null,
                                            onClick = { currentTab = tab }
                                        )
                                        .padding(vertical = 8.dp)
                                        .testTag("nav_${tab.route}"),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(if (selected) EmeraldMint.copy(alpha = 0.18f) else Color.Transparent)
                                            .padding(horizontal = 12.dp, vertical = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (selected) tab.filledIcon else tab.outlinedIcon,
                                            contentDescription = tab.label,
                                            tint = if (selected) EmeraldMint else TextMuted,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) EmeraldMint else TextMuted,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(bottom = if (activeSubScreen == null) innerPadding.calculateBottomPadding() * 0.1f else 0.dp)
            ) {
                when (activeSubScreen) {
                    WealthSubScreen.SAVINGS -> {
                        SavingsScreen(
                            state = state,
                            onBack = { activeSubScreen = null },
                            onAddGoal = { name, target, linkedAcc, note ->
                                viewModel.addSavingsGoal(name, target, null, linkedAcc, note)
                            },
                            onUpdateGoal = viewModel::updateSavingsGoal,
                            onDeleteGoal = viewModel::deleteSavingsGoal,
                            onSavingsMovement = { goalId, amt, fromAcc, toAcc, isDeposit, note ->
                                viewModel.recordSavingsMovement(
                                    goalId = goalId,
                                    amountPaise = amt,
                                    fromAccountId = fromAcc,
                                    toAccountId = toAcc,
                                    isDeposit = isDeposit,
                                    dateMillis = System.currentTimeMillis(),
                                    note = note
                                )
                            }
                        )
                    }

                    WealthSubScreen.ASSETS_LIABILITIES -> {
                        AssetsLiabilitiesScreen(
                            state = state,
                            onBack = { activeSubScreen = null },
                            onAdd = viewModel::addAssetLiability,
                            onUpdate = viewModel::updateAssetLiability,
                            onDelete = viewModel::deleteAssetLiability
                        )
                    }

                    WealthSubScreen.INVESTMENTS -> {
                        InvestmentsScreen(
                            state = state,
                            onBack = { activeSubScreen = null },
                            onAdd = { name, type, invested, current, note ->
                                viewModel.addInvestment(name, type, invested, current, System.currentTimeMillis(), note)
                            },
                            onUpdate = viewModel::updateInvestment,
                            onDelete = viewModel::deleteInvestment
                        )
                    }

                    null -> {
                        when (currentTab) {
                            MainTab.HOME -> {
                                DashboardScreen(
                                    state = state,
                                    onQuickAddTransaction = { type ->
                                        editingTransaction = null
                                        txInitialType = type
                                        showTransactionSheet = true
                                    },
                                    onOpenCalculator = { showStandaloneCalculator = true },
                                    onOpenSavings = { activeSubScreen = WealthSubScreen.SAVINGS },
                                    onOpenAssetsLiabilities = { activeSubScreen = WealthSubScreen.ASSETS_LIABILITIES },
                                    onOpenInvestments = { activeSubScreen = WealthSubScreen.INVESTMENTS },
                                    onOpenDebtsTab = { currentTab = MainTab.DEBTS },
                                    onOpenTransactionsTab = { currentTab = MainTab.TRANSACTIONS },
                                    onOpenSettingsTab = { currentTab = MainTab.SETTINGS },
                                    onEditTransaction = { tx ->
                                        editingTransaction = tx
                                        showTransactionSheet = true
                                    }
                                )
                            }

                            MainTab.TRANSACTIONS -> {
                                TransactionsScreen(
                                    state = state,
                                    onAddTransactionClick = {
                                        editingTransaction = null
                                        txInitialType = TransactionType.EXPENSE
                                        showTransactionSheet = true
                                    },
                                    onEditTransaction = { tx ->
                                        editingTransaction = tx
                                        showTransactionSheet = true
                                    },
                                    onDeleteTransaction = viewModel::deleteTransaction
                                )
                            }

                            MainTab.DEBTS -> {
                                DebtsLoansEmiScreen(
                                    state = state,
                                    onAddDebt = viewModel::addPersonalDebt,
                                    onUpdateDebt = viewModel::updatePersonalDebt,
                                    onDeleteDebt = viewModel::deletePersonalDebt,
                                    onRecordDebtSettlement = viewModel::recordDebtSettlement,
                                    onAddLoan = viewModel::addLoan,
                                    onDeleteLoan = viewModel::deleteLoan,
                                    onPayEmi = viewModel::payEmi,
                                    onUndoEmi = viewModel::undoEmiPayment
                                )
                            }

                            MainTab.REPORTS -> {
                                ReportsScreen(
                                    state = state,
                                    onEditTransaction = { tx ->
                                        editingTransaction = tx
                                        showTransactionSheet = true
                                    }
                                )
                            }

                            MainTab.SETTINGS -> {
                                SettingsScreen(
                                    state = state,
                                    onAddAccount = viewModel::addAccount,
                                    onUpdateAccount = viewModel::updateAccount,
                                    onDeleteAccount = viewModel::deleteAccount,
                                    onAddCategory = viewModel::addCategory,
                                    onDeleteCategory = viewModel::deleteCategory,
                                    onEnablePin = viewModel::setupPin,
                                    onDisablePin = viewModel::disablePin,
                                    onExportJsonBackup = viewModel::exportJsonBackupToUri,
                                    onImportJsonBackup = viewModel::importJsonBackupFromUri,
                                    onExportCsvTransactions = viewModel::exportCsvTransactionsToUri,
                                    onLoadDemoData = viewModel::loadDemoData,
                                    onResetAllData = viewModel::resetAllData
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTransactionSheet) {
        AddEditTransactionSheet(
            accounts = state.accounts,
            categories = state.categories,
            initialType = txInitialType,
            editingTransaction = editingTransaction,
            onAddCategory = { name, type -> viewModel.addCategory(name, type) },
            onSaveNew = { type, amountPaise, accountId, toAccountId, categoryId, dateMillis, note, isFamily, familyMember ->
                viewModel.saveTransaction(
                    type = type,
                    amountPaise = amountPaise,
                    accountId = accountId,
                    toAccountId = toAccountId,
                    categoryId = categoryId,
                    dateMillis = dateMillis,
                    note = note,
                    isFamilyExpense = isFamily,
                    familyMember = familyMember,
                    onSaved = { showTransactionSheet = false }
                )
            },
            onSaveEdit = { updated ->
                viewModel.updateTransaction(updated) {
                    showTransactionSheet = false
                    editingTransaction = null
                }
            },
            onDismiss = {
                showTransactionSheet = false
                editingTransaction = null
            }
        )
    }

    pendingDuplicate?.let { draft ->
        ConfirmActionDialog(
            title = "Possible Duplicate Entry",
            message = "An identical ${draft.type.lowercase()} of ${InrFormatter.format(draft.amountPaise)} on the same day already exists. Save anyway?",
            confirmLabel = "Save Anyway",
            confirmColor = AmberGold,
            onConfirm = {
                viewModel.confirmSaveDuplicateTransaction()
                showTransactionSheet = false
            },
            onDismiss = viewModel::dismissDuplicateWarning
        )
    }

    if (showStandaloneCalculator) {
        CalculatorModalSheet(
            initialValue = "",
            onDismiss = { showStandaloneCalculator = false },
            onConfirmAmount = null
        )
    }
}
