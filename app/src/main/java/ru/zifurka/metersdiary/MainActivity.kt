package ru.zifurka.metersdiary

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import ru.zifurka.metersdiary.ui.MeterDiaryApp
import ru.zifurka.metersdiary.ui.theme.MeterDiaryTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MeterDiaryTheme {
                MeterDiaryApp()
            }
        }
    }
}
