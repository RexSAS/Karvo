package com.karvo.ui.racers

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.animation.core.animateFloatAsState
import com.karvo.onboarding.TourTarget
import com.karvo.onboarding.tourTarget
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.karvo.KarvoApp
import com.karvo.R
import com.karvo.data.Racer
import com.karvo.data.TrainingSummary
import com.karvo.ui.components.accentGold
import com.karvo.ui.theme.LocalTabBarSpace
import com.karvo.ui.theme.underBars
import kotlinx.coroutines.flow.first
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The confirmed sessions (held, attendance saved): what Statistics and a racer's page count. */
internal fun List<TrainingSummary>.held(): List<TrainingSummary> = filter { it.confirmed }

/** Sessions per discipline, most first (then by name); "" is the sessions without one. */
internal fun disciplineCounts(sessions: List<TrainingSummary>): List<Pair<String, Int>> =
    sessions.groupingBy { it.discipline }.eachCount().toList()
        .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first.lowercase() })

/** Every racer in the squad with the sessions they were at, most first (then by name); 0 for none. */
internal fun racerCounts(racers: List<Racer>, attended: Map<Long, Int>): List<Pair<Racer, Int>> =
    racers.map { it to (attended[it.id] ?: 0) }
        .sortedWith(compareByDescending<Pair<Racer, Int>> { it.second }.thenBy { it.first.name.lowercase() })

/** Each racer's presences per month of [sessions] (the attendance of other sessions is left out), keyed by racer and month. */
internal fun monthlyCounts(sessions: List<TrainingSummary>, attendance: List<com.karvo.data.Attendance>): Map<Pair<Long, YearMonth>, Int> {
    val month = sessions.associate { it.id to YearMonth.from(it.date) }
    return attendance.mapNotNull { a -> month[a.trainingId]?.let { a.racerId to it } }.groupingBy { it }.eachCount()
}

/** Racers at a session, on average ("" with no sessions). */
internal fun averageAttendance(sessions: List<TrainingSummary>): String =
    if (sessions.isEmpty()) "" else String.format(Locale.getDefault(), "%.1f", sessions.sumOf { it.present }.toDouble() / sessions.size)

// The donut's colours, in order of the most trained; a session without a discipline is grey.
private val sliceColors = listOf(Color(0xFF7FA8F0), Color(0xFFC88AE0), Color(0xFF5BC8C0), Color(0xFFF08A6E), Color(0xFF9CCB6A), Color(0xFFE07AA8))
private val noDisciplineColor = Color(0xFF6E7391)

