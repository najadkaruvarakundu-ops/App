package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AccountWithBalance
import com.example.core.DateUtils
import com.example.core.InrFormatter
import com.example.data.CategoryEntity
import com.example.data.CategoryType
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.ui.components.CalculatorModalSheet
import com.example.ui.components.GlassAmountField
import com.example.ui.components.GlassPillChip
import com.example.ui.components.glassTextFieldColors
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralRose
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.GlassBorderBright
import com.example.ui.theme.GlassSurfaceSubtle
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.SapphireBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Calendar

private val FamilyMemberPresets = listOf("Parents", "Spouse", "Kids", "Household", "Siblings")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditTransactionSheet(
    accounts: List<AccountWithBalance>,
    categories: List<CategoryEntity>,
    initialType: String = TransactionType.EXPENSE,
    editingTransaction: TransactionEntity? = null,
    onAddCategory: (name: String, type: String) -> Unit,
    onSaveNew: (
        type: String,
        amountPaise: Long,
        accountId: Long,
        toAccountId: Long?,
        categoryId: Long?,
        dateMillis: Long,
        note: String,
        isFamilyExpense: Boolean,
        familyMember: String
    ) -> Unit,
    onSaveEdit: (TransactionEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditing = editingTransaction != null
    val isStandardType = editingTransaction == null || editingTransaction.type in listOf(
        TransactionType.INCOME, TransactionType.EXPENSE, TransactionType.TRANSFER
    )

    var selectedType by remember {
        mutableStateOf(editingTransaction?.type ?: initialType)
    }
    var amountText by remember {
        mutableStateOf(editingTransaction?.let { InrFormatter.paiseToInputString(it.amountPaise) } ?: "")
    }
    var selectedAccountId by remember {
        mutableLongStateOf(
            editingTransaction?.accountId
                ?: accounts.firstOrNull()?.account?.id
                ?: 0L
        )
    }
    var selectedToAccountId by remember {
        mutableStateOf(
            editingTransaction?.toAccountId
                ?: accounts.getOrNull(1)?.account?.id
                ?: accounts.firstOrNull()?.account?.id
        )
    }
    var selectedCategoryId by remember {
        mutableStateOf(editingTransaction?.categoryId)
    }
    var dateMillis by remember {
        mutableLongStateOf(editingTransaction?.dateMillis ?: System.currentTimeMillis())
    }
    var note by remember {
        mutableStateOf(editingTransaction?.note ?: "")
    }
    var isFamilyExpense by remember {
        mutableStateOf(editingTransaction?.isFamilyExpense ?: false)
    }
    var familyMember by remember {
        mutableStateOf(editingTransaction?.familyMember ?: "")
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showCalculator by remember { mutableStateOf(false) }
    var showNewCategoryDialog by remember { mutableStateOf(false) }

    val filteredCategories = remember(categories, selectedType) {
        when (selectedType) {
            TransactionType.INCOME -> categories.filter { it.type == CategoryType.INCOME }
            TransactionType.EXPENSE -> categories.filter { it.type == CategoryType.EXPENSE }
            else -> emptyList()
        }
    }

    LaunchedEffect(selectedType, filteredCategories) {
        if (selectedType == TransactionType.INCOME || selectedType == TransactionType.EXPENSE) {
            if (filteredCategories.none { it.id == selectedCategoryId }) {
                selectedCategoryId = filteredCategories.firstOrNull()?.id
            }
        } else {
            selectedCategoryId = null
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianElevated,
        scrimColor = Color.Black.copy(alpha = 0.70f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (isEditing) "Edit Transaction" else "Record Transaction",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )

            // Type Switcher (only editable for standard Income/Expense/Transfer)
            if (isStandardType) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassPillChip(
                        label = "Expense",
                        selected = selectedType == TransactionType.EXPENSE,
                        selectedColor = CoralRose,
                        onClick = { selectedType = TransactionType.EXPENSE },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tx_type_expense")
                    )
                    GlassPillChip(
                        label = "Income",
                        selected = selectedType == TransactionType.INCOME,
                        selectedColor = EmeraldMint,
                        onClick = {
                            selectedType = TransactionType.INCOME
                            isFamilyExpense = false
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tx_type_income")
                    )
                    GlassPillChip(
                        label = "Transfer",
                        selected = selectedType == TransactionType.TRANSFER,
                        selectedColor = SapphireBlue,
                        onClick = {
                            selectedType = TransactionType.TRANSFER
                            isFamilyExpense = false
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tx_type_transfer")
                    )
                }
            }

            if (selectedType == TransactionType.TRANSFER) {
                Text(
                    text = "Own-account transfers shift balances without counting as income or expense.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SapphireBlue
                )
            }

            // Amount with built-in Calculator button
            GlassAmountField(
                value = amountText,
                onValueChange = {
                    amountText = it
                    errorMsg = null
                },
                label = "Amount (INR)",
                onOpenCalculator = { showCalculator = true },
                isError = errorMsg != null,
                supportingText = errorMsg,
                testTag = "tx_amount_input"
            )

            // Source Account Picker
            Text(
                text = when (selectedType) {
                    TransactionType.INCOME -> "Deposit To Account"
                    TransactionType.TRANSFER -> "From Account"
                    else -> "Paid From Account"
                },
                style = MaterialTheme.typography.labelLarge,
                color = TextSecondary
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                accounts.forEach { acc ->
                    GlassPillChip(
                        label = "${acc.account.name} (${InrFormatter.formatCompact(acc.balancePaise)})",
                        selected = selectedAccountId == acc.account.id,
                        selectedColor = EmeraldMint,
                        onClick = { selectedAccountId = acc.account.id }
                    )
                }
            }

            // Destination Account Picker for Transfers
            if (selectedType == TransactionType.TRANSFER) {
                Text(
                    text = "To Account",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    accounts.forEach { acc ->
                        GlassPillChip(
                            label = "${acc.account.name} (${InrFormatter.formatCompact(acc.balancePaise)})",
                            selected = selectedToAccountId == acc.account.id,
                            selectedColor = SapphireBlue,
                            onClick = { selectedToAccountId = acc.account.id }
                        )
                    }
                }
            }

            // Category Selector for Income / Expense
            if (selectedType == TransactionType.INCOME || selectedType == TransactionType.EXPENSE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Category",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    TextButton(onClick = { showNewCategoryDialog = true }) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Add custom category",
                            tint = EmeraldMint,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Custom", color = EmeraldMint)
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filteredCategories.forEach { cat ->
                        GlassPillChip(
                            label = cat.name,
                            selected = selectedCategoryId == cat.id,
                            selectedColor = if (selectedType == TransactionType.INCOME) EmeraldMint else AmberGold,
                            onClick = {
                                selectedCategoryId = cat.id
                                if (cat.isFamilyDefault) {
                                    isFamilyExpense = true
                                }
                            }
                        )
                    }
                }
            }

            // Family Expense Toggle & Member selector
            if (selectedType == TransactionType.EXPENSE) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = GlassSurfaceSubtle,
                    border = BorderStroke(
                        1.dp,
                        if (isFamilyExpense) AmberGold.copy(alpha = 0.5f) else GlassBorderBright
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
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
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Family Expense",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "Track household & family member spending",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                }
                            }
                            Switch(
                                checked = isFamilyExpense,
                                onCheckedChange = { isFamilyExpense = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ObsidianDeep,
                                    checkedTrackColor = AmberGold
                                )
                            )
                        }

                        if (isFamilyExpense) {
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FamilyMemberPresets.forEach { member ->
                                    GlassPillChip(
                                        label = member,
                                        selected = familyMember.equals(member, ignoreCase = true),
                                        selectedColor = AmberGold,
                                        onClick = { familyMember = member }
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = familyMember,
                                onValueChange = { familyMember = it },
                                label = { Text("Family Member / Label (optional)") },
                                singleLine = true,
                                colors = glassTextFieldColors(),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Date Picker Row
            Surface(
                onClick = {
                    val cal = Calendar.getInstance().apply { timeInMillis = dateMillis }
                    DatePickerDialog(
                        context,
                        { _, year, month, day ->
                            val picked = Calendar.getInstance().apply {
                                set(year, month, day, 12, 0, 0)
                                set(Calendar.MILLISECOND, 0)
                            }
                            dateMillis = picked.timeInMillis
                        },
                        cal.get(Calendar.YEAR),
                        cal.get(Calendar.MONTH),
                        cal.get(Calendar.DAY_OF_MONTH)
                    ).show()
                },
                shape = RoundedCornerShape(16.dp),
                color = GlassSurfaceSubtle,
                border = BorderStroke(1.dp, GlassBorderBright),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = "Select date",
                            tint = SapphireBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Date",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    Text(
                        text = DateUtils.formatShortDate(dateMillis),
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Note
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note / Description (optional)") },
                singleLine = true,
                colors = glassTextFieldColors(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_note_input")
            )

            // Save Button
            Button(
                onClick = {
                    val paise = InrFormatter.parseRupeesToPaise(amountText)
                    when {
                        paise == null || paise <= 0L -> errorMsg = "Enter a valid amount greater than ₹0."
                        selectedAccountId == 0L -> errorMsg = "Please select an account."
                        selectedType == TransactionType.TRANSFER && (selectedToAccountId == null || selectedToAccountId == selectedAccountId) ->
                            errorMsg = "Choose two different accounts for a transfer."
                        else -> {
                            if (editingTransaction != null) {
                                onSaveEdit(
                                    editingTransaction.copy(
                                        type = selectedType,
                                        amountPaise = paise,
                                        accountId = selectedAccountId,
                                        toAccountId = if (selectedType == TransactionType.TRANSFER) selectedToAccountId else editingTransaction.toAccountId,
                                        categoryId = if (selectedType == TransactionType.INCOME || selectedType == TransactionType.EXPENSE) selectedCategoryId else null,
                                        dateMillis = dateMillis,
                                        note = note.trim(),
                                        isFamilyExpense = selectedType == TransactionType.EXPENSE && isFamilyExpense,
                                        familyMember = if (selectedType == TransactionType.EXPENSE && isFamilyExpense) familyMember.trim() else ""
                                    )
                                )
                            } else {
                                onSaveNew(
                                    selectedType,
                                    paise,
                                    selectedAccountId,
                                    if (selectedType == TransactionType.TRANSFER) selectedToAccountId else null,
                                    selectedCategoryId,
                                    dateMillis,
                                    note.trim(),
                                    selectedType == TransactionType.EXPENSE && isFamilyExpense,
                                    familyMember.trim()
                                )
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldMint,
                    contentColor = ObsidianDeep
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("tx_save_button")
            ) {
                Text(
                    text = if (isEditing) "Update Transaction" else "Save Transaction",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (showCalculator) {
        CalculatorModalSheet(
            initialValue = amountText,
            onDismiss = { showCalculator = false },
            onConfirmAmount = { computed ->
                amountText = computed
                errorMsg = null
            }
        )
    }

    if (showNewCategoryDialog) {
        var newCatName by remember { mutableStateOf("") }
        val catType = if (selectedType == TransactionType.INCOME) CategoryType.INCOME else CategoryType.EXPENSE
        AlertDialog(
            onDismissRequest = { showNewCategoryDialog = false },
            containerColor = ObsidianElevated,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    text = "New ${if (catType == CategoryType.INCOME) "Income" else "Expense"} Category",
                    color = TextPrimary
                )
            },
            text = {
                OutlinedTextField(
                    value = newCatName,
                    onValueChange = { newCatName = it },
                    label = { Text("Category Name") },
                    singleLine = true,
                    colors = glassTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newCatName.isNotBlank()) {
                            onAddCategory(newCatName.trim(), catType)
                            showNewCategoryDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldMint, contentColor = ObsidianDeep)
                ) {
                    Text("Create", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewCategoryDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}
