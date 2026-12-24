package ru.zifurka.metersdiary.data.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Хранилище настроек пользователя в SharedPreferences.
 * При изменении значения сразу сохраняются на устройство.
 */
class SettingsRepository(context: Context) {

    private val preferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<UserSettings> = _settings.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        update { it.copy(themeMode = mode) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        update { it.copy(notificationsEnabled = enabled) }
    }

    fun setReminderDay(day: Int) {
        update { it.copy(reminderDay = day.coerceIn(MIN_REMINDER_DAY, MAX_REMINDER_DAY)) }
    }

    fun setRegionId(regionId: Int) {
        update { it.copy(regionId = regionId) }
    }

    private fun load(): UserSettings {
        val themeName = preferences.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        val themeMode = runCatching { ThemeMode.valueOf(themeName ?: ThemeMode.SYSTEM.name) }
            .getOrDefault(ThemeMode.SYSTEM)
        return UserSettings(
            themeMode = themeMode,
            notificationsEnabled = preferences.getBoolean(KEY_NOTIFICATIONS_ENABLED, true),
            reminderDay = preferences.getInt(KEY_REMINDER_DAY, DEFAULT_REMINDER_DAY)
                .coerceIn(MIN_REMINDER_DAY, MAX_REMINDER_DAY),
            regionId = preferences.getInt(KEY_REGION_ID, DEFAULT_REGION_ID),
        )
    }

    private fun update(transform: (UserSettings) -> UserSettings) {
        val updated = transform(_settings.value)
        _settings.value = updated
        preferences.edit()
            .putString(KEY_THEME_MODE, updated.themeMode.name)
            .putBoolean(KEY_NOTIFICATIONS_ENABLED, updated.notificationsEnabled)
            .putInt(KEY_REMINDER_DAY, updated.reminderDay)
            .putInt(KEY_REGION_ID, updated.regionId)
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "user_settings"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_NOTIFICATIONS_ENABLED = "notifications_enabled"
        const val KEY_REMINDER_DAY = "reminder_day"
        const val KEY_REGION_ID = "region_id"

        const val DEFAULT_REMINDER_DAY = 25
        const val DEFAULT_REGION_ID = 50
        const val MIN_REMINDER_DAY = 1
        const val MAX_REMINDER_DAY = 28
    }
}
