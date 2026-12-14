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
import com.karvo.data.migration5To6
import com.karvo.data.seedDisciplines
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
import com.karvo.link.racersJson
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONObject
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

    /** In the app's language when the Racers tables are made; from then on they're the user's to rename or delete. */
    private val defaultDisciplines get() = appContext.resources.getStringArray(R.array.default_disciplines).toList()

    private val database: KarvoDatabase by lazy {
        Room.databaseBuilder(appContext, KarvoDatabase::class.java, "karvo.db")
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, migration5To6(defaultDisciplines))
            .addCallback(object : androidx.room.RoomDatabase.Callback() {
                override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) = seedDisciplines(db, defaultDisciplines)
            })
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

    /** The Racers page's example data while the tour runs and there are no sessions yet (never saved); else null. */
    val racersTourSample: kotlinx.coroutines.flow.Flow<com.karvo.onboarding.RacersSample?> by lazy {
        kotlinx.coroutines.flow.combine(tourRunning, trainingDao.observeSummaries()) { tour, real ->
            if (tour && real.isEmpty()) {
                com.karvo.onboarding.tourSampleRacers(java.time.LocalDate.now(), appContext.resources.getStringArray(com.karvo.R.array.tour_sample_disciplines).toList())
            } else null
        }
    }
    val racerDao by lazy { database.racerDao() }
    val trainingDao by lazy { database.trainingDao() }
    val raceDao by lazy { database.raceDao() }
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

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private fun racersForPc() = settingsRepository.racers.flatMapLatest { on ->
        if (!on) flowOf(null)
        else combine(racerDao.observeAll(), racerDao.observeDisciplines(), trainingDao.observeSummaries(), trainingDao.observeAttendance(), trainingDao.observeAllVideos(), ::racersJson)
    }

    /** A piece of a racer video for the PC's player, only while Racers is on; null if the video or its file is gone. */
    private suspend fun readVideoChunk(id: Long, offset: Long, length: Int): JSONObject? = withContext(Dispatchers.IO) {
        if (!settingsRepository.racers.first()) return@withContext null
        val video = trainingDao.getVideo(id) ?: return@withContext null
        runCatching {
            appContext.contentResolver.openFileDescriptor(android.net.Uri.parse(video.uri), "r")!!.use { pfd ->
                java.io.FileInputStream(pfd.fileDescriptor).channel.use { ch ->
                    val size = ch.size()
                    val buf = java.nio.ByteBuffer.allocate(minOf(length.toLong(), maxOf(0L, size - offset)).toInt())
                    ch.position(offset)
                    while (buf.hasRemaining() && ch.read(buf) > 0) Unit
                    JSONObject().put("size", size).put("data", android.util.Base64.encodeToString(buf.array(), 0, buf.position(), android.util.Base64.NO_WRAP))
                }
            }
        }.getOrNull()
    }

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
                Refusal.VideoGone -> R.string.link_refused_video_gone
            }) }, standardTitle = appContext.getString(R.string.rate_standard),
            racers = racersForPc(), videoChunk = ::readVideoChunk)
    }

    private val relaySockets by lazy { OkHttpRelaySocketFactory(OkHttpClient.Builder().pingInterval(30, java.util.concurrent.TimeUnit.SECONDS).build()) }

    /** The name the PC shows ("Connected to …"): the phone's own device name, else its model. */
    private val deviceName: String
        get() = Settings.Global.getString(appContext.contentResolver, Settings.Global.DEVICE_NAME)?.takeIf { it.isNotBlank() } ?: Build.MODEL

    val badgeWatch by lazy { com.karvo.notes.BadgeWatch(appContext, lessonRepository, settingsRepository).also { it.start(appScope) } }

    val trainingReminders by lazy { com.karvo.notes.TrainingReminders(appContext, trainingDao, settingsRepository).also { it.start(appScope) } }
    val announcements by lazy {
        com.karvo.notes.Announcements(appContext,
            if (BuildConfig.DEBUG) "https://karvo.rxsas.it/announcements-test.json" else "https://karvo.rxsas.it/announcements.json",
            BuildConfig.VERSION_NAME, everyStart = BuildConfig.DEBUG).also { it.start(appScope) }
    }
    val noteAlarms by lazy { com.karvo.notes.NoteAlarms(appContext, eventRepository, settingsRepository).also { it.start(appScope) } }

    val linkManager: LinkManager by lazy {
        LinkManager(pairingStore, { pc -> LinkClient(pc, linkHandler, relaySockets, appScope, BuildConfig.VERSION_NAME, deviceName) },
            LinkService.starter(appContext), appScope)
    }

    val backupService: BackupService by lazy {
        BackupService(BackupStore(File(appContext.filesDir, "backups"), Clock.systemUTC()), lessonRepository, events = eventRepository, rates = rateRepository, racers = trainingDao)
    }
}
