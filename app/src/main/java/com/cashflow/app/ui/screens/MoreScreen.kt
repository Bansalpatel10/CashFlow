@file:OptIn(ExperimentalMaterial3Api::class)

package com.cashflow.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.cashflow.app.ui.AppTopBar
import com.cashflow.app.ui.IconBadge

@Composable
fun MoreScreen(nav: NavController) {
    Scaffold(topBar = { AppTopBar("More") }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState())) {
            MoreItem(Icons.Filled.Savings, "Accounts", "Cash, bank accounts, cards and wallets") { nav.navigate("accounts") }
            MoreItem(Icons.Filled.Flag, "Savings goals", "Track progress towards what you are saving for") { nav.navigate("goals") }
            MoreItem(Icons.Filled.Repeat, "Bills & recurring", "Salary, rent, subscriptions and reminders") { nav.navigate("recurring") }
            MoreItem(Icons.Filled.Category, "Categories", "Customise expense and income categories") { nav.navigate("categories") }
            MoreItem(Icons.Filled.Settings, "Settings", "Currency, theme, app lock, backup and export") { nav.navigate("settings") }
        }
    }
}

@Composable
private fun MoreItem(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(title, style = MaterialTheme.typography.titleMedium) },
        supportingContent = { Text(subtitle) },
        leadingContent = { IconBadge(icon, MaterialTheme.colorScheme.primary, 44.dp) },
        modifier = Modifier.clickable(onClick = onClick).padding(vertical = 4.dp)
    )
}
