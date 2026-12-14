package com.karvo.ui.racers

import androidx.compose.foundation.layout.Spacer
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ExpandLess
import com.karvo.data.RaceSummary
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material.icons.filled.Add
import com.karvo.onboarding.LocalTour
import com.karvo.onboarding.TourScreen
import com.karvo.onboarding.TourTarget
import com.karvo.onboarding.tourTarget
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import java.time.LocalDate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawBehind
import com.karvo.ui.components.slideInPlace
import com.karvo.ui.components.slideOut
import com.karvo.ui.components.slideOutMillis
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.IconButton
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.pluralStringResource
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.karvo.KarvoApp
import com.karvo.R
import com.karvo.data.TrainingSummary
import com.karvo.ui.components.accentGold
import com.karvo.ui.settings.transparentRow
import com.karvo.ui.theme.AddButton
import com.karvo.ui.theme.LocalTabBarSpace
import com.karvo.ui.theme.ScreenHeader
import com.karvo.ui.theme.tileColor
import com.karvo.ui.theme.underBars
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The mass edits for the selected sessions. */
private enum class MassEdit { Delete, Place, Discipline, Attendance, Circuit }

/** What the Racers page shows, picked on the pill under its title. */
private enum class RacersView { Sessions, Races, Statistics }

/**
 * The Racers page, Agonisti in Italian (on when Settings → Racers is on). Under the title a pill switches between the
 * sessions (newest first, + to add one) and the statistics. Setup (racers and disciplines) is the button by the title.
 */
