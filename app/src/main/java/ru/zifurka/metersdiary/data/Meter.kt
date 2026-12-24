package ru.zifurka.metersdiary.data

/**
 * Коммунальный счётчик и его показания.
 *
 * @param readings показания по месяцам; ключ — месяц в формате ISO `yyyy-MM`
 * (например, `2026-12`), значение — показание счётчика на конец месяца.
 */
data class Meter(
    val id: String,
    val name: String,
    val type: MeterType,
    val unit: String,
    val tariff: Double,
    val initialReading: Double,
    val serialNumber: String = "",
    val readings: Map<String, Double> = emptyMap(),
)
