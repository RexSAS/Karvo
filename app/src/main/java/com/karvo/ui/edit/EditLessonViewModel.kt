package com.karvo.ui.edit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.karvo.KarvoApp
import com.karvo.data.Lesson
import com.karvo.data.LessonRepository
import com.karvo.data.Rate
import com.karvo.data.SettingsRepository
import com.karvo.data.addQuickPick
import com.karvo.data.removeQuickPick
import com.karvo.data.reorderQuickPicks
import com.karvo.domain.LessonError
import com.karvo.domain.PaidStatus
import com.karvo.domain.liveName
import com.karvo.domain.otherMinutes
import com.karvo.domain.paidStatus
import com.karvo.domain.properName
import com.karvo.domain.validateLesson
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val MAX_SUGGESTIONS = 5

/** Known names starting with what's typed, without the one already typed in full. */
internal fun studentSuggestions(names: List<String>, input: String): List<String> {
    val prefix = input.trim()
    if (prefix.isEmpty()) return emptyList()
    return names.map(::properName).distinct().filter { it.startsWith(prefix, ignoreCase = true) && !it.equals(prefix, ignoreCase = true) }.take(MAX_SUGGESTIONS)
}

data class EditLessonUiState(
    val date: LocalDate,
    val hoursText: String = "",
    val minutesText: String = "",
    val student: String = "",
    val notes: String = "",
    val errors: Set<LessonError>,
    val suggestions: List<String> = emptyList(),
    /** Fields the user has edited; inline errors are shown only for these. */
    val studentTouched: Boolean = false,
    val durationTouched: Boolean = false,
    /** The lesson's month when it's already marked paid; this lesson would make it partly paid. */
    val paidMonthNote: YearMonth? = null,
    /** Default first; the editor shows the rate flags only when there is a choice. */
    val rates: List<Rate> = emptyList(),
    /** The rate picked, or the lesson's own; null = the default. */
    val rateId: Long? = null,
    /** Hour shortcuts, in minutes, in the user's order; null until loaded, so the defaults never flash first. */
    val quickPicks: List<Int>? = null,
    /** The lesson's paid day; null = unpaid. */
    val paidOn: LocalDate? = null,
    /** All lessons with this student (this one included): how many, and how long in all. */
    val studentLessons: Int = 0,
    val studentMinutes: Long = 0,
) {
    /** The rate the lesson will be saved with: [rateId] while it exists, else the default. */
    val selectedRateId: Long? get() = (rates.firstOrNull { it.id == rateId } ?: rates.firstOrNull { it.isDefault } ?: rates.firstOrNull())?.id

    val isValid get() = errors.isEmpty()
}

