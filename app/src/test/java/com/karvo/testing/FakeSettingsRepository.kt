package com.karvo.testing

import com.karvo.onboarding.RATE_ASK_LESSONS
import com.karvo.data.DEFAULT_QUICK_PICKS
import com.karvo.data.DEFAULT_SEASON_START_MONTH
import com.karvo.data.DEFAULT_TIME_ZONE
import com.karvo.data.SettingsRepository
import com.karvo.data.ThemeChoice
import com.karvo.data.isValidZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeSettingsRepository(
    initial: Long? = null,
    zone: String = DEFAULT_TIME_ZONE,
    theme: ThemeChoice = ThemeChoice.ALPINE_GLASS,
    seasonStart: Int = DEFAULT_SEASON_START_MONTH,
) : SettingsRepository {
    private val seasonStartValue = MutableStateFlow(seasonStart)
    private val rate = MutableStateFlow(initial)
    private val zoneId = MutableStateFlow(zone)
    private val themeChoice = MutableStateFlow(theme)

    override val hourlyRateCents: Flow<Long?> = rate
    /** Number of setHourlyRateCents calls, to assert idempotent saves. */
    var rateWrites = 0
        private set

    override suspend fun setHourlyRateCents(cents: Long?) {
        rateWrites++
        rate.value = cents
    }

    override val timeZoneId: Flow<String> = zoneId
    override suspend fun setTimeZoneId(id: String) {
        require(isValidZoneId(id)) { "Invalid time zone: $id" }
        zoneId.value = id
    }

    override val theme: Flow<ThemeChoice> = themeChoice
    override suspend fun setTheme(choice: ThemeChoice) {
        themeChoice.value = choice
    }

    override val seasonStartMonth: Flow<Int> = seasonStartValue
    override suspend fun setSeasonStartMonth(month: Int) {
        require(month in 1..12) { "Invalid month: $month" }
        seasonStartValue.value = month
    }

    val lastSeen = MutableStateFlow<String?>(null)
    override val lastSeenVersion: Flow<String?> = lastSeen
    override suspend fun setLastSeenVersion(version: String) { lastSeen.value = version }
    val welcomed = MutableStateFlow<Int?>(null)
    override val welcomedSeason: Flow<Int?> = welcomed
    override suspend fun setWelcomedSeason(startYear: Int) { welcomed.value = startYear }

    private val shareAskedValue = MutableStateFlow(false)
    override val shareAsked: Flow<Boolean> = shareAskedValue
    override suspend fun setShareAsked() { shareAskedValue.value = true }

    private val rateAskedValue = MutableStateFlow(false)
    override val rateAsked: Flow<Boolean> = rateAskedValue
    override suspend fun setRateAsked() { rateAskedValue.value = true }
    private val rateAskAtValue = MutableStateFlow(RATE_ASK_LESSONS)
    override val rateAskAt: Flow<Int> = rateAskAtValue
    override suspend fun setRateAskAt(lessons: Int) { rateAskAtValue.value = lessons }

    private val biometricValue = MutableStateFlow(true)
    override val biometricReveal: Flow<Boolean> = biometricValue
    override suspend fun setBiometricReveal(on: Boolean) {
        biometricValue.value = on
    }

    private val quickPicksValue = MutableStateFlow(DEFAULT_QUICK_PICKS)
    override val quickPicks: Flow<List<Int>> = quickPicksValue
    override suspend fun setQuickPicks(minutes: List<Int>) { quickPicksValue.value = minutes }

    val racersValue = MutableStateFlow(false)
    override val racers: Flow<Boolean> = racersValue
    override suspend fun setRacers(on: Boolean) { racersValue.value = on }
}
