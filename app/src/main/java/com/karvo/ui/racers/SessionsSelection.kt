package com.karvo.ui.racers

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.karvo.R
import com.karvo.data.Attendance
import com.karvo.data.Racer
import com.karvo.ui.settings.transparentRow
import com.karvo.ui.theme.alpineFieldColors

/** Whether [racer] was at all of [ids] (true), none (false), or only some (null). */
internal fun commonAttendance(rows: List<Attendance>, ids: Set<Long>, racer: Long): Boolean? {
    val at = rows.count { it.racerId == racer && it.trainingId in ids }
    return when (at) { ids.size -> true; 0 -> false; else -> null }
}

/** Tapping a racer in the mass edit: present ↔ absent, and back to "as it is" when the sessions started mixed. */
internal fun nextMark(current: Boolean?, start: Boolean?): Boolean? = when (current) {
    null -> true
    true -> false
    false -> if (start == null) null else true
}

/** The value all [values] share, or "" when they differ. */
internal fun common(values: List<String>): String = values.distinct().singleOrNull().orEmpty()

@Composable
internal fun DeleteSessionsDialog(count: Int, onDismiss: () -> Unit, races: Boolean = false, onDelete: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(pluralStringResource(if (races) R.plurals.delete_races_question else R.plurals.delete_trainings_question, count, count)) },
    confirmButton = { TextButton(onClick = onDelete) { Text(stringResource(R.string.delete)) } },
    dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
)

/**
 * One place (or, with [title] and [label], a circuit) for every selected session or race; [start] is the one they
 * share, if any. Past ones are suggested.
 */
@Composable
internal fun PlaceDialog(
    start: String,
    places: List<String>,
    onDismiss: () -> Unit,
    title: String = stringResource(R.string.training_change_place),
    label: String = stringResource(R.string.training_place),
    onSave: (String) -> Unit,
) {
    var place by remember { mutableStateOf(start) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedTextField(
                    colors = alpineFieldColors(),
                    value = place,
                    onValueChange = { place = it },
                    label = { Text(label) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )
                placeSuggestions(places, place).forEach { p ->
                    ListItem(colors = transparentRow(), headlineContent = { Text(p) }, modifier = Modifier.clickable { place = p })
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(place.trim()) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** One discipline for every selected session, on the same wheel as a training; "—" clears it. */
@Composable
internal fun SessionsDisciplineDialog(start: String, names: List<String>, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var discipline by remember { mutableStateOf(start) }
    val label = rememberDisciplineLabel()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.training_change_discipline)) },
        text = { Wheel(listOf("") + names, discipline, onSelect = { discipline = it }, alignStart = true) { if (it.isEmpty()) "—" else label(it) } },
        confirmButton = { TextButton(onClick = { onSave(discipline) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/**
 * Attendance for every selected session: each racer starts green if at all of them, red if at none, grey if mixed.
 * Saving sets green ones present and red ones absent everywhere; grey ones stay as each session had them.
 */
@Composable
internal fun AttendanceDialog(
    racers: List<Racer>,
    ids: Set<Long>,
    load: suspend () -> List<Attendance>,
    onDismiss: () -> Unit,
    onSave: (present: List<Long>, absent: List<Long>) -> Unit,
) {
    var start by remember { mutableStateOf<Map<Long, Boolean?>?>(null) }
    var marks by remember { mutableStateOf(emptyMap<Long, Boolean?>()) }
    LaunchedEffect(Unit) {
        val rows = load()
        start = racers.associate { it.id to commonAttendance(rows, ids, it.id) }
        marks = start!!
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.training_change_attendance)) },
        text = {
            val from = start ?: return@AlertDialog
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.training_attendance_mixed_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(racers, key = { it.id }) { racer ->
                        val mark = marks[racer.id]
                        ListItem(
                            colors = transparentRow(),
                            headlineContent = { Text(racer.name) },
                            trailingContent = { AttendanceMark(mark) },
                            modifier = Modifier.clickable(role = Role.Button) { marks = marks + (racer.id to nextMark(mark, from[racer.id])) },
                        )
                        RowDivider()
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = start != null, onClick = {
                onSave(marks.filterValues { it == true }.keys.toList(), marks.filterValues { it == false }.keys.toList())
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
