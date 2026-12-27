package com.karvo.data

import com.karvo.onboarding.RATE_ASK_LESSONS
import kotlinx.coroutines.flow.first
import com.karvo.domain.MAX_DURATION_MINUTES
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.DateTimeException
import java.time.ZoneId

const val DEFAULT_TIME_ZONE = "Europe/Rome"

/** Ski seasons start in December unless the user picks another month. */
const val DEFAULT_SEASON_START_MONTH = 12

/** Hour shortcuts on the lesson editor, in minutes; the user adds and removes them, up to [MAX_QUICK_PICKS]. */
val DEFAULT_QUICK_PICKS = listOf(60, 90, 120, 180)
const val MAX_QUICK_PICKS = 5

/** True if [id] is a valid [ZoneId]; shared by all settings implementations. */
fun isValidZoneId(id: String): Boolean =
    try {
        ZoneId.of(id)
        true
    } catch (_: DateTimeException) {
        false
    }

interface SettingsRepository {
    val hourlyRateCents: Flow<Long?>
    suspend fun setHourlyRateCents(cents: Long?)
    val timeZoneId: Flow<String>
    suspend fun setTimeZoneId(id: String)
    val theme: Flow<ThemeChoice>
    suspend fun setTheme(choice: ThemeChoice)
    /** 1–12; stored values out of range read as [DEFAULT_SEASON_START_MONTH]. */
    val seasonStartMonth: Flow<Int>
    suspend fun setSeasonStartMonth(month: Int)
    /** Ask for fingerprint/PIN before showing earnings; on by default. */
    /** The app version last opened (null until 3.2 stores it): drives Welcome / What's new. */
    val lastSeenVersion: Flow<String?>
    suspend fun setLastSeenVersion(version: String)
    /** Start year of the last season the new-season card was shown for (or skipped in); null until first stored. */
    val welcomedSeason: Flow<Int?>
    suspend fun setWelcomedSeason(startYear: Int)

    /** Karvo has already asked, once, to be shared (see onboarding/ShareAsk). */
    val shareAsked: Flow<Boolean>
    suspend fun setShareAsked()

    /** Karvo's ask to be rated was answered yes or no; until then, how many lessons it asks at (see onboarding/RateAsk). */
    val rateAsked: Flow<Boolean>
    suspend fun setRateAsked()
    val rateAskAt: Flow<Int>
    suspend fun setRateAskAt(lessons: Int)

    val biometricReveal: Flow<Boolean>
    suspend fun setBiometricReveal(on: Boolean)

    val quickPicks: Flow<List<Int>>
    suspend fun setQuickPicks(minutes: List<Int>)

    /** The user also coaches racers: shows the Racers page (Agonisti) between Lessons and Overview. Off by default. */
    val racers: Flow<Boolean>
    suspend fun setRacers(on: Boolean)
}

class DataStoreSettingsRepository(private val store: DataStore<Preferences>) : SettingsRepository {
    private val rateKey = longPreferencesKey("hourly_rate_cents")
    private val zoneKey = stringPreferencesKey("time_zone_id")
    // A new key from 4.1: every update starts on Alpine Glass once, the choice made before ("theme") is left behind.
    private val themeKey = stringPreferencesKey("theme_4_1")
    private val seasonStartKey = intPreferencesKey("season_start_month")
    private val biometricKey = booleanPreferencesKey("biometric_reveal")

    override val hourlyRateCents: Flow<Long?> = store.data.map { it[rateKey] }

    override suspend fun setHourlyRateCents(cents: Long?) {
        store.edit { if (cents == null) it.remove(rateKey) else it[rateKey] = cents }
    }

    override val timeZoneId: Flow<String> = store.data.map { prefs ->
        prefs[zoneKey]?.takeIf { isValidZoneId(it) } ?: DEFAULT_TIME_ZONE
    }

