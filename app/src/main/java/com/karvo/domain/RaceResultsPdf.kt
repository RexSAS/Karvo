package com.karvo.domain

import java.text.Normalizer
import java.time.LocalDate

/*
 * Official race results ("classifica") PDFs, as timing services hand them to trainers after a race: a header (race
 * title, place, date, discipline), then per category ("BABY - FEMMINILE") the finishers with placing, bib, FISI code,
 * name, year, committee, club code, club, time and circuit points, then who didn't start, didn't finish or was
 * disqualified. Their text comes out with stray spaces inside words, so it's rebuilt from where each glyph sits:
 * a small gap is the same word, a word-sized gap a space, a wide gap (or a non-printing separator glyph) a new column.
 */

/**
 * One drawn character of a PDF page, in PDF points (y grows downwards). From a photo it's a whole recognised [word],
 * its size scaled to a PDF's, so two words are always at least a space apart.
 */
data class Glyph(val page: Int, val x: Float, val y: Float, val width: Float, val text: String, val word: Boolean = false)

/** How a racer's race ended. Stored as its ordinal: only add at the end. */
enum class RaceStatus { Finished, DidNotStart, DidNotFinish, Disqualified }

data class ParsedResult(
    val category: String,
    val position: Int?,
    val bib: Int?,
    val name: String,
    val year: Int?,
    val club: String,
    val time: String,
    val points: Int?,
    val status: RaceStatus,
    /** E.g. "PORTA N.22", the gate a disqualified racer missed. */
    val note: String = "",
)

/** [pageOrder]: for photos, which one (1 = first given) is the sheet's page 1, 2 …; empty for a PDF. */
data class ParsedRace(val title: String, val discipline: String, val place: String, val date: LocalDate?, val results: List<ParsedResult>, val pageOrder: List<Int> = emptyList())

private const val SPACE_GAP = 2.5f // pt: wider than letters' own spacing, narrower than a space
private const val COLUMN_GAP = 6f // pt: wider than a space
private const val SAME_LINE = 2f // pt of baseline difference

/** The lines of every page, top to bottom, each as its columns. */
internal fun glyphLines(glyphs: List<Glyph>, sameLine: Float = SAME_LINE): List<List<String>> = glyphs.groupBy { it.page }.toSortedMap().values.flatMap { page ->
    val rows = mutableListOf<MutableList<Glyph>>()
    page.sortedBy { it.y }.forEach { g -> rows.lastOrNull()?.takeIf { g.y - it.first().y < sameLine }?.add(g) ?: rows.add(mutableListOf(g)) }
    rows.map { row ->
        val fields = mutableListOf<String>()
        val cur = StringBuilder()
        var end: Float? = null
        fun close() { if (cur.isNotBlank()) fields += cur.toString().trim(); cur.clear(); end = null }
        for (g in row.sortedBy { it.x }) {
            val c = g.text
            if (c.isBlank()) continue // spaces are judged by the gaps, the PDF's own are unreliable
            if (c.any { it == '�' || Character.isISOControl(it) || Character.getType(it) == Character.PRIVATE_USE.toInt() }) { close(); continue }
            // A photo's word is a field of its own: its gaps say little (a word split in two and two words look alike).
            if (g.word) { close(); cur.append(c); close(); continue }
            end?.let { e ->
                val gap = g.x - e
                if (gap > COLUMN_GAP) close() else if (gap > SPACE_GAP) cur.append(' ')
            }
            cur.append(c)
            end = g.x + g.width
        }
        close()
        fields
    }.filter { it.isNotEmpty() }
}

private val YEAR = Regex("""(19|20)\d{2}""")
private val DIGITS = Regex("""\d+""")
// "BABY - FEMMINILE", also with the spaces a photo adds ("FEM MINILE"): checked with the spaces taken out.
private val CATEGORY = Regex("""^[\p{L}']+-(MASCHIL|FEMMINIL|MASCHI|FEMMIN)\p{L}*$""", RegexOption.IGNORE_CASE)
private val DATE = Regex("""\b(\d{1,2})[-/.](\d{1,2})[-/.](\d{4})\b""")
private val DISCIPLINES = listOf("SLALOM", "GIGANTE", "SUPER", "DISCESA", "PARALLELO", "COMBINATA", "CROSS")

