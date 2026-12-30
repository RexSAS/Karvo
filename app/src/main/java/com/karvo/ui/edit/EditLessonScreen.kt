package com.karvo.ui.edit

import androidx.compose.runtime.saveable.rememberSaveable
import com.karvo.ui.components.EditAction
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.runtime.LaunchedEffect
import com.karvo.ui.theme.underBars
import com.karvo.ui.theme.headerFade
import androidx.compose.ui.res.stringResource
import com.karvo.R
import com.karvo.ui.messageRes
import com.karvo.ui.theme.alpineFieldColors
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import com.karvo.ui.settings.RateDot
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import com.karvo.domain.MAX_DURATION_MINUTES
import com.karvo.domain.formatDuration
import androidx.compose.material.icons.Icons
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.material.icons.filled.Person
import com.karvo.ui.components.accentGold
import com.karvo.ui.components.DetailNotes
import com.karvo.ui.components.DetailFact
import com.karvo.ui.components.DetailTile
import com.karvo.ui.components.DetailTiles
import com.karvo.ui.components.DetailTitle
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.karvo.domain.LessonError
import androidx.compose.material3.MaterialTheme
import com.karvo.ui.components.partlyPaidColor
import com.karvo.domain.monthTitle
import com.karvo.domain.pickerMillisToLocalDate
import com.karvo.domain.toPickerMillis
import java.time.format.DateTimeFormatter
import java.util.Locale


@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditLessonScreen(lessonId: Long, onDone: () -> Unit) {
    val vm: EditLessonViewModel = viewModel(factory = EditLessonViewModel.factory(lessonId))
    val state by vm.uiState.collectAsStateWithLifecycle()
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var studentMenuOpen by remember { mutableStateOf(false) }
    var showAddPick by remember { mutableStateOf(false) }
    // An existing lesson opens to be looked at; the pencil makes it editable.
    var editing by rememberSaveable { mutableStateOf(false) }
    // The suggestions go away with the keyboard (closed with back, or by tapping elsewhere); typing opens them again.
    val keyboardUp = WindowInsets.isImeVisible
    LaunchedEffect(keyboardUp) { if (!keyboardUp) studentMenuOpen = false }

    val durationErrors = if (state.durationTouched) {
        state.errors.filter { it != LessonError.StudentBlank }
    } else {
        // Also after moving it to a day that is full.
        state.errors.filter { it == LessonError.DayTooLong }
    }
    val studentError = LessonError.StudentBlank in state.errors && state.studentTouched

    Scaffold(
        containerColor = Color.Transparent, // the alpine backdrop shows through
        topBar = {
            TopAppBar(
                modifier = Modifier.headerFade(), // lists scroll away under it
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                title = { Text(stringResource(if (editing) R.string.edit_lesson else R.string.lesson)) },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    if (!editing) EditAction { editing = true }
                    else {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete_lesson))
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(underBars(padding))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (!editing) {
                LessonDetails(state)
                return@Column
            }
            Box {
                OutlinedTextField(
                    colors = alpineFieldColors(),
                    value = state.date.format(DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.getDefault())),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.date)) },
                    trailingIcon = { Icon(Icons.Filled.DateRange, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                )
                // Transparent overlay so a tap anywhere on the field opens the picker.
                Box(Modifier.matchParentSize().clickable { showDatePicker = true })
            }
            state.paidMonthNote?.let { month ->
                Text(
                    stringResource(R.string.paid_month_note, monthTitle(month)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = partlyPaidColor(),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    colors = alpineFieldColors(),
                    value = state.hoursText,
                    onValueChange = vm::onHoursChange,
                    label = { Text(stringResource(R.string.hours)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = durationErrors.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    colors = alpineFieldColors(),
                    value = state.minutesText,
                    onValueChange = vm::onMinutesChange,
                    label = { Text(stringResource(R.string.minutes)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = durationErrors.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                )
            }
            if (durationErrors.isNotEmpty()) {
                val messages = durationErrors.map { stringResource(it.messageRes()) }
                Text(
                    messages.joinToString("\n"),
                    color = androidx.compose.material3.MaterialTheme.colorScheme.error,
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                )
            }

            val current = (state.hoursText.toIntOrNull() ?: 0) * 60 + (state.minutesText.toIntOrNull() ?: 0)
            state.quickPicks?.let { picks -> QuickPickRow(
                picks = picks,
                selected = current.takeIf { state.durationTouched },
                onPick = vm::onQuickPick,
                onAdd = { showAddPick = true },
                onDelete = vm::removeQuickPick,
                onReorder = vm::reorderQuickPicks,
            ) }

            ExposedDropdownMenuBox(
                expanded = studentMenuOpen && state.suggestions.isNotEmpty(),
                onExpandedChange = { studentMenuOpen = it },
            ) {
                OutlinedTextField(
                    colors = alpineFieldColors(),
                    value = state.student,
                    onValueChange = {
                        vm.onStudentChange(it)
                        studentMenuOpen = true
                    },
                    label = { Text(stringResource(R.string.student)) },
                    singleLine = true,
                    isError = studentError,
                    supportingText = if (studentError) {
                        { Text(stringResource(LessonError.StudentBlank.messageRes())) }
                    } else {
                        null
                    },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryEditable)
                        .fillMaxWidth(),
                )
                ExposedDropdownMenu(
                    expanded = studentMenuOpen && state.suggestions.isNotEmpty(),
                    onDismissRequest = { studentMenuOpen = false },
                ) {
                    state.suggestions.forEach { name ->
                        DropdownMenuItem(
                            text = { Text(name) },
                            onClick = {
                                vm.onStudentChange(name)
                                studentMenuOpen = false
                            },
                        )
                    }
                }
            }

            if (state.rates.size > 1) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.lesson_rate), style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.rates.forEach { rate ->
                            FilterChip(
                                selected = rate.id == state.selectedRateId,
                                onClick = { vm.onRateChange(rate.id) },
                                label = { Text(rate.title) },
                                leadingIcon = { RateDot(rate.color) },
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                colors = alpineFieldColors(),
                value = state.notes,
                onValueChange = vm::onNotesChange,
                label = { Text(stringResource(R.string.notes)) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )

            if (editing) Button(
                onClick = { vm.save(onDone) },
                enabled = state.isValid,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.save)) }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = state.date.toPickerMillis())
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { vm.onDateChange(pickerMillisToLocalDate(it)) }
                    showDatePicker = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.cancel)) } },
        ) { DatePicker(state = pickerState) }
    }

    if (showAddPick) AddPickDialog(state.quickPicks.orEmpty(), onAdd = vm::addQuickPick, onDismiss = { showAddPick = false })

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.delete_lesson_question)) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    vm.delete(onDone)
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

