package com.karvo.domain

import com.karvo.data.MAX_RACER_NAME
import com.karvo.data.Racer
import com.karvo.data.backup.RacersData
import java.time.LocalDate
import java.time.format.DateTimeParseException

/*
 * With Racers on, the CSV export goes on after the lessons with the Racers tables, each after a blank line under its
 * own header: the squad, the disciplines, the sessions with who was there (by name), the races and their results
 * (each tied to its race by day and name). The lessons stay the first
 * table, unchanged, so a file without Racers is exactly what it always was. Videos stay out: they're links to files on
 * this phone (the backups keep them).
 */

const val RACERS_CSV_HEADER = "racer,birth_year,notes,section"
/** Before sections: still read. */
private const val RACERS_CSV_HEADER_V1 = "racer,birth_year,notes"
const val DISCIPLINES_CSV_HEADER = "discipline"
const val TRAININGS_CSV_HEADER = "training_date,place,discipline,notes,confirmed,present"
const val RACES_CSV_HEADER = "race_date,race,place,discipline,circuit,notes"
const val RACE_RESULTS_CSV_HEADER = "race_date,race,category,position,bib,name,birth_year,club,time,points,status,note"

/** A result's status as the CSV writes it, by [RaceStatus] ordinal. */
private val STATUS_WORDS = listOf("finished", "dns", "dnf", "dsq")

/** A race read from the CSV, with its results (their ids and raceId unset). */
data class CsvRace(val race: com.karvo.data.Race, val results: List<com.karvo.data.RaceResult>)

/** A session read from the CSV; [present] are racer names. */
data class CsvTraining(val date: LocalDate, val place: String, val discipline: String, val notes: String, val confirmed: Boolean, val present: List<String>)

/** The Racers tables of a CSV (also: what an import adds). */
data class RacersCsv(val racers: List<Racer>, val disciplines: List<String>, val trainings: List<CsvTraining>, val races: List<CsvRace> = emptyList()) {
    val isEmpty: Boolean get() = racers.isEmpty() && disciplines.isEmpty() && trainings.isEmpty() && races.isEmpty()
}

/** The Racers tables, to append to [lessonsToCsv]'s output. */
fun racersToCsv(d: RacersData): String = buildString {
    fun row(vararg fields: String) { append(fields.joinToString(",") { csvField(it) }).append(CRLF) }
    val names = d.racers.associate { it.id to it.name }
    append(CRLF).append(RACERS_CSV_HEADER).append(CRLF)
    d.racers.sortedBy { it.name.lowercase() }.forEach { row(it.name, it.birthYear?.toString().orEmpty(), it.notes, it.section) }
    append(CRLF).append(DISCIPLINES_CSV_HEADER).append(CRLF)
    d.disciplines.forEach { row(it.name) }
    append(CRLF).append(TRAININGS_CSV_HEADER).append(CRLF)
    val present = d.attendance.groupBy({ it.trainingId }, { names[it.racerId] })
    d.trainings.sortedWith(compareBy({ it.date }, { it.id })).forEach { t ->
        row(
            t.date.toString(), t.place, t.discipline, t.notes, if (t.confirmed) "yes" else "no",
            present[t.id].orEmpty().filterNotNull().sortedBy { it.lowercase() }.joinToString("; "),
        )
    }
    val races = d.races.sortedWith(compareBy({ it.date }, { it.id }))
    append(CRLF).append(RACES_CSV_HEADER).append(CRLF)
    races.forEach { row(it.date.toString(), it.name, it.place, it.discipline, it.circuit, it.notes) }
    append(CRLF).append(RACE_RESULTS_CSV_HEADER).append(CRLF)
    val results = d.raceResults.groupBy { it.raceId }
    races.forEach { race ->
        results[race.id].orEmpty().sortedBy { it.id }.forEach { r ->
            row(
                race.date.toString(), race.name, r.category, r.position?.toString().orEmpty(), r.bib?.toString().orEmpty(), r.name,
                r.year?.toString().orEmpty(), r.club, r.time, r.points?.toString().orEmpty(), STATUS_WORDS.getOrElse(r.status) { STATUS_WORDS[0] }, r.note,
            )
        }
    }
}

/**
 * The Racers tables of a Karvo CSV, or null when it has none (a lessons-only file). All-or-nothing like the lessons:
 * an unknown table or a bad row throws [BackupFormatException].
 */
