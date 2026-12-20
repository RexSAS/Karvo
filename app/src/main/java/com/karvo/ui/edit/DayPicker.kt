package com.karvo.ui.edit

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.karvo.R
import com.karvo.domain.dayTitle
import com.karvo.domain.monthTitle
import com.karvo.ui.components.accentGold
import com.karvo.ui.theme.HorizonLine
import com.karvo.ui.theme.isAlpineNight
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/**
 * The seven days offered: the last week up to [today], or, for a [date] outside it, that day with the three on either side.
 */
internal fun stripDays(date: LocalDate, today: LocalDate): List<LocalDate> {
    val end = if (date > today.minusDays(7) && date <= today) today else date.plusDays(3)
    return (6L downTo 0L).map { end.minusDays(it) }
}

/**
 * The day, open on the sky: its name, the last seven days, and behind the calendar icon a month in their place. A dot
 * marks days [withLessons].
 */
@Composable
fun DayPicker(date: LocalDate, today: LocalDate, withLessons: Set<LocalDate>, onPick: (LocalDate) -> Unit, modifier: Modifier = Modifier) {
    val locale = Locale.getDefault()
    // The month shown while the calendar is open ("2026-12"), or null.
    var openMonth by rememberSaveable { mutableStateOf<String?>(null) }
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            AnimatedContent(
                date, Modifier.weight(1f).semantics(mergeDescendants = true) { heading() },
                transitionSpec = {
                    val way = if (targetState > initialState) 1 else -1
                    (arrive() + slideInHorizontally(glide()) { it / 12 * way }) togetherWith (depart() + slideOutHorizontally(glide()) { -it / 12 * way }) using SizeTransform(clip = false)
                },
                label = "title",
            ) { shown ->
                val name = when (shown) {
                    today -> stringResource(R.string.today)
                    today.minusDays(1) -> stringResource(R.string.yesterday)
                    else -> shown.dayOfWeek.getDisplayName(TextStyle.FULL_STANDALONE, locale).replaceFirstChar { it.titlecase(locale) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(name, style = MaterialTheme.typography.headlineLarge, modifier = Modifier.alignByBaseline(), maxLines = 1)
                    Text(
                        DateTimeFormatter.ofPattern(if (shown.year == today.year) "d MMMM" else "d MMMM yyyy", locale).format(shown),
                        style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.alignByBaseline(), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            val icon by animateColorAsState(if (openMonth != null) accentGold() else MaterialTheme.colorScheme.primary, glide(), label = "icon")
            IconButton(onClick = { openMonth = if (openMonth == null) YearMonth.from(date).toString() else null }) {
                Icon(Icons.Filled.CalendarMonth, stringResource(R.string.calendar), tint = icon)
            }
        }
        val strip = stripDays(date, today)
        AnimatedContent(
            targetState = openMonth to strip,
            contentKey = { (month, days) -> month ?: days.last() },
            transitionSpec = {
                val from = initialState.first
                val to = targetState.first
                // Month to month, and week to week, slide the way time goes; opening and closing fades while it grows.
                val way = when {
                    from != null && to != null -> to.compareTo(from)
                    from == null && to == null -> targetState.second.last().compareTo(initialState.second.last())
                    else -> 0
                }.let { if (it > 0) 1 else if (it < 0) -1 else 0 }
                (arrive() + slideInHorizontally(glide()) { it / 6 * way }) togetherWith (depart() + slideOutHorizontally(glide()) { -it / 6 * way }) using
                    SizeTransform { _, _ -> glide() }
            },
            label = "days",
        ) { (month, days) ->
            if (month == null) {
                // One piece of glass that slides to the chosen day. (A strip on its way out no longer holds it: it keeps the last place.)
                val place = remember { intArrayOf(days.indexOf(date)) }
                if (date in days) place[0] = days.indexOf(date)
                val at by animateFloatAsState(place[0].toFloat(), spring(dampingRatio = .8f, stiffness = 420f), label = "chosen")
                val fill = if (isAlpineNight()) Color.White.copy(alpha = .10f) else MaterialTheme.colorScheme.secondaryContainer
                val edge = if (isAlpineNight()) Color.White.copy(alpha = .24f) else Color.Transparent
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).drawBehind {
                    val cell = Size(size.width / 7, size.height)
                    val corner = CornerRadius(16.dp.toPx())
                    val line = 1.dp.toPx()
                    drawRoundRect(fill, Offset(at * cell.width, 0f), cell, corner)
                    drawRoundRect(edge, Offset(at * cell.width + line / 2, line / 2), Size(cell.width - line, cell.height - line), corner, Stroke(line))
                }) {
                    days.forEach { DayCell(it, it == date, today, it in withLessons, named = true, onPick) }
                }
            } else MonthGrid(YearMonth.parse(month), date, today, withLessons, onMonth = { openMonth = it.toString() }, onPick = { openMonth = null; onPick(it) })
        }
        Spacer(Modifier.height(8.dp))
        HorizonLine()
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth, date: LocalDate, today: LocalDate, withLessons: Set<LocalDate>,
    onMonth: (YearMonth) -> Unit, onPick: (LocalDate) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onMonth(month.minusMonths(1)) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.previous_month)) }
            Text(monthTitle(month), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            IconButton(onClick = { onMonth(month.plusMonths(1)) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.next_month)) }
        }
        Row(Modifier.clearAndSetSemantics {}) {
            DayOfWeek.entries.forEach {
                Text(it.getDisplayName(TextStyle.NARROW_STANDALONE, Locale.getDefault()), textAlign = TextAlign.Center, modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        val blanks = month.atDay(1).dayOfWeek.value - 1
        ((1 - blanks)..month.lengthOfMonth()).chunked(7).forEach { week ->
            Row {
                week.forEach { d -> if (d < 1) Spacer(Modifier.weight(1f)) else month.atDay(d).let { DayCell(it, it == date, today, it in withLessons, named = false, onPick) } }
                repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun RowScope.DayCell(day: LocalDate, chosen: Boolean, today: LocalDate, lessons: Boolean, named: Boolean, onPick: (LocalDate) -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    val scheme = MaterialTheme.colorScheme
    val glass = isAlpineNight()
    val spoken = dayTitle(day) + if (lessons) ", " + stringResource(R.string.day_has_lessons) else ""
    val dot by animateFloatAsState(if (lessons) 1f else 0f, glide(), label = "dot")
    Column(
        Modifier
            .weight(1f)
            .clip(shape)
            .then(if (!chosen || named) Modifier else if (glass) Modifier.background(Color.White.copy(alpha = .10f)).border(1.dp, Color.White.copy(alpha = .24f), shape) else Modifier.background(scheme.secondaryContainer))
            .clickable { onPick(day) }
            .clearAndSetSemantics { contentDescription = spoken; selected = chosen; onClick { onPick(day); true } }
            .padding(vertical = if (named) 8.dp else 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (named) Text(day.dayOfWeek.getDisplayName(TextStyle.SHORT_STANDALONE, Locale.getDefault()), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, maxLines = 1)
        Text(
            day.dayOfMonth.toString(), style = MaterialTheme.typography.titleLarge,
            color = when { day == today -> accentGold(); day > today -> scheme.onSurfaceVariant; else -> scheme.onSurface },
        )
        Box(Modifier.size(5.dp).graphicsLayer { alpha = dot; scaleX = dot; scaleY = dot }.background(scheme.primary, CircleShape))
    }
}
