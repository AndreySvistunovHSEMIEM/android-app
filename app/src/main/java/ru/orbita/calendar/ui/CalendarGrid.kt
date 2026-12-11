package ru.orbita.calendar.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.YearMonth
import ru.orbita.calendar.domain.Category
import ru.orbita.calendar.domain.Event
import ru.orbita.calendar.domain.EventRules

private val weekdays = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

@Composable
internal fun CalendarGrid(
    selected: LocalDate,
    today: LocalDate,
    mode: CalendarMode,
    events: List<Event>,
    onSelect: (LocalDate) -> Unit,
    onShift: (Long) -> Unit
) {
    val month = YearMonth.from(selected)
    val week = mode == CalendarMode.WEEK
    val days = if (week) EventRules.weekDays(selected) else EventRules.monthDays(month)
    val grouped = events.groupBy(Event::date)
    Surface(shape = RoundedCornerShape(24.dp), color = Panel, border = BorderStroke(1.dp, Line)) {
        Column(Modifier.fillMaxWidth().padding(start = 9.dp, end = 9.dp, top = 5.dp, bottom = 8.dp)) {
            Row(Modifier.padding(start = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (week) weekLabel(days) else selected.display("LLLL yyyy"),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge
                )
                val unit = if (week) "неделя" else "месяц"
                IconButton(
                    onClick = { onShift(-1) },
                    enabled = if (week) days.first() > EventRules.earliest else month > YearMonth.from(EventRules.earliest),
                    modifier = Modifier.semantics { contentDescription = "Назад, $unit" }
                ) { Symbol(Glyph.LEFT, Muted) }
                IconButton(
                    onClick = { onShift(1) },
                    enabled = if (week) days.last() < EventRules.latest else month < YearMonth.from(EventRules.latest),
                    modifier = Modifier.semantics { contentDescription = "Вперёд, $unit" }
                ) { Symbol(Glyph.RIGHT, Muted) }
            }
            Row(Modifier.fillMaxWidth().padding(bottom = 3.dp)) {
                weekdays.forEachIndexed { i, label ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(label, color = if (i > 4) Lilac else Muted, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            days.chunked(7).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { date ->
                        DayCell(Modifier.weight(1f), date, date == selected, date == today,
                            week || YearMonth.from(date) == month, grouped[date].orEmpty(), onSelect)
                    }
                }
            }
        }
    }
}

private fun weekLabel(days: List<LocalDate>): String {
    val start = days.first()
    val end = days.last()
    return if (YearMonth.from(start) == YearMonth.from(end)) {
        "${start.dayOfMonth}–${end.display("d MMMM")}"
    } else {
        "${start.display("d MMM")} – ${end.display("d MMM")}"
    }
}

@Composable
private fun DayCell(
    modifier: Modifier,
    date: LocalDate,
    selected: Boolean,
    today: Boolean,
    inPeriod: Boolean,
    events: List<Event>,
    onSelect: (LocalDate) -> Unit
) {
    val ink = when {
        selected -> MaterialTheme.colorScheme.onPrimary
        today -> Lilac
        inPeriod -> Ink
        else -> Muted
    }
    val description = date.display("EEEE, d MMMM yyyy") + if (today) ", сегодня" else ""
    Column(
        modifier.padding(horizontal = 1.dp, vertical = 1.dp)
            .clip(RoundedCornerShape(13.dp))
            .selectable(selected, enabled = date in EventRules.earliest..EventRules.latest,
                role = Role.Button, onClick = { onSelect(date) })
            .background(if (selected) Lilac else if (today) DeepLilac else Color.Transparent)
            .semantics { contentDescription = description },
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.heightIn(min = 31.dp), contentAlignment = Alignment.Center) {
            Text(date.dayOfMonth.toString(), color = ink, fontWeight = if (selected || today) FontWeight.Bold else FontWeight.Normal,
                style = MaterialTheme.typography.bodyMedium)
        }
        Row(Modifier.heightIn(min = 11.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            events.map(Event::category).distinct().take(3).forEach { category ->
                CalendarDot(category, if (selected) MaterialTheme.colorScheme.onPrimary else category.tint, 4)
            }
        }
    }
}

@Composable
internal fun CalendarDot(category: Category, color: Color = category.tint, diameter: Int = 7) {
    Box(Modifier.size(diameter.dp).background(color, CircleShape))
}
