package ru.zifurka.metersdiary

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.zifurka.metersdiary.data.settings.ThemeMode
import ru.zifurka.metersdiary.notifications.ReminderScheduler
import ru.zifurka.metersdiary.ui.MeterDiaryApp
import ru.zifurka.metersdiary.ui.MetersViewModel
import ru.zifurka.metersdiary.ui.theme.MeterDiaryTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReminderScheduler.schedule(this)
        setContent {
            val viewModel: MetersViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val darkTheme = when (state.settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            MeterDiaryTheme(darkTheme = darkTheme) {
                MeterDiaryApp(viewModel = viewModel)
            }
        }
    }
}
