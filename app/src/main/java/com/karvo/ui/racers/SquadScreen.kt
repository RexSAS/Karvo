package com.karvo.ui.racers

import com.karvo.onboarding.TourTarget
import com.karvo.onboarding.tourTarget
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import kotlin.math.abs
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Checkbox
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.karvo.KarvoApp
import com.karvo.R
import com.karvo.data.MAX_RACER_NAME
import com.karvo.data.Discipline
import com.karvo.data.Racer
import com.karvo.ui.settings.transparentRow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.sp
import com.karvo.ui.components.accentGold
import com.karvo.ui.theme.alpineFieldColors
import com.karvo.ui.theme.headerFade
import com.karvo.ui.theme.underBars
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import java.time.Year

/** Squad: the Racers section's own settings page, where the user keeps their racers (name, birth year, notes). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SquadScreen(onBack: () -> Unit) {
    val container = (LocalContext.current.applicationContext as KarvoApp).container
    val dao = container.racerDao
    val realRacers by remember { dao.observeAll() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val realDisciplines by remember { dao.observeDisciplines() }.collectAsStateWithLifecycle(initialValue = emptyList())
    // During the Racers tour on an empty page: the example squad (the tour blocks taps, nothing is saved).
    val sample by remember { container.racersTourSample }.collectAsStateWithLifecycle(initialValue = null)
    val racers = sample?.racers ?: realRacers
    val disciplines = sample?.disciplines ?: realDisciplines
    val scope = rememberCoroutineScope()
    // NonCancellable: leaving the page right after Save or Delete must not drop the write.
    val write: (suspend () -> Unit) -> Unit = { block -> scope.launch(NonCancellable) { block() } }
    var editing by remember { mutableStateOf<Racer?>(null) }
    var editingDiscipline by remember { mutableStateOf<Discipline?>(null) }
    val label = rememberDisciplineLabel()
    var deleting by remember { mutableStateOf<Pair<String, suspend () -> Unit>?>(null) }
    // Hold an athlete to select them, tap others to add them, then put them all in a section at once.
    var selectedIds by rememberSaveable { mutableStateOf(emptySet<Long>()) }
    val selecting = selectedIds.isNotEmpty()
    var pickingSection by remember { mutableStateOf(false) }
    var renamingSection by remember { mutableStateOf<String?>(null) }
    BackHandler(enabled = selecting) { selectedIds = emptySet() }
    Scaffold(
        containerColor = Color.Transparent, // the alpine backdrop shows through
        topBar = {
            CenterAlignedTopAppBar(
                modifier = Modifier.headerFade(),
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent),
                title = { Text(stringResource(R.string.racers_setup)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) }
                },
            )
        },
    ) { padding ->
        // Two halves, each scrolling on its own: the racers on top, the disciplines below.
        Column(
            Modifier.fillMaxSize().padding(underBars(padding, extra = 16.dp, around = 16.dp)),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            HalfList(
                title = stringResource(R.string.squad_members),
                empty = stringResource(R.string.squad_empty),
                add = stringResource(R.string.racer_add),
                items = racers,
                key = { it.id },
                name = { it.name },
                info = { racerInfo(it) },
                onEdit = { editing = it },
                onDelete = { r -> deleting = r.name to { dao.delete(r.id) } },
                onAdd = { editing = Racer(name = "") },
                tourAt = TourTarget.SetupRacers,
                groups = racerSections(racers),
                onGroup = { renamingSection = it },
                selection = Selection(
                    isSelected = { it.id in selectedIds },
                    count = racers.count { it.id in selectedIds },
                    onToggle = { r -> selectedIds = if (r.id in selectedIds) selectedIds - r.id else selectedIds + r.id },
                    onClear = { selectedIds = emptySet() },
                    actions = {
                        TextButton(onClick = { pickingSection = true }) { Text(stringResource(R.string.racer_section), color = accentGold()) }
                    },
                ),
            )
            HalfList(
                title = stringResource(R.string.disciplines),
                empty = stringResource(R.string.disciplines_empty),
                add = stringResource(R.string.discipline_add),
                items = disciplines,
                key = { it.id },
                name = { label(it.name) },
                info = { null },
                onEdit = { editingDiscipline = it },
                onDelete = { d -> deleting = label(d.name) to { dao.deleteDiscipline(d.id) } },
                onAdd = { editingDiscipline = Discipline(name = "") },
                tourAt = TourTarget.SetupDisciplines,
            )
        }
    }

    editing?.let { racer ->
        RacerDialog(racer, onDismiss = { editing = null }, onSave = { saved ->
            write {
                dao.save(saved)
                // Renamed: their gallery folder follows (Movies/Karvo Racers/<name>/).
                if (racer.id != 0L && saved.name != racer.name) {
                    val videos = container.trainingDao.videosOf(racer.id)
                    val moved = container.momentStore.moveRacerVideos(videos.map { android.net.Uri.parse(it.uri) }, saved.name)
                    videos.forEach { v -> moved[android.net.Uri.parse(v.uri)]?.let { container.trainingDao.setVideoUri(v.id, it.toString()) } }
                }
            }
            editing = null
        })
    }
    if (pickingSection && selecting) {
        val chosen = racers.filter { it.id in selectedIds }
        SectionDialog(
            start = chosen.map { it.section.trim() }.distinct().singleOrNull(),
            sections = sectionNames(racers),
            onDismiss = { pickingSection = false },
            onSave = { section ->
                val ids = chosen.map { it.id }
                write { dao.setSection(ids, section) }
                pickingSection = false
                selectedIds = emptySet()
            },
        )
    }
    renamingSection?.let { old ->
        RenameSectionDialog(old, onDismiss = { renamingSection = null }, onSave = { typed ->
            val (inIt, others) = racers.partition { it.section.trim() == old }
            write { dao.setSection(inIt.map { it.id }, sectionNamed(sectionNames(others), typed)) }
            renamingSection = null
        })
    }
    editingDiscipline?.let { d ->
        DisciplineDialog(d.copy(name = label(d.name)), onDismiss = { editingDiscipline = null }, onSave = { write { dao.saveDiscipline(it) }; editingDiscipline = null })
    }
    deleting?.let { (name, delete) ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.squad_delete_question, name)) },
            confirmButton = { TextButton(onClick = { write(delete); deleting = null }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

/** The Racers section's titles (Setup's halves, a training's attendance): gold, uppercase, over a thin gold line. */
@Composable
internal fun SectionHeader(title: String, trailing: @Composable () -> Unit) {
    ListItem(
        colors = transparentRow(),
        headlineContent = { Text(title.uppercase(), style = MaterialTheme.typography.labelLarge, letterSpacing = 1.5.sp, color = accentGold()) },
        trailingContent = trailing,
    )
    HorizontalDivider(color = accentGold().copy(alpha = 0.25f))
}

