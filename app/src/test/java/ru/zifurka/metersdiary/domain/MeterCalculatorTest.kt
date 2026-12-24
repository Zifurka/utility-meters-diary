package ru.zifurka.metersdiary.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.zifurka.metersdiary.data.Meter
import ru.zifurka.metersdiary.data.MeterType
import ru.zifurka.metersdiary.util.Formatters
import java.time.YearMonth

class MeterCalculatorTest {

    private fun meter(
        initial: Double = 100.0,
        tariff: Double = 50.0,
        readings: Map<String, Double> = emptyMap(),
        id: String = "m1",
        name: String = "Холодная вода",
    ) = Meter(
        id = id,
        name = name,
        type = MeterType.COLD_WATER,
        unit = "м³",
        tariff = tariff,
        initialReading = initial,
        readings = readings,
    )

    private fun month(year: Int, value: Int): YearMonth = YearMonth.of(year, value)

    @Test
    fun firstReadingUsesInitialReadingAsBaseline() {
        val water = meter(initial = 100.0, readings = mapOf("2026-01" to 112.5))

        val january = month(2026, 1)

        assertEquals(112.5, MeterCalculator.readingFor(water, january)!!, 1e-9)
        assertEquals(12.5, MeterCalculator.consumptionFor(water, january)!!, 1e-9)
        assertEquals(625.0, MeterCalculator.costFor(water, january)!!, 1e-9)
    }

    @Test
    fun consumptionUsesNearestEarlierReading() {
        val water = meter(
            initial = 100.0,
            readings = mapOf(
                "2026-01" to 110.0,
                "2026-03" to 130.0,
                "2026-04" to 135.0,
            ),
        )

        assertEquals(110.0, MeterCalculator.previousReading(water, month(2026, 2))!!, 1e-9)
        assertEquals(130.0, MeterCalculator.previousReading(water, month(2026, 4))!!, 1e-9)
        assertEquals(5.0, MeterCalculator.consumptionFor(water, month(2026, 4))!!, 1e-9)
        assertEquals(250.0, MeterCalculator.costFor(water, month(2026, 4))!!, 1e-9)

        // За февраль показание не внесено — расход и стоимость не определены.
        assertNull(MeterCalculator.readingFor(water, month(2026, 2)))
        assertNull(MeterCalculator.consumptionFor(water, month(2026, 2)))
        assertNull(MeterCalculator.costFor(water, month(2026, 2)))
    }

    @Test
    fun latestReadingFallsBackToInitialValue() {
        val empty = meter(initial = 42.0)
        assertNull(MeterCalculator.latestReading(empty))
        assertEquals(42.0, MeterCalculator.latestValue(empty), 1e-9)

        val filled = meter(
            initial = 42.0,
            readings = mapOf("2026-01" to 50.0, "2026-03" to 61.5, "2026-02" to 55.0),
        )
        assertEquals(month(2026, 3), MeterCalculator.latestReading(filled)!!.month)
        assertEquals(61.5, MeterCalculator.latestValue(filled), 1e-9)
    }

    @Test
    fun outOfOrderAndInvalidKeysAreHandled() {
        val water = meter(
            initial = 100.0,
            readings = mapOf(
                "2026-03" to 130.0,
                "not-a-month" to 999.0,
                "2026-01" to 110.0,
                "2026-02" to 125.0,
            ),
        )

        val sorted = MeterCalculator.sortedReadings(water)
        assertEquals(listOf("2026-01", "2026-02", "2026-03"), sorted.map { it.month.toString() })
        assertEquals(15.0, MeterCalculator.consumptionFor(water, month(2026, 2))!!, 1e-9)
        assertEquals(5.0, MeterCalculator.consumptionFor(water, month(2026, 3))!!, 1e-9)
    }

