package com.financaspessoais.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.financaspessoais.app.data.db.TransactionType
import com.financaspessoais.app.ui.edit.ARG_ID
import com.financaspessoais.app.ui.edit.ARG_TYPE
import com.financaspessoais.app.ui.edit.EditScreen
import com.financaspessoais.app.ui.home.HomeScreen
import com.financaspessoais.app.ui.reports.ReportsScreen
import com.financaspessoais.app.ui.settings.SettingsScreen
import com.financaspessoais.app.ui.transactions.TransactionsScreen

private enum class Tab(val route: String, val label: String, val icon: ImageVector) {
    Home("home", "Início", Icons.Default.Home),
    Transactions("transactions", "Lançamentos", Icons.AutoMirrored.Filled.List),
    Reports("reports", "Relatórios", Icons.Default.BarChart),
    Settings("settings", "Ajustes", Icons.Default.Tune),
}

private const val EDIT_ROUTE = "edit?$ARG_ID={$ARG_ID}&$ARG_TYPE={$ARG_TYPE}"

fun NavHostController.openEditor(id: Long? = null, type: TransactionType = TransactionType.EXPENSE) =
    navigate("edit?$ARG_ID=${id ?: -1}&$ARG_TYPE=${type.name}")

@Composable
fun FinanceNavHost(navController: NavHostController = rememberNavController()) {
    val backStack by navController.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val tab = Tab.entries.firstOrNull { it.route == route }

    Scaffold(
        bottomBar = {
            if (tab != null) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
                    Tab.entries.forEach { item ->
                        NavigationBarItem(
                            selected = item == tab,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(item.icon, contentDescription = null) },
                            label = { Text(item.label) },
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (tab == Tab.Home || tab == Tab.Transactions) {
                FloatingActionButton(
                    onClick = { navController.openEditor() },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) { Icon(Icons.Default.Add, contentDescription = "Novo lançamento") }
            }
        },
    ) { padding ->
        val factory = AppViewModelFactory.Factory
        NavHost(navController, startDestination = Tab.Home.route, modifier = Modifier.padding(padding)) {
            composable(Tab.Home.route) {
                HomeScreen(
                    viewModel(factory = factory),
                    onSeeAll = {
                        navController.navigate(Tab.Transactions.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                        }
                    },
                    onOpenTransaction = { navController.openEditor(it) },
                )
            }
            composable(Tab.Transactions.route) {
                TransactionsScreen(viewModel(factory = factory), onOpenTransaction = { navController.openEditor(it) })
            }
            composable(Tab.Reports.route) { ReportsScreen(viewModel(factory = factory)) }
            composable(Tab.Settings.route) { SettingsScreen(viewModel(factory = factory)) }
            composable(
                EDIT_ROUTE,
                arguments = listOf(
                    navArgument(ARG_ID) { type = NavType.LongType; defaultValue = -1L },
                    navArgument(ARG_TYPE) { type = NavType.StringType; defaultValue = TransactionType.EXPENSE.name },
                ),
            ) {
                EditScreen(viewModel(factory = factory), onClose = { navController.popBackStack() })
            }
        }
    }
}
