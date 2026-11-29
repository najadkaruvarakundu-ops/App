package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.InrFormatter
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.ui.MoneyMateUiState
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyGlassState
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPillChip
import com.example.ui.components.glassTextFieldColors
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmountCardStyle
import com.example.ui.theme.CoralRose
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.SapphireBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletGlow

private enum class TxFilter(val label: String) {
    ALL("All"),
    INCOME("Income"),
    EXPENSE("Expense"),
    TRANSFER("Transfer"),
    FAMILY("Family"),
    SPECIAL("Debts / EMI / Savings")
}

@Composable
fun TransactionsScreen(
    state: MoneyMateUiState,
    onAddTransactionClick: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(TxFilter.ALL) }
    var txPendingDelete by remember { mutableStateOf<TransactionEntity?>(null) }

    val categoryMap = remember(state.categories) { state.categories.associateBy { it.id } }
    val accountMap = remember(state.accounts) { state.accounts.associateBy { it.account.id } }

    val filteredTransactions = remember(state.transactions, searchQuery, selectedFilter, categoryMap, accountMap) {
        val q = searchQuery.trim().lowercase()
        state.transactions.filter { tx ->
            val matchesFilter = when (selectedFilter) {
                TxFilter.ALL -> true
                TxFilter.INCOME -> tx.type == TransactionType.INCOME
                TxFilter.EXPENSE -> tx.type == TransactionType.EXPENSE
                TxFilter.TRANSFER -> tx.type == TransactionType.TRANSFER
                TxFilter.FAMILY -> tx.isFamilyExpense
                TxFilter.SPECIAL -> tx.type !in listOf(
                    TransactionType.INCOME, TransactionType.EXPENSE, TransactionType.TRANSFER
                )
            }
            if (!matchesFilter) return@filter false
            if (q.isEmpty()) return@filter true

            val catName = categoryMap[tx.categoryId]?.name.orEmpty().lowercase()
            val accName = accountMap[tx.accountId]?.account?.name.orEmpty().lowercase()
            val toAccName = tx.toAccountId?.let { accountMap[it]?.account?.name }.orEmpty().lowercase()
            catName.contains(q) ||
                accName.contains(q) ||
                toAccName.contains(q) ||
                tx.note.lowercase().contains(q) ||
                tx.familyMember.lowercase().contains(q) ||
                tx.type.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("transactions_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Transactions",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Text(
                    text = "${state.transactions.size} recorded • Tap any row to edit",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        // Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search note, category, account, family...", color = TextMuted) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = TextSecondary
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear search",
                                tint = TextSecondary
                            )
                        }
                    }
                },
                singleLine = true,
                colors = glassTextFieldColors(),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("transactions_search_input")
            )
        }

        // Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TxFilter.entries.forEach { filter ->
                    val tint = when (filter) {
                        TxFilter.INCOME -> EmeraldMint
                        TxFilter.EXPENSE -> CoralRose
                        TxFilter.TRANSFER -> SapphireBlue
                        TxFilter.FAMILY -> AmberGold
                        TxFilter.SPECIAL -> VioletGlow
                        TxFilter.ALL -> EmeraldMint
                    }
                    GlassPillChip(
                        label = filter.label,
                        selected = selectedFilter == filter,
                        selectedColor = tint,
                        onClick = { selectedFilter = filter },
                        modifier = Modifier.testTag("tx_filter_${filter.name.lowercase()}")
                    )
                }
            }
        }

        // Family Expense Highlight when Family filter is active
        if (selectedFilter == TxFilter.FAMILY) {
            item {
                val familySum = filteredTransactions.sumOf { it.amountPaise }
                GlassCard(accentTint = AmberGold, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.FamilyRestroom,
                                contentDescription = null,
                                tint = AmberGold,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Family Expenses", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("${filteredTransactions.size} family entry(s)", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                            }
                        }
                        Text(
                            text = InrFormatter.format(familySum),
                            style = AmountCardStyle,
                            color = AmberGold
                        )
                    }
                }
            }
        }

        if (filteredTransactions.isEmpty()) {
            item {
                EmptyGlassState(
                    icon = Icons.Outlined.ReceiptLong,
                    title = if (state.transactions.isEmpty()) "No transactions yet" else "No matching transactions",
                    description = if (state.transactions.isEmpty()) {
                        "Tap the + button to log your income, expenses, family spending, or own-account transfers."
                    } else {
                        "Try clearing your search text or selecting another filter."
                    },
                    actionLabel = if (state.transactions.isEmpty()) "Add Transaction" else null,
                    onAction = if (state.transactions.isEmpty()) onAddTransactionClick else null
                )
            }
        } else {
            items(filteredTransactions, key = { it.id }) { tx ->
                TransactionRowItem(
                    tx = tx,
                    category = tx.categoryId?.let { categoryMap[it] },
                    accountName = accountMap[tx.accountId]?.account?.name ?: "Account",
                    toAccountName = tx.toAccountId?.let { accountMap[it]?.account?.name },
                    onClick = { onEditTransaction(tx) },
                    onDelete = { txPendingDelete = tx }
                )
            }
        }
    }

    txPendingDelete?.let { tx ->
        ConfirmActionDialog(
            title = "Delete Transaction?",
            message = "This will remove the ${InrFormatter.format(tx.amountPaise)} record and automatically reconcile linked account, debt, loan, or savings balances.",
            confirmLabel = "Delete",
            onConfirm = {
                onDeleteTransaction(tx)
                txPendingDelete = null
            },
            onDismiss = { txPendingDelete = null }
        )
    }
}
