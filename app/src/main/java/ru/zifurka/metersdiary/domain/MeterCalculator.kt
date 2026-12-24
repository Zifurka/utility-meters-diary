package ru.zifurka.metersdiary.domain

import ru.zifurka.metersdiary.data.Meter
import ru.zifurka.metersdiary.data.MeterType
import ru.zifurka.metersdiary.util.Formatters
import java.time.YearMonth

/**
 * Чистые вычисления по показаниям счётчиков.
 * Не зависит от Android и покрывается обычными JVM-тестами.
 */
object MeterCalculator {

    private const val EPSILON = 1e-9

    data class ReadingPoint(
        val month: YearMonth,
        val value: Double,
    )

    data class MonthSummary(
        val totalCost: Double,
        val enteredCount: Int,
        val totalCount: Int,
    ) {
        val allEntered: Boolean get() = totalCount > 0 && enteredCount == totalCount
        val progress: Float get() = if (totalCount == 0) 0f else enteredCount.toFloat() / totalCount
    }

    data class HistoryRecord(
        val month: YearMonth,
        val meterId: String,
        val meterName: String,
        val type: MeterType,
        val unit: String,
        val reading: Double,
        val consumption: Double,
        val cost: Double,
    )

    data class MonthHistory(
        val month: YearMonth,
        val records: List<HistoryRecord>,
        val totalCost: Double,
    )

    fun monthKey(month: YearMonth): String = month.toString()

    fun parseMonthKey(key: String): YearMonth? =
        runCatching { YearMonth.parse(key) }.getOrNull()

    /** Все внесённые показания счётчика, отсортированные по возрастанию месяца. */
    fun sortedReadings(meter: Meter): List<ReadingPoint> =
        meter.readings.mapNotNull { (key, value) ->
            parseMonthKey(key)?.let { ReadingPoint(it, value) }
        }.sortedBy { it.month }

    /** Показание за конкретный месяц или null, если оно не внесено. */
    fun readingFor(meter: Meter, month: YearMonth): Double? =
        meter.readings[monthKey(month)]

    /**
     * Показание, от которого считается расход в указанном месяце:
     * ближайшее более раннее внесённое показание или начальное показание счётчика.
     */
    fun previousReading(meter: Meter, month: YearMonth): Double =
        sortedReadings(meter).lastOrNull { it.month < month }?.value ?: meter.initialReading

    /** Ближайшее более позднее внесённое показание (для проверки монотонности). */
    fun nextReading(meter: Meter, month: YearMonth): Double? =
        sortedReadings(meter).firstOrNull { it.month > month }?.value

    /** Расход за месяц: показание месяца минус предыдущее показание. */
    fun consumptionFor(meter: Meter, month: YearMonth): Double? {
        val reading = readingFor(meter, month) ?: return null
        return (reading - previousReading(meter, month)).coerceAtLeast(0.0)
    }

    /** Стоимость за месяц: расход, умноженный на тариф. */
    fun costFor(meter: Meter, month: YearMonth): Double? =
        consumptionFor(meter, month)?.times(meter.tariff)

    fun latestReading(meter: Meter): ReadingPoint? = sortedReadings(meter).lastOrNull()

    /** Последнее известное значение: последнее показание или начальное. */
    fun latestValue(meter: Meter): Double =
        latestReading(meter)?.value ?: meter.initialReading

    /**
     * Проверяет, что новое показание не меньше предыдущего и не больше следующего
     * (если показания за более поздние месяцы уже внесены).
     *
     * @return текст ошибки или null, если значение корректно.
     */
    fun validateReading(meter: Meter, month: YearMonth, value: Double): String? {
        if (!value.isFinite()) return "Введите корректное число"

        val previous = previousReading(meter, month)
        if (value < previous - EPSILON) {
            return "Показание не может быть меньше предыдущего: " +
                Formatters.formatReading(previous, meter.unit)
        }

        val next = nextReading(meter, month)
        if (next != null && value > next + EPSILON) {
            return "Показание не может быть больше следующего: " +
                Formatters.formatReading(next, meter.unit)
        }

        return null
    }

    /** Сводка по всем счётчикам за месяц. */
    fun summary(meters: List<Meter>, month: YearMonth): MonthSummary {
        var totalCost = 0.0
        var enteredCount = 0
        meters.forEach { meter ->
            val cost = costFor(meter, month)
            if (cost != null) {
                totalCost += cost
                enteredCount++
            }
        }
        return MonthSummary(
            totalCost = totalCost,
            enteredCount = enteredCount,
            totalCount = meters.size,
        )
    }

    /** Все внесённые показания по всем счётчикам, сначала свежие месяцы. */
    fun allHistory(meters: List<Meter>): List<HistoryRecord> {
        val records = mutableListOf<HistoryRecord>()
        meters.forEach { meter ->
            var previous = meter.initialReading
            sortedReadings(meter).forEach { point ->
                val consumption = (point.value - previous).coerceAtLeast(0.0)
                previous = point.value
                records += HistoryRecord(
                    month = point.month,
                    meterId = meter.id,
                    meterName = meter.name,
                    type = meter.type,
                    unit = meter.unit,
                    reading = point.value,
                    consumption = consumption,
                    cost = consumption * meter.tariff,
                )
            }
        }
        return records.sortedWith(
            compareByDescending<HistoryRecord> { it.month }
                .thenBy { it.meterName.lowercase() },
        )
    }

    /** История, сгруппированная по месяцам (от нового к старому). */
    fun historyByMonth(meters: List<Meter>): List<MonthHistory> =
        allHistory(meters)
            .groupBy { it.month }
            .map { (month, records) ->
                MonthHistory(
                    month = month,
                    records = records.sortedBy { it.meterName.lowercase() },
                    totalCost = records.sumOf { it.cost },
                )
            }
            .sortedByDescending { it.month }
}
