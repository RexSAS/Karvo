package com.karvo.ui.racers

import com.karvo.ui.components.EditAction
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import android.Manifest
import androidx.compose.foundation.layout.Spacer
import com.karvo.domain.cupPoints
import com.karvo.domain.yearRanks
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.ui.res.pluralStringResource
import com.karvo.data.readPhotoGlyphs
import com.karvo.domain.ParsedRace
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.karvo.data.RaceOriginals
import com.karvo.data.RaceResult
import com.karvo.data.readGlyphs
import com.karvo.domain.RaceStatus
import com.karvo.domain.categoryKey
import com.karvo.domain.nameKey
import com.karvo.domain.squadKeys
import com.karvo.domain.parseRaceResults
import com.karvo.domain.sentenceCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.DownhillSkiing
import androidx.compose.material.icons.filled.Place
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
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.karvo.KarvoApp
import com.karvo.R
import com.karvo.data.MAX_RACER_NAME
import com.karvo.data.Race
import com.karvo.domain.pickerMillisToLocalDate
import com.karvo.domain.toPickerMillis
import com.karvo.ui.components.accentGold
import com.karvo.ui.settings.transparentRow
import com.karvo.ui.theme.alpineFieldColors
import com.karvo.ui.theme.headerFade
import com.karvo.ui.theme.underBars
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * A race: date, name, circuit, place, discipline, and its official results, imported from the PDF the organisers hand
 * out (everyone in it, the user's athletes in gold). [raceId] null = new.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RaceScreen(raceId: Long?, onDone: () -> Unit, onHome: () -> Unit = {}) {
    val container = (LocalContext.current.applicationContext as KarvoApp).container
    val dao = container.raceDao
    val racers by remember { container.racerDao.observeAll() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val disciplinesOrNull by remember { container.racerDao.observeDisciplines() }.collectAsStateWithLifecycle(initialValue = null)
    val places by remember { container.trainingDao.observePlaces() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val names by remember { dao.observeNames() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val circuits by remember { dao.observeCircuits() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val context = LocalContext.current
    val label = rememberDisciplineLabel()
    var loaded by rememberSaveable { mutableStateOf(raceId == null) }
    var day by rememberSaveable { mutableStateOf(LocalDate.now().toEpochDay()) }
    var name by rememberSaveable { mutableStateOf("") }
    var place by rememberSaveable { mutableStateOf("") }
    var discipline by rememberSaveable { mutableStateOf("") }
    var circuit by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    // An existing race opens to be looked at; the pencil makes it editable.
    var editing by rememberSaveable { mutableStateOf(raceId == null) }
    // shortcut: imported results are not kept across a rotation before saving (the fields above are); make them saveable if that bites.
    var results by remember { mutableStateOf(emptyList<RaceResult>()) }
    var importing by remember { mutableStateOf(false) }
    var importFailed by remember { mutableStateOf(false) }
    LaunchedEffect(raceId) {
        if (loaded || raceId == null) return@LaunchedEffect
        dao.get(raceId)?.let { r -> day = r.date.toEpochDay(); name = r.name; place = r.place; discipline = r.discipline; circuit = r.circuit; notes = r.notes }
        results = dao.resultsOf(raceId)
        loaded = true
    }
    val scope = rememberCoroutineScope()
    var showDatePicker by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(false) }
    val date = LocalDate.ofEpochDay(day)
    // What the results were read from: kept with the race on Save (a fresh import replaces it), shown by "Show original".
    var staged by remember { mutableStateOf<java.io.File?>(null) }
    val savedOriginals = remember(raceId) { raceId?.let { RaceOriginals.of(context, it) }.orEmpty() }
    val originals = staged?.let { RaceOriginals.files(it) } ?: savedOriginals
    var showOriginal by remember { mutableStateOf(false) }
    var replacing by remember { mutableStateOf(false) }
    // Results from a PDF or photos, read on a background thread from a copy of them ([stage]): they fill what's still
    // empty above and replace the results.
    fun import(stage: () -> java.io.File, read: suspend (java.io.File) -> ParsedRace?) {
        importing = true
        importFailed = false
        scope.launch {
            val (dir, parsed) = withContext(Dispatchers.IO) {
                val dir = runCatching { stage() }.getOrNull()
                val parsed = dir?.let { runCatching { read(it) }.getOrNull() }
                if (parsed == null) dir?.deleteRecursively()
                dir to parsed
            }
            importing = false
            if (parsed == null || dir == null) { importFailed = true; return@launch }
            staged?.deleteRecursively()
            staged = dir
            val title = sentenceCase(parsed.title)
            if (name.isBlank()) name = title
            if (circuit.isBlank()) circuit = title
            if (place.isBlank()) place = parsed.place
            parsed.date?.let { day = it.toEpochDay() }
            if (discipline.isBlank() && parsed.discipline.isNotBlank()) {
                // One of Setup's disciplines when it's the same word ("SLALOM SPECIALE" → "Slalom"), else as printed.
                val known = disciplinesOrNull.orEmpty().map { it.name }
                discipline = known.firstOrNull { categoryKey(parsed.discipline).startsWith(categoryKey(label(it))) } ?: sentenceCase(parsed.discipline)
            }
            results = parsed.results.map {
                RaceResult(raceId = 0, category = sentenceCase(it.category), position = it.position, bib = it.bib, name = it.name, year = it.year,
                    club = it.club, time = it.time, points = it.points, status = it.status.ordinal, note = it.note)
            }
        }
    }
    // Photos of the sheet, one per page in order, all read together.
    var pages by remember { mutableStateOf(emptyList<Uri>()) }
    fun readPages(list: List<Uri>) {
        pages = list
        import({ RaceOriginals.stage(context, photos = list) }) { dir ->
            parseRaceResults(readPhotoGlyphs(context, RaceOriginals.files(dir).map { Uri.fromFile(it) }), fromPhoto = true)
                ?.also { RaceOriginals.reorder(dir, it.pageOrder) } // "Show original" in the sheet's order
        }
    }
    val pickPdf = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pages = emptyList()
            import({ RaceOriginals.stage(context, pdf = uri) }) { dir -> RaceOriginals.files(dir).first().inputStream().use { parseRaceResults(readGlyphs(context, it)) } }
        }
    }
    val pickPhotos = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(MAX_PAGES)) { uris ->
        if (uris.isNotEmpty()) readPages(uris)
    }
    // Karvo's own sheet camera: shoot every page, Done reads them all. "Add pages" opens it again to add to them.
    var cameraOpen by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    val askCamera = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> if (granted) cameraOpen = true }
    fun openCamera(add: Boolean) {
        adding = add
        // A fresh sheet starts over: last time's page photos go.
        if (!add) java.io.File(context.cacheDir, "results").listFiles()?.forEach { it.delete() }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) cameraOpen = true
        else askCamera.launch(Manifest.permission.CAMERA)
    }
    fun save() {
        if (done) return
        done = true
        val race = Race(id = raceId ?: 0, date = date, name = name.trim(), place = place.trim(), discipline = discipline, circuit = circuit.trim(), notes = notes.trim())
        // NonCancellable so leaving right away doesn't drop the write.
        val keep = staged
        scope.launch(NonCancellable) {
            val id = dao.save(race, results)
            keep?.let { withContext(Dispatchers.IO) { RaceOriginals.keep(context, id, it) } }
        }
        onDone()
    }

    // The sheet camera covers the page (a layer, not a dialog: a dialog's window ran off the bottom of the screen).
    Box(Modifier.fillMaxSize()) {
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                modifier = Modifier.headerFade(),
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                title = { Text(stringResource(if (raceId == null) R.string.race_new else R.string.race)) },
                // Home only while looking: editing, it would drop the changes.
                navigationIcon = { if (editing) IconButton(onClick = onDone) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) } else BackAndHome(onDone, onHome) },
                actions = {
                    if (!editing) EditAction { editing = true }
                    else {
                        if (raceId != null) IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.race_delete)) }
                        TextButton(onClick = ::save, enabled = loaded && !done) { Text(stringResource(R.string.save), style = MaterialTheme.typography.titleMedium) }
                    }
                },
            )
        },
    ) { padding ->
        val disciplines = disciplinesOrNull ?: return@Scaffold
        if (!loaded) return@Scaffold
        Column(
            Modifier.imePadding().verticalScroll(rememberScrollState()).padding(underBars(padding)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          val mine = remember(racers) { racers.flatMapTo(HashSet()) { squadKeys(it.name) } }
          // To read: a summary; editing: the form. The results below are the same in both.
          if (!editing) RaceDetails(name, date, place, circuit, label(discipline), notes, results, mine)
          else Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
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
                Box(Modifier.matchParentSize().clickable { showDatePicker = true })
            }
            SuggestingField(name, { if (it.length <= MAX_RACE_NAME) name = it }, stringResource(R.string.race_name), names, placeholder = stringResource(R.string.race_name_hint))
            SuggestingField(circuit, { if (it.length <= MAX_RACE_NAME) circuit = it }, stringResource(R.string.race_circuit), circuits, placeholder = stringResource(R.string.race_circuit_hint))
            SuggestingField(place, { place = it }, stringResource(R.string.training_place), places)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.discipline_name), style = MaterialTheme.typography.labelLarge)
                val all = disciplines.map { it.name } + listOfNotNull(discipline.takeIf { it.isNotEmpty() && disciplines.none { d -> d.name == it } })
                if (all.isEmpty()) {
                    Text(stringResource(R.string.training_no_disciplines), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Wheel(listOf("") + all, discipline, onSelect = { discipline = it }, alignStart = true) { if (it.isEmpty()) "—" else label(it) }
                }
            }
            OutlinedTextField(
                colors = alpineFieldColors(),
                value = notes,
                onValueChange = { notes = it },
                label = { Text(stringResource(R.string.notes)) },
                minLines = 3,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
          }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(stringResource(R.string.race_results)) {
                    if (results.isNotEmpty()) Text("${results.size}", color = accentGold())
                }
                val fromPdf = { pickPdf.launch(arrayOf("application/pdf")) }
                val fromGallery = { pickPhotos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                val fromCamera = { openCamera(add = false) }
                if (results.isEmpty() && editing) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ImportButton(Icons.Filled.PictureAsPdf, stringResource(R.string.race_from_pdf), !importing, fromPdf)
                    ImportButton(Icons.Filled.PhotoLibrary, stringResource(R.string.race_from_gallery), !importing, fromGallery)
                    ImportButton(Icons.Filled.PhotoCamera, stringResource(R.string.race_from_camera), !importing, fromCamera)
                } else if (results.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Results in: look at what they were read from, or (editing) read them again from something else.
                    ImportButton(Icons.Filled.Description, stringResource(R.string.race_show_original), !importing && originals.isNotEmpty()) { showOriginal = true }
                    if (editing) ImportButton(Icons.Filled.Refresh, stringResource(R.string.race_replace), !importing) { replacing = true }
                }
                if (replacing) AlertDialog(
                    onDismissRequest = { replacing = false },
                    title = { Text(stringResource(R.string.race_replace_title)) },
                    text = {
                        Column {
                            listOf(
                                Triple(Icons.Filled.PictureAsPdf, R.string.race_from_pdf, fromPdf),
                                Triple(Icons.Filled.PhotoLibrary, R.string.race_from_gallery, fromGallery),
                                Triple(Icons.Filled.PhotoCamera, R.string.race_from_camera, fromCamera),
                            ).forEach { (icon, label, go) ->
                                ListItem(
                                    colors = transparentRow(),
                                    leadingContent = { Icon(icon, contentDescription = null, tint = accentGold()) },
                                    headlineContent = { Text(stringResource(label)) },
                                    modifier = Modifier.clickable { replacing = false; go() },
                                )
                            }
                        }
                    },
                    confirmButton = {},
                    dismissButton = { TextButton(onClick = { replacing = false }) { Text(stringResource(R.string.cancel)) } },
                )
                if (importing) Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text(stringResource(R.string.race_reading), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 8.dp))
                }
                // Read from photos: how many pages, and more to add if one was missed.
                if (pages.isNotEmpty() && !importing && editing) Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(pluralStringResource(R.plurals.race_pages, pages.size, pages.size), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    TextButton(onClick = { openCamera(add = true) }, enabled = pages.size < MAX_PAGES) {
                        Icon(Icons.Filled.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(stringResource(R.string.race_next_page), modifier = Modifier.padding(start = 6.dp))
                    }
                }
                if (pages.isNotEmpty() && results.isNotEmpty() && !importing) {
                    Text(stringResource(R.string.race_photo_check), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (importFailed) Text(stringResource(R.string.race_import_failed), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                if (results.isEmpty() && !importFailed && editing) Text(stringResource(R.string.race_import_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                ResultsByCategory(results, mine = mine)
            }
            if (editing) Button(enabled = !done, onClick = ::save, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.save)) }
        }
    }
    if (cameraOpen) {
        SheetCamera(
            maxPages = MAX_PAGES - if (adding) pages.size else 0,
            onDone = { shots -> cameraOpen = false; readPages((if (adding) pages else emptyList()) + shots) },
            onCancel = { cameraOpen = false },
        )
    }
    if (showOriginal) OriginalViewer(originals, onClose = { showOriginal = false })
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
    if (confirmDelete && raceId != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.race_delete_question)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    if (!done) {
                        done = true
                        scope.launch(NonCancellable) { dao.delete(raceId); withContext(Dispatchers.IO) { RaceOriginals.delete(context, raceId) } }
                        onDone()
                    }
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

private const val MAX_RACE_NAME = 60
private const val MAX_PAGES = 12

@Composable
private fun RowScope.ImportButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, enabled = enabled, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null)
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}

