package com.karvo.ui.racers

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.karvo.KarvoApp
import com.karvo.R
import com.karvo.domain.CircuitResult
import com.karvo.domain.categoryKey
import com.karvo.domain.circuitStandings
import com.karvo.domain.forYear
import com.karvo.domain.nameKey
import com.karvo.domain.racerKey
import com.karvo.domain.squadKeys
import com.karvo.ui.theme.headerFade
import com.karvo.ui.theme.underBars

/** Who a standing is, the way [circuitStandings] tells racers apart: same letters, same year. */
private fun standingKey(s: com.karvo.domain.Standing) = racerKey(s.name, s.year)

/**
 * A circuit's standings: every racer of its races with their points added up, per category, most points first; the
 * user's athletes in gold, and the categories they race in open.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StandingsScreen(circuit: String, onBack: () -> Unit, onOpenRacer: (name: String, year: Int?) -> Unit = { _, _ -> }, onHome: () -> Unit = {}) {
    val container = (LocalContext.current.applicationContext as KarvoApp).container
    val all by remember { container.raceDao.observeAllResults() }.collectAsStateWithLifecycle(initialValue = null)
    val racers by remember { container.racerDao.observeAll() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val mine = remember(racers) { racers.flatMapTo(HashSet()) { squadKeys(it.name) } }
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            CenterAlignedTopAppBar(
                modifier = Modifier.headerFade(),
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent),
                title = { Text(circuit) },
                navigationIcon = { BackAndHome(onBack, onHome) },
            )
        },
    ) { padding ->
        val results = all?.filter { it.circuit == circuit } ?: return@Scaffold
        // Oldest race first, so each racer's name and club are those of their latest race.
        val circuitResults = remember(results) { results.reversed().map { CircuitResult(it.raceId, it.category, it.name, it.year, it.club, it.points, it.position) } }
        val standings = remember(circuitResults) { circuitStandings(circuitResults) }
        val races = results.map { it.raceId }.distinct().size
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(underBars(padding, extra = 16.dp, around = 16.dp))) {
            Text(
                pluralStringResource(R.plurals.standings_races, races, races),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
            )
            standings.forEach { cat ->
                val ours = cat.rows.count { nameKey(it.name) in mine }
                FoldGroup(cat.category, if (ours > 0) "$ours · ${cat.rows.size}" else "${cat.rows.size}", startOpen = ours > 0) {
                    // A column per birth year: each racer's rank and points in that year's own standings (each race
                    // ranked again among the year, cup points added up).
                    val years = categoryYears(cat.rows.mapNotNull { it.year })
                    val yearCells = remember(cat, circuitResults) {
                        years.associateWith { y ->
                            val rows = circuitStandings(forYear(circuitResults.filter { categoryKey(it.category) == categoryKey(cat.category) }, y)).singleOrNull()?.rows.orEmpty()
                            var r = 0
                            rows.mapIndexed { i, s -> if (i == 0 || s.points != rows[i - 1].points) r = i + 1; standingKey(s) to (r to s.points) }.toMap()
                        }
                    }
                    YearHeader(years)
                    val rows = cat.rows
                    var rank = 0
                    rows.forEachIndexed { i, s ->
                        // Same points, same rank.
                        if (i == 0 || s.points != rows[i - 1].points) rank = i + 1
                        ResultRow(
                            lead = "$rank",
                            name = s.name,
                            detail = listOfNotNull(s.club.takeIf { it.isNotBlank() }, s.year?.toString(), pluralStringResource(R.plurals.standings_races, s.races, s.races)).joinToString(" · "),
                            value = "${s.points}",
                            extra = s.best?.let { stringResource(R.string.standings_best, it) },
                            highlight = nameKey(s.name) in mine,
                            years = years,
                            yearCell = s.year?.let { y -> yearCells[y]?.get(standingKey(s))?.let { y to (it.first to it.second) } },
                            onClick = { onOpenRacer(s.name, s.year) },
                        )
                        RowDivider()
                    }
                }
            }
        }
    }
}
