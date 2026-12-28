package com.karvo.ui

import androidx.compose.animation.core.LinearOutSlowInEasing
import com.karvo.domain.SeasonWelcome
import com.karvo.domain.seasonWelcome
import com.karvo.domain.seasonOf
import com.karvo.onboarding.SeasonWelcomeDialog
import com.karvo.onboarding.RateAskDialog
import com.karvo.onboarding.RATE_ASK_LESSONS
import com.karvo.onboarding.rateAskDue
import com.karvo.onboarding.ShareAsk
import com.karvo.onboarding.ShareAskDialog
import com.karvo.onboarding.shareAsk
import java.time.ZoneId
import com.karvo.domain.studentKey
import com.karvo.ui.overview.StudentScreen
import com.karvo.ui.overview.BadgesScreen
import com.karvo.ui.overview.BadgeUnlock
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import com.karvo.ui.overview.OverviewViewModel
import com.karvo.ui.components.swipeBack
import com.karvo.ui.link.LinkedPcsScreen
import com.karvo.ui.report.ReportScreen
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import com.karvo.ui.theme.LocalTabBarSpace
import com.karvo.ui.theme.KarvoMotion
import kotlinx.coroutines.delay
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import com.karvo.ui.racers.RacerScreen
import com.karvo.ui.racers.RacerVideoPlayer
import com.karvo.ui.racers.RacersScreen
import com.karvo.ui.racers.SquadScreen
import com.karvo.ui.racers.TrainingScreen
import com.karvo.ui.racers.RacerIcon
import com.karvo.ui.components.accentGold
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.karvo.onboarding.LocalTour
import com.karvo.onboarding.StartScreen
import com.karvo.onboarding.TourOverlay
import com.karvo.onboarding.TourState
import com.karvo.onboarding.WelcomeDialog
import com.karvo.onboarding.WhatsNewDialog
import com.karvo.onboarding.startScreen
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.karvo.BuildConfig
import com.karvo.KarvoApp
import com.karvo.R
import com.karvo.data.Lesson
import com.karvo.domain.AnnouncementPlace
import com.karvo.ui.components.LocalOpenPlace
import com.karvo.ui.news.NewsScreen
import com.karvo.ui.backup.BackupsScreen
import com.karvo.ui.backup.RestoreScreen
import com.karvo.ui.edit.EditLessonScreen
import com.karvo.ui.edit.NewLessonsScreen
import com.karvo.ui.lessons.LessonsScreen
import com.karvo.ui.moments.CameraScreen
import com.karvo.ui.moments.DayRecapScreen
import com.karvo.ui.moments.LocalNavAnimation
import com.karvo.ui.moments.LocalSharedTransition
import com.karvo.ui.moments.MomentViewerScreen
import com.karvo.ui.moments.MomentsScreen
import com.karvo.ui.overview.MonthDetailScreen
import com.karvo.ui.overview.OverviewScreen
import com.karvo.ui.settings.SettingsScreen
import com.karvo.ui.theme.AlpineBackdrop
import com.karvo.ui.theme.AlpineNight
import com.karvo.ui.theme.BackdropFigure
import com.karvo.ui.theme.BackdropFigureLayer
import com.karvo.ui.theme.isAlpineNight
import com.karvo.ui.update.UpdateDialogs
import com.karvo.ui.update.UpdateViewModel
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.launch

/** Lessons, Overview and Settings live side by side in one swipeable pager. */
const val ROUTE_HOME = "home"
const val ROUTE_EDIT = "edit?id={id}"
const val ROUTE_MONTH = "month/{year}/{month}"
const val ROUTE_BACKUPS = "backups"
const val ROUTE_LINKED_PCS = "linked-pcs"
const val ROUTE_REPORT = "report"
const val ROUTE_NEWS = "news"
const val ROUTE_RESTORE = "restore/{fileName}"
const val ROUTE_CAMERA = "camera"
const val ROUTE_MOMENTS = "moments"
const val ROUTE_MOMENT = "moment/{date}/{index}"
const val ROUTE_DAY = "day/{date}"
const val ROUTE_STUDENT = "student/{key}"
const val ROUTE_BADGES = "badges"
const val ROUTE_SQUAD = "squad"
const val ROUTE_TRAINING = "training?id={id}"
const val ROUTE_RACER = "racer/{id}"

/** Anyone in the imported race results (from a circuit's standings), by name and birth year. */
fun resultsRacerRoute(name: String, year: Int?, circuit: String? = null) =
    "results-racer?name=${android.net.Uri.encode(name)}&year=${year ?: -1}&circuit=${android.net.Uri.encode(circuit.orEmpty())}"

fun trainingRoute(id: Long? = null): String = if (id == null) "training" else "training?id=$id"
fun dayRoute(date: LocalDate): String = "day/$date"
fun momentRoute(date: LocalDate, index: Int): String = "moment/$date/$index"

fun editRoute(id: Long? = null): String = "edit?id=${id ?: -1L}"

fun monthRoute(m: YearMonth): String = "month/${m.year}/${m.monthValue}"

fun studentRoute(name: String): String = "student/${Uri.encode(studentKey(name))}"

fun restoreRoute(fileName: String): String = "restore/${Uri.encode(fileName)}"

/** The pager's pages, in order; Racers (Agonisti) only when it's on in Settings. */
private enum class Page(@StringRes val labelRes: Int, val icon: ImageVector) {
    Lessons(R.string.lessons, Icons.AutoMirrored.Filled.List),
    Racers(R.string.racers, RacerIcon),
    Overview(R.string.overview, Icons.Filled.BarChart),
    Settings(R.string.settings, Icons.Filled.Settings),
}