/** A race's results, one foldable group per category; groups with one of the user's athletes start open. */
@Composable
private fun ResultsByCategory(results: List<RaceResult>, mine: Set<String>) {
    results.groupBy { it.category }.forEach { (category, rows) ->
        val ours = rows.count { nameKey(it.name) in mine }
        FoldGroup(category, if (ours > 0) "$ours · ${rows.size}" else "${rows.size}", startOpen = ours > 0) {
            // A column per birth year: each racer's placing among their year, with the cup table's points for it.
            val years = categoryYears(rows.mapNotNull { it.year })
            val cells = remember(rows) {
                val byRow = HashMap<Int, Pair<Int?, Int?>>()
                years.forEach { y ->
                    val ofYear = rows.indices.filter { rows[it].year == y }
                    ofYear.zip(yearRanks(ofYear.map { rows[it].position })).forEach { (i, rank) -> byRow[i] = rank to cupPoints(rank) }
                }
                byRow
            }
            YearHeader(years)
            rows.forEachIndexed { i, r ->
                ResultRow(
                    lead = r.position?.toString() ?: statusLabel(r.status),
                    name = r.name,
                    detail = listOfNotNull(r.club.takeIf { it.isNotBlank() }, r.year?.toString(), r.note.takeIf { it.isNotBlank() }).joinToString(" · "),
                    value = r.time,
                    extra = r.points?.let { if (years.isEmpty()) "$it pt" else "$it" },
                    highlight = nameKey(r.name) in mine,
                    years = years,
                    yearCell = r.year?.let { y -> cells[i]?.let { y to it } },
                )
                RowDivider()
            }
        }
    }
}

