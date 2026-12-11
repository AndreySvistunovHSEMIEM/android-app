package ru.orbita.calendar.data

import android.util.AtomicFile
import java.io.File
import java.nio.charset.StandardCharsets.UTF_8
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import ru.orbita.calendar.domain.Category
import ru.orbita.calendar.domain.Event
import java.time.LocalDate
import java.time.LocalTime

interface EventRepository {
    suspend fun load(): List<Event>
    suspend fun save(events: List<Event>)
}

class LocalEventRepository(file: File) : EventRepository {
    private val file = AtomicFile(file)

    override suspend fun load(): List<Event> = withContext(Dispatchers.IO) {
        if (!file.baseFile.exists() && !File(file.baseFile.path + ".bak").exists()) {
            return@withContext emptyList()
        }
        EventJson.decode(file.readFully().toString(UTF_8))
    }

    override suspend fun save(events: List<Event>): Unit = withContext(Dispatchers.IO) {
        val bytes = EventJson.encode(events).toByteArray(UTF_8)
        val stream = file.startWrite()
        try {
            stream.write(bytes)
            stream.fd.sync()
            file.finishWrite(stream)
            if (!file.readFully().contentEquals(bytes)) {
                throw java.io.IOException("Unable to verify calendar write")
            }
        } catch (error: java.io.IOException) {
            file.failWrite(stream)
            throw error
        }
    }
}

internal object EventJson {
    fun encode(events: List<Event>): String = JSONArray().apply {
        events.forEach { event ->
            put(JSONObject().apply {
                put("id", event.id)
                put("title", event.title)
                put("date", event.date.toString())
                put("start", event.start?.toString().orEmpty())
                put("end", event.end?.toString().orEmpty())
                put("allDay", event.allDay)
                put("category", event.category.key)
                put("location", event.location)
                put("description", event.description)
                put("completed", event.completed)
            })
        }
    }.toString()

    fun decode(json: String): List<Event> {
        val array = JSONArray(json)
        return List(array.length()) { index ->
            val entry = array.getJSONObject(index)
            Event(
                id = entry.getString("id"),
                title = entry.getString("title"),
                date = LocalDate.parse(entry.getString("date")),
                start = entry.optString("start").takeIf(String::isNotEmpty)?.let(LocalTime::parse),
                end = entry.optString("end").takeIf(String::isNotEmpty)?.let(LocalTime::parse),
                allDay = entry.getBoolean("allDay"),
                category = Category.entries.first { it.key == entry.getString("category") },
                location = entry.optString("location"),
                description = entry.optString("description"),
                completed = entry.optBoolean("completed")
            )
        }
    }
}