/** A recognised word that should be a number but has O for 0 or I/l for 1 ("1O" → "10"); else as it is. */
internal fun ocrDigits(field: String): String {
    // Q for 0 only in short numbers ("4Q"): a longer word with a Q is a word.
    val zeros = if (field.length <= 3) "OoQ" else "Oo"
    if (field.none(Char::isDigit) || field.any { !it.isDigit() && it !in zeros && it !in "Il|.,' " }) return field
    return field.map { when (it) { in zeros -> '0'; 'I', 'l', '|' -> '1'; else -> it } }.joinToString("")
}

/**
 * Reads a results PDF's glyphs, or a photo's words ([fromPhoto]: their rows already pieced together, and their small
 * numbers double-checked, see [mendPhotoNumbers]); null when it doesn't look like one (no result rows).
 */
fun parseRaceResults(glyphs: List<Glyph>, fromPhoto: Boolean = false): ParsedRace? {
    val sameLine = if (fromPhoto) 3.5f else SAME_LINE
    val pageOrder = if (fromPhoto) photoOrder(glyphs, sameLine) else emptyList()
    val ordered = if (fromPhoto) glyphs.groupBy { it.page }.let { byPhoto -> pageOrder.flatMapIndexed { i, photo -> byPhoto.getValue(photo).map { it.copy(page = i + 1) } } } else glyphs
    val lines = glyphLines(ordered, sameLine).map { f -> f.map { ocrDigits(it.replace(',', '.').replace('’', '\'')) } }
    val headerEnd = lines.indexOfFirst { f -> f.any { it.startsWith("Codex") || it.startsWith("POS") } }.takeIf { it > 0 } ?: minOf(4, lines.size)
    val header = lines.take(headerEnd).map { it.joinToString(" ") }
    // The discipline's line ("SLALOM SPECIALE"); the title is two lines above it (a circuit's own line between), or the first.
    val disciplineAt = lines.take(headerEnd).indexOfFirst { f -> f.any { h -> DISCIPLINES.any { h.uppercase().replace(" ", "").contains(it) } } }
    // Its word and the capitals after it ("SLALOM SPECIALE"), not what else a photo caught on that line.
    val discipline = lines.getOrNull(disciplineAt)?.let { f ->
        val at = f.indexOfFirst { h -> DISCIPLINES.any { h.uppercase().replace(" ", "").contains(it) } }
        (listOf(f[at]) + f.drop(at + 1).takeWhile { w -> w.all { it.isUpperCase() || it == ' ' } }).joinToString(" ")
    }.orEmpty()
    val title = (if (disciplineAt >= 2) lines[disciplineAt - 2] else lines.firstOrNull()).orEmpty().joinToString(" ")
    // "LOCALITA' | Nevegal", or as a photo reads it, "LOCALTA' Nevegal".
    val place = lines.firstOrNull { it.first().uppercase().startsWith("LOCAL") }?.let { f ->
        f.first().substringAfter(' ', "").ifEmpty { f.getOrNull(1).orEmpty() }
    }.orEmpty()
    // The footer's day (01-02-2026) or the header's (1/ 2/2026).
    val date = lines.asSequence().map { it.joinToString(" ").replace(" ", "") }.firstNotNullOfOrNull { DATE.find(it) }?.let { m ->
        runCatching { LocalDate.of(m.groupValues[3].toInt(), m.groupValues[2].toInt(), m.groupValues[1].toInt()) }.getOrNull()
    }

    val results = mutableListOf<ParsedResult>()
    var category = ""
    var status = RaceStatus.Finished
    var leftover: List<String>? = null
    for (f in lines) {
        val joined = f.joinToString(" ")
        val tight = joined.uppercase().replace(" ", "")
        when {
            // A heading; in a photo a stray number from the row below may cling to it ("1 CUC CIOLI - MASCHILE").
            isCategory(f) -> { category = tidyCategory(f.flatMap { it.split(' ') }.filterNot { w -> w.all(Char::isDigit) }.joinToString(" ")); status = RaceStatus.Finished; continue }
            tight.startsWith("NONPARTIT") -> { status = RaceStatus.DidNotStart; continue }
            tight.startsWith("NONARRIVAT") -> { status = RaceStatus.DidNotFinish; continue }
            tight.startsWith("SQUALIFICAT") -> { status = RaceStatus.Disqualified; continue }
        }
        if (category.isEmpty()) { leftover = null; continue }
        // A photo's curled page may break a row in two lines, in either order: two neighbouring halves make one row.
        val row = resultRow(f, category, status)
            ?: leftover?.takeIf { fromPhoto }?.let { prev -> resultRow(prev + f, category, status) ?: resultRow(f + prev, category, status) }
        leftover = if (row == null) f else null
        row?.let { r ->
            // No placing on a finisher: a tie (same time as above, same placing), or one a photo didn't catch (the next).
            val above = results.lastOrNull { it.category == category && it.position != null }
            results += if (r.status == RaceStatus.Finished && r.position == null && r.time.isNotEmpty() && above != null) {
                r.copy(position = if (above.time == r.time) above.position else above.position!! + 1)
            } else r
        }
    }
    if (results.isEmpty()) return null
    return ParsedRace(title, discipline, place, date, if (fromPhoto) mendPhotoText(mendPhotoNumbers(results)) else results, pageOrder)
}

