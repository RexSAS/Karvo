package com.karvo.link

import com.karvo.data.Event
import com.karvo.data.EventRepository
import com.karvo.data.Lesson
import com.karvo.data.MAX_EVENT
import com.karvo.data.Rate
import com.karvo.data.RateRepository
import com.karvo.data.LessonRepository
import com.karvo.data.SettingsRepository
import com.karvo.domain.LessonError
import com.karvo.domain.otherMinutes
import com.karvo.domain.planImport
import com.karvo.domain.validateLesson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import com.karvo.data.Attendance
import com.karvo.data.Discipline
import com.karvo.data.Racer
import com.karvo.data.TrainingSummary
import com.karvo.data.TrainingVideo
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth

/** Why the phone refused a PC command (shown on the PC in the phone's language). */
enum class Refusal { LessonGone, EventGone, PhoneNotEmpty, InvalidRate, InvalidMonth, InvalidData, UnknownCommand, VideoGone }

class CommandRefused(message: String) : Exception(message)

fun Lesson.toJson(): JSONObject = JSONObject()
    .put("id", id).put("date", date.toString()).put("durationMinutes", durationMinutes).put("student", student)
    .put("notes", notes ?: JSONObject.NULL).put("paidOn", paidOn?.toString() ?: JSONObject.NULL)
    .put("rateId", rateId ?: JSONObject.NULL)

/** The most a PC asks for in one videoChunk: base64 of it plus the frame stays under the relay's 1 MB. */
const val VIDEO_CHUNK = 512 * 1024

/** The Racers page for the PC (read-only there): squad, disciplines, sessions with who was present, and the videos' list (streamed on request). */
fun racersJson(squad: List<Racer>, disciplines: List<Discipline>, sessions: List<TrainingSummary>, attendance: List<Attendance>, videos: List<TrainingVideo> = emptyList()): JSONObject {
    val present = attendance.groupBy({ it.trainingId }, { it.racerId })
    return JSONObject()
        .put("squad", JSONArray(squad.map { JSONObject().put("id", it.id).put("name", it.name).put("birthYear", it.birthYear ?: JSONObject.NULL).put("notes", it.notes) }))
        .put("disciplines", JSONArray(disciplines.map { it.name }))
        .put("sessions", JSONArray(sessions.map {
            JSONObject().put("id", it.id).put("date", it.date.toString()).put("place", it.place).put("discipline", it.discipline)
                .put("confirmed", it.confirmed).put("present", JSONArray(present[it.id].orEmpty()))
        }))
        .put("videos", JSONArray(videos.map { JSONObject().put("id", it.id).put("racerId", it.racerId).put("trainingId", it.trainingId).put("takenAt", it.takenAt) }))
}

fun Rate.toJson(): JSONObject = JSONObject()
    .put("id", id).put("title", title).put("cents", cents).put("color", color).put("isDefault", isDefault)

/**
 * Applies PC commands (spec "Messages") with the same rules as the app's own screens, and produces the
 * snapshots the PC shows. Every refusal throws [CommandRefused] with a message for the PC.
 */
