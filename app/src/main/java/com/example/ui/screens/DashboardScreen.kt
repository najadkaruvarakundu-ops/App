package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AccountWithBalance
import com.example.core.DateUtils
import com.example.core.InrFormatter
import com.example.data.AccountType
import com.example.data.CategoryEntity
import com.example.data.EmiStatus
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.ui.MoneyMateUiState
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.EmptyGlassState
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassHeroCard
import com.example.ui.components.GlassSectionHeader
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmountCardStyle
import com.example.ui.theme.AmountDisplayStyle
import com.example.ui.theme.AmountRowStyle
import com.example.ui.theme.CoralRose
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.GlassBorderDim
import com.example.ui.theme.GlassSurfaceSubtle
import com.example.ui.theme.SapphireBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletGlow

@Composable
fun DashboardScreen(
    state: MoneyMateUiState,
    onQuickAddTransaction: (type: String) -> Unit,
    onOpenCalculator: () -> Unit,
    onOpenSavings: () -> Unit,
    onOpenAssetsLiabilities: () -> Unit,
    onOpenInvestments: () -> Unit,
    onOpenDebtsTab: () -> Unit,
    onOpenTransactionsTab: () -> Unit,
    onOpenSettingsTab: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit
) {
    val summary = state.dashboard
    val categoryMap = state.categories.associateBy { it.id }
    val accountMap = state.accounts.associateBy { it.account.id }
    val pendingEmiCount = state.emiInstallments.count { it.status == EmiStatus.PENDING }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Brand Header + Offline Badge + Quick Calculator
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "MoneyMate",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            tint = EmeraldMint,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "100% Offline • INR ₹ Vault",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldMint
                        )
                    }
                }

                IconButton(
                    onClick = onOpenCalculator,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(GlassSurfaceSubtle)
                        .border(1.dp, AmberGold.copy(alpha = 0.40f), CircleShape)
                        .testTag("dashboard_calc_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Calculate,
                        contentDescription = "Open INR calculator",
                        tint = AmberGold
                    )
                }
            }
        }

        if (state.isDemoModeActive) {
            item {
                DemoModeBanner(onManageClick = onOpenSettingsTab)
            }
        }

        // Hero Net Worth & Available Cash/Bank Glass Card
        item {
            GlassHeroCard(modifier = Modifier.testTag("hero_balance_card")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Available Cash & Bank",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = EmeraldMint.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, EmeraldMint.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "Net Worth ${InrFormatter.formatCompact(summary.netWorthPaise)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldMint,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    text = InrFormatter.format(summary.availableCashBankPaise),
                    style = AmountDisplayStyle,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("available_balance_text")
                )

                Spacer(Modifier.height(16.dp))

                // Income vs Expense Split inside Hero
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HeroMiniStat(
                        label = "Total Income",
                        amount = InrFormatter.format(summary.totalIncomePaise),
                        icon = Icons.Filled.ArrowDownward,
                        tint = EmeraldMint,
                        modifier = Modifier.weight(1f)
                    )
                    HeroMiniStat(
                        label = "Total Expenses",
                        amount = InrFormatter.format(summary.totalExpensePaise),
                        icon = Icons.Filled.ArrowUpward,
                        tint = CoralRose,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick Actions Strip (One-handed primary actions)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionPill(
                    label = "Income",
                    icon = Icons.Filled.Add,
                    tint = EmeraldMint,
                    onClick = { onQuickAddTransaction(TransactionType.INCOME) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_add_income")
                )
                QuickActionPill(
                    label = "Expense",
                    icon = Icons.AutoMirrored.Filled.TrendingDown,
                    tint = CoralRose,
                    onClick = { onQuickAddTransaction(TransactionType.EXPENSE) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_add_expense")
                )
                QuickActionPill(
                    label = "Transfer",
                    icon = Icons.AutoMirrored.Filled.CompareArrows,
                    tint = SapphireBlue,
                    onClick = { onQuickAddTransaction(TransactionType.TRANSFER) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_add_transfer")
                )
            }
        }

        // My Accounts Horizontal Strip
        item {
            GlassSectionHeader(
                title = "Accounts",
                subtitle = "Cash, Bank & Savings balances",
                actionLabel = "Manage",
                onActionClick = onOpenSettingsTab
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                state.accounts.forEach { acc ->
                    AccountBalanceChipCard(account = acc)
                }
            }
        }

        // Separate Payable & Receivable Cards (Accounting Rule: strictly separate)
        item {
            GlassSectionHeader(
                title = "Debts & Loans",
                subtitle = if (pendingEmiCount > 0) "$pendingEmiCount pending EMI(s) scheduled" else "Payables & receivables shown separately",
                actionLabel = "Open",
                onActionClick = onOpenDebtsTab
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricGlassTile(
                    title = "Debts Payable",
                    subtitle = "I owe others",
                    amount = InrFormatter.format(summary.totalDebtsPayablePaise),
                    accent = CoralRose,
                    icon = Icons.Filled.ArrowUpward,
                    onClick = onOpenDebtsTab,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("card_debts_payable")
                )
                MetricGlassTile(
                    title = "Receivables",
                    subtitle = "Owed to me",
                    amount = InrFormatter.format(summary.totalReceivablesPaise),
                    accent = EmeraldMint,
                    icon = Icons.Filled.ArrowDownward,
                    onClick = onOpenDebtsTab,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("card_receivables")
                )
            }
            if (summary.totalLoansOutstandingPaise > 0L || state.loans.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                GlassCard(
                    accentTint = VioletGlow,
                    onClick = onOpenDebtsTab,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Active Loans Principal", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                            Text(
                                text = InrFormatter.format(summary.totalLoansOutstandingPaise),
                                style = AmountCardStyle,
                                color = VioletGlow
                            )
                            Text(
                                text = "Interest paid so far: ${InrFormatter.format(summary.totalLoanInterestPaidPaise)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = "View loans",
                            tint = TextSecondary
                        )
                    }
                }
            }
        }

        // Wealth Hub: Savings, Investments, Assets & Liabilities
        item {
            GlassSectionHeader(
                title = "Wealth & Balance Sheet",
                subtitle = "Tap any module to manage records"
            )
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                WealthNavRowCard(
                    title = "Savings Goals",
                    subtitle = "${state.savingsGoals.size} goal(s) • Transfers don't count as expense",
                    amount = InrFormatter.format(summary.totalSavingsPaise),
                    accent = EmeraldMint,
                    icon = Icons.Filled.Savings,
                    onClick = onOpenSavings,
                    testTag = "open_savings_card"
                )
                WealthNavRowCard(
                    title = "Investments",
                    subtitle = "${state.investments.size} holding(s) • Gold, Deposits, Mutual Funds",
                    amount = InrFormatter.format(summary.totalInvestmentsValuePaise),
                    accent = AmberGold,
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    onClick = onOpenInvestments,
                    testTag = "open_investments_card"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricGlassTile(
                        title = "Total Assets",
                        subtitle = "Incl. cash & investments",
                        amount = InrFormatter.format(summary.totalAssetsPaise),
                        accent = SapphireBlue,
                        icon = Icons.Filled.PieChart,
                        onClick = onOpenAssetsLiabilities,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_assets_card")
                    )
                    MetricGlassTile(
                        title = "Total Liabilities",
                        subtitle = "Debts, loans & other",
                        amount = InrFormatter.format(summary.totalLiabilitiesPaise),
                        accent = CoralRose,
                        icon = Icons.Filled.AccountBalance,
                        onClick = onOpenAssetsLiabilities,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_liabilities_card")
                    )
                }
                if (summary.familyExpenseTotalPaise > 0L) {
                    GlassCard(
                        accentTint = AmberGold,
                        onClick = onOpenTransactionsTab,
                        modifier = Modifier.fillMaxWidth()
                    ) {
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
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("Family Expenses Tracked", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text("Tap to view family breakdown", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                            }
                            Text(
                                text = InrFormatter.format(summary.familyExpenseTotalPaise),
                                style = AmountRowStyle,
                                color = AmberGold
                            )
                        }
                    }
                }
            }
        }

        // Recent Transactions
        item {
            GlassSectionHeader(
                title = "Recent Activity",
                actionLabel = if (state.transactions.isNotEmpty()) "View All" else null,
                onActionClick = onOpenTransactionsTab
            )
        }

        if (state.transactions.isEmpty()) {
            item {
                EmptyGlassState(
                    icon = Icons.Outlined.ReceiptLong,
                    title = "Your ledger starts at ₹0",
                    description = "Record your first income or expense below. All figures stay 100% private and offline on your Android device.",
                    actionLabel = "Add First Transaction",
                    onAction = { onQuickAddTransaction(TransactionType.INCOME) }
                )
            }
        } else {
            items(state.transactions.take(6), key = { it.id }) { tx ->
                TransactionRowItem(
                    tx = tx,
                    category = tx.categoryId?.let { categoryMap[it] },
                    accountName = accountMap[tx.accountId]?.account?.name ?: "Account",
                    toAccountName = tx.toAccountId?.let { accountMap[it]?.account?.name },
                    onClick = { onEditTransaction(tx) }
                )
            }
        }
    }
}