    @Test
    fun validationRejectsReadingBelowPrevious() {
        val water = meter(
            initial = 100.0,
            readings = mapOf("2026-01" to 120.0, "2026-03" to 140.0),
        )

        val error = MeterCalculator.validateReading(water, month(2026, 2), 119.9)
        assertNotNull(error)
        assertTrue(error!!.contains("меньше предыдущего"))

        val initialError = MeterCalculator.validateReading(water, month(2025, 12), 99.0)
        assertNotNull(initialError)
        assertTrue(initialError!!.contains("меньше предыдущего"))
    }

    @Test
    fun validationRejectsReadingAboveNext() {
        val water = meter(
            initial = 100.0,
            readings = mapOf("2026-01" to 120.0, "2026-03" to 140.0),
        )

        val error = MeterCalculator.validateReading(water, month(2026, 2), 140.1)
        assertNotNull(error)
        assertTrue(error!!.contains("больше следующего"))

        val januaryError = MeterCalculator.validateReading(water, month(2026, 1), 141.0)
        assertNotNull(januaryError)
        assertTrue(januaryError!!.contains("больше следующего"))
    }

    @Test
    fun validationAcceptsValuesBetweenNeighbours() {
        val water = meter(
            initial = 100.0,
            readings = mapOf("2026-01" to 120.0, "2026-03" to 140.0),
        )

        assertNull(MeterCalculator.validateReading(water, month(2026, 2), 120.0))
        assertNull(MeterCalculator.validateReading(water, month(2026, 2), 130.0))
        assertNull(MeterCalculator.validateReading(water, month(2026, 2), 140.0))
        // Перезапись существующего показания тем же значением допустима.
        assertNull(MeterCalculator.validateReading(water, month(2026, 1), 120.0))
        assertNull(MeterCalculator.validateReading(water, month(2026, 4), 140.0))
    }

    @Test
    fun validationRejectsNonFiniteValues() {
        val water = meter()
        assertEquals(
            "Введите корректное число",
            MeterCalculator.validateReading(water, month(2026, 1), Double.NaN),
        )
        assertEquals(
            "Введите корректное число",
            MeterCalculator.validateReading(water, month(2026, 1), Double.POSITIVE_INFINITY),
        )
    }

    @Test
    fun summaryCountsOnlyMetersWithReadingForMonth() {
        val january = month(2026, 1)
        val cold = meter(
            id = "cold",
            name = "Холодная вода",
            initial = 100.0,
            tariff = 50.0,
            readings = mapOf("2026-01" to 110.0),
        )
        val hot = meter(
            id = "hot",
            name = "Горячая вода",
            initial = 50.0,
            tariff = 200.0,
            readings = mapOf("2025-12" to 55.0),
        )

        val partial = MeterCalculator.summary(listOf(cold, hot), january)
        assertEquals(1, partial.enteredCount)
        assertEquals(2, partial.totalCount)
        assertEquals(500.0, partial.totalCost, 1e-9)
        assertEquals(0.5f, partial.progress, 1e-6f)
        assertFalse(partial.allEntered)

        val full = MeterCalculator.summary(
            listOf(cold, hot.copy(readings = hot.readings + ("2026-01" to 60.0))),
            january,
        )
        assertEquals(2, full.enteredCount)
        assertEquals(1500.0, full.totalCost, 1e-9)
        assertEquals(1f, full.progress, 1e-6f)
        assertTrue(full.allEntered)
    }

    @Test
    fun summaryOfEmptyListIsZero() {
        val summary = MeterCalculator.summary(emptyList(), month(2026, 1))
        assertEquals(0, summary.enteredCount)
        assertEquals(0, summary.totalCount)
        assertEquals(0.0, summary.totalCost, 1e-9)
        assertFalse(summary.allEntered)
    }

