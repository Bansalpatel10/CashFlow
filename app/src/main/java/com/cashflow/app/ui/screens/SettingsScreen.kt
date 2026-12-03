@file:OptIn(ExperimentalMaterial3Api::class)

package com.cashflow.app.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.biometric.BiometricManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.cashflow.app.data.CURRENCIES
import com.cashflow.app.ui.AppTopBar
import com.cashflow.app.ui.ConfirmDialog
import com.cashflow.app.ui.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(vm: MainViewModel, nav: NavController) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    val symbol by vm.currency.collectAsStateWithLifecycle()
    val theme by vm.theme.collectAsStateWithLifecycle()
    val pin by vm.pin.collectAsStateWithLifecycle()
    val biometric by vm.biometric.collectAsStateWithLifecycle()
    val daily by vm.dailyReminder.collectAsStateWithLifecycle()
    val alerts by vm.budgetAlerts.collectAsStateWithLifecycle()

    var showCurrency by remember { mutableStateOf(false) }
    var showTheme by remember { mutableStateOf(false) }
    var showSetPin by remember { mutableStateOf(false) }
    var showRemovePin by remember { mutableStateOf(false) }
    var showWipe by remember { mutableStateOf(false) }
    var showImportConfirm by remember { mutableStateOf<android.net.Uri?>(null) }

    fun toast(s: String) = Toast.makeText(ctx, s, Toast.LENGTH_LONG).show()

    val canBiometric = remember {
        BiometricManager.from(ctx).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
            BiometricManager.BIOMETRIC_SUCCESS
    }

    suspend fun writeTo(uri: android.net.Uri, content: String) = withContext(Dispatchers.IO) {
        ctx.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(content.toByteArray()) }
    }

    val exportCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        vm.suppressRelock = false
        if (uri != null) scope.launch {
            try { writeTo(uri, vm.exportCsv()); toast("CSV exported") } catch (e: Exception) { toast("Export failed: ${e.message}") }
        }
    }
    val exportJson = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        vm.suppressRelock = false
        if (uri != null) scope.launch {
            try { writeTo(uri, vm.exportJson()); toast("Backup saved") } catch (e: Exception) { toast("Backup failed: ${e.message}") }
        }
    }
    val importJson = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        vm.suppressRelock = false
        if (uri != null) showImportConfirm = uri
    }

    val themeLabel = when (theme) { 1 -> "Light"; 2 -> "Dark"; else -> "Follow system" }

    Scaffold(topBar = { AppTopBar("Settings", onBack = { nav.popBackStack() }) }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState())) {
            GroupLabel("General")
            ListItem(
                headlineContent = { Text("Currency") },
                supportingContent = { Text(CURRENCIES.firstOrNull { it.first == symbol }?.second ?: symbol) },
                trailingContent = { Text(symbol.trim(), style = MaterialTheme.typography.titleMedium) },
                modifier = Modifier.clickable { showCurrency = true }
            )
            ListItem(
                headlineContent = { Text("Theme") },
                supportingContent = { Text(themeLabel) },
                modifier = Modifier.clickable { showTheme = true }
            )

            HorizontalDivider()
            GroupLabel("Notifications")
            ListItem(
                headlineContent = { Text("Budget alerts") },
                supportingContent = { Text("Warn at 80% and when a budget is exceeded") },
                trailingContent = { Switch(checked = alerts, onCheckedChange = { vm.setBudgetAlerts(it) }) }
            )
            ListItem(
                headlineContent = { Text("Daily reminder") },
                supportingContent = { Text("An evening nudge at 9 PM to log your spending") },
                trailingContent = { Switch(checked = daily, onCheckedChange = { vm.setDailyReminder(it) }) }
            )

            HorizontalDivider()
            GroupLabel("Security")
            val hasPin = pin.hash != null
            ListItem(
                headlineContent = { Text("App lock (PIN)") },
                supportingContent = { Text(if (hasPin) "Enabled" else "Require a PIN to open CashFlow") },
                trailingContent = {
                    Switch(checked = hasPin, onCheckedChange = { if (it) showSetPin = true else showRemovePin = true })
                }
            )
            if (hasPin) {
                ListItem(
                    headlineContent = { Text("Change PIN") },
                    modifier = Modifier.clickable { showSetPin = true }
                )
                if (canBiometric) {
                    ListItem(
                        headlineContent = { Text("Unlock with fingerprint / face") },
                        trailingContent = { Switch(checked = biometric, onCheckedChange = { vm.setBiometric(it) }) }
                    )
                }
            }

            HorizontalDivider()
            GroupLabel("Data")
            ListItem(
                headlineContent = { Text("Export transactions (CSV)") },
                supportingContent = { Text("Open in Excel or Google Sheets") },
                modifier = Modifier.clickable { vm.suppressRelock = true; exportCsv.launch("cashflow-transactions.csv") }
            )
            ListItem(
                headlineContent = { Text("Back up all data") },
                supportingContent = { Text("Save a JSON file you can restore later") },
                modifier = Modifier.clickable { vm.suppressRelock = true; exportJson.launch("cashflow-backup.json") }
            )
            ListItem(
                headlineContent = { Text("Restore from backup") },
                supportingContent = { Text("Replaces everything currently in the app") },
                modifier = Modifier.clickable { vm.suppressRelock = true; importJson.launch(arrayOf("application/json", "text/plain", "*/*")) }
            )
            ListItem(
                headlineContent = { Text("Delete all data", color = MaterialTheme.colorScheme.error) },
                modifier = Modifier.clickable { showWipe = true }
            )

            HorizontalDivider()
            GroupLabel("About")
            ListItem(
                headlineContent = { Text("CashFlow") },
                supportingContent = { Text("Version 1.0.0 · Your data stays on this device") }
            )
        }
    }

    if (showCurrency) {
        AlertDialog(
            onDismissRequest = { showCurrency = false },
            title = { Text("Currency") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    CURRENCIES.forEach { (sym, name) ->
                        ListItem(
                            headlineContent = { Text(name) },
                            trailingContent = { Text(sym.trim()) },
                            modifier = Modifier.clickable { vm.setCurrency(sym); showCurrency = false }
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showCurrency = false }) { Text("Close") } }
        )
    }

    if (showTheme) {
        AlertDialog(
            onDismissRequest = { showTheme = false },
            title = { Text("Theme") },
            text = {
                Column {
                    listOf(0 to "Follow system", 1 to "Light", 2 to "Dark").forEach { (v, label) ->
                        ListItem(
                            headlineContent = { Text(label) },
                            modifier = Modifier.clickable { vm.setTheme(v); showTheme = false }
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showTheme = false }) { Text("Close") } }
        )
    }

    if (showSetPin) {
        PinSetupDialog(
            onDone = { vm.setPin(it); showSetPin = false },
            onDismiss = { showSetPin = false }
        )
    }

    if (showRemovePin) {
        PinVerifyDialog(
            vm = vm,
            onVerified = { vm.setPin(null); showRemovePin = false },
            onDismiss = { showRemovePin = false }
        )
    }

    if (showWipe) {
        ConfirmDialog(
            title = "Delete all data?",
            text = "Every account, transaction, budget, goal and recurring item will be permanently erased. Consider backing up first.",
            confirmLabel = "Delete everything",
            onConfirm = { vm.wipeAll(); toast("All data deleted") },
            onDismiss = { showWipe = false }
        )
    }

    showImportConfirm?.let { uri ->
        ConfirmDialog(
            title = "Restore backup?",
            text = "This replaces all current data with the contents of the backup file.",
            confirmLabel = "Restore",
            onConfirm = {
                scope.launch {
                    try {
                        val text = withContext(Dispatchers.IO) {
                            ctx.contentResolver.openInputStream(uri)!!.use { it.readBytes().toString(Charsets.UTF_8) }
                        }
                        vm.importJson(text)
                        toast("Backup restored")
                    } catch (e: Exception) {
                        toast("Could not restore: ${e.message}")
                    }
                }
            },
            onDismiss = { showImportConfirm = null }
        )
    }
}

