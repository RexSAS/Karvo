package com.karvo

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.karvo.data.AppCompatLanguageController
import com.karvo.data.BiometricAuthenticator
import com.karvo.data.ContentResolverTextFileReader
import com.karvo.data.DataStoreSettingsRepository
import com.karvo.data.LanguageController
import com.karvo.data.LessonRepository
import com.karvo.data.MIGRATION_1_2
import com.karvo.data.MIGRATION_2_3
import com.karvo.data.MIGRATION_3_4
import com.karvo.data.MIGRATION_4_5
import com.karvo.data.RateRepository
import kotlinx.coroutines.launch
import com.karvo.data.RoomEventRepository
import com.karvo.data.EventRepository
import com.karvo.data.KarvoDatabase
import com.karvo.data.RoomLessonRepository
import com.karvo.data.SettingsRepository
import com.karvo.data.backup.BackupService
import com.karvo.data.moments.MomentStore
import com.karvo.data.backup.BackupStore
import com.karvo.data.update.GitHubReleaseSource
import com.karvo.data.update.ReleaseSource
import com.karvo.data.update.TestReleaseSource
import com.karvo.data.update.PackageInstallerUpdater
import com.karvo.data.update.UrlApkDownloader
import android.os.Build
import android.provider.Settings
import com.karvo.domain.LessonError
import com.karvo.link.KeystoreSecretBox
import com.karvo.link.LinkClient
import com.karvo.link.LinkCommandHandler
import com.karvo.link.LinkManager
import com.karvo.link.LinkService
import com.karvo.link.OkHttpRelaySocketFactory
import com.karvo.link.Refusal
import com.karvo.ui.messageRes
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okhttp3.OkHttpClient
import com.karvo.link.PairingStore
import java.io.File
import java.time.Clock
import java.util.concurrent.atomic.AtomicBoolean

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    /** The season Overview and Lessons both show: one choice for the two pills. In memory, so each start is this season. */
    val seasonScope = kotlinx.coroutines.flow.MutableStateFlow<com.karvo.ui.overview.OverviewScope>(com.karvo.ui.overview.OverviewScope.ThisSeason)

    private val database: KarvoDatabase by lazy {
        Room.databaseBuilder(appContext, KarvoDatabase::class.java, "karvo.db")
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
            .build()
    }

    private val dataStore by lazy {
        PreferenceDataStoreFactory.create(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
            produceFile = { appContext.preferencesDataStoreFile("settings") },
        )
    }

    val lessonRepository: LessonRepository by lazy { RoomLessonRepository(database.lessonDao()) }

    /** True while the quick tour runs (set by the screen that shows it). */
    val tourRunning = kotlinx.coroutines.flow.MutableStateFlow(false)

    /**
     * What Lessons and Overview show: the lessons, or example ones while the tour runs on an empty app (never saved;
     * the tour blocks taps, so they can't be edited). Everything else keeps using [lessonRepository].
     */
    val shownLessonRepository: LessonRepository by lazy {
        val shown = kotlinx.coroutines.flow.combine(lessonRepository.observeLessons(), tourRunning, settingsRepository.seasonStartMonth) { all, tour, start ->
            if (tour && all.isEmpty()) com.karvo.onboarding.tourSampleLessons(java.time.LocalDate.now(), start, appContext.getString(com.karvo.R.string.tour_sample_note)) else all
        }
        object : LessonRepository by lessonRepository {
            override fun observeLessons() = shown
        }
    }
    val eventRepository: EventRepository by lazy { RoomEventRepository(database.eventDao()) }
    val settingsRepository: SettingsRepository by lazy { DataStoreSettingsRepository(dataStore) }
    val rateRepository: RateRepository by lazy {
        RateRepository(database.rateDao()).also { r ->
            appScope.launch { r.adoptLegacyRate(settingsRepository, appContext.getString(R.string.rate_standard)) }
        }
    }
    val languageController: LanguageController = AppCompatLanguageController()
    val textFileReader by lazy { ContentResolverTextFileReader(appContext) }
    val authenticator = BiometricAuthenticator(appContext)
    val releaseSource: ReleaseSource by lazy {
        if (BuildConfig.DEBUG) TestReleaseSource(BuildConfig.TEST_UPDATES) else GitHubReleaseSource(BuildConfig.VERSION_NAME)
    }
    val apkDownloader by lazy { UrlApkDownloader() }
    val updateInstaller: PackageInstallerUpdater by lazy { PackageInstallerUpdater(appContext) }
    val updatesDir: File get() = File(appContext.cacheDir, "updates")

    private val updateCheckClaimed = AtomicBoolean(false)

    /** True only for the first caller in this process, so the automatic update check runs once per cold start. */
    fun claimUpdateCheck(): Boolean = updateCheckClaimed.compareAndSet(false, true)

    val momentStore by lazy { MomentStore(appContext) }

    /** Linked PCs (phone link). Its own file, so a corrupt link list never touches the app settings. */
    val pairingStore: PairingStore by lazy {
        PairingStore(
            PreferenceDataStoreFactory.create(
                corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
                produceFile = { appContext.preferencesDataStoreFile("link") },
            ),
            KeystoreSecretBox(),
        )
    }

    // A failure in background link work (bad frame, storage error) is logged, never a crash.
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate +
        CoroutineExceptionHandler { _, e -> android.util.Log.w("KarvoLink", "link task failed", e) })

    private val linkHandler by lazy {
        LinkCommandHandler(lessonRepository, settingsRepository, eventRepository, rateRepository,
            messages = { e: LessonError -> appContext.getString(e.messageRes()) },
            refusal = { r -> appContext.getString(when (r) {
                Refusal.LessonGone -> R.string.link_refused_lesson_gone
                Refusal.EventGone -> R.string.link_refused_event_gone
                Refusal.PhoneNotEmpty -> R.string.link_refused_phone_not_empty
                Refusal.InvalidRate -> R.string.link_refused_invalid_rate
                Refusal.InvalidMonth -> R.string.link_refused_invalid_month
                Refusal.InvalidData -> R.string.link_refused_invalid_data
                Refusal.UnknownCommand -> R.string.link_refused_unknown
            }) }, standardTitle = appContext.getString(R.string.rate_standard))
    }

    private val relaySockets by lazy { OkHttpRelaySocketFactory(OkHttpClient.Builder().pingInterval(30, java.util.concurrent.TimeUnit.SECONDS).build()) }

    /** The name the PC shows ("Connected to …"): the phone's own device name, else its model. */
    private val deviceName: String
        get() = Settings.Global.getString(appContext.contentResolver, Settings.Global.DEVICE_NAME)?.takeIf { it.isNotBlank() } ?: Build.MODEL

    val badgeWatch by lazy { com.karvo.notes.BadgeWatch(appContext, lessonRepository, settingsRepository).also { it.start(appScope) } }

    val noteAlarms by lazy { com.karvo.notes.NoteAlarms(appContext, eventRepository, settingsRepository).also { it.start(appScope) } }

    val linkManager: LinkManager by lazy {
        LinkManager(pairingStore, { pc -> LinkClient(pc, linkHandler, relaySockets, appScope, BuildConfig.VERSION_NAME, deviceName) },
            LinkService.starter(appContext), appScope)
    }

    val backupService: BackupService by lazy {
        BackupService(BackupStore(File(appContext.filesDir, "backups"), Clock.systemUTC()), lessonRepository, events = eventRepository, rates = rateRepository)
    }
}
