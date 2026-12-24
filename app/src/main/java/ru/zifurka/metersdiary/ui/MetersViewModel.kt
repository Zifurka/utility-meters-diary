package ru.zifurka.metersdiary.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.zifurka.metersdiary.R
import ru.zifurka.metersdiary.data.local.AppDatabase
import ru.zifurka.metersdiary.data.local.entity.Bill
import ru.zifurka.metersdiary.data.local.entity.Meter
import ru.zifurka.metersdiary.data.local.entity.Reading
import ru.zifurka.metersdiary.data.local.entity.Tariff
import ru.zifurka.metersdiary.data.local.model.ReadingWithMeter
import ru.zifurka.metersdiary.data.model.MeterCategory
import ru.zifurka.metersdiary.data.remote.ElectricityPriceDto
import ru.zifurka.metersdiary.data.remote.EnergoCenaRepository
import ru.zifurka.metersdiary.data.remote.RegionDto
import ru.zifurka.metersdiary.data.remote.TariffApiClient
import ru.zifurka.metersdiary.data.remote.TariffRemoteDataSource
import ru.zifurka.metersdiary.data.repository.MeterRepository
import ru.zifurka.metersdiary.data.settings.SettingsRepository
import ru.zifurka.metersdiary.data.settings.ThemeMode
import ru.zifurka.metersdiary.data.settings.UserSettings
import ru.zifurka.metersdiary.notifications.NotificationHelper
import java.time.YearMonth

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

/** Состояние загрузки актуальных тарифов на электроэнергию из сети. */
data class NetworkTariffsState(
    val regions: List<RegionDto> = emptyList(),
    val selectedRegionId: Int = 50,
    val prices: List<ElectricityPriceDto> = emptyList(),
    val priceMonth: String? = null,
    val vatIncluded: Boolean? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val loaded: Boolean = false,
)

/**
 * Единственный источник состояния приложения: счётчики, показания, тарифы,
 * квитанции и настройки. Любое изменение сразу сохраняется в Room или SharedPreferences.
 */
class MetersViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: MeterRepository = MeterRepository(application, AppDatabase.getInstance(application)),
    private val settingsRepository: SettingsRepository = SettingsRepository(application),
    private val networkRepository: TariffRemoteDataSource = EnergoCenaRepository(TariffApiClient.service),
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    private val _networkState = MutableStateFlow(NetworkTariffsState())
    val networkState: StateFlow<NetworkTariffsState> = _networkState.asStateFlow()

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

    /** Показывает тестовое уведомление о передаче показаний (если есть разрешение). */
    fun showTestReminder() {
        NotificationHelper.showReadingReminder(getApplication())
    }

    // ---------- Сетевые тарифы (ЭнергоЦена API) ----------

    /** Загружает сетевые тарифы при первом открытии экрана, если они ещё не загружены. */
    fun ensureNetworkTariffsLoaded() {
        val state = _networkState.value
        if (state.isLoading || state.loaded) return
        loadNetworkTariffs(_uiState.value.settings.regionId)
    }

    fun loadNetworkTariffs(regionId: Int = _uiState.value.settings.regionId) {
        if (_networkState.value.isLoading) return
        viewModelScope.launch {
            _networkState.update {
                it.copy(isLoading = true, error = null, selectedRegionId = regionId)
            }
            val result = runCatching {
                val knownRegions = _networkState.value.regions
                val regions = if (knownRegions.isEmpty()) networkRepository.getRegions() else knownRegions
                val response = networkRepository.getElectricityPrices(regionId, YearMonth.now().year)
                regions to response
            }
            result.onSuccess { (regions, response) ->
                val prices = response.items.filter { it.month != null && it.energyRubPerMwh != null }
                val latestMonth = prices.mapNotNull { it.month }.maxOrNull()
                _networkState.update {
                    it.copy(
                        regions = regions,
                        selectedRegionId = regionId,
                        prices = if (latestMonth == null) emptyList() else prices.filter { p -> p.month == latestMonth },
                        priceMonth = latestMonth,
                        vatIncluded = response.vatIncluded,
                        isLoading = false,
                        error = null,
                        loaded = true,
                    )
                }
            }.onFailure { throwable ->
                _networkState.update {
                    it.copy(
                        isLoading = false,
                        error = throwable.message?.takeIf { message -> message.isNotBlank() }
                            ?: getApplication<Application>().getString(R.string.network_unknown_error),
                        loaded = false,
                    )
                }
            }
        }
    }

    fun selectNetworkRegion(regionId: Int) {
        settingsRepository.setRegionId(regionId)
        _networkState.update { it.copy(loaded = false) }
        loadNetworkTariffs(regionId)
    }

    /** Добавляет выбранную сетевую цену как локальный тариф на электроэнергию. */
    fun addNetworkTariff(price: ElectricityPriceDto, onDone: () -> Unit = {}) {
        val rate = price.rubPerKwh ?: return
        val month = price.month?.let { raw -> runCatching { YearMonth.parse(raw) }.getOrNull() }
            ?: YearMonth.now()
        addTariff(
            tariff = Tariff(
                category = MeterCategory.ELECTRICITY,
                rate = rate,
                startDate = month.atDay(1),
            ),
            onDone = onDone,
        )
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