/** A section's name over a gold line, dividing Setup's athletes; "" = those with no section. A tap renames it, unless [onRename] is null. */
@Composable
private fun GroupDivider(section: String, onRename: (() -> Unit)?) {
    Row(
        Modifier.fillMaxWidth()
            .then(if (onRename == null) Modifier else Modifier.clickable(onClickLabel = stringResource(R.string.racer_section_rename), role = Role.Button, onClick = onRename).heightIn(min = 48.dp))
            .padding(start = 16.dp, top = 14.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(section.ifEmpty { stringResource(R.string.racers_no_section) }, style = MaterialTheme.typography.labelMedium, color = accentGold())
        if (onRename != null) Icon(Icons.Filled.Edit, contentDescription = null, tint = accentGold(), modifier = Modifier.size(14.dp))
    }
    HorizontalDivider(color = accentGold().copy(alpha = 0.4f))
}

/** Hairline between rows in the Racers section. */
@Composable
internal fun RowDivider() = HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

/** Half of the Setup page, open on the sky (no card): a gold title with an add button, then its own scrolling list split by hairlines, each row with an edit/delete menu. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun <T> ColumnScope.HalfList(
    title: String,
    empty: String,
    add: String,
    items: List<T>,
    key: (T) -> Any,
    name: (T) -> String,
    info: @Composable (T) -> String?,
    onEdit: (T) -> Unit,
    onDelete: (T) -> Unit,
    onAdd: () -> Unit,
    tourAt: TourTarget? = null,
    selection: Selection<T>? = null,
    /** Shown in these groups, each under its own divider; null = one plain list. */
    groups: List<Pair<String, List<T>>>? = null,
    /** A tap on a group's name; not for "" and not while selecting. */
    onGroup: (String) -> Unit = {},
) {
    val selecting = selection != null && selection.count > 0
    Column(Modifier.fillMaxWidth().weight(1f).then(if (tourAt != null) Modifier.tourTarget(tourAt) else Modifier)) {
        if (selecting) SectionHeader(pluralStringResource(R.plurals.selected_count, selection!!.count, selection.count)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                selection.actions()
                IconButton(onClick = selection.onClear) { Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.clear_selection)) }
            }
        } else SectionHeader(title) { IconButton(onClick = onAdd) { Icon(Icons.Filled.Add, contentDescription = add, tint = accentGold()) } }
        val listState = rememberLazyListState()
        LazyColumn(Modifier.fillMaxWidth().weight(1f).scrollFade(listState), state = listState) {
            if (items.isEmpty()) item { ListItem(colors = transparentRow(), headlineContent = { Text(empty, color = MaterialTheme.colorScheme.onSurfaceVariant) }) }
            val row: @Composable (T) -> Unit = { item ->
                var menuOpen by remember { mutableStateOf(false) }
                val on = selection?.isSelected?.invoke(item) == true
                val wash by animateColorAsState(if (on) accentGold().copy(alpha = 0.14f) else Color.Transparent, label = "selected")
                ListItem(
                    colors = transparentRow(),
                    headlineContent = { Text(name(item)) },
                    supportingContent = info(item)?.let { text -> { Text(text, maxLines = 2, overflow = TextOverflow.Ellipsis) } },
                    trailingContent = {
                        if (selecting) Checkbox(checked = on, onCheckedChange = null) else Box {
                            IconButton(onClick = { menuOpen = true }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.racer_options, name(item)))
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(text = { Text(stringResource(R.string.edit)) }, onClick = { menuOpen = false; onEdit(item) })
                                DropdownMenuItem(text = { Text(stringResource(R.string.delete)) }, onClick = { menuOpen = false; onDelete(item) })
                            }
                        }
                    },
                    modifier = Modifier.background(wash, RoundedCornerShape(12.dp)).then(
                        if (selection == null) Modifier.clickable { onEdit(item) }
                        else Modifier.combinedClickable(
                            onClick = { if (selecting) selection.onToggle(item) else onEdit(item) },
                            onLongClick = { selection.onToggle(item) },
                        ),
                    ),
                )
                RowDivider()
            }
            if (groups == null) items(items, key = key) { row(it) }
            else groups.forEach { (group, members) ->
                item(key = "group:$group") { GroupDivider(group, onRename = if (selecting || group.isEmpty()) null else ({ onGroup(group) })) }
                items(members, key = key) { row(it) }
            }
        }
    }
}