/** The tour numbers its pages as they were before Racers: 0 Lessons, 1 Overview, 2 Settings; Racers came after, as 3. */
private val TOUR_PAGES = listOf(Page.Lessons, Page.Overview, Page.Settings, Page.Racers)

/** The screen a tour step opens over the home pages, or null for the home pages themselves. */
private fun tourRoute(screen: com.karvo.onboarding.TourScreen): String? = when (screen) {
    com.karvo.onboarding.TourScreen.NewTraining -> ROUTE_TRAINING
    com.karvo.onboarding.TourScreen.Setup -> ROUTE_SQUAD
    else -> null
}

/** [splashLeaving] turns true when the splash starts to fade: the first screen then rises into place. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun KarvoNavHost(splashLeaving: Boolean = false, addLessonRequests: Int = 0) {
    val navController = rememberNavController()
    // The widget's +: each new request opens a new lesson on top of whatever is showing.
    LaunchedEffect(addLessonRequests) { if (addLessonRequests > 0) navController.navigate(editRoute()) }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBar = currentRoute == ROUTE_HOME
    // Hoisted so the selected page survives opening a lesson, a month or Backups and coming back.
    val context = LocalContext.current
    // Null until read: the tab bar waits for it, or a Racers tab would animate in on every start.
    val racers by remember { (context.applicationContext as KarvoApp).container.settingsRepository.racers }.collectAsState(initial = null)
    val pages = if (racers == true) Page.entries else Page.entries - Page.Racers
    // The pager keeps its first lambdas (page count, keys): they read this state, not a captured list, or a page added
    // later is asked for in the old list and crashes.
    val currentPages by rememberUpdatedState(pages)
    val pagerState = rememberPagerState { currentPages.size }
    val pagerScope = rememberCoroutineScope()
    // A far tab tap fades through instead of sliding across the pages in between: the page fades out, the new one fades
    // in growing slightly into place, while the mountains glide over. The next page still slides. The tab lights at once.
    val through = remember { Animatable(1f) }
    val tabDrift = remember { Animatable(0f) }
    var tabDriftOn by remember { mutableStateOf(false) }
    var tappedPage by remember { mutableStateOf<Int?>(null) }
    val pagerDrift: () -> Float = {
        val p = pagerState.currentPage
        val f = pagerState.currentPageOffsetFraction
        val laidOut = pagerState.layoutInfo.visiblePagesInfo
        fun place(i: Int): Float = ((laidOut.firstOrNull { it.index == i }?.key ?: currentPages.getOrNull(i)) as? Page)?.ordinal?.toFloat() ?: i.toFloat()
        val here = place(p)
        if (f == 0f) here else here + (place(if (f > 0f) p + 1 else p - 1) - here) * kotlin.math.abs(f)
    }
    val backdropDrift: () -> Float = { if (tabDriftOn) tabDrift.value else pagerDrift() }
    val goToPage: (Page) -> Unit = { page ->
        pagerScope.launch {
            val to = currentPages.indexOf(page).coerceAtLeast(0)
            val distance = kotlin.math.abs(to - pagerState.currentPage)
            if (distance == 0) return@launch
            tappedPage = to
            try {
                if (distance == 1) {
                    pagerState.animateScrollToPage(to, animationSpec = tween(400, easing = FastOutSlowInEasing))
                } else {
                    tabDrift.snapTo(pagerDrift())
                    tabDriftOn = true
                    val glide = launch { tabDrift.animateTo(page.ordinal.toFloat(), tween(420, easing = FastOutSlowInEasing)) }
                    through.animateTo(0f, tween(110, easing = FastOutLinearInEasing))
                    pagerState.scrollToPage(to)
                    through.animateTo(1f, tween(260, easing = LinearOutSlowInEasing))
                    glide.join()
                }
            } finally {
                through.snapTo(1f)
                tabDriftOn = false
                if (tappedPage == to) tappedPage = null
            }
        }
    }

    // The pages rise in as the splash leaves, the tab bar a moment later. At rest (and if no splash ever leaves) both are in place.
    val arrive = remember { Animatable(1f) }
    val arriveBar = remember { Animatable(1f) }
    LaunchedEffect(splashLeaving) {
        if (!splashLeaving) return@LaunchedEffect
        arrive.snapTo(0f); arriveBar.snapTo(0f)
        launch { arrive.animateTo(1f, tween(KarvoMotion.Long, easing = KarvoMotion.Ease)) }
        delay(120)
        arriveBar.animateTo(1f, tween(KarvoMotion.Long, easing = KarvoMotion.Ease))
    }
    fun Modifier.arriving(progress: Animatable<Float, *>) = graphicsLayer { alpha = progress.value; translationY = (1f - progress.value) * 24.dp.toPx() }

    // Outside the NavHost, so this ViewModel is scoped to the activity and the update flow survives navigation.
    val updateViewModel: UpdateViewModel? =
        if (BuildConfig.UPDATER) viewModel<UpdateViewModel>(factory = UpdateViewModel.Factory).also { UpdateDialogs(it) } else null

    // Hoisted here so the Undo snackbar survives leaving the Lessons screen.
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarScope = rememberCoroutineScope()
    val lessonRepository = (context.applicationContext as KarvoApp).container.lessonRepository
    val showMessage: (String) -> Unit = { message ->
        snackbarScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }
    // [onKept] runs once the message is gone and Undo wasn't tapped.
    fun showUndoFor(message: String, onKept: suspend () -> Unit = {}, undo: suspend () -> Unit) {
        snackbarScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message,
                actionLabel = context.getString(R.string.undo),
                duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) undo() else onKept()
        }
    }
    val showUndo: (Lesson) -> Unit = { lesson -> showUndoFor(context.getString(R.string.lesson_deleted)) { lessonRepository.restore(lesson) } }

    // First launch: welcome (+ quick tour); after an update: what's new. Decided once, then the version is remembered.
    val tour = remember { TourState() }
    // Lessons and Overview show example lessons while the tour runs on an empty app.
    LaunchedEffect(tour) {
        val running = (context.applicationContext as KarvoApp).container.tourRunning
        androidx.compose.runtime.snapshotFlow { tour.index != null }.collect { running.value = it }
    }
    var start by remember { mutableStateOf(StartScreen.None) }
    // The new-season card, shown once a season (after Welcome / What's new, if those are due too).
    var seasonCard by remember { mutableStateOf<SeasonWelcome?>(null) }
    // A badge's unlock moment waits until Welcome / What's new / the season card have been decided.
    var startDecided by remember { mutableStateOf(false) }
    // Counted at launch only, so the rating is never asked right after saving a lesson, where the share popup has its turn.
    var lessonsAtStart by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        val container = (context.applicationContext as KarvoApp).container
        val settings = container.settingsRepository
        val all = lessonRepository.allLessons()
        val screen = startScreen(settings.lastSeenVersion.first(), BuildConfig.VERSION_NAME, all.isNotEmpty())
        settings.setLastSeenVersion(BuildConfig.VERSION_NAME)
        val today = LocalDate.now(runCatching { ZoneId.of(settings.timeZoneId.first()) }.getOrDefault(ZoneId.systemDefault()))
        val startMonth = settings.seasonStartMonth.first()
        val card = seasonWelcome(all, today, startMonth, settings.welcomedSeason.first(), com.karvo.domain.Pay(container.rateRepository.all()))
        settings.setWelcomedSeason(seasonOf(today, startMonth).startYear)
        if (screen != StartScreen.None) kotlinx.coroutines.delay(700) // after the splash, so its animations are seen
        start = screen
        seasonCard = card
        lessonsAtStart = all.size
        startDecided = true
    }
    // Asked once, when the "saved" message with its Undo is gone, on the home pages and after any badge (see below).
    var pendingShareAsk by rememberSaveable { mutableStateOf<ShareAsk?>(null) }
    var askedNow by remember { mutableStateOf(false) } // one favour at a time: after one, the other waits for another launch
    val askToShare: suspend (Int) -> Unit = { added ->
        val asked = askedNow || (context.applicationContext as KarvoApp).container.settingsRepository.shareAsked.first()
        shareAsk(lessonRepository.allLessons().size, added, asked)?.let { pendingShareAsk = it }
    }
    // An announcement's button: opens its place in Karvo, from the home pages or from News from Karvo.
    val openPlace: (AnnouncementPlace) -> Unit = { place ->
        fun showPage(page: Page) {
            if (currentRoute == ROUTE_HOME) { goToPage(page); return }
            // Home isn't on screen: the pager is set to the page first, without the slide.
            pagerScope.launch { pagerState.scrollToPage(currentPages.indexOf(page).coerceAtLeast(0)) }
            navController.popBackStack(ROUTE_HOME, inclusive = false)
        }
        backStackEntry?.let { entry ->
            dropUnlessResumedNow(entry) {
                when (place) {
                    AnnouncementPlace.NewLesson -> navController.navigate(editRoute())
                    // Switched off, Athletes is turned on in Settings.
                    AnnouncementPlace.Athletes -> showPage(if (racers == true) Page.Racers else Page.Settings)
                    AnnouncementPlace.Overview -> showPage(Page.Overview)
                    AnnouncementPlace.Settings -> showPage(Page.Settings)
                    AnnouncementPlace.Backups -> navController.navigate(ROUTE_BACKUPS)
                }
            }
        }
    }
    when (start) {
        StartScreen.Welcome -> WelcomeDialog(onTour = { start = StartScreen.None; tour.start() }, onSkip = { start = StartScreen.None })
        StartScreen.WhatsNew -> WhatsNewDialog(onDismiss = { start = StartScreen.None })
        StartScreen.None -> seasonCard?.let { SeasonWelcomeDialog(it, onDismiss = { seasonCard = null }) }
            ?: if (startDecided) com.karvo.ui.components.BigAnnouncement(openPlace) else Unit
    }

    val rateList by remember { (context.applicationContext as KarvoApp).container.rateRepository.observe() }.collectAsState(emptyList())
    val pay = remember(rateList) { com.karvo.domain.Pay(rateList) }
    CompositionLocalProvider(LocalTour provides tour, LocalOpenPlace provides openPlace, com.karvo.ui.components.LocalPay provides pay) {
    Box {
    Scaffold(
        contentWindowInsets = WindowInsets(0),
        snackbarHost = {
            // On the new lessons page it stays clear of Save.
            SnackbarHost(snackbarHostState, if (showBar) Modifier else Modifier.navigationBarsPadding().padding(bottom = if (currentRoute == ROUTE_EDIT) 74.dp else 0.dp))
        },
        bottomBar = {
            // Fades with the pages (NavHost's default 700 ms fade), so coming back from a subpage it doesn't pop in ahead of them.
            // ModulateAlpha, not AnimatedVisibility's fade: that draws offscreen, clipped to the bar, and cuts its shadow until the end.
            val barAlpha by animateFloatAsState(if (showBar) 1f else 0f, tween(700), label = "tabBar")
            if (racers != null && (showBar || barAlpha > 0f)) {
                TabBar(
                    pages,
                    selected = tappedPage ?: pagerState.targetPage,
                    onSelect = goToPage,
                    // One layer for the splash arrival and the fade, both through ModulateAlpha so the shadow fades with the bar.
                    modifier = Modifier.graphicsLayer {
                        alpha = arriveBar.value * barAlpha
                        translationY = (1f - arriveBar.value) * 24.dp.toPx()
                        compositingStrategy = CompositingStrategy.ModulateAlpha
                    },
                )
            }
        },
    ) { padding ->
        // Every navigating callback is wrapped in dropUnlessResumed so double taps and taps during a
        // transition are ignored; back/done use navigateUp, which never pops the start destination.
        // Shared elements let a moment's photo and Share button fly between the day page and the viewer.
        SharedTransitionLayout {
        CompositionLocalProvider(LocalSharedTransition provides this) {
        // Home on the Athletes' deeper pages: back to the Athletes page, on Races.
        var showRaces by remember { mutableStateOf(0) }
        val racesHome = { showRaces++; navController.popBackStack(ROUTE_HOME, inclusive = false); Unit }
        // The NavHost fills the screen, so the backdrop continues behind the floating tab bar, and so do the pages' lists.
        NavHost(navController, startDestination = ROUTE_HOME) {
            composable(ROUTE_HOME) { entry ->
                // Back on Overview or Settings returns to Lessons; on Lessons it leaves the app as before.
                BackHandler(enabled = pagerState.currentPage != 0) { goToPage(Page.Lessons) }
                // The sky stays still while the pages slide over it; the ranges drift a little with them.
                AlpineBackdrop(BackdropFigure.None, drift = backdropDrift) {
                    // The pages reach the bottom of the screen and scroll on under the tab bar; they end its height up.
                    CompositionLocalProvider(LocalTabBarSpace provides padding.calculateBottomPadding()) {
                    // With only the neighbour kept, leaving Lessons built Settings mid-swipe and stalled the drag for
                    // ~160 ms. Settings is built ahead instead, once the splash has gone (not during it: that delays
                    // the first screen), while the person is still looking at Lessons.
                    var allPages by remember { mutableStateOf(false) }
                    LaunchedEffect(splashLeaving) {
                        kotlinx.coroutines.delay(if (splashLeaving) 1_000 else 3_000) // the fallback in case no splash exit comes
                        allPages = true
                    }
                    // Keyed by page: switching Racers on or off keeps you on the page you're looking at.
                    HorizontalPager(
                        pagerState,
                        Modifier.arriving(arrive).graphicsLayer {
                            alpha = through.value
                            val grow = 0.97f + 0.03f * through.value
                            scaleX = grow; scaleY = grow
                        },
                        beyondViewportPageCount = if (allPages) pages.size - 1 else 1,
                        key = { currentPages.getOrNull(it) ?: it },
                    ) { index ->
                        val isCurrent = pagerState.settledPage == index
                        when (currentPages.getOrNull(index)) {
                            Page.Lessons -> LessonsScreen(
                                onAdd = dropUnlessResumed { navController.navigate(editRoute()) },
                                onEdit = { id -> dropUnlessResumedNow(entry) { navController.navigate(editRoute(id)) } },
                                onDeleted = showUndo,
                                onOpenCamera = dropUnlessResumed { navController.navigate(ROUTE_CAMERA) },
                                onOpenMoments = dropUnlessResumed { navController.navigate(ROUTE_MOMENTS) },
                                onOpenDay = { date -> dropUnlessResumedNow(entry) { navController.navigate(dayRoute(date)) } },
                                onOpenReport = dropUnlessResumed { navController.navigate(ROUTE_REPORT) },
                            )
                            Page.Racers -> {
                                // Off screen (e.g. just switched on from Settings), it's built a moment later, once the
                                // switch, the tab bar and the welcome card have finished moving, so they don't stutter.
                                var ready by remember { mutableStateOf(pagerState.currentPage == index) }
                                LaunchedEffect(Unit) { if (!ready) { delay(1_500); ready = true } }
                                if (ready || pagerState.currentPage == index) RacersScreen(
                                    onOpenSquad = { dropUnlessResumedNow(entry) { navController.navigate(ROUTE_SQUAD) } },
                                    onAddTraining = { dropUnlessResumedNow(entry) { navController.navigate(trainingRoute()) } },
                                    onOpenTraining = { id -> dropUnlessResumedNow(entry) { navController.navigate(trainingRoute(id)) } },
                                    onOpenRacer = { id -> dropUnlessResumedNow(entry) { navController.navigate("racer/$id") } },
                                    onAddRace = { dropUnlessResumedNow(entry) { navController.navigate("race") } },
                                    onOpenRace = { id -> dropUnlessResumedNow(entry) { navController.navigate("race?id=$id") } },
                                    onOpenStandings = { c -> dropUnlessResumedNow(entry) { navController.navigate("standings?circuit=${android.net.Uri.encode(c)}") } },
                                    showRaces = showRaces,
                                )
                            }
                            Page.Overview -> OverviewScreen(
                                onOpenMonth = { month -> dropUnlessResumedNow(entry) { navController.navigate(monthRoute(month)) } },
                                onOpenSettings = { goToPage(Page.Settings) },
                                onOpenStudent = { name -> dropUnlessResumedNow(entry) { navController.navigate(studentRoute(name)) } },
                                onOpenBadges = { dropUnlessResumedNow(entry) { navController.navigate(ROUTE_BADGES) } },
                                isCurrentPage = isCurrent,
                            )
                            null -> Unit
                            Page.Settings -> Box {
                                BackdropFigureLayer(BackdropFigure.Snowflakes)
                                SettingsScreen(
                                    onOpenBackups = dropUnlessResumed { navController.navigate(ROUTE_BACKUPS) },
                                    onOpenReport = dropUnlessResumed { navController.navigate(ROUTE_REPORT) },
                                    onOpenNews = dropUnlessResumed { navController.navigate(ROUTE_NEWS) },
                                    onOpenLinkedPcs = dropUnlessResumed { navController.navigate(ROUTE_LINKED_PCS) },
                                    onCheckForUpdates = updateViewModel?.let { it::checkNow },
                                    onShowTour = tour::start,
                                    isCurrentPage = isCurrent,
                                )
                            }
                        }
                    }
                    }
                }
            }
            // Racers: a session video of one racer, saved in their own gallery folder and linked to the session.
            composable(
                "racer-video/{trainingId}/{racerId}?name={name}",
                arguments = listOf(
                    navArgument("trainingId") { type = NavType.LongType },
                    navArgument("racerId") { type = NavType.LongType },
                    navArgument("name") { type = NavType.StringType; defaultValue = "" },
                ),
            ) { entry ->
                val trainingId = entry.arguments?.getLong("trainingId") ?: 0L
                val racerId = entry.arguments?.getLong("racerId") ?: 0L
                val name = entry.arguments?.getString("name").orEmpty()
                val container = (LocalContext.current.applicationContext as com.karvo.KarvoApp).container
                val scope = rememberCoroutineScope()
                CameraScreen(
                    onClose = { navController.navigateUp() },
                    racerVideo = { container.momentStore.racerVideoOutput(name, java.time.LocalDateTime.now()) },
                    onRecorded = { uri ->
                        // NonCancellable: the camera closes right after, the link must still be saved.
                        scope.launch(kotlinx.coroutines.NonCancellable) {
                            container.trainingDao.insertVideo(com.karvo.data.TrainingVideo(trainingId = trainingId, racerId = racerId, uri = uri.toString(), takenAt = System.currentTimeMillis()))
                        }
                    },
                )
            }
            // Racers: a session video played inside Karvo.
            composable(
                "racer-player?uri={uri}&title={title}",
                arguments = listOf(navArgument("uri") { type = NavType.StringType; defaultValue = "" }, navArgument("title") { type = NavType.StringType; defaultValue = "" }),
                // A quick fade: during a long crossfade the page underneath keeps drawing while the video starts.
                enterTransition = { androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(150)) },
                popExitTransition = { androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(150)) },
            ) { entry ->
                RacerVideoPlayer(
                    uri = entry.arguments?.getString("uri").orEmpty(),
                    title = entry.arguments?.getString("title").orEmpty(),
                    onClose = dropUnlessResumed { navController.navigateUp() },
                )
            }
            composable(ROUTE_CAMERA) {
                CameraScreen(
                    // Not dropUnlessResumed: the camera also closes by itself right after a capture.
                    onClose = { navController.navigateUp() },
                )
            }
            composable(ROUTE_MOMENTS) { entry ->
                AlpineBackdrop(BackdropFigure.None) {
                    MomentsScreen(
                        onBack = dropUnlessResumed { navController.navigateUp() },
                        onOpenCamera = dropUnlessResumed { navController.navigate(ROUTE_CAMERA) },
                        onOpenDay = { date -> dropUnlessResumedNow(entry) { navController.navigate(dayRoute(date)) } },
                    )
                }
            }
            composable(ROUTE_DAY, arguments = listOf(navArgument("date") { type = NavType.StringType })) { entry ->
                val date = entry.arguments?.getString("date")?.let(LocalDate::parse) ?: return@composable
                CompositionLocalProvider(LocalNavAnimation provides this) {
                AlpineBackdrop(BackdropFigure.None) {
                    DayRecapScreen(
                        date,
                        onBack = dropUnlessResumed { navController.navigateUp() },
                        onOpenMoment = { day, index -> dropUnlessResumedNow(entry) { navController.navigate(momentRoute(day, index)) } },
                        onEditLesson = { id -> dropUnlessResumedNow(entry) { navController.navigate(editRoute(id)) } },
                        onOpenCamera = dropUnlessResumed { navController.navigate(ROUTE_CAMERA) },
                    )
                }
                }
            }
            composable(
                ROUTE_MOMENT,
                arguments = listOf(
                    navArgument("date") { type = NavType.StringType },
                    navArgument("index") { type = NavType.IntType },
                ),
            ) { entry ->
                val date = entry.arguments?.getString("date")?.let(LocalDate::parse) ?: return@composable
                CompositionLocalProvider(LocalNavAnimation provides this) {
                    MomentViewerScreen(date, entry.arguments?.getInt("index") ?: 0, onBack = dropUnlessResumed { navController.navigateUp() })
                }
            }
            composable(ROUTE_LINKED_PCS) {
                val goBack = dropUnlessResumed { navController.navigateUp() }
                AlpineBackdrop(BackdropFigure.None, Modifier.swipeBack(onBack = goBack)) {
                    LinkedPcsScreen(onBack = goBack, showMessage = showMessage)
                }
            }
            composable(ROUTE_REPORT) {
                val goBack = dropUnlessResumed { navController.navigateUp() }
                AlpineBackdrop(BackdropFigure.None, Modifier.swipeBack(onBack = goBack)) {
                    ReportScreen(onBack = goBack, showMessage = showMessage)
                }
            }
            composable(ROUTE_NEWS) {
                val goBack = dropUnlessResumed { navController.navigateUp() }
                AlpineBackdrop(BackdropFigure.None, Modifier.swipeBack(onBack = goBack)) { NewsScreen(onBack = goBack) }
            }
            composable(ROUTE_BACKUPS) { entry ->
                val goBack = dropUnlessResumed { navController.navigateUp() }
                AlpineBackdrop(BackdropFigure.None, Modifier.swipeBack(onBack = goBack)) {
                    BackupsScreen(
                        onBack = goBack,
                        onRestore = { fileName -> dropUnlessResumedNow(entry) { navController.navigate(restoreRoute(fileName)) } },
                        showMessage = showMessage,
                    )
                }
            }
            composable(ROUTE_RESTORE, arguments = listOf(navArgument("fileName") { type = NavType.StringType })) { entry ->
                val fileName = entry.arguments?.getString("fileName") ?: return@composable
                val goBack = dropUnlessResumed { navController.navigateUp() }
                AlpineBackdrop(BackdropFigure.None, Modifier.swipeBack(onBack = goBack)) {
                    RestoreScreen(
                        fileName = fileName,
                        onBack = goBack,
                        onRestored = { count ->
                            navController.popBackStack(ROUTE_BACKUPS, inclusive = false)
                            showMessage(context.resources.getQuantityString(R.plurals.restored_lessons, count, count))
                        },
                    )
                }
            }
            composable(
                ROUTE_EDIT,
                arguments = listOf(navArgument("id") { type = NavType.LongType; defaultValue = -1L }),
            ) { entry ->
                val id = entry.arguments?.getLong("id") ?: -1L
                val goBack = dropUnlessResumed { navController.navigateUp() }
                if (id == -1L) NewLessonsScreen(
                    onBack = goBack,
                    onOpenLesson = { saved -> dropUnlessResumedNow(entry) { navController.navigate(editRoute(saved)) } },
                    onDeleted = showUndo,
                    onRemoved = { putBack -> showUndoFor(context.getString(R.string.lesson_removed)) { putBack() } },
                    onSaved = { ids ->
                        goBack()
                        showUndoFor(context.resources.getQuantityString(R.plurals.lessons_saved, ids.size, ids.size), onKept = { askToShare(ids.size) }) {
                            ids.forEach { new -> lessonRepository.get(new)?.let { lessonRepository.delete(it) } }
                        }
                    },
                ) else AlpineBackdrop(BackdropFigure.None, Modifier.swipeBack(onBack = goBack)) {
                    EditLessonScreen(lessonId = id, onDone = goBack)
                }
            }
            composable(ROUTE_STUDENT, arguments = listOf(navArgument("key") { type = NavType.StringType })) { entry ->
                val key = entry.arguments?.getString("key") ?: return@composable
                val goBack = dropUnlessResumed { navController.navigateUp() }
                AlpineBackdrop(BackdropFigure.None, Modifier.swipeBack(onBack = goBack)) {
                    StudentScreen(
                        studentKey = key,
                        onEdit = { id -> dropUnlessResumedNow(entry) { navController.navigate(editRoute(id)) } },
                        onBack = goBack,
                    )
                }
            }
            composable(
                ROUTE_TRAINING,
                arguments = listOf(navArgument("id") { type = NavType.LongType; defaultValue = -1L }),
            ) { entry ->
                val id = entry.arguments?.getLong("id") ?: -1L
                val goBack = dropUnlessResumed { navController.navigateUp() }
                AlpineBackdrop(BackdropFigure.None, Modifier.swipeBack(onBack = goBack)) {
                    TrainingScreen(
                        trainingId = id.takeIf { it != -1L },
                        onDone = goBack,
                        onFilm = { t, r, name -> navController.navigate("racer-video/$t/$r?name=${android.net.Uri.encode(name)}") },
                        onPlayVideo = { uri, title -> navController.navigate("racer-player?uri=${android.net.Uri.encode(uri)}&title=${android.net.Uri.encode(title)}") },
                    )
                }
            }
            composable("race?id={id}", arguments = listOf(navArgument("id") { type = NavType.LongType; defaultValue = -1L })) { entry ->
                val id = entry.arguments?.getLong("id") ?: -1L
                val goBack = dropUnlessResumed { navController.navigateUp() }
                AlpineBackdrop(BackdropFigure.None, Modifier.swipeBack(onBack = goBack)) { com.karvo.ui.racers.RaceScreen(raceId = id.takeIf { it != -1L }, onDone = goBack, onHome = racesHome) }
            }
            composable("standings?circuit={circuit}", arguments = listOf(navArgument("circuit") { type = NavType.StringType; defaultValue = "" })) { entry ->
                val circuit = entry.arguments?.getString("circuit").orEmpty()
                val goBack = dropUnlessResumed { navController.navigateUp() }
                AlpineBackdrop(BackdropFigure.None, Modifier.swipeBack(onBack = goBack)) { com.karvo.ui.racers.StandingsScreen(circuit, onBack = goBack, onOpenRacer = { n, y -> navController.navigate(resultsRacerRoute(n, y, circuit)) }, onHome = racesHome) }
            }
            composable(
                "results-racer?name={name}&year={year}&circuit={circuit}",
                arguments = listOf(
                    navArgument("name") { type = NavType.StringType; defaultValue = "" },
                    navArgument("year") { type = NavType.IntType; defaultValue = -1 },
                    navArgument("circuit") { type = NavType.StringType; defaultValue = "" },
                ),
            ) { entry ->
                val name = entry.arguments?.getString("name").orEmpty()
                val year = entry.arguments?.getInt("year")?.takeIf { it != -1 }
                val circuit = entry.arguments?.getString("circuit")?.takeIf { it.isNotEmpty() }
                val goBack = dropUnlessResumed { navController.navigateUp() }
                AlpineBackdrop(BackdropFigure.None, Modifier.swipeBack(onBack = goBack)) {
                    com.karvo.ui.racers.ResultsRacerScreen(
                        name, year, circuit,
                        onBack = goBack,
                        onOpenRace = { r -> navController.navigate("race?id=$r") },
                        onOpenCircuit = { c -> navController.navigate("standings?circuit=${android.net.Uri.encode(c)}") },
                        onOpenAthlete = { id -> navController.navigate("racer/$id") },
                        onOpenLifetime = { navController.navigate(resultsRacerRoute(name, year)) },
                        onHome = racesHome,
                    )
                }
            }
            composable(ROUTE_RACER, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                val id = entry.arguments?.getLong("id") ?: -1L
                val goBack = dropUnlessResumed { navController.navigateUp() }
                AlpineBackdrop(BackdropFigure.None, Modifier.swipeBack(onBack = goBack)) {
                    RacerScreen(
                        racerId = id,
                        onBack = goBack,
                        onOpenTraining = { t -> navController.navigate(trainingRoute(t)) },
                        onPlayVideo = { uri, title -> navController.navigate("racer-player?uri=${android.net.Uri.encode(uri)}&title=${android.net.Uri.encode(title)}") },
                        onOpenRace = { r -> navController.navigate("race?id=$r") },
                        onOpenCircuit = { c -> navController.navigate("standings?circuit=${android.net.Uri.encode(c)}") },
                        onHome = racesHome,
                    )
                }
            }
            composable(ROUTE_SQUAD) {
                val goBack = dropUnlessResumed { navController.navigateUp() }
                AlpineBackdrop(BackdropFigure.None, Modifier.swipeBack(onBack = goBack)) { SquadScreen(onBack = goBack) }
            }
            composable(ROUTE_BADGES) { entry ->
                // Overview's own ViewModel (it lives on the home entry), so the badge follows the season picked there.
                val home = remember(entry) { navController.getBackStackEntry(ROUTE_HOME) }
                val goBack = dropUnlessResumed { navController.navigateUp() }
                AlpineBackdrop(BackdropFigure.None, Modifier.swipeBack(onBack = goBack)) {
                    BadgesScreen(viewModel(home, factory = OverviewViewModel.Factory), onBack = goBack)
                }
            }
            composable(
                ROUTE_MONTH,
                arguments = listOf(
                    navArgument("year") { type = NavType.IntType },
                    navArgument("month") { type = NavType.IntType },
                ),
            ) { entry ->
                val year = entry.arguments?.getInt("year") ?: return@composable
                val month = entry.arguments?.getInt("month") ?: return@composable
                val goBack = dropUnlessResumed { navController.navigateUp() }
                AlpineBackdrop(BackdropFigure.None, Modifier.swipeBack(onBack = goBack)) {
                    MonthDetailScreen(
                        month = YearMonth.of(year, month),
                        onEdit = { id -> dropUnlessResumedNow(entry) { navController.navigate(editRoute(id)) } },
                        onBack = goBack,
                    )
                }
            }
        }
        }
        }
    }
    // The tour runs on the home pages and on the screens its steps open (the Racers tour: a new session, Setup);
    // going anywhere else ends it. When it ends on one of those screens, it goes back home.
    val tourRoutes = tour.steps.mapNotNullTo(mutableSetOf(ROUTE_HOME)) { tourRoute(it.screen) }
    if (tour.current != null && currentRoute !in tourRoutes) tour.stop()
    var tourLeftHome by remember { mutableStateOf(false) }
    LaunchedEffect(tour.current == null) {
        if (tour.current == null && tourLeftHome) { tourLeftHome = false; navController.popBackStack(ROUTE_HOME, inclusive = false) }
    }
    // The phone's Back ends the tour (and goes home, above). Registered again after each step and screen change, so it
    // comes after the handlers of a screen the tour just opened and wins over them.
    key(tour.current, currentRoute) { BackHandler(enabled = tour.current != null) { tour.stop() } }
    TourOverlay(tour) { step ->
        goToPage(TOUR_PAGES[step.page])
        val route = tourRoute(step.screen)
        when {
            route == null -> if (navController.currentDestination?.route != ROUTE_HOME) navController.popBackStack(ROUTE_HOME, inclusive = false)
            navController.currentDestination?.route != route -> {
                tourLeftHome = true
                navController.navigate(if (route == ROUTE_TRAINING) trainingRoute() else route) { popUpTo(ROUTE_HOME) }
            }
        }
    }
    val badgeWatch = (context.applicationContext as KarvoApp).container.badgeWatch
    val unlocked by badgeWatch.celebrate.collectAsState()
    unlocked?.takeIf { startDecided && start == StartScreen.None && seasonCard == null && currentRoute != ROUTE_CAMERA }?.let { badge ->
        BadgeUnlock(
            badge,
            onDone = { badgeWatch.celebrated(badge) },
            onSeeBadges = {
                badgeWatch.celebrated(badge)
                navController.navigate(ROUTE_BADGES) { launchSingleTop = true }
            },
        )
    }
    pendingShareAsk?.takeIf { unlocked == null && currentRoute == ROUTE_HOME && tour.current == null }?.let { ask ->
        ShareAskDialog(ask, onDone = {
            pendingShareAsk = null
            askedNow = true
            snackbarScope.launch { (context.applicationContext as KarvoApp).container.settingsRepository.setShareAsked() }
        })
    }
    // The rating, Play build only: never in a launch where something else was already shown.
    if (!BuildConfig.UPDATER) {
        val settings = (context.applicationContext as KarvoApp).container.settingsRepository
        val rateAsked by remember { settings.rateAsked }.collectAsState(true)
        val rateAskAt by remember { settings.rateAskAt }.collectAsState(Int.MAX_VALUE)
        val busy = start != StartScreen.None || seasonCard != null || unlocked != null || pendingShareAsk != null || tour.current != null ||
            com.karvo.ui.components.bigAnnouncement() != null
        var rateLater by remember { mutableStateOf(false) }
        LaunchedEffect(busy) { if (busy) rateLater = true }
        if (startDecided && !busy && !rateLater && !askedNow && currentRoute == ROUTE_HOME && rateAskDue(lessonsAtStart, rateAsked, rateAskAt)) {
            RateAskDialog(
                onDone = { askedNow = true; snackbarScope.launch { settings.setRateAsked() } },
                onLater = { askedNow = true; snackbarScope.launch { settings.setRateAskAt(lessonsAtStart + RATE_ASK_LESSONS) } },
            )
        }
    }
    }
    }
}

/**
 * The tab bar: a pill that floats over the backdrop. Each tab is a full-height touch target (64dp) and reads as a
 * selectable tab, like Material's navigation bar did.
 */
