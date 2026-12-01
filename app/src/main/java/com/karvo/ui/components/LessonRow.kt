package com.karvo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.karvo.R
import com.karvo.data.Lesson
import com.karvo.domain.Pay
import com.karvo.domain.formatDuration
import com.karvo.ui.settings.RateDot
import com.karvo.ui.theme.rowNumber
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The user's rates, so every lesson list can mark lessons not on the default rate. */
val LocalPay = staticCompositionLocalOf { Pay.NONE }

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun LessonRow(
    lesson: Lesson,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    /** Marks an unpaid lesson inside a partly paid month. */
    showNotPaid: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    /** Checked while selecting lessons. */
    selected: Boolean = false,
) {
    val dateText = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.getDefault()).format(lesson.date)
    Column(
        modifier
            .fillMaxWidth()
            .background(containerColor)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (selected) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = 8.dp).size(20.dp))
            }
            Text(
                lesson.student,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            val pay = LocalPay.current
            pay.rateOf(lesson)?.takeIf { it != pay.default }?.let { RateDot(it.color, Modifier.padding(end = 8.dp).semantics { contentDescription = it.title }, size = 10) }
            Text(formatDuration(lesson.durationMinutes.toLong()), style = MaterialTheme.typography.rowNumber)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                dateText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (showNotPaid) {
                Text(stringResource(R.string.not_paid), style = MaterialTheme.typography.labelMedium, color = partlyPaidColor())
            }
        }
        lesson.notes?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
