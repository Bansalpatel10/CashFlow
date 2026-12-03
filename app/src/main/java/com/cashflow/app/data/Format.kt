package com.cashflow.app.data

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

val CURRENCIES = listOf(
    "₹" to "Indian Rupee",
    "$" to "US Dollar",
    "€" to "Euro",
    "£" to "British Pound",
    "¥" to "Yen / Yuan",
    "₩" to "Korean Won",
    "₽" to "Russian Ruble",
    "₺" to "Turkish Lira",
    "R$" to "Brazilian Real",
    "A$" to "Australian Dollar",
    "C$" to "Canadian Dollar",
    "AED " to "UAE Dirham",
    "₦" to "Nigerian Naira",
    "৳" to "Bangladeshi Taka",
    "Rs " to "Rupee (Pakistan / Sri Lanka / Nepal)"
)

/** Formats an amount with the currency symbol. Indian digit grouping is used for the rupee. */
fun money(amount: Double, symbol: String, decimals: Boolean = true): String {
    val locale = if (symbol == "₹") Locale("en", "IN") else Locale.US
    val nf = NumberFormat.getNumberInstance(locale).apply {
        minimumFractionDigits = if (decimals) 2 else 0
        maximumFractionDigits = if (decimals) 2 else 0
    }
    val sign = if (amount < -0.004) "-" else ""
    return sign + symbol + nf.format(abs(amount))
}