/** A racer's row: [placing,] bib, code, name, year, committee, club code, club, [time, points | note]. */
private fun resultRow(fields: List<String>, category: String, status: RaceStatus): ParsedResult? {
    // Words, whatever columns they came in: a PDF's "3 752642" or "45. 91" and a photo's single words alike.
    // A photo may catch a stray letter or two before the row's first number ("N 15 152 …").
    val f = fields.flatMap { it.split(' ') }.filter { it.isNotEmpty() }.let { w ->
        val first = w.indexOfFirst { it.all(Char::isDigit) }
        if (first in 1..2 && w.take(first).all { it.length <= 2 && it.none(Char::isDigit) }) w.drop(first) else w
    }
    val yearAt = f.indices.firstOrNull { i -> i >= 2 && YEAR.matches(f[i]) && f.subList(0, i).any { s -> s.any(Char::isLetter) } } ?: return null
    // The name: the words before the year, back to the numbers.
    val nameEnd = (yearAt - 1 downTo 0).first { f[it].any(Char::isLetter) }
    var nameStart = nameEnd
    while (nameStart > 0 && f[nameStart - 1].any(Char::isLetter)) nameStart--
    val numbers = f.subList(0, nameStart)
    if (numbers.isEmpty() || !numbers.all { DIGITS.matches(it) }) return null
    // Placing and bib, then the FISI code (4+ digits, which a photo may split, "68 1653"). Who didn't start, finish or
    // was disqualified has no placing: their first number is the bib. A finisher's are placing and bib, or just the
    // bib when the placing is a tie's blank (or a photo missed it).
    val codeAt = numbers.indexOfFirst { it.length >= 4 }.takeIf { it >= 0 } ?: numbers.size
    val lead = numbers.subList(0, codeAt)
    val placed = status == RaceStatus.Finished && lead.size >= 2
    val position = if (placed) lead[0].toInt() else null
    // The bib follows the placing; a photo may put a stray digit before it ("1 1 155") or split the code after it
    // ("35 71 9878"): a lone digit followed by a 3-digit number is the stray.
    val afterPlace = if (placed) lead.drop(1) else lead
    val bib = afterPlace.withIndex().firstOrNull { (i, w) -> !(w.length == 1 && (afterPlace.getOrNull(i + 1)?.length ?: 0) >= 3) }?.value?.toInt()
    // After the year: the committee (VE), the club code, the club's words, then time and points or a note.
    var i = yearAt + 1
    if (i < f.size && f[i].length <= 3 && f[i].all(Char::isLetter)) i++
    while (i < f.size && f[i].all(Char::isDigit)) i++
    val clubStart = i
    // The club's words end at the time: a word with two digits or more ("GTBELL1" is a club, "hOl36" a time with
    // print from the sheet's back showing through).
    while (i < f.size && f[i].any(Char::isLetter) && f[i].count(Char::isDigit) < 2 && !f[i].uppercase().startsWith("PORTA")) i++
    val club = f.subList(clubStart, i).joinToString(" ")
    val rest = f.drop(i)
    val noteAt = rest.indexOfFirst { s -> s.any(Char::isLetter) && s.count(Char::isDigit) < 2 }
    val note = if (noteAt >= 0) rest.drop(noteAt).joinToString(" ") else ""
    // Of a number with stray letters stuck in front ("bO38"), its digits at the end.
    val numbersAfter = (if (noteAt >= 0) rest.take(noteAt) else rest).map { w -> if (w.any(Char::isLetter)) Regex("""[\d.']+$""").find(w)?.value ?: w else w }
    val (time, points) = timeAndPoints(numbersAfter)
    val finalStatus = if (status == RaceStatus.Finished && time.isEmpty()) RaceStatus.DidNotFinish else status
    return ParsedResult(category, position, bib, f.subList(nameStart, nameEnd + 1).joinToString(" "), f[yearAt].toInt(), club, time, points, finalStatus, note)
}

