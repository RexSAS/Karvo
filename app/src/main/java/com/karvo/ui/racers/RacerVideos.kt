package com.karvo.ui.racers

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.karvo.KarvoApp
import com.karvo.R
import com.karvo.data.Racer
import com.karvo.data.moments.loadMomentBitmap
import com.karvo.domain.Moment
import com.karvo.ui.settings.transparentRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant

/** A racer video, as a tile: its first frame with a play mark, and [label] under it. */
data class VideoItem(val key: Long, val uri: String, val label: String, val title: String = label)

/** Racer videos side by side. Tap plays them in Karvo's player; hold asks to delete it (here and from the gallery). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun VideoRow(videos: List<VideoItem>, onPlay: (VideoItem) -> Unit, onDelete: (VideoItem) -> Unit, contentPadding: PaddingValues = PaddingValues(0.dp)) {
    val context = LocalContext.current
    var deleting by remember { mutableStateOf<VideoItem?>(null) }
    // A fixed strip, full width, that scrolls sideways however many videos it holds.
    LazyRow(
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.padding(vertical = 8.dp).fillMaxWidth().height(134.dp).nestedScroll(KeepSideways),
    ) {
        items(videos, key = { it.key }) { v ->
            Column(Modifier.width(140.dp).combinedClickable(onClick = { onPlay(v) }, onLongClick = { deleting = v })) {
                val frame by produceState<Bitmap?>(null, v.uri) {
                    value = withContext(Dispatchers.IO) { loadMomentBitmap(context, Moment(Uri.parse(v.uri), isVideo = true, takenAt = Instant.EPOCH), 256) }
                }
                Box(Modifier.fillMaxWidth().size(140.dp, 105.dp).clip(RoundedCornerShape(12.dp)).background(Color.Black), contentAlignment = Alignment.Center) {
                    frame?.let { Image(it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                    Box(Modifier.size(36.dp).background(Color.Black.copy(alpha = 0.45f), CircleShape), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = stringResource(R.string.play_video), tint = Color.White)
                    }
                }
                Text(v.label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp, start = 2.dp))
            }
        }
    }
    deleting?.let { v ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.video_delete_question)) },
            text = { Text(stringResource(R.string.video_delete_text)) },
            confirmButton = { TextButton(onClick = { deleting = null; onDelete(v) }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

/** Deletes the video's file from the gallery (the row goes separately). */
internal suspend fun deleteVideoFile(context: Context, uri: String) {
    val store = (context.applicationContext as KarvoApp).container.momentStore
    runCatching { store.delete(Moment(Uri.parse(uri), isVideo = true, takenAt = Instant.EPOCH)) }
}

/** "Who are you filming?": the squad, the ones at this session first. */
@Composable
internal fun FilmWhoDialog(racers: List<Racer>, present: Set<Long>, onPick: (Racer) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.video_who)) },
        text = {
            Column {
                racers.sortedByDescending { it.id in present }.forEach { r ->
                    ListItem(
                        colors = transparentRow(),
                        headlineContent = { Text(r.name) },
                        trailingContent = if (r.id in present) { { AttendanceMark(true) } } else null,
                        modifier = Modifier.clickable { onPick(r) },
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