class EditLessonViewModel(
    private val repo: LessonRepository,
    private val settings: SettingsRepository,
    private val lessonId: Long,
    rates: Flow<List<Rate>> = flowOf(emptyList()),
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        EditLessonUiState(
            date = LocalDate.now(), // until the lesson is read
            errors = validateLesson("", 0, 0),
        ),
    )
    val uiState: StateFlow<EditLessonUiState> = _uiState.asStateFlow()

    private var original: Lesson? = null
    private var studentNames: List<String> = emptyList()
    private var allLessons: List<Lesson> = emptyList()

    /** Set once a save or delete starts; further taps are ignored so onDone fires once. */
    private var busy = false

    init {
        viewModelScope.launch {
            repo.observeStudentNames().collect { names ->
                studentNames = names
                update { it }
            }
        }
        viewModelScope.launch {
            settings.quickPicks.collect { list -> update { it.copy(quickPicks = list) } }
        }
        viewModelScope.launch {
            rates.collect { list -> update { it.copy(rates = list) } }
        }
        viewModelScope.launch {
            repo.observeLessons().collect { lessons ->
                allLessons = lessons
                update { it }
            }
        }
        viewModelScope.launch {
            repo.get(lessonId)?.let { lesson ->
                original = lesson
                update {
                    it.copy(
                        date = lesson.date,
                        hoursText = (lesson.durationMinutes / 60).toString(),
                        minutesText = (lesson.durationMinutes % 60).toString(),
                        student = lesson.student,
                        notes = lesson.notes.orEmpty(),
                        rateId = lesson.rateId,
                        paidOn = lesson.paidOn,
                    )
                }
            }
        }
    }

    /** Applies [change], then recomputes errors and suggestions from the resulting fields. */
    private fun update(change: (EditLessonUiState) -> EditLessonUiState) {
        _uiState.value = change(_uiState.value).let { s ->
            val hours = s.hoursText.toIntOrNull() ?: 0
            val minutes = s.minutesText.toIntOrNull() ?: 0
            s.copy(
                errors = validateLesson(s.student, hours, minutes, otherMinutes(allLessons, s.date, hours * 60 + minutes, original)),
                suggestions = studentSuggestions(studentNames, s.student),
                paidMonthNote = paidMonthNoteFor(s.date),
                studentLessons = withStudent(s.student).size,
                studentMinutes = withStudent(s.student).sumOf { it.durationMinutes.toLong() },
            )
        }
    }

    private fun withStudent(name: String) = allLessons.filter { it.student.trim().equals(name.trim(), ignoreCase = true) }

    private fun paidMonthNoteFor(date: LocalDate): YearMonth? {
        if (original?.paidOn != null) return null
        val month = YearMonth.from(date)
        val others = allLessons.filter { YearMonth.from(it.date) == month && it.id != original?.id }
        return month.takeIf { others.isNotEmpty() && paidStatus(others) == PaidStatus.PAID }
    }

    private fun isTwoDigits(text: String) = text.length <= 2 && text.all { it.isDigit() }

    fun onDateChange(date: LocalDate) {
        update { it.copy(date = date) }
    }

    fun onHoursChange(text: String) {
        if (isTwoDigits(text)) update { it.copy(hoursText = text, durationTouched = true) }
    }

    fun onMinutesChange(text: String) {
        if (isTwoDigits(text)) update { it.copy(minutesText = text, durationTouched = true) }
    }

    fun onQuickPick(minutes: Int) {
        update { it.copy(hoursText = (minutes / 60).toString(), minutesText = (minutes % 60).toString(), durationTouched = true) }
    }

    fun addQuickPick(minutes: Int) { viewModelScope.launch { settings.addQuickPick(minutes) } }
    fun removeQuickPick(minutes: Int) { viewModelScope.launch { settings.removeQuickPick(minutes) } }
    fun reorderQuickPicks(order: List<Int>) { viewModelScope.launch { settings.reorderQuickPicks(order) } }

    fun onStudentChange(text: String) = update { it.copy(student = liveName(it.student, text), studentTouched = true) }

    fun onNotesChange(text: String) = update { it.copy(notes = text) }

    fun onRateChange(id: Long) = update { it.copy(rateId = id) }

    fun save(onDone: () -> Unit) {
        val s = _uiState.value
        val lesson = original ?: return
        if (!s.isValid || busy) return
        busy = true
        val minutes = (s.hoursText.toIntOrNull() ?: 0) * 60 + (s.minutesText.toIntOrNull() ?: 0)
        viewModelScope.launch {
            // Copying the original keeps fields the form doesn't edit, such as paidOn.
            repo.save(lesson.copy(date = s.date, durationMinutes = minutes, student = s.student, notes = s.notes, rateId = s.selectedRateId))
            onDone()
        }
    }

    fun delete(onDone: () -> Unit) {
        val lesson = original ?: return
        if (busy) return
        busy = true
        viewModelScope.launch {
            repo.delete(lesson)
            onDone()
        }
    }

    companion object {
        fun factory(lessonId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as KarvoApp).container
                EditLessonViewModel(container.lessonRepository, container.settingsRepository, lessonId, rates = container.rateRepository.observe())
            }
        }
    }
}
