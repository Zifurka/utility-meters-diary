package ru.zifurka.metersdiary.data.settings

/** Пользовательская тема оформления. */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

/**
 * Настройки пользователя, хранимые в SharedPreferences.
 *
 * @param themeMode выбранная тема оформления
 * @param notificationsEnabled включены ли напоминания о передаче показаний
 * @param reminderDay день месяца для напоминания (1–28)
 * @param regionId регион для загрузки сетевых тарифов на электроэнергию
 */
data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val notificationsEnabled: Boolean = true,
    val reminderDay: Int = 25,
    val regionId: Int = 50,
)
