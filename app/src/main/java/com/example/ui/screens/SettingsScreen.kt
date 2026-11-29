package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.DateUtils
import com.example.core.InrFormatter
import com.example.data.AccountEntity
import com.example.data.AccountType
import com.example.data.CategoryEntity
import com.example.data.CategoryType
import com.example.ui.MoneyMateUiState
import com.example.ui.components.CalculatorModalSheet
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.GlassAmountField
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPillChip
import com.example.ui.components.glassTextFieldColors
import com.example.ui.theme.AmberGold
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

@Composable
fun SettingsScreen(
    state: MoneyMateUiState,
    onAddAccount: (name: String, type: String, openingPaise: Long) -> Unit,
    onUpdateAccount: (AccountEntity) -> Unit,
    onDeleteAccount: (AccountEntity) -> Unit,
    onAddCategory: (name: String, type: String) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit,
    onEnablePin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onExportJsonBackup: (Uri) -> Unit,
    onImportJsonBackup: (Uri) -> Unit,
    onExportCsvTransactions: (Uri) -> Unit,
    onLoadDemoData: () -> Unit,
    onResetAllData: () -> Unit
) {
    var showAddAccountDialog by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<AccountEntity?>(null) }
    var deletingAccount by remember { mutableStateOf<AccountEntity?>(null) }

    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var deletingCategory by remember { mutableStateOf<CategoryEntity?>(null) }

    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showDisablePinConfirm by remember { mutableStateOf(false) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var showLoadDemoConfirm by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    // Android Storage Access Framework (SAF) Launchers — ZERO storage permissions required!
    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportJsonBackup(uri)
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pendingRestoreUri = uri
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) onExportCsvTransactions(uri)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Settings & Backup", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text("Accounts, categories, PIN lock & local SAF backup", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }

        // Offline Privacy Assurance Card
        item {
            GlassCard(accentTint = EmeraldMint, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Shield, contentDescription = null, tint = EmeraldMint, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("100% Offline & Private", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            text = "No internet permission, no cloud sync, no login, and no tracking. Your Indian Rupee (₹) records never leave this device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Backup & Restore (SAF JSON + CSV)
        item {
            GlassCard(accentTint = SapphireBlue, modifier = Modifier.fillMaxWidth()) {
                Text("Local Backup & Export", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(
                    text = "Save or restore all records to your phone storage using Android Storage Access Framework.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { exportJsonLauncher.launch("MoneyMate_Backup_${DateUtils.formatFileStamp()}.json") },
                    colors = ButtonDefaults.buttonColors(containerColor = SapphireBlue, contentColor = ObsidianDeep),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_json_button")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Export Full Backup (JSON)", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("import_json_button")
                ) {
                    Icon(Icons.Filled.Upload, contentDescription = null, tint = EmeraldMint, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Restore From Backup (JSON)", color = EmeraldMint, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { exportCsvLauncher.launch("MoneyMate_Transactions_${DateUtils.formatFileStamp()}.csv") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_csv_button")
                ) {
                    Icon(Icons.Filled.TableChart, contentDescription = null, tint = AmberGold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Export Transactions (CSV)", color = AmberGold, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // App PIN Lock
        item {
            GlassCard(accentTint = VioletGlow, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = VioletGlow, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("App PIN Lock", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                text = if (state.isPinEnabled) "Enabled (4-digit PIN required on open)" else "Optional 4-digit PIN lock is off",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { showPinSetupDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = VioletGlow, contentColor = ObsidianDeep),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pin_setup_button")
                    ) {
                        Text(if (state.isPinEnabled) "Change PIN" else "Enable PIN", fontWeight = FontWeight.Bold)
                    }
                    if (state.isPinEnabled) {
                        OutlinedButton(
                            onClick = { showDisablePinConfirm = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Disable PIN", color = CoralRose)
                        }
                    }
                }
            }
        }

        // Accounts Manager
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = EmeraldMint, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("My Accounts", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    TextButton(onClick = { showAddAccountDialog = true }) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = EmeraldMint, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add", color = EmeraldMint)
                    }
                }
                Spacer(Modifier.height(6.dp))
                state.accounts.forEachIndexed { idx, acc ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(acc.account.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(
                                text = "${acc.account.type} • Opening: ${InrFormatter.format(acc.account.openingBalancePaise)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(InrFormatter.format(acc.balancePaise), style = AmountRowStyle, color = EmeraldMint)
                            IconButton(onClick = { editingAccount = acc.account }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit account", tint = TextSecondary, modifier = Modifier.size(18.dp))
                            }
                            if (state.accounts.size > 1) {
                                IconButton(onClick = { deletingAccount = acc.account }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete account", tint = CoralRose, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    if (idx < state.accounts.lastIndex) HorizontalDivider(color = DividerGlass)
                }
            }
        }

        // Custom Categories Manager
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Category, contentDescription = null, tint = AmberGold, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Categories (${state.categories.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    TextButton(onClick = { showAddCategoryDialog = true }) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = AmberGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Custom", color = AmberGold)
                    }
                }
                Spacer(Modifier.height(6.dp))
                val customCategories = state.categories.filter { !it.isDefault }
                if (customCategories.isEmpty()) {
                    Text(
                        text = "Default Income & Expense categories are active. Tap + Custom to create your own.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                } else {
                    customCategories.forEach { cat ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(cat.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text(cat.type, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                            IconButton(onClick = { deletingCategory = cat }) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete category", tint = CoralRose, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Sample Demo Data & Reset
        item {
            GlassCard(accentTint = AmberGold, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Science, contentDescription = null, tint = AmberGold, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sample Demo Data & Reset", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (state.isDemoModeActive) {
                        "Sample Demo Data is currently loaded. Tap below to remove all demo entries and start fresh at ₹0."
                    } else {
                        "Want to preview charts, EMIs, debts and reports? You can load clearly labelled Sample Demo Data and remove it anytime."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(12.dp))
                if (state.isDemoModeActive) {
                    Button(
                        onClick = { showResetConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = CoralRose, contentColor = ObsidianDeep),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("remove_demo_data_button")
                    ) {
                        Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Remove Sample Demo Data (Reset to ₹0)", fontWeight = FontWeight.Bold)
                    }
                } else {
                    OutlinedButton(
                        onClick = { showLoadDemoConfirm = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("load_demo_data_button")
                    ) {
                        Text("Load Clearly Labelled Sample Demo Data", color = AmberGold, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { showResetConfirm = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Reset All App Data to ₹0", color = CoralRose)
                    }
                }
            }
        }
    }

    // --- Dialogs ---
    if (showAddAccountDialog) {
        AddEditAccountDialog(
            existing = null,
            onSave = { name, type, opening ->
                onAddAccount(name, type, opening)
                showAddAccountDialog = false
            },
            onDismiss = { showAddAccountDialog = false }
        )
    }

    editingAccount?.let { acc ->
        AddEditAccountDialog(
            existing = acc,
            onSave = { name, type, opening ->
                onUpdateAccount(acc.copy(name = name, type = type, openingBalancePaise = opening))
                editingAccount = null
            },
            onDismiss = { editingAccount = null }
        )
    }

    deletingAccount?.let { acc ->
        ConfirmActionDialog(
            title = "Delete Account '${acc.name}'?",
            message = "Accounts with existing transactions cannot be deleted until those transactions are removed.",
            onConfirm = {
                onDeleteAccount(acc)
                deletingAccount = null
            },
            onDismiss = { deletingAccount = null }
        )
    }

    if (showAddCategoryDialog) {
        var catName by remember { mutableStateOf("") }
        var catType by remember { mutableStateOf(CategoryType.EXPENSE) }
        AlertDialog(
            onDismissRequest = { showAddCategoryDialog = false },
            containerColor = ObsidianElevated,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Add Custom Category", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassPillChip(
                            label = "Expense",
                            selected = catType == CategoryType.EXPENSE,
                            selectedColor = CoralRose,
                            onClick = { catType = CategoryType.EXPENSE }
                        )
                        GlassPillChip(
                            label = "Income",
                            selected = catType == CategoryType.INCOME,
                            selectedColor = EmeraldMint,
                            onClick = { catType = CategoryType.INCOME }
                        )
                    }
                    OutlinedTextField(
                        value = catName,
                        onValueChange = { catName = it },
                        label = { Text("Category Name") },
                        singleLine = true,
                        colors = glassTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (catName.isNotBlank()) {
                            onAddCategory(catName.trim(), catType)
                            showAddCategoryDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldMint, contentColor = ObsidianDeep)
                ) {
                    Text("Add", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { showAddCategoryDialog = false }) { Text("Cancel", color = TextSecondary) } }
        )
    }

    deletingCategory?.let { cat ->
        ConfirmActionDialog(
            title = "Delete Category '${cat.name}'?",
            message = "Existing transactions will keep their amount and notes.",
            onConfirm = {
                onDeleteCategory(cat)
                deletingCategory = null
            },
            onDismiss = { deletingCategory = null }
        )
    }

    if (showPinSetupDialog) {
        SetupPinDialog(
            isUpdating = state.isPinEnabled,
            onConfirmPin = onEnablePin,
            onDismiss = { showPinSetupDialog = false }
        )
    }

    if (showDisablePinConfirm) {
        ConfirmActionDialog(
            title = "Disable PIN Lock?",
            message = "MoneyMate will open directly without asking for a PIN.",
            confirmLabel = "Disable",
            onConfirm = {
                onDisablePin()
                showDisablePinConfirm = false
            },
            onDismiss = { showDisablePinConfirm = false }
        )
    }

    pendingRestoreUri?.let { uri ->
        ConfirmActionDialog(
            title = "Restore Backup From File?",
            message = "Restoring a JSON backup will replace your current MoneyMate records with the data in this backup file.",
            confirmLabel = "Restore Now",
            confirmColor = EmeraldMint,
            onConfirm = {
                onImportJsonBackup(uri)
                pendingRestoreUri = null
            },
            onDismiss = { pendingRestoreUri = null }
        )
    }

    if (showLoadDemoConfirm) {
        ConfirmActionDialog(
            title = "Load Sample Demo Data?",
            message = "This replaces current records with clearly labelled [Demo] INR entries so you can explore every module. You can remove demo data in one tap anytime.",
            confirmLabel = "Load Demo",
            confirmColor = AmberGold,
            onConfirm = {
                onLoadDemoData()
                showLoadDemoConfirm = false
            },
            onDismiss = { showLoadDemoConfirm = false }
        )
    }

    if (showResetConfirm) {
        ConfirmActionDialog(
            title = "Reset All Financial Data?",
            message = "All transactions, debts, loans, EMIs, savings goals, assets, and investments will be erased and balances reset to ₹0. Export a JSON backup first if you want to keep your records.",
            confirmLabel = "Reset to ₹0",
            onConfirm = {
                onResetAllData()
                showResetConfirm = false
            },
            onDismiss = { showResetConfirm = false }
        )
    }
}

@Composable
private fun AddEditAccountDialog(
    existing: AccountEntity?,
    onSave: (name: String, type: String, openingPaise: Long) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var type by remember { mutableStateOf(existing?.type ?: AccountType.BANK) }
    var openingText by remember {
        mutableStateOf(
            if (existing != null && existing.openingBalancePaise != 0L) {
                InrFormatter.paiseToInputString(existing.openingBalancePaise)
            } else ""
        )
    }
    var error by remember { mutableStateOf<String?>(null) }
    var showCalc by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        shape = RoundedCornerShape(24.dp),
        title = { Text(if (existing == null) "Add Account" else "Edit Account", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Account Name (e.g., HDFC Bank, UPI)") },
                    singleLine = true,
                    colors = glassTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AccountType.all.forEach { t ->
                        GlassPillChip(
                            label = t,
                            selected = type == t,
                            onClick = { type = t }
                        )
                    }
                }
                GlassAmountField(
                    value = openingText,
                    onValueChange = { openingText = it },
                    label = "Opening Balance (₹0 if empty)",
                    onOpenCalculator = { showCalc = true }
                )
                if (error != null) Text(error!!, style = MaterialTheme.typography.bodySmall, color = CoralRose)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val opening = if (openingText.isBlank()) 0L else (InrFormatter.parseRupeesToPaise(openingText) ?: 0L)
                    if (name.isBlank()) {
                        error = "Enter an account name."
                    } else {
                        onSave(name.trim(), type, opening)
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
        CalculatorModalSheet(initialValue = openingText, onDismiss = { showCalc = false }, onConfirmAmount = { openingText = it })
    }
}
