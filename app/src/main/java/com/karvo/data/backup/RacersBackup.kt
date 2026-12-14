package com.karvo.data.backup

import com.karvo.data.Attendance
import com.karvo.data.Discipline
import com.karvo.data.Race
import com.karvo.data.RaceResult
import com.karvo.data.Racer
import com.karvo.data.Training
import com.karvo.data.TrainingVideo
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** Everything of the Racers page, as a backup holds it: the squad, the disciplines, the sessions and who was there. */
data class RacersData(
    val racers: List<Racer>,
    val disciplines: List<Discipline>,
    val trainings: List<Training>,
    val attendance: List<Attendance>,
    /** Which session and racer each gallery video belongs to (the files themselves stay in the gallery). */
    val videos: List<TrainingVideo> = emptyList(),
    val races: List<Race> = emptyList(),
    val raceResults: List<RaceResult> = emptyList(),
)

fun racersToJson(d: RacersData): String {
    val present = d.attendance.groupBy({ it.trainingId }, { it.racerId })
    return JSONObject()
        .put("racers", JSONArray(d.racers.map { r ->
            JSONObject().put("id", r.id).put("name", r.name).put("birthYear", r.birthYear ?: JSONObject.NULL).put("notes", r.notes).put("section", r.section)
        }))
        .put("disciplines", JSONArray(d.disciplines.map { JSONObject().put("id", it.id).put("name", it.name) }))
        .put("trainings", JSONArray(d.trainings.map { t ->
            JSONObject().put("id", t.id).put("date", t.date.toString()).put("place", t.place).put("discipline", t.discipline)
                .put("notes", t.notes).put("confirmed", t.confirmed).put("present", JSONArray(present[t.id].orEmpty()))
        }))
        .put("videos", JSONArray(d.videos.map { v ->
            JSONObject().put("trainingId", v.trainingId).put("racerId", v.racerId).put("uri", v.uri).put("takenAt", v.takenAt)
        }))
        .put("races", JSONArray(d.races.map { r ->
            JSONObject().put("id", r.id).put("date", r.date.toString()).put("name", r.name).put("place", r.place).put("discipline", r.discipline).put("circuit", r.circuit).put("notes", r.notes)
        }))
        .put("raceResults", JSONArray(d.raceResults.map { x ->
            JSONObject().put("id", x.id).put("raceId", x.raceId).put("category", x.category).put("position", x.position ?: JSONObject.NULL)
                .put("bib", x.bib ?: JSONObject.NULL).put("name", x.name).put("year", x.year ?: JSONObject.NULL).put("club", x.club)
                .put("time", x.time).put("points", x.points ?: JSONObject.NULL).put("status", x.status).put("note", x.note)
        }))
        .toString()
}

/** Throws on a damaged file (the caller keeps the current Racers data then). */
fun racersFromJson(json: String): RacersData {
    val o = JSONObject(json)
    fun JSONArray.objects() = (0 until length()).map { getJSONObject(it) }
    val racers = o.getJSONArray("racers").objects().map {
        Racer(id = it.getLong("id"), name = it.getString("name"), birthYear = if (it.isNull("birthYear")) null else it.getInt("birthYear"), notes = it.optString("notes"), section = it.optString("section"))
    }
    val disciplines = o.getJSONArray("disciplines").objects().map { Discipline(id = it.getLong("id"), name = it.getString("name")) }
    val sessions = o.getJSONArray("trainings").objects()
    val trainings = sessions.map {
        Training(
            id = it.getLong("id"), date = LocalDate.parse(it.getString("date")), place = it.optString("place"),
            discipline = it.optString("discipline"), notes = it.optString("notes"), confirmed = it.optBoolean("confirmed", true),
        )
    }
    val known = racers.mapTo(HashSet()) { it.id }
    val attendance = sessions.flatMap { s ->
        val p = s.optJSONArray("present") ?: JSONArray()
        (0 until p.length()).map { Attendance(s.getLong("id"), p.getLong(it)) }.filter { it.racerId in known }
    }
    val sessionIds = trainings.mapTo(HashSet()) { it.id }
    val videos = (o.optJSONArray("videos") ?: JSONArray()).objects()
        .map { TrainingVideo(trainingId = it.getLong("trainingId"), racerId = it.getLong("racerId"), uri = it.getString("uri"), takenAt = it.getLong("takenAt")) }
        .filter { it.trainingId in sessionIds && it.racerId in known }
    // Backups from before races have none.
    val races = (o.optJSONArray("races") ?: JSONArray()).objects().map {
        Race(id = it.getLong("id"), date = LocalDate.parse(it.getString("date")), name = it.optString("name"), place = it.optString("place"), discipline = it.optString("discipline"), circuit = it.optString("circuit"), notes = it.optString("notes"))
    }
    val raceIds = races.mapTo(HashSet()) { it.id }
    fun JSONObject.intOrNull(key: String) = if (isNull(key)) null else getInt(key)
    val raceResults = (o.optJSONArray("raceResults") ?: JSONArray()).objects().map {
        RaceResult(
            id = it.getLong("id"), raceId = it.getLong("raceId"), category = it.optString("category"), position = it.intOrNull("position"),
            bib = it.intOrNull("bib"), name = it.getString("name"), year = it.intOrNull("year"), club = it.optString("club"),
            time = it.optString("time"), points = it.intOrNull("points"), status = it.optInt("status"), note = it.optString("note"),
        )
    }.filter { it.raceId in raceIds }
    return RacersData(racers, disciplines, trainings, attendance, videos, races, raceResults)
}
