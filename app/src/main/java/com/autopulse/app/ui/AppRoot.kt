package com.autopulse.app.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.SpaceDashboard
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.autopulse.app.R
import com.autopulse.app.ui.screens.AnalyticsScreen
import com.autopulse.app.ui.screens.CalculatorScreen
import com.autopulse.app.ui.screens.DashboardScreen
import com.autopulse.app.ui.screens.EditExpenseScreen
import com.autopulse.app.ui.screens.EditRefillScreen
import com.autopulse.app.ui.screens.EditReminderScreen
import com.autopulse.app.ui.screens.EditVehicleScreen
import com.autopulse.app.ui.screens.GarageScreen
import com.autopulse.app.ui.screens.LogbookScreen
import com.autopulse.app.ui.screens.MoreSettingsScreen
import com.autopulse.app.ui.screens.ServiceScreen
import com.autopulse.app.ui.theme.PulseTheme

private object Routes {
    const val OVERVIEW = "overview"
    const val LOGBOOK = "logbook"
    const val ANALYTICS = "analytics"
    const val SERVICE = "service"
    const val MORE = "more"

    const val GARAGE = "garage"
    const val CALCULATOR = "calculator"
    const val EDIT_VEHICLE = "vehicle/{id}"
    const val EDIT_REFILL = "refill/{id}/{scan}"
    const val EDIT_EXPENSE = "expense/{id}"
    const val EDIT_REMINDER = "reminder/{id}"

    fun editVehicle(id: Long) = "vehicle/$id"
    fun editRefill(id: Long, scan: Boolean = false) = "refill/$id/$scan"
    fun editExpense(id: Long) = "expense/$id"
    fun editReminder(id: Long) = "reminder/$id"
}

private data class NavTab(val route: String, @StringRes val labelRes: Int, val icon: ImageVector)

private val bottomTabs = listOf(
    NavTab(Routes.OVERVIEW, R.string.tab_overview, Icons.Outlined.SpaceDashboard),
    NavTab(Routes.LOGBOOK, R.string.tab_logbook, Icons.Outlined.History),
    NavTab(Routes.ANALYTICS, R.string.tab_analytics, Icons.Outlined.BarChart),
    NavTab(Routes.SERVICE, R.string.tab_service, Icons.Outlined.Build),
    NavTab(Routes.MORE, R.string.tab_more, Icons.Outlined.Tune),
)

@Composable
fun AppRoot(vm: AutoPulseViewModel) {
    val nav = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    val c = PulseTheme.colors

    LaunchedEffect(Unit) {
        vm.messages.collect { snackbar.showSnackbar(it) }
    }

    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBottomBar = bottomTabs.any { it.route == currentRoute }

    Scaffold(
        containerColor = c.bg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = c.card) {
                    bottomTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = { nav.switchTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = c.accent,
                                selectedTextColor = c.accent,
                                indicatorColor = c.accent.copy(alpha = 0.16f),
                                unselectedIconColor = c.textSecondary,
                                unselectedTextColor = c.textSecondary,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Routes.OVERVIEW,
            modifier = Modifier.padding(padding),
        ) {
            composable(Routes.OVERVIEW) {
                DashboardScreen(
                    vm = vm,
                    onAddRefill = { scan -> nav.navigate(Routes.editRefill(0L, scan)) },
                    onAddExpense = { nav.navigate(Routes.editExpense(0L)) },
                    onOpenRefill = { id -> nav.navigate(Routes.editRefill(id, false)) },
                    onOpenExpense = { id -> nav.navigate(Routes.editExpense(id)) },
                    onOpenLogbook = { nav.switchTab(Routes.LOGBOOK) },
                    onOpenService = { nav.switchTab(Routes.SERVICE) },
                    onOpenMore = { nav.switchTab(Routes.MORE) },
                    onOpenCalculator = { nav.navigate(Routes.CALCULATOR) },
                    onAddVehicle = { nav.navigate(Routes.editVehicle(0L)) },
                    onOpenGarage = { nav.navigate(Routes.GARAGE) },
                )
            }

            composable(Routes.LOGBOOK) {
                LogbookScreen(
                    vm = vm,
                    onOpenRefill = { id -> nav.navigate(Routes.editRefill(id, false)) },
                    onOpenExpense = { id -> nav.navigate(Routes.editExpense(id)) },
                    onAddRefill = { nav.navigate(Routes.editRefill(0L, false)) },
                )
            }

            composable(Routes.ANALYTICS) {
                AnalyticsScreen(vm = vm)
            }

            composable(Routes.SERVICE) {
                ServiceScreen(
                    vm = vm,
                    onEditReminder = { id -> nav.navigate(Routes.editReminder(id)) },
                    onAddExpense = { nav.navigate(Routes.editExpense(0L)) },
                )
            }

            composable(Routes.MORE) {
                MoreSettingsScreen(
                    vm = vm,
                    onOpenGarage = { nav.navigate(Routes.GARAGE) },
                    onOpenCalculator = { nav.navigate(Routes.CALCULATOR) },
                )
            }

            composable(Routes.GARAGE) {
                GarageScreen(
                    vm = vm,
                    onEditVehicle = { id -> nav.navigate(Routes.editVehicle(id)) },
                    onBack = { nav.popBackStack() },
                )
            }

            composable(Routes.CALCULATOR) {
                CalculatorScreen(vm = vm, onBack = { nav.popBackStack() })
            }

            composable(
                route = Routes.EDIT_VEHICLE,
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
            ) { entry ->
                EditVehicleScreen(
                    vm = vm,
                    vehicleId = entry.arguments?.getLong("id") ?: 0L,
                    onBack = { nav.popBackStack() },
                )
            }

            composable(
                route = Routes.EDIT_REFILL,
                arguments = listOf(
                    navArgument("id") { type = NavType.LongType },
                    navArgument("scan") { type = NavType.BoolType },
                ),
            ) { entry ->
                EditRefillScreen(
                    vm = vm,
                    refillId = entry.arguments?.getLong("id") ?: 0L,
                    autoScan = entry.arguments?.getBoolean("scan") ?: false,
                    onBack = { nav.popBackStack() },
                )
            }

            composable(
                route = Routes.EDIT_EXPENSE,
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
            ) { entry ->
                EditExpenseScreen(
                    vm = vm,
                    expenseId = entry.arguments?.getLong("id") ?: 0L,
                    onBack = { nav.popBackStack() },
                )
            }

            composable(
                route = Routes.EDIT_REMINDER,
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
            ) { entry ->
                EditReminderScreen(
                    vm = vm,
                    reminderId = entry.arguments?.getLong("id") ?: 0L,
                    onBack = { nav.popBackStack() },
                )
            }
        }
    }
}

private fun NavHostController.switchTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
