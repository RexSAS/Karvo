package com.karvo.data

import android.content.Context
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** The relay turns a report into a public GitHub issue on RexSAS/Karvo (karvo-web relay/src/index.js, POST /report). */
private const val REPORT_URL = "https://link.rxsas.it/report"

/** The relay ends the reporter's comments with this line (same GitHub author as the developer's, so this tells them apart). */
private const val REPORTER_MARK = "_Reply from the reporter in Karvo._"

/** The relay's limit (10 an hour per connection, 100 a day) was reached. */
class TooManyReportsException : Exception("Too many reports")

/** [key] lets this phone comment on its own report; null for reports sent before comments existed. */
data class SentReport(val number: Int, val title: String, val key: String? = null)

/** Sends what the user typed plus app version and phone model; throws if it didn't go through. */
suspend fun sendReport(title: String, text: String, app: String, device: String): SentReport {
    val body = JSONObject().put("title", title).put("text", text).put("app", app).put("device", device)
    val reply = JSONObject(postRelay(REPORT_URL, body))
    return SentReport(reply.getInt("number"), title, reply.optString("key").ifEmpty { null })
}

/** Adds a comment to this phone's own report. */
suspend fun sendComment(report: SentReport, text: String) {
    postRelay("$REPORT_URL/${report.number}/comment", JSONObject().put("key", report.key).put("text", text))
}

private suspend fun postRelay(url: String, body: JSONObject): String = withContext(Dispatchers.IO) {
    val connection = URL(url).openConnection() as HttpURLConnection
    try {
        connection.connectTimeout = 15_000
        connection.readTimeout = 20_000
        connection.requestMethod = "POST"
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json")
        connection.outputStream.use { it.write(body.toString().toByteArray()) }
        val code = connection.responseCode
        if (code == 429) throw TooManyReportsException()
        if (code !in 200..299) error("Relay: HTTP $code")
        if (code == HttpURLConnection.HTTP_NO_CONTENT) "" else connection.inputStream.bufferedReader().use { it.readText() }
    } finally {
        connection.disconnect()
    }
}

/** Reports sent from this phone, newest first (number, title and reply key; the rest is on GitHub). */
fun sentReports(context: Context): List<SentReport> =
    context.getSharedPreferences("reports", Context.MODE_PRIVATE).getString("sent", null)?.let { json ->
        JSONArray(json).let { a ->
            (0 until a.length()).map { a.getJSONObject(it).let { o -> SentReport(o.getInt("n"), o.getString("t"), o.optString("k").ifEmpty { null }) } }
        }
    } ?: emptyList()

fun rememberReport(context: Context, report: SentReport) {
    val all = listOf(report) + sentReports(context)
    val json = JSONArray(all.map { r -> JSONObject().put("n", r.number).put("t", r.title).also { o -> r.key?.let { o.put("k", it) } } })
    context.getSharedPreferences("reports", Context.MODE_PRIVATE).edit().putString("sent", json.toString()).apply()
}

/** [mine]: written by this reporter from the app; otherwise an answer (RexSAS = Karvo) or someone else on GitHub. */
data class ReportReply(val author: String, val body: String, val date: String, val mine: Boolean)
data class ReportStatus(val open: Boolean, val replies: List<ReportReply>) {
    /** Anyone can comment on GitHub: only Karvo's own count as answers. */
    val answers: Int get() = replies.count { !it.mine && it.author == "RexSAS" }
}

private fun reportPrefs(context: Context) = context.getSharedPreferences("reports", Context.MODE_PRIVATE)

/** Keeps how many [answers] report [number] has; [seen]: they are on screen now. */
fun keepAnswers(context: Context, number: Int, answers: Int, seen: Boolean) =
    reportPrefs(context).edit().putInt("answers_$number", answers).apply { if (seen) putInt("seen_$number", answers) }.apply()

/** Has report [number] an answer not shown yet in My reports? */
fun hasNewAnswer(context: Context, number: Int): Boolean =
    reportPrefs(context).let { it.getInt("answers_$number", 0) > it.getInt("seen_$number", 0) }

/** Looks for answers to the reports My reports lists, at most every 15 minutes (each one is two GitHub reads on the relay's token). */
suspend fun checkAnswers(context: Context, now: Long = System.currentTimeMillis(), fetch: suspend (Int) -> ReportStatus = ::fetchReportStatus) {
    val reports = sentReports(context).take(10)
    if (reports.isEmpty() || abs(now - reportPrefs(context).getLong("checked", 0)) < 15 * 60_000) return
    try {
        reports.forEach { keepAnswers(context, it.number, fetch(it.number).answers, seen = false) }
        reportPrefs(context).edit().putLong("checked", now).apply()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        // Offline: at the next opening.
    }
}

/**
 * Read through the relay (it uses the token): always fresh, and not GitHub's anonymous 60 requests an hour per
 * connection, which instructors on one Wi-Fi would share.
 */
suspend fun fetchReportStatus(number: Int): ReportStatus = withContext(Dispatchers.IO) {
    val connection = URL("$REPORT_URL/$number").openConnection() as HttpURLConnection
    val json = try {
        connection.connectTimeout = 10_000
        connection.readTimeout = 15_000
        connection.useCaches = false
        if (connection.responseCode != HttpURLConnection.HTTP_OK) error("Relay: HTTP ${connection.responseCode}")
        JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
    } finally {
        connection.disconnect()
    }
    val comments = json.getJSONArray("comments")
    ReportStatus(
        open = json.getBoolean("open"),
        replies = (0 until comments.length()).map { i ->
            comments.getJSONObject(i).let {
                val body = it.getString("body").trim()
                val mine = body.endsWith(REPORTER_MARK)
                ReportReply(
                    author = it.getString("author"),
                    body = if (mine) body.removeSuffix(REPORTER_MARK).trim() else body,
                    date = it.getString("date"),
                    mine = mine,
                )
            }
        },
    )
}
