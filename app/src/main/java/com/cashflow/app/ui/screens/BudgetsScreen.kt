@file:OptIn(ExperimentalMaterial3Api::class)

package com.cashflow.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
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
import com.cashflow.app.data.Budget
import com.cashflow.app.data.Category
import com.cashflow.app.data.T
import com.cashflow.app.data.money
import com.cashflow.app.ui.AmountField
import com.cashflow.app.ui.AppTopBar
import com.cashflow.app.ui.EmptyState
import com.cashflow.app.ui.IconBadge
import com.cashflow.app.ui.MainViewModel
import com.cashflow.app.ui.MonthSwitcher
import com.cashflow.app.ui.PickerField
import com.cashflow.app.ui.UsageBar
import com.cashflow.app.ui.iconFor
import com.cashflow.app.ui.inMonth
import com.cashflow.app.ui.spentByCategory
import com.cashflow.app.ui.theme.Money
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun BudgetsScreen(vm: MainViewModel, nav: NavController) {
    val categories by vm.categories.collectAsStateWithLifecycle()
    val txns by vm.txns.collectAsStateWithLifecycle()
    val budgets by vm.budgets.collectAsStateWithLifecycle()
    val symbol by vm.currency.collectAsStateWithLifecycle()

    var ym by remember { mutableStateOf(YearMonth.now()) }
    var editing by remember { mutableStateOf<Budget?>(null) }
    var adding by remember { mutableStateOf(false) }

    val catMap = remember(categories) { categories.associateBy { it.id } }
    val spent = remember(txns, ym) { spentByCategory(txns.inMonth(ym)) }
    val rows = remember(budgets, spent) {
        budgets.filter { it.amountLimit > 0 }
            .map { it to (spent[it.categoryId] ?: 0.0) }
            .sortedByDescending { it.second / it.first.amountLimit }
    }
    val totalLimit = rows.sumOf { it.first.amountLimit }
    val totalSpent = rows.sumOf { it.second }
    val remaining = totalLimit - totalSpent
    val daysLeft = if (ym == YearMonth.now()) ym.lengthOfMonth() - LocalDate.now().dayOfMonth + 1 else 0
    val availableCats = remember(categories, budgets) {
        val used = budgets.map { it.categoryId }.toSet()
        categories.filter { it.type == T.EXPENSE && it.id !in used }
    }

    Scaffold(
        topBar = { AppTopBar("Budgets") },
        floatingActionButton = {
            FloatingActionButton(onClick = { adding = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Add budget")
            }
        }
    ) { pad ->
        LazyColumn(
            Modifier.padding(pad).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { MonthSwitcher(ym, { ym = it }) }

            if (rows.isEmpty()) {
                item {
                    EmptyState(
                        Icons.Filled.AccountBalanceWallet,
                        "No budgets yet",
                        "Set a monthly limit for a category and CashFlow will warn you as you approach it."
                    )
                }
            } else {
                item {
                    val ratio = if (totalLimit > 0) totalSpent / totalLimit else 0.0
                    Card(colors = softCardColors()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Overall", style = MaterialTheme.typography.labelLarge)
                            Text(
                                "${money(totalSpent, symbol, false)} of ${money(totalLimit, symbol, false)}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            UsageBar(ratio)
                            Text(
                                if (remaining >= 0) "${money(remaining, symbol, false)} left" else "${money(-remaining, symbol, false)} over budget",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (remaining >= 0) MaterialTheme.colorScheme.onSurfaceVariant else Money.expense
                            )
                            if (daysLeft > 0 && remaining > 0) {
                                Text(
                                    "About ${money(remaining / daysLeft, symbol, false)} per day for the next $daysLeft days",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                items(rows, key = { it.first.id }) { (b, used) ->
                    val cat = catMap[b.categoryId]
                    val ratio = used / b.amountLimit
                    Card(colors = softCardColors(), modifier = Modifier.clickable { editing = b }) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconBadge(iconFor(cat?.icon), cat?.let { Color(it.color) } ?: MaterialTheme.colorScheme.outline)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(cat?.name ?: "Category", style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        "${money(used, symbol, false)} of ${money(b.amountLimit, symbol, false)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    "${(ratio * 100).toInt()}%",
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        ratio >= 1.0 -> Money.expense
                                        ratio >= 0.8 -> Money.warning
                                        else -> MaterialTheme.colorScheme.primary
                                    }
                                )
                            }
                            UsageBar(ratio)
                            val left = b.amountLimit - used
                            Text(
                                if (left >= 0) "${money(left, symbol, false)} remaining" else "Over by ${money(-left, symbol, false)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (left >= 0) MaterialTheme.colorScheme.onSurfaceVariant else Money.expense
                            )
                        }
                    }
                }
            }
        }
    }

    if (adding) {
        BudgetDialog(
            initial = null,
            categories = availableCats,
            currentCategory = null,
            symbol = symbol,
            onSave = { cid, amt -> vm.saveBudget(Budget(categoryId = cid, amountLimit = amt)) },
            onDelete = {},
            onDismiss = { adding = false }
        )
    }
    editing?.let { b ->
        BudgetDialog(
            initial = b,
            categories = emptyList(),
            currentCategory = catMap[b.categoryId],
            symbol = symbol,
            onSave = { cid, amt -> vm.saveBudget(b.copy(categoryId = cid, amountLimit = amt)) },
            onDelete = { vm.deleteBudget(b.id) },
            onDismiss = { editing = null }
        )
    }
}

@Composable
private fun BudgetDialog(
    initial: Budget?,
    categories: List<Category>,
    currentCategory: Category?,
    symbol: String,
    onSave: (Long, Double) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var picked by remember { mutableStateOf<Category?>(null) }
    var amountText by remember { mutableStateOf(initial?.let { plainAmount(it.amountLimit) } ?: "") }
    val categoryId = initial?.categoryId ?: picked?.id
    val amount = amountText.toDoubleOrNull() ?: 0.0
    val noneAvailable = initial == null && categories.isEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New budget" else "Edit budget") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when {
                    noneAvailable -> Text("Every expense category already has a budget.")
                    initial == null -> PickerField(
                        label = "Category",
                        selected = picked?.name ?: "",
                        options = categories,
                        optionLabel = { it.name },
                        onSelect = { picked = it }
                    )
                    else -> Text(currentCategory?.name ?: "Category", style = MaterialTheme.typography.titleMedium)
                }
                if (!noneAvailable) AmountField(amountText, { amountText = it }, "Monthly limit", symbol)
            }
        },
        confirmButton = {
            TextButton(
                enabled = categoryId != null && amount > 0,
                onClick = { onSave(categoryId!!, amount); onDismiss() }
            ) { Text("Save") }
        },
        dismissButton = {
            Row {
                if (initial != null) {
                    TextButton(onClick = { onDelete(); onDismiss() }) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}
