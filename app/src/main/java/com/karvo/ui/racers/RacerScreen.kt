package com.karvo.ui.racers

import androidx.compose.ui.Alignment
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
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
import com.karvo.ui.components.accentGold
import com.karvo.ui.settings.transparentRow
import com.karvo.ui.theme.underBars
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import kotlinx.coroutines.NonCancellable

/** One racer's page (from Statistics): their numbers, the disciplines they trained, and every session with ✓ / ✕. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RacerScreen(
    racerId: Long,
    onBack: () -> Unit,
    onOpenTraining: (Long) -> Unit,
    onPlayVideo: (uri: String, title: String) -> Unit = { _, _ -> },
    onOpenRace: (Long) -> Unit = {},
    onOpenCircuit: (String) -> Unit = {},
    onHome: () -> Unit = {},
) {
    val container = (LocalContext.current.applicationContext as KarvoApp).container
    val racers by remember { container.racerDao.observeAll() }.collectAsStateWithLifecycle(initialValue = null)
    val sessions by remember { container.trainingDao.observeSummaries() }.collectAsStateWithLifecycle(initialValue = null)
    val attendance by remember { container.trainingDao.observeAttendance() }.collectAsStateWithLifecycle(initialValue = null)
    val racer = racers?.firstOrNull { it.id == racerId }
    val label = rememberDisciplineLabel()
    val dateFormat = remember { DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.getDefault()) }
    val shortDate = remember { DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()) }
    val allResults by remember { container.raceDao.observeAllResults() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val videos by remember { container.trainingDao.observeRacerVideos(racerId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val context = LocalContext.current

    Scaffold(
        containerColor = Color.Transparent, // the alpine backdrop shows through
        topBar = {
            CenterAlignedTopAppBar(
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent),
                title = { Text(racer?.name.orEmpty()) },
                navigationIcon = { BackAndHome(onBack, onHome) },
            )
        },
    ) { padding ->
        val all = sessions?.held() ?: return@Scaffold
        val there = attendance?.filter { it.racerId == racerId }?.mapTo(HashSet()) { it.trainingId } ?: return@Scaffold
        if (racer == null) return@Scaffold // deleted meanwhile
        val attended = all.filter { it.id in there }
        val info = racerInfo(racer)
        val section = racer.section.trim()
        // With a section, the list starts close under the name so the section reads as its subtitle.
        val top = underBars(padding, extra = 16.dp, around = 16.dp)
        val pad = if (section.isEmpty()) top else PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding(), bottom = top.calculateBottomPadding())
        LazyColumn(Modifier.fillMaxSize(), contentPadding = pad) {
            // Their section, in Setup's gold: smaller than the name, bigger than the description below it.
            if (section.isNotEmpty()) item {
                Text(section, style = MaterialTheme.typography.titleMedium, color = accentGold(), textAlign = TextAlign.Center, modifier = Modifier.fillParentMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 10.dp))
            }
            info?.let { info ->
                item { Text(info, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillParentMaxWidth().padding(horizontal = 16.dp)) }
            }
            item {
                Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KeyNumber("${attended.size}", stringResource(R.string.racer_attended), Modifier.weight(1f))
                    KeyNumber("${all.size - attended.size}", stringResource(R.string.racer_missed), Modifier.weight(1f))
                    KeyNumber(if (all.isEmpty()) "" else "${(attended.size * 100f / all.size).roundToInt()}%", stringResource(R.string.racer_attendance), Modifier.weight(1f))
                }
            }
            if (videos.isNotEmpty()) {
                item {
                    Column(Modifier.padding(horizontal = 16.dp)) {
                        Spacer(Modifier.height(20.dp))
                        SectionHeader(stringResource(R.string.racer_videos)) {}
                    }
                    // One row per discipline (the most recently filmed first), newest first: scroll right to go back in
                    // time and see the progress.
                    val noDiscipline = stringResource(R.string.racers_stats_no_discipline)
                    videos.groupBy { it.discipline.trim() }.forEach { (discipline, list) ->
                        Text(
                            discipline.ifEmpty { noDiscipline },
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(start = 24.dp, top = 12.dp),
                        )
                        VideoRow(
                            list.map { VideoItem(it.id, it.uri, it.date.format(shortDate), title = "${racer.name} · ${it.date.format(shortDate)}") },
                            onPlay = { onPlayVideo(it.uri, it.title) },
                            onDelete = { v -> scope.launch(NonCancellable) { container.trainingDao.deleteVideo(v.key); deleteVideoFile(context, v.uri) } },
                            contentPadding = PaddingValues(horizontal = 16.dp),
                        )
                    }
                }
            }
            // Their races (found by name in the imported results), newest first: placing and time on the right.
            val keys = com.karvo.domain.squadKeys(racer.name)
            val results = allResults.filter { com.karvo.domain.nameKey(it.name) in keys }
            // Their place in every circuit they raced, as on the standings (the newest spelling of their name first).
            val circuits = results.map { com.karvo.domain.racerKey(it.name, it.year) }.distinct()
                .flatMap { k -> circuitPlacesOf(allResults.reversed(), k) }.distinctBy { it.circuit }
            val year = results.firstOrNull()?.year ?: racer.birthYear
            circuitsSection(circuits, year, R.string.racer_circuits, onOpenCircuit)
            // Their races as a scoreboard with their year's column (each spelling of their name counted as them).
            val inYear = results.map { com.karvo.domain.racerKey(it.name, it.year) }.distinct()
                .fold(emptyMap<Pair<Long, String>, com.karvo.domain.RacerRace>()) { m, k -> racerRacesOf(allResults.reversed(), k) + m }
            racesSection(results, inYear, year, label, dateFormat, onOpenRace)
            if (attended.isNotEmpty()) {
                item {
                    Column(Modifier.padding(horizontal = 16.dp)) {
                        Spacer(Modifier.height(20.dp))
                        SectionHeader(stringResource(R.string.disciplines)) {}
                        DisciplinesDonut(disciplineCounts(attended))
                    }
                }
            }
            item { Column(Modifier.padding(horizontal = 16.dp)) { SectionHeader(stringResource(R.string.racers_sessions)) {} } }
            items(all, key = { it.id }) { t ->
                Column(Modifier.padding(horizontal = 16.dp)) {
                    ListItem(
                        colors = transparentRow(),
                        headlineContent = { Text(t.date.format(dateFormat)) },
                        supportingContent = listOf(t.place, label(t.discipline)).filter { it.isNotBlank() }.joinToString(" · ").takeIf { it.isNotEmpty() }?.let { { Text(it) } },
                        trailingContent = { AttendanceMark(t.id in there) },
                        modifier = Modifier.clickable { onOpenTraining(t.id) },
                    )
                    RowDivider()
                }
            }
        }
    }
}
