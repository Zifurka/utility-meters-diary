package ru.zifurka.metersdiary.domain

import ru.zifurka.metersdiary.data.local.entity.Reading
import java.time.LocalDate

/** Точка графика: дата и значение показания. */
data class ChartPoint(
    val date: LocalDate,
    val value: Double,
)

/** Нормализованная точка для отрисовки на Canvas: x и y в диапазоне 0..1. */
data class NormalizedChartPoint(
    val x: Float,
    val y: Float,
    val date: LocalDate,
    val value: Double,
)

/** Диапазон значений по вертикальной оси с небольшим отступом. */
data class ChartValueRange(
    val low: Double,
    val high: Double,
) {
    val middle: Double get() = (low + high) / 2.0
}

/**
 * Чистые вычисления для анимированного графика показаний:
 * выборка точек по счётчику, диапазон оси значений и нормализация координат.
 */
object ReadingChart {

    private const val EPSILON = 1e-9
    private const val PADDING_FRACTION = 0.08

    /** Показания выбранного счётчика по возрастанию даты. */
    fun pointsFor(meterId: String, readings: List<Reading>): List<ChartPoint> =
        readings.filter { it.meterId == meterId }
            .sortedWith(compareBy<Reading> { it.date }.thenBy { it.id })
            .map { ChartPoint(it.date, it.value) }

    /**
     * Диапазон значений для оси Y. Для плоского графика (все значения равны)
     * добавляется небольшой запас, чтобы линия не прижималась к краю.
     */
    fun valueRange(points: List<ChartPoint>): ChartValueRange? {
        if (points.isEmpty()) return null
        val minValue = points.minOf { it.value }
        val maxValue = points.maxOf { it.value }
        val span = maxValue - minValue
        val padding = if (span < EPSILON) {
            if (kotlin.math.abs(maxValue) < EPSILON) 1.0 else kotlin.math.abs(maxValue) * PADDING_FRACTION
        } else {
            span * PADDING_FRACTION
        }
        return ChartValueRange(low = minValue - padding, high = maxValue + padding)
    }

    /**
     * Нормализует точки в квадрат 0..1: X — по датам (с сохранением интервалов),
     * Y — по значениям с учётом диапазона. Одна точка располагается по центру.
     */
    fun normalize(points: List<ChartPoint>): List<NormalizedChartPoint> {
        if (points.isEmpty()) return emptyList()
        val range = valueRange(points) ?: return emptyList()
        val valueSpan = (range.high - range.low).takeIf { it > EPSILON } ?: 1.0

        val minDay = points.first().date.toEpochDay()
        val maxDay = points.last().date.toEpochDay()
        val daySpan = (maxDay - minDay).coerceAtLeast(1L)

        return points.map { point ->
            val x = if (points.size == 1) {
                0.5f
            } else {
                ((point.date.toEpochDay() - minDay).toDouble() / daySpan)
                    .toFloat()
                    .coerceIn(0f, 1f)
            }
            val y = ((point.value - range.low) / valueSpan).toFloat().coerceIn(0f, 1f)
            NormalizedChartPoint(
                x = x,
                y = y,
                date = point.date,
                value = point.value,
            )
        }
    }
}