@Composable
fun RacersScreen(
    onOpenSquad: () -> Unit,
    onAddTraining: () -> Unit,
    onOpenTraining: (Long) -> Unit,
    onOpenRacer: (Long) -> Unit,
    onAddRace: () -> Unit = {},
    onOpenRace: (Long) -> Unit = {},
    onOpenStandings: (String) -> Unit = {},
    /** Bumped by a Home button on a deeper page: show Races. */
    showRaces: Int = 0,
) {
    val tabBar = LocalTabBarSpace.current
    val container = (LocalContext.current.applicationContext as KarvoApp).container
    val trainingDao = container.trainingDao
    val realTrainings by remember { trainingDao.observeSummaries() }.collectAsStateWithLifecycle(initialValue = null)
    // During the Racers tour on an empty page: example sessions (the tour blocks taps, so they can't be edited).
    val sample by remember { container.racersTourSample }.collectAsStateWithLifecycle(initialValue = null)
    val trainings = sample?.sessions ?: realTrainings
    var view by rememberSaveable { mutableStateOf(RacersView.Sessions) }
    // The tour shows Races or Statistics for its steps there, and Sessions again after.
    val tourScreen = LocalTour.current?.current?.screen
    var tourOnStats by remember { mutableStateOf(false) }
    LaunchedEffect(tourScreen) {
        if (tourScreen == TourScreen.Statistics) { view = RacersView.Statistics; tourOnStats = true }
        else if (tourScreen == TourScreen.Races) { view = RacersView.Races; tourOnStats = true }
        else if (tourOnStats) { view = RacersView.Sessions; tourOnStats = false }
    }

    // Hold a session (or a race, on Races) to select it, as on Lessons; then edit all the selected ones at once.
    // Changing view ends the selection, so the ids are always of the view shown.
    var selectedIds by rememberSaveable { mutableStateOf(emptySet<Long>()) }
    val selecting = selectedIds.isNotEmpty()
    fun toggle(id: Long) { selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id }
    BackHandler(enabled = selecting) { selectedIds = emptySet() }
    LaunchedEffect(showRaces) { if (showRaces > 0) { view = RacersView.Races; selectedIds = emptySet() } }
    val races by remember { container.raceDao.observeSummaries() }.collectAsStateWithLifecycle(initialValue = null)
    val onRaces = view == RacersView.Races
    // Deleted elsewhere: they drop out of the selection.
    val selected = trainings.orEmpty().filter { !onRaces && it.id in selectedIds }
    val selectedRaces = races.orEmpty().filter { onRaces && it.id in selectedIds }
    val selectedCount = if (onRaces) selectedRaces.size else selected.size
    var editing by remember { mutableStateOf<MassEdit?>(null) }
    // Deleted sessions slide off the screen first; they leave the database once they're out of sight.
    var leaving by remember { mutableStateOf(emptySet<Long>()) }
    val scope = rememberCoroutineScope()
    // NonCancellable: the write must finish even if the page goes away; then the selection ends.
    fun apply(block: suspend () -> Unit) { editing = null; scope.launch(NonCancellable) { block() }; selectedIds = emptySet() }
    val ids = selected.map { it.id }.toSet()
    val raceIds = selectedRaces.map { it.id }.toSet()
    val raceDao = container.raceDao
    val context = LocalContext.current
    if (onRaces) when (editing) {
        MassEdit.Delete -> DeleteSessionsDialog(raceIds.size, onDismiss = { editing = null }, races = true, onDelete = {
            apply { raceDao.deleteAll(raceIds); raceIds.forEach { com.karvo.data.RaceOriginals.delete(context, it) } }
        })
        MassEdit.Circuit -> {
            val circuits by remember { raceDao.observeCircuits() }.collectAsStateWithLifecycle(initialValue = emptyList())
            PlaceDialog(
                common(selectedRaces.map { it.circuit }), circuits, onDismiss = { editing = null },
                title = stringResource(R.string.race_change_circuit), label = stringResource(R.string.race_circuit),
                onSave = { c -> apply { raceDao.setCircuit(raceIds, c) } },
            )
        }
        MassEdit.Place -> {
            val places by remember { trainingDao.observePlaces() }.collectAsStateWithLifecycle(initialValue = emptyList())
            PlaceDialog(common(selectedRaces.map { it.place }), places, onDismiss = { editing = null }, onSave = { p -> apply { raceDao.setPlace(raceIds, p) } })
        }
        MassEdit.Discipline -> {
            val disciplines by remember { container.racerDao.observeDisciplines() }.collectAsStateWithLifecycle(initialValue = null)
            val start = common(selectedRaces.map { it.discipline })
            disciplines?.map { it.name }?.let { names ->
                SessionsDisciplineDialog(start, names + listOfNotNull(start.takeIf { it.isNotEmpty() && it !in names }), onDismiss = { editing = null }, onSave = { d ->
                    apply { raceDao.setDiscipline(raceIds, d) }
                })
            }
        }
        else -> Unit
    } else when (editing) {
        MassEdit.Delete -> DeleteSessionsDialog(ids.size, onDismiss = { editing = null }, onDelete = {
            leaving = leaving + ids
            apply { delay(slideOutMillis(ids.size)); trainingDao.deleteAll(ids) }
        })
        MassEdit.Place -> {
            val places by remember { trainingDao.observePlaces() }.collectAsStateWithLifecycle(initialValue = emptyList())
            PlaceDialog(common(selected.map { it.place }), places, onDismiss = { editing = null }, onSave = { p -> apply { trainingDao.setPlace(ids, p) } })
        }
        MassEdit.Discipline -> {
            val disciplines by remember { container.racerDao.observeDisciplines() }.collectAsStateWithLifecycle(initialValue = null)
            val start = common(selected.map { it.discipline })
            // Like a training: a discipline deleted from Setup still shows if the sessions share it.
            disciplines?.map { it.name }?.let { names ->
                SessionsDisciplineDialog(start, names + listOfNotNull(start.takeIf { it.isNotEmpty() && it !in names }), onDismiss = { editing = null }, onSave = { d ->
                    apply { trainingDao.setDiscipline(ids, d) }
                })
            }
        }
        MassEdit.Attendance -> {
            val racers by remember { container.racerDao.observeAll() }.collectAsStateWithLifecycle(initialValue = null)
            racers?.let { squad ->
                AttendanceDialog(squad, ids, load = { trainingDao.attendanceOf(ids) }, onDismiss = { editing = null }, onSave = { present, absent ->
                    apply { trainingDao.setAttendance(ids, present, absent) }
                })
            }
        }
        else -> Unit
    }
    Scaffold(
        containerColor = Color.Transparent, // the alpine backdrop shows through
        contentWindowInsets = WindowInsets(0), // the header pads itself; the page runs under the tab bar
        topBar = {
            Column {
                if (selecting) ScreenHeader(
                    title = pluralStringResource(R.plurals.selected_count, selectedCount, selectedCount),
                    afterTitle = { IconButton(onClick = { selectedIds = emptySet() }) { Icon(Icons.Filled.Close, stringResource(R.string.clear_selection)) } },
                    trailing = {
                        Row {
                            if (onRaces) IconButton(onClick = { editing = MassEdit.Circuit }) { Icon(Icons.Filled.EmojiEvents, stringResource(R.string.race_change_circuit)) }
                            IconButton(onClick = { editing = MassEdit.Place }) { Icon(Icons.Filled.Place, stringResource(R.string.training_change_place)) }
                            IconButton(onClick = { editing = MassEdit.Discipline }) { Icon(RacerIcon, stringResource(R.string.training_change_discipline)) }
                            if (!onRaces) IconButton(onClick = { editing = MassEdit.Attendance }) { Icon(Icons.Filled.HowToReg, stringResource(R.string.training_change_attendance)) }
                            IconButton(onClick = { editing = MassEdit.Delete }) { Icon(Icons.Filled.Delete, stringResource(R.string.delete)) }
                        }
                    },
                ) else ScreenHeader(
                    title = stringResource(R.string.racers),
                    trailing = {
                        // Drawn like the season pill on Lessons and Overview.
                        Row(
                            Modifier
                                .clip(CircleShape)
                                .background(tileColor())
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                .tourTarget(TourTarget.RacersSetup)
                                .clickable(role = Role.Button, onClick = onOpenSquad)
                                .padding(start = 10.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(stringResource(R.string.racers_setup), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(start = 6.dp))
                        }
                    },
                )
                ViewPill(view, onView = { view = it; selectedIds = emptySet() }, modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp).tourTarget(TourTarget.RacersView).tourTarget(TourTarget.RacesView))
            }
        },
        floatingActionButton = {
            // While Statistics hides the button it keeps its last icon: changing it as it leaves crashed the layout.
            var fabRaces by remember { mutableStateOf(onRaces) }
            if (view != RacersView.Statistics) fabRaces = onRaces
            // The add button adds what the view shows: a session on Sessions (+), a race on Races (the flag); on Statistics it steps aside.
            AnimatedVisibility(view != RacersView.Statistics && !selecting, enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
                Box(Modifier.padding(bottom = tabBar).tourTarget(if (fabRaces) TourTarget.RacesAdd else TourTarget.RacersAdd)) {
                    // One button for both views, so changing view animates its icon (see AddButton).
                    AddButton(
                        onClick = if (fabRaces) onAddRace else onAddTraining,
                        contentDescription = stringResource(if (fabRaces) R.string.race_new else R.string.training_new),
                        icon = if (fabRaces) Icons.Filled.SportsScore else Icons.Filled.Add,
                    )
                }
            }
        },
    ) { padding ->
        Crossfade(view, label = "racersView") { shown ->
            when (shown) {
                RacersView.Sessions -> trainings?.let {
                    Sessions(
                        it,
                        padding,
                        selectedIds = selectedIds,
                        leaving = leaving,
                        onClick = { id -> if (selecting) toggle(id) else onOpenTraining(id) },
                        onLongClick = ::toggle,
                        // Swiped away: it slides off like a mass delete, then leaves the database.
                        onDelete = { id ->
                            leaving = leaving + id
                            scope.launch(NonCancellable) { delay(slideOutMillis(1)); trainingDao.deleteAll(setOf(id)) }
                        },
                    )
                }
                RacersView.Races -> {
                    races?.let {
                        Races(
                            it, padding, selectedIds,
                            onClick = { id -> if (selecting) toggle(id) else onOpenRace(id) },
                            onLongClick = ::toggle,
                            onDelete = { id -> scope.launch(NonCancellable) { raceDao.deleteAll(setOf(id)); com.karvo.data.RaceOriginals.delete(context, id) } },
                            onOpenStandings = onOpenStandings,
                        )
                    }
                }
                RacersView.Statistics -> trainings?.held()?.let { if (it.isEmpty()) EmptyNote(RacerIconOrChart.Chart, stringResource(R.string.trainings_empty), padding) else Statistics(it, padding, onOpenRacer, sample) }
            }
        }
    }
}

