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
import androidx.compose.material.icons.filled.Flag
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.cashflow.app.data.Goal
import com.cashflow.app.data.money
import com.cashflow.app.data.startOfDay
import com.cashflow.app.data.toLocalDate
import com.cashflow.app.ui.AmountField
import com.cashflow.app.ui.AppTopBar
import com.cashflow.app.ui.ColorRow
import com.cashflow.app.ui.ConfirmDialog
import com.cashflow.app.ui.DatePickerField
import com.cashflow.app.ui.EmptyState
import com.cashflow.app.ui.IconBadge
import com.cashflow.app.ui.MainViewModel
import com.cashflow.app.ui.PALETTE
import com.cashflow.app.ui.UsageBar
import com.cashflow.app.ui.theme.Money
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.max

@Composable
fun GoalsScreen(vm: MainViewModel, nav: NavController) {
    val goals by vm.goals.collectAsStateWithLifecycle()
    val symbol by vm.currency.collectAsStateWithLifecycle()

    var editing by remember { mutableStateOf<Goal?>(null) }
    var adding by remember { mutableStateOf(false) }
    var moneyFor by remember { mutableStateOf<Goal?>(null) }

    Scaffold(
        topBar = { AppTopBar("Savings goals", onBack = { nav.popBackStack() }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { adding = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Add goal")
            }
        }
    ) { pad ->
        LazyColumn(
            Modifier.padding(pad).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (goals.isEmpty()) {
                item {
                    EmptyState(
                        Icons.Filled.Flag,
                        "No goals yet",
                        "Saving for a trip, a gadget or an emergency fund? Create a goal and track your progress."
                    )
                }
            }
            items(goals, key = { it.id }) { g ->
                val ratio = if (g.target > 0) g.saved / g.target else 0.0
                val reached = g.saved >= g.target && g.target > 0
                val color = Color(g.color)
                Card(colors = softCardColors()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBadge(Icons.Filled.Flag, color, 44.dp)
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(g.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${money(g.saved, symbol, false)} of ${money(g.target, symbol, false)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                "${(ratio * 100).toInt()}%",
                                fontWeight = FontWeight.Bold,
                                color = if (reached) Money.income else color
                            )
                        }
                        UsageBar(ratio, color = color)

                        val deadline = g.deadline?.toLocalDate()
                        val hint = when {
                            reached -> "Goal reached!"
                            deadline == null -> "${money(g.target - g.saved, symbol, false)} to go"
                            deadline.isBefore(LocalDate.now()) -> "Deadline passed · ${money(g.target - g.saved, symbol, false)} to go"
                            else -> {
                                val days = ChronoUnit.DAYS.between(LocalDate.now(), deadline)
                                val months = max(1L, ChronoUnit.MONTHS.between(LocalDate.now(), deadline))
                                "$days days left · save ${money((g.target - g.saved) / months, symbol, false)} per month"
                            }
                        }
                        Text(
                            hint,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (reached) Money.income else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { moneyFor = g }) { Text("Add / withdraw") }
                            TextButton(onClick = { editing = g }) { Text("Edit") }
                        }
                    }
                }
            }
        }
    }

    if (adding) {
        GoalDialog(null, symbol, onSave = { vm.saveGoal(it) }, onDelete = {}, onDismiss = { adding = false })
    }
    editing?.let { g ->
        GoalDialog(g, symbol, onSave = { vm.saveGoal(it) }, onDelete = { vm.deleteGoal(g.id) }, onDismiss = { editing = null })
    }
    moneyFor?.let { g ->
        MoneyDialog(
            goal = g,
            symbol = symbol,
            onApply = { delta -> vm.saveGoal(g.copy(saved = max(0.0, g.saved + delta))) },
            onDismiss = { moneyFor = null }
        )
    }
}

@Composable
private fun MoneyDialog(goal: Goal, symbol: String, onApply: (Double) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf("") }
    val amount = text.toDoubleOrNull() ?: 0.0
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(goal.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Saved so far: ${money(goal.saved, symbol)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AmountField(text, { text = it }, "Amount", symbol)
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                TextButton(enabled = amount > 0, onClick = { onApply(-amount); onDismiss() }) { Text("Withdraw") }
                Button(enabled = amount > 0, onClick = { onApply(amount); onDismiss() }) { Text("Add") }
            }
        }
    )
}

@Composable
private fun GoalDialog(
    initial: Goal?,
    symbol: String,
    onSave: (Goal) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var targetText by remember { mutableStateOf(initial?.let { plainAmount(it.target) } ?: "") }
    var savedText by remember { mutableStateOf(initial?.let { if (it.saved == 0.0) "" else plainAmount(it.saved) } ?: "") }
    var hasDeadline by remember { mutableStateOf(initial?.deadline != null) }
    var deadline by remember { mutableStateOf(initial?.deadline?.toLocalDate() ?: LocalDate.now().plusMonths(6)) }
    var color by remember { mutableStateOf(initial?.color ?: PALETTE[8]) }
    var confirmDelete by remember { mutableStateOf(false) }

    val target = targetText.toDoubleOrNull() ?: 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New goal" else "Edit goal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Goal name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                AmountField(targetText, { targetText = it }, "Target amount", symbol)
                AmountField(savedText, { savedText = it }, "Already saved", symbol)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Set a deadline", Modifier.weight(1f))
                    Switch(checked = hasDeadline, onCheckedChange = { hasDeadline = it })
                }
                if (hasDeadline) DatePickerField("Target date", deadline, { deadline = it })
                ColorRow(color) { color = it }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && target > 0,
                onClick = {
                    onSave(
                        Goal(
                            id = initial?.id ?: 0,
                            name = name.trim(),
                            target = target,
                            saved = savedText.toDoubleOrNull() ?: 0.0,
                            deadline = if (hasDeadline) startOfDay(deadline) else null,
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
            title = "Delete goal?",
            text = "This removes the goal and its progress.",
            onConfirm = { onDelete(); onDismiss() },
            onDismiss = { confirmDelete = false }
        )
    }
}
