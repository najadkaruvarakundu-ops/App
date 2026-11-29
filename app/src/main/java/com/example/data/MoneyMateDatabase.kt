package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        AccountEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        PersonalDebtEntity::class,
        LoanEntity::class,
        EmiInstallmentEntity::class,
        SavingsGoalEntity::class,
        AssetLiabilityEntity::class,
        InvestmentEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MoneyMateDatabase : RoomDatabase() {
    abstract fun moneyMateDao(): MoneyMateDao

    companion object {
        @Volatile
        private var INSTANCE: MoneyMateDatabase? = null

        fun getInstance(context: Context): MoneyMateDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MoneyMateDatabase::class.java,
                    "moneymate_offline.db"
                ).build().also { INSTANCE = it }
            }
        }

        fun defaultAccounts(): List<AccountEntity> = listOf(
            AccountEntity(name = "Cash", type = AccountType.CASH, openingBalancePaise = 0L, isDefault = true),
            AccountEntity(name = "Bank Account", type = AccountType.BANK, openingBalancePaise = 0L, isDefault = true),
            AccountEntity(name = "Savings Account", type = AccountType.SAVINGS, openingBalancePaise = 0L, isDefault = true)
        )

        fun defaultCategories(): List<CategoryEntity> = listOf(
            // Income categories
            CategoryEntity(name = "Salary", type = CategoryType.INCOME, iconKey = "work", isDefault = true),
            CategoryEntity(name = "Overtime", type = CategoryType.INCOME, iconKey = "schedule", isDefault = true),
            CategoryEntity(name = "Bonus", type = CategoryType.INCOME, iconKey = "stars", isDefault = true),
            CategoryEntity(name = "Other Income", type = CategoryType.INCOME, iconKey = "payments", isDefault = true),
            // Expense categories
            CategoryEntity(name = "Food", type = CategoryType.EXPENSE, iconKey = "restaurant", isDefault = true),
            CategoryEntity(name = "Rent", type = CategoryType.EXPENSE, iconKey = "home", isDefault = true),
            CategoryEntity(name = "Travel", type = CategoryType.EXPENSE, iconKey = "directions_car", isDefault = true),
            CategoryEntity(name = "Shopping", type = CategoryType.EXPENSE, iconKey = "shopping_bag", isDefault = true),
            CategoryEntity(name = "Bills", type = CategoryType.EXPENSE, iconKey = "receipt_long", isDefault = true),
            CategoryEntity(
                name = "Family Expenses",
                type = CategoryType.EXPENSE,
                iconKey = "family_restroom",
                isDefault = true,
                isFamilyDefault = true
            )
        )
    }
}
