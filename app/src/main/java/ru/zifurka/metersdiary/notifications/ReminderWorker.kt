package ru.zifurka.metersdiary.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import ru.zifurka.metersdiary.data.local.AppDatabase
import ru.zifurka.metersdiary.data.settings.SettingsRepository
import java.time.LocalDate
import java.time.YearMonth

/**
 * Ежедневная проверка: если наступил день напоминания и показания внесены
 * не по всем счётчикам, показывает уведомление (не чаще одного раза в месяц).
 */
class ReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        val settings = SettingsRepository(context).settings.value
        val database = AppDatabase.getInstance(context)
        val meters = database.meterDao().getAll()
        val readings = database.readingDao().getAll()
        val preferences = context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE)
        val today = LocalDate.now()
        val period = YearMonth.from(today).toString()
        val lastNotified = preferences.getString(KEY_LAST_NOTIFIED_PERIOD, null)

        val shouldRemind = ReminderPolicy.shouldRemind(
            today = today,
            reminderDay = settings.reminderDay,
            notificationsEnabled = settings.notificationsEnabled,
            meters = meters,
            readings = readings,
            lastNotifiedPeriod = lastNotified,
        )

        if (shouldRemind && NotificationHelper.showReadingReminder(context)) {
            preferences.edit().putString(KEY_LAST_NOTIFIED_PERIOD, period).apply()
        }
        return Result.success()
    }

    companion object {
        const val REMINDER_PREFS = "reading_reminder_prefs"
        const val KEY_LAST_NOTIFIED_PERIOD = "last_notified_period"
    }
}
