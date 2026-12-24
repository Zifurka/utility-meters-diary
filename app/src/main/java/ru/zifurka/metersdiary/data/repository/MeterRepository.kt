package ru.zifurka.metersdiary.data.repository

import android.content.Context
import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import ru.zifurka.metersdiary.R
import ru.zifurka.metersdiary.data.local.AppDatabase
import ru.zifurka.metersdiary.data.local.entity.Bill
import ru.zifurka.metersdiary.data.local.entity.Meter
import ru.zifurka.metersdiary.data.local.entity.Reading
import ru.zifurka.metersdiary.data.local.entity.Tariff
import ru.zifurka.metersdiary.data.local.model.ReadingWithMeter
import ru.zifurka.metersdiary.domain.DemoData
import ru.zifurka.metersdiary.domain.DemoStrings
import ru.zifurka.metersdiary.domain.MeterCalculator
import java.time.LocalDate
import java.time.YearMonth

/**
 * Репозиторий локальных данных: единая точка CRUD для Room.
 * Следит за целостностью расчётов: после изменения счётчика или показаний
 * пересчитывает расходы с предыдущего показания.
 */
class MeterRepository(
    context: Context,
    private val database: AppDatabase,
) {
    private val appContext = context.applicationContext

    private val meterDao = database.meterDao()
    private val readingDao = database.readingDao()
    private val tariffDao = database.tariffDao()
    private val billDao = database.billDao()

    val meters: Flow<List<Meter>> = meterDao.observeAll()
    val readingsWithMeter: Flow<List<ReadingWithMeter>> = readingDao.observeAllWithMeter()
    val tariffs: Flow<List<Tariff>> = tariffDao.observeAll()
    val bills: Flow<List<Bill>> = billDao.observeAll()

    // ---------- Счётчики ----------

    suspend fun addMeter(meter: Meter) {
        meterDao.insert(meter)
    }

    suspend fun updateMeter(meter: Meter) {
        database.withTransaction {
            meterDao.update(meter)
            recalculateConsumptionsLocked(meter.id)
        }
    }

    suspend fun deleteMeter(meterId: String) {
        meterDao.deleteById(meterId)
    }

    // ---------- Показания ----------

    suspend fun addReading(reading: Reading): Long = database.withTransaction {
        val id = readingDao.insert(reading)
        recalculateConsumptionsLocked(reading.meterId)
        id
    }

    suspend fun updateReading(reading: Reading) {
        database.withTransaction {
            val previous = readingDao.getById(reading.id)
            readingDao.update(reading)
            recalculateConsumptionsLocked(reading.meterId)
            if (previous != null && previous.meterId != reading.meterId) {
                recalculateConsumptionsLocked(previous.meterId)
            }
        }
    }

    suspend fun deleteReading(reading: Reading) {
        database.withTransaction {
            readingDao.delete(reading)
            recalculateConsumptionsLocked(reading.meterId)
        }
    }

    // ---------- Тарифы ----------

    suspend fun addTariff(tariff: Tariff): Long = tariffDao.insert(tariff)

    suspend fun updateTariff(tariff: Tariff) {
        tariffDao.update(tariff)
    }

    suspend fun deleteTariff(tariff: Tariff) {
        tariffDao.delete(tariff)
    }

    // ---------- Квитанции ----------

    suspend fun addBill(bill: Bill): Long = billDao.insert(bill)

    suspend fun updateBill(bill: Bill) {
        billDao.update(bill)
    }

    suspend fun deleteBill(bill: Bill) {
        billDao.delete(bill)
    }

    // ---------- Демо-данные и очистка ----------

    suspend fun loadDemoData() {
        val strings = DemoStrings(
            coldWaterName = appContext.getString(R.string.meter_default_cold_water),
            hotWaterName = appContext.getString(R.string.meter_default_hot_water),
            electricityName = appContext.getString(R.string.meter_default_electricity),
            cubicMeter = appContext.getString(R.string.unit_cubic_meter),
            kilowattHour = appContext.getString(R.string.unit_kwh),
            bathroom = appContext.getString(R.string.demo_location_bathroom),
            kitchen = appContext.getString(R.string.demo_location_kitchen),
            hallway = appContext.getString(R.string.demo_location_hallway),
        )
        val seed = DemoData.create(today = LocalDate.now(), strings = strings)

        database.withTransaction {
            deleteAllLocked()
            meterDao.insertAll(seed.meters)
            tariffDao.insertAll(seed.tariffs)
            readingDao.insertAll(seed.readings)

            val storedReadings = readingDao.getAll()
            val storedTariffs = tariffDao.getAll()
            val currentMonth = YearMonth.now()
            val periods = listOf(
                currentMonth.minusMonths(2),
                currentMonth.minusMonths(1),
                currentMonth,
            )
            val bills = periods.mapIndexed { index, period ->
                Bill(
                    period = period,
                    totalAmount = MeterCalculator.summary(
                        meters = seed.meters,
                        readings = storedReadings,
                        tariffs = storedTariffs,
                        month = period,
                    ).totalCost,
                    paid = index < periods.lastIndex,
                )
            }
            billDao.insertAll(bills)
        }
    }

    suspend fun clearAllData() {
        database.withTransaction {
            deleteAllLocked()
        }
    }

    private suspend fun deleteAllLocked() {
        readingDao.deleteAll()
        billDao.deleteAll()
        tariffDao.deleteAll()
        meterDao.deleteAll()
    }

    /** Пересчитывает поле consumption у всех показаний счётчика по возрастанию даты. */
    private suspend fun recalculateConsumptionsLocked(meterId: String) {
        val meter = meterDao.getById(meterId) ?: return
        val ordered = readingDao.getForMeter(meterId)
        var previous = meter.initialReading
        ordered.forEach { reading ->
            val consumption = (reading.value - previous).coerceAtLeast(0.0)
            previous = reading.value
            if (kotlin.math.abs(reading.consumption - consumption) > 1e-9) {
                readingDao.updateConsumption(reading.id, consumption)
            }
        }
    }
}
