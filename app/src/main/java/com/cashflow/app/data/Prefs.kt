package com.cashflow.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.settingsStore by preferencesDataStore(name = "settings")

class Prefs(private val ctx: Context) {
    private object K {
        val CURRENCY = stringPreferencesKey("currency")
        val THEME = intPreferencesKey("theme")            // 0 system, 1 light, 2 dark
        val PIN = stringPreferencesKey("pin_hash")
        val BIOMETRIC = booleanPreferencesKey("biometric")
        val DAILY = booleanPreferencesKey("daily_reminder")
        val ALERTS = booleanPreferencesKey("budget_alerts")
    }

    private val data get() = ctx.settingsStore.data

    val currency: Flow<String> = data.map { it[K.CURRENCY] ?: "₹" }
    val theme: Flow<Int> = data.map { it[K.THEME] ?: 0 }
    val pinHash: Flow<String?> = data.map { it[K.PIN] }
    val biometric: Flow<Boolean> = data.map { it[K.BIOMETRIC] ?: false }
    val dailyReminder: Flow<Boolean> = data.map { it[K.DAILY] ?: true }
    val budgetAlerts: Flow<Boolean> = data.map { it[K.ALERTS] ?: true }

    suspend fun setCurrency(v: String) = ctx.settingsStore.edit { it[K.CURRENCY] = v }
    suspend fun setTheme(v: Int) = ctx.settingsStore.edit { it[K.THEME] = v }
    suspend fun setBiometric(v: Boolean) = ctx.settingsStore.edit { it[K.BIOMETRIC] = v }
    suspend fun setDailyReminder(v: Boolean) = ctx.settingsStore.edit { it[K.DAILY] = v }
    suspend fun setBudgetAlerts(v: Boolean) = ctx.settingsStore.edit { it[K.ALERTS] = v }

    suspend fun setPin(pin: String?) = ctx.settingsStore.edit {
        if (pin == null) {
            it.remove(K.PIN)
            it[K.BIOMETRIC] = false
        } else {
            it[K.PIN] = hashPin(pin)
        }
    }

    companion object {
        fun hashPin(pin: String): String {
            val bytes = MessageDigest.getInstance("SHA-256").digest("cashflow-salt:$pin".toByteArray())
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }
}