@Composable
private fun GroupLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp)
    )
}

@Composable
private fun PinSetupDialog(onDone: (String) -> Unit, onDismiss: () -> Unit) {
    var first by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    val ok = first.length in 4..6 && first == second

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set a PIN") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Choose a 4 to 6 digit PIN. If you forget it you will need to reinstall the app, which erases your data, so keep a backup.",
                    style = MaterialTheme.typography.bodySmall)
                PinField(first, { first = it }, "New PIN")
                PinField(second, { second = it }, "Confirm PIN")
                if (second.isNotEmpty() && first != second) {
                    Text("PINs do not match", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = { TextButton(enabled = ok, onClick = { onDone(first) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun PinVerifyDialog(vm: MainViewModel, onVerified: () -> Unit, onDismiss: () -> Unit) {
    var input by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Enter your PIN") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PinField(input, { input = it; wrong = false }, "Current PIN")
                if (wrong) Text("Incorrect PIN", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(
                enabled = input.length >= 4,
                onClick = { if (vm.verifyPin(input)) onVerified() else wrong = true }
            ) { Text("Turn off lock") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun PinField(value: String, onChange: (String) -> Unit, label: String) {
    OutlinedTextField(
        value = value,
        onValueChange = { s -> if (s.length <= 6 && s.all { it.isDigit() }) onChange(s) },
        label = { Text(label) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        modifier = Modifier.fillMaxWidth()
    )
}
