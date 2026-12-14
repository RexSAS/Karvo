package com.karvo.ui.racers

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.karvo.KarvoApp
import com.karvo.R
import com.karvo.domain.Moment
import com.karvo.ui.components.accentGold
import kotlinx.coroutines.delay
import java.time.Instant
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** Slowest slow motion. */
internal const val MIN_SPEED = 0.1f

/** The speed after a vertical drag of [steps] (down positive): 0.1× per step, from 1× down to [MIN_SPEED] and back. */
internal fun speedAfter(start: Float, steps: Int): Float = ((start * 10).roundToInt() - steps).coerceIn((MIN_SPEED * 10).roundToInt(), 10) / 10f

/**
 * A racer's video full screen, inside Karvo, driven by gestures on the video: tap plays or pauses; drag down slows it
 * down a tenth at a time (0.9×, 0.8×… 0.1×), drag up speeds it back to 1×; drag right steps frames forward, left back
 * (pausing it). A label in the middle shows the speed or the frames while dragging. The bar: play/pause, seek, the
 * speed (tap for 1× again) and the sound.
 */
@Composable
fun RacerVideoPlayer(uri: String, title: String, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current
    // Android 8–9 videos are plain files: the player reads them through the same uri Karvo shares them with.
    val source = remember(uri) {
        (context.applicationContext as KarvoApp).container.momentStore.shareUri(Moment(Uri.parse(uri), isVideo = true, takenAt = Instant.EPOCH))
    }
    // Opens muted: without sound the picture starts the instant play is pressed (the speaker button brings it back).
    val controller = remember(source) { ExoVideo(context, source).apply { muted = true } }
    // What a drag is doing, shown big in the middle while it lasts and a moment after.
    var badge by remember { mutableStateOf<String?>(null) }
    var badgeAt by remember { mutableStateOf(0L) }
    LaunchedEffect(badgeAt) {
        if (badge != null) {
            delay(800)
            badge = null
        }
    }
    val framesLabel = stringResource(R.string.video_frames)
    fun show(text: String) { badge = text; badgeAt = System.nanoTime() }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        ExoVideoSurface(controller, Modifier.fillMaxSize())
        // The gesture layer over the whole video.
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) { detectTapGestures { controller.playing = !controller.playing } }
                .pointerInput(Unit) {
                    val speedStep = 36.dp.toPx() // drag per 0.1×
                    val frameStep = 14.dp.toPx() // drag per frame
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var dx = 0f
                        var dy = 0f
                        var axis = 0 // 0 undecided, 1 vertical (speed), 2 horizontal (frames)
                        val startSpeed = controller.speed
                        val startPos = controller.positionMs
                        var lastFrames = 0
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            val d = change.positionChange()
                            dx += d.x
                            dy += d.y
                            if (axis == 0 && (abs(dx) > viewConfiguration.touchSlop || abs(dy) > viewConfiguration.touchSlop)) {
                                axis = if (abs(dy) > abs(dx)) 1 else 2
                                if (axis == 2) controller.playing = false
                            }
                            when (axis) {
                                1 -> {
                                    change.consume()
                                    val speed = speedAfter(startSpeed, (dy / speedStep).toInt())
                                    if (speed != controller.speed) controller.speed = speed
                                    show(speedText(speed))
                                }
                                2 -> {
                                    change.consume()
                                    val frames = (dx / frameStep).toInt()
                                    if (frames != lastFrames) {
                                        lastFrames = frames
                                        val at = (startPos + frames * controller.frameMs).roundToInt().coerceIn(0, maxOf(controller.durationMs, 0))
                                        controller.seekTo(at)
                                    }
                                    show(String.format(Locale.getDefault(), "%+d %s", frames, framesLabel))
                                }
                            }
                        }
                    }
                },
        )
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) { Icon(Icons.Filled.Close, stringResource(R.string.close), tint = Color.White) }
                Text(title, color = Color.White, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.weight(1f))
            // The speed or frames of the current drag, just over the bar: as little of the video covered as possible.
            AnimatedVisibility(badge != null, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 12.dp)) {
                Text(
                    badge.orEmpty(),
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
            PlayerBar(controller)
        }
    }
}

/** Play/pause, the position and seek bar, the speed (tap for 1×) and the sound. */
@Composable
private fun PlayerBar(controller: ExoVideo) {
    Row(
        Modifier
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp)
            .fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.55f), CircleShape)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = { controller.playing = !controller.playing }) {
            Icon(
                if (controller.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                stringResource(if (controller.playing) R.string.pause_video else R.string.play_video),
                tint = Color.White,
            )
        }
        val duration = controller.durationMs
        val barText = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum")
        val position = controller.positionMs.coerceIn(0, maxOf(duration, 0))
        // Fixed widths and same-width digits around the bar, so it never changes size as the numbers change.
        Text(clock(position), color = Color.White, style = barText, textAlign = TextAlign.End, modifier = Modifier.width(40.dp))
        Slider(
            value = position.toFloat(),
            onValueChange = { controller.seekTo(it.toInt()) },
            valueRange = 0f..maxOf(duration, 1).toFloat(),
            enabled = duration > 0,
            colors = SliderDefaults.colors(thumbColor = accentGold(), activeTrackColor = accentGold(), inactiveTrackColor = Color.White.copy(alpha = 0.25f)),
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
        )
        Text(clock(duration), color = Color.White.copy(alpha = 0.7f), style = barText, modifier = Modifier.width(40.dp))
        // The speed; gold while slowed, a tap goes back to 1×.
        TextButton(onClick = { controller.speed = 1f }, contentPadding = PaddingValues(0.dp), modifier = Modifier.width(56.dp)) {
            Text(speedText(controller.speed), color = if (controller.speed < 1f) accentGold() else Color.White, style = MaterialTheme.typography.labelLarge)
        }
        IconButton(onClick = { controller.muted = !controller.muted }) {
            Icon(
                if (controller.muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                stringResource(if (controller.muted) R.string.unmute else R.string.mute),
                tint = Color.White,
            )
        }
    }
}

private fun speedText(speed: Float): String = if (speed >= 1f) "1×" else String.format(Locale.getDefault(), "%.1f×", speed)

/** 64300 ms → "1:04". */
private fun clock(ms: Int): String {
    val s = (ms + 500) / 1000
    return "%d:%02d".format(s / 60, s % 60)
}