/** A category's birth years, oldest first; none when there's only one (its column would repeat the overall). */
internal fun categoryYears(years: List<Int>): List<Int> = years.distinct().sorted().takeIf { it.size >= 2 }.orEmpty()

private val TOTAL_WIDTH = 64.dp
private val YEAR_WIDTH = 46.dp
/** The "pt" closing a row with year columns: their points are bare numbers, the unit said once at the end. */
private val UNIT_WIDTH = 22.dp

/** The labels over a category's columns: overall, then each year. */
@Composable
internal fun YearHeader(years: List<Int>) {
    if (years.isEmpty()) return
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Spacer(Modifier.weight(1f))
        val style = MaterialTheme.typography.labelMedium
        Text(stringResource(R.string.race_total), style = style, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.width(TOTAL_WIDTH))
        years.forEach { Text("$it", style = style, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.width(YEAR_WIDTH)) }
        Spacer(Modifier.width(UNIT_WIDTH))
    }
}

/** "DNF", "DSQ", "DNS" (in Italian "RIT", "SQ", "NP") for a [RaceStatus] ordinal; empty for a finisher. */
@Composable
internal fun statusLabel(status: Int): String = when (RaceStatus.entries.getOrNull(status)) {
    RaceStatus.DidNotStart -> stringResource(R.string.race_dns)
    RaceStatus.DidNotFinish -> stringResource(R.string.race_dnf)
    RaceStatus.Disqualified -> stringResource(R.string.race_dsq)
    else -> ""
}

