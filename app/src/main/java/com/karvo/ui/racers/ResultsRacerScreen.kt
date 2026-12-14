package com.karvo.ui.racers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Home
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import com.karvo.ui.theme.tileColor
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.annotation.StringRes
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.karvo.KarvoApp
import com.karvo.R
import com.karvo.domain.CircuitResult
import com.karvo.domain.circuitPlaces
import com.karvo.domain.nameKey
import com.karvo.domain.racerKey
import com.karvo.domain.racerRaces
import com.karvo.domain.squadKeys
import com.karvo.ui.components.accentGold
import com.karvo.ui.theme.headerFade
import com.karvo.ui.theme.underBars
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Anyone in the imported results. Opened from a circuit's standings it is about that [circuit] only (its races, its
 * standing); Lifetime stats opens it again with no circuit: every race and circuit. Shown: club, year and category, their numbers (races, points
 * overall and among their birth year, best placing, podiums, wins), their place in every circuit, and every race.
 * One of the user's athletes also links to their athlete page.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultsRacerScreen(name: String, year: Int?, circuit: String?, onBack: () -> Unit, onOpenRace: (Long) -> Unit, onOpenCircuit: (String) -> Unit, onOpenAthlete: (Long) -> Unit, onOpenLifetime: () -> Unit, onHome: () -> Unit) {
    val container = (LocalContext.current.applicationContext as KarvoApp).container
    val all by remember { container.raceDao.observeAllResults() }.collectAsStateWithLifecycle(initialValue = null)
    val racers by remember { container.racerDao.observeAll() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val label = rememberDisciplineLabel()
    val dateFormat = remember { DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.getDefault()) }
    val key = racerKey(name, year)
    val athlete = racers.firstOrNull { nameKey(name) in squadKeys(it.name) }
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            CenterAlignedTopAppBar(
                modifier = Modifier.headerFade(),
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent),
                title = { Text(name, color = if (athlete != null) accentGold() else Color.Unspecified) },
                navigationIcon = { BackAndHome(onBack, onHome) },
                // Round buttons, drawn like Athletes' Setup pill: everything (lifetime), and your athlete's own page.
                actions = {
                    Row(Modifier.padding(end = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (circuit != null) CircleAction(Icons.Filled.AllInclusive, stringResource(R.string.racer_lifetime), onOpenLifetime)
                        athlete?.let { a -> CircleAction(Icons.Filled.Person, stringResource(R.string.racer_open_athlete)) { onOpenAthlete(a.id) } }
                    }
                },
            )
        },
    ) { padding ->
        val results = all?.filter { circuit == null || it.circuit == circuit } ?: return@Scaffold
        // Newest first as stored; the calculations want each racer's latest club last, so oldest first.
        val oldestFirst = remember(results) { results.reversed() }
        val theirs = results.filter { racerKey(it.name, it.year) == key }
        val races = remember(oldestFirst, key) { racerRacesOf(oldestFirst, key) }
        val circuits = remember(oldestFirst, key) { circuitPlacesOf(oldestFirst, key) }
        val latest = theirs.firstOrNull()
        val placings = theirs.mapNotNull { it.position }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = underBars(padding, extra = 16.dp)) {
            item {
                Text(
                    listOfNotNull(latest?.club?.takeIf { it.isNotBlank() }, year?.toString(), latest?.category).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillParentMaxWidth().padding(horizontal = 16.dp),
                )
            }
            // Which circuit this is about, and the way out to everything; your athletes' own page.
            circuit?.let { c ->
                item { Text(c, style = MaterialTheme.typography.titleMedium, color = accentGold(), textAlign = TextAlign.Center, modifier = Modifier.fillParentMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp)) }
            }
            item {
                Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KeyNumber("${theirs.map { it.raceId }.distinct().size}", stringResource(R.string.racer_races), Modifier.weight(1f))
                        KeyNumber("${theirs.sumOf { it.points ?: 0 }}", stringResource(R.string.racer_points), Modifier.weight(1f))
                        KeyNumber(
                            if (year == null) "" else "${races.values.sumOf { it.yearPoints ?: 0 }}",
                            if (year == null) stringResource(R.string.racer_points_year_none) else stringResource(R.string.racer_points_year, year),
                            Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KeyNumber(placings.minOrNull()?.let { "$it°" } ?: "", stringResource(R.string.racer_best), Modifier.weight(1f))
                        KeyNumber("${placings.count { it <= 3 }}", stringResource(R.string.racer_podiums), Modifier.weight(1f))
                        KeyNumber("${placings.count { it == 1 }}", stringResource(R.string.racer_wins), Modifier.weight(1f))
                    }
                }
            }
            circuitsSection(circuits, year, if (circuit != null) R.string.race_circuit else R.string.racer_circuits, onOpenCircuit)
            racesSection(theirs, races, year, label, dateFormat, onOpenRace)
        }
    }
}