/**
 * The time and points from the numbers after the club, however they were read: "45.91 100", "47. 18 40", "46 67 50"
 * (a photo lost the dot), "1'03.34 8", "1 03 34" (a minute: one digit, then two and two).
 */
internal fun timeAndPoints(words: List<String>): Pair<String, Int?> {
    val g = words.flatMap { it.split('.', '\'', '’') }.filter { it.isNotEmpty() && it.all(Char::isDigit) }
        // A stray 0 before the seconds ("036", "O38" read as "038"): a time never starts so.
        .let { g -> if (g.firstOrNull()?.let { it.length == 3 && it[0] == '0' } == true) listOf(g[0].drop(1)) + g.drop(1) else g }
    return when {
        // "1 0334": a minute, then seconds and hundredths run together.
        g.size >= 2 && g[0].length == 1 && g[1].length == 4 -> "${g[0]}'${g[1].take(2)}.${g[1].drop(2)}" to g.getOrNull(2)?.toIntOrNull()
        // "100 23": the minute's mark lost, "1'00.23".
        g.size >= 2 && g[0].length == 3 && g[0][0] in "12" && g[1].length == 2 && g[0].drop(1).toInt() < 60 ->
            "${g[0][0]}'${g[0].drop(1)}.${g[1]}" to g.getOrNull(2)?.toIntOrNull()
        g.size >= 3 && g[0].length == 1 && g[1].length == 2 && g[2].length == 2 && g[1].toInt() < 60 -> "${g[0]}'${g[1]}.${g[2]}" to g.getOrNull(3)?.toIntOrNull()
        g.size >= 2 && g[0].length <= 2 && g[1].length == 2 -> "${g[0]}.${g[1]}" to g.getOrNull(2)?.toIntOrNull()
        else -> "" to null
    }
}

/** The World Cup points table most circuits use: 1st 100, 2nd 80 … 30th 1. */
val CUP_POINTS = listOf(100, 80, 60, 50, 45, 40, 36, 32, 29, 26, 24, 22, 20, 18, 16, 15, 14, 13, 12, 11, 10, 9, 8, 7, 6, 5, 4, 3, 2, 1)

fun cupPoints(position: Int?): Int? = position?.let { CUP_POINTS.getOrNull(it - 1) }

/**
 * A photo's placings and points, checked against what results always obey. Finishers' placings run in order (a tie
 * shares one, the next skips): one that doesn't fit (OCR read "11" as "1", or missed it) becomes the expected one,
 * though a jump of a place or two is believed (a row the photo lost). If the race's points follow the cup table, each
 * finisher's points are the table's for their placing (OCR reads "10" as "1 0", "26" as "2€").
 */
internal fun mendPhotoNumbers(results: List<ParsedResult>): List<ParsedResult> {
    val placed = results.groupBy { it.category }.values.flatMap { rows ->
        var before = 0
        var prev: ParsedResult? = null
        rows.map { r ->
            if (r.status != RaceStatus.Finished) return@map r
            val expected = if (prev != null && prev!!.time == r.time) prev!!.position ?: (before + 1) else before + 1
            val pos = r.position?.takeIf { it in expected..expected + 2 } ?: expected
            before = maxOf(before, pos - 1) + 1
            r.copy(position = pos).also { prev = it }
        }
    }
    val read = placed.filter { it.points != null && it.position != null }
    val cup = read.isNotEmpty() && read.count { it.points == cupPoints(it.position) } * 10 >= read.size * 7
    return if (!cup) placed else placed.map { r -> if (r.status == RaceStatus.Finished) r.copy(points = cupPoints(r.position)) else r }
}

/** A category heading: words only (a stray one- or two-digit number aside), ending in a sex. */
private fun isCategory(f: List<String>): Boolean {
    val words = f.flatMap { it.split(' ') }.filter { it.isNotEmpty() }
    if (words.any { w -> w.any(Char::isDigit) && !(w.length <= 2 && w.all(Char::isDigit)) }) return false
    return CATEGORY.matches(words.filterNot { w -> w.all(Char::isDigit) }.joinToString(""))
}

