package com.cashflow.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cashflow.app.data.Account
import com.cashflow.app.data.Budget
import com.cashflow.app.data.Category
import com.cashflow.app.data.Goal
import com.cashflow.app.data.Prefs
import com.cashflow.app.data.Recurring
import com.cashflow.app.data.Repo
import com.cashflow.app.data.Txn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PinState(val loaded: Boolean = false, val hash: String? = null)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = Repo.get(app)
    val prefs = Prefs(app)

    private fun <T> Flow<T>.hot(initial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.Eagerly, initial)

    // ---- data ----
    val accounts = repo.dao.accounts().hot(emptyList())
    val categories = repo.dao.categories().hot(emptyList())
    val txns = repo.dao.txns().hot(emptyList())
    val budgets = repo.dao.budgets().hot(emptyList())
    val goals = repo.dao.goals().hot(emptyList())
    val recurring = repo.dao.recurring().hot(emptyList())

    // ---- settings ----
    val currency = prefs.currency.hot("₹")
    val theme = prefs.theme.hot(0)
    val biometric = prefs.biometric.hot(false)
    val dailyReminder = prefs.dailyReminder.hot(true)
    val budgetAlerts = prefs.budgetAlerts.hot(true)
    val pin: StateFlow<PinState> = prefs.pinHash.map { PinState(true, it) }.hot(PinState())

    // ---- app lock ----
    private val _unlocked = MutableStateFlow(false)
    val unlocked: StateFlow<Boolean> = _unlocked

    /** Set before launching system pickers so leaving the app briefly does not re-lock it. */
    @Volatile var suppressRelock = false

    fun unlock() { _unlocked.value = true }
    fun lockNow() { _unlocked.value = false }
    fun verifyPin(input: String): Boolean = pin.value.hash == Prefs.hashPin(input)

    init {
        viewModelScope.launch {
            repo.seedIfEmpty()
            repo.processRecurring()
        }
    }

    // ---- transactions ----
    fun saveTxn(t: Txn) = viewModelScope.launch { repo.saveTxn(t) }
    fun deleteTxn(id: Long) = viewModelScope.launch { repo.deleteTxn(id) }

    // ---- accounts ----
    fun saveAccount(a: Account) = viewModelScope.launch { repo.dao.upsertAccount(a) }
    fun deleteAccount(id: Long) = viewModelScope.launch { repo.deleteAccount(id) }

    // ---- categories ----
    fun saveCategory(c: Category) = viewModelScope.launch { repo.dao.upsertCategory(c) }
    fun deleteCategory(id: Long) = viewModelScope.launch { repo.deleteCategory(id) }

    // ---- budgets ----
    fun saveBudget(b: Budget) = viewModelScope.launch {
        // One budget per category: reuse the existing row if there is one.
        val existing = repo.dao.budgetFor(b.categoryId)
        repo.dao.upsertBudget(b.copy(id = existing?.id ?: b.id))
    }
    fun deleteBudget(id: Long) = viewModelScope.launch { repo.dao.deleteBudget(id) }

    // ---- goals ----
    fun saveGoal(g: Goal) = viewModelScope.launch { repo.dao.upsertGoal(g) }
    fun deleteGoal(id: Long) = viewModelScope.launch { repo.dao.deleteGoal(id) }

    // ---- recurring ----
    fun saveRecurring(r: Recurring) = viewModelScope.launch {
        repo.dao.upsertRecurring(r)
        repo.processRecurring()
    }
    fun deleteRecurring(id: Long) = viewModelScope.launch { repo.dao.deleteRecurring(id) }
    fun markPaid(r: Recurring) = viewModelScope.launch { repo.markPaid(r) }

    // ---- settings actions ----
    fun setCurrency(v: String) = viewModelScope.launch { prefs.setCurrency(v) }
    fun setTheme(v: Int) = viewModelScope.launch { prefs.setTheme(v) }
    fun setBiometric(v: Boolean) = viewModelScope.launch { prefs.setBiometric(v) }
    fun setDailyReminder(v: Boolean) = viewModelScope.launch { prefs.setDailyReminder(v) }
    fun setBudgetAlerts(v: Boolean) = viewModelScope.launch { prefs.setBudgetAlerts(v) }
    fun setPin(pin: String?) = viewModelScope.launch {
        prefs.setPin(pin)
        if (pin != null) _unlocked.value = true // the user just set it, don't lock them out immediately
    }

    // ---- data management ----
    suspend fun exportCsv(): String = repo.exportCsv()
    suspend fun exportJson(): String = repo.exportJson()
    suspend fun importJson(text: String) = repo.importJson(text)
    fun wipeAll() = viewModelScope.launch { repo.wipeAll() }
}
