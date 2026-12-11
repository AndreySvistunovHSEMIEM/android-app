package ru.orbita.calendar.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import ru.orbita.calendar.domain.Category

internal val Night = Color(0xFF101222)
internal val Panel = Color(0xFF191C30)
internal val Line = Color(0xFF30344D)
internal val Ink = Color(0xFFF4F0FF)
internal val Muted = Color(0xFFB2B5CC)
internal val Lilac = Color(0xFFC4B2FF)
internal val DeepLilac = Color(0xFF332756)
internal val Peach = Color(0xFFF5BEB5)
internal val Mint = Color(0xFF84DBCA)
internal val Blue = Color(0xFF9EB9FF)

internal val Category.tint: Color
    get() = when (this) {
        Category.WORK -> Blue
        Category.PERSONAL -> Peach
        Category.STUDY -> Mint
        Category.SPACE -> Lilac
    }

internal val russian = Locale.forLanguageTag("ru-RU")
internal val clockFormat = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)

internal fun LocalDate.display(pattern: String): String =
    format(DateTimeFormatter.ofPattern(pattern, russian)).replaceFirstChar { it.titlecase(russian) }

private val monthsInGenitive = listOf(
    "января", "февраля", "марта", "апреля", "мая", "июня",
    "июля", "августа", "сентября", "октября", "ноября", "декабря"
)

internal fun LocalDate.dayLabel(): String = "$dayOfMonth ${monthsInGenitive[monthValue - 1]}"

internal fun LocalDate.fullDayLabel(): String = "${display("EEEE")}, ${dayLabel()} $year"

@Composable
fun OrbitaTheme(content: @Composable () -> Unit) {
    val typography = Typography(
        headlineLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 39.sp),
        headlineSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 23.sp, lineHeight = 29.sp),
        titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 21.sp, lineHeight = 27.sp),
        titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
        bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 23.sp),
        bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
        bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 17.sp),
        labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
        labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 17.sp)
    )
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Lilac, onPrimary = Color(0xFF211839), primaryContainer = DeepLilac, onPrimaryContainer = Ink,
            background = Night, onBackground = Ink, surface = Panel, onSurface = Ink, onSurfaceVariant = Muted,
            outline = Color(0xFF6F728B), outlineVariant = Line, surfaceContainer = Panel,
            surfaceContainerHigh = Color(0xFF232740), error = Color(0xFFFFB4AB)
        ),
        typography = typography,
        content = content
    )
}
