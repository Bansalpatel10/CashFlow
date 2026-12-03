package com.cashflow.app.data

import android.content.Context
import androidx.room.withTransaction
import com.cashflow.app.work.Notifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

class Repo private constructor(private val ctx: Context) {
    private val db = AppDb.get(ctx)
    val dao = db.dao()
    private val prefs = Prefs(ctx)
    private val recurringLock = Mutex()
    private val seedLock = Mutex()

    // ------------------------------------------------------------------ seeding

    suspend fun seedIfEmpty() = seedLock.withLock {
        if (dao.categoryCount() == 0) {
            dao.upsertCategories(defaultCategories())
        }
        if (dao.accountCount() == 0) {
            dao.upsertAccount(Account(name = "Cash", type = "CASH", color = 0xFF43A047))
            dao.upsertAccount(Account(name = "Bank Account", type = "BANK", color = 0xFF1E88E5))
        }
    }

    private fun defaultCategories(): List<Category> {
        fun e(name: String, icon: String, color: Long) = Category(name = name, type = T.EXPENSE, icon = icon, color = color)
        fun i(name: String, icon: String, color: Long) = Category(name = name, type = T.INCOME, icon = icon, color = color)
        return listOf(
            e("Food & Dining", "restaurant", 0xFFE53935),
            e("Groceries", "groceries", 0xFF43A047),
            e("Transport", "car", 0xFF1E88E5),
            e("Fuel", "fuel", 0xFFFB8C00),
            e("Shopping", "shopping", 0xFF8E24AA),
            e("Bills & Utilities", "bolt", 0xFFFDD835),
            e("Rent", "apartment", 0xFF6D4C41),
            e("Health", "health", 0xFFD81B60),
            e("Entertainment", "movie", 0xFF3949AB),
            e("Education", "school", 0xFF00ACC1),
            e("Travel", "flight", 0xFF039BE5),
            e("Subscriptions", "repeat", 0xFF5E35B1),
            e("Personal Care", "care", 0xFFEC407A),
            e("Gifts", "gift", 0xFFF4511E),
            e("Other", "category", 0xFF757575),
            i("Salary", "payments", 0xFF2E7D32),
            i("Freelance", "work", 0xFF00897B),
            i("Investments", "trending", 0xFF1565C0),
            i("Interest", "bank", 0xFF6A1B9A),
            i("Gift", "gift", 0xFFF4511E),
            i("Refund", "receipt", 0xFF546E7A),
            i("Other Income", "category", 0xFF757575)
        )
    }

    // ------------------------------------------------------------------ transactions

    suspend fun saveTxn(t: Txn) {
        dao.upsertTxn(t)
        if (t.type == T.EXPENSE && t.categoryId != null) checkBudget(t.categoryId, t.date)
    }

    suspend fun deleteTxn(id: Long) = dao.deleteTxn(id)

    suspend fun deleteAccount(id: Long) = db.withTransaction {
        dao.deleteTxnsOfAccount(id)
        dao.deleteRecurringOfAccount(id)
        dao.deleteAccount(id)
    }

    suspend fun deleteCategory(id: Long) = db.withTransaction {
        dao.clearCategoryFromTxns(id)
        dao.clearCategoryFromRecurring(id)
        dao.deleteBudgetOfCategory(id)
        dao.deleteCategory(id)
    }

    // ------------------------------------------------------------------ budgets

    /** Sends a notification if the category budget for the current month is at 80% or more. */
    suspend fun checkBudget(categoryId: Long, date: Long) {
        if (!prefs.budgetAlerts.first()) return
        val ym = YearMonth.from(date.toLocalDate())
        if (ym != YearMonth.now()) return
        val budget = dao.budgetFor(categoryId) ?: return
        if (budget.amountLimit <= 0) return
        val (from, to) = monthRange(ym)
        val spent = dao.spentIn(categoryId, from, to)
        val ratio = spent / budget.amountLimit
        if (ratio < 0.8) return
        val name = dao.category(categoryId)?.name ?: "A category"
        val sym = prefs.currency.first()
        val (title, text) = if (ratio >= 1.0) {
            "Budget exceeded: $name" to "You have spent ${money(spent, sym, false)} of ${money(budget.amountLimit, sym, false)} this month."
        } else {
            "Budget warning: $name" to "${(ratio * 100).toInt()}% used (${money(spent, sym, false)} of ${money(budget.amountLimit, sym, false)})."
        }
        Notifier.show(ctx, Notifier.CH_BUDGET, 1000 + categoryId.toInt(), title, text)
    }

