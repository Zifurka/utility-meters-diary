package ru.zifurka.metersdiary.domain

import ru.zifurka.metersdiary.data.Meter
import ru.zifurka.metersdiary.data.MeterType
import java.time.YearMonth

/**
 * Правдоподобный набор данных для быстрого знакомства с приложением.
 * Даты считаются относительно текущего месяца, поэтому демо всегда выглядит актуально.
 */
object DemoData {

    fun meters(today: YearMonth = YearMonth.now()): List<Meter> {
        fun key(monthsAgo: Int): String = today.minusMonths(monthsAgo.toLong()).toString()

        return listOf(
            Meter(
                id = "demo-cold-water",
                name = "Холодная вода",
                type = MeterType.COLD_WATER,
                unit = "м³",
                tariff = 57.20,
                initialReading = 118.0,
                serialNumber = "СВ-004821",
                readings = mapOf(
                    key(4) to 124.6,
                    key(3) to 130.2,
                    key(2) to 138.9,
                    key(1) to 145.1,
                    key(0) to 152.7,
                ),
            ),
            Meter(
                id = "demo-hot-water",
                name = "Горячая вода",
                type = MeterType.HOT_WATER,
                unit = "м³",
                tariff = 211.50,
                initialReading = 79.5,
                serialNumber = "ГВ-013704",
                readings = mapOf(
                    key(4) to 81.3,
                    key(3) to 84.0,
                    key(2) to 86.2,
                    key(1) to 88.9,
                ),
            ),
            Meter(
                id = "demo-electricity",
                name = "Электроэнергия",
                type = MeterType.ELECTRICITY,
                unit = "кВт·ч",
                tariff = 6.43,
                initialReading = 13840.0,
                serialNumber = "ЭЛ-772195",
                readings = mapOf(
                    key(4) to 14012.0,
                    key(3) to 14255.0,
                    key(2) to 14610.0,
                    key(1) to 14875.0,
                    key(0) to 15204.0,
                ),
            ),
        )
    }
}
