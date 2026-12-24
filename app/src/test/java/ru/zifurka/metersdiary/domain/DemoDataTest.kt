package ru.zifurka.metersdiary.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.zifurka.metersdiary.data.MeterType
import java.time.YearMonth

class DemoDataTest {

    private val today: YearMonth = YearMonth.of(2026, 12)

    @Test
    fun demoDataHasThreeDifferentMeters() {
        val meters = DemoData.meters(today)

        assertEquals(3, meters.size)
        assertEquals(3, meters.map { it.id }.toSet().size)
        assertEquals(
            listOf(MeterType.COLD_WATER, MeterType.HOT_WATER, MeterType.ELECTRICITY),
            meters.map { it.type },
        )
        assertTrue(meters.all { it.tariff > 0.0 })
        assertTrue(meters.all { it.initialReading >= 0.0 })
    }

    @Test
    fun currentMonthHasTwoEnteredReadingsAndOneWaiting() {
        val meters = DemoData.meters(today)
        val summary = MeterCalculator.summary(meters, today)

        assertEquals(2, summary.enteredCount)
        assertEquals(3, summary.totalCount)
        assertFalse(summary.allEntered)

        // Холодная вода: (152,7 − 145,1) × 57,20 = 434,72 ₽
        // Электроэнергия: (15 204 − 14 875) × 6,43 = 2 115,47 ₽
        assertEquals(2550.19, summary.totalCost, 1e-6)

        val hotWater = meters.first { it.type == MeterType.HOT_WATER }
        assertNull(MeterCalculator.readingFor(hotWater, today))
        assertNull(MeterCalculator.costFor(hotWater, today))
        assertNotNull(MeterCalculator.readingFor(hotWater, today.minusMonths(1)))
    }

    @Test
    fun demoDataShowsHowMonotonicHistoryIsCalculated() {
        val meters = DemoData.meters(today)
        val hotWater = meters.first { it.type == MeterType.HOT_WATER }

        // Последнее внесённое показание — за прошлый месяц: 88,9 − 86,2 = 2,7 м³.
        val previousMonth = today.minusMonths(1)
        assertEquals(2.7, MeterCalculator.consumptionFor(hotWater, previousMonth)!!, 1e-9)
        assertEquals(2.7 * 211.50, MeterCalculator.costFor(hotWater, previousMonth)!!, 1e-6)
    }

    @Test
    fun demoHistoryContainsFiveMonthsNewestFirst() {
        val meters = DemoData.meters(today)
        val history = MeterCalculator.historyByMonth(meters)

        assertEquals(5, history.size)
        assertEquals(today, history.first().month)
        assertEquals(today.minusMonths(4), history.last().month)
        assertEquals(2, history.first().records.size)
        assertEquals(history.sumOf { it.records.size }, 14)
        assertEquals(2550.19, history.first().totalCost, 1e-6)
    }
}