    // ------------------------------------------------------------------ recurring & bills

    /** Posts every auto-add recurring item that is due (catching up on missed periods). */
    suspend fun processRecurring() = recurringLock.withLock {
        val endOfToday = startOfDay(LocalDate.now().plusDays(1)) - 1
        for (r in dao.dueAutoRecurring(endOfToday)) {
            var next = r.nextDate
            var guard = 0
            while (next <= endOfToday && guard++ < 400) {
                dao.upsertTxn(
                    Txn(
                        type = r.type, amount = r.amount, accountId = r.accountId,
                        categoryId = r.categoryId, date = next, note = r.title, recurringId = r.id
                    )
                )
                next = nextOccurrence(next, r.frequency)
            }
            dao.upsertRecurring(r.copy(nextDate = next))
            if (r.type == T.EXPENSE && r.categoryId != null) {
                checkBudget(r.categoryId, startOfDay(LocalDate.now()))
            }
        }
    }

    /** Notifies about reminder-only bills that are overdue, due today or due tomorrow. */
    suspend fun remindBills() {
        val today = LocalDate.now()
        val until = startOfDay(today.plusDays(2)) - 1
        val sym = prefs.currency.first()
        val fmt = DateTimeFormatter.ofPattern("d MMM")
        for (r in dao.dueReminders(until)) {
            val d = r.nextDate.toLocalDate()
            val whenText = when {
                d.isBefore(today) -> "was due on ${d.format(fmt)}"
                d == today -> "is due today"
                else -> "is due tomorrow"
            }
            Notifier.show(
                ctx, Notifier.CH_BILLS, 2000 + r.id.toInt(),
                "Bill reminder: ${r.title}", "${money(r.amount, sym)} $whenText"
            )
        }
    }

    /** Confirms a reminder-only bill: records the transaction today and moves the due date forward. */
    suspend fun markPaid(r: Recurring) {
        val today = startOfDay(LocalDate.now())
        dao.upsertTxn(
            Txn(
                type = r.type, amount = r.amount, accountId = r.accountId,
                categoryId = r.categoryId, date = today, note = r.title, recurringId = r.id
            )
        )
        dao.upsertRecurring(r.copy(nextDate = nextOccurrence(r.nextDate, r.frequency)))
        if (r.type == T.EXPENSE && r.categoryId != null) checkBudget(r.categoryId, today)
    }

    // ------------------------------------------------------------------ export / import

    suspend fun exportCsv(): String {
        val cats = dao.getCategories().associateBy { it.id }
        val accs = dao.getAccounts().associateBy { it.id }
        fun esc(s: String) = "\"" + s.replace("\"", "\"\"") + "\""
        val sb = StringBuilder("Date,Type,Category,Account,To Account,Amount,Note\n")
        for (t in dao.getTxns()) {
            sb.append(t.date.toLocalDate()).append(',')
                .append(t.type).append(',')
                .append(esc(t.categoryId?.let { cats[it]?.name } ?: "")).append(',')
                .append(esc(accs[t.accountId]?.name ?: "")).append(',')
                .append(esc(t.toAccountId?.let { accs[it]?.name } ?: "")).append(',')
                .append(t.amount).append(',')
                .append(esc(t.note)).append('\n')
        }
        return sb.toString()
    }

