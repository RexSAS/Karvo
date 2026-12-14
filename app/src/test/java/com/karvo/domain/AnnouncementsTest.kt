package com.karvo.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class AnnouncementsTest {
    private val today = LocalDate.of(2026, 12, 14)
    private val file = """[
      {"id":"a","title":{"en":"Hi","it":"Ciao"},"text":{"en":"Text","it":"Testo"},"button":{"en":"Open","it":"Apri","url":"https://karvo.rxsas.it"},"notify":true,"kevin":"athletes","big":true},
      {"id":"old","text":{"en":"Gone"},"until":"2026-12-13"},
      {"id":"update","text":{"en":"Update to 4.1"},"below":"4.1"},
      {"id":"bad"},
      {"id":"http","text":{"en":"x"},"button":{"en":"Go","url":"http://evil"}}
    ]"""

    @Test fun keepsWhatThisVersionShowsToday() {
        val it = parseAnnouncements(file, "it", "4.1", today)
        assertEquals(listOf("a", "http"), it.map { a -> a.id })
        assertEquals(Announcement("a", "Ciao", "Testo", "Apri", "https://karvo.rxsas.it", true, AnnouncementKevin.Athletes, big = true), it[0])
        assertEquals(null, it[1].url) // only https links
        assertEquals(AnnouncementKevin.Idle, it[1].kevin)
    }

    @Test fun olderVersionsAndEnglishFallback() {
        val en = parseAnnouncements(file, "it", "4.0", today)
        assertEquals("Update to 4.1", en.first { it.id == "update" }.text)
        assertEquals("Gone", parseAnnouncements(file, "en", "4.0", today.minusDays(1)).first { it.id == "old" }.text)
    }

    @Test fun brokenFileShowsNothing() = assertEquals(emptyList<Announcement>(), parseAnnouncements("{oops", "en", "4.0", today))

    @Test fun versions() {
        assertEquals(true, compareVersions("4.10", "4.9") > 0)
        assertEquals(0, compareVersions("4.0", "4"))
        assertEquals(true, compareVersions("3.10.1", "4.0") < 0)
    }
}
