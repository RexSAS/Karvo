package com.karvo.ui.racers

import androidx.compose.animation.core.EaseOutBack
import androidx.compose.animation.core.animate
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.karvo.R
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * A row that a left-to-right swipe deletes, as lessons do: it follows the finger, a red bin grows behind it, and
 * letting go far (or fast) enough asks [question] before [onDelete]; it always springs back. Only a rightward drag is
 * claimed, so a leftward one still swipes the page. Off while [enabled] is false (selecting). [content] gets `redden`:
 * a colour turned toward the bin's red as the swipe goes (a row's gold mark), as a lesson's dot and line do.
 */
@Composable
internal fun SwipeToDelete(question: String, enabled: Boolean, onDelete: () -> Unit, modifier: Modifier = Modifier, content: @Composable (redden: (Color) -> Color) -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text(question) },
            confirmButton = { TextButton(onClick = { confirm = false; onDelete() }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    var drag by remember { mutableFloatStateOf(0f) }
    var width by remember { mutableIntStateOf(1) }
    val swipe = Modifier.pointerInput(Unit) {
        coroutineScope {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val tracker = VelocityTracker()
                val start = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
                    if (over > 0) { change.consume(); drag = over }
                } ?: return@awaitEachGesture
                tracker.addPosition(start.uptimeMillis, start.position)
                horizontalDrag(start.id) { change ->
                    tracker.addPosition(change.uptimeMillis, change.position)
                    drag = (drag + change.positionChange().x).coerceAtLeast(0f)
                    change.consume()
                }
                if (drag > width * 0.4f || tracker.calculateVelocity().x > 1500f) confirm = true
                launch { animate(drag, 0f) { value, _ -> drag = value } }
            }
        }
    }
    val toDelete = { (drag / (width * 0.4f)).coerceIn(0f, 1f) }
    val redden = { c: Color -> lerp(c, DELETE_RED, toDelete()) }
    Box(modifier.onSizeChanged { width = it.width }) {
        // A vivid red bin on the left, growing as the row slides toward deleting.
        Box(Modifier.matchParentSize().padding(horizontal = 20.dp), contentAlignment = Alignment.CenterStart) {
            Icon(
                Icons.Filled.Delete,
                contentDescription = stringResource(R.string.delete),
                tint = DELETE_RED,
                modifier = Modifier.size(28.dp).graphicsLayer {
                    val p = toDelete()
                    alpha = p
                    val grow = 0.3f + 0.7f * EaseOutBack.transform(p)
                    scaleX = grow; scaleY = grow
                },
            )
        }
        Box(Modifier.offset { IntOffset(drag.roundToInt(), 0) }.then(if (enabled) swipe else Modifier)) { content(redden) }
    }
}

/** A vivid red: the theme's error colour is a soft salmon on the night sky. */
private val DELETE_RED = Color(0xFFFF3B3B)
