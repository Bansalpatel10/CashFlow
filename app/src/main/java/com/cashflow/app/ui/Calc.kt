package com.cashflow.app.ui

import com.cashflow.app.data.Account
import com.cashflow.app.data.T
import com.cashflow.app.data.Txn
import com.cashflow.app.data.monthRange
import java.time.YearMonth

data class Totals(val income: Double, val expense: Double) {
    val net get() = income - expense
}

fun accountBalance(a: Account, txns: List<Txn>): Double {
    var b = a.initialBalance
    for (t in txns) {
        when (t.type) {
            T.INCOME -> if (t.accountId == a.id) b += t.amount
            T.EXPENSE -> if (t.accountId == a.id) b -= t.amount
            T.TRANSFER -> {
                if (t.accountId == a.id) b -= t.amount
                if (t.toAccountId == a.id) b += t.amount
            }
        }
    }
    return b
}

fun List<Txn>.inMonth(ym: YearMonth): List<Txn> {
    val (from, to) = monthRange(ym)
    return filter { it.date in from until to }
}

fun totals(list: List<Txn>): Totals = Totals(
    income = list.filter { it.type == T.INCOME }.sumOf { it.amount },
    expense = list.filter { it.type == T.EXPENSE }.sumOf { it.amount }
)

/** Sum per category (null key = uncategorised), largest first. */
fun byCategory(list: List<Txn>, type: String): List<Pair<Long?, Double>> =
    list.filter { it.type == type }
        .groupBy { it.categoryId }
        .map { (k, v) -> k to v.sumOf { it.amount } }
        .sortedByDescending { it.second }

fun spentByCategory(list: List<Txn>): Map<Long, Double> =
    list.filter { it.type == T.EXPENSE && it.categoryId != null }
        .groupBy { it.categoryId!! }
        .mapValues { (_, v) -> v.sumOf { it.amount } }
