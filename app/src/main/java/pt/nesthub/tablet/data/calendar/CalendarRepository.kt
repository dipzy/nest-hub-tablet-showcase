package pt.nesthub.tablet.data.calendar

import android.content.Context
import android.provider.CalendarContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pt.nesthub.tablet.domain.model.CalendarEvent

interface CalendarRepository {
    suspend fun upcomingEvents(limit: Int = 8, horizonDays: Int = 14): List<CalendarEvent>

    suspend fun insertEvent(title: String, startMillis: Long, endMillis: Long, location: String?): Result<Long>
}

class DeviceCalendarRepository(private val context: Context) : CalendarRepository {
    override suspend fun upcomingEvents(limit: Int, horizonDays: Int): List<CalendarEvent> =
        withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val end = now + horizonDays.toLong() * 24 * 60 * 60 * 1000
        val projection =
            arrayOf(
                CalendarContract.Events._ID,
                CalendarContract.Events.TITLE,
                CalendarContract.Events.DTSTART,
                CalendarContract.Events.DTEND,
                CalendarContract.Events.EVENT_LOCATION,
            )
        val selection = "${CalendarContract.Events.DTSTART} >= ? AND ${CalendarContract.Events.DTSTART} <= ?"
        val args = arrayOf(now.toString(), end.toString())
        val sort = "${CalendarContract.Events.DTSTART} ASC"
        runCatching {
            context.contentResolver
                .query(
                    CalendarContract.Events.CONTENT_URI,
                    projection,
                    selection,
                    args,
                    sort,
                )
                ?.use { cursor ->
                    val idIdx = cursor.getColumnIndexOrThrow(CalendarContract.Events._ID)
                    val titleIdx = cursor.getColumnIndexOrThrow(CalendarContract.Events.TITLE)
                    val startIdx = cursor.getColumnIndexOrThrow(CalendarContract.Events.DTSTART)
                    val endIdx = cursor.getColumnIndexOrThrow(CalendarContract.Events.DTEND)
                    val locIdx = cursor.getColumnIndexOrThrow(CalendarContract.Events.EVENT_LOCATION)
                    buildList {
                        while (cursor.moveToNext() && size < limit) {
                            add(
                                CalendarEvent(
                                    id = cursor.getLong(idIdx),
                                    title = cursor.getString(titleIdx) ?: "Evento",
                                    startMillis = cursor.getLong(startIdx),
                                    endMillis = cursor.getLong(endIdx),
                                    location = cursor.getString(locIdx),
                                ),
                            )
                        }
                    }
                }.orEmpty()
        }.getOrDefault(emptyList())
    }

    override suspend fun insertEvent(
        title: String,
        startMillis: Long,
        endMillis: Long,
        location: String?,
    ): Result<Long> =
        withContext(Dispatchers.IO) {
            runCatching {
                val calendarId = findWritableCalendarId() ?: error("Nenhum calendário disponível para escrever.")
                val values =
                    android.content.ContentValues().apply {
                        put(CalendarContract.Events.DTSTART, startMillis)
                        put(CalendarContract.Events.DTEND, endMillis)
                        put(CalendarContract.Events.TITLE, title)
                        put(CalendarContract.Events.CALENDAR_ID, calendarId)
                        put(CalendarContract.Events.EVENT_TIMEZONE, java.util.TimeZone.getDefault().id)
                        if (!location.isNullOrBlank()) {
                            put(CalendarContract.Events.EVENT_LOCATION, location)
                        }
                    }
                val uri =
                    context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
                        ?: error("Não foi possível criar o evento.")
                val id = uri.lastPathSegment?.toLongOrNull() ?: error("Evento criado sem identificador.")
                id
            }
        }

    private fun findWritableCalendarId(): Long? {
        val projection =
            arrayOf(
                CalendarContract.Calendars._ID,
                CalendarContract.Calendars.VISIBLE,
                CalendarContract.Calendars.IS_PRIMARY,
            )
        val uri = CalendarContract.Calendars.CONTENT_URI
        val selection = "${CalendarContract.Calendars.VISIBLE} = 1"
        context.contentResolver.query(uri, projection, selection, null, null)?.use { cursor ->
            var primary: Long? = null
            var first: Long? = null
            val idIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars._ID)
            val primaryIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.IS_PRIMARY)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idIdx)
                if (first == null) first = id
                if (cursor.getInt(primaryIdx) == 1) {
                    primary = id
                    break
                }
            }
            return primary ?: first
        }
        return null
    }
}