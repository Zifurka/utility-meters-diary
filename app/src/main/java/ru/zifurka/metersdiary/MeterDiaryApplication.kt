package ru.zifurka.metersdiary

import android.app.Application
import ru.zifurka.metersdiary.notifications.NotificationHelper

/** Приложение создаёт канал уведомлений при старте процесса. */
class MeterDiaryApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannel(this)
    }
}
