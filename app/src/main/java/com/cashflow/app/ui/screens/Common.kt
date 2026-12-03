package com.cashflow.app.ui.screens

import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun softCardColors(): CardColors =
    CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)

fun dateLabel(d: LocalDate): String {
    val today = LocalDate.now()
    return when (d) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> d.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy"))
    }
}

/** 12.50 -> "12.5", 100.0 -> "100" (used to prefill amount fields). */
fun plainAmount(a: Double): String =
    BigDecimal(a).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