@Composable
private fun CircleAction(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(tileColor())
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = description, tint = accentGold(), modifier = Modifier.size(20.dp)) }
}

/** [key]'s place in every circuit of [oldestFirst] (results, oldest race first), overall and among their year. */
internal fun circuitPlacesOf(oldestFirst: List<com.karvo.data.ResultWithRace>, key: Pair<String, Int?>): List<com.karvo.domain.CircuitPlace> =
    circuitPlaces(
        oldestFirst.filter { it.circuit.isNotBlank() }.groupBy { it.circuit }
            .mapValues { (_, rs) -> rs.map { CircuitResult(it.raceId, it.category, it.name, it.year, it.club, it.points, it.position) } },
        key,
    )

/** A scoreboard of circuit places (a racer's page, an athlete's page): placing, points under Total, their year's column. */
internal fun LazyListScope.circuitsSection(circuits: List<com.karvo.domain.CircuitPlace>, year: Int?, @StringRes title: Int, onOpenCircuit: (String) -> Unit) {
    if (circuits.isEmpty()) return
    val years = listOfNotNull(year)
    item { Column(Modifier.padding(horizontal = 16.dp)) { Spacer(Modifier.height(20.dp)); SectionHeader(stringResource(title)) {}; YearHeader(years) } }
    items(circuits, key = { "circuit:${it.circuit}" }) { c ->
        Column(Modifier.padding(horizontal = 16.dp)) {
            ResultRow(
                lead = "${c.rank}",
                name = c.circuit,
                detail = "${c.category} · ${stringResource(R.string.racer_of_n, c.of)}",
                value = "${c.points}",
                extra = null,
                highlight = false,
                years = years,
                yearCell = year?.let { y -> c.yearRank?.let { y to (it to c.yearPoints) } },
                onClick = { onOpenCircuit(c.circuit) },
            )
            RowDivider()
        }
    }
}

/** [key]'s races among [oldestFirst] with their placing and cup points among their birth year, by race and category. */
internal fun racerRacesOf(oldestFirst: List<com.karvo.data.ResultWithRace>, key: Pair<String, Int?>): Map<Pair<Long, String>, com.karvo.domain.RacerRace> =
    racerRaces(oldestFirst.map { CircuitResult(it.raceId, it.category, it.name, it.year, it.club, it.points, it.position) }, key)
        .associateBy { it.raceId to it.category }

/** A scoreboard of someone's races (newest first): placing, time and points under Total, their year's column. */
internal fun LazyListScope.racesSection(
    theirs: List<com.karvo.data.ResultWithRace>,
    inYear: Map<Pair<Long, String>, com.karvo.domain.RacerRace>,
    year: Int?,
    label: (String) -> String,
    dateFormat: DateTimeFormatter,
    onOpenRace: (Long) -> Unit,
) {
    if (theirs.isEmpty()) return
    val years = listOfNotNull(year)
    item { Column(Modifier.padding(horizontal = 16.dp)) { Spacer(Modifier.height(20.dp)); SectionHeader(stringResource(R.string.races)) {}; YearHeader(years) } }
    items(theirs, key = { "race:${it.raceId}:${it.category}" }) { r ->
        val y = inYear[r.raceId to r.category]
        Column(Modifier.padding(horizontal = 16.dp)) {
            ResultRow(
                lead = r.position?.toString() ?: statusLabel(r.status),
                name = r.raceName.ifEmpty { label(r.discipline).ifEmpty { stringResource(R.string.race) } },
                detail = listOf(r.date.format(dateFormat), r.place, label(r.discipline), r.category).filter { it.isNotBlank() }.distinct().joinToString(" · "),
                value = r.time,
                extra = r.points?.let { if (years.isEmpty()) "$it pt" else "$it" },
                highlight = false,
                years = years,
                yearCell = year?.let { yr -> y?.yearRank?.let { yr to (it to y.yearPoints) } },
                onClick = { onOpenRace(r.raceId) },
            )
            RowDivider()
        }
    }
}

/** Back, and home: straight back to the Athletes page's Races, however deep the pages went (circuit → racer → race …). */
@Composable
internal fun BackAndHome(onBack: () -> Unit, onHome: () -> Unit) {
    Row {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) }
        IconButton(onClick = onHome) { Icon(Icons.Filled.Home, contentDescription = stringResource(R.string.racers_home)) }
    }
}
