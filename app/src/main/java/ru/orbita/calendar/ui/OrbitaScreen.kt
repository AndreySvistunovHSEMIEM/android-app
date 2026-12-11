package ru.orbita.calendar.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.orbita.calendar.data.CalendarExport
import ru.orbita.calendar.domain.Category
import ru.orbita.calendar.domain.Event
import ru.orbita.calendar.domain.EventRules

@Composable
fun OrbitaScreen(model: CalendarViewModel) {
    val state by model.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resolver = LocalContext.current.contentResolver
    var exportText by remember { mutableStateOf<String?>(null) }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/calendar")) { uri: Uri? ->
        val text = exportText
        exportText = null
        if (uri != null && text != null) {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val stream = resolver.openOutputStream(uri) ?: throw IOException("Output unavailable")
                        stream.bufferedWriter(Charsets.UTF_8).use { it.write(text) }
                    }
                    model.report("Календарь экспортирован")
                } catch (_: IOException) {
                    model.report("Не удалось записать файл календаря")
                } catch (_: SecurityException) {
                    model.report("Нет доступа к выбранному файлу")
                }
            }
        }
    }
    state.notice?.let { notice ->
        LaunchedEffect(notice) {
            val result = snackbar.showSnackbar(
                message = notice.text,
                actionLabel = if (notice.deleted != null) "Отменить" else null,
                withDismissAction = notice.deleted != null,
                duration = if (notice.deleted != null) SnackbarDuration.Long else SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed && notice.deleted != null) model.undo(notice.deleted)
            model.clearNotice(notice)
        }
    }

    val ready = !state.loading && !state.loadError && !state.writing
    val editor = state.editor
    BackHandler(editor != null || state.searchOpen) {
        if (editor != null) model.closeEditor() else model.setSearch(false)
    }
    Scaffold(
        containerColor = Night,
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            if (ready && editor == null) {
                ExtendedFloatingActionButton(
                    text = { Text("Новое событие") },
                    icon = { Symbol(Glyph.PLUS, MaterialTheme.colorScheme.onPrimary) },
                    onClick = { model.edit() },
                    modifier = Modifier.testTag("new-event").semantics { contentDescription = "Новое событие" },
                    containerColor = Lilac,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 620.dp).fillMaxWidth()) {
                if (editor != null) {
                    EventEditor(editor, state.writing, model::updateDraft, model::closeEditor, model::save, model::delete)
                } else {
                    Header(state.searchOpen, ready, model::setSearch, model::goToday, model::addDemo) {
                        exportText = CalendarExport.encode(state.events)
                        export.launch("orbita.ics")
                    }
                    when {
                        state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                        state.loadError -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Не удалось открыть календарь")
                                TextButton(onClick = model::load) { Text("Повторить") }
                            }
                        }
                        else -> CalendarContent(state, model)
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(
    searching: Boolean,
    ready: Boolean,
    onSearch: (Boolean) -> Unit,
    onToday: () -> Unit,
    onDemo: () -> Unit,
    onExport: () -> Unit
) {
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().padding(start = 19.dp, end = 10.dp).heightIn(min = 59.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(35.dp).background(DeepLilac, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            Symbol(Glyph.ORBIT, Lilac, Modifier.size(25.dp))
        }
        Text("Орбита", Modifier.weight(1f).padding(start = 9.dp), style = MaterialTheme.typography.titleLarge)
        TextButton(onClick = onToday, enabled = ready) { Text("Сегодня") }
        IconButton(
            onClick = { onSearch(!searching) }, enabled = ready,
            modifier = Modifier.semantics { contentDescription = if (searching) "Закрыть поиск" else "Поиск" }
        ) { Symbol(if (searching) Glyph.CLOSE else Glyph.SEARCH, Muted) }
        Box {
            IconButton(
                onClick = { menuOpen = true }, enabled = ready,
                modifier = Modifier.semantics { contentDescription = "Меню" }
            ) { Symbol(Glyph.MENU, Muted) }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(text = { Text("Добавить примеры событий") }, onClick = {
                    menuOpen = false
                    onDemo()
                })
                DropdownMenuItem(text = { Text("Экспортировать календарь (.ics)") }, onClick = {
                    menuOpen = false
                    onExport()
                })
            }
        }
    }
}

@Composable
private fun CalendarContent(state: CalendarState, model: CalendarViewModel) {
    val today = LocalDate.now()
    val filtered = remember(state.events, state.query, state.category) {
        EventRules.search(state.events, state.query, state.category)
    }
    val dayEvents = filtered.filter { it.date == state.day }
    val searching = state.searchOpen
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (searching) {
            item("search") {
                OutlinedTextField(
                    value = state.query, onValueChange = model::setQuery,
                    label = { Text("Найти событие") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            item("banner") { DateBanner(state.day, dayEvents.size, state.day == today) }
            item("modes") {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    CalendarMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = state.mode == mode,
                            onClick = { model.setMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index, CalendarMode.entries.size),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = DeepLilac, activeContentColor = Ink, activeBorderColor = Lilac,
                                inactiveContainerColor = Night, inactiveContentColor = Muted, inactiveBorderColor = Line
                            ),
                            icon = {}
                        ) { Text(mode.label) }
                    }
                }
            }
            if (state.mode != CalendarMode.LIST) {
                item("grid") { CalendarGrid(state.day, today, state.mode, filtered, model::select, model::shift) }
            }
        }
        item("filters") { CategoryFilters(state.category, model::setCategory) }
        if (searching || state.mode == CalendarMode.LIST) {
            item("allHeading") { SectionHeading(if (searching) "Результаты поиска" else "Все события", filtered.size) }
            if (filtered.isEmpty()) {
                item("emptyList") { EmptyEvents(if (searching) "События не найдены" else "Пока нет событий") }
            }
            filtered.groupBy(Event::date).forEach { (day, events) ->
                item("group:$day") {
                    Text(day.fullDayLabel(), color = Muted, style = MaterialTheme.typography.labelLarge)
                }
                eventRows(events, model::edit)
            }
        } else {
            item("dayHeading") { SectionHeading("События дня", dayEvents.size) }
            if (dayEvents.isEmpty()) item("emptyDay") { EmptyEvents("На этот день ничего не запланировано") }
            eventRows(dayEvents, model::edit)
            val upcoming = filtered.filter { it.date > state.day && !it.completed }.take(3)
            if (upcoming.isNotEmpty()) {
                item("upcomingHeading") { SectionHeading("Ближайшие события") }
                eventRows(upcoming, model::edit, showDate = true)
            }
        }
    }
}

