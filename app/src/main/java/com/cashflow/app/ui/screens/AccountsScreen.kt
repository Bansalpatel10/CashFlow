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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.cashflow.app.data.Account
import com.cashflow.app.data.money
import com.cashflow.app.ui.ACCOUNT_TYPES
import com.cashflow.app.ui.AmountField
import com.cashflow.app.ui.AppTopBar
import com.cashflow.app.ui.ColorRow
import com.cashflow.app.ui.ConfirmDialog
import com.cashflow.app.ui.EmptyState
import com.cashflow.app.ui.IconBadge
import com.cashflow.app.ui.MainViewModel
import com.cashflow.app.ui.PALETTE
import com.cashflow.app.ui.PickerField
import com.cashflow.app.ui.accountBalance
import com.cashflow.app.ui.accountIcon
import com.cashflow.app.ui.accountTypeLabel
import com.cashflow.app.ui.theme.Money

@Composable
fun AccountsScreen(vm: MainViewModel, nav: NavController) {
    val accounts by vm.accounts.collectAsStateWithLifecycle()
    val txns by vm.txns.collectAsStateWithLifecycle()
    val symbol by vm.currency.collectAsStateWithLifecycle()

    var editing by remember { mutableStateOf<Account?>(null) }
    var adding by remember { mutableStateOf(false) }

    val balances = remember(accounts, txns) { accounts.associate { it.id to accountBalance(it, txns) } }
    val net = balances.values.sum()

    Scaffold(
        topBar = { AppTopBar("Accounts", onBack = { nav.popBackStack() }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { adding = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Add account")
            }
        }
    ) { pad ->
        LazyColumn(
            Modifier.padding(pad).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(20.dp)) {
                        Text("Net worth", style = MaterialTheme.typography.labelLarge)
                        Text(
                            money(net, symbol),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            if (accounts.isEmpty()) {
                item {
                    EmptyState(
                        Icons.Filled.Savings,
                        "No accounts",
                        "Add your cash, bank accounts, cards or wallets to start tracking."
                    )
                }
            }
            items(accounts, key = { it.id }) { a ->
                val bal = balances[a.id] ?: 0.0
                Card(onClick = { editing = a }, colors = softCardColors()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(accountIcon(a.type), Color(a.color), 44.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(a.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                accountTypeLabel(a.type),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            money(bal, symbol),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (bal < 0) Money.expense else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }

    if (adding) {
        AccountDialog(null, symbol, onSave = { vm.saveAccount(it) }, onDelete = {}, onDismiss = { adding = false })
    }
    editing?.let { a ->
        AccountDialog(a, symbol, onSave = { vm.saveAccount(it) }, onDelete = { vm.deleteAccount(a.id) }, onDismiss = { editing = null })
    }
}

@Composable
private fun AccountDialog(
    initial: Account?,
    symbol: String,
    onSave: (Account) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var type by remember { mutableStateOf(initial?.type ?: "CASH") }
    var color by remember { mutableStateOf(initial?.color ?: PALETTE[5]) }
    var owed by remember { mutableStateOf((initial?.initialBalance ?: 0.0) < 0) }
    var balanceText by remember {
        mutableStateOf(
            initial?.initialBalance?.let { if (it == 0.0) "" else plainAmount(kotlin.math.abs(it)) } ?: ""
        )
    }
    var confirmDelete by remember { mutableStateOf(false) }

    val balance = (balanceText.toDoubleOrNull() ?: 0.0) * (if (owed) -1 else 1)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New account" else "Edit account") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Account name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                PickerField(
                    label = "Type",
                    selected = accountTypeLabel(type),
                    options = ACCOUNT_TYPES,
                    optionLabel = { it.second },
                    onSelect = { type = it.first }
                )
                AmountField(balanceText, { balanceText = it }, "Opening balance", symbol)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = owed, onCheckedChange = { owed = it })
                    Text("This is money I owe (negative balance)", style = MaterialTheme.typography.bodyMedium)
                }
                ColorRow(color) { color = it }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        Account(
                            id = initial?.id ?: 0,
                            name = name.trim(),
                            type = type,
                            initialBalance = balance,
                            color = color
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
            title = "Delete account?",
            text = "All transactions and recurring items linked to this account will also be deleted. This cannot be undone.",
            onConfirm = { onDelete(); onDismiss() },
            onDismiss = { confirmDelete = false }
        )
    }
}