/** Sessions | Statistics: one screen-wide pill split in two; a gold highlight slides under the chosen half. */
@Composable
private fun ViewPill(view: RacersView, onView: (RacersView) -> Unit, modifier: Modifier = Modifier) {
    val at by animateFloatAsState(view.ordinal.toFloat(), spring(dampingRatio = 0.75f, stiffness = 500f), label = "viewPill")
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(CircleShape)
            .background(tileColor())
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            .padding(4.dp),
    ) {
        val half = maxWidth / RacersView.entries.size
        Box(Modifier.offset(x = half * at).width(half).fillMaxHeight().background(accentGold().copy(alpha = 0.2f), CircleShape))
        Row(Modifier.fillMaxSize().selectableGroup()) {
            RacersView.entries.forEach { v ->
                val on = v == view
                val color by animateColorAsState(if (on) accentGold() else MaterialTheme.colorScheme.onSurfaceVariant, label = "viewPillText")
                Box(
                    Modifier.weight(1f).fillMaxHeight().clip(CircleShape).selectable(selected = on, role = Role.Tab) { onView(v) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(when (v) { RacersView.Sessions -> R.string.racers_sessions; RacersView.Races -> R.string.races; RacersView.Statistics -> R.string.racers_statistics }),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (on) FontWeight.SemiBold else null,
                        color = color,
                    )
                }
            }
        }
    }
}

