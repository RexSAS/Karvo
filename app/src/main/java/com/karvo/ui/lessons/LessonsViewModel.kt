package com.karvo.ui.lessons

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.karvo.KarvoApp
import com.karvo.data.Lesson
import com.karvo.data.LessonRepository
import com.karvo.domain.Season
import com.karvo.domain.seasonOf
import com.karvo.ui.overview.OverviewScope
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Lessons whose student or notes contain [query] (any case) and, when [paid] is set, with that paid state. */
fun filterLessons(lessons: List<Lesson>, query: String, paid: Boolean?): List<Lesson> {
    val q = query.trim()
    return lessons.filter { l ->
        (q.isEmpty() || l.student.contains(q, ignoreCase = true) || l.notes?.contains(q, ignoreCase = true) == true) &&
            (paid == null || (l.paidOn != null) == paid)
    }
}

/** The season list Lessons shows: [scope] as chosen, the season it means ([shown], null = every lesson), and the choices. */
data class SeasonChoice(
    val scope: OverviewScope,
    val shown: Season?,
    val current: Season,
    val pastSeasons: List<Season>,
)

/** Like Overview: a past season that no longer has lessons (or a changed season start) falls back to this season. */
fun seasonChoice(all: List<Lesson>, today: LocalDate, seasonStart: Int, chosen: OverviewScope): SeasonChoice {
    val current = seasonOf(today, seasonStart)
    val past = all.map { seasonOf(it.date, seasonStart) }.distinct().filter { it.startYear < current.startYear }.sortedByDescending { it.startYear }
    val scope = if (chosen is OverviewScope.Past && chosen.season !in past) OverviewScope.ThisSeason else chosen
    val shown = when (scope) { OverviewScope.ThisSeason -> current; is OverviewScope.Past -> scope.season; OverviewScope.Lifetime -> null }
    return SeasonChoice(scope, shown, current, past)
}

data class LessonList(val choice: SeasonChoice, val groups: List<LessonGroup>)

data class LessonGroup(val month: YearMonth, val lessons: List<Lesson>) {
    val totalMinutes: Long get() = lessons.sumOf { it.durationMinutes.toLong() }
}

class LessonsViewModel(
    private val repo: LessonRepository,
    private val eventsRepo: com.karvo.data.EventRepository,
    private val settings: com.karvo.data.SettingsRepository,
    /** Shared with Overview (the app's [com.karvo.AppContainer.seasonScope]): one season for both pills. */
    val scope: MutableStateFlow<OverviewScope> = MutableStateFlow(OverviewScope.ThisSeason),
) : ViewModel() {

    /** Today in the app's time zone (it decides which notes are upcoming). */
    val today: StateFlow<java.time.LocalDate> = settings.timeZoneId
        .map { java.time.LocalDate.now(runCatching { java.time.ZoneId.of(it) }.getOrDefault(java.time.ZoneId.systemDefault())) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, java.time.LocalDate.now())

    /** Events of today and the next 3 days, for the home card. */
    val upcoming: StateFlow<List<Triple<java.time.LocalDate, Int, List<com.karvo.data.Event>>>> =
        kotlinx.coroutines.flow.combine(eventsRepo.observe(), today) { all, t -> com.karvo.data.upcomingDays(all, t) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())


    /** Search text; empty = no search. */
    val query = MutableStateFlow("")

    /** Paid filter: null = all, true = paid only, false = not paid only. */
    val paidFilter = MutableStateFlow<Boolean?>(null)

    val seasons: StateFlow<SeasonChoice?> = combine(repo.observeLessons(), today, settings.seasonStartMonth, scope, ::seasonChoice)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** Whether any lesson exists, so a filter with no match isn't shown as the first-run empty state. */
    val hasLessons: StateFlow<Boolean> = repo.observeLessons().map { it.isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    /** Filtered lessons grouped by month, newest month first (repository order is date DESC); null while loading. */
    /**
     * The list and the season it is for, computed together: the screen animates a new season only once its lessons
     * are here (separate flows let the old list fade in and then swap mid-animation). Null while loading.
     */
    val list: StateFlow<LessonList?> = combine(repo.observeLessons(), query, paidFilter, seasons) { all, q, paid, choice ->
        choice?.let {
            val lessons = filterLessons(it.shown?.let { s -> all.filter { l -> l.date in s.range() } } ?: all, q, paid)
            LessonList(it, lessons.groupBy { l -> YearMonth.from(l.date) }.map { (month, items) -> LessonGroup(month, items) })
        }
    }.flowOn(kotlinx.coroutines.Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** Filtered lessons grouped by month, newest month first (repository order is date DESC); null while loading. */
    val groups: StateFlow<List<LessonGroup>?> = list.map { it?.groups }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun delete(lesson: Lesson) {
        viewModelScope.launch { repo.delete(lesson) }
    }

    fun delete(lessons: List<Lesson>) {
        viewModelScope.launch { lessons.forEach { repo.delete(it) } }
    }

    fun setRate(lessons: List<Lesson>, rateId: Long) {
        viewModelScope.launch { lessons.forEach { repo.save(it.copy(rateId = rateId)) } }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as KarvoApp).container
                LessonsViewModel(container.shownLessonRepository, container.eventRepository, container.settingsRepository, container.seasonScope)
            }
        }
    }
}