/** A lesson to read: who, when, how long, at which rate, whether it's paid, and the lessons with this student so far. */
@Composable
private fun LessonDetails(state: EditLessonUiState) {
    val locale = Locale.getDefault()
    DetailTitle(
        state.student,
        state.date.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", locale)).replaceFirstChar { it.titlecase(locale) },
    )
    val minutes = (state.hoursText.toIntOrNull() ?: 0) * 60L + (state.minutesText.toIntOrNull() ?: 0)
    val rate = state.rates.firstOrNull { it.id == state.selectedRateId }
    DetailTiles {
        DetailTile(com.karvo.domain.formatDuration(minutes), stringResource(R.string.detail_duration))
        if (state.rates.size > 1 && rate != null) DetailTile(rate.title, stringResource(R.string.detail_rate), Color(rate.color))
        DetailTile(
            stringResource(if (state.paidOn != null) R.string.paid else R.string.not_paid),
            state.paidOn?.format(DateTimeFormatter.ofPattern("d MMM yyyy", locale)) ?: stringResource(R.string.detail_payment),
            if (state.paidOn != null) accentGold() else partlyPaidColor(),
        )
    }
    if (state.studentLessons > 0) {
        DetailFact(
            Icons.Filled.Person,
            stringResource(R.string.detail_with_student, state.student),
            pluralStringResource(R.plurals.lesson_count, state.studentLessons, state.studentLessons) + " · " + com.karvo.domain.formatDuration(state.studentMinutes),
        )
    }
    DetailNotes(stringResource(R.string.notes), state.notes)
}

/** Asks for the length of a new hour shortcut. */
@Composable
internal fun AddPickDialog(picks: List<Int>, onAdd: (Int) -> Unit, onDismiss: () -> Unit) {
    var h by remember { mutableStateOf("") }
    var m by remember { mutableStateOf("") }
    val total = (h.toIntOrNull() ?: 0) * 60 + (m.toIntOrNull() ?: 0)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_shortcut)) },
        text = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = h,
                    onValueChange = { if (it.length <= 2 && it.all(Char::isDigit)) h = it },
                    label = { Text(stringResource(R.string.hours)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = m,
                    onValueChange = { if (it.length <= 2 && it.all(Char::isDigit)) m = it },
                    label = { Text(stringResource(R.string.minutes)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = total in 1..MAX_DURATION_MINUTES && total !in picks,
                onClick = {
                    onAdd(total)
                    onDismiss()
                },
            ) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
