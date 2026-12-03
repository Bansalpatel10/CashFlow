@file:OptIn(ExperimentalMaterial3Api::class)

package com.cashflow.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.cashflow.app.data.T
import com.cashflow.app.data.money
import com.cashflow.app.ui.AppTopBar
import com.cashflow.app.ui.BarChart
import com.cashflow.app.ui.ChipRow
import com.cashflow.app.ui.DonutChart
import com.cashflow.app.ui.EmptyState
import com.cashflow.app.ui.MainViewModel
import com.cashflow.app.ui.MonthSwitcher
import com.cashflow.app.ui.SectionHeader
import com.cashflow.app.ui.TxnRow
import com.cashflow.app.ui.UsageBar
import com.cashflow.app.ui.byCategory
import com.cashflow.app.ui.inMonth
import com.cashflow.app.ui.theme.Money
import com.cashflow.app.ui.totals
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun ReportsScreen(vm: MainViewModel, nav: NavController) {
    val accounts by vm.accounts.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val txns by vm.txns.collectAsStateWithLifecycle()
    val symbol by vm.currency.collectAsStateWithLifecycle()

    var ym by remember { mutableStateOf(YearMonth.now()) }
    var kind by remember { mutableStateOf(T.EXPENSE) }

    val catMap = remember(categories) { categories.associateBy { it.id } }
    val accMap = remember(accounts) { accounts.associateBy { it.id } }
    val monthTx = remember(txns, ym) { txns.inMonth(ym) }
    val tot = remember(monthTx) { totals(monthTx) }
    val breakdown = remember(monthTx, kind) { byCategory(monthTx, kind) }
    val breakdownTotal = breakdown.sumOf { it.second }
    val trend = remember(txns, ym) {
        (5 downTo 0).map { ym.minusMonths(it.toLong()) }.map { m -> m to totals(txns.inMonth(m)) }
    }
    val topExpenses = remember(monthTx) {
        monthTx.filter { it.type == T.EXPENSE }.sortedByDescending { it.amount }.take(5)
    }

    val daysCounted = if (ym == YearMonth.now()) LocalDate.now().dayOfMonth else ym.lengthOfMonth()
    val dailyAvg = if (daysCounted > 0) tot.expense / daysCounted else 0.0
    val savingsRate = if (tot.income > 0) (tot.net / tot.income * 100) else null

    Scaffold(topBar = { AppTopBar("Reports") }) { pad ->
        LazyColumn(
            Modifier.padding(pad).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { MonthSwitcher(ym, { ym = it }) }

            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard("Income", money(tot.income, symbol, false), Money.income, Modifier.weight(1f))
                    StatCard("Expenses", money(tot.expense, symbol, false), Money.expense, Modifier.weight(1f))
                    StatCard(
                        "Net", money(tot.net, symbol, false),
                        if (tot.net >= 0) Money.income else Money.expense, Modifier.weight(1f)
                    )
                }
            }

            item {
                Card(colors = softCardColors()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        InsightRow("Average daily spend", money(dailyAvg, symbol))
                        InsightRow(
                            "Savings rate",
                            if (savingsRate == null) "No income recorded" else "${savingsRate.toInt()}% of income"
                        )
                        InsightRow("Transactions", monthTx.size.toString())
                    }
                }
            }

            item {
                Card(colors = softCardColors()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        ChipRow(
                            options = listOf(T.EXPENSE, T.INCOME),
                            selected = kind,
                            label = { if (it == T.EXPENSE) "Spending by category" else "Income by source" },
                            onSelect = { kind = it }
                        )
                        if (breakdown.isEmpty()) {
                            EmptyState(
                                Icons.Filled.PieChart,
                                "No data this month",
                                "Add some transactions to see a breakdown."
                            )
                        } else {
                            DonutChart(
                                slices = breakdown.map { (cid, v) ->
                                    (cid?.let { catMap[it] }?.let { Color(it.color) } ?: Color.Gray) to v.toFloat()
                                },
                                modifier = Modifier.fillMaxWidth(0.62f).align(Alignment.CenterHorizontally)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        if (kind == T.EXPENSE) "Spent" else "Earned",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        money(breakdownTotal, symbol, false),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                breakdown.forEach { (cid, v) ->
                                    val cat = cid?.let { catMap[it] }
                                    val color = cat?.let { Color(it.color) } ?: Color.Gray
                                    val share = if (breakdownTotal > 0) v / breakdownTotal else 0.0
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(Modifier.size(10.dp).clip(CircleShape).background(color))
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                cat?.name ?: "Uncategorised",
                                                Modifier.weight(1f),
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                            Text(
                                                "${(share * 100).toInt()}%",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Text(
                                                money(v, symbol),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        UsageBar(share, color = color)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(colors = softCardColors()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeader("Last 6 months")
                        BarChart(
                            labels = trend.map { it.first.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()) },
                            income = trend.map { it.second.income },
                            expense = trend.map { it.second.expense }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Legend("Income", Money.income)
                            Legend("Expenses", Money.expense)
                        }
                    }
                }
            }

            if (topExpenses.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader("Biggest expenses")
                        Card(colors = softCardColors()) {
                            Column {
                                topExpenses.forEachIndexed { i, t ->
                                    TxnRow(
                                        t = t,
                                        category = t.categoryId?.let { catMap[it] },
                                        account = accMap[t.accountId],
                                        toAccount = null,
                                        symbol = symbol,
                                        onClick = { nav.navigate("txn?id=${t.id}&type=${t.type}") }
                                    )
                                    if (i < topExpenses.lastIndex) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, color: Color, modifier: Modifier) {
    Card(colors = softCardColors(), modifier = modifier) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = color,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun InsightRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun Legend(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}
