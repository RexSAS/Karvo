package com.karvo.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.karvo.KarvoApp
import com.karvo.R
import com.karvo.domain.Announcement
import com.karvo.domain.AnnouncementKevin

/** News from karvo.rxsas.it (see notes/Announcements), one card each, until closed. */
@Composable
fun AnnouncementCards(modifier: Modifier = Modifier) {
    val news = (LocalContext.current.applicationContext as KarvoApp).container.announcements
    val file by news.file.collectAsState()
    news.closed.collectAsState().value // recompose when one is closed
    val lang = LocalConfiguration.current.locales[0].language
    news.shown(file, lang).filter { !it.big }.forEach { AnnouncementCard(it, onClose = { news.close(it.id) }, modifier) }
}

/** The first big announcement not seen yet, as a page like What's new; once closed (or its button tapped) it's done. */
@Composable
fun BigAnnouncement() {
    val news = (LocalContext.current.applicationContext as KarvoApp).container.announcements
    val file by news.file.collectAsState()
    news.closed.collectAsState().value
    val lang = LocalConfiguration.current.locales[0].language
    val a = news.shown(file, lang).firstOrNull { it.big } ?: return
    val uri = LocalUriHandler.current
    Dialog(onDismissRequest = { news.close(a.id) }) {
        Card(shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
            Column(Modifier.padding(24.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                a.kevin.pose()?.let { Kevin(it, Modifier.size(width = 150.dp, height = 145.dp)) }
                a.title?.let { Text(it, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center) }
                Text(a.text, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()))
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.End) {
                    if (a.button != null && a.url != null) TextButton(onClick = { runCatching { uri.openUri(a.url) }; news.close(a.id) }) {
                        Text(a.button, color = accentGold())
                    }
                    TextButton(onClick = { news.close(a.id) }) { Text(stringResource(R.string.ok)) }
                }
            }
        }
    }
}

private fun AnnouncementKevin.pose(): KevinPose? = when (this) {
    AnnouncementKevin.Idle -> KevinPose.Idle
    AnnouncementKevin.Sleepy -> KevinPose.Sleepy
    AnnouncementKevin.Athletes -> KevinPose.Athletes
    AnnouncementKevin.None -> null
}

@Composable
fun AnnouncementCard(a: Announcement, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val uri = LocalUriHandler.current
    Card(modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Row(Modifier.padding(start = 12.dp, top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.Top) {
            a.kevin.pose()?.let { Kevin(it, Modifier.width(72.dp).padding(end = 10.dp, top = 4.dp)) }
            Column(Modifier.weight(1f).padding(top = 2.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                a.title?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
                Text(a.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (a.button != null && a.url != null) {
                    TextButton(onClick = { runCatching { uri.openUri(a.url) } }, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                        Text(a.button, color = accentGold(), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.announcement_close)) }
        }
    }
}
