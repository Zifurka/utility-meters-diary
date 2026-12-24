package ru.zifurka.metersdiary.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ru.zifurka.metersdiary.R
import ru.zifurka.metersdiary.ui.components.AppTab
import ru.zifurka.metersdiary.ui.screens.BillFormScreen
import ru.zifurka.metersdiary.ui.screens.BillsScreen
import ru.zifurka.metersdiary.ui.screens.DashboardScreen
import ru.zifurka.metersdiary.ui.screens.DatabaseBrowserScreen
import ru.zifurka.metersdiary.ui.screens.HistoryScreen
import ru.zifurka.metersdiary.ui.screens.MeterDetailsScreen
import ru.zifurka.metersdiary.ui.screens.MeterFormScreen
import ru.zifurka.metersdiary.ui.screens.ReadingFormScreen
import ru.zifurka.metersdiary.ui.screens.SettingsScreen
import ru.zifurka.metersdiary.ui.screens.TariffFormScreen
import ru.zifurka.metersdiary.ui.screens.TariffsScreen

private object Routes {
    const val DASHBOARD = "dashboard"
    const val HISTORY = "history"
    const val SETTINGS = "settings"

    const val METER_ADD = "meter/add"
    const val METER_DETAILS = "meter/details/{meterId}"
    const val METER_EDIT = "meter/edit/{meterId}"

    const val READING_ADD = "reading/add?meterId={meterId}"
    const val READING_EDIT = "reading/edit/{readingId}"

    const val TARIFFS = "tariffs"
    const val TARIFF_ADD = "tariff/add"
    const val TARIFF_EDIT = "tariff/edit/{tariffId}"

    const val BILLS = "bills"
    const val BILL_ADD = "bill/add"
    const val BILL_EDIT = "bill/edit/{billId}"

    const val DATABASE = "database"

    fun meterDetails(meterId: String): String = "meter/details/$meterId"
    fun meterEdit(meterId: String): String = "meter/edit/$meterId"

    fun readingAdd(meterId: String? = null): String =
        if (meterId == null) "reading/add" else "reading/add?meterId=$meterId"

    fun readingEdit(readingId: Long): String = "reading/edit/$readingId"

    fun tariffEdit(tariffId: Long): String = "tariff/edit/$tariffId"
    fun billEdit(billId: Long): String = "bill/edit/$billId"

    /** Маршрут верхнеуровневой вкладки нижней навигации. */
    fun tab(tab: AppTab): String = when (tab) {
        AppTab.METERS -> DASHBOARD
        AppTab.HISTORY -> HISTORY
        AppTab.SETTINGS -> SETTINGS
    }
}

