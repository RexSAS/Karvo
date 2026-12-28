package com.karvo.ui.lessons

import androidx.compose.animation.core.EaseOutBack
import com.karvo.ui.theme.TrailInset
import com.karvo.ui.theme.trail
import com.karvo.ui.components.LocalPay
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.draw.drawBehind
import com.karvo.ui.theme.isAlpineGlass
import androidx.compose.foundation.layout.WindowInsets
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sell
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.karvo.ui.theme.alpineFieldColors
import com.karvo.ui.theme.underBars
import com.karvo.ui.theme.LocalTabBarSpace
import androidx.compose.ui.res.stringResource
import com.karvo.R
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import com.karvo.onboarding.TourTarget
import com.karvo.onboarding.tourTarget
import com.karvo.ui.moments.rememberZone
import com.karvo.ui.moments.rememberMoments
import com.karvo.domain.momentCountsByMonth
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.ui.semantics.semantics
import com.karvo.ui.theme.isAlpineNight
import com.karvo.ui.theme.rowNumber
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.semantics.heading
import com.karvo.ui.overview.rememberSeasonSwitch
import com.karvo.ui.overview.seasonSwitch
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import com.karvo.ui.components.slideInPlace
import com.karvo.ui.components.slideOut
import com.karvo.ui.components.slideOutMillis
import androidx.compose.animation.core.animate
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.res.pluralStringResource
import com.karvo.domain.formatDuration
import com.karvo.ui.theme.AddButton
import com.karvo.ui.theme.ScreenHeader
import com.karvo.ui.theme.groupedShape
import com.karvo.ui.theme.tileColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.karvo.data.Lesson
import com.karvo.domain.monthTitle
import com.karvo.ui.components.EmptyState
import com.karvo.ui.components.LessonRow

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun LessonsScreen(
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    /** Called after a swipe-delete; the caller shows the Undo snackbar (hoisted so it outlives this screen). */
    onDeleted: (Lesson) -> Unit,
    onOpenCamera: () -> Unit,
    onOpenMoments: () -> Unit,
    onOpenDay: (java.time.LocalDate) -> Unit,
    onOpenReport: () -> Unit,
    viewModel: LessonsViewModel = viewModel(factory = LessonsViewModel.Factory),
) {
    val list by viewModel.list.collectAsStateWithLifecycle()
    val groupsOrNull = list?.groups
    val upcoming by viewModel.upcoming.collectAsStateWithLifecycle()
    val notesCard: @Composable (Modifier) -> Unit = { m ->
        androidx.compose.foundation.layout.Column {
            com.karvo.ui.report.ReportAnswerCard(onOpenReport, m)
            com.karvo.ui.components.AnnouncementCards(m)
            com.karvo.ui.events.UpcomingEventsCard(upcoming, onOpenDay, m)
        }
    }
    val moments = rememberMoments()
    val zone = rememberZone()
    val momentCounts = remember(moments, zone) { momentCountsByMonth(moments.orEmpty(), zone) }
    val query by viewModel.query.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val paidFilter by viewModel.paidFilter.collectAsStateWithLifecycle()
    val seasons by viewModel.seasons.collectAsStateWithLifecycle()
    val hasLessons by viewModel.hasLessons.collectAsStateWithLifecycle()
    var searching by rememberSaveable { mutableStateOf(false) }
    fun closeSearch() {
        searching = false
        viewModel.query.value = ""
        viewModel.paidFilter.value = null
    }
    BackHandler(enabled = searching) { closeSearch() }
    // A new search or filter starts from the top of its results; coming back to the screen keeps the place.
    // So does another season.
    var lastSearch by rememberSaveable { mutableStateOf(query to paidFilter) }
    val shownSeason = list?.choice?.shown // the season of the lessons on screen, not the one just picked
    val seasonSwitch = rememberSeasonSwitch(shownSeason)
    val switchScope = rememberCoroutineScope()
    var lastSeason by remember { mutableStateOf(shownSeason) }
    LaunchedEffect(query, paidFilter, shownSeason) {
        val moved = lastSearch != query to paidFilter || lastSeason != shownSeason
        lastSearch = query to paidFilter; lastSeason = shownSeason
        if (moved) listState.scrollToItem(0)
    }

    fun delete(lesson: Lesson) {
        viewModel.delete(lesson)
        onDeleted(lesson)
    }

    // Holding a lesson checks it; while any is checked a tap checks or unchecks, and the header acts on them.
    var selectedIds by rememberSaveable { mutableStateOf(emptySet<Long>()) }
    var leaving by remember { mutableStateOf(emptySet<Long>()) } // deleted lessons, sliding off the screen
    val selecting = selectedIds.isNotEmpty()
    fun toggle(id: Long) { selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id }
    BackHandler(enabled = selecting) { selectedIds = emptySet() }
    val selectedLessons = groupsOrNull.orEmpty().flatMap { it.lessons }.filter { it.id in selectedIds }
    var confirmDeleteSelected by remember { mutableStateOf(false) }
    var pickRate by remember { mutableStateOf(false) }
    val pay = com.karvo.ui.components.LocalPay.current
    if (confirmDeleteSelected) {
        val n = selectedLessons.size
        AlertDialog(
            onDismissRequest = { confirmDeleteSelected = false },
            title = { Text(pluralStringResource(R.plurals.delete_lessons_question, n, n)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDeleteSelected = false
                    // They slide off the screen first, then go.
                    val doomed = selectedLessons
                    leaving = leaving + doomed.map { it.id }
                    selectedIds = emptySet()
                    switchScope.launch {
                        delay(slideOutMillis(doomed.size))
                        viewModel.delete(doomed)
                    }
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = { TextButton(onClick = { confirmDeleteSelected = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    if (pickRate) {
        // Names and colours only, as in the lesson editor: amounts stay out of sight when earnings are hidden.
        AlertDialog(
            onDismissRequest = { pickRate = false },
            title = { Text(stringResource(R.string.change_rate)) },
            text = {
                // The rate the checked lessons are on, when they all share one; none when they're mixed.
                val current = selectedLessons.map { pay.rateOf(it)?.id }.distinct().singleOrNull()
                Column {
                    pay.rates.forEach { rate ->
                        val active = rate.id == current
                        Row(
                            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small)
                                .background(if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else Color.Transparent)
                                .clickable {
                                pickRate = false
                                viewModel.setRate(selectedLessons, rate.id)
                                selectedIds = emptySet()
                            }.padding(vertical = 12.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            com.karvo.ui.settings.RateDot(rate.color)
                            Text(rate.title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            if (active) Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { pickRate = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    val tabBar = LocalTabBarSpace.current
    Scaffold(
        containerColor = Color.Transparent, // the alpine backdrop shows through
        contentWindowInsets = WindowInsets(0), // the header pads itself; the list runs under the tab bar
        topBar = {
            val total = groupsOrNull.orEmpty().sumOf { it.lessons.size }
            Column {
                if (selecting) ScreenHeader(
                    title = pluralStringResource(R.plurals.selected_count, selectedIds.size, selectedIds.size),
                    afterTitle = {
                        IconButton(onClick = { selectedIds = emptySet() }) { Icon(Icons.Filled.Close, stringResource(R.string.clear_selection)) }
                    },
                    trailing = {
                        Row {
                            if (pay.rates.size > 1) {
                                IconButton(onClick = { pickRate = true }) { Icon(Icons.Filled.Sell, stringResource(R.string.change_rate)) }
                            }
                            IconButton(onClick = { confirmDeleteSelected = true }) { Icon(Icons.Default.Delete, stringResource(R.string.delete)) }
                        }
                    },
                ) else ScreenHeader(
                    title = stringResource(R.string.lessons),
                    subtitle = if (total > 0) pluralStringResource(R.plurals.lesson_count, total, total) else null,
                    afterTitle = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { if (searching) closeSearch() else searching = true }, modifier = Modifier.tourTarget(TourTarget.Search)) {
                                if (searching) Icon(Icons.Filled.Close, stringResource(R.string.close_search))
                                else Icon(Icons.Filled.Search, stringResource(R.string.search))
                            }
                            seasons?.takeIf { hasLessons }?.let { c ->
                                com.karvo.ui.overview.SeasonPicker(c.scope, c.shown, c.current, c.pastSeasons, { choice ->
                                    if (choice != c.scope) switchScope.launch { seasonSwitch.to { viewModel.scope.value = choice } }
                                })
                            }
                        }
                    },
                    trailing = {
                        IconButton(onClick = onOpenMoments, modifier = Modifier.tourTarget(TourTarget.Calendar)) { Icon(Icons.Filled.CalendarMonth, stringResource(R.string.calendar)) }
                    },
                )
                if (searching) {
                    val focus = remember { FocusRequester() }
                    LaunchedEffect(Unit) { focus.requestFocus() }
                    OutlinedTextField(
                        value = query,
                        onValueChange = { viewModel.query.value = it },
                        placeholder = { Text(stringResource(R.string.search)) },
                        leadingIcon = { Icon(Icons.Filled.Search, null) },
                        singleLine = true,
                        colors = alpineFieldColors(),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).focusRequester(focus),
                    )
                    Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(false to R.string.filter_unpaid, true to R.string.filter_paid).forEach { (value, label) ->
                            FilterChip(
                                selected = paidFilter == value,
                                onClick = { viewModel.paidFilter.value = if (paidFilter == value) null else value },
                                label = { Text(stringResource(label)) },
                            )
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            Column(Modifier.padding(bottom = tabBar), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SmallFloatingActionButton(onClick = onOpenCamera, modifier = Modifier.tourTarget(TourTarget.Camera)) { Icon(Icons.Filled.PhotoCamera, stringResource(R.string.take_moment)) }
                Box(Modifier.tourTarget(TourTarget.AddLesson)) { AddButton(onClick = onAdd, contentDescription = stringResource(R.string.add_lesson)) }
            }
        },
    ) { padding ->
      // Around the whole page body, so the animation also runs between the list and the empty state.
      Box(Modifier.seasonSwitch(seasonSwitch)) {
        val groups = groupsOrNull
        if (groups == null) {
            // Still loading: show nothing rather than flashing the empty state.
        } else if (groups.isEmpty() && hasLessons) {
            EmptyState(stringResource(R.string.no_matching_lessons), Modifier.fillMaxSize().padding(padding).padding(32.dp))
        } else if (groups.isEmpty()) {
            Column(Modifier.fillMaxSize().padding(padding).padding(bottom = tabBar)) {
              notesCard(Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
              EmptyState(stringResource(R.string.no_lessons_hint), Modifier.fillMaxSize().padding(32.dp))
            }
        } else {
            // Under the header and the tab bar; the end stays clear of the add buttons. While searching the list stops
            // under the filters instead, so rows never scroll behind the field and chips.
            val top = if (searching) padding.calculateTopPadding() else 0.dp
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().padding(top = top).then(
                    if (!searching) Modifier
                    // Rows fade out as they reach the filters rather than being cut on a line.
                    else Modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
                        drawContent()
                        drawRect(Brush.verticalGradient(0f to Color.Transparent, 1f to Color.Black, endY = 32.dp.toPx()), blendMode = BlendMode.DstIn)
                    }
                ),
                contentPadding = underBars(if (searching) PaddingValues(bottom = padding.calculateBottomPadding()) else padding, extra = 96.dp, bottomBar = tabBar),
            ) {
                item(key = "notes") { notesCard(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) }
                // All time: each season starts under its own divider, so where one ends and the next begins stands out.
                val seasonStart = list?.choice?.takeIf { it.shown == null }?.current?.startMonth
                var previousSeason: com.karvo.domain.Season? = null
                val leavingOrder = groups.flatMap { it.lessons }.map { it.id }.filter { it in leaving }
                groups.forEach { group ->
                    val season = seasonStart?.let { com.karvo.domain.seasonOf(group.month.atDay(1), it) }
                    if (season != null && season != previousSeason) {
                        previousSeason = season
                        item(key = "season-${season.startYear}") { SeasonDivider(stringResource(R.string.overview_scope_season, season.label())) }
                    }
                    item(key = "header-${group.month}") {
                        // The month on the left; its moments (if any) and its hours on the right. Read as one line.
                        Row(
                            Modifier.padding(start = 20.dp, end = 24.dp, top = 20.dp, bottom = 8.dp).semantics(mergeDescendants = true) {},
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(monthTitle(group.month), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                            momentCounts[group.month]?.let { count ->
                                Icon(
                                    Icons.Filled.PhotoCamera,
                                    contentDescription = stringResource(R.string.moments),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text("$count", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(end = 8.dp))
                            }
                            Text(
                                formatDuration(group.totalMinutes),
                                style = MaterialTheme.typography.rowNumber,
                                // Glacier blue in Alpine Night; Classic's primary can be too dim on a dark page.
                                color = if (isAlpineNight()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    itemsIndexed(group.lessons, key = { _, lesson -> lesson.id }) { index, lesson ->
                      Column(
                        Modifier
                            .animateItem(fadeInSpec = null, fadeOutSpec = null, placementSpec = slideInPlace)
                            .slideOut(leavingOrder.indexOf(lesson.id).takeIf { it >= 0 }),
                      ) {
                        SwipeToDeleteRow(
                            lesson,
                            shape = groupedShape(index, group.lessons.size),
                            trailFrom = index == 0,
                            trailTo = index == group.lessons.lastIndex,
                            onDelete = { delete(lesson) },
                            onClick = { if (selecting) toggle(lesson.id) else onEdit(lesson.id) },
                            onLongClick = { toggle(lesson.id) },
                            selecting = selecting,
                            selected = lesson.id in selectedIds,
                        )
                        if (index < group.lessons.lastIndex) {
                            HorizontalDivider(
                                Modifier.padding(start = if (isAlpineGlass()) 32.dp + TrailInset else 32.dp, end = 32.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            )
                        }
                      }
                    }
                }
            }
        }
      }
    }
}

/** "—— SEASON 2025/26 ——": between seasons when Lessons shows every lesson. */
@Composable
private fun SeasonDivider(label: String) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 4.dp).semantics(mergeDescendants = true) { heading() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val line = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
        HorizontalDivider(Modifier.weight(1f), thickness = 1.dp, color = line)
        Text(label.uppercase(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        HorizontalDivider(Modifier.weight(1f), thickness = 1.dp, color = line)
    }
}

@Composable
private fun SwipeToDeleteRow(
    lesson: Lesson,
    shape: Shape,
    /** Alpine Glass: the month's trail starts at this row (first lesson) / ends at it (last lesson). */
    trailFrom: Boolean,
    trailTo: Boolean,
    onDelete: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    selecting: Boolean,
    selected: Boolean,
) {
    var confirmDelete by remember { mutableStateOf(false) }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_lesson_question)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    // Left-to-right deletes; the row follows the finger and springs back, the deletion waits for confirmation.
    // Only a rightward drag is claimed: a leftward one is left untouched for the page swipe, which then follows the
    // finger exactly as it does on the other pages (SwipeToDismissBox, or passing the drag on, made it jump).
    var drag by remember { mutableFloatStateOf(0f) }
    var width by remember { mutableIntStateOf(1) }
    val swipe = Modifier.pointerInput(Unit) {
        coroutineScope {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val tracker = VelocityTracker()
                val start = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
                    if (over > 0) { change.consume(); drag = over }
                } ?: return@awaitEachGesture
                tracker.addPosition(start.uptimeMillis, start.position)
                horizontalDrag(start.id) { change ->
                    tracker.addPosition(change.uptimeMillis, change.position)
                    drag = (drag + change.positionChange().x).coerceAtLeast(0f)
                    change.consume()
                }
                if (drag > width * 0.4f || tracker.calculateVelocity().x > 1500f) confirmDelete = true
                launch { animate(drag, 0f) { value, _ -> drag = value } }
            }
        }
    }
    // Holding a lesson to select it: the tile sinks a little over the long-press time, then springs back as it's checked.
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    val holdMs = LocalViewConfiguration.current.longPressTimeoutMillis.toInt()
    val scale by animateFloatAsState(
        if (pressed && !selecting) 0.95f else 1f,
        if (pressed && !selecting) tween(holdMs, easing = LinearOutSlowInEasing) else spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
        label = "hold",
    )
    val isGlassRow = isAlpineGlass()
    Box(Modifier.padding(horizontal = 16.dp).graphicsLayer { scaleX = scale; scaleY = scale }.clip(shape).onSizeChanged { width = it.width }) {
        // How far the swipe is toward deleting (1 = letting go deletes).
        val toDelete = { (drag / (width * 0.4f)).coerceIn(0f, 1f) }
        // A vivid red: the theme's error colour is a soft salmon on the night sky.
        val deleteRed = Color(0xFFFF3B3B)
        if (isGlassRow) {
            // Alpine Glass: no red block; a red bin pops out on the left as the row slides away.
            Box(Modifier.matchParentSize().padding(horizontal = 20.dp), contentAlignment = Alignment.CenterStart) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = stringResource(R.string.delete),
                    tint = deleteRed,
                    modifier = Modifier.size(28.dp).graphicsLayer {
                        val p = toDelete()
                        alpha = p
                        val grow = 0.3f + 0.7f * EaseOutBack.transform(p)
                        scaleX = grow; scaleY = grow
                    },
                )
            }
        } else {
            Box(
                Modifier.matchParentSize().background(MaterialTheme.colorScheme.error).padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete), tint = MaterialTheme.colorScheme.onError)
            }
        }
        val glass = isAlpineGlass()
        // The lesson's rate colour (the default rate's when it has none); glacier blue when there are no rates.
        val trailColor = LocalPay.current.rateOf(lesson)?.let { Color(it.color) } ?: MaterialTheme.colorScheme.primary
        Box(
            Modifier
                .offset { IntOffset(drag.roundToInt(), 0) }
                // Alpine Glass: open on the sky; swiping it away turns its dot and line red.
                .then(if (glass) Modifier.trail(trailColor, trailFrom, trailTo, toward = deleteRed, amount = toDelete) else Modifier)
                .then(if (selecting) Modifier else swipe), // no swipe-to-delete while selecting
        ) {
            val tile = if (glass) Color.Transparent else tileColor()
            LessonRow(
                lesson,
                modifier = if (glass) Modifier.padding(start = TrailInset) else Modifier,
                showRate = !glass,
                onClick = onClick,
                onLongClick = onLongClick,
                selecting = selecting,
                selected = selected,
                interactionSource = press,
                containerColor = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f).compositeOver(tile) else tile,
            )
        }
    }
}

