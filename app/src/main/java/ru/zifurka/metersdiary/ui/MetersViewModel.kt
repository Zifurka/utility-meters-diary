package ru.zifurka.metersdiary.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import ru.zifurka.metersdiary.data.local.AppDatabase
import ru.zifurka.metersdiary.data.local.entity.Bill
import ru.zifurka.metersdiary.data.local.entity.Meter
import ru.zifurka.metersdiary.data.local.entity.Reading
import ru.zifurka.metersdiary.data.local.entity.Tariff
import ru.zifurka.metersdiary.data.local.model.ReadingWithMeter
import ru.zifurka.metersdiary.data.repository.MeterRepository
import ru.zifurka.metersdiary.data.settings.SettingsRepository
import ru.zifurka.metersdiary.data.settings.ThemeMode
import ru.zifurka.metersdiary.data.settings.UserSettings

/** Единое состояние приложения, собираемое из потоков Room и настроек. */
data class AppUiState(
    val meters: List<Meter> = emptyList(),
    val readings: List<ReadingWithMeter> = emptyList(),
    val tariffs: List<Tariff> = emptyList(),
    val bills: List<Bill> = emptyList(),
    val settings: UserSettings = UserSettings(),
    val isLoading: Boolean = true,
) {
    /** Показания без привязки к счётчику — для расчётов и валидации. */
    val plainReadings: List<Reading> get() = readings.map { it.reading }
}

/**
 * Единственный источник состояния приложения: счётчики, показания, тарифы,
 * квитанции и настройки. Любое изменение сразу сохраняется в Room или SharedPreferences.
 */
class MetersViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: MeterRepository = MeterRepository(application, AppDatabase.getInstance(application)),
    private val settingsRepository: SettingsRepository = SettingsRepository(application),
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                repository.meters,
                repository.readingsWithMeter,
                repository.tariffs,
                repository.bills,
                settingsRepository.settings,
            ) { meters, readings, tariffs, bills, settings ->
                AppUiState(
                    meters = meters,
                    readings = readings,
                    tariffs = tariffs,
                    bills = bills,
                    settings = settings,
                    isLoading = false,
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    // ---------- Счётчики ----------

    fun addMeter(meter: Meter, onDone: () -> Unit = {}) {
        launchData(onDone) { repository.addMeter(meter) }
    }

    fun updateMeter(meter: Meter, onDone: () -> Unit = {}) {
        launchData(onDone) { repository.updateMeter(meter) }
    }

    fun deleteMeter(meterId: String) {
        launchData { repository.deleteMeter(meterId) }
    }

    // ---------- Показания ----------

    fun addReading(reading: Reading, onDone: () -> Unit = {}) {
        launchData(onDone) { repository.addReading(reading) }
    }

    fun updateReading(reading: Reading, onDone: () -> Unit = {}) {
        launchData(onDone) { repository.updateReading(reading) }
    }

    fun deleteReading(reading: Reading) {
        launchData { repository.deleteReading(reading) }
    }

    // ---------- Тарифы ----------

    fun addTariff(tariff: Tariff, onDone: () -> Unit = {}) {
        launchData(onDone) { repository.addTariff(tariff) }
    }

    fun updateTariff(tariff: Tariff, onDone: () -> Unit = {}) {
        launchData(onDone) { repository.updateTariff(tariff) }
    }

    fun deleteTariff(tariff: Tariff) {
        launchData { repository.deleteTariff(tariff) }
    }

    // ---------- Квитанции ----------

    fun addBill(bill: Bill, onDone: () -> Unit = {}) {
        launchData(onDone) { repository.addBill(bill) }
    }

    fun updateBill(bill: Bill, onDone: () -> Unit = {}) {
        launchData(onDone) { repository.updateBill(bill) }
    }

    fun deleteBill(bill: Bill) {
        launchData { repository.deleteBill(bill) }
    }

    // ---------- Настройки (SharedPreferences) ----------

    fun setThemeMode(mode: ThemeMode) {
        settingsRepository.setThemeMode(mode)
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        settingsRepository.setNotificationsEnabled(enabled)
    }

    fun setReminderDay(day: Int) {
        settingsRepository.setReminderDay(day)
    }

    fun setRegionId(regionId: Int) {
        settingsRepository.setRegionId(regionId)
    }

    // ---------- Демо-данные и очистка ----------

    fun loadDemoData(onDone: () -> Unit = {}) {
        launchData(onDone) { repository.loadDemoData() }
    }

    fun clearAllData(onDone: () -> Unit = {}) {
        launchData(onDone) { repository.clearAllData() }
    }

    private fun launchData(
        onDone: () -> Unit = {},
        block: suspend () -> Unit,
    ) {
        viewModelScope.launch {
            runCatching { block() }.onSuccess { onDone() }
        }
    }
}
