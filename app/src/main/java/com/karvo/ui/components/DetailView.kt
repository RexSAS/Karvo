package com.karvo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.ui.res.stringResource
import com.karvo.R
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.karvo.ui.theme.tileColor

/*
 * The look of a lesson, session or race opened to be read (not edited): a big title, then key figures in tiles,
 * plain facts with an icon, and text, none of it in boxes to type into.
 */

/** The page's big title and, under it, its day. */
@Composable
fun DetailTitle(title: String, subtitle: String, badge: String? = null) {
    Column(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp)) {
        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        Text(subtitle, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        badge?.let {
            Text(
                it,
                style = MaterialTheme.typography.labelLarge,
                color = accentGold(),
                modifier = Modifier.padding(top = 8.dp).background(accentGold().copy(alpha = 0.12f), RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }
    }
}

/** A row of figure tiles, sharing the width. */
@Composable
fun DetailTiles(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), content = content)
}

/** One figure: big value, small label under it. */
@Composable
fun RowScope.DetailTile(value: String, label: String, valueColor: Color = Color.Unspecified) {
    Column(
        Modifier.weight(1f).background(tileColor(), RoundedCornerShape(16.dp)).padding(horizontal = 12.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, color = valueColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, maxLines = 2)
    }
}

/** A fact: gold icon, small label, its value; nothing when the value is blank. */
@Composable
fun DetailFact(icon: ImageVector, label: String, value: String) {
    if (value.isBlank()) return
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = accentGold(), modifier = Modifier.size(22.dp))
        Column(Modifier.padding(start = 16.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyLarge)
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
}

/** A gold section title over its content, open on the page. */
@Composable
fun DetailSection(title: String, trailing: String? = null, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = accentGold(), modifier = Modifier.weight(1f))
            trailing?.let { Text(it, style = MaterialTheme.typography.titleMedium, color = accentGold()) }
        }
        content()
    }
}

/** Notes as plain text, under a section title; nothing when there are none. */
@Composable
fun DetailNotes(title: String, notes: String) {
    if (notes.isBlank()) return
    DetailSection(title) { Text(notes.trim(), style = MaterialTheme.typography.bodyLarge) }
}

/** Names as soft pills that wrap; [strong] ones in gold. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NamePills(names: List<String>, strong: Boolean) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        names.forEach {
            Text(
                it,
                style = MaterialTheme.typography.bodyMedium,
                color = if (strong) accentGold() else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .background(if (strong) accentGold().copy(alpha = 0.12f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f), RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}

/** The top bar's pencil that turns a page from reading into editing. */
@Composable
fun EditAction(onClick: () -> Unit) {
    IconButton(onClick = onClick) { Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.edit)) }
}
