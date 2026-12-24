package ru.zifurka.metersdiary.domain

import ru.zifurka.metersdiary.data.local.entity.Meter
import ru.zifurka.metersdiary.data.local.entity.Reading
import ru.zifurka.metersdiary.data.local.entity.Tariff
import ru.zifurka.metersdiary.data.local.model.ReadingWithMeter
import ru.zifurka.metersdiary.data.model.MeterCategory
import ru.zifurka.metersdiary.data.model.WaterSubtype
import java.time.LocalDate
import java.time.YearMonth

/**
 * Чистые вычисления по счётчикам, показаниям и тарифам.
 * Не зависит от Android и покрывается обычными JVM-тестами.
 */
object MeterCalculator {

    private const val EPSILON = 1e-9

    /** Ошибка проверки нового показания. Текст для пользователя подставляется из ресурсов. */
    sealed interface ReadingValidationError {
        data object NonFinite : ReadingValidationError
        data class BelowPrevious(val previous: Double) : ReadingValidationError
        data class AboveNext(val next: Double) : ReadingValidationError
        data object DuplicateDate : ReadingValidationError
    }

    data class MonthSummary(
        val totalCost: Double,
        val enteredCount: Int,
        val totalCount: Int,
    ) {
        val allEntered: Boolean get() = totalCount > 0 && enteredCount == totalCount
        val progress: Float get() = if (totalCount == 0) 0f else enteredCount.toFloat() / totalCount
    }

    data class MeterMonthInfo(
        val meter: Meter,
        val reading: Reading?,
        val tariff: Tariff?,
        val cost: Double?,
    )

    data class HistoryRecord(
        val reading: Reading,
        val meter: Meter,
        val tariff: Tariff?,
        val cost: Double?,
    )

    data class MonthHistory(
        val month: YearMonth,
        val records: List<HistoryRecord>,
        val totalCost: Double,
    )

    // ---------- Показания ----------

    /** Показания одного счётчика по возрастанию даты. */
    fun readingsForMeter(meterId: String, readings: List<Reading>): List<Reading> =
        readings.filter { it.meterId == meterId }
            .sortedWith(compareBy<Reading> { it.date }.thenBy { it.id })

    fun latestReading(meterId: String, readings: List<Reading>): Reading? =
        readingsForMeter(meterId, readings).lastOrNull()

    fun latestValue(meter: Meter, readings: List<Reading>): Double =
        latestReading(meter.id, readings)?.value ?: meter.initialReading

    /** Последнее показание счётчика за указанный календарный месяц. */
    fun readingInMonth(meterId: String, readings: List<Reading>, month: YearMonth): Reading? =
        readingsForMeter(meterId, readings)
            .lastOrNull { YearMonth.from(it.date) == month }

    /** Все месяцы, за которые у счётчика есть показания: от нового к старому. */
    fun monthsWithReadings(meterId: String, readings: List<Reading>): List<YearMonth> =
        readingsForMeter(meterId, readings)
            .map { YearMonth.from(it.date) }
            .distinct()
            .sortedDescending()

    /**
     * Ближайшее показание строго раньше даты [date] (само редактируемое показание исключается).
     * Если более ранних показаний нет — используется начальное показание счётчика.
     */
    fun previousReadingBefore(
        meter: Meter,
        readings: List<Reading>,
        date: LocalDate,
        excludeReadingId: Long? = null,
    ): Reading? =
        readingsForMeter(meter.id, readings)
            .filter { it.id != excludeReadingId && it.date.isBefore(date) }
            .lastOrNull()

    fun previousValueBefore(
        meter: Meter,
        readings: List<Reading>,
        date: LocalDate,
        excludeReadingId: Long? = null,
    ): Double = previousReadingBefore(meter, readings, date, excludeReadingId)?.value
        ?: meter.initialReading

    /** Ближайшее показание строго позже даты [date] (само редактируемое показание исключается). */
    fun nextReadingAfter(
        meterId: String,
        readings: List<Reading>,
        date: LocalDate,
        excludeReadingId: Long? = null,
    ): Reading? =
        readingsForMeter(meterId, readings)
            .filter { it.id != excludeReadingId && it.date.isAfter(date) }
            .firstOrNull()

    /** Предварительный расход для нового значения показания. */
    fun consumptionPreview(
        meter: Meter,
        readings: List<Reading>,
        date: LocalDate,
        value: Double,
        excludeReadingId: Long? = null,
    ): Double =
        (value - previousValueBefore(meter, readings, date, excludeReadingId)).coerceAtLeast(0.0)

