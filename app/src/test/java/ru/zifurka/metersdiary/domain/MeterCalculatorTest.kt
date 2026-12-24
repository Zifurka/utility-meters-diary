package ru.zifurka.metersdiary.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.zifurka.metersdiary.data.local.entity.Meter
import ru.zifurka.metersdiary.data.local.entity.Reading
import ru.zifurka.metersdiary.data.local.entity.Tariff
import ru.zifurka.metersdiary.data.local.model.ReadingWithMeter
import ru.zifurka.metersdiary.data.model.MeterCategory
import ru.zifurka.metersdiary.data.model.WaterSubtype
import ru.zifurka.metersdiary.util.Formatters
import java.time.LocalDate
import java.time.YearMonth

class MeterCalculatorTest {

    private fun meter(
        id: String = "m1",
        name: String = "Холодная вода",
        category: MeterCategory = MeterCategory.WATER,
        subtype: WaterSubtype? = WaterSubtype.COLD,
        initial: Double = 100.0,
        unit: String = "м³",
    ) = Meter(
        id = id,
        name = name,
        category = category,
        subtype = subtype,
        unit = unit,
        initialReading = initial,
    )

    private fun reading(
        id: Long = 0,
        meterId: String = "m1",
        date: LocalDate,
        value: Double,
        consumption: Double = 0.0,
        confirmed: Boolean = true,
    ) = Reading(
        id = id,
        meterId = meterId,
        date = date,
        value = value,
        consumption = consumption,
        confirmed = confirmed,
    )

    private fun tariff(
        id: Long = 0,
        category: MeterCategory = MeterCategory.WATER,
        subtype: WaterSubtype? = null,
        rate: Double,
        start: LocalDate = LocalDate.of(2026, 1, 1),
        end: LocalDate? = null,
    ) = Tariff(
        id = id,
        category = category,
        subtype = subtype,
        rate = rate,
        startDate = start,
        endDate = end,
    )

    private fun date(year: Int, month: Int, day: Int): LocalDate = LocalDate.of(year, month, day)

    private fun month(year: Int, month: Int): YearMonth = YearMonth.of(year, month)

    @Test
    fun recalculateConsumptionsUsesInitialValueAndChronologicalOrder() {
        val coldWater = meter(initial = 100.0)
        val unordered = listOf(
            reading(id = 3, date = date(2026, 3, 10), value = 130.0),
            reading(id = 1, date = date(2026, 1, 10), value = 110.0),
            reading(id = 2, date = date(2026, 2, 10), value = 125.0),
        )

        val recalculated = MeterCalculator.recalculateConsumptions(coldWater, unordered)

        assertEquals(listOf(1L, 2L, 3L), recalculated.map { it.id })
        assertEquals(listOf(10.0, 15.0, 5.0), recalculated.map { it.consumption })
        assertEquals(coldWater.initialReading, 100.0, 1e-9)
    }

    @Test
    fun recalculateConsumptionsClampsBrokenDataToZero() {
        val coldWater = meter(initial = 100.0)
        val recalculated = MeterCalculator.recalculateConsumptions(
            coldWater,
            listOf(reading(id = 1, date = date(2026, 1, 10), value = 90.0)),
        )
        assertEquals(0.0, recalculated.single().consumption, 1e-9)
    }

    @Test
    fun readingInMonthReturnsLatestReadingOfThatMonth() {
        val readings = listOf(
            reading(id = 1, date = date(2026, 1, 5), value = 110.0, consumption = 10.0),
            reading(id = 2, date = date(2026, 1, 25), value = 118.0, consumption = 8.0),
            reading(id = 3, date = date(2026, 2, 25), value = 125.0, consumption = 7.0),
        )

        val january = MeterCalculator.readingInMonth("m1", readings, month(2026, 1))
        assertNotNull(january)
        assertEquals(2L, january!!.id)
        assertEquals(118.0, january.value, 1e-9)
        assertNull(MeterCalculator.readingInMonth("m1", readings, month(2026, 3)))
        assertNull(MeterCalculator.readingInMonth("other", readings, month(2026, 1)))

        assertEquals(
            listOf(month(2026, 2), month(2026, 1)),
            MeterCalculator.monthsWithReadings("m1", readings),
        )
    }