/** The Statistics view: three key numbers, the disciplines as a donut, then who was at which session. */
@Composable
internal fun Statistics(sessions: List<TrainingSummary>, padding: PaddingValues, onOpenRacer: (Long) -> Unit, sample: com.karvo.onboarding.RacersSample? = null) {
    val container = (LocalContext.current.applicationContext as KarvoApp).container
    val realRacers by remember { container.racerDao.observeAll() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val realAttendance by remember { container.trainingDao.observeAttendance() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val racers = sample?.racers ?: realRacers
    val attendance = sample?.attendance ?: realAttendance
    val byDiscipline = remember(sessions) { disciplineCounts(sessions) }
    val perMonth = remember(sessions, attendance) { monthlyCounts(sessions, attendance) }
    val months = remember(sessions) { sessions.map { YearMonth.from(it.date) }.distinct().sorted() }
    val byRacer = remember(racers, perMonth) {
        racerCounts(racers, perMonth.entries.groupingBy { it.key.first }.fold(0) { n, e -> n + e.value })
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(underBars(padding, bottomBar = LocalTabBarSpace.current, around = 16.dp)).padding(horizontal = 16.dp),
    ) {
        Row(Modifier.padding(top = 24.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KeyNumber("${sessions.size}", stringResource(R.string.racers_stats_sessions), Modifier.weight(1f))
            KeyNumber("${racers.size}", stringResource(R.string.racers_stats_racers), Modifier.weight(1f))
            KeyNumber(averageAttendance(sessions), stringResource(R.string.racers_stats_avg), Modifier.weight(1f))
        }

        Spacer(Modifier.height(SECTION_GAP))
        SectionHeader(stringResource(R.string.disciplines)) {}
        DisciplinesDonut(byDiscipline)

        SectionHeader(stringResource(R.string.training_attendance)) {}
        Box(Modifier.tourTarget(TourTarget.StatsGrid)) { AttendanceGrid(months, sessions.groupingBy { YearMonth.from(it.date) }.eachCount(), byRacer, perMonth, onOpenRacer) }
    }
}

/** The disciplines as a donut, the most trained in gold, with the legend and counts beside it. */
@Composable
internal fun DisciplinesDonut(byDiscipline: List<Pair<String, Int>>) {
    val label = rememberDisciplineLabel()
    val gold = accentGold()
    val noDiscipline = stringResource(R.string.racers_stats_no_discipline)
    var next = 0
    val slices = byDiscipline.map { (d, n) ->
        Triple(if (d.isBlank()) noDiscipline else label(d), n, if (d.isBlank()) noDisciplineColor else if (next == 0) gold.also { next++ } else sliceColors[(next++ - 1) % sliceColors.size])
    }
    Row(Modifier.padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        Donut(slices.map { it.second to it.third }, "${slices.size}", stringResource(R.string.disciplines).lowercase())
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            slices.forEach { (name, n, color) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(10.dp).background(color, CircleShape))
                    Text(name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text("$n", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/** A key number over its label, with a gold line on the left. */
@Composable
internal fun KeyNumber(value: String, label: String, modifier: Modifier) {
    Row(modifier.height(IntrinsicSize.Min)) {
        Box(Modifier.width(3.dp).fillMaxHeight().background(accentGold(), RoundedCornerShape(2.dp)))
        Column(Modifier.padding(start = 10.dp)) {
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 2.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** A ring split by [slices] (count, colour), with [center] over [caption] in the middle. */
@Composable
private fun Donut(slices: List<Pair<Int, Color>>, center: String, caption: String) {
    val total = slices.sumOf { it.first }.coerceAtLeast(1)
    Box(Modifier.size(132.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(8.dp)) {
            val gap = if (slices.size > 1) 2f else 0f // degrees between slices
            var start = -90f
            slices.forEach { (n, color) ->
                val sweep = 360f * n / total
                drawArc(color, start + gap / 2, (sweep - gap).coerceAtLeast(0.5f), useCenter = false, style = Stroke(16.dp.toPx()))
                start += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(center, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(caption, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private val CELL = 34.dp
private val CELL_GAP = 6.dp
private val ROW = 34.dp // a line of the grid: tall enough to tap
private val NAME_WIDTH = 112.dp
private val TOTAL_WIDTH = 44.dp
private val SECTION_GAP = 20.dp

/**
 * Racers down (most present first), months across (oldest to newest, opening on the newest): how many sessions each was
 * at that month, over a thin line filled by their share of that month's sessions (gold when they were at all of them);
 * a dash for none. Each racer's total on the right. Every racer is one line, tapped anywhere to open their page; the cells of all lines scroll sideways together.
 */
@Composable
private fun AttendanceGrid(months: List<YearMonth>, held: Map<YearMonth, Int>, racers: List<Pair<Racer, Int>>, perMonth: Map<Pair<Long, YearMonth>, Int>, onOpenRacer: (Long) -> Unit) {
    val scroll = rememberScrollState()
    val monthName = remember { DateTimeFormatter.ofPattern("MMM", Locale.getDefault()) }
    LaunchedEffect(months.size) { scroll.scrollTo(snapshotFlow { scroll.maxValue }.first { it != Int.MAX_VALUE }) }
    val gold = accentGold()
    val line = MaterialTheme.colorScheme.primary
    val dim = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.padding(vertical = 8.dp)) {
        // The months on top, over the cells.
        GridLine(name = {}, total = {}, scroll = scroll) {
            months.forEach { m -> Text(monthName.format(m).trimEnd('.').uppercase(), style = MaterialTheme.typography.labelSmall, color = dim, maxLines = 1, textAlign = TextAlign.Center, modifier = Modifier.width(CELL)) }
        }
        racers.forEach { (r, n) ->
            GridLine(
                name = { Text(r.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                total = {
                    Text("$n", style = MaterialTheme.typography.labelLarge, color = accentGold())
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = dim, modifier = Modifier.size(20.dp))
                },
                scroll = scroll,
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClickLabel = r.name) { onOpenRacer(r.id) }.height(ROW),
            ) {
                months.forEach { m ->
                    val k = perMonth[r.id to m] ?: 0
                    val all = held[m] ?: 0
                    Column(Modifier.width(CELL), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (k > 0) "$k" else "–", style = MaterialTheme.typography.bodyLarge, color = if (k > 0) MaterialTheme.colorScheme.onSurface else dim.copy(alpha = .5f))
                        Box(Modifier.padding(top = 3.dp).width(18.dp).height(2.dp).background(dim.copy(alpha = .18f), CircleShape)) {
                            if (k > 0) Box(Modifier.fillMaxWidth(k.toFloat() / all.coerceAtLeast(k)).fillMaxHeight().background(if (k >= all) gold else line, CircleShape))
                        }
                    }
                }
            }
        }
    }
}

/** A sideways list keeps what's left of a swipe at its ends: otherwise it went on to the pages (changing tab). */
internal val KeepSideways = object : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource) = Offset(available.x, 0f)
    override suspend fun onPostFling(consumed: Velocity, available: Velocity) = Velocity(available.x, 0f)
}

/** One line of the grid: the name, the cells (scrolling with [scroll]) and the total, in fixed columns so the lines line up. */
@Composable
private fun GridLine(name: @Composable () -> Unit, total: @Composable () -> Unit, scroll: ScrollState, modifier: Modifier = Modifier, cells: @Composable () -> Unit) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(NAME_WIDTH).padding(start = 4.dp, end = 8.dp)) { name() }
        Row(Modifier.weight(1f).sideFade(scroll).nestedScroll(KeepSideways).horizontalScroll(scroll), horizontalArrangement = Arrangement.spacedBy(CELL_GAP)) { cells() }
        Row(Modifier.width(TOTAL_WIDTH), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) { total() }
    }
}

/** Fades the left edge only when there are more sessions to the left, the right only when more to the right (no cut squares). */
@Composable
private fun Modifier.sideFade(scroll: ScrollState): Modifier {
    val left by animateFloatAsState(if (scroll.canScrollBackward) 1f else 0f, label = "fadeLeft")
    val right by animateFloatAsState(if (scroll.canScrollForward) 1f else 0f, label = "fadeRight")
    return graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        val edge = 36.dp.toPx()
        if (left > 0f) drawRect(Brush.horizontalGradient(0f to Color.Black.copy(alpha = 1f - left), 1f to Color.Black, endX = edge), size = Size(edge, size.height), blendMode = BlendMode.DstIn)
        if (right > 0f) drawRect(
            Brush.horizontalGradient(0f to Color.Black, 1f to Color.Black.copy(alpha = 1f - right), startX = size.width - edge, endX = size.width),
            topLeft = Offset(size.width - edge, 0f),
            size = Size(edge, size.height),
            blendMode = BlendMode.DstIn,
        )
    }
}