/** A foldable group: title, a count in gold, and its rows; open or closed is kept per title. */
@Composable
internal fun FoldGroup(title: String, count: String, startOpen: Boolean, content: @Composable () -> Unit) {
    var open by rememberSaveable(title) { mutableStateOf(startOpen) }
    Row(
        Modifier.fillMaxWidth().clickable { open = !open }.padding(horizontal = 8.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        Text(count, color = accentGold(), modifier = Modifier.padding(end = 8.dp))
        Icon(if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = stringResource(if (open) R.string.collapse else R.string.expand))
    }
    RowDivider()
    AnimatedVisibility(open) { Column { content() } }
}

/** One line of a results list or standings: placing, name (gold for the user's athletes), detail, and the time or points on the right. */
@Composable
internal fun ResultRow(
    lead: String,
    name: String,
    detail: String,
    value: String,
    extra: String?,
    highlight: Boolean,
    years: List<Int> = emptyList(),
    yearCell: Pair<Int, Pair<Int?, Int?>>? = null,
    onClick: (() -> Unit)? = null,
) {
    val gold = accentGold()
    Row(
        Modifier.fillMaxWidth().then(if (highlight) Modifier.background(gold.copy(alpha = 0.12f), RoundedCornerShape(8.dp)) else Modifier)
            .then(if (onClick != null) Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick) else Modifier).padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(lead, style = MaterialTheme.typography.titleMedium, color = if (highlight) gold else MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.width(36.dp))
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(name, style = MaterialTheme.typography.bodyLarge, fontWeight = if (highlight) FontWeight.SemiBold else null, color = if (highlight) gold else Color.Unspecified)
            if (detail.isNotEmpty()) Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column(horizontalAlignment = Alignment.End, modifier = if (years.isEmpty()) Modifier else Modifier.width(TOTAL_WIDTH)) {
            if (value.isNotEmpty()) Text(value, style = MaterialTheme.typography.bodyLarge)
            extra?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = gold) }
        }
        // The year columns: placing among the year and its points, in the racer's own year only.
        years.forEach { y ->
            val (rank, points) = yearCell?.takeIf { it.first == y }?.second ?: (null to null)
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(YEAR_WIDTH)) {
                rank?.let { Text("$it°", style = MaterialTheme.typography.bodyLarge) }
                points?.let { Text("$it", style = MaterialTheme.typography.bodySmall, color = gold) }
            }
        }
        // On the points' line (the bottom one), in their gold.
        if (years.isNotEmpty()) Text("pt", style = MaterialTheme.typography.bodySmall, color = gold, textAlign = TextAlign.End, modifier = Modifier.width(UNIT_WIDTH).align(Alignment.Bottom))
    }
}

