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

    @Test fun pagesPlacesAndNewerVersionsOnly() {
        val tour = """[{"id":"tour","from":"4.1","button":{"en":"Try it","it":"Provala","open":"new-lesson"},
          "pages":[{"title":{"en":"One"},"text":{"en":"First"}},{"text":{"en":"Second","it":"Seconda"},"kevin":"sleepy"}]},
          {"id":"unknown","text":{"en":"x"},"button":{"en":"Go","open":"moon"}},
          {"id":"gap","text":{"en":"x"},"pages":[{"title":{"en":"No text"}}]},
          {"id":"empty","pages":[]}]"""
        val (a, unknown) = parseAnnouncements(tour, "it", "4.1", today).also { assertEquals(2, it.size) }
        assertEquals(listOf(AnnouncementPage("One", "First", AnnouncementKevin.Idle), AnnouncementPage(null, "Seconda", AnnouncementKevin.Sleepy)), a.pages)
        assertEquals(listOf("One", "First", "Provala", AnnouncementPlace.NewLesson, true), listOf(a.title, a.text, a.button, a.open, a.big))
        assertEquals(null, unknown.button) // a place this Karvo doesn't know: no dead button
        assertEquals(listOf("unknown"), parseAnnouncements(tour, "en", "4.0.2", today).map { it.id })
    }

    @Test fun aKevinThisVersionDoesntKnowIsADrawingToDownload() {
        fun kevin(name: String) = parseAnnouncements("""[{"id":"k","text":{"en":"x"},"kevin":"$name"}]""", "en", "4.1", today).single().let { it.kevin to it.drawing }
        assertEquals(AnnouncementKevin.Idle to "easter-2027", kevin("easter-2027"))
        assertEquals(AnnouncementKevin.Sleepy to null, kevin("Sleepy"))
        assertEquals(AnnouncementKevin.Xmas to null, kevin("xmas"))
        assertEquals(AnnouncementKevin.Idle to null, kevin("../secrets"))
        assertEquals(AnnouncementKevin.Idle to null, kevin(""))
    }

    @Test fun brokenFileShowsNothing() = assertEquals(emptyList<Announcement>(), parseAnnouncements("{oops", "en", "4.0", today))

    @Test fun versions() {
        assertEquals(true, compareVersions("4.10", "4.9") > 0)
        assertEquals(0, compareVersions("4.0", "4"))
        assertEquals(true, compareVersions("3.10.1", "4.0") < 0)
    }
}
