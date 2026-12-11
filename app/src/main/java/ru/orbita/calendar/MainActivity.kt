package ru.orbita.calendar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ru.orbita.calendar.data.LocalEventRepository
import ru.orbita.calendar.ui.CalendarViewModel
import ru.orbita.calendar.ui.OrbitaScreen
import ru.orbita.calendar.ui.OrbitaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val repository = LocalEventRepository(filesDir.resolve("events.json"))
        setContent {
            val calendar: CalendarViewModel = viewModel(factory = viewModelFactory {
                initializer { CalendarViewModel(repository) }
            })
            OrbitaTheme { OrbitaScreen(calendar) }
        }
    }
}
