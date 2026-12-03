@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.cashflow.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.cashflow.app.data.T
import com.cashflow.app.data.Txn
import com.cashflow.app.data.startOfDay
import com.cashflow.app.data.toLocalDate
import com.cashflow.app.ui.AmountField
import com.cashflow.app.ui.AppTopBar
import com.cashflow.app.ui.ChipRow
import com.cashflow.app.ui.DatePickerField
import com.cashflow.app.ui.EmptyState
import com.cashflow.app.ui.MainViewModel
import com.cashflow.app.ui.PickerField
import com.cashflow.app.ui.ConfirmDialog
import com.cashflow.app.ui.iconFor
import java.time.LocalDate

@Composable
fun TxnEditScreen(vm: MainViewModel, nav: NavController, id: Long, initialType: String) {
    val accounts by vm.accounts.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val txns by vm.txns.collectAsStateWithLifecycle()
    val symbol by vm.currency.collectAsStateWithLifecycle()

    val existing = remember(id, txns) { if (id > 0) txns.firstOrNull { it.id == id } else null }

    var type by remember(existing?.id) { mutableStateOf(existing?.type ?: initialType) }
    var amountText by remember(existing?.id) { mutableStateOf(existing?.amount?.let { plainAmount(it) } ?: "") }
    var accountId by remember(existing?.id) { mutableStateOf<Long?>(existing?.accountId) }
    var toAccountId by remember(existing?.id) { mutableStateOf<Long?>(existing?.toAccountId) }
    var categoryId by remember(existing?.id) { mutableStateOf<Long?>(existing?.categoryId) }
    var date by remember(existing?.id) { mutableStateOf(existing?.date?.toLocalDate() ?: LocalDate.now()) }
    var note by remember(existing?.id) { mutableStateOf(existing?.note ?: "") }
    var confirmDelete by remember { mutableStateOf(false) }

    val isTransfer = type == T.TRANSFER
    val fromId = accountId ?: accounts.firstOrNull()?.id
    val toId = toAccountId ?: accounts.firstOrNull { it.id != fromId }?.id
    val cats = remember(categories, type) { categories.filter { it.type == type } }
    val catId = categoryId?.takeIf { cid -> cats.any { it.id == cid } }
    val amount = amountText.toDoubleOrNull() ?: 0.0
    val valid = amount > 0 && fromId != null && (!isTransfer || (toId != null && toId != fromId))

    Scaffold(
        topBar = {
            AppTopBar(
                title = if (existing != null) "Edit transaction" else "New transaction",
                onBack = { nav.popBackStack() },
                actions = {
                    if (existing != null) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete")
                        }
                    }
                }
            )
        }
    ) { pad ->
        if (accounts.isEmpty()) {
            Column(Modifier.padding(pad).fillMaxSize()) {
                EmptyState(
                    Icons.Filled.Savings,
                    "Add an account first",
                    "Transactions belong to an account such as Cash or your bank."
                )
                Button(
                    onClick = { nav.navigate("accounts") },
                    modifier = Modifier.padding(horizontal = 32.dp).fillMaxWidth()
                ) { Text("Go to accounts") }
            }
            return@Scaffold
        }

        Column(
            Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ChipRow(
                options = listOf(T.EXPENSE, T.INCOME, T.TRANSFER),
                selected = type,
                label = {
                    when (it) {
                        T.EXPENSE -> "Expense"
                        T.INCOME -> "Income"
                        else -> "Transfer"
                    }
                },
                onSelect = { type = it }
            )

            AmountField(amountText, { amountText = it }, "Amount", symbol)

            PickerField(
                label = if (isTransfer) "From account" else "Account",
                selected = accounts.firstOrNull { it.id == fromId }?.name ?: "",
                options = accounts,
                optionLabel = { it.name },
                onSelect = { accountId = it.id }
            )

            if (isTransfer) {
                PickerField(
                    label = "To account",
                    selected = accounts.firstOrNull { it.id == toId }?.name ?: "",
                    options = accounts.filter { it.id != fromId },
                    optionLabel = { it.name },
                    onSelect = { toAccountId = it.id }
                )
                if (accounts.size < 2) {
                    Text(
                        "You need at least two accounts to make a transfer.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            } else {
                Text("Category", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    cats.forEach { c ->
                        FilterChip(
                            selected = c.id == catId,
                            onClick = { categoryId = if (c.id == catId) null else c.id },
                            label = { Text(c.name) },
                            leadingIcon = {
                                Icon(iconFor(c.icon), contentDescription = null, tint = Color(c.color), modifier = Modifier.size(18.dp))
                            }
                        )
                    }
                }
            }

            DatePickerField("Date", date, { date = it })

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3
            )

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    vm.saveTxn(
                        Txn(
                            id = existing?.id ?: 0,
                            type = type,
                            amount = amount,
                            accountId = fromId!!,
                            toAccountId = if (isTransfer) toId else null,
                            categoryId = if (isTransfer) null else catId,
                            date = startOfDay(date),
                            note = note.trim(),
                            recurringId = existing?.recurringId
                        )
                    )
                    nav.popBackStack()
                },
                enabled = valid,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text(if (existing != null) "Save changes" else "Save transaction") }
        }
    }

    if (confirmDelete && existing != null) {
        ConfirmDialog(
            title = "Delete transaction?",
            text = "This cannot be undone.",
            onConfirm = {
                vm.deleteTxn(existing.id)
                nav.popBackStack()
            },
            onDismiss = { confirmDelete = false }
        )
    }
}