    suspend fun exportJson(): String {
        val o = JSONObject()
        o.put("app", "CashFlow")
        o.put("version", 1)
        o.put("accounts", JSONArray(dao.getAccounts().map {
            JSONObject().put("id", it.id).put("name", it.name).put("type", it.type)
                .put("initialBalance", it.initialBalance).put("color", it.color)
        }))
        o.put("categories", JSONArray(dao.getCategories().map {
            JSONObject().put("id", it.id).put("name", it.name).put("type", it.type)
                .put("icon", it.icon).put("color", it.color)
        }))
        o.put("transactions", JSONArray(dao.getTxns().map {
            JSONObject().put("id", it.id).put("type", it.type).put("amount", it.amount)
                .put("accountId", it.accountId).put("toAccountId", it.toAccountId ?: JSONObject.NULL)
                .put("categoryId", it.categoryId ?: JSONObject.NULL).put("date", it.date)
                .put("note", it.note).put("recurringId", it.recurringId ?: JSONObject.NULL)
        }))
        o.put("budgets", JSONArray(dao.getBudgets().map {
            JSONObject().put("id", it.id).put("categoryId", it.categoryId).put("amountLimit", it.amountLimit)
        }))
        o.put("goals", JSONArray(dao.getGoals().map {
            JSONObject().put("id", it.id).put("name", it.name).put("target", it.target)
                .put("saved", it.saved).put("deadline", it.deadline ?: JSONObject.NULL).put("color", it.color)
        }))
        o.put("recurring", JSONArray(dao.getRecurring().map {
            JSONObject().put("id", it.id).put("title", it.title).put("type", it.type).put("amount", it.amount)
                .put("accountId", it.accountId).put("categoryId", it.categoryId ?: JSONObject.NULL)
                .put("frequency", it.frequency).put("nextDate", it.nextDate)
                .put("active", it.active).put("autoAdd", it.autoAdd)
        }))
        return o.toString(2)
    }

    private fun JSONArray.objs(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }
    private fun JSONObject.longOrNull(k: String): Long? = if (isNull(k)) null else getLong(k)

    /** Replaces all data with the contents of a backup. The file is fully parsed before anything is deleted. */
    suspend fun importJson(text: String) {
        val o = JSONObject(text)
        require(o.optString("app") == "CashFlow") { "This is not a CashFlow backup file." }
        val accounts = o.getJSONArray("accounts").objs().map {
            Account(it.getLong("id"), it.getString("name"), it.getString("type"), it.getDouble("initialBalance"), it.getLong("color"))
        }
        val categories = o.getJSONArray("categories").objs().map {
            Category(it.getLong("id"), it.getString("name"), it.getString("type"), it.getString("icon"), it.getLong("color"))
        }
        val txns = o.getJSONArray("transactions").objs().map {
            Txn(
                it.getLong("id"), it.getString("type"), it.getDouble("amount"), it.getLong("accountId"),
                it.longOrNull("toAccountId"), it.longOrNull("categoryId"), it.getLong("date"),
                it.optString("note", ""), it.longOrNull("recurringId")
            )
        }
        val budgets = o.getJSONArray("budgets").objs().map {
            Budget(it.getLong("id"), it.getLong("categoryId"), it.getDouble("amountLimit"))
        }
        val goals = o.getJSONArray("goals").objs().map {
            Goal(it.getLong("id"), it.getString("name"), it.getDouble("target"), it.getDouble("saved"), it.longOrNull("deadline"), it.getLong("color"))
        }
        val recurring = o.getJSONArray("recurring").objs().map {
            Recurring(
                it.getLong("id"), it.getString("title"), it.getString("type"), it.getDouble("amount"),
                it.getLong("accountId"), it.longOrNull("categoryId"), it.getString("frequency"),
                it.getLong("nextDate"), it.getBoolean("active"), it.getBoolean("autoAdd")
            )
        }
        withContext(Dispatchers.IO) { db.clearAllTables() }
        db.withTransaction {
            dao.upsertAccounts(accounts)
            dao.upsertCategories(categories)
            dao.upsertTxns(txns)
            dao.upsertBudgets(budgets)
            dao.upsertGoals(goals)
            dao.upsertRecurringList(recurring)
        }
    }

    suspend fun wipeAll() {
        withContext(Dispatchers.IO) { db.clearAllTables() }
        seedIfEmpty()
    }

    companion object {
        @Volatile private var instance: Repo? = null

        fun get(ctx: Context): Repo = instance ?: synchronized(this) {
            instance ?: Repo(ctx.applicationContext).also { instance = it }
        }
    }
}
