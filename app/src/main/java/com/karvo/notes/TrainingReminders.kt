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
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.karvo.KarvoApp
import com.karvo.MainActivity
import com.karvo.R
import com.karvo.data.SettingsRepository
import com.karvo.data.TrainingDao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/** Racers: a session's evening, when it still isn't confirmed. */
val TRAINING_REMINDER_TIME: LocalTime = LocalTime.of(20, 0)

/**
 * "Did you forget about today's training session?": one alarm at 20:00 of the next day with a session not confirmed yet
 * (opened, attendance set, saved). Only while the Racers page is on. Re-armed as sessions change, after it rings, and
 * after a reboot or clock change (NoteRearmReceiver).
 */
class TrainingReminders(
    context: Context,
    private val trainings: TrainingDao,
    private val settings: SettingsRepository,
    private val clock: Clock = Clock.systemUTC(),
) {
    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences("training_reminders", Context.MODE_PRIVATE)
    private var lastNotified: LocalDate?
        get() = prefs.getString("last", null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        set(v) { prefs.edit().putString("last", v?.toString()).apply() }

    fun start(scope: CoroutineScope) {
        scope.launch {
            combine(trainings.observeUnconfirmedDates(), settings.racers, settings.timeZoneId) { d, on, z -> Triple(d, on, z) }
                .collect { (d, on, z) -> runCatching { arm(if (on) d else emptyList(), zoneOf(z)) } }
        }
        scope.launch { runCatching { catchUp() } }
    }

    suspend fun rearm() {
        runCatching { arm(days(), zoneOf(settings.timeZoneId.first())) }
        runCatching { catchUp() }
    }

    private suspend fun days(): List<LocalDate> = if (settings.racers.first()) trainings.observeUnconfirmedDates().first() else emptyList()

    private fun zoneOf(id: String) = runCatching { ZoneId.of(id) }.getOrDefault(ZoneId.systemDefault())

    /** Phone off or asleep at 20:00: show it once when the app or phone comes back that evening. */
    private suspend fun catchUp() {
        val now = ZonedDateTime.now(clock.withZone(zoneOf(settings.timeZoneId.first())))
        if (missedToday(days(), now, lastNotified, TRAINING_REMINDER_TIME)) notifyToday()
    }

    private fun arm(days: List<LocalDate>, zone: ZoneId) {
        val am = app.getSystemService(AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(app, 0, Intent(app, TrainingReminderReceiver::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val next = nextReminder(days, ZonedDateTime.now(clock.withZone(zone)), TRAINING_REMINDER_TIME)
        when {
            next == null -> am.cancel(pi)
            canRingExactly(app) -> am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.second.toEpochMilli(), pi)
            else -> am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.second.toEpochMilli(), pi)
        }
    }

    /** Posts the reminder when a session of today is still unconfirmed (and it wasn't shown today). */
    suspend fun notifyToday() {
        val today = LocalDate.now(clock.withZone(zoneOf(settings.timeZoneId.first())))
        if (today !in days() || lastNotified == today) return
        lastNotified = today
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val nm = app.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm.getNotificationChannel(CHANNEL) == null)
            nm.createNotificationChannel(NotificationChannel(CHANNEL, app.getString(R.string.training_channel), NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(app, 2, Intent(app, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val text = app.getString(R.string.training_reminder_text)
        NotificationManagerCompat.from(app).notify(NOTIFICATION_ID, NotificationCompat.Builder(app, CHANNEL)
            .setSmallIcon(R.drawable.ic_link_notification)
            .setContentTitle(app.getString(R.string.training_reminder_title))
            .setContentText(text).setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open).setAutoCancel(true).build())
    }

    private companion object {
        const val CHANNEL = "trainings"; const val NOTIFICATION_ID = 5209
    }
}

/** The 20:00 alarm: remind, then arm the next one. */
class TrainingReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reminders = (context.applicationContext as KarvoApp).container.trainingReminders
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch { try { reminders.notifyToday(); reminders.rearm() } finally { pending.finish() } }
    }
}