// The sheet's own page number, as its footer prints it: "S8/ 4", "Pag. 2", "Pagina 2 di 5".
private val PAGE_MARK = Regex("""(?i)(?:\bS\d+\s*/\s*|\bpag(?:ina)?\.?\s*)(\d{1,2})\b""")

/** What a photo's page shows at its edges, to find which page follows which. */
private class PageEnds(val hasHeader: Boolean, val firstPlace: Int?, val startsPlaced: Boolean, val lastPlace: Int?, val endsInTail: Boolean, val mark: Int?)

private fun pageEnds(lines: List<List<String>>): PageEnds {
    var hasHeader = false
    var firstPlace: Int? = null
    var startsPlaced = false
    var seenAny = false
    var lastPlace: Int? = null
    var tail = false
    var mark: Int? = null
    for (f in lines) {
        val joined = f.joinToString(" ")
        val tight = joined.uppercase().replace(" ", "")
        if (mark == null) mark = PAGE_MARK.find(joined)?.groupValues?.get(1)?.toInt()
        if (tight.startsWith("CODEX") || tight.startsWith("GIURIA")) hasHeader = true
        when {
            isCategory(f) -> { seenAny = true; tail = false; lastPlace = null }
            tight.startsWith("NONPARTIT") || tight.startsWith("NONARRIVAT") || tight.startsWith("SQUALIFICAT") || tight.startsWith("ISCRITT") -> { seenAny = true; tail = true }
            else -> resultRow(f, "?", RaceStatus.Finished)?.let { r ->
                if (!seenAny) { seenAny = true; startsPlaced = r.position != null; firstPlace = r.position }
                if (!tail && r.position != null) lastPlace = r.position
            }
        }
    }
    return PageEnds(hasHeader, firstPlace, startsPlaced, lastPlace, tail, mark)
}

/**
 * The photos' numbers in the sheet's order (photos picked in any order put back in it): a page carries on the category of the one before it, so the
 * order matters. Like a person would: the page with the race's header first, then each time the page that carries on
 * where the last one stopped (placing 21 after 20; unplaced rows after a list of who didn't finish). The page number
 * printed in the footer only helps: a photo can misread it, or not read it at all.
 */
internal fun photoOrder(glyphs: List<Glyph>, sameLine: Float): List<Int> {
    val byPhoto = glyphs.groupBy { it.page }
    if (byPhoto.size < 2) return byPhoto.keys.sorted()
    val ends = byPhoto.mapValues { (_, g) -> pageEnds(glyphLines(g, sameLine)) }
    val left = byPhoto.keys.sorted().toMutableList()
    val order = mutableListOf<Int>()
    fun markScore(photo: Int) = when (ends.getValue(photo).mark) { null -> 0; order.size + 1 -> 3; else -> -3 }
    while (left.isNotEmpty()) {
        val prev = order.lastOrNull()?.let { ends.getValue(it) }
        val next = left.maxBy { photo ->
            val e = ends.getValue(photo)
            val follows = when {
                prev == null -> if (e.hasHeader) 10 else 0
                prev.endsInTail -> if (!e.startsPlaced) 10 else -10
                prev.lastPlace != null && e.firstPlace != null -> if (e.firstPlace in prev.lastPlace + 1..prev.lastPlace + 2) 10 else -10
                else -> 0
            }
            follows + markScore(photo) - left.indexOf(photo) * 0.01 // still equal: as picked
        }
        order += next
        left -= next
    }
    return order
}

/**
 * A photo's names and clubs without the recognizer's stray spaces. A name's words start with a capital (surname in
 * capitals, "Valentina"), so a piece in small letters belongs to the word before ("Valen ti na" → "Valentina"), and so
 * does a lone capital before a capital word ("A BETE"). A club is on many rows: its best-read spelling is everyone's
 * ("SC FELT RE", "SC VAL BIO1S" → "SC FELTRE", "SC VAL BIOIS").
 */
internal fun mendPhotoText(results: List<ParsedResult>): List<ParsedResult> {
    fun key(club: String) = club.uppercase().replace(" ", "").replace('1', 'I').replace('0', 'O')
    // The recognizer splits words far more often than it joins them, and reads I as 1: fewest digits, then fewest
    // spaces, then most rows.
    val clubs = results.groupBy { key(it.club) }.mapValues { (_, rows) ->
        rows.groupingBy { it.club }.eachCount().entries
            .sortedWith(compareBy<Map.Entry<String, Int>>({ e -> e.key.count(Char::isDigit) }, { e -> e.key.count { it == ' ' } }, { e -> -e.value }))
            .first().key
    }
    return results.map { r -> r.copy(name = joinPieces(r.name), club = clubs[key(r.club)] ?: r.club) }
}

