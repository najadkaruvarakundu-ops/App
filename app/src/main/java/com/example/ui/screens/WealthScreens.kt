package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.example.core.AccountWithBalance
import com.example.core.InrFormatter
import com.example.data.AccountType
import com.example.data.AssetLiabilityEntity
import com.example.data.AssetLiabilityKind
import com.example.data.InvestmentEntity
import com.example.data.InvestmentType
import com.example.data.SavingsGoalEntity
import com.example.ui.MoneyMateUiState
import com.example.ui.components.CalculatorModalSheet
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyGlassState
import com.example.ui.components.GlassAmountField
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPillChip
import com.example.ui.components.GlassProgressBar
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.glassTextFieldColors
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmountCardStyle
import com.example.ui.theme.AmountRowStyle
import com.example.ui.theme.CoralRose
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.SapphireBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletGlow

// =========================================================================
// 1. SAVINGS GOALS SCREEN
// =========================================================================
@Composable
fun SavingsScreen(
    state: MoneyMateUiState,
    onBack: () -> Unit,
    onAddGoal: (name: String, targetPaise: Long, linkedAccId: Long?, note: String) -> Unit,
    onUpdateGoal: (SavingsGoalEntity) -> Unit,
    onDeleteGoal: (SavingsGoalEntity) -> Unit,
    onSavingsMovement: (goalId: Long, amountPaise: Long, fromAccId: Long, toAccId: Long?, isDeposit: Boolean, note: String) -> Unit
) {
    BackHandler(onBack = onBack)

    var showAddDialog by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var deletingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var movementGoal by remember { mutableStateOf<Pair<SavingsGoalEntity, Boolean>?>(null) } // goal to isDeposit

    Column(modifier = Modifier.fillMaxSize().testTag("savings_screen")) {
        SubScreenTopBar(
            title = "Savings Goals",
            subtitle = "Own-account transfers don't count as expenses",
            onBack = onBack,
            trailing = {
                Button(
                    onClick = { showAddDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldMint, contentColor = ObsidianDeep),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("add_savings_goal_btn")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Goal", fontWeight = FontWeight.Bold)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                val totalTarget = state.savingsGoals.sumOf { it.targetAmountPaise }
                val totalSaved = state.savingsGoals.sumOf { it.savedAmountPaise }
                GlassCard(accentTint = EmeraldMint, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Total Savings", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                            Text(InrFormatter.format(state.dashboard.totalSavingsPaise), style = AmountCardStyle, color = EmeraldMint)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Goals Target", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                            Text(InrFormatter.format(totalTarget), style = AmountRowStyle, color = TextPrimary)
                        }
                    }
                    if (totalTarget > 0L) {
                        Spacer(Modifier.height(10.dp))
                        GlassProgressBar(
                            progress = (totalSaved.toFloat() / totalTarget.toFloat()).coerceIn(0f, 1f),
                            color = EmeraldMint
                        )
                    }
                }
            }

            if (state.savingsGoals.isEmpty()) {
                item {
                    EmptyGlassState(
                        icon = Icons.Filled.Savings,
                        title = "No savings goals yet",
                        description = "Create a goal like Emergency Fund or Home Down Payment. Deposits shift money to savings without counting as expenses.",
                        actionLabel = "Create First Goal",
                        onAction = { showAddDialog = true }
                    )
                }
            } else {
                items(state.savingsGoals, key = { it.id }) { goal ->
                    val progress = if (goal.targetAmountPaise > 0L) {
                        (goal.savedAmountPaise.toFloat() / goal.targetAmountPaise.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    val pct = (progress * 100).toInt()

                    GlassCard(accentTint = EmeraldMint, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(goal.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                if (goal.note.isNotBlank()) {
                                    Text(goal.note, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                }
                            }
                            Row {
                                IconButton(onClick = { editingGoal = goal }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit goal", tint = TextSecondary, modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { deletingGoal = goal }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete goal", tint = CoralRose, modifier = Modifier.size(20.dp))
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${InrFormatter.format(goal.savedAmountPaise)} / ${InrFormatter.format(goal.targetAmountPaise)}",
                                style = AmountRowStyle,
                                color = EmeraldMint
                            )
                            Text("$pct%", style = MaterialTheme.typography.labelLarge, color = AmberGold)
                        }
                        Spacer(Modifier.height(8.dp))
                        GlassProgressBar(progress = progress, color = EmeraldMint)
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { movementGoal = goal to true },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldMint, contentColor = ObsidianDeep),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Deposit", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { movementGoal = goal to false },
                                enabled = goal.savedAmountPaise > 0L,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Withdraw", color = if (goal.savedAmountPaise > 0L) AmberGold else TextMuted)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddEditSavingsGoalDialog(
            existing = null,
            accounts = state.accounts,
            onSave = { name, target, linkedAccId, note ->
                onAddGoal(name, target, linkedAccId, note)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }

    editingGoal?.let { goal ->
        AddEditSavingsGoalDialog(
            existing = goal,
            accounts = state.accounts,
            onSave = { name, target, linkedAccId, note ->
                onUpdateGoal(goal.copy(name = name, targetAmountPaise = target, linkedAccountId = linkedAccId, note = note))
                editingGoal = null
            },
            onDismiss = { editingGoal = null }
        )
    }

    movementGoal?.let { (goal, isDeposit) ->
        SavingsMovementDialog(
            goal = goal,
            isDeposit = isDeposit,
            accounts = state.accounts,
            onConfirm = { amt, fromAcc, toAcc, note ->
                onSavingsMovement(goal.id, amt, fromAcc, toAcc, isDeposit, note)
                movementGoal = null
            },
            onDismiss = { movementGoal = null }
        )
    }

    deletingGoal?.let { goal ->
        ConfirmActionDialog(
            title = "Delete '${goal.name}'?",
            message = "This removes the savings goal and its linked transfer history.",
            onConfirm = {
                onDeleteGoal(goal)
                deletingGoal = null
            },
            onDismiss = { deletingGoal = null }
        )
    }
}

@Composable
private fun AddEditSavingsGoalDialog(
    existing: SavingsGoalEntity?,
    accounts: List<AccountWithBalance>,
    onSave: (name: String, targetPaise: Long, linkedAccId: Long?, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    val defaultSavingsAcc = accounts.firstOrNull { it.account.type == AccountType.SAVINGS }?.account?.id
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var targetText by remember { mutableStateOf(existing?.let { InrFormatter.paiseToInputString(it.targetAmountPaise) } ?: "") }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var linkedAccId by remember { mutableStateOf(existing?.linkedAccountId ?: defaultSavingsAcc) }
    var error by remember { mutableStateOf<String?>(null) }
    var showCalc by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        shape = RoundedCornerShape(24.dp),
        title = { Text(if (existing == null) "New Savings Goal" else "Edit Savings Goal", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Goal Name (e.g., Emergency Fund)") },
                    singleLine = true,
                    colors = glassTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                GlassAmountField(
                    value = targetText,
                    onValueChange = { targetText = it; error = null },
                    label = "Target Amount (INR)",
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
                if (error != null) Text(error!!, style = MaterialTheme.typography.bodySmall, color = CoralRose)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val paise = InrFormatter.parseRupeesToPaise(targetText)
                    when {
                        name.isBlank() -> error = "Enter a goal name."
                        paise == null || paise <= 0L -> error = "Enter a target amount above ₹0."
                        else -> onSave(name.trim(), paise, linkedAccId, note.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldMint, contentColor = ObsidianDeep)
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) } }
    )

    if (showCalc) {
        CalculatorModalSheet(initialValue = targetText, onDismiss = { showCalc = false }, onConfirmAmount = { targetText = it })
    }
}

@Composable
private fun SavingsMovementDialog(
    goal: SavingsGoalEntity,
    isDeposit: Boolean,
    accounts: List<AccountWithBalance>,
    onConfirm: (amountPaise: Long, fromAccId: Long, toAccId: Long?, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    val savingsAcc = accounts.firstOrNull { it.account.type == AccountType.SAVINGS }?.account?.id
        ?: goal.linkedAccountId
        ?: accounts.lastOrNull()?.account?.id
        ?: 0L
    val bankOrCashAcc = accounts.firstOrNull { it.account.type != AccountType.SAVINGS }?.account?.id
        ?: accounts.firstOrNull()?.account?.id
        ?: 0L

    var amountText by remember { mutableStateOf("") }
    var fromAccountId by remember { mutableLongStateOf(if (isDeposit) bankOrCashAcc else savingsAcc) }
    var toAccountId by remember { mutableLongStateOf(if (isDeposit) savingsAcc else bankOrCashAcc) }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var showCalc by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        shape = RoundedCornerShape(24.dp),
        title = { Text(if (isDeposit) "Deposit to ${goal.name}" else "Withdraw from ${goal.name}", color = TextPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassAmountField(
                    value = amountText,
                    onValueChange = { amountText = it; error = null },
                    label = "Amount (INR)",
                    onOpenCalculator = { showCalc = true }
                )
                Text("From Account", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    accounts.forEach { acc ->
                        GlassPillChip(
                            label = acc.account.name,
                            selected = fromAccountId == acc.account.id,
                            onClick = { fromAccountId = acc.account.id }
                        )
                    }
                }
                Text("To Account", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    accounts.forEach { acc ->
                        GlassPillChip(
                            label = acc.account.name,
                            selected = toAccountId == acc.account.id,
                            selectedColor = SapphireBlue,
                            onClick = { toAccountId = acc.account.id }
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
                    text = if (isDeposit) "Transferred between your own accounts — will NOT count as an expense."
                    else "Transferred back to your account — will NOT count as new income.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                if (error != null) Text(error!!, style = MaterialTheme.typography.bodySmall, color = CoralRose)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val paise = InrFormatter.parseRupeesToPaise(amountText)
                    when {
                        paise == null || paise <= 0L -> error = "Enter an amount above ₹0."
                        !isDeposit && paise > goal.savedAmountPaise -> error = "Cannot exceed saved balance ${InrFormatter.format(goal.savedAmountPaise)}."
                        else -> onConfirm(paise, fromAccountId, toAccountId, note.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDeposit) EmeraldMint else AmberGold,
                    contentColor = ObsidianDeep
                )
            ) {
                Text(if (isDeposit) "Deposit" else "Withdraw", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) } }
    )

    if (showCalc) {
        CalculatorModalSheet(initialValue = amountText, onDismiss = { showCalc = false }, onConfirmAmount = { amountText = it })
    }
}

// =========================================================================
// 2. ASSETS & LIABILITIES SCREEN
// =========================================================================
@Composable
fun AssetsLiabilitiesScreen(
    state: MoneyMateUiState,
    onBack: () -> Unit,
    onAdd: (name: String, kind: String, category: String, valuePaise: Long, note: String) -> Unit,
    onUpdate: (AssetLiabilityEntity) -> Unit,
    onDelete: (AssetLiabilityEntity) -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedKind by remember { mutableStateOf(AssetLiabilityKind.ASSET) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<AssetLiabilityEntity?>(null) }
    var deletingItem by remember { mutableStateOf<AssetLiabilityEntity?>(null) }

    val itemsList = remember(state.assetsLiabilities, selectedKind) {
        state.assetsLiabilities.filter { it.kind == selectedKind }
    }

    Column(modifier = Modifier.fillMaxSize().testTag("assets_liabilities_screen")) {
        SubScreenTopBar(
            title = "Assets & Liabilities",
            subtitle = "Net Worth ${InrFormatter.format(state.dashboard.netWorthPaise)}",
            onBack = onBack,
            trailing = {
                Button(
                    onClick = { showAddDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selectedKind == AssetLiabilityKind.ASSET) SapphireBlue else CoralRose,
                        contentColor = ObsidianDeep
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (selectedKind == AssetLiabilityKind.ASSET) "Asset" else "Liability", fontWeight = FontWeight.Bold)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassCard(accentTint = SapphireBlue, modifier = Modifier.weight(1f)) {
                        Text("Total Assets", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        Text(InrFormatter.format(state.dashboard.totalAssetsPaise), style = AmountRowStyle, color = SapphireBlue)
                        Text("Manual: ${InrFormatter.formatCompact(state.dashboard.manualAssetsPaise)}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                    GlassCard(accentTint = CoralRose, modifier = Modifier.weight(1f)) {
                        Text("Total Liabilities", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        Text(InrFormatter.format(state.dashboard.totalLiabilitiesPaise), style = AmountRowStyle, color = CoralRose)
                        Text("Manual: ${InrFormatter.formatCompact(state.dashboard.manualLiabilitiesPaise)}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassPillChip(
                        label = "Manual Assets",
                        selected = selectedKind == AssetLiabilityKind.ASSET,
                        selectedColor = SapphireBlue,
                        onClick = { selectedKind = AssetLiabilityKind.ASSET }
                    )
                    GlassPillChip(
                        label = "Other Liabilities",
                        selected = selectedKind == AssetLiabilityKind.LIABILITY,
                        selectedColor = CoralRose,
                        onClick = { selectedKind = AssetLiabilityKind.LIABILITY }
                    )
                }
            }

            if (itemsList.isEmpty()) {
                item {
                    val isAsset = selectedKind == AssetLiabilityKind.ASSET
                    EmptyGlassState(
                        icon = if (isAsset) Icons.Filled.PieChart else Icons.Filled.AccountBalance,
                        title = if (isAsset) "No manual assets recorded" else "No other liabilities recorded",
                        description = if (isAsset) {
                            "Record property, vehicles, jewellery, or equipment. Cash, savings, receivables & investments are already included in Total Assets."
                        } else {
                            "Record credit card balances, pending taxes, or other obligations. Personal debts & loans are already included in Total Liabilities."
                        },
                        actionLabel = if (isAsset) "Add Asset" else "Add Liability",
                        onAction = { showAddDialog = true }
                    )
                }
            } else {
                items(itemsList, key = { it.id }) { item ->
                    val accent = if (item.kind == AssetLiabilityKind.ASSET) SapphireBlue else CoralRose
                    GlassCard(accentTint = accent, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    text = buildString {
                                        append(item.category)
                                        if (item.note.isNotBlank()) append(" • ${item.note}")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(InrFormatter.format(item.valuePaise), style = AmountRowStyle, color = accent, fontWeight = FontWeight.Bold)
                                IconButton(onClick = { editingItem = item }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = TextSecondary, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { deletingItem = item }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = CoralRose, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddEditAssetLiabilityDialog(
            kind = selectedKind,
            existing = null,
            onSave = { name, category, value, note ->
                onAdd(name, selectedKind, category, value, note)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }

    editingItem?.let { item ->
        AddEditAssetLiabilityDialog(
            kind = item.kind,
            existing = item,
            onSave = { name, category, value, note ->
                onUpdate(item.copy(name = name, category = category, valuePaise = value, note = note))
                editingItem = null
            },
            onDismiss = { editingItem = null }
        )
    }

    deletingItem?.let { item ->
        ConfirmActionDialog(
            title = "Delete '${item.name}'?",
            message = "This will remove '${item.name}' from your balance sheet.",
            onConfirm = {
                onDelete(item)
                deletingItem = null
            },
            onDismiss = { deletingItem = null }
        )
    }
}

@Composable
private fun AddEditAssetLiabilityDialog(
    kind: String,
    existing: AssetLiabilityEntity?,
    onSave: (name: String, category: String, valuePaise: Long, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    val isAsset = kind == AssetLiabilityKind.ASSET
    val presets = if (isAsset) listOf("Property", "Vehicle", "Jewellery", "Electronics", "Other")
    else listOf("Credit Card", "Tax Due", "Pending Bill", "Other")

    var name by remember { mutableStateOf(existing?.name ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: presets.first()) }
    var valueText by remember { mutableStateOf(existing?.let { InrFormatter.paiseToInputString(it.valuePaise) } ?: "") }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var error by remember { mutableStateOf<String?>(null) }
    var showCalc by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        shape = RoundedCornerShape(24.dp),
        title = { Text(if (existing == null) "Add ${if (isAsset) "Asset" else "Liability"}" else "Edit Record", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Name") },
                    singleLine = true,
                    colors = glassTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { preset ->
                        GlassPillChip(
                            label = preset,
                            selected = category == preset,
                            selectedColor = if (isAsset) SapphireBlue else CoralRose,
                            onClick = { category = preset }
                        )
                    }
                }
                GlassAmountField(
                    value = valueText,
                    onValueChange = { valueText = it; error = null },
                    label = "Current Value (INR)",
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
                if (error != null) Text(error!!, style = MaterialTheme.typography.bodySmall, color = CoralRose)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val paise = InrFormatter.parseRupeesToPaise(valueText)
                    when {
                        name.isBlank() -> error = "Enter a name."
                        paise == null || paise <= 0L -> error = "Enter a value above ₹0."
                        else -> onSave(name.trim(), category, paise, note.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldMint, contentColor = ObsidianDeep)
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) } }
    )

    if (showCalc) {
        CalculatorModalSheet(initialValue = valueText, onDismiss = { showCalc = false }, onConfirmAmount = { valueText = it })
    }
}

// =========================================================================
// 3. INVESTMENTS SCREEN (Gold, Deposits, Mutual Funds, Other)
// =========================================================================
@Composable
fun InvestmentsScreen(
    state: MoneyMateUiState,
    onBack: () -> Unit,
    onAdd: (name: String, type: String, investedPaise: Long, currentPaise: Long, note: String) -> Unit,
    onUpdate: (InvestmentEntity) -> Unit,
    onDelete: (InvestmentEntity) -> Unit
) {
    BackHandler(onBack = onBack)

    var showAddDialog by remember { mutableStateOf(false) }
    var editingInv by remember { mutableStateOf<InvestmentEntity?>(null) }
    var deletingInv by remember { mutableStateOf<InvestmentEntity?>(null) }

    val totalInvested = state.dashboard.totalInvestmentsInvestedPaise
    val totalValue = state.dashboard.totalInvestmentsValuePaise
    val totalPl = totalValue - totalInvested
    val totalReturnPct = if (totalInvested > 0L) (totalPl.toDouble() / totalInvested.toDouble()) * 100.0 else 0.0

    Column(modifier = Modifier.fillMaxSize().testTag("investments_screen")) {
        SubScreenTopBar(
            title = "Investments",
            subtitle = "Gold, Deposits, Mutual Funds & Other",
            onBack = onBack,
            trailing = {
                Button(
                    onClick = { showAddDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianDeep),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add", fontWeight = FontWeight.Bold)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard(accentTint = AmberGold, modifier = Modifier.fillMaxWidth()) {
                    Text("Current Portfolio Value", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    Spacer(Modifier.height(4.dp))
                    Text(InrFormatter.format(totalValue), style = AmountCardStyle, color = AmberGold)
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Invested: ${InrFormatter.format(totalInvested)}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        val plColor = if (totalPl >= 0L) EmeraldMint else CoralRose
                        Text(
                            text = "${InrFormatter.format(totalPl, showPlusSign = true)} (${String.format(java.util.Locale.US, "%.1f", totalReturnPct)}%)",
                            style = MaterialTheme.typography.labelLarge,
                            color = plColor
                        )
                    }
                }
            }

            if (state.investments.isEmpty()) {
                item {
                    EmptyGlassState(
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        title = "No investments tracked yet",
                        description = "Manually record your Gold, Fixed/Recurring Deposits, Mutual Funds, or other investments offline.",
                        actionLabel = "Add Investment",
                        onAction = { showAddDialog = true }
                    )
                }
            } else {
                items(state.investments, key = { it.id }) { inv ->
                    val pl = inv.profitLossPaise
                    val plColor = if (pl >= 0L) EmeraldMint else CoralRose
                    val typeLabel = when (inv.investmentType) {
                        InvestmentType.GOLD -> "Gold"
                        InvestmentType.DEPOSIT -> "Deposit (FD/RD)"
                        InvestmentType.MUTUAL_FUND -> "Mutual Fund"
                        else -> "Other"
                    }
                    val accent = when (inv.investmentType) {
                        InvestmentType.GOLD -> AmberGold
                        InvestmentType.DEPOSIT -> SapphireBlue
                        InvestmentType.MUTUAL_FUND -> EmeraldMint
                        else -> VioletGlow
                    }

                    GlassCard(accentTint = accent, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(inv.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    text = buildString {
                                        append(typeLabel)
                                        if (inv.note.isNotBlank()) append(" • ${inv.note}")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                            Row {
                                IconButton(onClick = { editingInv = inv }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = TextSecondary, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { deletingInv = inv }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = CoralRose, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Invested", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(InrFormatter.format(inv.investedPaise), style = AmountRowStyle, color = TextSecondary)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Current", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(InrFormatter.format(inv.currentValuePaise), style = AmountRowStyle, color = TextPrimary, fontWeight = FontWeight.Bold)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Gain / Loss", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(InrFormatter.format(pl, showPlusSign = true), style = AmountRowStyle, color = plColor)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddEditInvestmentDialog(
            existing = null,
            onSave = { name, type, invested, current, note ->
                onAdd(name, type, invested, current, note)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }

    editingInv?.let { inv ->
        AddEditInvestmentDialog(
            existing = inv,
            onSave = { name, type, invested, current, note ->
                onUpdate(inv.copy(name = name, investmentType = type, investedPaise = invested, currentValuePaise = current, note = note))
                editingInv = null
            },
            onDismiss = { editingInv = null }
        )
    }

    deletingInv?.let { inv ->
        ConfirmActionDialog(
            title = "Delete '${inv.name}'?",
            message = "This will remove this investment holding from your portfolio.",
            onConfirm = {
                onDelete(inv)
                deletingInv = null
            },
            onDismiss = { deletingInv = null }
        )
    }
}

@Composable
private fun AddEditInvestmentDialog(
    existing: InvestmentEntity?,
    onSave: (name: String, type: String, investedPaise: Long, currentPaise: Long, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var type by remember { mutableStateOf(existing?.investmentType ?: InvestmentType.GOLD) }
    var investedText by remember { mutableStateOf(existing?.let { InrFormatter.paiseToInputString(it.investedPaise) } ?: "") }
    var currentText by remember { mutableStateOf(existing?.let { InrFormatter.paiseToInputString(it.currentValuePaise) } ?: "") }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var error by remember { mutableStateOf<String?>(null) }
    var calcTarget by remember { mutableStateOf<String?>(null) } // "invested" or "current"

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        shape = RoundedCornerShape(24.dp),
        title = { Text(if (existing == null) "Add Investment" else "Edit Investment", color = TextPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        InvestmentType.GOLD to "Gold",
                        InvestmentType.DEPOSIT to "Deposit",
                        InvestmentType.MUTUAL_FUND to "Mutual Fund",
                        InvestmentType.OTHER to "Other"
                    ).forEach { (key, label) ->
                        GlassPillChip(
                            label = label,
                            selected = type == key,
                            selectedColor = AmberGold,
                            onClick = { type = key }
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Investment Name") },
                    singleLine = true,
                    colors = glassTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                GlassAmountField(
                    value = investedText,
                    onValueChange = { investedText = it; error = null },
                    label = "Invested Amount (INR)",
                    onOpenCalculator = { calcTarget = "invested" }
                )
                GlassAmountField(
                    value = currentText,
                    onValueChange = { currentText = it; error = null },
                    label = "Current Value (INR)",
                    onOpenCalculator = { calcTarget = "current" }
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
                if (error != null) Text(error!!, style = MaterialTheme.typography.bodySmall, color = CoralRose)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val invP = InrFormatter.parseRupeesToPaise(investedText)
                    val curP = InrFormatter.parseRupeesToPaise(currentText) ?: invP
                    when {
                        name.isBlank() -> error = "Enter an investment name."
                        invP == null || invP <= 0L -> error = "Enter valid invested amount."
                        curP == null || curP < 0L -> error = "Enter valid current value."
                        else -> onSave(name.trim(), type, invP, curP, note.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianDeep)
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) } }
    )

    calcTarget?.let { target ->
        CalculatorModalSheet(
            initialValue = if (target == "invested") investedText else currentText,
            onDismiss = { calcTarget = null },
            onConfirmAmount = { computed ->
                if (target == "invested") investedText = computed else currentText = computed
            }
        )
    }
}