private enum class RacerIconOrChart(val icon: ImageVector) { Racer(RacerIcon), Chart(Icons.Filled.BarChart), Race(Icons.Filled.SportsScore) }

/**
 * The races in a foldable section per circuit (closed at first), the circuit with the newest race first and races
 * without one last. Open, a circuit shows its standings, then its races newest first.
 */
@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun Races(
    list: List<RaceSummary>,
    padding: PaddingValues,
    selectedIds: Set<Long>,
    onClick: (Long) -> Unit,
    onLongClick: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onOpenStandings: (String) -> Unit,
) {
    if (list.isEmpty()) {
        EmptyNote(RacerIconOrChart.Race, stringResource(R.string.races_empty), padding)
        return
    }
    val tabBar = LocalTabBarSpace.current
    val label = rememberDisciplineLabel()
    val dateFormat = remember { DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.getDefault()) }
    // The list comes newest first, so groupBy keeps the circuits in order of their newest race.
    val circuits = list.groupBy { it.circuit.trim() }.entries.sortedBy { it.key.isEmpty() }
    var open by rememberSaveable { mutableStateOf(listOf<String>()) }
    // Room at the bottom so the last row clears both buttons.
    LazyColumn(Modifier.fillMaxSize(), contentPadding = underBars(padding, bottomBar = tabBar, extra = 150.dp, around = 16.dp)) {
        circuits.forEach { (circuit, races) ->
            val isOpen = circuit in open
            item(key = "circuit:$circuit") {
                Row(
                    Modifier.fillMaxWidth().clickable { open = if (isOpen) open - circuit else open + circuit }.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(circuit.ifEmpty { stringResource(R.string.races_no_circuit) }, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Text("${races.size}", color = accentGold(), modifier = Modifier.padding(end = 8.dp))
                    Icon(if (isOpen) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = stringResource(if (isOpen) R.string.collapse else R.string.expand))
                }
                RowDivider()
            }
            if (isOpen) {
                if (circuit.isNotEmpty() && races.any { it.results > 0 }) item(key = "standings:$circuit") {
                    ListItem(
                        colors = transparentRow(),
                        leadingContent = { Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = accentGold()) },
                        headlineContent = { Text(stringResource(R.string.standings), fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 4.dp).clip(RoundedCornerShape(12.dp))
                            .background(accentGold().copy(alpha = 0.10f)).clickable { onOpenStandings(circuit) },
                    )
                }
                items(races, key = { it.id }) { r ->
                    // Held to select, as sessions are.
                    val selecting = selectedIds.isNotEmpty()
                    val on = r.id in selectedIds
                    val hold = rememberHoldSelect(on, selecting)
                    SwipeToDelete(pluralStringResource(R.plurals.delete_races_question, 1, 1), enabled = !selecting, onDelete = { onDelete(r.id) }) { redden ->
                      Row(
                          Modifier
                              .padding(start = 12.dp)
                              .fillMaxWidth()
                              .graphicsLayer { scaleX = hold.scale(); scaleY = hold.scale() }
                              .background(hold.wash, RoundedCornerShape(12.dp))
                              .combinedClickable(interactionSource = hold.press, indication = LocalIndication.current, onClick = { onClick(r.id) }, onLongClick = { onLongClick(r.id) }),
                          verticalAlignment = Alignment.CenterVertically,
                      ) {
                          SelectCheckbox(selecting, on)
                          ListItem(
                              colors = transparentRow(),
                              leadingContent = { Icon(Icons.Filled.SportsScore, contentDescription = null, tint = redden(accentGold())) },
                              headlineContent = { Text(r.name.ifEmpty { label(r.discipline).ifEmpty { stringResource(R.string.race) } }) },
                              supportingContent = { Text(listOf(r.date.format(dateFormat), r.place, label(r.discipline)).filter { it.isNotBlank() }.distinct().joinToString(" · ")) },
                              modifier = Modifier.weight(1f),
                          )
                      }
                    }
                    Box(Modifier.padding(start = 12.dp)) { RowDivider() }
                }
            }
        }
    }
}

