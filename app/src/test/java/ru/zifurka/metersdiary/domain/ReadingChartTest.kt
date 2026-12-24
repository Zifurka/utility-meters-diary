package ru.zifurka.metersdiary.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.zifurka.metersdiary.data.local.entity.Reading
import java.time.LocalDate

class ReadingChartTest {

    private fun reading(
        id: Long,
        meterId: String = "m1",
        date: LocalDate,
        value: Double,
    ) = Reading(id = id, meterId = meterId, date = date, value = value, consumption = 0.0)

    @Test
    fun pointsForFiltersMeterAndSortsByDate() {
        val readings = listOf(
            reading(2, date = LocalDate.of(2026, 2, 10), value = 130.0),
            reading(3, meterId = "m2", date = LocalDate.of(2026, 1, 15), value = 10.0),
            reading(1, date = LocalDate.of(2026, 1, 10), value = 110.0),
            reading(4, date = LocalDate.of(2026, 1, 10), value = 115.0),
        )

        val points = ReadingChart.pointsFor("m1", readings)

        assertEquals(listOf(110.0, 115.0, 130.0), points.map { it.value })
        assertEquals(
            listOf(LocalDate.of(2026, 1, 10), LocalDate.of(2026, 1, 10), LocalDate.of(2026, 2, 10)),
            points.map { it.date },
        )
        assertTrue(ReadingChart.pointsFor("unknown", readings).isEmpty())
    }

    @Test
    fun normalizeEmptyListReturnsEmpty() {
        assertTrue(ReadingChart.normalize(emptyList()).isEmpty())
        assertNull(ReadingChart.valueRange(emptyList()))
    }

    @Test
    fun normalizeSinglePointCentersIt() {
        val points = listOf(ChartPoint(LocalDate.of(2026, 1, 10), 150.0))
        val range = ReadingChart.valueRange(points)!!
        assertTrue(range.low < 150.0)
        assertTrue(range.high > 150.0)
        assertEquals(150.0, range.middle, 1e-9)

        val normalized = ReadingChart.normalize(points).single()
        assertEquals(0.5f, normalized.x, 1e-6f)
        assertEquals(0.5f, normalized.y, 1e-6f)
    }

    @Test
    fun normalizeUsesDateSpacingAndValueRange() {
        val points = listOf(
            ChartPoint(LocalDate.of(2026, 1, 1), 100.0),
            ChartPoint(LocalDate.of(2026, 1, 11), 120.0),
            ChartPoint(LocalDate.of(2026, 1, 21), 110.0),
        )
        val range = ReadingChart.valueRange(points)!!
        // Диапазон 100..120 расширяется на 8% с каждой стороны.
        assertEquals(98.4, range.low, 1e-9)
        assertEquals(121.6, range.high, 1e-9)
        assertEquals(110.0, range.middle, 1e-9)

        val normalized = ReadingChart.normalize(points)
        assertEquals(3, normalized.size)
        assertEquals(listOf(0f, 0.5f, 1f), normalized.map { it.x })
        assertTrue(normalized[0].y < 0.1f)
        assertTrue(normalized[1].y > 0.9f)
        assertEquals(0.5f, normalized[2].y, 1e-3f)
        assertTrue(normalized.all { it.x in 0f..1f && it.y in 0f..1f })
        assertEquals(listOf(100.0, 120.0, 110.0), normalized.map { it.value })
    }

    @Test
    fun normalizePreservesActualDayIntervals() {
        val points = listOf(
            ChartPoint(LocalDate.of(2026, 1, 1), 10.0),
            ChartPoint(LocalDate.of(2026, 1, 2), 11.0),
            ChartPoint(LocalDate.of(2026, 1, 11), 12.0),
        )
        val normalized = ReadingChart.normalize(points)
        assertEquals(0f, normalized[0].x, 1e-6f)
        assertEquals(0.1f, normalized[1].x, 1e-6f)
        assertEquals(1f, normalized[2].x, 1e-6f)
    }

    @Test
    fun flatValuesGetPaddedRange() {
        val points = listOf(
            ChartPoint(LocalDate.of(2026, 1, 1), 50.0),
            ChartPoint(LocalDate.of(2026, 2, 1), 50.0),
        )
        val range = ReadingChart.valueRange(points)!!
        assertEquals(46.0, range.low, 1e-9)
        assertEquals(54.0, range.high, 1e-9)

        val normalized = ReadingChart.normalize(points)
        assertEquals(0.5f, normalized[0].y, 1e-6f)
        assertEquals(0.5f, normalized[1].y, 1e-6f)
    }
}
