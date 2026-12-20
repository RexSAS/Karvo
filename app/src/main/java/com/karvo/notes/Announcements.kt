package com.karvo.notes

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.karvo.KarvoApp
import com.karvo.MainActivity
import com.karvo.R
import com.karvo.domain.Announcement
import com.karvo.domain.parseAnnouncements
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.Locale

/** When Karvo looks for news every day. */
val ANNOUNCEMENTS_TIME: LocalTime = LocalTime.of(7, 30)

/**
 * News from karvo.rxsas.it: every day at 07:30 Karvo downloads [url] (nothing is sent but the request itself), keeps it,
 * and posts a notification for each new announcement marked "notify". The card on Lessons shows the kept file until
 * the user closes it. Also checked every time Karvo is opened (see [opened]), so news published during the day shows the
 * same day.
 */
class Announcements(context: Context, private val url: String, private val version: String) {
    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences("announcements", Context.MODE_PRIVATE)
    private val drawings = File(app.noBackupFilesDir, "kevin")
    private val _file = MutableStateFlow(prefs.getString("file", null) ?: "[]")
    /** The last file downloaded (a JSON list). */
    val file: StateFlow<String> = _file.asStateFlow()
    private val _closed = MutableStateFlow(prefs.getStringSet("closed", emptySet())!!.toSet())
    /** Ids the user closed: their cards never come back. */
    val closed: StateFlow<Set<String>> = _closed.asStateFlow()

    private lateinit var scope: CoroutineScope
    @Volatile private var checking = false

    fun start(scope: CoroutineScope) {
        this.scope = scope
        arm()
    }

    /** Karvo came to the front (MainActivity.onStart): look for news, unless a look is still running. */
    fun opened() {
        if (checking) return
        checking = true
        scope.launch { try { check() } finally { checking = false } }
    }

    fun close(id: String) {
        _closed.value = _closed.value + id
        prefs.edit().putStringSet("closed", _closed.value).apply()
    }

    /** Downloads the file, keeps it and notifies what's new. A failed download keeps the last one. */
    suspend fun check() {
        val json = download(url, MAX_FILE)?.decodeToString() ?: return
        fetchDrawings(all(json, language())) // before the news shows, so Kevin is right from the start
        prefs.edit().putString("file", json).putString("checked", LocalDate.now().toString()).apply()
        _file.value = json
        val notified = prefs.getStringSet("notified", emptySet())!!
        // Only those really posted: with notifications off they wait for a morning when they're on.
        val fresh = shown(json, language()).filter { it.notify && it.id !in notified }.filter { post(it) }
        if (fresh.isNotEmpty()) prefs.edit().putStringSet("notified", notified + fresh.map { it.id }).apply()
    }

    /** Kevin's head in a pose drawn after this Karvo, if it has been downloaded (see [fetchDrawings]). */
    fun drawing(name: String): Bitmap? = BitmapFactory.decodeFile(File(drawings, "$name.png").path)

    /**
     * Downloads the drawings [news] uses that aren't on the phone yet (kevin/<name>.png next to the news file) and
     * deletes those no longer used. One that fails is tried again at the next look; the usual Kevin stands in.
     */
    private suspend fun fetchDrawings(news: List<Announcement>) = withContext(Dispatchers.IO) {
        val names = news.flatMap { a -> a.pages.map { it.drawing } + a.drawing }.filterNotNull().toSet()
        drawings.listFiles()?.filter { it.name.removeSuffix(".png") !in names }?.forEach { it.delete() }
        for (name in names) {
            val file = File(drawings, "$name.png")
            if (file.exists()) continue
            val png = download("${url.substringBeforeLast('/')}/kevin/$name.png", MAX_DRAWING) ?: continue
            val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(png, 0, png.size, size)
            if (size.outWidth !in 1..MAX_SIDE || size.outHeight !in 1..MAX_SIDE) continue
            runCatching {
                drawings.mkdirs()
                // Written aside and renamed: a half-written drawing must not stay for good.
                val part = File(drawings, "$name.part")
                part.writeBytes(png)
                part.renameTo(file)
            }
        }
    }

    /** Today's announcements for this version, also the closed ones: the News from Karvo page. */
    fun all(json: String, lang: String): List<Announcement> = parseAnnouncements(json, lang, version, LocalDate.now())

    /** What the card shows: [all] but the closed ones. */
    fun shown(json: String, lang: String): List<Announcement> = all(json, lang).filter { it.id !in _closed.value }

    private fun language(): String = AppCompatDelegate.getApplicationLocales()[0]?.language ?: Locale.getDefault().language

    /** What's at [address]; null if it can't be had, or is bigger than [max] bytes. */
    private suspend fun download(address: String, max: Int): ByteArray? = withContext(Dispatchers.IO) {
        try {
            val c = URL(address).openConnection() as HttpURLConnection
            try {
                c.connectTimeout = 10_000; c.readTimeout = 10_000; c.useCaches = false
                c.setRequestProperty("User-Agent", "Karvo/$version")
                if (c.responseCode != HttpURLConnection.HTTP_OK) null else c.inputStream.use { input ->
                    val out = ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    while (out.size() <= max) { val n = input.read(buffer); if (n < 0) break; out.write(buffer, 0, n) }
                    out.toByteArray().takeIf { it.size <= max }
                }
            } finally { c.disconnect() }
        } catch (e: CancellationException) { throw e } catch (_: Exception) { null }
    }

    /** Tomorrow's (or today's, if still ahead) 07:30. Inexact unless reminders may ring exactly: news can wait a little. */
    fun arm() {
        val am = app.getSystemService(AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(app, 0, Intent(app, AnnouncementsReceiver::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val now = ZonedDateTime.now()
        val next = nextReminder(listOf(now.toLocalDate(), now.toLocalDate().plusDays(1)), now, ANNOUNCEMENTS_TIME)!!.second.toEpochMilli()
        runCatching {
            if (canRingExactly(app)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pi)
        }
    }

    private fun post(a: Announcement): Boolean {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false
        if (!NotificationManagerCompat.from(app).areNotificationsEnabled()) return false
        val nm = app.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm.getNotificationChannel(CHANNEL) == null)
            nm.createNotificationChannel(NotificationChannel(CHANNEL, app.getString(R.string.announcements_channel), NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(app, 2, Intent(app, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        NotificationManagerCompat.from(app).notify(a.id.hashCode(), NotificationCompat.Builder(app, CHANNEL)
            .setSmallIcon(R.drawable.ic_link_notification)
            .setLargeIcon(kevinNotificationIcon(app))
            .setContentTitle(a.title ?: "Karvo")
            .setContentText(a.text).setStyle(NotificationCompat.BigTextStyle().bigText(a.text))
            .setContentIntent(open).setAutoCancel(true).build())
        return true
    }

    private companion object {
        const val CHANNEL = "announcements"
        const val MAX_FILE = 1_000_000
        const val MAX_DRAWING = 1_000_000
        const val MAX_SIDE = 1200
    }
}

/** 07:30: look for news, then arm tomorrow's check. Also after a reboot or clock change. */
class AnnouncementsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val news = (context.applicationContext as KarvoApp).container.announcements
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try { if (intent.action == null) news.check(); news.arm() } finally { pending.finish() }
        }
    }
}