/** Hold-to-select on a [HalfList]: what's selected, and the actions shown in its header while selecting. */
private class Selection<T>(
    val isSelected: (T) -> Boolean,
    val count: Int,
    val onToggle: (T) -> Unit,
    val onClear: () -> Unit,
    val actions: @Composable () -> Unit,
)

/** Puts the selected athletes in a section: one already in use, a new one typed here, or none. [start] is the one they share, null if they're in different ones: nothing is chosen for them then. */
@Composable
private fun SectionDialog(start: String?, sections: List<String>, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var section by remember { mutableStateOf(start) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.racer_section)) },
        text = {
            Column {
                (listOf("") + sections).forEach { s ->
                    ListItem(
                        colors = transparentRow(),
                        leadingContent = { RadioButton(selected = section?.trim().equals(s, ignoreCase = true), onClick = null) },
                        headlineContent = { Text(s.ifEmpty { stringResource(R.string.racers_no_section) }) },
                        modifier = Modifier.selectable(selected = section?.trim().equals(s, ignoreCase = true), role = Role.RadioButton) { section = s },
                    )
                }
                OutlinedTextField(
                    colors = alpineFieldColors(),
                    // Typing a name that's not in the list makes a new section.
                    value = section?.takeIf { typed -> sections.none { it.equals(typed.trim(), ignoreCase = true) } }.orEmpty(),
                    // Emptied again: back to where it started, not to "No section".
                    onValueChange = { if (it.length <= MAX_RACER_NAME) section = it.ifBlank { start } },
                    label = { Text(stringResource(R.string.racer_section_new)) },
                    placeholder = { Text(stringResource(R.string.racer_section_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
            }
        },
        confirmButton = {
            TextButton(enabled = section != null, onClick = { section?.let { onSave(sectionNamed(sections, it)) } }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** A section's name, changed for all its athletes; the name of another section joins the two. */
@Composable
private fun RenameSectionDialog(old: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by remember { mutableStateOf(old) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.racer_section_rename)) },
        text = {
            OutlinedTextField(
                colors = alpineFieldColors(),
                value = name,
                onValueChange = { if (it.length <= MAX_RACER_NAME) name = it },
                label = { Text(stringResource(R.string.racer_section)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = { onSave(name) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Fades the top edge only when there's more above, the bottom only when there's more below; the fades ease in and out. */
@Composable
private fun Modifier.scrollFade(state: LazyListState): Modifier {
    val top by animateFloatAsState(if (state.canScrollBackward) 1f else 0f, label = "fadeTop")
    val bottom by animateFloatAsState(if (state.canScrollForward) 1f else 0f, label = "fadeBottom")
    return graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        val edge = 32.dp.toPx()
        if (top > 0f) drawRect(Brush.verticalGradient(0f to Color.Black.copy(alpha = 1f - top), 1f to Color.Black, endY = edge), size = Size(size.width, edge), blendMode = BlendMode.DstIn)
        if (bottom > 0f) drawRect(
            Brush.verticalGradient(0f to Color.Black, 1f to Color.Black.copy(alpha = 1f - bottom), startY = size.height - edge, endY = size.height),
            topLeft = Offset(0f, size.height - edge),
            size = Size(size.width, edge),
            blendMode = BlendMode.DstIn,
        )
    }
}

@Composable
private fun DisciplineDialog(discipline: Discipline, onDismiss: () -> Unit, onSave: (Discipline) -> Unit) {
    var name by remember { mutableStateOf(discipline.name) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (discipline.id == 0L) R.string.discipline_add else R.string.discipline_edit)) },
        text = {
            OutlinedTextField(
                colors = alpineFieldColors(),
                value = name,
                // " - " becomes the " · " the default disciplines use (same length: the cursor stays put).
                onValueChange = { if (it.length <= MAX_RACER_NAME) name = it.replace(" - ", " · ") },
                label = { Text(stringResource(R.string.discipline_name)) },
                placeholder = { Text(stringResource(R.string.discipline_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = { onSave(discipline.copy(name = name.trim())) }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/**
 * The athletes by section for a session's attendance: sections A→Z, those with none last (under ""). Null when
 * nobody has a section: the list stays flat.
 */
internal fun racerSections(racers: List<Racer>): List<Pair<String, List<Racer>>>? {
    if (racers.all { it.section.isBlank() }) return null
    return racers.groupBy { it.section.trim() }.toList().sortedWith(compareBy({ it.first.isEmpty() }, { it.first.lowercase() }))
}

/** Sections already in use, A→Z, to pick from when editing an athlete. */
internal fun sectionNames(racers: List<Racer>): List<String> =
    racers.map { it.section.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }.sortedBy { it.lowercase() }

/** A typed section name; one of [sections], whatever its capitals, keeps its own spelling. */
internal fun sectionNamed(sections: List<String>, typed: String): String =
    sections.firstOrNull { it.equals(typed.trim(), ignoreCase = true) } ?: typed.trim()

/** "Born 2012 · notes", or null when there's nothing to say. */
@Composable
internal fun racerInfo(racer: Racer): String? =
    listOfNotNull(racer.birthYear?.let { stringResource(R.string.racer_born, it) }, racer.notes.takeIf { it.isNotBlank() })
        .joinToString(" · ").ifEmpty { null }

/** Birth years a racer can have: "—" (not set) on top, then this year down to [FIRST_BIRTH_YEAR]. */
internal fun birthYears(now: Int = Year.now().value): List<Int?> = listOf(null) + (now downTo FIRST_BIRTH_YEAR)
internal const val FIRST_BIRTH_YEAR = 1930

@Composable
private fun RacerDialog(racer: Racer, onDismiss: () -> Unit, onSave: (Racer) -> Unit) {
    var name by remember { mutableStateOf(racer.name) }
    var year by remember { mutableStateOf(racer.birthYear) }
    var notes by remember { mutableStateOf(racer.notes) }
    val valid = name.isNotBlank()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (racer.id == 0L) R.string.racer_add else R.string.racer_edit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    colors = alpineFieldColors(),
                    value = name,
                    onValueChange = { if (it.length <= MAX_RACER_NAME) name = it },
                    label = { Text(stringResource(R.string.racer_name)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(stringResource(R.string.racer_birth_year), style = MaterialTheme.typography.labelLarge)
                Wheel(remember { birthYears() }, year, onSelect = { year = it }) { it?.toString() ?: "—" }
                OutlinedTextField(
                    colors = alpineFieldColors(),
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(R.string.racer_notes)) },
                    placeholder = { Text(stringResource(R.string.racer_notes_hint)) },
                    minLines = 2,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = { onSave(racer.copy(name = name.trim(), birthYear = year, notes = notes.trim())) }) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