@Composable
fun MeterDiaryApp(viewModel: MetersViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val networkState by viewModel.networkState.collectAsStateWithLifecycle()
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
                meters = state.meters,
                readings = state.plainReadings,
                tariffs = state.tariffs,
                onAddMeter = { navController.navigate(Routes.METER_ADD) },
                onOpenMeter = { meterId -> navController.navigate(Routes.meterDetails(meterId)) },
                onAddReading = { navController.navigate(Routes.readingAdd()) },
                onSelectTab = selectTab,
                onLoadDemo = { viewModel.loadDemoData() },
                onClearAll = { viewModel.clearAllData() },
            )
        }

        composable(Routes.HISTORY) {
            HistoryScreen(
                readings = state.readings,
                tariffs = state.tariffs,
                onOpenMeter = { meterId -> navController.navigate(Routes.meterDetails(meterId)) },
                onSelectTab = selectTab,
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                settings = state.settings,
                metersCount = state.meters.size,
                readingsCount = state.readings.size,
                tariffsCount = state.tariffs.size,
                billsCount = state.bills.size,
                onSelectTab = selectTab,
                onThemeModeSelected = viewModel::setThemeMode,
                onNotificationsEnabledChange = viewModel::setNotificationsEnabled,
                onReminderDayChange = viewModel::setReminderDay,
                onSendTestNotification = viewModel::showTestReminder,
                onOpenTariffs = { navController.navigate(Routes.TARIFFS) },
                onOpenBills = { navController.navigate(Routes.BILLS) },
                onOpenDatabase = { navController.navigate(Routes.DATABASE) },
            )
        }

        // ---------- Счётчики ----------

        composable(Routes.METER_ADD) {
            MeterFormScreen(
                existing = null,
                onBack = { navController.popBackStack() },
                onSave = { meter ->
                    viewModel.addMeter(meter) { navController.popBackStack() }
                },
            )
        }

        composable(
            route = Routes.METER_EDIT,
            arguments = listOf(navArgument("meterId") { type = NavType.StringType }),
        ) { entry ->
            val meterId = entry.arguments?.getString("meterId")
            val meter = state.meters.firstOrNull { it.id == meterId }

            if (meter == null) {
                MissingEntityPlaceholder(
                    isLoading = state.isLoading,
                    onBack = { navController.popBackStack() },
                )
                if (!state.isLoading) {
                    LaunchedEffect(meterId) { navController.popBackStack() }
                }
            } else {
                MeterFormScreen(
                    existing = meter,
                    existingReadings = state.plainReadings.filter { it.meterId == meter.id },
                    onBack = { navController.popBackStack() },
                    onSave = { updated ->
                        viewModel.updateMeter(updated) { navController.popBackStack() }
                    },
                )
            }
        }

        composable(
            route = Routes.METER_DETAILS,
            arguments = listOf(navArgument("meterId") { type = NavType.StringType }),
        ) { entry ->
            val meterId = entry.arguments?.getString("meterId")
            val meter = state.meters.firstOrNull { it.id == meterId }

            MeterDetailsScreen(
                meter = meter,
                allReadings = state.plainReadings,
                tariffs = state.tariffs,
                isLoading = state.isLoading,
                onBack = { navController.popBackStack() },
                onEdit = { if (meter != null) navController.navigate(Routes.meterEdit(meter.id)) },
                onDeleteMeter = {
                    if (meter != null) {
                        viewModel.deleteMeter(meter.id)
                        navController.popBackStack()
                    }
                },
                onAddReading = { id -> navController.navigate(Routes.readingAdd(id)) },
                onEditReading = { id -> navController.navigate(Routes.readingEdit(id)) },
                onDeleteReading = { reading -> viewModel.deleteReading(reading) },
            )
        }

        // ---------- Показания ----------

        composable(
            route = Routes.READING_ADD,
            arguments = listOf(
                navArgument("meterId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) { entry ->
            ReadingFormScreen(
                presetMeterId = entry.arguments?.getString("meterId"),
                readingId = null,
                state = state,
                onBack = { navController.popBackStack() },
                onSave = { reading ->
                    viewModel.addReading(reading) { navController.popBackStack() }
                },
            )
        }

        composable(
            route = Routes.READING_EDIT,
            arguments = listOf(navArgument("readingId") { type = NavType.LongType }),
        ) { entry ->
            val readingId = entry.arguments?.getLong("readingId")
            ReadingFormScreen(
                presetMeterId = null,
                readingId = readingId,
                state = state,
                onBack = { navController.popBackStack() },
                onSave = { reading ->
                    viewModel.updateReading(reading) { navController.popBackStack() }
                },
            )
        }

        // ---------- Тарифы ----------

        composable(Routes.TARIFFS) {
            TariffsScreen(
                tariffs = state.tariffs,
                networkState = networkState,
                onBack = { navController.popBackStack() },
                onAddTariff = { navController.navigate(Routes.TARIFF_ADD) },
                onEditTariff = { id -> navController.navigate(Routes.tariffEdit(id)) },
                onDeleteTariff = { tariff -> viewModel.deleteTariff(tariff) },
                onEnsureNetworkLoaded = viewModel::ensureNetworkTariffsLoaded,
                onRetryNetwork = { viewModel.loadNetworkTariffs() },
                onSelectRegion = viewModel::selectNetworkRegion,
                onAddNetworkPrice = { price -> viewModel.addNetworkTariff(price) },
            )
        }

        composable(Routes.TARIFF_ADD) {
            TariffFormScreen(
                existing = null,
                onBack = { navController.popBackStack() },
                onSave = { tariff ->
                    viewModel.addTariff(tariff) { navController.popBackStack() }
                },
            )
        }

        composable(
            route = Routes.TARIFF_EDIT,
            arguments = listOf(navArgument("tariffId") { type = NavType.LongType }),
        ) { entry ->
            val tariffId = entry.arguments?.getLong("tariffId")
            val tariff = state.tariffs.firstOrNull { it.id == tariffId }

            if (tariff == null) {
                MissingEntityPlaceholder(
                    isLoading = state.isLoading,
                    onBack = { navController.popBackStack() },
                )
                if (!state.isLoading) {
                    LaunchedEffect(tariffId) { navController.popBackStack() }
                }
            } else {
                TariffFormScreen(
                    existing = tariff,
                    onBack = { navController.popBackStack() },
                    onSave = { updated ->
                        viewModel.updateTariff(updated) { navController.popBackStack() }
                    },
                )
            }
        }

        // ---------- Квитанции ----------

        composable(Routes.BILLS) {
            BillsScreen(
                bills = state.bills,
                onBack = { navController.popBackStack() },
                onAddBill = { navController.navigate(Routes.BILL_ADD) },
                onEditBill = { id -> navController.navigate(Routes.billEdit(id)) },
                onDeleteBill = { bill -> viewModel.deleteBill(bill) },
            )
        }

        composable(Routes.BILL_ADD) {
            BillFormScreen(
                existing = null,
                state = state,
                onBack = { navController.popBackStack() },
                onSave = { bill ->
                    viewModel.addBill(bill) { navController.popBackStack() }
                },
            )
        }

        composable(
            route = Routes.BILL_EDIT,
            arguments = listOf(navArgument("billId") { type = NavType.LongType }),
        ) { entry ->
            val billId = entry.arguments?.getLong("billId")
            val bill = state.bills.firstOrNull { it.id == billId }

            if (bill == null) {
                MissingEntityPlaceholder(
                    isLoading = state.isLoading,
                    onBack = { navController.popBackStack() },
                )
                if (!state.isLoading) {
                    LaunchedEffect(billId) { navController.popBackStack() }
                }
            } else {
                BillFormScreen(
                    existing = bill,
                    state = state,
                    onBack = { navController.popBackStack() },
                    onSave = { updated ->
                        viewModel.updateBill(updated) { navController.popBackStack() }
                    },
                )
            }
        }

        // ---------- Просмотр всех записей в RecyclerView ----------

        composable(Routes.DATABASE) {
            DatabaseBrowserScreen(
                state = state,
                onBack = { navController.popBackStack() },
                onAddMeter = { navController.navigate(Routes.METER_ADD) },
                onAddReading = { navController.navigate(Routes.readingAdd()) },
                onAddTariff = { navController.navigate(Routes.TARIFF_ADD) },
                onAddBill = { navController.navigate(Routes.BILL_ADD) },
                onEditMeter = { id -> navController.navigate(Routes.meterEdit(id)) },
                onEditReading = { id -> navController.navigate(Routes.readingEdit(id)) },
                onEditTariff = { id -> navController.navigate(Routes.tariffEdit(id)) },
                onEditBill = { id -> navController.navigate(Routes.billEdit(id)) },
                onDeleteMeter = { meter -> viewModel.deleteMeter(meter.id) },
                onDeleteReading = { reading -> viewModel.deleteReading(reading) },
                onDeleteTariff = { tariff -> viewModel.deleteTariff(tariff) },
                onDeleteBill = { bill -> viewModel.deleteBill(bill) },
            )
        }
    }
}

@Composable
private fun MissingEntityPlaceholder(
    isLoading: Boolean,
    onBack: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        if (isLoading) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        } else {
            TextButton(onClick = onBack) {
                Text(stringResource(R.string.common_back))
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
