@file:OptIn(ExperimentalMaterial3Api::class)

package com.cashflow.app.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.cashflow.app.data.Account
import com.cashflow.app.data.Category
import com.cashflow.app.data.Freq
import com.cashflow.app.data.Recurring
import com.cashflow.app.data.T
import com.cashflow.app.data.money
import com.cashflow.app.data.startOfDay
import com.cashflow.app.data.toLocalDate
import com.cashflow.app.ui.AmountField
import com.cashflow.app.ui.AppTopBar
import com.cashflow.app.ui.ChipRow
import com.cashflow.app.ui.ConfirmDialog
import com.cashflow.app.ui.DatePickerField
import com.cashflow.app.ui.EmptyState
import com.cashflow.app.ui.IconBadge
import com.cashflow.app.ui.MainViewModel
import com.cashflow.app.ui.PickerField
import com.cashflow.app.ui.theme.Money
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun RecurringScreen(vm: MainViewModel, nav: NavController) {
    val items by vm.recurring.collectAsStateWithLifecycle()
    val accounts by vm.accounts.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val symbol by vm.currency.collectAsStateWithLifecycle()

    var editing by remember { mutableStateOf<Recurring?>(null) }
    var adding by remember { mutableStateOf(false) }

    val today = LocalDate.now()
    val fmt = remember { DateTimeFormatter.ofPattern("d MMM yyyy") }

    Scaffold(
        topBar = { AppTopBar("Bills & recurring", onBack = { nav.popBackStack() }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { adding = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Add recurring item")
            }
        }
    ) { pad ->
        LazyColumn(
            Modifier.padding(pad).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    "Add salary, rent, subscriptions or EMIs. Auto-add items are recorded on their due date; " +
                        "reminder items notify you and wait for you to mark them paid.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (items.isEmpty()) {
                item {
                    EmptyState(
                        Icons.Filled.Repeat,
                        "Nothing scheduled",
                        "Set up recurring income, bills and subscriptions so you never miss one."
                    )
                }
            }
            items(items, key = { it.id }) { r ->
                val due = r.nextDate.toLocalDate()
                val overdue = r.active && !r.autoAdd && due.isBefore(today)
                val dueSoon = r.active && !r.autoAdd && !due.isAfter(today.plusDays(1))
                Card(onClick = { editing = r }, colors = softCardColors()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBadge(
                                Icons.Filled.Repeat,
                                if (r.type == T.INCOME) Money.income else MaterialTheme.colorScheme.primary,
                                44.dp
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(r.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                Text(
                                    "${money(r.amount, symbol)} · ${Freq.label(r.frequency)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    (if (overdue) "Overdue since " else "Next: ") + due.format(fmt) +
                                        if (r.autoAdd) " · auto-add" else " · reminder",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (overdue) Money.expense else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = r.active,
                                onCheckedChange = { vm.saveRecurring(r.copy(active = it)) }
                            )
                        }
                        if (dueSoon) {
                            Button(onClick = { vm.markPaid(r) }, modifier = Modifier.fillMaxWidth()) {
                                Text(if (r.type == T.INCOME) "Mark received" else "Mark paid")
                            }
                        }
                    }
                }
            }
        }
    }

    if (adding) {
        RecurringDialog(null, accounts, categories, symbol, onSave = { vm.saveRecurring(it) }, onDelete = {}, onDismiss = { adding = false })
    }
    editing?.let { r ->
        RecurringDialog(
            r, accounts, categories, symbol,
            onSave = { vm.saveRecurring(it) },
            onDelete = { vm.deleteRecurring(r.id) },
            onDismiss = { editing = null }
        )
    }
}

@Composable
private fun RecurringDialog(
    initial: Recurring?,
    accounts: List<Account>,
    categories: List<Category>,
    symbol: String,
    onSave: (Recurring) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var type by remember { mutableStateOf(initial?.type ?: T.EXPENSE) }
    var amountText by remember { mutableStateOf(initial?.let { plainAmount(it.amount) } ?: "") }
    var accountId by remember { mutableStateOf(initial?.accountId ?: accounts.firstOrNull()?.id) }
    var categoryId by remember { mutableStateOf(initial?.categoryId) }
    var frequency by remember { mutableStateOf(initial?.frequency ?: Freq.MONTHLY) }
    var date by remember { mutableStateOf(initial?.nextDate?.toLocalDate() ?: LocalDate.now().plusDays(1)) }
    var autoAdd by remember { mutableStateOf(initial?.autoAdd ?: false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val cats = remember(categories, type) { categories.filter { it.type == type } }
    val catId = categoryId?.takeIf { cid -> cats.any { it.id == cid } }
    val amount = amountText.toDoubleOrNull() ?: 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New recurring item" else "Edit recurring item") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title (e.g. Rent, Netflix, Salary)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ChipRow(
                    options = listOf(T.EXPENSE, T.INCOME),
                    selected = type,
                    label = { if (it == T.EXPENSE) "Expense" else "Income" },
                    onSelect = { type = it }
                )
                AmountField(amountText, { amountText = it }, "Amount", symbol)
                PickerField(
                    label = "Account",
                    selected = accounts.firstOrNull { it.id == accountId }?.name ?: "",
                    options = accounts,
                    optionLabel = { it.name },
                    onSelect = { accountId = it.id }
                )
                PickerField(
                    label = "Category",
                    selected = cats.firstOrNull { it.id == catId }?.name ?: "No category",
                    options = listOf<Category?>(null) + cats,
                    optionLabel = { it?.name ?: "No category" },
                    onSelect = { categoryId = it?.id }
                )
                ChipRow(
                    options = Freq.all,
                    selected = frequency,
                    label = { Freq.label(it) },
                    onSelect = { frequency = it }
                )
                DatePickerField("Next due date", date, { date = it })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Add automatically", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            if (autoAdd) "Recorded as a transaction on the due date"
                            else "You get a reminder and confirm it yourself",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = autoAdd, onCheckedChange = { autoAdd = it })
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank() && amount > 0 && accountId != null,
                onClick = {
                    onSave(
                        Recurring(
                            id = initial?.id ?: 0,
                            title = title.trim(),
                            type = type,
                            amount = amount,
                            accountId = accountId!!,
                            categoryId = catId,
                            frequency = frequency,
                            nextDate = startOfDay(date),
                            active = initial?.active ?: true,
                            autoAdd = autoAdd
                        )
                    )
                    onDismiss()
                }
            ) { Text("Save") }
        },
        dismissButton = {
            Row {
                if (initial != null) {
                    TextButton(onClick = { confirmDelete = true }) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )

    if (confirmDelete) {
        ConfirmDialog(
            title = "Delete recurring item?",
            text = "Transactions already recorded from it are kept.",
            onConfirm = { onDelete(); onDismiss() },
            onDismiss = { confirmDelete = false }
        )
    }
}
