package com.karvo.domain

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.Locale

/** Which Kevin stands next to an announcement on its card ("none": no Kevin). */
enum class AnnouncementKevin { Idle, Sleepy, Athletes, Xmas, None }

/** A place in Karvo an announcement's button can open: "new-lesson", "athletes", "overview", "settings" or "backups". */
enum class AnnouncementPlace(val key: String) {
    NewLesson("new-lesson"), Athletes("athletes"), Overview("overview"), Settings("settings"), Backups("backups")
}

/** One page of a big announcement: swiped through, each with its own Kevin. */
data class AnnouncementPage(
    val title: String?,
    val text: String,
    val kevin: AnnouncementKevin,
    /** A Kevin drawn after this Karvo: the name of his drawing on karvo.rxsas.it. Until it's downloaded, [kevin] stands in. */
    val drawing: String? = null,
)

/** One announcement, already in the phone's language. */
data class Announcement(
    val id: String,
    val title: String?,
    val text: String,
    val button: String?,
    val url: String?,
    val notify: Boolean,
    val kevin: AnnouncementKevin,
    /** A page that opens once when Karvo starts, in place of a card. */
    val big: Boolean = false,
    /** What the button opens in Karvo, in place of [url]. */
    val open: AnnouncementPlace? = null,
    /** What the big page shows: one page, or several to swipe through. */
    val pages: List<AnnouncementPage> = listOf(AnnouncementPage(title, text, kevin)),
    /** As [AnnouncementPage.drawing], for the card. */
    val drawing: String? = null,
)

/**
 * The announcements of karvo.rxsas.it/announcements.json that this Karvo should show today, in [lang] ("it" or English):
 * a list of { id, title{en,it}, text{en,it}, button{en,it,url or open}, notify, big, until "yyyy-mm-dd", below "4.1",
 * from "4.1", kevin, pages [{title, text, kevin}] }. Several pages are always big.
 * Karvo before 4.1 doesn't know from, open and pages: an announcement only for newer versions has its texts in pages and
 * none at the top, which the older ones skip.
 * A broken file, or a broken entry, shows nothing rather than something wrong.
 */
fun parseAnnouncements(json: String, lang: String, version: String, today: LocalDate): List<Announcement> {
    val list = runCatching { JSONArray(json) }.getOrNull() ?: return emptyList()
    return (0 until list.length()).mapNotNull { i -> runCatching { list.getJSONObject(i).toAnnouncement(lang, version, today) }.getOrNull() }
}

private fun JSONObject.toAnnouncement(lang: String, version: String, today: LocalDate): Announcement? {
    val id = optString("id").ifBlank { return null }
    val list = optJSONArray("pages")
    val pages = if (list == null) listOf(toPage(lang) ?: return null)
        else (0 until list.length()).map { list.getJSONObject(it).toPage(lang) ?: return null }
    val first = toPage(lang) ?: pages.firstOrNull() ?: return null
    optString("until").ifBlank { null }?.let { if (today.isAfter(LocalDate.parse(it))) return null }
    optString("below").ifBlank { null }?.let { if (compareVersions(version, it) >= 0) return null }
    optString("from").ifBlank { null }?.let { if (compareVersions(version, it) < 0) return null }
    val button = optJSONObject("button")
    val url = button?.optString("url")?.takeIf { it.startsWith("https://") }
    val open = button?.optString("open")?.let { key -> AnnouncementPlace.entries.firstOrNull { it.key == key } }
    return Announcement(
        id = id,
        title = first.title,
        text = first.text,
        button = if (url != null || open != null) button.inLang(lang) else null,
        url = url,
        notify = optBoolean("notify"),
        kevin = first.kevin,
        big = optBoolean("big") || pages.size > 1,
        open = open,
        pages = pages.ifEmpty { listOf(first) },
        drawing = first.drawing,
    )
}

/** The title, text and Kevin of an announcement or of one of its pages; null without a text. */
private fun JSONObject.toPage(lang: String): AnnouncementPage? {
    val text = optJSONObject("text")?.inLang(lang) ?: return null
    val name = optString("kevin").lowercase(Locale.ROOT)
    val kevin = AnnouncementKevin.entries.firstOrNull { it.name.lowercase(Locale.ROOT) == name }
    return AnnouncementPage(optJSONObject("title")?.inLang(lang), text, kevin ?: AnnouncementKevin.Idle,
        drawing = name.takeIf { kevin == null && DrawingName.matches(it) })
}

/** It becomes a file name and part of an address: nothing but letters, digits and dashes. */
private val DrawingName = Regex("[a-z0-9-]{1,40}")

private fun JSONObject.inLang(lang: String): String? =
    optString(if (lang == "it") "it" else "en").ifBlank { optString("en") }.ifBlank { null }

/** "4.0" vs "4.1": negative, zero or positive, number by number ("4.10" is after "4.9"). */
fun compareVersions(a: String, b: String): Int {
    val x = a.split('.').map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
    val y = b.split('.').map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
    for (i in 0 until maxOf(x.size, y.size)) (x.getOrElse(i) { 0 }).compareTo(y.getOrElse(i) { 0 }).let { if (it != 0) return it }
    return 0
}