    @Test
    fun latestReadingFallsBackToInitialValue() {
        val coldWater = meter(initial = 42.0)
        assertNull(MeterCalculator.latestReading(coldWater.id, emptyList()))
        assertEquals(42.0, MeterCalculator.latestValue(coldWater, emptyList()), 1e-9)

        val readings = listOf(
            reading(id = 1, date = date(2026, 1, 10), value = 50.0),
            reading(id = 2, date = date(2026, 3, 10), value = 61.5),
            reading(id = 3, date = date(2026, 2, 10), value = 55.0),
        )
        assertEquals(date(2026, 3, 10), MeterCalculator.latestReading("m1", readings)!!.date)
        assertEquals(61.5, MeterCalculator.latestValue(coldWater, readings), 1e-9)
    }

    @Test
    fun tariffForMatchesCategorySubtypeAndValidityDates() {
        val tariffs = listOf(
            tariff(id = 1, category = MeterCategory.WATER, subtype = null, rate = 40.0),
            tariff(id = 2, category = MeterCategory.WATER, subtype = WaterSubtype.COLD, rate = 50.0, end = date(2026, 2, 28)),
            tariff(id = 3, category = MeterCategory.WATER, subtype = WaterSubtype.HOT, rate = 200.0),
            tariff(id = 4, category = MeterCategory.ELECTRICITY, subtype = null, rate = 6.43),
            tariff(id = 5, category = MeterCategory.WATER, subtype = WaterSubtype.COLD, rate = 60.0, start = date(2026, 4, 1)),
        )

        assertEquals(50.0, MeterCalculator.tariffFor(tariffs, MeterCategory.WATER, WaterSubtype.COLD, date(2026, 1, 15))!!.rate, 1e-9)
        // Специальный тариф на холодную воду закончился — действует общий тариф на воду.
        assertEquals(40.0, MeterCalculator.tariffFor(tariffs, MeterCategory.WATER, WaterSubtype.COLD, date(2026, 3, 15))!!.rate, 1e-9)
        // С апреля действует новый тариф на холодную воду.
        assertEquals(60.0, MeterCalculator.tariffFor(tariffs, MeterCategory.WATER, WaterSubtype.COLD, date(2026, 4, 15))!!.rate, 1e-9)
        assertEquals(200.0, MeterCalculator.tariffFor(tariffs, MeterCategory.WATER, WaterSubtype.HOT, date(2026, 3, 15))!!.rate, 1e-9)
        assertEquals(6.43, MeterCalculator.tariffFor(tariffs, MeterCategory.ELECTRICITY, null, date(2026, 3, 15))!!.rate, 1e-9)
        assertNull(MeterCalculator.tariffFor(tariffs, MeterCategory.GAS, null, date(2026, 3, 15)))
    }

    @Test
    fun monthInfoAndSummaryUseTariffActiveOnReadingDate() {
        val coldWater = meter(id = "cold", initial = 100.0, subtype = WaterSubtype.COLD)
        val hotWater = meter(id = "hot", name = "Горячая вода", initial = 50.0, subtype = WaterSubtype.HOT)
        val readings = listOf(
            reading(id = 1, meterId = "cold", date = date(2026, 1, 15), value = 110.0, consumption = 10.0),
            reading(id = 2, meterId = "cold", date = date(2026, 4, 15), value = 130.0, consumption = 20.0),
        )
        val tariffs = listOf(
            tariff(category = MeterCategory.WATER, subtype = WaterSubtype.COLD, rate = 50.0, start = date(2026, 1, 1), end = date(2026, 3, 31)),
            tariff(category = MeterCategory.WATER, subtype = WaterSubtype.COLD, rate = 70.0, start = date(2026, 4, 1)),
            tariff(category = MeterCategory.WATER, subtype = WaterSubtype.HOT, rate = 200.0),
        )

        val january = MeterCalculator.monthInfo(coldWater, readings, tariffs, month(2026, 1))
        assertEquals(10.0, january.reading!!.consumption, 1e-9)
        assertEquals(50.0, january.tariff!!.rate, 1e-9)
        assertEquals(500.0, january.cost!!, 1e-9)

        val april = MeterCalculator.monthInfo(coldWater, readings, tariffs, month(2026, 4))
        assertEquals(1400.0, april.cost!!, 1e-9)

        val summary = MeterCalculator.summary(listOf(coldWater, hotWater), readings, tariffs, month(2026, 1))
        assertEquals(1, summary.enteredCount)
        assertEquals(2, summary.totalCount)
        assertEquals(500.0, summary.totalCost, 1e-9)
        assertEquals(0.5f, summary.progress, 1e-6f)
        assertFalse(summary.allEntered)
        assertNull(MeterCalculator.monthInfo(hotWater, readings, tariffs, month(2026, 1)).reading)
    }

