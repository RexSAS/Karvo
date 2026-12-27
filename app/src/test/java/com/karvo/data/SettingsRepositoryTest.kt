package com.karvo.data

import com.karvo.onboarding.RATE_ASK_LESSONS
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class SettingsRepositoryTest {
    @get:Rule val tmp = TemporaryFolder()
    private lateinit var repo: DataStoreSettingsRepository
    private lateinit var store: DataStore<Preferences>

    @Before fun setUp() {
        store = PreferenceDataStoreFactory.create { File(tmp.root, "settings.preferences_pb") }
        repo = DataStoreSettingsRepository(store)
    }

    @Test fun setAndClear() = runTest {
        assertNull(repo.hourlyRateCents.first())
        repo.setHourlyRateCents(2550); assertEquals(2550L, repo.hourlyRateCents.first())
        repo.setHourlyRateCents(null); assertNull(repo.hourlyRateCents.first())
    }

    @Test fun timeZoneDefaultsToRome() = runTest { assertEquals("Europe/Rome", repo.timeZoneId.first()) }

    @Test fun timeZoneSet() = runTest {
        repo.setTimeZoneId("Europe/Zurich"); assertEquals("Europe/Zurich", repo.timeZoneId.first())
    }

    @Test(expected = IllegalArgumentException::class)
    fun invalidZoneRejected() = runTest { repo.setTimeZoneId("Mars/Base") }

    @Test fun invalidStoredZoneFallsBackToDefault() = runTest {
        store.edit { it[stringPreferencesKey("time_zone_id")] = "Mars/Base" }
        assertEquals("Europe/Rome", repo.timeZoneId.first())
    }

    @Test fun themeDefaultsToAlpineGlass() = runTest { assertEquals(ThemeChoice.ALPINE_GLASS, repo.theme.first()) }

    @Test fun themeRoundTrips() = runTest {
        repo.setTheme(ThemeChoice.CLASSIC); assertEquals(ThemeChoice.CLASSIC, repo.theme.first())
        repo.setTheme(ThemeChoice.ALPINE_NIGHT); assertEquals(ThemeChoice.ALPINE_NIGHT, repo.theme.first())
    }

    @Test fun unknownThemeFallsBack() = runTest {
        store.edit { it[stringPreferencesKey("theme_4_1")] = "NEON" }
        assertEquals(ThemeChoice.ALPINE_GLASS, repo.theme.first())
    }

    @Test fun aThemeChosenBefore41IsResetToAlpineGlass() = runTest {
        store.edit { it[stringPreferencesKey("theme")] = "CLASSIC" }
        assertEquals(ThemeChoice.ALPINE_GLASS, repo.theme.first())
    }

    @Test fun seasonStartDefaultsToDecemberAndRoundTrips() = runTest {
        assertEquals(12, repo.seasonStartMonth.first())
        repo.setSeasonStartMonth(11); assertEquals(11, repo.seasonStartMonth.first())
    }

    @Test fun outOfRangeSeasonStartFallsBack() = runTest {
        store.edit { it[intPreferencesKey("season_start_month")] = 0 }
        assertEquals(12, repo.seasonStartMonth.first())
    }

    @Test(expected = IllegalArgumentException::class)
    fun invalidSeasonStartRejected() = runTest { repo.setSeasonStartMonth(13) }

    @Test fun biometricRevealDefaultsTrue() = runTest {
        assertEquals(true, repo.biometricReveal.first())
        repo.setBiometricReveal(false); assertEquals(false, repo.biometricReveal.first())
    }

    @Test fun shareIsAskedOnlyOnce() = runTest {
        assertEquals(false, repo.shareAsked.first())
        repo.setShareAsked(); assertEquals(true, repo.shareAsked.first())
    }

    @Test fun ratingIsPostponedOrAnswered() = runTest {
        assertEquals(RATE_ASK_LESSONS, repo.rateAskAt.first())
        repo.setRateAskAt(45); assertEquals(45, repo.rateAskAt.first())
        assertEquals(false, repo.rateAsked.first())
        repo.setRateAsked(); assertEquals(true, repo.rateAsked.first())
    }
}