    override suspend fun setTimeZoneId(id: String) {
        require(isValidZoneId(id)) { "Invalid time zone: $id" }
        store.edit { it[zoneKey] = id }
    }

    override val theme: Flow<ThemeChoice> = store.data.map { themeChoiceOf(it[themeKey]) }

    override suspend fun setTheme(choice: ThemeChoice) {
        store.edit { it[themeKey] = choice.name }
    }

    override val seasonStartMonth: Flow<Int> = store.data.map { prefs ->
        prefs[seasonStartKey]?.takeIf { it in 1..12 } ?: DEFAULT_SEASON_START_MONTH
    }

    override suspend fun setSeasonStartMonth(month: Int) {
        require(month in 1..12) { "Invalid month: $month" }
        store.edit { it[seasonStartKey] = month }
    }

    private val lastSeenKey = stringPreferencesKey("last_seen_version")
    override val lastSeenVersion: Flow<String?> = store.data.map { it[lastSeenKey] }
    override suspend fun setLastSeenVersion(version: String) { store.edit { it[lastSeenKey] = version } }
    private val welcomedSeasonKey = intPreferencesKey("welcomed_season")
    override val welcomedSeason: Flow<Int?> = store.data.map { it[welcomedSeasonKey] }
    override suspend fun setWelcomedSeason(startYear: Int) { store.edit { it[welcomedSeasonKey] = startYear } }

    private val shareAskedKey = booleanPreferencesKey("share_asked")
    override val shareAsked: Flow<Boolean> = store.data.map { it[shareAskedKey] ?: false }
    override suspend fun setShareAsked() { store.edit { it[shareAskedKey] = true } }
    private val rateAskedKey = booleanPreferencesKey("rate_asked")
    override val rateAsked: Flow<Boolean> = store.data.map { it[rateAskedKey] ?: false }
    override suspend fun setRateAsked() { store.edit { it[rateAskedKey] = true } }
    private val rateAskAtKey = intPreferencesKey("rate_ask_at")
    override val rateAskAt: Flow<Int> = store.data.map { it[rateAskAtKey] ?: RATE_ASK_LESSONS }
    override suspend fun setRateAskAt(lessons: Int) { store.edit { it[rateAskAtKey] = lessons } }

    override val biometricReveal: Flow<Boolean> = store.data.map { it[biometricKey] ?: true }

    override suspend fun setBiometricReveal(on: Boolean) {
        store.edit { it[biometricKey] = on }
    }

    private val quickPicksKey = stringPreferencesKey("quick_picks")
    override val quickPicks: Flow<List<Int>> = store.data.map { prefs ->
        prefs[quickPicksKey]?.let { raw -> raw.split(',').mapNotNull { it.toIntOrNull() } } ?: DEFAULT_QUICK_PICKS
    }
    override suspend fun setQuickPicks(minutes: List<Int>) {
        store.edit { it[quickPicksKey] = minutes.joinToString(",") }
    }

    private val racersKey = booleanPreferencesKey("racers")
    override val racers: Flow<Boolean> = store.data.map { it[racersKey] ?: false }
    override suspend fun setRacers(on: Boolean) { store.edit { it[racersKey] = on } }
}

/** Adds an hour shortcut unless it's empty, over 24h, already there, or there are [MAX_QUICK_PICKS]. */
suspend fun SettingsRepository.addQuickPick(minutes: Int) {
    val current = quickPicks.first()
    if (minutes in 1..MAX_DURATION_MINUTES && minutes !in current && current.size < MAX_QUICK_PICKS) setQuickPicks(current + minutes)
}

suspend fun SettingsRepository.removeQuickPick(minutes: Int) = setQuickPicks(quickPicks.first() - minutes)

/** Saves a new order of the same shortcuts (anything else is ignored). */
suspend fun SettingsRepository.reorderQuickPicks(order: List<Int>) {
    if (order.sorted() == quickPicks.first().sorted()) setQuickPicks(order)
}
