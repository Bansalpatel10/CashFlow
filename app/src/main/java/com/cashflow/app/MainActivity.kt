package com.cashflow.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.cashflow.app.data.T
import com.cashflow.app.ui.MainViewModel
import com.cashflow.app.ui.screens.AccountsScreen
import com.cashflow.app.ui.screens.BudgetsScreen
import com.cashflow.app.ui.screens.CategoriesScreen
import com.cashflow.app.ui.screens.GoalsScreen
import com.cashflow.app.ui.screens.HomeScreen
import com.cashflow.app.ui.screens.LockScreen
import com.cashflow.app.ui.screens.MoreScreen
import com.cashflow.app.ui.screens.RecurringScreen
import com.cashflow.app.ui.screens.ReportsScreen
import com.cashflow.app.ui.screens.SettingsScreen
import com.cashflow.app.ui.screens.TransactionsScreen
import com.cashflow.app.ui.screens.TxnEditScreen
import com.cashflow.app.ui.theme.CashFlowTheme
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalLifecycleOwner

class MainActivity : FragmentActivity() {
    private val vm: MainViewModel by viewModels()

    private val notifPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* optional */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            val theme by vm.theme.collectAsStateWithLifecycle()
            val dark = when (theme) {
                1 -> false
                2 -> true
                else -> isSystemInDarkTheme()
            }
            CashFlowTheme(dark = dark) {
                Surface(Modifier.fillMaxSize()) { Root() }
            }
        }
    }

    @Composable
    private fun Root() {
        val pin by vm.pin.collectAsStateWithLifecycle()
        val unlocked by vm.unlocked.collectAsStateWithLifecycle()
        val biometricOn by vm.biometric.collectAsStateWithLifecycle()
        val lifecycleOwner = LocalLifecycleOwner.current

        // Re-lock whenever the app goes to the background (except while a system picker is open).
        DisposableEffect(lifecycleOwner) {
            val obs = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_STOP && !vm.suppressRelock && !isChangingConfigurations) {
                    vm.lockNow()
                }
            }
            lifecycleOwner.lifecycle.addObserver(obs)
            onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
        }

        val canBio = biometricOn && BiometricManager.from(this)
            .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS

        when {
            !pin.loaded -> Box(Modifier.fillMaxSize()) // wait for settings before deciding
            pin.hash != null && !unlocked -> {
                if (canBio) LaunchedEffect(Unit) { promptBiometric() }
                LockScreen(
                    verify = { vm.verifyPin(it) },
                    onUnlocked = { vm.unlock() },
                    onBiometric = if (canBio) ({ promptBiometric() }) else null
                )
            }
            else -> AppNav()
        }
    }

    private fun promptBiometric() {
        val prompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    vm.unlock()
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock CashFlow")
            .setNegativeButtonText("Use PIN")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
            .build()
        prompt.authenticate(info)
    }

    private data class Tab(val route: String, val label: String, val icon: ImageVector)

    private val tabs = listOf(
        Tab("home", "Home", Icons.Filled.Home),
        Tab("txns", "Transactions", Icons.Filled.Receipt),
        Tab("budgets", "Budgets", Icons.Filled.AccountBalanceWallet),
        Tab("reports", "Reports", Icons.Filled.PieChart),
        Tab("more", "More", Icons.Filled.MoreHoriz)
    )

    @Composable
    private fun AppNav() {
        val nav = rememberNavController()
        val entry by nav.currentBackStackEntryAsState()
        val route = entry?.destination?.route
        val showBar = tabs.any { it.route == route }

        Scaffold(
            bottomBar = {
                if (showBar) {
                    NavigationBar {
                        tabs.forEach { tab ->
                            NavigationBarItem(
                                selected = route == tab.route,
                                onClick = {
                                    nav.navigate(tab.route) {
                                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1) }
                            )
                        }
                    }
                }
            }
        ) { pad ->
            NavHost(
                navController = nav,
                startDestination = "home",
                modifier = Modifier.padding(pad)
            ) {
                composable("home") { HomeScreen(vm, nav) }
                composable("txns") { TransactionsScreen(vm, nav) }
                composable("budgets") { BudgetsScreen(vm, nav) }
                composable("reports") { ReportsScreen(vm, nav) }
                composable("more") { MoreScreen(nav) }
                composable("accounts") { AccountsScreen(vm, nav) }
                composable("goals") { GoalsScreen(vm, nav) }
                composable("recurring") { RecurringScreen(vm, nav) }
                composable("categories") { CategoriesScreen(vm, nav) }
                composable("settings") { SettingsScreen(vm, nav) }
                composable(
                    "txn?id={id}&type={type}",
                    arguments = listOf(
                        navArgument("id") { type = NavType.LongType; defaultValue = -1L },
                        navArgument("type") { type = NavType.StringType; defaultValue = T.EXPENSE }
                    )
                ) { e ->
                    TxnEditScreen(
                        vm, nav,
                        id = e.arguments?.getLong("id") ?: -1L,
                        initialType = e.arguments?.getString("type") ?: T.EXPENSE
                    )
                }
            }
        }
    }
}
