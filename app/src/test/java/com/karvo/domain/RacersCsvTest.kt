package com.karvo.domain

import com.karvo.data.Attendance
import com.karvo.data.Discipline
import com.karvo.data.Lesson
import com.karvo.data.Racer
import com.karvo.data.Training
import com.karvo.data.backup.RacersData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.LocalDate

class RacersCsvTest {
    private val d1 = LocalDate.of(2026, 12, 9)
    private val data = RacersData(
        racers = listOf(Racer(1, "Giulia", 2011, "left knee, careful", section = "Under 14"), Racer(2, "Marco \"Max\"")),
        disciplines = listOf(Discipline(1, "Slalom"), Discipline(2, "Giant slalom")),
        trainings = listOf(Training(10, d1, "Pila", "Slalom", "gates, then\nfree skiing", confirmed = true), Training(11, d1.plusDays(3), "Cervinia", "Giant slalom")),
        attendance = listOf(Attendance(10, 1), Attendance(10, 2)),
        races = listOf(com.karvo.data.Race(20, d1, "Trofeo, Pila", "Pila", "Slalom", circuit = "Grand Prix", notes = "neve dura\nvento")),
        raceResults = listOf(
            com.karvo.data.RaceResult(1, 20, "Baby - Femminile", 1, 14, "NEVE Valentina", 2016, "SC VAL BIOIS", "35.95", 100, 0, ""),
            com.karvo.data.RaceResult(2, 20, "Baby - Femminile", null, 8, "CALDART Nicola", 2018, "SC LIMANA", "", null, 3, "PORTA N.22"),
        ),
    )
    private val file = lessonsToCsv(listOf(Lesson(date = d1, durationMinutes = 60, student = "Anna"))) + racersToCsv(data)

    @Test fun exportReadsBackTheSame() {
        val back = parseRacersCsv(file)!!
        assertEquals(listOf("Giulia", "Marco \"Max\""), back.racers.map { it.name })
        assertEquals(2011, back.racers[0].birthYear)
        assertEquals("left knee, careful", back.racers[0].notes)
        assertEquals(listOf("Under 14", ""), back.racers.map { it.section })
        assertEquals(listOf("Slalom", "Giant slalom"), back.disciplines)
        assertEquals(
            listOf(
                CsvTraining(d1, "Pila", "Slalom", "gates, then\nfree skiing", true, listOf("Giulia", "Marco \"Max\"")),
                CsvTraining(d1.plusDays(3), "Cervinia", "Giant slalom", "", false, emptyList()),
            ),
            back.trainings,
        )
    }

    @Test fun racesAndTheirResultsReadBackTheSame() {
        val race = parseRacersCsv(file)!!.races.single()
        assertEquals(data.races.single().copy(id = 0), race.race)
        assertEquals(data.raceResults.map { it.copy(id = 0, raceId = 0) }, race.results)
    }

    @Test fun importAddsOnlyRacesNotThereYet() {
        val incoming = parseRacersCsv(file)!!
        assertEquals(emptyList<CsvRace>(), planRacersImport(data, incoming).races)
        assertEquals(1, planRacersImport(data.copy(races = emptyList(), raceResults = emptyList()), incoming).races.size)
    }

    @Test fun aFileFromBeforeSectionsStillReads() {
        val old = lessonsToCsv(emptyList()) + "\r\nracer,birth_year,notes\r\nGiulia,2011,\r\n"
        assertEquals(listOf(Racer(name = "Giulia", birthYear = 2011)), parseRacersCsv(old)!!.racers)
    }

    @Test fun lessonsImportReadsOnlyTheLessonsTable() {
        assertEquals(listOf("Anna"), parseLessonsCsv(file).map { it.student })
    }

    @Test fun aLessonsOnlyFileHasNoRacers() {
        assertNull(parseRacersCsv(lessonsToCsv(listOf(Lesson(date = d1, durationMinutes = 60, student = "Anna")))))
    }

    @Test fun importAddsOnlyWhatIsMissing() {
        val existing = RacersData(
            racers = listOf(Racer(5, "giulia")),
            disciplines = listOf(Discipline(5, "SLALOM")),
            trainings = listOf(Training(50, d1, "pila", "slalom")),
            attendance = emptyList(),
        )
        val plan = planRacersImport(existing, parseRacersCsv(file)!!)
        assertEquals(listOf("Marco \"Max\""), plan.racers.map { it.name })
        assertEquals(listOf("Giant slalom"), plan.disciplines)
        assertEquals(listOf(d1.plusDays(3)), plan.trainings.map { it.date })
    }

    @Test fun aNameOnlyInAttendanceJoinsTheSquad() {
        val incoming = RacersCsv(emptyList(), emptyList(), listOf(CsvTraining(d1, "Pila", "", "", true, listOf("Sofia"))))
        assertEquals(listOf("Sofia"), planRacersImport(RacersData(emptyList(), emptyList(), emptyList(), emptyList()), incoming).racers.map { it.name })
    }

    @Test fun badTablesAreRejected() {
        assertThrows(BackupFormatException::class.java) { parseRacersCsv(file + "\r\nmystery\r\nx\r\n") }
        assertThrows(BackupFormatException::class.java) { parseRacersCsv(file.replace("2026-12-12", "12/12/2026")) }
    }
}