class LinkCommandHandler(
    private val lessons: LessonRepository,
    private val settings: SettingsRepository,
    private val events: EventRepository,
    private val rates: RateRepository,
    private val messages: (LessonError) -> String,
    private val refusal: (Refusal) -> String,
    /** Title of the rate a pre-3.8 PC creates when it sets its one rate. */
    private val standardTitle: String = "Standard",
    /** [racersJson] while Racers is on in Settings, null while it's off (the PC then shows no trainer view). */
    private val racers: Flow<JSONObject?> = flowOf(null),
    /** Bytes of a racer video: {size, data (base64)} from [offset], at most [length]; null when it's gone or Racers is off. */
    private val videoChunk: suspend (id: Long, offset: Long, length: Int) -> JSONObject? = { _, _, _ -> null },
) {
    private fun refuse(r: Refusal): Nothing = throw CommandRefused(refusal(r))

    private fun lessonFrom(o: JSONObject?): Lesson {
        val l = try {
            o!!
            Lesson(
                id = o.optLong("id", 0),
                date = LocalDate.parse(o.getString("date")),
                durationMinutes = o.getInt("durationMinutes"),
                student = o.getString("student"),
                notes = if (o.isNull("notes")) null else o.getString("notes"),
                paidOn = if (o.isNull("paidOn")) null else LocalDate.parse(o.getString("paidOn")),
                rateId = if (o.isNull("rateId")) null else o.getLong("rateId"),
            )
        } catch (e: Exception) { refuse(Refusal.InvalidData) }
        if (l.durationMinutes < 0) refuse(Refusal.InvalidData)
        val errors = validateLesson(l.student, l.durationMinutes / 60, l.durationMinutes % 60)
        if (errors.isNotEmpty()) throw CommandRefused(errors.joinToString(" · ") { messages(it) })
        return l
    }

    /** With the lesson [l] (changing [old]) its day must stay within 24 hours. */
    private suspend fun checkDay(l: Lesson, old: Lesson?) {
        val others = otherMinutes(lessons.allLessons(), l.date, l.durationMinutes, old)
        if (LessonError.DayTooLong in validateLesson(l.student, 0, l.durationMinutes, others)) throw CommandRefused(messages(LessonError.DayTooLong))
    }

    private fun lessonsFrom(a: JSONArray?): List<Lesson> =
        (0 until (a ?: refuse(Refusal.InvalidData)).length()).map { lessonFrom(a.optJSONObject(it)) }

    private fun eventFrom(o: JSONObject?): Event {
        if (o == null) refuse(Refusal.InvalidData)
        val date = runCatching { LocalDate.parse(o.getString("date")) }.getOrElse { refuse(Refusal.InvalidData) }
        val text = (o.opt("text") as? String)?.trim() ?: refuse(Refusal.InvalidData)
        if (text.isEmpty() || text.length > MAX_EVENT) refuse(Refusal.InvalidData)
        return Event(date = date, text = text)
    }

    private fun month(s: String?): YearMonth = runCatching { YearMonth.parse(s) }.getOrElse { refuse(Refusal.InvalidData) }

    /** Returns the ack's `result` (only importLessons has one). */
    suspend fun handle(op: String, args: JSONObject): JSONObject? {
        when (op) {
            "addLesson" -> lessonFrom(args.optJSONObject("lesson")).copy(id = 0).let { checkDay(it, old = null); lessons.save(it) }
            "updateLesson" -> {
                val l = lessonFrom(args.optJSONObject("lesson"))
                val old = if (l.id == 0L) null else lessons.get(l.id)
                if (old == null) refuse(Refusal.LessonGone)
                checkDay(l, old)
                // A PC from before 3.8 sends no rateId: the lesson keeps its rate.
                lessons.save(if (args.optJSONObject("lesson")!!.has("rateId")) l else l.copy(rateId = old.rateId))
            }
            "deleteLesson" -> lessons.delete(lessons.get(args.optLong("id", -1)) ?: refuse(Refusal.LessonGone))
            "markPaid" -> lessons.markMonthPaid(month(args.optString("month")),
                runCatching { LocalDate.parse(args.optString("paidOn")) }.getOrElse { refuse(Refusal.InvalidData) })
            "markUnpaid" -> lessons.markMonthUnpaid(month(args.optString("month")))
            // A PC from before 3.8 sets its one rate: that is the default rate here (cleared = removed if it's the last).
            "setRate" -> {
                val cents = if (args.isNull("rateCents")) null else args.optLong("rateCents", 0)
                if (cents != null && cents <= 0) refuse(Refusal.InvalidRate)
                val default = rates.all().firstOrNull { it.isDefault }
                when {
                    cents == null -> if (default != null) rates.delete(default.id)
                    default == null -> rates.save(Rate(title = standardTitle, cents = cents, color = com.karvo.data.RATE_COLORS[0]))
                    else -> rates.save(default.copy(cents = cents))
                }
            }
            "saveRate" -> {
                val o = args.optJSONObject("rate") ?: refuse(Refusal.InvalidData)
                val rate = runCatching {
                    Rate(id = o.optLong("id", 0), title = o.getString("title"), cents = o.getLong("cents"), color = o.getInt("color"))
                }.getOrElse { refuse(Refusal.InvalidData) }
                if (!rates.save(rate)) refuse(if (rate.cents <= 0) Refusal.InvalidRate else Refusal.InvalidData)
            }
            "setDefaultRate" -> rates.setDefault(args.optLong("id", -1))
            "deleteRate" -> if (!rates.delete(args.optLong("id", -1))) refuse(Refusal.InvalidData)
            "setSeasonStart" -> {
                val m = args.optInt("month", 0)
                if (m !in 1..12) refuse(Refusal.InvalidMonth)
                settings.setSeasonStartMonth(m)
            }
            "importLessons" -> {
                val plan = planImport(lessons.allLessons(), lessonsFrom(args.optJSONArray("lessons")))
                lessons.addAll(plan.toAdd)
                return JSONObject().put("added", plan.toAdd.size).put("skipped", plan.skipped)
            }
            "restoreAll" -> {
                val incoming = lessonsFrom(args.optJSONArray("lessons"))
                // A 3.2+ PC sends its events too; validated before anything changes, then merged with the phone's.
                val restored = args.optJSONArray("events")?.let { a -> (0 until a.length()).map { eventFrom(a.optJSONObject(it)) } }.orEmpty()
                if (lessons.allLessons().isNotEmpty()) refuse(Refusal.PhoneNotEmpty)
                lessons.addAll(incoming)
                val existing = events.all().map { it.date to it.text }.toSet()
                restored.filter { (it.date to it.text) !in existing }.distinctBy { it.date to it.text }.forEach { events.add(it.date, it.text) }
            }
            "addEvent" -> eventFrom(args.optJSONObject("event")).let { events.add(it.date, it.text) }
            "updateEvent" -> {
                val e = eventFrom(args.optJSONObject("event"))
                val id = args.optJSONObject("event")?.optLong("id", 0) ?: 0
                if (id == 0L || !events.update(e.copy(id = id))) refuse(Refusal.EventGone)
            }
            "deleteEvent" -> if (!events.delete(args.optLong("id", -1))) refuse(Refusal.EventGone)
            // Streaming a racer video to the PC (it keeps nothing): read-only, by id, never a path.
            "videoChunk" -> {
                val offset = args.optLong("offset", -1)
                val length = args.optInt("length", 0)
                if (offset < 0 || length !in 1..VIDEO_CHUNK) refuse(Refusal.InvalidData)
                return videoChunk(args.optLong("id", -1), offset, length) ?: refuse(Refusal.VideoGone)
            }
            else -> refuse(Refusal.UnknownCommand)
        }
        return null
    }

    /** The full data the PC shows, again after every change from either side. */
    fun snapshots(): Flow<JSONObject> = combine(
        lessons.observeLessons(), rates.observe(), settings.seasonStartMonth, settings.timeZoneId, events.observe(),
    ) { all, rateList, seasonStart, zone, evs ->
        // rateCents (the default's) is for PCs from before 3.8.
        JSONObject().put("lessons", JSONArray(all.map { it.toJson() }))
            .put("rates", JSONArray(rateList.map { it.toJson() }))
            .put("rateCents", rateList.firstOrNull { it.isDefault }?.cents ?: JSONObject.NULL)
            .put("seasonStartMonth", seasonStart).put("timeZoneId", zone)
            .put("events", JSONArray(evs.map { JSONObject().put("id", it.id).put("date", it.date.toString()).put("text", it.text) }))
    }.let { base -> combine(base, racers) { json, r -> if (r != null) json.put("racers", r) else json } }
}
