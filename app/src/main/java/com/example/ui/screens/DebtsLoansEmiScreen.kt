package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AccountWithBalance
import com.example.core.AccountingEngine
import com.example.core.DateUtils
import com.example.core.InrFormatter
import com.example.data.DebtDirection
import com.example.data.EmiInstallmentEntity
import com.example.data.EmiStatus
import com.example.data.LoanEntity
import com.example.data.LoanType
import com.example.data.PersonalDebtEntity
import com.example.data.TransactionEntity
import com.example.ui.MoneyMateUiState
import com.example.ui.components.CalculatorModalSheet
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyGlassState
import com.example.ui.components.GlassAmountField
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPillChip
import com.example.ui.components.GlassProgressBar
import com.example.ui.components.glassTextFieldColors
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmountCardStyle
import com.example.ui.theme.AmountRowStyle
import com.example.ui.theme.CoralRose
import com.example.ui.theme.DividerGlass
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.SapphireBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletGlow

enum class DebtsSubTab(val label: String) {
    PAYABLE("Payable"),
    RECEIVABLES("Receivables"),
    LOANS("Loans"),
    EMIS("EMI Manager")
}

@Composable
fun DebtsLoansEmiScreen(
    state: MoneyMateUiState,
    onAddDebt: (personName: String, direction: String, amountPaise: Long, dueDateMillis: Long?, note: String, affectAccountId: Long?) -> Unit,
    onUpdateDebt: (PersonalDebtEntity) -> Unit,
    onDeleteDebt: (PersonalDebtEntity) -> Unit,
    onRecordDebtSettlement: (debtId: Long, amountPaise: Long, accountId: Long, dateMillis: Long, note: String) -> Unit,
    onAddLoan: (name: String, lender: String, type: String, principalPaise: Long, rate: Double, tenure: Int, emiPaise: Long, dueDay: Int, startDate: Long, note: String) -> Unit,
    onDeleteLoan: (LoanEntity) -> Unit,
    onPayEmi: (emiId: Long, accountId: Long, dateMillis: Long, principalPaise: Long?, interestPaise: Long?, note: String) -> Unit,
    onUndoEmi: (EmiInstallmentEntity) -> Unit
) {
    var activeTab by remember { mutableStateOf(DebtsSubTab.PAYABLE) }
    var showAddDebtDialog by remember { mutableStateOf<String?>(null) } // PAYABLE or RECEIVABLE
    var editingDebt by remember { mutableStateOf<PersonalDebtEntity?>(null) }
    var settlingDebt by remember { mutableStateOf<PersonalDebtEntity?>(null) }
    var deletingDebt by remember { mutableStateOf<PersonalDebtEntity?>(null) }
    var historyDebt by remember { mutableStateOf<PersonalDebtEntity?>(null) }

    var showAddLoanDialog by remember { mutableStateOf(false) }
    var deletingLoan by remember { mutableStateOf<LoanEntity?>(null) }
    var historyLoan by remember { mutableStateOf<LoanEntity?>(null) }

    var payingEmi by remember { mutableStateOf<EmiInstallmentEntity?>(null) }
    var undoingEmi by remember { mutableStateOf<EmiInstallmentEntity?>(null) }
    var emiStatusFilter by remember { mutableStateOf("PENDING") } // ALL, PENDING, PAID

    val payables = remember(state.personalDebts) { state.personalDebts.filter { it.direction == DebtDirection.PAYABLE } }
    val receivables = remember(state.personalDebts) { state.personalDebts.filter { it.direction == DebtDirection.RECEIVABLE } }
    val loanMap = remember(state.loans) { state.loans.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("debts_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Debts, Loans & EMIs", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text("Payables & receivables tracked separately", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                Button(
                    onClick = {
                        when (activeTab) {
                            DebtsSubTab.PAYABLE -> showAddDebtDialog = DebtDirection.PAYABLE
                            DebtsSubTab.RECEIVABLES -> showAddDebtDialog = DebtDirection.RECEIVABLE
                            DebtsSubTab.LOANS, DebtsSubTab.EMIS -> showAddLoanDialog = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldMint, contentColor = ObsidianDeep),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("debts_add_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = when (activeTab) {
                            DebtsSubTab.PAYABLE -> "Payable"
                            DebtsSubTab.RECEIVABLES -> "Receivable"
                            DebtsSubTab.LOANS, DebtsSubTab.EMIS -> "Loan"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Sub-Tab Switcher
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DebtsSubTab.entries.forEach { tab ->
                    val tint = when (tab) {
                        DebtsSubTab.PAYABLE -> CoralRose
                        DebtsSubTab.RECEIVABLES -> EmeraldMint
                        DebtsSubTab.LOANS -> VioletGlow
                        DebtsSubTab.EMIS -> AmberGold
                    }
                    GlassPillChip(
                        label = tab.label,
                        selected = activeTab == tab,
                        selectedColor = tint,
                        onClick = { activeTab = tab },
                        modifier = Modifier.testTag("debts_tab_${tab.name.lowercase()}")
                    )
                }
            }
        }

        when (activeTab) {
            DebtsSubTab.PAYABLE -> {
                item {
                    GlassCard(accentTint = CoralRose, modifier = Modifier.fillMaxWidth()) {
                        Text("Total Personal Debt Payable", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = InrFormatter.format(state.dashboard.totalDebtsPayablePaise),
                            style = AmountCardStyle,
                            color = CoralRose
                        )
                        Text(
                            text = "Repayments reduce account balance & debt without double-counting as expense.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
                if (payables.isEmpty()) {
                    item {
                        EmptyGlassState(
                            icon = Icons.Filled.Person,
                            title = "No personal debts payable",
                            description = "Track money you owe friends or family, record partial repayments, and view payment history.",
                            actionLabel = "Add Debt Payable",
                            onAction = { showAddDebtDialog = DebtDirection.PAYABLE }
                        )
                    }
                } else {
                    items(payables, key = { it.id }) { debt ->
                        PersonalDebtCard(
                            debt = debt,
                            accent = CoralRose,
                            actionLabel = "Repay",
                            onSettle = { settlingDebt = debt },
                            onHistory = { historyDebt = debt },
                            onEdit = { editingDebt = debt },
                            onDelete = { deletingDebt = debt }
                        )
                    }
                }
            }

            DebtsSubTab.RECEIVABLES -> {
                item {
                    GlassCard(accentTint = EmeraldMint, modifier = Modifier.fillMaxWidth()) {
                        Text("Total Receivables Owed To Me", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = InrFormatter.format(state.dashboard.totalReceivablesPaise),
                            style = AmountCardStyle,
                            color = EmeraldMint
                        )
                        Text(
                            text = "Amounts received increase account balance & reduce receivables without counting as income.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
                if (receivables.isEmpty()) {
                    item {
                        EmptyGlassState(
                            icon = Icons.Filled.Payments,
                            title = "No receivables tracked",
                            description = "Add people who owe you money to track partial receipts and outstanding balances.",
                            actionLabel = "Add Receivable",
                            onAction = { showAddDebtDialog = DebtDirection.RECEIVABLE }
                        )
                    }
                } else {
                    items(receivables, key = { it.id }) { debt ->
                        PersonalDebtCard(
                            debt = debt,
                            accent = EmeraldMint,
                            actionLabel = "Receive",
                            onSettle = { settlingDebt = debt },
                            onHistory = { historyDebt = debt },
                            onEdit = { editingDebt = debt },
                            onDelete = { deletingDebt = debt }
                        )
                    }
                }
            }

            DebtsSubTab.LOANS -> {
                item {
                    GlassCard(accentTint = VioletGlow, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Principal Outstanding", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                Text(
                                    text = InrFormatter.format(state.dashboard.totalLoansOutstandingPaise),
                                    style = AmountCardStyle,
                                    color = VioletGlow
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Interest Paid", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                Text(
                                    text = InrFormatter.format(state.dashboard.totalLoanInterestPaidPaise),
                                    style = AmountRowStyle,
                                    color = AmberGold
                                )
                            }
                        }
                    }
                }
                if (state.loans.isEmpty()) {
                    item {
                        EmptyGlassState(
                            icon = Icons.Filled.AccountBalance,
                            title = "No active loans",
                            description = "Add personal or bank loans to auto-generate EMI schedules with principal & interest separation.",
                            actionLabel = "Add Loan",
                            onAction = { showAddLoanDialog = true }
                        )
                    }
                } else {
                    items(state.loans, key = { it.id }) { loan ->
                        val loanEmis = state.emiInstallments.filter { it.loanId == loan.id }
                        val nextPendingEmi = loanEmis.firstOrNull { it.status == EmiStatus.PENDING }
                        LoanCard(
                            loan = loan,
                            paidCount = loanEmis.count { it.status == EmiStatus.PAID },
                            totalCount = loanEmis.size,
                            nextPendingEmi = nextPendingEmi,
                            onPayNextEmi = { emi -> payingEmi = emi },
                            onHistory = { historyLoan = loan },
                            onDelete = { deletingLoan = loan }
                        )
                    }
                }
            }

            DebtsSubTab.EMIS -> {
                val pendingList = state.emiInstallments.filter { it.status == EmiStatus.PENDING }
                val paidList = state.emiInstallments.filter { it.status == EmiStatus.PAID }
                val shownEmis = when (emiStatusFilter) {
                    "PENDING" -> pendingList
                    "PAID" -> paidList
                    else -> state.emiInstallments
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassPillChip(
                            label = "Pending (${pendingList.size})",
                            selected = emiStatusFilter == "PENDING",
                            selectedColor = AmberGold,
                            onClick = { emiStatusFilter = "PENDING" }
                        )
                        GlassPillChip(
                            label = "Paid (${paidList.size})",
                            selected = emiStatusFilter == "PAID",
                            selectedColor = EmeraldMint,
                            onClick = { emiStatusFilter = "PAID" }
                        )
                        GlassPillChip(
                            label = "All (${state.emiInstallments.size})",
                            selected = emiStatusFilter == "ALL",
                            selectedColor = SapphireBlue,
                            onClick = { emiStatusFilter = "ALL" }
                        )
                    }
                }

                if (shownEmis.isEmpty()) {
                    item {
                        EmptyGlassState(
                            icon = Icons.Filled.EventRepeat,
                            title = if (state.emiInstallments.isEmpty()) "No EMI schedules yet" else "No EMIs in this filter",
                            description = "Create a loan to automatically schedule monthly EMIs with principal and interest breakdown.",
                            actionLabel = if (state.loans.isEmpty()) "Add Loan" else null,
                            onAction = if (state.loans.isEmpty()) {
                                { showAddLoanDialog = true }
                            } else null
                        )
                    }
                } else {
                    items(shownEmis, key = { it.id }) { emi ->
                        val loan = loanMap[emi.loanId]
                        EmiRowCard(
                            emi = emi,
                            loanName = loan?.name ?: "Loan",
                            onPay = { payingEmi = emi },
                            onUndo = { undoingEmi = emi }
                        )
                    }
                }
            }
        }
    }

    // --- Dialogs ---
    showAddDebtDialog?.let { direction ->
        AddEditPersonalDebtDialog(
            direction = direction,
            accounts = state.accounts,
            existing = null,
            onSave = { name, amt, note, affectAccId ->
                onAddDebt(name, direction, amt, null, note, affectAccId)
                showAddDebtDialog = null
            },
            onDismiss = { showAddDebtDialog = null }
        )
    }

    editingDebt?.let { debt ->
        AddEditPersonalDebtDialog(
            direction = debt.direction,
            accounts = state.accounts,
            existing = debt,
            onSave = { name, amt, note, _ ->
                onUpdateDebt(debt.copy(personName = name, originalAmountPaise = amt, note = note))
                editingDebt = null
            },
            onDismiss = { editingDebt = null }
        )
    }

    settlingDebt?.let { debt ->
        DebtSettlementDialog(
            debt = debt,
            accounts = state.accounts,
            onConfirm = { amt, accId, note ->
                onRecordDebtSettlement(debt.id, amt, accId, System.currentTimeMillis(), note)
                settlingDebt = null
            },
            onDismiss = { settlingDebt = null }
        )
    }

    deletingDebt?.let { debt ->
        ConfirmActionDialog(
            title = "Delete Record for ${debt.personName}?",
            message = "This will delete this record and any linked repayment/receipt history, reconciling affected accounts.",
            onConfirm = {
                onDeleteDebt(debt)
                deletingDebt = null
            },
            onDismiss = { deletingDebt = null }
        )
    }

    historyDebt?.let { debt ->
        val relatedTxs = state.transactions.filter { it.linkedDebtId == debt.id }
        PaymentHistoryDialog(
            title = "${debt.personName} — History",
            transactions = relatedTxs,
            onDismiss = { historyDebt = null }
        )
    }

    if (showAddLoanDialog) {
        AddLoanDialog(
            onSave = { name, lender, type, principal, rate, tenure, emi, dueDay, note ->
                onAddLoan(name, lender, type, principal, rate, tenure, emi, dueDay, System.currentTimeMillis(), note)
                showAddLoanDialog = false
            },
            onDismiss = { showAddLoanDialog = false }
        )
    }

    deletingLoan?.let { loan ->
        ConfirmActionDialog(
            title = "Delete Loan '${loan.name}'?",
            message = "This removes the loan, its EMI schedule, and linked EMI payment entries.",
            onConfirm = {
                onDeleteLoan(loan)
                deletingLoan = null
            },
            onDismiss = { deletingLoan = null }
        )
    }

    historyLoan?.let { loan ->
        val relatedTxs = state.transactions.filter { it.linkedLoanId == loan.id }
        PaymentHistoryDialog(
            title = "${loan.name} — Payment History",
            transactions = relatedTxs,
            onDismiss = { historyLoan = null }
        )
    }

    payingEmi?.let { emi ->
        val loan = loanMap[emi.loanId]
        if (loan != null) {
            PayEmiDialog(
                loan = loan,
                emi = emi,
                accounts = state.accounts,
                onConfirm = { accId, principalPaise, interestPaise, note ->
                    onPayEmi(emi.id, accId, System.currentTimeMillis(), principalPaise, interestPaise, note)
                    payingEmi = null
                },
                onDismiss = { payingEmi = null }
            )
        }
    }

    undoingEmi?.let { emi ->
        ConfirmActionDialog(
            title = "Revert EMI #${emi.installmentNumber} to Pending?",
            message = "This reverses the account deduction and restores ${InrFormatter.format(emi.principalPaise)} back to the loan principal outstanding.",
            confirmLabel = "Revert",
            confirmColor = AmberGold,
            onConfirm = {
                onUndoEmi(emi)
                undoingEmi = null
            },
            onDismiss = { undoingEmi = null }
        )
    }
}

@Composable
private fun PersonalDebtCard(
    debt: PersonalDebtEntity,
    accent: androidx.compose.ui.graphics.Color,
    actionLabel: String,
    onSettle: () -> Unit,
    onHistory: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val progress = if (debt.originalAmountPaise > 0L) {
        (debt.paidAmountPaise.toFloat() / debt.originalAmountPaise.toFloat()).coerceIn(0f, 1f)
    } else 1f
    val isSettled = debt.outstandingPaise == 0L

    GlassCard(accentTint = accent, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(debt.personName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                if (debt.note.isNotBlank()) {
                    Text(debt.note, style = MaterialTheme.typography.bodySmall, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Row {
                IconButton(onClick = onHistory) {
                    Icon(Icons.Filled.History, contentDescription = "Payment history", tint = SapphireBlue, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = TextSecondary, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = CoralRose, modifier = Modifier.size(20.dp))
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Original", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text(InrFormatter.format(debt.originalAmountPaise), style = AmountRowStyle, color = TextSecondary)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (debt.direction == DebtDirection.PAYABLE) "Repaid" else "Received", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text(InrFormatter.format(debt.paidAmountPaise), style = AmountRowStyle, color = EmeraldMint)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Outstanding", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text(InrFormatter.format(debt.outstandingPaise), style = AmountRowStyle, color = accent, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(10.dp))
        GlassProgressBar(progress = progress, color = if (isSettled) EmeraldMint else accent)
        Spacer(Modifier.height(12.dp))

        if (isSettled) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldMint, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Fully Settled", style = MaterialTheme.typography.labelLarge, color = EmeraldMint)
            }
        } else {
            Button(
                onClick = onSettle,
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = ObsidianDeep),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Record $actionLabel", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun LoanCard(
    loan: LoanEntity,
    paidCount: Int,
    totalCount: Int,
    nextPendingEmi: EmiInstallmentEntity?,
    onPayNextEmi: (EmiInstallmentEntity) -> Unit,
    onHistory: () -> Unit,
    onDelete: () -> Unit
) {
    val progress = if (loan.principalOriginalPaise > 0L) {
        (loan.totalPrincipalPaidPaise.toFloat() / loan.principalOriginalPaise.toFloat()).coerceIn(0f, 1f)
    } else 1f

    GlassCard(accentTint = VioletGlow, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(loan.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(
                    text = "${loan.lenderName.ifBlank { "Lender" }} • ${if (loan.loanType == LoanType.BANK_LOAN) "Bank Loan" else "Personal Loan"} • ${loan.annualInterestRate}% p.a.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            Row {
                IconButton(onClick = onHistory) {
                    Icon(Icons.Filled.History, contentDescription = "Loan payment history", tint = SapphireBlue, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete loan", tint = CoralRose, modifier = Modifier.size(20.dp))
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Outstanding", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text(InrFormatter.format(loan.principalOutstandingPaise), style = AmountRowStyle, color = VioletGlow, fontWeight = FontWeight.Bold)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Monthly EMI", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text(InrFormatter.format(loan.emiAmountPaise), style = AmountRowStyle, color = TextPrimary)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("EMIs Paid", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text("$paidCount / $totalCount", style = AmountRowStyle, color = EmeraldMint)
            }
        }

        Spacer(Modifier.height(8.dp))
        GlassProgressBar(progress = progress, color = VioletGlow)
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Principal paid: ${InrFormatter.format(loan.totalPrincipalPaidPaise)} • Interest paid: ${InrFormatter.format(loan.totalInterestPaidPaise)}",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )

        if (nextPendingEmi != null) {
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { onPayNextEmi(nextPendingEmi) },
                colors = ButtonDefaults.buttonColors(containerColor = VioletGlow, contentColor = ObsidianDeep),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Pay EMI #${nextPendingEmi.installmentNumber} (Due ${DateUtils.formatDayMonth(nextPendingEmi.dueDateMillis)})",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun EmiRowCard(
    emi: EmiInstallmentEntity,
    loanName: String,
    onPay: () -> Unit,
    onUndo: () -> Unit
) {
    val isPaid = emi.status == EmiStatus.PAID
    val isOverdue = !isPaid && emi.dueDateMillis < DateUtils.startOfDay(System.currentTimeMillis())
    val statusColor = when {
        isPaid -> EmeraldMint
        isOverdue -> CoralRose
        else -> AmberGold
    }
    val statusLabel = when {
        isPaid -> "PAID"
        isOverdue -> "OVERDUE"
        else -> "PENDING"
    }

    GlassCard(accentTint = statusColor, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "$loanName • EMI #${emi.installmentNumber}",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = statusColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Schedule, contentDescription = null, tint = TextMuted, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Due ${DateUtils.formatShortDate(emi.dueDateMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Text(
                    text = "Principal ${InrFormatter.format(emi.principalPaise)} • Interest ${InrFormatter.format(emi.interestPaise)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = InrFormatter.format(emi.emiAmountPaise),
                    style = AmountRowStyle,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                if (isPaid) {
                    OutlinedButton(
                        onClick = onUndo,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Undo", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                    }
                } else {
                    Button(
                        onClick = onPay,
                        colors = ButtonDefaults.buttonColors(containerColor = statusColor, contentColor = ObsidianDeep),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text("Pay EMI", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun AddEditPersonalDebtDialog(
    direction: String,
    accounts: List<AccountWithBalance>,
    existing: PersonalDebtEntity?,
    onSave: (personName: String, amountPaise: Long, note: String, affectAccountId: Long?) -> Unit,
    onDismiss: () -> Unit
) {
    var personName by remember { mutableStateOf(existing?.personName ?: "") }
    var amountText by remember { mutableStateOf(existing?.let { InrFormatter.paiseToInputString(it.originalAmountPaise) } ?: "") }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var updateAccountNow by remember { mutableStateOf(false) }
    var selectedAccountId by remember { mutableLongStateOf(accounts.firstOrNull()?.account?.id ?: 0L) }
    var error by remember { mutableStateOf<String?>(null) }
    var showCalc by remember { mutableStateOf(false) }

    val isPayable = direction == DebtDirection.PAYABLE

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = when {
                    existing != null -> "Edit ${if (isPayable) "Debt Payable" else "Receivable"}"
                    isPayable -> "Add Personal Debt Payable"
                    else -> "Add Receivable"
                },
                color = TextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = personName,
                    onValueChange = { personName = it; error = null },
                    label = { Text(if (isPayable) "Person I Owe" else "Person Who Owes Me") },
                    singleLine = true,
                    colors = glassTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                GlassAmountField(
                    value = amountText,
                    onValueChange = { amountText = it; error = null },
                    label = "Original Amount (INR)",
                    onOpenCalculator = { showCalc = true }
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    colors = glassTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (existing == null && accounts.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isPayable) "Also credit Cash/Bank now?" else "Also deduct Cash/Bank now?",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = updateAccountNow,
                            onCheckedChange = { updateAccountNow = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = EmeraldMint, checkedThumbColor = ObsidianDeep)
                        )
                    }
                    if (updateAccountNow) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            accounts.forEach { acc ->
                                GlassPillChip(
                                    label = acc.account.name,
                                    selected = selectedAccountId == acc.account.id,
                                    onClick = { selectedAccountId = acc.account.id }
                                )
                            }
                        }
                    }
                }
                if (error != null) {
                    Text(error!!, style = MaterialTheme.typography.bodySmall, color = CoralRose)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val paise = InrFormatter.parseRupeesToPaise(amountText)
                    when {
                        personName.isBlank() -> error = "Enter the person's name."
                        paise == null || paise <= 0L -> error = "Enter a valid amount above ₹0."
                        else -> onSave(personName.trim(), paise, note.trim(), if (updateAccountNow) selectedAccountId else null)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldMint, contentColor = ObsidianDeep)
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )

    if (showCalc) {
        CalculatorModalSheet(
            initialValue = amountText,
            onDismiss = { showCalc = false },
            onConfirmAmount = { amountText = it }
        )
    }
}

@Composable
private fun DebtSettlementDialog(
    debt: PersonalDebtEntity,
    accounts: List<AccountWithBalance>,
    onConfirm: (amountPaise: Long, accountId: Long, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    var amountText by remember { mutableStateOf(InrFormatter.paiseToInputString(debt.outstandingPaise)) }
    var selectedAccountId by remember { mutableLongStateOf(accounts.firstOrNull()?.account?.id ?: 0L) }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var showCalc by remember { mutableStateOf(false) }

    val isPayable = debt.direction == DebtDirection.PAYABLE

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = if (isPayable) "Repay ${debt.personName}" else "Receive from ${debt.personName}",
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Outstanding: ${InrFormatter.format(debt.outstandingPaise)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isPayable) CoralRose else EmeraldMint
                )
                GlassAmountField(
                    value = amountText,
                    onValueChange = { amountText = it; error = null },
                    label = "Amount (INR)",
                    onOpenCalculator = { showCalc = true }
                )
                Text(
                    text = if (isPayable) "Pay From Account" else "Deposit Into Account",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    accounts.forEach { acc ->
                        GlassPillChip(
                            label = acc.account.name,
                            selected = selectedAccountId == acc.account.id,
                            onClick = { selectedAccountId = acc.account.id }
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    colors = glassTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = if (isPayable) {
                        "Reduces account balance & debt payable — NOT counted as a second expense."
                    } else {
                        "Increases account balance & reduces receivable — NOT counted as new income."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                if (error != null) {
                    Text(error!!, style = MaterialTheme.typography.bodySmall, color = CoralRose)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val paise = InrFormatter.parseRupeesToPaise(amountText)
                    when {
                        paise == null || paise <= 0L -> error = "Enter a valid amount."
                        paise > debt.outstandingPaise -> error = "Cannot exceed outstanding ${InrFormatter.format(debt.outstandingPaise)}."
                        else -> onConfirm(paise, selectedAccountId, note.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isPayable) CoralRose else EmeraldMint,
                    contentColor = ObsidianDeep
                )
            ) {
                Text("Confirm", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )

    if (showCalc) {
        CalculatorModalSheet(
            initialValue = amountText,
            onDismiss = { showCalc = false },
            onConfirmAmount = { amountText = it }
        )
    }
}

@Composable
private fun AddLoanDialog(
    onSave: (name: String, lender: String, type: String, principalPaise: Long, rate: Double, tenure: Int, emiPaise: Long, dueDay: Int, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var lender by remember { mutableStateOf("") }
    var loanType by remember { mutableStateOf(LoanType.BANK_LOAN) }
    var principalText by remember { mutableStateOf("") }
    var rateText by remember { mutableStateOf("10.5") }
    var tenureText by remember { mutableStateOf("12") }
    var dueDayText by remember { mutableStateOf("5") }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var showCalc by remember { mutableStateOf(false) }

    val previewEmiPaise = remember(principalText, rateText, tenureText) {
        val p = InrFormatter.parseRupeesToPaise(principalText) ?: 0L
        val r = rateText.toDoubleOrNull() ?: 0.0
        val t = tenureText.toIntOrNull() ?: 0
        AccountingEngine.calculateMonthlyEmiPaise(p, r, t)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Add Loan & EMI Schedule", color = TextPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassPillChip(
                        label = "Bank Loan",
                        selected = loanType == LoanType.BANK_LOAN,
                        selectedColor = VioletGlow,
                        onClick = { loanType = LoanType.BANK_LOAN }
                    )
                    GlassPillChip(
                        label = "Personal Loan",
                        selected = loanType == LoanType.PERSONAL_LOAN,
                        selectedColor = SapphireBlue,
                        onClick = { loanType = LoanType.PERSONAL_LOAN }
                    )
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Loan Name (e.g., Home / Bike Loan)") },
                    singleLine = true,
                    colors = glassTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = lender,
                    onValueChange = { lender = it },
                    label = { Text("Bank / Lender Name") },
                    singleLine = true,
                    colors = glassTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                GlassAmountField(
                    value = principalText,
                    onValueChange = { principalText = it; error = null },
                    label = "Principal Amount (INR)",
                    onOpenCalculator = { showCalc = true }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { rateText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Interest % p.a.") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = glassTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tenureText,
                        onValueChange = { tenureText = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text("Months") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = glassTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = dueDayText,
                    onValueChange = { dueDayText = it.filter { ch -> ch.isDigit() }.take(2) },
                    label = { Text("EMI Due Day of Month (1–28)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = glassTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (previewEmiPaise > 0L) {
                    Text(
                        text = "Calculated Monthly EMI: ${InrFormatter.format(previewEmiPaise)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = EmeraldMint
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    colors = glassTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error!!, style = MaterialTheme.typography.bodySmall, color = CoralRose)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val principal = InrFormatter.parseRupeesToPaise(principalText)
                    val rate = rateText.toDoubleOrNull()
                    val tenure = tenureText.toIntOrNull()
                    val dueDay = dueDayText.toIntOrNull() ?: 5
                    when {
                        name.isBlank() -> error = "Enter a loan name."
                        principal == null || principal <= 0L -> error = "Enter valid principal amount."
                        rate == null || rate < 0.0 -> error = "Enter valid interest rate (0 or more)."
                        tenure == null || tenure !in 1..360 -> error = "Tenure must be 1 to 360 months."
                        else -> onSave(name.trim(), lender.trim(), loanType, principal, rate, tenure, previewEmiPaise, dueDay.coerceIn(1, 28), note.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = VioletGlow, contentColor = ObsidianDeep)
            ) {
                Text("Create Loan", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )

    if (showCalc) {
        CalculatorModalSheet(
            initialValue = principalText,
            onDismiss = { showCalc = false },
            onConfirmAmount = { principalText = it }
        )
    }
}

@Composable
private fun PayEmiDialog(
    loan: LoanEntity,
    emi: EmiInstallmentEntity,
    accounts: List<AccountWithBalance>,
    onConfirm: (accountId: Long, principalPaise: Long, interestPaise: Long, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    val autoSplit = remember(loan, emi) {
        AccountingEngine.splitEmiPayment(
            principalOutstandingPaise = loan.principalOutstandingPaise,
            annualInterestRate = loan.annualInterestRate,
            scheduledEmiPaise = emi.emiAmountPaise
        )
    }
    var principalText by remember { mutableStateOf(InrFormatter.paiseToInputString(autoSplit.principalPaise)) }
    var interestText by remember { mutableStateOf(InrFormatter.paiseToInputString(autoSplit.interestPaise)) }
    var selectedAccountId by remember { mutableLongStateOf(accounts.firstOrNull()?.account?.id ?: 0L) }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val totalPaise = (InrFormatter.parseRupeesToPaise(principalText) ?: 0L) +
        (InrFormatter.parseRupeesToPaise(interestText) ?: 0L)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Pay ${loan.name} — EMI #${emi.installmentNumber}", color = TextPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Total EMI Deduction: ${InrFormatter.format(totalPaise)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = AmberGold
                )
                OutlinedTextField(
                    value = principalText,
                    onValueChange = { principalText = it.filter { ch -> ch.isDigit() || ch == '.' }; error = null },
                    label = { Text("Principal Component (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = glassTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = interestText,
                    onValueChange = { interestText = it.filter { ch -> ch.isDigit() || ch == '.' }; error = null },
                    label = { Text("Interest Component (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = glassTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Pay From Account", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    accounts.forEach { acc ->
                        GlassPillChip(
                            label = acc.account.name,
                            selected = selectedAccountId == acc.account.id,
                            onClick = { selectedAccountId = acc.account.id }
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    colors = glassTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Only the Principal component reduces your loan balance. Account decreases by total EMI.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                if (error != null) {
                    Text(error!!, style = MaterialTheme.typography.bodySmall, color = CoralRose)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = InrFormatter.parseRupeesToPaise(principalText) ?: 0L
                    val i = InrFormatter.parseRupeesToPaise(interestText) ?: 0L
                    if (p + i <= 0L) {
                        error = "Total EMI must be greater than ₹0."
                    } else {
                        onConfirm(selectedAccountId, p, i, note.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldMint, contentColor = ObsidianDeep)
            ) {
                Text("Confirm Payment", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@Composable
private fun PaymentHistoryDialog(
    title: String,
    transactions: List<TransactionEntity>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        shape = RoundedCornerShape(24.dp),
        title = { Text(title, color = TextPrimary) },
        text = {
            if (transactions.isEmpty()) {
                Text("No payment history recorded yet.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            } else {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    transactions.forEach { tx ->
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(DateUtils.formatShortDate(tx.dateMillis), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Text(InrFormatter.format(tx.amountPaise), style = AmountRowStyle, color = EmeraldMint)
                            }
                            if (tx.principalPaise > 0L || tx.interestPaise > 0L) {
                                Text(
                                    text = "Principal: ${InrFormatter.format(tx.principalPaise)} • Interest: ${InrFormatter.format(tx.interestPaise)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VioletGlow
                                )
                            }
                            if (tx.note.isNotBlank()) {
                                Text(tx.note, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                            Spacer(Modifier.height(6.dp))
                            HorizontalDivider(color = DividerGlass)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = EmeraldMint) }
        }
    )
}
