package com.karvo.domain

import com.karvo.data.Lesson
import java.time.LocalDate
import java.time.format.DateTimeParseException

/** Header of files written before 2.1, without paid_on. */
private const val HEADER_V1 = "date,student,duration_minutes,duration_hours,notes"

/** Header of files written before 3.8, without rate. */
private const val HEADER_V2 = "$HEADER_V1,paid_on"

/** A backup/export file that can't be read; [line] is the 1-based line where the bad record starts. */
class BackupFormatException(val line: Int, message: String) : Exception("Line $line: $message")

/** One CSV record and the line it starts on. */
internal class CsvRecord(val line: Int, val fields: List<String>)

/** The file's tables: runs of records split at blank lines (the lessons first; with Racers, its tables follow). */
internal fun csvTables(text: String): List<List<CsvRecord>> {
    val tables = mutableListOf<MutableList<CsvRecord>>(mutableListOf())
    for (r in tokenize(text.removePrefix("\uFEFF"))) {
        if (r.fields.size == 1 && r.fields[0].isEmpty()) tables += mutableListOf<CsvRecord>() else tables.last() += r
    }
    return tables.filterIndexed { i, t -> i == 0 || t.isNotEmpty() }
}

/**
 * Reads lessons from a Karvo CSV (as written by [lessonsToCsv], optionally with a UTF-8 BOM). Files from
 * before 2.1 have no paid_on column; their lessons come back unpaid. [rateId] turns the rate column (a title) into
 * a rate id; files from before 3.8 have none, and their lessons come back on the default rate.
 * All-or-nothing: any invalid record throws [BackupFormatException]. Returned lessons have id 0.
 */
fun parseLessonsCsv(text: String, rateId: (String) -> Long? = { null }): List<Lesson> {
    val records = csvTables(text).first()
    val header = records.firstOrNull()
    val fieldCount = when (header?.fields?.joinToString(",")) {
        CSV_HEADER -> 7
        HEADER_V2 -> 6
        HEADER_V1 -> 5
        else -> throw BackupFormatException(1, "Not a Karvo file")
    }
    return records.drop(1).map { toLesson(it, fieldCount).copy(rateId = it.fields.getOrNull(6)?.takeIf(String::isNotBlank)?.let(rateId)) }
}

private fun toLesson(r: CsvRecord, fieldCount: Int): Lesson {
    if (r.fields.size != fieldCount) throw BackupFormatException(r.line, "Expected $fieldCount fields, found ${r.fields.size}")
    val (dateText, studentText, minutesText, _, notesText) = r.fields
    val paidText = r.fields.getOrNull(5).orEmpty()
    val date = try {
        LocalDate.parse(dateText)
    } catch (_: DateTimeParseException) {
        throw BackupFormatException(r.line, "Invalid date \"$dateText\"")
    }
    val student = studentText.trim()
    if (student.isEmpty()) throw BackupFormatException(r.line, "Missing student")
    val minutes = minutesText.toIntOrNull()
    if (minutes == null || minutes !in 1..MAX_DURATION_MINUTES) throw BackupFormatException(r.line, "Invalid duration \"$minutesText\"")
    val paidOn = if (paidText.isEmpty()) {
        null
    } else {
        try {
            LocalDate.parse(paidText)
        } catch (_: DateTimeParseException) {
            throw BackupFormatException(r.line, "Invalid paid date \"$paidText\"")
        }
    }
    return Lesson(date = date, durationMinutes = minutes, student = student, notes = notesText.trim().ifEmpty { null }, paidOn = paidOn)
}

/** RFC 4180 tokenizer: quoted fields may hold commas, doubled quotes and line breaks; CRLF, CR or LF end a record. */
private fun tokenize(text: String): List<CsvRecord> {
    val records = mutableListOf<CsvRecord>()
    val fields = mutableListOf<String>()
    val field = StringBuilder()
    var line = 1
    var recordLine = 1
    var inQuotes = false
    var i = 0

    fun endRecord() {
        fields += field.toString(); field.clear()
        records += CsvRecord(recordLine, fields.toList()); fields.clear()
    }

    while (i < text.length) {
        val c = text[i]
        if (inQuotes) {
            when {
                c == '"' && text.getOrNull(i + 1) == '"' -> { field.append('"'); i++ }
                c == '"' -> inQuotes = false
                else -> {
                    if (c == '\n' || (c == '\r' && text.getOrNull(i + 1) != '\n')) line++
                    field.append(c)
                }
            }
        } else {
            when (c) {
                '"' -> inQuotes = true
                ',' -> { fields += field.toString(); field.clear() }
                '\r', '\n' -> {
                    if (c == '\r' && text.getOrNull(i + 1) == '\n') i++
                    endRecord()
                    line++
                    recordLine = line
                }
                else -> field.append(c)
            }
        }
        i++
    }
    if (inQuotes) throw BackupFormatException(recordLine, "Unterminated quoted field")
    if (field.isNotEmpty() || fields.isNotEmpty()) endRecord()
    return records
}
