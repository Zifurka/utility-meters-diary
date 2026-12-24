package ru.zifurka.metersdiary.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import ru.zifurka.metersdiary.data.Meter
import ru.zifurka.metersdiary.data.MeterStorage
import ru.zifurka.metersdiary.domain.DemoData
import java.time.YearMonth

/**
 * Единственный источник состояния приложения: список счётчиков.
 * Любое изменение сразу сохраняется в локальное хранилище.
 */
class MetersViewModel(application: Application) : AndroidViewModel(application) {

    private val storage = MeterStorage(application)

    private val _meters = MutableStateFlow(storage.load())
    val meters: StateFlow<List<Meter>> = _meters.asStateFlow()

    fun addMeter(meter: Meter) {
        update { current -> current + meter }
    }

    fun updateMeter(meter: Meter) {
        update { current -> current.map { if (it.id == meter.id) meter else it } }
    }

    fun deleteMeter(meterId: String) {
        update { current -> current.filterNot { it.id == meterId } }
    }

    fun saveReading(meterId: String, month: YearMonth, value: Double) {
        update { current ->
            current.map { meter ->
                if (meter.id == meterId) {
                    meter.copy(readings = meter.readings + (month.toString() to value))
                } else {
                    meter
                }
            }
        }
    }

    fun deleteReading(meterId: String, month: YearMonth) {
        update { current ->
            current.map { meter ->
                if (meter.id == meterId) {
                    meter.copy(readings = meter.readings - month.toString())
                } else {
                    meter
                }
            }
        }
    }

    fun loadDemoData() {
        update { DemoData.meters() }
    }

    fun clearAll() {
        update { emptyList() }
    }

    private fun update(transform: (List<Meter>) -> List<Meter>) {
        val updated = transform(_meters.value)
        _meters.value = updated
        storage.save(updated)
    }
}
