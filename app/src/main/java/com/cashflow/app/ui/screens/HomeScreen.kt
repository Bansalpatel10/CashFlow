@file:OptIn(ExperimentalMaterial3Api::class)

package com.cashflow.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.cashflow.app.data.T
import com.cashflow.app.data.money
import com.cashflow.app.data.toLocalDate
import com.cashflow.app.ui.AppTopBar
import com.cashflow.app.ui.EmptyState
import com.cashflow.app.ui.IconBadge
import com.cashflow.app.ui.MainViewModel
import com.cashflow.app.ui.MonthSwitcher
import com.cashflow.app.ui.SectionHeader
import com.cashflow.app.ui.TxnRow
import com.cashflow.app.ui.UsageBar
import com.cashflow.app.ui.accountBalance
import com.cashflow.app.ui.accountIcon
import com.cashflow.app.ui.inMonth
import com.cashflow.app.ui.spentByCategory
import com.cashflow.app.ui.theme.Money
import com.cashflow.app.ui.totals
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun HomeScreen(vm: MainViewModel, nav: NavController) {
    val accounts by vm.accounts.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val txns by vm.txns.collectAsStateWithLifecycle()
    val budgets by vm.budgets.collectAsStateWithLifecycle()
    val recurring by vm.recurring.collectAsStateWithLifecycle()
    val symbol by vm.currency.collectAsStateWithLifecycle()

    var ym by remember { mutableStateOf(YearMonth.now()) }
    val monthTx = remember(txns, ym) { txns.inMonth(ym) }
    val tot = remember(monthTx) { totals(monthTx) }
    val balances = remember(accounts, txns) { accounts.associate { it.id to accountBalance(it, txns) } }
    val totalBalance = balances.values.sum()
    val catMap = remember(categories) { categories.associateBy { it.id } }
    val accMap = remember(accounts) { accounts.associateBy { it.id } }
    val spent = remember(monthTx) { spentByCategory(monthTx) }
    val budgetRows = remember(budgets, spent) {
        budgets.filter { it.amountLimit > 0 }
            .map { it to (spent[it.categoryId] ?: 0.0) }
            .sortedByDescending { it.second / it.first.amountLimit }
            .take(3)
    }
    val upcoming = remember(recurring) { recurring.filter { it.active }.sortedBy { it.nextDate }.take(3) }

    Scaffold(
        topBar = { AppTopBar("CashFlow") },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { nav.navigate("txn?id=-1&type=${T.EXPENSE}") },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Add") }
            )
        }
    ) { pad ->
        LazyColumn(
            Modifier.padding(pad).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { MonthSwitcher(ym, { ym = it }) }

            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(Modifier.padding(20.dp)) {
                        Text("Total balance", style = MaterialTheme.typography.labelLarge)
                        Text(
                            money(totalBalance, symbol),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(16.dp))
                        Row(Modifier.fillMaxWidth()) {
                            Stat("Income", money(tot.income, symbol), Icons.Filled.ArrowUpward, Money.income, Modifier.weight(1f))
                            Stat("Expenses", money(tot.expense, symbol), Icons.Filled.ArrowDownward, Money.expense, Modifier.weight(1f))
                        }
                    }
                }
            }

            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickAction("Expense", Icons.Filled.ArrowDownward, Modifier.weight(1f)) {
                        nav.navigate("txn?id=-1&type=${T.EXPENSE}")
                    }
                    QuickAction("Income", Icons.Filled.ArrowUpward, Modifier.weight(1f)) {
                        nav.navigate("txn?id=-1&type=${T.INCOME}")
                    }
                    QuickAction("Transfer", Icons.Filled.SwapHoriz, Modifier.weight(1f)) {
                        nav.navigate("txn?id=-1&type=${T.TRANSFER}")
                    }
                }
            }

            if (accounts.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader("Accounts") {
                            TextButton(onClick = { nav.navigate("accounts") }) { Text("Manage") }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(accounts, key = { it.id }) { a ->
                                Card(
                                    onClick = { nav.navigate("accounts") },
                                    colors = softCardColors(),
                                    modifier = Modifier.width(160.dp)
                                ) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        IconBadge(accountIcon(a.type), Color(a.color), 36.dp)
                                        Text(a.name, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                        Text(
                                            money(balances[a.id] ?: 0.0, symbol),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (budgetRows.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader("Budgets") {
                            TextButton(onClick = { nav.navigate("budgets") }) { Text("See all") }
                        }
                        Card(colors = softCardColors()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                budgetRows.forEach { (b, used) ->
                                    val ratio = used / b.amountLimit
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(catMap[b.categoryId]?.name ?: "Category", style = MaterialTheme.typography.bodyMedium)
                                            Text(
                                                "${money(used, symbol, false)} / ${money(b.amountLimit, symbol, false)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        UsageBar(ratio)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (upcoming.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader("Upcoming bills & recurring") {
                            TextButton(onClick = { nav.navigate("recurring") }) { Text("See all") }
                        }
                        Card(colors = softCardColors()) {
                            Column {
                                upcoming.forEachIndexed { i, r ->
                                    Row(
                                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconBadge(Icons.Filled.Receipt, MaterialTheme.colorScheme.primary, 36.dp)
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(r.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
                                            Text(
                                                "Due " + r.nextDate.toLocalDate().format(DateTimeFormatter.ofPattern("d MMM")),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            money(r.amount, symbol),
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (r.type == T.INCOME) Money.income else Money.expense
                                        )
                                    }
                                    if (i < upcoming.lastIndex) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                                }
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader("Recent transactions") {
                    TextButton(onClick = { nav.navigate("txns") }) { Text("See all") }
                }
            }
            if (txns.isEmpty()) {
                item {
                    EmptyState(
                        Icons.Filled.Receipt,
                        "No transactions yet",
                        "Tap the Add button to record your first expense or income."
                    )
                }
            } else {
                item {
                    Card(colors = softCardColors()) {
                        Column {
                            txns.take(6).forEachIndexed { i, t ->
                                TxnRow(
                                    t = t,
                                    category = t.categoryId?.let { catMap[it] },
                                    account = accMap[t.accountId],
                                    toAccount = t.toAccountId?.let { accMap[it] },
                                    symbol = symbol,
                                    onClick = { nav.navigate("txn?id=${t.id}&type=${t.type}") }
                                )
                                if (i < minOf(txns.size, 6) - 1) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, modifier: Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        IconBadge(icon, tint, 32.dp)
        Spacer(Modifier.width(8.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun QuickAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier,
    onClick: () -> Unit
) {
    FilledTonalButton(onClick = onClick, modifier = modifier) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, maxLines = 1)
    }
}