    @Test
    fun readingWithoutTariffIsCountedAsEnteredButHasNoCost() {
        val gas = meter(
            id = "gas",
            name = "Газ",
            category = MeterCategory.GAS,
            subtype = null,
            initial = 10.0,
            unit = "м³",
        )
        val readings = listOf(
            reading(id = 1, meterId = "gas", date = date(2026, 1, 15), value = 15.0, consumption = 5.0),
        )
        val summary = MeterCalculator.summary(listOf(gas), readings, emptyList(), month(2026, 1))
        assertEquals(1, summary.enteredCount)
        assertEquals(0.0, summary.totalCost, 1e-9)
        assertNull(MeterCalculator.costFor(readings.single(), gas, emptyList()))
        assertNull(MeterCalculator.monthInfo(gas, readings, emptyList(), month(2026, 1)).cost)
        assertTrue(MeterCalculator.summary(emptyList(), emptyList(), emptyList(), month(2026, 1)).progress == 0f)
    }

    @Test
    fun validateReadingRejectsBelowPreviousAndAboveNext() {
        val coldWater = meter(initial = 100.0)
        val readings = listOf(
            reading(id = 1, date = date(2026, 1, 10), value = 120.0, consumption = 20.0),
            reading(id = 2, date = date(2026, 3, 10), value = 140.0, consumption = 20.0),
        )

        val below = MeterCalculator.validateReading(coldWater, readings, date(2026, 2, 10), 119.9)
        assertTrue(below is MeterCalculator.ReadingValidationError.BelowPrevious)
        assertEquals(120.0, (below as MeterCalculator.ReadingValidationError.BelowPrevious).previous, 1e-9)

        val belowInitial = MeterCalculator.validateReading(coldWater, readings, date(2025, 12, 15), 99.0)
        assertEquals(100.0, (belowInitial as MeterCalculator.ReadingValidationError.BelowPrevious).previous, 1e-9)

        val above = MeterCalculator.validateReading(coldWater, readings, date(2026, 2, 10), 140.1)
        assertTrue(above is MeterCalculator.ReadingValidationError.AboveNext)
        assertEquals(140.0, (above as MeterCalculator.ReadingValidationError.AboveNext).next, 1e-9)

        val aboveNext = MeterCalculator.validateReading(coldWater, readings, date(2026, 1, 10), 141.0, excludeReadingId = 1)
        assertTrue(aboveNext is MeterCalculator.ReadingValidationError.AboveNext)

        assertNull(MeterCalculator.validateReading(coldWater, readings, date(2026, 2, 10), 120.0))
        assertNull(MeterCalculator.validateReading(coldWater, readings, date(2026, 2, 10), 130.0))
        assertNull(MeterCalculator.validateReading(coldWater, readings, date(2026, 2, 10), 140.0))
        assertNull(MeterCalculator.validateReading(coldWater, readings, date(2026, 4, 10), 140.0))
        // При редактировании существующее показание не сравнивается само с собой.
        assertNull(MeterCalculator.validateReading(coldWater, readings, date(2026, 1, 10), 120.0, excludeReadingId = 1))
    }

