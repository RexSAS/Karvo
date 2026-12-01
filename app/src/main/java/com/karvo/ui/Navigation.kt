package com.karvo.ui

import com.karvo.domain.SeasonWelcome
import com.karvo.domain.seasonWelcome
import com.karvo.domain.seasonOf
import com.karvo.onboarding.SeasonWelcomeDialog
import java.time.ZoneId
import com.karvo.domain.studentKey
import com.karvo.ui.overview.StudentScreen
import com.karvo.ui.overview.BadgesScreen
import com.karvo.ui.overview.BadgeUnlock
import androidx.compose.runtime.collectAsState
import com.karvo.ui.overview.OverviewViewModel
import com.karvo.ui.components.swipeBack
import com.karvo.ui.link.LinkedPcsScreen
import com.karvo.ui.report.ReportScreen
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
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
import com.karvo.ui.backup.BackupsScreen
import com.karvo.ui.backup.RestoreScreen
import com.karvo.ui.edit.EditLessonScreen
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
const val ROUTE_RESTORE = "restore/{fileName}"
const val ROUTE_CAMERA = "camera"
const val ROUTE_MOMENTS = "moments"
const val ROUTE_MOMENT = "moment/{date}/{index}"
const val ROUTE_DAY = "day/{date}"
const val ROUTE_STUDENT = "student/{key}"
const val ROUTE_BADGES = "badges"
fun dayRoute(date: LocalDate): String = "day/$date"
fun momentRoute(date: LocalDate, index: Int): String = "moment/$date/$index"

fun editRoute(id: Long? = null): String = "edit?id=${id ?: -1L}"

fun monthRoute(m: YearMonth): String = "month/${m.year}/${m.monthValue}"

fun studentRoute(name: String): String = "student/${Uri.encode(studentKey(name))}"

fun restoreRoute(fileName: String): String = "restore/${Uri.encode(fileName)}"

private data class Tab(@StringRes val labelRes: Int, val icon: ImageVector)

/** Pager pages, in order. */
private val tabs = listOf(
    Tab(R.string.lessons, Icons.AutoMirrored.Filled.List),
    Tab(R.string.overview, Icons.Filled.BarChart),
    Tab(R.string.settings, Icons.Filled.Settings),
)

