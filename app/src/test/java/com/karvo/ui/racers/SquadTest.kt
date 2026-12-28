package com.karvo.ui.racers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SquadTest {
    @Test fun wheelStartsWithNotSetThenThisYearDownwards() {
        val years = birthYears(now = 2026)
        assertNull(years.first())
        assertEquals(2026, years[1])
        assertEquals(FIRST_BIRTH_YEAR, years.last())
        assertEquals(2026 - FIRST_BIRTH_YEAR + 2, years.size)
    }

    @Test fun sectionsAToZWithNoSectionLastAndFlatWhenNoneAreSet() {
        val a = com.karvo.data.Racer(1, "Anna", section = "under 14")
        val b = com.karvo.data.Racer(2, "Bea")
        val c = com.karvo.data.Racer(3, "Carlo", section = "Masters")
        assertNull(racerSections(listOf(b)))
        assertEquals(listOf("Masters" to listOf(c), "under 14" to listOf(a), "" to listOf(b)), racerSections(listOf(a, b, c)))
        assertEquals(listOf("Masters", "under 14"), sectionNames(listOf(a, b, c, c.copy(id = 4, section = "masters"))))
    }

    @Test fun aTypedSectionJoinsTheOneAlreadyInUseWhateverItsCapitals() {
        assertEquals("Masters", sectionNamed(listOf("Masters", "Under 14"), " masters "))
        assertEquals("Under 16", sectionNamed(listOf("Masters", "Under 14"), " Under 16 "))
    }

    @Test fun placesStartingWithWhatWasTypedLatestFiveWhenEmpty() {
        val places = listOf("Pila", "Cervinia", "Pragelato", "Courmayeur", "Prali", "Bardonecchia")
        assertEquals(listOf("Pila", "Pragelato", "Prali"), placeSuggestions(places, "p"))
        assertEquals(emptyList<String>(), placeSuggestions(places, "Pila "))
        assertEquals(places.take(5), placeSuggestions(places, ""))
    }

    @Test fun defaultDisciplinesFollowTheLanguageOwnNamesDoNot() {
        val en = listOf("Slalom", "Giant slalom", "Giant slalom · training")
        val it = listOf("Slalom", "Gigante", "Gigante · addestramento")
        val all = listOf(en, it)
        assertEquals("Giant slalom", localizeDiscipline("Gigante", en, all))
        assertEquals("Gigante · addestramento", localizeDiscipline("Giant slalom · training", it, all))
        assertEquals("Slalom", localizeDiscipline("Slalom", it, all))
        assertEquals("GS with Marco", localizeDiscipline("GS with Marco", it, all))
    }

    @Test fun massAttendanceStartsGreenRedOrMixedAndCycles() {
        val rows = listOf(com.karvo.data.Attendance(1, 10), com.karvo.data.Attendance(2, 10), com.karvo.data.Attendance(1, 11))
        val ids = setOf(1L, 2L)
        assertEquals(true, commonAttendance(rows, ids, 10))
        assertNull(commonAttendance(rows, ids, 11))
        assertEquals(false, commonAttendance(rows, ids, 12))
        // Started mixed: present → absent → as it is → present.
        assertEquals(true, nextMark(null, start = null))
        assertEquals(false, nextMark(true, start = null))
        assertNull(nextMark(false, start = null))
        // Started present or absent: just flips.
        assertEquals(true, nextMark(false, start = true))
        assertEquals("Pila", common(listOf("Pila", "Pila")))
        assertEquals("", common(listOf("Pila", "Cervinia")))
    }

    @Test fun statisticsCountMostFirstThenByNameAndKeepRacersWithNone() {
        fun t(d: String) = com.karvo.data.TrainingSummary(0, java.time.LocalDate.of(2026, 12, 9), "", d, 0)
        assertEquals(listOf("Slalom" to 2, "" to 1, "Gigante" to 1), disciplineCounts(listOf(t("Slalom"), t("Gigante"), t(""), t("Slalom"))))
        val anna = com.karvo.data.Racer(1, "anna"); val bea = com.karvo.data.Racer(2, "Bea"); val carlo = com.karvo.data.Racer(3, "Carlo")
        assertEquals(listOf(bea to 3, anna to 1, carlo to 0), racerCounts(listOf(carlo, anna, bea), mapOf(1L to 1, 2L to 3)))
        val s = listOf(3, 4, 4, 3).map { com.karvo.data.TrainingSummary(0, java.time.LocalDate.of(2026, 12, 9), "", "", it) }
        assertEquals("3.5", averageAttendance(s).replace(',', '.'))
        assertEquals("", averageAttendance(emptyList()))
        val day = { d: Int, ok: Boolean -> com.karvo.data.TrainingSummary(d.toLong(), java.time.LocalDate.of(2026, 12, d), "", "", 0, ok) }
        assertEquals(listOf(8L), listOf(day(8, true), day(9, false), day(10, false)).held().map { it.id })
        val jan = com.karvo.data.TrainingSummary(20, java.time.LocalDate.of(2027, 1, 5), "", "", 0)
        val a = { t: Long, r: Long -> com.karvo.data.Attendance(t, r) }
        val dec = java.time.YearMonth.of(2026, 12)
        // Two December sessions and one in January; session 99 isn't in the list, so it doesn't count.
        assertEquals(mapOf((1L to dec) to 2, (2L to dec) to 1, (1L to java.time.YearMonth.of(2027, 1)) to 1),
            monthlyCounts(listOf(day(8, true), day(9, true), jan), listOf(a(8, 1), a(9, 1), a(9, 2), a(20, 1), a(99, 2))))
    }

    @Test fun eachRacerHasAGalleryFolderAndVideosAreNamedByDateAndTime() {
        assertEquals("Anna B", com.karvo.data.moments.racerFolderName("Anna/B"))
        assertEquals("Leo  ok".replace("  ", " "), com.karvo.data.moments.racerFolderName("  Leo: ok? "))
        assertEquals("Athlete", com.karvo.data.moments.racerFolderName(" .. "))
        assertEquals("2026-12-09 14.32.15.mp4", com.karvo.data.moments.racerVideoFileName(java.time.LocalDateTime.of(2026, 12, 9, 14, 32, 15)))
    }

    @Test fun draggingDownSlowsATenthAtATimeUpSpeedsBackToNormal() {
        assertEquals(0.9f, speedAfter(1f, 1))
        assertEquals(0.3f, speedAfter(1f, 7))
        assertEquals(MIN_SPEED, speedAfter(1f, 40)) // never stops
        assertEquals(0.6f, speedAfter(0.3f, -3))
        assertEquals(1f, speedAfter(0.3f, -20)) // up to normal, not faster
    }

    @Test fun racersTourSampleIsConsistent() {
        val today = java.time.LocalDate.of(2026, 12, 10)
        val sample = com.karvo.onboarding.tourSampleRacers(today, listOf("Slalom", "Giant slalom", "Super-G"))
        val first = sample.sessions.first()
        assertEquals(false, first.confirmed) // planned, on top
        assertEquals(true, first.date.isAfter(today))
        sample.sessions.forEach { s -> assertEquals(s.present, sample.attendance.count { it.trainingId == s.id }) }
        assertEquals(true, (sample.racers.map { it.id } + sample.sessions.map { it.id }).all { it < 0 })
        assertEquals(setOf("Slalom", "Giant slalom", "Super-G"), sample.sessions.map { it.discipline }.toSet())
    }
}
