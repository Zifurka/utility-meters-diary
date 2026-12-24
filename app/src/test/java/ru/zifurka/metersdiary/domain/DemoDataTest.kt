package ru.zifurka.metersdiary.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.zifurka.metersdiary.data.local.model.ReadingWithMeter
import ru.zifurka.metersdiary.data.model.MeterCategory
import ru.zifurka.metersdiary.data.model.WaterSubtype
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

class DemoDataTest {

    private val today: LocalDate = LocalDate.of(2026, 12, 24)
    private val strings = DemoStrings(
        coldWaterName = "Холодная вода",
        hotWaterName = "Горячая вода",
        electricityName = "Электроэнергия",
        cubicMeter = "м³",
        kilowattHour = "кВт·ч",
        bathroom = "Ванная комната",
        kitchen = "Кухня",
        hallway = "Прихожая",
    )

    private fun seed() = DemoData.create(today = today, strings = strings)

    @Test
    fun demoDataHasThreeMetersOfDifferentTypes() {
        val data = seed()

        assertEquals(3, data.meters.size)
        assertEquals(3, data.meters.map { it.id }.toSet().size)
        assertEquals(
            listOf(MeterCategory.WATER, MeterCategory.WATER, MeterCategory.ELECTRICITY),
            data.meters.map { it.category },
        )
        assertEquals(WaterSubtype.COLD, data.meters[0].subtype)
        assertEquals(WaterSubtype.HOT, data.meters[1].subtype)
        assertEquals(null, data.meters[2].subtype)
        assertTrue(data.meters.all { it.initialReading >= 0.0 })
        assertTrue(data.meters.all { it.serialNumber.isNotBlank() })
        assertTrue(data.meters.all { it.installationDate != null && it.verificationDate != null })

        assertEquals(4, data.tariffs.size)
        assertTrue(data.tariffs.any { it.category == MeterCategory.ELECTRICITY && it.rate == 6.43 })
        assertTrue(data.tariffs.any { it.subtype == WaterSubtype.COLD && it.rate == 57.20 })
    }

    @Test
    fun demoReadingsCoverFiveMonthsAndStoreConsumption() {
        val data = seed()
        assertEquals(14, data.readings.size)
        assertEquals(5, data.readings.count { it.meterId == "demo-cold-water" })
        assertEquals(4, data.readings.count { it.meterId == "demo-hot-water" })
        assertEquals(5, data.readings.count { it.meterId == "demo-electricity" })
        assertTrue(data.readings.all { !it.date.isAfter(today) })

        val coldReadings = data.readings.filter { it.meterId == "demo-cold-water" }.sortedBy { it.date }
        assertEquals(
            listOf(6.6, 5.6, 8.7, 6.2, 7.6),
            coldReadings.map { (it.consumption * 10.0).roundToInt() / 10.0 },
        )
        val hotCurrentMonth = data.readings.filter {
            it.meterId == "demo-hot-water" && YearMonth.from(it.date) == YearMonth.of(2026, 12)
        }
        assertTrue(hotCurrentMonth.isEmpty())
    }

    @Test
    fun currentMonthHasTwoEnteredReadingsAndOneWaiting() {
        val data = seed()
        val month = YearMonth.of(2026, 12)
        val summary = MeterCalculator.summary(data.meters, data.readings, data.tariffs, month)

        assertEquals(2, summary.enteredCount)
        assertEquals(3, summary.totalCount)
        assertFalse(summary.allEntered)
        // Холодная вода: 7,6 × 57,20 = 434,72 ₽; электроэнергия: 329 × 6,43 = 2 115,47 ₽.
        assertEquals(2550.19, summary.totalCost, 1e-6)

        val hotWater = data.meters.first { it.subtype == WaterSubtype.HOT }
        val firstHotDate = data.readings.filter { it.meterId == hotWater.id }.minOf { it.date }
        // До первого показания расход считается от начального значения счётчика.
        assertEquals(
            hotWater.initialReading,
            MeterCalculator.previousValueBefore(hotWater, data.readings, firstHotDate),
            1e-9,
        )
        val november = YearMonth.of(2026, 11)
        assertEquals(2.7, MeterCalculator.readingInMonth(hotWater.id, data.readings, november)!!.consumption, 1e-9)
        val hotInfo = MeterCalculator.monthInfo(hotWater, data.readings, data.tariffs, november)
        assertNotNull(hotInfo.cost)
        assertEquals(2.7 * 211.50, hotInfo.cost!!, 1e-6)
    }

    @Test
    fun demoHistoryContainsFiveMonthsNewestFirst() {
        val data = seed()
        val meterById = data.meters.associateBy { it.id }
        val withMeters = data.readings.map { ReadingWithMeter(it, meterById.getValue(it.meterId)) }
        val history = MeterCalculator.historyByMonth(withMeters, data.tariffs)

        assertEquals(5, history.size)
        assertEquals(YearMonth.of(2026, 12), history.first().month)
        assertEquals(YearMonth.of(2026, 8), history.last().month)
        assertEquals(2, history.first().records.size)
        assertEquals(14, history.sumOf { it.records.size })
        assertEquals(2550.19, history.first().totalCost, 1e-6)
    }
}
