package ru.zifurka.metersdiary.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ru.zifurka.metersdiary.ui.components.AppTab
import ru.zifurka.metersdiary.ui.screens.DashboardScreen
import ru.zifurka.metersdiary.ui.screens.HistoryScreen
import ru.zifurka.metersdiary.ui.screens.MeterDetailsScreen
import ru.zifurka.metersdiary.ui.screens.MeterFormScreen
import ru.zifurka.metersdiary.ui.screens.SettingsScreen

private object Routes {
    const val DASHBOARD = "dashboard"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
    const val ADD = "add"
    const val METER = "meter/{meterId}"
    const val EDIT = "edit/{meterId}"

    fun meter(meterId: String): String = "meter/$meterId"
    fun edit(meterId: String): String = "edit/$meterId"

    /** Маршрут верхнеуровневой вкладки нижней навигации. */
    fun tab(tab: AppTab): String = when (tab) {
        AppTab.METERS -> DASHBOARD
        AppTab.HISTORY -> HISTORY
        AppTab.SETTINGS -> SETTINGS
    }
}

@Composable
fun MeterDiaryApp(viewModel: MetersViewModel = viewModel()) {
    val meters by viewModel.meters.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val selectTab: (AppTab) -> Unit = { tab ->
        navController.navigateTopLevel(Routes.tab(tab))
    }

    NavHost(
        navController = navController,
        startDestination = Routes.DASHBOARD,
    ) {
        composable(Routes.DASHBOARD) {
            DashboardScreen(
                meters = meters,
                onAddMeter = { navController.navigate(Routes.ADD) },
                onOpenMeter = { meterId -> navController.navigate(Routes.meter(meterId)) },
                onSelectTab = selectTab,
                onLoadDemo = viewModel::loadDemoData,
                onClearAll = viewModel::clearAll,
            )
        }

        composable(Routes.HISTORY) {
            HistoryScreen(
                meters = meters,
                onOpenMeter = { meterId -> navController.navigate(Routes.meter(meterId)) },
                onSelectTab = selectTab,
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(onSelectTab = selectTab)
        }

        composable(Routes.ADD) {
            MeterFormScreen(
                existing = null,
                onBack = { navController.popBackStack() },
                onSave = { meter ->
                    viewModel.addMeter(meter)
                    navController.popBackStack()
                },
            )
        }

        composable(
            route = Routes.METER,
            arguments = listOf(navArgument("meterId") { type = NavType.StringType }),
        ) { entry ->
            val meterId = entry.arguments?.getString("meterId")
            val meter = meters.firstOrNull { it.id == meterId }

            MeterDetailsScreen(
                meter = meter,
                onBack = { navController.popBackStack() },
                onEdit = { if (meter != null) navController.navigate(Routes.edit(meter.id)) },
                onDeleteMeter = {
                    if (meter != null) {
                        viewModel.deleteMeter(meter.id)
                        navController.popBackStack()
                    }
                },
                onSaveReading = { month, value ->
                    if (meter != null) viewModel.saveReading(meter.id, month, value)
                },
                onDeleteReading = { month ->
                    if (meter != null) viewModel.deleteReading(meter.id, month)
                },
            )
        }

        composable(
            route = Routes.EDIT,
            arguments = listOf(navArgument("meterId") { type = NavType.StringType }),
        ) { entry ->
            val meterId = entry.arguments?.getString("meterId")
            val meter = meters.firstOrNull { it.id == meterId }

            if (meter == null) {
                LaunchedEffect(meterId) { navController.popBackStack() }
            } else {
                MeterFormScreen(
                    existing = meter,
                    onBack = { navController.popBackStack() },
                    onSave = { updated ->
                        viewModel.updateMeter(updated)
                        navController.popBackStack()
                    },
                )
            }
        }
    }
}

/** Переход между верхнеуровневыми вкладками с сохранением их состояния. */
private fun NavHostController.navigateTopLevel(route: String) {
    navigate(route) {
        popUpTo(Routes.DASHBOARD) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
