package com.karvo.ui.edit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.karvo.KarvoApp
import com.karvo.data.DEFAULT_TIME_ZONE
import com.karvo.data.Lesson
import com.karvo.data.LessonRepository
import com.karvo.data.Rate
import com.karvo.data.SettingsRepository
import com.karvo.data.addQuickPick
import com.karvo.data.removeQuickPick
import com.karvo.data.reorderQuickPicks
import com.karvo.domain.LessonError
import com.karvo.domain.PaidStatus
import com.karvo.domain.paidStatus
import com.karvo.domain.properName
import com.karvo.domain.validateLesson
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private const val SAVED_KEY = "new_lessons"

/** What the + box asks, in this order. */
enum class Question { Name, Hours, Rate, Notes }

/** A lesson not saved yet. [rateId] null = the default rate. */
data class Draft(
    val student: String = "",
    val hoursText: String = "",
    val minutesText: String = "",
    val rateId: Long? = null,
    val notes: String = "",
    /** How long the other lessons of its day are, saved or not; kept up to date by the page. */
    val dayMinutes: Int = 0,
) {
    val minutes: Int get() = (hoursText.toIntOrNull() ?: 0) * 60 + (minutesText.toIntOrNull() ?: 0)
    val errors: Set<LessonError> get() = validateLesson(student, hoursText.toIntOrNull() ?: 0, minutesText.toIntOrNull() ?: 0, dayMinutes)
    val durationErrors: Set<LessonError> get() = errors - LessonError.StudentBlank

    fun withMinutes(total: Int) = copy(hoursText = (total / 60).toString(), minutesText = (total % 60).toString())
    /** Two digits at most; anything else typed is ignored. */
    fun withHours(text: String) = if (isTwoDigits(text)) copy(hoursText = text) else this
    fun withMinutesText(text: String) = if (isTwoDigits(text)) copy(minutesText = text) else this

    private fun isTwoDigits(text: String) = text.length <= 2 && text.all { it.isDigit() }
}

/** One row of the day: a lesson already [saved], or a new [draft]. [key] follows it when the order (and so its id) changes. */
data class DayItem(val key: Long, val saved: Lesson? = null, val draft: Draft? = null) {
    val minutes: Int get() = saved?.durationMinutes ?: draft?.minutes ?: 0
}

private fun List<DayItem>.withDayMinutes(): List<DayItem> {
    val total = sumOf { it.minutes }
    return map { if (it.draft == null) it else it.copy(draft = it.draft.copy(dayMinutes = total - it.minutes)) }
}

data class Asking(val question: Question, val draft: Draft)

data class NewLessonsUiState(
    val today: LocalDate,
    val date: LocalDate,
    /** False until the saved lessons have been read once. */
    val loaded: Boolean = false,
    val items: List<DayItem> = emptyList(),
    /** The rows of the other days that have new lessons: each stays on its day until Save. */
    val otherDays: Map<LocalDate, List<DayItem>> = emptyMap(),
    /** The lesson being asked about; null = the + box waits. */
    val asking: Asking? = null,
    /** The new lesson open for changes. */
    val openKey: Long? = null,
    val daysWithLessons: Set<LocalDate> = emptySet(),
    val suggestions: List<String> = emptyList(),
    /** Length and rate of the last lesson with the student being asked about. */
    val lastMinutes: Int? = null,
    val lastRateId: Long? = null,
    val rates: List<Rate> = emptyList(),
    /** Hour shortcuts, in minutes, in the user's order; null until loaded. */
    val quickPicks: List<Int>? = null,
    /** The day's month when it's already marked paid; new lessons would make it partly paid. */
    val paidMonthNote: YearMonth? = null,
) {
    val days: Map<LocalDate, List<DayItem>> get() = otherDays + (date to items)
    /** The new lessons of every day. */
    val drafts: List<Draft> get() = days.values.flatten().mapNotNull { it.draft }
    val totalMinutes: Int get() = drafts.sumOf { it.minutes }
    val canSave: Boolean get() = loaded && asking == null && drafts.isNotEmpty() && drafts.all { it.errors.isEmpty() }
    /** How many lessons would be lost by leaving. */
    val unsaved: Int get() = drafts.size + if (asking?.draft?.student.isNullOrBlank()) 0 else 1
    val questions: List<Question> get() = if (rates.size > 1) Question.entries else Question.entries - Question.Rate

    /** The rate [id] while it exists, else the default. */
    fun rate(id: Long?): Rate? = rates.firstOrNull { it.id == id } ?: rates.firstOrNull { it.isDefault } ?: rates.firstOrNull()
}

