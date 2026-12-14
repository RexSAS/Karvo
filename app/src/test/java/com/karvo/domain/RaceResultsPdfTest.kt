package com.karvo.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class RaceResultsPdfTest {
    /** Glyphs of one line: columns 20pt apart, words a space apart, letters 0.5–1.2pt apart (as these PDFs draw them). */
    private fun line(y: Float, vararg columns: String, page: Int = 1): List<Glyph> {
        val out = mutableListOf<Glyph>()
        var x = 20f
        columns.forEach { col ->
            col.forEachIndexed { i, c ->
                if (c == ' ') { x += 4f; return@forEachIndexed }
                out += Glyph(page, x, y, 4f, c.toString())
                x += 4f + if (i % 2 == 0) 0.5f else 1.2f
            }
            out += Glyph(page, x + 1f, y, 2.7f, "�") // the separator glyph some PDFs draw between columns
            x += 20f
        }
        return out
    }

    private val pdf = listOf(
        line(60f, "GRAND PRIX TEST"),
        line(75f, "SLALOM SPECIALE"),
        line(90f, "Codex:", "X"),
        line(100f, "LOCALITA'", "Pila", "AOSTA"),
        line(120f, "POS", "NUM", "CONCORRENTE"),
        line(140f, "BABY - FEMMINILE"),
        line(150f, "1", "3", "752000", "ROSSI Anna", "2016", "VE", "00283", "SC PILA", "45.91", "100"),
        line(160f, "2", "5", "752001", "VERDI Bea", "2016", "VE", "00283", "SC PILA", "48.02", "80"),
        line(170f, "6", "752002", "NERI Cleo", "2017", "VE", "00101", "SC AOSTA", "48.02", "80"),
        line(180f, "NON ARRIVATI...", "1"),
        line(190f, "7", "752003", "BIANCHI Dora", "2016", "VE", "00101", "SC AOSTA"),
        line(200f, "SQUALIFICATI...", "1"),
        line(210f, "8", "752004", "GIALLI Eva", "2017", "VE", "00101", "SC AOSTA", "PORTA N.22"),
        line(230f, "01-02-2026", "/", "Aosta"),
    ).flatten()

    @Test fun readsHeaderAndEveryRacerWithTiesAndNonFinishers() {
        val race = parseRaceResults(pdf)!!
        assertEquals("GRAND PRIX TEST", race.title)
        assertEquals("SLALOM SPECIALE", race.discipline)
        assertEquals("Pila", race.place)
        assertEquals(LocalDate.of(2026, 2, 1), race.date)
        val r = race.results
        assertEquals(listOf("ROSSI Anna", "VERDI Bea", "NERI Cleo", "BIANCHI Dora", "GIALLI Eva"), r.map { it.name })
        assertEquals(listOf(1, 2, 2, null, null), r.map { it.position }) // NERI ties VERDI: no placing printed
        assertEquals(listOf(3, 5, 6, 7, 8), r.map { it.bib })
        assertEquals(listOf(RaceStatus.Finished, RaceStatus.Finished, RaceStatus.Finished, RaceStatus.DidNotFinish, RaceStatus.Disqualified), r.map { it.status })
        assertEquals("45.91", r[0].time)
        assertEquals(100, r[0].points)
        assertEquals("SC PILA", r[0].club)
        assertEquals(2016, r[0].year)
        assertEquals("PORTA N.22", r[4].note)
        assertEquals("BABY - FEMMINILE", r[0].category)
    }

    @Test fun aPdfWithoutResultsIsNotARace() {
        assertNull(parseRaceResults(line(60f, "Just a letter", "nothing else")))
    }

    @Test fun squadNamesMatchResultsInAnyOrderCaseAccentsAndSplitWords() {
        assert(nameKey("DAL PRA Nora") in squadKeys("Nora Dal Pra"))
        assert(nameKey("PIE' Teo") in squadKeys("Teo Piè"))
        assert(nameKey("MONTELLO Lucre zia") in squadKeys("Lucrezia Montello")) // a photo split the word
        assert(nameKey("ROSSI Anna") !in squadKeys("Anna Rossetti"))
    }

    @Test fun timesAndPointsHoweverTheyWereRead() {
        assertEquals("45.91" to 100, timeAndPoints(listOf("45.91", "100")))
        assertEquals("47.18" to 40, timeAndPoints(listOf("47.", "18", "40")))
        assertEquals("46.67" to 50, timeAndPoints(listOf("46", "67", "50"))) // the dot lost
        assertEquals("1'03.34" to 8, timeAndPoints(listOf("1'03.34", "8")))
        assertEquals("1'00.23" to null, timeAndPoints(listOf("1", "00", "23")))
        assertEquals("1'03.34" to 8, timeAndPoints(listOf("1", "0334", "8"))) // seconds and hundredths run together
        assertEquals("1'00.23" to null, timeAndPoints(listOf("100", "23"))) // the minute's mark lost
        assertEquals("36.44" to 24, timeAndPoints(listOf("036", "44", "24"))) // a stray 0 in front
        assertEquals("" to null, timeAndPoints(emptyList()))
    }

    @Test fun photoWordsAreReadLikeAPdf() {
        // A photo: one glyph per recognised word, a name split in two, the time's dot lost, the bib and code joined.
        fun words(y: Float, vararg w: String) = w.mapIndexed { i, t -> Glyph(1, 10f + i * 30f, y, 20f, t, word = true) }
        val race = parseRaceResults(
            words(10f, "SLALOM", "GIGANTE") + words(30f, "BA", "BY", "-", "FEM", "MINILE") +
                words(40f, "1", "14", "730501", "NEVE", "Valenti", "na", "2016", "VE", "00459", "SC", "VAL", "BIOIS", "35", "95", "100") +
                words(50f, "16", "727074", "PRATI", "Nina", "2016", "VE", "03319", "ZOLDO", "SKI", "TEAM", "PORTA", "N38"),
            fromPhoto = true,
        )!!
        val (a, b) = race.results
        assertEquals("BABY - FEMMINILE", a.category)
        assertEquals(listOf(1, 14, 2016), listOf(a.position, a.bib, a.year))
        assertEquals("NEVE Valentina", a.name)
        assertEquals("SC VAL BIOIS", a.club)
        assertEquals("35.95" to 100, a.time to a.points)
        assertEquals(listOf(null, 16), listOf(b.position, b.bib))
        assertEquals("ZOLDO SKI TEAM", b.club)
        assertEquals("PORTA N38", b.note)
        assertEquals(RaceStatus.DidNotFinish, b.status) // no section header seen: no time means not arrived
    }

    @Test fun standingsAddUpPointsPerCategoryAcrossRaces() {
        val rows = listOf(
            CircuitResult(1, "BABY - FEMMINILE", "ROSSI Anna", 2016, "SC", 100, 1),
            CircuitResult(1, "BABY - FEMMINILE", "VERDI Bea", 2016, "SC", 80, 2),
            CircuitResult(2, "Baby - Femminile", "VERDI Bea", 2016, "SC", 100, 1),
            CircuitResult(2, "BABY - FEMMINILE", "Anna Rossi", 2016, "SC", null, null), // didn't finish: no points, still a race
            CircuitResult(2, "BABY - MASCHILE", "NERI Ugo", 2016, "SC", 100, 1),
        )
        val s = circuitStandings(rows)
        assertEquals(2, s.size)
        assertEquals(listOf("VERDI Bea" to 180, "Anna Rossi" to 100), s[0].rows.map { it.name to it.points })
        assertEquals(listOf(2, 2), s[0].rows.map { it.races })
        assertEquals(1, s[0].rows[0].best)
    }

    @Test fun aPhotoHeadingWithAStrayNumberIsStillAHeadingAndAStrayLetterIsDropped() {
        fun words(y: Float, vararg w: String) = w.mapIndexed { i, t -> Glyph(1, 10f + i * 30f, y, 20f, t, word = true) }
        val race = parseRaceResults(
            words(10f, "SLALOM") + words(20f, "BABY", "-", "FEMMINILE") +
                words(30f, "1", "14", "730501", "NEVE", "Anna", "2016", "VE", "00459", "SC", "PILA", "35", "95", "100") +
                words(40f, "1", "CUC", "CIOLI", "-", "MASCHILE") +
                words(50f, "N", "15", "152", "705958", "ROSSI", "Elia", "2015", "VE", "00101", "SC", "PILA", "37.", "71", "16"),
            fromPhoto = true,
        )!!
        assertEquals(listOf("BABY - FEMMINILE", "CUCCIOLI - MASCHILE"), race.results.map { it.category })
        assertEquals(152, race.results[1].bib) // "N" dropped: the bib is still found
        assertEquals(1, race.results[1].position) // first of its category, whatever the photo read
    }

    @Test fun photosPickedOutOfOrderAreReadInTheSheetsPageOrder() {
        fun words(page: Int, y: Float, vararg w: String) = w.mapIndexed { i, t -> Glyph(page, 10f + i * 30f, y, 20f, t, word = true) }
        // Photo 1 is the sheet's page 2: its first row carries on page 1's category.
        val race = parseRaceResults(
            words(1, 10f, "2", "35", "719878", "VERDI", "Bea", "2016", "VE", "00613", "SC", "PILA", "41.", "74", "80") + words(1, 90f, "S8/", "2") +
                words(2, 10f, "SLALOM") + words(2, 20f, "BABY", "-", "FEMMINILE") +
                words(2, 30f, "1", "14", "730501", "ROSSI", "Anna", "2016", "VE", "00459", "SC", "PILA", "35", "95", "100") + words(2, 90f, "S8/", "1"),
            fromPhoto = true,
        )!!
        assertEquals(listOf("ROSSI Anna", "VERDI Bea"), race.results.map { it.name })
        assertEquals(listOf("BABY - FEMMINILE", "BABY - FEMMINILE"), race.results.map { it.category })
        assertEquals(listOf(2, 1), race.pageOrder) // the 2nd photo is the sheet's page 1
    }

    @Test fun printShowingThroughFromTheBackDoesNotSpoilATime() {
        fun words(y: Float, vararg w: String) = w.mapIndexed { i, t -> Glyph(1, 10f + i * 30f, y, 20f, t, word = true) }
        val race = parseRaceResults(
            words(10f, "SLALOM") + words(20f, "BABY", "-", "MASCHILE") +
                words(30f, "1", "134", "726749", "ROSSI", "Ugo", "2015", "VE", "00101", "SC", "VAL", "BIOIS", "hOl36", "68", "100") +
                words(40f, "2", "148", "711871", "NERI", "Leo", "2015", "VE", "00101", "GTBELL1", "bO38", "31", "80"),
            fromPhoto = true,
        )!!
        assertEquals(listOf("SC VAL BIOIS", "GTBELL1"), race.results.map { it.club })
        assertEquals(listOf("36.68", "38.31"), race.results.map { it.time })
    }

    @Test fun oneYearIsRankedAgainAmongItselfWithCupPoints() {
        assertEquals(listOf(1, 2, 2, 4, null), yearRanks(listOf(3, 5, 5, 9, null)))
        fun r(race: Long, name: String, year: Int, pos: Int?) = CircuitResult(race, "Baby - Maschile", name, year, "", 0, pos)
        val y2019 = forYear(listOf(r(1, "A", 2018, 1), r(1, "B", 2019, 2), r(1, "C", 2019, 4), r(2, "C", 2019, 1), r(2, "B", 2019, null)), 2019)
        // B was 2nd overall, 1st of 2019: 100; C 80 then 100 (1st in race 2); B no points in race 2.
        val rows = circuitStandings(y2019).single().rows
        assertEquals(listOf("C" to 180, "B" to 100), rows.map { it.name to it.points })
    }

    @Test fun aPhotosStraySpacesInNamesAndClubsAreMended() {
        assertEquals("NEVE Valentina", joinPieces("NEVE Valen ti na"))
        assertEquals("ABETE Federico", joinPieces("A BETE Fede rico"))
        assertEquals("DE SASSI Marta", joinPieces("DE SASSI Mar ta"))
        assertEquals("PALUDI VALLESELLA Piero", joinPieces("PALUDI VALLESELLA Piero"))
        fun r(club: String) = ParsedResult("B", 1, 1, "X", 2016, club, "30.00", 100, RaceStatus.Finished)
        // Even when most rows were split: the recognizer splits words, it rarely joins them.
        assertEquals(listOf("SC FELTRE", "SC FELTRE", "SC FELTRE"), mendPhotoText(listOf(r("SC FELT RE"), r("SC FELT RE"), r("SC FELTRE"))).map { it.club })
        assertEquals(listOf("SC VAL BIOIS", "SC VAL BIOIS"), mendPhotoText(listOf(r("SC VAL BIO1S"), r("SC VAL BIOIS"))).map { it.club })
    }

    @Test fun aRowACurledPhotoBrokeInTwoLinesIsJoined() {
        fun words(y: Float, vararg w: String) = w.mapIndexed { i, t -> Glyph(1, 10f + i * 30f, y, 20f, t, word = true) }
        val race = parseRaceResults(
            words(10f, "SLALOM") + words(20f, "CUCCIOLI", "-", "MASCHILE") + words(25f, "NON", "ARRIVATI", "5") +
                words(30f, "2014", "VE", "01055", "SC", "TRICHIANA") + words(40f, "158", "6667", "41", "PINI", "Matteo"),
            fromPhoto = true,
        )!!
        val r = race.results.single()
        assertEquals(listOf("PINI Matteo", "SC TRICHIANA", "158"), listOf(r.name, r.club, r.bib.toString()))
        assertEquals(RaceStatus.DidNotFinish, r.status)
    }

    @Test fun aHeadingWithAPhotosStrayLettersIsTidied() {
        assertEquals("CUCCIOLI - MASCHILE", tidyCategory("CUCCIOLI - MAsCHILEbieh"))
    }

    @Test fun aPhotosPlacingsRunInOrderAndPointsFollowTheCupTable() {
        fun r(pos: Int?, time: String, pts: Int?) = ParsedResult("B", pos, 1, "X", 2016, "", time, pts, RaceStatus.Finished)
        val mended = mendPhotoNumbers(
            listOf(r(null, "30.00", 100), r(2, "31.00", 80), r(3, "32.00", 60), r(3, "32.00", 60), r(1, "33.00", 4), r(7, "34.00", 36)),
        )
        // Missed 1st filled in; the tie shares 3rd; "1" (OCR for 5) becomes 5; a jump to 7 (a lost row) is believed.
        assertEquals(listOf(1, 2, 3, 3, 5, 7), mended.map { it.position })
        assertEquals(listOf(100, 80, 60, 60, 45, 36), mended.map { it.points })
    }

    @Test fun sentenceCaseKeepsTheDash() {
        assertEquals("Super baby - Femminile", sentenceCase("SUPER BABY - FEMMINILE"))
    }
}
