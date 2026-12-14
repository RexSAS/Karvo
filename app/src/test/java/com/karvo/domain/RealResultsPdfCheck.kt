package com.karvo.domain

import com.karvo.data.readGlyphs
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** Reads a real results PDF when KARVO_RESULTS_PDF names one (they hold children's names: never committed). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RealResultsPdfCheck {
    @Test fun readsARealFile() {
        val path = System.getenv("KARVO_RESULTS_PDF")
        assumeTrue(path != null)
        val glyphs = File(path!!).inputStream().use { readGlyphs(androidx.test.core.app.ApplicationProvider.getApplicationContext(), it) }
        System.getenv("KARVO_RESULTS_OUT")?.let { out ->
            File(out).writeText(glyphs.take(400).joinToString("\n") + "\n---\n" + glyphLines(glyphs).joinToString("\n") { it.joinToString(" | ") })
        }
        val race = parseRaceResults(glyphs)!!
        println("RACE ${race.title} | ${race.discipline} | ${race.place} | ${race.date}")
        race.results.forEach { println("ROW $it") }
    }
}