    @Test
    fun historyGroupsRecordsByMonthFromNewToOld() {
        val february = month(2026, 2)
        val january = month(2026, 1)
        val cold = meter(
            id = "cold",
            name = "Холодная вода",
            initial = 100.0,
            tariff = 10.0,
            readings = mapOf("2026-01" to 110.0, "2026-02" to 125.0),
        )
        val electricity = Meter(
            id = "power",
            name = "Электроэнергия",
            type = MeterType.ELECTRICITY,
            unit = "кВт·ч",
            tariff = 100.0,
            initialReading = 5.0,
            readings = mapOf("2026-02" to 7.0),
        )

        val groups = MeterCalculator.historyByMonth(listOf(cold, electricity))
        assertEquals(listOf(february, january), groups.map { it.month })

        val februaryGroup = groups.first()
        assertEquals(2, februaryGroup.records.size)
        assertEquals(listOf("Холодная вода", "Электроэнергия"), februaryGroup.records.map { it.meterName })
        assertEquals(350.0, februaryGroup.totalCost, 1e-9)
        assertEquals(15.0, februaryGroup.records.first().consumption, 1e-9)
        assertEquals(2.0, februaryGroup.records.last().consumption, 1e-9)

        val januaryGroup = groups.last()
        assertEquals(1, januaryGroup.records.size)
        assertEquals(100.0, januaryGroup.totalCost, 1e-9)
        assertEquals(3, MeterCalculator.allHistory(listOf(cold, electricity)).size)
    }

    @Test
    fun removingIntermediateReadingRecalculatesLaterMonths() {
        val water = meter(
            initial = 100.0,
            tariff = 10.0,
            readings = mapOf("2026-01" to 110.0, "2026-02" to 125.0, "2026-03" to 140.0),
        )

        val withoutFebruary = water.copy(readings = water.readings - "2026-02")

        assertEquals(30.0, MeterCalculator.consumptionFor(withoutFebruary, month(2026, 3))!!, 1e-9)
        assertEquals(300.0, MeterCalculator.costFor(withoutFebruary, month(2026, 3))!!, 1e-9)
        assertNull(MeterCalculator.consumptionFor(withoutFebruary, month(2026, 2)))
    }

    @Test
    fun readingIsClampedToZeroIfDataWasBroken() {
        val broken = meter(initial = 100.0, readings = mapOf("2026-01" to 90.0))
        assertEquals(0.0, MeterCalculator.consumptionFor(broken, month(2026, 1))!!, 1e-9)
    }

    @Test
    fun formattersParseBothCommaAndDot() {
        assertEquals(1234.5, Formatters.parseInput(" 1 234,5 ")!!, 1e-9)
        assertEquals(1234.5, Formatters.parseInput("1234.5")!!, 1e-9)
        assertEquals((-3.25), Formatters.parseInput("-3,25")!!, 1e-9)
        assertNull(Formatters.parseInput(""))
        assertNull(Formatters.parseInput("abc"))
        assertNull(Formatters.parseInput("1,2,3"))
        assertEquals("12,5", Formatters.formatInput(12.5))
        assertEquals("15204", Formatters.formatInput(15204.0))
    }

    @Test
    fun russianPluralForms() {
        assertEquals("счётчик", Formatters.pluralRu(1, "счётчик", "счётчика", "счётчиков"))
        assertEquals("счётчика", Formatters.pluralRu(2, "счётчик", "счётчика", "счётчиков"))
        assertEquals("счётчиков", Formatters.pluralRu(5, "счётчик", "счётчика", "счётчиков"))
        assertEquals("счётчиков", Formatters.pluralRu(11, "счётчик", "счётчика", "счётчиков"))
        assertEquals("счётчиков", Formatters.pluralRu(12, "счётчик", "счётчика", "счётчиков"))
        assertEquals("счётчиков", Formatters.pluralRu(14, "счётчик", "счётчика", "счётчиков"))
        assertEquals("счётчик", Formatters.pluralRu(21, "счётчик", "счётчика", "счётчиков"))
        assertEquals("счётчика", Formatters.pluralRu(22, "счётчик", "счётчика", "счётчиков"))
    }
}
