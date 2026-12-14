package com.karvo.ui.racers

import com.karvo.ui.components.EditAction
import com.karvo.onboarding.TourTarget
import com.karvo.onboarding.tourTarget
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DownhillSkiing
import androidx.compose.material.icons.filled.Place
import com.karvo.ui.components.NamePills
import com.karvo.ui.components.DetailSection
import com.karvo.ui.components.DetailNotes
import com.karvo.ui.components.DetailFact
import com.karvo.ui.components.DetailTile
import com.karvo.ui.components.DetailTiles
import com.karvo.ui.components.DetailTitle
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Row
import com.karvo.data.Racer
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.luminance
import com.karvo.ui.components.accentGold
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.karvo.KarvoApp
import com.karvo.R
import com.karvo.data.Training
import com.karvo.domain.pickerMillisToLocalDate
import com.karvo.domain.toPickerMillis
import com.karvo.ui.settings.transparentRow
import com.karvo.ui.theme.AlpineTile
import com.karvo.ui.theme.alpineFieldColors
import com.karvo.ui.theme.headerFade
import com.karvo.ui.theme.underBars
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** A checkbox-sized mark: green with a tick when present, red with a cross when absent, grey with a dash when mixed. The row is the checkbox for TalkBack. */
@Composable
internal fun AttendanceMark(present: Boolean?) {
    // null: mixed across selected sessions, left as it is (grey, a dash).
    val fill by animateColorAsState(
        when (present) { true -> presentColor(); false -> absentColor(); null -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f) },
        label = "attendance",
    )
    // A squeeze and a bounce when it changes; not when the page opens.
    val scale = remember { Animatable(1f) }
    var shown by remember { mutableStateOf(present) }
    LaunchedEffect(present) {
        if (present == shown) return@LaunchedEffect
        shown = present
        scale.animateTo(0.7f, tween(90))
        scale.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMedium))
    }
    Box(
        Modifier.size(22.dp).graphicsLayer { scaleX = scale.value; scaleY = scale.value }.background(fill, RoundedCornerShape(5.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Crossfade(present, label = "attendanceIcon") { here ->
            Icon(
                when (here) { true -> Icons.Filled.Check; false -> Icons.Filled.Close; null -> Icons.Filled.Remove },
                contentDescription = null,
                tint = if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) Color.White else Color(0xFF0A1030),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/** Attendance colours; on light surfaces they darken to stay readable. */
@Composable
internal fun presentColor(): Color = if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) Color(0xFF1E7B3C) else Color(0xFF5FD38A)

@Composable
internal fun absentColor(): Color = if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) Color(0xFFB3261E) else Color(0xFFFF7A7A)

/** Places to suggest for [typed]: those starting with it (the latest five when empty), never the one already typed. */
internal fun placeSuggestions(places: List<String>, typed: String): List<String> {
    val prefix = typed.trim()
    return places.filter { it.startsWith(prefix, ignoreCase = true) && !it.equals(prefix, ignoreCase = true) }.take(5)
}

/** A training with the racers: date (today for a new one), place, discipline and who was there. [trainingId] null = new. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrainingScreen(
    trainingId: Long?,
    onDone: () -> Unit,
    onFilm: (trainingId: Long, racerId: Long, name: String) -> Unit = { _, _, _ -> },
    onPlayVideo: (uri: String, title: String) -> Unit = { _, _ -> },
) {
    val container = (LocalContext.current.applicationContext as KarvoApp).container
    val dao = container.trainingDao
    val realRacers by remember { container.racerDao.observeAll() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val realDisciplines by remember { container.racerDao.observeDisciplines() }.collectAsStateWithLifecycle(initialValue = null)
    // During the Racers tour on an empty page: the example squad (the tour blocks taps, nothing is saved).
    val sample by remember { container.racersTourSample }.collectAsStateWithLifecycle(initialValue = null)
    val racers = sample?.racers ?: realRacers
    val disciplinesOrNull = sample?.disciplines ?: realDisciplines
    val disciplines = disciplinesOrNull.orEmpty()
    val places by remember { dao.observePlaces() }.collectAsStateWithLifecycle(initialValue = emptyList())
    var placeMenu by remember { mutableStateOf(false) }
    val label = rememberDisciplineLabel()
    // Saveable, so a rotation keeps what was typed; an existing training is loaded once.
    var loaded by rememberSaveable { mutableStateOf(trainingId == null) }
    var day by rememberSaveable { mutableStateOf(LocalDate.now().toEpochDay()) }
    var place by rememberSaveable { mutableStateOf("") }
    var discipline by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var wasConfirmed by rememberSaveable { mutableStateOf(false) }
    var present by rememberSaveable { mutableStateOf(listOf<Long>()) }
    // An existing session opens to be looked at (who came, its videos); the pencil makes it editable.
    var editing by rememberSaveable { mutableStateOf(trainingId == null) }
    LaunchedEffect(trainingId) {
        if (loaded || trainingId == null) return@LaunchedEffect
        dao.get(trainingId)?.let { t -> day = t.date.toEpochDay(); place = t.place; discipline = t.discipline; notes = t.notes; wasConfirmed = t.confirmed }
        present = dao.presentIds(trainingId)
        loaded = true
    }
    val scope = rememberCoroutineScope()
    var showDatePicker by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    // Set on the first Save or Delete: a second fast tap, before the page has gone, must not write again.
    var done by remember { mutableStateOf(false) }
    val date = LocalDate.ofEpochDay(day)
    // After today: a programmed session (place, discipline, notes); attendance is taken on the day.
    val programmed = date.isAfter(LocalDate.now())
    // A programmed session on its day (or later): saving it confirms it, so it counts.
    val saveLabel = stringResource(if (trainingId != null && !programmed && !wasConfirmed) R.string.training_confirm else R.string.save)
    // Both Save buttons (top right and at the bottom); once only.
    fun save() {
        if (done) return
        done = true
        val training = Training(id = trainingId ?: 0, date = date, place = place.trim(), discipline = discipline, notes = notes.trim(), confirmed = !programmed)
        // Only racers still in the squad; NonCancellable so leaving right away doesn't drop the write.
        val ids = if (programmed) emptyList() else present.filter { id -> racers.any { it.id == id } }
        scope.launch(NonCancellable) { dao.save(training, ids) }
        onDone()
    }

    Scaffold(
        containerColor = Color.Transparent, // the alpine backdrop shows through
        topBar = {
            TopAppBar(
                modifier = Modifier.headerFade(),
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                title = { Text(stringResource(if (trainingId == null) R.string.training_new else if (editing) R.string.training_edit else R.string.training)) },
                navigationIcon = { IconButton(onClick = onDone) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) } },
                actions = {
                    if (!editing) EditAction { editing = true }
                    else {
                        if (trainingId != null) {
                            IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.training_delete)) }
                        }
                        // Reachable without scrolling, also with the keyboard up.
                        TextButton(onClick = ::save, enabled = loaded && !done) { Text(saveLabel, style = MaterialTheme.typography.titleMedium) }
                    }
                },
            )
        },
    ) { padding ->
        if (!loaded || disciplinesOrNull == null) return@Scaffold
        Column(
            Modifier.imePadding().verticalScroll(rememberScrollState()).padding(underBars(padding)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (editing) {
            Box {
                OutlinedTextField(
                    colors = alpineFieldColors(),
                    value = date.format(DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.getDefault())),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.date)) },
                    trailingIcon = { Icon(Icons.Filled.DateRange, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                )
                // Transparent overlay so a tap anywhere on the field opens the picker.
                Box(Modifier.matchParentSize().clickable { showDatePicker = true })
            }
            val suggestions = placeSuggestions(places, place)
            ExposedDropdownMenuBox(expanded = placeMenu && suggestions.isNotEmpty(), onExpandedChange = { placeMenu = it }) {
                OutlinedTextField(
                    colors = alpineFieldColors(),
                    value = place,
                    onValueChange = { place = it; placeMenu = true },
                    label = { Text(stringResource(R.string.training_place)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryEditable).fillMaxWidth(),
                )
                ExposedDropdownMenu(expanded = placeMenu && suggestions.isNotEmpty(), onDismissRequest = { placeMenu = false }) {
                    suggestions.forEach { p -> DropdownMenuItem(text = { Text(p) }, onClick = { place = p; placeMenu = false }) }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.discipline_name), style = MaterialTheme.typography.labelLarge)
                // An old training keeps its discipline even after it's deleted from Setup.
                val names = disciplines.map { it.name } + listOfNotNull(discipline.takeIf { it.isNotEmpty() && disciplines.none { d -> d.name == it } })
                if (names.isEmpty()) {
                    Text(stringResource(R.string.training_no_disciplines), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    // "—" on top: no discipline.
                    Wheel(
                        listOf("") + names,
                        discipline,
                        onSelect = { discipline = it },
                        alignStart = true,
                    ) { if (it.isEmpty()) "—" else label(it) }
                }
            }
            // Open on the sky like Setup: a gold title, hairlines between racers.
            if (programmed) {
                Text(
                    stringResource(R.string.training_programmed_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().dashedOutline(accentGold().copy(alpha = 0.6f)).padding(16.dp),
                )
            } else Column(Modifier.tourTarget(TourTarget.TrainingAttendance)) {
                SectionHeader(stringResource(R.string.training_attendance)) {
                    Text(stringResource(R.string.training_present_count, present.count { id -> racers.any { it.id == id } }, racers.size), color = accentGold())
                }
                if (racers.isEmpty()) {
                    ListItem(colors = transparentRow(), headlineContent = { Text(stringResource(R.string.squad_empty), color = MaterialTheme.colorScheme.onSurfaceVariant) })
                }
                val toggle: (Long, Boolean) -> Unit = { id, on -> present = if (on) present + id else present - id }
                FoldableSections(racers, counted = { it.id in present }) { AttendanceRow(it, it.id in present, toggle) }
            }
            } else SessionDetails(date, place, label(discipline), programmed, racers, present.toSet())
            // Videos of the racers at this session (each racer's own gallery folder). Not for programmed ones yet.
            if (!programmed) {
                val context = LocalContext.current
                var choosing by remember { mutableStateOf(false) }
                val videos by remember(trainingId) { trainingId?.let { dao.observeVideos(it) } ?: kotlinx.coroutines.flow.flowOf(emptyList()) }
                    .collectAsStateWithLifecycle(initialValue = emptyList())
                Column(Modifier.tourTarget(TourTarget.TrainingVideos)) {
                    SectionHeader(stringResource(R.string.racer_videos)) {
                        if (trainingId != null && racers.isNotEmpty()) {
                            TextButton(onClick = { choosing = true }) {
                                Icon(Icons.Filled.Videocam, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                                Text(stringResource(R.string.video_add))
                            }
                        }
                    }
                    when {
                        trainingId == null -> Text(stringResource(R.string.video_save_first), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(8.dp))
                        // One group per racer (squad order): their name, then their videos by time.
                        videos.isNotEmpty() -> {
                            val time = remember { DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()) }
                            val byRacer = videos.groupBy { it.racerId }
                            racers.filter { it.id in byRacer }.forEach { r ->
                                Text(r.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(start = 8.dp, top = 12.dp))
                                VideoRow(
                                    byRacer.getValue(r.id).map { v ->
                                        val at = java.time.Instant.ofEpochMilli(v.takenAt).atZone(java.time.ZoneId.systemDefault()).toLocalTime().format(time)
                                        VideoItem(v.id, v.uri, at, title = "${r.name} · ${date.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))} $at")
                                    },
                                    onPlay = { onPlayVideo(it.uri, it.title) },
                                    onDelete = { v -> scope.launch(NonCancellable) { dao.deleteVideo(v.key); deleteVideoFile(context, v.uri) } },
                                )
                            }
                        }
                    }
                }
                if (choosing && trainingId != null) {
                    FilmWhoDialog(racers, present.toSet(), onPick = { r -> choosing = false; onFilm(trainingId, r.id, r.name) }, onDismiss = { choosing = false })
                }
            }
            if (!editing) DetailNotes(stringResource(R.string.notes), notes)
            else OutlinedTextField(
                colors = alpineFieldColors(),
                value = notes,
                onValueChange = { notes = it },
                label = { Text(stringResource(R.string.notes)) },
                minLines = 3,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
            if (editing) Button(
                enabled = !done,
                onClick = ::save,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(saveLabel) }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = date.toPickerMillis())
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { day = pickerMillisToLocalDate(it).toEpochDay() }
                    showDatePicker = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.cancel)) } },
        ) { DatePicker(state = pickerState) }
    }
    if (confirmDelete && trainingId != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.training_delete_question)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    if (!done) { done = true; scope.launch(NonCancellable) { dao.delete(trainingId) }; onDone() }
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

/** One athlete in a session's attendance: tap the row to mark them present or absent. */
@Composable
private fun AttendanceRow(racer: Racer, here: Boolean, onToggle: (Long, Boolean) -> Unit) {
    // A faint wash of the mark's colour from the right, fading out to the left.
    val wash by animateColorAsState(if (here) presentColor() else absentColor(), label = "attendanceWash")
    ListItem(
        colors = transparentRow(),
        headlineContent = { Text(racer.name) },
        trailingContent = { AttendanceMark(here) },
        modifier = Modifier
            .drawBehind {
                // Only by the mark (the last 240dp), easing in so its far end has no visible edge.
                val from = size.width - 240.dp.toPx()
                val ramp = Brush.horizontalGradient(
                    0f to Color.Transparent,
                    0.35f to wash.copy(alpha = 0.015f),
                    0.65f to wash.copy(alpha = 0.05f),
                    0.85f to wash.copy(alpha = 0.1f),
                    1f to wash.copy(alpha = 0.14f),
                    startX = from,
                    endX = size.width,
                )
                drawRect(ramp, topLeft = Offset(from, 0f))
            }
            .toggleable(value = here, role = Role.Checkbox) { onToggle(racer.id, it) },
    )
}

/**
 * The athletes for a session or a race: flat when nobody has a section, otherwise one foldable group per section
 * (closed by default) whose header counts the [counted] ones. Each [row] gets a hairline under it.
 */
@Composable
internal fun FoldableSections(racers: List<Racer>, counted: (Racer) -> Boolean, row: @Composable (Racer) -> Unit) {
    val groups = racerSections(racers)
    if (groups == null) {
        racers.forEach { row(it); RowDivider() }
        return
    }
    // Folded by default: the user opens the groups they need.
    var open by rememberSaveable { mutableStateOf(listOf<String>()) }
    groups.forEach { (section, members) ->
        val isOpen = section in open
        Row(
            Modifier.fillMaxWidth().clickable { open = if (isOpen) open - section else open + section }.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(section.ifEmpty { stringResource(R.string.racers_no_section) }, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text("${members.count(counted)}/${members.size}", color = accentGold(), modifier = Modifier.padding(end = 8.dp))
            Icon(
                if (isOpen) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = stringResource(if (isOpen) R.string.collapse else R.string.expand),
            )
        }
        RowDivider()
        AnimatedVisibility(isOpen) {
            Column(Modifier.padding(start = 12.dp)) { members.forEach { row(it); RowDivider() } }
        }
    }
}

/**
 * A session to read: its discipline and day (planned, if ahead), how many came, where, and who came and who didn't,
 * by name.
 */
@Composable
private fun SessionDetails(date: LocalDate, place: String, discipline: String, programmed: Boolean, racers: List<Racer>, present: Set<Long>) {
    val locale = Locale.getDefault()
    DetailTitle(
        discipline.ifBlank { stringResource(R.string.training) },
        date.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", locale)).replaceFirstChar { it.titlecase(locale) },
        badge = if (programmed) stringResource(R.string.detail_planned) else null,
    )
    val came = racers.filter { it.id in present }
    val away = racers.filter { it.id !in present }
    if (!programmed) DetailTiles {
        DetailTile("${came.size}/${racers.size}", stringResource(R.string.detail_present), accentGold())
        DetailTile("${away.size}", stringResource(R.string.detail_absent))
    }
    Column {
        DetailFact(Icons.Filled.Place, stringResource(R.string.training_place), place)
        DetailFact(Icons.Filled.DownhillSkiing, stringResource(R.string.discipline_name), discipline)
    }
    if (programmed) {
        Text(stringResource(R.string.training_programmed_note), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    if (came.isNotEmpty()) DetailSection(stringResource(R.string.detail_who_came), "${came.size}") { NamePills(came.map { it.name }, strong = true) }
    if (away.isNotEmpty()) DetailSection(stringResource(R.string.detail_absent), "${away.size}") { NamePills(away.map { it.name }, strong = false) }
}
