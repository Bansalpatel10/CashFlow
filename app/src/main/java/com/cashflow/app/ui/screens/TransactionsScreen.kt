@file:OptIn(ExperimentalMaterial3Api::class)

package com.cashflow.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.cashflow.app.data.T
import com.cashflow.app.data.money
import com.cashflow.app.data.monthRange
import com.cashflow.app.data.toLocalDate
import com.cashflow.app.ui.AppTopBar
import com.cashflow.app.ui.ChipRow
import com.cashflow.app.ui.EmptyState
import com.cashflow.app.ui.MainViewModel
import com.cashflow.app.ui.MonthSwitcher
import com.cashflow.app.ui.TxnRow
import com.cashflow.app.ui.theme.Money
import com.cashflow.app.ui.totals
import java.time.YearMonth

@Composable
fun TransactionsScreen(vm: MainViewModel, nav: NavController) {
    val accounts by vm.accounts.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val txns by vm.txns.collectAsStateWithLifecycle()
    val symbol by vm.currency.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf("ALL") }
    var accountFilter by remember { mutableStateOf<Long?>(null) }
    var allTime by remember { mutableStateOf(false) }
    var ym by remember { mutableStateOf(YearMonth.now()) }

    val catMap = remember(categories) { categories.associateBy { it.id } }
    val accMap = remember(accounts) { accounts.associateBy { it.id } }

    val shown = remember(txns, query, typeFilter, accountFilter, allTime, ym, catMap) {
        val (from, to) = monthRange(ym)
        val q = query.trim()
        txns.filter { t ->
            (allTime || t.date in from until to) &&
                (typeFilter == "ALL" || t.type == typeFilter) &&
                (accountFilter == null || t.accountId == accountFilter || t.toAccountId == accountFilter) &&
                (q.isEmpty() ||
                    t.note.contains(q, ignoreCase = true) ||
                    (t.categoryId?.let { catMap[it]?.name }?.contains(q, ignoreCase = true) == true) ||
                    t.amount.toString().contains(q))
        }
    }
    val summary = remember(shown) { totals(shown) }
    val grouped = remember(shown) { shown.groupBy { it.date } }

    Scaffold(
        topBar = { AppTopBar("Transactions") },
        floatingActionButton = {
            FloatingActionButton(onClick = { nav.navigate("txn?id=-1&type=${T.EXPENSE}") }) {
                Icon(Icons.Filled.Add, contentDescription = "Add transaction")
            }
        }
    ) { pad ->
        LazyColumn(
            Modifier.padding(pad).fillMaxSize(),
            contentPadding = PaddingValues(bottom = 96.dp)
        ) {
            item {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search notes, categories, amounts") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ChipRow(
                        options = listOf("ALL", T.EXPENSE, T.INCOME, T.TRANSFER),
                        selected = typeFilter,
                        label = {
                            when (it) {
                                "ALL" -> "All"
                                T.EXPENSE -> "Expenses"
                                T.INCOME -> "Income"
                                else -> "Transfers"
                            }
                        },
                        onSelect = { typeFilter = it }
                    )
                    ChipRow(
                        options = listOf<Long?>(null) + accounts.map { it.id },
                        selected = accountFilter,
                        label = { id -> if (id == null) "All accounts" else accMap[id]?.name ?: "Account" },
                        onSelect = { accountFilter = it }
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (allTime) {
                            Text(
                                "All time",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f).padding(vertical = 14.dp)
                            )
                        } else {
                            MonthSwitcher(ym, { ym = it }, Modifier.weight(1f))
                        }
                        FilterChip(
                            selected = allTime,
                            onClick = { allTime = !allTime },
                            label = { Text("All time") }
                        )
                    }
                    Card(colors = softCardColors()) {
                        Row(
                            Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            SummaryItem("Income", money(summary.income, symbol, false), Money.income)
                            SummaryItem("Expenses", money(summary.expense, symbol, false), Money.expense)
                            SummaryItem(
                                "Net", money(summary.net, symbol, false),
                                if (summary.net >= 0) Money.income else Money.expense
                            )
                        }
                    }
                }
            }

            if (shown.isEmpty()) {
                item {
                    EmptyState(
                        Icons.Filled.Receipt,
                        "Nothing here",
                        if (txns.isEmpty()) "Your transactions will show up here." else "No transactions match these filters."
                    )
                }
            }

            grouped.forEach { (day, list) ->
                item(key = "header-$day") {
                    val dayTotals = totals(list)
                    val net = dayTotals.net
                    Row(
                        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            dateLabel(day.toLocalDate()),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (dayTotals.income != 0.0 || dayTotals.expense != 0.0) {
                            Text(
                                money(net, symbol, false),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                items(list, key = { it.id }) { t ->
                    TxnRow(
                        t = t,
                        category = t.categoryId?.let { catMap[it] },
                        account = accMap[t.accountId],
                        toAccount = t.toAccountId?.let { accMap[it] },
                        symbol = symbol,
                        onClick = { nav.navigate("txn?id=${t.id}&type=${t.type}") }
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryItem(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = color)
    }
}
