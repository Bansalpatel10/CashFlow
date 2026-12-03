package com.cashflow.app.data

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

fun startOfDay(d: LocalDate): Long =
    d.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

fun Long.toLocalDate(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()

/** Half-open range [from, to) covering a whole month. */
fun monthRange(ym: YearMonth): Pair<Long, Long> =
    startOfDay(ym.atDay(1)) to startOfDay(ym.plusMonths(1).atDay(1))

fun nextOccurrence(from: Long, freq: String): Long {
    val d = from.toLocalDate()
    val next = when (freq) {
        Freq.DAILY -> d.plusDays(1)
        Freq.WEEKLY -> d.plusWeeks(1)
        Freq.YEARLY -> d.plusYears(1)
        else -> d.plusMonths(1)
    }
    return startOfDay(next)
}
