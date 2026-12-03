package com.cashflow.app.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    // ---- Live streams for the UI ----
    @Query("SELECT * FROM accounts ORDER BY id")
    fun accounts(): Flow<List<Account>>

    @Query("SELECT * FROM categories ORDER BY name COLLATE NOCASE")
    fun categories(): Flow<List<Category>>

    @Query("SELECT * FROM transactions ORDER BY date DESC, id DESC")
    fun txns(): Flow<List<Txn>>

    @Query("SELECT * FROM budgets")
    fun budgets(): Flow<List<Budget>>

    @Query("SELECT * FROM goals ORDER BY id")
    fun goals(): Flow<List<Goal>>

    @Query("SELECT * FROM recurring ORDER BY nextDate")
    fun recurring(): Flow<List<Recurring>>

    // ---- One-shot reads ----
    @Query("SELECT * FROM accounts ORDER BY id")
    suspend fun getAccounts(): List<Account>

    @Query("SELECT * FROM categories ORDER BY id")
    suspend fun getCategories(): List<Category>

    @Query("SELECT * FROM transactions ORDER BY date, id")
    suspend fun getTxns(): List<Txn>

    @Query("SELECT * FROM budgets")
    suspend fun getBudgets(): List<Budget>

    @Query("SELECT * FROM goals ORDER BY id")
    suspend fun getGoals(): List<Goal>

    @Query("SELECT * FROM recurring ORDER BY id")
    suspend fun getRecurring(): List<Recurring>

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun categoryCount(): Int

    @Query("SELECT COUNT(*) FROM accounts")
    suspend fun accountCount(): Int

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun category(id: Long): Category?

    @Query("SELECT * FROM budgets WHERE categoryId = :categoryId")
    suspend fun budgetFor(categoryId: Long): Budget?

    @Query(
        "SELECT COALESCE(SUM(amount), 0) FROM transactions " +
            "WHERE type = 'EXPENSE' AND categoryId = :categoryId AND date >= :from AND date < :to"
    )
    suspend fun spentIn(categoryId: Long, from: Long, to: Long): Double

    @Query("SELECT * FROM recurring WHERE active = 1 AND autoAdd = 1 AND nextDate <= :until")
    suspend fun dueAutoRecurring(until: Long): List<Recurring>

    @Query("SELECT * FROM recurring WHERE active = 1 AND autoAdd = 0 AND nextDate <= :until")
    suspend fun dueReminders(until: Long): List<Recurring>

    // ---- Writes ----
    @Upsert suspend fun upsertAccount(a: Account): Long
    @Upsert suspend fun upsertCategory(c: Category): Long
    @Upsert suspend fun upsertTxn(t: Txn): Long
    @Upsert suspend fun upsertBudget(b: Budget): Long
    @Upsert suspend fun upsertGoal(g: Goal): Long
    @Upsert suspend fun upsertRecurring(r: Recurring): Long

    @Upsert suspend fun upsertAccounts(list: List<Account>)
    @Upsert suspend fun upsertCategories(list: List<Category>)
    @Upsert suspend fun upsertTxns(list: List<Txn>)
    @Upsert suspend fun upsertBudgets(list: List<Budget>)
    @Upsert suspend fun upsertGoals(list: List<Goal>)
    @Upsert suspend fun upsertRecurringList(list: List<Recurring>)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTxn(id: Long)

    @Query("DELETE FROM transactions WHERE accountId = :id OR toAccountId = :id")
    suspend fun deleteTxnsOfAccount(id: Long)

    @Query("DELETE FROM recurring WHERE accountId = :id")
    suspend fun deleteRecurringOfAccount(id: Long)

    @Query("DELETE FROM accounts WHERE id = :id")
    suspend fun deleteAccount(id: Long)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategory(id: Long)

    @Query("UPDATE transactions SET categoryId = NULL WHERE categoryId = :id")
    suspend fun clearCategoryFromTxns(id: Long)

    @Query("UPDATE recurring SET categoryId = NULL WHERE categoryId = :id")
    suspend fun clearCategoryFromRecurring(id: Long)

    @Query("DELETE FROM budgets WHERE categoryId = :categoryId")
    suspend fun deleteBudgetOfCategory(categoryId: Long)

    @Query("DELETE FROM budgets WHERE id = :id")
    suspend fun deleteBudget(id: Long)

    @Query("DELETE FROM goals WHERE id = :id")
    suspend fun deleteGoal(id: Long)

    @Query("DELETE FROM recurring WHERE id = :id")
    suspend fun deleteRecurring(id: Long)
}
