package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

object AccountType {
    const val CASH = "CASH"
    const val BANK = "BANK"
    const val SAVINGS = "SAVINGS"
    const val WALLET = "WALLET"

    val all = listOf(CASH, BANK, SAVINGS, WALLET)
}

object CategoryType {
    const val INCOME = "INCOME"
    const val EXPENSE = "EXPENSE"
}

object TransactionType {
    const val INCOME = "INCOME"
    const val EXPENSE = "EXPENSE"
    const val TRANSFER = "TRANSFER"
    const val DEBT_REPAYMENT = "DEBT_REPAYMENT"
    const val RECEIVABLE_RECEIPT = "RECEIVABLE_RECEIPT"
    const val BORROW_MONEY = "BORROW_MONEY"
    const val LEND_MONEY = "LEND_MONEY"
    const val EMI_PAYMENT = "EMI_PAYMENT"
    const val SAVINGS_DEPOSIT = "SAVINGS_DEPOSIT"
    const val SAVINGS_WITHDRAWAL = "SAVINGS_WITHDRAWAL"
}

object DebtDirection {
    const val PAYABLE = "PAYABLE"
    const val RECEIVABLE = "RECEIVABLE"
}

object LoanType {
    const val PERSONAL_LOAN = "PERSONAL_LOAN"
    const val BANK_LOAN = "BANK_LOAN"
}

object EmiStatus {
    const val PENDING = "PENDING"
    const val PAID = "PAID"
}

object AssetLiabilityKind {
    const val ASSET = "ASSET"
    const val LIABILITY = "LIABILITY"
}

object InvestmentType {
    const val GOLD = "GOLD"
    const val DEPOSIT = "DEPOSIT"
    const val MUTUAL_FUND = "MUTUAL_FUND"
    const val OTHER = "OTHER"

    val all = listOf(GOLD, DEPOSIT, MUTUAL_FUND, OTHER)
}

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String, // AccountType
    val openingBalancePaise: Long = 0L,
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String, // CategoryType
    val iconKey: String = "category",
    val isDefault: Boolean = false,
    val isFamilyDefault: Boolean = false
)

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // TransactionType
    val amountPaise: Long,
    val accountId: Long,
    val toAccountId: Long? = null,
    val categoryId: Long? = null,
    val dateMillis: Long,
    val note: String = "",
    val isFamilyExpense: Boolean = false,
    val familyMember: String = "",
    val linkedDebtId: Long? = null,
    val linkedLoanId: Long? = null,
    val linkedEmiId: Long? = null,
    val linkedSavingsGoalId: Long? = null,
    val principalPaise: Long = 0L,
    val interestPaise: Long = 0L,
    val fingerprint: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "personal_debts")
data class PersonalDebtEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val personName: String,
    val direction: String, // PAYABLE or RECEIVABLE
    val originalAmountPaise: Long,
    val paidAmountPaise: Long = 0L,
    val dueDateMillis: Long? = null,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    val outstandingPaise: Long
        get() = (originalAmountPaise - paidAmountPaise).coerceAtLeast(0L)
}

@Entity(tableName = "loans")
data class LoanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val lenderName: String,
    val loanType: String, // PERSONAL_LOAN or BANK_LOAN
    val principalOriginalPaise: Long,
    val annualInterestRate: Double,
    val tenureMonths: Int,
    val emiAmountPaise: Long,
    val dueDayOfMonth: Int,
    val startDateMillis: Long,
    val principalOutstandingPaise: Long,
    val totalPrincipalPaidPaise: Long = 0L,
    val totalInterestPaidPaise: Long = 0L,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "emi_installments")
data class EmiInstallmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val loanId: Long,
    val installmentNumber: Int,
    val dueDateMillis: Long,
    val emiAmountPaise: Long,
    val principalPaise: Long,
    val interestPaise: Long,
    val status: String = EmiStatus.PENDING, // PENDING or PAID
    val paidDateMillis: Long? = null,
    val paidAccountId: Long? = null,
    val transactionId: Long? = null
)

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val targetAmountPaise: Long,
    val savedAmountPaise: Long = 0L,
    val targetDateMillis: Long? = null,
    val linkedAccountId: Long? = null,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "assets_liabilities")
data class AssetLiabilityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val kind: String, // ASSET or LIABILITY
    val category: String,
    val valuePaise: Long,
    val dateMillis: Long = System.currentTimeMillis(),
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "investments")
data class InvestmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val investmentType: String, // GOLD, DEPOSIT, MUTUAL_FUND, OTHER
    val investedPaise: Long,
    val currentValuePaise: Long,
    val purchaseDateMillis: Long = System.currentTimeMillis(),
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    val profitLossPaise: Long
        get() = currentValuePaise - investedPaise
}