    /** Проверка значения показания: конечное число, не ниже предыдущего, не выше следующего. */
    fun validateReading(
        meter: Meter,
        readings: List<Reading>,
        date: LocalDate,
        value: Double,
        excludeReadingId: Long? = null,
    ): ReadingValidationError? {
        if (!value.isFinite()) return ReadingValidationError.NonFinite

        val duplicate = readingsForMeter(meter.id, readings)
            .any { it.id != excludeReadingId && it.date == date }
        if (duplicate) return ReadingValidationError.DuplicateDate

        val previousValue = previousValueBefore(meter, readings, date, excludeReadingId)
        if (value < previousValue - EPSILON) {
            return ReadingValidationError.BelowPrevious(previousValue)
        }

        val next = nextReadingAfter(meter.id, readings, date, excludeReadingId)
        if (next != null && value > next.value + EPSILON) {
            return ReadingValidationError.AboveNext(next.value)
        }

        return null
    }

    /**
     * Пересчитывает расход для всех показаний счётчика по возрастанию даты.
     * Используется после добавления, изменения или удаления показания.
     */
    fun recalculateConsumptions(meter: Meter, readings: List<Reading>): List<Reading> {
        var previous = meter.initialReading
        return readingsForMeter(meter.id, readings).map { reading ->
            val consumption = (reading.value - previous).coerceAtLeast(0.0)
            previous = reading.value
            reading.copy(consumption = consumption)
        }
    }

    // ---------- Тарифы и стоимость ----------

    /**
     * Тариф для типа и подтипа счётчика, действующий на указанную дату.
     * Для воды подходит как тариф с тем же подтипом, так и общий тариф без подтипа;
     * более специфичный тариф имеет приоритет.
     */
    fun tariffFor(
        tariffs: List<Tariff>,
        category: MeterCategory,
        subtype: WaterSubtype?,
        date: LocalDate,
    ): Tariff? =
        tariffs.filter { tariff ->
            tariff.category == category &&
                (tariff.subtype == null || tariff.subtype == subtype) &&
                !date.isBefore(tariff.startDate) &&
                (tariff.endDate == null || !date.isAfter(tariff.endDate))
        }.maxWithOrNull(
            compareBy<Tariff> { if (it.subtype == null) 0 else 1 }
                .thenBy { it.startDate }
                .thenBy { it.id },
        )

    fun tariffFor(
        tariffs: List<Tariff>,
        meter: Meter,
        date: LocalDate,
    ): Tariff? = tariffFor(tariffs, meter.category, meter.subtype, date)

    /** Стоимость показания по действующему на его дату тарифу; null — тариф не задан. */
    fun costFor(
        reading: Reading,
        meter: Meter,
        tariffs: List<Tariff>,
    ): Double? =
        tariffFor(tariffs, meter, reading.date)?.let { reading.consumption * it.rate }

    /** Информация по счётчику за месяц: последнее показание месяца, тариф и стоимость. */
    fun monthInfo(
        meter: Meter,
        readings: List<Reading>,
        tariffs: List<Tariff>,
        month: YearMonth,
    ): MeterMonthInfo {
        val reading = readingInMonth(meter.id, readings, month)
        val tariff = reading?.let { tariffFor(tariffs, meter, it.date) }
        val cost = reading?.let { tariff?.let { t -> it.consumption * t.rate } }
        return MeterMonthInfo(
            meter = meter,
            reading = reading,
            tariff = tariff,
            cost = cost,
        )
    }

    /** Сводка по всем счётчикам за месяц. */
    fun summary(
        meters: List<Meter>,
        readings: List<Reading>,
        tariffs: List<Tariff>,
        month: YearMonth,
    ): MonthSummary {
        var totalCost = 0.0
        var enteredCount = 0
        meters.forEach { meter ->
            val info = monthInfo(meter, readings, tariffs, month)
            if (info.reading != null) {
                enteredCount++
                info.cost?.let { totalCost += it }
            }
        }
        return MonthSummary(
            totalCost = totalCost,
            enteredCount = enteredCount,
            totalCount = meters.size,
        )
    }

    // ---------- История ----------

    /** История показаний, сгруппированная по месяцам (сначала новые). */
    fun historyByMonth(
        readingsWithMeter: List<ReadingWithMeter>,
        tariffs: List<Tariff>,
    ): List<MonthHistory> {
        val records = readingsWithMeter.map { item ->
            val tariff = tariffFor(tariffs, item.meter, item.reading.date)
            HistoryRecord(
                reading = item.reading,
                meter = item.meter,
                tariff = tariff,
                cost = tariff?.let { item.reading.consumption * it.rate },
            )
        }
        return records
            .groupBy { YearMonth.from(it.reading.date) }
            .map { (month, monthRecords) ->
                MonthHistory(
                    month = month,
                    records = monthRecords.sortedWith(
                        compareByDescending<HistoryRecord> { it.reading.date }
                            .thenBy { it.reading.id },
                    ),
                    totalCost = monthRecords.sumOf { it.cost ?: 0.0 },
                )
            }
            .sortedByDescending { it.month }
    }
}
