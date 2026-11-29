package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.core.AccountingEngine
import com.example.core.DateUtils
import com.example.core.InrFormatter
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.ui.MoneyMateUiState
import com.example.ui.components.BarComparisonPoint
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.EmptyGlassState
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPillChip
import com.example.ui.components.GlassProgressBar
import com.example.ui.components.GlassSectionHeader
import com.example.ui.components.IncomeExpenseBarChart
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmountCardStyle
import com.example.ui.theme.AmountRowStyle
import com.example.ui.theme.CoralRose
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.SapphireBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletGlow
import java.util.Calendar

private enum class ReportPeriod(val label: String) {
    DAILY("Daily"),
    MONTHLY("Monthly"),
    YEARLY("Yearly")
}

@Composable
fun ReportsScreen(
    state: MoneyMateUiState,
    onEditTransaction: (TransactionEntity) -> Unit
) {
    var period by remember { mutableStateOf(ReportPeriod.MONTHLY) }
    var anchorMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val (startMillis, endMillis, periodLabel) = remember(period, anchorMillis) {
        when (period) {
            ReportPeriod.DAILY -> Triple(
                DateUtils.startOfDay(anchorMillis),
                DateUtils.endOfDay(anchorMillis),
                DateUtils.formatShortDate(anchorMillis)
            )
            ReportPeriod.MONTHLY -> {
                val y = DateUtils.yearOf(anchorMillis)
                val m = DateUtils.monthOf(anchorMillis)
                Triple(DateUtils.startOfMonth(y, m), DateUtils.endOfMonth(y, m), DateUtils.formatMonthYear(anchorMillis))
            }
            ReportPeriod.YEARLY -> {
                val y = DateUtils.yearOf(anchorMillis)
                Triple(DateUtils.startOfYear(y), DateUtils.endOfYear(y), DateUtils.formatYear(anchorMillis))
            }
        }
    }

    val report = remember(state.transactions, state.categories, startMillis, endMillis) {
        AccountingEngine.computePeriodReport(
            transactions = state.transactions,
            categories = state.categories,
            startMillis = startMillis,
            endMillis = endMillis
        )
    }

    val trendPoints = remember(state.transactions, period, anchorMillis) {
        when (period) {
            ReportPeriod.DAILY -> {
                (-5..0).map { offset ->
                    val d = DateUtils.shiftDays(anchorMillis, offset)
                    val s = DateUtils.startOfDay(d)
                    val e = DateUtils.endOfDay(d)
                    val txs = state.transactions.filter { it.dateMillis in s..e }
                    BarComparisonPoint(
                        label = DateUtils.formatDayMonth(d).take(6),
                        incomePaise = txs.filter { it.type == TransactionType.INCOME }.sumOf { it.amountPaise },
                        expensePaise = txs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountPaise }
                    )
                }
            }
            ReportPeriod.MONTHLY -> {
                (-5..0).map { offset ->
                    val mDate = DateUtils.shiftMonths(anchorMillis, offset)
                    val y = DateUtils.yearOf(mDate)
                    val m = DateUtils.monthOf(mDate)
                    val s = DateUtils.startOfMonth(y, m)
                    val e = DateUtils.endOfMonth(y, m)
                    val txs = state.transactions.filter { it.dateMillis in s..e }
                    BarComparisonPoint(
                        label = DateUtils.formatMonthYear(mDate).take(3),
                        incomePaise = txs.filter { it.type == TransactionType.INCOME }.sumOf { it.amountPaise },
                        expensePaise = txs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountPaise }
                    )
                }
            }
            ReportPeriod.YEARLY -> {
                val y = DateUtils.yearOf(anchorMillis)
                listOf(
                    "Q1" to (Calendar.JANUARY to Calendar.MARCH),
                    "Q2" to (Calendar.APRIL to Calendar.JUNE),
                    "Q3" to (Calendar.JULY to Calendar.SEPTEMBER),
                    "Q4" to (Calendar.OCTOBER to Calendar.DECEMBER)
                ).map { (qLabel, months) ->
                    val s = DateUtils.startOfMonth(y, months.first)
                    val e = DateUtils.endOfMonth(y, months.second)
                    val txs = state.transactions.filter { it.dateMillis in s..e }
                    BarComparisonPoint(
                        label = qLabel,
                        incomePaise = txs.filter { it.type == TransactionType.INCOME }.sumOf { it.amountPaise },
                        expensePaise = txs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountPaise }
                    )
                }
            }
        }
    }

    val categoryMap = remember(state.categories) { state.categories.associateBy { it.id } }
    val accountMap = remember(state.accounts) { state.accounts.associateBy { it.account.id } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("reports_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Reports & Analytics", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text("Daily, monthly & yearly INR insights", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }

        // Period Switcher (Daily / Monthly / Yearly)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReportPeriod.entries.forEach { p ->
                    GlassPillChip(
                        label = p.label,
                        selected = period == p,
                        selectedColor = EmeraldMint,
                        onClick = { period = p },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("report_period_${p.name.lowercase()}")
                    )
                }
            }
        }

        // Date Navigation Bar (< Period >)
        item {
            GlassCard(
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            anchorMillis = when (period) {
                                ReportPeriod.DAILY -> DateUtils.shiftDays(anchorMillis, -1)
                                ReportPeriod.MONTHLY -> DateUtils.shiftMonths(anchorMillis, -1)
                                ReportPeriod.YEARLY -> DateUtils.shiftYears(anchorMillis, -1)
                            }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous period", tint = TextPrimary)
                    }
                    Text(
                        text = periodLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = EmeraldMint,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = {
                            anchorMillis = when (period) {
                                ReportPeriod.DAILY -> DateUtils.shiftDays(anchorMillis, 1)
                                ReportPeriod.MONTHLY -> DateUtils.shiftMonths(anchorMillis, 1)
                                ReportPeriod.YEARLY -> DateUtils.shiftYears(anchorMillis, 1)
                            }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next period", tint = TextPrimary)
                    }
                }
            }
        }

        // Summary Row
        item {
            GlassCard(accentTint = SapphireBlue, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Income", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        Text(InrFormatter.format(report.incomePaise), style = AmountRowStyle, color = EmeraldMint)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Expense", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        Text(InrFormatter.format(report.expensePaise), style = AmountRowStyle, color = CoralRose)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Net Flow", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        Text(
                            text = InrFormatter.format(report.netCashflowPaise, showPlusSign = true),
                            style = AmountRowStyle,
                            color = if (report.netCashflowPaise >= 0L) EmeraldMint else CoralRose,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Income vs Expense Bar Chart
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = when (period) {
                        ReportPeriod.DAILY -> "6-Day Income vs Expense"
                        ReportPeriod.MONTHLY -> "6-Month Income vs Expense"
                        ReportPeriod.YEARLY -> "Quarterly Income vs Expense"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(Modifier.height(10.dp))
                IncomeExpenseBarChart(points = trendPoints)
            }
        }

        // Expense Category Donut Chart
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Expense Breakdown", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(12.dp))
                if (report.expenseByCategory.isEmpty()) {
                    Text(
                        text = "No expenses recorded in $periodLabel.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                } else {
                    CategoryDonutChart(
                        items = report.expenseByCategory,
                        totalPaise = report.expensePaise,
                        centerLabel = "Expenses"
                    )
                    Spacer(Modifier.height(14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        report.expenseByCategory.forEach { cat ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(cat.categoryName, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Text(InrFormatter.format(cat.totalPaise), style = AmountRowStyle, color = TextPrimary)
                            }
                        }
                    }
                }
            }
        }

        // Family Expense Breakdown
        if (report.familyExpensePaise > 0L) {
            item {
                GlassCard(accentTint = AmberGold, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.FamilyRestroom, contentDescription = null, tint = AmberGold, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Family Expenses ($periodLabel)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(InrFormatter.format(report.familyExpensePaise), style = AmountCardStyle, color = AmberGold)
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        report.familyByMember.forEach { m ->
                            Column {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(m.categoryName, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                    Text(InrFormatter.format(m.totalPaise), style = AmountRowStyle, color = AmberGold)
                                }
                                Spacer(Modifier.height(4.dp))
                                GlassProgressBar(progress = m.percentage, color = AmberGold)
                            }
                        }
                    }
                }
            }
        }

        // Non-Income / Non-Expense Capital Movements (Accounting Transparency)
        item {
            GlassCard(accentTint = VioletGlow, modifier = Modifier.fillMaxWidth()) {
                Text("Debt, EMI & Savings Activity", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(
                    text = "Tracked separately so transfers, repayments & receipts never distort income or expenses.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Spacer(Modifier.height(10.dp))
                MovementStatRow("Loan EMI Principal Paid", report.emiPrincipalPaise, VioletGlow)
                MovementStatRow("Loan EMI Interest Paid", report.emiInterestPaise, AmberGold)
                MovementStatRow("Personal Debt Repaid", report.debtRepaidPaise, CoralRose)
                MovementStatRow("Receivables Collected", report.receivableCollectedPaise, EmeraldMint)
                MovementStatRow("Savings Deposited", report.savingsDepositedPaise, SapphireBlue)
            }
        }

        // Period Transaction History
        item {
            GlassSectionHeader(
                title = "History for $periodLabel",
                subtitle = "${report.filteredTransactions.size} record(s)"
            )
        }

        if (report.filteredTransactions.isEmpty()) {
            item {
                EmptyGlassState(
                    icon = Icons.Filled.BarChart,
                    title = "No records in $periodLabel",
                    description = "Use the arrows above to browse other dates, or record new transactions from Home."
                )
            }
        } else {
            items(report.filteredTransactions, key = { it.id }) { tx ->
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
private fun MovementStatRow(label: String, amountPaise: Long, tint: androidx.compose.ui.graphics.Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text(InrFormatter.format(amountPaise), style = AmountRowStyle, color = tint)
    }
}