fun parseRacersCsv(text: String): RacersCsv? {
    val tables = csvTables(text).drop(1)
    if (tables.isEmpty()) return null
    val racers = mutableListOf<Racer>()
    val disciplines = mutableListOf<String>()
    val trainings = mutableListOf<CsvTraining>()
    val races = LinkedHashMap<Pair<LocalDate, String>, com.karvo.data.Race>()
    val results = HashMap<Pair<LocalDate, String>, MutableList<com.karvo.data.RaceResult>>()
    fun date(r: CsvRecord, text: String): LocalDate = try {
        LocalDate.parse(text.trim())
    } catch (_: DateTimeParseException) {
        throw BackupFormatException(r.line, "Invalid date \"$text\"")
    }
    fun number(r: CsvRecord, text: String, what: String): Int? =
        text.trim().takeIf { it.isNotEmpty() }?.let { it.toIntOrNull() ?: throw BackupFormatException(r.line, "Invalid $what \"$it\"") }
    for (table in tables) {
        val header = table.first()
        val rows = table.drop(1)
        when (header.fields.joinToString(",")) {
            RACERS_CSV_HEADER, RACERS_CSV_HEADER_V1 -> rows.forEach { r ->
                r.expect(header.fields.size)
                val name = r.fields[0].trim()
                if (name.isEmpty() || name.length > MAX_RACER_NAME) throw BackupFormatException(r.line, "Invalid racer \"$name\"")
                val year = r.fields[1].trim().takeIf { it.isNotEmpty() }?.let { it.toIntOrNull() ?: throw BackupFormatException(r.line, "Invalid birth year \"$it\"") }
                racers += Racer(name = name, birthYear = year, notes = r.fields[2].trim(), section = r.fields.getOrElse(3) { "" }.trim().take(MAX_RACER_NAME))
            }
            DISCIPLINES_CSV_HEADER -> rows.forEach { r ->
                r.expect(1)
                disciplines += r.fields[0].trim().ifEmpty { throw BackupFormatException(r.line, "Missing discipline") }
            }
            TRAININGS_CSV_HEADER -> rows.forEach { r ->
                r.expect(6)
                val date = try {
                    LocalDate.parse(r.fields[0])
                } catch (_: DateTimeParseException) {
                    throw BackupFormatException(r.line, "Invalid date \"${r.fields[0]}\"")
                }
                val confirmed = when (r.fields[4].trim().lowercase()) {
                    "yes", "true", "1" -> true
                    "no", "false", "0", "" -> false
                    else -> throw BackupFormatException(r.line, "Invalid confirmed \"${r.fields[4]}\"")
                }
                val present = r.fields[5].split(';').map { it.trim() }.filter { it.isNotEmpty() }
                trainings += CsvTraining(date, r.fields[1].trim(), r.fields[2].trim(), r.fields[3].trim(), confirmed, present)
            }
            RACES_CSV_HEADER -> rows.forEach { r ->
                r.expect(6)
                val day = date(r, r.fields[0])
                val name = r.fields[1].trim()
                races[day to name.lowercase()] = com.karvo.data.Race(
                    date = day, name = name, place = r.fields[2].trim(), discipline = r.fields[3].trim(), circuit = r.fields[4].trim(), notes = r.fields[5].trim(),
                )
            }
            RACE_RESULTS_CSV_HEADER -> rows.forEach { r ->
                r.expect(12)
                val key = date(r, r.fields[0]) to r.fields[1].trim().lowercase()
                if (key !in races) throw BackupFormatException(r.line, "Result of an unknown race \"${r.fields[1]}\"")
                val name = r.fields[5].trim().ifEmpty { throw BackupFormatException(r.line, "Missing name") }
                val status = STATUS_WORDS.indexOf(r.fields[10].trim().lowercase()).takeIf { it >= 0 }
                    ?: throw BackupFormatException(r.line, "Invalid status \"${r.fields[10]}\"")
                results.getOrPut(key) { mutableListOf() } += com.karvo.data.RaceResult(
                    raceId = 0, category = r.fields[2].trim(), position = number(r, r.fields[3], "position"), bib = number(r, r.fields[4], "bib"),
                    name = name, year = number(r, r.fields[6], "birth year"), club = r.fields[7].trim(), time = r.fields[8].trim(),
                    points = number(r, r.fields[9], "points"), status = status, note = r.fields[11].trim(),
                )
            }
            else -> throw BackupFormatException(header.line, "Unknown table")
        }
    }
    return RacersCsv(racers, disciplines, trainings, races.map { (key, race) -> CsvRace(race, results[key].orEmpty()) })
}

private fun CsvRecord.expect(count: Int) {
    if (fields.size != count) throw BackupFormatException(line, "Expected $count fields, found ${fields.size}")
}

/**
 * What importing [incoming] adds to [existing], like lessons: only what's missing. Racers and disciplines by name
 * (ignoring case); sessions unless one with the same day, place and discipline is there; races (with their results)
 * unless one with the same day and name is there. A name in a session's attendance that isn't in the squad joins it.
 */
fun planRacersImport(existing: RacersData, incoming: RacersCsv): RacersCsv {
    fun key(s: String) = s.trim().lowercase()
    val names = existing.racers.mapTo(HashSet()) { key(it.name) }
    val racers = incoming.racers.filter { names.add(key(it.name)) } +
        incoming.trainings.flatMap { it.present }.filter { names.add(key(it)) }.map { Racer(name = it.trim().take(MAX_RACER_NAME)) }
    val have = existing.disciplines.mapTo(HashSet()) { key(it.name) }
    val disciplines = incoming.disciplines.filter { have.add(key(it)) }
    val sessions = existing.trainings.mapTo(HashSet()) { Triple(it.date, key(it.place), key(it.discipline)) }
    val trainings = incoming.trainings.filter { sessions.add(Triple(it.date, key(it.place), key(it.discipline))) }
    val haveRaces = existing.races.mapTo(HashSet()) { it.date to key(it.name) }
    val races = incoming.races.filter { haveRaces.add(it.race.date to key(it.race.name)) }
    return RacersCsv(racers, disciplines, trainings, races)
}