@Composable
private fun HeroMiniStat(
    label: String,
    amount: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(GlassSurfaceSubtle)
            .border(1.dp, GlassBorderDim, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(Modifier.width(8.dp))
        Column {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Text(
                text = amount,
                style = AmountRowStyle,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickActionPill(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.42f)),
        modifier = modifier.height(52.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = tint,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AccountBalanceChipCard(account: AccountWithBalance) {
    val (icon, tint) = when (account.account.type) {
        AccountType.CASH -> Icons.Filled.Wallet to EmeraldMint
        AccountType.SAVINGS -> Icons.Filled.Savings to AmberGold
        AccountType.WALLET -> Icons.Filled.AccountBalanceWallet to VioletGlow
        else -> Icons.Filled.AccountBalance to SapphireBlue
    }
    GlassCard(
        accentTint = tint,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        modifier = Modifier.width(156.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = account.account.name,
                style = MaterialTheme.typography.labelLarge,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = InrFormatter.format(account.balancePaise),
            style = AmountRowStyle,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MetricGlassTile(
    title: String,
    subtitle: String,
    amount: String,
    accent: Color,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        accentTint = accent,
        onClick = onClick,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = amount,
            style = AmountCardStyle,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun WealthNavRowCard(
    title: String,
    subtitle: String,
    amount: String,
    accent: Color,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    GlassCard(
        accentTint = accent,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = amount,
                    style = AmountRowStyle,
                    color = accent
                )
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = "Open $title",
                    tint = TextMuted
                )
            }
        }
    }
}

@Composable
fun TransactionRowItem(
    tx: TransactionEntity,
    category: CategoryEntity?,
    accountName: String,
    toAccountName: String?,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val (title, accent, signPrefix) = when (tx.type) {
        TransactionType.INCOME -> Triple(category?.name ?: "Income", EmeraldMint, "+")
        TransactionType.EXPENSE -> Triple(category?.name ?: "Expense", CoralRose, "-")
        TransactionType.TRANSFER -> Triple("Transfer", SapphireBlue, "")
        TransactionType.DEBT_REPAYMENT -> Triple("Debt Repayment", AmberGold, "-")
        TransactionType.RECEIVABLE_RECEIPT -> Triple("Receivable Received", EmeraldMint, "+")
        TransactionType.BORROW_MONEY -> Triple("Borrowed Money", VioletGlow, "+")
        TransactionType.LEND_MONEY -> Triple("Money Lent", SapphireBlue, "-")
        TransactionType.EMI_PAYMENT -> Triple("Loan EMI Paid", VioletGlow, "-")
        TransactionType.SAVINGS_DEPOSIT -> Triple("Savings Deposit", EmeraldMint, "")
        TransactionType.SAVINGS_WITHDRAWAL -> Triple("Savings Withdrawal", AmberGold, "")
        else -> Triple(tx.type, TextPrimary, "")
    }

    val accountLine = if (toAccountName != null) "$accountName → $toAccountName" else accountName

    GlassCard(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (tx.isFamilyExpense) {
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = AmberGold.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = tx.familyMember.ifBlank { "Family" },
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberGold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                val subtitleText = buildString {
                    append(accountLine)
                    append(" • ")
                    append(DateUtils.formatDayMonth(tx.dateMillis))
                    if (tx.note.isNotBlank()) {
                        append(" • ")
                        append(tx.note)
                    }
                }
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (tx.type == TransactionType.EMI_PAYMENT && (tx.principalPaise > 0L || tx.interestPaise > 0L)) {
                    Text(
                        text = "Principal ${InrFormatter.format(tx.principalPaise)} • Interest ${InrFormatter.format(tx.interestPaise)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = VioletGlow
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$signPrefix${InrFormatter.format(tx.amountPaise)}",
                    style = AmountRowStyle,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
                if (onDelete != null) {
                    Spacer(Modifier.height(2.dp))
                    Surface(
                        onClick = onDelete,
                        shape = RoundedCornerShape(8.dp),
                        color = CoralRose.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = "Delete",
                            style = MaterialTheme.typography.labelSmall,
                            color = CoralRose,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}
