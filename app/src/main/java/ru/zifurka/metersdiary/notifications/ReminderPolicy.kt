package ru.zifurka.metersdiary.notifications

import ru.zifurka.metersdiary.data.local.entity.Meter
import ru.zifurka.metersdiary.data.local.entity.Reading
import java.time.LocalDate
import java.time.YearMonth

/**
 * Чистое правило, когда нужно показать напоминание о передаче показаний:
 * напоминания включены, есть счётчики, наступил день напоминания,
 * за текущий месяц ещё не все счётчики имеют показания и напоминание
 * за этот месяц ещё не отправлялось.
 */
object ReminderPolicy {

    fun shouldRemind(
        today: LocalDate,
        reminderDay: Int,
        notificationsEnabled: Boolean,
        meters: List<Meter>,
        readings: List<Reading>,
        lastNotifiedPeriod: String?,
    ): Boolean {
        if (!notificationsEnabled || meters.isEmpty()) return false
        if (today.dayOfMonth < reminderDay.coerceIn(1, 28)) return false

        val month = YearMonth.from(today)
        if (lastNotifiedPeriod == month.toString()) return false

        val meterIdsWithReading = readings
            .filter { YearMonth.from(it.date) == month }
            .map { it.meterId }
            .toSet()

        return meters.any { it.id !in meterIdsWithReading }
    }
}