@Composable
private fun TabBar(pages: List<Page>, selected: Int, onSelect: (Page) -> Unit, modifier: Modifier = Modifier) {
    val night = isAlpineNight()
    val shape = CircleShape
    // The ground the bar stands on: the foot of the near ridge (the page colour in Classic). It starts a little above
    // the bar, so the pages end softly instead of at a hard line.
    val ground = if (night) AlpineNight.Ground else MaterialTheme.colorScheme.background
    Row(
        modifier
            .drawBehind {
                val rise = 28.dp.toPx()
                drawRect(Brush.verticalGradient(listOf(ground.copy(alpha = 0f), ground), startY = -rise, endY = rise / 2),
                    topLeft = Offset(0f, -rise), size = Size(size.width, size.height + rise))
            }
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp)
            .fillMaxWidth()
            .height(64.dp)
            .shadow(12.dp, shape)
            .clip(shape)
            .background(if (night) AlpineNight.NavBar else MaterialTheme.colorScheme.surfaceContainer)
            .then(if (night) Modifier.border(1.dp, Color.White.copy(alpha = 0.10f), shape) else Modifier)
            .selectableGroup(),
    ) {
        // Every page is laid out; one that comes or goes (Racers, from Settings) animates in and out (see below).
        // Gone pages take no room.
        Page.entries.forEach { tab -> key(tab) { // keyed, so each tab keeps its own animation state as others come and go
            val shown = tab in pages
            // Coming in, one step after the other: the bar makes room, the icon slides in big from the top left to the
            // middle of the tab, then shrinks up into its place, revealing the label as it goes. Going: the label goes,
            // the icon grows big back in the middle, then skis on out to the bottom right, and the room closes.
            // Tabs already there at first show don't animate.
            val room = remember { Animatable(if (shown) 1f else 0f) }
            val slide = remember { Animatable(if (shown) 1f else 0f) } // in from the top left
            val icon = remember { Animatable(if (shown) 1f else 0f) } // 0 big in the middle, 1 small in its place
            val exit = remember { Animatable(0f) } // out to the bottom right
            val pop = remember { Animatable(if (shown) 1f else 0f) }
            LaunchedEffect(shown) {
                // Already where it should be (the bar just appeared): nothing to animate.
                if (if (shown) slide.value == 1f && exit.value == 0f else room.value == 0f) return@LaunchedEffect
                if (shown) {
                    room.animateTo(1f, spring(stiffness = Spring.StiffnessMedium))
                    icon.snapTo(0f)
                    exit.snapTo(0f)
                    slide.snapTo(0f)
                    slide.animateTo(1f, tween(320, easing = FastOutSlowInEasing))
                    launch { icon.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow)) }
                    delay(90) // the label comes up under the rising icon
                    pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow))
                } else {
                    pop.animateTo(0f, tween(120))
                    icon.animateTo(0f, tween(200, easing = FastOutSlowInEasing))
                    exit.animateTo(1f, tween(300, easing = FastOutLinearInEasing))
                    room.animateTo(0f, tween(260, easing = FastOutSlowInEasing))
                }
            }
            if (shown || room.value > 0f) {
            val on = pages.getOrNull(selected) == tab
            // Alpine Night marks the selected tab in glacier blue. Classic uses Material's own pair (on a plain dark
            // theme the primary blue is too dim for small text).
            // Racers is marked in gold, its section's colour.
            val gold = tab == Page.Racers
            val active = when {
                gold -> accentGold()
                night -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurface
            }
            val tint by animateColorAsState(if (on) active else MaterialTheme.colorScheme.onSurfaceVariant, label = "tab")
            Column(
                Modifier
                    .weight(room.value.coerceAtLeast(0.001f))
                    .fillMaxHeight()
                    .selectable(selected = on, role = Role.Tab, enabled = shown, onClick = { onSelect(tab) }),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                // No pill behind the selected tab: only its icon and label take the colour.
                Box(
                    Modifier.size(width = 56.dp, height = 28.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        tab.icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(22.dp).graphicsLayer {
                            // Big (2×) and in the middle of the tab while it arrives or leaves; small in its place
                            // above the label (9dp higher) at rest. Arrives from the top left, leaves to the bottom right.
                            val big = 1f - icon.value
                            translationX = (exit.value - (1f - slide.value)) * 36.dp.toPx()
                            translationY = (exit.value - (1f - slide.value)) * 28.dp.toPx() + big * 9.dp.toPx()
                            val scale = 1f + big
                            scaleX = scale
                            scaleY = scale
                            alpha = slide.value * (1f - exit.value)
                        },
                    )
                }
                Text(
                    stringResource(tab.labelRes),
                    style = MaterialTheme.typography.labelMedium,
                    // Semi-bold when selected: without the pill, Classic's two greys alone are too close.
                    fontWeight = if (on) FontWeight.SemiBold else null,
                    color = tint,
                    maxLines = 1,
                    modifier = Modifier.graphicsLayer {
                        scaleX = pop.value
                        scaleY = pop.value
                        alpha = pop.value.coerceIn(0f, 1f)
                    },
                )
            }
            }
        } }
    }
}

/** Runs [block] only if [entry] is RESUMED; for callbacks that take an argument (dropUnlessResumed takes none). */
private inline fun dropUnlessResumedNow(entry: NavBackStackEntry, block: () -> Unit) {
    if (entry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) block()
}