internal fun joinPieces(name: String): String = name.split(' ').filter { it.isNotEmpty() }.fold(mutableListOf<String>()) { words, w ->
    val last = words.lastOrNull()
    when {
        last != null && w[0].isLowerCase() -> words[words.size - 1] = last + w
        last != null && last.length == 1 && last[0].isUpperCase() && w.all { it.isUpperCase() || !it.isLetter() } -> words[words.size - 1] = last + w
        else -> words += w
    }
    words
}.joinToString(" ")

/** FISI's age groups and sexes, to mend a category a photo split ("SUP ER BABY - FEM MINILE" → "SUPER BABY - FEMMINILE"). */
private val CATEGORY_WORDS = listOf(
    "SUPER BABY", "BABY", "CUCCIOLI", "RAGAZZI", "ALLIEVI", "ASPIRANTI", "GIOVANI", "SENIOR", "MASTER", "CHILDREN", "PULCINI",
    "FEMMINILE", "MASCHILE",
).associateBy { it.replace(" ", "") }

internal fun tidyCategory(category: String): String =
    category.split("-").joinToString(" - ") { part ->
        val tight = part.uppercase().replace(" ", "")
        // Known as it is, or followed by a photo's stray letters ("MAsCHILEbieh").
        CATEGORY_WORDS[tight] ?: CATEGORY_WORDS.entries.firstOrNull { tight.startsWith(it.key) }?.value ?: part.trim()
    }

private fun words(name: String): List<String> =
    Normalizer.normalize(name, Normalizer.Form.NFD).replace(Regex("""\p{M}+"""), "").lowercase()
        .replace(Regex("""['’`]"""), "").split(Regex("""[^\p{L}\p{N}]+""")).filter { it.isNotEmpty() }

/**
 * A results name reduced to compare: its letters in order, lowercase, no accents, apostrophes or spaces, so a photo's
 * "MONTELLO Lucre zia" is the PDF's "MONTELLO Lucrezia".
 */
fun nameKey(name: String): String = words(name).joinToString("")

/**
 * Every [nameKey] a squad member's name can appear as in results: their words in any order ("Nora Dal Pra" is
 * "DAL PRA Nora").
 */
fun squadKeys(name: String): Set<String> {
    val w = words(name).take(5) // 5! orders at most
    fun orders(rest: List<String>): List<List<String>> =
        if (rest.size <= 1) listOf(rest) else rest.indices.flatMap { i -> orders(rest.filterIndexed { j, _ -> j != i }).map { listOf(rest[i]) + it } }
    return orders(w).mapTo(HashSet()) { it.joinToString("") }
}

/** A category reduced to compare across races ("SUPERBABY - FEMMINILE" = "SUPER BABY - FEMMINILE"). */
fun categoryKey(category: String): String = category.uppercase().replace(Regex("""[^\p{L}]"""), "")

/** "SUPER BABY - FEMMINILE" → "Super baby - Femminile"; also for titles and places. */
fun sentenceCase(s: String): String =
    s.trim().split(" - ").joinToString(" - ") { part -> part.lowercase().replaceFirstChar { it.titlecase() } }

/** One racer's line in a circuit's standings. */
data class Standing(val name: String, val year: Int?, val club: String, val points: Int, val races: Int, val best: Int?)

/** A category of a circuit's standings: everyone with their points summed over the races, most points first. */
data class StandingsCategory(val category: String, val rows: List<Standing>)

/** One result as the standings need it, from any race of the circuit. */
data class CircuitResult(val raceId: Long, val category: String, val name: String, val year: Int?, val club: String, val points: Int?, val position: Int?)

/**
 * Placings among one year's racers only, from their placings overall (in order): 1, 2, 3 …, a tie sharing one and
 * the next skipping. Null for who has no placing (didn't finish).
 */
fun yearRanks(positions: List<Int?>): List<Int?> {
    var counted = 0
    var lastPos: Int? = null
    var lastRank = 0
    return positions.map { p ->
        if (p == null) return@map null
        counted++
        if (p != lastPos) lastRank = counted
        lastPos = p
        lastRank
    }
}