/** A day of lessons: those already saved, and new ones added by answering one question at a time. Save stores every day's. */
class NewLessonsViewModel(
    private val repo: LessonRepository,
    private val settings: SettingsRepository,
    private val handle: SavedStateHandle = SavedStateHandle(),
    private val clock: Clock = Clock.systemUTC(),
    rates: Flow<List<Rate>> = flowOf(emptyList()),
) : ViewModel() {
    private var nextKey = 1L
    private var allLessons: List<Lesson> = emptyList()
    private var studentNames: List<String> = emptyList()
    private var dateChosen = false

    /** Set once saving starts: further taps are ignored, and the day stays as it is while the page leaves. */
    private var saving = false

    /** Order changes and deletions run one after the other; until the last is done the page is ahead of the database. */
    private val writing = Mutex()
    private var writes = 0

    /** New lessons from before Android closed the app, by day and with their places, until the lessons have been read. */
    private var restored: Map<LocalDate, List<Pair<Int, Draft>>> = emptyMap()

    private val _uiState = MutableStateFlow(today(DEFAULT_TIME_ZONE).let { NewLessonsUiState(today = it, date = it) })
    val uiState: StateFlow<NewLessonsUiState> = _uiState.asStateFlow()

    init {
        restore()
        viewModelScope.launch { repo.observeStudentNames().collect { studentNames = it; update { s -> s } } }
        viewModelScope.launch { settings.quickPicks.collect { picks -> update { it.copy(quickPicks = picks) } } }
        viewModelScope.launch { rates.collect { list -> update { it.copy(rates = list) } } }
        viewModelScope.launch {
            val today = today(settings.timeZoneId.first())
            update { it.copy(today = today, date = if (dateChosen) it.date else today) }
            repo.observeLessons().collect { allLessons = it; refresh() }
        }
    }

    private fun today(zone: String) = LocalDate.now(clock.withZone(runCatching { ZoneId.of(zone) }.getOrDefault(ZoneId.systemDefault())))

    private fun onDay(date: LocalDate) = allLessons.filter { it.date == date }

    /** The database changed: the day's rows follow it, new lessons stay where they are. */
    private fun refresh() {
        if (saving || writes > 0) return
        update { s ->
            val back = restored.mapValues { (date, drafts) ->
                follow(emptyList(), onDay(date)).toMutableList().apply { drafts.forEach { (at, draft) -> add(at.coerceAtMost(size), DayItem(nextKey++, draft = draft)) } }
            }
            restored = emptyMap()
            s.copy(loaded = true, items = back[s.date] ?: follow(s.items, onDay(s.date)), otherDays = s.otherDays + (back - s.date))
        }
    }

    /** [items] with the saved lessons of [day] (in the day's order): gone ones out, new ones in, the others brought up to date. */
    private fun follow(items: List<DayItem>, day: List<Lesson>): List<DayItem> {
        val byId = day.associateBy { it.id }
        val now = items.mapNotNull { item -> if (item.saved == null) item else byId[item.saved.id]?.let { item.copy(saved = it) } }.toMutableList()
        day.filter { l -> now.none { it.saved?.id == l.id } }.forEach { lesson ->
            val before = now.indexOfFirst { it.saved != null && it.saved.id < lesson.id }
            now.add(if (before >= 0) before else now.indexOfLast { it.saved != null } + 1, DayItem(nextKey++, saved = lesson))
        }
        // Moved around elsewhere (the linked PC): the saved ones take their own places again in the new order.
        val inOrder = now.filter { it.saved != null }.sortedByDescending { it.saved!!.id }.iterator()
        return now.map { if (it.saved == null) it else inOrder.next() }
    }

    /** Applies [change], then works out everything that follows from it. */
    private fun update(change: (NewLessonsUiState) -> NewLessonsUiState) {
        _uiState.value = change(_uiState.value).let { s ->
            val name = s.asking?.draft?.student.orEmpty().trim()
            val last = lastWith(name)
            val month = YearMonth.from(s.date)
            val others = allLessons.filter { YearMonth.from(it.date) == month }
            s.copy(
                items = s.items.withDayMinutes(),
                otherDays = s.otherDays.mapValues { it.value.withDayMinutes() },
                asking = s.asking?.let { a -> a.copy(draft = a.draft.copy(dayMinutes = s.items.sumOf { it.minutes })) },
                daysWithLessons = allLessons.mapTo(s.otherDays.keys.toHashSet()) { it.date },
                suggestions = if (name.isEmpty()) emptyList() else studentSuggestions(studentNames, name),
                lastMinutes = last?.durationMinutes,
                lastRateId = last?.let { s.rate(it.rateId)?.id },
                paidMonthNote = month.takeIf { others.isNotEmpty() && paidStatus(others) == PaidStatus.PAID },
            )
        }
        if (!saving) remember()
    }

    /** Lessons come newest first. */
    private fun lastWith(name: String): Lesson? =
        if (name.isBlank()) null else allLessons.firstOrNull { it.student.trim().equals(name.trim(), ignoreCase = true) }

    fun setDate(date: LocalDate) {
        dateChosen = true
        if (date == _uiState.value.date) return
        update { s ->
            val left = if (s.items.any { it.draft != null }) s.days else s.otherDays
            s.copy(date = date, openKey = null, items = follow(left[date].orEmpty(), onDay(date)), otherDays = left - date)
        }
    }

    fun startAsking() = update { it.copy(asking = Asking(Question.Name, Draft()), openKey = null) }

    fun cancelAsking() = update { it.copy(asking = null) }

    fun changeAnswer(change: (Draft) -> Draft) = update { s -> s.copy(asking = s.asking?.let { it.copy(draft = change(it.draft)) }) }

    /** To the next question if this one has a valid answer; after the last one the lesson joins the day. */
    fun next() = update { s ->
        val asking = s.asking ?: return@update s
        val draft = asking.draft
        when (asking.question) {
            Question.Name -> if (draft.student.isBlank()) return@update s
            Question.Hours -> if (draft.durationErrors.isNotEmpty()) return@update s
            else -> Unit
        }
        // A known student keeps the spelling used before.
        val clean = if (asking.question == Question.Name) draft.copy(student = properName(lastWith(draft.student)?.student ?: draft.student.trim())) else draft
        val next = s.questions.firstOrNull { it > asking.question }
        if (next != null) s.copy(asking = Asking(next, clean)) else s.copy(asking = null, items = s.items + DayItem(nextKey++, draft = clean))
    }

    fun previous() = update { s ->
        val asking = s.asking ?: return@update s
        s.copy(asking = asking.copy(question = s.questions.lastOrNull { it < asking.question } ?: asking.question))
    }

    fun open(key: Long?) = update { it.copy(openKey = key) }

    fun changeDraft(key: Long, change: (Draft) -> Draft) = update { s ->
        s.copy(items = s.items.map { if (it.key == key && it.draft != null) it.copy(draft = change(it.draft)) else it })
    }

    /** Takes a row out; a saved lesson is deleted. The caller offers Undo: [putBack] for a new one, the repository for a saved one. */
    fun remove(key: Long) {
        val item = _uiState.value.items.firstOrNull { it.key == key } ?: return
        update { s -> s.copy(items = s.items - item, openKey = s.openKey.takeIf { it != key }) }
        item.saved?.let { lesson -> write { repo.delete(lesson) } }
    }

    /** [date]: the day it was taken off, maybe not the one shown now. */
    fun putBack(item: DayItem, index: Int, date: LocalDate) = update { s ->
        if (saving) return@update s
        val rows = (s.days[date] ?: follow(emptyList(), onDay(date))).toMutableList().apply { add(index.coerceIn(0, size), item.copy(key = nextKey++)) }
        if (date == s.date) s.copy(items = rows) else s.copy(otherDays = s.otherDays + (date to rows))
    }

    /** The rows in their new order. Saved lessons keep it at once, new ones when they are saved. */
    fun reorder(keys: List<Long>) {
        val items = _uiState.value.items
        if (keys.sorted() != items.map { it.key }.sorted()) return
        val moved = keys.map { key -> items.first { it.key == key } }
        val saved = moved.mapNotNull { it.saved }
        // The day's ids are handed out again, highest first (see LessonDao.saveDay); the rows have theirs at once.
        val ids = saved.map { it.id }.sortedDescending().iterator()
        update { s -> s.copy(items = moved.map { item -> if (item.saved == null) item else item.copy(saved = item.saved.copy(id = ids.next())) }) }
        if (saved != items.mapNotNull { it.saved }) write { repo.saveDay(saved) }
    }

    private fun write(action: suspend () -> Unit) {
        writes++
        viewModelScope.launch {
            // Not cancelled by leaving the page.
            withContext(NonCancellable) {
                writing.withLock { action() }
                writes--
                allLessons = repo.allLessons()
            }
            refresh()
        }
    }

    /** Saves the new lessons of every day in their places among its others; [onDone] gets their ids. */
    fun save(onDone: (List<Long>) -> Unit) {
        val s = _uiState.value
        if (!s.canSave || saving) return
        saving = true
        val order = s.days.toSortedMap(reverseOrder()).flatMap { (date, items) -> items.map { date to it } }.map { (date, item) ->
            item.saved ?: item.draft!!.let { Lesson(date = date, durationMinutes = it.minutes, student = it.student, notes = it.notes, rateId = s.rate(it.rateId)?.id) }
        }
        viewModelScope.launch {
            val ids = withContext(NonCancellable) { writing.withLock { repo.saveDay(order) } }
            handle.remove<String>(SAVED_KEY)
            onDone(ids)
        }
    }

    fun addQuickPick(minutes: Int) { viewModelScope.launch { settings.addQuickPick(minutes) } }
    fun removeQuickPick(minutes: Int) { viewModelScope.launch { settings.removeQuickPick(minutes) } }
    fun reorderQuickPicks(order: List<Int>) { viewModelScope.launch { settings.reorderQuickPicks(order) } }

    /** Keeps what isn't saved yet, in case Android closes the app in the background. */
    private fun remember() {
        val s = _uiState.value
        if (!s.loaded) return
        val drafts = JSONArray()
        s.days.forEach { (date, items) -> items.forEachIndexed { i, item -> item.draft?.let { drafts.put(it.toJson().put("at", i).put("date", date.toString())) } } }
        handle[SAVED_KEY] = JSONObject().put("date", s.date.toString()).put("chosen", dateChosen).put("drafts", drafts)
            .apply { s.asking?.let { put("asking", it.draft.toJson().put("question", it.question.name)) } }.toString()
    }

    private fun restore() {
        val o = handle.get<String>(SAVED_KEY)?.let(::JSONObject) ?: return
        val drafts = o.getJSONArray("drafts")
        restored = (0 until drafts.length()).map { drafts.getJSONObject(it) }
            .groupBy({ LocalDate.parse(it.optString("date", o.getString("date"))) }) { it.getInt("at") to it.toDraft() }
        val asking = o.optJSONObject("asking")?.let { Asking(Question.valueOf(it.getString("question")), it.toDraft()) }
        // With something entered the day stays the one it was entered for, even past midnight.
        dateChosen = o.getBoolean("chosen") || restored.isNotEmpty()
        _uiState.value = _uiState.value.let { it.copy(date = if (dateChosen) LocalDate.parse(o.getString("date")) else it.date, asking = asking) }
    }

    private fun Draft.toJson() = JSONObject().put("student", student).put("hours", hoursText).put("minutes", minutesText)
        .put("rate", rateId ?: JSONObject.NULL).put("notes", notes)

    private fun JSONObject.toDraft() = Draft(getString("student"), getString("hours"), getString("minutes"),
        if (isNull("rate")) null else getLong("rate"), getString("notes"))

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as KarvoApp).container
                NewLessonsViewModel(container.lessonRepository, container.settingsRepository, createSavedStateHandle(), rates = container.rateRepository.observe())
            }
        }
    }
}
