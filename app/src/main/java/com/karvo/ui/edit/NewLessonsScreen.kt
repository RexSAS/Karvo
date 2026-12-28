package com.karvo.ui.edit

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.karvo.R
import com.karvo.data.Lesson
import com.karvo.data.Rate
import com.karvo.domain.LessonError
import com.karvo.domain.formatDuration
import com.karvo.domain.liveName
import com.karvo.domain.monthTitle
import com.karvo.ui.components.accentGold
import com.karvo.ui.components.partlyPaidColor
import com.karvo.ui.components.swipeBack
import com.karvo.ui.messageRes
import com.karvo.ui.settings.RateDot
import com.karvo.ui.theme.AlpineBackdrop
import com.karvo.ui.theme.AlpineTile
import com.karvo.ui.theme.BackdropFigure
import com.karvo.ui.theme.CardShape
import com.karvo.ui.theme.alpineFieldColors
import com.karvo.ui.theme.headerFade
import com.karvo.ui.theme.isAlpineNight
import com.karvo.ui.theme.reducedMotion
import com.karvo.ui.theme.rowNumber
import com.karvo.ui.theme.tileColor
import com.karvo.ui.theme.underBars
import java.time.LocalDate
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

/** Where the trail's dots and line run, from the left edge of the rows. */
private val TrailX = 22.dp
private val RowHeight = 64.dp
/** "+ Add a lesson" at rest. */
private val BoxHeight = 72.dp
private val TextStart = 46.dp
/** The red of a lesson being slid away, as on Lessons. */
private val DeleteRed = Color(0xFFFF3B3B)
/** Let go past this share of the width, a slid lesson goes. */
private const val DELETE_AT = 0.35f
/** The one pace of this page: whatever grows, shrinks or slides does it together. */
internal const val GLIDE = 340
internal fun <T> glide() = tween<T>(GLIDE, easing = CubicBezierEasing(.3f, 0f, .1f, 1f))
/** What arrives shows once there is room for it; what goes is out of the way first. */
internal fun arrive() = fadeIn(tween(220, delayMillis = 90))
internal fun depart() = fadeOut(tween(110))

