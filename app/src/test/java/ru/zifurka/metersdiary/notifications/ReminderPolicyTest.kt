package ru.zifurka.metersdiary.notifications

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.zifurka.metersdiary.data.local.entity.Meter
import ru.zifurka.metersdiary.data.local.entity.Reading
import ru.zifurka.metersdiary.data.model.MeterCategory
import ru.zifurka.metersdiary.data.model.WaterSubtype
import java.time.LocalDate

class ReminderPolicyTest {

    private fun meter(id: String) = Meter(
        id = id,
        name = "Счётчик $id",
        category = MeterCategory.WATER,
        subtype = WaterSubtype.COLD,
        unit = "м³",
        initialReading = 0.0,
    )

    private fun reading(meterId: String, date: LocalDate) = Reading(
        meterId = meterId,
        date = date,
        value = 10.0,
        consumption = 10.0,
    )

    @Test
    fun noReminderBeforeConfiguredDay() {
        val result = ReminderPolicy.shouldRemind(
            today = LocalDate.of(2026, 12, 24),
            reminderDay = 25,
            notificationsEnabled = true,
            meters = listOf(meter("m1")),
            readings = emptyList(),
            lastNotifiedPeriod = null,
        )
        assertFalse(result)
    }

    @Test
    fun reminderOnConfiguredDayWhenAtLeastOneMeterHasNoReading() {
        val today = LocalDate.of(2026, 12, 25)
        val meters = listOf(meter("m1"), meter("m2"))
        val readings = listOf(reading("m1", LocalDate.of(2026, 12, 24)))

        assertTrue(
            ReminderPolicy.shouldRemind(
                today = today,
                reminderDay = 25,
                notificationsEnabled = true,
                meters = meters,
                readings = readings,
                lastNotifiedPeriod = null,
            ),
        )
    }

    @Test
    fun noReminderWhenAllMetersHaveReadingForCurrentMonth() {
        val today = LocalDate.of(2026, 12, 25)
        val meters = listOf(meter("m1"), meter("m2"))
        val readings = listOf(
            reading("m1", LocalDate.of(2026, 12, 24)),
            reading("m2", LocalDate.of(2026, 12, 25)),
        )

        assertFalse(
            ReminderPolicy.shouldRemind(
                today = today,
                reminderDay = 25,
                notificationsEnabled = true,
                meters = meters,
                readings = readings,
                lastNotifiedPeriod = null,
            ),
        )
    }

    @Test
    fun noReminderWhenNotificationsDisabledOrNoMeters() {
        val today = LocalDate.of(2026, 12, 25)
        assertFalse(
            ReminderPolicy.shouldRemind(
                today, 25, false, listOf(meter("m1")), emptyList(), null,
            ),
        )
        assertFalse(
            ReminderPolicy.shouldRemind(
                today, 25, true, emptyList(), emptyList(), null,
            ),
        )
    }

    @Test
    fun noReminderIfAlreadyNotifiedThisMonth() {
        val today = LocalDate.of(2026, 12, 26)
        assertFalse(
            ReminderPolicy.shouldRemind(
                today = today,
                reminderDay = 25,
                notificationsEnabled = true,
                meters = listOf(meter("m1")),
                readings = emptyList(),
                lastNotifiedPeriod = "2026-12",
            ),
        )
    }

    @Test
    fun previousMonthReadingDoesNotCountAsCurrentMonthReading() {
        val today = LocalDate.of(2026, 12, 25)
        val result = ReminderPolicy.shouldRemind(
            today = today,
            reminderDay = 25,
            notificationsEnabled = true,
            meters = listOf(meter("m1")),
            readings = listOf(reading("m1", LocalDate.of(2026, 11, 25))),
            lastNotifiedPeriod = "2026-11",
        )
        assertTrue(result)
    }
}