private const val PAGE_LESSONS = 0
private const val PAGE_OVERVIEW = 1
private const val PAGE_SETTINGS = 2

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
    val pagerState = rememberPagerState { tabs.size }
    val pagerScope = rememberCoroutineScope()
    val goToPage: (Int) -> Unit = { page -> pagerScope.launch { pagerState.animateScrollToPage(page) } }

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
    val context = LocalContext.current
    val lessonRepository = (context.applicationContext as KarvoApp).container.lessonRepository
    val showMessage: (String) -> Unit = { message ->
        snackbarScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }
    val showUndo: (Lesson) -> Unit = { lesson ->
        snackbarScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                context.getString(R.string.lesson_deleted),
                actionLabel = context.getString(R.string.undo),
                duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) lessonRepository.restore(lesson)
        }
    }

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
        startDecided = true
    }
    when (start) {
        StartScreen.Welcome -> WelcomeDialog(onTour = { start = StartScreen.None; tour.start() }, onSkip = { start = StartScreen.None })
        StartScreen.WhatsNew -> WhatsNewDialog(onDismiss = { start = StartScreen.None })
        StartScreen.None -> seasonCard?.let { SeasonWelcomeDialog(it, onDismiss = { seasonCard = null }) }
    }

    val rateList by remember { (context.applicationContext as KarvoApp).container.rateRepository.observe() }.collectAsState(emptyList())
    val pay = remember(rateList) { com.karvo.domain.Pay(rateList) }
    CompositionLocalProvider(LocalTour provides tour, com.karvo.ui.components.LocalPay provides pay) {
    Box {
    Scaffold(
        contentWindowInsets = WindowInsets(0),
        snackbarHost = {
            SnackbarHost(snackbarHostState, if (showBar) Modifier else Modifier.navigationBarsPadding())
        },
        bottomBar = {
            if (showBar) TabBar(selected = pagerState.targetPage, onSelect = goToPage, modifier = Modifier.arriving(arriveBar))
        },
    ) { padding ->
        // Every navigating callback is wrapped in dropUnlessResumed so double taps and taps during a
        // transition are ignored; back/done use navigateUp, which never pops the start destination.
        // Shared elements let a moment's photo and Share button fly between the day page and the viewer.
        SharedTransitionLayout {
        CompositionLocalProvider(LocalSharedTransition provides this) {
        // The NavHost fills the screen, so the backdrop continues behind the floating tab bar, and so do the pages' lists.
        NavHost(navController, startDestination = ROUTE_HOME) {
            composable(ROUTE_HOME) { entry ->
                // Back on Overview or Settings returns to Lessons; on Lessons it leaves the app as before.
                BackHandler(enabled = pagerState.currentPage != PAGE_LESSONS) { goToPage(PAGE_LESSONS) }
                // The sky stays still while the pages slide over it; the ranges drift a little with them.
                AlpineBackdrop(BackdropFigure.None, drift = { pagerState.currentPage + pagerState.currentPageOffsetFraction }) {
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
                    HorizontalPager(pagerState, Modifier.arriving(arrive), beyondViewportPageCount = if (allPages) 2 else 1) { page ->
                        val isCurrent = pagerState.settledPage == page
                        when (page) {
                            PAGE_LESSONS -> LessonsScreen(
                                onAdd = dropUnlessResumed { navController.navigate(editRoute()) },
                                onEdit = { id -> dropUnlessResumedNow(entry) { navController.navigate(editRoute(id)) } },
                                onDeleted = showUndo,
                                onOpenCamera = dropUnlessResumed { navController.navigate(ROUTE_CAMERA) },
                                onOpenMoments = dropUnlessResumed { navController.navigate(ROUTE_MOMENTS) },
                                onOpenDay = { date -> dropUnlessResumedNow(entry) { navController.navigate(dayRoute(date)) } },
                            )
                            PAGE_OVERVIEW -> OverviewScreen(
                                onOpenMonth = { month -> dropUnlessResumedNow(entry) { navController.navigate(monthRoute(month)) } },
                                onOpenSettings = { goToPage(PAGE_SETTINGS) },
                                onOpenStudent = { name -> dropUnlessResumedNow(entry) { navController.navigate(studentRoute(name)) } },
                                onOpenBadges = { dropUnlessResumedNow(entry) { navController.navigate(ROUTE_BADGES) } },
                                isCurrentPage = isCurrent,
                            )
                            else -> Box {
                                BackdropFigureLayer(BackdropFigure.Snowflakes)
                                SettingsScreen(
                                    onOpenBackups = dropUnlessResumed { navController.navigate(ROUTE_BACKUPS) },
                                    onOpenReport = dropUnlessResumed { navController.navigate(ROUTE_REPORT) },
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
                AlpineBackdrop(BackdropFigure.None, Modifier.swipeBack(goBack)) {
                    LinkedPcsScreen(onBack = goBack, showMessage = showMessage)
                }
            }
            composable(ROUTE_REPORT) {
                val goBack = dropUnlessResumed { navController.navigateUp() }
                AlpineBackdrop(BackdropFigure.None, Modifier.swipeBack(goBack)) {
                    ReportScreen(onBack = goBack, showMessage = showMessage)
                }
            }
            composable(ROUTE_BACKUPS) { entry ->
                val goBack = dropUnlessResumed { navController.navigateUp() }
                AlpineBackdrop(BackdropFigure.None, Modifier.swipeBack(goBack)) {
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
                AlpineBackdrop(BackdropFigure.None, Modifier.swipeBack(goBack)) {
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
                AlpineBackdrop(BackdropFigure.None, Modifier.swipeBack(goBack)) {
                    EditLessonScreen(lessonId = id.takeIf { it != -1L }, onDone = goBack)
                }
            }
            composable(ROUTE_STUDENT, arguments = listOf(navArgument("key") { type = NavType.StringType })) { entry ->
                val key = entry.arguments?.getString("key") ?: return@composable
                val goBack = dropUnlessResumed { navController.navigateUp() }
                AlpineBackdrop(BackdropFigure.None, Modifier.swipeBack(goBack)) {
                    StudentScreen(
                        studentKey = key,
                        onEdit = { id -> dropUnlessResumedNow(entry) { navController.navigate(editRoute(id)) } },
                        onBack = goBack,
                    )
                }
            }
            composable(ROUTE_BADGES) { entry ->
                // Overview's own ViewModel (it lives on the home entry), so the badge follows the season picked there.
                val home = remember(entry) { navController.getBackStackEntry(ROUTE_HOME) }
                val goBack = dropUnlessResumed { navController.navigateUp() }
                AlpineBackdrop(BackdropFigure.None, Modifier.swipeBack(goBack)) {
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
                AlpineBackdrop(BackdropFigure.None, Modifier.swipeBack(goBack)) {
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
    // The tour only runs on the home pages; leaving them ends it.
    if (currentRoute != ROUTE_HOME) tour.stop()
    TourOverlay(tour) { page -> goToPage(page) }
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
    }
    }
}

/**
 * The tab bar: a pill that floats over the backdrop. Each tab is a full-height touch target (64dp) and reads as a
 * selectable tab, like Material's navigation bar did.
 */
@Composable
private fun TabBar(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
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
        tabs.forEachIndexed { page, tab ->
            val on = selected == page
            // Alpine Night marks the selected tab in glacier blue. Classic uses Material's own pair (on a plain dark
            // theme the primary blue is too dim for small text).
            val active = if (night) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            val tint by animateColorAsState(if (on) active else MaterialTheme.colorScheme.onSurfaceVariant, label = "tab")
            Column(
                Modifier.weight(1f).fillMaxHeight().selectable(selected = on, role = Role.Tab, onClick = { onSelect(page) }),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    Modifier.size(width = 56.dp, height = 28.dp)
                        .background(
                            when {
                                !on -> Color.Transparent
                                night -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                else -> MaterialTheme.colorScheme.secondaryContainer
                            },
                            CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) { Icon(tab.icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp)) }
                Text(stringResource(tab.labelRes), style = MaterialTheme.typography.labelMedium, color = tint, maxLines = 1)
            }
        }
    }
}

/** Runs [block] only if [entry] is RESUMED; for callbacks that take an argument (dropUnlessResumed takes none). */
private inline fun dropUnlessResumedNow(entry: NavBackStackEntry, block: () -> Unit) {
    if (entry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) block()
}