/**
 * A day of lessons on one page: those already saved, and new ones, each added by answering one question at a time.
 * The messages with their Undo outlive the page, so the caller shows them.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NewLessonsScreen(
    onBack: () -> Unit,
    onOpenLesson: (Long) -> Unit,
    /** A saved lesson was deleted. */
    onDeleted: (Lesson) -> Unit,
    /** A new one was taken off the page; the parameter puts it back. */
    onRemoved: (() -> Unit) -> Unit,
    onSaved: (List<Long>) -> Unit,
) {
    val vm: NewLessonsViewModel = viewModel(factory = NewLessonsViewModel.Factory)
    val state by vm.uiState.collectAsStateWithLifecycle()
    var confirmLeave by rememberSaveable { mutableStateOf(false) }
    var addingPick by remember { mutableStateOf(false) }
    val unsaved by rememberUpdatedState(state.unsaved)
    val leave = { if (unsaved > 0) confirmLeave = true else onBack() }
    BackHandler(enabled = state.unsaved > 0) { confirmLeave = true }

    val scroll = rememberScrollState()
    val dragged by scroll.interactionSource.collectIsDraggedAsState()
    val still = reducedMotion()
    // Moves the page along with something growing on it, frame by frame, until nothing of it is [left] out of sight.
    val follow: Follow = remember(scroll) {
        { left ->
            val end = withFrameMillis { it } + 900 // the keyboard comes or goes in this time too
            while (withFrameMillis { it } < end && !dragged) {
                val more = left()
                // Focusing a field scrolls as well; whoever comes second wins, and the next frame goes on from there.
                if (more > 0) try { scroll.scrollTo(scroll.value + if (still) more else ceil(more * .22f).toInt()) } catch (_: CancellationException) { currentCoroutineContext().ensureActive() }
            }
        }
    }
    // The + box is at the end of the page: when it grows, or a lesson lands above it, that's where to go.
    var drafts by remember { mutableIntStateOf(state.drafts.size) }
    LaunchedEffect(state.asking?.question, state.drafts.size) {
        val grows = state.asking != null || state.drafts.size > drafts
        drafts = state.drafts.size
        if (grows) follow { scroll.maxValue - scroll.value }
    }

    AlpineBackdrop(BackdropFigure.None, Modifier.swipeBack(canLeave = { unsaved == 0 }, onBack = leave)) {
        Scaffold(
            modifier = Modifier.imePadding(),
            containerColor = Color.Transparent, // the alpine backdrop shows through
            topBar = {
                TopAppBar(
                    modifier = Modifier.headerFade(),
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    title = { Text(stringResource(R.string.new_lessons)) },
                    navigationIcon = { IconButton(onClick = leave) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } },
                )
            },
            // While typing an answer the keyboard needs the room (and Save waits for the answers anyway).
            bottomBar = {
                AnimatedVisibility(!WindowInsets.isImeVisible || state.asking == null, enter = arrive() + expandVertically(glide(), Alignment.Top), exit = depart() + shrinkVertically(glide(), Alignment.Top)) {
                    SaveBar(state) { vm.save(onSaved) }
                }
            },
        ) { padding ->
            Column(Modifier.verticalScroll(scroll).padding(underBars(padding)).padding(horizontal = 16.dp, vertical = 8.dp)) {
                DayPicker(state.date, state.today, state.daysWithLessons, vm::setDate)
                AnimatedVisibility(state.paidMonthNote != null, enter = arrive() + expandVertically(glide(), Alignment.Top), exit = depart() + shrinkVertically(glide(), Alignment.Top)) {
                    val month = remember { state.paidMonthNote }
                    (state.paidMonthNote ?: month)?.let {
                        Text(stringResource(R.string.paid_month_note_lessons, monthTitle(it)), Modifier.padding(start = 4.dp, top = 12.dp),
                            style = MaterialTheme.typography.bodyMedium, color = partlyPaidColor())
                    }
                }
                // Another day's lessons slide in from the side it lies on.
                AnimatedContent(
                    targetState = DayPage(state.date, state.loaded, state.items),
                    contentKey = { it.date to it.loaded },
                    transitionSpec = {
                        val way = targetState.date.compareTo(initialState.date).let { if (it > 0) 1 else if (it < 0) -1 else 0 }
                        (arrive() + slideInHorizontally(glide()) { it / 6 * way }) togetherWith
                            (depart() + slideOutHorizontally(glide()) { -it / 6 * way }) using SizeTransform(clip = false) { _, _ -> glide() }
                    },
                    label = "day",
                ) { page ->
                    if (page.loaded) DayRows(page.items, state, vm, onOpenLesson, onDeleted, onRemoved, onAddPick = { addingPick = true }, follow)
                    else Spacer(Modifier.fillMaxWidth())
                }
                AddBox(state, vm, onAddPick = { addingPick = true })
                val hint by animateFloatAsState(if (state.items.isEmpty() || state.asking != null) 0f else 1f, glide(), label = "hint")
                if (state.items.isNotEmpty()) Text(
                    stringResource(if (state.items.size > 1) R.string.lessons_hint else R.string.lessons_hint_one),
                    Modifier.fillMaxWidth().padding(top = 12.dp).graphicsLayer { alpha = hint }, textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (addingPick) AddPickDialog(state.quickPicks.orEmpty(), onAdd = vm::addQuickPick, onDismiss = { addingPick = false })
    if (confirmLeave) AlertDialog(
        onDismissRequest = { confirmLeave = false },
        title = { Text(stringResource(R.string.leave_unsaved_title)) },
        text = { Text(pluralStringResource(R.plurals.leave_unsaved_text, state.unsaved, state.unsaved)) },
        confirmButton = { TextButton(onClick = { confirmLeave = false; onBack() }) { Text(stringResource(R.string.leave), color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = { confirmLeave = false }) { Text(stringResource(R.string.keep_editing)) } },
    )
}

private typealias Follow = suspend (left: () -> Int) -> Unit

private data class DayPage(val date: LocalDate, val loaded: Boolean, val items: List<DayItem>)

@Composable
private fun SaveBar(state: NewLessonsUiState, onSave: () -> Unit) {
    val n = state.drafts.size
    val scheme = MaterialTheme.colorScheme
    val alpine = isAlpineNight()
    val on by animateFloatAsState(if (state.canSave) 1f else 0f, glide(), label = "on")
    val off = scheme.onSurface.copy(alpha = .12f)
    val full = if (alpine) accentGold() else scheme.primary
    val fill = lerp(off, full, on)
    val ink = lerp(scheme.onSurface.copy(alpha = .38f), if (alpine) Color(0xFF2B1C00) else scheme.onPrimary, on)
    Button(
        onClick = onSave,
        enabled = state.canSave,
        colors = ButtonDefaults.buttonColors(fill, ink, fill, ink),
        modifier = Modifier.navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp).fillMaxWidth().heightIn(min = 54.dp)
            // Lit up once there is something to save. Only behind the full colour: a shadow shows through glass.
            .then(if (alpine && on == 1f) Modifier.shadow(14.dp, CircleShape, ambientColor = full, spotColor = full) else Modifier),
    ) {
        AnimatedContent(
            if (n == 0) stringResource(R.string.save) else pluralStringResource(R.plurals.save_lessons, n, n, formatDuration(state.totalMinutes.toLong())),
            transitionSpec = { arrive() togetherWith depart() using SizeTransform(clip = false) { _, _ -> glide() } },
            contentAlignment = Alignment.Center, label = "save",
        ) { Text(it, style = MaterialTheme.typography.titleMedium, maxLines = 1) }
    }
}

/** A row held and dragged to another place. */
private class Lift(val key: Long, val from: Int, val count: Int, val step: Float) {
    /** How far it is from its place. */
    var dy by mutableFloatStateOf(0f)
    /** The place it would take now. */
    var to by mutableIntStateOf(from)
    /** Let go: it settles into its place. */
    var dropped by mutableStateOf(false)
    /** The order it was dropped into: once the rows have it, nothing is shifted any more. */
    var landed by mutableStateOf<List<Long>?>(null)
}

/** The day's lessons as a trail on the sky. Hold a row to move it, slide it right to delete it. */
@Composable
private fun DayRows(
    items: List<DayItem>,
    state: NewLessonsUiState,
    vm: NewLessonsViewModel,
    onOpenLesson: (Long) -> Unit,
    onDeleted: (Lesson) -> Unit,
    onRemoved: (() -> Unit) -> Unit,
    onAddPick: () -> Unit,
    follow: Follow,
) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val current by rememberUpdatedState(items)
    // Rows there from the start don't grow in; those removed stay a moment, with their place, to shrink away.
    val born = remember { items.mapTo(HashSet()) { it.key } }
    val leaving = remember { mutableStateListOf<Pair<Int, DayItem>>() }
    val keys = items.map { it.key }
    var lift by remember { mutableStateOf<Lift?>(null) }
    val moving = lift?.takeIf { it.landed != keys && it.count == items.size }
    LaunchedEffect(keys) { if (lift?.let { it.landed == keys || it.count != keys.size } == true) lift = null }

    val remove: (DayItem) -> Unit = { item ->
        val at = current.indexOfFirst { it.key == item.key }
        if (at >= 0) {
            val date = state.date
            leaving += at to item
            vm.remove(item.key)
            if (item.saved != null) onDeleted(item.saved) else onRemoved { vm.putBack(item, at, date) }
        }
    }
    val move: (DayItem, Int) -> Boolean = { item, by ->
        val order = current.map { it.key }.toMutableList()
        val at = order.indexOf(item.key)
        if (at + by in order.indices) { order.add(at + by, order.removeAt(at)); vm.reorder(order); true } else false
    }
    val drop: () -> Unit = {
        lift?.takeIf { !it.dropped }?.let { l ->
            l.dropped = true
            scope.launch {
                animate(l.dy, (l.to - l.from) * l.step, animationSpec = spring(stiffness = 450f, visibilityThreshold = 1f)) { value, _ -> l.dy = value }
                val order = current.map { it.key }.toMutableList()
                if (order.getOrNull(l.from) == l.key && order.size == l.count) {
                    order.add(l.to, order.removeAt(l.from))
                    l.landed = order
                    vm.reorder(order)
                } else lift = null
            }
        }
    }

    Column(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        val shown = items.toMutableList()
        leaving.forEach { (at, item) -> if (shown.none { it.key == item.key }) shown.add(at.coerceAtMost(shown.size), item) }
        shown.forEach { item ->
            key(item.key) {
                val index = keys.indexOf(item.key)
                val mine = moving?.key == item.key
                val up by animateFloatAsState(if (mine && moving?.dropped == false) 1f else 0f, spring(stiffness = 500f), label = "lift")
                val aside by animateFloatAsState(
                    when {
                        moving == null || mine || index < 0 -> 0f
                        index > moving.from && index <= moving.to -> -moving.step
                        index < moving.from && index >= moving.to -> moving.step
                        else -> 0f
                    },
                    // Stiffer than the dropped row, so the others are in place before it lands.
                    if (moving == null) snap() else spring(stiffness = 700f, visibilityThreshold = 1f), label = "aside",
                )
                Coming(
                    here = index >= 0, atOnce = item.key in born, onGone = { leaving.removeAll { it.second.key == item.key } },
                    Modifier.zIndex(if (mine || up > 0f) 1f else 0f).graphicsLayer {
                        translationY = if (moving == null) 0f else if (mine) moving.dy else aside
                        scaleX = 1f + .025f * up; scaleY = scaleX
                    },
                ) {
                    val reach by rememberUpdatedState(remove)
                    DayRow(
                        item, state,
                        first = index == 0, last = index == items.lastIndex, here = index >= 0, atOnce = item.key in born, lifted = up, calmLine = moving?.dropped == false,
                        onClick = { if (item.saved != null) onOpenLesson(item.saved.id) else vm.open(if (state.openKey == item.key) null else item.key) },
                        onRemove = { reach(item) },
                        onMove = { move(item, it) },
                        // While a row shrinks away the places aren't final yet, so nothing can be lifted.
                        hold = Modifier.pointerInput(item.key) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    val at = current.indexOfFirst { it.key == item.key }
                                    if (at >= 0 && current.size > 1 && leaving.isEmpty() && lift == null) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        vm.open(null)
                                        lift = Lift(item.key, at, current.size, size.height.toFloat())
                                    }
                                },
                                onDragEnd = drop,
                                onDragCancel = drop,
                                // shortcut: the page doesn't scroll while dragging, add it if days get longer than a screen
                            ) { change, by ->
                                change.consume()
                                lift?.takeIf { it.key == item.key && !it.dropped }?.let { l ->
                                    l.dy = (l.dy + by.y).coerceIn(-l.from * l.step, (l.count - 1 - l.from) * l.step)
                                    val to = l.from + (l.dy / l.step).roundToInt()
                                    if (to != l.to) { l.to = to; haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                                }
                            }
                        },
                        onAddPick = onAddPick, vm = vm, follow = follow,
                    )
                }
            }
        }
        // The last stretch of the dashed line, down to the + box.
        val gold = accentGold()
        val line by animateFloatAsState(if (items.isEmpty()) 0f else 1f, glide(), label = "line")
        Spacer(Modifier.fillMaxWidth().height(12.dp).drawBehind { dashed(gold.copy(alpha = line), 0f, size.height) })
    }
}

