package com.karvo.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.karvo.domain.AnnouncementPlace
import kotlinx.coroutines.launch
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

/** Opens a place in Karvo from an announcement's button (see Navigation). */
val LocalOpenPlace = staticCompositionLocalOf<(AnnouncementPlace) -> Unit> { {} }

/** News from karvo.rxsas.it (see notes/Announcements), one card at a time: closing it brings the next. */
@Composable
fun AnnouncementCards(modifier: Modifier = Modifier) {
    val news = (LocalContext.current.applicationContext as KarvoApp).container.announcements
    val file by news.file.collectAsState()
    news.closed.collectAsState().value // recompose when one is closed
    val lang = LocalConfiguration.current.locales[0].language
    val cards = news.shown(file, lang).filter { !it.big }
    cards.firstOrNull()?.let { a -> key(a.id) { AnnouncementCard(a, onClose = { news.close(a.id) }, modifier, count = cards.size) } }
}

/** The first big announcement not seen yet, if any. */
@Composable
fun bigAnnouncement(): Announcement? {
    val news = (LocalContext.current.applicationContext as KarvoApp).container.announcements
    val file by news.file.collectAsState()
    news.closed.collectAsState().value
    val lang = LocalConfiguration.current.locales[0].language
    return news.shown(file, lang).firstOrNull { it.big }
}

/** The [bigAnnouncement] as a page like What's new; once closed (or its button tapped) it's done. */
@Composable
fun BigAnnouncement(onOpenPlace: (AnnouncementPlace) -> Unit) {
    val news = (LocalContext.current.applicationContext as KarvoApp).container.announcements
    val a = bigAnnouncement() ?: return
    key(a.id) { AnnouncementDialog(a, onClose = { news.close(a.id) }, onOpenPlace) }
}

/** An announcement as a page, or several to swipe through; its button is on the last one. */
@Composable
fun AnnouncementDialog(a: Announcement, onClose: () -> Unit, onOpenPlace: (AnnouncementPlace) -> Unit) {
    val uri = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val pager = rememberPagerState { a.pages.size }
    val last = pager.currentPage == a.pages.lastIndex
    Dialog(onDismissRequest = onClose) {
        Card(shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
            Column(Modifier.padding(vertical = 24.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // All the pages are laid out at once, so the card is as tall as the longest one and never jumps.
                HorizontalPager(pager, beyondViewportPageCount = a.pages.size, verticalAlignment = Alignment.Top) { i ->
                    val page = a.pages[i]
                    Column(Modifier.padding(horizontal = 24.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        page.kevin.pose()?.let { NewsKevin(it, page.drawing, Modifier.size(width = 150.dp, height = 145.dp)) }
                        page.title?.let { Text(it, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center) }
                        Text(page.text, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()))
                    }
                }
                if (a.pages.size > 1) PageDots(pager.currentPage, a.pages.size, Modifier.align(Alignment.CenterHorizontally))
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    if (!last || a.hasButton) TextButton(onClick = onClose) { Text(stringResource(if (last) R.string.close else R.string.tour_skip)) }
                    else Spacer(Modifier)
                    when {
                        !last -> TextButton(onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } }) { Text(stringResource(R.string.tour_next)) }
                        a.hasButton -> Button(
                            onClick = { onClose(); a.press(uri, onOpenPlace) },
                            colors = ButtonDefaults.buttonColors(containerColor = accentGold(), contentColor = if (accentGold().luminance() > .4f) Color(0xFF2B1C00) else Color.White),
                        ) { Text(a.button.orEmpty()) }
                        else -> TextButton(onClick = onClose) { Text(stringResource(R.string.ok)) }
                    }
                }
            }
        }
    }
}

/** Where you are among the pages: the current one is a longer gold dot. */
@Composable
private fun PageDots(current: Int, count: Int, modifier: Modifier) {
    val position = stringResource(R.string.announcement_position, current + 1, count)
    Row(modifier.clearAndSetSemantics { contentDescription = position }, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(count) { i ->
            val width by animateDpAsState(if (i == current) 22.dp else 8.dp, label = "dot")
            Box(Modifier.size(width, 8.dp).background(if (i == current) accentGold() else MaterialTheme.colorScheme.outline, CircleShape))
        }
    }
}

private val Announcement.hasButton get() = button != null && (open != null || url != null)

private fun Announcement.press(uri: UriHandler, onOpenPlace: (AnnouncementPlace) -> Unit) {
    if (open != null) onOpenPlace(open) else url?.let { runCatching { uri.openUri(it) } }
}

internal fun AnnouncementKevin.pose(): KevinPose? = when (this) {
    AnnouncementKevin.Idle -> KevinPose.Idle
    AnnouncementKevin.Sleepy -> KevinPose.Sleepy
    AnnouncementKevin.Athletes -> KevinPose.Athletes
    AnnouncementKevin.Xmas -> KevinPose.Xmas
    AnnouncementKevin.None -> null
}

/** Kevin next to an announcement: in his downloaded [drawing] if there is one, else in [pose]. */
@Composable
internal fun NewsKevin(pose: KevinPose, drawing: String?, modifier: Modifier = Modifier) {
    val news = (LocalContext.current.applicationContext as KarvoApp).container.announcements
    Kevin(pose, modifier, drawnHead = remember(drawing) { drawing?.let(news::drawing)?.asImageBitmap() })
}

@Composable
fun AnnouncementCard(a: Announcement, onClose: () -> Unit, modifier: Modifier = Modifier, count: Int = 1) {
    val uri = LocalUriHandler.current
    val openPlace = LocalOpenPlace.current
    Card(modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Row(Modifier.padding(start = 12.dp, top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.Top) {
            a.kevin.pose()?.let { NewsKevin(it, a.drawing, Modifier.width(72.dp).padding(end = 10.dp, top = 4.dp)) }
            Column(Modifier.weight(1f).padding(top = 2.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                a.title?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
                Text(a.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (a.hasButton || count > 1) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (a.hasButton) TextButton(onClick = { a.press(uri, openPlace) }, contentPadding = PaddingValues(0.dp)) {
                        Text(a.button.orEmpty(), color = accentGold(), style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(Modifier.weight(1f))
                    if (count > 1) Text(stringResource(R.string.announcement_position, 1, count), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.announcement_close)) }
        }
    }
}
