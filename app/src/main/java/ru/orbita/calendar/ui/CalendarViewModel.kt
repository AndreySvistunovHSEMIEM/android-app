package ru.orbita.calendar.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.orbita.calendar.data.EventRepository
import ru.orbita.calendar.domain.Category
import ru.orbita.calendar.domain.Event
import ru.orbita.calendar.domain.EventError
import ru.orbita.calendar.domain.EventRules
import ru.orbita.calendar.domain.demoEvents

enum class CalendarMode(val label: String) { MONTH("Месяц"), WEEK("Неделя"), LIST("Список") }

data class EditorState(val event: Event, val existing: Boolean, val error: EventError? = null)

data class CalendarState(
    val day: LocalDate,
    val events: List<Event> = emptyList(),
    val mode: CalendarMode = CalendarMode.MONTH,
    val category: Category? = null,
    val query: String = "",
    val searchOpen: Boolean = false,
    val loading: Boolean = true,
    val loadError: Boolean = false,
    val writing: Boolean = false,
    val editor: EditorState? = null,
    val notice: CalendarNotice? = null
)

data class CalendarNotice(val text: String, val deleted: Event? = null)

class CalendarViewModel(
    private val repository: EventRepository,
    private val today: () -> LocalDate = LocalDate::now
) : ViewModel() {
    private val mutable = MutableStateFlow(CalendarState(day = today()))
    val state = mutable.asStateFlow()

    init {
        load()
    }

    fun load() {
        val current = state.value
        mutable.value = current.copy(loading = true, loadError = false)
        viewModelScope.launch {
            try {
                val events = repository.load()
                mutable.value = state.value.copy(events = events, loading = false)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                mutable.value = state.value.copy(loading = false, loadError = true)
            }
        }
    }

    fun select(day: LocalDate) {
        if (day in EventRules.earliest..EventRules.latest) mutable.value = state.value.copy(day = day)
    }

    fun goToday() = select(today())
    fun setMode(mode: CalendarMode) { mutable.value = state.value.copy(mode = mode) }
    fun setCategory(category: Category?) { mutable.value = state.value.copy(category = category) }
    fun setQuery(query: String) { mutable.value = state.value.copy(query = query) }

    fun setSearch(open: Boolean) {
        mutable.value = state.value.copy(searchOpen = open, query = "")
    }

    fun shift(delta: Long) {
        val current = state.value
        val next = if (current.mode == CalendarMode.WEEK) current.day.plusWeeks(delta)
            else YearMonth.from(current.day).plusMonths(delta).atDay(1)
        select(next.coerceIn(EventRules.earliest, EventRules.latest))
    }

    fun edit(event: Event? = null) {
        val current = state.value
        if (current.loading || current.loadError || current.writing) return
        mutable.value = current.copy(editor = EditorState(event ?: Event(date = current.day), event != null))
    }

    fun updateDraft(event: Event) {
        val current = state.value
        val editor = current.editor ?: return
        if (!current.writing && editor.event.id == event.id) {
            mutable.value = current.copy(editor = editor.copy(event = event, error = null))
        }
    }

    fun closeEditor() {
        if (!state.value.writing) mutable.value = state.value.copy(editor = null)
    }

    fun save() {
        val current = state.value
        val editor = current.editor ?: return
        val error = EventRules.error(editor.event)
        if (error != null) {
            mutable.value = current.copy(editor = editor.copy(error = error))
            return
        }
        val event = EventRules.clean(editor.event)
        val events = current.events.filterNot { it.id == event.id } + event
        persist(events) { updated ->
            updated.copy(
                day = event.date,
                editor = null,
                searchOpen = false,
                query = "",
                category = updated.category.takeIf { it == event.category },
                notice = CalendarNotice("Событие сохранено")
            )
        }
    }

    fun delete() {
        val current = state.value
        val editor = current.editor ?: return
        val event = current.events.firstOrNull { it.id == editor.event.id } ?: return
        persist(current.events.filterNot { it.id == event.id }) { updated ->
            updated.copy(editor = null, notice = CalendarNotice("Событие удалено", event))
        }
    }

    fun undo(event: Event) {
        val current = state.value
        if (current.events.any { it.id == event.id }) return
        persist(current.events + event) { updated ->
            updated.copy(notice = CalendarNotice("Событие восстановлено"))
        }
    }

    fun addDemo() {
        val current = state.value
        if (current.loading || current.loadError || current.writing) return
        val day = today()
        val used = current.events.map { it.id }.toSet()
        val examples = demoEvents(day).filter { it.id !in used && it.date <= EventRules.latest }
        if (examples.isEmpty()) {
            report("Примеры уже добавлены")
            return
        }
        persist(current.events + examples) { updated ->
            updated.copy(day = day, category = null, searchOpen = false, query = "", mode = CalendarMode.MONTH,
                notice = CalendarNotice("Добавлены примеры событий"))
        }
    }

    fun report(message: String) { mutable.value = state.value.copy(notice = CalendarNotice(message)) }

    fun clearNotice(notice: CalendarNotice) {
        if (state.value.notice === notice) mutable.value = state.value.copy(notice = null)
    }

    private fun persist(events: List<Event>, afterSave: (CalendarState) -> CalendarState) {
        val current = state.value
        if (current.loading || current.loadError || current.writing) return
        val sorted = events.sortedWith(EventRules.order)
        mutable.value = current.copy(writing = true)
        viewModelScope.launch {
            try {
                repository.save(sorted)
                mutable.value = afterSave(state.value.copy(events = sorted, writing = false))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                mutable.value = state.value.copy(
                    writing = false, notice = CalendarNotice("Не удалось сохранить изменения. Повторите попытку")
                )
            }
        }
    }
}