/** A row that makes room for itself when it comes ([atOnce]: it was already there) and closes up when it is no longer [here]. */
@Composable
private fun Coming(here: Boolean, atOnce: Boolean, onGone: () -> Unit, modifier: Modifier, content: @Composable () -> Unit) {
    val visible = remember { MutableTransitionState(atOnce) }
    visible.targetState = here
    val gone by rememberUpdatedState(onGone)
    LaunchedEffect(here, visible.isIdle) { if (!here && visible.isIdle && !visible.currentState) gone() }
    AnimatedVisibility(
        visible, modifier,
        enter = arrive() + expandVertically(glide(), Alignment.Top),
        exit = fadeOut(tween(180)) + shrinkVertically(glide(), Alignment.Top),
    ) { content() }
}

private fun DrawScope.dashed(color: Color, from: Float, to: Float) {
    val x = TrailX.toPx()
    drawLine(color.copy(alpha = .75f * color.alpha), Offset(x, from), Offset(x, to), 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())))
}

@Composable
private fun DayRow(
    item: DayItem,
    state: NewLessonsUiState,
    first: Boolean,
    last: Boolean,
    /** False while it goes: the trail through it stays as it was. */
    here: Boolean,
    atOnce: Boolean,
    /** 0 to 1: how much the row is lifted off the page. */
    lifted: Float,
    /** The trail's line steps back while a row is being moved. */
    calmLine: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    onMove: (Int) -> Boolean,
    hold: Modifier,
    onAddPick: () -> Unit,
    vm: NewLessonsViewModel,
    follow: Follow,
) {
    val draft = item.draft
    val minutes = draft?.minutes ?: item.saved!!.durationMinutes
    val name = draft?.student ?: item.saved!!.student
    val notes = draft?.notes ?: item.saved!!.notes.orEmpty()
    val rate = state.rate(if (draft != null) draft.rateId else item.saved!!.rateId)
    val color = rate?.let { Color(it.color) } ?: MaterialTheme.colorScheme.primary
    val gold = accentGold()
    // The trail's ends change hands softly when rows come, go or swap.
    val ends = remember { BooleanArray(2) }
    if (here) { ends[0] = first; ends[1] = last }
    val begins by animateFloatAsState(if (ends[0]) 1f else 0f, glide(), label = "begins")
    val finishes by animateFloatAsState(if (ends[1]) 1f else 0f, glide(), label = "finishes")
    val faint by animateFloatAsState(if (calmLine) .3f else 1f, glide(), label = "faint")
    val dotSize = remember { Animatable(if (atOnce) 1f else 0f) }
    LaunchedEffect(Unit) { dotSize.animateTo(1f, spring(dampingRatio = .5f, stiffness = 300f)) }
    val haptics = LocalHapticFeedback.current
    var slid by remember { mutableFloatStateOf(0f) }
    var width by remember { mutableIntStateOf(1) }
    val toDelete = { (slid / (width * DELETE_AT)).coerceIn(0f, 1f) }
    val remove by rememberUpdatedState(onRemove)
    // Only a drag to the right is taken, before the page's own swipe back sees it.
    val slide = Modifier.pointerInput(Unit) {
        coroutineScope {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val tracker = VelocityTracker()
                val start = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over -> if (over > 0) { change.consume(); slid = over } } ?: return@awaitEachGesture
                tracker.addPosition(start.uptimeMillis, start.position)
                var past = false
                horizontalDrag(start.id) { change ->
                    tracker.addPosition(change.uptimeMillis, change.position)
                    slid = (slid + change.positionChange().x).coerceAtLeast(0f)
                    change.consume()
                    // A tick when letting go starts to mean delete, and when it stops.
                    if ((slid > width * DELETE_AT) != past) { past = !past; haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                }
                val speed = tracker.calculateVelocity().x
                val go = speed > 1500f || (slid > width * DELETE_AT && speed > -500f)
                launch {
                    // It leaves, or comes back, at the speed the finger gave it.
                    animate(slid, if (go) width.toFloat() else 0f, speed, spring(stiffness = if (go) 600f else 400f, visibilityThreshold = 1f)) { value, _ -> slid = value.coerceAtLeast(0f) }
                    if (go) remove()
                }
            }
        }
    }
    val delete = stringResource(R.string.delete)
    val upLabel = stringResource(R.string.move_up)
    val downLabel = stringResource(R.string.move_down)
    val shape = RoundedCornerShape(20.dp)
    // Opened low on the page: up from behind Save.
    val open = draft != null && state.openKey == item.key
    val saveBar = with(LocalDensity.current) { 84.dp.roundToPx() } + WindowInsets.navigationBars.getBottom(LocalDensity.current)
    var place by remember { mutableStateOf<LayoutCoordinates?>(null) }
    LaunchedEffect(open) {
        if (open) follow { place?.takeIf { it.isAttached }?.let { it.positionInRoot().y.roundToInt() + it.size.height + saveBar - it.findRootCoordinates().size.height } ?: 0 }
    }
    Box(Modifier.fillMaxWidth().onPlaced { place = it }.onSizeChanged { width = it.width }) {
        Box(Modifier.height(RowHeight).padding(start = 10.dp), contentAlignment = Alignment.CenterStart) {
            Icon(Icons.Filled.Delete, null, tint = DeleteRed, modifier = Modifier.size(28.dp).graphicsLayer {
                alpha = toDelete(); scaleX = .3f + .7f * toDelete(); scaleY = scaleX
            })
        }
        Column(
            Modifier
                .offset { IntOffset(slid.roundToInt(), 0) }
                .then(if (lifted > 0f) Modifier.shadow((12 * lifted).dp, shape).background(tileColor().copy(alpha = lifted), shape) else Modifier)
                .drawBehind {
                    val red = toDelete()
                    val dot = lerp(color, DeleteRed, red)
                    val mid = RowHeight.toPx() / 2
                    val x = TrailX.toPx()
                    val line = dot.copy(alpha = .4f * faint * (1f - lifted))
                    if (red > 0f) drawRoundRect(DeleteRed.copy(alpha = .16f * red), size = Size(size.width, RowHeight.toPx()), cornerRadius = CornerRadius(20.dp.toPx()))
                    drawLine(line, Offset(x, 0f), Offset(x, mid), 2.dp.toPx(), alpha = 1f - begins)
                    dashed(gold.copy(alpha = finishes * faint * (1f - lifted)), mid + 8.dp.toPx(), size.height)
                    drawLine(line, Offset(x, mid), Offset(x, size.height), 2.dp.toPx(), alpha = 1f - finishes)
                    drawCircle(dot, (5f + 2f * red) * density * dotSize.value, Offset(x, mid))
                },
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .clickable(onClick = onClick)
                    .semantics {
                        customActions = buildList {
                            add(CustomAccessibilityAction(delete) { onRemove(); true })
                            if (!first) add(CustomAccessibilityAction(upLabel) { onMove(-1) })
                            if (!last) add(CustomAccessibilityAction(downLabel) { onMove(1) })
                        }
                    }
                    .then(slide)
                    .then(hold)
                    .heightIn(min = RowHeight)
                    .padding(start = TextStart),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val about = listOfNotNull(rate?.title?.takeIf { state.rates.size > 1 }, notes.trim().replace('\n', ' ').ifEmpty { null }).joinToString(" · ")
                    if (about.isNotEmpty()) Text(about, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(formatDuration(minutes.toLong()), style = MaterialTheme.typography.rowNumber, modifier = Modifier.padding(start = 8.dp),
                    color = if (draft != null && draft.durationErrors.isNotEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
                if (draft == null) Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Check, stringResource(R.string.lesson_is_saved), Modifier.size(19.dp), tint = MaterialTheme.colorScheme.primary)
                } else IconButton(onClick = onRemove) {
                    Icon(Icons.Filled.Close, stringResource(R.string.remove_lesson_of, name), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (draft != null) AnimatedVisibility(
                open,
                enter = arrive() + expandVertically(glide(), Alignment.Top),
                exit = depart() + shrinkVertically(glide(), Alignment.Top),
            ) {
                AlpineTile(Modifier.padding(start = TextStart, bottom = 14.dp, top = 2.dp), RoundedCornerShape(20.dp)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        val blank = LessonError.StudentBlank in draft.errors
                        OutlinedTextField(
                            value = draft.student, onValueChange = { t -> vm.changeDraft(item.key) { it.copy(student = liveName(it.student, t)) } },
                            label = { Text(stringResource(R.string.student)) }, singleLine = true, colors = alpineFieldColors(), isError = blank,
                            supportingText = if (blank) { { Text(stringResource(LessonError.StudentBlank.messageRes())) } } else null,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Hours(draft, state, lastMinutes = null, vm, onAddPick, onPick = { m -> vm.changeDraft(item.key) { it.withMinutes(m) } }, showErrors = true) { change -> vm.changeDraft(item.key, change) }
                        if (state.rates.size > 1) RateChips(state.rates, rate?.id, lastId = null) { id -> vm.changeDraft(item.key) { it.copy(rateId = id) } }
                        OutlinedTextField(
                            value = draft.notes, onValueChange = { t -> vm.changeDraft(item.key) { it.copy(notes = t) } },
                            label = { Text(stringResource(R.string.notes)) }, minLines = 2, colors = alpineFieldColors(), modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

/** The shortcuts, then hours and minutes to type. The student's last length is outlined in gold ([lastMinutes]). */
@Composable
private fun Hours(
    draft: Draft,
    state: NewLessonsUiState,
    lastMinutes: Int?,
    vm: NewLessonsViewModel,
    onAddPick: () -> Unit,
    onPick: (Int) -> Unit,
    showErrors: Boolean,
    onDone: () -> Unit = {},
    onChange: ((Draft) -> Draft) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        state.quickPicks?.let { picks ->
            QuickPickRow(picks, selected = draft.minutes.takeIf { it > 0 }, onPick = onPick, onAdd = onAddPick, onDelete = vm::removeQuickPick, onReorder = vm::reorderQuickPicks, last = lastMinutes)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = draft.hoursText, onValueChange = { t -> onChange { it.withHours(t) } }, label = { Text(stringResource(R.string.hours)) },
                singleLine = true, colors = alpineFieldColors(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = draft.minutesText, onValueChange = { t -> onChange { it.withMinutesText(t) } }, label = { Text(stringResource(R.string.minutes)) },
                singleLine = true, colors = alpineFieldColors(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { defaultKeyboardAction(ImeAction.Done); onDone() }),
                modifier = Modifier.weight(1f),
            )
        }
        // "No hours yet" is only worth saying about a lesson that had some.
        val errors = if (showErrors) draft.durationErrors else draft.durationErrors - LessonError.DurationZero
        if (errors.isNotEmpty()) Text(errors.map { stringResource(it.messageRes()) }.joinToString("\n"), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
internal fun lastBorder() = BorderStroke(1.5.dp, accentGold())

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RateChips(rates: List<Rate>, selectedId: Long?, lastId: Long?, onPick: (Long) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        rates.forEach { rate ->
            val isLast = rate.id == lastId
            val spoken = rate.title + ", " + stringResource(R.string.last_time)
            FilterChip(
                selected = rate.id == selectedId, onClick = { onPick(rate.id) }, label = { Text(rate.title) }, leadingIcon = { RateDot(rate.color) },
                border = if (isLast) lastBorder() else FilterChipDefaults.filterChipBorder(enabled = true, selected = rate.id == selectedId),
                modifier = if (isLast) Modifier.semantics { contentDescription = spoken } else Modifier,
            )
        }
    }
}

/** "+ Add a lesson", which turns into the questions and back. */
@Composable
private fun AddBox(state: NewLessonsUiState, vm: NewLessonsViewModel, onAddPick: () -> Unit) {
    AnimatedContent(
        targetState = state.asking,
        contentKey = { it != null },
        // No size change here: the glass itself grows out of the box, and closes back to its size.
        transitionSpec = { fadeIn(tween(200, if (targetState == null) 180 else 0)) togetherWith fadeOut(tween(200, if (targetState == null) 140 else 0)) using null },
        label = "box",
    ) { asking ->
        if (asking == null) {
            val gold = accentGold()
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = BoxHeight)
                    .clip(CardShape)
                    .clickable(onClick = vm::startAsking)
                    .drawBehind {
                        val w = 1.5.dp.toPx()
                        drawRoundRect(gold.copy(alpha = .7f), Offset(w / 2, w / 2), Size(size.width - w, size.height - w), CornerRadius(24.dp.toPx()),
                            Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))))
                    }
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Icon(Icons.Filled.Add, null, Modifier.size(28.dp), tint = gold)
                Text(stringResource(if (state.items.isEmpty()) R.string.add_a_lesson else R.string.add_another_lesson), style = MaterialTheme.typography.titleMedium)
            }
        } else {
            val open by transition.animateFloat({ glide() }, label = "open") { if (it == EnterExitState.Visible) 1f else 0f }
            // What's written goes first, so it never shows through "Add another lesson".
            val ink by transition.animateFloat({ if (targetState == EnterExitState.Visible) tween(220, 90) else tween(110) }, label = "ink") { if (it == EnterExitState.Visible) 1f else 0f }
            AlpineTile(Modifier.fillMaxWidth()) {
                Box(Modifier.graphicsLayer { alpha = ink }.clipToBounds().layout { measurable, constraints ->
                    val all = measurable.measure(constraints)
                    val small = BoxHeight.roundToPx().coerceAtMost(all.height)
                    layout(all.width, small + ((all.height - small) * open).roundToInt()) { all.place(0, 0) }
                }) { Questions(asking, state, vm, onAddPick) }
            }
        }
    }
}

@Composable
private fun Questions(asking: Asking, state: NewLessonsUiState, vm: NewLessonsViewModel, onAddPick: () -> Unit) {
    val focus = LocalFocusManager.current
    // The keyboard goes with the question that needed it, not after it.
    LaunchedEffect(asking.question) { if (asking.question != Question.Name) focus.clearFocus() }
    Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 18.dp)) {
        val at = state.questions.indexOf(asking.question)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            if (at > 0) IconButton(onClick = vm::previous, Modifier.offset(x = (-12).dp)) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.previous_question)) }
            else Spacer(Modifier.width(48.dp))
            val spoken = stringResource(R.string.question_n_of, at + 1, state.questions.size)
            Row(Modifier.semantics { contentDescription = spoken }, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                state.questions.forEachIndexed { i, _ ->
                    val on by animateFloatAsState(if (i == at) 1f else 0f, glide(), label = "dot")
                    Box(Modifier.size(width = (7 + 13 * on).dp, height = 7.dp).background(lerp(MaterialTheme.colorScheme.outline, accentGold(), on), CircleShape))
                }
            }
            IconButton(onClick = vm::cancelAsking, Modifier.offset(x = 12.dp)) { Icon(Icons.Filled.Close, stringResource(R.string.cancel_lesson), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        AnimatedContent(
            targetState = asking,
            contentKey = { it.question },
            transitionSpec = {
                val way = if (targetState.question > initialState.question) 1 else -1
                (arrive() + slideInHorizontally(glide()) { it / 6 * way }) togetherWith (depart() + slideOutHorizontally(glide()) { -it / 6 * way }) using
                    SizeTransform(clip = false) { _, _ -> glide() }
            },
            label = "question",
        ) { (question, draft) ->
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                val so = listOfNotNull(
                    draft.student,
                    formatDuration(draft.minutes.toLong()),
                    state.rate(draft.rateId)?.title?.takeIf { question > Question.Rate && state.rates.size > 1 },
                )
                Column {
                    if (question > Question.Hours) Text(so.joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        when (question) {
                            Question.Name -> stringResource(R.string.ask_name)
                            Question.Hours -> stringResource(R.string.ask_hours, draft.student)
                            Question.Rate -> stringResource(R.string.ask_rate)
                            Question.Notes -> stringResource(R.string.ask_notes)
                        },
                        style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() },
                    )
                }
                when (question) {
                    Question.Name -> NameQuestion(draft, state, vm)
                    Question.Hours -> {
                        Hours(draft, state, state.lastMinutes, vm, onAddPick, onPick = { m -> vm.changeAnswer { it.withMinutes(m) }; vm.next() }, showErrors = false, onDone = vm::next, onChange = vm::changeAnswer)
                        NextButton(stringResource(R.string.next), draft.durationErrors.isEmpty(), vm::next)
                    }
                    // No rate looks chosen until one is tapped.
                    Question.Rate -> RateChips(state.rates, draft.rateId, state.lastRateId) { id -> vm.changeAnswer { it.copy(rateId = id) }; vm.next() }
                    Question.Notes -> {
                        OutlinedTextField(value = draft.notes, onValueChange = { t -> vm.changeAnswer { it.copy(notes = t) } }, label = { Text(stringResource(R.string.notes)) },
                            minLines = 3, colors = alpineFieldColors(), modifier = Modifier.fillMaxWidth())
                        NextButton(stringResource(if (draft.notes.isBlank()) R.string.no_notes else R.string.done), true, vm::next)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NameQuestion(draft: Draft, state: NewLessonsUiState, vm: NewLessonsViewModel) {
    val focus = remember { FocusRequester() }
    // The keyboard comes once the box is open: both at once stutter.
    LaunchedEffect(Unit) { delay(GLIDE.toLong()); focus.requestFocus() }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = draft.student, onValueChange = { t -> vm.changeAnswer { it.copy(student = liveName(it.student, t)) } }, label = { Text(stringResource(R.string.student)) },
            singleLine = true, colors = alpineFieldColors(), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { vm.next() }), modifier = Modifier.fillMaxWidth().focusRequester(focus),
        )
        if (state.suggestions.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            state.suggestions.forEach { name -> SuggestionChip(onClick = { vm.changeAnswer { it.copy(student = name) }; vm.next() }, label = { Text(name) }) }
        }
        NextButton(stringResource(R.string.next), draft.student.isNotBlank(), vm::next)
    }
}

@Composable
private fun NextButton(text: String, enabled: Boolean, onClick: () -> Unit) =
    FilledTonalButton(onClick, Modifier.fillMaxWidth().heightIn(min = 50.dp), enabled) { Text(text) }
