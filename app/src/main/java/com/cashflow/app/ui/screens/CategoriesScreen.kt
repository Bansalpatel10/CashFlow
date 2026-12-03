@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.cashflow.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.cashflow.app.data.Category
import com.cashflow.app.data.T
import com.cashflow.app.ui.AppTopBar
import com.cashflow.app.ui.ChipRow
import com.cashflow.app.ui.ColorRow
import com.cashflow.app.ui.ConfirmDialog
import com.cashflow.app.ui.EmptyState
import com.cashflow.app.ui.ICONS
import com.cashflow.app.ui.IconBadge
import com.cashflow.app.ui.MainViewModel
import com.cashflow.app.ui.PALETTE
import com.cashflow.app.ui.iconFor

@Composable
fun CategoriesScreen(vm: MainViewModel, nav: NavController) {
    val categories by vm.categories.collectAsStateWithLifecycle()
    var kind by remember { mutableStateOf(T.EXPENSE) }
    var editing by remember { mutableStateOf<Category?>(null) }
    var adding by remember { mutableStateOf(false) }

    val shown = remember(categories, kind) { categories.filter { it.type == kind } }

    Scaffold(
        topBar = { AppTopBar("Categories", onBack = { nav.popBackStack() }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { adding = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Add category")
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            ChipRow(
                options = listOf(T.EXPENSE, T.INCOME),
                selected = kind,
                label = { if (it == T.EXPENSE) "Expense" else "Income" },
                onSelect = { kind = it },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            LazyColumn(contentPadding = PaddingValues(bottom = 96.dp)) {
                if (shown.isEmpty()) {
                    item {
                        EmptyState(Icons.Filled.Category, "No categories", "Tap + to create one.")
                    }
                }
                items(shown, key = { it.id }) { c ->
                    Row(
                        Modifier.fillMaxWidth().clickable { editing = c }.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconBadge(iconFor(c.icon), Color(c.color))
                        Spacer(Modifier.width(14.dp))
                        Text(c.name, style = MaterialTheme.typography.bodyLarge)
                    }
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                }
            }
        }
    }

    if (adding) {
        CategoryDialog(null, kind, onSave = { vm.saveCategory(it) }, onDelete = {}, onDismiss = { adding = false })
    }
    editing?.let { c ->
        CategoryDialog(c, c.type, onSave = { vm.saveCategory(it) }, onDelete = { vm.deleteCategory(c.id) }, onDismiss = { editing = null })
    }
}

@Composable
private fun CategoryDialog(
    initial: Category?,
    type: String,
    onSave: (Category) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var icon by remember { mutableStateOf(initial?.icon ?: "category") }
    var color by remember { mutableStateOf(initial?.color ?: PALETTE[5]) }
    var confirmDelete by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New category" else "Edit category") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Icon", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ICONS.forEach { (key, vector) ->
                        val selected = key == icon
                        Box(
                            Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) Color(color).copy(alpha = 0.25f)
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                                .then(
                                    if (selected) Modifier.border(2.dp, Color(color), CircleShape) else Modifier
                                )
                                .clickable { icon = key },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                vector,
                                contentDescription = key,
                                tint = if (selected) Color(color) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
                Text("Colour", style = MaterialTheme.typography.labelLarge)
                ColorRow(color) { color = it }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(Category(id = initial?.id ?: 0, name = name.trim(), type = type, icon = icon, color = color))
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
            title = "Delete category?",
            text = "Existing transactions will become uncategorised and its budget will be removed.",
            onConfirm = { onDelete(); onDismiss() },
            onDismiss = { confirmDelete = false }
        )
    }
}