    @Test
    fun validateReadingRejectsDuplicateDateAndNonFiniteValues() {
        val coldWater = meter(initial = 100.0)
        val readings = listOf(
            reading(id = 1, date = date(2026, 1, 10), value = 120.0, consumption = 20.0),
        )

        assertEquals(
            MeterCalculator.ReadingValidationError.DuplicateDate,
            MeterCalculator.validateReading(coldWater, readings, date(2026, 1, 10), 125.0),
        )
        assertNull(
            MeterCalculator.validateReading(coldWater, readings, date(2026, 1, 10), 121.0, excludeReadingId = 1),
        )
        assertEquals(
            MeterCalculator.ReadingValidationError.NonFinite,
            MeterCalculator.validateReading(coldWater, readings, date(2026, 2, 10), Double.NaN),
        )
        assertEquals(
            MeterCalculator.ReadingValidationError.NonFinite,
            MeterCalculator.validateReading(coldWater, readings, date(2026, 2, 10), Double.POSITIVE_INFINITY),
        )
    }

    @Test
    fun consumptionPreviewUsesPreviousReadingAndExcludesEditableReading() {
        val coldWater = meter(initial = 100.0)
        val readings = listOf(
            reading(id = 1, date = date(2026, 1, 10), value = 120.0, consumption = 20.0),
            reading(id = 2, date = date(2026, 3, 10), value = 140.0, consumption = 20.0),
        )

        assertEquals(10.0, MeterCalculator.consumptionPreview(coldWater, readings, date(2026, 2, 10), 130.0), 1e-9)
        // Значение ниже предыдущего не даёт отрицательного расхода в предварительном расчёте.
        assertEquals(0.0, MeterCalculator.consumptionPreview(coldWater, readings, date(2026, 2, 10), 90.0), 1e-9)
        // Редактируем январское показание: предыдущим становится начальное показание 100.
        assertEquals(15.0, MeterCalculator.consumptionPreview(coldWater, readings, date(2026, 1, 10), 115.0, excludeReadingId = 1), 1e-9)
        assertEquals(120.0, MeterCalculator.previousValueBefore(coldWater, readings, date(2026, 3, 10), excludeReadingId = 2), 1e-9)
    }

    @Test
    fun historyByMonthGroupsReadingsAndCalculatesCosts() {
        val coldWater = meter(id = "cold", initial = 100.0, subtype = WaterSubtype.COLD)
        val electricity = Meter(
            id = "power",
            name = "Электроэнергия",
            category = MeterCategory.ELECTRICITY,
            subtype = null,
            unit = "кВт·ч",
            initialReading = 5.0,
        )
        val tariffs = listOf(
            tariff(category = MeterCategory.WATER, subtype = WaterSubtype.COLD, rate = 10.0),
            tariff(category = MeterCategory.ELECTRICITY, rate = 100.0),
        )
        val items = listOf(
            ReadingWithMeter(
                reading = reading(id = 1, meterId = "cold", date = date(2026, 1, 15), value = 110.0, consumption = 10.0),
                meter = coldWater,
            ),
            ReadingWithMeter(
                reading = reading(id = 2, meterId = "cold", date = date(2026, 2, 15), value = 125.0, consumption = 15.0),
                meter = coldWater,
            ),
            ReadingWithMeter(
                reading = reading(id = 3, meterId = "power", date = date(2026, 2, 15), value = 7.0, consumption = 2.0),
                meter = electricity,
            ),
        )

        val groups = MeterCalculator.historyByMonth(items, tariffs)
        assertEquals(listOf(month(2026, 2), month(2026, 1)), groups.map { it.month })
        assertEquals(2, groups.first().records.size)
        assertEquals(350.0, groups.first().totalCost, 1e-9)
        assertEquals(100.0, groups.last().totalCost, 1e-9)
        assertEquals(15.0, groups.first().records.first { it.meter.id == "cold" }.reading.consumption, 1e-9)
        assertNotNull(groups.first().records.first { it.meter.id == "cold" }.tariff)

        // Без тарифа стоимость не рассчитывается.
        val withoutTariffs = MeterCalculator.historyByMonth(items, emptyList())
        assertEquals(0.0, withoutTariffs.first().totalCost, 1e-9)
        assertTrue(withoutTariffs.flatMap { it.records }.all { it.cost == null && it.tariff == null })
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
        assertEquals("24.12.2026", Formatters.formatDate(LocalDate.of(2026, 12, 24)))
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