@Composable
private fun DateBanner(day: LocalDate, count: Int, today: Boolean) {
    val caption = if (today) "Сегодня, ${day.display("EEEE").lowercase(russian)}" else day.display("EEEE")
    Box(
        Modifier.fillMaxWidth().heightIn(min = 112.dp)
            .background(
                Brush.horizontalGradient(listOf(Color(0xFF282144), Color(0xFF211D42), Color(0xFF312658))),
                RoundedCornerShape(24.dp)
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        OrbitPlanet(Modifier.align(Alignment.CenterEnd).fillMaxWidth(.42f).size(height = 110.dp, width = 140.dp))
        Column(Modifier.fillMaxWidth(.61f).padding(start = 16.dp, top = 9.dp, bottom = 11.dp)) {
            Text(caption, style = MaterialTheme.typography.labelLarge, color = Lilac)
            Text(day.dayLabel(), style = MaterialTheme.typography.headlineLarge, color = Ink)
            Text(eventCount(count), style = MaterialTheme.typography.bodyMedium, color = Muted)
        }
    }
}

private fun eventCount(count: Int): String {
    val word = when {
        count % 100 in 11..14 -> "событий"
        count % 10 == 1 -> "событие"
        count % 10 in 2..4 -> "события"
        else -> "событий"
    }
    return "$count $word"
}

@Composable
private fun CategoryFilters(selected: Category?, onSelect: (Category?) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            FilterChip(selected = selected == null, onClick = { onSelect(null) }, label = { Text("Все") })
        }
        items(Category.entries) { category ->
            FilterChip(
                selected = selected == category,
                onClick = { onSelect(if (selected == category) null else category) },
                label = { Text(category.label) },
                leadingIcon = { CalendarDot(category) }
            )
        }
    }
}

@Composable
private fun SectionHeading(title: String, count: Int? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
        if (count != null) {
            Surface(color = Panel, shape = CircleShape, border = BorderStroke(1.dp, Line)) {
                Text(count.toString(), Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    color = Muted, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun EmptyEvents(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = Panel,
        border = BorderStroke(1.dp, Line)
    ) {
        Text(message, Modifier.padding(15.dp), color = Muted, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun LazyListScope.eventRows(events: List<Event>, onEdit: (Event) -> Unit, showDate: Boolean = false) {
    items(events, key = { it.id }) { event -> EventRow(event, showDate) { onEdit(event) } }
}

@Composable
private fun EventRow(event: Event, showDate: Boolean, onClick: () -> Unit) {
    val time = if (event.allDay) "Весь день" else
        "${event.start?.format(clockFormat)}–${event.end?.format(clockFormat)}"
    Surface(
        onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
        color = Panel, border = BorderStroke(1.dp, Line)
    ) {
        Row(
            Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            val stamp = if (showDate) event.date.display("d MMM") else if (event.allDay) "День" else
                event.start?.format(clockFormat).orEmpty()
            Box(
                Modifier.widthIn(min = 56.dp).background(event.category.tint.copy(alpha = .13f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 5.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(stamp, color = event.category.tint, style = MaterialTheme.typography.labelMedium)
            }
            Column(Modifier.weight(1f)) {
                Text(event.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CalendarDot(event.category, diameter = 5)
                    Text("${event.category.label} · $time", color = Muted, style = MaterialTheme.typography.bodySmall)
                }
                if (event.location.isNotBlank()) {
                    Text(event.location, color = Muted, style = MaterialTheme.typography.bodySmall)
                }
            }
            if (event.completed) {
                Box(Modifier.semantics { contentDescription = "Завершено" }) { Symbol(Glyph.CHECK, Mint) }
            } else {
                Symbol(Glyph.RIGHT, Muted, Modifier.size(17.dp))
            }
        }
    }
}
