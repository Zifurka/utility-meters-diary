package ru.zifurka.metersdiary.domain

import ru.zifurka.metersdiary.data.local.entity.Meter
import ru.zifurka.metersdiary.data.local.entity.Reading
import ru.zifurka.metersdiary.data.local.entity.Tariff
import ru.zifurka.metersdiary.data.model.MeterCategory
import ru.zifurka.metersdiary.data.model.WaterSubtype
import java.time.LocalDate

/** Локализованные подписи, которые нужны генератору демонстрационных данных. */
data class DemoStrings(
    val coldWaterName: String,
    val hotWaterName: String,
    val electricityName: String,
    val cubicMeter: String,
    val kilowattHour: String,
    val bathroom: String,
    val kitchen: String,
    val hallway: String,
)

data class DemoSeed(
    val meters: List<Meter>,
    val readings: List<Reading>,
    val tariffs: List<Tariff>,
)

/**
 * Правдоподобный демонстрационный набор: три счётчика, история за пять месяцев
 * и действующие тарифы. Даты считаются относительно [today].
 */
object DemoData {

    fun create(
        today: LocalDate = LocalDate.now(),
        strings: DemoStrings,
    ): DemoSeed {
        fun dateFor(monthsAgo: Int): LocalDate {
            val month = today.minusMonths(monthsAgo.toLong())
            val day = if (monthsAgo == 0) {
                minOf(today.dayOfMonth, 25, month.lengthOfMonth())
            } else {
                25
            }
            return month.withDayOfMonth(day)
        }

        val installed = today.minusYears(3).minusMonths(2)
        val verified = today.plusYears(2)

        val coldWater = Meter(
            id = "demo-cold-water",
            name = strings.coldWaterName,
            category = MeterCategory.WATER,
            subtype = WaterSubtype.COLD,
            serialNumber = "СВ-004821",
            unit = strings.cubicMeter,
            initialReading = 118.0,
            installationDate = installed,
            verificationDate = verified,
            location = strings.bathroom,
        )
        val hotWater = Meter(
            id = "demo-hot-water",
            name = strings.hotWaterName,
            category = MeterCategory.WATER,
            subtype = WaterSubtype.HOT,
            serialNumber = "ГВ-013704",
            unit = strings.cubicMeter,
            initialReading = 79.5,
            installationDate = installed,
            verificationDate = verified,
            location = strings.bathroom,
        )
        val electricity = Meter(
            id = "demo-electricity",
            name = strings.electricityName,
            category = MeterCategory.ELECTRICITY,
            serialNumber = "ЭЛ-772195",
            unit = strings.kilowattHour,
            initialReading = 13840.0,
            installationDate = installed,
            verificationDate = verified,
            location = strings.hallway,
        )

        val readings = mutableListOf<Reading>()

        fun addSeries(
            meterId: String,
            initial: Double,
            values: List<Pair<Int, Double>>,
        ) {
            var previous = initial
            values.forEach { (monthsAgo, value) ->
                val consumption = (value - previous).coerceAtLeast(0.0)
                previous = value
                readings += Reading(
                    meterId = meterId,
                    date = dateFor(monthsAgo),
                    value = value,
                    consumption = consumption,
                    confirmed = true,
                )
            }
        }

        addSeries(
            meterId = coldWater.id,
            initial = coldWater.initialReading,
            values = listOf(4 to 124.6, 3 to 130.2, 2 to 138.9, 1 to 145.1, 0 to 152.7),
        )
        addSeries(
            meterId = hotWater.id,
            initial = hotWater.initialReading,
            values = listOf(4 to 81.3, 3 to 84.0, 2 to 86.2, 1 to 88.9),
        )
        addSeries(
            meterId = electricity.id,
            initial = electricity.initialReading,
            values = listOf(4 to 14012.0, 3 to 14255.0, 2 to 14610.0, 1 to 14875.0, 0 to 15204.0),
        )

        val tariffStart = LocalDate.of(today.year - 1, 1, 1)
        val tariffs = listOf(
            Tariff(
                category = MeterCategory.WATER,
                subtype = WaterSubtype.COLD,
                rate = 57.20,
                startDate = tariffStart,
            ),
            Tariff(
                category = MeterCategory.WATER,
                subtype = WaterSubtype.HOT,
                rate = 211.50,
                startDate = tariffStart,
            ),
            Tariff(
                category = MeterCategory.ELECTRICITY,
                rate = 6.43,
                startDate = tariffStart,
            ),
            Tariff(
                category = MeterCategory.GAS,
                rate = 7.85,
                startDate = tariffStart,
            ),
        )

        return DemoSeed(
            meters = listOf(coldWater, hotWater, electricity),
            readings = readings,
            tariffs = tariffs,
        )
    }
}