/** A text field that suggests what was typed before (as a session's place does). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SuggestingField(value: String, onChange: (String) -> Unit, label: String, past: List<String>, placeholder: String? = null) {
    var menu by remember { mutableStateOf(false) }
    val suggestions = placeSuggestions(past, value)
    ExposedDropdownMenuBox(expanded = menu && suggestions.isNotEmpty(), onExpandedChange = { menu = it }) {
        OutlinedTextField(
            colors = alpineFieldColors(),
            value = value,
            onValueChange = { onChange(it); menu = true },
            label = { Text(label) },
            placeholder = placeholder?.let { { Text(it) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryEditable).fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = menu && suggestions.isNotEmpty(), onDismissRequest = { menu = false }) {
            suggestions.forEach { p -> DropdownMenuItem(text = { Text(p) }, onClick = { onChange(p); menu = false }) }
        }
    }
}

/**
 * A race to read: its name and day, how many raced and how many of them are the user's, the best placing among
 * those, where and in which circuit, then the user's athletes' own results gathered up top, and the notes.
 */
@Composable
private fun RaceDetails(
    name: String,
    date: LocalDate,
    place: String,
    circuit: String,
    discipline: String,
    notes: String,
    results: List<RaceResult>,
    mine: Set<String>,
) {
    val locale = Locale.getDefault()
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        DetailTitle(
            name.ifBlank { discipline.ifBlank { stringResource(R.string.race) } },
            date.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", locale)).replaceFirstChar { it.titlecase(locale) },
        )
        val ours = results.filter { nameKey(it.name) in mine }
        if (results.isNotEmpty()) DetailTiles {
            DetailTile("${results.size}", stringResource(R.string.detail_racers))
            DetailTile("${ours.size}", stringResource(R.string.detail_yours), accentGold())
            DetailTile(ours.mapNotNull { it.position }.minOrNull()?.let { "$it°" } ?: "—", stringResource(R.string.detail_best))
        }
        Column {
            DetailFact(Icons.Filled.Place, stringResource(R.string.training_place), place)
            DetailFact(Icons.Filled.EmojiEvents, stringResource(R.string.race_circuit), circuit)
            DetailFact(Icons.Filled.DownhillSkiing, stringResource(R.string.discipline_name), discipline)
        }
        if (ours.isNotEmpty()) DetailSection(stringResource(R.string.detail_your_athletes), "${ours.size}") {
            Column {
                ours.sortedWith(compareBy({ it.position ?: Int.MAX_VALUE }, { it.name })).forEach { r ->
                    ResultRow(
                        lead = r.position?.toString() ?: statusLabel(r.status),
                        name = r.name,
                        detail = listOfNotNull(r.category, r.note.takeIf { it.isNotBlank() }).joinToString(" · "),
                        value = r.time,
                        extra = r.points?.let { "$it pt" },
                        highlight = true,
                    )
                    RowDivider()
                }
            }
        }
        DetailNotes(stringResource(R.string.notes), notes)
    }
}
