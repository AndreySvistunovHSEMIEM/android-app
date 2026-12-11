package ru.orbita.calendar.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import ru.orbita.calendar.domain.Category
import ru.orbita.calendar.domain.Event
import ru.orbita.calendar.domain.EventError
import ru.orbita.calendar.domain.EventRules

@Composable
internal fun EventEditor(
    state: EditorState,
    writing: Boolean,
    update: (Event) -> Unit,
    close: () -> Unit,
    save: () -> Unit,
    delete: () -> Unit
) {
    val event = state.event
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    var categoryMenu by rememberSaveable(event.id) { mutableStateOf(false) }
    var confirmDelete by rememberSaveable(event.id) { mutableStateOf(false) }

    Column(Modifier.fillMaxHeight().imePadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 7.dp, end = 16.dp, top = 3.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = close, enabled = !writing, modifier = Modifier.semantics {
                contentDescription = "Закрыть редактор"
            }) { Symbol(Glyph.LEFT, Ink) }
            Text(
                if (state.existing) "Редактирование" else "Новое событие",
                style = MaterialTheme.typography.headlineSmall
            )
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, top = 5.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = event.title, onValueChange = { update(event.copy(title = it)) },
                enabled = !writing, singleLine = true,
                label = { Text("Название события") },
                placeholder = { Text("Что запланируем?") },
                modifier = Modifier.fillMaxWidth().testTag("event-title"),
                isError = state.error == EventError.TITLE,
                supportingText = if (state.error == EventError.TITLE) {
                    { Text("Введите название от 1 до 100 символов") }
                } else null,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focus.clearFocus() })
            )

            FieldButton("Дата", "${event.date.dayLabel()} ${event.date.year}", !writing, Modifier.fillMaxWidth()) {
                focus.clearFocus()
                val date = event.date
                DatePickerDialog(context, { _, year, month, day ->
                    update(event.copy(date = LocalDate.of(year, month + 1, day)))
                }, date.year, date.monthValue - 1, date.dayOfMonth).apply {
                    val zone = ZoneId.systemDefault()
                    datePicker.minDate = EventRules.earliest.atStartOfDay(zone).toInstant().toEpochMilli()
                    datePicker.maxDate = EventRules.latest.atStartOfDay(zone).toInstant().toEpochMilli()
                }.show()
            }
            if (state.error == EventError.DATE) InlineError("Выберите дату с 1900 по 2100 год")

            Column {
                FieldButton("Орбита", event.category.label, !writing, Modifier.fillMaxWidth(), event.category) {
                    focus.clearFocus()
                    categoryMenu = true
                }
                DropdownMenu(expanded = categoryMenu, onDismissRequest = { categoryMenu = false }) {
                    Category.entries.forEach { category ->
                        DropdownMenuItem(text = { Text(category.label) }, leadingIcon = { CalendarDot(category) },
                            onClick = {
                                update(event.copy(category = category))
                                categoryMenu = false
                            })
                    }
                }
            }

            val toggleAllDay: (Boolean) -> Unit = { allDay ->
                update(event.copy(
                    allDay = allDay,
                    start = event.start ?: LocalTime.of(10, 0),
                    end = event.end ?: LocalTime.of(11, 0)
                ))
            }
            Row(
                Modifier.fillMaxWidth().toggleable(event.allDay, enabled = !writing, role = Role.Switch,
                    onValueChange = toggleAllDay).padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Весь день", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Switch(checked = event.allDay, onCheckedChange = null, enabled = !writing)
            }

            if (!event.allDay) {
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    FieldButton("Начало", event.start?.format(clockFormat) ?: "—", !writing, Modifier.weight(1f)) {
                        focus.clearFocus()
                        val start = event.start ?: LocalTime.of(10, 0)
                        TimePickerDialog(context, { _, hour, minute ->
                            update(event.copy(start = LocalTime.of(hour, minute)))
                        }, start.hour, start.minute, true).show()
                    }
                    FieldButton("Окончание", event.end?.format(clockFormat) ?: "—", !writing, Modifier.weight(1f)) {
                        focus.clearFocus()
                        val end = event.end ?: LocalTime.of(11, 0)
                        TimePickerDialog(context, { _, hour, minute ->
                            update(event.copy(end = LocalTime.of(hour, minute)))
                        }, end.hour, end.minute, true).show()
                    }
                }
                if (state.error == EventError.TIME) InlineError("Окончание должно быть позже начала в тот же день")
            }
            OutlinedTextField(
                value = event.location, onValueChange = { update(event.copy(location = it)) }, enabled = !writing,
                singleLine = true, label = { Text("Место") }, modifier = Modifier.fillMaxWidth(),
                isError = state.error == EventError.LOCATION,
                supportingText = if (state.error == EventError.LOCATION) { { Text("До 200 символов") } } else null
            )
            OutlinedTextField(
                value = event.description, onValueChange = { update(event.copy(description = it)) },
                enabled = !writing, minLines = 2, maxLines = 5, label = { Text("Описание") },
                modifier = Modifier.fillMaxWidth(), isError = state.error == EventError.DESCRIPTION,
                supportingText = if (state.error == EventError.DESCRIPTION) { { Text("До 2000 символов") } } else null
            )

            if (state.existing) {
                Row(
                    Modifier.fillMaxWidth().toggleable(event.completed, enabled = !writing, role = Role.Checkbox) {
                        update(event.copy(completed = it))
                    }.padding(vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(13.dp)
                ) {
                    Checkbox(event.completed, onCheckedChange = null, enabled = !writing)
                    Text("Событие завершено", style = MaterialTheme.typography.bodyLarge)
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.existing) {
                TextButton(onClick = { confirmDelete = true }, enabled = !writing) {
                    Text("Удалить", color = MaterialTheme.colorScheme.error)
                }
            }
            Button(onClick = {
                focus.clearFocus()
                save()
            }, enabled = !writing, modifier = Modifier.weight(1f)) {
                Text(if (writing) "Сохранение…" else "Сохранить событие")
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Удалить событие?") },
            text = { Text(event.title) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    delete()
                }) { Text("Удалить событие", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Оставить") } }
        )
    }
}

@Composable
private fun FieldButton(
    name: String,
    value: String,
    enabled: Boolean,
    modifier: Modifier,
    category: Category? = null,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick, enabled = enabled, modifier = modifier, shape = RoundedCornerShape(13.dp),
        color = Panel, border = BorderStroke(1.dp, Line)
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.bodySmall, color = Muted)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    if (category != null) CalendarDot(category)
                    Text(value, style = MaterialTheme.typography.bodyLarge)
                }
            }
            Symbol(Glyph.DOWN, Muted)
        }
    }
}

@Composable
private fun InlineError(text: String) {
    Text(text, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
}