/**
 * Only [year]'s racers, each race's category ranked again among them, with the cup table's points for that rank:
 * the standings of one year.
 */
fun forYear(results: List<CircuitResult>, year: Int): List<CircuitResult> =
    results.filter { it.year == year }.groupBy { it.raceId to categoryKey(it.category) }.values.flatMap { rows ->
        val sorted = rows.sortedBy { it.position ?: Int.MAX_VALUE }
        sorted.zip(yearRanks(sorted.map { it.position })) { r, rank -> r.copy(position = rank, points = cupPoints(rank)) }
    }

/**
 * The circuit's standings: per category, each racer (same name and year) with the points of all their races added
 * up; ties keep the better best placing first. Categories in the order they first appear.
 */
fun circuitStandings(results: List<CircuitResult>): List<StandingsCategory> =
    results.groupBy { categoryKey(it.category) }.values.map { inCategory ->
        // Same letters (any order, however a photo split them) and same year: the same racer.
        val rows = inCategory.groupBy { nameKey(it.name).toList().sorted().joinToString("") to it.year }.values.map { mine ->
            val latest = mine.last()
            Standing(latest.name, latest.year, latest.club, mine.sumOf { it.points ?: 0 }, mine.map { it.raceId }.distinct().size, mine.mapNotNull { it.position }.minOrNull())
        }.sortedWith(compareByDescending<Standing> { it.points }.thenBy { it.best ?: Int.MAX_VALUE }.thenBy { it.name })
        StandingsCategory(inCategory.first().category, rows)
    }

/** Who a result is, the way [circuitStandings] tells racers apart: same letters (in any order), same year. */
fun racerKey(name: String, year: Int?): Pair<String, Int?> = nameKey(name).toList().sorted().joinToString("") to year

/** One race on a racer's page: placing and points overall, and among the racers born the same year (cup points). */
data class RacerRace(val raceId: Long, val category: String, val position: Int?, val points: Int?, val yearRank: Int?, val yearPoints: Int?)

/** A racer's place in one circuit's standings: overall, and among their birth year. */
data class CircuitPlace(val circuit: String, val category: String, val rank: Int, val of: Int, val points: Int, val yearRank: Int?, val yearOf: Int, val yearPoints: Int?)

/** Ranks in standings order, ties (same points) sharing one: 1, 2, 2, 4. */
private fun standingRanks(rows: List<Standing>): List<Int> {
    var rank = 0
    return rows.mapIndexed { i, s -> if (i == 0 || s.points != rows[i - 1].points) rank = i + 1; rank }
}

/** [key]'s races among [results] (every race, oldest first as given), each with their placing among their birth year. */
fun racerRaces(results: List<CircuitResult>, key: Pair<String, Int?>): List<RacerRace> =
    results.filter { racerKey(it.name, it.year) == key }.map { r ->
        val year = r.year
        val inYear = if (year == null) null else forYear(results.filter { it.raceId == r.raceId && categoryKey(it.category) == categoryKey(r.category) }, year)
            .firstOrNull { racerKey(it.name, it.year) == key }
        RacerRace(r.raceId, r.category, r.position, r.points, inYear?.position, inYear?.points)
    }

/** [key]'s place in each circuit they raced in ([byCircuit]: each circuit's results, oldest race first), overall and among their year. */
fun circuitPlaces(byCircuit: Map<String, List<CircuitResult>>, key: Pair<String, Int?>): List<CircuitPlace> =
    byCircuit.mapNotNull { (circuit, results) ->
        val cat = circuitStandings(results).firstOrNull { c -> c.rows.any { racerKey(it.name, it.year) == key } } ?: return@mapNotNull null
        val i = cat.rows.indexOfFirst { racerKey(it.name, it.year) == key }
        val year = key.second
        val yearRows = if (year == null) emptyList() else
            circuitStandings(forYear(results.filter { categoryKey(it.category) == categoryKey(cat.category) }, year)).singleOrNull()?.rows.orEmpty()
        val j = yearRows.indexOfFirst { racerKey(it.name, it.year) == key }
        CircuitPlace(
            circuit, cat.category, standingRanks(cat.rows)[i], cat.rows.size, cat.rows[i].points,
            if (j < 0) null else standingRanks(yearRows)[j], yearRows.size, yearRows.getOrNull(j)?.points,
        )
    }