/** A dashed rounded outline: a programmed session, not held yet. */
internal fun Modifier.dashedOutline(color: Color): Modifier = drawBehind {
    val r = 12.dp.toPx()
    drawRoundRect(
        color,
        cornerRadius = CornerRadius(r, r),
        style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))),
    )
}

/** A centred icon and a line of text, for an empty view. */
@Composable
private fun EmptyNote(icon: RacerIconOrChart, text: String, padding: PaddingValues) {
    val tabBar = LocalTabBarSpace.current
    Box(Modifier.fillMaxSize().padding(underBars(padding, bottomBar = tabBar)).padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon.icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(72.dp))
            Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

/** The sessions, newest first, as open rows on the sky: a gold stripe on the left of each, hairlines between them. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Sessions(
    list: List<TrainingSummary>,
    padding: PaddingValues,
    selectedIds: Set<Long>,
    leaving: Set<Long>,
    onClick: (Long) -> Unit,
    onLongClick: (Long) -> Unit,
    onDelete: (Long) -> Unit,
) {
    if (list.isEmpty()) {
        EmptyNote(RacerIconOrChart.Racer, stringResource(R.string.trainings_empty), padding)
        return
    }
    val tabBar = LocalTabBarSpace.current
    val label = rememberDisciplineLabel()
    val dateFormat = remember { DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.getDefault()) }
    val today = remember { LocalDate.now() }
    // Room at the bottom so the last row clears the + button.
    LazyColumn(Modifier.fillMaxSize(), contentPadding = underBars(padding, bottomBar = tabBar, extra = 88.dp, around = 16.dp)) {
        val leavingOrder = list.filter { it.id in leaving }.map { it.id }
        items(list, key = { it.id }) { t ->
            val selecting = selectedIds.isNotEmpty()
            val on = t.id in selectedIds
            val hold = rememberHoldSelect(on, selecting)
            // Deleted: slides off to the right; the others then move into the gap.
            Column(
                Modifier
                    .animateItem(fadeInSpec = null, fadeOutSpec = null, placementSpec = slideInPlace)
                    .slideOut(leavingOrder.indexOf(t.id).takeIf { it >= 0 })
                    .then(if (t.id == list.first().id) Modifier.tourTarget(TourTarget.RacersSession) else Modifier),
            ) {
            // Not confirmed: a dashed ghost of a session; "Planned" before its day, "To confirm" from then on.
            val planned = !t.confirmed
            // Left to right deletes it, as on Lessons (not while selecting).
            SwipeToDelete(pluralStringResource(R.plurals.delete_trainings_question, 1, 1), enabled = !selecting, onDelete = { onDelete(t.id) }) { redden ->
              Box(
                  Modifier
                      .fillMaxWidth()
                      .height(IntrinsicSize.Min)
                      .graphicsLayer { scaleX = hold.scale(); scaleY = hold.scale() }
                      .then(if (planned) Modifier.padding(vertical = 4.dp).dashedOutline(accentGold().copy(alpha = 0.55f)) else Modifier)
                      .background(hold.wash, RoundedCornerShape(12.dp))
                      .combinedClickable(interactionSource = hold.press, indication = LocalIndication.current, onClick = { onClick(t.id) }, onLongClick = { onLongClick(t.id) }),
              ) {
                  if (!planned) Box(Modifier.padding(vertical = 12.dp).width(4.dp).fillMaxHeight().background(redden(accentGold()), RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp)))
                  Row(Modifier.padding(start = 8.dp).graphicsLayer { alpha = if (planned) 0.6f else 1f }, verticalAlignment = Alignment.CenterVertically) {
                      SelectCheckbox(selecting, on)
                      ListItem(
                          colors = transparentRow(),
                          headlineContent = { Text(t.date.format(dateFormat)) },
                          supportingContent = listOf(t.place, label(t.discipline)).filter { it.isNotBlank() }.joinToString(" · ").takeIf { it.isNotEmpty() }?.let { { Text(it) } },
                          trailingContent = {
                              if (planned && t.date.isAfter(today)) Text(stringResource(R.string.training_programmed), style = MaterialTheme.typography.labelLarge, color = accentGold())
                              else if (planned) Text(stringResource(R.string.training_to_confirm), style = MaterialTheme.typography.labelLarge, color = absentColor())
                              else Text(stringResource(R.string.training_present, t.present), style = MaterialTheme.typography.labelLarge)
                          },
                          modifier = Modifier.weight(1f),
                      )
                  }
              }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            }
        }
    }
}

/** A row's look while held and selected: it sinks over the long-press time, pops when checked, and turns gold. */
internal class HoldSelect(val press: MutableInteractionSource, val scale: () -> Float, val wash: Color)

/** [HoldSelect] for a row that is [on] (selected) while the list is [selecting], as on Lessons. */
@Composable
internal fun rememberHoldSelect(on: Boolean, selecting: Boolean): HoldSelect {
    // Selected: a small pop (not when the page opens).
    val pop = remember { Animatable(1f) }
    var wasOn by remember { mutableStateOf(on) }
    LaunchedEffect(on) {
        if (on == wasOn) return@LaunchedEffect
        wasOn = on
        if (on) { pop.animateTo(1.03f, tween(90)); pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium)) }
    }
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    val holdMs = LocalViewConfiguration.current.longPressTimeoutMillis.toInt()
    val scale by animateFloatAsState(
        if (pressed && !selecting) 0.95f else 1f,
        if (pressed && !selecting) tween(holdMs, easing = LinearOutSlowInEasing) else spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
        label = "hold",
    )
    val wash by animateColorAsState(if (on) accentGold().copy(alpha = 0.14f) else Color.Transparent, label = "selected")
    return HoldSelect(press, { scale * pop.value }, wash)
}

/** Selecting: the checkboxes slide in from the left and the rows make room; they slide back out after. */
@Composable
internal fun RowScope.SelectCheckbox(selecting: Boolean, on: Boolean) {
    AnimatedVisibility(
        selecting,
        enter = expandHorizontally(expandFrom = Alignment.Start) + fadeIn(),
        exit = shrinkHorizontally(shrinkTowards = Alignment.Start) + fadeOut(),
    ) {
        Checkbox(checked = on, onCheckedChange = null, colors = CheckboxDefaults.colors(checkedColor = accentGold()), modifier = Modifier.padding(start = 12.dp))
    }
}
