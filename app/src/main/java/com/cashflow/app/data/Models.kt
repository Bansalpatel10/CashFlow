package com.cashflow.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Transaction types. */
object T {
    const val EXPENSE = "EXPENSE"
    const val INCOME = "INCOME"
    const val TRANSFER = "TRANSFER"
}

/** Recurrence frequencies. */
object Freq {
    const val DAILY = "DAILY"
    const val WEEKLY = "WEEKLY"
    const val MONTHLY = "MONTHLY"
    const val YEARLY = "YEARLY"
    val all = listOf(DAILY, WEEKLY, MONTHLY, YEARLY)
    fun label(f: String) = when (f) {
        DAILY -> "Daily"
        WEEKLY -> "Weekly"
        MONTHLY -> "Monthly"
        else -> "Yearly"
    }
}

@Entity(tableName = "accounts")
data class Account(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String,            // CASH, BANK, CARD, WALLET, SAVINGS
    val initialBalance: Double = 0.0,
    val color: Long = 0xFF00796B
)

@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String,            // EXPENSE or INCOME
    val icon: String,
    val color: Long
)

@Entity(
    tableName = "transactions",
    indices = [Index("accountId"), Index("categoryId"), Index("date")]
)
data class Txn(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,            // EXPENSE, INCOME, TRANSFER
    val amount: Double,
    val accountId: Long,
    val toAccountId: Long? = null,
    val categoryId: Long? = null,
    val date: Long,              // start of day, epoch millis (local zone)
    val note: String = "",
    val recurringId: Long? = null
)

@Entity(tableName = "budgets", indices = [Index(value = ["categoryId"], unique = true)])
data class Budget(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long,
    val amountLimit: Double
)

@Entity(tableName = "goals")
data class Goal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val target: Double,
    val saved: Double = 0.0,
    val deadline: Long? = null,
    val color: Long = 0xFF00796B
)

@Entity(tableName = "recurring")
data class Recurring(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val type: String,            // EXPENSE or INCOME
    val amount: Double,
    val accountId: Long,
    val categoryId: Long? = null,
    val frequency: String = Freq.MONTHLY,
    val nextDate: Long,
    val active: Boolean = true,
    val autoAdd: Boolean = false // true: post automatically; false: remind and let user confirm
)
